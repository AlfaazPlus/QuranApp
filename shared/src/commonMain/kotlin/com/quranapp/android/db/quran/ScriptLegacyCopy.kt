package com.quranapp.android.db.quran

import androidx.room3.withWriteTransaction
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import com.quranapp.android.db.ExternalQuranDatabase
import com.quranapp.android.db.QURAN_DATABASE_NAME
import com.quranapp.android.db.entities.quran.AyahWordEntity
import com.quranapp.android.db.entities.quran.MushafLineType
import com.quranapp.android.db.entities.quran.MushafMapEntity
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.app.AppFiles
import com.quranapp.android.utils.reader.FontsManifestManager

/**
 * Copies legacy `ayah_words` / `mushaf_map` from the on-disk `quranapp` database
 * into [ExternalQuranDatabase] before that file is replaced.
 *
 * Existing external rows are left untouched so a re-run never overwrites a
 * later download. A failed copy leaves the old file so the next launch can retry.
 */
class ScriptLegacyCopy(
    private val externalDb: ExternalQuranDatabase,
    private val registry: ScriptRegistry,
    private val driver: BundledSQLiteDriver = BundledSQLiteDriver(),
) {

    suspend fun copyIfPresent() {
        val file = Platform.files.databaseDirectory / QURAN_DATABASE_NAME
        if (!AppFiles.exists(file)) return

        val connection = driver.open(
            fileName = file.toString(),
            flags = SQLITE_OPEN_READONLY,
        )

        try {
            copyWords(connection)
            copyMaps(connection)
        } finally {
            connection.close()
        }
    }

    private suspend fun copyWords(connection: SQLiteConnection) {
        if (!tableExists(connection, "ayah_words") || !tableExists(connection, "scripts")) {
            return
        }

        val scriptIdsByLegacyId = readWordScriptIds(connection)
        if (scriptIdsByLegacyId.isEmpty()) return

        for ((legacyId, scriptId) in scriptIdsByLegacyId) {
            if (registry.hasWords(scriptId)) continue
            copyScriptWords(connection, legacyId, scriptId)
        }
    }

    private suspend fun copyMaps(connection: SQLiteConnection) {
        if (!tableExists(connection, "mushafs") || !tableExists(connection, "mushaf_map")) {
            return
        }

        val rows = ArrayList<Pair<Int, String>>()
        connection.prepare(
            "SELECT mushaf_id, mushaf_code FROM mushafs ORDER BY mushaf_id"
        ).use { statement ->
            while (statement.step()) {
                rows.add(statement.getInt(0) to statement.getText(1))
            }
        }

        val claimedCodes = rows.mapTo(HashSet(rows.size)) { it.second }
        val legacyScriptCodes = if (tableExists(connection, "scripts")) {
            readLegacyScriptCodes(connection)
        } else {
            emptySet()
        }

        for ((legacyId, mushafCode) in rows) {
            for (target in legacyMapTargets(mushafCode, claimedCodes, legacyScriptCodes)) {
                if (registry.hasExactMap(target.scriptId, target.variant)) continue
                copyMushafMap(connection, legacyId, target)
            }

            // Old IndoPak with a blank variant used the 16-line map.
            val defaultTarget = legacyDefaultMapTarget(mushafCode) ?: continue
            if (registry.hasExactMap(defaultTarget.scriptId, defaultTarget.variant)) continue
            copyMushafMap(connection, legacyId, defaultTarget)
        }

        registry.invalidateMushafCache()
    }

    private suspend fun copyScriptWords(
        connection: SQLiteConnection,
        legacyScriptId: Int,
        scriptId: String,
    ) {
        val scriptKey = registry.wordKey(scriptId, create = true) ?: return
        val dao = externalDb.ayahWordDao()
        val batch = ArrayList<AyahWordEntity>(INSERT_CHUNK)

        externalDb.withWriteTransaction {
            connection.prepare(
                """
                SELECT ayah_id, word_index, text
                FROM ayah_words
                WHERE script_id = ?
                ORDER BY ayah_id, word_index
                """.trimIndent()
            ).use { statement ->
                statement.bindInt(1, legacyScriptId)

                while (statement.step()) {
                    batch.add(
                        AyahWordEntity(
                            scriptKey = scriptKey,
                            ayahId = statement.getInt(0),
                            wordIndex = statement.getInt(1),
                            text = statement.getText(2),
                        )
                    )

                    if (batch.size >= INSERT_CHUNK) {
                        dao.insertWords(batch)
                        batch.clear()
                    }
                }
            }

            if (batch.isNotEmpty()) {
                dao.insertWords(batch)
                batch.clear()
            }
        }

        registry.invalidateWordPresence()
    }

    private suspend fun copyMushafMap(
        connection: SQLiteConnection,
        legacyMushafId: Int,
        target: MapTarget,
    ) {
        val mushafId = registry.ensureMushafId(target.scriptId, target.variant) ?: return
        val dao = externalDb.mushafDao()
        val batch = ArrayList<MushafMapEntity>(INSERT_CHUNK)

        externalDb.withWriteTransaction {
            connection.prepare(
                """
                SELECT page_number, line_number, line_type, is_centered,
                       start_ayah_id, start_word_index, end_ayah_id, end_word_index, surah_no
                FROM mushaf_map
                WHERE mushaf_id = ?
                ORDER BY page_number, line_number
                """.trimIndent()
            ).use { statement ->
                statement.bindInt(1, legacyMushafId)

                while (statement.step()) {
                    val lineType = parseLineType(statement.getText(2)) ?: continue

                    batch.add(
                        MushafMapEntity(
                            mushafId = mushafId,
                            pageNumber = statement.getInt(0),
                            lineNumber = statement.getInt(1),
                            lineType = lineType,
                            isCentered = statement.getInt(3) != 0,
                            startAyahId = if (statement.isNull(4)) null else statement.getInt(4),
                            startWordIndex = if (statement.isNull(5)) null else statement.getInt(5),
                            endAyahId = if (statement.isNull(6)) null else statement.getInt(6),
                            endWordIndex = if (statement.isNull(7)) null else statement.getInt(7),
                            surahNo = if (statement.isNull(8)) null else statement.getInt(8),
                        )
                    )

                    if (batch.size >= INSERT_CHUNK) {
                        dao.insertMapRows(batch)
                        batch.clear()
                    }
                }
            }

            if (batch.isNotEmpty()) {
                dao.insertMapRows(batch)
                batch.clear()
            }
        }
    }

    private fun readLegacyScriptCodes(connection: SQLiteConnection): Set<String> {
        val codes = LinkedHashSet<String>()
        connection.prepare("SELECT code FROM scripts").use { statement ->
            while (statement.step()) {
                statement.getText(0).takeIf { it.isNotBlank() }?.let(codes::add)
            }
        }
        return codes
    }

    private fun readWordScriptIds(connection: SQLiteConnection): Map<Int, String> {
        val out = LinkedHashMap<Int, String>()

        val sql = if (hasColumn(connection, "scripts", "parent")) {
            """
            SELECT s.script_id, COALESCE(p.code, s.code)
            FROM scripts s
            LEFT JOIN scripts p ON p.script_id = s.parent
            """.trimIndent()
        } else {
            "SELECT script_id, code FROM scripts"
        }

        connection.prepare(sql).use { statement ->
            while (statement.step()) {
                out[statement.getInt(0)] = statement.getText(1)
            }
        }

        return out
    }

    private fun hasColumn(
        connection: SQLiteConnection,
        table: String,
        column: String,
    ): Boolean {
        connection.prepare("PRAGMA table_info(`$table`)").use { statement ->
            while (statement.step()) {
                if (statement.getText(1) == column) return true
            }
        }
        return false
    }

    private fun tableExists(connection: SQLiteConnection, name: String): Boolean {
        connection.prepare(
            """
            SELECT 1
            FROM sqlite_master
            WHERE type = 'table' AND name = ?
            LIMIT 1
            """.trimIndent()
        ).use { statement ->
            statement.bindText(1, name)
            return statement.step()
        }
    }

    private fun parseLineType(value: String): MushafLineType? =
        when (value) {
            "surah_name" -> MushafLineType.surah_name
            "ayah" -> MushafLineType.ayah
            "basmallah" -> MushafLineType.basmallah
            else -> null
        }

    private fun legacyMapTargets(
        mushafCode: String,
        claimedCodes: Set<String>,
        legacyScriptCodes: Set<String>,
    ): List<MapTarget> {
        if (mushafCode.isBlank()) return emptyList()

        val fonts = FontsManifestManager.cachedFonts()

        fonts.firstOrNull { it.id == mushafCode }?.let {
            return listOf(MapTarget(it.id))
        }

        fonts.firstOrNull { font -> font.variants.any { it.id == mushafCode } }?.let {
            return listOf(MapTarget(it.id, mushafCode))
        }

        val stem = mushafCode.substringBeforeLast('_')
        if (stem.isNotEmpty() && stem != mushafCode) {
            fonts.firstOrNull { font ->
                font.variants.any { it.id.startsWith("${stem}_") }
            }?.let {
                return listOf(MapTarget(it.id, mushafCode))
            }
        }

        if (fonts.isNotEmpty()) {
            return fonts
                .filter { it.variants.isEmpty() && it.id !in claimedCodes }
                .map { MapTarget(it.id) }
        }

        if (mushafCode in legacyScriptCodes) {
            return listOf(MapTarget(mushafCode))
        }

        return emptyList()
    }

    private fun legacyDefaultMapTarget(mushafCode: String): MapTarget? =
        if (mushafCode == LEGACY_INDOPAK_DEFAULT_MAP) {
            MapTarget(LEGACY_INDOPAK_SCRIPT)
        } else {
            null
        }

    private companion object {
        private const val INSERT_CHUNK = 1_000
        private const val LEGACY_INDOPAK_SCRIPT = "dk_indopak"
        private const val LEGACY_INDOPAK_DEFAULT_MAP = "indopak_16"
    }
}
