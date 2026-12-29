package com.quranapp.android.screens.onboarding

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quranapp.android.components.common.ErrorMessageCard
import com.quranapp.android.components.common.IconButton
import com.quranapp.android.components.common.Loader
import com.quranapp.android.components.common.SearchTextField
import com.quranapp.android.components.common.dialogs.BottomSheetBare
import com.quranapp.android.components.common.dialogs.MessageDialog
import com.alfaazplus.peacedesign.ui.components.GroupedCard
import com.alfaazplus.peacedesign.ui.components.GroupedCardCategoryLabel
import com.alfaazplus.peacedesign.ui.components.GroupedCardRow
import com.alfaazplus.peacedesign.ui.components.GroupedCheckbox
import com.alfaazplus.peacedesign.ui.components.groupedCardItems
import com.quranapp.android.components.settings.TranslationDownloadList
import com.quranapp.android.components.settings.TranslationSelectionMessages
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.dr_icon_refresh
import com.quranapp.android.generated.resources.strHintSearch
import com.quranapp.android.generated.resources.strLabelClose
import com.quranapp.android.generated.resources.strLabelRetry
import com.quranapp.android.generated.resources.strMsgSomethingWrong
import com.quranapp.android.generated.resources.strTitleDownloadTranslations
import com.quranapp.android.viewmodel.TranslationDownloadEvent
import com.quranapp.android.viewmodel.TranslationDownloadUiEvent
import com.quranapp.android.viewmodel.TranslationDownloadViewModel
import com.quranapp.android.viewmodel.TranslationEvent
import com.quranapp.android.viewmodel.TranslationViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun OnboardingTranslationsPage(modifier: Modifier = Modifier) {
    val viewModel = appViewModel<TranslationViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TranslationSelectionMessages(viewModel)

    LaunchedEffect(Unit) {
        viewModel.onEvent(TranslationEvent.Refresh)
    }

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
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(Res.string.strMsgSomethingWrong),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = { viewModel.onEvent(TranslationEvent.Refresh) }) {
                    Text(stringResource(Res.string.strLabelRetry))
                }
            }
        }

        else -> {
            var showDownloadSheet by remember { mutableStateOf(false) }
            val listState = rememberLazyListState()

            Box(modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 24.dp,
                    ),
                ) {
                        item(key = "download_translations", contentType = "action_card") {
                            GroupedCard {
                                GroupedCardRow(
                                    title = stringResource(Res.string.strTitleDownloadTranslations),
                                    titleColor = colorScheme.primary,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    leading = {
                                        Icon(
                                            painter = painterResource(Res.drawable.dr_icon_download),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = colorScheme.primary,
                                        )
                                    },
                                    trailing = {
                                        Icon(
                                            painter = painterResource(Res.drawable.dr_icon_chevron_right),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = { showDownloadSheet = true },
                                )
                            }
                        }

                        for (group in uiState.translationGroups) {
                            item(
                                key = "h_${group.langCode}",
                                contentType = "translation_header",
                            ) {
                                GroupedCardCategoryLabel(title = group.langName)
                            }

                            groupedCardItems(
                                items = group.translations,
                                key = { _, transl -> transl.bookInfo.slug },
                                contentType = { _, _ -> "translation_row" },
                            ) { _, transl ->
                                val isSelected = uiState.selectedSlugs.contains(transl.bookInfo.slug)

                                GroupedCardRow(
                                    title = transl.bookInfo.bookName,
                                    subtitle = transl.bookInfo.authorName,
                                    selected = isSelected,
                                    role = Role.Checkbox,
                                    titleMaxLines = 2,
                                    leading = {
                                        GroupedCheckbox(
                                            checked = isSelected,
                                            onCheckedChange = null,
                                        )
                                    },
                                    onClick = {
                                        viewModel.onEvent(
                                            TranslationEvent.SelectionChanged(transl, !isSelected),
                                        )
                                    },
                                )
                            }
                        }
                    }

                OnboardingTranslationDownloadSheet(
                    isOpen = showDownloadSheet,
                    onDismiss = {
                        showDownloadSheet = false
                        viewModel.onEvent(TranslationEvent.RefreshQuiet)
                    },
                )
            }
        }
    }
}

@Composable
private fun OnboardingTranslationDownloadSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
) {
    BottomSheetBare(
        isOpen = isOpen,
        onDismiss = onDismiss,
        header = null,
    ) {
        val downloadVm = appViewModel<TranslationDownloadViewModel>()
        val downloadUi by downloadVm.uiState.collectAsStateWithLifecycle()
        var message by remember { mutableStateOf<TranslationDownloadUiEvent.ShowMessage?>(null) }

        LaunchedEffect(Unit) {
            downloadVm.events.collect { event ->
                when (event) {
                    is TranslationDownloadUiEvent.ShowMessage -> message = event
                }
            }
        }

        val pending = message
        if (pending != null) {
            MessageDialog(
                title = pending.title,
                message = pending.message,
                confirmText = stringResource(Res.string.strLabelClose),
                onClose = { message = null },
            )
        }

        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.strTitleDownloadTranslations),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    painterResource(Res.drawable.dr_icon_refresh),
                ) {
                    downloadVm.onEvent(TranslationDownloadEvent.Refresh)
                }
            }

            SearchTextField(
                value = downloadUi.searchQuery,
                onValueChange = { downloadVm.onEvent(TranslationDownloadEvent.Search(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = stringResource(Res.string.strHintSearch),
                singleLine = true,
            )

            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
            ) {
                when {
                    downloadUi.isLoading -> Loader(true)
                    downloadUi.error != null -> ErrorMessageCard(
                        error = downloadUi.error!!,
                        onRetry = { downloadVm.onEvent(TranslationDownloadEvent.Refresh) },
                    )

                    else -> TranslationDownloadList(
                        groups = downloadUi.groups,
                        searchQuery = downloadUi.searchQuery,
                        downloadStates = downloadUi.downloadStates,
                        onEvent = downloadVm::onEvent,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 32.dp
                        ),
                    )
                }
            }
        }
    }
}
