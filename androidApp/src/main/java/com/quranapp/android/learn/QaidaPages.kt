package com.quranapp.android.learn

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.AppBar
import com.quranapp.android.learn.content.LetterInfo
import com.quranapp.android.learn.content.letterTable

/** One thing to do next, small extras under it, then the path in order. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UnitPage(unit: QaidaUnit, progress: CourseProgress, tools: @Composable RowScope.() -> Unit, open: (String) -> Unit) {
    val bn = LocalBangla.current
    val next = progress.nextIn(unit)
    val active = next.id == progress.openLesson
    val completed = unit.lessons.count { it.id in progress.done }
    val finished = completed == unit.lessons.size
    val place = unit.lessons.indexOf(next) + 1
    LearnList(say("Lesson ${unit.number} of 14", "পাঠ ${number(unit.number, true)} / ১৪"), tools) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(unit.title.now(), Modifier.semantics { heading() }, style = typography.headlineMedium)
                Text(unit.goal.now(), style = typography.bodyLarge, color = colorScheme.onSurfaceVariant)
                val status = say("$completed of ${unit.lessons.size} sections done", "${number(unit.lessons.size, true)}টির মধ্যে ${number(completed, true)}টি শেষ")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Bar(completed.toFloat() / unit.lessons.size, Modifier.weight(1f), 8.dp)
                    Text(status, style = typography.labelMedium, color = colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colorScheme.primaryContainer, contentColor = colorScheme.onPrimaryContainer) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (finished && !active) say("All done. Practise from the start", "সব শেষ। শুরু থেকে আবার অনুশীলন")
                        else if (active) say("Continue section $place", "${number(place, true)} নম্বর অংশ চালিয়ে যান")
                        else say("Up next: section $place", "এরপর: ${number(place, true)} নম্বর অংশ"),
                        style = typography.labelLarge,
                    )
                    Prose(next.title.now(), style = typography.titleLarge)
                    Prose(next.goal.now(), style = typography.bodyLarge)
                    Button({ open("guided:${next.id}") }, Modifier.padding(top = 4.dp).fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(if (active) say("Continue", "চালিয়ে যান") else say("Start", "শুরু করুন"))
                    }
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (unit.number == 1) Extra(say("All 29 letters", "সব ২৯টি হরফ")) { open("alphabet:1") }
                val page = progress.readAt[unit.number] ?: 0
                Extra(if (page > 0) say("Examples, page ${page + 1}", "উদাহরণ, পাতা ${number(page + 1, true)}") else say("Examples", "উদাহরণ")) { open("read:${unit.number}") }
                if (unit.hasQuiz) {
                    val best = progress.quizScores[unit.number]
                    Extra(if (best != null) say("Quiz, best $best of 5", "কুইজ, সেরা ${number(best, true)} / ৫") else say("Quiz", "কুইজ")) { open("quiz:${unit.number}") }
                }
            }
        }
        item { Text(say("All sections", "সব অংশ"), Modifier.padding(top = 8.dp).semantics { heading() }, style = typography.titleMedium) }
        item {
            Panel {
                unit.lessons.forEachIndexed { i, lesson ->
                    val here = lesson == next && !finished
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 68.dp), color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Surface({ open("guided:${lesson.id}") }, color = if (here) colorScheme.primary.copy(alpha = 0.10f) else colorScheme.surface) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Badge(lesson.id in progress.done, number(i + 1, bn))
                            Prose(lesson.title.now(), Modifier.weight(1f), style = typography.titleSmall)
                            if (here) Text(say("Next", "এরপর"), style = typography.labelMedium, color = colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Extra(label: String, onClick: () -> Unit) = OutlinedButton(onClick, Modifier.heightIn(min = 48.dp)) { Text(label, style = typography.labelLarge) }

/** Topics open in place: the lessons sit inside their own topic card, numbered, with what is done and where to continue. */
@Composable
internal fun ExtrasPage(tools: @Composable RowScope.() -> Unit, open: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    LearnList(say("Extra lessons", "বাড়তি পাঠ"), tools) {
        for (stage in QaidaPath.extras) {
            item(stage.id) { ActionCard(stage.title.now(), stage.summary.now()) { selected = if (selected == stage.id) null else stage.id } }
            if (selected == stage.id) items(stage.lessons, key = { it.id }) { lesson ->
                ActionCard(lesson.title.now(), lesson.goal.now()) { open("extra:${lesson.id}") }
            }
        }
    }
}

/** The grid scrolls by itself above a fixed detail area, so choosing a letter never moves the page. */
@Composable
internal fun AlphabetPage(tools: @Composable RowScope.() -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        containerColor = colorScheme.background,
        topBar = { AppBar(title = say("Arabic letters", "আরবি হরফ"), shadowElevation = 0.dp, actions = { tools() }) },
        bottomBar = { LetterDetail(letterTable[index]) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = ContentMaxWidth).fillMaxSize().verticalScroll(rememberScrollState()).padding(Gutter)) {
                LetterTiles(selected = index) { index = it }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LetterDetail(letter: LetterInfo) {
    Surface(Modifier.fillMaxWidth().testTag("letter-detail"), color = colorScheme.surfaceContainer) {
        Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.45f).dp)
                    .verticalScroll(rememberScrollState()).padding(horizontal = Gutter, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Letter(letter.glyph, 52)
                    Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                        Text(letter.name.now(), style = typography.titleLarge)
                        SteadyText(letter.shape.now(), letterTable.map { it.shape.now() }, typography.bodyLarge)
                    }
                }
                PlayLetter(letter.glyph, title = say("Listen", "শুনুন"))
            }
        }
    }
}

/** Takes the height of the tallest of [all], so swapping the text never resizes what is around it. */
@Composable
private fun SteadyText(text: String, all: List<String>, style: TextStyle) {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val em = inlineEm()
    BoxWithConstraints {
        val width = constraints.maxWidth
        val tallest = remember(all, style, em, width, measurer) {
            all.maxOf { measurer.measure(annotateArabic(it, em), style.growingFor(it), constraints = Constraints(maxWidth = width)).size.height }
        }
        Prose(text, Modifier.heightIn(min = with(LocalDensity.current) { tallest.toDp() }), style = style)
    }
}

@Composable
private fun LearnList(
    title: String, tools: @Composable RowScope.() -> Unit, content: LazyListScope.() -> Unit,
) {
    Scaffold(topBar = { AppBar(title = title, shadowElevation = 0.dp, actions = tools) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(), contentPadding = PaddingValues(Gutter), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}
