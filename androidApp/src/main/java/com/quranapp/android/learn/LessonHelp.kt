package com.quranapp.android.learn

import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.quranapp.android.activities.ActivityStudy
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.ic_arrow_up
import com.quranapp.android.generated.resources.ic_ask_ai
import com.quranapp.android.learn.content.LetterInfo
import com.quranapp.android.study.LessonAsk
import com.quranapp.android.study.LessonHelpState
import com.quranapp.android.study.StudyViewModel
import org.jetbrains.compose.resources.painterResource

/** What the tutor is told about the screen. [solved] is null when there is no question on it. [about] names it in the title. */
internal data class HelpCard(val text: String, val solved: Boolean? = null, val about: String? = null)

internal enum class HelpPrompt(val title: Txt, val instruction: String) {
    HINT(Txt("Give me a hint", "একটু ইঙ্গিত দিন"), "Give one hint that tells the learner where to look. Do not say or imply which option is correct."),
    WHY(Txt("Why is that the answer?", "উত্তরটি এটিই কেন?"), "Explain why the correct answer is correct by pointing at what can be seen, then why the closest wrong option is wrong."),
    SIMPLER(Txt("Say it more simply", "আরও সহজ করে বলুন"), "Re-explain the card's one main idea from scratch in the simplest words you can."),
    STEPS(Txt("Walk me through it step by step", "ধাপে ধাপে দেখান"), "Read the Arabic on the card with the learner from right to left, one letter or part per step, and say the sound after each step."),
    PICTURE(Txt("Help me picture it", "ছবির মতো করে বোঝান"), "Describe what the shape or mark looks like using one everyday object, then connect each part of that picture to the letter or mark."),
    MEMORY(Txt("Give me a memory trick", "মনে রাখার কৌশল দিন"), "Give one short memory trick for this card and say exactly when to use it."),
}

private const val KEEP_SECRET = " The learner has not answered yet, so do not reveal the correct option."

private fun Example.describe(bn: Boolean) = "$arabic = ${label.get(bn)}"

/** The card as plain text. The same card always gives the same text, so saved answers are found again. */
internal fun Step.describe(bn: Boolean): String = when (this) {
    is Teach -> listOfNotNull(
        "TEACHING PAGE: ${title.get(bn)}", arabic?.let { "Arabic shown: $it" }, body.get(bn),
        place?.let { "Where the sound is made: ${it.label.get(bn)}" },
        examples.joinToString("\n") { "Example: ${it.describe(bn)}" }.ifEmpty { null },
    ).joinToString("\n")
    is Choose -> "QUESTION: ${question.get(bn)}\n" + arabic?.let { "Arabic shown: $it\n" }.orEmpty() +
        options.joinToString("\n") { "Option: ${it.text.get(bn)} (${it.why.get(bn)})" } + "\nCorrect option: ${options[correct].text.get(bn)}"
    is Listen -> "LISTENING QUESTION: which word was played?\n" + options.joinToString("\n") { "Option: ${it.describe(bn)}" } +
        "\nCorrect option: ${options[correct].arabic}\nReason: ${why.get(bn)}"
    is Match -> "MATCHING: ${question.get(bn)}\n" + pairs.joinToString("\n") { "Correct pair: ${it.describe(bn)}" }
    is Tap -> "FIND THE LETTER: ${question.get(bn)}\nArabic shown: $arabic\nCorrect parts: ${targets.joinToString { it.text }}\nReason: ${why.get(bn)}"
    is Build -> "PUT IN ORDER: ${question.get(bn)}\nCorrect order, first read to last: ${parts.joinToString(" | ")}\nReason: ${why.get(bn)}"
    is Speak -> "READ ALOUD: $arabic\nTip: ${tip.get(bn)}"
    is Drill -> "SPELLING PAGE: ${title.get(bn)}\n${how.get(bn)}\n" + cells.joinToString("\n") { cell ->
        "$cell = " + Speller.spell(cell).orEmpty().joinToString(", ") { "${it.names.get(bn)} ${it.sound.get(bn)}" }
    }
}

internal fun LetterInfo.helpCard(bn: Boolean) = HelpCard(
    "LETTER: $glyph, called ${name.get(bn)}\nHow it looks: ${shape.get(bn)}\nHow it sounds: ${sound.get(bn)}\nMouth: ${mouth.get(bn)}\n" +
        "Example: ${example.arabic}\n" + confusedWith.joinToString("\n") { (other, how) -> "Easy to mix up with $other: ${how.get(bn)}" },
    about = name.get(bn),
)

/** The help icon in the top bar, always beside the Arabic size button. */
@Composable
internal fun AskAiIcon(name: String, onClick: () -> Unit) = IconButton(onClick, Modifier.testTag("ask-ai")) {
    Icon(painterResource(Res.drawable.ic_ask_ai), name, Modifier.size(24.dp), tint = colorScheme.primary)
}

@Composable
internal fun AskAi(card: HelpCard) {
    var open by rememberSaveable { mutableStateOf(false) }
    AskAiIcon(say("Stuck? Ask AI", "আটকে গেছেন? AI সাহায্য")) { open = true }
    if (open) AskAiSheet(card) { open = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AskAiSheet(card: HelpCard, onClose: () -> Unit) {
    val context = LocalContext.current
    val activity = context.hostActivity() ?: return
    val model = remember(activity) { ViewModelProvider(activity)[StudyViewModel::class.java] }
    val settings by model.state.collectAsState()
    val help by model.lesson.collectAsState()
    val bn = LocalBangla.current
    // Coming back from AI settings must show the key that was just added.
    LifecycleResumeEffect(model) {
        model.reloadSettings()
        onPauseOrDispose { }
    }
    val scroll = rememberScrollState()
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll).padding(start = Gutter, end = Gutter, bottom = 24.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(card.about?.let { say("Help with $it", "$it: সাহায্য") } ?: say("Help with this step", "এই ধাপে সাহায্য"), Modifier.semantics { heading() }, style = typography.titleLarge)
            if (!settings.configured || !settings.provider.allowModelPicker) {
                Text(
                    say("AI help uses your own API key. Add it once and it works in every lesson and in verse study.", "AI সাহায্যে আপনার নিজের API key লাগে। একবার দিলে সব পাঠে ও আয়াত স্টাডিতে কাজ করবে।"),
                    style = typography.bodyLarge,
                )
                Button({ context.startActivity(ActivityStudy.settingsIntent(context)) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(say("Set up AI", "AI চালু করুন"))
                }
            } else HelpBody(card, help.takeIf { it.ask?.card == card.text } ?: LessonHelpState(), bn, model, scroll)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HelpBody(card: HelpCard, help: LessonHelpState, bn: Boolean, model: StudyViewModel, scroll: ScrollState) {
    var typed by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    fun ask(question: String, instruction: String) =
        model.askLesson(LessonAsk(card.text, question, instruction + if (card.solved == false) KEEP_SECRET else "", bn))
    fun askTyped() {
        if (typed.isBlank() || help.loading) return
        focus.clearFocus()
        ask(typed.trim(), "Answer the learner's own question about this card.")
        typed = ""
    }
    // The choices sit below the answer, so a new answer would otherwise start above the screen.
    LaunchedEffect(help.ask, help.loading) { if (help.ask != null) scroll.animateScrollTo(0) }

    help.ask?.let { asked ->
        Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(asked.question, style = typography.labelLarge, color = colorScheme.primary)
            val answer = help.answer
            when {
                help.loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(say("Working it out…", "ভাবছে…"), style = typography.bodyLarge)
                }
                answer != null -> {
                    LessonAnswerView(answer.text)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (answer.saved) say("Saved answer. AI can be wrong.", "সংরক্ষিত উত্তর। AI ভুল করতে পারে।") else say("AI can be wrong.", "AI ভুল করতে পারে।"),
                            Modifier.weight(1f), style = typography.bodySmall, color = colorScheme.onSurfaceVariant,
                        )
                        TextButton({ model.askLesson(asked, fresh = true) }, Modifier.heightIn(min = 48.dp)) { Text(say("New answer", "নতুন উত্তর")) }
                    }
                }
                else -> {
                    Text(help.error.orEmpty(), style = typography.bodyLarge, color = colorScheme.error)
                    TextButton({ model.askLesson(asked) }, Modifier.heightIn(min = 48.dp)) { Text(say("Try again", "আবার চেষ্টা")) }
                }
            }
        }
        HorizontalDivider(color = colorScheme.outlineVariant)
        Text(say("Still stuck? Try another way", "এখনও কঠিন? অন্যভাবে দেখুন"), Modifier.semantics { heading() }, style = typography.titleSmall)
    }

    // Three choices at most. More would be another decision to get stuck on.
    val first = when (card.solved) { false -> HelpPrompt.HINT; true -> HelpPrompt.WHY; null -> HelpPrompt.STEPS }
    val choices = listOf(first, HelpPrompt.SIMPLER, HelpPrompt.PICTURE, HelpPrompt.STEPS, HelpPrompt.MEMORY).distinct()
        .filter { it.title.get(bn) != help.ask?.question }.take(3)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { prompt ->
            FilledTonalButton({ ask(prompt.title.get(bn), prompt.instruction) }, Modifier.heightIn(min = 48.dp), enabled = !help.loading, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                Text(prompt.title.now(), style = typography.labelLarge)
            }
        }
    }
    val send = say("Ask", "জিজ্ঞেস করুন")
    OutlinedTextField(
        typed, { typed = it.take(300) }, Modifier.fillMaxWidth(), shape = shapes.large,
        placeholder = { Text(say("Or ask your own question", "অথবা নিজের প্রশ্ন লিখুন")) }, maxLines = 3,
        trailingIcon = {
            IconButton({ askTyped() }, enabled = typed.isNotBlank() && !help.loading) { Icon(painterResource(Res.drawable.ic_arrow_up), send, Modifier.size(24.dp)) }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { askTyped() }),
    )
}

private tailrec fun android.content.Context.hostActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is android.content.ContextWrapper -> baseContext.hostActivity()
    else -> null
}
