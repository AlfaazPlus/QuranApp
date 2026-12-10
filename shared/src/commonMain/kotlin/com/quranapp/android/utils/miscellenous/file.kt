package com.quranapp.android.utils.miscellenous

import okio.BufferedSource
import okio.FileSystem
import okio.GzipSource
import okio.Path
import okio.Source
import okio.buffer

fun Path.isGzip(): Boolean {
    return FileSystem.SYSTEM.source(this).buffer().use { source ->
        source.isGzip()
    }
}

fun Source.isGzip(): Boolean {
    return buffer().isGzip()
}

fun BufferedSource.isGzip(): Boolean =
    peek().use {
        it.request(2) &&
            it.readByte() == 0x1f.toByte() &&
            it.readByte() == 0x8b.toByte()
    }

fun ByteArray.isGzip(): Boolean =
    size >= 2 && this[0] == 0x1f.toByte() && this[1] == 0x8b.toByte()

fun Source.readTextMaybeGzipped(): String {
    return buffer().use { source ->
        if (source.isGzip()) {
            GzipSource(source).buffer().use { it.readUtf8() }
        } else {
            source.readUtf8()
        }
    }
}
