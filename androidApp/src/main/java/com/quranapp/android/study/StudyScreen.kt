package com.quranapp.android.study

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quranapp.android.components.common.AppBar
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_settings
import com.quranapp.android.generated.resources.ic_arrow_up
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.toMutableStateList
import org.jetbrains.compose.resources.painterResource

private val ContentMaxWidth = 720.dp
private val StudyGutter = 16.dp
private const val EXCERPT_DISPLAY_CHARS = 1_200








/**
 * Study screen: pick a verse (and optionally a phrase), ask a question, and get an AI explanation
 * whose every claim is tied to numbered, expandable source excerpts from quran.ai.
 *
 * BYOK settings live in the same screen ([StudySettingsPanel]); there is no separate settings activity.
 */
@Composable
fun StudyScreen(viewModel: StudyViewModel, onSettingsClosed: (() -> Unit)? = null) {
    val state by viewModel.state.collectAsState()
    StudyContent(state, viewModel, onSettingsClosed)
}

@Composable
internal fun StudyContent(state: StudyUiState, viewModel: StudyViewModel, onSettingsClosed: (() -> Unit)? = null) {
    // Opened from a lesson, this screen is only the settings and closes when they are done.
    var showSettings by rememberSaveable { mutableStateOf(onSettingsClosed != null) }
    fun closeSettings() { if (onSettingsClosed != null) onSettingsClosed() else showSettings = false }

    BackHandler(enabled = showSettings) { closeSettings() }

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            AppBar(
                titleContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (showSettings) "AI settings" else "Study", style = typography.titleMedium.studyText())
                        if (!showSettings && state.chapter > 0) {
                            Text(
                                "Surah ${state.chapter} · Verse ${state.verse}",
                                style = typography.labelMedium.studyText(),
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (!showSettings) {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(painterResource(Res.drawable.dr_icon_settings), contentDescription = "AI settings")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (showSettings) {
                StudySettingsPanel(
                    onDone = { viewModel.reloadSettings(); closeSettings() },
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                )
            } else {
                StudyConversation(
                    state = state,
                    viewModel = viewModel,
                    onOpenSettings = { showSettings = true },
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyConversation(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var question by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val lastTurn = state.turns.lastOrNull()
    val focus = LocalFocusManager.current

    LaunchedEffect(lastTurn?.id, lastTurn?.loading) {
        if (lastTurn != null) {
            val headerCount = 2
            listState.animateScrollToItem(headerCount + state.turns.lastIndex)
        }
    }

    fun submit(text: String, guide: StudyGuide = if (text.isBlank()) StudyGuide.WALK else StudyGuide.QUESTION) {
        if (state.asking) return
        focus.clearFocus()
        viewModel.ask(text, guide)
        question = ""
    }

    Column(modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(StudyGutter),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") { VerseHeader(state) }

            if (!state.configured) {
                item(key = "setup") { SetupCard(state, onOpenSettings) }
            } else {
                item(key = "guides") {
                    GuideChoices(state.turns.lastOrNull()?.guide, state.savedGuides) { guide ->
                        submit(guide.title, guide)
                    }
                }
            }

            items(state.turns, key = { it.id }) { turn ->
                TurnItem(
                    turn = turn,
                    onRetry = {
                        viewModel.removeTurn(turn.id)
                        viewModel.ask(turn.question, turn.guide)
                    },
                    onDismiss = { viewModel.removeTurn(turn.id) },
                    onSimplify = { point -> submit(simplifyQuestion(point), StudyGuide.SIMPLER) },
                    onFresh = {
                        if (!state.asking) {
                            viewModel.removeTurn(turn.id)
                            viewModel.ask(turn.question, turn.guide, fresh = true)
                        }
                    },
                )
            }

            if (state.turns.isNotEmpty() && !state.asking) {
                item(key = "clear") {
                    TextButton(onClick = viewModel::clearConversation, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Clear conversation")
                    }
                }
            }
        }

        if (state.configured) {
            Composer(
                value = question,
                onValueChange = { question = it.take(StudyLimits.MAX_QUESTION_CHARS) },
                asking = state.asking,
                onSend = { submit(question) },
                onStop = viewModel::cancel,
            )
        }
    }
}

// ---- Header & setup -----------------------------------------------------------------------

@Composable
private fun VerseHeader(state: StudyUiState) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (state.phrase.isNotBlank()) {
            Text("Selected phrase", style = typography.labelMedium.studyText(), color = colorScheme.onSurfaceVariant)
            SelectionContainer {
                Text("“${state.phrase}”", style = typography.titleMedium.studyText(), modifier = Modifier.fillMaxWidth())
            }
        } else {
            Text("This verse in context", style = typography.titleMedium.studyText(), modifier = Modifier.semantics { heading() })
        }
        Text(
            "Study uses nearby verses, ${StudyEvidenceNames.TRANSLATION}’s translation and ${StudyEvidenceNames.TAFSIR}’s tafsir from quran.ai. " +
                "Your reader translation may differ.",
            style = typography.bodyMedium.studyText(), color = colorScheme.onSurfaceVariant,
        )
    }
}

private object StudyEvidenceNames {
    const val TRANSLATION = "Abdel Haleem"
    const val TAFSIR = "al-Jalalayn"
}

@Composable
private fun SetupCard(state: StudyUiState, onOpenSettings: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            run {
                Text("Bring your own AI", style = typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(
                    "Study uses an AI provider you choose. Add your own API key and model for Anthropic, OpenAI, " +
                        "Google Gemini, or a custom HTTPS endpoint. Your key is encrypted on this device and is sent only to that provider.",
                    style = typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                val missing = buildList {
                    if (state.model.isBlank()) add("a model")
                    if (state.provider.needsKey && !state.hasKey) add("an API key")
                }.joinToString(" and ")
                if (missing.isNotEmpty()) {
                    Text("Still needed: $missing for ${state.provider.label}.", style = typography.labelLarge, color = colorScheme.primary)
                }
            }
            Button(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) { Text("Set up AI") }
        }
    }
}

// ---- Turns ---------------------------------------------------------------------------------

@Composable
private fun TurnItem(
    turn: StudyTurn,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onSimplify: (String) -> Unit,
    onFresh: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Surface(
                color = colorScheme.secondaryContainer,
                contentColor = colorScheme.onSecondaryContainer,
                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                modifier = Modifier.widthIn(max = 560.dp).semantics { contentDescription = "Your question: ${turn.question}" },
            ) {
                SelectionContainer {
                    Text(turn.question, style = typography.bodyLarge.studyText(), modifier = Modifier.padding(horizontal = StudyGutter, vertical = 12.dp))
                }
            }
        }
        when {
            turn.loading -> LoadingRow(
                if (turn.translation == null) "Fetching verse sources…" else "Preparing your answer…",
            )
            turn.error != null -> {
                ErrorCard(turn.error, onRetry, onDismiss)
                if (turn.translation != null || turn.commentary != null) {
                    Text("Verse sources", style = typography.titleSmall, modifier = Modifier.semantics { heading() })
                    turn.translation?.let { source ->
                        Text("${source.verseKey} · ${source.editionLabel} translation", style = typography.labelLarge)
                        SelectionContainer { Text(source.text, style = typography.bodyLarge.studyText()) }
                    }
                    turn.commentary?.let { source ->
                        Text("${source.verseKey} · ${source.editionLabel} tafsir", style = typography.labelLarge)
                        SelectionContainer { Text(source.text, style = typography.bodyLarge.studyText()) }
                    }
                }
            }
            turn.explanation != null -> AnswerCard(turn.explanation, onSimplify, onFresh)
        }
    }
}

@Composable
private fun LoadingRow(message: String) {
    Surface(color = colorScheme.surfaceContainerLow, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
            Text(
                message,
                style = typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit, onDismiss: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.errorContainer, contentColor = colorScheme.onErrorContainer),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp).semantics { liveRegion = LiveRegionMode.Assertive },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Couldn’t get an explanation", style = typography.titleSmall)
            Text(message, style = typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) { Text("Try again") }
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Dismiss") }
            }
        }
    }
}

@Composable
private fun AnswerCard(explanation: StudyExplanation, onSimplify: (String) -> Unit, onFresh: () -> Unit) {
    val order = remember(explanation) { explanation.citations.map { it.id } }
    val markerStyle = SpanStyle(color = colorScheme.primary, fontWeight = FontWeight.Bold)

    // Closed at first: each citation number already opens its own source.
    var sourcesOpen by rememberSaveable(explanation.summary) { mutableStateOf(false) }
    val opened = rememberSaveable(explanation.summary, saver = studyPanelSaver) { mutableStateListOf(0) }
    var cited by rememberSaveable(explanation.summary) { mutableStateOf<String?>(null) }
    explanation.citations.firstOrNull { it.id == cited }?.let { source ->
        CitationSheet(order.indexOf(source.id) + 1, source) { cited = null }
    }

    CompositionLocalProvider(LocalCite provides { cited = it }) {
    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(StudyGutter), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "AI explanation",
                style = typography.titleMedium.studyText(),
                modifier = Modifier.semantics { heading() },
            )
            StudyMarkdown(explanation.summary, order, typography.bodyLarge.copy(lineHeight = 26.sp), markerStyle)

            if (explanation.steps.isNotEmpty()) {
                StepMap(explanation.steps, order, markerStyle, opened, onSimplify)
            } else TextButton(onClick = { onSimplify(explanation.summary) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Say this more simply") }
            if (explanation.saved) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Saved on this phone. No new request.", style = typography.bodySmall.studyText(), color = colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                TextButton(onClick = onFresh, modifier = Modifier.heightIn(min = 48.dp)) { Text("New answer") }
            }

            if (explanation.limitations.isNotBlank()) {
                Surface(color = colorScheme.tertiaryContainer, contentColor = colorScheme.onTertiaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Limits of this answer", style = typography.labelLarge.studyText())
                        StudyMarkdown(explanation.limitations, order, typography.bodyMedium, markerStyle.copy(color = colorScheme.onTertiaryContainer))
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant)

            Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = if (sourcesOpen) "Hide sources" else "Show sources") { sourcesOpen = !sourcesOpen }
                    .semantics { stateDescription = if (sourcesOpen) "Expanded" else "Collapsed" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Sources (${explanation.citations.size})",
                    style = typography.titleSmall,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Text(if (sourcesOpen) "Hide" else "Show", style = typography.labelLarge, color = colorScheme.primary)
            }

            Collapsible(sourcesOpen, ready = false) {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    explanation.citations.forEachIndexed { index, evidence -> SourceCard(index + 1, evidence) }
                }
            }
            }

            Text(explanation.grounding, style = typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(
                "Generated by AI from the excerpts above — not scripture, a fatwa, or scholarly consensus. " +
                    "Citation IDs are checked against the fetched sources, but not whether each passage truly supports its claim. " +
                    "Please verify with the sources and qualified scholars.",
                style = typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
    }
}

/** Opens over the page, so the reader keeps their place in the explanation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CitationSheet(number: Int, source: StudyEvidence, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = StudyGutter, end = StudyGutter, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Source $number", style = typography.titleLarge.studyText(), modifier = Modifier.semantics { heading() })
            if (source.kind == "tafsir") Text(
                "This commentary is in Arabic. The explanation is the AI’s reading of it.",
                style = typography.bodyMedium.studyText(), color = colorScheme.onSurfaceVariant,
            )
            SourceCard(number, source, startExpanded = true)
        }
    }
}

@Composable
private fun SourceCard(number: Int, evidence: StudyEvidence, startExpanded: Boolean = false) {
    var expanded by rememberSaveable(evidence.id) { mutableStateOf(startExpanded) }
    val uriHandler = LocalUriHandler.current
    val shown = if (expanded) evidence.text.take(EXCERPT_DISPLAY_CHARS) else evidence.text
    val truncated = expanded && evidence.text.length > EXCERPT_DISPLAY_CHARS

    Surface(color = colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .animateContentSize(tween(OPEN_MS))
                .clickable(role = Role.Button, onClickLabel = if (expanded) "Collapse excerpt" else "Expand excerpt") { expanded = !expanded }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Text("[$number]", style = typography.labelMedium.studyText(), color = colorScheme.primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(evidence.kindLabel, style = typography.labelLarge.studyText())
                    Text("${evidence.editionLabel} · ${evidence.verseKey}", style = typography.labelMedium.studyText(), color = colorScheme.onSurfaceVariant)
                }
            }
            Text(
                shown,
                style = typography.bodyMedium.copy(
                    textDirection = if (evidence.isRtl) TextDirection.Rtl else TextDirection.Ltr,
                    lineHeight = if (evidence.isRtl) 30.sp else 22.sp,
                    fontSize = if (evidence.isRtl) 18.sp else 14.sp,
                ),
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            if (expanded) {
                if (truncated) {
                    Text(
                        "Showing the first $EXCERPT_DISPLAY_CHARS of ${evidence.text.length} characters. Open the source for the full text.",
                        style = typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                if (evidence.url.startsWith("https://")) {
                    TextButton(
                        onClick = { try { uriHandler.openUri(evidence.url) } catch (_: Exception) { /* no browser available */ } },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Open on quran.ai") }
                }
            } else {
                Text("Tap to read more", style = typography.labelSmall, color = colorScheme.primary)
            }
        }
    }
}

// ---- Composer -------------------------------------------------------------------------------

@Composable
private fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    asking: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    Surface(color = colorScheme.surfaceContainer, shadowElevation = 3.dp) {
        Column(Modifier.fillMaxWidth()) {
            androidx.compose.material3.HorizontalDivider(color = colorScheme.outlineVariant)
            Column(Modifier.fillMaxWidth().padding(horizontal = StudyGutter, vertical = 8.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val compact = maxWidth < 320.dp || LocalDensity.current.fontScale > 1.3f
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = onValueChange,
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                            textStyle = typography.bodyLarge.studyText(),
                            placeholder = { Text(if (compact) "Ask a question" else "Ask about this verse", style = typography.bodyLarge.studyText()) },
                            maxLines = 4,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { if (!asking) onSend() }),
                        )
                        val action = if (value.isBlank()) "Explain" else "Ask"
                        when {
                            asking -> OutlinedButton(onClick = onStop, modifier = Modifier.heightIn(min = 52.dp), contentPadding = PaddingValues(12.dp)) {
                                Text("Stop", style = typography.labelLarge.studyText())
                            }
                            compact -> FilledIconButton(onClick = onSend, modifier = Modifier.size(56.dp)) {
                                Icon(painterResource(Res.drawable.ic_arrow_up), contentDescription = action)
                            }
                            else -> Button(onClick = onSend, modifier = Modifier.heightIn(min = 52.dp), contentPadding = PaddingValues(horizontal = 20.dp)) {
                                Text(action, style = typography.labelLarge.studyText())
                            }
                        }
                    }
                }
                if (value.length > StudyLimits.MAX_QUESTION_CHARS - 150) {
                    Text(
                        "${value.length}/${StudyLimits.MAX_QUESTION_CHARS}",
                        modifier = Modifier.align(Alignment.End).padding(top = 4.dp),
                        style = typography.labelSmall.studyText(),
                    )
                }
            }
        }
    }
}

private val studyPanelSaver = listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<Int>, Int>({ it.toList() }, { it.toMutableStateList() })
