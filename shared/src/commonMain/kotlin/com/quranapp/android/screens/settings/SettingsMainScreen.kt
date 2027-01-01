package com.quranapp.android.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.GroupedCard
import com.alfaazplus.peacedesign.ui.components.GroupedCardCategoryLabel
import com.alfaazplus.peacedesign.ui.components.GroupedCardDivider
import com.alfaazplus.peacedesign.ui.components.GroupedCardRow
import com.alfaazplus.peacedesign.ui.components.AppBar
import com.quranapp.android.components.common.SwitchItem
import com.quranapp.android.components.settings.DailyReminderSheet
import com.quranapp.android.components.settings.TextSizeSheet
import com.quranapp.android.components.settings.WidgetsSheet
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.advanced_settings
import com.quranapp.android.generated.resources.appearance
import com.quranapp.android.generated.resources.downloadRecitations
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.dr_icon_language
import com.quranapp.android.generated.resources.dr_icon_quran_script
import com.quranapp.android.generated.resources.dr_icon_theme
import com.quranapp.android.generated.resources.dr_icon_translations
import com.quranapp.android.generated.resources.ic_bell
import com.quranapp.android.generated.resources.ic_bell_ring
import com.quranapp.android.generated.resources.ic_book_open_text
import com.quranapp.android.generated.resources.ic_layout_grid
import com.quranapp.android.generated.resources.ic_verse_end
import com.quranapp.android.generated.resources.ic_wrench
import com.quranapp.android.generated.resources.icon_font_size
import com.quranapp.android.generated.resources.labelArabic
import com.quranapp.android.generated.resources.labelTranslation
import com.quranapp.android.generated.resources.msgArabicTextToggle
import com.quranapp.android.generated.resources.msgKeepScreenOnWhileReading
import com.quranapp.android.generated.resources.strLabelOff
import com.quranapp.android.generated.resources.strLabelOn
import com.quranapp.android.generated.resources.strLabelSelectedCount
import com.quranapp.android.generated.resources.strLabelSystemDefault
import com.quranapp.android.generated.resources.strTitleAppLanguage
import com.quranapp.android.generated.resources.strTitleAppSettings
import com.quranapp.android.generated.resources.strTitleReaderSettings
import com.quranapp.android.generated.resources.strTitleScripts
import com.quranapp.android.generated.resources.strTitleSettings
import com.quranapp.android.generated.resources.strTitleTafsir
import com.quranapp.android.generated.resources.strTitleTranslations
import com.quranapp.android.generated.resources.strTitleVOTD
import com.quranapp.android.generated.resources.textSizes
import com.quranapp.android.generated.resources.titleArabicTextToggle
import com.quranapp.android.generated.resources.titleKeepScreenOnWhileReading
import com.quranapp.android.generated.resources.titleOtherSettings
import com.quranapp.android.generated.resources.widgets
import com.quranapp.android.generated.resources.wordByWord
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.locale.appLanguageOptions
import com.quranapp.android.navigation.SettingRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.preferences.VersePreferences
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.theme.observeThemeMode
import com.quranapp.android.utils.app.FeatureBadgeManager
import com.quranapp.android.utils.app.FeatureNode
import com.quranapp.android.utils.reader.ReaderTextSizeUtils
import com.quranapp.android.utils.reader.getQuranScriptName
import com.quranapp.android.utils.reader.getQuranScriptVariantName
import com.quranapp.android.utils.tafsir.TafsirManager
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsMainScreen(
    showReaderSettingsOnly: Boolean
) {
    val navController = LocalSettingsNavController.current
    val coroutineScope = rememberCoroutineScope()
    val appLocale = LocalAppLocale.current
    val badgeState by FeatureBadgeManager.state.collectAsState()

    var showDailyReminderSheet by rememberSaveable { mutableStateOf(false) }
    var showTextSizesSheet by rememberSaveable { mutableStateOf(false) }
    var showWidgetsSheet by rememberSaveable { mutableStateOf(false) }
    val availableWidgets = remember { Platform.system.widgetManager.getAvailableWidgets() }

    val systemDefaultName = stringResource(Res.string.strLabelSystemDefault)
    val selectedLanguage = remember(appLocale, systemDefaultName) {
        val selected = appLanguageOptions.firstOrNull { it.tag == appLocale.storedTag }

        when {
            selected == null -> ""
            selected.systemDefault -> systemDefaultName
            else -> selected.nativeName
        }
    }

    val votdEnabled = VersePreferences.observeVOTDReminderEnabled()
    val slugs = ReaderPreferences.observeTranslations()
    val tafsirId = ReaderPreferences.observeTafsirId()
    val selectedTafsirName by produceState("", tafsirId) {
        tafsirId?.let {
            TafsirManager.prepare(false) {
                value = TafsirManager.getModel(tafsirId)?.name ?: ""
            }
        }
    }

    val arabicTextSizeMult = ReaderPreferences.observeArabicTextSizeMultiplier()
    val translationTextSizeMult = ReaderPreferences.observeTranlationTextSizeMultiplier()
    val selectedScript = ReaderPreferences.observeQuranScript()
    val selectedScriptVariant = ReaderPreferences.observeQuranScriptVariant()

    Scaffold(
        topBar = { AppBar(title = stringResource(Res.string.strTitleSettings)) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        ) {
            if (!showReaderSettingsOnly) {
                GroupedCardCategoryLabel(title = stringResource(Res.string.strTitleAppSettings))

                GroupedCard {
                    SettingsNavRow(
                        title = stringResource(Res.string.strTitleAppLanguage),
                        subtitle = selectedLanguage,
                        icon = Res.drawable.dr_icon_language,
                        showBadge = badgeState.shouldShow(FeatureNode.APP_LANGUAGE),
                    ) { navController.navigate(SettingRoutes.LANGUAGE) }

                    GroupedCardDivider()

                    SettingsNavRow(
                        title = stringResource(Res.string.appearance),
                        subtitle = stringResource(
                            ThemeUtils.resolveThemeModeLabel(ThemeUtils.observeThemeMode())
                        ),
                        icon = Res.drawable.dr_icon_theme,
                        showBadge = badgeState.shouldShow(FeatureNode.APPEARANCE),
                    ) { navController.navigate(SettingRoutes.APPEARANCE) }

                    GroupedCardDivider()

                    SettingsNavRow(
                        title = stringResource(Res.string.strTitleVOTD),
                        subtitle = stringResource(
                            if (votdEnabled) Res.string.strLabelOn else Res.string.strLabelOff
                        ),
                        icon = if (votdEnabled) Res.drawable.ic_bell_ring else Res.drawable.ic_bell,
                    ) { showDailyReminderSheet = true }

                    GroupedCardDivider()

                    SwitchItem(
                        title = Res.string.titleArabicTextToggle,
                        subtitle = Res.string.msgArabicTextToggle,
                        checked = ReaderPreferences.observeArabicTextEnabled(),
                    ) {
                        coroutineScope.launch {
                            ReaderPreferences.setArabicTextEnabled(it)
                        }
                    }
                }
            }

            GroupedCardCategoryLabel(title = stringResource(Res.string.strTitleReaderSettings))

            GroupedCard {
                SettingsNavRow(
                    title = stringResource(Res.string.textSizes),
                    icon = Res.drawable.icon_font_size,
                    subtitle = appLocale.format(
                        $$"%1$s: %2$d%%, %3$s: %4$d%%",
                        stringResource(Res.string.labelArabic),
                        ReaderTextSizeUtils.calculateProgressText(arabicTextSizeMult),
                        stringResource(Res.string.labelTranslation),
                        ReaderTextSizeUtils.calculateProgressText(translationTextSizeMult)
                    ),
                ) { showTextSizesSheet = true }

                GroupedCardDivider()

                SettingsNavRow(
                    title = stringResource(Res.string.strTitleTranslations),
                    icon = Res.drawable.dr_icon_translations,
                    subtitle = stringResource(Res.string.strLabelSelectedCount, slugs.size),
                ) {
                    navController.navigate(SettingRoutes.TRANSLATIONS)
                }

                GroupedCardDivider()

                SettingsNavRow(
                    title = stringResource(Res.string.strTitleTafsir),
                    icon = Res.drawable.ic_book_open_text,
                    subtitle = selectedTafsirName,
                    showBadge = badgeState.shouldShow(FeatureNode.TAFSIRS),
                ) {
                    navController.navigate(SettingRoutes.TAFSIR)
                }

                GroupedCardDivider()

                SettingsNavRow(
                    title = stringResource(Res.string.strTitleScripts),
                    icon = Res.drawable.dr_icon_quran_script,
                    subtitle = selectedScript.getQuranScriptName() +
                        (selectedScriptVariant?.let { " | ${it.getQuranScriptVariantName()}" }
                            ?: ""),
                ) {
                    navController.navigate(SettingRoutes.SCRIPT)
                }

                GroupedCardDivider()

                SettingsNavRow(
                    title = stringResource(Res.string.wordByWord),
                    icon = Res.drawable.ic_verse_end,
                ) {
                    navController.navigate(SettingRoutes.WWB)
                }

                GroupedCardDivider()

                SwitchItem(
                    title = Res.string.titleKeepScreenOnWhileReading,
                    subtitle = Res.string.msgKeepScreenOnWhileReading,
                    checked = ReaderPreferences.observeKeepScreenOn(),
                ) {
                    coroutineScope.launch {
                        ReaderPreferences.setKeepScreenOn(it)
                    }
                }
            }

            if (!showReaderSettingsOnly) {
                GroupedCardCategoryLabel(title = stringResource(Res.string.titleOtherSettings))

                GroupedCard {
                    SettingsNavRow(
                        title = stringResource(Res.string.downloadRecitations),
                        icon = Res.drawable.dr_icon_download,
                    ) {
                        navController.navigate(SettingRoutes.RECITATION_DOWNLOAD)
                    }

                    GroupedCardDivider()

                    SettingsNavRow(
                        title = stringResource(Res.string.advanced_settings),
                        icon = Res.drawable.ic_wrench,
                    ) {
                        navController.navigate(SettingRoutes.ADVANCED_SETTINGS)
                    }

                    if (availableWidgets.isNotEmpty()) {
                        GroupedCardDivider()

                        SettingsNavRow(
                            title = stringResource(Res.string.widgets),
                            icon = Res.drawable.ic_layout_grid,
                        ) {
                            showWidgetsSheet = true
                        }
                    }
                }
            }

            TextSizeSheet(isOpen = showTextSizesSheet) {
                showTextSizesSheet = false
            }

            DailyReminderSheet(
                isOpen = showDailyReminderSheet,
                onClose = {
                    showDailyReminderSheet = false
                },
            )

            if (availableWidgets.isNotEmpty()) {
                WidgetsSheet(
                    isOpen = showWidgetsSheet,
                    widgets = availableWidgets,
                    onClose = {
                        showWidgetsSheet = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    icon: DrawableResource,
    subtitle: String? = null,
    showBadge: Boolean = false,
    onClick: () -> Unit,
) {
    GroupedCardRow(
        title = title,
        subtitle = subtitle,
        leading = {
            Icon(
                modifier = Modifier.size(24.dp),
                painter = painterResource(icon),
                contentDescription = null,
            )
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showBadge) {
                    Badge(containerColor = colorScheme.primary)
                }

                Icon(
                    painter = painterResource(Res.drawable.dr_icon_chevron_right),
                    contentDescription = null,
                )
            }
        },
        onClick = onClick,
    )
}
