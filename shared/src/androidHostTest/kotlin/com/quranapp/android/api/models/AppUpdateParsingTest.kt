package com.quranapp.android.api.models

import com.quranapp.android.api.JsonHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppUpdateParsingTest {

    @Test
    fun decodesLegacyV1AppUpdates() {
        val json = """
            [
              {"version": 100, "updatePriority": 2},
              {"version": 105, "updatePriority": 4}
            ]
        """.trimIndent()

        val updates = JsonHelper.json.decodeFromString<List<AppUpdate>>(json)
        assertEquals(2, updates.size)
        assertEquals(100L, updates[0].version)
        assertEquals(2, updates[0].priority)
        assertNull(updates[0].versionName)
        assertNull(updates[0].updateNotes)
    }

    @Test
    fun decodesV2AppUpdatesWithMarkdownNotes() {
        val json = """
            [
              {
                "version": 120,
                "version_name": "3.5.0",
                "update_priority": 4,
                "update_notes": "## Highlights\n- **Smoother** scroll"
              },
              {
                "version": 115,
                "version_name": "3.4.2",
                "update_priority": 2,
                "update_notes": "- Bug fixes"
              }
            ]
        """.trimIndent()

        val updates = JsonHelper.json.decodeFromString<List<AppUpdate>>(json)
            .filter { it.version > 110L }
            .sortedByDescending { it.version }

        assertEquals(2, updates.size)
        assertEquals("3.5.0", updates[0].versionName)
        assertEquals("## Highlights\n- **Smoother** scroll", updates[0].updateNotes)
        assertEquals("3.4.2", updates[1].versionName)
    }
}
