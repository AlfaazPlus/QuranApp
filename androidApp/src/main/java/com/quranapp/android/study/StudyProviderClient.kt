package com.quranapp.android.study

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

internal class StudyProviderClient(private val sources: StudySources) {
    internal fun callProvider(config: StudyAiConfig, input: String, system: String, outputTokens: Int, format: JSONObject? = null): String {
        val key = config.key.trim()
        val (url, headers, body) = when (config.provider) {
                StudyProvider.NANO, StudyProvider.ZIKRIFY, StudyProvider.LFM3, StudyProvider.OCC_RAG, StudyProvider.FRECHAT -> throw StudyException("This provider uses a separate inference path.")
            StudyProvider.ANTHROPIC -> Triple(
                "https://api.anthropic.com/v1/messages",
                mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01"),
                JSONObject().put("model", config.effectiveModel).put("max_tokens", outputTokens).put("system", system)
                    .apply { if (config.effectiveModel == "claude-haiku-5-5") put("thinking", JSONObject().put("type", "disabled")) }
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", input))),
            )
            StudyProvider.OPENAI -> Triple(
                "https://api.openai.com/v1/responses",
                mapOf("Authorization" to "Bearer $key"),
                JSONObject().put("model", config.effectiveModel).put("instructions", system).put("input", input)
                    .put("max_output_tokens", outputTokens).put("store", false),
            )
            StudyProvider.GEMINI -> Triple(
                "https://generativelanguage.googleapis.com/v1beta/models/${config.effectiveModel}:generateContent",
                mapOf("x-goog-api-key" to key),
                JSONObject()
                    .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                    .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", input)))))
                    .put("generationConfig", JSONObject().put("maxOutputTokens", outputTokens)),
            )
            StudyProvider.PUTER -> Triple(
                "https://api.puter.com/drivers/call",
                mapOf("Authorization" to "Bearer $key"),
                JSONObject().put("interface", "puter-chat-completion").put("driver", "ai-chat").put("method", "complete")
                    .put("args", JSONObject().put("model", config.effectiveModel).put("stream", false).put("max_tokens", outputTokens)
                        .put("messages", JSONArray()
                            .put(JSONObject().put("role", "system").put("content", system))
                            .put(JSONObject().put("role", "user").put("content", input)))),
            )
            StudyProvider.LIQUID, StudyProvider.G4F, StudyProvider.FREELLMAPI, StudyProvider.OMNIROUTE, StudyProvider.MLC, StudyProvider.CUSTOM -> {
                val endpoint = when (config.provider) {
                StudyProvider.NANO, StudyProvider.ZIKRIFY, StudyProvider.LFM3, StudyProvider.OCC_RAG, StudyProvider.FRECHAT -> throw StudyException("This provider uses a separate inference path.")
                    StudyProvider.LIQUID -> "https://api.liquid.ai/openai/v1/chat/completions"
                    StudyProvider.G4F -> "https://g4f.space/v1/chat/completions"
                    else -> chatUrl(config.provider, config.endpoint)
                }
                if (endpointError(endpoint, config.provider) != null || endpoint.isBlank()) throw StudyException("The server address in AI settings is not valid.")
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", system))
                    .put(JSONObject().put("role", "user").put("content", input))
                Triple(
                    URI(endpoint).toString(), if (config.provider == StudyProvider.MLC) emptyMap() else mapOf("Authorization" to "Bearer $key"),
                    JSONObject().put("model", config.effectiveModel).put("messages", messages)
                        .put("stream", false).put("max_tokens", outputTokens).apply {
                            if (config.provider == StudyProvider.LIQUID) {
                                put("chat_template_kwargs", JSONObject().put("enable_thinking", false))
                                put("temperature", 0.1).put("top_k", 50).put("repetition_penalty", 1.1)
                                if (format != null) put("response_format", format)
                            }
                        },
                )
            }
        }
        val result = sources.post(url, body, headers)
        return try {
            when (config.provider) {
                StudyProvider.ANTHROPIC -> {
                    val content = result.optJSONArray("content") ?: throw StudyException("Anthropic returned no content blocks.")
                    (0 until content.length()).mapNotNull { i ->
                        content.getJSONObject(i).takeIf { it.optString("type") == "text" }
                            ?.optString("text")?.takeIf { it.isNotBlank() }
                    }.joinToString("\n").ifBlank {
                        if (result.optString("stop_reason") == "refusal") {
                            throw StudyException("The model declined this request. Try a different question or model.")
                        }
                        throw StudyException("The model returned no written explanation. Try another model in AI settings or ask for a shorter section.")
                    }
                }
                StudyProvider.OPENAI -> {
                    val outputs = result.getJSONArray("output")
                    (0 until outputs.length()).flatMap { i ->
                        val chunks = outputs.getJSONObject(i).optJSONArray("content") ?: JSONArray()
                        (0 until chunks.length()).mapNotNull { j -> chunks.getJSONObject(j).optString("text").takeIf { it.isNotEmpty() } }
                    }.joinToString("\n")
                }
                StudyProvider.GEMINI -> {
                    val candidate = result.getJSONArray("candidates").getJSONObject(0)
                    val parts = candidate.getJSONObject("content").getJSONArray("parts")
                    (0 until parts.length()).mapNotNull { index ->
                        parts.optJSONObject(index)?.takeUnless { it.optBoolean("thought") }?.opt("text") as? String
                    }.joinToString("")
                }
                StudyProvider.PUTER -> {
                    val reply = result.optJSONObject("result") ?: throw StudyException("Puter could not complete the request. Check your account allowance or choose another model.")
                    val content = reply.optJSONObject("message")?.opt("content")
                    when (content) {
                        is String -> content
                        is JSONArray -> (0 until content.length()).mapNotNull { i ->
                            content.optJSONObject(i)?.takeIf { it.optString("type") == "text" }?.optString("text")
                        }.joinToString("\n")
                        else -> ""
                    }.ifBlank { throw StudyException("Puter returned no written answer.") }
                }
                StudyProvider.LIQUID, StudyProvider.G4F, StudyProvider.FREELLMAPI, StudyProvider.OMNIROUTE, StudyProvider.MLC, StudyProvider.CUSTOM -> {
                    val choice = result.getJSONArray("choices").getJSONObject(0)
                    choice.getJSONObject("message").getString("content")
                }
            }
        } catch (e: JSONException) {
            throw StudyException("The AI provider returned a response in an unexpected format.")
        }
    }

}

private const val MIN_KEY_LENGTH = 8
private const val MAX_KEY_LENGTH = 512

/** Null when [raw] is blank (reported as "still needed") or acceptable for [provider]. */
fun modelError(provider: StudyProvider, raw: String): String? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    if (value.length > 100) return "Model name is too long"
    // Gemini interpolates the model into the URL path, so path characters would redirect the request.
    val slashes = provider.usesEndpoint || provider == StudyProvider.G4F || provider == StudyProvider.PUTER; val extra = if (slashes) "._:/@-" else "._:-"
    val bad = value.firstOrNull { c -> c !in 'a'..'z' && c !in 'A'..'Z' && c !in '0'..'9' && c !in extra }
    if (bad != null) {
        return if (bad == '/' && !slashes) "Enter the model ID only, without a path or “models/” prefix"
        else "Use letters, numbers and . _ : - only"
    }
    if (!value.first().isLetterOrDigit()) return "Start with a letter or number"
    return null
}

/** Router users enter the server address; other endpoints are used exactly as typed. */
internal fun chatUrl(provider: StudyProvider, raw: String): String {
    val value = raw.trim()
    if (!provider.isRouter || value.isEmpty()) return value
    val base = value.trimEnd('/').removeSuffix("/chat/completions").removeSuffix("/v1")
    return "$base/v1/chat/completions"
}

fun endpointError(raw: String, provider: StudyProvider? = null): String? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    if (value.length > 2048) return "URL is too long"
    val uri = try {
        URI(value)
    } catch (_: java.net.URISyntaxException) {
        return "Enter a valid URL without spaces"
    }
    // Must match network_security_config.xml: plain http only reaches a server on this phone.
    val onPhone = provider?.isRouter == true && uri.scheme == "http" && uri.host in setOf("localhost", "127.0.0.1")
    if (uri.scheme != "https" && !onPhone) {
        return if (provider?.isRouter == true) "Use https://, or http://127.0.0.1 for a server on this phone"
        else "Must start with https:// (lowercase)"
    }
    if (uri.host.isNullOrBlank()) return "Add a host name, for example https://api.example.com/v1/chat/completions"
    if (uri.userInfo != null) return "Remove the username or password from the URL"
    if (uri.port == 0) return "Port number is not valid"
    return null
}

/** Keys are sent as HTTP headers, so only printable ASCII is allowed. */
fun keyError(raw: String): String? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    if (value.length > MAX_KEY_LENGTH) return "That is too long to be an API key"
    if (value.any { it !in '!'..'~' }) return "Keys have no spaces, line breaks or non-English characters. Check what you pasted."
    return null
}

fun keySaveable(raw: String): Boolean = raw.trim().length >= MIN_KEY_LENGTH && keyError(raw) == null
