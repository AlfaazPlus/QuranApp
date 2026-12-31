package com.quranapp.android.study

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

@Composable
internal fun GuideChoices(previous: StudyGuide?, saved: Set<StudyGuide> = emptySet(), onAsk: (StudyGuide) -> Unit) {
    var expanded by rememberSaveable(previous) { mutableStateOf(false) }
    val start = previous == null
    val primary = if (start) StudyGuide.WALK else StudyGuide.SIMPLER
    val alternatives = listOf(StudyGuide.EXAMPLE, StudyGuide.CONTEXT, StudyGuide.PEOPLE, StudyGuide.WORDS, StudyGuide.COMMENTARY, StudyGuide.WALK) - listOfNotNull(primary, previous)
    Column(Modifier.fillMaxWidth().animateContentSize(tween(OPEN_MS)), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (start) "Start here" else "Still unclear?", style = typography.titleMedium.studyText(), modifier = Modifier.semantics { heading() })
        Text("Tap a prompt to ask AI. Answers marked Saved open at once and cost nothing.", style = typography.bodySmall.studyText(), color = colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
        Surface(onClick = { onAsk(primary) }, color = colorScheme.primaryContainer, contentColor = colorScheme.onPrimaryContainer, shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(primary.title, style = typography.titleMedium.studyText())
                    Text(if (start) "A full, source-cited walkthrough and grounded reflection." else "Focus on the open step or the main idea.", style = typography.bodyMedium.studyText())
                }
                if (primary in saved) SavedTag()
                Icon(painterResource(Res.drawable.dr_icon_chevron_right), null)
            }
        }
        alternatives.take(if (expanded) alternatives.size else 2).forEach { guide ->
            Surface(onClick = { onAsk(guide) }, color = colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(guide.title, style = typography.bodyLarge.studyText(), modifier = Modifier.weight(1f))
                    if (guide in saved) SavedTag()
                    Icon(painterResource(Res.drawable.dr_icon_chevron_right), null, tint = colorScheme.onSurfaceVariant)
                }
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { expanded = !expanded }, contentAlignment = Alignment.Center) {
            Text(if (expanded) "Fewer prompts" else "More prompts", style = typography.labelLarge.studyText(), color = colorScheme.primary)
        }
    }
}

@Composable
private fun SavedTag() = Text("Saved", style = typography.labelMedium.studyText(), modifier = Modifier.padding(horizontal = 8.dp))

internal const val OPEN_MS = 300

/**
 * Opens downward from its top edge. The content is built ahead of the tap (when [ready]) and measured once,
 * so each frame only changes the visible height. A closed body is not placed, which also hides it from TalkBack.
 */
@Composable
internal fun Collapsible(open: Boolean, ready: Boolean, content: @Composable () -> Unit) {
    val shown = animateFloatAsState(if (open) 1f else 0f, tween(OPEN_MS), label = "open")
    var built by remember { mutableStateOf(false) }
    if (open || ready) built = true
    if (!built) return
    Box(Modifier.fillMaxWidth().clipToBounds().layout { measurable, constraints ->
        val body = measurable.measure(constraints)
        val part = shown.value
        layout(body.width, (body.height * part).roundToInt()) {
            if (part > 0f) body.placeWithLayer(0, 0) {
                alpha = part
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
        }
    }) { content() }
}

/** Opening a section never closes another one, so nothing the reader is looking at moves away. */
@Composable
internal fun StepMap(steps: List<StudyStep>, order: List<String>, marker: SpanStyle, opened: MutableList<Int>, onSimplify: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val places = remember(steps) { steps.map { BringIntoViewRequester() } }
    val density = LocalDensity.current
    // Closed sections are built one at a time once the answer has settled, so no single frame is long.
    var ready by remember(steps) { mutableIntStateOf(0) }
    LaunchedEffect(steps) {
        delay(OPEN_MS * 2L)
        steps.indices.forEach { ready = it + 1; delay(50) }
    }
    // Scrolls only when the opened text would start below the screen.
    fun open(index: Int, peek: Dp) {
        if (index !in opened) opened.add(index)
        scope.launch {
            delay(OPEN_MS.toLong())
            places[index].bringIntoView(Rect(0f, 0f, 1f, with(density) { peek.toPx() }))
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Text("Explore the explanation, one section at a time", style = typography.labelLarge.studyText(), color = colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp))
        steps.forEachIndexed { index, step ->
            StepSection(
                step, index, steps.getOrNull(index + 1)?.label, active = index in opened, ready = index < ready, order, marker,
                Modifier.bringIntoViewRequester(places[index]),
                onToggle = { if (index in opened) opened.remove(index) else open(index, 120.dp) },
                onNext = { open(index + 1, 280.dp) },
                onSimplify = onSimplify,
            )
        }
    }
}

@Composable
private fun StepSection(
    step: StudyStep, index: Int, next: String?, active: Boolean, ready: Boolean, order: List<String>, marker: SpanStyle,
    modifier: Modifier, onToggle: () -> Unit, onNext: () -> Unit, onSimplify: (String) -> Unit,
) {
    val rail = colorScheme.outlineVariant
    Column(modifier.fillMaxWidth().drawBehind {
        val center = 16.dp.toPx()
        val x = if (layoutDirection == LayoutDirection.Ltr) center else size.width - center
        val y = 26.dp.toPx()
        drawLine(rail, Offset(x, if (index == 0) y else 0f), Offset(x, if (next == null) y else size.height), 2.dp.toPx())
    }) {
        StepHeader(step.label, index, active, onToggle)
        Collapsible(active, ready) {
            Column(Modifier.fillMaxWidth().padding(start = 44.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(shape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp), color = colorScheme.secondaryContainer, contentColor = colorScheme.onSecondaryContainer) {
                    Box(Modifier.padding(12.dp)) {
                        StudyMarkdown(step.body, order, typography.bodyLarge, marker.copy(color = colorScheme.onSecondaryContainer))
                    }
                }
                // Stays after use: removing it would pull the next section up while it opens.
                if (next != null) FilledTonalButton(onNext, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Next: $next", style = typography.labelLarge.studyText())
                }
                TextButton(onClick = { onSimplify(step.body) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Say this more simply") }
            }
        }
    }
}

/** Kept apart from the body, so its own small changes never rebuild the text below. */
@Composable
private fun StepHeader(label: String, index: Int, active: Boolean, onToggle: () -> Unit) {
    val turn = animateFloatAsState(if (active) 90f else 0f, tween(OPEN_MS), label = "chevron")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = if (active) "Expanded" else "Collapsed" }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = if (active) colorScheme.primary else colorScheme.surfaceContainerHighest,
            contentColor = if (active) colorScheme.onPrimary else colorScheme.onSurface, shape = CircleShape, modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) { Text("${index + 1}", style = typography.labelMedium.studyText()) }
        }
        Text(label, style = typography.titleSmall.studyText(), modifier = Modifier.weight(1f), color = if (active) colorScheme.primary else colorScheme.onSurface)
        Icon(painterResource(Res.drawable.dr_icon_chevron_right), null, Modifier.graphicsLayer { rotationZ = turn.value }, tint = colorScheme.onSurfaceVariant)
    }
}
