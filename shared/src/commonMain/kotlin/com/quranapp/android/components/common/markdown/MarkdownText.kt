package com.quranapp.android.components.common.markdown

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import com.mikepenz.markdown.coil3.Coil3ImageTransformerImpl
import com.mikepenz.markdown.compose.LocalImageWidth
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.ImageWidth
import com.mikepenz.markdown.model.PlaceholderConfig

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    if (markdown.isBlank()) return

    CompositionLocalProvider(LocalImageWidth provides ImageWidth.MAX_WIDTH) {
        Markdown(
            content = markdown,
            imageTransformer = FullWidthCoil3ImageTransformer,
            modifier = modifier.fillMaxWidth(),
        )
    }
}

private object FullWidthCoil3ImageTransformer : ImageTransformer {
    @Composable
    override fun transform(link: String): ImageData? {
        return Coil3ImageTransformerImpl.transform(link).copy(
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth,
        )
    }

    @Composable
    override fun intrinsicSize(painter: Painter): Size {
        return Coil3ImageTransformerImpl.intrinsicSize(painter)
    }

    override fun placeholderConfig(
        link: String,
        density: Density,
        containerSize: Size,
        imageWidth: ImageWidth,
        imageSize: Size,
        imageSizeChanged: ((link: String, Size) -> Unit)?,
    ): PlaceholderConfig {
        return Coil3ImageTransformerImpl.placeholderConfig(
            link = link,
            density = density,
            containerSize = containerSize,
            imageWidth = imageWidth,
            imageSize = imageSize,
            imageSizeChanged = imageSizeChanged,
        )
    }
}
