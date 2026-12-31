package com.quranapp.android.learn

import com.quranapp.android.learn.content.grammarStage
import com.quranapp.android.learn.content.joinedGroupLessons
import com.quranapp.android.learn.content.kalimaStage
import com.quranapp.android.learn.content.lettersStages
import com.quranapp.android.learn.content.pairLesson
import com.quranapp.android.learn.content.qaidaStage
import com.quranapp.android.learn.content.readingStage
import com.quranapp.android.learn.content.runningTashdidLesson
import com.quranapp.android.learn.content.specialWordsLesson
import com.quranapp.android.learn.content.tajweedStages
import com.quranapp.android.learn.content.vocabularyStage

/** The whole course in teaching order. Learners may open any lesson, but this is the suggested path. */
object Course {
    val stages: List<Stage> by lazy {
        val (shapes, joining, marks, mouth, twins) = lettersStages
        listOf(shapes, joining.copy(lessons = joining.lessons + joinedGroupLessons), spelledMarks(marks), mouth, twins) +
            tajweedStages.map { if (it.id == "stretch") it.copy(lessons = it.lessons + specialWordsLesson) else it } +
            readingStage + kalimaStage + vocabularyStage + grammarStage
    }
    /** Each mark is taught, then drilled aloud, in the order the Nadiatul Quran Qaida uses. */
    private fun spelledMarks(marks: Stage): Stage {
        val all = (marks.lessons + qaidaStage.lessons + pairLesson + runningTashdidLesson).associateBy { it.id }
        val order = listOf(
            "marks-1", "spell-1", "marks-2", "spell-2", "marks-3", "spell-3", "marks-6", "spell-5", "spell-4", "spell-13",
            "marks-7", "spell-7", "spell-6", "marks-4", "spell-9", "spell-8", "marks-5", "spell-10", "spell-11", "spell-14", "spell-12",
        )
        check(order.toSet() == all.keys)
        return marks.copy(lessons = order.map(all::getValue), summary = qaidaStage.summary)
    }

    val lessons: List<Lesson> by lazy { stages.flatMap { it.lessons } }
    fun lesson(id: String) = lessons.firstOrNull { it.id == id }
    fun stageOf(id: String) = stages.first { stage -> stage.lessons.any { it.id == id } }

    /** Survives reordering, so a saved review item keeps pointing at the same exercise. */
    fun key(lesson: Lesson, step: Step): String = "${lesson.id}#" + when (step) {
        is Choose -> "c" + (step.question.en + step.arabic + step.options[step.correct].text.en).hashCode()
        is Listen -> "l" + step.options[step.correct].word + step.options.joinToString { it.arabic }.hashCode()
        is Match -> "m" + step.pairs.joinToString { it.arabic }.hashCode()
        is Tap -> "t" + (step.question.en + step.arabic).hashCode()
        is Build -> "b" + step.parts.joinToString().hashCode()
        is Speak -> "s" + step.arabic.hashCode()
        is Drill -> "d" + step.cells.joinToString().hashCode()
        is Teach -> "i" + step.title.en.hashCode()
    }
    val review: Map<String, Step> by lazy {
        lessons.flatMap { l -> l.steps.filter { it.isExercise }.map { key(l, it) to it } }.toMap()
    }
}

/** Steps with an answer. Teaching pages, drills and speaking are not marked right or wrong. */
val Step.isExercise get() = this is Choose || this is Listen || this is Match || this is Tap || this is Build
