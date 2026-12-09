package com.quranapp.android.utils.translation

import com.quranapp.android.utils.importing.ImportException
import com.quranapp.android.utils.importing.ImportFailure
import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationMarkupTest {

    @Test
    fun `valid fn and reference markup is accepted`() {
        val validInputs = listOf(
            """Text with <fn index="1">footnote</fn>.""",
            """Single quoted <fn index='12'>footnote</fn>.""",
            """<reference chapter="2" verses="1-5">Al-Baqarah 1-5</reference>""",
            """<reference chapter="2">Al-Baqarah</reference>""",
            """<reference chapter="2" verses="12,15,18-20"/>""",
            """<reference chapter="112" verses="1"/>""",
            """<reference chapter="2" verses="">Al-Baqarah</reference>""",
        )

        validInputs.forEach { markup ->
            requireValidTranslationMarkup(markup, chapterNo = 2, verseNo = 1, field = "text")
        }
    }

    @Test
    fun `invalid fn index attributes are rejected`() {
        val invalidFnInputs = listOf(
            """<fn>missing index</fn>""",
            """<fn/>""",
            """<fn index="0">zero</fn>""",
            """<fn index="-1">negative</fn>""",
            """<fn index="abc">non-numeric</fn>""",
            """<fn index="">empty</fn>""",
            """<fn index="   ">blank</fn>""",
        )

        invalidFnInputs.forEach { markup ->
            assertInvalidMarkup(markup)
        }
    }

    @Test
    fun `invalid reference chapter and verses attributes are rejected`() {
        val invalidRefInputs = listOf(
            """<reference verses="1-5">missing chapter</reference>""",
            """<reference/>""",
            """<reference chapter="0" verses="1-5">zero chapter</reference>""",
            """<reference chapter="-1" verses="1">negative chapter</reference>""",
            """<reference chapter="abc" verses="1">non-numeric chapter</reference>""",
            """<reference chapter="2" verses="abc">bad verses</reference>""",
            """<reference chapter="2" verses="1-">dangling range</reference>""",
            """<reference chapter="2" verses="1,,2">double comma</reference>""",
            """<reference chapter="2" verses="1-2-3">triple range</reference>""",
        )

        invalidRefInputs.forEach { markup ->
            assertInvalidMarkup(markup)
        }
    }

    private fun assertInvalidMarkup(markup: String) {
        try {
            requireValidTranslationMarkup(markup, chapterNo = 2, verseNo = 1, field = "text")
        } catch (error: ImportException) {
            assertEquals(ImportFailure.INVALID, error.failure)
            return
        }
        throw AssertionError("Expected ImportException(INVALID) for markup: $markup")
    }
}
