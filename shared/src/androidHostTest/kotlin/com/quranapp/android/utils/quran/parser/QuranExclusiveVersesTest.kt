package com.quranapp.android.utils.quran.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuranExclusiveVersesTest {

    @Test
    fun `resolveValues returns null description when omitted or empty in json object entries`() {
        val localeValues = Json.parseToJsonElement(
            """
            {
              "1": { "title": "Omitted description" },
              "2": { "title": "Empty description", "description": "" },
              "3": { "title": "Present description", "description": "Details here" },
              "4": "String entry title"
            }
            """.trimIndent(),
        ).jsonObject

        val fallbackValues = Json.parseToJsonElement(
            """
            {
              "5": { "title": "Fallback omitted" },
              "6": { "title": "Fallback empty", "description": "" }
            }
            """.trimIndent(),
        ).jsonObject

        val omitted = invokeResolveValues("1", localeValues, fallbackValues)
        assertEquals("Omitted description", omitted.first)
        assertNull(omitted.second)

        val empty = invokeResolveValues("2", localeValues, fallbackValues)
        assertEquals("Empty description", empty.first)
        assertNull(empty.second)

        val present = invokeResolveValues("3", localeValues, fallbackValues)
        assertEquals("Present description", present.first)
        assertEquals("Details here", present.second)

        val stringEntry = invokeResolveValues("4", localeValues, fallbackValues)
        assertEquals("String entry title", stringEntry.first)
        assertNull(stringEntry.second)

        val fallbackOmitted = invokeResolveValues("5", localeValues, fallbackValues)
        assertEquals("Fallback omitted", fallbackOmitted.first)
        assertNull(fallbackOmitted.second)

        val fallbackEmpty = invokeResolveValues("6", localeValues, fallbackValues)
        assertEquals("Fallback empty", fallbackEmpty.first)
        assertNull(fallbackEmpty.second)
    }

    @Suppress("UNCHECKED_CAST")
    private fun invokeResolveValues(
        key: String,
        localeValues: JsonObject,
        fallbackValues: JsonObject,
    ): Pair<String, String?> {
        val method = QuranExclusiveVerses::class.java.getDeclaredMethod(
            "resolveValues",
            String::class.java,
            JsonObject::class.java,
            JsonObject::class.java,
        ).apply { isAccessible = true }

        return method.invoke(
            QuranExclusiveVerses,
            key,
            localeValues,
            fallbackValues,
        ) as Pair<String, String?>
    }
}
