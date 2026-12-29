package com.quranapp.android.screens.storageCleanup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.alfaazplus.peacedesign.ui.components.PeaceCircularLoader
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quranapp.android.api.models.tafsir.TafsirInfoModel
import com.quranapp.android.components.common.ErrorMessageCard
import com.quranapp.android.components.common.dialogs.AlertDialog
import com.quranapp.android.components.common.dialogs.AlertDialogAction
import com.quranapp.android.components.common.dialogs.AlertDialogActionStyle
import com.quranapp.android.db.tafsir.QuranTafsirDBHelper
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_delete
import com.quranapp.android.generated.resources.item_count
import com.quranapp.android.generated.resources.msgStorageCleanup
import com.quranapp.android.generated.resources.nothingToCleanup
import com.quranapp.android.generated.resources.strLabelCancel
import com.quranapp.android.generated.resources.strLabelDelete
import com.quranapp.android.generated.resources.strTitleDeleteTafsir
import com.quranapp.android.utils.miscellenous.formatFileSize
import com.quranapp.android.viewmodel.TafsirEvent
import com.quranapp.android.viewmodel.TafsirViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun StorageCleanupTafsirScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    initialBytes: Long,
    refreshTick: Int,
    onStorageChanged: (count: Int, bytes: Long) -> Unit,
) {
    val viewModel = appViewModel<TafsirViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    var totalBytes by remember { mutableStateOf(initialBytes) }
    var observedKeys by remember { mutableStateOf<Set<String>?>(null) }
    var handledRefreshTick by remember { mutableStateOf(refreshTick) }

    LaunchedEffect(refreshTick) {
        if (refreshTick == handledRefreshTick) return@LaunchedEffect
        viewModel.onEvent(TafsirEvent.Refresh)
    }

    LaunchedEffect(uiState.downloadedTafsirKeys, uiState.isLoading, refreshTick) {
        if (uiState.isLoading) return@LaunchedEffect

        val keys = uiState.downloadedTafsirKeys
        val previous = observedKeys
        val forceRefresh = refreshTick > handledRefreshTick

        observedKeys = keys
        handledRefreshTick = refreshTick

        if (!forceRefresh && (previous == null || previous == keys)) return@LaunchedEffect

        val bytes = withContext(Dispatchers.IO) {
            val helper = QuranTafsirDBHelper()
            try {
                helper.getDownloadedTafsirBytes()
            } finally {
                helper.close()
            }
        }
        totalBytes = bytes
        onStorageChanged(keys.size, bytes)
    }

    val downloadedRows = remember(uiState.tafsirGroups, uiState.downloadedTafsirKeys) {
        buildList {
            uiState.tafsirGroups.forEach { group ->
                group.tafsirs.forEach { tafsir ->
                    if (uiState.downloadedTafsirKeys.contains(tafsir.key)) {
                        add(tafsir)
                    }
                }
            }
        }
    }

    var pendingDelete by remember { mutableStateOf<TafsirInfoModel?>(null) }

    val innerModifier = modifier.padding(contentPadding)

    when {
        uiState.isLoading -> {
            Column(
                modifier = innerModifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PeaceCircularLoader()
            }
        }

        uiState.error != null -> {
            ErrorMessageCard(
                error = uiState.error!!,
                onRetry = { viewModel.onEvent(TafsirEvent.Refresh) },
                modifier = innerModifier
                    .fillMaxSize(),
            )
        }

        downloadedRows.isEmpty() -> {
            Text(
                text = stringResource(Res.string.nothingToCleanup),
                style = MaterialTheme.typography.bodyLarge,
                modifier = innerModifier
                    .fillMaxSize()
                    .padding(24.dp),
            )
        }

        else -> {
            LazyColumn(
                modifier = innerModifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
            ) {
                item(key = "tafsir_cleanup_summary") {
                    Text(
                        text = pluralStringResource(
                            Res.plurals.item_count,
                            downloadedRows.size,
                            downloadedRows.size,
                        ) + " · " + formatFileSize(totalBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                items(
                    items = downloadedRows,
                    key = { it.key },
                    contentType = { "tafsir_cleanup_row" },
                ) { tafsir ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tafsir.name,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = tafsir.author,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            )
                        }
                        IconButton(onClick = { pendingDelete = tafsir }) {
                            Icon(
                                painter = painterResource(Res.drawable.dr_icon_delete),
                                contentDescription = stringResource(Res.string.strLabelDelete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    val toDelete = pendingDelete
    AlertDialog(
        isOpen = toDelete != null,
        onClose = { pendingDelete = null },
        title = stringResource(Res.string.strTitleDeleteTafsir),
        actions = listOf(
            AlertDialogAction(text = stringResource(Res.string.strLabelCancel)),
            AlertDialogAction(
                text = stringResource(Res.string.strLabelDelete),
                style = AlertDialogActionStyle.Danger,
                onClick = {
                    toDelete?.let { viewModel.onEvent(TafsirEvent.DeleteTafsir(it.key)) }
                    pendingDelete = null
                },
            ),
        ),
    ) {
        if (toDelete != null) {
            Text(
                text = stringResource(
                    Res.string.msgStorageCleanup,
                    toDelete.name,
                ),
            )
        }
    }
}
