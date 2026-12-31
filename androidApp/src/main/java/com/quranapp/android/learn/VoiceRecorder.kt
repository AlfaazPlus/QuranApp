package com.quranapp.android.learn

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quranapp.android.platform.Platform
import java.io.File

/** One temporary recording for listen-and-compare. It is never uploaded, and [close] deletes it. */
internal class VoiceRecorder(private val context: Context) {
    enum class State { Empty, Recording, Ready, Playing, Failed }

    var state by mutableStateOf(State.Empty)
        private set
    private val file = File(context.cacheDir, "learn_voice.m4a")
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    fun record() {
        release()
        try {
            Platform.audio.controller.pause()
            @Suppress("DEPRECATION")
            val next = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
            recorder = next
            next.setAudioSource(MediaRecorder.AudioSource.MIC)
            next.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            next.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            next.setAudioSamplingRate(44_100)
            next.setAudioEncodingBitRate(96_000)
            next.setMaxDuration(60_000)
            next.setOnInfoListener { _, what, _ -> if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) stop() }
            next.setOutputFile(file.path)
            next.prepare()
            next.start()
            state = State.Recording
        } catch (_: Exception) {
            release()
            state = State.Failed
        }
    }

    fun stop() {
        if (state == State.Playing) {
            player?.release()
            player = null
            state = State.Ready
            return
        }
        val current = recorder ?: return
        recorder = null
        // stop() throws when nothing was captured yet, for example after a double tap.
        val saved = runCatching { current.stop() }.isSuccess
        current.release()
        state = if (saved) State.Ready else State.Empty
    }

    fun play() {
        try {
            Platform.audio.controller.pause()
            player?.release()
            val next = MediaPlayer()
            player = next
            next.setDataSource(file.path)
            next.setOnCompletionListener {
                it.release()
                player = null
                state = State.Ready
            }
            next.prepare()
            next.start()
            state = State.Playing
        } catch (_: Exception) {
            release()
            state = State.Failed
        }
    }

    private fun release() {
        runCatching { recorder?.release() }
        recorder = null
        runCatching { player?.release() }
        player = null
    }

    fun close() {
        release()
        file.delete()
        state = State.Empty
    }
}
