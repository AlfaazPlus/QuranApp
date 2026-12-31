package com.quranapp.android.study

import org.json.JSONObject

enum class StudyGuide(val title: String, val labels: List<String>, val instruction: String) {
    WALK(
        "Walk me through the whole verse",
        listOf("The whole picture", "What the verse says", "How the ideas connect", "A grounded reflection"),
        "Explain the ENTIRE selected verse in reading order, including its later clauses. For each part explain what the verse says, what the named commentary adds, how it connects to the preceding part and what the abstract wording means in everyday language. Give enough detail to be useful, usually 55–100 words per section. End with a clearly labelled grounded spiritual reflection, presented as an invitation rather than the only meaning, a guaranteed outcome, or a binding ruling. Do not portray God with a human analogy. For 2:255 cover oneness, living and sustaining, rest, ownership, permission and intercession, knowledge, the heavens and earth, guardianship and transcendence. Do not invent a topic that is missing from another verse.",
    ),
    CONTEXT("Map the nearby verses", listOf("Before", "This verse", "After"), "Follow the verses in reading order. Name each verse number and how the thought continues or changes. At a chapter boundary leave the missing side empty. Sequence alone does not prove cause or historical order."),
    PEOPLE("Who’s talking to whom?", listOf("Speaker", "Listener", "Who the words refer to"), "Identify the speaker and listener. Connect pronouns to names or groups. Flag any shift in voice. Leave uncertain identities open, never guess."),
    WORDS("Unpack the wording", listOf("The phrase", "What it means here", "Read it together"), "Use the selected or most confusing phrase. Locate it in the named translation, unpack the abstract word with a concrete verb, then paraphrase the whole thought. Mark paraphrases as such."),
    EXAMPLE("Give me an everyday example", listOf("The idea", "Made-up example", "Back to the verse"), "Pick one idea. Illustrate it with one ordinary fictional situation, explicitly labelled as invented. In the Made-up example section itself, first name the principle with its [source-id] citation, then tell the invented story. Never imply the story is in the source. Explain the link and where the comparison stops. Avoid portraying divine or sacred figures. If a comparison would mislead, omit it and explain why."),
    COMMENTARY("What does the commentary add?", listOf("Translation", "Commentary", "The difference"), "Compare Abdel Haleem's wording with al-Jalalayn's explanation. Identify exactly what the commentary clarifies and what remains open."),
    SIMPLER("Say it more simply", listOf("One idea", "A concrete detail"), "Re-explain the reader's chosen point from scratch. Use familiar words, explicit names instead of ambiguous pronouns and one short sentence per step. Avoid repeating a difficult word as its own definition."),
    QUESTION("Your question", listOf("Key detail", "How it connects"), "Answer the specific question first. Point to a concrete detail in the text and connect it to the answer. Use the selected phrase and relevant prior questions to stay on topic."),
    ;

    fun labelsFor(chapter: Int, verse: Int): List<String> =
        if (this == WALK && chapter == 2 && verse == 255) listOf(
            "The whole picture", "Who God is", "Life and care", "Permission and intercession",
            "Knowledge and its limits", "The heavens, earth and guardianship", "A grounded reflection",
        ) else labels

    companion object {
        /** The Ayatul Kursi topics in the verse's own words, for small models that cannot map abstract titles. */
        fun plainTopic(label: String): String? = when (label) {
            "Who God is" -> "God and the names it gives Him"
            "Life and care" -> "slumber, sleep and what belongs to God"
            "Permission and intercession" -> "interceding with God and His leave"
            "Knowledge and its limits" -> "what God knows and how much of His knowledge they comprehend"
            "The heavens, earth and guardianship" -> "His throne and preserving the heavens and the earth"
            else -> null
        }
    }

    fun systemPrompt(chapter: Int = 0, verse: Int = 0): String {
        val sections = labelsFor(chapter, verse)
        val style = if (this == WALK) {
            "Start with a two- or three-sentence orientation about the whole verse. Give each section enough space to teach its idea, usually 55–100 words."
        } else {
            "Start with a direct plain-English answer. Keep each section focused and useful, usually 25–60 words."
        }
        return """${StudyPrompt.SYSTEM}

$style Use a warm adult tone, familiar concrete nouns and short paragraphs. Define unfamiliar words when they appear. Never assume the reader's beliefs or diagnosis. Avoid generic encouragement and repeated summaries.
$instruction
The app draws a map with these fixed labels, in order: ${sections.joinToString(" | ")}. Write exactly ${sections.size} strings in that order. Replace source-id with the exact id from sources. Use separate brackets for each citation. Each step should add a distinct idea and stand alone. For a genuinely unsupported step use an empty string and state the gap in limitations. Cite the summary and every nonempty section with exact [source-id] markers next to supported claims. Cite each paragraph making a factual or interpretive claim. Label any personal reflection as reflection, cite the source idea it responds to, and distinguish it from the named commentary. List every cited ID, and only those IDs, in source_ids. Never treat previous answers as evidence. Keep limitations specific and proportionate.
Return ONLY a JSON object with no code fences: {"summary":"Orientation [source-id]", "steps":[${sections.joinToString(", ") { "\"Explanation of $it [source-id]\"" }}], "source_ids":["source-id"], "limitations":""}."""
    }
}

data class StudyStep(val label: String, val body: String)

/**
 * Keeps every section that is tied to a supplied source and drops the ones that are not, instead of
 * discarding the whole answer for one flaw. Nothing uncited or citing an unknown source is ever shown.
 */
internal fun parseStudyAnswer(
    answer: JSONObject,
    guide: StudyGuide,
    packet: List<StudyEvidence>,
    grounding: String,
    labels: List<String> = guide.labels,
): StudyExplanation {
    val byId = packet.associateBy { it.id }
    val brackets = Regex("""\[([^\[\]\n]+)]""")
    fun sourceLike(id: String) = id in byId || id.startsWith("translation-") || id.startsWith("tafsir-") || id.startsWith("arabic-") || id == "source-id"

    /** Normalised text, or null when it cites something the app never supplied. */
    fun clean(raw: String?): String? {
        var unknown = false
        val text = brackets.replace(raw.orEmpty().trim()) { match ->
            val group = match.groupValues[1].split(',', ';').map { it.trim() }
            when {
                group.all { it in byId } -> group.joinToString(" ") { "[$it]" }
                group.any(::sourceLike) -> { unknown = true; "" }
                else -> match.value
            }
        }
        val cited = StudyCitationVerifier.MARKER.findAll(text).map { it.groupValues[1] }
        return if (unknown || cited.any { it !in byId }) null else text
    }
    fun section(raw: String?): String? = clean(raw)?.takeIf {
        StudyCitationVerifier.MARKER.containsMatchIn(it) && StudyCitationVerifier.MARKER.replace(it, "").any(Char::isLetterOrDigit)
    }

    val values = answer.optJSONArray("steps")
    val raw = (0 until (values?.length() ?: 0)).map { index ->
        when (val value = values!!.opt(index)) {
            is String -> null to value
            is JSONObject -> value.optString("label").trim().ifEmpty { null } to ((value.opt("body") ?: value.opt("text")) as? String)
            else -> null to null
        }
    }
    val names = raw.map { it.first }
    val placed: List<Pair<String, String?>> = when {
        names.all { it != null && it in labels } && names.distinct().size == names.size ->
            labels.mapNotNull { label -> raw.firstOrNull { it.first == label }?.let { label to it.second } }
        raw.size == labels.size -> labels.zip(raw.map { it.second })
        else -> raw.mapIndexed { index, item -> "Part ${index + 1}" to item.second }
    }
    fun words(text: String) = StudyCitationVerifier.MARKER.replace(text, "").lowercase().split(Regex("[^a-z0-9']+")).filter { it.length > 3 }.toSet()
    fun repeats(a: String, b: String): Boolean {
        val x = words(a)
        val y = words(b)
        return x.size >= 6 && y.size >= 6 && x.intersect(y).size >= 0.8 * maxOf(x.size, y.size)
    }
    val rejected = mutableListOf<String>()
    val repeated = mutableListOf<String>()
    val firstSummary = section(answer.opt("summary") as? String)
    var steps = mutableListOf<StudyStep>().apply {
        for ((label, text) in placed) {
            if (text.isNullOrBlank()) continue
            val body = section(text)
            when {
                body == null -> rejected += label
                (listOfNotNull(firstSummary) + map { it.body }).any { repeats(it, body) } -> repeated += label
                else -> add(StudyStep(label, body))
            }
        }
    }.toList()
    val summary = firstSummary ?: run {
        val first = steps.firstOrNull() ?: throw StudyException("The AI answer could not be tied to the sources, so it was discarded. Please try again.")
        steps = steps.drop(1)
        first.body
    }
    while (steps.isNotEmpty() && summary.length + steps.sumOf { it.body.length } > StudyLimits.MAX_SUMMARY_CHARS - 600) steps = steps.dropLast(1)
    if (summary.length > StudyLimits.MAX_SUMMARY_CHARS - 600) throw StudyException("The AI explanation was too large and was discarded.")

    val shown = steps.map { it.label }.toSet()
    val missing = if (guide == StudyGuide.WALK) placed.map { it.first }.filter { it !in shown && it !in rejected && it !in repeated } +
        labels.filter { label -> placed.none { it.first == label } && placed.none { it.first.startsWith("Part ") } } else emptyList()
    val limitations = listOfNotNull(
        clean(answer.opt("limitations") as? String)?.take(500)?.ifBlank { null },
        if (rejected.isEmpty()) null else "Left out because the AI did not tie it to a source: ${rejected.joinToString("; ")}.",
        if (repeated.isEmpty()) null else "Left out because the AI only repeated itself: ${repeated.joinToString("; ")}.",
        if (missing.isEmpty()) null else "Not covered in this answer: ${missing.distinct().joinToString("; ")}.",
    ).joinToString(" ")
    val content = (listOf(summary) + steps.map { it.body } + limitations).joinToString("\n")
    val cited = StudyCitationVerifier.MARKER.findAll(content).map { it.groupValues[1] }.distinct().toList()
    StudyCitationVerifier.validate(content, cited, byId.keys)
    return StudyExplanation(summary, cited.map { byId.getValue(it) }, limitations, grounding, steps)
}

/** Closes a JSON object that was cut off part-way, keeping whatever finished before the cut. */
internal fun closeTruncatedJson(text: String): JSONObject? {
    val start = text.indexOf('{')
    if (start < 0) return null
    val body = text.substring(start)
    val open = ArrayDeque<Char>()
    val cuts = mutableListOf<Pair<Int, String>>()
    var inString = false
    var escaped = false
    fun closers() = open.reversed().joinToString("")
    body.forEachIndexed { index, c ->
        when {
            escaped -> escaped = false
            inString && c == '\\' -> escaped = true
            inString -> if (c == '"') { inString = false; cuts += index + 1 to closers() }
            c == '"' -> inString = true
            c == '{' -> open.addLast('}')
            c == '[' -> open.addLast(']')
            c == '}' || c == ']' -> { open.removeLastOrNull(); cuts += index + 1 to closers() }
        }
    }
    val tail = if (escaped) body.dropLast(1) else body
    val candidates = (if (inString) listOf(tail + "\"" + closers()) else emptyList()) +
        cuts.takeLast(8).reversed().map { (end, close) -> body.substring(0, end) + close }
    return candidates.firstNotNullOfOrNull { runCatching { JSONObject(it) }.getOrNull() }
}

internal fun simplifyQuestion(text: String): String {
    val point = StudyCitationVerifier.MARKER.replace(text, "").replace("**", "").trim().take(400)
    return "Explain this point more simply: “$point”"
}
