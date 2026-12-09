package com.quranapp.android.platform

import androidx.compose.ui.graphics.drawscope.DrawScope
import coil3.Image
import com.quranapp.android.utils.reader.atlas.AtlasBitmap
import com.quranapp.android.utils.share.LogoVariant
import com.quranapp.android.utils.share.TemplateHorizontalAlignment

interface VerseBitmap

interface VerseTextPaint

interface VerseTextLayout {
    val pixelHeight: Int
}

interface VerseLogo {
    val pixelWidth: Int
    val pixelHeight: Int
}

interface VerseCanvas {
    fun save()

    fun restore()

    fun translate(dx: Float, dy: Float)

    fun clipRect(left: Float, top: Float, right: Float, bottom: Float)

    fun drawRect(left: Float, top: Float, right: Float, bottom: Float, color: Int)

    fun drawBackground(image: Image, dstWidth: Int, dstHeight: Int): Boolean

    fun drawTextLayout(layout: VerseTextLayout)

    fun beginAtlasBlock(color: Int)

    fun drawAtlasGlyph(
        texture: AtlasBitmap,
        srcX: Int,
        srcY: Int,
        srcW: Int,
        srcH: Int,
        dstLeft: Float,
        dstTop: Float,
        dstRight: Float,
        dstBottom: Float,
    )

    fun drawLogo(
        logo: VerseLogo,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        alpha: Int,
    )
}

inline fun VerseCanvas.withSave(block: () -> Unit) {
    save()
    try {
        block()
    } finally {
        restore()
    }
}

interface VerseRenderer {
    fun createCanvas(): VerseCanvas

    fun isRtlText(text: String): Boolean

    fun createArabicTextPaint(
        script: String,
        pageNo: Int,
        isLightText: Boolean,
        color: Int,
    ): VerseTextPaint

    fun createUrduTextPaint(color: Int): VerseTextPaint

    fun createDefaultTextPaint(color: Int): VerseTextPaint

    fun createTextLayout(
        text: String,
        paint: VerseTextPaint,
        fontSizePx: Float,
        lineHeightMultiplier: Float,
        widthPx: Int,
        alignment: TemplateHorizontalAlignment,
        isRtl: Boolean,
        isUrdu: Boolean,
    ): VerseTextLayout

    fun loadLogo(variant: LogoVariant): VerseLogo?

    fun clearLogoCache()

    fun isImageRenderable(image: Image?): Boolean

    fun releaseImage(image: Image) {}

    fun drawPreview(
        drawScope: DrawScope,
        canvasWidth: Int,
        canvasHeight: Int,
        renderCanvas: VerseCanvas,
        block: (VerseCanvas) -> Unit,
    )

    fun renderToBitmap(
        width: Int,
        height: Int,
        renderCanvas: VerseCanvas,
        block: (VerseCanvas) -> Unit,
    ): VerseBitmap?
}
