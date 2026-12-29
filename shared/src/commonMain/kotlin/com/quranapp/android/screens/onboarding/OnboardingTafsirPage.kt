package com.quranapp.android.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quranapp.android.components.common.ErrorMessageCard
import com.alfaazplus.peacedesign.ui.components.GroupedCardCategoryLabel
import com.alfaazplus.peacedesign.ui.components.GroupedCardRow
import com.alfaazplus.peacedesign.ui.components.GroupedRadioButton
import com.alfaazplus.peacedesign.ui.components.groupedCardItems
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.viewmodel.TafsirEvent
import com.quranapp.android.viewmodel.TafsirViewModel

@Composable
fun OnboardingTafsirPage(modifier: Modifier = Modifier) {
    val viewModel = appViewModel<TafsirViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        uiState.isLoading -> {
            Column(
                modifier = modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = colorScheme.primary)
            }
        }

        uiState.error != null -> {
            ErrorMessageCard(
                error = uiState.error!!,
                onRetry = { viewModel.onEvent(TafsirEvent.Refresh) },
                modifier = modifier.fillMaxSize(),
            )
        }

        else -> {
            val listState = rememberLazyListState()

            LazyColumn(
                state = listState,
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 24.dp,
                ),
            ) {
                    for (group in uiState.tafsirGroups) {
                        item(
                            key = "h_${group.langCode}",
                            contentType = "tafsir_header",
                        ) {
                            GroupedCardCategoryLabel(title = group.langName)
                        }

                        groupedCardItems(
                            items = group.tafsirs,
                            key = { _, tafsir -> tafsir.key },
                            contentType = { _, _ -> "tafsir_row" },
                        ) { _, tafsir ->
                            val isSelected = tafsir.key == uiState.selectedTafsirKey

                            GroupedCardRow(
                                title = tafsir.name,
                                subtitle = tafsir.author,
                                selected = isSelected,
                                role = Role.RadioButton,
                                titleMaxLines = 2,
                                leading = {
                                    GroupedRadioButton(
                                        selected = isSelected,
                                        onClick = null,
                                    )
                                },
                                onClick = { viewModel.onEvent(TafsirEvent.SelectTafsir(tafsir.key)) },
                            )
                        }
                    }
            }
        }
    }
}
