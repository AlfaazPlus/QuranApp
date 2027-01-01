package com.quranapp.android.screens.science

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.alfaazplus.peacedesign.ui.components.AppBar
import com.quranapp.android.components.reader.dialogs.QuickReference
import com.quranapp.android.components.reader.dialogs.QuickReferenceData
import com.quranapp.android.components.reader.dialogs.QuickReferenceVerses
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.quran_and_science
import com.quranapp.android.locale.AppLocale
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.locale.appFallbackLanguageCodes
import com.quranapp.android.models.HtmlContentHost
import com.quranapp.android.models.HtmlPage
import com.quranapp.android.models.QuranScienceItem
import com.quranapp.android.models.htmlContentHandle
import com.quranapp.android.models.rememberScienceHtmlBindings
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.theme.toCssVariables
import com.quranapp.android.utils.reader.QuranVerseWebItem
import com.quranapp.android.utils.reader.QuranVerseWebRequest
import com.quranapp.android.utils.reader.buildQuranVerseWebAssets
import com.quranapp.android.utils.reader.factory.ReaderFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private val REF_AR_REGEX = Regex("\\{\\{REF_AR=(\\d+):(\\d+)\\}\\}")

@Composable
fun ScienceContentScreen(
    item: QuranScienceItem?,
    modifier: Modifier = Modifier,
) {
    var quickRefData by remember { mutableStateOf<QuickReferenceData?>(null) }
    val translationSlugs = ReaderPreferences.observeTranslations()

    Scaffold(
        modifier = modifier,
        topBar = {
            AppBar(title = stringResource(Res.string.quran_and_science))
        }
    ) {
        Box(
            modifier = Modifier
                .padding(it)
                .fillMaxSize()
                .background(colorScheme.background)
        ) {
            ScienceContentWebView(
                item = item,
                onOpenReference = { chapterNo, fromVerse, toVerse ->
                    quickRefData = QuickReferenceData(
                        slugs = translationSlugs,
                        chapterNo = chapterNo,
                        parsedVerses = QuickReferenceVerses.Range(
                            chapterNo = chapterNo,
                            range = fromVerse..toVerse,
                        ),
                    )
                },
            )
        }
    }

    QuickReference(
        data = quickRefData,
        onOpenInReader = { chapterNo, range ->
            quickRefData = null

            Platform.navigator.navigate(
                AppRoute.Reader(
                    ReaderFactory.verseRange(chapterNo, range.first, range.last)
                )
            )
        },
        onClose = { quickRefData = null },
    )
}

@Composable
private fun ScienceContentWebView(
    item: QuranScienceItem?,
    onOpenReference: (Int, Int, Int) -> Unit,
) {
    var renderedDocument by remember(item) { mutableStateOf<Pair<String, Map<String, ByteArray>>?>(null) }
    val handle = remember(item) { htmlContentHandle() }

    val locale = LocalAppLocale.current
    val colors = MaterialTheme.colorScheme
    val scriptCode = ReaderPreferences.observeQuranScript()
    val arabicEnabled = ReaderPreferences.observeArabicTextEnabled()

    LaunchedEffect(item, locale, colors, scriptCode, arabicEnabled) {
        renderedDocument = withContext(Dispatchers.IO) {
            item?.let {
                renderScienceDocument(
                    locale = locale,
                    item = it,
                    colorScheme = colors,
                    scriptCode = scriptCode,
                    arabicEnabled = arabicEnabled,
                )
            }
        }
    }

    val renderedHtml = renderedDocument?.first
    val atlasPngImages = renderedDocument?.second.orEmpty()

    val page = renderedHtml?.takeIf { it.isNotEmpty() }?.let { html ->
        HtmlPage(
            html = html,
            reloadKey = html,
        )
    }

    HtmlContentHost(
        page = page,
        bindings = rememberScienceHtmlBindings(
            scriptCode = scriptCode,
            atlasPngImages = atlasPngImages,
            onOpenReference = onOpenReference,
        ),
        handle = handle,
        modifier = Modifier.fillMaxSize(),
    )
}

private suspend fun renderScienceDocument(
    item: QuranScienceItem,
    colorScheme: ColorScheme,
    scriptCode: String,
    arabicEnabled: Boolean,
    locale: AppLocale,
): Pair<String, Map<String, ByteArray>> {
    val repository = DatabaseProvider.getQuranRepository()

    val rootVarsInner =
        colorScheme.toCssVariables() + "--tafsir-ar-size-mult:1;--tafsir-tr-size-mult:1;"

    val base = Platform.assets.readAssetText("science/base.html")
        .replace("{{THEME}}", if (ThemeUtils.isDarkTheme()) "dark" else "light")
        .replace("{{ROOT_VARS}}", rootVarsInner)

    val topicHtml = appFallbackLanguageCodes().firstNotNullOfOrNull { code ->
        Platform.assets.readAssetTextOrNull("science/topics/$code/${item.path}")
    }.orEmpty()

    val atlasAyahImageCache = LinkedHashMap<String, ByteArray>()

    var document = topicHtml
    document = base.replace("{{CONTENT}}", document)

    val verseRefs = REF_AR_REGEX.findAll(document).map {
        it.groupValues[1].toInt() to it.groupValues[2].toInt()
    }.distinct().toList()

    val verses = buildList {
        for ([chapterNo, verseNo] in verseRefs) {
            val vwd = repository.getVerseWithDetails(
                chapterNo,
                verseNo,
                scriptCode,
                arabicEnabled,
            ) ?: continue

            add(QuranVerseWebItem(details = vwd))
        }
    }

    val verseWeb = buildQuranVerseWebAssets(
        QuranVerseWebRequest(
            locale = locale,
            colorScheme = colorScheme,
            repository = repository,
            scriptCode = scriptCode,
            atlasAyahImageCache = atlasAyahImageCache,
            includeOpenInReaderLink = true,
            verses = verses,
        ),
    )

    document = REF_AR_REGEX.replace(document) { matchResult ->
        val chapterNo = matchResult.groupValues[1].toInt()
        val verseNo = matchResult.groupValues[2].toInt()
        verseWeb.verseCardHtmlByRef[chapterNo to verseNo].orEmpty()
    }

    return document.replace("{{EXTRA_HEAD}}", "<style>${verseWeb.css}</style>") to atlasAyahImageCache.toMap()
}
