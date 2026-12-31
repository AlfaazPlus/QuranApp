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

internal class StudySources(
    private val cache: StudyCache?,
    private val transport: ((String, JSONObject, Map<String, String>) -> JSONObject)? = null,
) {
    private val mcpUrl = "https://quran.ai/mcp"

    /** Evidence packet: grounding nonce + chapter bounds + previous/selected/next verse (Arabic + translation) + tafsir. */
    suspend fun sources(chapter: Int, verse: Int) = withContext(Dispatchers.IO) {
        if (chapter !in 1..114 || verse < 1) throw StudyException("That verse reference is not valid.")
        fetchPacket(chapter, verse, "$chapter:$verse", false)
    }

    internal suspend fun fetchPacket(chapter: Int, verse: Int, key: String, translationOnly: Boolean): List<StudyEvidence> {
        val nonce by lazy {
            val rules = callMcp("fetch_grounding_rules", JSONObject())
            val text = rules.optJSONArray("content")?.optJSONObject(0)?.optString("text").orEmpty()
            Regex("<grounding_nonce>([^<]+)</grounding_nonce>").find(text)?.groupValues?.get(1)
                ?: throw StudyException("Quran source grounding rules are unavailable right now.")
        }
        val countKey = StudyCache.key("verses", chapter.toString())
        val count = cache?.get(StudyCache.Kind.SOURCE, countKey)?.toIntOrNull()
            ?: runCatching { callMcp("fetch_quran_metadata", JSONObject().put("surah", chapter)) }.getOrNull()
                ?.optJSONObject("structuredContent")?.optJSONArray("surah")
                ?.optJSONObject(0)?.optInt("verses_count")?.takeIf { it > 0 }
                ?.also { cache?.put(StudyCache.Kind.SOURCE, countKey, it.toString()) }
            ?: throw StudyException("Chapter boundary metadata is unavailable, so nearby context cannot be verified.")
        if (verse > count) throw StudyException("Surah $chapter has only $count verses.")
        val keys = listOfNotNull(if (verse > 1) "$chapter:${verse - 1}" else null, key, if (verse < count) "$chapter:${verse + 1}" else null)
        fun MutableList<StudyEvidence>.addEntries(edition: String, kind: String, entries: JSONArray) {
            for (i in 0 until entries.length()) {
                val entry = entries.getJSONObject(i)
                val verseKey = entry.optString("ayah", entry.optString("range", key))
                val raw = entry.optString("text")
                if (raw.isBlank()) continue
                if (raw.length > StudyLimits.MAX_SOURCE_CHARS) throw StudyException("The $kind source is too long to verify in full. Try a smaller passage.")
                val sourceId = "$kind-$edition-${verseKey.replace(Regex("[^0-9: -]"), "")}".replace(' ', '-')
                add(StudyEvidence(id = sourceId, edition = edition, verseKey = verseKey, kind = kind, text = raw, url = entry.optString("citation_url")))
            }
        }
        fun fetch(tool: String, edition: String, kind: String, ayahs: List<String>): List<StudyEvidence> {
            fun sourceKey(ayah: String) = StudyCache.key(tool, edition, ayah)
            val found = ayahs.associateWith { ayah ->
                cache?.get(StudyCache.Kind.SOURCE, sourceKey(ayah))?.let { runCatching { JSONArray(it) }.getOrNull() }
            }.toMutableMap()
            val missing = ayahs.filter { found[it] == null }
            if (missing.isNotEmpty()) {
                val args = JSONObject().put("ayahs", missing.joinToString(",")).put("editions", edition).put("grounding_nonce", nonce)
                val structured = callMcp(tool, args).optJSONObject("structuredContent")
                    ?: throw StudyException("A required $kind source is missing.")
                if (structured.optJSONObject("pagination")?.optBoolean("has_more") == true)
                    throw StudyException("The $kind source is incomplete; try a smaller passage.")
                val entries = structured.optJSONObject("results")?.optJSONArray(edition)
                    ?: throw StudyException("The $kind edition is unavailable.")
                for (i in 0 until entries.length()) {
                    val entry = entries.getJSONObject(i)
                    if (entry.optString("text").isBlank()) continue
                    val ayah = missing.singleOrNull() ?: entry.optString("ayah")
                    if (ayah in missing) found[ayah] = (found[ayah] ?: JSONArray()).put(entry)
                }
                missing.forEach { ayah -> found[ayah]?.let { cache?.put(StudyCache.Kind.SOURCE, sourceKey(ayah), it.toString()) } }
            }
            return buildList { ayahs.forEach { ayah -> found[ayah]?.let { addEntries(edition, kind, it) } } }
        }
        val packet = try {
            if (translationOnly) fetch("fetch_translation", TRANSLATION_EDITION, "translation", keys)
            else kotlinx.coroutines.coroutineScope {
                awaitAll(
                    async { fetch("fetch_quran", ARABIC_EDITION, "arabic", keys) },
                    async { fetch("fetch_translation", TRANSLATION_EDITION, "translation", keys) },
                    async { fetch("fetch_tafsir", TAFSIR_EDITION, "tafsir", listOf(key)) },
                ).flatten()
            }
        } catch (e: JSONException) {
            throw StudyException("A source returned an unexpected format.")
        }
        val complete = keys.all { expected ->
            packet.any { it.kind == "translation" && it.verseKey == expected } &&
                (translationOnly || packet.any { it.kind == "arabic" && it.verseKey == expected })
        } && (translationOnly || packet.any { it.kind == "tafsir" && (it.verseKey == key || it.verseKey.split('-', ' ', ',').contains(key)) })
        if (!complete) throw StudyException(if (translationOnly) "The English translation could not be retrieved in full."
            else "The verse, its context or the named commentary could not be retrieved in full.")
        return packet
    }

    private fun callMcp(name: String, args: JSONObject): JSONObject {
        val body = JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", "tools/call")
            .put("params", JSONObject().put("name", name).put("arguments", args))
        val result = post(mcpUrl, body, mapOf("Accept" to "application/json, text/event-stream"))
        if (result.optJSONObject("error") != null) throw StudyException("quran.ai reported an error for $name.")
        val content = result.optJSONObject("result") ?: throw StudyException("quran.ai returned no data.")
        if (content.optBoolean("isError")) throw StudyException("quran.ai source unavailable: $name.")
        return content
    }

    // ---- BYOK provider ------------------------------------------------------------------
    /**
     * OCC-RAG is a question-answering model, not an instruction follower: it takes a question and numbered
     * sources in its own token format, reasons, then answers from the sources or abstains. Each section is
     * therefore one question. It reads English only, so Arabic sources are left out.
     */
    // ---- HTTP ---------------------------------------------------------------------------

    internal fun post(url: String, body: JSONObject, headers: Map<String, String>): JSONObject {
        transport?.let { return it(url, body, headers) }
        val host = URL(url).host
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = if (url == mcpUrl) 15_000 else 120_000 // a full walkthrough is written before the first byte arrives
            doOutput = true
            instanceFollowRedirects = false // never forward the key to a redirect target
            setRequestProperty("Content-Type", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            if (status !in 200..299) throw StudyException(httpMessage(host, status))
            val text = connection.inputStream.use { readLimited(it) }
            return parseBody(text)
        } catch (e: StudyException) {
            throw e
        } catch (e: JSONException) {
            throw StudyException("$host returned a response that could not be read.")
        } catch (e: IOException) {
            throw StudyException("Could not reach $host. Check your connection and try again.")
        } finally {
            connection.disconnect()
        }
    }

    private fun httpMessage(host: String, status: Int): String = when (status) {
        400 -> "$host rejected the request (HTTP 400). Check the model name in AI settings."
        401, 403 -> "$host denied access (HTTP $status)."
        404 -> "$host could not find that model or endpoint (HTTP 404)."
        408, 429 -> "$host is rate-limiting requests (HTTP $status). Wait a moment and retry."
        in 500..599 -> "$host is having trouble right now (HTTP $status). Try again later."
        else -> "$host returned HTTP $status."
    }

    internal fun readLimited(stream: InputStream): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val n = stream.read(buffer)
            if (n < 0) break
            total += n
            if (total > StudyLimits.MAX_RESPONSE_BYTES) throw StudyException("A response was too large and was rejected.")
            out.write(buffer, 0, n)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /** MCP servers may answer with plain JSON or a single SSE `data:` event. */
    private fun parseBody(text: String): JSONObject {
        val trimmed = text.trim()
        if (trimmed.startsWith("{")) return JSONObject(trimmed)
        val data = trimmed.lineSequence().map { it.trim() }
            .filter { it.startsWith("data:") }
            .map { it.removePrefix("data:").trim() }
            .lastOrNull { it.startsWith("{") }
            ?: throw JSONException("no JSON payload")
        return JSONObject(data)
    }

    companion object {
        const val ARABIC_EDITION = "ar-indopak-nastaleeq"
        const val TRANSLATION_EDITION = "en-abdel-haleem"
        const val TAFSIR_EDITION = "ar-jalalayn"
    }
}
