package com.quranapp.android.learn

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quranapp.android.R
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.mediaplayer.WbwAudioRepository
import com.quranapp.android.utils.quran.QuranMeta

internal fun pronunciationUrl(word: String): String? {
    val parts = word.split(':', limit = 4)
    if (parts.size != 3 || parts.any { it.length !in 1..3 || !it.all(Char::isDigit) }) return null
    val (surah, ayah, position) = parts.map { it.toIntOrNull() ?: return null }
    if (!QuranMeta.isChapterValid(surah) || ayah !in 1..286 || position < 1) return null
    return WbwAudioRepository.prepareOneOffWordAudioUrl(surah, ayah, appWordIndex = position - 1)
}

internal val letterRecordings = mapOf(
    "ء" to R.raw.learn_letter_0621,
    "ا" to R.raw.learn_letter_0627,
    "ب" to R.raw.learn_letter_0628,
    "ت" to R.raw.learn_letter_062a,
    "ث" to R.raw.learn_letter_062b,
    "ج" to R.raw.learn_letter_062c,
    "ح" to R.raw.learn_letter_062d,
    "خ" to R.raw.learn_letter_062e,
    "د" to R.raw.learn_letter_062f,
    "ذ" to R.raw.learn_letter_0630,
    "ر" to R.raw.learn_letter_0631,
    "ز" to R.raw.learn_letter_0632,
    "س" to R.raw.learn_letter_0633,
    "ش" to R.raw.learn_letter_0634,
    "ص" to R.raw.learn_letter_0635,
    "ض" to R.raw.learn_letter_0636,
    "ط" to R.raw.learn_letter_0637,
    "ظ" to R.raw.learn_letter_0638,
    "ع" to R.raw.learn_letter_0639,
    "غ" to R.raw.learn_letter_063a,
    "ف" to R.raw.learn_letter_0641,
    "ق" to R.raw.learn_letter_0642,
    "ك" to R.raw.learn_letter_0643,
    "ل" to R.raw.learn_letter_0644,
    "م" to R.raw.learn_letter_0645,
    "ن" to R.raw.learn_letter_0646,
    "ه" to R.raw.learn_letter_0647,
    "و" to R.raw.learn_letter_0648,
    "ي" to R.raw.learn_letter_064a,
)

internal enum class AudioStatus { Ready, Loading, Playing, Stopped, Finished, Failed }

internal class WordPlayback {
    var status by mutableStateOf(AudioStatus.Ready)
        private set
    var speedSupported by mutableStateOf(true)
        private set
    private var player: MediaPlayer? = null
    private var playingSlow = false

    fun play(url: String, slow: Boolean) = play(slow) { it.setDataSource(url) }

    fun play(context: Context, resource: Int, slow: Boolean) = play(slow) { player ->
        context.resources.openRawResourceFd(resource).use { file ->
            player.setDataSource(file.fileDescriptor, file.startOffset, file.length)
        }
    }

    private fun play(slow: Boolean, load: (MediaPlayer) -> Unit) {
        try {
            val prepared = player
            if (status == AudioStatus.Finished && prepared != null) {
                start(prepared, slow)
                return
            }
            if (prepared != null) return
            status = AudioStatus.Loading
            val audio = MediaPlayer()
            player = audio
            audio.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            audio.setOnErrorListener { source, _, _ ->
                if (source === player) release(AudioStatus.Failed)
                true
            }
            audio.setOnCompletionListener { source ->
                if (source === player) status = AudioStatus.Finished
            }
            audio.setOnPreparedListener { source ->
                if (source === player) start(source, slow)
            }
            load(audio)
            audio.prepareAsync()
        } catch (_: Exception) {
            release(AudioStatus.Failed)
        }
    }

    private fun start(audio: MediaPlayer, slow: Boolean) {
        try {
            Platform.audio.controller.pause()
            // A nonzero speed also starts prepared audio. Leave normal playback alone.
            if (slow != playingSlow) {
                try {
                    audio.playbackParams = PlaybackParams().setPitch(1f).setSpeed(if (slow) 0.75f else 1f)
                    playingSlow = slow
                } catch (unsupported: IllegalArgumentException) {
                    speedSupported = false
                    if (playingSlow) throw unsupported
                    audio.start()
                }
            } else {
                audio.start()
            }
            status = AudioStatus.Playing
        } catch (_: RuntimeException) {
            release(AudioStatus.Failed)
        }
    }

    fun stop() {
        if (player != null) release(AudioStatus.Stopped)
    }

    fun timeout() {
        if (status == AudioStatus.Loading) release(AudioStatus.Failed)
    }

    private fun release(next: AudioStatus) {
        val previous = player
        player = null
        playingSlow = false
        previous?.release()
        status = next
    }
}