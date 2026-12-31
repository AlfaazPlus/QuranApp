package com.quranapp.android.learn

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** When a review item is next due. Box 0 is new or missed. */
internal data class ReviewItem(val box: Int, val dueDay: Long)

/** Days to wait after a correct answer, by box. A miss always returns to tomorrow. */
internal val reviewGaps = longArrayOf(1, 2, 4, 8, 16, 35)

internal fun nextReview(old: ReviewItem?, firstTry: Boolean, today: Long): ReviewItem {
    val box = if (!firstTry) 0 else minOf((old?.box ?: 0) + 1, reviewGaps.lastIndex)
    return ReviewItem(box, today + reviewGaps[box])
}

/** Course progress, stored only on this phone. */
class CourseProgress(private val prefs: SharedPreferences, private val today: () -> Long = { java.time.LocalDate.now().toEpochDay() }) {
    /** Lesson id to the best share of first-try answers, 0 to 100. */
    val done = mutableStateMapOf<String, Int>()
    internal val quizScores = mutableStateMapOf<Int, Int>()
    /** Page reached in each unit's examples. */
    internal val readAt = mutableStateMapOf<Int, Int>()
    private val items = mutableStateMapOf<String, ReviewItem>()
    private var days by mutableStateOf(emptySet<Long>())
    /** The lesson that is open part-way, and the step to return to. */
    var openLesson by mutableStateOf<String?>(null)
        private set
    var openStep by mutableIntStateOf(0)
        private set

    init {
        prefs.all.forEach { (key, value) ->
            when {
                key.startsWith("done:") -> done[key.drop(5)] = value as? Int ?: 0
                key.startsWith("quiz:") -> key.drop(5).toIntOrNull()?.let { quizScores[it] = value as? Int ?: 0 }
                key.startsWith("read:") -> key.drop(5).toIntOrNull()?.let { readAt[it] = value as? Int ?: 0 }
                key.startsWith("item:") -> (value as? String)?.split(',')?.takeIf { it.size == 2 }?.let { (box, due) ->
                    items[key.drop(5)] = ReviewItem(box.toIntOrNull()?.coerceIn(0, reviewGaps.lastIndex) ?: 0, due.toLongOrNull() ?: 0)
                }
            }
        }
        days = prefs.getStringSet("days", null).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
        openLesson = prefs.getString("open", null)?.takeIf { Course.lesson(it) != null }
        openStep = prefs.getInt("openStep", 0)
    }

    fun at(lesson: String, step: Int) {
        openLesson = lesson; openStep = step
        prefs.edit().putString("open", lesson).putInt("openStep", step).apply()
    }

    fun answered(key: String, firstTry: Boolean) {
        val next = nextReview(items[key], firstTry, today())
        items[key] = next
        prefs.edit().putString("item:$key", "${next.box},${next.dueDay}").apply()
        practisedToday()
    }

    fun finished(lesson: String, score: Int) {
        done[lesson] = maxOf(score, done[lesson] ?: 0)
        prefs.edit().putInt("done:$lesson", done.getValue(lesson)).remove("open").remove("openStep").apply()
        openLesson = null; openStep = 0
        practisedToday()
    }

    fun due(limit: Int = Int.MAX_VALUE): List<String> = items.filter { it.value.dueDay <= today() && it.key in Course.review }
        .entries.sortedWith(compareBy({ it.value.box }, { it.value.dueDay })).take(limit).map { it.key }

    fun missed(): List<String> = items.filter { it.value.box == 0 && it.key in Course.review }.keys.toList()

    internal fun nextIn(unit: QaidaUnit): Lesson = unit.lessons.firstOrNull { it.id == openLesson }
        ?: unit.lessons.firstOrNull { it.id !in done } ?: unit.lessons.first()

    internal fun quizFinished(unit: Int, score: Int) {
        val correct = (score * 5 / 100).coerceIn(0, 5)
        val best = maxOf(quizScores[unit] ?: 0, correct)
        quizScores[unit] = best
        prefs.edit().putInt("quiz:$unit", best).apply()
        practisedToday()
    }

    internal fun readTo(unit: Int, page: Int) {
        readAt[unit] = page
        prefs.edit().putInt("read:$unit", page).apply()
    }

    /** Days practised in the last seven. Missing a day costs nothing. */
    fun daysThisWeek() = days.count { it > today() - 7 }

    private fun practisedToday() {
        if (today() in days) return
        days = days.filter { it > today() - 60 }.toSet() + today()
        prefs.edit().putStringSet("days", days.map { it.toString() }.toSet()).apply()
    }
}
