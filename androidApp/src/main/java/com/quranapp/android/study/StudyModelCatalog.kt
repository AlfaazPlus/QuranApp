package com.quranapp.android.study

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder

internal suspend fun StudySources.listModels(
    provider: StudyProvider,
    endpoint: String,
    key: String,
    get: (String, Map<String, String>) -> JSONObject = { url, headers ->
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 6_000
            connection.readTimeout = 10_000
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            val code = connection.responseCode
            if (code !in 200..299) throw StudyException("Model list unavailable (HTTP $code).")
            JSONObject(connection.inputStream.use { readLimited(it) })
        } finally {
            connection.disconnect()
        }
    },
): List<String> {
    if (provider == StudyProvider.PUTER) {
        val models = get("https://api.puter.com/puterai/chat/models/details", emptyMap()).getJSONArray("models")
        return (0 until models.length()).mapNotNull { index ->
            models.optJSONObject(index)?.optString("id")?.takeIf { it.isNotBlank() && modelError(provider, it) == null }
        }.distinct().sorted()
    }
    require(!provider.needsKey || keySaveable(key))
    val base = when (provider) {
        StudyProvider.LIQUID -> "https://api.liquid.ai/openai/v1/models"
        StudyProvider.G4F -> "https://g4f.space/v1/models"
        StudyProvider.FREELLMAPI, StudyProvider.OMNIROUTE, StudyProvider.MLC, StudyProvider.CUSTOM -> {
            require(endpointError(endpoint, provider) == null)
            val uri = URI(chatUrl(provider, endpoint))
            val path = uri.rawPath.trimEnd('/')
            if (!path.endsWith("/chat/completions")) throw StudyException("Enter the model ID manually for this URL.")
            "${uri.scheme}://${uri.rawAuthority}${path.removeSuffix("/chat/completions")}/models" +
                if (provider == StudyProvider.FREELLMAPI) "?available=true" else ""
        }
        StudyProvider.GEMINI -> "https://${provider.host}/v1beta/models"
        else -> "https://${provider.host}/v1/models"
    }
    val headers = when (provider) {
        StudyProvider.MLC -> emptyMap()
        StudyProvider.ANTHROPIC -> mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01")
        StudyProvider.GEMINI -> mapOf("x-goog-api-key" to key)
        else -> mapOf("Authorization" to "Bearer $key")
    }
    val gemini = provider == StudyProvider.GEMINI
    val ids = sortedSetOf<String>()
    val seen = mutableSetOf<String>()
    var url = base
    while (seen.size < 20 && seen.add(url)) {
        currentCoroutineContext().ensureActive()
        val page = get(url, headers)
        val entries = page.getJSONArray(if (gemini) "models" else "data")
        for (index in 0 until entries.length()) {
            val item = entries.optJSONObject(index) ?: continue
            if (gemini) {
                val methods = item.optJSONArray("supportedGenerationMethods") ?: continue
                if ((0 until methods.length()).none { methods.optString(it) == "generateContent" }) continue
            }
            val raw = item.opt(if (gemini) "name" else "id") as? String ?: continue
            val id = if (gemini) raw.removePrefix("models/") else raw
            if (id.isNotBlank() && modelError(provider, id) == null) ids.add(id)
        }
        val cursor = when {
            gemini -> page.opt("nextPageToken")
            page.optBoolean("has_more") -> page.opt("last_id")
            else -> null
        } as? String ?: break
        if (cursor.isBlank()) break
        val param = when (provider) {
            StudyProvider.GEMINI -> "pageToken"
            StudyProvider.ANTHROPIC -> "after_id"
            else -> "after"
        }
        url = "$base${if ('?' in base) "&" else "?"}$param=${URLEncoder.encode(cursor, "UTF-8")}"
    }
    return ids.toList()
}
