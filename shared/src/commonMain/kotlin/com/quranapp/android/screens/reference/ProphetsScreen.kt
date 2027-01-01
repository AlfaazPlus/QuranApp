package com.quranapp.android.screens.reference

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quranapp.android.models.ReferenceThumbnail
import com.quranapp.android.models.ReferenceVerseModel
import com.alfaazplus.peacedesign.ui.components.BottomSheetMenuDefaults
import com.alfaazplus.peacedesign.ui.components.AppBar
import com.alfaazplus.peacedesign.ui.components.BottomSheetMenu
import com.alfaazplus.peacedesign.ui.components.BottomSheetMenuItem
import com.alfaazplus.peacedesign.ui.components.SimpleTooltip
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.alphabetically
import com.quranapp.android.generated.resources.chronological
import com.quranapp.android.generated.resources.dr_icon_sort
import com.alfaazplus.peacedesign.resources.Res as PeaceRes
import com.alfaazplus.peacedesign.resources.ic_check
import com.quranapp.android.generated.resources.sortBy
import com.quranapp.android.generated.resources.strHintSearchProphet
import com.quranapp.android.generated.resources.strMsgReferenceFoundPlaces
import com.quranapp.android.generated.resources.strMsgReferenceInQuran
import com.quranapp.android.generated.resources.strTitleFilters
import com.quranapp.android.generated.resources.strTitleProphets
import com.quranapp.android.locale.rememberLocalized
import com.quranapp.android.models.Prophet
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.navigation.AppRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.theme.alpha
import com.quranapp.android.theme.grayscaleColorFilter
import com.quranapp.android.theme.observeIsMonoPalette
import com.quranapp.android.utils.quran.parser.QuranProphetParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ProphetsScreen() {
    val allProphets = rememberLocalized { QuranProphetParser.parseProphets() }

    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        delay(150.milliseconds)
        debouncedQuery = searchQuery
    }

    var sortMode by remember { mutableIntStateOf(0) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    val displayedProphets = remember(debouncedQuery, sortMode, allProphets) {
        val list = allProphets ?: return@remember emptyList()
        val q = debouncedQuery.trim()
        if (q.isEmpty()) {
            when (sortMode) {
                0 -> list.sortedBy { it.name }
                else -> list.sortedBy { it.order }
            }
        } else {
            val regex = Regex(
                Regex.escape(q),
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
            )
            list.filter { prophet ->
                regex.containsMatchIn(prophet.name + prophet.nameEn + prophet.nameAr)
            }
        }
    }

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(Res.string.strTitleProphets),
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                searchPlaceholder = stringResource(Res.string.strHintSearchProphet),
                actions = {
                    val sortLabel = stringResource(Res.string.strTitleFilters)
                    SimpleTooltip(text = sortLabel) {
                        IconButton(onClick = { sortMenuOpen = true }) {
                            Icon(
                                painter = painterResource(Res.drawable.dr_icon_sort),
                                contentDescription = sortLabel,
                            )
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        when {
            allProphets == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (maxWidth < 600.dp) 1 else 2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 64.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            displayedProphets,
                            key = { "${it.name}_${it.order}_${it.nameEn}" },
                        ) { prophet ->
                            ProphetListItem(prophet = prophet)
                        }
                    }
                }
            }
        }
    }

    BottomSheetMenu(
        isOpen = sortMenuOpen,
        onDismiss = { sortMenuOpen = false },
        icon = painterResource(Res.drawable.dr_icon_sort),
        title = stringResource(Res.string.sortBy),
    ) {
        val options = listOf(
            0 to stringResource(Res.string.alphabetically),
            1 to stringResource(Res.string.chronological),
        )

        options.map { [mode, label] ->
            val selected = sortMode == mode

            BottomSheetMenuItem(
                content = {
                    val contentColor = if (selected) colorScheme.primary else LocalContentColor.current

                    Text(
                        text = label,
                        style = BottomSheetMenuDefaults.labelStyle,
                        color = contentColor,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            painter = painterResource(PeaceRes.drawable.ic_check),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(BottomSheetMenuDefaults.iconSize),
                        )
                    }
                },
                onClick = {
                    sortMode = mode
                    sortMenuOpen = false
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProphetListItem(prophet: Prophet) {
    val isMono = ThemeUtils.observeIsMonoPalette()
    val grayscale = remember { grayscaleColorFilter() }
    val scope = rememberCoroutineScope()

    Card(
        onClick = {
            scope.launch {
                val title = getString(
                    Res.string.strMsgReferenceInQuran,
                    "${prophet.name} (${prophet.honorific})",
                )
                val desc = getString(
                    Res.string.strMsgReferenceFoundPlaces,
                    title,
                    prophet.verses.size,
                )

                Platform.navigator.navigate(
                    AppRoute.Screen(
                        screen = AppRoutes.REFERENCE,
                        extras = ReferenceVerseModel(
                            title = title,
                            desc = desc,
                            chapters = prophet.chapters,
                            verses = prophet.verses,
                            thumbnail = prophet.thumbnail?.let {
                                ReferenceThumbnail.RemoteUrl(it)
                            },
                        ).toExtras(),
                    )
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.alpha(0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(prophet.icon),
                contentDescription = prophet.name,
                modifier = Modifier.size(56.dp),
                colorFilter = if (isMono) grayscale else null,
            )

            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .fillMaxWidth(),
            ) {
                val titleLine = "${prophet.name} (${prophet.honorific})"
                Text(
                    text = titleLine,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "English : ${prophet.nameEn}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 14.sp,
                )
                prophet.inChapters?.takeIf { it.isNotBlank() }?.let { chapters ->
                    Text(
                        text = chapters,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}
