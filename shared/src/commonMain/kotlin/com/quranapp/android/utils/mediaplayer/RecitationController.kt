package com.quranapp.android.utils.mediaplayer

import com.quranapp.android.models.ChapterVersePair
import com.quranapp.android.platform.Platform
import kotlinx.coroutines.flow.StateFlow

/**
 * Platform-independent RecitationController interface.
 * Exposes reactive playback states and dispatches recitation playback/navigation commands.
 * Accessible platform-independently via [Platform.audio.controller].
 */
interface RecitationController {
    val isConnectedState: StateFlow<Boolean>
    val isPlayingState: StateFlow<Boolean>
    val isBufferingState: StateFlow<Boolean>

    val isPlaying: Boolean
    val isLoading: Boolean

    val state: StateFlow<RecitationServiceState>
    val currentVerseState: StateFlow<ChapterVersePair>
    val wordIndexState: StateFlow<Int>
    val playbackModeState: StateFlow<RecitationPlaybackMode>

    val currentPositionMs: Long
    val durationMs: Long

    fun connect()
    fun disconnect()

    fun playControl(verse: ChapterVersePair)
    fun start(verse: ChapterVersePair? = null)
    fun startRange(chapterNo: Int, fromVerse: Int, toVerse: Int, startVerse: Int = fromVerse) {
        val source = registerRangeSource(chapterNo, fromVerse, toVerse) ?: return
        startSet(
            source = source,
            startVerse = ChapterVersePair(chapterNo, startVerse),
        )
    }

    fun playControlRange(verse: ChapterVersePair, fromVerse: Int, toVerse: Int) {
        val source = registerRangeSource(verse.chapterNo, fromVerse, toVerse) ?: return
        playControlSet(
            source = source,
            verse = verse,
        )
    }

    fun startSet(source: VerseSetSource, startVerse: ChapterVersePair? = null)
    fun playControlSet(source: VerseSetSource, verse: ChapterVersePair)
    fun clearMode()
    fun playPause()
    fun pause()
    fun resume()
    fun stop()
    fun seekTo(positionMs: Long)
    fun seekLeft()
    fun seekRight()
    fun previousVerse()
    fun nextVerse()

    fun setSpeed(speed: Float)
    fun setRepeatCount(repeatCount: Int)
    fun setAudioEndBehaviour(behaviour: AudioEndBehaviour)
    fun setAudioOption(option: AudioOption)
    fun setVerseGroupSize(size: Int)
    fun setReciter(id: String, kind: RecitationAudioKind)

    private fun registerRangeSource(
        chapterNo: Int,
        fromVerse: Int,
        toVerse: Int,
    ): VerseSetSource.Registered? {
        if (chapterNo <= 0 || fromVerse <= 0 || toVerse < fromVerse) return null

        val packed = IntArray(toVerse - fromVerse + 1) { offset ->
            VerseSetQueue.packVerse(chapterNo, fromVerse + offset)
        }

        return PlaybackQueueStore.registerPacked(
            key = "range:$chapterNo:$fromVerse:$toVerse",
            packedVerses = packed,
        )
    }

    companion object {
        fun get(): RecitationController = Platform.audio.controller
    }
}
