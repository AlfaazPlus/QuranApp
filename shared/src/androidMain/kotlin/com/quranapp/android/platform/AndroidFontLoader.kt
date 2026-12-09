package com.quranapp.android.platform

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.quranapp.android.resources.ComposeResourceFiles
import com.quranapp.android.utils.reader.FontResolver
import okio.Path
import okio.Source
import org.jetbrains.compose.resources.FontResource

actual typealias PlatformTypeface = Typeface

@PublishedApi
internal actual inline fun <R> platformSynchronized(lock: Any, block: () -> R): R =
    synchronized(lock, block)

class AndroidFontLoader : FontLoader {
    override fun openQuranArabicFont(
        script: String,
        pageNo: Int,
        isDark: Boolean,
    ): Source? = FontResolver.openQuranArabicFont(script, pageNo, isDark)

    override fun loadTypefaceFromPath(path: Path): PlatformTypeface? {
        return try {
            Typeface.createFromFile(path.toFile())
        } catch (_: Exception) {
            null
        }
    }

    override fun loadTypefaceFromResource(resource: FontResource): PlatformTypeface {
        return ComposeResourceFiles.typeface(resource)
    }

    override fun openResourceSource(resource: FontResource): Source {
        return ComposeResourceFiles.fontSource(resource)
    }

    override fun toFontFamily(typeface: PlatformTypeface): FontFamily {
        return FontFamily(typeface)
    }

    override fun createFontFamily(resource: FontResource): FontFamily {
        return FontFamily(
            Font(
                ComposeResourceFiles.fontFile(resource),
                weight = FontWeight.Normal,
            ),
        )
    }
}
