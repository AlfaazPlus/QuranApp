package com.quranapp.android

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.CreationExtras
import com.quranapp.android.extensions.AppViewModelFactory
import com.quranapp.android.models.AppLogModel
import com.quranapp.android.utils.miscellenous.formatFileSize
import com.quranapp.android.utils.miscellenous.htmlToPlainText
import com.quranapp.android.utils.reader.atlas.PngDimensions
import com.quranapp.android.viewmodel.ScriptsViewModel
import com.quranapp.android.viewmodel.TopicsTree
import okio.Path.Companion.toPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class KmpMigrationUnitTest {

    private class UnknownViewModel : ViewModel()

    @Test
    fun formatFileSize_handlesZeroNegativeAndBytes() {
        assertEquals("0 B", formatFileSize(0L))
        assertEquals("0 B", formatFileSize(-1L))
        assertEquals("0 B", formatFileSize(Long.MIN_VALUE))
        assertEquals("1 B", formatFileSize(1L))
        assertEquals("512 B", formatFileSize(512L))
        assertEquals("999 B", formatFileSize(999L))
    }

    @Test
    fun formatFileSize_formatsKilobytesMegabytesGigabytesAndTerabytes() {
        assertEquals("1 KB", formatFileSize(1_000L))
        assertEquals("1.5 KB", formatFileSize(1_500L))
        assertEquals("1 KB", formatFileSize(1_050L))
        assertEquals("1.1 KB", formatFileSize(1_051L))
        assertEquals("1.9 KB", formatFileSize(1_949L))
        assertEquals("2 KB", formatFileSize(1_950L))

        assertEquals("1 MB", formatFileSize(1_000_000L))
        assertEquals("2.3 MB", formatFileSize(2_340_000L))

        assertEquals("1 GB", formatFileSize(1_000_000_000L))
        assertEquals("3.2 GB", formatFileSize(3_200_000_000L))

        assertEquals("1 TB", formatFileSize(1_000_000_000_000L))
    }

    @Test
    fun htmlToPlainText_handlesBreaksParagraphsAndNestedTags() {
        assertEquals("", "".htmlToPlainText())
        assertEquals("plain text", "plain text".htmlToPlainText())
        assertEquals("line1\nline2\nline3\nline4", "line1<br>line2<br/>line3<br />line4".htmlToPlainText())
        assertEquals("First\nSecond\n", "<p>First</p><p>Second</p>".htmlToPlainText())
        assertEquals("Header\nOne\nTwo\n", "<div>Header</div><ul><li>One</li><li>Two</li></ul>".htmlToPlainText())
        assertEquals("BoldItalic", "<b><i>Bold<span>Italic</span></i></b>".htmlToPlainText())
        assertEquals("Break\nAttr", "Break<BR class=\"x\">Attr".htmlToPlainText())
    }

    @Test
    fun htmlToPlainText_decodesNamedAndNumericEntities() {
        val input = "&amp; &lt; &gt; &quot; &apos; &nbsp; &ndash; &mdash; &hellip; &#39; &#x27; &#X3C;"
        assertEquals("& < > \" ' \u00A0 – — … ' ' <", input.htmlToPlainText())
    }

    @Test
    fun htmlToPlainText_preservesWhitespaceAndMalformedSequences() {
        assertEquals("  spaced   text  ", "  spaced   text  ".htmlToPlainText())
        assertEquals(
            "a < b & c &unknown; &toolongentityname; &#9999999;",
            "a < b & c &unknown; &toolongentityname; &#9999999;".htmlToPlainText(),
        )
    }

    @Test
    fun appViewModelFactory_createsKnownViewModelAndRejectsUnknown() {
        val vm = AppViewModelFactory.create(ScriptsViewModel::class, CreationExtras.Empty)
        assertTrue(vm.uiState.value.scripts.isNotEmpty())
        assertTrue(vm.uiState.value.downloadStates.isEmpty())

        assertThrows(IllegalArgumentException::class.java) {
            AppViewModelFactory.create(UnknownViewModel::class, CreationExtras.Empty)
        }
    }

    @Test
    fun kmpModels_andEnumsWorkWithoutAndroidRuntime() {
        assertEquals(TopicsTree.Ontology, TopicsTree.fromRouteName("ontology"))
        assertEquals(TopicsTree.Thematic, TopicsTree.fromRouteName("thematic"))
        assertEquals(TopicsTree.Ontology, TopicsTree.fromRouteName(null))
        assertEquals(TopicsTree.Ontology, TopicsTree.fromRouteName("invalid"))

        val dims = PngDimensions(width = 100_000, height = 50_000, colorType = 6)
        assertEquals(5_000_000_000L, dims.pixels)

        val log = AppLogModel(
            datetime = "2026-12-06",
            place = "Reader",
            file = "/tmp/app.log".toPath(),
            log = "full",
            logShort = "short",
        )
        assertEquals("app.log", log.file.name)
    }
}
