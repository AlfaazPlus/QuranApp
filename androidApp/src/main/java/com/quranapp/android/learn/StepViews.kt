package com.quranapp.android.learn

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_check
import com.quranapp.android.generated.resources.dr_icon_close
import com.quranapp.android.generated.resources.ic_mic
import com.quranapp.android.generated.resources.ic_pause
import com.quranapp.android.generated.resources.ic_play
import com.quranapp.android.learn.content.letterTable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import kotlin.random.Random

/** [onAnswer] reports each attempt. The first true lets the learner continue. */
@Composable
internal fun StepView(step: Step, onAnswer: (Boolean) -> Unit) {
    when (step) {
        is Teach -> TeachView(step)
        is Choose -> ChooseView(step, onAnswer)
        is Listen -> ListenView(step, onAnswer)
        is Match -> MatchView(step, onAnswer)
        is Tap -> TapView(step, onAnswer)
        is Build -> BuildView(step, onAnswer)
        is Speak -> SpeakView(step)
        is Drill -> DrillView(step)
    }
}

@Composable
private fun Heading(text: String) =
    Prose(text, style = typography.titleLarge, modifier = Modifier.semantics { heading() })

@Composable
private fun Body(text: String) = Prose(text, style = typography.bodyLarge.copy(lineHeight = 28.sp))

/** The Arabic being discussed, large and colored. Several forms get equal columns. */
@Composable
internal fun ArabicPanel(arabic: String, spans: List<Span> = emptyList(), word: String? = null) {
    val parts = arabic.split("  ").filter(String::isNotBlank)
    Panel {
        if (parts.size == 1 && ' ' in arabic.trim()) {
            val length = arabic.visibleLength()
            val size = if (length <= 10) 60 else if (length <= 24) 42 else 34
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(colored(arabic, spans), Modifier.fillMaxWidth(), style = fittedArabic(arabic, size, maxWidth))
            }
        } else {
            val labels = if (parts.any { 'ـ' in it }) parts.map { formLabel(it) } else null
            InkForms(parts, spans, if (parts.size > 1) 48 else if (arabic.visibleLength() <= 10) 60 else 42, labels)
        }
        if (word != null) PlayWord(word, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp))
    }
}

@Composable
internal fun RightToLeft(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)

@Composable
private fun formLabel(form: String) = when {
    form.startsWith('ـ') && form.endsWith('ـ') -> say("Middle", "মাঝে")
    form.endsWith('ـ') -> say("Start", "শুরুতে")
    form.startsWith('ـ') -> say("End", "শেষে")
    else -> say("Alone", "একা")
}

/** Only one recording plays at a time. */
private var playingNow: WordPlayback? = null

/** Quran.com word recording. [plain] shows only the icon. */
@Composable
internal fun PlayWord(word: String, modifier: Modifier = Modifier, plain: Boolean = false) {
    RecordingControl(word, modifier, plain) { player, slow ->
        pronunciationUrl(word)?.let { player.play(it, slow) }
    }
}

@Composable
internal fun PlayLetter(glyph: String, modifier: Modifier = Modifier, title: String? = null) {
    val resource = letterRecordings.getValue(glyph)
    val label = title ?: if (glyph == "ء") say("Hear hamzah", "হামযা শুনুন")
        else say("Hear the letter and its sounds", "হরফ ও তার ধ্বনি শুনুন")
    PlayLocalRecording(resource, label, modifier)
}

@Composable
private fun PlayLocalRecording(resource: Int, title: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    RecordingControl(resource, modifier, plain = false, title = title) { player, slow ->
        player.play(context, resource, slow)
    }
}

@Composable
private fun RecordingControl(
    source: Any,
    modifier: Modifier,
    plain: Boolean,
    title: String? = null,
    play: (WordPlayback, Boolean) -> Unit,
) {
    val playback = remember(source) { WordPlayback() }
    DisposableEffect(playback) {
        onDispose {
            playback.stop()
            if (playingNow === playback) playingNow = null
        }
    }
    LaunchedEffect(playback.status) {
        if (playback.status == AudioStatus.Loading) {
            delay(15_000)
            playback.timeout()
        }
    }
    val busy = playback.status == AudioStatus.Loading || playback.status == AudioStatus.Playing
    val failed = playback.status == AudioStatus.Failed
    fun toggle(slow: Boolean = false) {
        if (busy) return playback.stop()
        if (playingNow !== playback) playingNow?.stop()
        playingNow = playback
        play(playback, slow)
    }
    val icon = painterResource(if (busy) Res.drawable.ic_pause else Res.drawable.ic_play)
    val label = when {
        playback.status == AudioStatus.Loading -> say("Loading", "লোড হচ্ছে")
        busy -> say("Stop", "থামান")
        failed -> say("Try again", "আবার চেষ্টা")
        else -> title ?: say("Listen", "শুনুন")
    }
    if (plain) {
        IconButton({ toggle() }, modifier.size(48.dp)) {
            Icon(icon, label, Modifier.size(20.dp), tint = if (failed) colorScheme.error else colorScheme.primary)
        }
        return
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.Center) {
            FilledTonalButton({ toggle() }, Modifier.heightIn(min = 48.dp)) {
                Icon(icon, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(label)
            }
            if (playback.speedSupported) TextButton({ toggle(slow = true) }, Modifier.heightIn(min = 48.dp), enabled = !busy) { Text(say("Slower", "ধীরে")) }
        }
        if (failed) Text(
            if (title == null) say("Needs an internet connection.", "ইন্টারনেট সংযোগ দরকার।")
            else say("Couldn’t play this recording.", "রেকর্ডিংটি চালানো যায়নি।"),
            style = typography.bodySmall, color = colorScheme.error,
        )
    }
}

@Composable
private fun TeachView(step: Teach) {
    Heading(step.title.now())
    step.place?.let { Panel { MouthDiagram(it, Modifier.padding(16.dp)) } }
    step.arabic?.let { ArabicPanel(it, step.spans, step.word) }
    Body(step.body.now())
    step.examples.forEach { ExampleRow(it) }
    Legend(step.spans.map { it.hue } + step.examples.flatMap { e -> e.spans.map { it.hue } })
}

@Composable
internal fun ExampleRow(example: Example) {
    Panel {
        if (example.arabic.visibleLength() > 9 || largeText()) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    Text(colored(example.arabic, example.spans), Modifier.fillMaxWidth(), style = fittedArabic(example.arabic, 34, maxWidth))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Prose(example.label.now(), Modifier.weight(1f), style = typography.bodyLarge)
                    example.word?.let { PlayWord(it, plain = true) }
                }
            }
        } else {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.width(112.dp).heightIn(min = 60.dp).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    InkText(colored(example.arabic, example.spans), arabicStyle(34))
                }
                Prose(example.label.now(), Modifier.weight(1f), style = typography.bodyLarge)
                example.word?.let { PlayWord(it, plain = true) }
            }
        }
    }
}

/** Says what happened and why, then scrolls itself into view. */
@Composable
internal fun Feedback(right: Boolean, title: String, why: String, arabic: String? = null) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(title, why) {
        // Wait until the new height has been laid out.
        repeat(2) { withFrameNanos {} }
        requester.bringIntoView()
    }
    val accent = if (right) colorScheme.primary else colorScheme.error
    Surface(
        Modifier.fillMaxWidth().bringIntoViewRequester(requester).testTag("feedback").semantics { liveRegion = LiveRegionMode.Polite },
        shape = shapes.medium, color = accent.copy(alpha = 0.10f), contentColor = colorScheme.onSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(if (right) Res.drawable.dr_icon_check else Res.drawable.dr_icon_close), null, Modifier.size(20.dp), tint = accent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Prose(title, style = typography.titleSmall)
                arabic?.let { Text(it, style = arabicStyle(32)) }
                Prose(why, style = typography.bodyLarge.copy(lineHeight = 26.sp))
            }
        }
    }
}

@Composable
private fun Choices(options: List<String>, correct: Int, picked: Int, onPick: (Int) -> Unit, explain: @Composable () -> Unit) {
    val tiles = !largeText() && options.size <= 3 && options.all { it.isArabicOnly() && it.visibleLength() <= 3 }
    if (tiles) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { i, text -> Choice(text, picked == i, i == correct, i, Modifier.weight(1f).fillMaxHeight(), options) { onPick(i) } }
        }
        if (picked >= 0) explain()
    } else {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { i, text ->
                Choice(text, picked == i, i == correct, i, Modifier.fillMaxWidth()) { onPick(i) }
                // Stacked answers keep the reason right under the one that was tapped.
                if (picked == i) explain()
            }
        }
    }
}

@Composable
private fun Choice(text: String, selected: Boolean, right: Boolean, index: Int, modifier: Modifier, tiles: List<String>? = null, onClick: () -> Unit) {
    val accent = if (right) colorScheme.primary else colorScheme.error
    val arabic = text.isArabicOnly()
    val state = if (right) say("Correct", "সঠিক") else say("Not correct", "সঠিক নয়")
    Surface(
        modifier.testTag("choice-$index").clip(shapes.medium).selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics { if (selected) stateDescription = state },
        shape = shapes.medium, color = if (selected) accent.copy(alpha = 0.12f) else colorScheme.surface, contentColor = colorScheme.onSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else colorScheme.outlineVariant),
    ) {
        Box(Modifier.heightIn(min = if (arabic) 88.dp else 56.dp).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            if (tiles != null) InkText(AnnotatedString(text), arabicStyle(44), group = tiles)
            else if (arabic) Text(text, Modifier.fillMaxWidth(), style = arabicStyle(if (text.visibleLength() > 14) 36 else 44))
            else Prose(text, Modifier.fillMaxWidth().padding(end = 24.dp), style = typography.bodyLarge)
            // Shape as well as color shows the result.
            if (selected) Icon(painterResource(if (right) Res.drawable.dr_icon_check else Res.drawable.dr_icon_close), null, Modifier.align(Alignment.TopEnd).size(18.dp), tint = accent)
        }
    }
}

@Composable
private fun rightTitle() = say("That’s right", "ঠিক হয়েছে")

@Composable
private fun wrongTitle() = say("Not this one", "এটি নয়")

@Composable
private fun ChooseView(step: Choose, onAnswer: (Boolean) -> Unit) {
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    Heading(step.question.now())
    step.arabic?.let { ArabicPanel(it, step.spans, step.word) }
    Choices(step.options.map { it.text.now() }, step.correct, picked, { if (picked != step.correct) { picked = it; onAnswer(it == step.correct) } }) {
        val right = picked == step.correct
        val chosen = step.options[picked].text.now()
        val expected = step.options[step.correct].text.now()
        val explanation = step.options[picked].why.now()
        Feedback(
            right,
            if (right) rightTitle() else say("You chose $chosen", "আপনি বেছেছেন $chosen"),
            if (right) explanation else explanation + "\n" + say("Look for $expected next.", "এবার $expected খুঁজুন।"),
            arabic = expected.takeIf { !right && it.isArabicOnly() },
        )
    }
    Legend(step.spans.map { it.hue })
}

@Composable
private fun ListenView(step: Listen, onAnswer: (Boolean) -> Unit) {
    var picked by remember { mutableIntStateOf(-1) }
    Heading(say("Listen. Which word do you hear?", "শুনুন। কোন শব্দটি শুনলেন?"))
    Panel { PlayWord(step.options[step.correct].word!!, Modifier.align(Alignment.CenterHorizontally).padding(24.dp)) }
    if (picked != step.correct) Text(say("Can’t listen right now? Skip it and it comes back later.", "এখন শুনতে পারছেন না? বাদ দিন, পরে আবার আসবে।"), style = typography.bodyMedium, color = colorScheme.onSurfaceVariant)
    Choices(step.options.map { it.arabic }, step.correct, picked, { if (picked != step.correct) { picked = it; onAnswer(it == step.correct) } }) {
        if (picked == step.correct) Feedback(true, rightTitle(), step.why.now())
        else {
            val heard = step.options[picked]
            Feedback(
                false, wrongTitle(),
                say("You picked “${heard.label.en}”. Play it below, then play the first one again.", "আপনি বেছেছেন “${heard.label.bn}”। নিচে এটি শুনুন, তারপর প্রথমটি আবার শুনুন।"),
            )
            ExampleRow(heard)
        }
    }
}

/** A small, stable matching board: see the letter and all choices in one glance. */
@Composable
private fun MatchView(step: Match, onAnswer: (Boolean) -> Unit) {
    val order = remember(step) {
        val plain = step.pairs.indices.toList()
        plain.shuffled(Random(step.pairs.first().arabic.hashCode())).let { if (it == plain) it.reversed() else it }
    }
    val done = rememberSaveable(saver = intsSaver) { mutableStateListOf() }
    var wrong by rememberSaveable { mutableIntStateOf(-1) }
    var misses by rememberSaveable { mutableIntStateOf(0) }
    val current = step.pairs.indices.firstOrNull { it !in done }
    fun choose(i: Int) {
        val asked = step.pairs.indices.firstOrNull { it !in done } ?: return
        if (i in done) return
        if (i == asked) {
            done += i
            wrong = -1
            misses = 0
            if (done.size == step.pairs.size) onAnswer(true)
        } else {
            wrong = i
            misses++
            onAnswer(false)
        }
    }
    Heading(step.question.now())
    val asked = step.pairs[current ?: step.pairs.lastIndex]
    val picked = step.pairs.getOrNull(wrong)
    val message = when {
        current == null -> say("All matched. You can continue.", "সব মিলেছে। এগিয়ে যান।")
        picked == null -> say("Choose its match", "মিলটি বেছে নিন")
        misses >= 2 -> say("Try the outlined answer", "দাগ দেওয়া উত্তরটি চাপুন")
        else -> say("${picked.label.en} belongs to ${picked.arabic}. Try again.", "${picked.label.bn} মেলে ${picked.arabic} এর সঙ্গে। আবার চেষ্টা করুন।")
    }
    MatchPrompt(asked, done.size, step.pairs.size, current == null, wrong >= 0, message)
    val columns = if (LocalDensity.current.fontScale > 1.5f) 1 else 2
    // Keep each choice in the same cell throughout the round, including after a match.
    order.chunked(columns).forEach { indices ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            indices.forEach { i ->
                MatchTile(step.pairs[i], i in done, wrong == i, misses >= 2 && i == current,
                    Modifier.weight(1f).testTag("match-$i")) { choose(i) }
            }
            repeat(columns - indices.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun MatchPrompt(asked: Example, progress: Int, total: Int, done: Boolean, wrong: Boolean, message: String) {
    val accent = if (wrong) colorScheme.error else colorScheme.primary
    Panel(border = if (wrong || done) accent else colorScheme.outlineVariant) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(say("${progress + if (done) 0 else 1} of $total", "${number(progress + if (done) 0 else 1, true)} / ${number(total, true)}"),
                style = typography.labelMedium, color = colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(colored(asked.arabic, asked.spans), Modifier.fillMaxWidth().testTag("match-letter"),
                        style = fittedArabic(asked.arabic, 54, maxWidth), maxLines = 1)
                }
                asked.word?.let { PlayWord(it, plain = true) }
            }
            Box(Modifier.fillMaxWidth().then(if (LocalDensity.current.fontScale <= 1.5f) Modifier.height(56.dp) else Modifier.heightIn(min = 56.dp)),
                contentAlignment = Alignment.CenterStart) {
                Text(message, Modifier.fillMaxWidth().testTag("match-status").semantics { liveRegion = LiveRegionMode.Polite },
                    style = typography.bodyMedium, color = if (wrong) accent else colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MatchTile(pair: Example, done: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = if (wrong) colorScheme.error else colorScheme.primary
    val label = pair.label.now()
    val matchedState = say("Matched", "মিলেছে")
    val retryState = say("Try again", "আবার চেষ্টা করুন")
    Surface(
        modifier.clip(shapes.medium).selectable(done, enabled = !done, role = Role.Button, onClick = onClick)
            .semantics { if (done) stateDescription = matchedState else if (wrong) stateDescription = retryState },
        shape = shapes.medium, contentColor = colorScheme.onSurface,
        color = if (done || wrong) accent.copy(alpha = 0.10f) else colorScheme.surface,
        border = BorderStroke(if (wrong || hint) 2.dp else 1.dp, if (done || wrong || hint) accent else colorScheme.outlineVariant),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (label.isArabicOnly()) Text(label, Modifier.weight(1f), style = arabicStyle(28))
            else Prose(label, Modifier.weight(1f), style = typography.titleMedium)
            if (done) Icon(painterResource(Res.drawable.dr_icon_check), null, Modifier.size(20.dp), tint = accent)
            if (wrong) Icon(painterResource(Res.drawable.dr_icon_close), null, Modifier.size(20.dp), tint = accent)
        }
    }
}

/** Each letter together with its marks. */
internal fun letterRanges(text: String): List<IntRange> {
    val out = mutableListOf<IntRange>()
    text.forEachIndexed { i, c ->
        val mark = c in '\u064B'..'\u065F' || c == '\u0670' || (c in '\u06D6'..'\u06ED' && c != '\u06E5' && c != '\u06E6')
        when {
            c == ' ' || c == 'ـ' -> Unit
            mark && out.isNotEmpty() -> out[out.lastIndex] = out.last().first..i
            else -> out += i..i
        }
    }
    return out
}

private fun letterName(cluster: String): Txt = when (val base = cluster.first()) {
    'ٱ', 'ى', 'آ' -> Txt("Alif", "আলিফ")
    'ة' -> Txt("Round tā", "গোল তা")
    'أ', 'إ', 'ؤ', 'ئ' -> Txt("Hamzah", "হামযা")
    else -> letterTable.firstOrNull { it.glyph == base.toString() }?.name ?: Txt(cluster, cluster)
}

@Composable
private fun TapView(step: Tap, onAnswer: (Boolean) -> Unit) {
    val targets = remember { step.targets.mapNotNull { s -> spanRange(step.arabic, s)?.let { it to s } } }
    val letters = remember { letterRanges(step.arabic) }
    val found = remember { mutableStateListOf<Span>() }
    var wrong by remember { mutableIntStateOf(-1) }
    var misses by remember { mutableIntStateOf(0) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    fun choose(i: Int) {
        if (found.size == targets.size) return
        val here = targets.filter { (range, _) -> letters[i].first <= range.last && letters[i].last >= range.first }
        val fresh = here.firstOrNull { it.second !in found }
        if (fresh != null) {
            found += fresh.second
            wrong = -1
            if (found.size == targets.size) onAnswer(true)
        } else if (here.isEmpty()) {
            wrong = i
            misses++
            onAnswer(false)
        }
    }
    val bn = LocalBangla.current
    val pick by rememberUpdatedState<(Int) -> Unit> { choose(it) }
    val guide = colorScheme.outline
    val missColor = colorScheme.error
    val painted = colored(step.arabic, found).let { text ->
        if (wrong < 0) text else buildAnnotatedString { append(text); addStyle(SpanStyle(color = missColor), letters[wrong].first, letters[wrong].last + 1) }
    }
    Heading(step.question.now())
    Text(
        say("Found ${found.size} of ${targets.size}", "${number(targets.size, true)}টির মধ্যে ${number(found.size, true)}টি পেয়েছেন"),
        style = typography.labelLarge, color = colorScheme.onSurfaceVariant,
    )
    Panel { BoxWithConstraints {
        Text(
            painted, style = fittedArabic(step.arabic, if (step.arabic.visibleLength() > 14) 44 else 60, maxWidth - 24.dp), onTextLayout = { layout = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp).testTag("tap-text")
                .drawBehind {
                    // A short line under every letter shows that each one can be tapped, without giving the answer.
                    val drawn = layout ?: return@drawBehind
                    letters.forEach { r ->
                        val box = drawn.getBoundingBox(r.first)
                        val inset = minOf(3.dp.toPx(), box.width / 4)
                        val y = box.bottom - 2.dp.toPx()
                        if (box.width > 0f) drawLine(guide, Offset(box.left + inset, y), Offset(box.right - inset, y), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
                .pointerInput(step) {
                    detectTapGestures { at ->
                        // Nearest letter to the finger, so thin letters are still easy to hit.
                        val drawn = layout ?: return@detectTapGestures
                        letters.indices.minByOrNull { letterDistance(drawn, letters[it], at) }?.let { pick(it) }
                    }
                }
                .semantics {
                    customActions = letters.mapIndexed { i, r ->
                        CustomAccessibilityAction("${number(i + 1, bn)}: ${letterName(step.arabic.substring(r)).get(bn)}") { pick(i); true }
                    }
                },
        )
    } }
    if (wrong >= 0) {
        val cluster = step.arabic.substring(letters[wrong])
        val name = letterName(cluster)
        Feedback(
            false, say("You tapped ${name.en}", "আপনি ${name.bn} চেপেছেন"),
            say("It is marked red above. Look for a different letter.", "ওপরে লাল দেখানো হয়েছে। অন্য হরফ খুঁজুন।"), cluster,
        )
        if (misses >= 2) ShowMe { found.clear(); found.addAll(targets.map { it.second }); wrong = -1; onAnswer(true) }
    }
    if (found.size == targets.size) Feedback(true, rightTitle(), step.why.now())
    Legend(found.map { it.hue })
}

/** Offered after two misses. The step still returns in review, so nothing is lost by using it. */
@Composable
private fun ShowMe(onClick: () -> Unit) = OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("show-me")) {
    Text(say("Show me", "দেখিয়ে দিন"), style = typography.labelLarge)
}

private fun letterDistance(layout: TextLayoutResult, letter: IntRange, at: Offset): Float {
    val box = layout.getBoundingBox(letter.first)
    val dx = maxOf(box.left - at.x, at.x - box.right, 0f)
    val dy = maxOf(box.top - at.y, at.y - box.bottom, 0f)
    return dx + dy * 3
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildView(step: Build, onAnswer: (Boolean) -> Unit) {
    val pool = remember {
        val order = step.parts.indices.toList()
        order.shuffled(Random(step.parts.hashCode())).let { if (it == order) it.reversed() else it }
    }
    val placed = rememberSaveable(saver = intsSaver) { mutableStateListOf() }
    var wrong by rememberSaveable { mutableIntStateOf(-1) }
    var misses by rememberSaveable { mutableIntStateOf(0) }
    val complete = placed.size == step.parts.size
    fun place(i: Int) {
        placed += i
        wrong = -1
        misses = 0
        if (placed.size == step.parts.size) onAnswer(true)
    }
    Heading(step.question.now())
    if (!complete) Text(
        if (placed.isEmpty()) say("Tap the part you read first.", "যে অংশ আগে পড়বেন সেটি চাপুন।")
        else say("${placed.size} of ${step.parts.size} placed. Which comes next?", "${number(step.parts.size, true)}টির মধ্যে ${number(placed.size, true)}টি বসেছে। এরপর কোনটি?"),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = typography.bodyLarge, color = colorScheme.onSurfaceVariant,
    )
    Panel(Modifier.testTag("built")) {
        RightToLeft {
            FlowRow(Modifier.fillMaxWidth().heightIn(min = 96.dp).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (placed.isEmpty()) Text(say("The first part goes here, on the right.", "প্রথম অংশ এখানে, ডান পাশে বসবে।"), style = typography.bodyMedium.copy(textDirection = TextDirection.Ltr), color = colorScheme.onSurfaceVariant)
                placed.forEach { Text(step.parts[it], style = arabicStyle(38), color = colorScheme.primary) }
            }
        }
    }
    // Used pieces fade but keep their space, so the others never jump under the finger.
    if (!complete) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        pool.forEach { i ->
            val used = i in placed
            Surface(
                onClick = {
                    // Repeated words are interchangeable.
                    if (step.parts[i] == step.parts[placed.size]) place(i)
                    else {
                        wrong = i
                        misses++
                        onAnswer(false)
                    }
                },
                modifier = if (used) Modifier.alpha(0.2f).clearAndSetSemantics { } else Modifier, enabled = !used,
                shape = shapes.medium, color = colorScheme.surface,
                border = BorderStroke(if (wrong == i) 2.dp else 1.dp, if (wrong == i) colorScheme.error else colorScheme.outlineVariant),
            ) { Text(step.parts[i], Modifier.widthIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 4.dp), style = arabicStyle(34)) }
        }
    }
    if (wrong >= 0) {
        val part = step.parts[wrong]
        val before = placed.lastOrNull()?.let { step.parts[it] }
        Feedback(
            false, say("Not yet", "এখনই নয়"),
            if (before == null) say("$part comes later. Look for the part that starts it.", "$part পরে আসবে। শুরুর অংশটি খুঁজুন।")
            else say("$part comes later. What follows $before?", "$part পরে আসবে। $before এর পরে কোনটি?"),
        )
        if (misses >= 2) ShowMe { pool.firstOrNull { it !in placed && step.parts[it] == step.parts[placed.size] }?.let { place(it) } }
    }
    if (complete) Feedback(true, rightTitle(), step.why.now())
}

@Composable
private fun SpeakView(step: Speak) {
    Heading(say("Say it aloud", "জোরে পড়ুন"))
    ArabicPanel(step.arabic, step.spans, step.word)
    Body(step.tip.now())
    RecordPanel(hasReciter = step.word != null)
    Legend(step.spans.map { it.hue })
}

/** Records on the phone only. There is no automatic score. */
@Composable
internal fun RecordPanel(hasReciter: Boolean = true) {
    val context = LocalContext.current
    val voice = remember { VoiceRecorder(context.applicationContext) }
    var denied by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        denied = !allowed
        if (allowed) voice.record()
    }
    DisposableEffect(voice) { onDispose { voice.close() } }
    val state = voice.state
    Panel {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                when (state) {
                    VoiceRecorder.State.Recording -> say("Recording. Read it now.", "রেকর্ড হচ্ছে। এখন পড়ুন।")
                    VoiceRecorder.State.Ready, VoiceRecorder.State.Playing ->
                        if (hasReciter) say("Play the reciter, then yourself. Listen for one difference.", "আগে কারীর পড়া শুনুন, তারপর নিজেরটি। একটি পার্থক্য খুঁজুন।")
                        else say("Play it back while you look at each mark.", "প্রতিটি চিহ্ন দেখতে দেখতে নিজের পড়া শুনুন।")
                    VoiceRecorder.State.Failed -> say("Recording did not work. Try again.", "রেকর্ড হয়নি। আবার চেষ্টা করুন।")
                    VoiceRecorder.State.Empty -> say("Record yourself, then listen back.", "নিজের পড়া রেকর্ড করে শুনুন।")
                },
                style = typography.bodyLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state == VoiceRecorder.State.Recording || state == VoiceRecorder.State.Playing) {
                    Button({ voice.stop() }, Modifier.heightIn(min = 48.dp)) { Text(say("Stop", "থামান")) }
                } else {
                    FilledTonalButton({
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) voice.record()
                        else ask.launch(Manifest.permission.RECORD_AUDIO)
                    }, Modifier.heightIn(min = 48.dp)) {
                        Icon(painterResource(Res.drawable.ic_mic), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (state == VoiceRecorder.State.Ready) say("Record again", "আবার রেকর্ড") else say("Record", "রেকর্ড"))
                    }
                    if (state == VoiceRecorder.State.Ready) OutlinedButton({ voice.play() }, Modifier.heightIn(min = 48.dp)) { Text(say("Play mine", "আমারটি শুনুন")) }
                }
            }
            Text(
                if (denied) say("Microphone access is off. You can still read aloud and continue.", "মাইক্রোফোনের অনুমতি নেই। তবু জোরে পড়ে এগোতে পারেন।")
                else say("The recording stays on this phone and is deleted when you leave this page.", "রেকর্ড এই ফোনেই থাকে, পাতা ছাড়লে মুছে যায়।"),
                style = typography.bodySmall, color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A qaida page. The chosen cell is spelled one part at a time above the grid. */
@Composable
private fun DrillView(step: Drill) {
    var cell by remember { mutableIntStateOf(0) }
    var shown by remember { mutableIntStateOf(1) }
    val seen = remember { mutableStateListOf(0) }
    val parts = remember(cell) { Speller.spell(step.cells[cell]).orEmpty() }
    val card = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    fun open(i: Int) {
        cell = i
        shown = 1
        if (i !in seen) seen += i
    }
    Heading(step.title.now())
    Body(step.how.now())
    Panel(Modifier.bringIntoViewRequester(card), border = colorScheme.primary.copy(alpha = 0.5f)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val word = step.cells[cell]
            var from = 0
            val paint = parts.take(shown).mapNotNull { part ->
                val at = word.indexOf(part.arabic, from)
                if (at < 0) null else { from = at + part.arabic.length; Triple(at, from, part.hue.color) }
            }
            Text(buildAnnotatedString { append(word); paint.forEach { (a, b, c) -> addStyle(SpanStyle(color = c), a, b) } }, style = arabicStyle(56))
            // Hidden parts already take their space, so the button stays under the finger.
            parts.forEachIndexed { i, part ->
                Row(if (i < shown) Modifier.semantics(mergeDescendants = true) {} else Modifier.alpha(0f).clearAndSetSemantics { }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(part.names.now(), style = typography.bodyLarge)
                    Text(part.sound.now(), style = typography.titleLarge, color = part.hue.color)
                }
            }
            if (parts.size > 1) {
                val whole = shown > parts.size
                Text(
                    Speller.sound(word)?.now().orEmpty(),
                    Modifier.padding(top = 4.dp).then(if (whole) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier.alpha(0f).clearAndSetSemantics { }),
                    style = typography.displaySmall, color = colorScheme.primary,
                )
            }
            val more = parts.size > 1 && shown <= parts.size
            Column(Modifier.padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                FilledTonalButton({ if (more) shown++ else open((cell + 1) % step.cells.size) }, Modifier.heightIn(min = 48.dp).testTag("drill-next")) {
                    Text(if (more && shown < parts.size) say("Next part", "পরের অংশ") else if (more) say("Say it whole", "একসঙ্গে পড়ুন") else say("Next box", "পরের ঘর"))
                }
            }
        }
    }
    Text(
        say("${seen.size} of ${step.cells.size} read", "${number(step.cells.size, true)}টির মধ্যে ${number(seen.size, true)}টি পড়েছেন"),
        style = typography.labelMedium, color = colorScheme.onSurfaceVariant,
    )
    val longest = step.cells.maxOf { it.visibleLength() }
    val normal = if (longest <= 2) 4 else if (longest <= 4) 3 else 2
    val columns = if (largeText()) maxOf(1, normal / 2) else normal
    RightToLeft {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            step.cells.indices.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { i ->
                        Surface(
                            { open(i); scope.launch { card.bringIntoView() } }, Modifier.weight(1f).semantics { selected = i == cell }, shape = shapes.medium,
                            color = if (i in seen) colorScheme.primary.copy(alpha = 0.08f) else colorScheme.surface,
                            border = BorderStroke(if (i == cell) 2.dp else 1.dp, if (i == cell) colorScheme.primary else colorScheme.outlineVariant),
                        ) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                InkText(AnnotatedString(step.cells[i]), arabicStyle(if (longest <= 2) 42 else 36), group = row.map(step.cells::get))
                            }
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}