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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.dialogs.AlertDialog
import com.quranapp.android.components.common.dialogs.AlertDialogAction
import com.quranapp.android.components.common.dialogs.AlertDialogActionStyle
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_delete
import com.quranapp.android.generated.resources.item_count
import com.quranapp.android.generated.resources.msgStorageCleanup
import com.quranapp.android.generated.resources.nothingToCleanup
import com.quranapp.android.generated.resources.strLabelCancel
import com.quranapp.android.generated.resources.strLabelDelete
import com.quranapp.android.generated.resources.titleScriptCleanup
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.utils.miscellenous.formatFileSize
import com.quranapp.android.utils.reader.QuranScriptUtils
import com.quranapp.android.utils.reader.ScriptCleanupItem
import com.quranapp.android.utils.reader.ScriptStorageCleanup
import com.quranapp.android.utils.reader.getQuranScriptName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun StorageCleanupScriptsScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    initialBytes: Long,
    refreshTick: Int,
    onStorageChanged: (count: Int, bytes: Long) -> Unit,
) {
    val scope = rememberCoroutineScope()

    var rows by remember { mutableStateOf<List<ScriptCleanupItem>>(emptyList()) }
    var totalBytes by remember { mutableStateOf(initialBytes) }
    var rowsLoaded by remember { mutableStateOf(false) }

    val openedAtTick = remember { refreshTick }

    LaunchedEffect(refreshTick) {
        withContext(Dispatchers.IO) {
            val list = ScriptStorageCleanup.listRemovable()
            val bytes = if (refreshTick == openedAtTick) {
                initialBytes
            } else {
                ScriptStorageCleanup.fileBytes(list.map { it.scriptKey })
            }

            withContext(Dispatchers.Main) {
                rows = list
                totalBytes = bytes
                rowsLoaded = true
                if (refreshTick != openedAtTick) {
                    onStorageChanged(list.size, bytes)
                }
            }
        }
    }

    var pendingDelete by remember { mutableStateOf<ScriptCleanupItem?>(null) }

    val innerModifier = modifier.padding(contentPadding)

    when {
        !rowsLoaded -> {
            Column(
                modifier = innerModifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PeaceCircularLoader()
            }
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
            ) {
                item(key = "script_cleanup_summary") {
                    Text(
                        text = pluralStringResource(
                            Res.plurals.item_count,
                            rows.size,
                            rows.size,
                        ) + " · " + formatFileSize(totalBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                items(
                    items = rows,
                    key = { it.scriptKey },
                    contentType = { "script_cleanup_row" },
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
                                text = row.scriptKey.getQuranScriptName(),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (row.fontCount > 0) {
                                Text(
                                    text = pluralStringResource(
                                        Res.plurals.item_count,
                                        row.fontCount,
                                        row.fontCount,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                )
                            }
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
        title = stringResource(Res.string.titleScriptCleanup),
        actions = listOf(
            AlertDialogAction(text = stringResource(Res.string.strLabelCancel)),
            AlertDialogAction(
                text = stringResource(Res.string.strLabelDelete),
                style = AlertDialogActionStyle.Danger,
                onClick = {
                    toDelete?.let { row ->
                        scope.launch(Dispatchers.IO) {
                            if (ReaderPreferences.getQuranScript() == row.scriptKey) {
                                ReaderPreferences.setQuranScriptWithVariant(
                                    QuranScriptUtils.SCRIPT_DEFAULT,
                                    null,
                                )
                            }

                            ScriptStorageCleanup.delete(row.scriptKey)

                            val list = ScriptStorageCleanup.listRemovable()
                            val bytes = ScriptStorageCleanup.fileBytes(list.map { it.scriptKey })
                            withContext(Dispatchers.Main) {
                                rows = list
                                totalBytes = bytes
                                onStorageChanged(list.size, bytes)
                            }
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
                    toDelete.scriptKey.getQuranScriptName(),
                ),
            )
        }
    }
}
