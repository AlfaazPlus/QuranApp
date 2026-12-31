package com.quranapp.android.study

import com.quranapp.android.study.StudyCache.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StudyCacheTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun survivesReopeningAndReplacesOldValues() {
        StudyCache(temp.root).apply { put(Kind.ANSWER, "k", "first"); put(Kind.ANSWER, "k", "বা যবর بَ") }
        val again = StudyCache(temp.root)
        assertEquals("বা যবর بَ", again.get(Kind.ANSWER, "k"))
        assertNull("kinds are separate", again.get(Kind.SOURCE, "k"))
        assertEquals(1, again.answers())
        again.clear()
        assertFalse(again.has(Kind.ANSWER, "k"))
    }

    @Test fun removesLeastRecentlyUsedFirst() {
        val cache = StudyCache(temp.root, maxBytes = 25)
        cache.put(Kind.ANSWER, "old", "x".repeat(10))
        cache.put(Kind.ANSWER, "used", "x".repeat(10))
        File(temp.root, "a-old").setLastModified(1_000)
        File(temp.root, "a-used").setLastModified(2_000)
        cache.put(Kind.ANSWER, "new", "x".repeat(10))
        assertFalse(cache.has(Kind.ANSWER, "old"))
        assertTrue(cache.has(Kind.ANSWER, "used") && cache.has(Kind.ANSWER, "new"))
    }

    @Test fun wordingNoiseIsTheSameQuestionButPartsDoNotRunTogether() {
        assertEquals(StudyCache.sameQuestion("What does this mean?"), StudyCache.sameQuestion("  what does   this mean "))
        assertNotEquals(StudyCache.sameQuestion("Who is speaking?"), StudyCache.sameQuestion("Who is listening?"))
        assertNotEquals(StudyCache.key("ab", "c"), StudyCache.key("a", "bc"))
    }
}
