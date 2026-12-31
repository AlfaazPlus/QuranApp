package com.quranapp.android.study

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.currentCoroutineContext
import org.json.JSONTokener
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal enum class FreeChatTarget(val endpoint: String) {
    CHAT_PLUS("https://chatplus.com/api/chat"),
    ACEPAL("https://acepal-chat.vercel.app/api/chat"),
    AI_BANANA("https://aibanana.net/api/chat/completion");

    fun body(prompt: String): JSONObject {
        if (this == AI_BANANA) return JSONObject().put("message", prompt).put("conversationHistory", JSONArray())
        val id = java.util.UUID.randomUUID().toString()
        val message = JSONObject().put("id", id).put("role", "user").put("content", prompt)
            .put("parts", JSONArray().put(JSONObject().put("type", "text").put("text", prompt)))
        val body = JSONObject().put("messages", JSONArray().put(message))
        return when (this) {
            CHAT_PLUS -> body.put("id", "guest_${java.util.UUID.randomUUID()}").put("selectedChatModelId", "gpt-4o-mini")
            ACEPAL -> body.put("sessionId", "session_${java.util.UUID.randomUUID()}")
            AI_BANANA -> error("Handled above")
        }
    }
}

internal object FreeChatBackend {

    suspend fun complete(system: String, input: String): String =
        firstAccepted(system, input) { it } ?: throw StudyException("FreeChat returned no usable answer.")

    internal suspend fun <T : Any> firstAccepted(
        system: String, input: String, accept: (String) -> T,
    ): T? = withContext(Dispatchers.IO) {
        val prompt = "$system\n\nINPUT:\n$input"
        firstValidated(FreeChatTarget.entries, { target -> runInterruptible { fetch(target, prompt) } }, accept)
    }

    internal suspend fun <S, T : Any> firstValidated(
        candidates: List<S>, fetchAnswer: suspend (S) -> String, accept: (String) -> T,
    ): T? {
        for (candidate in candidates) {
            currentCoroutineContext().ensureActive()
            val reply = try {
                fetchAnswer(candidate)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                continue
            }
            currentCoroutineContext().ensureActive()
            if (!reply.isUsableAnswer()) continue
            try {
                return accept(reply)
            } catch (_: StudyException) {
                continue
            }
        }
        return null
    }

    private fun String.isUsableAnswer(): Boolean =
        isNotBlank() && !startsWith("Error", ignoreCase = true) && !startsWith("No response", ignoreCase = true) && this != "null"

    private fun fetch(target: FreeChatTarget, prompt: String): String {
        val conn = (URL(target.endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            instanceFollowRedirects = false
            connectTimeout = 3_000
            readTimeout = 8_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "text/event-stream, application/json")
        }
        try {
            val body = target.body(prompt).toString().toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(body.size)
            conn.outputStream.use { it.write(body) }
            val status = conn.responseCode
            if (status !in 200..299) throw StudyException("FreeChat ${target.name} HTTP $status")
            return conn.inputStream.bufferedReader().use { reader ->
                val text = buildString {
                    val buffer = CharArray(4096)
                    while (true) {
                        if (Thread.currentThread().isInterrupted) throw CancellationException()
                        val count = reader.read(buffer)
                        if (count < 0) break
                        if (length + count > 256_000) throw StudyException("FreeChat response was too large.")
                        append(buffer, 0, count)
                    }
                }
                decodeReply(text)
            }
        } finally {
            conn.disconnect()
        }
    }

    internal fun decodeReply(text: String): String {
        val trimmed = text.trim()
        if (trimmed.startsWith("<")) return ""
        if (trimmed.startsWith("data:") || trimmed.startsWith("event:") || trimmed.startsWith(":") ||
            Regex("""^[0-9a-z]:""").containsMatchIn(trimmed)) return joinSse(trimmed)
        val json = runCatching { JSONObject(trimmed) }.getOrNull() ?: return trimmed
        if (json.has("error") && !json.isNull("error") && json.opt("error") != false) return ""
        return json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
            ?: listOf("content", "text", "result", "reply", "message").firstNotNullOfOrNull { json.opt(it) as? String }
            ?: trimmed.takeIf { json.opt("summary") is String }.orEmpty()
    }

    internal fun joinSse(text: String): String = buildString {
        for (line in text.lineSequence()) {
            when {
                line.startsWith("0:") -> {
                    val chunk = runCatching { JSONTokener(line.substring(2).trim()).nextValue() as? String }.getOrNull()
                    if (chunk != null) append(chunk)
                }
                line.startsWith("data:") -> {
                    val payload = line.substringAfter(':').trim()
                    if (payload == "[DONE]") break
                    val event = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    val chunk = when (event.optString("type")) {
                        "text-delta" -> event.opt("delta") as? String
                        "" -> event.opt("content") as? String ?: event.opt("text") as? String
                            ?: event.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.opt("content") as? String
                        else -> null
                    }
                    if (chunk != null) append(chunk)
                }
            }
        }
    }
}
