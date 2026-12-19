package com.quranapp.android.utils.importing

import okio.Buffer
import okio.GzipSink
import okio.Source
import okio.buffer
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportTextTest {
    @Test
    fun plainTextIsRead() {
        val text = """{"suras":[{"index":1,"ayas":[]}]}"""
        val source: Source = Buffer().writeUtf8(text)

        assertEquals(text, source.readImportText())
    }

    @Test
    fun gzippedTextIsRead() {
        val text = """{"suras":[{"index":1,"ayas":[]}]}"""
        val compressed = Buffer()
        GzipSink(compressed).buffer().use { it.writeUtf8(text) }

        val source: Source = compressed

        assertEquals(text, source.readImportText())
    }

    @Test
    fun textAtTheLimitIsAccepted() {
        val text = "x".repeat(1024)
        val source: Source = Buffer().writeUtf8(text)

        assertEquals(text, source.readImportText(maxBytes = 1024))
    }

    @Test
    fun textOverTheLimitIsRejected() {
        val source: Source = Buffer().writeUtf8("x".repeat(1024))

        val error = failureOf { source.readImportText(maxBytes = 1023) }

        assertEquals(ImportFailure.TOO_LARGE, error.failure)
    }

    @Test
    fun gzippedTextOverTheLimitIsRejected() {
        val compressed = Buffer()
        GzipSink(compressed).buffer().use { it.writeUtf8("x".repeat(4096)) }

        val source: Source = compressed

        val error = failureOf { source.readImportText(maxBytes = 1024) }

        assertEquals(ImportFailure.TOO_LARGE, error.failure)
    }

    private fun failureOf(block: () -> Unit): ImportException = try {
        block()
        throw AssertionError("Expected import failure")
    } catch (error: ImportException) {
        error
    }
}
