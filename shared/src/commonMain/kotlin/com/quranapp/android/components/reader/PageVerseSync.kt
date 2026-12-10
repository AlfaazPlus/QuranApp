package com.quranapp.android.components.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import com.quranapp.android.viewmodel.ReaderViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun PageVerseSyncEffect(
    readerVm: ReaderViewModel,
    pageCount: Int,
    autoScrollEnabled: Boolean = false,
    currentPageNo: () -> Int,
    onSyncStateChanged: (Boolean) -> Unit,
) {
    val playerState = LocalRecitation.current
    val playerVerseSync by readerVm.playerVerseSync

    LaunchedEffect(autoScrollEnabled, playerVerseSync, pageCount, playerState) {
        if (autoScrollEnabled || !playerVerseSync || pageCount <= 0) {
            return@LaunchedEffect
        }

        snapshotFlow {
            playerState.isAnyPlayingState.value to playerState.playingVerseState.value
        }
            .distinctUntilChanged()
            .collectLatest { [isPlaying, playingVerse] ->
                if (!isPlaying || !playingVerse.isValid) {
                    return@collectLatest
                }

                val targetPage =
                    readerVm.resolvePageNo(playingVerse.chapterNo, playingVerse.verseNo)
                        ?: return@collectLatest
                if (targetPage !in 1..pageCount) return@collectLatest

                readerVm.requestVerseNavigation(
                    playingVerse.chapterNo,
                    playingVerse.verseNo,
                    highlightAfterNavigation = false,
                )
            }
    }

    LaunchedEffect(pageCount, playerState) {
        if (pageCount <= 0) {
            onSyncStateChanged(false)
            return@LaunchedEffect
        }

        snapshotFlow { playerState.playingVerseState.value }
            .distinctUntilChanged()
            .collectLatest { playingVerse ->
                if (!playingVerse.isValid) {
                    onSyncStateChanged(false)
                    return@collectLatest
                }

                val expectedPage =
                    readerVm.resolvePageNo(playingVerse.chapterNo, playingVerse.verseNo)

                if (expectedPage == null || expectedPage !in 1..pageCount) {
                    onSyncStateChanged(false)
                    return@collectLatest
                }

                snapshotFlow { currentPageNo() }
                    .distinctUntilChanged()
                    .collect { current ->
                        onSyncStateChanged(current == expectedPage)
                    }
            }
    }
}
