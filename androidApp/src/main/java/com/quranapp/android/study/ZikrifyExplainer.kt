package com.quranapp.android.study

/**
 * Experimental short English answers, separate from StudyGuide JSON.
 * The prompt rules were tuned on 16 known questions. They do not verify faithfulness.
 * Provide trusted, question-relevant excerpts. Do not use a general-knowledge fallback.
 * This object builds one request. It does not invoke the model or parse its answer.
 * Pass only the selected source excerpts in reading order. Keep source cards in the UI.
 * Use a fresh LiteRT-LM conversation with systemMessage = request.system.
 * The measured setup used greedy sampling, thinking off and at most 160 output tokens.
 */
internal object ZikrifyExplainer {
    private const val GUIDE = """You are a reading tutor. The reader already has the source. Help them understand it. In one or two short sentences, give a direct answer in everyday spoken English. Replace hard expressions with what they mean in practice. Keep who does what and when. Use only the given evidence. No quotations, added lessons or guesses."""
    private const val GUIDE_TAIL = """Explain it simply in your own words. Be exact about quantities and degrees."""
    private const val DIRECT = """Using only the supplied sources, answer the exact question in 25 simple words or fewer. Explain the point in everyday language. Leave out rhetorical flourishes. Preserve precise words for degree, conditions and exceptions. No quotation or extra detail."""
    private const val BASE = """Answer in one or two short sentences in plain English using only the supplied sources. Preserve conditions, numbers and negations. Distinguish commentary from translation. Add no outside interpretation. If the sources do not answer the question, say what is missing."""
    private const val PRECISION = """Answer the exact question in one or two short sentences using only the supplied sources. Give the key point from each relevant source in plain English. Preserve conditions, intent, cause, risk, and numbers precisely. Attribute commentary by name. If a requested detail is absent, say what is missing and what the text gives instead. Omit extra details."""

    private val exact = Regex("""\b(exact|exactly|how many|date|number|count)\b""")
    private val degree = Regex("""\b(?:moderate|slight|excessive|extreme|partial|entire|few|many|most|some|always|never|often|rarely|sometimes|at least|at most|no more than|no less than)\b""")
    private val comparison = Regex("""\b(?:[a-z]+er than|(?:closer|nearer|farther|further|superior|inferior|preferable|equal) to|(?:more|less) [a-z]+ than|as [a-z]+ as)\b""")

    // Heuristics for the tested English evidence format. No verse IDs or answer keys.
    private fun select(sources: List<String>, question: String): Pair<String, String> {
        val q = question.lowercase()
        if (exact.containsMatchIn(q)) return PRECISION to ""
        val label = ", English translation: "
        val single = sources.singleOrNull() ?: return PRECISION to ""
        if (label !in single) return PRECISION to ""
        val passage = single.substringAfter(label).lowercase()
        return when {
            comparison.containsMatchIn(passage) -> BASE to ""
            degree.containsMatchIn(passage) -> DIRECT to ""
            else -> GUIDE to GUIDE_TAIL
        }
    }

    data class Request(val system: String, val user: String)

    /** A labeled source includes its edition and verse key. Missing evidence skips inference. */
    fun question(labeledSources: List<String>, question: String): Request? {
        if (labeledSources.isEmpty() || labeledSources.any { it.isBlank() } || question.isBlank()) return null
        val body = labeledSources.joinToString("\n\n")
        val (system, followUp) = select(labeledSources, question)
        val suffix = if (followUp.isBlank()) "" else "\n\n$followUp"
        return Request(system, "Sources:\n$body\n\nQuestion: $question$suffix")
    }

    /** Build one source block from a contiguous English translation in reading order. */
    fun abdelHaleem(verses: List<Pair<String, String>>): String? {
        if (verses.isEmpty()) return null
        var prev = 0
        val chapter = verses.first().first.substringBefore(':')
        for ((key, text) in verses) {
            if (!Regex("[1-9][0-9]*:[1-9][0-9]*").matches(key) || text.isBlank()) return null
            val verse = key.substringAfter(':').toIntOrNull() ?: return null
            if (chapter != key.substringBefore(':') || (prev != 0 && verse != prev + 1)) return null
            prev = verse
        }
        return "M. A. S. Abdel Haleem, English translation: " +
            verses.joinToString(" ") { (key, text) -> "[$key] $text" }
    }
}
