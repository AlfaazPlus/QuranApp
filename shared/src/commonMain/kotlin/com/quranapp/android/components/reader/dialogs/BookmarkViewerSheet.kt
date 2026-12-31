package com.quranapp.android.components.reader.dialogs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.alfaazplus.peacedesign.ui.components.PeaceCircularLoader
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.quranapp.android.components.common.dialogs.BottomSheetBare
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quranapp.android.components.common.dialogs.AlertDialog
import com.quranapp.android.components.common.dialogs.AlertDialogAction
import com.quranapp.android.components.common.dialogs.AlertDialogActionStyle
import com.quranapp.android.components.reader.ReaderProvider
import com.quranapp.android.components.reader.TextStyleProvider
import com.quranapp.android.components.reader.VerseActionBarMode
import com.quranapp.android.components.reader.VerseView
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_delete
import com.quranapp.android.generated.resources.noNoteProvided
import com.quranapp.android.generated.resources.strHintBookmarkViewerNote
import com.quranapp.android.generated.resources.strLabelCancel
import com.quranapp.android.generated.resources.strLabelDone
import com.quranapp.android.generated.resources.strLabelEdit
import com.quranapp.android.generated.resources.strLabelOpenInReader
import com.quranapp.android.generated.resources.strLabelRemove
import com.quranapp.android.generated.resources.strLabelSurah
import com.quranapp.android.generated.resources.strLabelVerseNoWithColon
import com.quranapp.android.generated.resources.strLabelVersesWithColon
import com.quranapp.android.generated.resources.strTitleBookmarkDeleteThis
import com.quranapp.android.generated.resources.strTitleNote
import com.quranapp.android.generated.resources.verses
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.components.reader.ReaderLayoutItem
import com.quranapp.android.components.reader.ReaderPreparedData
import com.quranapp.android.theme.alpha
import com.quranapp.android.utils.reader.ComposeUiConfig
import com.quranapp.android.utils.reader.LocalVerseActions
import com.quranapp.android.utils.reader.ReaderItemsBuilder
import com.quranapp.android.utils.reader.TextBuilderParams
import com.quranapp.android.utils.reader.factory.ReaderFactory
import com.quranapp.android.viewmodel.ReaderProviderViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

data class BookmarkViewerData(
    val chapterNo: Int,
    val fromVerse: Int,
    val toVerse: Int,
    val showOpenInReaderButton: Boolean = true,
    val startInEditMode: Boolean = false,
)

/** Presents the saved note and the full verse view in one navigable sheet. */
@Composable
fun BookmarkViewerSheet(
    data: BookmarkViewerData?,
    onClose: () -> Unit,
) {
    if (data == null) return

    // VerseView uses reader composition locals for its actions, player and text rendering.
    ReaderProvider {
        BookmarkViewerSheetContent(data, onClose)
    }
}

private enum class BookmarkTab { Note, Verses }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookmarkViewerSheetContent(
    data: BookmarkViewerData,
    onClose: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val viewModel = appViewModel<ReaderProviderViewModel>()

    val textMeasurer = rememberTextMeasurer()
    val colors by rememberUpdatedState(MaterialTheme.colorScheme)
    val type by rememberUpdatedState(MaterialTheme.typography)
    val density = LocalDensity.current
    val verseActions = LocalVerseActions.current

    val repo = viewModel.userRepository
    val bookmark = repo.getBookmarkFlow(data.chapterNo, data.fromVerse, data.toVerse)
        .collectAsStateWithLifecycle(null).value ?: return

    val chapterNo = bookmark.chapterNo
    val fromVerseNo = bookmark.fromVerseNo
    val toVerseNo = bookmark.toVerseNo

    var note by remember(bookmark.id) { mutableStateOf(bookmark.note.orEmpty()) }
    var editing by remember(data) { mutableStateOf(data.startInEditMode) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var chapterName by remember { mutableStateOf("") }
    var prepared by remember(bookmark.id) { mutableStateOf<ReaderPreparedData?>(null) }
    val focusRequester = remember { FocusRequester() }

    val keyboard = LocalSoftwareKeyboardController.current

    val pagerState = rememberPagerState(
        initialPage = if (note.isNotEmpty() || data.startInEditMode) {
            BookmarkTab.Note.ordinal
        } else {
            BookmarkTab.Verses.ordinal
        },
        pageCount = { BookmarkTab.entries.size },
    )

    LaunchedEffect(chapterNo) {
        chapterName = withContext(Dispatchers.IO) {
            DatabaseProvider.getQuranRepository().getChapterName(chapterNo)
        }
    }

    LaunchedEffect(chapterNo, fromVerseNo, toVerseNo, verseActions, colors, type, density) {
        prepared = withContext(Dispatchers.IO) {
            val params = TextBuilderParams(
                uiConfig = ComposeUiConfig(
                    textMeasurer = textMeasurer,
                    density = density,
                    colors = colors,
                    type = type,
                ),
                verseActions = verseActions,
                arabicEnabled = ReaderPreferences.getArabicTextEnabled(),
                script = ReaderPreferences.getQuranScript(),
                arabicSizeMultiplier = ReaderPreferences.getArabicTextSizeMultiplier(),
                translationSizeMultiplier = ReaderPreferences.getTranslationTextSizeMultiplier(),
                slugs = setOf(ReaderPreferences.primaryTranslationSlug()),
            )

            ReaderItemsBuilder.buildQuickReferenceItems(
                params, chapterNo, (fromVerseNo..toVerseNo).toList(),
            )
        }
    }

    LaunchedEffect(editing, pagerState.currentPage) {
        if (editing && pagerState.currentPage == BookmarkTab.Note.ordinal) {
            focusRequester.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
        }
    }

    fun saveBookmark() {
        coroutineScope.launch {
            repo.updateBookmark(
                chapterNo, fromVerseNo, toVerseNo, note.trim().takeIf { it.isNotEmpty() },
            )
        }
    }

    fun dismissAfterPersist() {
        saveBookmark()
        onClose()
    }

    val verses = prepared?.items.orEmpty().filterIsInstance<ReaderLayoutItem.VerseUI>()

    BottomSheetBare(
        isOpen = true,
        onDismiss = ::dismissAfterPersist,
        sheetGesturesEnabled = false,
        dragHandle = null,
        shape = shapes.large,
        contentWindowInsets = { WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom) },
    ) {
        AlertDialog(
            isOpen = showDeleteConfirm,
            onClose = { showDeleteConfirm = false },
            title = stringResource(Res.string.strTitleBookmarkDeleteThis),
            actions = listOf(
                AlertDialogAction(stringResource(Res.string.strLabelCancel)) {
                    showDeleteConfirm = false
                },
                AlertDialogAction(
                    text = stringResource(Res.string.strLabelRemove),
                    style = AlertDialogActionStyle.Danger,
                    onClick = {
                        coroutineScope.launch {
                            val message = repo.removeFromBookmark(chapterNo, fromVerseNo, toVerseNo)
                            Platform.messages.show(
                                getString(message.messageRes),
                            )
                            onClose()
                        }
                    },
                ),
            ),
        )

        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
        ) {

            BookmarkHeader(
                chapterName = chapterName,
                fromVerseNo = fromVerseNo,
                toVerseNo = toVerseNo,
                onDelete = { showDeleteConfirm = true },
            )

            SecondaryTabRow(selectedTabIndex = pagerState.currentPage) {
                Tab(
                    selected = pagerState.currentPage == BookmarkTab.Note.ordinal,
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(BookmarkTab.Note.ordinal)
                        }
                    },
                    text = { Text(stringResource(Res.string.strTitleNote)) },
                )
                Tab(
                    selected = pagerState.currentPage == BookmarkTab.Verses.ordinal,
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(BookmarkTab.Verses.ordinal)
                        }
                    },
                    text = { Text(stringResource(Res.string.verses)) },
                )
            }

            HorizontalDivider()

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                userScrollEnabled = !editing,
            ) { page ->
                when (BookmarkTab.entries[page]) {
                    BookmarkTab.Note -> BookmarkNoteTab(
                        note = note,
                        editing = editing,
                        focusRequester = focusRequester,
                        onEdit = { editing = true },
                        onNoteChange = { note = it },
                        onDone = {
                            saveBookmark()
                            editing = false
                        },
                    )

                    BookmarkTab.Verses -> BookmarkVersesTab(
                        prepared = prepared,
                        verses = verses,
                    )
                }
            }

            if (data.showOpenInReaderButton && !editing) {
                Button(
                    onClick = {
                        Platform.navigator.navigate(
                            AppRoute.Reader(
                                ReaderFactory.verseRange(
                                    chapterNo,
                                    fromVerseNo,
                                    toVerseNo
                                )
                            )
                        )
                        onClose()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) { Text(stringResource(Res.string.strLabelOpenInReader)) }
            }
        }
    }
}

@Composable
private fun BookmarkHeader(
    chapterName: String,
    fromVerseNo: Int,
    toVerseNo: Int,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.strLabelSurah, chapterName),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
            )

            Text(
                text = if (fromVerseNo == toVerseNo) {
                    stringResource(Res.string.strLabelVerseNoWithColon, fromVerseNo)
                } else {
                    stringResource(
                        Res.string.strLabelVersesWithColon,
                        fromVerseNo,
                        toVerseNo
                    )
                },
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
            )
        }

        IconButton(onClick = onDelete) {
            Icon(
                painterResource(Res.drawable.dr_icon_delete),
                stringResource(Res.string.strLabelRemove),
                tint = colorScheme.error,
            )
        }
    }
}

@Composable
private fun BookmarkNoteTab(
    note: String,
    editing: Boolean,
    focusRequester: FocusRequester,
    onEdit: () -> Unit,
    onNoteChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.strTitleNote),
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = if (editing) onDone else onEdit) {
                Text(stringResource(if (editing) Res.string.strLabelDone else Res.string.strLabelEdit))
            }
        }

        if (editing) {
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 150.dp)
                    .focusRequester(focusRequester),
                placeholder = { Text(stringResource(Res.string.strHintBookmarkViewerNote)) },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onDone() }),
            )
        } else {
            val hasNote = note.isNotBlank()
            Text(
                text = if (hasNote) note else stringResource(Res.string.noNoteProvided),
                style = MaterialTheme.typography.bodyLarge,
                color = if (hasNote) colorScheme.onSurface else colorScheme.onSurface.alpha(0.6f),
                fontStyle = if (hasNote) FontStyle.Normal else FontStyle.Italic,
            )
        }
    }
}

@Composable
private fun BookmarkVersesTab(
    prepared: ReaderPreparedData?,
    verses: List<ReaderLayoutItem.VerseUI>,
) {
    if (prepared == null) {
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(), contentAlignment = Alignment.Center
        ) {
            PeaceCircularLoader()
        }
        return
    }

    TextStyleProvider(prepared.textStyles) {
        LazyColumn(modifier = Modifier.fillMaxHeight()) {
            itemsIndexed(verses, key = { _, verseUi -> verseUi.key }) { index, verseUi ->
                VerseView(
                    verseUi = verseUi,
                    isBookmarked = false, /* not needed because the button is not shown */
                    showDivider = index < verses.lastIndex,
                    actionBarMode = VerseActionBarMode.Minimal,
                )
            }
        }
    }
}
