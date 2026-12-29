package com.quranapp.android.db.quran

import androidx.room3.withWriteTransaction
import com.quranapp.android.db.ExternalQuranDatabase
import com.quranapp.android.db.entities.quran.AyahWordEntity
import com.quranapp.android.db.entities.quran.MushafLineType
import com.quranapp.android.db.entities.quran.MushafMapEntity
import com.quranapp.android.utils.reader.FontsManifestManager
import okio.Source
import okio.buffer

data class MapTarget(
    val scriptId: String,
    val variant: String = "",
)

object ScriptDataImporter {
    const val AYAH_WORDS_TSV = "ayah_words.tsv"
    const val MUSHAF_MAP_TSV = "mushaf_map.tsv"
    private const val INSERT_CHUNK = 1_000

    fun isScriptTableEntry(baseName: String): Boolean =
        baseName == AYAH_WORDS_TSV || baseName == MUSHAF_MAP_TSV

    fun archiveHasRequiredScriptTables(
        entryPaths: Iterable<String>,
        scriptId: String,
        requireWords: Boolean = true,
        requireMap: Boolean = true,
    ): Boolean {
        val paths = entryPaths.map { it.trimStart('/').replace('\\', '/') }

        if (requireWords && paths.none { it == AYAH_WORDS_TSV || it.endsWith("/$AYAH_WORDS_TSV") }) {
            return false
        }

        if (!requireMap) return true

        val variants = FontsManifestManager.getCachedFontInfo(scriptId)?.variants.orEmpty()
        if (variants.isEmpty()) {
            return paths.any { it == MUSHAF_MAP_TSV || it.endsWith("/$MUSHAF_MAP_TSV") }
        }

        return variants.all { variant ->
            val suffix = "${variant.id}/$MUSHAF_MAP_TSV"
            paths.any { it == suffix || it.endsWith("/$suffix") }
        }
    }

    /**
     * Replaces `ayah_words` for [scriptId] from `ayah_id\tword_index\ttext`.
     * Must run inside a write transaction, or via [importWordsReplacing].
     */
    suspend fun replaceWordsFromTsv(
        input: Source,
        scriptId: String,
        db: ExternalQuranDatabase,
        registry: ScriptRegistry,
    ) {
        val scriptKey = registry.wordKey(scriptId, create = true) ?: return
        val wordDao = db.ayahWordDao()
        wordDao.deleteWords(scriptKey)

        val rows = ArrayList<AyahWordEntity>(INSERT_CHUNK)

        suspend fun flush() {
            if (rows.isEmpty()) return
            wordDao.insertWords(rows)
            rows.clear()
        }

        input.buffer().use { source ->
            var firstLine = true

            while (true) {
                val line = source.readUtf8Line() ?: break
                if (line.isEmpty()) continue

                if (firstLine) {
                    firstLine = false
                    if (line.startsWith("ayah_id\t")) continue
                }

                val firstTab = line.indexOf('\t')
                if (firstTab <= 0) continue

                val secondTab = line.indexOf('\t', firstTab + 1)
                if (secondTab <= firstTab + 1) continue

                val ayahId = parseInt(line, 0, firstTab) ?: continue
                val wordIndex = parseInt(line, firstTab + 1, secondTab) ?: continue

                rows += AyahWordEntity(
                    scriptKey = scriptKey,
                    ayahId = ayahId,
                    wordIndex = wordIndex,
                    text = line.substring(secondTab + 1),
                )

                if (rows.size >= INSERT_CHUNK) flush()
            }
        }

        flush()
        registry.invalidateWordPresence()
    }

    /**
     * Replaces `mushaf_map` rows from:
     * `page_number\tline_number\tline_type\tis_centered\tstart_ayah_id\tstart_word_index\tend_ayah_id\tend_word_index\tsurah_no`
     * or the same columns prefixed with `script_id` / `variant`.
     *
     * Rows without an id column are stored under [defaultTarget].
     */
    suspend fun replaceMapFromTsv(
        input: Source,
        packScriptId: String,
        db: ExternalQuranDatabase,
        registry: ScriptRegistry,
        defaultTarget: MapTarget = MapTarget(packScriptId),
    ) {
        val dao = db.mushafDao()
        val cleared = HashSet<Int>()
        val batch = ArrayList<MushafMapEntity>(INSERT_CHUNK)
        val fields = TabWalker()
        var idColumn: IdColumn? = null
        var lastTarget: MapTarget? = null
        var lastMushafId = 0

        suspend fun flush() {
            if (batch.isEmpty()) return
            dao.insertMapRows(batch)
            batch.clear()
        }

        input.buffer().use { source ->
            var firstLine = true

            while (true) {
                val line = source.readUtf8Line() ?: break
                if (line.isEmpty()) continue

                if (firstLine) {
                    firstLine = false
                    when {
                        line.startsWith("script_id\t") -> {
                            idColumn = IdColumn.SCRIPT
                            continue
                        }

                        line.startsWith("variant\t") -> {
                            idColumn = IdColumn.VARIANT
                            continue
                        }

                        line.startsWith("page_number\t") -> {
                            idColumn = IdColumn.NONE
                            continue
                        }
                    }
                }

                fields.reset(line)
                if (idColumn == null) {
                    idColumn = when {
                        fields.count >= 10 && parseInt(line, 0, fields.firstEnd) == null ->
                            IdColumn.SCRIPT
                        else -> IdColumn.NONE
                    }
                }

                val target: MapTarget
                when (idColumn) {
                    IdColumn.SCRIPT, IdColumn.VARIANT -> {
                        if (fields.count < 10) continue
                        target = canonicalMapTarget(packScriptId, line.substring(0, fields.firstEnd))
                        fields.skip(1)
                    }

                    IdColumn.NONE -> {
                        if (fields.count < 9) continue
                        target = defaultTarget
                    }
                }

                if (!fields.next()) continue
                val pageNumber = parseInt(line, fields.start, fields.end) ?: continue
                if (!fields.next()) continue
                val lineNumber = parseInt(line, fields.start, fields.end) ?: continue
                if (!fields.next()) continue
                val lineType = parseLineType(line, fields.start, fields.end) ?: continue
                if (!fields.next()) continue
                val isCentered = isCentered(line, fields.start, fields.end)

                val mushafId = if (target == lastTarget) {
                    lastMushafId
                } else {
                    registry.ensureMushafId(target.scriptId, target.variant) ?: continue
                }
                lastTarget = target
                lastMushafId = mushafId

                if (cleared.add(mushafId)) {
                    flush()
                    dao.deleteMap(mushafId)
                }

                batch += MushafMapEntity(
                    mushafId = mushafId,
                    pageNumber = pageNumber,
                    lineNumber = lineNumber,
                    lineType = lineType,
                    isCentered = isCentered,
                    startAyahId = fields.nextNullableInt(line),
                    startWordIndex = fields.nextNullableInt(line),
                    endAyahId = fields.nextNullableInt(line),
                    endWordIndex = fields.nextNullableInt(line),
                    surahNo = fields.nextNullableInt(line),
                )

                if (batch.size >= INSERT_CHUNK) flush()
            }
        }

        flush()
        registry.invalidateMushafCache()
    }

    suspend fun importWordsReplacing(
        input: Source,
        scriptId: String,
        db: ExternalQuranDatabase,
        registry: ScriptRegistry,
    ) {
        db.withWriteTransaction { replaceWordsFromTsv(input, scriptId, db, registry) }
    }

    suspend fun importMapReplacing(
        input: Source,
        packScriptId: String,
        db: ExternalQuranDatabase,
        registry: ScriptRegistry,
        defaultTarget: MapTarget = MapTarget(packScriptId),
    ) {
        db.withWriteTransaction {
            replaceMapFromTsv(input, packScriptId, db, registry, defaultTarget)
        }
    }

    fun canonicalMapTarget(packScriptId: String, rawId: String): MapTarget {
        val raw = rawId.trim()
        if (raw.isEmpty() || raw == packScriptId) return MapTarget(packScriptId)

        val variants = FontsManifestManager.getCachedFontInfo(packScriptId)?.variants
        if (variants?.any { it.id == raw } == true) {
            return MapTarget(packScriptId, raw)
        }

        val colon = raw.indexOf(':')
        if (colon > 0) {
            return MapTarget(raw.substring(0, colon), raw.substring(colon + 1))
        }

        return MapTarget(raw)
    }

    fun defaultMapTarget(packScriptId: String, entryPath: String): MapTarget {
        val normalized = entryPath.trimStart('/').replace('\\', '/')
        val slash = normalized.lastIndexOf('/')
        if (slash <= 0) return MapTarget(packScriptId)

        val parent = normalized.substring(0, slash).substringAfterLast('/')
        if (parent.isEmpty() || parent == packScriptId) return MapTarget(packScriptId)

        return canonicalMapTarget(packScriptId, parent)
    }

    private enum class IdColumn { NONE, SCRIPT, VARIANT }

    private class TabWalker {
        var count: Int = 0
            private set
        var firstEnd: Int = 0
            private set
        var start: Int = 0
            private set
        var end: Int = 0
            private set
        private var line: String = ""
        private var pos = 0

        fun reset(line: String) {
            this.line = line
            count = tabFieldCount(line)
            val tab = line.indexOf('\t')
            firstEnd = if (tab < 0) line.length else tab
            start = 0
            end = 0
            pos = 0
        }

        fun skip(fields: Int) {
            repeat(fields) { next() }
        }

        fun next(): Boolean {
            if (pos > line.length) return false

            start = pos
            val tab = line.indexOf('\t', pos)
            if (tab < 0) {
                end = line.length
                pos = line.length + 1
            } else {
                end = tab
                pos = tab + 1
            }
            return true
        }

        fun nextNullableInt(line: String): Int? {
            if (!next()) return null
            if (start == end) return null
            if (end - start == 4 && line.regionMatches(start, "NULL", 0, 4, ignoreCase = true)) {
                return null
            }
            return parseInt(line, start, end)
        }
    }

    private fun parseLineType(line: String, start: Int, end: Int): MushafLineType? {
        return when (end - start) {
            4 -> if (line.regionMatches(start, "ayah", 0, 4)) MushafLineType.ayah else null
            9 -> if (line.regionMatches(start, "basmallah", 0, 9)) MushafLineType.basmallah else null
            10 -> if (line.regionMatches(start, "surah_name", 0, 10)) MushafLineType.surah_name else null
            else -> null
        }
    }

    private fun tabFieldCount(line: String): Int {
        var count = 1
        for (ch in line) {
            if (ch == '\t') count++
        }
        return count
    }

    private fun isCentered(line: String, start: Int, end: Int): Boolean {
        if (end - start == 1 && line[start] == '1') return true
        return end - start == 4 && line.regionMatches(start, "true", 0, 4, ignoreCase = true)
    }

    private fun parseInt(line: String, start: Int, end: Int): Int? {
        if (start >= end) return null

        var index = start
        var sign = 1
        if (line[index] == '-') {
            sign = -1
            index++
            if (index >= end) return null
        }

        var value = 0
        while (index < end) {
            val digit = line[index] - '0'
            if (digit !in 0..9) return null
            value = value * 10 + digit
            index++
        }

        return value * sign
    }
}
