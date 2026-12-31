package com.quranapp.android.learn

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Where each text is really drawn, measured from the start of its baseline. */
@Composable
private fun rememberInk(texts: List<String>, style: TextStyle): List<Rect> {
    val face by LocalFontFamilyResolver.current.resolve(style.fontFamily, style.fontWeight ?: FontWeight.Normal)
    val px = with(LocalDensity.current) { style.fontSize.toPx() }
    return remember(texts, face, px) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face as? Typeface; textSize = px }
        texts.map { text -> Rect().also { paint.getTextBounds(text, 0, text.length, it) } }
    }
}

/**
 * One line of Arabic centred by its drawn shape. A text line leaves more room above the letters than below them.
 * Texts in the same [group] share a baseline and a height, so their dots and tails can be compared.
 */
@Composable
internal fun InkText(text: AnnotatedString, style: TextStyle, modifier: Modifier = Modifier, group: List<String> = listOf(text.text)) {
    val own = rememberInk(listOf(text.text), style).first()
    val all = rememberInk(group, style)
    val top = minOf(own.top, all.minOf { it.top })
    val bottom = maxOf(own.bottom, all.maxOf { it.bottom })
    Text(
        text, style = style, maxLines = 1, softWrap = false,
        modifier = modifier.layout { measurable, limits ->
            val line = measurable.measure(limits.copy(minWidth = 0, minHeight = 0))
            val width = own.width().coerceIn(limits.minWidth, maxOf(limits.minWidth, limits.maxWidth))
            val height = (bottom - top).coerceAtLeast(limits.minHeight)
            layout(width, height) {
                line.place((width - own.width()) / 2 - own.left, (height - (bottom - top)) / 2 - top - line[FirstBaseline])
            }
        },
    )
}

/** Forms side by side from right to left. They stay in one row when they fit; otherwise the rows are balanced and centred. */
@Composable
internal fun InkForms(parts: List<String>, spans: List<Span>, size: Int, labels: List<String>?) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 28.dp)) {
        val density = LocalDensity.current
        val style = fittedArabic(parts.joinToString(" "), size, maxWidth)
        val ink = rememberInk(parts, style)
        val cell = maxOf(with(density) { ink.maxOf { it.width() }.toDp() } + 12.dp, if (labels == null) 0.dp else 56.dp * density.fontScale)
        val fit = (maxWidth / cell).toInt().coerceAtLeast(1)
        val columns = if (parts.size <= minOf(fit, 4)) parts.size else minOf(fit, (parts.size + 1) / 2)
        val width = maxWidth / columns
        RightToLeft {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(28.dp)) {
                parts.indices.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        row.forEach { i ->
                            Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                InkText(colored(parts[i], spans.filter { it.text in parts[i] }), style, group = row.map(parts::get))
                                labels?.let { Text(it[i], style = typography.labelMedium, color = colorScheme.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
        }
    }
}
