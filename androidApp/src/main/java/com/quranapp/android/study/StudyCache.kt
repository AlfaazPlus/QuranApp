package com.quranapp.android.study

import android.content.Context
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale

/**
 * Answers and source excerpts kept on this phone, so the same question never costs a second request.
 *
 * Entries do not expire. The least recently used are removed once [maxBytes] is passed.
 * File names are hashes, and no entry ever contains an API key.
 */
internal class StudyCache(private val dir: File, private val maxBytes: Long = 30L * 1024 * 1024) {
    enum class Kind(val prefix: String) { ANSWER("a-"), SOURCE("s-") }

    private fun file(kind: Kind, key: String) = File(dir, kind.prefix + key)

    fun has(kind: Kind, key: String) = file(kind, key).isFile

    @Synchronized
    fun get(kind: Kind, key: String): String? {
        val file = file(kind, key)
        if (!file.isFile) return null
        return try {
            file.readText().also { file.setLastModified(System.currentTimeMillis()) }
        } catch (_: IOException) {
            null
        }
    }

    /** A full disk must never cost the reader an answer, so failures are ignored. */
    @Synchronized
    fun put(kind: Kind, key: String, value: String) {
        try {
            dir.mkdirs()
            val target = file(kind, key)
            // Written beside the target first, so a crash cannot leave half an answer behind.
            val draft = File(dir, "draft").apply { writeText(value) }
            target.delete()
            draft.renameTo(target)
            trim()
        } catch (_: IOException) {
        }
    }

    @Synchronized
    fun clear() { dir.listFiles()?.forEach { it.delete() } }

    fun answers(): Int = dir.listFiles()?.count { it.name.startsWith(Kind.ANSWER.prefix) } ?: 0

    private fun trim() {
        val files = dir.listFiles().orEmpty()
        var total = files.sumOf { it.length() }
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= maxBytes) return
            total -= file.length()
            file.delete()
        }
    }

    companion object {
        /** Not backed up: a large cache would use up the app's backup allowance and block saved progress. */
        fun open(context: Context) = StudyCache(File(context.applicationContext.noBackupFilesDir, "study_cache"))

        /** Lengths are included so that ("ab", "c") and ("a", "bc") stay different. */
        fun key(vararg parts: String): String = MessageDigest.getInstance("SHA-256")
            .digest(parts.joinToString("") { "${it.length}:$it" }.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(Locale.ROOT, it) }

        /** "What does this mean?" and "what does  this mean" are the same question. */
        fun sameQuestion(text: String) = text.trim().lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ").trimEnd('?', '!', '.', '؟', '।', ' ')
    }
}
