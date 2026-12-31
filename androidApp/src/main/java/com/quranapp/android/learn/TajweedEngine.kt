package com.quranapp.android.learn

/** A colored part of one word. [end] is exclusive. */
data class TajweedMark(val word: Int, val start: Int, val end: Int, val hue: Hue)

/**
 * Finds tajweed rules in one verse of the bundled Uthmani (KFQPC) text, read as connected speech
 * with a stop at the end. That text marks a real sukun with U+06E1 and a silent letter with U+0652.
 */
object TajweedEngine {
    private class Cluster(val word: Int, val start: Int, val end: Int, val base: Char, val marks: String) {
        fun has(c: Char) = c in marks
        val shadda get() = has('\u0651')
        val sukun get() = has('\u06E1')
        val silent get() = has('\u0652')
        // A small mīm beside a single vowel is tanwīn that changes to m.
        val tanwin get() = marks.any { it in "\u064B\u064C\u064D\u0656\u0657\u065E" } ||
            (marks.any { it in "\u06E2\u06ED" } && marks.any { it in "\u064E\u064F\u0650" })
        val vowel get() = tanwin || marks.any { it in "\u064E\u064F\u0650" }
        val long get() = has('\u0653')
        val bare get() = !vowel && !sukun && !silent && !shadda
    }

    private const val HAMZAS = "ءأإؤئ"
    private const val THROAT = HAMZAS + "هعحغخ"
    private const val QALQALAH = "قطبجد"

    private fun isBase(c: Char) = c in '\u0621'..'\u064A' || c == '\u0671' || c == '\u06E5' || c == '\u06E6' || c == '\u06E7'
    private fun isPause(c: Char) = c in '\u06D6'..'\u06DB' || c == '\u06DE' || c == '\u06E9' || c == ' '

    fun isVerseNumber(word: String) = word.isNotBlank() && word.trim().all { it in '\u0660'..'\u0669' }

    fun mark(words: List<String>): List<TajweedMark> {
        val text = words.flatMapIndexed { w, word -> if (isVerseNumber(word)) emptyList() else clusters(w, word) }
        val out = mutableListOf<TajweedMark>()
        fun add(c: Cluster, hue: Hue) { out += TajweedMark(c.word, c.start, c.end, hue) }
        // A letter merged into the one before it is colored by that rule, not again as a plain ghunnah.
        val merged = mutableSetOf<Int>()

        for (i in text.indices) {
            val c = text[i]
            val before = text.getOrNull(i - 1)
            val after = text.getOrNull(i + 1)
            val last = i == text.lastIndex

            if (c.base == 'ٱ') {
                if (i > 0) add(c, Hue.SILENT)
                continue
            }
            if (c.silent) { add(c, Hue.SILENT); continue }
            if (c.base == 'ل' && c.bare && before?.base == 'ٱ' && after?.shadda == true && after.base != 'ل') { add(c, Hue.SILENT); continue }

            // Nūn without a vowel, and tanwīn.
            val nun = c.base == 'ن' && !c.vowel && !c.shadda
            if ((nun || c.tanwin) && !last) {
                var j = i + 1
                if (c.tanwin && text[j].word == c.word && text[j].base in "اى") j++
                val next = text.getOrNull(j)
                if (next != null && next.base != 'ٱ' && next.base !in THROAT) {
                    val hue = when {
                        next.base == 'ب' -> Hue.IQLAB
                        next.base in "ينمولر" -> if (next.word != c.word) Hue.IDGHAM else null
                        else -> Hue.IKHFA
                    }
                    if (hue != null) {
                        add(c, hue)
                        if (hue == Hue.IDGHAM) { add(next, hue); merged += j }
                    }
                }
                if (nun) continue
            }

            if (c.base == 'م' && !c.vowel && !c.shadda && after != null && after.word != c.word) {
                if (after.base == 'ب') add(c, Hue.IKHFA)
                if (after.base == 'م') { add(c, Hue.IDGHAM); add(after, Hue.IDGHAM); merged += i + 1 }
            }
            // At the start of a verse that shaddah only applies when joining from the verse before.
            if (c.base in "نم" && c.shadda && i !in merged && i > 0) add(c, Hue.GHUNNAH)
            if (c.base in QALQALAH && (c.sukun || last)) add(c, Hue.QALQALAH)

            stretch(text, i)?.let { add(c, it) }
        }
        return out.distinct()
    }

    private fun stretch(text: List<Cluster>, i: Int): Hue? {
        val c = text[i]
        val before = text.getOrNull(i - 1)
        val after = text.getOrNull(i + 1)
        val sameWord = after?.word == c.word
        if (c.long && (c.base in HAMZAS || after == null && c.base in "اىويۥۦ")) return Hue.MADD_2
        if (c.long) {
            // Six counts when a doubled or vowelless letter follows inside the word.
            val fixed = after != null && sameWord && (after.shadda || after.sukun)
            val spelled = c.base !in "اىويۥۦ" && !c.vowel && !c.has('\u0670')
            return if (fixed || spelled) Hue.MADD_6 else Hue.MADD_LONG
        }
        // The long vowel is dropped when the next word begins with a linking alif.
        if (after != null && !sameWord && after.base == 'ٱ') return null
        if (c.has('\u0670')) return Hue.MADD_2
        if (c.base in "ۥۦ") return Hue.MADD_2
        if (!c.bare || before == null || before.word != c.word) return null
        return when {
            c.base in "اى" && before.has('\u064E') -> Hue.MADD_2
            c.base == 'و' && before.has('\u064F') -> Hue.MADD_2
            c.base in "يى" && before.has('\u0650') -> Hue.MADD_2
            else -> null
        }
    }

    private fun clusters(word: Int, text: String): List<Cluster> {
        val out = mutableListOf<Cluster>()
        var i = 0
        while (i < text.length) {
            if (!isBase(text[i]) || text[i] == 'ـ' && text.getOrNull(i + 1)?.let(::isBase) != false) { i++; continue }
            var end = i + 1
            while (end < text.length && !isBase(text[end]) && !isPause(text[end])) end++
            out += Cluster(word, i, end, text[i], text.substring(i + 1, end))
            i = end
        }
        return out
    }
}
