package com.quranapp.android.learn

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quranapp.android.learn.content.letterTable
import com.quranapp.android.theme.fontArabic

/** Paint for single letters, with the width and height of the largest one. */
private class LetterPaint(val paint: Paint, val width: Int, val height: Int)

@Composable
private fun rememberLetterPaint(size: Int): LetterPaint {
    val face by LocalFontFamilyResolver.current.resolve(fontArabic, FontWeight.Normal)
    val px = with(LocalDensity.current) { arabicStyle(size).fontSize.toPx() }
    return remember(face, px) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face as? Typeface; textSize = px }
        val inks = letterTable.map { letter -> Rect().also { paint.getTextBounds(letter.glyph, 0, letter.glyph.length, it) } }
        LetterPaint(paint, inks.maxOf { it.width() } + 2, inks.maxOf { it.height() } + 2)
    }
}

/** One letter centred by its drawn shape. Text would centre its baseline, which leaves letters with tails too low. */
@Composable
internal fun Letter(glyph: String, size: Int, modifier: Modifier = Modifier) {
    val letter = rememberLetterPaint(size)
    val color = LocalContentColor.current.toArgb()
    val box = with(LocalDensity.current) { Modifier.size(letter.width.toDp(), letter.height.toDp()) }
    Canvas(modifier.then(box).semantics { text = AnnotatedString(glyph) }) {
        val ink = Rect().also { letter.paint.getTextBounds(glyph, 0, glyph.length, it) }
        letter.paint.color = color
        drawIntoCanvas { it.nativeCanvas.drawText(glyph, center.x - ink.exactCenterX(), center.y - ink.exactCenterY(), letter.paint) }
    }
}

/** All letters from right to left, with as many columns as the chosen Arabic size leaves room for. */
@Composable
internal fun LetterTiles(selected: Int? = null, names: Boolean = false, onPick: (Int) -> Unit) {
    val density = LocalDensity.current
    val letterWidth = with(density) { rememberLetterPaint(38).width.toDp() }
    val minTile = maxOf(letterWidth + 16.dp, if (names) 72.dp * density.fontScale else 64.dp)
    BoxWithConstraints {
        val columns = ((maxWidth + 8.dp) / (minTile + 8.dp)).toInt().coerceIn(2, 6)
        RightToLeft {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                letterTable.indices.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { i ->
                            val chosen = i == selected
                            Surface(
                                { onPick(i) }, Modifier.weight(1f).semantics { if (selected != null) this.selected = chosen }, shape = shapes.medium,
                                color = if (chosen) colorScheme.primaryContainer else colorScheme.surfaceContainer,
                                contentColor = if (chosen) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            ) {
                                Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Letter(letterTable[i].glyph, 38)
                                    if (names) Text(letterTable[i].name.now(), style = typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
