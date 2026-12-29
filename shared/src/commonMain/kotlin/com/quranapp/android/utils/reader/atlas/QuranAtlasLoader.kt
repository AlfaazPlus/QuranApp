package com.quranapp.android.utils.reader.atlas

import ConcurrentCache
import com.alfaazplus.peacedesign.device.DeviceTier
import com.quranapp.android.db.ExternalQuranDatabase
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.app.AppFiles
import com.quranapp.android.utils.reader.isPrebuiltAtlas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Path

object QuranAtlasLoader {
    private val bundleCache by lazy {
        val maxSize = when (Platform.environment.deviceProfile.tier) {
            DeviceTier.LOW -> 1
            DeviceTier.MEDIUM -> 2
            DeviceTier.HIGH -> 3
        }

        ConcurrentCache<String, QuranAtlasBundle>(maxSize = maxSize)
    }
    private val bundleMutex = Mutex()
    val isImporting = MutableStateFlow(false)

    internal fun decodePlacementsJson(placementsJson: String): List<AtlasGlyphPlacement> {
        return try {
            atlasJson.decodeFromString(atlasPlacementListSerializer, placementsJson)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun fetchShape(
        db: ExternalQuranDatabase,
        bundleKey: String,
        word: String,
        page: Int,
    ): List<AtlasGlyphPlacement>? {
        val entity = db.atlasWordShapeDao().getShape(bundleKey, word, page) ?: return null

        return decodePlacementsJson(entity.placementsJson)
    }

    suspend fun getBundle(
        db: ExternalQuranDatabase,
        bundleKey: String,
    ): QuranAtlasBundle? =
        // Single-flight so LocalQuranAtlasBundle and page builders share one instance.
        // Parallel loads used to install a second twin and clear the first's textures,
        // leaving reserved glyph advance with no ink.
        bundleMutex.withLock {
            withContext(Dispatchers.IO) {
                bundleCache.get(bundleKey)?.let { return@withContext it }

                var ent = db.atlasWordShapeDao().getBundleByKey(bundleKey)

                if (ent == null && bundleKey.isPrebuiltAtlas()) {
                    val assetPath = AtlasManager.getPrebuiltAtlasAssetPath(bundleKey)
                    if (assetPath != null) {
                        val tmpFile = Platform.files.cacheDirectory / "${bundleKey}_atlas_import.zip"

                        try {
                            withContext(Dispatchers.Main) { isImporting.value = true }

                            Platform.assets.copyAssetToFile(assetPath, tmpFile)
                            ent = AtlasManager.importAtlasFromZip(tmpFile, bundleKey, db)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        } finally {
                            AppFiles.delete(tmpFile)
                            withContext(Dispatchers.Main) { isImporting.value = false }
                        }
                    }
                }

                val entity = ent
                if (entity == null) return@withContext null

                try {
                    val meta = atlasJson.decodeFromString<AtlasMetaRoot>(entity.metaJson)
                    val layer = atlasJson.decodeFromString<AtlasLayerJson>(entity.layerJson)

                    val textureFiles = linkedMapOf<Int, Path>()

                    for (t in layer.textures.sortedBy { it.index }) {
                        val imageFile = AtlasManager.atlasTextureFile(bundleKey, t.index)
                        val metadata = AppFiles.metadata(imageFile)

                        if (metadata == null || !metadata.isRegularFile || metadata.size == 0L) {
                            return@withContext null
                        }

                        textureFiles[t.index] = imageFile
                    }

                    if (textureFiles.isEmpty()) {
                        return@withContext null
                    }

                    val bundle = QuranAtlasBundle(
                        db,
                        key = bundleKey,
                        meta = meta,
                        layer = layer,
                        textureStore = QuranAtlasTextureStore(
                            textureFiles,
                        ),
                    )

                    // Release bitmaps for other scripts only — never clear the bundle we
                    // are installing (or a cache-hit of this key).
                    bundleCache.entries().forEach { [key, cached] ->
                        if (key != bundleKey) {
                            cached.clearTextureCache()
                        }
                    }

                    val previous = bundleCache.put(bundleKey, bundle)
                    
                    if (previous != null && previous !== bundle) {
                        previous.clearTextureCache()
                    }

                    bundle
                } catch (e: Exception) {
                    null
                }
            }
        }

    suspend fun dropBundle(bundleKey: String) {
        bundleMutex.withLock {
            bundleCache.remove(bundleKey)?.clearTextureCache()
        }
    }

    suspend fun clearCache() {
        bundleCache.values().forEach { it.clearTextureCache() }
        bundleCache.clear()
    }
}
