package com.quranapp.android.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.AppBar
import com.quranapp.android.components.common.RadioItem
import com.quranapp.android.components.common.SwitchItem
import com.quranapp.android.components.common.dialogs.BottomSheet
import com.quranapp.android.components.settings.ListItemCategoryLabel
import com.quranapp.android.components.settings.SettingsItem
import com.quranapp.android.components.settings.SettingsThemeItem
import com.quranapp.android.components.settings.ThemeItem
import com.quranapp.android.components.settings.ThemeSelectorSheet
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.appearance
import com.quranapp.android.generated.resources.dr_icon_home
import com.quranapp.android.generated.resources.dynamic_color
import com.quranapp.android.generated.resources.dynamic_color_description
import com.quranapp.android.generated.resources.startHomeTab
import com.quranapp.android.generated.resources.theme_amoled
import com.quranapp.android.generated.resources.theme_amoled_description
import com.quranapp.android.generated.resources.theme_blue
import com.quranapp.android.generated.resources.theme_colors
import com.quranapp.android.generated.resources.theme_default
import com.quranapp.android.generated.resources.theme_mode
import com.quranapp.android.generated.resources.theme_mono
import com.quranapp.android.generated.resources.theme_purple
import com.quranapp.android.generated.resources.theme_red
import com.quranapp.android.generated.resources.theme_violet
import com.quranapp.android.generated.resources.theme_yellow
import com.quranapp.android.navigation.HomeTab
import com.quranapp.android.preferences.AppPreferences
import com.quranapp.android.theme.ThemeUtils
import com.alfaazplus.peacedesign.theme.colors.ThemeBlueColors
import com.alfaazplus.peacedesign.theme.colors.ThemeDefaultColors
import com.alfaazplus.peacedesign.theme.colors.ThemeMonoColors
import com.alfaazplus.peacedesign.theme.colors.ThemePurpleColors
import com.alfaazplus.peacedesign.theme.colors.ThemeRedColors
import com.alfaazplus.peacedesign.theme.colors.ThemeVioletColors
import com.alfaazplus.peacedesign.theme.colors.ThemeYellowColors
import com.quranapp.android.theme.observeThemeState
import com.quranapp.android.utils.app.FeatureBadgeManager
import com.quranapp.android.utils.app.FeatureNode
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val cachedThemeColorItems: List<ThemeItem> by lazy {
    listOf(
        ThemeItem(ThemeUtils.THEME_COLOR_DEFAULT, Res.string.theme_default, ThemeDefaultColors()),
        ThemeItem(ThemeUtils.THEME_COLOR_BLUE, Res.string.theme_blue, ThemeBlueColors()),
        ThemeItem(ThemeUtils.THEME_COLOR_RED, Res.string.theme_red, ThemeRedColors()),
        ThemeItem(ThemeUtils.THEME_COLOR_PURPLE, Res.string.theme_purple, ThemePurpleColors()),
        ThemeItem(ThemeUtils.THEME_COLOR_VIOLET, Res.string.theme_violet, ThemeVioletColors()),
        ThemeItem(ThemeUtils.THEME_COLOR_YELLOW, Res.string.theme_yellow, ThemeYellowColors()),
        ThemeItem(ThemeUtils.THEME_COLOR_MONO, Res.string.theme_mono, ThemeMonoColors()),
    )
}

fun themeColorItems(): List<ThemeItem> = cachedThemeColorItems

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAppearanceScreen() {
    val themeItems = remember { themeColorItems() }
    val themeRows = remember(themeItems) { themeItems.chunked(4) }

    val coroutineScope = rememberCoroutineScope()
    val theme = ThemeUtils.observeThemeState()
    val startHomeTab = AppPreferences.observeStartHomeTab()

    var showThemeBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showStartTabSheet by rememberSaveable { mutableStateOf(false) }
    val badgeState by FeatureBadgeManager.state.collectAsState()

    Scaffold(
        topBar = { AppBar(title = stringResource(Res.string.appearance)) },
    ) { paddingValues ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxHeight()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 150.dp),
        ) {
            SettingsItem(
                title = Res.string.theme_mode,
                subtitle = ThemeUtils.resolveThemeModeLabel(theme.themeMode),
            ) { showThemeBottomSheet = true }

            if (ThemeUtils.isDynamicColorSupported()) {
                SwitchItem(
                    title = Res.string.dynamic_color,
                    subtitle = Res.string.dynamic_color_description,
                    checked = theme.isDynamicColor,
                ) {
                    coroutineScope.launch {
                        ThemeUtils.setDynamicColor(it)
                    }
                }
            }

            SwitchItem(
                title = Res.string.theme_amoled,
                subtitle = Res.string.theme_amoled_description,
                checked = theme.isAmoled,
                enabled = theme.isDarkTheme,
            ) {
                coroutineScope.launch {
                    ThemeUtils.setAmoled(it)
                }
            }

            if (!ThemeUtils.isDynamicColorSupported() || !theme.isDynamicColor) {
                ListItemCategoryLabel(title = stringResource(Res.string.theme_colors))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    themeRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { themeItem ->
                                Box(modifier = Modifier.weight(1f)) {
                                    SettingsThemeItem(
                                        themeItem = themeItem,
                                        isDarkTheme = theme.isDarkTheme,
                                        currentThemeColor = theme.themeColor,
                                    ) {
                                        coroutineScope.launch {
                                            ThemeUtils.setThemeColor(it)
                                        }
                                    }
                                }
                            }

                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            SettingsItem(
                title = Res.string.startHomeTab,
                subtitle = startHomeTab.label,
                icon = Res.drawable.dr_icon_home,
                showBadge = badgeState.shouldShow(FeatureNode.HOME_START_TAB),
            ) {
                FeatureBadgeManager.markSeen(FeatureNode.HOME_START_TAB)
                showStartTabSheet = true
            }
        }

        ThemeSelectorSheet(showThemeBottomSheet) { showThemeBottomSheet = false }

        StartHomeTabSheet(
            isOpen = showStartTabSheet,
            currentTab = startHomeTab,
            onDismiss = { showStartTabSheet = false },
        )
    }
}

@Composable
internal fun StartHomeTabSheet(
    isOpen: Boolean,
    currentTab: HomeTab,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    BottomSheet(
        isOpen = isOpen,
        onDismiss = onDismiss,
        icon = Res.drawable.dr_icon_home,
        title = stringResource(Res.string.startHomeTab),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
        ) {
            HomeTab.entries.forEach { tab ->
                RadioItem(
                    title = tab.label,
                    selected = currentTab == tab,
                    onClick = {
                        scope.launch {
                            AppPreferences.setStartHomeTab(tab)
                        }
                        onDismiss()
                    },
                )
            }
        }
    }
}
