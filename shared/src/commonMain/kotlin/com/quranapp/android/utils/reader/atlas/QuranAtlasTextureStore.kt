@file:OptIn(kotlin.concurrent.atomics.ExperimentalAtomicApi::class)

package com.quranapp.android.utils.reader.atlas

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import kotlin.concurrent.atomics.AtomicReference

/** One bundled page is about 4096×4096 alpha. Reject anything larger before decoding. */
const val MAX_ATLAS_PAGE_PIXELS = 20L * 1024L * 1024L

private const val DEFAULT_MAX_CACHED_PAGES = 8

interface AtlasPageListener {
    fun onDecoded(index: Int)
    fun onEvicted(pixels: AtlasPixels) {}
    fun onCleared() {}
}

private class TextureStoreState(
    val generation: Int,
    val pages: Map<Int, AtlasPixels>,
)

private class PublishResult(
    val published: Boolean,
    val evicted: AtlasPixels?,
)

/**
 * Decoded atlas pages for one bundle.
 *
 * Pages stay as one alpha mask. Android fills that mask from short strips, so a
 * grayscale page is not decoded as a full-color bitmap. Glyph rectangles stay in
 * the PNG's pixel space: a failed decode is not retried at a smaller size.
 */
class QuranAtlasTextureStore(
    private val filesByIndex: Map<Int, Path>,
    private val maxPagePixels: Long = MAX_ATLAS_PAGE_PIXELS,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
    maxCachedPages: Int = DEFAULT_MAX_CACHED_PAGES,
) {
    private val maxCachedPages = maxCachedPages.coerceAtLeast(1)

    val size: Int = filesByIndex.size

    val onlyIndex: Int? = filesByIndex.keys.singleOrNull()

    private val mutex = Mutex()
    private val state = AtomicReference(TextureStoreState(0, emptyMap()))
    private val listeners = AtomicReference<List<AtlasPageListener>>(emptyList())
    private val mainPoster = MainPoster()

    fun cached(index: Int): AtlasPixels? = state.load().pages[index]

    /**
     * Decode on the caller thread. Export and the widget rasterizer call this
     * off the main thread. The reader only draws [cached] pages.
     */
    fun load(index: Int): AtlasPixels? {
        cached(index)?.let {
            touch(index)
            return it
        }

        return runBlocking(Dispatchers.IO) {
            decodeOnIo(index)
        }
    }

    suspend fun decode(index: Int): AtlasPixels? {
        cached(index)?.let {
            touch(index)
            return it
        }

        return withContext(Dispatchers.IO) {
            decodeOnIo(index)
        }
    }

    private suspend fun decodeOnIo(index: Int): AtlasPixels? {
        cached(index)?.let {
            touch(index)
            return it
        }

        val generation = state.load().generation
        var created = false
        var evicted: AtlasPixels? = null

        val pixels = mutex.withLock {
            cached(index)?.let {
                touch(index)
                return@withLock it
            }

            val decoded = read(index) ?: return@withLock null
            val result = publish(generation, index, decoded)

            if (!result.published) {
                decoded.release()
                null
            } else {
                created = true
                evicted = result.evicted
                decoded
            }
        } ?: return null

        evicted?.let(::releaseOnMain)

        if (created && cached(index) === pixels) {
            notifyDecoded(index)
        }

        return pixels
    }

    suspend fun prefetch(indices: Collection<Int>) {
        if (indices.isEmpty()) return

        val pending = LinkedHashSet<Int>(indices.size)

        for (index in indices) {
            if (cached(index) == null) {
                pending.add(index)
            } else {
                touch(index)
            }
        }

        for (index in pending) {
            decode(index)
        }
    }

    fun addListener(listener: AtlasPageListener, replay: Boolean = true) {
        while (true) {
            val current = listeners.load()

            if (current.any { it === listener }) return

            if (listeners.compareAndSet(current, current + listener)) break
        }

        if (!replay) return

        for (index in state.load().pages.keys) {
            listener.onDecoded(index)
        }
    }

    fun removeListener(listener: AtlasPageListener) {
        while (true) {
            val current = listeners.load()
            val next = current.filterNot { it === listener }

            if (next.size == current.size) return

            if (listeners.compareAndSet(current, next)) return
        }
    }

    fun remove(index: Int) {
        while (true) {
            val current = state.load()
            val removed = current.pages[index] ?: return

            val next = TextureStoreState(
                generation = current.generation,
                pages = current.pages - index,
            )

            if (state.compareAndSet(current, next)) {
                releaseOnMain(removed)
                return
            }
        }
    }

    fun clear() {
        while (true) {
            val current = state.load()
            val next = TextureStoreState(
                generation = current.generation + 1,
                pages = emptyMap(),
            )

            if (!state.compareAndSet(current, next)) continue

            val cleared = current.pages.values
            notifyCleared()

            if (cleared.isNotEmpty()) {
                mainPoster.post {
                    for (pixels in cleared) {
                        pixels.release()
                    }
                }
            }
            return
        }
    }

    private fun read(index: Int): AtlasPixels? {
        val file = filesByIndex[index] ?: return null

        val fileSize = try {
            fileSystem.metadataOrNull(file)?.size
        } catch (_: Exception) {
            null
        } ?: return null

        if (fileSize <= 0L) return null

        val dimensions = readPngDimensions(file, fileSystem) ?: return null

        if (dimensions.pixels <= 0L || dimensions.pixels > maxPagePixels) {
            return null
        }

        return decodeAtlasPage(
            file = file,
            width = dimensions.width,
            height = dimensions.height,
            colorType = dimensions.colorType,
        )
    }

    private fun touch(index: Int) {
        while (true) {
            val current = state.load()
            val existing = current.pages[index] ?: return

            if (current.pages.size <= 1 || current.pages.keys.lastOrNull() == index) return

            val next = TextureStoreState(
                generation = current.generation,
                pages = (current.pages - index) + (index to existing),
            )

            if (state.compareAndSet(current, next)) return
        }
    }

    private fun publish(generation: Int, index: Int, pixels: AtlasPixels): PublishResult {
        while (true) {
            val current = state.load()

            if (current.generation != generation) {
                return PublishResult(published = false, evicted = null)
            }

            val existing = current.pages[index]
            val base = if (existing != null) current.pages - index else current.pages
            var evicted: AtlasPixels? = null

            val trimmed = if (existing == null && base.size >= maxCachedPages) {
                val oldestKey = base.keys.firstOrNull()
                if (oldestKey != null) {
                    evicted = base[oldestKey]
                    base - oldestKey
                } else {
                    base
                }
            } else {
                base
            }

            val next = TextureStoreState(
                generation = current.generation,
                pages = trimmed + (index to pixels),
            )

            if (state.compareAndSet(current, next)) {
                return PublishResult(published = true, evicted = evicted ?: existing)
            }
        }
    }

    private fun releaseOnMain(pixels: AtlasPixels) {
        notifyEvicted(pixels)
        mainPoster.post {
            pixels.release()
        }
    }

    private fun notifyDecoded(index: Int) {
        val snapshot = listeners.load()

        for (listener in snapshot) {
            listener.onDecoded(index)
        }
    }

    private fun notifyEvicted(pixels: AtlasPixels) {
        val snapshot = listeners.load()

        for (listener in snapshot) {
            listener.onEvicted(pixels)
        }
    }

    private fun notifyCleared() {
        val snapshot = listeners.load()

        for (listener in snapshot) {
            listener.onCleared()
        }
    }
}
