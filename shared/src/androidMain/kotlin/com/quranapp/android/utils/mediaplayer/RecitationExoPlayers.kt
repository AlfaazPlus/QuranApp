package com.quranapp.android.utils.mediaplayer

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.upstream.DefaultAllocator
import com.alfaazplus.peacedesign.device.DeviceTier
import com.quranapp.android.platform.Platform

/**
 * Shared ExoPlayer helpers tuned for speech/recitation across device tiers.
 */
@OptIn(UnstableApi::class)
object RecitationExoPlayers {
    private const val BUFFER_FOR_PLAYBACK_MS = 1_000
    private const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 2_000

    fun createAudioLoadControl(): DefaultLoadControl {
        val [minBufferMs, maxBufferMs, targetBufferBytes] = when (Platform.environment.deviceProfile.tier) {
            DeviceTier.LOW -> Triple(8_000, 16_000, 2 * 1024 * 1024)
            DeviceTier.MEDIUM -> Triple(12_000, 24_000, 4 * 1024 * 1024)
            DeviceTier.HIGH -> Triple(15_000, 30_000, 8 * 1024 * 1024)
        }

        return DefaultLoadControl.Builder()
            .setAllocator(DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE))
            .setBufferDurationsMs(
                minBufferMs,
                maxBufferMs,
                BUFFER_FOR_PLAYBACK_MS,
                BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
            )
            .setTargetBufferBytes(targetBufferBytes)
            .build()
    }

    fun isOutOfMemoryError(error: Throwable?): Boolean {
        var current = error

        while (current != null) {
            if (current is OutOfMemoryError) return true

            current = current.cause
        }

        return false
    }
}
