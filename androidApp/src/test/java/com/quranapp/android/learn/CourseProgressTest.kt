package com.quranapp.android.learn

import org.junit.Assert.assertEquals
import org.junit.Test

class CourseProgressTest {
    @Test fun gapsGrowAndAMissStartsAgain() {
        var item = nextReview(null, firstTry = true, today = 100)
        assertEquals(ReviewItem(1, 102), item)
        item = nextReview(item, true, 102)
        assertEquals(ReviewItem(2, 106), item)
        assertEquals(ReviewItem(0, 107), nextReview(item, false, 106))
        repeat(9) { item = nextReview(item, true, 200) }
        assertEquals(ReviewItem(5, 235), item)
    }

    /** Colors for a known verse, checked against Quran.com's tagged text for 113:4. */
    @Test fun tajweedColors() {
        val verse = quranWords().getValue(113004)
        val marks = TajweedEngine.mark(verse).map { Triple(it.word, verse[it.word].substring(it.start, it.end).first(), it.hue) }
        assertEquals(1, marks.count { it.third == Hue.IKHFA })
        assertEquals(Triple(0, 'ن', Hue.IKHFA), marks.first { it.third == Hue.IKHFA })
        assertEquals(1, marks.count { it.third == Hue.GHUNNAH })
        assertEquals(Triple(4, 'د', Hue.QALQALAH), marks.single { it.third == Hue.QALQALAH })
    }
}
