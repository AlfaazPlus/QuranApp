package com.quranapp.android.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter
import com.quranapp.android.api.resolveInventoryUrl
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quranapp.android.components.common.AppBar
import com.quranapp.android.components.common.Chip
import com.quranapp.android.components.common.IconButton
import com.quranapp.android.components.common.Loader
import com.quranapp.android.components.common.dialogs.AlertDialog
import com.quranapp.android.components.common.dialogs.AlertDialogAction
import com.quranapp.android.components.common.dialogs.AlertDialogActionStyle
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.dr_icon_refresh
import com.quranapp.android.generated.resources.estimatedSize
import com.quranapp.android.generated.resources.labelDownload
import com.quranapp.android.generated.resources.msgDownloadFontsSize
import com.quranapp.android.generated.resources.msgDownloadKFQPCResources
import com.quranapp.android.generated.resources.msgDownloadingFonts
import com.quranapp.android.generated.resources.msgExtractingFonts
import com.quranapp.android.generated.resources.strLabelCancel
import com.quranapp.android.generated.resources.strLabelUpdate
import com.quranapp.android.generated.resources.strTitleScripts
import com.quranapp.android.generated.resources.textDownloading
import com.quranapp.android.generated.resources.titleDownloadScriptResources
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.task.TaskState
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.theme.alpha
import com.quranapp.android.theme.observeDarkTheme
import com.quranapp.android.utils.miscellenous.formatFileSize
import com.quranapp.android.utils.reader.FontsManifestManager
import com.quranapp.android.utils.reader.QuranScriptUtils
import com.quranapp.android.utils.reader.getQuranScriptFontPackSizeMb
import com.quranapp.android.utils.reader.getQuranScriptName
import com.quranapp.android.utils.reader.getQuranScriptVariantName
import com.quranapp.android.utils.reader.isQuranAtlasScript
import com.quranapp.android.utils.reader.isScriptReady
import com.quranapp.android.viewmodel.ScriptEvent
import com.quranapp.android.viewmodel.ScriptsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ScriptsScreen() {
    val scope = rememberCoroutineScope()
    val viewModel = appViewModel<ScriptsViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showDownloadAlert by remember {
        mutableStateOf<Pair<String, QuranScriptUtils.DownloadedFontsInfo>?>(
            null
        )
    }

    var showAtlasDownloadAlert by remember { mutableStateOf<String?>(null) }

    val selectedScript = ReaderPreferences.observeQuranScript()
    val selectedVariant = ReaderPreferences.observeQuranScriptVariant()
    val scriptKeys = remember(uiState.scripts) { uiState.scripts.keys.toList() }

    LaunchedEffect(Unit) {
        viewModel.initialize()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        topBar = {
            AppBar(
                title = stringResource(Res.string.strTitleScripts),
                actions = {
                    if (uiState.isRefreshing) {
                        Loader(size = 20.dp)
                    } else {
                        IconButton(
                            painterResource(Res.drawable.dr_icon_refresh),
                        ) {
                            viewModel.onEvent(ScriptEvent.Refresh)
                        }
                    }
                },
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(scriptKeys, key = { it }) { script ->
                ScriptItem(
                    script = script,
                    variants = uiState.scripts.getOrDefault(script, emptyList()),
                    selectedScript = selectedScript,
                    selectedVariant = selectedVariant,
                    downloadStates = uiState.downloadStates,
                    downloadedScripts = uiState.downloadedScripts,
                    hasUpdate = script in uiState.availableUpdates,
                    onCancelDownload = { key ->
                        viewModel.onEvent(ScriptEvent.CancelDownload(key))
                    },
                    onUpdate = { key ->
                        if (key.isQuranAtlasScript()) {
                            FontsManifestManager.preferredScale(key)?.let { scale ->
                                viewModel.onEvent(ScriptEvent.DownloadAtlas(key, scale))
                            }
                        } else {
                            viewModel.onEvent(ScriptEvent.DownloadScript(key))
                        }
                    },
                ) { newScript, newVariant ->
                    scope.launch {
                        val ready = withContext(Dispatchers.IO) { script.isScriptReady() }
                        if (!ready) {
                            if (script.isQuranAtlasScript()) {
                                showAtlasDownloadAlert = script
                            } else {
                                val downloaded = withContext(Dispatchers.IO) {
                                    QuranScriptUtils.getKFQPCFontDownloadedCount(script)
                                }
                                showDownloadAlert = script to downloaded
                            }
                            
                            return@launch
                        }

                        ReaderPreferences.setQuranScriptWithVariant(newScript, newVariant)
                    }
                }
            }
        }
    }

    ScriptDownloadRequestAlert(
        viewModel,
        info = showDownloadAlert
    ) {
        showDownloadAlert = null
    }

    ScriptAtlasDownloadRequestAlert(
        viewModel = viewModel,
        scriptKey = showAtlasDownloadAlert,
        onDismiss = { showAtlasDownloadAlert = null },
    )
}

@Composable
private fun ScriptItem(
    script: String,
    variants: List<String>,
    selectedScript: String,
    selectedVariant: String?,
    downloadStates: Map<String, TaskState>,
    downloadedScripts: Set<String>?,
    hasUpdate: Boolean,
    onCancelDownload: (String) -> Unit,
    onUpdate: (String) -> Unit,
    onSelect: (String, String?) -> Unit,
) {
    val appLocale = LocalAppLocale.current
    val isDark = ThemeUtils.observeDarkTheme()

    val isSelected = script == selectedScript
    val downloadState = downloadStates[script]
    val isDownloading = downloadState?.isEnqueued == true || downloadState?.isRunning == true
    val showDownloadIcon = downloadedScripts != null && script !in downloadedScripts && !isDownloading
    val applyTint = !FontsManifestManager.hasDarkPreview(script)
    val downloadSizeKb = remember(script) { script.getQuranScriptFontPackSizeMb().first }

    Surface(
        Modifier
            .fillMaxWidth()
            .clip(shape = MaterialTheme.shapes.medium)
            .border(1.dp, colorScheme.outline.alpha(0.2f), MaterialTheme.shapes.medium)
            .clickable {
                if (!isDownloading && script != selectedScript) {
                    onSelect(script, variants.firstOrNull())
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(),
        ) {
            val previewUrl = remember(script, isDark) {
                FontsManifestManager.previewUrl(script, isDark)?.let(::resolveInventoryUrl)
            }
            val localPreviewUri = remember(script, isDark) {
                Res.getUri(FontsManifestManager.localPreviewPath(script, isDark))
            }
            val fallbackPainter = rememberAsyncImagePainter(localPreviewUri)
            val previewModifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(12.dp)
            val previewTint = if (applyTint) ColorFilter.tint(colorScheme.onSurface) else null

            if (previewUrl != null) {
                AsyncImage(
                    model = previewUrl,
                    contentDescription = script.getQuranScriptName(),
                    modifier = previewModifier,
                    placeholder = fallbackPainter,
                    error = fallbackPainter,
                    contentScale = ContentScale.Fit,
                    colorFilter = previewTint,
                )
            } else {
                Image(
                    painter = fallbackPainter,
                    contentDescription = script.getQuranScriptName(),
                    modifier = previewModifier,
                    contentScale = ContentScale.Fit,
                    colorFilter = previewTint,
                )
            }

            HorizontalDivider(
                color = colorScheme.outline.alpha(0.2f),
            )

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isDownloading) {
                        Loader(
                            size = 20.dp
                        )
                    } else {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                if (!isDownloading) {
                                    val variant = if (isSelected) {
                                        selectedVariant
                                    } else {
                                        null
                                    }
                                    onSelect(script, variant)
                                }
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Text(
                        script.getQuranScriptName(),
                        modifier = Modifier.weight(1f),
                        style = typography.labelLarge,
                        color = if (isSelected) colorScheme.primary else colorScheme.onSurface
                    )

                    if (showDownloadIcon) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (downloadSizeKb > 0) {
                                Text(
                                    text = formatFileSize(downloadSizeKb * 1024L),
                                    style = typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }

                            Icon(
                                painter = painterResource(Res.drawable.dr_icon_download),
                                contentDescription = stringResource(Res.string.labelDownload),
                                modifier = Modifier.size(20.dp),
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }
                    } else if (hasUpdate && !isDownloading) {
                        TextButton(onClick = { onUpdate(script) }) {
                            Text(stringResource(Res.string.strLabelUpdate))
                        }
                    }
                }

                if (isDownloading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (downloadState) {
                                is TaskState.Running -> {
                                    val pct = downloadState.progress?.percentage
                                    if (pct != null) {
                                        appLocale.format(
                                            $$"%1$s (%2$d%%)",
                                            stringResource(
                                                if (script.isQuranAtlasScript()) {
                                                    Res.string.textDownloading
                                                } else {
                                                    Res.string.msgDownloadingFonts
                                                },
                                            ),
                                            pct
                                        )
                                    } else if (script.isQuranAtlasScript()) {
                                        stringResource(Res.string.textDownloading)
                                    } else {
                                        stringResource(Res.string.msgExtractingFonts)
                                    }
                                }

                                else -> stringResource(Res.string.textDownloading)
                            },
                            modifier = Modifier.weight(1f),
                            style = typography.bodyMedium.copy(
                                color = colorScheme.onSurface.alpha(0.75f),
                                fontStyle = FontStyle.Italic
                            ),
                        )
                        TextButton(onClick = { onCancelDownload(script) }) {
                            Text(stringResource(Res.string.strLabelCancel))
                        }
                    }
                }

                if (isSelected && variants.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        variants.forEach { variant ->
                            Chip(
                                label = {
                                    Text(variant.getQuranScriptVariantName())
                                },
                                selected = selectedVariant == variant
                            ) {
                                onSelect(script, variant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScriptDownloadRequestAlert(
    viewModel: ScriptsViewModel,
    info: Pair<String, QuranScriptUtils.DownloadedFontsInfo>?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        isOpen = info != null,
        onClose = onDismiss,
        title = stringResource(Res.string.titleDownloadScriptResources),
        actions = listOf(
            AlertDialogAction(
                text = stringResource(Res.string.strLabelCancel)
            ),
            AlertDialogAction(
                text = stringResource(Res.string.labelDownload),
                style = AlertDialogActionStyle.Primary,
                onClick = {
                    viewModel.onEvent(ScriptEvent.DownloadScript(info!!.first))
                }
            )
        )
    ) {
        if (info == null) return@AlertDialog

        val msg = StringBuilder(stringResource(Res.string.msgDownloadKFQPCResources)).append("\n")
        val downloadSize = info.first.getQuranScriptFontPackSizeMb()

        if (info.second.remaining > 0) {
            msg.append("\n").append(
                stringResource(
                    Res.string.msgDownloadFontsSize,
                    kotlin.math.round(downloadSize.first / 1024.0).toInt(),
                    kotlin.math.round(downloadSize.second / 1024.0).toInt(),
                )
            )
        }

        Text(msg.toString())
    }
}

@Composable
private fun ScriptAtlasDownloadRequestAlert(
    viewModel: ScriptsViewModel,
    scriptKey: String?,
    onDismiss: () -> Unit,
) {
    val estimatedSizeBytes = scriptKey?.getQuranScriptFontPackSizeMb()?.first ?: 0

    AlertDialog(
        isOpen = scriptKey != null,
        onClose = onDismiss,
        title = stringResource(Res.string.titleDownloadScriptResources),
        actions = listOf(
            AlertDialogAction(
                text = stringResource(Res.string.strLabelCancel)
            ),
            AlertDialogAction(
                text = stringResource(Res.string.labelDownload),
                style = AlertDialogActionStyle.Primary,
                onClick = {
                    val key = scriptKey ?: return@AlertDialogAction
                    val scale = FontsManifestManager.preferredScale(key) ?: return@AlertDialogAction
                    viewModel.onEvent(ScriptEvent.DownloadAtlas(key, scale))
                }
            )
        )
    ) {
        if (scriptKey == null) return@AlertDialog

        Text(
            scriptKey.getQuranScriptName() + "\n" +
                    stringResource(
                        Res.string.estimatedSize,
                        formatFileSize(estimatedSizeBytes * 1024L)
                    )
        )
    }
}
