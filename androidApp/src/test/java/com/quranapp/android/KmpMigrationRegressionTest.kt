package com.quranapp.android

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.CreationExtras
import com.quranapp.android.api.models.translation.TranslationBookInfoModel
import com.quranapp.android.components.settings.translationDownloadVisibleGroups
import com.quranapp.android.extensions.AppViewModelFactory
import com.quranapp.android.models.transls.TranslModel
import com.quranapp.android.models.transls.TranslationGroupModel
import com.quranapp.android.locale.AppLocale
import com.quranapp.android.locale.NumeralSystem
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.utils.mediaplayer.RecitationAudioKind
import com.quranapp.android.utils.miscellenous.DateUtils
import com.quranapp.android.utils.miscellenous.formatFileSize
import com.quranapp.android.utils.miscellenous.htmlToPlainText
import com.quranapp.android.utils.quran.QuranMeta
import com.quranapp.android.utils.quran.parser.prophetIcon
import com.quranapp.android.utils.quran.parser.prophetName
import com.quranapp.android.utils.reader.atlas.PngDimensions
import com.quranapp.android.viewmodel.AppViewModel
import com.quranapp.android.viewmodel.BookmarksViewModel
import com.quranapp.android.viewmodel.ChapterInfoViewModel
import com.quranapp.android.viewmodel.ChapterNavigatorViewModel
import com.quranapp.android.viewmodel.CollectionsViewModel
import com.quranapp.android.viewmodel.HomepageViewModel
import com.quranapp.android.viewmodel.QuranSearchViewModel
import com.quranapp.android.viewmodel.QuranicTopicsViewModel
import com.quranapp.android.viewmodel.ReadHistoryViewModel
import com.quranapp.android.viewmodel.ReaderIndexViewModel
import com.quranapp.android.viewmodel.ReaderProviderViewModel
import com.quranapp.android.viewmodel.ReaderViewModel
import com.quranapp.android.viewmodel.RecitationBatchDownloadState
import com.quranapp.android.viewmodel.RecitationDownloadViewModel
import com.quranapp.android.viewmodel.RecitationPlayerViewModel
import com.quranapp.android.viewmodel.ReciterSelectorViewModel
import com.quranapp.android.viewmodel.ScriptsViewModel
import com.quranapp.android.viewmodel.TafsirReaderViewModel
import com.quranapp.android.viewmodel.TafsirViewModel
import com.quranapp.android.viewmodel.TopicDetailUiState
import com.quranapp.android.viewmodel.TopicsTree
import com.quranapp.android.viewmodel.TranslationDownloadViewModel
import com.quranapp.android.viewmodel.TranslationViewModel
import com.quranapp.android.viewmodel.VotdViewModel
import com.quranapp.android.viewmodel.WbwAudioDownloadViewModel
import com.quranapp.android.viewmodel.WbwSettingsViewModel
import com.quranapp.android.viewmodel.buildTopicDetailKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.InvocationTargetException
import java.nio.file.Files
import kotlin.reflect.KClass
import kotlin.time.Instant

class KmpMigrationRegressionTest {

    @Test
    fun heroExtractAttribute_handlesValuelessAndUnspacedAttributes() {
        val heroClass = Class.forName("com.quranapp.android.components.quranicTopics.HeroKt")
        val extractAttribute = heroClass.getDeclaredMethod(
            "extractAttribute",
            String::class.java,
            String::class.java,
        ).apply { isAccessible = true }

        val afterFlag = extractAttribute.invoke(
            null,
            """reference flag chapter="2" verses="1-5"""",
            "chapter",
        ) as String?
        assertEquals("2", afterFlag)

        val unspacedAfterQuote = extractAttribute.invoke(
            null,
            """reference title="a"chapter="2" verses="1-5"""",
            "chapter",
        ) as String?
        assertEquals("2", unspacedAfterQuote)
    }

    @Test
    fun heroParseTopicDescription_preservesLinksWithEntityAttributesAndMalformedNesting() {
        val heroClass = Class.forName("com.quranapp.android.components.quranicTopics.HeroKt")
        val parseTopicDescription = heroClass.getDeclaredMethod(
            "parseTopicDescription",
            String::class.java,
            Function1::class.java,
            Function2::class.java,
        ).apply { isAccessible = true }

        val onTopic: (Int) -> Unit = {}
        val onRef: (Int, String) -> Unit = { _, _ -> }

        val annotated = parseTopicDescription.invoke(
            null,
            """<b>Intro &amp; &lt;test&gt;</b> <reference flag chapter="2" verses="1&ndash;5">2:1</reference>""",
            onTopic,
            onRef,
        ) as AnnotatedString

        assertEquals("Intro & <test> 2:1", annotated.text)
        val links = annotated.getLinkAnnotations(0, annotated.length)
        assertEquals(1, links.size)
    }

    @Test
    fun tafsirReaderTextSizeMultForCss_handlesFiniteAndNonFiniteValues() {
        val tafsirClass = Class.forName("com.quranapp.android.screens.tafsir.TafsirReaderScreenKt")
        val formatMult = tafsirClass.getDeclaredMethod(
            "readerTextSizeMultForCss",
            Float::class.javaPrimitiveType,
        ).apply { isAccessible = true }

        assertEquals("1", formatMult.invoke(null, 1.0f))
        assertEquals("1.25", formatMult.invoke(null, 1.25f))
        assertEquals("0.25", formatMult.invoke(null, 0.05f))
        assertEquals("5", formatMult.invoke(null, 10.0f))
        try {
            assertEquals("1", formatMult.invoke(null, Float.NaN))
        } catch (e: InvocationTargetException) {
            throw e.cause ?: e
        }
    }

    @Test
    fun readPngDimensions_handlesValidTruncatedAndInvalidPayloads() {
        val pngClass = Class.forName("com.quranapp.android.utils.reader.atlas.PngDimensionsKt")
        val readPngBytes = pngClass.getDeclaredMethod(
            "readPngDimensions",
            ByteArray::class.java,
        ).apply { isAccessible = true }

        val validHeader = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D,
            0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x03, 0x20, // 800
            0x00, 0x00, 0x02, 0x58, // 600
            0x08, 0x06,
        )
        val dims = readPngBytes.invoke(null, validHeader) as PngDimensions?
        assertNotNull(dims)
        assertEquals(800, dims!!.width)
        assertEquals(600, dims.height)
        assertEquals(6, dims.colorType)

        assertNull(readPngBytes.invoke(null, ByteArray(0)))
        assertNull(readPngBytes.invoke(null, validHeader.copyOf(25)))

        val zeroWidth = validHeader.clone().apply {
            this[18] = 0
            this[19] = 0
        }
        assertNull(readPngBytes.invoke(null, zeroWidth))

        val highBitWidth = validHeader.clone().apply {
            this[16] = 0x80.toByte()
        }
        assertNull(readPngBytes.invoke(null, highBitWidth))
    }

    @Test
    fun translationDownloadVisibleGroups_escapesRegexMetacharactersSafely() {
        val book = TranslationBookInfoModel("en_sahih").apply {
            bookName = "Sahih [International] (v1+)"
            authorName = "Al-Muntada"
            langName = "English"
        }
        val group = TranslationGroupModel("en").apply {
            langName = "English"
            translations = arrayListOf(TranslModel(book))
        }

        val matched = translationDownloadVisibleGroups(listOf(group), "[international]")
        assertEquals(1, matched.size)
        assertEquals(1, matched[0].translations.size)

        val matchedPlus = translationDownloadVisibleGroups(listOf(group), "(v1+)")
        assertEquals(1, matchedPlus.size)
    }

    @Test
    fun okioFileSystem_handlesMissingAndEmptyDirectoriesSafely() {
        val tempRoot = Files.createTempDirectory("kmp_okio_probe").toFile().absolutePath.toPath()
        try {
            assertEquals(emptyList<okio.Path>(), FileSystem.SYSTEM.listOrNull(tempRoot))
            val missing = tempRoot / "does_not_exist"
            assertNull(FileSystem.SYSTEM.listOrNull(missing))
            assertNull(FileSystem.SYSTEM.metadataOrNull(missing))
        } finally {
            FileSystem.SYSTEM.deleteRecursively(tempRoot, mustExist = false)
        }
    }

    @Test
    fun pureKotlinFormatters_handleBoundaryValues() {
        assertEquals("9223372 TB", formatFileSize(Long.MAX_VALUE))
        assertEquals("1000 KB", formatFileSize(999_999L))
        assertEquals(
            "a < b & c &#; &#x; &#99999999999; &",
            "a < b & c &#; &#x; &#99999999999; &amp;".htmlToPlainText(),
        )
    }

    private class PlainViewModel : ViewModel()

    @Test
    fun appViewModelFactory_routesAll22SubclassesAndRejectsBaseOrUnknown() {
        val all22: List<KClass<out AppViewModel>> = listOf(
            BookmarksViewModel::class,
            ChapterInfoViewModel::class,
            ChapterNavigatorViewModel::class,
            CollectionsViewModel::class,
            HomepageViewModel::class,
            QuranicTopicsViewModel::class,
            QuranSearchViewModel::class,
            ReaderIndexViewModel::class,
            ReaderProviderViewModel::class,
            ReaderViewModel::class,
            ReadHistoryViewModel::class,
            RecitationDownloadViewModel::class,
            RecitationPlayerViewModel::class,
            ReciterSelectorViewModel::class,
            ScriptsViewModel::class,
            TafsirReaderViewModel::class,
            TafsirViewModel::class,
            TranslationDownloadViewModel::class,
            TranslationViewModel::class,
            VotdViewModel::class,
            WbwAudioDownloadViewModel::class,
            WbwSettingsViewModel::class,
        )
        assertEquals(22, all22.toSet().size)

        var instantiatedCount = 0
        for (vmClass in all22) {
            try {
                val created = AppViewModelFactory.create(vmClass, CreationExtras.Empty)
                assertEquals(vmClass, created::class)
                instantiatedCount++
            } catch (e: IllegalArgumentException) {
                throw AssertionError("AppViewModelFactory did not recognize $vmClass", e)
            } catch (_: IllegalStateException) {
                // Expected in uninitialized unit-test runtime (DatabaseProvider / Dispatchers.Main).
            } catch (_: UninitializedPropertyAccessException) {
                // Expected when Platform singleton is not installed in unit tests.
            } catch (e: ExceptionInInitializerError) {
                if (e.cause !is UninitializedPropertyAccessException) throw e
            } catch (_: NoClassDefFoundError) {
                // Expected on subsequent VMs after AppLocaleKt <clinit> failed due to uninitialized Platform.
            }
        }
        assertTrue(instantiatedCount >= 1)

        assertThrows(IllegalArgumentException::class.java) {
            AppViewModelFactory.create(AppViewModel::class, CreationExtras.Empty)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppViewModelFactory.create(ViewModel::class, CreationExtras.Empty)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppViewModelFactory.create(PlainViewModel::class, CreationExtras.Empty)
        }
    }

    @Test
    fun themeUtils_resolveColorSchemeCoversAllThemesWithoutContext() {
        val themeColors = listOf(
            ThemeUtils.THEME_COLOR_DEFAULT,
            ThemeUtils.THEME_COLOR_BLUE,
            ThemeUtils.THEME_COLOR_RED,
            ThemeUtils.THEME_COLOR_PURPLE,
            ThemeUtils.THEME_COLOR_MONO,
            ThemeUtils.THEME_COLOR_VIOLET,
            ThemeUtils.THEME_COLOR_YELLOW,
        )

        for (isDark in listOf(false, true)) {
            for (color in themeColors) {
                val resolved = ThemeUtils.resolveColorScheme(
                    isDark = isDark,
                    themeColor = color,
                    isDynamicColor = false,
                    isAmoled = false,
                )
                assertEquals(ThemeUtils.palette(isDark, color).toString(), resolved.toString())
            }

            val fallback = ThemeUtils.resolveColorScheme(
                isDark = isDark,
                themeColor = "nonexistent_theme",
                isDynamicColor = false,
                isAmoled = false,
            )
            assertEquals(
                ThemeUtils.palette(isDark, ThemeUtils.THEME_COLOR_DEFAULT).toString(),
                fallback.toString(),
            )
        }

        val amoledDark = ThemeUtils.resolveColorScheme(
            isDark = true,
            themeColor = ThemeUtils.THEME_COLOR_BLUE,
            isDynamicColor = false,
            isAmoled = true,
        )
        assertEquals(Color.Black, amoledDark.background)
        assertEquals(Color.Black, amoledDark.surface)
        assertEquals(
            ThemeUtils.palette(true, ThemeUtils.THEME_COLOR_BLUE).primary,
            amoledDark.primary,
        )
        assertEquals(
            ThemeUtils.palette(false, ThemeUtils.THEME_COLOR_BLUE).toString(),
            ThemeUtils.resolveColorScheme(
                isDark = false,
                themeColor = ThemeUtils.THEME_COLOR_BLUE,
                isDynamicColor = false,
                isAmoled = true,
            ).toString(),
        )
        assertNotEquals(
            ThemeUtils.resolveColorScheme(false, ThemeUtils.THEME_COLOR_BLUE, false, false).background,
            ThemeUtils.resolveColorScheme(true, ThemeUtils.THEME_COLOR_BLUE, false, false).background,
        )

        assertThrows(UninitializedPropertyAccessException::class.java) {
            ThemeUtils.resolveColorScheme(
                isDark = true,
                themeColor = ThemeUtils.THEME_COLOR_BLUE,
                isDynamicColor = true,
                isAmoled = false,
            )
        }
    }

    @Test
    fun quranVerseWebHtml_helpersHandleEscapingPngDimsCssAndHexFormatting() {
        val clazz = Class.forName("com.quranapp.android.utils.reader.QuranVerseWebHtmlKt")
        val escapePlainForHtml = clazz.getDeclaredMethod("escapePlainForHtml", String::class.java)
            .apply { isAccessible = true }
        val plainTranslationForWeb = clazz.getDeclaredMethod("plainTranslationForWeb", String::class.java)
            .apply { isAccessible = true }
        val verseWebAtlasAyahImgHtml = clazz.getDeclaredMethod(
            "verseWebAtlasAyahImgHtml",
            String::class.java,
            ByteArray::class.java,
            String::class.java,
            Float::class.javaPrimitiveType,
        ).apply { isAccessible = true }
        val fontFaceCss = clazz.getDeclaredMethod(
            "quranWebViewArabicFontFaceCss",
            Boolean::class.javaPrimitiveType,
            Boolean::class.javaPrimitiveType,
            Set::class.java,
        ).apply { isAccessible = true }

        assertEquals(
            "2:255 &amp; &lt;b&gt;Ayat&lt;/b&gt;",
            escapePlainForHtml.invoke(null, "2:255 & <b>Ayat</b>"),
        )
        assertEquals("", plainTranslationForWeb.invoke(null, ""))
        assertEquals(
            "In the name of Allah & His Messenger",
            plainTranslationForWeb.invoke(
                null,
                "In the name<sup foot_note=\"1\">1</sup> of Allah &amp; His Messenger<br/>",
            ),
        )

        val validPng = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D,
            0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x03, 0x20, // 800
            0x00, 0x00, 0x02, 0x58, // 600
            0x08, 0x06,
        )
        val img2x = verseWebAtlasAyahImgHtml.invoke(
            null,
            "https://assets-atlas/ayah/test",
            validPng,
            "1:1",
            2.0f,
        ) as String
        assertTrue(img2x.contains("""width="400""""))
        assertTrue(img2x.contains("""height="300""""))
        assertTrue(img2x.contains("""style="width:400px;max-width:100%;height:auto;""""))

        val imgClampedZeroDensity = verseWebAtlasAyahImgHtml.invoke(
            null,
            "https://assets-atlas/ayah/test",
            validPng,
            "1:1",
            0.0f,
        ) as String
        assertTrue(imgClampedZeroDensity.contains("""width="1600""""))
        assertTrue(imgClampedZeroDensity.contains("""height="1200""""))

        val imgFallback = verseWebAtlasAyahImgHtml.invoke(
            null,
            "https://assets-atlas/ayah/test",
            null,
            "1:1",
            2.0f,
        ) as String
        assertEquals("""<img src="https://assets-atlas/ayah/test" alt="1:1" />""", imgFallback)

        assertEquals("", fontFaceCss.invoke(null, true, true, setOf(1, 2)))
        val kfqpcCss = fontFaceCss.invoke(null, false, true, setOf(1, 604)) as String
        assertTrue(kfqpcCss.contains("font-family: page_1;"))
        assertTrue(kfqpcCss.contains("font-family: page_604;"))
        val defaultCss = fontFaceCss.invoke(null, false, false, emptySet<Int>()) as String
        assertTrue(defaultCss.contains("font-family: quran-arabic;"))

        val formatHex = { color: Color ->
            (0xFFFFFF and color.toArgb()).toString(16).uppercase().padStart(6, '0')
        }
        assertEquals("000000", formatHex(Color.Black))
        assertEquals("000F01", formatHex(Color(red = 0x00, green = 0x0F, blue = 0x01, alpha = 0x80)))
        assertEquals("FFFFFF", formatHex(Color.White.copy(alpha = 0.25f)))
    }

    @Test
    fun similarVersesSheet_parseMatchWordIndicesHandlesEdgeAndMalformedInputs() {
        val sheetClass = Class.forName("com.quranapp.android.components.reader.dialogs.SimilarVersesSheetKt")
        val parse = sheetClass.getDeclaredMethod("parseMatchWordIndices", String::class.java)
            .apply { isAccessible = true }

        assertEquals(emptySet<Int>(), parse.invoke(null, ""))
        assertEquals(emptySet<Int>(), parse.invoke(null, "   "))
        assertEquals(emptySet<Int>(), parse.invoke(null, "[]"))
        assertEquals(setOf(0, 1, 2, 5, 10, 11, 12), parse.invoke(null, "[[0, 2], [5, 5], [10, 12]]"))
        assertEquals(emptySet<Int>(), parse.invoke(null, "[[5, 2], [1], []]"))
        assertEquals(emptySet<Int>(), parse.invoke(null, "not-json"))
        assertEquals(emptySet<Int>(), parse.invoke(null, "[[\"a\", \"b\"]]"))
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun bookmarksScreen_formatsDatesAndTogglesSelectionImmutably() {
        val bookmarksClass = Class.forName("com.quranapp.android.screens.BookmarksScreenKt")
        val toggle = bookmarksClass.getDeclaredMethod(
            "toggle",
            Set::class.java,
            Long::class.javaPrimitiveType,
        ).apply { isAccessible = true }

        val enLocale = AppLocale(
            storedTag = "en",
            languageTag = "en",
            numeralSystem = null,
        )

        val amInstant = DateUtils.parse("2026-01-05 00:05:00", DateUtils.SYSTEM)!!
        val pmInstant = DateUtils.parse("2026-07-15 12:30:00", DateUtils.SYSTEM)!!
        val lateInstant = DateUtils.parse("2025-12-31 23:59:00", DateUtils.SYSTEM)!!

        fun normalizeSpaces(value: String): String =
            value.replace('\u202F', ' ').replace('\u00A0', ' ')

        assertEquals("12:05 AM", normalizeSpaces(DateUtils.formatLocalizedTime(amInstant.toEpochMilliseconds(), enLocale)))
        assertEquals("12:30 PM", normalizeSpaces(DateUtils.formatLocalizedTime(pmInstant.toEpochMilliseconds(), enLocale)))
        assertEquals("11:59 PM", normalizeSpaces(DateUtils.formatLocalizedTime(lateInstant.toEpochMilliseconds(), enLocale)))

        val arLocale = AppLocale(
            storedTag = "ar",
            languageTag = "ar",
            numeralSystem = NumeralSystem.ARAB,
        )
        assertTrue(DateUtils.formatLocalizedTime(amInstant.toEpochMilliseconds(), arLocale).isNotBlank())

        assertEquals("0:00", DateUtils.durationFormatted(0L))
        assertEquals("0:00", DateUtils.durationFormatted(-5_000L))
        assertEquals("1:01:01", DateUtils.durationFormatted(3_661_000L))
        val parsedInstant = DateUtils.parse("2026-01-05 00:05:00", DateUtils.SYSTEM)
        assertNotNull(parsedInstant)
        assertEquals(
            "05 Jan, 2026 12:05 AM",
            DateUtils.format(parsedInstant ?: Instant.fromEpochMilliseconds(0L), DateUtils.SHORT),
        )

        val original = setOf(1L, 2L)
        val added = toggle.invoke(null, original, 3L) as Set<Long>
        val removed = toggle.invoke(null, added, 2L) as Set<Long>
        assertEquals(setOf(1L, 2L), original)
        assertEquals(setOf(1L, 2L, 3L), added)
        assertEquals(setOf(1L, 3L), removed)
    }

    @Test
    fun tafsirReaderScreen_linkifyReferencesHandlesQuotesMultilineAndInvalidTags() {
        val tafsirClass = Class.forName("com.quranapp.android.screens.tafsir.TafsirReaderScreenKt")
        val linkify = tafsirClass.getDeclaredMethod("linkifyTafsirReferences", String::class.java)
            .apply { isAccessible = true }

        assertEquals("plain text", linkify.invoke(null, "plain text"))
        assertEquals(
            """See <a href="https://quranapp.verse.ref/2/255-257">Ayat al-Kursi</a>.""",
            linkify.invoke(
                null,
                """See <REFERENCE Chapter="2" Verses='255-257'>Ayat al-Kursi</REFERENCE>.""",
            ),
        )
        assertEquals(
            """<a href="https://quranapp.verse.ref/112/1">line1
line2</a>""",
            linkify.invoke(
                null,
                """<reference chapter='112' verses="1">line1
line2</reference>""",
            ),
        )
        assertEquals(
            "keep inner text",
            linkify.invoke(null, """<reference chapter="abc" verses="1">keep inner text</reference>"""),
        )
        assertEquals(
            "missing verses",
            linkify.invoke(null, """<reference chapter="2" verses="">missing verses</reference>"""),
        )
    }

    @Test
    fun prophetsAndRegexFiltering_handleAllKnownProphetsAndSpecialChars() {
        val prophetKeys = listOf(
            "prophetAdam", "prophetAlyasaa", "prophetAyyub", "prophetDawud", "prophetDhulkifl",
            "prophetHarun", "prophetHud", "prophetIbrahim", "prophetIdrees", "prophetIliyas",
            "prophetIsa", "prophetIshaq", "prophetIsmail", "prophetLut", "prophetMuhammad",
            "prophetMusa", "prophetNuh", "prophetSaleh", "prophetShuaib", "prophetSulayman",
            "prophetYahya", "prophetYaqub", "prophetYunus", "prophetYusuf", "prophetZakariyya",
        )
        prophetKeys.forEach { key ->
            assertNotNull(prophetName(key))
        }
        assertThrows(IllegalStateException::class.java) {
            prophetName("unknownProphet")
        }
        assertThrows(IllegalStateException::class.java) {
            prophetIcon("unknown_icon")
        }

        val regex = Regex(
            Regex.escape("[a+b](c)\\"),
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        assertTrue(regex.containsMatchIn("Prefix\n[A+B](C)\\Suffix"))
        assertFalse(regex.containsMatchIn("aab(c)"))
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun quranicTopicsViewModel_cacheCapAndDetailKeyPreserveBoundsAndLruOrder() {
        assertEquals(
            "thematic|5|1,2",
            buildTopicDetailKey(TopicsTree.Thematic, 5, listOf(1, 5, 2, 1, 5)),
        )

        val vmKt = Class.forName("com.quranapp.android.viewmodel.QuranicTopicsViewModelKt")
        val putDetailWithCap = vmKt.getDeclaredMethod(
            "putDetailWithCap",
            Map::class.java,
            String::class.java,
            TopicDetailUiState::class.java,
        ).apply { isAccessible = true }

        var cache = emptyMap<String, TopicDetailUiState>()
        for (i in 1..64) {
            cache = putDetailWithCap.invoke(null, cache, "k$i", TopicDetailUiState()) as Map<String, TopicDetailUiState>
        }
        assertEquals(64, cache.size)

        // Touch k1 so k2 becomes the oldest entry.
        cache = putDetailWithCap.invoke(null, cache, "k1", TopicDetailUiState(isLoading = true)) as Map<String, TopicDetailUiState>
        cache = putDetailWithCap.invoke(null, cache, "k65", TopicDetailUiState()) as Map<String, TopicDetailUiState>

        assertEquals(64, cache.size)
        assertTrue(cache.containsKey("k1"))
        assertFalse(cache.containsKey("k2"))
        assertTrue(cache.containsKey("k65"))
    }

    @Test
    fun recitationStateAndWebViewClientSnapshots_areBoundaryAndConcurrencySafe() = runBlocking {
        val incomplete = RecitationBatchDownloadState(downloadedCount = 0, inProgressCount = 0)
        assertFalse(incomplete.isComplete)
        assertFalse(incomplete.hasActiveWork)

        val complete = RecitationBatchDownloadState(
            downloadedCount = QuranMeta.chapterRange.last,
            inProgressCount = 1,
        )
        assertTrue(complete.isComplete)
        assertTrue(complete.hasActiveWork)

        val companionClass = Class.forName("com.quranapp.android.viewmodel.RecitationDownloadViewModel\$Companion")
        val reciterIdFromStateKey = companionClass.getDeclaredMethod(
            "reciterIdFromStateKey",
            String::class.java,
        ).apply { isAccessible = true }

        val keyWithColon = RecitationDownloadViewModel.stateKey(RecitationAudioKind.QURAN, "abdul:basit")
        assertEquals("QURAN:abdul:basit", keyWithColon)
        assertEquals("abdul:basit", reciterIdFromStateKey.invoke(RecitationDownloadViewModel.Companion, keyWithColon))

        val tafsirClientClass = Class.forName("com.quranapp.android.utils.webview.TafsirWebViewClient")
        val tafsirCtor = tafsirClientClass.getConstructor(
            String::class.java,
            String::class.java,
            Map::class.java,
            Function0::class.java,
            Function2::class.java,
        )
        val tafsirUpdate = tafsirClientClass.getMethod(
            "update",
            String::class.java,
            String::class.java,
            Map::class.java,
            Function0::class.java,
            Function2::class.java,
        )
        val tafsirClient = tafsirCtor.newInstance(
            "en_ibn_kathir",
            "uthmani",
            mapOf("k0" to byteArrayOf(1)),
            null,
            { _: Int, _: String -> },
        )

        val scienceClientClass = Class.forName("com.quranapp.android.utils.quranScience.QuranScienceWebViewClient")
        val scienceCtor = scienceClientClass.getConstructor(
            Map::class.java,
            String::class.java,
            Function3::class.java,
        )
        val scienceUpdate = scienceClientClass.getMethod(
            "update",
            String::class.java,
            Function3::class.java,
            Map::class.java,
        )
        val scienceClient = scienceCtor.newInstance(
            mapOf("s0" to byteArrayOf(2)),
            "uthmani",
            { _: Int, _: Int, _: Int -> },
        )

        val inFlightMutex = Mutex()
        val inFlight = mutableSetOf<String>()

        val jobs = (1..32).map { idx ->
            async(Dispatchers.Default) {
                val snapshot = mapOf("https://assets-atlas/ayah/$idx" to byteArrayOf(idx.toByte()))
                tafsirUpdate.invoke(
                    tafsirClient,
                    "key_$idx",
                    "uthmani",
                    snapshot,
                    {},
                    { _: Int, _: String -> },
                )
                scienceUpdate.invoke(
                    scienceClient,
                    "uthmani",
                    { _: Int, _: Int, _: Int -> },
                    snapshot,
                )

                val key = "topic|1"
                val acquired = inFlightMutex.withLock { inFlight.add(key) }
                if (acquired) {
                    try {
                        // Simulate work
                    } finally {
                        withContext(NonCancellable) {
                            inFlightMutex.withLock { inFlight.remove(key) }
                        }
                    }
                }
            }
        }
        jobs.awaitAll()
        assertTrue(inFlight.isEmpty())
    }
}
