package com.quranapp.android.utils.translation

import com.quranapp.android.utils.importing.ImportException
import com.quranapp.android.utils.importing.ImportFailure
import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationMarkupChallengerTest {

    @Test
    fun `nested tags and valid entities match master parity`() {
        val validInputs = listOf(
            """Text with <fn index="1">outer <reference chapter="2" verses="1-5"/> inner</fn>.""",
            """<fn index="1">outer <fn index="2">nested</fn></fn>""",
            """Text with &amp; &lt; &gt; &quot; &apos; &#65; &#x41;.""",
            """Text with <!-- valid comment --> and <![CDATA[<ignored>]]>.""",
            """<fn   index = ' 42 '  >spaced</fn>""",
        )

        validInputs.forEach { markup ->
            requireValidTranslationMarkup(markup, chapterNo = 2, verseNo = 1, field = "text")
        }
    }

    @Test
    fun `unclosed, mismatched, and malformed tags or entities are rejected`() {
        val invalidInputs = listOf(
            """<fn index="1">unclosed""",
            """<reference chapter="2">unclosed""",
            """<fn index="1">mismatched</reference>""",
            """</fn>""",
            """<fn index="1" / >""",
            """<fn index=1>unquoted</fn>""",
            """<fn index="1>unterminated""",
            """<fn index>no value</fn>""",
            """<fn index="a<b">lt in attr</fn>""",
            """<!-- bad -- comment -->""",
            """<b>unsupported</b>""",
            """dangling & ampersand""",
            """unknown &nbsp; entity""",
            """&#0; null codepoint""",
            """&#xD800; surrogate codepoint""",
        )

        invalidInputs.forEach { markup ->
            assertInvalidMarkup(markup)
        }
    }

    @Test
    fun `duplicate attributes are rejected like master XmlPullParser`() {
        val duplicateAttrInputs = listOf(
            """<fn index="bad" index="1">duplicate fn index</fn>""",
            """<fn index="1" index="2">duplicate fn index</fn>""",
            """<reference chapter="0" chapter="2" verses="1"/>""",
            """<reference chapter="2" verses="bad" verses="1-5"/>""",
        )

        duplicateAttrInputs.forEach { markup ->
            assertInvalidMarkup(markup)
        }
    }

    @Test
    fun `missing whitespace between attributes is rejected like master XmlPullParser`() {
        val noSpaceInputs = listOf(
            """<reference chapter="2"verses="1-5"/>""",
            """<reference chapter='2'verses='1-5'/>""",
        )

        noSpaceInputs.forEach { markup ->
            assertInvalidMarkup(markup)
        }
    }

    @Test
    fun `plus sign in numeric XML character reference is rejected like master XmlPullParser`() {
        val signedEntities = listOf(
            """Text &#+65;""",
            """Text &#x+41;""",
        )

        signedEntities.forEach { markup ->
            assertInvalidMarkup(markup)
        }
    }

    @Test
    fun `entity encoded valid attribute values are decoded and accepted like master XmlPullParser`() {
        val validEncodedAttrs = listOf(
            """<fn index="&#49;">footnote</fn>""",
            """<reference chapter="&#50;" verses="1&#45;5"/>""",
        )

        validEncodedAttrs.forEach { markup ->
            requireValidTranslationMarkup(markup, chapterNo = 2, verseNo = 1, field = "text")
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
