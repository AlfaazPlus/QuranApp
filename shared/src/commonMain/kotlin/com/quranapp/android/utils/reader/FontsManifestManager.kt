package com.quranapp.android.utils.reader

import com.quranapp.android.api.ApiClient
import com.quranapp.android.api.JsonHelper
import com.quranapp.android.api.models.fonts.AvailableFontsInfoModel
import com.quranapp.android.api.models.fonts.FontResourceInfo
import com.quranapp.android.api.models.fonts.FontTextSizeSp
import com.quranapp.android.api.models.fonts.FontVariantInfo
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.app.AppFiles
import com.quranapp.android.utils.app.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Path
import kotlin.concurrent.Volatile

object FontsManifestManager {
    private const val DIR_NAME = "fonts"
    private const val MANIFEST_FILENAME = "available_fonts_info.json"
    private const val PREBUILT_ASSET_PATH = "$DIR_NAME/$MANIFEST_FILENAME"

    @Volatile
    private var prebuiltFonts: List<FontResourceInfo> = emptyList()

    @Volatile
    private var cachedManifest: AvailableFontsInfoModel? = null

    @Volatile
    private var cachedById: Map<String, FontResourceInfo> = emptyMap()

    @Volatile
    private var cachedVariantsById: Map<String, FontVariantInfo> = emptyMap()

    private val lock = Mutex()

    private fun manifestFile(): Path = AppFiles.savedFile(DIR_NAME, MANIFEST_FILENAME)

    private fun mergeAndCache(
        prebuilt: List<FontResourceInfo>,
        dynamic: List<FontResourceInfo>,
    ): AvailableFontsInfoModel {
        val byId = LinkedHashMap<String, FontResourceInfo>(prebuilt.size + dynamic.size)
        val variantsById = LinkedHashMap<String, FontVariantInfo>()

        for (font in prebuilt) {
            byId[font.id] = font
            for (variant in font.variants) {
                variantsById[variant.id] = variant
            }
        }

        for (font in dynamic) {
            val existing = byId[font.id]
            val resolved = if (existing?.prebuilt == true) {
                preservePrebuiltAtlasScales(existing, font.withPrebuilt(true))
            } else {
                if (existing != null && font.version < existing.version) continue
                font
            }

            byId[resolved.id] = resolved
            for (variant in resolved.variants) {
                variantsById[variant.id] = variant
            }
        }

        val merged = AvailableFontsInfoModel(fonts = byId.values.toList())
        prebuiltFonts = prebuilt
        cachedById = byId
        cachedVariantsById = variantsById
        cachedManifest = merged
        return merged
    }

    fun getCachedFontInfo(scriptId: String): FontResourceInfo? = cachedById[scriptId]

    fun cachedFonts(): List<FontResourceInfo> = cachedManifest?.fonts.orEmpty()

    fun availableScripts(): Map<String, List<String>> {
        val fonts = cachedManifest?.fonts ?: return emptyMap()
        return fonts.associate { font ->
            font.id to font.variants.map { it.id }
        }
    }

    fun hasDarkTheme(scriptId: String): Boolean =
        cachedById[scriptId]?.hasDarkTheme() == true

    fun supportsTajweed(scriptId: String): Boolean =
        cachedById[scriptId]?.tajweed == true

    fun preferredScale(scriptId: String): Int? =
        cachedById[scriptId]?.preferredScale(Platform.environment.density)

    fun pageCount(scriptId: String): Int =
        cachedById[scriptId]?.pageCount() ?: 604

    fun isPageTtf(scriptId: String): Boolean =
        cachedById[scriptId] is FontResourceInfo.PageTtf

    fun isAtlas(scriptId: String): Boolean {
        cachedById[scriptId]?.let { return it is FontResourceInfo.Atlas }
        return scriptId == QuranScripts.UTHMANI
    }

    fun isPrebuilt(scriptId: String): Boolean =
        cachedById[scriptId]?.prebuilt ?: (scriptId == QuranScripts.UTHMANI)

    fun wordScriptId(scriptId: String): String {
        var current = scriptId
        var visited: HashSet<String>? = null

        while (true) {
            val parent = cachedById[current]?.parent?.takeIf { it.isNotBlank() && it != current }
                ?: return current

            val seen = visited ?: HashSet<String>(4).also {
                it += current
                visited = it
            }

            if (!seen.add(parent)) return current
            current = parent
        }
    }

    fun ruledPage(scriptId: String): Boolean =
        cachedById[scriptId]?.ruledPage == true

    fun textSizeSp(scriptId: String): FontTextSizeSp? =
        cachedById[scriptId]?.textSizeSp

    fun packSizeKb(scriptId: String): Pair<Int, Int> =
        cachedById[scriptId]?.packSizeKb() ?: (0 to 0)

    fun hasDarkPreview(scriptId: String): Boolean =
        cachedById[scriptId]?.hasDarkPreview() == true

    fun previewUrl(scriptId: String, isDark: Boolean): String? =
        cachedById[scriptId]?.previewUrl(isDark)

    fun localPreviewPath(scriptId: String, isDark: Boolean): String =
        if (isDark && hasDarkPreview(scriptId)) {
            "files/fonts/previews/${scriptId}_dark.webp"
        } else {
            "files/fonts/previews/$scriptId.webp"
        }

    fun localizedName(scriptId: String): String =
        cachedById[scriptId]?.localizedName() ?: scriptId

    fun localizedVariantName(variantId: String): String =
        cachedVariantsById[variantId]?.localizedName() ?: variantId

    suspend fun getAvailable(forceRefresh: Boolean = false): AvailableFontsInfoModel? {
        val inMemory = cachedManifest
        if (!forceRefresh && inMemory != null) return inMemory

        return lock.withLock {
            val recheck = cachedManifest
            if (!forceRefresh && recheck != null) return@withLock recheck

            val bundled = prebuiltFonts.ifEmpty { loadPrebuilt() }
            val localDynamic = loadLocal()

            if (!forceRefresh) {
                return@withLock mergeAndCache(bundled, localDynamic?.fonts.orEmpty())
            }

            val networkDynamic = loadNetwork()
            if (networkDynamic != null) {
                return@withLock mergeAndCache(bundled, networkDynamic.fonts)
            }

            cachedManifest ?: mergeAndCache(bundled, localDynamic?.fonts.orEmpty())
        }
    }

    suspend fun getFontInfo(
        scriptId: String,
        forceRefresh: Boolean = false,
    ): FontResourceInfo? =
        getAvailable(forceRefresh)?.fonts?.firstOrNull { it.id == scriptId }

    private suspend fun loadPrebuilt(): List<FontResourceInfo> = withContext(Dispatchers.IO) {
        val raw = Platform.assets.readAssetTextOrNull(PREBUILT_ASSET_PATH)
            ?: return@withContext emptyList()

        return@withContext try {
            JsonHelper.json.decodeFromString<AvailableFontsInfoModel>(raw).fonts
        } catch (e: Exception) {
            Logger.saveError(e, "FontsManifestManager.loadPrebuilt")
            emptyList()
        }
    }

    private suspend fun loadLocal(): AvailableFontsInfoModel? = withContext(Dispatchers.IO) {
        val file = manifestFile()
        if (!AppFiles.exists(file) || AppFiles.size(file) <= 0L) return@withContext null

        return@withContext try {
            JsonHelper.json.decodeFromString<AvailableFontsInfoModel>(AppFiles.readText(file))
        } catch (e: Exception) {
            Logger.saveError(e, "FontsManifestManager.loadLocal")
            null
        }
    }

    private suspend fun loadNetwork(): AvailableFontsInfoModel? = withContext(Dispatchers.IO) {
        val manifest = try {
            ApiClient.getAvailableFontsInfo()
        } catch (e: Exception) {
            Logger.saveError(e, "FontsManifestManager.loadNetwork")
            return@withContext null
        }

        try {
            AppFiles.writeText(manifestFile(), JsonHelper.json.encodeToString(manifest))
        } catch (e: Exception) {
            Logger.saveError(e, "FontsManifestManager.loadNetwork.save")
        }
        manifest
    }

    private fun preservePrebuiltAtlasScales(
        bundled: FontResourceInfo,
        incoming: FontResourceInfo,
    ): FontResourceInfo {
        if (bundled !is FontResourceInfo.Atlas || incoming !is FontResourceInfo.Atlas) {
            return incoming
        }

        if (incoming.bundle.scales.isNotEmpty() || bundled.bundle.scales.isEmpty()) {
            return incoming
        }

        return incoming.copy(bundle = incoming.bundle.copy(scales = bundled.bundle.scales))
    }
}
