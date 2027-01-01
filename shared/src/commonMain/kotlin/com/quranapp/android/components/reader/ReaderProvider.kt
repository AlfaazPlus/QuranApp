package com.quranapp.android.components.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quranapp.android.components.collections.AddToCollectionSheet
import com.alfaazplus.peacedesign.ui.components.WaitingDialog
import com.quranapp.android.components.reader.dialogs.BookmarkViewerData
import com.quranapp.android.components.reader.dialogs.BookmarkViewerSheet
import com.quranapp.android.components.reader.dialogs.FootnotePresenter
import com.quranapp.android.components.reader.dialogs.FootnotePresenterData
import com.quranapp.android.components.reader.dialogs.QuickReference
import com.quranapp.android.components.reader.dialogs.QuickReferenceData
import com.quranapp.android.components.reader.dialogs.VerseOptionsSheet
import com.quranapp.android.components.reader.dialogs.WbwSheet
import com.quranapp.android.components.reader.dialogs.WbwSheetData
import com.quranapp.android.db.entities.quran.AyahWordEntity
import com.quranapp.android.db.relations.VerseWithDetails
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.msgPreparingPrebuiltAtlas
import com.quranapp.android.generated.resources.strMsgNoInternetLong
import com.quranapp.android.generated.resources.strTextPleaseWait
import com.quranapp.android.generated.resources.wbwAudioCouldNotPlay
import com.quranapp.android.generated.resources.wbwAudioTimingsCouldNotLoad
import com.quranapp.android.models.ChapterVersePair
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.platform.Platform
import com.quranapp.android.platform.mediaplayer.WbwAudioPlayResult
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.utils.app.Logger
import com.quranapp.android.utils.mediaplayer.RecitationController
import com.quranapp.android.utils.miscellenous.isRtlLanguageCode
import com.quranapp.android.utils.quran.QuranMeta
import com.quranapp.android.utils.reader.LocalVerseActions
import com.quranapp.android.utils.reader.VerseActions
import com.quranapp.android.utils.reader.atlas.LocalQuranAtlasBundle
import com.quranapp.android.utils.reader.atlas.QuranAtlasLoader
import com.quranapp.android.utils.reader.factory.ReaderFactory
import com.quranapp.android.utils.wbw.WbwManager
import com.quranapp.android.viewmodel.ReaderProviderViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

val LocalReaderViewModel = staticCompositionLocalOf<ReaderProviderViewModel> {
    error("ReaderProviderViewModel not provided")
}

data class TransientVerseHighlight(
    val verse: ChapterVersePair?,
    val alpha: State<Float>,
)

private val defaultTransientVerseHighlight = TransientVerseHighlight(
    verse = null,
    alpha = mutableFloatStateOf(1f),
)
val LocalTransientVerseHighlight = staticCompositionLocalOf {
    defaultTransientVerseHighlight
}

data class LocalRecitationStateData(
    val controller: RecitationController,
    val isAnyPlayingState: State<Boolean>,
    val playingVerseState: State<ChapterVersePair>,
    val playingWordIndexState: State<Int>,
)

val LocalRecitation = staticCompositionLocalOf<LocalRecitationStateData> {
    error("LocalRecitationState not provided")
}

data class LocalWbwStateData(
    val isWbwRtl: Boolean,
    val activeTooltipWord: AyahWordEntity?,
    val onDismissTooltip: () -> Unit,
    val onForcePlay: (AyahWordEntity) -> Unit,
    val onWordClick: (AyahWordEntity) -> Unit,
    val isWbwAudioLoading: (Int, Int, Int) -> Boolean,
    val toggleWbwSheet: (WbwSheetData?) -> Unit,
    val isWbwSheetOpen: Boolean,
)

val LocalWbwState = staticCompositionLocalOf<LocalWbwStateData> {
    error("LocalWbwState not provided")
}

val LocalOnVersePlay = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun ReaderProvider(
    onVersePlay: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val viewModel = appViewModel<ReaderProviderViewModel>()

    val coroutineScope = rememberCoroutineScope()
    val bundle by viewModel.atlasBundle.collectAsStateWithLifecycle()
    val isAtlasImporting by QuranAtlasLoader.isImporting.collectAsStateWithLifecycle()

    val controller = viewModel.controller

    val playingVerseState = controller.currentVerseState.collectAsStateWithLifecycle()

    val playingWordIndexState = controller.wordIndexState.collectAsStateWithLifecycle()
    val isPlayingState = controller.isPlayingState.collectAsStateWithLifecycle()

    val localRecitationState = remember(controller) {
        LocalRecitationStateData(
            controller = controller,
            isAnyPlayingState = isPlayingState,
            playingVerseState = playingVerseState,
            playingWordIndexState = playingWordIndexState,
        )
    }

    var bookmarkViewerData by remember { mutableStateOf<BookmarkViewerData?>(null) }
    var footnotePresenterData by remember { mutableStateOf<FootnotePresenterData?>(null) }
    var verseOptionsVerse by remember { mutableStateOf<VerseWithDetails?>(null) }
    var addCollectionVerse by remember { mutableStateOf<VerseWithDetails?>(null) }
    var quickReferenceData by remember { mutableStateOf<QuickReferenceData?>(null) }
    var wbwSheetData by remember { mutableStateOf<WbwSheetData?>(null) }

    var wbwWordLoadingKey by remember { mutableStateOf<String?>(null) }

    var activeTooltipWord by remember { mutableStateOf<AyahWordEntity?>(null) }

    val wbwId = ReaderPreferences.observeWbwId()
    val isWbwRtl by produceState<Boolean>(false, wbwId) {
        val wbwInfo = WbwManager.getAvailable(false)?.wbw?.firstOrNull {
            it.id == wbwId
        }

        value = wbwInfo?.langCode?.isRtlLanguageCode() ?: false
    }

    fun playWord(word: AyahWordEntity) {
        val [chapterNo, verseNo] = QuranMeta.getVerseNoFromAyahId(word.ayahId)

        coroutineScope.launch {
            val key = "$chapterNo:$verseNo:${word.wordIndex}"
            wbwWordLoadingKey = key

            try {
                when (Platform.audio.playWbwWord(
                    chapterNo,
                    verseNo,
                    word.wordIndex,
                )) {
                    WbwAudioPlayResult.Success -> Unit
                    WbwAudioPlayResult.NoInternet -> Platform.messages.show(
                        getString(Res.string.strMsgNoInternetLong),
                        long = true,
                    )

                    WbwAudioPlayResult.TimingsNotLoaded -> Platform.messages.show(
                        getString(Res.string.wbwAudioTimingsCouldNotLoad),
                        long = true,
                    )

                    WbwAudioPlayResult.Unknown,
                    WbwAudioPlayResult.InvalidTiming,
                    WbwAudioPlayResult.NoChapterAudio -> Platform.messages.show(
                        getString(Res.string.wbwAudioCouldNotPlay),
                        long = true,
                    )
                }
            } finally {
                if (wbwWordLoadingKey == key) {
                    wbwWordLoadingKey = null
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalReaderViewModel provides viewModel,
        LocalQuranAtlasBundle provides bundle,
        LocalVerseActions provides remember {
            VerseActions(
                onReferenceClick = { slugs, chapterNo, verses ->
                    quickReferenceData = QuickReferenceData(slugs, chapterNo, verses)
                },
                onVerseOption = { verse -> verseOptionsVerse = verse },
                onFootnoteClick = { verse, footnote ->
                    Logger.d("FOOTNOTE", verse, footnote)
                    footnotePresenterData = FootnotePresenterData(
                        verse, footnote
                    )
                },
                onBookmarkRequest = { chapterNo, verseRange ->
                    coroutineScope.launch {
                        if (viewModel.userRepository.isBookmarked(
                                chapterNo, verseRange
                            )
                        ) {
                            bookmarkViewerData = BookmarkViewerData(
                                chapterNo = chapterNo,
                                fromVerse = verseRange.first,
                                toVerse = verseRange.last,
                                showOpenInReaderButton = false,
                            )
                        } else {
                            val message = viewModel.userRepository.addToBookmark(
                                chapterNo = chapterNo, verseRange, note = null
                            )
                            Platform.messages.show(getString(message.messageRes))
                        }
                    }

                })
        },
        LocalRecitation provides localRecitationState,
        LocalOnVersePlay provides onVersePlay,
        LocalWbwState provides LocalWbwStateData(
            isWbwRtl = isWbwRtl,
            isWbwAudioLoading = { chapterNo, verseNo, wordIndex ->
                wbwWordLoadingKey == "$chapterNo:$verseNo:$wordIndex"
            },
            activeTooltipWord = activeTooltipWord,
            onDismissTooltip = { activeTooltipWord = null },
            onForcePlay = ::playWord,
            onWordClick = { word ->
                coroutineScope.launch {
                    val shouldPlay = ReaderPreferences.getWbwRecitationEnabled()

                    if (shouldPlay) {
                        playWord(word)
                    }

                    val tooltipEnabled =
                        ReaderPreferences.getWbwTooltipShowTranslation() || ReaderPreferences.getWbwTooltipShowTransliteration()

                    activeTooltipWord = if (tooltipEnabled) {
                        word
                    } else {
                        null
                    }
                }
            },
            toggleWbwSheet = { data ->
                wbwSheetData = data
            },
            isWbwSheetOpen = wbwSheetData != null,
        )
    ) {
        content()

        WaitingDialog(
            isOpen = isAtlasImporting,
            title = stringResource(Res.string.strTextPleaseWait),
            text = stringResource(Res.string.msgPreparingPrebuiltAtlas)
        )

        VerseOptionsSheet(
            vwd = verseOptionsVerse,
            onFootnotes = { v ->
                verseOptionsVerse = null
                footnotePresenterData = FootnotePresenterData(v, null)
            },
            onAddToCollection = { verse ->
                verseOptionsVerse = null
                addCollectionVerse = verse
            },
            onClose = { verseOptionsVerse = null },
        )

        AddToCollectionSheet(
            chapterNo = addCollectionVerse?.chapterNo,
            verseNo = addCollectionVerse?.verseNo,
            onDismiss = { addCollectionVerse = null },
        )

        FootnotePresenter(footnotePresenterData) {
            footnotePresenterData = null
        }

        BookmarkViewerSheet(bookmarkViewerData) {
            bookmarkViewerData = null
        }

        WbwSheet(
            data = wbwSheetData,
            onDismiss = { wbwSheetData = null },
        )
    }

    // Should stay outside the composition provider
    QuickReference(
        data = quickReferenceData,
        onOpenInReader = { chapterNo, range ->
            quickReferenceData = null
            Platform.navigator.navigate(
                AppRoute.Reader(
                    ReaderFactory.verseRange(
                        chapterNo,
                        range.first,
                        range.last
                    )
                )
            )
        },
        onClose = {
            quickReferenceData = null
        },
    )
}
