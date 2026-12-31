package com.quranapp.android.learn

import com.quranapp.android.learn.content.letterTable
import com.quranapp.android.learn.content.ruleTable
import com.quranapp.android.learn.content.vocabularyTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every Quran word must match the bundled text at its reference, and every highlight must exist. */
class CourseContentTest {
    private val quran = quranWords()

    /** Same letters and marks, ignoring mark order and print-only signs. */
    private fun plain(s: String): String {
        val out = StringBuilder(); val marks = mutableListOf<Char>()
        fun flush() { marks.sorted().forEach(out::append); marks.clear() }
        for (c in s.trim()) when {
            c in "\u06D6\u06D7\u06D8\u06DA\u06DB\u06DE\u06E9\u06E2\u06ED\u06DF\u0640 " -> Unit
            c in '\u064B'..'\u065F' || c == '\u0670' -> marks += c
            else -> { flush(); out.append(c) }
        }
        flush(); return out.toString()
    }
    private fun source(s: String) = s.map { when (it) { '\u06E1' -> '\u0652'; '\u0652' -> '\u06DF'; '\u065E' -> '\u064C'; '\u0657' -> '\u064B'; '\u0656' -> '\u064D'; else -> it } }.joinToString("")

    private val problems = mutableListOf<String>()
    private fun check(ok: Boolean, message: () -> String) { if (!ok) problems += message() }
    private fun ref(where: String, arabic: String, word: String?) {
        if (word == null) return
        val (s, a, w) = word.split(':').map(String::toInt)
        val real = quran[s * 1000 + a]?.getOrNull(w - 1)?.let(::source)
        check(real != null && plain(real) == plain(arabic)) { "$where: $word is $real, content has $arabic" }
    }
    private fun spans(where: String, arabic: String?, spans: List<Span>) = spans.forEach { s ->
        var at = -1; repeat(s.occurrence + 1) { at = arabic?.indexOf(s.text, at + 1) ?: -1 }
        check(at >= 0 && s.text.isNotEmpty()) { "$where: span '${s.text}' #${s.occurrence} not in '$arabic'" }
    }
    private fun example(where: String, e: Example) { ref(where, e.arabic, e.word); spans(where, e.arabic, e.spans) }

    @Test fun contentIsSound() {
        val ids = Course.lessons.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        Course.lessons.forEach { l ->
            val keys = l.steps.filter { it.isExercise }.map { Course.key(l, it) }
            check(keys.size == keys.toSet().size) { "${l.id}: repeated exercise" }
            val kinds = l.steps.filter { it !is Teach && it !is Drill }
            // A mark lesson is followed at once by its spelling page, so the pair carries the practice.
            val paired = l.id.startsWith("marks-") || l.id.startsWith("spell-")
            val least = if (paired) 2 else if (l.id.startsWith("joining") || l.id.startsWith("twins")) 3 else 5
            check(kinds.size >= least) { "${l.id}: only ${kinds.size} exercises" }
            check(paired || kinds.map { it::class }.toSet().size >= 3) { "${l.id}: fewer than 3 kinds" }
            l.steps.forEachIndexed { i, step ->
                val at = "${l.id}[$i]"
                when (step) {
                    is Teach -> { ref(at, step.arabic.orEmpty(), step.word); spans(at, step.arabic, step.spans); step.examples.forEach { example(at, it) } }
                    is Choose -> {
                        ref(at, step.arabic.orEmpty(), step.word); spans(at, step.arabic, step.spans)
                        check(step.correct in step.options.indices) { "$at: correct index" }
                        check(step.options.map { it.text.en }.toSet().size == step.options.size) { "$at: repeated option" }
                        check(step.options.all { it.why.en.length > 12 && it.why.bn.length > 8 }) { "$at: thin reason" }
                        check(step.options.map { it.why.en }.toSet().size == step.options.size) { "$at: same reason for two options" }
                    }
                    is Listen -> { step.options.forEach { example(at, it); check(it.word != null) { "$at: no recording" } }; check(step.correct in step.options.indices) { "$at: index" }
                        check(step.options.map { plain(it.arabic) }.toSet().size == step.options.size) { "$at: same word twice" } }
                    is Match -> { step.pairs.forEach { example(at, it) }; check(step.pairs.size in 3..5) { "$at: ${step.pairs.size} pairs" }
                        check(step.pairs.map { it.label.en }.toSet().size == step.pairs.size && step.pairs.map { it.arabic }.toSet().size == step.pairs.size) { "$at: ambiguous pairs" } }
                    is Tap -> { spans(at, step.arabic, step.targets); check(step.targets.isNotEmpty()) { "$at: no target" } }
                    is Build -> check(step.parts.size in 2..8) { "$at: ${step.parts.size} parts" }
                    is Speak -> { ref(at, step.arabic, step.word); spans(at, step.arabic, step.spans) }
                    is Drill -> step.cells.forEach { check(Speller.spell(it) != null) { "$at: cannot spell $it" } }
                }
            }
        }
        letterTable.forEach { example("letter ${it.glyph}", it.example) }
        ruleTable.forEach { r -> r.examples.forEach { example("rule ${r.hue}", it) } }
        vocabularyTable.forEach { example("vocab", it.example) }
        println("stages ${Course.stages.map { it.id to it.lessons.size }} lessons ${ids.size} steps ${Course.lessons.sumOf { it.steps.size }} exercises ${Course.review.size} vocab ${vocabularyTable.size} letters ${letterTable.size}")
        assertTrue(problems.size.toString() + "\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test fun spellsLikeAQaida() {
        fun bn(w: String) = Speller.spell(w)!!.joinToString(" | ") { "${it.names.bn} ${it.sound.bn}" }
        listOf("بَ", "رَبِّ", "أَحَدٌ", "قُلْ", "خَيْرٌ", "يَقُولُ", "إِيَّاكَ", "أَبَدًا", "نَسْتَعِينُ", "بٖ").forEach { println("$it ${bn(it)} => ${Speller.sound(it)}") }
        assertEquals("বা যবর বা", bn("بَ"))
        assertEquals("ক্বাফ লাম পেশ ক্বুল্", bn("قُلْ"))
        assertEquals("rab-bi", Speller.sound("رَبِّ")!!.en)
        assertEquals("ya-qū-lu", Speller.sound("يَقُولُ")!!.en)
        assertEquals("nas-ta-ʿī-nu", Speller.sound("نَسْتَعِينُ")!!.en)
    }
}
