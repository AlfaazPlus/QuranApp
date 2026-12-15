package com.quranapp.android.components.player.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.AlertCard
import com.quranapp.android.components.common.IconButton
import com.quranapp.android.components.common.Loader
import com.quranapp.android.components.common.RadioItem
import com.quranapp.android.components.common.dialogs.BottomSheetBare
import com.quranapp.android.components.reader.navigator.FilterField
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.downloadRecitations
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.dr_icon_refresh
import com.quranapp.android.generated.resources.ic_mic
import com.quranapp.android.generated.resources.labelTranslation
import com.quranapp.android.generated.resources.strHintSearch
import com.quranapp.android.generated.resources.strMsgReciterDownloadHint
import com.quranapp.android.generated.resources.strTitleQuran
import com.quranapp.android.generated.resources.strTitleSelectReciter
import com.quranapp.android.navigation.SettingRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.RecitationPreferences
import com.quranapp.android.theme.alpha
import com.quranapp.android.utils.mediaplayer.RecitationAudioKind
import com.quranapp.android.utils.mediaplayer.RecitationController
import com.quranapp.android.viewmodel.ReciterSelectorViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ReciterSelectorSheet(
    controller: RecitationController,
    isOpen: Boolean,
    onClose: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val viewModel = appViewModel<ReciterSelectorViewModel>()

    val tabs = listOf(
        Res.string.strTitleQuran,
        Res.string.labelTranslation,
    )
    val pagerContentHeight = 580.dp
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { tabs.size }
    )
    val reciterListState = rememberLazyListState()
    val translationListState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }

    BottomSheetBare(
        isOpen = isOpen,
        onDismiss = onClose,
        header = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 8.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_mic),
                    contentDescription = stringResource(Res.string.strTitleSelectReciter),
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(
                    text = stringResource(Res.string.strTitleSelectReciter),
                    Modifier.weight(1f),
                    style = typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                IconButton(
                    painter = painterResource(Res.drawable.dr_icon_download)
                ) {
                    openDownloadsScreen()
                }

                IconButton(
                    painter = painterResource(Res.drawable.dr_icon_refresh)
                ) {
                    viewModel.invalidateReciters()
                }
            }
        },
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            PrimaryTabRow(selectedTabIndex = pagerState.currentPage) {
                tabs.forEachIndexed { index, titleRes ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        text = { Text(stringResource(titleRes), style = typography.labelLarge) },
                        unselectedContentColor = colorScheme.onSurface.alpha(0.8f)
                    )
                }
            }

            FilterField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                hint = stringResource(Res.string.strHintSearch),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            AlertCard(
                modifier = Modifier.padding(16.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.strMsgReciterDownloadHint),
                        style = typography.bodyMedium
                    )

                    Text(
                        stringResource(Res.string.downloadRecitations),
                        modifier = Modifier.clickable {
                            openDownloadsScreen()
                        },
                        style = typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = colorScheme.primary
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pagerContentHeight),
            ) { page ->
                if (page == 0) {
                    QuranReciters(
                        viewModel = viewModel,
                        controller = controller,
                        listState = reciterListState,
                        searchQuery = searchQuery,
                    )
                } else {
                    TranslationReciters(
                        viewModel = viewModel,
                        controller = controller,
                        listState = translationListState,
                        searchQuery = searchQuery,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuranReciters(
    viewModel: ReciterSelectorViewModel,
    controller: RecitationController,
    listState: LazyListState,
    searchQuery: String,
) {
    val coroutineScope = rememberCoroutineScope()
    val selectedQuranReciter = RecitationPreferences.observeReciterId()
    val quranReciters by viewModel.quranReciters.collectAsState()

    // on initial load, scroll to the selected reciter
    LaunchedEffect(quranReciters) {
        val index = quranReciters?.indexOfFirst { it.id == selectedQuranReciter } ?: 0

        if (index != -1) {
            listState.scrollToItem(index)
        }
    }

    if (quranReciters == null) {
        return Loader(fill = true)
    }

    val reciters = remember(quranReciters, searchQuery) {
        val list = quranReciters!!
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            list
        } else {
            list.filter { reciter ->
                reciter.matchesQuery(query) ||
                    reciter.getStyleName()?.contains(query, ignoreCase = true) == true
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 48.dp),
    ) {
        items(
            reciters.size,
            key = {
                reciters[it].id
            },
        ) { index ->
            val reciter = reciters[index]

            RadioItem(
                titleStr = reciter.getReciterName(),
                subtitleStr = reciter.getStyleName(),
                selected = reciter.id == selectedQuranReciter,
                onClick = {
                    if (reciter.id != selectedQuranReciter) {
                        coroutineScope.launch {
                            RecitationPreferences.setReciterId(reciter.id)
                            controller.setReciter(reciter.id, RecitationAudioKind.QURAN)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun TranslationReciters(
    viewModel: ReciterSelectorViewModel,
    controller: RecitationController,
    listState: LazyListState,
    searchQuery: String,
) {
    val coroutineScope = rememberCoroutineScope()
    val selectedTranslationReciter = RecitationPreferences.observeTranslationReciterId()
    val translationReciters by viewModel.translationReciters.collectAsState()

    // on initial load, scroll to the selected reciter
    LaunchedEffect(translationReciters) {
        val index = translationReciters?.indexOfFirst { it.id == selectedTranslationReciter } ?: 0

        if (index != -1) {
            listState.scrollToItem(index)
        }
    }

    if (translationReciters == null) {
        return Loader(fill = true)
    }

    val reciters = remember(translationReciters, searchQuery) {
        val list = translationReciters!!
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            list
        } else {
            list.filter { reciter ->
                reciter.matchesQuery(query) ||
                    reciter.langName.contains(query, ignoreCase = true) ||
                    reciter.book?.contains(query, ignoreCase = true) == true
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 48.dp),
    ) {
        items(
            reciters.size,
            key = {
                reciters[it].id
            },
        ) { index ->
            val reciter = reciters[index]

            RadioItem(
                titleStr = reciter.getReciterName(),
                subtitleStr = reciter.langName + if (reciter.book.isNullOrEmpty()) "" else " - ${reciter.book}",
                selected = reciter.id == selectedTranslationReciter,
                onClick = {
                    if (reciter.id != selectedTranslationReciter) {
                        coroutineScope.launch {
                            RecitationPreferences.setTranslationReciterId(reciter.id)
                            controller.setReciter(reciter.id, RecitationAudioKind.TRANSLATION)
                        }
                    }
                },
            )
        }
    }
}

private fun openDownloadsScreen() {
    Platform.navigator.navigate(
        SettingRoutes.screen(SettingRoutes.RECITATION_DOWNLOAD)
    )
}
