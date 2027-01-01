package com.quranapp.android.screens.storageCleanup

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.alfaazplus.peacedesign.ui.components.AppBar
import com.quranapp.android.components.common.IconButton
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_refresh
import com.quranapp.android.generated.resources.strTitleRecitations
import com.quranapp.android.generated.resources.strTitleScripts
import com.quranapp.android.generated.resources.strTitleTafsir
import com.quranapp.android.generated.resources.strTitleTranslations
import com.quranapp.android.generated.resources.titleStorageCleanup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

enum class StorageCleanupPane(val titleRes: StringResource) {
    Hub(Res.string.titleStorageCleanup),
    Translations(Res.string.strTitleTranslations),
    Recitations(Res.string.strTitleRecitations),
    Scripts(Res.string.strTitleScripts),
    Tafsir(Res.string.strTitleTafsir),
}

@Composable
fun StorageCleanupScreen() {
    var pane by remember { mutableStateOf(StorageCleanupPane.Hub) }
    var metrics by remember { mutableStateOf(HubMetrics()) }
    var loading by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshTick) {
        if (pane != StorageCleanupPane.Hub && refreshTick > 0) return@LaunchedEffect

        loading = true
        metrics = withContext(Dispatchers.IO) {
            loadStorageCleanupMetrics()
        }

        loading = false
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = pane != StorageCleanupPane.Hub,
    ) {
        pane = StorageCleanupPane.Hub
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppBar(
                title = stringResource(pane.titleRes),
                actions = {
                    IconButton(
                        painter = painterResource(Res.drawable.dr_icon_refresh),
                        enabled = !loading,
                    ) {
                        refreshTick++
                    }
                },
            )
        },
    ) { padding ->
        AnimatedContent(
            targetState = pane,
            label = "storageCleanupPane",
        ) { target ->
            when (target) {
                StorageCleanupPane.Hub -> {
                    StorageCleanupMainScreen(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = padding,
                        metrics = metrics,
                        loading = loading,
                        onOpenSection = { pane = it },
                    )
                }

                StorageCleanupPane.Translations -> {
                    StorageCleanupTranslationScreen(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = padding,
                        initialBytes = metrics.translationBytes,
                        refreshTick = refreshTick,
                        onStorageChanged = { count, bytes ->
                            metrics = metrics.copy(
                                translationCount = count,
                                translationBytes = bytes,
                            )
                        },
                    )
                }

                StorageCleanupPane.Recitations -> {
                    StorageCleanupRecitationScreen(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = padding,
                        initialFileCount = metrics.recitationFileCount,
                        initialReciterCount = metrics.recitationReciterCount,
                        initialBytes = metrics.recitationBytes,
                        refreshTick = refreshTick,
                        onStorageChanged = { fileCount, reciterCount, bytes ->
                            metrics = metrics.copy(
                                recitationFileCount = fileCount,
                                recitationReciterCount = reciterCount,
                                recitationBytes = bytes,
                            )
                        },
                    )
                }

                StorageCleanupPane.Scripts -> {
                    StorageCleanupScriptsScreen(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = padding,
                        initialBytes = metrics.scriptBytes,
                        refreshTick = refreshTick,
                        onStorageChanged = { count, bytes ->
                            metrics = metrics.copy(
                                scriptDirCount = count,
                                scriptBytes = bytes,
                            )
                        },
                    )
                }

                StorageCleanupPane.Tafsir -> {
                    StorageCleanupTafsirScreen(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = padding,
                        initialBytes = metrics.tafsirBytes,
                        refreshTick = refreshTick,
                        onStorageChanged = { count, bytes ->
                            metrics = metrics.copy(
                                tafsirDownloadedCount = count,
                                tafsirBytes = bytes,
                            )
                        },
                    )
                }
            }
        }
    }
}
