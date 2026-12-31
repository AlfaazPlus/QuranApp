package com.quranapp.android.learn

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.AppBar
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_check
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import com.quranapp.android.learn.content.LetterInfo
import com.quranapp.android.learn.content.letterTable
import com.quranapp.android.learn.content.practiceSurahs
import com.quranapp.android.learn.content.ruleTable
import com.quranapp.android.learn.content.vocabularyTable
import com.quranapp.android.locale.appPlatformLocale
import com.quranapp.android.theme.appTypography
import org.jetbrains.compose.resources.painterResource

/** Course, practice and lookup, in the app's language. [start] opens one page directly, for example "lesson:marks-1". */
@Composable
fun LearnScreen(progress: CourseProgress, start: String = "home", bn: Boolean = appPlatformLocale().language == "bn") {
    var page by rememberSaveable { mutableStateOf(start) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Saved, so rotating the phone does not rebuild a review someone is inside.
    var review by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val pages = rememberSaveableStateHolder()
    val tools: @Composable RowScope.() -> Unit = { ArabicSizeButton() }
    fun back() {
        val id = page.substringAfter(':', "")
        page = when (page.substringBefore(':')) {
            "guided" -> QaidaPath.unitFor(id)?.let { "unit:${it.number}" } ?: "extras:0"
            "alphabet", "read", "quiz" -> "unit:$id"
            "extra" -> "extras:0"
            else -> "home"
        }
    }
    BackHandler(page != "home") { back() }

    MaterialTheme(typography = if (bn) bengaliTypography else appTypography) {
        CompositionLocalProvider(LocalBangla provides bn, LocalArabicScale provides savedArabicScale()) {
            val content: @Composable () -> Unit = {
                val arg = page.substringAfter(':', "")
                when (page.substringBefore(':')) {
                    "lesson", "guided", "extra" -> LessonPage(progress, arg, tools) { page = it }
                    "unit" -> UnitPage(QaidaPath.units[arg.toInt() - 1], progress, tools) { page = it }
                    "alphabet" -> AlphabetPage(tools)
                    "read", "quiz" -> {
                        val unit = QaidaPath.units[arg.toInt() - 1]
                        val quiz = page.startsWith("quiz:")
                        val steps = remember { if (quiz) unit.quiz() else unit.reading }
                        StepSession(
                            unit.title.now(), if (quiz) say("Quick quiz", "ছোট কুইজ") else say("Read the examples", "উদাহরণ পড়ুন"),
                            steps, remember { if (quiz) 0 else progress.readAt[unit.number] ?: 0 }, tools,
                            onStep = { if (!quiz) progress.readTo(unit.number, it) }, onFirstAnswer = { _, _ -> },
                            onFinish = { if (quiz) progress.quizFinished(unit.number, it) else progress.readTo(unit.number, 0) }, shortQuiz = quiz,
                        ) { score, missed, again ->
                            if (quiz) SessionResult(null, score, missed, null, {}, again, quickQuiz = true) { back() }
                            else {
                                Text(say("Examples finished", "উদাহরণ শেষ"), style = typography.headlineSmall)
                                Button({ page = "guided:${progress.nextIn(unit).id}" }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                                    Text(say("Try guided practice", "সহায়তা নিয়ে অনুশীলন"))
                                }
                                TextButton({ back() }, Modifier.fillMaxWidth()) { Text(say("Back to lesson", "পাঠে ফিরুন")) }
                            }
                        }
                    }
                    "extras" -> ExtrasPage(progress, tools) { page = it }
                    "review" -> {
                        val keys = remember { review.filter { it in Course.review } }
                        val steps = remember { keys.map(Course.review::getValue) }
                        StepSession(
                            say("Review", "পুনরাবৃত্তি"), say("From earlier lessons", "আগের পাঠ থেকে"), steps, 0, tools,
                            onStep = {}, onFirstAnswer = { step, right -> progress.answered(keys[steps.indexOf(step)], right) }, onFinish = {},
                        ) { score, missed, again -> SessionResult(null, score, missed, null, {}, again) { page = "home" } }
                    }
                    "surah" -> SurahPractice(practiceSurahs.first { it.chapter == arg.toInt() }, tools) { page = "home" }
                    "letter" -> LetterPage(letterTable.first { it.glyph == arg }, tools)
                    else -> LearnHome(progress, tab, { tab = it }, tools, { page = it }) { keys -> review = ArrayList(keys); page = "review" }
                }
            }
            key(page) {
                // Lists reopen where they were left. Lessons and quizzes keep their own place.
                if (page.substringBefore(':') in setOf("home", "unit", "extras", "alphabet")) pages.SaveableStateProvider(page) { content() } else content()
            }
        }
    }
}

@Composable
private fun LessonPage(progress: CourseProgress, id: String, tools: @Composable RowScope.() -> Unit, go: (String) -> Unit) {
    val lesson = remember { Course.lesson(id) ?: Course.lessons.first() }
    val from = remember { if (progress.openLesson == lesson.id) progress.openStep else 0 }
    val unit = QaidaPath.unitFor(lesson.id)
    LaunchedEffect(Unit) { if (progress.openLesson != lesson.id) progress.at(lesson.id, from) }
    StepSession(
        lesson.title.now(), unit?.title?.now() ?: Course.stageOf(lesson.id).title.now(), lesson.steps, from, tools,
        onStep = { progress.at(lesson.id, it) },
        onFirstAnswer = { step, right -> progress.answered(Course.key(lesson, step), right) },
        onFinish = { progress.finished(lesson.id, it) },
    ) { score, missed, again ->
        val sequence = unit?.lessons ?: Course.stageOf(lesson.id).lessons
        val next = sequence.drop(sequence.indexOf(lesson) + 1).firstOrNull()
        val hub = unit?.let { "unit:${it.number}" } ?: "extras:0"
        val nextUnit = unit?.takeIf { next == null }?.let { QaidaPath.units.getOrNull(it.number) }
        SessionResult(
            lesson.goal.now(), score, missed, next?.title?.now() ?: nextUnit?.title?.now(),
            { if (next != null) go("${if (unit != null) "guided" else "extra"}:${next.id}") else nextUnit?.let { go("unit:${it.number}") } },
            again, closeLabel = if (unit != null) say("Back to lesson", "পাঠে ফিরুন") else say("Back to extra lessons", "বাড়তি পাঠে ফিরুন"),
        ) { go(hub) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LearnHome(
    progress: CourseProgress, tab: Int, onTab: (Int) -> Unit, tools: @Composable RowScope.() -> Unit,
    open: (String) -> Unit, startReview: (List<String>) -> Unit,
) {
    var kind by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            Column {
                AppBar(titleContent = { Text(say("Learn to read", "কুরআন পড়া শিখুন"), style = typography.titleLarge) }, shadowElevation = 0.dp, actions = tools)
                SecondaryTabRow(tab, containerColor = colorScheme.surfaceContainer) {
                    listOf(say("Course", "কোর্স"), say("Practice", "অনুশীলন"), say("Look up", "খুঁজুন")).forEachIndexed { i, name ->
                        Tab(tab == i, { onTab(i) }, text = { Text(name, style = typography.labelLarge, maxLines = 1) })
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                contentPadding = PaddingValues(Gutter, padding.calculateTopPadding() + Gutter, Gutter, padding.calculateBottomPadding() + Gutter),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (tab) {
                    0 -> course(progress, open)
                    1 -> practice(progress, open, startReview)
                    else -> lookUp(kind, { kind = it }, open)
                }
            }
        }
    }
}

private fun LazyListScope.course(progress: CourseProgress, open: (String) -> Unit) {
    item("next") { NextLesson(progress, open) }
    item("path-title") {
        val finished = QaidaPath.units.count { it.complete(progress.done) }
        Section(say("Qaida lessons · $finished of 14 finished", "কায়দার পাঠ · ১৪টির মধ্যে ${number(finished, true)}টি শেষ"))
    }
    items(QaidaPath.units, key = { "unit-${it.number}" }) { unit ->
        val finished = unit.complete(progress.done)
        val studied = unit.lessons.count { it.id in progress.done }
        Panel(onClick = { open("unit:${unit.number}") }) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Badge(false, number(unit.number, LocalBangla.current))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(unit.title.now(), style = typography.titleMedium)
                    Text(unit.goal.now(), style = typography.bodyMedium, color = colorScheme.onSurfaceVariant)
                    if (finished || studied > 0) Text(
                        if (finished) say("Finished", "শেষ") else say("$studied of ${unit.lessons.size} sections finished", "${number(unit.lessons.size, true)}টির মধ্যে ${number(studied, true)}টি অংশ শেষ"),
                        style = typography.labelMedium, color = colorScheme.primary,
                    )
                }
                Chevron()
            }
        }
    }
    item("extras") {
        Panel(onClick = { open("extras:0") }) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(say("Tajweed, vocabulary and grammar", "তাজবীদ, শব্দভাণ্ডার ও ব্যাকরণ"), style = typography.titleMedium)
                Text(say("Extra lessons to open when you need them", "প্রয়োজনমতো বাড়তি পাঠ দেখুন"), style = typography.bodyMedium, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun NextLesson(progress: CourseProgress, open: (String) -> Unit) {
    val active = progress.openLesson
    val activeUnit = active?.let(QaidaPath::unitFor)
    val next = activeUnit ?: QaidaPath.units.firstOrNull { !it.complete(progress.done) }
    Surface(Modifier.fillMaxWidth(), shape = shapes.large, color = colorScheme.primaryContainer, contentColor = colorScheme.onPrimaryContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (activeUnit != null) say("Continue where you stopped", "যেখানে থেমেছিলেন") else if (next?.number == 1 && progress.done.isEmpty()) say("Start here", "এখান থেকে শুরু") else if (next != null) say("Your next lesson", "আপনার পরের পাঠ") else say("Course finished", "কোর্স শেষ"), style = typography.labelLarge)
            Text(next?.title?.now() ?: say("Read a surah", "একটি সূরা পড়ুন"), style = typography.headlineSmall)
            Text(next?.goal?.now() ?: say("Try reading a surah aloud, then listen and compare.", "আগে সূরা জোরে পড়ুন, তারপর শুনে মিলিয়ে নিন।"), style = typography.bodyMedium)
            Button({
                open(when {
                    activeUnit != null -> "guided:$active"
                    next != null -> "unit:${next.number}"
                    else -> "surah:1"
                })
            }, Modifier.padding(top = 4.dp).fillMaxWidth().heightIn(min = 52.dp).testTag("start")) {
                Text(if (activeUnit != null) say("Continue", "চালিয়ে যান") else if (next != null) say("Open lesson", "পাঠ খুলুন") else say("Open Al-Fatihah", "সূরা ফাতিহা খুলুন"))
            }
            if (active != null && activeUnit == null) TextButton({ open("extra:$active") }, Modifier.fillMaxWidth()) {
                Text(say("Resume extra lesson", "বাড়তি পাঠ চালিয়ে যান"))
            }
        }
    }
}

@Composable
internal fun Chevron(modifier: Modifier = Modifier) =
    Icon(painterResource(Res.drawable.dr_icon_chevron_right), null, modifier.size(18.dp), tint = colorScheme.onSurfaceVariant)

@Composable
internal fun Badge(done: Boolean, text: String) {
    Box(
        Modifier.sizeIn(minWidth = 40.dp, minHeight = 40.dp).background(if (done) colorScheme.primary.copy(alpha = 0.16f) else colorScheme.surfaceContainerHigh, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Icon(painterResource(Res.drawable.dr_icon_check), say("Done", "শেষ"), Modifier.size(20.dp), tint = colorScheme.primary)
        else Text(text, style = typography.labelLarge, color = colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Section(text: String) = Text(text, Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() }, style = typography.titleMedium)

private fun LazyListScope.practice(progress: CourseProgress, open: (String) -> Unit, startReview: (List<String>) -> Unit) {
    item("review") {
        val due = progress.due()
        val missed = progress.missed()
        val batch = minOf(10, due.size)
        Panel {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(say("Today’s review", "আজকের পুনরাবৃত্তি"), style = typography.titleMedium)
                Text(
                    when {
                        due.isNotEmpty() -> say("${due.size} questions are ready. Seeing them again after a gap helps you remember.", "${number(due.size, true)}টি প্রশ্ন তৈরি। বিরতির পর আবার দেখলে মনে থাকে।")
                        progress.done.isEmpty() && missed.isEmpty() -> say("Finish a lesson first. Its questions will come back here.", "আগে একটি পাঠ শেষ করুন। সেই প্রশ্নগুলো এখানে আবার আসবে।")
                        else -> say("Nothing is due today.", "আজ কিছু বাকি নেই।")
                    },
                    style = typography.bodyLarge,
                )
                if (due.isNotEmpty()) Button({ startReview(progress.due(10)) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(say("Review $batch", "${number(batch, true)}টি দেখুন")) }
                if (missed.isNotEmpty()) OutlinedButton({ startReview(missed.shuffled().take(10)) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(say("Practise what I missed (${missed.size})", "যেগুলো ভুল হয়েছে (${number(missed.size, true)})"))
                }
            }
        }
    }
    item("surahs") {
        Section(say("Read with colors", "রং দেখে পড়ুন"))
        Text(say("Go verse by verse. Tap any word to hear it and see its tajweed.", "এক আয়াত করে পড়ুন। যেকোনো শব্দ চেপে শুনুন ও তাজবীদ দেখুন।"), style = typography.bodyMedium, color = colorScheme.onSurfaceVariant)
    }
    items(practiceSurahs, key = { "s${it.chapter}" }) { surah ->
        Panel(onClick = { open("surah:${surah.chapter}") }) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Badge(false, number(surah.chapter, LocalBangla.current))
                Column(Modifier.weight(1f)) {
                    Text(surah.name.now(), style = typography.titleSmall)
                    Text(say("${surah.verses} verses", "${number(surah.verses, true)} আয়াত"), style = typography.bodySmall, color = colorScheme.onSurfaceVariant)
                }
                Chevron()
            }
        }
    }
}

private fun LazyListScope.lookUp(kind: Int, onKind: (Int) -> Unit, open: (String) -> Unit) {
    item("kinds") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(say("Letters", "হরফ"), say("Tajweed", "তাজবীদ"), say("Words", "শব্দ")).forEachIndexed { i, name -> FilterChip(kind == i, { onKind(i) }, { Text(name) }) }
        }
    }
    when (kind) {
        0 -> item("letters") { LetterTiles(names = true) { open("letter:${letterTable[it].glyph}") } }
        1 -> items(ruleTable, key = { "r${it.hue}" }) { rule ->
            Panel {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rule.title.now(), style = typography.titleMedium, color = rule.hue.color)
                    Text(say("What you see", "যা দেখবেন"), style = typography.labelLarge)
                    Prose(rule.see.now(), style = typography.bodyLarge)
                    Text(say("What you do", "যা করবেন"), style = typography.labelLarge)
                    Prose(rule.doThis.now(), style = typography.bodyLarge)
                    rule.examples.forEach { ExampleRow(it) }
                }
            }
        }
        else -> vocabularyTable.groupBy { it.group }.forEach { (group, words) ->
            item("g${group.en}") { Section(group.now()) }
            itemsIndexed(words, key = { i, _ -> "w${group.en}$i" }) { _, word -> ExampleRow(word.example) }
        }
    }
}

@Composable
private fun LetterPage(letter: LetterInfo, tools: @Composable RowScope.() -> Unit) {
    Scaffold(
        containerColor = colorScheme.background,
        topBar = { AppBar(titleContent = { Text(letter.name.now(), style = typography.titleLarge) }, actions = { AskAi(letter.helpCard(LocalBangla.current)); tools() }) },
    ) { padding ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.padding(padding).widthIn(max = ContentMaxWidth).fillMaxSize().verticalScroll(rememberScrollState()).padding(Gutter),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val g = letter.glyph
                ArabicPanel(if (g == "ء") "ء  أ  إ  ؤ  ئ" else if (g in "ادذرزو") "$g  ـ$g" else "$g  ${g}ـ  ـ${g}ـ  ـ$g")
                PlayLetter(g, Modifier.align(Alignment.CenterHorizontally))
                Fact(say("How it looks", "দেখতে কেমন"), letter.shape.now())
                Fact(say("How it sounds", "শুনতে কেমন"), letter.sound.now())
                Panel {
                    MouthDiagram(letter.place, Modifier.padding(16.dp))
                    Prose(letter.mouth.now(), Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), style = typography.bodyLarge)
                }
                Legend(listOf(if (letter.heavy) Hue.HEAVY else Hue.LIGHT))
                ExampleRow(letter.example)
                Text(say("Easy to mix up with", "যেগুলোর সঙ্গে গুলিয়ে যায়"), Modifier.semantics { heading() }, style = typography.titleMedium)
                letter.confusedWith.forEach { (other, how) -> ExampleRow(Example("$g $other", how)) }
                RecordPanel(hasReciter = letter.example.word != null)
            }
        }
    }
}

@Composable
private fun Fact(title: String, body: String) = Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(title, style = typography.titleSmall)
    Prose(body, style = typography.bodyLarge)
}
