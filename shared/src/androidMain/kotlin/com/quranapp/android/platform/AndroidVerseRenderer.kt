package com.quranapp.android.platform

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.BidiFormatter
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withScale
import coil3.BitmapImage
import coil3.Image
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.logo_full_dark
import com.quranapp.android.generated.resources.logo_full_light
import com.quranapp.android.generated.resources.noto_nastaliq_urdu_regular
import com.quranapp.android.resources.ComposeResourceFiles
import com.quranapp.android.utils.reader.FontResolver
import com.quranapp.android.utils.reader.atlas.AtlasBitmap
import com.quranapp.android.utils.share.LogoVariant
import com.quranapp.android.utils.share.TemplateHorizontalAlignment
import kotlin.math.max
import kotlin.math.roundToInt

class AndroidVerseBitmap(val bitmap: Bitmap) : VerseBitmap

private class AndroidVerseTextPaint(val paint: TextPaint) : VerseTextPaint

private class AndroidVerseTextLayout(val layout: StaticLayout) : VerseTextLayout {
    override val pixelHeight: Int
        get() = layout.height
}

private class AndroidVerseLogo(val bitmap: Bitmap) : VerseLogo {
    override val pixelWidth: Int
        get() = bitmap.width
    override val pixelHeight: Int
        get() = bitmap.height
}

private class AndroidVerseCanvas : VerseCanvas {
    private var target: Canvas? = null
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val atlasPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val srcRect = Rect()
    private val dstRectF = RectF()
    private var cachedAtlasColor: Int = 0
    private var cachedAtlasFilter: PorterDuffColorFilter? = null

    inline fun withTarget(canvas: Canvas, block: (VerseCanvas) -> Unit) {
        target = canvas
        try {
            block(this)
        } finally {
            target = null
        }
    }

    override fun save() {
        target?.save()
    }

    override fun restore() {
        target?.restore()
    }

    override fun translate(dx: Float, dy: Float) {
        target?.translate(dx, dy)
    }

    override fun clipRect(left: Float, top: Float, right: Float, bottom: Float) {
        target?.clipRect(left, top, right, bottom)
    }

    override fun drawRect(left: Float, top: Float, right: Float, bottom: Float, color: Int) {
        val canvas = target ?: return
        fallbackPaint.color = color
        canvas.drawRect(left, top, right, bottom, fallbackPaint)
    }

    override fun drawBackground(image: Image, dstWidth: Int, dstHeight: Int): Boolean {
        val canvas = target ?: return false
        val bitmap = (image as? BitmapImage)?.bitmap ?: return false
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return false

        computeCenterCropSrcRect(
            srcWidth = bitmap.width,
            srcHeight = bitmap.height,
            dstWidth = dstWidth,
            dstHeight = dstHeight,
            outRect = srcRect,
        )
        dstRectF.set(0f, 0f, dstWidth.toFloat(), dstHeight.toFloat())
        canvas.drawBitmap(bitmap, srcRect, dstRectF, bgPaint)
        return true
    }

    override fun drawTextLayout(layout: VerseTextLayout) {
        val canvas = target ?: return
        (layout as AndroidVerseTextLayout).layout.draw(canvas)
    }

    override fun beginAtlasBlock(color: Int) {
        if (cachedAtlasFilter == null || cachedAtlasColor != color) {
            cachedAtlasColor = color
            cachedAtlasFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        }
        atlasPaint.color = color
        atlasPaint.colorFilter = cachedAtlasFilter
    }

    override fun drawAtlasGlyph(
        texture: AtlasBitmap,
        srcX: Int,
        srcY: Int,
        srcW: Int,
        srcH: Int,
        dstLeft: Float,
        dstTop: Float,
        dstRight: Float,
        dstBottom: Float,
    ) {
        val canvas = target ?: return
        if (texture.isRecycled) return

        srcRect.set(srcX, srcY, srcX + srcW, srcY + srcH)
        dstRectF.set(dstLeft, dstTop, dstRight, dstBottom)
        canvas.drawBitmap(texture, srcRect, dstRectF, atlasPaint)
    }

    override fun drawLogo(
        logo: VerseLogo,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        alpha: Int,
    ) {
        val canvas = target ?: return
        val bitmap = (logo as AndroidVerseLogo).bitmap
        if (bitmap.isRecycled) return

        srcRect.set(0, 0, bitmap.width, bitmap.height)
        dstRectF.set(left, top, right, bottom)
        logoPaint.alpha = alpha
        canvas.drawBitmap(bitmap, srcRect, dstRectF, logoPaint)
    }
}

class AndroidVerseRenderer : VerseRenderer {
    private val logoCacheLock = Any()
    private var cachedDarkLogo: AndroidVerseLogo? = null
    private var cachedLightLogo: AndroidVerseLogo? = null

    override fun createCanvas(): VerseCanvas = AndroidVerseCanvas()

    override fun isRtlText(text: String): Boolean {
        return BidiFormatter.getInstance().isRtl(text)
    }

    override fun createArabicTextPaint(
        script: String,
        pageNo: Int,
        isLightText: Boolean,
        color: Int,
    ): VerseTextPaint {
        val typeface = FontResolver.typeface(
            script = script,
            pageNo = pageNo,
            isDark = isLightText,
        ) ?: Typeface.DEFAULT
        return newTextPaint(typeface, color)
    }

    override fun createUrduTextPaint(color: Int): VerseTextPaint {
        val typeface = ComposeResourceFiles.typeface(Res.font.noto_nastaliq_urdu_regular)
        return newTextPaint(typeface, color)
    }

    override fun createDefaultTextPaint(color: Int): VerseTextPaint {
        return newTextPaint(Typeface.DEFAULT, color)
    }

    private fun newTextPaint(typeface: Typeface, color: Int): VerseTextPaint {
        return AndroidVerseTextPaint(
            TextPaint(
                Paint.ANTI_ALIAS_FLAG or Paint.LINEAR_TEXT_FLAG or Paint.SUBPIXEL_TEXT_FLAG
            ).apply {
                this.typeface = typeface
                this.color = color
            }
        )
    }

    override fun createTextLayout(
        text: String,
        paint: VerseTextPaint,
        fontSizePx: Float,
        lineHeightMultiplier: Float,
        widthPx: Int,
        alignment: TemplateHorizontalAlignment,
        isRtl: Boolean,
        isUrdu: Boolean,
    ): VerseTextLayout {
        val textPaint = (paint as AndroidVerseTextPaint).paint
        textPaint.textSize = max(1f, fontSizePx)

        val fm = textPaint.fontMetrics
        val naturalHeight = (fm.descent - fm.ascent).coerceAtLeast(1f)
        val targetStep = textPaint.textSize * lineHeightMultiplier
        val minAllowedStep = if (isUrdu) {
            naturalHeight * 0.78f
        } else {
            textPaint.textSize * 1.02f
        }
        val effectiveStep = max(targetStep, minAllowedStep)
        val spacingAdd = effectiveStep - naturalHeight

        val staticAlign = when (alignment) {
            TemplateHorizontalAlignment.CENTER -> Layout.Alignment.ALIGN_CENTER
            TemplateHorizontalAlignment.START -> {
                if (isRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
            }

            TemplateHorizontalAlignment.END -> {
                if (isRtl) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_OPPOSITE
            }
        }

        val sl = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, max(1, widthPx))
            .setAlignment(staticAlign)
            .setTextDirection(if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setLineSpacing(spacingAdd, 1f)
            .setIncludePad(false)
            .build()

        return AndroidVerseTextLayout(sl)
    }

    override fun loadLogo(variant: LogoVariant): VerseLogo? {
        synchronized(logoCacheLock) {
            val existing = if (variant == LogoVariant.LIGHT) cachedLightLogo else cachedDarkLogo
            if (existing != null && !existing.bitmap.isRecycled) {
                return existing
            }

            val resource = if (variant == LogoVariant.LIGHT) {
                Res.drawable.logo_full_light
            } else {
                Res.drawable.logo_full_dark
            }

            val decoded = ComposeResourceFiles.drawableBitmap(resource) ?: return null
            val wrapped = AndroidVerseLogo(decoded)

            if (variant == LogoVariant.LIGHT) {
                cachedLightLogo = wrapped
            } else {
                cachedDarkLogo = wrapped
            }

            return wrapped
        }
    }

    override fun clearLogoCache() {
        synchronized(logoCacheLock) {
            cachedDarkLogo = null
            cachedLightLogo = null
        }
    }

    override fun isImageRenderable(image: Image?): Boolean {
        val bitmap = (image as? BitmapImage)?.bitmap ?: return false
        return !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0
    }

    override fun releaseImage(image: Image) {
        (image as? BitmapImage)?.bitmap?.takeIf { !it.isRecycled }?.recycle()
    }

    override fun drawPreview(
        drawScope: DrawScope,
        canvasWidth: Int,
        canvasHeight: Int,
        renderCanvas: VerseCanvas,
        block: (VerseCanvas) -> Unit,
    ) {
        if (drawScope.size.width <= 0f || drawScope.size.height <= 0f) return

        val sx = drawScope.size.width / canvasWidth.toFloat()
        val sy = drawScope.size.height / canvasHeight.toFloat()
        val androidCanvas = renderCanvas as AndroidVerseCanvas

        drawScope.drawIntoCanvas { composeCanvas ->
            composeCanvas.nativeCanvas.withScale(sx, sy) {
                androidCanvas.withTarget(this, block)
            }
        }
    }

    override fun renderToBitmap(
        width: Int,
        height: Int,
        renderCanvas: VerseCanvas,
        block: (VerseCanvas) -> Unit,
    ): VerseBitmap? {
        return try {
            val outBitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)
            (renderCanvas as AndroidVerseCanvas).withTarget(canvas, block)
            AndroidVerseBitmap(outBitmap)
        } catch (_: OutOfMemoryError) {
            null
        }
    }
}

private fun computeCenterCropSrcRect(
    srcWidth: Int,
    srcHeight: Int,
    dstWidth: Int,
    dstHeight: Int,
    outRect: Rect,
) {
    if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) {
        outRect.set(0, 0, max(1, srcWidth), max(1, srcHeight))
        return
    }

    val srcAspect = srcWidth.toFloat() / srcHeight.toFloat()
    val dstAspect = dstWidth.toFloat() / dstHeight.toFloat()

    if (srcAspect > dstAspect) {
        val cropWidth = (srcHeight * dstAspect).roundToInt().coerceIn(1, srcWidth)
        val left = (srcWidth - cropWidth) / 2
        outRect.set(left, 0, left + cropWidth, srcHeight)
    } else {
        val cropHeight = (srcWidth / dstAspect).roundToInt().coerceIn(1, srcHeight)
        val top = (srcHeight - cropHeight) / 2
        outRect.set(0, top, srcWidth, top + cropHeight)
    }
}
