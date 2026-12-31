package com.quranapp.android.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.uthmanic_hafs
import com.quranapp.android.platform.Platform
import com.quranapp.android.theme.fontArabic

internal val Gutter = 16.dp
internal val ContentMaxWidth = 720.dp
internal val LocalBangla = staticCompositionLocalOf { false }

/** Quran text from the app's Uthmani data. Its open tanwin signs only look right in this font. */
internal val fontUthmani: FontFamily by lazy { Platform.fonts.createFontFamily(Res.font.uthmanic_hafs) }

internal val ArabicRun = Regex("[\\u0600-\\u06FF]+(?:\\s+[\\u0600-\\u06FF]+)*")
internal fun String.hasArabic() = any { it in '\u0600'..'\u06FF' }
internal fun String.isArabicOnly() = hasArabic() && none { it.isLetter() && it !in '\u0600'..'\u06FF' }
/** Letters and spaces only, so vowel marks do not make a short word count as long. */
internal fun String.visibleLength() = count { it.isLetter() || it == ' ' }
internal fun number(value: Int, bn: Boolean) = if (bn) value.toString().map { '০' + (it - '0') }.joinToString("") else value.toString()

@Composable internal fun Txt.now() = get(LocalBangla.current)
@Composable internal fun say(en: String, bn: String) = if (LocalBangla.current) bn else en

/** Dark theme color, then light theme color. */
private val hues = mapOf(
    Hue.FATHA to (0xFFFF9E8F to 0xFFB3261E), Hue.KASRA to (0xFF7CC4FF to 0xFF0B57A4), Hue.DAMMA to (0xFF8FE08A to 0xFF1B6B2A),
    Hue.SUKUN to (0xFFC9B6FF to 0xFF5B3FA8), Hue.SHADDA to (0xFFFFC061 to 0xFF8A4B00),
    Hue.GHUNNAH to (0xFF6FDD8B to 0xFF126B34), Hue.IKHFA to (0xFFFFB454 to 0xFF8F4A00), Hue.IDGHAM to (0xFFF5A3E0 to 0xFF8E2A7A),
    Hue.IQLAB to (0xFF5FD9E8 to 0xFF00616E), Hue.IZHAR to (0xFFD9D36B to 0xFF5F5A00), Hue.QALQALAH to (0xFF7FB8FF to 0xFF1556B0),
    Hue.MADD_2 to (0xFFFFB3B8 to 0xFFA5304A), Hue.MADD_LONG to (0xFFFF8D7A to 0xFFB02A12), Hue.MADD_6 to (0xFFFF7A9A to 0xFFA80038),
    Hue.HEAVY to (0xFFB7A4FF to 0xFF5A35B5), Hue.LIGHT to (0xFF9BE3D0 to 0xFF0F6656), Hue.SILENT to (0xFFA8A8A8 to 0xFF5F5F5F),
    Hue.NOUN to (0xFF7FB8FF to 0xFF1556B0), Hue.VERB to (0xFF8FE08A to 0xFF1B6B2A), Hue.PARTICLE to (0xFFFFB454 to 0xFF8F4A00),
    Hue.PRONOUN to (0xFFF5A3E0 to 0xFF8E2A7A), Hue.ROOT to (0xFFFF9E8F to 0xFFB3261E), Hue.FOCUS to (0xFF7FE0C8 to 0xFF006B57),
)
internal fun hueColor(hue: Hue, dark: Boolean) = hues.getValue(hue).let { Color(if (dark) it.first else it.second) }
internal val Hue.color: Color @Composable get() = hueColor(this, colorScheme.background.luminance() < 0.5f)

internal fun spanRange(text: String, span: Span): IntRange? {
    var at = -1
    repeat(span.occurrence + 1) { at = text.indexOf(span.text, at + 1); if (at < 0) return null }
    return at until at + span.text.length
}

@Composable
internal fun colored(text: String, spans: List<Span>): AnnotatedString {
    val paint = spans.mapNotNull { s -> spanRange(text, s)?.let { it to s.hue.color } }
    return buildAnnotatedString {
        append(text)
        paint.forEach { (range, color) -> addStyle(SpanStyle(color = color), range.first, range.last + 1) }
    }
}

/** Names every color on screen, so meaning never depends on color alone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Legend(hues: List<Hue>, modifier: Modifier = Modifier) {
    val shown = hues.distinct().filter { it != Hue.FOCUS }
    if (shown.isEmpty()) return
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        shown.forEach { hue ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(10.dp).background(hue.color, CircleShape))
                Text(hue.label.now(), style = typography.labelMedium, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun Panel(modifier: Modifier = Modifier, border: Color? = null, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val stroke = BorderStroke(1.dp, border ?: colorScheme.outlineVariant.copy(alpha = 0.45f))
    if (onClick == null) Surface(modifier.fillMaxWidth(), shapes.medium, colorScheme.surface, border = stroke) { Column(content = content) }
    else Surface(onClick, modifier.fillMaxWidth(), shape = shapes.medium, color = colorScheme.surface, border = stroke) { Column(content = content) }
}

@Composable
internal fun Bar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 6.dp) = LinearProgressIndicator(
    progress = { fraction.coerceIn(0f, 1f) }, modifier = modifier.height(height), color = colorScheme.primary,
    trackColor = colorScheme.surfaceContainerHighest, gapSize = 0.dp, drawStopIndicator = {},
)
