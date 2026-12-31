package com.quranapp.android.learn

import org.junit.Assert.*
import org.junit.Test

class QaidaPathTest {
    @Test fun followsReferenceOrderAndKeepsPriorLessonIds() {
        val units = QaidaPath.units
        assertEquals((1..14).toList(), units.map { it.number })
        val anchor = listOf("shapes-1", "joining-1", "group-1", "marks-1", "marks-3", "spell-6", "marks-6", "marks-4", "spell-7", "marks-5", "stretch-6", "spell-12", "reading-2", "kalima-1")
        anchor.forEachIndexed { index, id -> assertEquals(index + 1, QaidaPath.unitFor(id)?.number) }
        val ids = (QaidaPath.lessons + QaidaPath.extras.flatMap { it.lessons }).map { it.id }
        assertEquals(Course.lessons.size, ids.size)
        assertEquals(Course.lessons.map { it.id }.toSet(), ids.toSet())
        assertTrue(units.all { it.reading.isNotEmpty() })
    }

    @Test fun quizRoundsHaveFiveDistinctQuestionsInTheSupportedUnits() {
        val quizUnits = QaidaPath.units.filter { it.hasQuiz }
        assertEquals((1..8).toList() + 10, quizUnits.map { it.number })
        quizUnits.forEach { assertEquals("Lesson ${it.number}", 5, it.quiz().distinct().size) }
    }
}
