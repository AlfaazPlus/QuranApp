package com.quranapp.android.utils.importing

import com.quranapp.android.utils.miscellenous.isGzip
import okio.Buffer
import okio.BufferedSource
import okio.GzipSource
import okio.Source
import okio.buffer

/** Largest translation or tafsir file the app imports from storage. */
const val MAX_IMPORT_BYTES = 20 * 1024 * 1024

/**
 * Reads the source as UTF-8 text, or throws [ImportException] with [ImportFailure.TOO_LARGE] as
 * soon as the text exceeds [maxBytes]. An oversized file is rejected while it is read instead of
 * being buffered into memory, and gzipped sources are measured after decompression.
 */
fun Source.readImportText(maxBytes: Int = MAX_IMPORT_BYTES): String {
    return buffer().use { source ->
        if (source.isGzip()) {
            GzipSource(source).buffer().use { gzipped -> readLimitedText(gzipped, maxBytes) }
        } else {
            readLimitedText(source, maxBytes)
        }
    }
}

private fun readLimitedText(source: BufferedSource, maxBytes: Int): String {
    val limit = maxBytes.toLong()
    val output = Buffer()
    var total = 0L

    while (true) {
        // Read at most one byte past the limit so oversized input is detected without buffering it.
        val read = source.read(output, minOf(READ_CHUNK_BYTES, limit - total + 1L))
        if (read == -1L) break
        if (read == 0L) continue

        total += read
        if (total > limit) throw ImportException(ImportFailure.TOO_LARGE)
    }

    return output.readUtf8()
}

private const val READ_CHUNK_BYTES = 8192L
