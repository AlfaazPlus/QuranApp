package com.quranapp.android.study

/** One source excerpt fetched from quran.ai for this question. */
data class StudyEvidence(
    val id: String,
    val edition: String,
    val verseKey: String,
    val kind: String,
    val text: String,
    val url: String,
) {
    /** Human-readable edition name for display. */
    val editionLabel: String
        get() = when (edition) {
            "ar-indopak-nastaleeq" -> "IndoPak Nastaleeq"
            "en-abdel-haleem" -> "Abdel Haleem"
            "ar-jalalayn" -> "al-Jalalayn"
            else -> edition
        }

    val kindLabel: String
        get() = when (kind) {
            "arabic" -> "Arabic text"
            "translation" -> "Translation"
            "tafsir" -> "Tafsir (commentary)"
            else -> kind
        }

    /** Arabic-script sources should be laid out right-to-left. */
    val isRtl: Boolean get() = kind == "arabic" || kind == "tafsir"
}

/** An error whose [message] is safe to show to the user (never contains keys or response bodies). */
class StudyException(message: String) : Exception(message)

/** Hard limits applied to what leaves the device and what is accepted back. Shown to the user. */
object StudyLimits {
    const val MAX_PHRASE_CHARS = 300
    const val MAX_QUESTION_CHARS = 1000
    const val MAX_PRIOR_QUESTIONS = 3
    const val MAX_PRIOR_QUESTION_CHARS = 500
    const val MAX_SOURCE_CHARS = 11_000
    const val MAX_SUMMARY_CHARS = 7_000
    const val MAX_RESPONSE_BYTES = 1_000_000
}
