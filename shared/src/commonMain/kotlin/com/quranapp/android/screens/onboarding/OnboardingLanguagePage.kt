package com.quranapp.android.screens.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.GroupedCardRow
import com.alfaazplus.peacedesign.ui.components.GroupedRadioButton
import com.alfaazplus.peacedesign.ui.components.GroupedRadioCard
import com.alfaazplus.peacedesign.ui.components.groupedCardItems
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.strLabelSystemDefault
import com.quranapp.android.locale.LOCALE_DEFAULT
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.locale.NumeralSystem
import com.quranapp.android.locale.appLanguageOptions
import com.quranapp.android.locale.appLocaleForLanguageChange
import com.quranapp.android.locale.languageCodeOf
import com.quranapp.android.locale.languageDisplayName
import com.quranapp.android.locale.numeralSystemsForLanguage
import com.quranapp.android.locale.setAppLocale
import com.quranapp.android.screens.settings.LanguageModel
import com.quranapp.android.screens.settings.NumeralSystemChipRow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun OnboardingLanguagePage() {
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
                rawLanguageTag = rawLanguageTag,
                language = language,
                localizedName = localizedName,
                nativeName = nativeName,
            )
        }
    }

    val [systemDefaultItem, otherLanguages] = remember(languages) {
        val systemDefault = languages.firstOrNull { it.rawLanguageTag == LOCALE_DEFAULT }
        val others = languages.filterNot { it.rawLanguageTag == LOCALE_DEFAULT }
        systemDefault to others
    }

    var committed by remember(appLocale.storedTag, appLocale.numeralSystem) {
        mutableStateOf(appLocale.storedTag to appLocale.numeralSystem)
    }

    fun save(selectedTag: String, selectedNumeral: NumeralSystem?) {
        val applied = appLocaleForLanguageChange(selectedTag, selectedNumeral)
        committed = applied.storedTag to applied.numeralSystem
        scope.launch { setAppLocale(applied) }
    }

    val selectedTag = committed.first
    val selectedNumeral = committed.second
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 24.dp,
        ),
    ) {
            if (systemDefaultItem != null) {
                val isSelected = systemDefaultItem.rawLanguageTag == selectedTag
                val numeralItems = numeralSystemsForLanguage("")

                item(key = "system_default", contentType = "auto_card") {
                    GroupedRadioCard(
                        title = systemDefaultItem.localizedName,
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                save(systemDefaultItem.rawLanguageTag, numeralItems.firstOrNull()?.first)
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
