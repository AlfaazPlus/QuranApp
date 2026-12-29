package com.quranapp.android.utils.reader

import androidx.compose.ui.text.font.FontFamily
import com.alfaazplus.peacedesign.device.DeviceTier
import com.quranapp.android.platform.Platform
import com.quranapp.android.platform.PlatformTypeface
import com.quranapp.android.platform.fontSynchronized
import okio.FileSystem
import okio.Path
import okio.Source

object FontResolver {
    private data class ScriptFontKey(
        val script: String,
        val isDark: Boolean,
    )

    private data class KfqpcFontKey(
        val script: String,
        val pageNo: Int,
        val isDark: Boolean,
    )

    private data class ResolvedFont(
        val typeface: PlatformTypeface?,
        val fontFamily: FontFamily,
    )

    private val scriptLock = Any()
    private val scriptFontCache = HashMap<ScriptFontKey, ResolvedFont>()

    private val kfqpcLock = Any()
    private val kfqpcFontCacheSize: Int by lazy {
        when (Platform.environment.deviceProfile.tier) {
            DeviceTier.LOW -> 12
            DeviceTier.MEDIUM -> 24
            DeviceTier.HIGH -> 48
        }
    }
    private val kfqpcFontCache by lazy {
        LinkedHashMap<KfqpcFontKey, ResolvedFont>(
            kfqpcFontCacheSize,
            0.75f,
        )
    }

    /**
     * Opens a font stream for WebView `@font-face` interception.
     * Atlas scripts use raster images in WebView instead — returns null.
     */
    fun openQuranArabicFont(
        script: String,
        pageNo: Int,
        isDark: Boolean,
    ): Source? {
        if (script.isQuranAtlasScript()) return null

        if (script.isKFQPCScript()) {
            val path = resolveKfqpcFontPath(script, pageNo, isDark) ?: return null
            return try {
                FileSystem.SYSTEM.source(path)
            } catch (_: Exception) {
                null
            }
        }

        return Platform.fonts.openResourceSource(script.getQuranScriptFontRes(isDark))
    }

    fun typeface(
        script: String,
        pageNo: Int,
        isDark: Boolean,
    ): PlatformTypeface? {
        return resolve(script, pageNo, isDark)?.typeface
    }

    fun fontFamily(
        script: String,
        pageNo: Int,
        isDark: Boolean,
    ): FontFamily {
        return resolve(script, pageNo, isDark)?.fontFamily ?: FontFamily.Default
    }

    fun prefetch(script: String, pages: List<Int>, isDark: Boolean) {
        if (script.isQuranAtlasScript()) return

        if (!script.isKFQPCScript()) {
            resolveScriptFont(ScriptFontKey(script, isDark))
            return
        }

        pages
            .distinct()
            .take(kfqpcFontCacheSize)
            .forEach { pageNo ->
                resolveKfqpcFont(KfqpcFontKey(script, pageNo, isDark))
            }
    }

    private fun resolve(
        script: String,
        pageNo: Int,
        isDark: Boolean,
    ): ResolvedFont? {
        if (script.isQuranAtlasScript()) return null

        return if (script.isKFQPCScript()) {
            resolveKfqpcFont(KfqpcFontKey(script, pageNo, isDark))
        } else {
            resolveScriptFont(ScriptFontKey(script, isDark))
        }
    }

    private fun resolveScriptFont(key: ScriptFontKey): ResolvedFont {
        fontSynchronized(scriptLock) {
            scriptFontCache[key]?.let { return it }
        }

        val resource = key.script.getQuranScriptFontRes(key.isDark)
        val loaded = ResolvedFont(
            typeface = Platform.fonts.loadTypefaceFromResource(resource),
            fontFamily = Platform.fonts.createFontFamily(resource),
        )

        return fontSynchronized(scriptLock) {
            scriptFontCache[key] ?: loaded.also { scriptFontCache[key] = it }
        }
    }

    fun dropKfqpcFonts(script: String) {
        fontSynchronized(kfqpcLock) {
            kfqpcFontCache.keys.removeAll { it.script == script }
        }
    }

    private fun resolveKfqpcFont(key: KfqpcFontKey): ResolvedFont {
        fontSynchronized(kfqpcLock) {
            kfqpcFontCache[key]?.let { existing ->
                // Touch for LRU order
                kfqpcFontCache.remove(key)
                kfqpcFontCache[key] = existing
                return existing
            }
        }

        val typeface = resolveKfqpcFontPath(key.script, key.pageNo, key.isDark)
            ?.let(Platform.fonts::loadTypefaceFromPath)
        val loaded = ResolvedFont(
            typeface = typeface,
            fontFamily = typeface?.let(Platform.fonts::toFontFamily) ?: FontFamily.Default,
        )

        return fontSynchronized(kfqpcLock) {
            kfqpcFontCache[key]?.let { existing ->
                kfqpcFontCache.remove(key)
                kfqpcFontCache[key] = existing
                return existing
            }

            if (kfqpcFontCache.size >= kfqpcFontCacheSize) {
                val eldestKey = kfqpcFontCache.keys.firstOrNull()
                if (eldestKey != null) {
                    kfqpcFontCache.remove(eldestKey)
                }
            }
            kfqpcFontCache[key] = loaded
            loaded
        }
    }

    private fun resolveKfqpcFontPath(
        script: String,
        pageNo: Int,
        isDark: Boolean,
    ): Path? {
        return try {
            val fs = FileSystem.SYSTEM
            val fontsDir = QuranScriptUtils.kfqpcFontDir(script)
            val useDark = isDark && script.getQuranScriptFontHasDark()
            val primary = fontsDir / pageNo.toKFQPCFontFilename(useDark)
            val fallback = if (useDark) fontsDir / pageNo.toKFQPCFontFilename(false) else null
            val oldFile = fontsDir / pageNo.toKFQPCFontFilenameOld()

            when {
                primary.isNonEmptyFile(fs) -> primary
                fallback != null && fallback.isNonEmptyFile(fs) -> fallback
                oldFile.isNonEmptyFile(fs) -> oldFile
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun Path.isNonEmptyFile(fs: FileSystem): Boolean {
        val meta = fs.metadataOrNull(this) ?: return false
        return meta.isRegularFile && (meta.size ?: 0L) > 0L
    }
}
