package com.quranapp.android.learn

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.theme.fontArabic
import com.quranapp.android.utils.reader.ReaderTextSizeUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One size for all Arabic in the course, taken from the reader's own Arabic size setting.
 * 1 is the app default. Every Arabic text grows by the same share, inside sentences too.
 */
internal val LocalArabicScale = staticCompositionLocalOf { 1f }

@Composable
internal fun savedArabicScale() = ReaderPreferences.observeArabicTextSizeMultiplier() / ReaderTextSizeUtils.TEXT_SIZE_MULT_AR_DEFAULT

/** True when text is large enough that side-by-side layouts must stack. */
@Composable
internal fun largeText() = LocalDensity.current.fontScale * LocalArabicScale.current > 1.3f

/** The biggest text stops at 96sp, about three letters across a phone. */
@Composable
internal fun arabicStyle(size: Int, uthmani: Boolean = false): TextStyle {
    val shown = (size * LocalArabicScale.current).coerceIn(18f, maxOf(size.toFloat(), 96f))
    return TextStyle(
        fontFamily = if (uthmani) fontUthmani else fontArabic,
        fontWeight = FontWeight.Normal,
        fontSize = shown.sp,
        lineHeight = (shown * 1.8f).sp,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl,
    )
}

/** [arabicStyle], made smaller only if a word would not fit. Breaking a word in the middle would change its letter shapes. */
@Composable
internal fun fittedArabic(text: String, size: Int, width: Dp, uthmani: Boolean = false): TextStyle {
    val style = arabicStyle(size, uthmani)
    val measurer = rememberTextMeasurer()
    val room = with(LocalDensity.current) { width.toPx() }
    val widest = remember(text, style, measurer) {
        text.split(' ').filter(String::isNotEmpty).maxOfOrNull { measurer.measure(it, style, softWrap = false, maxLines = 1).size.width } ?: 0
    }
    if (widest <= room || widest == 0) return style
    val fit = style.fontSize.value * room / widest * 0.97f
    return style.copy(fontSize = fit.sp, lineHeight = (fit * 1.8f).sp)
}

@Composable
internal fun inlineEm() = (1.5f * LocalArabicScale.current).coerceIn(1.1f, 3.2f)

/** Arabic inside a sentence gets its own font and size. [verse] may replace a run with the same word from the Quran text. */
internal fun annotateArabic(text: String, em: Float, verse: (String) -> String? = { null }): AnnotatedString = buildAnnotatedString {
    var end = 0
    ArabicRun.findAll(text).forEach { run ->
        append(text.substring(end, run.range.first))
        val real = verse(run.value)
        withStyle(SpanStyle(fontFamily = if (real != null) fontUthmani else fontArabic, fontWeight = FontWeight.Normal, fontSize = em.em)) { append(real ?: run.value) }
        end = run.range.last + 1
    }
    append(text.substring(end))
}

/**
 * Only the lines that hold Arabic grow. The others keep their normal height.
 * A minimum line height would not do this: Android then repeats the Arabic height on the next line.
 */
internal fun TextStyle.growingFor(text: String) = if (text.hasArabic()) copy(lineHeight = TextUnit.Unspecified) else this

/** Makes every line tall enough for Arabic. For text that must keep one height whatever it says. */
@Composable
internal fun TextStyle.roomFor(text: String): TextStyle =
    if (text.hasArabic()) copy(lineHeight = (fontSize.value * inlineEm() * 1.7f).sp) else this

/** A sentence that may contain Arabic. */
@Composable
internal fun Prose(
    text: String, modifier: Modifier = Modifier, style: TextStyle = LocalTextStyle.current,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified, minLines: Int = 1, verse: (String) -> String? = { null },
) = Text(annotateArabic(text, inlineEm(), verse), modifier, color = color, style = if (minLines > 1) style.roomFor(text) else style.growingFor(text), minLines = minLines)

/** In the top bar of every lesson page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArabicSizeButton() {
    var open by remember { mutableStateOf(false) }
    val name = say("Arabic text size", "আরবি লেখার আকার")
    TextButton({ open = true }, Modifier.heightIn(min = 48.dp).testTag("arabic-size").semantics { contentDescription = name }) {
        Text("Aa", style = typography.titleMedium)
    }
    if (!open) return
    val scope = rememberCoroutineScope()
    val saved = ReaderPreferences.observeArabicTextSizeMultiplier()
    var percent by remember { mutableFloatStateOf(saved * 100) }
    val range = ReaderTextSizeUtils.TEXT_SIZE_MIN_PROGRESS.toFloat()..ReaderTextSizeUtils.TEXT_SIZE_MAX_PROGRESS.toFloat()
    ModalBottomSheet({ open = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(name, Modifier.semantics { heading() }, style = typography.titleLarge)
            Text(say("Used in lessons and in the reader.", "পাঠে ও রিডারে একই আকার থাকবে।"), style = typography.bodyMedium, color = colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Slider(
                    percent, { percent = it }, Modifier.weight(1f).semantics { contentDescription = name }, valueRange = range,
                    onValueChangeFinished = { scope.launch { ReaderPreferences.setArabicTextSizeMultiplier(ReaderTextSizeUtils.calculateMultiplier(percent.roundToInt())) } },
                )
                Text("${number(percent.roundToInt(), LocalBangla.current)}%", style = typography.labelLarge)
            }
            CompositionLocalProvider(LocalArabicScale provides percent / 100 / ReaderTextSizeUtils.TEXT_SIZE_MULT_AR_DEFAULT) {
                Panel { Text("بِسْمِ ٱللَّهِ", Modifier.fillMaxWidth().padding(12.dp), style = arabicStyle(40)) }
                Prose(say("Inside a sentence: بَ is ba.", "বাক্যের ভেতরে: بَ হলো বা।"), style = typography.bodyLarge)
            }
        }
    }
}
