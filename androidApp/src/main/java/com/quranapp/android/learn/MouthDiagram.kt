package com.quranapp.android.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private const val W = 320f
private const val H = 262f

/** Simplified side view facing left: lips, teeth, tongue, roof of the mouth and throat. */
@Composable
internal fun MouthDiagram(place: Place, modifier: Modifier = Modifier) {
    val line = colorScheme.onSurfaceVariant
    val tongue = Hue.FATHA.color.copy(alpha = 0.35f)
    val mark = Hue.FOCUS.color
    val label = place.label.now()
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(W / H).semantics { contentDescription = label }) {
            val k = size.width / W
            scale(k, k, Offset.Zero) {
                val stroke = Stroke(4f, cap = StrokeCap.Round)
                // Face in profile: forehead, nose, lips, chin, jaw and the front of the neck.
                drawPath(Path().apply {
                    moveTo(128f, 4f); cubicTo(92f, 10f, 72f, 30f, 68f, 56f); cubicTo(64f, 74f, 40f, 88f, 28f, 104f)
                    cubicTo(28f, 114f, 46f, 112f, 52f, 118f); cubicTo(40f, 124f, 30f, 134f, 34f, 144f); quadraticTo(44f, 152f, 62f, 152f)
                }, line, style = stroke)
                drawPath(Path().apply {
                    moveTo(62f, 164f); quadraticTo(42f, 164f, 34f, 174f); cubicTo(34f, 186f, 48f, 190f, 54f, 196f)
                    cubicTo(40f, 206f, 40f, 226f, 62f, 236f); cubicTo(100f, 248f, 160f, 232f, 196f, 232f); quadraticTo(206f, 238f, 206f, 260f)
                }, line, style = stroke)
                translate(top = 50f) {
                // Roof of the mouth, continuing down the back of the throat.
                drawPath(Path().apply { moveTo(74f, 78f); cubicTo(100f, 34f, 200f, 26f, 246f, 60f); cubicTo(268f, 78f, 270f, 110f, 270f, 200f) }, line, style = stroke)
                // Front wall of the throat.
                drawLine(line, Offset(222f, 142f), Offset(222f, 200f), 4f, StrokeCap.Round)
                // Tongue.
                drawPath(Path().apply { moveTo(222f, 146f); cubicTo(226f, 96f, 190f, 80f, 150f, 86f); cubicTo(118f, 90f, 96f, 100f, 86f, 112f); cubicTo(84f, 124f, 104f, 130f, 122f, 134f); cubicTo(150f, 150f, 190f, 152f, 222f, 146f); close() }, tongue)
                // Teeth and lips.
                drawRoundRect(line, Offset(66f, 80f), Size(10f, 20f), CornerRadius(4f)); drawRoundRect(line, Offset(66f, 118f), Size(10f, 20f), CornerRadius(4f))
                drawRoundRect(tongue, Offset(37f, 76f), Size(24f, 25f), CornerRadius(12f)); drawRoundRect(tongue, Offset(37f, 115f), Size(24f, 25f), CornerRadius(12f))
                val spots = when (place) {
                    Place.LIPS -> listOf(Offset(47f, 108f))
                    Place.TONGUE_TIP_TEETH -> listOf(Offset(82f, 104f))
                    Place.TONGUE_TIP_GUM -> listOf(Offset(94f, 76f))
                    Place.TONGUE_SIDE -> listOf(Offset(132f, 104f))
                    Place.TONGUE_MIDDLE -> listOf(Offset(150f, 66f))
                    Place.TONGUE_BACK -> listOf(Offset(210f, 74f))
                    Place.THROAT_TOP -> listOf(Offset(246f, 112f))
                    Place.THROAT_MIDDLE -> listOf(Offset(246f, 148f))
                    Place.THROAT_DEEP -> listOf(Offset(246f, 184f))
                    Place.MOUTH_SPACE -> listOf(Offset(116f, 72f), Offset(180f, 64f), Offset(246f, 112f), Offset(246f, 160f))
                }
                spots.forEach { drawCircle(mark.copy(alpha = 0.28f), 17f, it); drawCircle(mark, 9f, it) }
                }
            }
        }
        Text(label, style = typography.labelLarge, color = mark)
    }
}
