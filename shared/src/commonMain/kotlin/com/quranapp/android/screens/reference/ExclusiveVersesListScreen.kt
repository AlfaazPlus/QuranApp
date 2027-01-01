package com.quranapp.android.screens.reference

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.AppBar
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.place_count
import com.quranapp.android.generated.resources.strHintSearch
import com.quranapp.android.generated.resources.strMsgSearchNoResultsFound
import com.quranapp.android.locale.rememberLocalized
import com.quranapp.android.models.ExclusiveVerse
import com.quranapp.android.models.ExclusiveVersesScreenKind
import com.quranapp.android.theme.alpha
import com.quranapp.android.theme.tightTextStyle
import com.quranapp.android.utils.quran.parser.QuranExclusiveVerses
import com.quranapp.android.utils.reader.ExclusiveVerseNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

private val ExclusiveVerseCardShape = RoundedCornerShape(12.dp)

@Composable
fun ExclusiveVersesListScreen(kind: ExclusiveVersesScreenKind) {
    val verses = rememberLocalized(kind.dataset) {
        QuranExclusiveVerses.get(kind.dataset)
    }

    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        delay(150.milliseconds)
        debouncedQuery = searchQuery
    }

    val filteredVerses = remember(verses, debouncedQuery) {
        val list = verses ?: return@remember emptyList()
        val q = debouncedQuery.trim()
        if (q.isEmpty()) list
        else {
            list.filter { verse ->
                buildString {
                    append(verse.title)
                    verse.description?.takeIf { it.isNotBlank() }?.let { append(it) }
                    append(verse.inChapters)
                }.contains(q, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(kind.titleRes),
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                searchPlaceholder = stringResource(Res.string.strHintSearch),
            )
        },
    ) { paddingValues ->
        when {
            verses == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            verses.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.strMsgSearchNoResultsFound),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            filteredVerses.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.strMsgSearchNoResultsFound),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            else -> {
                val scope = rememberCoroutineScope()
                val cardColors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer)
                val outlineVariant = colorScheme.outlineVariant
                val cardBorder = remember(outlineVariant) {
                    BorderStroke(1.dp, outlineVariant.alpha(0.5f))
                }
                val baseLabelLarge = MaterialTheme.typography.labelLarge
                val baseBodyMedium = MaterialTheme.typography.bodyMedium
                val baseBodySmall = MaterialTheme.typography.bodySmall
                val titleStyle = remember(baseLabelLarge) {
                    baseLabelLarge.merge(tightTextStyle).copy(fontWeight = FontWeight.SemiBold)
                }
                val bodyStyle = remember(baseBodyMedium) {
                    baseBodyMedium.merge(tightTextStyle)
                }
                val smallStyle = remember(baseBodySmall) {
                    baseBodySmall.merge(tightTextStyle)
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 280.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 64.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = filteredVerses,
                        key = { it.id },
                        contentType = { kind },
                    ) { verse ->
                        ExclusiveVerseCard(
                            kind = kind,
                            verse = verse,
                            shape = ExclusiveVerseCardShape,
                            colors = cardColors,
                            border = cardBorder,
                            titleStyle = titleStyle,
                            bodyStyle = bodyStyle,
                            smallStyle = smallStyle,
                            onClick = {
                                scope.launch {
                                    ExclusiveVerseNavigator.open(kind.dataset, verse)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExclusiveVerseCard(
    kind: ExclusiveVersesScreenKind,
    verse: ExclusiveVerse,
    shape: Shape,
    colors: CardColors,
    border: BorderStroke,
    titleStyle: TextStyle,
    bodyStyle: TextStyle,
    smallStyle: TextStyle,
    onClick: () -> Unit,
) {
    val bodyText = when (kind) {
        ExclusiveVersesScreenKind.Dua -> {
            if (verse.id == 1) null
            else pluralStringResource(Res.plurals.place_count, verse.verses.size, verse.verses.size)
        }

        ExclusiveVersesScreenKind.Solution -> {
            pluralStringResource(Res.plurals.place_count, verse.verses.size, verse.verses.size)
        }

        ExclusiveVersesScreenKind.MajorSins -> {
            verse.description?.takeIf { it.isNotBlank() }
        }

        ExclusiveVersesScreenKind.Etiquette -> {
            verse.inChapters.takeIf { verse.chapters.isNotEmpty() && it.isNotBlank() }
        }
    }

    val footerText = when (kind) {
        ExclusiveVersesScreenKind.Dua -> {
            if (verse.id == 1) null else verse.inChapters.takeIf { it.isNotBlank() }
        }

        ExclusiveVersesScreenKind.MajorSins,
        ExclusiveVersesScreenKind.Solution,
        -> verse.inChapters.takeIf { it.isNotBlank() }

        ExclusiveVersesScreenKind.Etiquette -> null
    }

    val bodyColor = when (kind) {
        ExclusiveVersesScreenKind.Etiquette -> colorScheme.onSurfaceVariant
        ExclusiveVersesScreenKind.MajorSins -> colorScheme.onSurface.copy(alpha = 0.8f)
        ExclusiveVersesScreenKind.Dua,
        ExclusiveVersesScreenKind.Solution,
        -> colorScheme.onSurface.copy(alpha = 0.85f)
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = colors,
        border = border,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = verse.title,
                style = titleStyle,
            )

            bodyText?.let {
                Text(
                    text = it,
                    style = bodyStyle,
                    color = bodyColor,
                )
            }

            footerText?.let {
                Text(
                    text = it,
                    style = smallStyle,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
