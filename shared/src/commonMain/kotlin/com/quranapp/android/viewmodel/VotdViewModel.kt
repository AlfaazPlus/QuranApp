package com.quranapp.android.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.strLabelVerseSerialWithChapter
import com.quranapp.android.locale.appLocaleFlow
import com.quranapp.android.preferences.DataStoreManager
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.preferences.VersePreferences
import com.quranapp.android.components.reader.ReaderLayoutItem
import com.quranapp.android.theme.alpha
import com.quranapp.android.utils.VerseUtils
import com.quranapp.android.utils.reader.ComposeUiConfig
import com.quranapp.android.utils.reader.QuranScriptUtils
import com.quranapp.android.utils.reader.ReaderTextSizeUtils
import com.quranapp.android.utils.reader.TranslUtils
import com.quranapp.android.utils.reader.TranslationTextStyleParams
import com.quranapp.android.utils.reader.VerseActions
import com.quranapp.android.utils.reader.atlas.QuranAtlasBundle
import com.quranapp.android.utils.reader.buildTranslationAnnotatedString
import com.quranapp.android.utils.reader.getTranslationTextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString

data class VotdUiState(
    val verseUi: ReaderLayoutItem.VerseUI? = null,
    val arabicEnabled: Boolean = true,
    val arabicTextMultiplier: Float = ReaderTextSizeUtils.TEXT_SIZE_MULT_AR_DEFAULT,
    val scriptCode: String = QuranScriptUtils.SCRIPT_DEFAULT,
    val votdReminderEnabled: Boolean = false,
)

class VotdViewModel() : AppViewModel() {

    private val repository = DatabaseProvider.getQuranRepository()
    private val translationRepo = DatabaseProvider.getTranslationRepository()

    private val _uiState = MutableStateFlow(VotdUiState())
    val uiState: StateFlow<VotdUiState> = _uiState.asStateFlow()

    suspend fun observeVerseUi(
        uiConfig: ComposeUiConfig,
        verseActions: VerseActions,
        atlasBundle: QuranAtlasBundle?,
    ) {
        var contentKey: String? = null

        combine(
            DataStoreManager.flowMultiple(
                ReaderPreferences.KEY_ARABIC_TEXT_ENABLED,
                ReaderPreferences.KEY_TEXT_SIZE_MULT_ARABIC,
                ReaderPreferences.KEY_TEXT_SIZE_MULT_TRANSL,
                ReaderPreferences.KEY_SCRIPT,
                ReaderPreferences.KEY_SCRIPT_VARIANT,
                ReaderPreferences.KEY_TRANSLATIONS,
                VersePreferences.KEY_VOTD_REMINDER_ENABLED,
            ),
            VersePreferences.votdStorageFlow(),
            appLocaleFlow,
        ) { prefs, votdStorage, locale -> Triple(prefs, votdStorage, locale) }
            .collectLatest { [prefs, votdStorage, locale] ->
                val arabicEnabled = prefs.get(ReaderPreferences.KEY_ARABIC_TEXT_ENABLED)
                val arabicTextMultiplier = prefs.get(ReaderPreferences.KEY_TEXT_SIZE_MULT_ARABIC)
                val translationSizeMultiplier =
                    prefs.get(ReaderPreferences.KEY_TEXT_SIZE_MULT_TRANSL)
                val scriptCode = prefs.get(ReaderPreferences.KEY_SCRIPT)
                val scriptVariant = prefs.get(ReaderPreferences.KEY_SCRIPT_VARIANT)
                val atlasKey = atlasBundle?.key ?: ""
                val primarySlug = prefs.get(ReaderPreferences.KEY_TRANSLATIONS)
                    .firstOrNull { !TranslUtils.isTransliteration(it) }
                    ?: TranslUtils.TRANSL_SLUG_DEFAULT

                _uiState.update {
                    it.copy(
                        arabicEnabled = arabicEnabled,
                        arabicTextMultiplier = arabicTextMultiplier,
                        scriptCode = scriptCode,
                        votdReminderEnabled = prefs.get(VersePreferences.KEY_VOTD_REMINDER_ENABLED),
                    )
                }

                val key = "$scriptCode|$scriptVariant|$atlasKey|$primarySlug|$translationSizeMultiplier|" +
                        "${votdStorage.first}:${votdStorage.second}:${votdStorage.third}|" +
                        "${locale.storedTag}|${locale.numeralSystem?.storageKey}"
                if (key == contentKey && _uiState.value.verseUi != null) return@collectLatest

                val verseUi = withContext(Dispatchers.IO) {
                    buildVerseUi(
                        uiConfig = uiConfig,
                        verseActions = verseActions,
                        primarySlug = primarySlug,
                        translationSizeMultiplier = translationSizeMultiplier,
                        atlasBundle = atlasBundle,
                    )
                } ?: return@collectLatest

                contentKey = key
                _uiState.update { it.copy(verseUi = verseUi) }
            }
    }

    private suspend fun buildVerseUi(
        uiConfig: ComposeUiConfig,
        verseActions: VerseActions,
        primarySlug: String,
        translationSizeMultiplier: Float,
        atlasBundle: QuranAtlasBundle?,
    ): ReaderLayoutItem.VerseUI? {
        val verse = VerseUtils.getVOTD(repository) ?: return null
        val slugs = setOf(primarySlug)
        val translations = translationRepo.getTranslations(
            slugs,
            verse.chapterNo,
            verse.verseNo,
        )

        val booksInfo = translationRepo.getBooks(slugs)
        val atlasPlacements = atlasBundle?.getPlacementsForWords(verse.words, verse.pageNo)
            ?: emptyMap()

        val serialPattern = getString(Res.string.strLabelVerseSerialWithChapter)
        val locale = appLocaleFlow.value

        val parsedTranslationTexts = translations.mapNotNull { translation ->
            val bookInfo = booksInfo[translation.bookSlug] ?: return@mapNotNull null
            val textStyle = getTranslationTextStyle(
                TranslationTextStyleParams(
                    translation.bookSlug,
                    uiConfig.type,
                    translationSizeMultiplier,
                )
            )

            val text = buildAnnotatedString {
                withStyle(textStyle.toParagraphStyle()) {
                    withStyle(textStyle.toSpanStyle()) {
                        append(
                            buildTranslationAnnotatedString(
                                translation,
                                uiConfig.colors,
                                actions = VerseActions(
                                    verseActions.onReferenceClick,
                                    onFootnoteClickRaw = { _, footnoteNo ->
                                        verseActions.onFootnoteClick?.invoke(
                                            verse,
                                            translation.footnotes[footnoteNo]
                                        )
                                    }
                                )
                            )
                        )
                    }

                    withStyle(ParagraphStyle(lineHeight = 40.sp)) {
                        withStyle(
                            SpanStyle(
                                color = Color.White.alpha(0.75f),
                                fontStyle = FontStyle.Italic,
                                fontSize = uiConfig.type.labelMedium.fontSize
                            )
                        ) {
                            append(
                                locale.format(
                                    pattern = serialPattern,
                                    verse.chapter.getCurrentName(),
                                    verse.chapterNo,
                                    verse.verseNo
                                )
                            )
                        }
                    }
                }
            }

            bookInfo.langCode to text
        }

        return ReaderLayoutItem.VerseUI(
            verse = verse,
            atlasPlacements = atlasPlacements,
            parsedTranslationTexts = parsedTranslationTexts,
            wbwByWordIndex = null,
            showDivider = false,
            key = "verse-votd"
        )
    }
}
