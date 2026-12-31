package com.quranapp.android.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alfaazplus.peacedesign.ui.components.GroupedCard
import com.alfaazplus.peacedesign.ui.components.GroupedCardCategoryLabel
import com.alfaazplus.peacedesign.ui.components.GroupedCardDivider
import com.alfaazplus.peacedesign.ui.components.GroupedCardRow
import com.alfaazplus.peacedesign.ui.components.GroupedRadioButton
import com.alfaazplus.peacedesign.ui.components.PeaceCircularLoader
import com.alfaazplus.peacedesign.ui.components.groupedCardItems
import com.quranapp.android.components.common.AlertCard
import com.quranapp.android.components.common.AppBar
import com.quranapp.android.components.common.ErrorMessageCard
import com.quranapp.android.components.common.Loader
import com.quranapp.android.components.common.SwitchItem
import com.quranapp.android.components.common.dialogs.AlertDialog
import com.quranapp.android.components.common.dialogs.AlertDialogAction
import com.quranapp.android.components.common.dialogs.AlertDialogActionStyle
import com.quranapp.android.components.settings.WbwAudioDownloadSheet
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.belowWord
import com.quranapp.android.generated.resources.deleteData
import com.quranapp.android.generated.resources.dr_icon_close
import com.quranapp.android.generated.resources.dr_icon_delete
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.dr_icon_refresh
import com.quranapp.android.generated.resources.inTooltip
import com.quranapp.android.generated.resources.labelDownload
import com.quranapp.android.generated.resources.noWbwAvailable
import com.quranapp.android.generated.resources.selectWbwLanguage
import com.quranapp.android.generated.resources.strLabelCancel
import com.quranapp.android.generated.resources.strLabelDelete
import com.quranapp.android.generated.resources.strLabelDownloaded
import com.quranapp.android.generated.resources.textDownloading
import com.quranapp.android.generated.resources.updateAvailable
import com.quranapp.android.generated.resources.wbwRecitation
import com.quranapp.android.generated.resources.wbwRecitationMsg
import com.quranapp.android.generated.resources.wbwShowTranslation
import com.quranapp.android.generated.resources.wbwShowTransliteration
import com.quranapp.android.generated.resources.wbwShowTransliterationMgs
import com.quranapp.android.generated.resources.wbwTextSize
import com.quranapp.android.generated.resources.wordByWord
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.DataStoreManager
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.task.TaskState
import com.quranapp.android.utils.reader.ReaderTextSizeUtils
import com.quranapp.android.viewmodel.WbwAudioDownloadUiEvent
import com.quranapp.android.viewmodel.WbwAudioDownloadViewModel
import com.quranapp.android.viewmodel.WbwSettingsUiState
import com.quranapp.android.viewmodel.WbwSettingsViewModel
import com.quranapp.android.viewmodel.WbwUiModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.quranapp.android.components.common.IconButton as AppIconButton

private const val WbwTextSizeMin = 100
private const val WbwTextSizeMax = 160
private const val WbwTextSizeSteps = WbwTextSizeMax - WbwTextSizeMin

@Composable
fun SettingsWbwScreen() {
    val viewModel = appViewModel<WbwSettingsViewModel>()
    val wbwAudioDownloadViewModel = appViewModel<WbwAudioDownloadViewModel>()
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value
    var wbwAudioSheetOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        wbwAudioDownloadViewModel.events.collect { event ->
            when (event) {
                is WbwAudioDownloadUiEvent.ShowMessage -> {
                    Platform.messages.show(event.message, long = true)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(Res.string.wordByWord),
                actions = {
                    AppIconButton(
                        painterResource(Res.drawable.dr_icon_refresh),
                    ) {
                        viewModel.load(true)
                    }
                },
            )
        },
    ) { padding ->
        WbwRows(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            viewModel = viewModel,
            uiState = uiState,
            onOpenWbwAudioDownloadSheet = remember { { wbwAudioSheetOpen = true } },
        )
    }

    WbwAudioDownloadSheet(
        isOpen = wbwAudioSheetOpen,
        onDismiss = remember { { wbwAudioSheetOpen = false } },
        viewModel = wbwAudioDownloadViewModel,
    )
}

@Composable
private fun WbwRows(
    modifier: Modifier,
    viewModel: WbwSettingsViewModel,
    uiState: WbwSettingsUiState,
    onOpenWbwAudioDownloadSheet: () -> Unit,
) {
    var deleteDialogData by remember { mutableStateOf<WbwUiModel?>(null) }

    val onSelect = remember(viewModel) { viewModel::selectLanguage }
    val onDownload = remember(viewModel) { viewModel::startDownload }
    val onCancel = remember(viewModel) { viewModel::cancelDownload }
    val onDeleteRequest = remember { { row: WbwUiModel -> deleteDialogData = row } }
    val onRetry = remember(viewModel) { { viewModel.load(true) } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = 64.dp,
        ),
    ) {
        item(key = "recitation", contentType = "recitation") {
            WbwRecitationCard(onOpenWbwAudioDownloadSheet = onOpenWbwAudioDownloadSheet)
        }

        item(key = "tooltip_label", contentType = "label") {
            GroupedCardCategoryLabel(title = stringResource(Res.string.inTooltip))
        }

        item(key = "tooltip_card", contentType = "toggle_card") {
            WbwTooltipCard()
        }

        item(key = "below_word_label", contentType = "label") {
            GroupedCardCategoryLabel(title = stringResource(Res.string.belowWord))
        }

        item(key = "below_word_card", contentType = "toggle_card") {
            WbwBelowWordCard()
        }

        item(key = "text_size_label", contentType = "label") {
            GroupedCardCategoryLabel(title = stringResource(Res.string.wbwTextSize))
        }

        item(key = "text_size_card", contentType = "slider_card") {
            WbwTextSizeCard()
        }

        item(key = "language_label", contentType = "label") {
            GroupedCardCategoryLabel(title = stringResource(Res.string.selectWbwLanguage))
        }

        item(key = "wbw_notice", contentType = "notice") {
            AlertCard(modifier = Modifier.padding(bottom = 12.dp)) {
                Text(
                    stringResource(Res.string.noWbwAvailable),
                    style = typography.bodyMedium,
                )
            }
        }

        when {
            uiState.isLoading -> {
                item(key = "loading", contentType = "loading") {
                    Loader(fill = true)
                }
            }

            uiState.error != null -> {
                val error = uiState.error
                item(key = "error", contentType = "error") {
                    ErrorMessageCard(
                        error = error,
                        onRetry = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                    )
                }
            }

            else -> {
                val selectedWbwId = uiState.selectedWbwId
                val downloadStates = uiState.downloadStates
                val isAnyDownloading = uiState.isAnyDownloading

                groupedCardItems(
                    items = uiState.rows,
                    key = { _, row -> row.info.id },
                    contentType = { _, _ -> "wbw_item" },
                ) { _, row ->
                    WbwRow(
                        row = row,
                        isSelected = row.info.id == selectedWbwId,
                        downloadStatus = downloadStates[row.info.id],
                        isAnyDownloading = isAnyDownloading,
                        onSelect = onSelect,
                        onDownload = onDownload,
                        onCancel = onCancel,
                        onDeleteRequest = onDeleteRequest,
                    )
                }
            }
        }
    }

    DeleteWbwDialog(
        row = deleteDialogData,
        onClose = remember { { deleteDialogData = null } },
        onConfirmDelete = remember(viewModel) {
            { id ->
                viewModel.deleteWbwData(id)
                deleteDialogData = null
            }
        },
    )
}

@Composable
private fun DeleteWbwDialog(
    row: WbwUiModel?,
    onClose: () -> Unit,
    onConfirmDelete: (String) -> Unit,
) {
    val cancelLabel = stringResource(Res.string.strLabelCancel)
    val deleteLabel = stringResource(Res.string.strLabelDelete)

    AlertDialog(
        isOpen = row != null,
        onClose = onClose,
        title = stringResource(Res.string.deleteData),
        actions = listOf(
            AlertDialogAction(text = cancelLabel),
            AlertDialogAction(
                text = deleteLabel,
                style = AlertDialogActionStyle.Danger,
                dismissOnClick = false,
                onClick = {
                    if (row != null) {
                        onConfirmDelete(row.info.id)
                    } else {
                        onClose()
                    }
                },
            ),
        ),
    ) {
        Text(row?.info?.langName ?: "")
    }
}

@Composable
private fun WbwRow(
    row: WbwUiModel,
    isSelected: Boolean,
    downloadStatus: TaskState?,
    isAnyDownloading: Boolean,
    onSelect: (String) -> Unit,
    onDownload: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDeleteRequest: (WbwUiModel) -> Unit,
) {
    val id = row.info.id
    val isDownloaded = row.isDownloaded
    val isUpdateAvailable = row.isUpdateAvailable
    val isDownloading = downloadStatus?.isEnqueued == true || downloadStatus?.isRunning == true

    val onRowClick = remember(id, isDownloaded, onSelect) {
        { if (isDownloaded) onSelect(id) }
    }
    val onDownloadClick = remember(id, onDownload) {
        { onDownload(id) }
    }
    val onCancelClick = remember(id, onCancel) {
        { onCancel(id) }
    }
    val onDeleteClick = remember(row, onDeleteRequest) {
        { onDeleteRequest(row) }
    }

    val subtitle = when (downloadStatus) {
        is TaskState.Running -> {
            val appLocale = LocalAppLocale.current
            val downloadingText = stringResource(Res.string.textDownloading)
            val percentage = downloadStatus.progress?.percentage ?: 0

            remember(appLocale, downloadingText, percentage) {
                appLocale.format($$"%1$s %2$d%%", downloadingText, percentage)
            }
        }

        TaskState.Enqueued -> stringResource(Res.string.textDownloading)
        else -> when {
            isUpdateAvailable -> stringResource(Res.string.updateAvailable)
            isDownloaded -> stringResource(Res.string.strLabelDownloaded)
            else -> null
        }
    }

    GroupedCardRow(
        title = row.info.langName,
        subtitle = subtitle,
        selected = isSelected,
        enabled = isDownloaded || isDownloading || !isDownloaded || isUpdateAvailable,
        role = Role.RadioButton,
        titleColor = if (isSelected) colorScheme.primary else colorScheme.onSurface,
        onClick = onRowClick,
        leading = {
            GroupedRadioButton(
                selected = isSelected,
                onClick = null,
                enabled = isDownloaded,
            )
        },
        trailing = {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (downloadStatus) {
                    is TaskState.Running -> {
                        PeaceCircularLoader(
                            progress = { (downloadStatus.progress?.percentage ?: 0) / 100f },
                        )

                        IconButton(
                            onClick = onCancelClick,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.dr_icon_close),
                                contentDescription = stringResource(Res.string.strLabelCancel),
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }

                    TaskState.Enqueued -> {
                        PeaceCircularLoader()
                    }

                    is TaskState.Failed -> {
                        AppIconButton(
                            painterResource(Res.drawable.dr_icon_refresh),
                            onClick = onDownloadClick,
                        )
                    }

                    else -> {
                        if (isUpdateAvailable || !isDownloaded) {
                            val icon = if (isUpdateAvailable) {
                                Res.drawable.dr_icon_refresh
                            } else {
                                Res.drawable.dr_icon_download
                            }

                            AppIconButton(
                                painter = painterResource(icon),
                                enabled = !isAnyDownloading || isDownloading,
                                onClick = onDownloadClick,
                                tint = if (isUpdateAvailable) colorScheme.tertiary else colorScheme.onBackground,
                            )
                        } else {
                            AppIconButton(
                                painter = painterResource(Res.drawable.dr_icon_delete),
                                enabled = !isAnyDownloading,
                                tint = colorScheme.error,
                                onClick = onDeleteClick,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun WbwRecitationCard(onOpenWbwAudioDownloadSheet: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    val recitation = DataStoreManager.observe(ReaderPreferences.KEY_WBW_RECITATION)

    GroupedCard {
        SwitchItem(
            title = Res.string.wbwRecitation,
            subtitle = Res.string.wbwRecitationMsg,
            checked = recitation,
            onCheckedChange = { checked ->
                coroutineScope.launch {
                    ReaderPreferences.setWbwRecitationEnabled(checked)
                }
            },
        )

        TextButton(
            onClick = onOpenWbwAudioDownloadSheet,
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                .height(36.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = colorScheme.surfaceContainer,
                contentColor = colorScheme.onSurfaceVariant,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        ) {
            Text(stringResource(Res.string.labelDownload))
            Icon(
                painterResource(Res.drawable.dr_icon_download),
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(18.dp),
            )
        }
    }
}

@Composable
private fun WbwTooltipCard() {
    val coroutineScope = rememberCoroutineScope()
    val showTooltipTr = DataStoreManager.observe(ReaderPreferences.KEY_WBW_TOOLTIP_SHOW_TRANSLATION)
    val showTooltipTrlt = DataStoreManager.observe(ReaderPreferences.KEY_WBW_TOOLTIP_SHOW_TRANSLITERATION)

    GroupedCard {
        SwitchItem(
            title = Res.string.wbwShowTranslation,
            checked = showTooltipTr,
            onCheckedChange = { checked ->
                coroutineScope.launch {
                    ReaderPreferences.setWbwTooltipShowTranslation(checked)
                }
            },
        )

        GroupedCardDivider()

        SwitchItem(
            title = Res.string.wbwShowTransliteration,
            subtitle = Res.string.wbwShowTransliterationMgs,
            checked = showTooltipTrlt,
            onCheckedChange = { checked ->
                coroutineScope.launch {
                    ReaderPreferences.setWbwTooltipShowTransliteration(checked)
                }
            },
        )
    }
}

@Composable
private fun WbwBelowWordCard() {
    val coroutineScope = rememberCoroutineScope()
    val showTranslation = DataStoreManager.observe(ReaderPreferences.KEY_WBW_SHOW_TRANSLATION)
    val showTransliteration = DataStoreManager.observe(ReaderPreferences.KEY_WBW_SHOW_TRANSLITERATION)

    GroupedCard {
        SwitchItem(
            title = Res.string.wbwShowTranslation,
            checked = showTranslation,
            onCheckedChange = { checked ->
                coroutineScope.launch {
                    ReaderPreferences.setWbwShowTranslation(checked)
                }
            },
        )

        GroupedCardDivider()

        SwitchItem(
            title = Res.string.wbwShowTransliteration,
            subtitle = Res.string.wbwShowTransliterationMgs,
            checked = showTransliteration,
            onCheckedChange = { checked ->
                coroutineScope.launch {
                    ReaderPreferences.setWbwShowTransliteration(checked)
                }
            },
        )
    }
}

@Composable
private fun WbwTextSizeCard() {
    val coroutineScope = rememberCoroutineScope()
    val appLocale = LocalAppLocale.current
    val wbwTextMult = DataStoreManager.observe(ReaderPreferences.KEY_TEXT_SIZE_MULT_WBW)

    val savedProgress = wbwTextMult * 100f
    val sliderState = rememberSliderState(
        value = savedProgress,
        steps = WbwTextSizeSteps,
        trackRange = WbwTextSizeMin.toFloat()..WbwTextSizeMax.toFloat(),
    )

    LaunchedEffect(savedProgress) {
        sliderState.value = savedProgress
    }

    val percentage by remember {
        derivedStateOf { sliderState.value.toInt() }
    }
    val percentageLabel = remember(appLocale, percentage) {
        appLocale.format("%d%%", percentage)
    }

    GroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                state = sliderState,
                modifier = Modifier.weight(1f),
                onValueChange = { value ->
                    sliderState.value = value
                },
                onValueChangeFinished = {
                    coroutineScope.launch {
                        ReaderPreferences.setWbwTextSizeMultiplier(
                            ReaderTextSizeUtils.calculateMultiplier(
                                sliderState.value.toInt(),
                                WbwTextSizeMin,
                                WbwTextSizeMax,
                            ),
                        )
                    }
                },
            )

            Text(
                text = percentageLabel,
                modifier = Modifier.padding(start = 10.dp),
                style = typography.labelSmall,
            )
        }
    }
}
