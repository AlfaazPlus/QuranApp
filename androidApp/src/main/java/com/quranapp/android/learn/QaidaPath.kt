package com.quranapp.android.learn

import com.quranapp.android.learn.content.letterTable

internal data class QaidaUnit(
    val number: Int,
    val title: Txt,
    val goal: Txt,
    val lessons: List<Lesson>,
    val hasQuiz: Boolean = number in 1..8 || number == 10,
) {
    val reading: List<Step> get() = lessons.flatMap { lesson -> lesson.steps.filter { it is Teach || it is Drill } }
    fun quiz(): List<Step> {
        if (number == 1) return alphabetQuiz()
        val exercises = (lessons.flatMap { it.steps }.filter { it.isExercise && it !is Listen } + if (number == 6) listOf(standingZerCheck) else emptyList()).distinct()
        require(exercises.size >= 5) { "Lesson $number needs five exercises" }
        return List(5) { exercises[it * exercises.lastIndex / 4] }
    }

    private fun alphabetQuiz(): List<Choose> {
        val letters = letterTable
        return List(5) { index ->
            val from = index * 5
            val choices = letters.subList(from, from + 4)
            val correct = index % choices.size
            val target = choices[correct]
            if (index % 2 == 0) {
                Choose(
                    Txt("Which letter is ${target.name.en}?", "${target.name.bn} কোন হরফ?"),
                    choices.map { Option(Txt(it.glyph, it.glyph), Txt("${it.glyph} is ${it.name.en}. ${it.shape.en}", "${it.glyph} হলো ${it.name.bn}। ${it.shape.bn}")) },
                    correct,
                )
            } else {
                Choose(
                    Txt("What is this letter called?", "এই হরফের নাম কী?"),
                    choices.map { Option(it.name, Txt("${it.name.en} looks like ${it.glyph}. ${it.shape.en}", "${it.name.bn} দেখতে ${it.glyph}। ${it.shape.bn}")) },
                    correct, arabic = target.glyph,
                )
            }
        }
    }

    fun complete(done: Map<String, Int>) = lessons.all { it.id in done }
}

internal object QaidaPath {
    val units: List<QaidaUnit> by lazy {
        fun unit(number: Int, en: String, bn: String, goal: String, goalBn: String, vararg ids: String) =
            QaidaUnit(number, Txt(en, bn), Txt(goal, goalBn), ids.map { requireNotNull(Course.lesson(it)) { it } })
        listOf(
            unit(1, "Arabic letters", "আরবি হরফ", "Recognize all 29 letters and say their names.", "২৯টি হরফ চিনুন ও নাম বলুন।", *(1..12).map { "shapes-$it" }.toTypedArray()),
            unit(2, "Letter shapes", "হরফের রূপ", "See how a letter changes at the start, middle, and end.", "শুরুতে, মাঝে ও শেষে হরফের রূপ দেখুন।", *(1..5).map { "joining-$it" }.toTypedArray()),
            unit(3, "Joined letters", "যুক্ত হরফ", "Find each letter in a joined group, starting on the right.", "ডান থেকে শুরু করে যুক্ত হরফ আলাদা করুন।", "group-1", "group-2"),
            unit(4, "Zabar and zer", "যবর ও যের", "Look above or below the letter to read ba or bi.", "হরফের ওপর বা নিচে দেখে বা বা বি পড়ুন।", "marks-1", "spell-1", "marks-2", "spell-2"),
            unit(5, "Pesh", "পেশ", "Read bu, then switch between ba, bi, and bu.", "বু পড়ুন, তারপর বা, বি ও বু মেলান।", "marks-3", "spell-3", "spell-13", "spell-4"),
            unit(6, "Standing zabar and zer", "খাড়া যবর ও খাড়া যের", "Spot the upright mark and hold the vowel for two counts.", "খাড়া চিহ্ন চিনে স্বর দুই হরকত টানুন।", "spell-6"),
            unit(7, "Tanwin", "তানভীন", "Read the doubled marks as an, in, or un when joining.", "মিলিয়ে পড়ার সময় দুই হরকতে আন, ইন বা উন পড়ুন।", "marks-6", "spell-5"),
            unit(8, "Jazm (sukun)", "জযম", "Join a letter with no vowel to the sound before it.", "সাকিন হরফ আগের ধ্বনির সঙ্গে মেলান।", "marks-4", "spell-9"),
            unit(9, "Long vowels and words", "মদ ও শব্দ অনুশীলন", "Hold long vowels and blend longer words without stopping.", "লম্বা স্বর টেনে শব্দ মিলিয়ে পড়ুন।", "marks-7", "spell-7", "spell-8"),
            unit(10, "Tashdid (shadda)", "তাশদীদ", "Find the small sign that doubles a letter.", "হরফ দ্বিগুণ করার ছোট চিহ্নটি চিনুন।", "marks-5", "spell-10", "spell-14", "spell-11"),
            unit(11, "Reading phrases", "বাক্য পড়া", "Join words and use the signs to decide where to stop.", "শব্দ মিলিয়ে পড়ুন ও থামার চিহ্ন চিনুন।", "reading-1", "stretch-5", "stretch-6"),
            unit(12, "Disjoined letters", "হুরুফে মুকাত্তাআত", "Read certain surah openings by letter name and spot silent letters.", "সূরার শুরুতে বিচ্ছিন্ন হরফ নাম ধরে পড়ুন ও নীরব হরফ চিনুন।", "spell-12", "tajweed-5", "stretch-7"),
            unit(13, "Recitation practice", "তিলাওয়াত অনুশীলন", "Try a verse yourself, then listen and compare.", "আগে নিজে আয়াত পড়ুন, তারপর শুনে মিলিয়ে নিন।", *(2..8).map { "reading-$it" }.toTypedArray()),
            unit(14, "Essential kalimas", "জরুরি কালিমা", "Read the kalimas and statements of faith in short phrases.", "কালিমা ও ঈমানের ঘোষণা ছোট অংশে পড়ুন।", "kalima-1", "kalima-2", "kalima-3"),
        )
    }
    val lessons by lazy { units.flatMap { it.lessons } }
    fun unitFor(lessonId: String) = units.firstOrNull { unit -> unit.lessons.any { it.id == lessonId } }
    val extras by lazy {
        val ids = lessons.map { it.id }.toSet()
        Course.stages.map { stage -> stage.copy(lessons = stage.lessons.filterNot { it.id in ids }) }
            .filter { it.lessons.isNotEmpty() }
    }
}

private val standingZerCheck = Choose(
    Txt("Which mark turns a short li into a long lī?", "কোন চিহ্নটি ছোট লি-কে টেনে লী করে?"),
    listOf(
        Option(Txt("لِ", "لِ"), Txt("The slanted line below gives a short li.", "নিচের কাত দাগে ছোট লি হয়।")),
        Option(Txt("لٖ", "لٖ"), Txt("The standing line below gives lī. Hold it for two counts.", "নিচের খাড়া দাগে লী হয়। দুই হরকত টানুন।")),
        Option(Txt("لٰ", "لٰ"), Txt("The standing line above gives a long lā.", "ওপরের খাড়া দাগে লম্বা লা হয়।")),
    ),
    correct = 1,
)
