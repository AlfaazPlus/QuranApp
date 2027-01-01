package com.quranapp.android.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.AppBar
import com.quranapp.android.components.common.SwitchItem
import com.quranapp.android.components.settings.ResourceDownloadSrcSheet
import com.quranapp.android.components.settings.SettingsItem
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.advanced_settings
import com.quranapp.android.generated.resources.appLogs
import com.quranapp.android.generated.resources.crashLogs
import com.quranapp.android.generated.resources.dr_icon_bug
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.titleResourceDownloadSource
import com.quranapp.android.navigation.SettingRoutes
import com.quranapp.android.preferences.AppPreferences
import com.quranapp.android.utils.app.DownloadSourceUtils
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun AdvancedSettingsScreen() {
    val navController = LocalSettingsNavController.current
    val coroutineScope = rememberCoroutineScope()

    var showResourceDownloadSrcSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { AppBar(title = stringResource(Res.string.advanced_settings)) }
    ) { paddingValues ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxHeight()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 150.dp),
        ) {
            val primaryProxy = AppPreferences.observeResourceDownloadProxy()
            val activeProxy = AppPreferences.observeActiveResourceDownloadProxy()

            SettingsItem(
                title = Res.string.titleResourceDownloadSource,
                icon = Res.drawable.dr_icon_download,
                subtitleStr = DownloadSourceUtils.getDownloadSourceSummary(
                    primary = primaryProxy,
                    active = activeProxy,
                ),
            ) {
                showResourceDownloadSrcSheet = true
            }

            SettingsItem(
                title = Res.string.appLogs,
                icon = Res.drawable.dr_icon_bug,
                subtitle = Res.string.crashLogs,
            ) {
                navController.navigate(SettingRoutes.APP_LOGS)
            }

            SwitchItem(
                title = "Developer mode",
                subtitle = "Enables additional developer capabilities, e.g., custom translation import.",
                checked = AppPreferences.observeDeveloperModeEnabled(),
            ) {
                coroutineScope.launch {
                    AppPreferences.setDeveloperModeEnabled(it)
                }
            }
        }
    }

    ResourceDownloadSrcSheet(isOpen = showResourceDownloadSrcSheet) {
        showResourceDownloadSrcSheet = false
    }
}
