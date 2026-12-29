package com.quranapp.android.utils.share

import com.alfaazplus.peacedesign.device.DeviceTier

import androidx.compose.ui.graphics.drawscope.DrawScope
import coil3.Image
import com.quranapp.android.db.entities.quran.AyahWordEntity
import com.quranapp.android.models.Translation
import com.quranapp.android.platform.Platform
import com.quranapp.android.platform.VerseBitmap
import com.quranapp.android.platform.VerseCanvas
import com.quranapp.android.platform.VerseLogo
import com.quranapp.android.platform.VerseTextLayout
import com.quranapp.android.platform.VerseTextPaint
import com.quranapp.android.platform.withSave
import com.quranapp.android.utils.miscellenous.isRtlLanguageCode
import com.quranapp.android.utils.reader.FontsManifestManager
import com.quranapp.android.utils.reader.RichTextPart
import com.quranapp.android.utils.reader.TranslUtils
import com.quranapp.android.utils.reader.atlas.AtlasGlyphJson
import com.quranapp.android.utils.reader.atlas.AtlasGlyphPlacement
import com.quranapp.android.utils.reader.atlas.QuranAtlasBundle
import com.quranapp.android.utils.reader.atlas.getForWord
import com.quranapp.android.utils.reader.isQuranAtlasScript
import com.quranapp.android.utils.reader.parseTranslationText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private const val ATLAS_WORD_GAP_FRACTION = 0.20f
private val MULTI_SPACE_REGEX = Regex("[ \\t]{2,}")

data class VerseRenderInput(
    val template: VerseTemplate,
    val arabicWords: List<AyahWordEntity>,
    val pageNo: Int,
    val scriptCode: String,
    val atlasBundle: QuranAtlasBundle?,
    val atlasPlacements: Map<Int, List<AtlasGlyphPlacement>>,
    val translationText: String,
    val translationSlug: String,
    val referenceText: String,
    val showArabic: Boolean,
    val showTranslation: Boolean,
    val showReference: Boolean,
    val showLogo: Boolean,
)

private class UnitAtlasGlyph(
    val unitX: Float,
    val unitYRelBaseline: Float,
    val unitW: Float,
    val unitH: Float,
    val glyph: AtlasGlyphJson,
)

private class UnitAtlasWord(
    val unitWidth: Float,
    val unitMinRelY: Float,
    val unitMaxRelY: Float,
    val glyphs: List<UnitAtlasGlyph>,
)

private class UnitAtlasVerse(
    val bundle: QuranAtlasBundle,
    val unitAscent: Float,
    val unitDescent: Float,
    val words: List<UnitAtlasWord>,
)

private class CachedTextLayout(
    private val text: String,
    private val paint: VerseTextPaint,
    private val alignment: TemplateHorizontalAlignment,
    private val isRtl: Boolean,
    private val isUrdu: Boolean,
) {
    private var lastFontSizePx = -1f
    private var lastLineHeightMult = -1f
    private var lastWidthPx = -1
    private var lastLayout: VerseTextLayout? = null

    fun layout(
        fontSizePx: Float,
        lineHeightMultiplier: Float,
        widthPx: Int,
    ): VerseTextLayout {
        val clampedWidth = widthPx.coerceAtLeast(1)
        val cached = lastLayout
        if (cached != null &&
            lastFontSizePx == fontSizePx &&
            lastLineHeightMult == lineHeightMultiplier &&
            lastWidthPx == clampedWidth
        ) {
            return cached
        }

        val built = Platform.verseRenderer.createTextLayout(
            text = text,
            paint = paint,
            fontSizePx = fontSizePx,
            lineHeightMultiplier = lineHeightMultiplier,
            widthPx = clampedWidth,
            alignment = alignment,
            isRtl = isRtl,
            isUrdu = isUrdu,
        )
        lastFontSizePx = fontSizePx
        lastLineHeightMult = lineHeightMultiplier
        lastWidthPx = clampedWidth
        lastLayout = built
        return built
    }
}

internal sealed interface PreparedFlowBlock {
    val topY: Float

    class Text(
        override val topY: Float,
        val leftX: Float,
        val layout: VerseTextLayout,
    ) : PreparedFlowBlock

    class AtlasArabic(
        override val topY: Float,
        val bundle: QuranAtlasBundle,
        val color: Int,
        val glyphs: Array<AtlasGlyphJson>,
        val dstCoords: FloatArray, // 4 floats per glyph: left, top, right, bottom
    ) : PreparedFlowBlock
}

internal class PreparedFreeRef(
    val leftX: Float,
    val topY: Float,
    val layout: VerseTextLayout,
)

internal class PreparedLogo(
    val bitmap: VerseLogo,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val alpha: Int,
)

class PreparedVerseScene internal constructor(
    val templateId: String,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val fitResult: VerseFitResult,
    val fallbackBgColor: Int,
    internal val flowBlocks: List<PreparedFlowBlock>,
    internal val freeRef: PreparedFreeRef?,
    internal val logo: PreparedLogo?,
) {
    private val renderCanvas = Platform.verseRenderer.createCanvas()

    fun drawPreview(
        drawScope: DrawScope,
        background: Image?,
    ) {
        Platform.verseRenderer.drawPreview(
            drawScope = drawScope,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            renderCanvas = renderCanvas,
        ) { canvas ->
            draw(
                canvas = canvas,
                background = background,
                allowBlockingTextureLoad = false,
            )
        }
    }

    internal fun renderToBitmap(background: Image): VerseBitmap? =
        Platform.verseRenderer.renderToBitmap(canvasWidth, canvasHeight, renderCanvas) { canvas ->
            draw(canvas = canvas, background = background, allowBlockingTextureLoad = true)
        }

    private fun draw(
        canvas: VerseCanvas,
        background: Image?,
        allowBlockingTextureLoad: Boolean,
    ) {
        // 1. Background (object-fit: cover)
        if (background == null || !canvas.drawBackground(background, canvasWidth, canvasHeight)) {
            canvas.drawRect(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat(), fallbackBgColor)
        }

        // 2. Safe-area flow column
        if (flowBlocks.isNotEmpty()) {
            canvas.withSave {
                if (fitResult.stage == VerseFitStage.REJECTED) {
                    canvas.clipRect(
                        fitResult.safeLeftPx,
                        fitResult.safeTopPx,
                        fitResult.safeLeftPx + fitResult.safeWidthPx,
                        fitResult.safeTopPx + fitResult.safeHeightPx,
                    )
                }

                for (block in flowBlocks) {
                    when (block) {
                        is PreparedFlowBlock.Text -> {
                            canvas.withSave {
                                canvas.translate(block.leftX, block.topY)
                                canvas.drawTextLayout(block.layout)
                            }
                        }

                        is PreparedFlowBlock.AtlasArabic -> {
                            drawAtlasBlock(canvas, block, allowBlockingTextureLoad)
                        }
                    }
                }
            }
        }

        // 3. Free reference
        if (freeRef != null) {
            canvas.withSave {
                canvas.translate(freeRef.leftX, freeRef.topY)
                canvas.drawTextLayout(freeRef.layout)
            }
        }

        // 4. Logo
        if (logo != null && logo.alpha > 0) {
            canvas.drawLogo(
                logo = logo.bitmap,
                left = logo.left,
                top = logo.top,
                right = logo.right,
                bottom = logo.bottom,
                alpha = logo.alpha,
            )
        }
    }

    private fun drawAtlasBlock(
        canvas: VerseCanvas,
        block: PreparedFlowBlock.AtlasArabic,
        allowBlockingTextureLoad: Boolean,
    ) {
        canvas.beginAtlasBlock(block.color)

        val glyphs = block.glyphs
        val coords = block.dstCoords

        for (i in glyphs.indices) {
            val g = glyphs[i]
            val texture = if (allowBlockingTextureLoad) {
                block.bundle.androidTextureForGlyph(g)
            } else {
                block.bundle.cachedAndroidTextureForGlyph(g)
            } ?: continue

            if (texture.isRecycled() || g.w <= 0 || g.h <= 0 || g.x < 0 || g.y < 0 ||
                g.x + g.w > texture.getWidth() || g.y + g.h > texture.getHeight()
            ) {
                continue
            }

            val base = i * 4
            canvas.drawAtlasGlyph(
                texture = texture,
                srcX = g.x,
                srcY = g.y,
                srcW = g.w,
                srcH = g.h,
                dstLeft = coords[base],
                dstTop = coords[base + 1] + block.topY,
                dstRight = coords[base + 2],
                dstBottom = coords[base + 3] + block.topY,
            )
        }
    }
}

object VerseTemplateRenderer {
    private const val STANDARD_EXPORT_WIDTH = 1440
    private const val STANDARD_MAX_HEIGHT = 2400
    private const val PREVIEW_WIDTH = 720
    private const val PREVIEW_WIDTH_LOW_RAM = 480
    private const val PREVIEW_WIDTH_MIN = 280

    fun clearLogoCache() {
        Platform.verseRenderer.clearLogoCache()
    }

    fun isRenderableImage(image: Image?): Boolean = Platform.verseRenderer.isImageRenderable(image)

    fun scriptFactorsFor(scriptCode: String): ScriptFactors {
        val medium = FontsManifestManager.textSizeSp(scriptCode)?.medium ?: 28f
        val sizeFactor = medium / 28f
        
        val lineHeightFactor = when {
            FontsManifestManager.ruledPage(scriptCode) -> 1.06f
            medium < 28f -> 1.22f
            else -> 1f
        }

        return ScriptFactors(sizeFactor, lineHeightFactor)
    }

    fun cleanTranslationText(translation: Translation?): String {
        if (translation == null || translation.text.isBlank()) return ""

        val parts = parseTranslationText(translation.text, translation.bookSlug)
        val sb = StringBuilder(translation.text.length)

        for (part in parts) {
            when (part) {
                is RichTextPart.Plain -> sb.append(part.text)
                is RichTextPart.QuranRef -> Unit
                is RichTextPart.FootnoteRef -> Unit
            }
        }

        return sb.toString().replace(MULTI_SPACE_REGEX, " ").trim()
    }

    fun previewWidthCap(): Int {
        return when (Platform.environment.deviceProfile.tier) {
            DeviceTier.LOW -> PREVIEW_WIDTH_LOW_RAM
            DeviceTier.MEDIUM -> PREVIEW_WIDTH
            DeviceTier.HIGH -> PREVIEW_WIDTH
        }
    }

    fun computeExportDimensions(
        layout: VerseTemplateLayout,
    ): Pair<Int, Int> {
        return computeCanvasDimensions(layout, STANDARD_EXPORT_WIDTH, STANDARD_MAX_HEIGHT)
    }

    fun computePreviewDimensions(
        layout: VerseTemplateLayout,
        targetWidthPx: Int,
    ): Pair<Int, Int> {
        val width = targetWidthPx.coerceIn(PREVIEW_WIDTH_MIN, previewWidthCap())
        val maxHeight = (width / 0.25f).roundToInt()
        return computeCanvasDimensions(layout, width, maxHeight)
    }

    private fun computeCanvasDimensions(
        layout: VerseTemplateLayout,
        baseWidth: Int,
        maxHeight: Int,
    ): Pair<Int, Int> {
        val aspect = layout.aspectRatio.coerceIn(0.25f, 4f)
        val rawHeight = (baseWidth / aspect).roundToInt().coerceAtLeast(1)

        return if (rawHeight <= maxHeight) {
            baseWidth to rawHeight
        } else {
            val scaledWidth = (maxHeight * aspect).roundToInt().coerceAtLeast(1)
            scaledWidth to maxHeight
        }
    }

    suspend fun prepareScene(
        input: VerseRenderInput,
        canvasSize: Pair<Int, Int>? = null,
    ): PreparedVerseScene = withContext(Dispatchers.Default) {
        val layout = input.template.layout
        val [canvasWidth, canvasHeight] = canvasSize ?: computeExportDimensions(layout)

        val arabicPlainText = if (input.showArabic && input.arabicWords.isNotEmpty()) {
            input.arabicWords.joinToString(" ") { it.text }.trim()
        } else {
            ""
        }

        val unitAtlas = if (
            input.showArabic &&
            input.arabicWords.isNotEmpty() &&
            input.scriptCode.isQuranAtlasScript() &&
            input.atlasBundle != null
        ) {
            buildUnitAtlasVerse(
                bundle = input.atlasBundle,
                words = input.arabicWords,
                placementsByWord = input.atlasPlacements,
            )
        } else {
            null
        }

        val hasArabic = input.showArabic && (unitAtlas != null || arabicPlainText.isNotEmpty())
        val trimmedTranslation = if (input.showTranslation) input.translationText.trim() else ""
        val hasTranslation = trimmedTranslation.isNotEmpty()
        val trimmedReference = if (input.showReference) input.referenceText.trim() else ""
        val hasReference = trimmedReference.isNotEmpty()

        val isArabicLightText = relativeLuminance(layout.arabic.color) > 0.5f

        val arabicSlot = if (hasArabic && unitAtlas == null) {
            CachedTextLayout(
                text = arabicPlainText,
                paint = Platform.verseRenderer.createArabicTextPaint(
                    script = input.scriptCode,
                    pageNo = input.pageNo,
                    isLightText = isArabicLightText,
                    color = layout.arabic.color,
                ),
                alignment = layout.alignment,
                isRtl = true,
                isUrdu = false,
            )
        } else {
            null
        }

        val isUrduTranslation = hasTranslation && TranslUtils.isUrdu(input.translationSlug)
        val isRtlTranslation = hasTranslation && (
            input.translationSlug.isRtlLanguageCode() ||
                Platform.verseRenderer.isRtlText(trimmedTranslation)
            )
        val translationSlot = if (hasTranslation) {
            CachedTextLayout(
                text = trimmedTranslation,
                paint = if (isUrduTranslation) {
                    Platform.verseRenderer.createUrduTextPaint(layout.translation.color)
                } else {
                    Platform.verseRenderer.createDefaultTextPaint(layout.translation.color)
                },
                alignment = layout.alignment,
                isRtl = isRtlTranslation,
                isUrdu = isUrduTranslation,
            )
        } else {
            null
        }

        val isRtlReference = hasReference && Platform.verseRenderer.isRtlText(trimmedReference)
        val referencePaint = if (hasReference) {
            Platform.verseRenderer.createDefaultTextPaint(layout.reference.color)
        } else {
            null
        }
        val referenceFlowSlot = if (referencePaint != null) {
            CachedTextLayout(
                text = trimmedReference,
                paint = referencePaint,
                alignment = layout.alignment,
                isRtl = isRtlReference,
                isUrdu = false,
            )
        } else {
            null
        }
        val referenceFreeSlot = if (referencePaint != null) {
            CachedTextLayout(
                text = trimmedReference,
                paint = referencePaint,
                alignment = TemplateHorizontalAlignment.CENTER,
                isRtl = isRtlReference,
                isUrdu = false,
            )
        } else {
            null
        }

        val flowMeasurer = VerseBlockMeasurer { kind, fontSizePx, lineHeightMult, maxWidthPx ->
            val widthInt = maxWidthPx.roundToInt().coerceAtLeast(1)
            when (kind) {
                FlowBlockKind.ARABIC -> {
                    if (unitAtlas != null) {
                        measureUnitAtlasHeight(
                            atlas = unitAtlas,
                            fontSizePx = fontSizePx,
                            lineHeightMultiplier = lineHeightMult,
                            maxWidthPx = maxWidthPx,
                        )
                    } else {
                        arabicSlot?.layout(fontSizePx, lineHeightMult, widthInt)
                            ?.pixelHeight?.toFloat() ?: 0f
                    }
                }

                FlowBlockKind.TRANSLATION -> {
                    translationSlot?.layout(fontSizePx, lineHeightMult, widthInt)
                        ?.pixelHeight?.toFloat() ?: 0f
                }

                FlowBlockKind.REFERENCE -> {
                    referenceFlowSlot?.layout(fontSizePx, lineHeightMult, widthInt)
                        ?.pixelHeight?.toFloat() ?: 0f
                }
            }
        }

        val freeRefEps = max(0.5f, canvasHeight * 0.0005f)
        val freeRefMeasurer =
            FreeReferenceMeasurer { fontSizePx, lineHeightMult, boxWidthPx, boxHeightPx ->
                val slot = referenceFreeSlot ?: return@FreeReferenceMeasurer true
                val tl = slot.layout(
                    fontSizePx = fontSizePx,
                    lineHeightMultiplier = lineHeightMult,
                    widthPx = boxWidthPx.roundToInt().coerceAtLeast(1),
                )
                tl.pixelHeight <= boxHeightPx + freeRefEps
            }

        val fitResult = VerseTemplateFitSolver.solve(
            layout = layout,
            canvasWidth = canvasWidth.toFloat(),
            canvasHeight = canvasHeight.toFloat(),
            hasArabic = hasArabic,
            hasTranslation = hasTranslation,
            hasReference = hasReference,
            scriptFactors = scriptFactorsFor(input.scriptCode),
            flowMeasurer = flowMeasurer,
            freeRefMeasurer = freeRefMeasurer,
        )

        val columnStartY = when {
            fitResult.stage == VerseFitStage.REJECTED -> fitResult.safeTopPx
            layout.verticalAlignment == TemplateVerticalAlignment.TOP -> fitResult.safeTopPx
            layout.verticalAlignment == TemplateVerticalAlignment.BOTTOM -> {
                fitResult.safeTopPx + fitResult.safeHeightPx - fitResult.totalFlowHeightPx
            }

            else -> {
                fitResult.safeTopPx + (fitResult.safeHeightPx - fitResult.totalFlowHeightPx) * 0.5f
            }
        }

        val preparedFlow = ArrayList<PreparedFlowBlock>(fitResult.flowBlocks.size)
        var cursorY = columnStartY
        val safeWidthInt = fitResult.safeWidthPx.roundToInt().coerceAtLeast(1)

        for (solved in fitResult.flowBlocks) {
            cursorY += solved.gapBeforePx

            val prepared: PreparedFlowBlock? = when (solved.kind) {
                FlowBlockKind.ARABIC -> {
                    if (unitAtlas != null) {
                        buildPreparedAtlasBlock(
                            atlas = unitAtlas,
                            topY = cursorY,
                            safeLeftPx = fitResult.safeLeftPx,
                            safeWidthPx = fitResult.safeWidthPx,
                            alignment = layout.alignment,
                            fontSizePx = solved.fontSizePx,
                            lineHeightMultiplier = solved.lineHeightMultiplier,
                            color = layout.arabic.color,
                        )
                    } else {
                        arabicSlot?.layout(
                            fontSizePx = solved.fontSizePx,
                            lineHeightMultiplier = solved.lineHeightMultiplier,
                            widthPx = safeWidthInt,
                        )?.let { tl ->
                            PreparedFlowBlock.Text(
                                topY = cursorY,
                                leftX = fitResult.safeLeftPx,
                                layout = tl,
                            )
                        }
                    }
                }

                FlowBlockKind.TRANSLATION -> {
                    translationSlot?.layout(
                        fontSizePx = solved.fontSizePx,
                        lineHeightMultiplier = solved.lineHeightMultiplier,
                        widthPx = safeWidthInt,
                    )?.let { tl ->
                        PreparedFlowBlock.Text(
                            topY = cursorY,
                            leftX = fitResult.safeLeftPx,
                            layout = tl,
                        )
                    }
                }

                FlowBlockKind.REFERENCE -> {
                    referenceFlowSlot?.layout(
                        fontSizePx = solved.fontSizePx,
                        lineHeightMultiplier = solved.lineHeightMultiplier,
                        widthPx = safeWidthInt,
                    )?.let { tl ->
                        PreparedFlowBlock.Text(
                            topY = cursorY,
                            leftX = fitResult.safeLeftPx,
                            layout = tl,
                        )
                    }
                }
            }

            if (prepared != null) {
                preparedFlow.add(prepared)
            }
            cursorY += solved.measuredHeightPx
        }

        val preparedFreeRef = fitResult.freeReference?.let { free ->
            referenceFreeSlot?.layout(
                fontSizePx = free.fontSizePx,
                lineHeightMultiplier = free.lineHeightMultiplier,
                widthPx = free.boxWidthPx.roundToInt().coerceAtLeast(1),
            )?.let { tl ->
                val centeredTop = free.boxTopPx + (free.boxHeightPx - tl.pixelHeight) * 0.5f
                PreparedFreeRef(
                    leftX = free.boxLeftPx,
                    topY = centeredTop,
                    layout = tl,
                )
            }
        }

        val preparedLogo = if (input.showLogo && layout.logo.opacity > 0f) {
            buildPreparedLogo(
                logo = layout.logo,
                canvasWidth = canvasWidth.toFloat(),
                canvasHeight = canvasHeight.toFloat(),
            )
        } else {
            null
        }

        val fallbackBg = if (isArabicLightText) {
            0xFF142024.toInt()
        } else {
            0xFFF2EFE9.toInt()
        }

        PreparedVerseScene(
            templateId = input.template.id,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            fitResult = fitResult,
            fallbackBgColor = fallbackBg,
            flowBlocks = preparedFlow,
            freeRef = preparedFreeRef,
            logo = preparedLogo,
        )
    }

    suspend fun renderHighQualityBitmap(
        scene: PreparedVerseScene,
        template: VerseTemplate,
    ): VerseBitmap? = withContext(Dispatchers.IO) {
        val background = VerseTemplateManager.decodeBackground(
            template = template,
            reqWidth = scene.canvasWidth,
            reqHeight = scene.canvasHeight,
            cache = false,
        ) ?: return@withContext null

        try {
            scene.renderToBitmap(background)
        } finally {
            Platform.verseRenderer.releaseImage(background)
        }
    }

    private fun buildUnitAtlasVerse(
        bundle: QuranAtlasBundle,
        words: List<AyahWordEntity>,
        placementsByWord: Map<Int, List<AtlasGlyphPlacement>>,
    ): UnitAtlasVerse? {
        val unitsPerEm = bundle.meta.font.unitsPerEm
        val ppem = bundle.layer.ppem
        if (unitsPerEm <= 0 || ppem <= 0) return null

        val unitFontScale = 1f / unitsPerEm.toFloat()
        val unitGlyphScale = 1f / ppem.toFloat()

        val ascenderFu = bundle.meta.font.ascenderFu
        val descenderFu = bundle.meta.font.descenderFu
        val unitAscent = if (ascenderFu > 0) ascenderFu * unitFontScale else 0.8f
        val unitDescent = if (descenderFu < 0) -descenderFu * unitFontScale else 0.2f

        val unitWords = ArrayList<UnitAtlasWord>(words.size)

        for (word in words) {
            val placements = placementsByWord.getForWord(word).orEmpty()
            val glyphs = ArrayList<UnitAtlasGlyph>(placements.size)
            var currentX = 0f

            for (p in placements) {
                val glyph = bundle.layer.glyphs[p.gid.toString()]
                if (glyph != null) {
                    val gx =
                        (currentX + p.xOffsetFu * unitFontScale + glyph.bearingX * unitGlyphScale).toFloat()
                    val gyRel =
                        (-p.yOffsetFu * unitFontScale - glyph.bearingY * unitGlyphScale).toFloat()
                    val gw = glyph.w * unitGlyphScale
                    val gh = glyph.h * unitGlyphScale
                    glyphs.add(UnitAtlasGlyph(gx, gyRel, gw, gh, glyph))
                }
                currentX += (p.xAdvanceFu * unitFontScale).toFloat()
            }

            val unitW = if (glyphs.isEmpty()) {
                max(0.35f * word.text.length.coerceAtLeast(1), 0.4f)
            } else {
                currentX
            }

            var minRelY = -unitAscent
            var maxRelY = unitDescent

            if (glyphs.isNotEmpty()) {
                minRelY = Float.POSITIVE_INFINITY
                maxRelY = Float.NEGATIVE_INFINITY
                for (g in glyphs) {
                    if (g.unitYRelBaseline < minRelY) minRelY = g.unitYRelBaseline
                    if (g.unitYRelBaseline + g.unitH > maxRelY) {
                        maxRelY = g.unitYRelBaseline + g.unitH
                    }
                }
            }

            unitWords.add(
                UnitAtlasWord(
                    unitWidth = unitW,
                    unitMinRelY = minRelY,
                    unitMaxRelY = maxRelY,
                    glyphs = glyphs,
                )
            )
        }

        if (unitWords.isEmpty()) return null

        return UnitAtlasVerse(
            bundle = bundle,
            unitAscent = unitAscent,
            unitDescent = unitDescent,
            words = unitWords,
        )
    }

    private fun measureUnitAtlasHeight(
        atlas: UnitAtlasVerse,
        fontSizePx: Float,
        lineHeightMultiplier: Float,
        maxWidthPx: Float,
    ): Float {
        val words = atlas.words
        if (words.isEmpty()) return 0f

        val fs = max(1f, fontSizePx)
        val wordGapPx = fs * ATLAS_WORD_GAP_FRACTION

        var lineCount = 0
        var curW = 0f
        var curCount = 0
        var curMinRel = Float.POSITIVE_INFINITY
        var curMaxRel = Float.NEGATIVE_INFINITY
        var firstLineMinRel = 0f
        var lastLineMaxRel = 0f

        for (i in words.indices) {
            val w = words[i]
            val wordW = w.unitWidth * fs
            val extra = if (curCount == 0) 0f else wordGapPx

            if (curCount > 0 && curW + extra + wordW > maxWidthPx) {
                if (lineCount == 0) firstLineMinRel = curMinRel
                lineCount++
                curW = 0f
                curCount = 0
                curMinRel = Float.POSITIVE_INFINITY
                curMaxRel = Float.NEGATIVE_INFINITY
            }

            curW = if (curCount == 0) wordW else curW + extra + wordW
            curCount++
            if (w.unitMinRelY < curMinRel) curMinRel = w.unitMinRelY
            if (w.unitMaxRelY > curMaxRel) curMaxRel = w.unitMaxRelY
        }

        if (curCount > 0) {
            if (lineCount == 0) firstLineMinRel = curMinRel
            lastLineMaxRel = curMaxRel
            lineCount++
        }

        if (lineCount == 0) return 0f

        val lineHeightPx = fs * lineHeightMultiplier
        val typographicH = (atlas.unitAscent + atlas.unitDescent) * fs
        val halfLeading = (lineHeightPx - typographicH) * 0.5f
        val firstBaseline = halfLeading + atlas.unitAscent * fs
        val lastBaseline = firstBaseline + (lineCount - 1) * lineHeightPx
        val nominalTotal = lineCount * lineHeightPx

        val topOverhang = max(0f, -(firstBaseline + firstLineMinRel * fs))
        val bottomOverhang = max(0f, (lastBaseline + lastLineMaxRel * fs) - nominalTotal)

        return nominalTotal + topOverhang + bottomOverhang
    }

    private fun buildPreparedAtlasBlock(
        atlas: UnitAtlasVerse,
        topY: Float,
        safeLeftPx: Float,
        safeWidthPx: Float,
        alignment: TemplateHorizontalAlignment,
        fontSizePx: Float,
        lineHeightMultiplier: Float,
        color: Int,
    ): PreparedFlowBlock.AtlasArabic {
        val words = atlas.words
        val fs = max(1f, fontSizePx)
        val wordGapPx = fs * ATLAS_WORD_GAP_FRACTION

        // Compute line breaks as [startWordIdx, endWordIdxExclusive] without nested list allocations.
        val lineEnds = IntArray(words.size)
        var lineCount = 0
        var curW = 0f
        var curCount = 0
        var firstLineMinRel = Float.POSITIVE_INFINITY
        var totalGlyphCount = 0

        for (i in words.indices) {
            val w = words[i]
            totalGlyphCount += w.glyphs.size

            val wordW = w.unitWidth * fs
            val extra = if (curCount == 0) 0f else wordGapPx

            if (curCount > 0 && curW + extra + wordW > safeWidthPx) {
                lineEnds[lineCount++] = i
                curW = 0f
                curCount = 0
            }

            if (lineCount == 0 && w.unitMinRelY < firstLineMinRel) {
                firstLineMinRel = w.unitMinRelY
            }
            curW = if (curCount == 0) wordW else curW + extra + wordW
            curCount++
        }
        if (curCount > 0) {
            lineEnds[lineCount++] = words.size
        }
        if (firstLineMinRel == Float.POSITIVE_INFINITY) {
            firstLineMinRel = 0f
        }

        val lineHeightPx = fs * lineHeightMultiplier
        val typographicH = (atlas.unitAscent + atlas.unitDescent) * fs
        val halfLeading = (lineHeightPx - typographicH) * 0.5f
        val baseFirstBaseline = halfLeading + atlas.unitAscent * fs
        val topOverhang = max(0f, -(baseFirstBaseline + firstLineMinRel * fs))
        val firstBaseline = baseFirstBaseline + topOverhang

        val glyphs = arrayOfNulls<AtlasGlyphJson>(totalGlyphCount)
        val coords = FloatArray(totalGlyphCount * 4)
        var glyphIdx = 0
        var lineStartWord = 0

        for (lineIdx in 0 until lineCount) {
            val lineEndWord = lineEnds[lineIdx]
            val wordsInLine = lineEndWord - lineStartWord

            var lineContentW = 0f
            for (wi in lineStartWord until lineEndWord) {
                lineContentW += words[wi].unitWidth * fs
            }
            if (wordsInLine > 1) {
                lineContentW += wordGapPx * (wordsInLine - 1)
            }

            val lineStartX = when (alignment) {
                TemplateHorizontalAlignment.START -> safeLeftPx
                TemplateHorizontalAlignment.END -> safeLeftPx + safeWidthPx - lineContentW
                TemplateHorizontalAlignment.CENTER -> safeLeftPx + (safeWidthPx - lineContentW) * 0.5f
            }

            val baselineY = firstBaseline + lineIdx * lineHeightPx
            var cursorRightX = lineStartX + lineContentW

            for (wi in lineStartWord until lineEndWord) {
                val w = words[wi]
                val wordW = w.unitWidth * fs
                val wordLeftX = cursorRightX - wordW

                for (ug in w.glyphs) {
                    val dstLeft = wordLeftX + ug.unitX * fs
                    val dstTop = baselineY + ug.unitYRelBaseline * fs
                    val dstW = max(1f, ug.unitW * fs)
                    val dstH = max(1f, ug.unitH * fs)

                    glyphs[glyphIdx] = ug.glyph
                    val base = glyphIdx * 4
                    coords[base] = dstLeft
                    coords[base + 1] = dstTop
                    coords[base + 2] = dstLeft + dstW
                    coords[base + 3] = dstTop + dstH
                    glyphIdx++
                }

                cursorRightX = wordLeftX - if (wi < lineEndWord - 1) wordGapPx else 0f
            }

            lineStartWord = lineEndWord
        }

        @Suppress("UNCHECKED_CAST")
        return PreparedFlowBlock.AtlasArabic(
            topY = topY,
            bundle = atlas.bundle,
            color = color,
            glyphs = glyphs as Array<AtlasGlyphJson>,
            dstCoords = coords,
        )
    }

    private fun buildPreparedLogo(
        logo: LogoBlockStyle,
        canvasWidth: Float,
        canvasHeight: Float,
    ): PreparedLogo? {
        val logoBitmap = Platform.verseRenderer.loadLogo(logo.variant) ?: return null
        val logoW = logoBitmap.pixelWidth
        val logoH = logoBitmap.pixelHeight
        if (logoW <= 0 || logoH <= 0) return null

        val alphaInt = (logo.opacity.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        if (alphaInt <= 0) return null

        val targetLogoWidth = (logo.maximumWidth * canvasWidth).coerceAtLeast(1f)
        val logoAspect = logoW.toFloat() / logoH.toFloat()
        val targetLogoHeight = targetLogoWidth / logoAspect

        val logoLeft = when {
            logo.anchor.isHorizontalCenter -> (canvasWidth - targetLogoWidth) * 0.5f
            logo.anchor.isLeft -> logo.insetX * canvasWidth
            else -> canvasWidth - logo.insetX * canvasWidth - targetLogoWidth
        }

        val logoTop = if (logo.anchor.isTop) {
            logo.insetY * canvasHeight
        } else {
            canvasHeight - logo.insetY * canvasHeight - targetLogoHeight
        }

        return PreparedLogo(
            bitmap = logoBitmap,
            left = logoLeft,
            top = logoTop,
            right = logoLeft + targetLogoWidth,
            bottom = logoTop + targetLogoHeight,
            alpha = alphaInt,
        )
    }

    private fun relativeLuminance(argb: Int): Float {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }
}
