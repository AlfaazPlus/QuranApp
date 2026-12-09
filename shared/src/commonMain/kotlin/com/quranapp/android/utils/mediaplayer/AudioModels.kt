package com.quranapp.android.utils.mediaplayer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AudioOption(val value: String) {
    @SerialName("only_quran")
    ONLY_QURAN("only_quran"),

    @SerialName("only_translation")
    ONLY_TRANSLATION("only_translation"),

    @SerialName("both")
    BOTH("both");

    companion object {
        val DEFAULT = ONLY_QURAN

        fun fromValue(value: String): AudioOption {
            return entries.firstOrNull { it.value == value } ?: DEFAULT
        }
    }
}

@Serializable
data class PlayerSettings(
    val speed: Float = 1.0f,
    val repeatCount: Int = 1,
    val audioEndBehaviour: AudioEndBehaviour = AudioEndBehaviour.DEFAULT,
    val audioOption: AudioOption = AudioOption.DEFAULT,
    val reciter: String? = null,
    val translationReciter: String? = null,
)

@Serializable
data class AudioResolutionRequest(
    val chapterNo: Int,
    val settings: PlayerSettings,
)

/**
 * Action taken when the active playback scope finishes (end of chapter in
 * [RecitationPlaybackMode.Continuous], or end of the set in [RecitationPlaybackMode.VerseSet]).
 */
@Serializable
enum class AudioEndBehaviour(val value: String) {
    /** Stop playback at the end of the current chapter or verse set. */
    @SerialName("stop_playback")
    STOP_PLAYBACK("stop_playback"),

    /**
     * Continue to the next chapter in [RecitationPlaybackMode.Continuous], or exit
     * [RecitationPlaybackMode.VerseSet] and continue from the verse after the set's last verse.
     */
    @SerialName("next_chapter")
    NEXT_CHAPTER("next_chapter"),

    /**
     * Repeat the current chapter from verse 1 in [RecitationPlaybackMode.Continuous], or
     * repeat the active [RecitationPlaybackMode.VerseSet] from its first verse.
     */
    @SerialName("repeat_chapter")
    REPEAT_CHAPTER("repeat_chapter");

    companion object {
        val DEFAULT = STOP_PLAYBACK

        fun fromValue(value: String): AudioEndBehaviour {
            return entries.firstOrNull { it.value == value } ?: DEFAULT
        }
    }
}

@Serializable
enum class RecitationAudioKind(val type: String) {
    @SerialName("quran")
    QURAN("quran"),

    @SerialName("transl")
    TRANSLATION("transl");

    companion object {
        fun fromType(type: String): RecitationAudioKind? =
            entries.firstOrNull { it.type == type }
    }
}
