package com.quranapp.android.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.GroupedCardRow
import com.alfaazplus.peacedesign.ui.components.GroupedRadioButton
import com.alfaazplus.peacedesign.ui.components.GroupedRadioCard
import com.alfaazplus.peacedesign.ui.components.groupedCardItems
import com.quranapp.android.api.ApiConfig
import com.quranapp.android.components.common.AlertCard
import com.alfaazplus.peacedesign.ui.components.AppBar
import com.quranapp.android.components.common.Chip
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.learnMore
import com.quranapp.android.generated.resources.strLabelSystemDefault
import com.quranapp.android.generated.resources.strTitleAppLanguage
import com.quranapp.android.generated.resources.translationHelp
import com.quranapp.android.locale.LOCALE_DEFAULT
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.locale.NumeralSystem
import com.quranapp.android.locale.appLanguageOptions
import com.quranapp.android.locale.appLocaleForLanguageChange
import com.quranapp.android.locale.languageCodeOf
import com.quranapp.android.locale.languageDisplayName
import com.quranapp.android.locale.numeralSystemsForLanguage
import com.quranapp.android.locale.setAppLocale
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.app.FeatureNode
import com.quranapp.android.utils.app.MarkFeatureSeen
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

data class LanguageModel(
    val rawLanguageTag: String,
    val language: String,
    val localizedName: String,
    val nativeName: String,
)

@Composable
fun LanguageSelectionScreen() {
    val scope = rememberCoroutineScope()
    val appLocale = LocalAppLocale.current
    val systemDefaultName = stringResource(Res.string.strLabelSystemDefault)

    val languages = remember(appLocale.languageTag, systemDefaultName) {
        appLanguageOptions.map { option ->
            val rawLanguageTag = option.tag
            val nativeName = if (option.systemDefault) systemDefaultName else option.nativeName
            val language = if (rawLanguageTag == LOCALE_DEFAULT) {
                ""
            } else {
                languageCodeOf(rawLanguageTag)
            }
            val localizedName = if (rawLanguageTag == LOCALE_DEFAULT) {
                nativeName
            } else {
                languageDisplayName(rawLanguageTag, appLocale.languageTag)
            }

            LanguageModel(
                rawLanguageTag,
                language,
                localizedName,
                nativeName,
            )
        }
    }

    var committed by remember(appLocale.storedTag, appLocale.numeralSystem) {
        mutableStateOf(appLocale.storedTag to appLocale.numeralSystem)
    }

    var searchQuery by remember { mutableStateOf("") }

    val filteredLanguages by remember(searchQuery, languages) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                languages
            } else {
                val query = searchQuery.trim().lowercase()
                languages.filter {
                    it.localizedName.lowercase().contains(query) ||
                            it.nativeName.lowercase().contains(query) ||
                            it.rawLanguageTag.lowercase().contains(query)
                }
            }
        }
    }

    val [systemDefaultItem, otherLanguages] = remember(filteredLanguages) {
        val systemDefault = filteredLanguages.firstOrNull { it.rawLanguageTag == LOCALE_DEFAULT }
        val others = filteredLanguages.filterNot { it.rawLanguageTag == LOCALE_DEFAULT }
        systemDefault to others
    }

    fun save(selectedTag: String, selectedNumeral: NumeralSystem?) {
        val applied = appLocaleForLanguageChange(selectedTag, selectedNumeral)
        committed = applied.storedTag to applied.numeralSystem
        scope.launch { setAppLocale(applied) }
    }

    val selectedTag = committed.first
    val selectedNumeral = committed.second

    MarkFeatureSeen(FeatureNode.NEW_APP_LANGUAGES)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background),
        topBar = {
            AppBar(
                stringResource(Res.string.strTitleAppLanguage),
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 96.dp,
            ),
        ) {
            item(key = "translation_help", contentType = "alert") {
                AlertCard(
                    modifier = Modifier.padding(bottom = 12.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.translationHelp),
                            style = typography.bodyMedium,
                        )

                        Text(
                            stringResource(Res.string.learnMore),
                            modifier = Modifier.clickable {
                                Platform.links.browse(ApiConfig.GITHUB_REPOSITORY_URL)
                            },
                            style = typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colorScheme.primary,
                        )
                    }
                }
            }

            if (systemDefaultItem != null) {
                val isSelected = systemDefaultItem.rawLanguageTag == selectedTag
                val numeralItems = numeralSystemsForLanguage("")

                item(key = "system_default", contentType = "auto_card") {
                    GroupedRadioCard(
                        title = systemDefaultItem.localizedName,
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                save(
                                    systemDefaultItem.rawLanguageTag,
                                    numeralItems.firstOrNull()?.first
                                )
                            }
                        },
                        footer = if (isSelected && numeralItems.isNotEmpty()) {
                            {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 52.dp, end = 16.dp, bottom = 12.dp),
                                ) {
                                    NumeralSystemChipRow(
                                        numeralItems = numeralItems,
                                        selected = selectedNumeral,
                                        onSelect = { save(selectedTag, it) },
                                    )
                                }
                            }
                        } else {
                            null
                        },
                    )
                }

                if (otherLanguages.isNotEmpty()) {
                    item(key = "spacer_languages", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            groupedCardItems(
                items = otherLanguages,
                key = { _, model -> model.rawLanguageTag },
                contentType = { _, _ -> "language_item" },
            ) { _, model ->
                val isSelected = model.rawLanguageTag == selectedTag
                val numeralItems = numeralSystemsForLanguage(model.language)

                GroupedCardRow(
                    title = model.localizedName,
                    subtitle = model.nativeName.takeIf { it != model.localizedName },
                    selected = isSelected,
                    role = Role.RadioButton,
                    leading = {
                        GroupedRadioButton(
                            selected = isSelected,
                            onClick = null,
                        )
                    },
                    onClick = {
                        if (!isSelected) {
                            save(model.rawLanguageTag, numeralItems.firstOrNull()?.first)
                        }
                    },
                    footer = if (isSelected && numeralItems.isNotEmpty()) {
                        {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 52.dp, end = 16.dp, bottom = 12.dp),
                            ) {
                                NumeralSystemChipRow(
                                    numeralItems = numeralItems,
                                    selected = selectedNumeral,
                                    onSelect = { save(selectedTag, it) },
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
fun NumeralSystemChipRow(
    numeralItems: List<Pair<NumeralSystem, String>>,
    selected: NumeralSystem?,
    onSelect: (NumeralSystem) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        numeralItems.forEach { [system, name] ->
            Chip(
                selected = selected == system,
                label = { Text(name) },
                onClick = { onSelect(system) },
            )
        }
    }
}
