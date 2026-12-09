package com.quranapp.android.utils.mediaplayer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PlaybackScopeType(val value: String) {
    @SerialName("continuous")
    CONTINUOUS("continuous"),

    @SerialName("set")
    SET("set");

    companion object {
        fun fromValue(value: String): PlaybackScopeType =
            entries.firstOrNull { it.value == value } ?: CONTINUOUS
    }
}

@Serializable
sealed interface VerseSetSource {
    val isValid: Boolean

    @Serializable
    @SerialName("collection")
    data class Collection(val collectionId: Long) : VerseSetSource {
        override val isValid: Boolean
            get() = collectionId > 0L
    }

    @Serializable
    @SerialName("registered")
    data class Registered(val key: String) : VerseSetSource {
        override val isValid: Boolean
            get() = key.isNotBlank()
    }
}

@Serializable
sealed class RecitationPlaybackMode {
    val scopeType: PlaybackScopeType
        get() = when (this) {
            is Continuous -> PlaybackScopeType.CONTINUOUS
            is VerseSet -> PlaybackScopeType.SET
        }

    @Serializable
    data object Continuous : RecitationPlaybackMode()

    @Serializable
    data class VerseSet(
        val source: VerseSetSource,
    ) : RecitationPlaybackMode() {
        val isValid: Boolean
            get() = source.isValid
    }
}

internal object PlaybackQueueHelper {
    suspend fun resolveVerseRange(
        chapterNo: Int,
        fromVerse: Int,
        toVerse: Int,
        chapterVerseCount: suspend (Int) -> Int,
    ): IntRange {
        if (chapterNo <= 0 || fromVerse <= 0 || toVerse < fromVerse) return IntRange.EMPTY

        val count = chapterVerseCount(chapterNo)
        if (count <= 0 || fromVerse > count || toVerse > count) return IntRange.EMPTY

        return fromVerse..toVerse
    }

    fun clampStartVerse(range: IntRange, startVerse: Int?): Int {
        if (range.isEmpty()) return -1
        return if (startVerse != null && startVerse in range) startVerse else range.first
    }
}
