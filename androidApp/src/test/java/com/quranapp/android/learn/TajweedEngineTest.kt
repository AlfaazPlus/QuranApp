package com.quranapp.android.learn

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

/** Runs the engine over the bundled text. The dump can be compared with another tajweed source. */
class TajweedEngineTest {
    @Test fun colorsWholeQuran() {
        val verses = quranWords()
        val out = File("build/tajweed-dump.tsv").apply { parentFile?.mkdirs() }
        out.bufferedWriter().use { w ->
            verses.forEach { (ayah, words) ->
                val marks = TajweedEngine.mark(words)
                marks.forEach { assertTrue("$ayah $it", it.end <= words[it.word].length && it.start < it.end) }
                marks.forEach { w.write("${ayah / 1000}:${ayah % 1000}\t${it.word + 1}\t${it.hue}\t${words[it.word].substring(it.start, it.end)}\n") }
            }
        }
    }
}

internal fun quranWords(): Map<Int, List<String>> = ZipFile("../shared/src/commonMain/composeResources/files/atlas/uthmani/6x.zip").use { zip ->
    zip.getInputStream(zip.getEntry("ayah_words.tsv")).bufferedReader().readLines().drop(1).map { it.split('\t') }
        .groupBy({ it[0].toInt() }, { it[2] })
}
