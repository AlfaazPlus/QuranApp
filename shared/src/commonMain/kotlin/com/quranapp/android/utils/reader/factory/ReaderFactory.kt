package com.quranapp.android.utils.reader.factory

import com.quranapp.android.db.entities.user.ReadHistoryEntity
import com.quranapp.android.models.ChapterVersePair
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.reader.ReaderMode
import com.quranapp.android.utils.quran.QuranMeta
import com.quranapp.android.utils.reader.QuranScriptVariant
import com.quranapp.android.utils.reader.ReadType
import com.quranapp.android.utils.reader.ReaderIntentData
import com.quranapp.android.utils.reader.ReaderLaunchParams

class ReaderLaunchBuilder internal constructor(
    private val data: ReaderIntentData,
) {
    var readerMode: ReaderMode? = null
    var slugs: Set<String>? = null
    var mainHistoryId: Long? = null
    var enableVerseSync: Boolean = false

    internal fun build(): ReaderLaunchParams = ReaderLaunchParams(
        data = data,
        readerMode = readerMode,
        slugs = slugs,
        mainHistoryId = mainHistoryId,
        enableVerseSync = enableVerseSync,
    )
}

object ReaderFactory {
    private inline fun build(
        data: ReaderIntentData,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams = ReaderLaunchBuilder(data).apply(configure).build()

    fun empty(): ReaderLaunchParams =
        chapter(chapterNo = 1)

    fun chapter(
        chapterNo: Int,
        initialVerse: ChapterVersePair? = null,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams = build(
        ReaderIntentData.FullChapter(chapterNo, initialVerse),
        configure,
    )

    fun verse(
        chapterNo: Int,
        verseNo: Int,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams = chapter(
        chapterNo = chapterNo,
        initialVerse = ChapterVersePair(chapterNo, verseNo),
        configure = configure,
    )

    fun verseRange(
        chapterNo: Int,
        fromVerse: Int,
        toVerse: Int? = null,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams = chapter(
        chapterNo = chapterNo,
        initialVerse = ChapterVersePair(chapterNo, fromVerse),
        configure = configure,
    )

    fun juz(
        juzNo: Int,
        initialVerse: ChapterVersePair? = null,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams = build(
        ReaderIntentData.FullJuz(juzNo, initialVerse),
        configure,
    )

    fun hizb(
        hizbNo: Int,
        initialVerse: ChapterVersePair? = null,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams = build(
        ReaderIntentData.FullHizb(hizbNo, initialVerse),
        configure,
    )

    fun mushafPage(
        mushafCode: String,
        mushafVariant: QuranScriptVariant?,
        pageNo: Int,
        initialVerse: ChapterVersePair? = null,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams = build(
        ReaderIntentData.MushafPage(
            mushafCode = mushafCode,
            mushafVariant = mushafVariant,
            pageNo = pageNo,
            initialVerse = initialVerse,
        ),
    ) {
        readerMode = ReaderMode.Reading
        configure()
    }

    suspend fun mushafPage(
        pageNo: Int,
        initialVerse: ChapterVersePair? = null,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams = mushafPage(
        mushafCode = ReaderPreferences.getQuranScript(),
        mushafVariant = ReaderPreferences.getQuranScriptVariant(),
        pageNo = pageNo,
        initialVerse = initialVerse,
        configure = configure,
    )

    fun forLastVerses(
        readType: ReadType,
        verse: ChapterVersePair,
        divisionNo: Int? = null,
        configure: ReaderLaunchBuilder.() -> Unit = {},
    ): ReaderLaunchParams? {
        val data = when (readType) {
            ReadType.Chapter -> {
                if (!QuranMeta.isChapterValid(verse.chapterNo)) return null
                ReaderIntentData.FullChapter(verse.chapterNo, verse)
            }

            ReadType.Juz -> {
                if (!QuranMeta.isJuzValid(divisionNo)) return null
                ReaderIntentData.FullJuz(divisionNo!!, verse)
            }

            ReadType.Hizb -> {
                if (!QuranMeta.isHizbValid(divisionNo)) return null
                ReaderIntentData.FullHizb(divisionNo!!, verse)
            }
        }

        return build(data, configure)
    }

    fun fromHistory(entity: ReadHistoryEntity): ReaderLaunchParams? {
        val readType = ReadType.fromValue(entity.readType)
        val mode = ReaderMode.fromValue(entity.readerMode)
        val pageNo = entity.pageNo
        val verse = ChapterVersePair(entity.chapterNo, entity.fromVerseNo)
        val historyId = if (entity.isMain && entity.id > 0L) entity.id else null

        val configureHistory: ReaderLaunchBuilder.() -> Unit = {
            readerMode = mode
            mainHistoryId = historyId
        }

        if ((mode == ReaderMode.Reading || mode == ReaderMode.Translation) &&
            pageNo != null && pageNo > 0 && entity.mushafCode != null
        ) {
            return mushafPage(
                mushafCode = entity.mushafCode,
                mushafVariant = QuranScriptVariant.fromValue(entity.mushafVariant),
                pageNo = pageNo,
                initialVerse = verse,
                configure = configureHistory,
            )
        }

        return forLastVerses(
            readType = readType,
            verse = verse,
            divisionNo = entity.divisionNo,
            configure = configureHistory,
        )
    }
}
