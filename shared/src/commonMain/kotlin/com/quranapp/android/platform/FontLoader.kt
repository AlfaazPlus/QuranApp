package com.quranapp.android.platform

import androidx.compose.ui.text.font.FontFamily
import okio.Path
import okio.Source
import org.jetbrains.compose.resources.FontResource

expect class PlatformTypeface

inline fun <R> fontSynchronized(lock: Any, block: () -> R): R =
    platformSynchronized(lock, block)

@PublishedApi
internal expect inline fun <R> platformSynchronized(lock: Any, block: () -> R): R

interface FontLoader {
    fun openQuranArabicFont(
        script: String,
        pageNo: Int,
        isDark: Boolean,
    ): Source?

    fun loadTypefaceFromPath(path: Path): PlatformTypeface?

    fun loadTypefaceFromResource(resource: FontResource): PlatformTypeface

    fun openResourceSource(resource: FontResource): Source

    fun toFontFamily(typeface: PlatformTypeface): FontFamily

    fun createFontFamily(resource: FontResource): FontFamily
}
