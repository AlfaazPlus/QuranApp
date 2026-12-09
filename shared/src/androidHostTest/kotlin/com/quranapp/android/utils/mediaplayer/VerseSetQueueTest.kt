package com.quranapp.android.utils.mediaplayer

import com.quranapp.android.models.ChapterVersePair
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseSetQueueTest {

    @After
    fun tearDown() {
        PlaybackQueueStore.clear()
    }

    @Test
    fun `pack and unpack preserves chapter and verse`() {
        val packed = VerseSetQueue.packVerse(114, 6)
        assertEquals(114, VerseSetQueue.unpackChapter(packed))
        assertEquals(6, VerseSetQueue.unpackVerse(packed))

        val maxVerse = VerseSetQueue.packVerse(2, 286)
        assertEquals(2, VerseSetQueue.unpackChapter(maxVerse))
        assertEquals(286, VerseSetQueue.unpackVerse(maxVerse))
    }

    @Test
    fun `empty packed array returns null queue`() {
        val mode = RecitationPlaybackMode.VerseSet(VerseSetSource.Collection(1L))
        assertNull(VerseSetQueue.fromPacked(mode, IntArray(0)))
    }

    @Test
    fun `walks contiguous chapter runs and transitions cleanly`() {
        val mode = RecitationPlaybackMode.VerseSet(VerseSetSource.Collection(42L))
        val packed = intArrayOf(
            VerseSetQueue.packVerse(2, 255),
            VerseSetQueue.packVerse(2, 286),
            VerseSetQueue.packVerse(18, 10),
            VerseSetQueue.packVerse(2, 1),
        )

        val queue = VerseSetQueue.fromPacked(mode, packed)!!
        assertEquals(4, queue.size)
        assertEquals(2, queue.currentChapter())
        assertEquals(listOf(255, 286), queue.currentRunVerses().toList())
        assertTrue(queue.hasNextRun())

        assertTrue(queue.advanceToNextRun())
        assertEquals(18, queue.currentChapter())
        assertEquals(listOf(10), queue.currentRunVerses().toList())
        assertTrue(queue.hasNextRun())

        assertTrue(queue.advanceToNextRun())
        assertEquals(2, queue.currentChapter())
        assertEquals(listOf(1), queue.currentRunVerses().toList())
        assertFalse(queue.hasNextRun())
        assertFalse(queue.advanceToNextRun())

        assertFalse(queue.resetToStart())
        assertEquals(ChapterVersePair(2, 255), queue.currentVerse())
        assertTrue(queue.resetToStart())
    }

    @Test
    fun `starts at requested verse and supports next previous and sync`() {
        val mode = RecitationPlaybackMode.VerseSet(VerseSetSource.Registered("ref:test"))
        val packed = intArrayOf(
            VerseSetQueue.packVerse(1, 1),
            VerseSetQueue.packVerse(2, 255),
            VerseSetQueue.packVerse(2, 286),
            VerseSetQueue.packVerse(112, 1),
        )

        val queue = VerseSetQueue.fromPacked(
            mode = mode,
            packedEntries = packed,
            startVerse = ChapterVersePair(2, 255),
        )!!

        assertEquals(ChapterVersePair(2, 255), queue.currentVerse())
        assertEquals(listOf(255, 286), queue.currentRunVerses().toList())

        assertTrue(queue.syncToVerse(2, 286))
        assertEquals(ChapterVersePair(2, 286), queue.currentVerse())

        assertTrue(queue.moveToNext())
        assertEquals(ChapterVersePair(112, 1), queue.currentVerse())
        assertFalse(queue.moveToNext())

        assertTrue(queue.moveToPrevious())
        assertEquals(ChapterVersePair(2, 286), queue.currentVerse())
        assertTrue(queue.moveToPrevious())
        assertEquals(ChapterVersePair(2, 255), queue.currentVerse())
        assertTrue(queue.moveToPrevious())
        assertEquals(ChapterVersePair(1, 1), queue.currentVerse())
        assertFalse(queue.moveToPrevious())
    }

    @Test
    fun `PlaybackQueueStore bounds capacity and evicts oldest entry`() {
        val s1 = PlaybackQueueStore.register("k1", listOf(ChapterVersePair(1, 1)))
        val s2 = PlaybackQueueStore.register("k2", listOf(ChapterVersePair(2, 1)))
        PlaybackQueueStore.register("k3", listOf(ChapterVersePair(3, 1)))
        PlaybackQueueStore.register("k4", listOf(ChapterVersePair(4, 1)))
        val s5 = PlaybackQueueStore.register("k5", listOf(ChapterVersePair(5, 1)))

        assertEquals(VerseSetSource.Registered("k1"), s1)
        assertNull(PlaybackQueueStore.get(s1.key))
        assertNotNull(PlaybackQueueStore.get(s2.key))
        assertNotNull(PlaybackQueueStore.get(s5.key))
    }
}
