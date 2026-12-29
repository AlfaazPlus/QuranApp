package com.quranapp.android.components.player.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quranapp.android.api.models.recitation2.RecitationTranslationModel
import com.quranapp.android.components.common.AlertCard
import com.quranapp.android.components.common.IconButton
import com.quranapp.android.components.common.Loader
import com.quranapp.android.components.common.RadioItem
import com.quranapp.android.components.common.dialogs.BottomSheetBare
import com.quranapp.android.components.reader.navigator.FilterField
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.extensions.verticalFadingEdge
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.dr_icon_refresh
import com.quranapp.android.generated.resources.ic_mic
import com.quranapp.android.generated.resources.item_count
import com.quranapp.android.generated.resources.labelTranslation
import com.quranapp.android.generated.resources.strHintSearch
import com.quranapp.android.generated.resources.strMsgReciterDownloadHint
import com.quranapp.android.generated.resources.strTitleQuran
import com.quranapp.android.generated.resources.strTitleSelectReciter
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.navigation.SettingRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.RecitationPreferences
import com.quranapp.android.theme.alpha
import com.quranapp.android.utils.mediaplayer.RecitationAudioKind
import com.quranapp.android.utils.mediaplayer.RecitationController
import com.quranapp.android.viewmodel.ReciterSelectorViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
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
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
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
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(
                    if (pagerState.currentPage == 1) colorScheme.background
                    else colorScheme.surface,
                )
        ) {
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

            AlertCard(
                modifier = Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 8.dp,
                ),
                onClick = {
                    openDownloadsScreen()
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(Res.string.strMsgReciterDownloadHint),
                        style = typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )

                    Icon(
                        painter = painterResource(Res.drawable.dr_icon_chevron_right),
                        contentDescription = null
                    )
                }
            }

            FilterField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                hint = stringResource(Res.string.strHintSearch),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 8.dp,
                    ),
            )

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
    val appLocale = LocalAppLocale.current
    val selectedQuranReciter = RecitationPreferences.observeReciterId()
    val quranReciters by viewModel.quranReciters.collectAsState()

    // on initial load, scroll to the selected reciter
    LaunchedEffect(quranReciters) {
        val index = quranReciters?.indexOfFirst { it.id == selectedQuranReciter } ?: 0

        if (index != -1) {
            listState.scrollToItem(index, -100)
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
            list.filter { reciter -> reciter.matchesSearch(query) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().verticalFadingEdge(listState),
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
            val subtitle = remember(reciter, appLocale) { reciter.getSubtitle() }

            RadioItem(
                titleStr = reciter.getReciterName(),
                subtitleStr = subtitle,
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

    var expandedLangCodes by remember { mutableStateOf<Set<String>>(emptySet()) }

    // on initial load, expand and scroll to the group containing the selected reciter
    LaunchedEffect(translationReciters) {
        val list = translationReciters ?: return@LaunchedEffect
        val selected =
            list.firstOrNull { it.id == selectedTranslationReciter } ?: return@LaunchedEffect
        expandedLangCodes = expandedLangCodes + selected.langCode

        var groupIndex = 0
        val seenLangCodes = HashSet<String>()
        for (item in list) {
            if (item.langCode == selected.langCode) {
                break
            }
            if (seenLangCodes.add(item.langCode)) {
                groupIndex++
            }
        }
        listState.scrollToItem(groupIndex, -100)
    }

    if (translationReciters == null) {
        return Loader(fill = true)
    }

    val groupedReciters = remember(translationReciters, searchQuery) {
        val list = translationReciters!!
        val query = searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            list
        } else {
            list.filter { reciter ->
                reciter.matchesQuery(query) ||
                        reciter.langName.contains(query, ignoreCase = true) ||
                        reciter.book?.contains(query, ignoreCase = true) == true
            }
        }
        filtered.groupBy { it.langCode }.entries.toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize()
            .verticalFadingEdge(listState),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
    ) {
        items(
            groupedReciters,
            key = { it.key },
        ) { [langCode, groupReciters] ->
            val isExpanded = searchQuery.isNotBlank() || langCode in expandedLangCodes

            TranslationLanguageGroupCard(
                langName = groupReciters.firstOrNull()?.langName ?: langCode,
                reciters = groupReciters,
                isExpanded = isExpanded,
                selectedTranslationReciter = selectedTranslationReciter,
                onToggle = {
                    expandedLangCodes = if (langCode in expandedLangCodes) {
                        expandedLangCodes - langCode
                    } else {
                        expandedLangCodes + langCode
                    }
                },
                onSelect = { reciterId ->
                    if (reciterId != selectedTranslationReciter) {
                        coroutineScope.launch {
                            RecitationPreferences.setTranslationReciterId(reciterId)
                            controller.setReciter(reciterId, RecitationAudioKind.TRANSLATION)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun TranslationLanguageGroupCard(
    langName: String,
    reciters: List<RecitationTranslationModel>,
    isExpanded: Boolean,
    selectedTranslationReciter: String?,
    onToggle: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = tween(250),
        label = "chevron",
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp),
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = langName,
                        style = typography.labelLarge,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = pluralStringResource(
                            Res.plurals.item_count,
                            reciters.size,
                            reciters.size,
                        ),
                        style = typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                Icon(
                    painter = painterResource(Res.drawable.dr_icon_chevron_right),
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation),
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(250)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
            ) {
                Column {
                    HorizontalDivider(
                        color = colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 0.5.dp,
                    )

                    reciters.forEachIndexed { index, reciter ->
                        RadioItem(
                            titleStr = reciter.getReciterName(),
                            subtitleStr = reciter.book?.takeIf { it.isNotEmpty() },
                            selected = reciter.id == selectedTranslationReciter,
                            onClick = { onSelect(reciter.id) },
                        )

                        if (index < reciters.lastIndex) {
                            HorizontalDivider(
                                color = colorScheme.outlineVariant.copy(alpha = 0.4f),
                                thickness = 0.5.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openDownloadsScreen() {
    Platform.navigator.navigate(
        SettingRoutes.screen(SettingRoutes.RECITATION_DOWNLOAD)
    )
}
