package com.quranapp.android.learn

import com.quranapp.android.learn.content.practiceSurahs
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchForTest {
    /** A tip is shown only on verses that contain its word, so a word found nowhere would hide the tip. */
    @Test fun everyTipAppearsInItsSurah() {
        val quran = quranWords()
        val lost = practiceSurahs.flatMap { surah ->
            surah.watchFor.flatMap { (_, text) -> ArabicRun.findAll(text.en).map { it.value } }
                .filter { run -> (1..surah.verses).none { wordsInVerse(quran[surah.chapter * 1000 + it].orEmpty(), run) != null } }
                .map { "${surah.chapter}: $it" }
        }
        assertEquals(emptyList<String>(), lost)
    }
}
