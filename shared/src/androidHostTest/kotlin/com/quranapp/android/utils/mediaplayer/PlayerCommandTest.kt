package com.quranapp.android.utils.mediaplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerCommandTest {

    @Test
    fun `SeekToPositionCommand accepts ACTION_SEEK_RIGHT, ACTION_SEEK_LEFT, and non-negative positions`() {
        assertEquals(-1L, SeekToPositionCommand.ACTION_SEEK_RIGHT)
        assertEquals(-2L, SeekToPositionCommand.ACTION_SEEK_LEFT)

        val validCommands = listOf(
            SeekToPositionCommand(SeekToPositionCommand.ACTION_SEEK_RIGHT),
            SeekToPositionCommand(SeekToPositionCommand.ACTION_SEEK_LEFT),
            SeekToPositionCommand(0L),
            SeekToPositionCommand(5_000L),
            SeekToPositionCommand(Long.MAX_VALUE),
        )

        validCommands.forEach { command ->
            assertEquals(command, command.validated())
            assertEquals(command, decodePlayerCommand(command.encode()))
        }
    }

    @Test
    fun `SeekToPositionCommand rejects negative values other than seek actions`() {
        val invalidPositions = listOf(-3L, -4L, -100L, Long.MIN_VALUE)

        invalidPositions.forEach { positionMs ->
            val command = SeekToPositionCommand(positionMs)
            assertNull(command.validated())
            assertNull(decodePlayerCommand(command.encode()))
        }
    }
}
