package com.quranapp.android.utils.reader

import androidx.compose.runtime.Composable
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.preview_uthmani_hafs
import com.quranapp.android.generated.resources.uthmanic_hafs
import com.quranapp.android.utils.app.AppFiles
import com.quranapp.android.utils.miscellenous.toFormatted
import okio.FileSystem
import okio.Path
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.FontResource

object QuranScriptUtils {
    private const val FONTS_DIR_NAME = "script_fonts"
    private const val SCRIPTS_DIR_NAME = "scripts"

    fun fontDir(): Path = AppFiles.savedDir(FONTS_DIR_NAME)

    fun kfqpcFontDir(scriptSlug: String, create: Boolean = true): Path =
        AppFiles.savedDir(FONTS_DIR_NAME, scriptSlug, create = create)

    fun scriptFile(scriptKey: String, createDirs: Boolean = true): Path {
        return AppFiles.savedFile(SCRIPTS_DIR_NAME, "$scriptKey.json", createDirs = createDirs)
    }

    const val KEY_SCRIPT = "key.script"

    const val SCRIPT_UTHMANI = QuranScripts.UTHMANI
    const val SCRIPT_DEFAULT = QuranScripts.DEFAULT

    fun availableScripts(): Map<String, List<String>> =
        FontsManifestManager.availableScripts()

    fun validatePreferredScript(scriptCode: String): String = QuranScripts.coerce(scriptCode)

    data class DownloadedFontsInfo(
        val totalFonts: Int,
        val downloaded: Int,
        val remaining: Int
    )

    /**
     * Get the summary of the KFQPC font download.
     */
    fun getKFQPCFontDownloadedCount(kfqpcScriptSlug: String): DownloadedFontsInfo {
        val totalPages = FontsManifestManager.pageCount(kfqpcScriptSlug)
        val kfqpcScriptFontDir = kfqpcFontDir(kfqpcScriptSlug, create = false)
        if (!AppFiles.exists(kfqpcScriptFontDir)) {
            return DownloadedFontsInfo(totalPages, 0, totalPages)
        }

        val present = BooleanArray(totalPages + 1)
        var downloaded = 0

        for (file in FileSystem.SYSTEM.listOrNull(kfqpcScriptFontDir).orEmpty()) {
            val pageNo = file.name.kfqpcFontPageNo() ?: continue
            if (pageNo !in 1..totalPages || present[pageNo] || !file.hasBytes()) continue

            present[pageNo] = true
            downloaded++
        }

        return DownloadedFontsInfo(totalPages, downloaded, totalPages - downloaded)
    }
}

fun String.isKFQPCScript(): Boolean = FontsManifestManager.isPageTtf(this)

fun String.isQuranAtlasScript(): Boolean = FontsManifestManager.isAtlas(this)

fun String.isPrebuiltAtlas(): Boolean = FontsManifestManager.isPrebuilt(this)

suspend fun String.isScriptReady(): Boolean {
    val registry = DatabaseProvider.getScriptRegistry()

    if (isPrebuiltAtlas()) {
        return registry.hasWords(this) && registry.hasAnyMap(this)
    }

    if (isQuranAtlasScript()) {
        val hasBundle = DatabaseProvider.getExternalQuranDatabase()
            .atlasWordShapeDao()
            .hasBundle(this)
        return hasBundle && registry.hasWords(this) && registry.hasAnyMap(this)
    }

    if (isKFQPCScript()) {
        return QuranScriptUtils.getKFQPCFontDownloadedCount(this).remaining == 0 &&
            registry.hasWords(this) &&
            registry.hasAnyMap(this)
    }

    return FontsManifestManager.getCachedFontInfo(this) != null
}

/**
 * When true, page mode draws a thin frame around the mushaf text block and horizontal rules between
 * lines.
 */
fun String.mushafShowsRuledPageDecoration(): Boolean = FontsManifestManager.ruledPage(this)

@Composable
fun String.getQuranScriptName(): String = FontsManifestManager.localizedName(this)

fun String.getQuranScriptVerseTextSizeSmallSp(): Float =
    FontsManifestManager.textSizeSp(this)?.small ?: 23f

fun String.getQuranScriptVerseTextSizeMediumSp(): Float =
    FontsManifestManager.textSizeSp(this)?.medium ?: 28f

fun String.getQuranScriptFontRes(isDark: Boolean): FontResource {
    return Res.font.uthmanic_hafs
}

fun String.getQuranScriptPreview(isDark: Boolean): DrawableResource? = when (this) {
    QuranScriptUtils.SCRIPT_UTHMANI -> Res.drawable.preview_uthmani_hafs
    else -> null
}

/**
 * In KBs
 * Download size -> Uncompressed size
 */
fun String.getQuranScriptFontPackSizeMb(): Pair<Int, Int> =
    FontsManifestManager.packSizeKb(this)

fun String.getQuranScriptFontHasDark(): Boolean =
    FontsManifestManager.hasDarkTheme(this)

fun String.layoutScriptId(variant: String?): String {
    val variantId = variant?.takeIf { it.isNotBlank() } ?: return this
    return "$this:$variantId"
}

@Composable
fun String.getQuranScriptVariantName(): String =
    FontsManifestManager.localizedVariantName(this)

fun Int.toKFQPCFontFilename(isDark: Boolean): String {
    val format = if (isDark) "qpc_page_%03d_dark.ttf" else "qpc_page_%03d.ttf"
    return format.toFormatted(this)
}

internal fun String.kfqpcFontPageNo(): Int? {
    if (!startsWith(KFQPC_FONT_PREFIX)) return null

    var index = KFQPC_FONT_PREFIX.length
    var pageNo = 0
    var digits = 0

    while (index < length && this[index].isDigit()) {
        pageNo = pageNo * 10 + (this[index] - '0')
        digits++
        index++
    }

    if (digits == 0) return null

    val suffixLength = length - index
    return pageNo.takeIf {
        (suffixLength == 4 && regionMatches(index, ".ttf", 0, 4, ignoreCase = true)) ||
            (suffixLength == 9 && regionMatches(index, "_dark.ttf", 0, 9, ignoreCase = true))
    }
}

private const val KFQPC_FONT_PREFIX = "qpc_page_"

/**
 * For backward compatibility with old KFQPC font filenames.
 */
fun Int.toKFQPCFontFilenameOld(): String {
    return "qpc_page_%03d.TTF".toFormatted(this)
}

private fun Path?.hasBytes(): Boolean {
    if (this == null) return false
    val size = FileSystem.SYSTEM.metadataOrNull(this)?.size ?: return false
    return size > 0L
}

data class QuranScript(
    val scriptCode: String,
    var variant: String?
) {
    fun layoutId(): String = scriptCode.layoutScriptId(variant)

    companion object {
        fun fromRawValues(
            script: String,
            variant: String?
        ): QuranScript {
            return QuranScript(
                script,
                variant?.takeIf { it.isNotBlank() },
            )
        }
    }
}
