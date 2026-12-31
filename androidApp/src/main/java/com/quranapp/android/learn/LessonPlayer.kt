package com.quranapp.android.learn

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.AppBar

internal val intsSaver = listSaver<SnapshotStateList<Int>, Int>({ it.toList() }, { it.toMutableStateList() })

/**
 * Runs a list of steps. An exercise missed on the first try comes back once at the end.
 * [onFinish] gets the percentage of exercises answered on the first try.
 */
@Composable
internal fun StepSession(
    title: String,
    subtitle: String,
    steps: List<Step>,
    startAt: Int,
    tools: @Composable RowScope.() -> Unit,
    onStep: (Int) -> Unit,
    onFirstAnswer: (Step, Boolean) -> Unit,
    onFinish: (Int) -> Unit,
    shortQuiz: Boolean = false,
    done: @Composable (score: Int, missed: Int, again: () -> Unit) -> Unit,
) {
    val order = rememberSaveable(saver = intsSaver) { steps.indices.toList().toMutableStateList() }
    val missed = rememberSaveable(saver = intsSaver) { mutableStateListOf() }
    val tried = rememberSaveable(saver = intsSaver) { mutableStateListOf() }
    val passed = rememberSaveable(saver = intsSaver) { mutableStateListOf() }
    var at by rememberSaveable { mutableIntStateOf(startAt.coerceIn(0, maxOf(0, steps.lastIndex))) }
    fun score() = if (tried.isEmpty()) 100 else (tried.size - missed.size) * 100 / tried.size
    val step = order.getOrNull(at)?.let { steps[it] }
    val bn = LocalBangla.current
    fun forward() {
        at++
        if (at >= order.size) onFinish(score()) else if (at < steps.size) onStep(at)
    }
    // Skipping is honest: it counts as not known yet and returns in tomorrow's review.
    fun skip() {
        val index = order[at]
        if (index !in tried) {
            tried += index
            missed += index
            onFirstAnswer(steps[index], false)
        }
        forward()
    }
    // The bar has a fixed height, so enlarged titles move into the page instead of being cut off.
    val large = LocalDensity.current.fontScale > 1.3f

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            AppBar(
                titleContent = {
                    if (large) Text(say("Lesson", "পাঠ"), style = typography.titleMedium, maxLines = 1)
                    else Column {
                        Text(title, style = typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle, style = typography.bodySmall, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    if (step != null) key(at) { AskAi(HelpCard("Lesson: $title\n" + step.describe(bn), if (step.isExercise) at in passed else null)) }
                    tools()
                },
            )
        },
        bottomBar = {
            // Skip keeps its space after a right answer, so nothing on the page shifts.
            val skipRow: (@Composable RowScope.() -> Unit)? = if (step == null || !step.isExercise || shortQuiz) null else {
                {
                    val solved = at in passed
                    TextButton(
                        { skip() }, Modifier.weight(1f).heightIn(min = 48.dp).testTag("skip").then(if (solved) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier),
                        enabled = !solved,
                    ) { Text(say("Skip for now", "এখন থাক")) }
                }
            }
            if (step != null) BottomBar(above = skipRow) {
                if (at > 0) {
                    OutlinedButton({ at--; if (at < steps.size) onStep(at) }, Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Text(say("Back", "আগেরটি"), style = typography.labelLarge)
                    }
                }
                Button(
                    { forward() },
                    Modifier.weight(1f).heightIn(min = 52.dp).testTag("continue"), enabled = !step.isExercise || if (shortQuiz) order[at] in tried else at in passed,
                ) { Text(say("Continue", "এগিয়ে যান"), style = typography.labelLarge) }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            key(at) {
                Column(
                    Modifier.padding(padding).widthIn(max = ContentMaxWidth).fillMaxSize().verticalScroll(rememberScrollState()).padding(Gutter),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (step == null) {
                        done(score(), missed.size) {
                            order.clear()
                            order += steps.indices
                            missed.clear()
                            tried.clear()
                            passed.clear()
                            at = 0
                        }
                    } else {
                        // The total never grows. Missed items get their own short count after the lesson.
                        val retry = at >= steps.size
                        val now = if (retry) at - steps.size + 1 else at + 1
                        val total = if (retry) order.size - steps.size else steps.size
                        val position = say("Step $now of $total", "ধাপ ${number(now, true)} / ${number(total, true)}")
                        Row(
                            Modifier.clearAndSetSemantics { contentDescription = position },
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Bar(now.toFloat() / total, Modifier.weight(1f))
                            Text("${number(now, bn)} / ${number(total, bn)}", style = typography.labelMedium, color = colorScheme.onSurfaceVariant)
                        }
                        if (large) Text(title, style = typography.titleSmall, color = colorScheme.onSurfaceVariant)
                        if (retry) Text(say("Lesson done. One more look at what you missed.", "পাঠ শেষ। যা ভুল হয়েছিল, আরেকবার দেখুন।"), style = typography.labelLarge, color = colorScheme.primary)
                        StepView(step) { right ->
                            val index = order[at]
                            if (index !in tried) {
                                tried += index
                                onFirstAnswer(step, right)
                                if (!right) {
                                    missed += index
                                    if (!shortQuiz) order += index
                                }
                            }
                            if (right && at !in passed) passed += at
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BottomBar(above: (@Composable RowScope.() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    Surface(color = colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = Gutter, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (above != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, content = above)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
            }
        }
    }
}

@Composable
internal fun SessionResult(
    goal: String?, score: Int, missed: Int, nextTitle: String?, onNext: () -> Unit, onAgain: () -> Unit,
    quickQuiz: Boolean = false, closeLabel: String = say("Back to the course", "কোর্সে ফিরুন"), onClose: () -> Unit,
) {
    Text(
        if (quickQuiz) say("Quiz finished", "কুইজ শেষ") else if (goal != null) say("Section finished", "অংশ শেষ") else say("Review finished", "পুনরাবৃত্তি শেষ"),
        Modifier.semantics { heading() }, style = typography.displaySmall,
    )
    goal?.let { Prose(it, style = typography.bodyLarge) }
    Panel {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (quickQuiz) say("${score / 20} of 5 correct", "৫টির মধ্যে ${number(score / 20, true)}টি ঠিক")
                else say("$score% right on the first try", "প্রথমবারেই ঠিক ${number(score, true)}%"), style = typography.titleMedium,
            )
            Bar(score / 100f, Modifier.fillMaxWidth(), 8.dp)
            Text(
                if (quickQuiz) say("Open the examples or try again when you’re ready.", "প্রস্তুত হলে উদাহরণ দেখুন বা আবার চেষ্টা করুন।")
                else if (missed == 0) say("These come back in a few days so they stick.", "মনে রাখার জন্য কয়েক দিন পর এগুলো আবার আসবে।")
                else say("Tomorrow’s review will include the $missed you missed.", "ভুল হওয়া ${number(missed, true)}টি কালকের পুনরাবৃত্তিতে আসবে।"),
                style = typography.bodyMedium, color = colorScheme.onSurfaceVariant,
            )
        }
    }
    val wide = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    if (nextTitle != null) Button(onNext, wide) { Text(say("Next: ", "পরের পাঠ: ") + nextTitle, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    OutlinedButton(onAgain, wide) { Text(say("Practise again", "আবার অনুশীলন")) }
    TextButton(onClose, wide) { Text(closeLabel) }
}
