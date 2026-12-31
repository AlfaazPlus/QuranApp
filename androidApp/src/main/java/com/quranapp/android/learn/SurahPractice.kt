package com.quranapp.android.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import com.quranapp.android.activities.ActivityStudy
import com.quranapp.android.components.common.AppBar
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.learn.content.PracticeSurah
import com.quranapp.android.learn.content.ruleTable
import com.quranapp.android.utils.reader.QuranScriptUtils
import kotlinx.coroutines.CancellationException

/** Reads a short surah verse by verse, with tajweed colors worked out from the app's own text. */
@Composable
internal fun SurahPractice(surah: PracticeSurah, tools: @Composable RowScope.() -> Unit, onDone: () -> Unit) {
    var verse by rememberSaveable { mutableIntStateOf(1) }
    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            AppBar(
                titleContent = {
                    Column {
                        Text(surah.name.now(), style = typography.titleMedium)
                        Text(say("Verse $verse of ${surah.verses}", "আয়াত ${number(verse, true)} / ${number(surah.verses, true)}"), style = typography.bodySmall, color = colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    val context = LocalContext.current
                    AskAiIcon(say("What does this verse mean? Ask AI", "এই আয়াতের অর্থ? AI-কে জিজ্ঞেস করুন")) { ActivityStudy.open(context, surah.chapter, verse) }
                    tools()
                },
            )
        },
        bottomBar = {
            BottomBar {
                if (verse > 1) OutlinedButton({ verse-- }, Modifier.weight(1f).heightIn(min = 52.dp)) { Text(say("Back", "আগেরটি")) }
                Button({ if (verse < surah.verses) verse++ else onDone() }, Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(if (verse < surah.verses) say("Next verse", "পরের আয়াত") else say("Finish", "শেষ করুন"))
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            key(verse) {
                Column(
                    Modifier.padding(padding).widthIn(max = ContentMaxWidth).fillMaxSize().verticalScroll(rememberScrollState()).padding(Gutter),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) { VersePractice(surah, verse) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VersePractice(surah: PracticeSurah, verse: Int) {
    var colors by rememberSaveable { mutableStateOf(true) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    // Null while loading, empty when the text could not be read.
    val words by produceState<List<String>?>(null, surah.chapter, verse) {
        value = try {
            DatabaseProvider.getQuranRepository().getWordsForAyah(surah.chapter, verse, QuranScriptUtils.SCRIPT_UTHMANI)
                .map { it.text }.filterNot(TajweedEngine::isVerseNumber)
        } catch (stop: CancellationException) {
            throw stop
        } catch (_: Exception) {
            emptyList()
        }
    }
    val marks = remember(words) { words?.let(TajweedEngine::mark).orEmpty() }
    val text = words
    if (text == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    if (text.isEmpty()) {
        Text(say("The Quran text is not ready yet. Open the reader once, then come back.", "কুরআনের লেখা এখনো তৈরি হয়নি। একবার রিডার খুলে আবার আসুন।"), style = typography.bodyLarge)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(say("Tap a word to hear it and see its rules.", "শুনতে ও নিয়ম দেখতে শব্দে চাপুন।"), Modifier.weight(1f), style = typography.bodyMedium, color = colorScheme.onSurfaceVariant)
        FilterChip(colors, { colors = !colors }, { Text(say("Colors", "রং")) })
    }
    Panel { BoxWithConstraints {
        val verseStyle = fittedArabic(text.joinToString(" "), 40, maxWidth - 36.dp, uthmani = true)
        RightToLeft {
            FlowRow(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.Center) {
                text.forEachIndexed { i, word ->
                    Surface(
                        { picked = i }, shape = shapes.small,
                        color = if (picked == i) colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                        border = if (picked == i) BorderStroke(1.dp, colorScheme.primary) else null,
                    ) {
                        Text(
                            painted(word, if (colors) marks.filter { it.word == i } else emptyList()),
                            Modifier.padding(horizontal = 6.dp), style = verseStyle,
                        )
                    }
                }
            }
        }
    } }
    if (colors) Legend(marks.map { it.hue })
    if (picked in text.indices) WordRules(text[picked], marks.filter { it.word == picked }, "${surah.chapter}:$verse:${picked + 1}")
    WatchFor(surah, text)
    RecordPanel()
    Text(
        say("Colors show joined reading with a stop at the end of the verse. A teacher’s correction always comes first.", "রং দেখায় মিলিয়ে পড়া এবং আয়াতের শেষে থামা। শিক্ষকের সংশোধনই আগে মানবেন।"),
        style = typography.bodySmall, color = colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun painted(word: String, marks: List<TajweedMark>): AnnotatedString {
    val paint = marks.map { Triple(it.start, it.end, it.hue.color) }
    return buildAnnotatedString {
        append(word)
        paint.forEach { (a, b, c) -> addStyle(SpanStyle(color = c), a, b) }
    }
}

@Composable
private fun WordRules(word: String, marks: List<TajweedMark>, ref: String) {
    Panel(border = colorScheme.primary.copy(alpha = 0.5f)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                Text(painted(word, marks), Modifier.fillMaxWidth(), style = fittedArabic(word, 52, maxWidth, uthmani = true))
            }
            PlayWord(ref, Modifier.align(Alignment.CenterHorizontally))
            if (marks.isEmpty()) Text(say("No colored rule here. Read every mark as written.", "এখানে রঙিন কোনো নিয়ম নেই। যেমন লেখা, তেমন পড়ুন।"), style = typography.bodyLarge)
            marks.map { it.hue }.distinct().forEach { hue ->
                ruleTable.firstOrNull { it.hue == hue }?.let { rule ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(rule.title.now(), style = typography.titleSmall, color = hue.color)
                        Prose(rule.doThis.now(), style = typography.bodyLarge)
                    }
                }
            }
        }
    }
}

/** Letters without marks, so the lesson spelling and the Quran text can be compared. */
private fun baseLetters(word: String) = word.mapNotNull {
    when (it) {
        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
        'ـ' -> null
        in 'ء'..'ي' -> it
        else -> null
    }
}.joinToString("")

/** The same words as they are written in [verse], or null when they are not in it. */
internal fun wordsInVerse(verse: List<String>, run: String): String? {
    val want = run.split(' ').filter(String::isNotEmpty).map(::baseLetters)
    val have = verse.map(::baseLetters)
    val at = (0..have.size - want.size).firstOrNull { have.subList(it, it + want.size) == want } ?: return null
    return verse.subList(at, at + want.size).joinToString(" ")
}

/** Only points at words in the verse on screen, copied from it, so both match exactly. */
@Composable
private fun WatchFor(surah: PracticeSurah, verse: List<String>) {
    val here = remember(surah, verse) {
        surah.watchFor.filter { (_, text) -> ArabicRun.findAll(text.en).any { wordsInVerse(verse, it.value) != null } }
    }
    if (here.isEmpty()) return
    Panel {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(say("Watch for this here", "এই আয়াতে খেয়াল করুন"), style = typography.titleSmall)
            here.forEach { (hue, text) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(hue.label.now(), style = typography.labelLarge, color = hue.color)
                    Prose(text.now(), style = typography.bodyLarge) { wordsInVerse(verse, it) }
                }
            }
        }
    }
}
