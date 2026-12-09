package com.quranapp.android.utils.mediaplayer

import com.quranapp.android.models.ChapterVersePair
import com.quranapp.android.platform.platformSynchronized
import com.quranapp.android.repository.QuranRepository
import com.quranapp.android.repository.UserRepository
import com.quranapp.android.utils.quran.QuranMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Compact, allocation-free representation of an ordered verse set.
 * Each entry packs `(chapterNo shl 16) or (verseNo and 0xFFFF)` into a primitive [Int].
 *
 * Playback walks contiguous same-chapter runs so only one chapter's audio and
 * [VerseClipPlan] are ever resolved and loaded into ExoPlayer at a time.
 */
internal class VerseSetQueue private constructor(
    val mode: RecitationPlaybackMode.VerseSet,
    private val entries: IntArray,
    initialIndex: Int,
) {
    var currentIndex: Int = initialIndex
        private set

    private var runStart: Int = 0
    private var runEnd: Int = 0

    init {
        recomputeRunBounds()
    }

    val size: Int get() = entries.size

    fun currentChapter(): Int = unpackChapter(entries[currentIndex])

    fun currentVerseNo(): Int = unpackVerse(entries[currentIndex])

    fun currentVerse(): ChapterVersePair =
        ChapterVersePair(currentChapter(), currentVerseNo())

    fun currentRunVerses(): IntArray {
        val count = runEnd - runStart + 1
        return IntArray(count) { offset -> unpackVerse(entries[runStart + offset]) }
    }

    fun isInCurrentRun(chapterNo: Int): Boolean =
        currentChapter() == chapterNo

    fun isSameRun(other: VerseSetQueue): Boolean =
        mode == other.mode &&
            runStart == other.runStart &&
            runEnd == other.runEnd &&
            currentChapter() == other.currentChapter()

    fun hasNextRun(): Boolean = runEnd < entries.lastIndex

    /**
     * Advances to the first verse of the next chapter run.
     * Returns `false` if already in the final run.
     */
    fun advanceToNextRun(): Boolean {
        if (!hasNextRun()) return false
        currentIndex = runEnd + 1
        recomputeRunBounds()
        return true
    }

    /**
     * Resets the cursor back to the first verse of the set.
     * Returns `true` if the cursor was already in the first chapter run.
     */
    fun resetToStart(): Boolean {
        val wasInFirstRun = runStart == 0
        currentIndex = 0
        if (!wasInFirstRun) {
            recomputeRunBounds()
        }
        return wasInFirstRun
    }

    /**
     * Moves one verse forward in the set.
     * Returns `true` if moved, or `false` if already at the last verse.
     */
    fun moveToNext(): Boolean {
        if (currentIndex >= entries.lastIndex) return false
        currentIndex++
        if (currentIndex > runEnd) {
            recomputeRunBounds()
        }
        return true
    }

    /**
     * Moves one verse backward in the set.
     * Returns `true` if moved, or `false` if already at the first verse.
     */
    fun moveToPrevious(): Boolean {
        if (currentIndex <= 0) return false
        currentIndex--
        if (currentIndex < runStart) {
            recomputeRunBounds()
        }
        return true
    }

    /**
     * Updates [currentIndex] to match ExoPlayer's current verse within the active run.
     * Falls back to a full scan only if not found in the active run.
     */
    fun syncToVerse(chapterNo: Int, verseNo: Int): Boolean {
        val target = packVerse(chapterNo, verseNo)
        if (entries[currentIndex] == target) return true

        for (i in runStart..runEnd) {
            if (entries[i] == target) {
                currentIndex = i
                return true
            }
        }

        for (i in entries.indices) {
            if (entries[i] == target) {
                currentIndex = i
                recomputeRunBounds()
                return true
            }
        }

        return false
    }

    fun jumpToVerse(verse: ChapterVersePair?): Boolean {
        if (verse == null || !verse.isValid) {
            if (currentIndex != 0) {
                currentIndex = 0
                recomputeRunBounds()
            }
            return true
        }

        val target = packVerse(verse.chapterNo, verse.verseNo)
        for (i in entries.indices) {
            if (entries[i] == target) {
                currentIndex = i
                recomputeRunBounds()
                return true
            }
        }

        return false
    }

    private fun recomputeRunBounds() {
        val chapterNo = unpackChapter(entries[currentIndex])

        var start = currentIndex
        while (start > 0 && unpackChapter(entries[start - 1]) == chapterNo) {
            start--
        }

        var end = currentIndex
        while (end < entries.lastIndex && unpackChapter(entries[end + 1]) == chapterNo) {
            end++
        }

        runStart = start
        runEnd = end
    }

    companion object {
        fun packVerse(chapterNo: Int, verseNo: Int): Int =
            (chapterNo shl 16) or (verseNo and 0xFFFF)

        fun unpackChapter(packed: Int): Int = packed ushr 16

        fun unpackVerse(packed: Int): Int = packed and 0xFFFF

        fun fromPacked(
            mode: RecitationPlaybackMode.VerseSet,
            packedEntries: IntArray,
            startVerse: ChapterVersePair? = null,
        ): VerseSetQueue? {
            if (packedEntries.isEmpty()) return null

            var startIndex = 0
            if (startVerse != null && startVerse.isValid) {
                val target = packVerse(startVerse.chapterNo, startVerse.verseNo)
                val idx = packedEntries.indexOfFirst { it == target }
                if (idx >= 0) startIndex = idx
            }

            return VerseSetQueue(mode, packedEntries, startIndex)
        }

        suspend fun resolve(
            mode: RecitationPlaybackMode.VerseSet,
            startVerse: ChapterVersePair?,
            quranRepo: QuranRepository,
            userRepo: UserRepository,
        ): VerseSetQueue? {
            val packed = when (val source = mode.source) {
                is VerseSetSource.Collection -> withContext(Dispatchers.IO) {
                    val items = userRepo.getCollectionItemsList(source.collectionId)
                    val verseCountCache = IntArray(QuranMeta.chapterRange.last + 1) { -1 }
                    val buffer = IntArray(items.size)
                    var count = 0

                    for (item in items) {
                        val ch = item.chapterNo
                        if (!QuranMeta.isChapterValid(ch) || item.verseNo <= 0) continue

                        var chVerseCount = verseCountCache[ch]
                        if (chVerseCount < 0) {
                            chVerseCount = quranRepo.getChapterVerseCount(ch)
                            verseCountCache[ch] = chVerseCount
                        }

                        if (item.verseNo <= chVerseCount) {
                            buffer[count++] = packVerse(ch, item.verseNo)
                        }
                    }
                    if (count == buffer.size) buffer else buffer.copyOf(count)
                }

                is VerseSetSource.Registered -> {
                    PlaybackQueueStore.get(source.key) ?: IntArray(0)
                }
            }

            return fromPacked(mode, packed, startVerse)
        }
    }
}

/**
 * Bounded in-process store for ad-hoc verse sets (e.g. ReferenceScreen, search results).
 * Avoids serializing large verse lists through MediaSession Binder Bundles.
 */
object PlaybackQueueStore {
    private const val MAX_ENTRIES = 4
    private val lock = Any()
    private val entries = ArrayList<Pair<String, IntArray>>(MAX_ENTRIES)

    fun register(key: String, verses: List<ChapterVersePair>): VerseSetSource.Registered {
        val validCount = verses.count { it.isValid }
        val packed = IntArray(validCount)
        var i = 0
        for (v in verses) {
            if (v.isValid) {
                packed[i++] = VerseSetQueue.packVerse(v.chapterNo, v.verseNo)
            }
        }
        return registerPacked(key, packed)
    }

    fun registerPacked(key: String, packedVerses: IntArray): VerseSetSource.Registered {
        require(key.isNotBlank()) { "Queue key must not be blank" }

        platformSynchronized(lock) {
            val existingIdx = entries.indexOfFirst { it.first == key }
            if (existingIdx >= 0) {
                entries.removeAt(existingIdx)
            } else if (entries.size >= MAX_ENTRIES) {
                entries.removeAt(0)
            }
            entries.add(key to packedVerses)
        }
        return VerseSetSource.Registered(key)
    }

    internal fun get(key: String): IntArray? =
        platformSynchronized(lock) {
            val idx = entries.indexOfFirst { it.first == key }
            if (idx < 0) return@platformSynchronized null
            val entry = entries[idx]
            if (idx != entries.lastIndex) {
                entries.removeAt(idx)
                entries.add(entry)
            }
            entry.second
        }

    internal fun clear() {
        platformSynchronized(lock) {
            entries.clear()
        }
    }
}
