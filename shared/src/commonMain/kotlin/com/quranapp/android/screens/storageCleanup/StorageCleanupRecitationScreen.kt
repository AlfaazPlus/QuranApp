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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.ErrorMessageCard
import com.quranapp.android.components.common.dialogs.AlertDialog
import com.quranapp.android.components.common.dialogs.AlertDialogAction
import com.quranapp.android.components.common.dialogs.AlertDialogActionStyle
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_delete
import com.quranapp.android.generated.resources.item_count
import com.quranapp.android.generated.resources.msgStorageCleanup
import com.quranapp.android.generated.resources.nothingToCleanup
import com.quranapp.android.generated.resources.strLabelCancel
import com.quranapp.android.generated.resources.strLabelDelete
import com.quranapp.android.generated.resources.titleRecitationCleanup
import com.quranapp.android.utils.mediaplayer.DownloadedAudioStats
import com.quranapp.android.utils.mediaplayer.RecitationAudioKind
import com.quranapp.android.utils.mediaplayer.RecitationModelManager
import com.quranapp.android.utils.miscellenous.formatFileSize
import com.quranapp.android.viewmodel.RecitationDownloadEvent
import com.quranapp.android.viewmodel.RecitationDownloadViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private data class ReciterCleanupRow(
    val kind: RecitationAudioKind,
    val id: String,
    val name: String,
    val downloadedCount: Int,
)

@Composable
fun StorageCleanupRecitationScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    initialFileCount: Int,
    initialReciterCount: Int,
    initialBytes: Long,
    refreshTick: Int,
    onStorageChanged: (fileCount: Int, reciterCount: Int, bytes: Long) -> Unit,
) {
    val viewModel = appViewModel<RecitationDownloadViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    var recitationStats by remember {
        mutableStateOf(
            DownloadedAudioStats(
                fileCount = initialFileCount,
                reciterCount = initialReciterCount,
                totalBytes = initialBytes,
            ),
        )
    }

    val openedAtTick = remember { refreshTick }

    LaunchedEffect(refreshTick) {
        if (refreshTick == openedAtTick) return@LaunchedEffect

        val stats = withContext(Dispatchers.IO) {
            RecitationModelManager.getDownloadedAudioStats()
        }

        recitationStats = stats
        onStorageChanged(stats.fileCount, stats.reciterCount, stats.totalBytes)
        viewModel.onEvent(RecitationDownloadEvent.Refresh)
    }

    val rows =
        remember(uiState.quranReciters, uiState.translationReciters, uiState.downloadStates) {
            buildList {
                uiState.quranReciters.forEach { m ->
                    val st = uiState.downloadStates[RecitationDownloadViewModel.stateKey(
                        RecitationAudioKind.QURAN,
                        m.id
                    )]
                    if ((st?.downloadedCount ?: 0) > 0) {
                        add(
                            ReciterCleanupRow(
                                kind = RecitationAudioKind.QURAN,
                                id = m.id,
                                name = m.getReciterName(),
                                downloadedCount = st!!.downloadedCount,
                            ),
                        )
                    }
                }
                uiState.translationReciters.forEach { m ->
                    val st = uiState.downloadStates[RecitationDownloadViewModel.stateKey(
                        RecitationAudioKind.TRANSLATION,
                        m.id
                    )]
                    if ((st?.downloadedCount ?: 0) > 0) {
                        add(
                            ReciterCleanupRow(
                                kind = RecitationAudioKind.TRANSLATION,
                                id = m.id,
                                name = m.getReciterName(),
                                downloadedCount = st!!.downloadedCount,
                            ),
                        )
                    }
                }
            }
        }

    var pendingDelete by remember { mutableStateOf<ReciterCleanupRow?>(null) }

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
                onRetry = { viewModel.onEvent(RecitationDownloadEvent.Refresh) },
                modifier = innerModifier
                    .fillMaxSize(),
            )
        }

        rows.isEmpty() -> {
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
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                item(key = "recitation_cleanup_summary") {
                    Text(
                        text = pluralStringResource(
                            Res.plurals.item_count,
                            recitationStats.fileCount,
                            recitationStats.fileCount,
                        ) + " · " + formatFileSize(recitationStats.totalBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                items(
                    items = rows,
                    key = { "${it.kind.name}:${it.id}" },
                    contentType = { "recitation_cleanup_row" },
                ) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.name,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = pluralStringResource(
                                    Res.plurals.item_count,
                                    row.downloadedCount,
                                    row.downloadedCount,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            )
                        }
                        IconButton(onClick = { pendingDelete = row }) {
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
        title = stringResource(Res.string.titleRecitationCleanup),
        actions = listOf(
            AlertDialogAction(text = stringResource(Res.string.strLabelCancel)),
            AlertDialogAction(
                text = stringResource(Res.string.strLabelDelete),
                style = AlertDialogActionStyle.Danger,
                onClick = {
                    toDelete?.let { row ->
                        scope.launch {
                            val stats = withContext(Dispatchers.IO) {
                                RecitationModelManager.deleteReciterAudioDirectory(row.id)
                                RecitationModelManager.getDownloadedAudioStats()
                            }
                            recitationStats = stats
                            onStorageChanged(stats.fileCount, stats.reciterCount, stats.totalBytes)
                            viewModel.onEvent(RecitationDownloadEvent.Refresh)
                        }
                    }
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
