package com.quranapp.android.utils.reader

import androidx.room3.withWriteTransaction
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.db.quran.ScriptRegistry
import com.quranapp.android.utils.app.AppFiles
import com.quranapp.android.utils.reader.atlas.AtlasManager
import com.quranapp.android.utils.reader.atlas.QuranAtlasLoader
import okio.FileSystem

data class ScriptCleanupItem(
    val scriptKey: String,
    val fontCount: Int,
)

object ScriptStorageCleanup {
    suspend fun listRemovable(): List<ScriptCleanupItem> {
        FontsManifestManager.getAvailable()
        val registry = DatabaseProvider.getScriptRegistry()
        val items = ArrayList<ScriptCleanupItem>()

        val assetCounts = runtimeAssetCounts()
        val installed = installedScriptIds(assetCounts)
        val neededWordOwners = installed.mapTo(HashSet()) { FontsManifestManager.wordScriptId(it) }
        val neededMapScripts = neededMapScriptIds(registry, installed)

        for (font in FontsManifestManager.cachedFonts()) {
            if (font.prebuilt) continue

            val fontCount = assetCounts[font.id] ?: 0
            if (fontCount > 0 || hasOrphanedTables(registry, font.id, neededWordOwners, neededMapScripts)) {
                items += ScriptCleanupItem(font.id, fontCount)
            }
        }

        return items
    }

    fun fileBytes(scriptIds: Collection<String>): Long {
        if (scriptIds.isEmpty()) return 0L

        var total = 0L
        val atlasFiles = FileSystem.SYSTEM.listOrNull(AppFiles.savedDir("atlas", create = false)).orEmpty()

        for (scriptId in scriptIds) {
            total += AppFiles.size(QuranScriptUtils.scriptFile(scriptId, createDirs = false))

            if (scriptId.isQuranAtlasScript()) {
                val texturePrefix = "${scriptId}_tex"
                for (file in atlasFiles) {
                    if (file.name == "$scriptId.png" || file.name.startsWith(texturePrefix)) {
                        total += AppFiles.size(file)
                    }
                }
            } else if (scriptId.isKFQPCScript()) {
                total += AppFiles.treeSize(QuranScriptUtils.kfqpcFontDir(scriptId, create = false))
            }
        }

        return total
    }

    suspend fun delete(scriptId: String) {
        if (scriptId.isPrebuiltAtlas()) return

        AppFiles.delete(QuranScriptUtils.scriptFile(scriptId, createDirs = false))

        if (scriptId.isQuranAtlasScript()) {
            deleteAtlas(scriptId)
        } else {
            AppFiles.deleteRecursively(QuranScriptUtils.kfqpcFontDir(scriptId, create = false))
            FontResolver.dropKfqpcFonts(scriptId)
        }

        FontVersionManager.clearInstalledVersion(scriptId)
        deleteUnusedTables()
    }

    private suspend fun deleteAtlas(scriptId: String) {
        QuranAtlasLoader.dropBundle(scriptId)
        AtlasManager.deleteBundleAtlasImages(scriptId)

        val dao = DatabaseProvider.getExternalQuranDatabase().atlasWordShapeDao()
        DatabaseProvider.getExternalQuranDatabase().withWriteTransaction {
            dao.deleteShapesForBundle(scriptId)
            dao.deleteBundle(scriptId)
        }
    }

    private suspend fun deleteUnusedTables() {
        val registry = DatabaseProvider.getScriptRegistry()
        val db = DatabaseProvider.getExternalQuranDatabase()
        val installed = installedScriptIds(runtimeAssetCounts())
        val neededWordOwners = installed.mapTo(HashSet()) { FontsManifestManager.wordScriptId(it) }
        val neededMapScripts = neededMapScriptIds(registry, installed)

        db.withWriteTransaction {
            for (row in db.scriptKeyDao().getAll()) {
                if (row.variant.isEmpty() &&
                    row.scriptId == FontsManifestManager.wordScriptId(row.scriptId) &&
                    row.scriptId !in neededWordOwners
                ) {
                    db.ayahWordDao().deleteWords(row.scriptKey)
                }

                if (row.scriptId !in neededMapScripts) {
                    db.mushafDao().deleteMap(row.scriptKey)
                }
            }
        }

        registry.invalidateLookupCaches()
    }

    private suspend fun neededMapScriptIds(
        registry: ScriptRegistry,
        installed: Set<String>,
    ): Set<String> {
        val needed = installed.toMutableSet()

        for (scriptId in installed) {
            if (registry.hasExactMap(scriptId)) continue

            val variants = FontsManifestManager.getCachedFontInfo(scriptId)?.variants.orEmpty()
            if (variants.any { registry.hasExactMap(scriptId, it.id) }) continue

            val parentId = FontsManifestManager.wordScriptId(scriptId)
            if (parentId != scriptId) needed += parentId
        }

        return needed
    }

    private suspend fun installedScriptIds(assetCounts: Map<String, Int>): Set<String> {
        val installed = LinkedHashSet<String>()

        for (font in FontsManifestManager.cachedFonts()) {
            if (font.prebuilt || (assetCounts[font.id] ?: 0) > 0) {
                installed += font.id
            }
        }

        return installed
    }

    private suspend fun runtimeAssetCounts(): Map<String, Int> {
        val counts = HashMap<String, Int>()

        for (font in FontsManifestManager.cachedFonts()) {
            if (font.prebuilt) continue
            counts[font.id] = runtimeAssetCount(font.id)
        }

        return counts
    }

    private suspend fun runtimeAssetCount(scriptId: String): Int {
        if (scriptId.isQuranAtlasScript()) {
            val hasBundle = DatabaseProvider.getExternalQuranDatabase()
                .atlasWordShapeDao()
                .hasBundle(scriptId)
            return if (hasBundle) 1 else 0
        }

        if (scriptId.isKFQPCScript()) {
            return QuranScriptUtils.getKFQPCFontDownloadedCount(scriptId).downloaded
        }

        return 0
    }

    private suspend fun hasOrphanedTables(
        registry: ScriptRegistry,
        scriptId: String,
        neededWordOwners: Set<String>,
        neededMapScripts: Set<String>,
    ): Boolean {
        if (scriptId !in neededMapScripts) {
            if (registry.hasExactMap(scriptId)) return true

            val variants = FontsManifestManager.getCachedFontInfo(scriptId)?.variants.orEmpty()
            if (variants.any { registry.hasExactMap(scriptId, it.id) }) return true
        }

        return FontsManifestManager.wordScriptId(scriptId) == scriptId &&
            scriptId !in neededWordOwners &&
            registry.hasWords(scriptId)
    }
}
