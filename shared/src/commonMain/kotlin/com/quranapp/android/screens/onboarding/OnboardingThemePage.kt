package com.quranapp.android.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.GroupedCard
import com.alfaazplus.peacedesign.ui.components.GroupedCardCategoryLabel
import com.alfaazplus.peacedesign.ui.components.GroupedCardDivider
import com.quranapp.android.components.common.RadioItem
import com.quranapp.android.components.common.SwitchItem
import com.quranapp.android.components.settings.SettingsThemeItem
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dynamic_color
import com.quranapp.android.generated.resources.dynamic_color_description
import com.quranapp.android.generated.resources.strLabelSystemDefault
import com.quranapp.android.generated.resources.strLabelThemeDark
import com.quranapp.android.generated.resources.strLabelThemeLight
import com.quranapp.android.generated.resources.strMsgThemeDark
import com.quranapp.android.generated.resources.strMsgThemeDefault
import com.quranapp.android.generated.resources.theme_amoled
import com.quranapp.android.generated.resources.theme_amoled_description
import com.quranapp.android.generated.resources.theme_colors
import com.quranapp.android.platform.AppThemeMode
import com.quranapp.android.screens.settings.themeColorItems
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.theme.observeThemeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val themeModeItems = listOf(
    Triple(
        AppThemeMode.System,
        Res.string.strLabelSystemDefault,
        Res.string.strMsgThemeDefault,
    ),
    Triple(
        AppThemeMode.Dark,
        Res.string.strLabelThemeDark,
        Res.string.strMsgThemeDark,
    ),
    Triple(
        AppThemeMode.Light,
        Res.string.strLabelThemeLight,
        null,
    ),
)

@Composable
fun OnboardingThemePage() {
    val theme = ThemeUtils.observeThemeState()
    val scope = rememberCoroutineScope()
    val themeItems = remember { themeColorItems() }
    val themeItemRows = remember(themeItems) { themeItems.chunked(3) }

    val scrollState = rememberScrollState()
    val dynamicColorSupported = ThemeUtils.isDynamicColorSupported()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GroupedCard {
            Column(modifier = Modifier.selectableGroup()) {
                themeModeItems.forEachIndexed { index, [mode, title, description] ->
                    RadioItem(
                        title = title,
                        subtitle = description,
                        selected = theme.themeMode == mode,
                        shape = null,
                        onClick = {
                            scope.launch {
                                ThemeUtils.setThemeMode(mode)
                                ThemeUtils.applyNightMode(mode)
                            }
                        },
                    )

                    if (index < themeModeItems.lastIndex) {
                        GroupedCardDivider(startPadding = 16.dp)
                    }
                }
            }
        }

        GroupedCard {
            if (dynamicColorSupported) {
                SwitchItem(
                    title = Res.string.dynamic_color,
                    subtitle = Res.string.dynamic_color_description,
                    checked = theme.isDynamicColor,
                ) {
                    scope.launch {
                        ThemeUtils.setDynamicColor(it)
                    }
                }

                GroupedCardDivider(startPadding = 16.dp)
            }

            SwitchItem(
                title = Res.string.theme_amoled,
                subtitle = Res.string.theme_amoled_description,
                checked = theme.isAmoled,
                enabled = theme.isDarkTheme,
            ) {
                scope.launch {
                    ThemeUtils.setAmoled(it)
                }
            }
        }

        if (!dynamicColorSupported || !theme.isDynamicColor) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GroupedCardCategoryLabel(title = stringResource(Res.string.theme_colors))

                themeItemRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { item ->
                            Box(modifier = Modifier.weight(1f)) {
                                SettingsThemeItem(
                                    themeItem = item,
                                    isDarkTheme = theme.isDarkTheme,
                                    currentThemeColor = theme.themeColor,
                                ) {
                                    scope.launch {
                                        ThemeUtils.setThemeColor(it)
                                    }
                                }
                            }
                        }

                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
