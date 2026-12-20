package com.quranapp.android.screens.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quranapp.android.components.IndexMenuButton
import com.quranapp.android.components.mainBottomNavigationOuterHeight
import com.quranapp.android.components.common.CenteredSecondaryScrollableTabRow
import com.quranapp.android.components.common.Chip
import com.quranapp.android.components.common.Loader
import com.quranapp.android.components.common.dialogs.AlertDialog
import com.quranapp.android.components.common.dialogs.AlertDialogAction
import com.quranapp.android.components.common.dialogs.AlertDialogActionStyle
import com.quranapp.android.components.common.dialogs.BottomSheet
import com.quranapp.android.components.player.MINI_PLAYER_HEIGHT
import com.quranapp.android.components.player.rememberMiniPlayerVisibilityState
import com.quranapp.android.components.reader.navigator.ChapterCard
import com.quranapp.android.components.reader.navigator.FilterField
import com.quranapp.android.components.reader.navigator.HizbCard
import com.quranapp.android.components.reader.navigator.JuzCard
import com.quranapp.android.db.relations.NavigationUnit
import com.quranapp.android.db.relations.SurahWithLocalizations
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.any
import com.quranapp.android.generated.resources.chapterFilterLengthLong
import com.quranapp.android.generated.resources.chapterFilterLengthMedium
import com.quranapp.android.generated.resources.chapterFilterLengthShort
import com.quranapp.android.generated.resources.chapterFilters
import com.quranapp.android.generated.resources.clearFilters
import com.quranapp.android.generated.resources.dr_icon_filter
import com.quranapp.android.generated.resources.dr_icon_search
import com.quranapp.android.generated.resources.dr_icon_sort
import com.quranapp.android.generated.resources.favourites
import com.quranapp.android.generated.resources.filterSectionLength
import com.quranapp.android.generated.resources.icon_star_outlined
import com.quranapp.android.generated.resources.msgNoFavouriteChapters
import com.quranapp.android.generated.resources.noResults
import com.quranapp.android.generated.resources.quran_kareem
import com.quranapp.android.generated.resources.sajda
import com.quranapp.android.generated.resources.sortBy
import com.quranapp.android.generated.resources.strHintSearch
import com.quranapp.android.generated.resources.strHintSearchBy
import com.quranapp.android.generated.resources.strHintSearchChapter
import com.quranapp.android.generated.resources.strHintSearchHizb
import com.quranapp.android.generated.resources.strLabelCancel
import com.quranapp.android.generated.resources.strLabelDone
import com.quranapp.android.generated.resources.strLabelRemove
import com.quranapp.android.generated.resources.strTitleChapInfoRevType
import com.quranapp.android.generated.resources.strTitleFilters
import com.quranapp.android.generated.resources.strTitleHolyQuran
import com.quranapp.android.generated.resources.strTitleMadani
import com.quranapp.android.generated.resources.strTitleMakki
import com.quranapp.android.generated.resources.strTitleReaderChapters
import com.quranapp.android.generated.resources.strTitleReaderHizb
import com.quranapp.android.generated.resources.strTitleReaderJuz
import com.quranapp.android.generated.resources.titleRemoveFromFavourites
import com.quranapp.android.generated.resources.withSajda
import com.quranapp.android.generated.resources.withoutSajda
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.navigation.AppRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.theme.tightTextStyle
import com.quranapp.android.utils.reader.ReaderChapterIndexFilters
import com.quranapp.android.utils.reader.ReaderChapterLengthFilter
import com.quranapp.android.utils.reader.ReaderChapterRevelationFilter
import com.quranapp.android.utils.reader.ReaderChapterSajdaFilter
import com.quranapp.android.utils.reader.factory.ReaderFactory
import com.quranapp.android.utils.reader.filteredByChapterIndex
import com.quranapp.android.viewmodel.ReaderIndexViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private enum class ReaderIndexTab {
    chapters,
    juz,
    hizb,
    favourites
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderIndexScreen() {
    val viewModel = appViewModel<ReaderIndexViewModel>()

    val surahs by viewModel.surahs.collectAsState()
    val juzs by viewModel.juzs.collectAsState()
    val hizbs by viewModel.hizbs.collectAsState()

    val tabs = remember {
        listOf(
            ReaderIndexTab.chapters,
            ReaderIndexTab.juz,
            ReaderIndexTab.hizb,
            ReaderIndexTab.favourites,
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    var reversedMask by rememberSaveable { mutableIntStateOf(0) }
    val isReversed: (ReaderIndexTab) -> Boolean = { tab ->
        (reversedMask and (1 shl tab.ordinal)) != 0
    }

    val chaptersListState = rememberLazyGridState()
    val juzListState = rememberLazyGridState()
    val hizbListState = rememberLazyGridState()
    val favListState = rememberLazyGridState()

    val scope = rememberCoroutineScope()

    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = topAppBarState,
        snapAnimationSpec = null
    )

    val playerVisibilityState = rememberMiniPlayerVisibilityState()
    val listBottomPadding = mainBottomNavigationOuterHeight() +
        (if (playerVisibilityState.isVisible) MINI_PLAYER_HEIGHT else 0.dp) +
        16.dp

    val toggleSort: (ReaderIndexTab) -> Unit = { tab ->
        reversedMask = reversedMask xor (1 shl tab.ordinal)

        scope.launch {
            when (tab) {
                ReaderIndexTab.chapters -> chaptersListState.scrollToItem(0)
                ReaderIndexTab.juz -> juzListState.scrollToItem(0)
                ReaderIndexTab.hizb -> hizbListState.scrollToItem(0)
                else -> {}
            }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorScheme.background,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        topBar = {
            ReaderIndexTopBar(scrollBehavior)
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ReaderIndexTabs(
                modifier = Modifier.zIndex(1f),
                selectedTabIndex = pagerState.currentPage,
                onTabSelected = { index ->
                    if (index == pagerState.currentPage) {
                        scope.launch {
                            when (index) {
                                0 -> chaptersListState.scrollToItem(0)
                                1 -> juzListState.scrollToItem(0)
                                2 -> hizbListState.scrollToItem(0)
                                3 -> favListState.scrollToItem(0)
                            }
                        }
                    } else {
                        scope.launch {
                            pagerState.scrollToPage(index)
                        }
                    }
                }
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> ReaderIndexChaptersList(
                        viewModel = viewModel,
                        surahs = surahs,
                        reversed = isReversed(ReaderIndexTab.chapters),
                        onToggleSort = { toggleSort(ReaderIndexTab.chapters) },
                        listState = chaptersListState,
                        bottomPadding = listBottomPadding,
                    )

                    1 -> ReaderIndexJuzList(
                        viewModel = viewModel,
                        juzs = juzs,
                        reversed = isReversed(ReaderIndexTab.juz),
                        onToggleSort = { toggleSort(ReaderIndexTab.juz) },
                        listState = juzListState,
                        bottomPadding = listBottomPadding,
                    )

                    2 -> ReaderIndexHizbList(
                        viewModel = viewModel,
                        hizbs = hizbs,
                        reversed = isReversed(ReaderIndexTab.hizb),
                        onToggleSort = { toggleSort(ReaderIndexTab.hizb) },
                        listState = hizbListState,
                        bottomPadding = listBottomPadding,
                    )

                    3 -> ReaderIndexFavChaptersList(
                        viewModel = viewModel,
                        surahs = surahs,
                        listState = favListState,
                        bottomPadding = listBottomPadding,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderIndexTopBar(
    scrollBehavior: TopAppBarScrollBehavior
) {
    val density = LocalDensity.current
    val collapsedFraction = scrollBehavior.state.collapsedFraction
    val titleText = stringResource(Res.string.strTitleHolyQuran)
    val titleStyle = MaterialTheme.typography.titleSmall.merge(tightTextStyle)
    val textMeasurer = rememberTextMeasurer()

    var headerWidthPx by remember { mutableIntStateOf(0) }
    var collapsedHeightPx by remember { mutableIntStateOf(0) }

    val expandedFixedHeightPx = with(density) {
        24.dp.roundToPx() * 2 + 100.dp.roundToPx() + 8.dp.roundToPx()
    }
    val titleHeightPx = remember(textMeasurer, titleText, titleStyle, density, headerWidthPx) {
        val constraints = if (headerWidthPx > 0) {
            Constraints(maxWidth = headerWidthPx)
        } else {
            Constraints()
        }
        textMeasurer.measure(
            text = titleText,
            style = titleStyle,
            constraints = constraints,
        ).size.height
    }
    val expandedHeightPx = expandedFixedHeightPx + titleHeightPx

    LaunchedEffect(expandedHeightPx, collapsedHeightPx) {
        if (expandedHeightPx > 0 && collapsedHeightPx > 0) {
            val newLimit = -(expandedHeightPx - collapsedHeightPx).coerceAtLeast(0).toFloat()
            scrollBehavior.state.heightOffsetLimit = newLimit
            scrollBehavior.state.heightOffset =
                scrollBehavior.state.heightOffset.coerceIn(newLimit, 0f)
        }
    }

    val padding = lerp(
        start = 24.dp,
        stop = 0.dp,
        fraction = collapsedFraction
    )

    val iconBottomSpacing = lerp(
        start = 8.dp,
        stop = 0.dp,
        fraction = collapsedFraction
    )

    val heightModifier = if (collapsedHeightPx > 0) {
        val expandedHeight = with(density) { expandedHeightPx.toDp() }
        val collapsedHeight = with(density) { collapsedHeightPx.toDp() }
        Modifier.height(lerp(expandedHeight, collapsedHeight, collapsedFraction))
    } else {
        Modifier
    }

    val dragState = rememberDraggableState { delta ->
        scrollBehavior.state.heightOffset += delta
    }

    val topBarInsets = WindowInsets.systemBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.surfaceContainer)
            .windowInsetsPadding(topBarInsets)
            .onSizeChanged { size ->
                headerWidthPx = size.width
            }
            .then(heightModifier)
            .clipToBounds()
            .draggable(
                orientation = Orientation.Vertical,
                state = dragState,
                enabled = !scrollBehavior.isPinned,
            ),
    ) {
        ReaderIndexHeader(
            titleText = titleText,
            titleStyle = titleStyle,
            padding = padding,
            iconBottomSpacing = iconBottomSpacing,
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { size ->
                    collapsedHeightPx = size.height
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    Platform.navigator.navigate(AppRoute.Screen(AppRoutes.SEARCH))
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.dr_icon_search),
                    contentDescription = stringResource(Res.string.strHintSearch),
                    tint = colorScheme.onSurface
                )
            }

            Spacer(
                modifier = Modifier.weight(1f)
            )

            IndexMenuButton()
        }
    }
}

@Composable
private fun ReaderIndexHeader(
    titleText: String,
    titleStyle: TextStyle,
    padding: Dp,
    iconBottomSpacing: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = padding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(Res.drawable.quran_kareem),
            contentDescription = titleText,
            modifier = Modifier
                .height(100.dp),
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(colorScheme.primary)
        )

        Spacer(modifier = Modifier.height(iconBottomSpacing))

        Text(
            text = titleText,
            style = titleStyle,
            color = colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(padding))
    }
}

@Composable
private fun ReaderIndexTabs(
    modifier: Modifier = Modifier,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
) {
    val tabs = listOf(
        Res.string.strTitleReaderChapters,
        Res.string.strTitleReaderJuz,
        Res.string.strTitleReaderHizb,
        Res.string.favourites,
    )
    val borderColor = colorScheme.outlineVariant

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .background(colorScheme.surfaceContainer)
            .drawBehind {
                val strokeWidth = 1.dp.toPx()

                drawLine(
                    color = borderColor,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = strokeWidth
                )
            },
        shadowElevation = 2.dp,
    ) {
        CenteredSecondaryScrollableTabRow(
            selectedTabIndex = selectedTabIndex,
            tabCount = tabs.size,
            containerColor = colorScheme.surfaceContainer
        ) { index, tabModifier ->
            val isSelected = selectedTabIndex == index
            val titleRes = tabs[index]

            Tab(
                modifier = tabModifier,
                selected = isSelected,
                selectedContentColor = colorScheme.primary,
                unselectedContentColor = colorScheme.onSurfaceVariant,
                onClick = { onTabSelected(index) },
                text = {
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderIndexChaptersList(
    viewModel: ReaderIndexViewModel,
    surahs: List<SurahWithLocalizations>,
    reversed: Boolean,
    onToggleSort: () -> Unit,
    listState: LazyGridState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val favChapters by viewModel.favouriteChapters.collectAsStateWithLifecycle()

    val chapterFilters by viewModel.chapterIndexFilters.collectAsState()
    val surahNosWithSajdah by viewModel.surahNosWithSajdah.collectAsState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filteredSurahs by remember { mutableStateOf(surahs) }
    var filterSheetOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(
        searchQuery,
        surahs,
        reversed,
        chapterFilters,
        surahNosWithSajdah,
    ) {
        val query = searchQuery.lowercase().trim()
        val searched = if (query.isEmpty()) {
            surahs
        } else {
            val surahNos = viewModel.repository.searchSurahNos(query)
            surahs.filter { it.surah.surahNo in surahNos }
        }
        val filtered = searched.filteredByChapterIndex(chapterFilters, surahNosWithSajdah)
        filteredSurahs = if (reversed) filtered.reversed() else filtered
    }

    if (surahs.isEmpty()) return Loader(true)

    val isFilterApplied = !chapterFilters.isDefault()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cellCount = if (maxWidth < 600.dp) 1 else 2

        Box(modifier = Modifier.fillMaxSize()) {
            CollapsibleFilterBarContainer(
                listState = listState,
                modifier = Modifier.fillMaxSize(),
                filterBar = {
                    FilterField(
                        modifier = Modifier.weight(1f),
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        hint = stringResource(Res.string.strHintSearchChapter),
                        keyboardType = KeyboardType.Text,
                    )

                    BadgedBox(
                        badge = {
                            if (isFilterApplied) {
                                Badge()
                            }
                        }
                    ) {
                        IconButton(
                            onClick = { filterSheetOpen = true },
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.dr_icon_filter),
                                contentDescription = stringResource(Res.string.chapterFilters),
                                tint = if (isFilterApplied) colorScheme.primary else colorScheme.onBackground
                            )
                        }
                    }

                    ReaderIndexSortButton(
                        reversed = reversed,
                        onClick = onToggleSort,
                    )
                },
            ) { filterBarHeight ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cellCount),
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = filterBarHeight + 8.dp,
                        bottom = bottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filteredSurahs.isEmpty() && (searchQuery.isNotBlank() || isFilterApplied)) {
                        item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                            ReaderIndexEmptyResults()
                        }
                    } else {
                        items(filteredSurahs, key = { it.surah.surahNo }) { surah ->
                            val isFav = favChapters.contains(surah.surah.surahNo)

                            ChapterCard(
                                surah = surah,
                                isFavourite = isFav,
                                onClick = {
                                    Platform.navigator.navigate(AppRoute.Reader(ReaderFactory.chapter(surah.surah.surahNo)))
                                },
                                onToggleFavourite = {
                                    scope.launch {
                                        if (isFav) {
                                            viewModel.removeFromFavourites(
                                                surah.surah.surahNo,
                                                favChapters
                                            )
                                        } else {
                                            viewModel.addToFavourites(
                                                surah.surah.surahNo,
                                                favChapters
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            ReaderIndexChapterFiltersSheet(
                isOpen = filterSheetOpen,
                onDismiss = { filterSheetOpen = false },
                filters = chapterFilters,
                onSetFilters = { viewModel.setChapterIndexFilters(it) },
            )
        }
    }
}

@Composable
private fun ReaderIndexJuzList(
    viewModel: ReaderIndexViewModel,
    juzs: List<NavigationUnit>,
    reversed: Boolean,
    onToggleSort: () -> Unit,
    listState: LazyGridState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filteredJuzs by remember { mutableStateOf(juzs) }

    LaunchedEffect(searchQuery, juzs, reversed) {
        val query = searchQuery.lowercase().trim()
        val base = if (query.isEmpty()) {
            juzs
        } else {
            val surahNos = viewModel.repository.searchSurahNos(query)
            juzs.filter { juz ->
                juz.unitNo.toString().contains(query)
                        || juz.ranges.any { it.surah.surah.surahNo in surahNos }
            }
        }
        filteredJuzs = if (reversed) base.reversed() else base
    }

    if (juzs.isEmpty()) return Loader(true)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cellCount = if (maxWidth < 600.dp) 1 else 2

        CollapsibleFilterBarContainer(
            listState = listState,
            modifier = Modifier.fillMaxSize(),
            filterBar = {
                FilterField(
                    modifier = Modifier.weight(1f),
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    hint = stringResource(Res.string.strHintSearchBy),
                    keyboardType = KeyboardType.Text,
                )

                ReaderIndexSortButton(
                    reversed = reversed,
                    onClick = onToggleSort,
                )
            },
        ) { filterBarHeight ->
            LazyVerticalGrid(
                columns = GridCells.Fixed(cellCount),
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = filterBarHeight + 8.dp,
                    bottom = bottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredJuzs.isEmpty() && searchQuery.isNotBlank()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        ReaderIndexEmptyResults()
                    }
                } else {
                    items(filteredJuzs, key = { it.unitNo }) { juz ->
                        JuzCard(
                            juz = juz,
                            onClick = {
                                Platform.navigator.navigate(AppRoute.Reader(ReaderFactory.juz(juz.unitNo)))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderIndexHizbList(
    viewModel: ReaderIndexViewModel,
    hizbs: List<NavigationUnit>,
    reversed: Boolean,
    onToggleSort: () -> Unit,
    listState: LazyGridState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filteredHizbs by remember { mutableStateOf(hizbs) }

    LaunchedEffect(searchQuery, hizbs, reversed) {
        val query = searchQuery.lowercase().trim()
        val base = if (query.isEmpty()) {
            hizbs
        } else {
            val surahNos = viewModel.repository.searchSurahNos(query)
            hizbs.filter { hizb ->
                hizb.unitNo.toString().contains(query)
                        || hizb.ranges.any { it.surah.surah.surahNo in surahNos }
            }
        }
        filteredHizbs = if (reversed) base.reversed() else base
    }

    if (hizbs.isEmpty()) return Loader(true)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cellCount = if (maxWidth < 300.dp) 1 else 2

        CollapsibleFilterBarContainer(
            listState = listState,
            modifier = Modifier.fillMaxSize(),
            filterBar = {
                FilterField(
                    modifier = Modifier.weight(1f),
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    hint = stringResource(Res.string.strHintSearchHizb),
                    keyboardType = KeyboardType.Text,
                )

                ReaderIndexSortButton(
                    reversed = reversed,
                    onClick = onToggleSort,
                )
            },
        ) { filterBarHeight ->
            LazyVerticalGrid(
                columns = GridCells.Fixed(cellCount),
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = filterBarHeight + 8.dp,
                    bottom = bottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredHizbs.isEmpty() && searchQuery.isNotBlank()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        ReaderIndexEmptyResults()
                    }
                } else {
                    items(filteredHizbs, key = { it.unitNo }) { hizb ->
                        HizbCard(
                            hizb = hizb,
                            onClick = {
                                Platform.navigator.navigate(AppRoute.Reader(ReaderFactory.hizb(hizb.unitNo)))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderIndexFavChaptersList(
    viewModel: ReaderIndexViewModel,
    surahs: List<SurahWithLocalizations>,
    listState: LazyGridState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val favChapters by viewModel.favouriteChapters.collectAsStateWithLifecycle()

    val favSurahs = remember(surahs, favChapters) {
        favChapters.mapNotNull { chapterNo ->
            surahs.find { it.surah.surahNo == chapterNo }
        }
    }

    when {
        favChapters.isEmpty() -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.icon_star_outlined),
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = stringResource(Res.string.msgNoFavouriteChapters),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        else -> {
            BoxWithConstraints {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (maxWidth < 600.dp) 1 else 2),
                    state = listState,
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = bottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(favSurahs, key = { it.surah.surahNo }) { surah ->
                        var confirmRemove by remember { mutableStateOf(false) }

                        ChapterCard(
                            surah = surah,
                            isFavourite = true,
                            onClick = {
                                Platform.navigator.navigate(
                                    AppRoute.Reader(
                                        ReaderFactory.chapter(
                                            surah.surah.surahNo
                                        )
                                    )
                                )
                            },
                            onToggleFavourite = { confirmRemove = true }
                        )

                        if (confirmRemove) {
                            AlertDialog(
                                isOpen = true,
                                onClose = { confirmRemove = false },
                                title = stringResource(Res.string.titleRemoveFromFavourites),
                                actions = listOf(
                                    AlertDialogAction(
                                        text = stringResource(Res.string.strLabelCancel),
                                    ),
                                    AlertDialogAction(
                                        text = stringResource(Res.string.strLabelRemove),
                                        style = AlertDialogActionStyle.Danger,
                                        onClick = {
                                            scope.launch {
                                                viewModel.removeFromFavourites(
                                                    surah.surah.surahNo,
                                                    favChapters,
                                                )
                                            }
                                        },
                                    ),
                                ),
                            ) {
                                Text(
                                    text = surah.getCurrentName(),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderIndexChapterFiltersSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    filters: ReaderChapterIndexFilters,
    onSetFilters: (ReaderChapterIndexFilters) -> Unit,
) {
    BottomSheet(
        isOpen = isOpen,
        onDismiss = onDismiss,
        icon = Res.drawable.dr_icon_filter,
        title = stringResource(Res.string.strTitleFilters),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.strTitleChapInfoRevType),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip(
                    selected = filters.revelation == ReaderChapterRevelationFilter.any,
                    onClick = {
                        onSetFilters(filters.copy(revelation = ReaderChapterRevelationFilter.any))
                    },
                    label = { Text(stringResource(Res.string.any)) },
                )
                Chip(
                    selected = filters.revelation == ReaderChapterRevelationFilter.meccan,
                    onClick = {
                        onSetFilters(filters.copy(revelation = ReaderChapterRevelationFilter.meccan))
                    },
                    label = { Text(stringResource(Res.string.strTitleMakki)) },
                )
                Chip(
                    selected = filters.revelation == ReaderChapterRevelationFilter.medinan,
                    onClick = {
                        onSetFilters(filters.copy(revelation = ReaderChapterRevelationFilter.medinan))
                    },
                    label = { Text(stringResource(Res.string.strTitleMadani)) },
                )
            }

            Text(
                text = stringResource(Res.string.sajda),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip(
                    selected = filters.sajda == ReaderChapterSajdaFilter.any,
                    onClick = {
                        onSetFilters(filters.copy(sajda = ReaderChapterSajdaFilter.any))
                    },
                    label = { Text(stringResource(Res.string.any)) },
                )
                Chip(
                    selected = filters.sajda == ReaderChapterSajdaFilter.withSajda,
                    onClick = {
                        onSetFilters(filters.copy(sajda = ReaderChapterSajdaFilter.withSajda))
                    },
                    label = { Text(stringResource(Res.string.withSajda)) },
                )
                Chip(
                    selected = filters.sajda == ReaderChapterSajdaFilter.withoutSajda,
                    onClick = {
                        onSetFilters(filters.copy(sajda = ReaderChapterSajdaFilter.withoutSajda))
                    },
                    label = { Text(stringResource(Res.string.withoutSajda)) },
                )
            }

            Text(
                text = stringResource(Res.string.filterSectionLength),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip(
                    selected = filters.length == ReaderChapterLengthFilter.any,
                    onClick = {
                        onSetFilters(filters.copy(length = ReaderChapterLengthFilter.any))
                    },
                    label = { Text(stringResource(Res.string.any)) },
                )
                Chip(
                    selected = filters.length == ReaderChapterLengthFilter.short,
                    onClick = {
                        onSetFilters(filters.copy(length = ReaderChapterLengthFilter.short))
                    },
                    label = { Text(stringResource(Res.string.chapterFilterLengthShort)) },
                )
                Chip(
                    selected = filters.length == ReaderChapterLengthFilter.medium,
                    onClick = {
                        onSetFilters(filters.copy(length = ReaderChapterLengthFilter.medium))
                    },
                    label = { Text(stringResource(Res.string.chapterFilterLengthMedium)) },
                )
                Chip(
                    selected = filters.length == ReaderChapterLengthFilter.long,
                    onClick = {
                        onSetFilters(filters.copy(length = ReaderChapterLengthFilter.long))
                    },
                    label = { Text(stringResource(Res.string.chapterFilterLengthLong)) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorScheme.surfaceContainer)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { onSetFilters(ReaderChapterIndexFilters.Default) },
            ) {
                Text(stringResource(Res.string.clearFilters))
            }

            Button(
                modifier = Modifier.weight(1f),
                onClick = onDismiss,
            ) {
                Text(stringResource(Res.string.strLabelDone))
            }
        }
    }
}

@Composable
private fun CollapsibleFilterBarContainer(
    listState: LazyGridState,
    modifier: Modifier = Modifier,
    filterBar: @Composable RowScope.() -> Unit,
    content: @Composable (filterBarHeight: Dp) -> Unit,
) {
    val density = LocalDensity.current
    val initialHeightPx = remember(density) { with(density) { 70.dp.roundToPx() } }
    var filterBarHeightPx by remember { mutableIntStateOf(initialHeightPx) }
    val filterBarOffsetPx = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(filterBarHeightPx) {
        if (filterBarHeightPx > 0) {
            filterBarOffsetPx.updateBounds(
                lowerBound = -filterBarHeightPx.toFloat(),
                upperBound = 0f,
            )
        }
    }

    LaunchedEffect(listState.canScrollBackward) {
        if (!listState.canScrollBackward && filterBarOffsetPx.value != 0f) {
            filterBarOffsetPx.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    val nestedScrollConnection = remember(filterBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val heightPx = filterBarHeightPx.toFloat()
                if (heightPx <= 0f || consumed.y == 0f) return Offset.Zero

                val nextOffset = (filterBarOffsetPx.value + consumed.y)
                    .coerceIn(-heightPx, 0f)

                if (nextOffset != filterBarOffsetPx.value) {
                    coroutineScope.launch {
                        filterBarOffsetPx.snapTo(nextOffset)
                    }
                }

                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val heightPx = filterBarHeightPx.toFloat()
                if (heightPx > 0f) {
                    val target = if (-filterBarOffsetPx.value > heightPx * 0.5f) {
                        -heightPx
                    } else {
                        0f
                    }

                    if (filterBarOffsetPx.value != target) {
                        filterBarOffsetPx.animateTo(
                            targetValue = target,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        )
                    }
                }

                return Velocity.Zero
            }
        }
    }

    val filterBarHeightDp = with(density) { filterBarHeightPx.toDp() }

    Box(
        modifier = modifier
            .clipToBounds()
            .nestedScroll(nestedScrollConnection),
    ) {
        content(filterBarHeightDp)

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .pointerInput(Unit) {}
                .onSizeChanged { size ->
                    if (size.height > 0 && size.height != filterBarHeightPx) {
                        filterBarHeightPx = size.height
                    }
                }
                .graphicsLayer { translationY = filterBarOffsetPx.value }
                .background(colorScheme.background)
                .onFocusChanged { focusState ->
                    if (focusState.hasFocus && filterBarOffsetPx.value != 0f) {
                        coroutineScope.launch {
                            filterBarOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            )
                        }
                    }
                }
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = filterBar,
        )
    }
}

@Composable
private fun ReaderIndexEmptyResults() {
    Text(
        text = stringResource(Res.string.noResults),
        style = MaterialTheme.typography.bodyMedium,
        color = colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 16.dp),
    )
}

@Composable
private fun ReaderIndexSortButton(
    reversed: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(42.dp),
    ) {
        Icon(
            painter = painterResource(Res.drawable.dr_icon_sort),
            contentDescription = stringResource(Res.string.sortBy),
            tint = if (reversed) colorScheme.primary else colorScheme.onBackground,
            modifier = Modifier.rotate(
                if (reversed) 180F else 0F
            )
        )
    }
}
