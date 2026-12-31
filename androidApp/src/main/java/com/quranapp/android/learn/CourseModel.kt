package com.quranapp.android.learn

/** Teaching text in both course languages. Arabic inside either string is enlarged automatically. */
data class Txt(val en: String, val bn: String) {
    fun get(bangla: Boolean) = if (bangla) bn else en
}

/** What a color means. The same meaning keeps the same color in every lesson, and always has a label. */
enum class Hue(val label: Txt) {
    // Reading marks
    FATHA(Txt("Short a", "যবর")),
    KASRA(Txt("Short i", "যের")),
    DAMMA(Txt("Short u", "পেশ")),
    SUKUN(Txt("No vowel", "সুকূন")),
    SHADDA(Txt("Doubled", "শাদ্দা")),

    // Tajweed
    GHUNNAH(Txt("Ghunnah", "গুন্নাহ")),
    IKHFA(Txt("Ikhfāʾ (hide)", "ইখফা")),
    IDGHAM(Txt("Idghām (merge)", "ইদগাম")),
    IQLAB(Txt("Iqlāb (change to m)", "ইকলাব")),
    IZHAR(Txt("Iẓhār (clear)", "ইযহার")),
    QALQALAH(Txt("Qalqalah (bounce)", "কলকলাহ")),
    MADD_2(Txt("Stretch 2 counts", "২ হরকত মাদ")),
    MADD_LONG(Txt("Stretch 4–5 counts", "৪–৫ হরকত মাদ")),
    MADD_6(Txt("Stretch 6 counts", "৬ হরকত মাদ")),
    HEAVY(Txt("Heavy sound", "মোটা উচ্চারণ")),
    LIGHT(Txt("Light sound", "চিকন উচ্চারণ")),
    SILENT(Txt("Silent", "উচ্চারণ হয় না")),

    // Grammar
    NOUN(Txt("Noun", "বিশেষ্য")),
    VERB(Txt("Verb", "ক্রিয়া")),
    PARTICLE(Txt("Particle", "অব্যয়")),
    PRONOUN(Txt("Pronoun", "সর্বনাম")),
    ROOT(Txt("Root letters", "মূল হরফ")),

    /** The part being discussed, when no other meaning applies. */
    FOCUS(Txt("Look here", "এখানে দেখুন")),
}

/** Colors the [occurrence]-th (from 0) exact match of [text]. A test checks that it exists. */
data class Span(val text: String, val hue: Hue, val occurrence: Int = 0)

/** [word] is a one-based "surah:ayah:word" recording. A test checks that it matches [arabic]. */
data class Example(
    val arabic: String,
    val label: Txt,
    val spans: List<Span> = emptyList(),
    val word: String? = null,
)

/** Where a sound is made. Drives the mouth diagram. */
enum class Place(val label: Txt) {
    MOUTH_SPACE(Txt("Open mouth and throat", "মুখ ও গলার খালি জায়গা")),
    THROAT_DEEP(Txt("Deepest part of the throat", "গলার সবচেয়ে নিচের অংশ")),
    THROAT_MIDDLE(Txt("Middle of the throat", "গলার মাঝের অংশ")),
    THROAT_TOP(Txt("Top of the throat", "গলার ওপরের অংশ")),
    TONGUE_BACK(Txt("Back of the tongue", "জিহ্বার গোড়া")),
    TONGUE_MIDDLE(Txt("Middle of the tongue", "জিহ্বার মাঝখান")),
    TONGUE_SIDE(Txt("Side of the tongue", "জিহ্বার পাশ")),
    TONGUE_TIP_GUM(Txt("Tongue tip on the gum ridge", "জিহ্বার ডগা ও ওপরের মাড়ি")),
    TONGUE_TIP_TEETH(Txt("Tongue tip near the teeth", "জিহ্বার ডগা ও দাঁতের কাছে")),
    LIPS(Txt("Lips", "ঠোঁট")),
}

sealed interface Step

/** One idea on one screen. Keep [body] to at most three short sentences. */
data class Teach(
    val title: Txt,
    val body: Txt,
    val arabic: String? = null,
    val spans: List<Span> = emptyList(),
    val word: String? = null,
    val examples: List<Example> = emptyList(),
    val place: Place? = null,
) : Step

/** Every option has its own reason, so a wrong tap explains that exact choice. */
data class Option(val text: Txt, val why: Txt)

data class Choose(
    val question: Txt,
    val options: List<Option>,
    val correct: Int,
    val arabic: String? = null,
    val spans: List<Span> = emptyList(),
    val word: String? = null,
) : Step

/** Plays [Example.word] of the correct option. The learner picks the matching Arabic. */
data class Listen(val options: List<Example>, val correct: Int, val why: Txt) : Step

/** Match Arabic on one side to its meaning, sound or rule on the other. Three or four pairs. */
data class Match(val question: Txt, val pairs: List<Example>) : Step

/** Find every part named in [targets] by tapping letters in [arabic]. */
data class Tap(val question: Txt, val arabic: String, val targets: List<Span>, val why: Txt) : Step

/** Put [parts] into reading order. The first item is read first. */
data class Build(val question: Txt, val parts: List<String>, val why: Txt) : Step

/** Listen, record yourself, then compare the two. Recordings never leave the phone. */
data class Speak(val arabic: String, val tip: Txt, val word: String? = null, val spans: List<Span> = emptyList()) : Step

/** A qaida page. Tapping a cell spells it aloud part by part, using [Speller]. */
data class Drill(val title: Txt, val how: Txt, val cells: List<String>) : Step

/** [id] is stored with progress and must never change. */
data class Lesson(val id: String, val title: Txt, val goal: Txt, val steps: List<Step>)

data class Stage(val id: String, val title: Txt, val summary: Txt, val lessons: List<Lesson>)
