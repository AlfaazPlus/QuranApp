package com.quranapp.android.components.player.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.GroupedCardRow
import com.alfaazplus.peacedesign.ui.components.GroupedRadioButton
import com.alfaazplus.peacedesign.ui.components.PeaceDropdownMenu
import com.alfaazplus.peacedesign.ui.components.PeaceDropdownMenuDivider
import com.alfaazplus.peacedesign.ui.components.PeaceDropdownMenuItem
import com.alfaazplus.peacedesign.ui.components.groupedCardItems
import com.quranapp.android.api.models.recitation2.RecitationTranslationModel
import com.quranapp.android.components.common.Chip
import com.quranapp.android.components.common.IconButton
import com.quranapp.android.components.common.Loader
import com.quranapp.android.components.common.RadioItem
import com.quranapp.android.components.common.SearchTextField
import com.quranapp.android.components.common.dialogs.BottomSheetBare
import com.quranapp.android.extensions.appViewModel
import com.alfaazplus.peacedesign.ui.components.horizontalFadingEdge
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.clearFilters
import com.quranapp.android.generated.resources.dr_icon_chevron_down
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import com.quranapp.android.generated.resources.dr_icon_close
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.dr_icon_refresh
import com.quranapp.android.generated.resources.dr_icon_search
import com.quranapp.android.generated.resources.ic_mic
import com.quranapp.android.generated.resources.item_count
import com.quranapp.android.generated.resources.labelTranslation
import com.quranapp.android.generated.resources.strHintSearch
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val RECITER_SELECTOR_TABS = listOf(
    Res.string.strTitleQuran,
    Res.string.labelTranslation,
)

@Composable
fun ReciterSelectorSheet(
    controller: RecitationController,
    isOpen: Boolean,
    onClose: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val viewModel = appViewModel<ReciterSelectorViewModel>()

    val density = LocalDensity.current
    val containerHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val sheetContentHeight = (containerHeight * 0.8f).coerceAtLeast(240.dp)

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { RECITER_SELECTOR_TABS.size }
    )
    val reciterListState = rememberLazyListState()
    val translationListState = rememberLazyListState()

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
        dragHandle = null,
        sheetGesturesEnabled = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(sheetContentHeight)
                .background(colorScheme.background)
        ) {
            SecondaryTabRow(selectedTabIndex = pagerState.currentPage) {
                RECITER_SELECTOR_TABS.forEachIndexed { index, titleRes ->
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

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                if (page == 0) {
                    QuranReciters(
                        viewModel = viewModel,
                        controller = controller,
                        listState = reciterListState,
                    )
                } else {
                    TranslationReciters(
                        viewModel = viewModel,
                        controller = controller,
                        listState = translationListState,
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
) {
    val coroutineScope = rememberCoroutineScope()
    val appLocale = LocalAppLocale.current
    val selectedQuranReciter = RecitationPreferences.observeReciterId()
    val quranManifest by viewModel.quranManifest.collectAsState()
    val quranReciters = quranManifest?.reciters
    val metaSchema = quranManifest?.metaSchema.orEmpty()
    var searchQuery by remember { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var selectedFilters by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var hasScrolledToSelected by remember { mutableStateOf(false) }

    LaunchedEffect(quranReciters) {
        val list = quranReciters ?: return@LaunchedEffect
        if (hasScrolledToSelected) return@LaunchedEffect
        hasScrolledToSelected = true

        val index = list.indexOfFirst { it.id == selectedQuranReciter }

        if (index != -1) {
            listState.scrollToItem(index, -100)
        }
    }

    if (quranReciters == null) {
        return Loader(fill = true)
    }

    val [availableFilters, subtitleById] = remember(quranReciters, metaSchema, appLocale) {
        val groups = LinkedHashMap<String, LinkedHashMap<String, String>>(metaSchema.size)
        val subtitles = HashMap<String, String?>(quranReciters.size)

        // Seed from schema order first so chip ordering matches meta_schema.
        metaSchema.keys.forEach { metaKey ->
            groups[metaKey] = LinkedHashMap()
        }

        val fallbackCodes = appLocale.fallbackLanguageCodes(default = "ar").toList()

        for (reciter in quranReciters) {
            if (reciter.meta.isEmpty()) {
                subtitles[reciter.id] = reciter.getSubtitle(metaSchema)
                continue
            }

            var first: String? = null
            var builder: StringBuilder? = null

            for ([metaKey, valueId] in reciter.meta) {
                if (valueId.isBlank()) continue

                val bucket = groups.getOrPut(metaKey) { LinkedHashMap() }
                val label = bucket.getOrPut(valueId) {
                    val translations = metaSchema[metaKey]?.values?.get(valueId)
                    if (translations.isNullOrEmpty()) {
                        valueId
                    } else {
                        fallbackCodes.firstNotNullOfOrNull { code ->
                            translations[code]?.takeIf { it.isNotBlank() }
                        } ?: translations.values.firstOrNull { it.isNotBlank() } ?: valueId
                    }
                }

                if (first == null) {
                    first = label
                } else {
                    val sb = builder ?: StringBuilder(first).also { builder = it }
                    sb.append(" • ").append(label)
                }
            }

            subtitles[reciter.id] = builder?.toString() ?: first
        }

        val ordered = LinkedHashMap<String, List<Map.Entry<String, String>>>(groups.size)
        for ([metaKey, values] in groups) {
            if (values.isNotEmpty()) {
                ordered[metaKey] = values.entries.toList()
            }
        }

        ordered to subtitles
    }

    val filterLabels = remember(availableFilters, metaSchema, appLocale) {
        val fallbackCodes = appLocale.fallbackLanguageCodes(default = "en").toList()

        availableFilters.keys.associateWith { metaKey ->
            val labelMap = metaSchema[metaKey]?.label

            if (labelMap.isNullOrEmpty()) {
                metaKey
            } else {
                fallbackCodes.firstNotNullOfOrNull { code ->
                    labelMap[code]?.takeIf { it.isNotBlank() }
                } ?: labelMap.values.firstOrNull { it.isNotBlank() } ?: metaKey
            }
        }
    }

    val nameById = remember(quranReciters, appLocale) {
        val fallbackCodes = appLocale.fallbackLanguageCodes(default = "en").toList()
        HashMap<String, String>(quranReciters.size).apply {
            for (reciter in quranReciters) {
                put(
                    reciter.id,
                    fallbackCodes.firstNotNullOfOrNull { reciter.translations[it] }
                        ?: reciter.reciter
                )
            }
        }
    }

    val reciters = remember(quranReciters, metaSchema, searchQuery, selectedFilters) {
        val query = searchQuery.trim()
        if (query.isEmpty() && selectedFilters.isEmpty()) {
            quranReciters
        } else {
            quranReciters.filter { reciter ->
                val matchesFilters = selectedFilters.all { [metaKey, valueId] ->
                    reciter.meta[metaKey] == valueId
                }

                matchesFilters && (query.isEmpty() || reciter.matchesSearch(query, metaSchema))
            }
        }
    }

    CollapsibleHeaderBox(
        listState = listState,
        headerExpanded = isSearchExpanded || searchQuery.isNotBlank(),
        header = {
            ReciterFilterBar(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                isSearchExpanded = isSearchExpanded,
                onSearchExpandedChange = { isSearchExpanded = it },
                availableFilters = availableFilters,
                filterLabels = filterLabels,
                selectedFilters = selectedFilters,
                onFilterSelect = { metaKey, valueId ->
                    selectedFilters = if (valueId == null) {
                        selectedFilters - metaKey
                    } else {
                        selectedFilters + (metaKey to valueId)
                    }
                },
            )
        },
    ) { topPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                top = topPadding,
                start = 16.dp,
                end = 16.dp,
                bottom = 48.dp,
            ),
        ) {
            groupedCardItems(
                items = reciters,
                key = { _, reciter -> reciter.id },
                contentType = { _, _ -> "quran_reciter" },
            ) { _, reciter ->
                val isSelected = reciter.id == selectedQuranReciter
                val subtitle = subtitleById[reciter.id]
                val reciterName = nameById[reciter.id] ?: reciter.reciter

                GroupedCardRow(
                    title = reciterName,
                    subtitle = subtitle,
                    selected = isSelected,
                    role = Role.RadioButton,
                    leading = {
                        GroupedRadioButton(
                            selected = isSelected,
                            onClick = null,
                        )
                    },
                    onClick = {
                        if (!isSelected) {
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
}

@Composable
private fun TranslationReciters(
    viewModel: ReciterSelectorViewModel,
    controller: RecitationController,
    listState: LazyListState,
) {
    val coroutineScope = rememberCoroutineScope()
    val appLocale = LocalAppLocale.current
    val selectedTranslationReciter = RecitationPreferences.observeTranslationReciterId()
    val translationReciters by viewModel.translationReciters.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    var expandedLangCodes by remember { mutableStateOf<Set<String>>(emptySet()) }
    var hasScrolledToSelected by remember { mutableStateOf(false) }

    LaunchedEffect(translationReciters) {
        val list = translationReciters ?: return@LaunchedEffect
        if (hasScrolledToSelected) return@LaunchedEffect
        hasScrolledToSelected = true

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

    val nameById = remember(translationReciters, appLocale) {
        val list = translationReciters!!
        val fallbackCodes = appLocale.fallbackLanguageCodes(default = "en").toList()

        HashMap<String, String>(list.size).apply {
            for (reciter in list) {
                put(
                    reciter.id,
                    fallbackCodes.firstNotNullOfOrNull { reciter.translations[it] }
                        ?: reciter.reciter
                )
            }
        }
    }

    CollapsibleHeaderBox(
        listState = listState,
        headerExpanded = searchQuery.isNotBlank(),
        header = {
            SearchTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = stringResource(Res.string.strHintSearch),
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.dr_icon_search),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = colorScheme.onSurface.alpha(0.5f),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = 16.dp,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 8.dp,
                    ),
            )
        },
    ) { topPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(
                top = topPadding,
                start = 16.dp,
                end = 16.dp,
                bottom = 48.dp,
            ),
        ) {
            items(
                groupedReciters,
                key = { it.key },
                contentType = { "translation_lang_group" },
            ) { [langCode, groupReciters] ->
                val isExpanded = searchQuery.isNotBlank() || langCode in expandedLangCodes

                TranslationLanguageGroupCard(
                    langName = groupReciters.firstOrNull()?.langName ?: langCode,
                    reciters = groupReciters,
                    nameById = nameById,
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
}

@Composable
private fun TranslationLanguageGroupCard(
    langName: String,
    reciters: List<RecitationTranslationModel>,
    nameById: Map<String, String>,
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
                            titleStr = nameById[reciter.id] ?: reciter.reciter,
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

@Composable
private fun ReciterFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isSearchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    availableFilters: Map<String, List<Map.Entry<String, String>>>,
    filterLabels: Map<String, String>,
    selectedFilters: Map<String, String>,
    onFilterSelect: (String, String?) -> Unit,
) {
    val searchFocusRequester = remember { FocusRequester() }
    val filterEntries = remember(availableFilters) { availableFilters.entries.toList() }
    var expandedFilterKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            searchFocusRequester.requestFocus()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(
                top = 16.dp,
                start = 16.dp,
                end = 16.dp,
                bottom = 8.dp,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (availableFilters.isEmpty()) {
            SearchTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = stringResource(Res.string.strHintSearch),
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.dr_icon_search),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = colorScheme.onSurface.alpha(0.5f),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (isSearchExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SearchTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = stringResource(Res.string.strHintSearch),
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.dr_icon_search),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = colorScheme.onSurface.alpha(0.5f),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(searchFocusRequester),
                )

                IconButton(
                    painter = painterResource(Res.drawable.dr_icon_close),
                ) {
                    onSearchQueryChange("")
                    onSearchExpandedChange(false)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val rowState = rememberLazyListState()

                LazyRow(
                    state = rowState,
                    modifier = Modifier.weight(1f).horizontalFadingEdge(rowState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(
                        filterEntries,
                        key = { it.key },
                    ) { [metaKey, options] ->
                        val selectedValueId = selectedFilters[metaKey]
                        val selectedLabel = options
                            .firstOrNull { it.key == selectedValueId }
                            ?.value
                        val defaultLabel = filterLabels[metaKey] ?: metaKey

                        Box {
                            Chip(
                                selected = selectedValueId != null,
                                label = {
                                    Text(
                                        text = selectedLabel ?: defaultLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.dr_icon_chevron_down),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                onClick = { expandedFilterKey = metaKey },
                            )

                            PeaceDropdownMenu(
                                expanded = expandedFilterKey == metaKey,
                                onDismissRequest = { expandedFilterKey = null },
                            ) {
                                if (selectedValueId != null) {
                                    PeaceDropdownMenuItem(
                                        text = stringResource(Res.string.clearFilters),
                                        destructive = true,
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(Res.drawable.dr_icon_close),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        onClick = {
                                            onFilterSelect(metaKey, null)
                                            expandedFilterKey = null
                                        },
                                    )

                                    PeaceDropdownMenuDivider()
                                }

                                options.forEach { [valueId, valueLabel] ->
                                    PeaceDropdownMenuItem(
                                        text = valueLabel,
                                        selected = selectedValueId == valueId,
                                        onClick = {
                                            onFilterSelect(
                                                metaKey,
                                                valueId
                                            )
                                            expandedFilterKey = null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    painter = painterResource(Res.drawable.dr_icon_search),
                ) {
                    onSearchExpandedChange(true)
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

@Composable
private fun CollapsibleHeaderBox(
    listState: LazyListState,
    headerExpanded: Boolean = false,
    initialHeaderHeight: Dp = 72.dp,
    header: @Composable () -> Unit,
    content: @Composable (topPadding: Dp) -> Unit,
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val initialHeaderHeightPx = with(density) { initialHeaderHeight.roundToPx() }
    var headerHeightPx by remember { mutableIntStateOf(initialHeaderHeightPx) }
    val headerOffsetPx = remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    fun animateHeaderTo(target: Float) {
        if (headerOffsetPx.floatValue == target) return

        settleJob?.cancel()
        settleJob = coroutineScope.launch {
            animate(
                initialValue = headerOffsetPx.floatValue,
                targetValue = target,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            ) { value, _ ->
                headerOffsetPx.floatValue = value
            }
        }
    }

    LaunchedEffect(listState.canScrollBackward, headerExpanded) {
        if ((!listState.canScrollBackward || headerExpanded) && headerOffsetPx.floatValue != 0f) {
            animateHeaderTo(0f)
        }
    }

    val nestedScrollConnection = remember(headerHeightPx, headerExpanded) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (headerExpanded) return Offset.Zero

                val heightPx = headerHeightPx.toFloat()
                if (heightPx <= 0f || consumed.y == 0f) return Offset.Zero

                settleJob?.cancel()
                settleJob = null

                val nextOffset = (headerOffsetPx.floatValue + consumed.y).coerceIn(-heightPx, 0f)
                if (nextOffset != headerOffsetPx.floatValue) {
                    headerOffsetPx.floatValue = nextOffset
                }

                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (headerExpanded) return Velocity.Zero

                val heightPx = headerHeightPx.toFloat()
                if (heightPx > 0f) {
                    val target = if (-headerOffsetPx.floatValue > heightPx * 0.5f) {
                        -heightPx
                    } else {
                        0f
                    }
                    animateHeaderTo(target)
                }

                return Velocity.Zero
            }
        }
    }

    val headerHeightDp = with(density) { headerHeightPx.toDp() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .nestedScroll(nestedScrollConnection),
    ) {
        content(headerHeightDp)

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .pointerInput(Unit) {}
                .onSizeChanged { size ->
                    if (size.height > 0 && size.height != headerHeightPx) {
                        headerHeightPx = size.height
                    }
                }
                .graphicsLayer { translationY = headerOffsetPx.floatValue }
                .background(colorScheme.background)
                .onFocusChanged { focusState ->
                    if (focusState.hasFocus && headerOffsetPx.floatValue != 0f) {
                        animateHeaderTo(0f)
                    }
                },
        ) {
            header()
        }
    }
}
