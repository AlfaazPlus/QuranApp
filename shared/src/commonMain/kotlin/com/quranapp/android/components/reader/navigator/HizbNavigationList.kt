package com.quranapp.android.components.reader.navigator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtLeast
import com.quranapp.android.components.common.Loader
import com.quranapp.android.db.relations.NavigationUnit
import com.alfaazplus.peacedesign.ui.components.verticalFadingEdge
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.strHintSearchHizb
import com.quranapp.android.models.ChapterVersePair
import com.quranapp.android.reader.ReaderMode
import com.quranapp.android.viewmodel.ReaderViewModel
import com.quranapp.android.viewmodel.ReaderViewType
import org.jetbrains.compose.resources.stringResource

@Composable
fun HizbNavigationList(
    readerVm: ReaderViewModel,
    onHizbSelected: (Int) -> Unit,
    onVerseSelected: (Int, Int) -> Unit,
) {
    val hizbs by readerVm.hizbs.collectAsState()
    val readerMode by readerVm.readerMode.collectAsState()
    val hizbViewState = readerVm.uiState.collectAsState().value.viewType as? ReaderViewType.Hizb

    val mushafSession by readerVm.mushafSession.collectAsState()
    val currentPageNo = mushafSession.currentPageNo
    val currentLayoutId = mushafSession.layout.layoutId()
    val activeHizbNo by produceState<Int?>(
        hizbViewState?.hizbNo,
        hizbViewState?.hizbNo,
        currentPageNo,
        currentLayoutId
    ) {
        value = when {
            hizbViewState?.hizbNo != null && readerMode == ReaderMode.VerseByVerse -> hizbViewState.hizbNo

            currentPageNo != null -> {
                readerVm.repository.getHizbForMushafPages(
                    currentLayoutId,
                    listOf(currentPageNo)
                )[currentPageNo]
                    ?.lastOrNull()
                    ?.takeIf { it > 0 }
            }

            else -> null
        }
    }

    if (hizbs.isEmpty()) return Loader(true)

    val ayahs = remember<List<ChapterVersePair>>(hizbs, activeHizbNo) {
        val currentHizbRange = activeHizbNo?.let { hizbs.getOrNull(it - 1) }?.ranges
            ?: return@remember emptyList()

        currentHizbRange.flatMap { range ->
            (range.startAyah..range.endAyah).map { ayahNo ->
                ChapterVersePair(
                    chapterNo = range.surah.surah.surahNo,
                    verseNo = ayahNo
                )
            }
        }
    }

    Row {
        HizbGrid(
            readerVm,
            hizbs,
            activeHizbNo,
            onHizbSelected,
        )
        NavigationVerseList(
            ayahs = ayahs,
            activeVerse = readerVm.lastKnownVerse,
            onVerseSelected = onVerseSelected
        )
    }
}

@Composable
private fun RowScope.HizbGrid(
    readerVm: ReaderViewModel,
    hizbs: List<NavigationUnit>,
    activeHizbNo: Int?,
    onHizbSelected: (Int) -> Unit
) {
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = ((activeHizbNo ?: 1) - 1).fastCoerceAtLeast(0),
        initialFirstVisibleItemScrollOffset = -100
    )

    var filterText by rememberSaveable { mutableStateOf("") }
    var filteredHizbs by remember { mutableStateOf(hizbs) }

    LaunchedEffect(filterText, hizbs) {
        val query = filterText.lowercase().trim()

        if (query.isEmpty()) {
            filteredHizbs = hizbs
        } else {
            val surahNos = readerVm.repository.searchSurahNos(query)

            filteredHizbs = hizbs.filter { hizb ->
                hizb.unitNo.toString().contains(query)
                        || hizb.ranges.any { it.surah.surah.surahNo in surahNos }
            }

            gridState.readerNavigatorScrollToIndex(0)
        }
    }

    LaunchedEffect(activeHizbNo) {
        val index = ((activeHizbNo ?: 1) - 1).fastCoerceAtLeast(0)
        gridState.readerNavigatorScrollToIndex(index)
    }

    Column(
        Modifier.weight(1f)
    ) {
        Box(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
        ) {
            FilterField(
                value = filterText,
                onValueChange = { filterText = it },
                hint = stringResource(Res.string.strHintSearchHizb),
                keyboardType = KeyboardType.Text,
            )
        }

        BoxWithConstraints(
            Modifier.verticalFadingEdge(gridState)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(
                    when {
                        maxWidth >= 600.dp -> 2
                        maxWidth >= 300.dp && activeHizbNo == null -> 2
                        else -> 1
                    }
                ),
                modifier = Modifier.fillMaxWidth(),
                state = gridState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 64.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredHizbs, key = { it.unitNo }) { hizb ->
                    HizbCard(
                        hizb,
                        isCurrent = activeHizbNo == hizb.unitNo,
                        onClick = {
                            onHizbSelected(hizb.unitNo)
                        }
                    )
                }
            }
        }
    }
}
