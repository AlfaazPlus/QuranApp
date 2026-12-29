package com.quranapp.android.repository

import androidx.room3.withWriteTransaction
import com.alfaazplus.peacedesign.device.runBoundedPipeline
import com.quranapp.android.api.JsonHelper
import com.quranapp.android.api.models.translation.TranslationBookInfoModel
import com.quranapp.android.api.safeInt
import com.quranapp.android.api.safeJsonArray
import com.quranapp.android.api.safeString
import com.quranapp.android.db.ExternalQuranDatabase
import com.quranapp.android.db.dao.TranslationDao
import com.quranapp.android.db.dao.TranslationSlice
import com.quranapp.android.db.dao.TranslationVerseText
import com.quranapp.android.db.entities.translation.TranslationBookEntity
import com.quranapp.android.db.entities.translation.TranslationFootnoteEntity
import com.quranapp.android.db.entities.translation.TranslationVerseEntity
import com.quranapp.android.db.translation.TranslationLegacyCopy
import com.quranapp.android.models.Footnote
import com.quranapp.android.models.Translation
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.app.AppFiles
import com.quranapp.android.utils.app.Logger
import com.quranapp.android.utils.quran.QuranConstants
import com.quranapp.android.utils.quran.QuranMeta
import com.quranapp.android.utils.reader.TranslUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.jsonObject
import java.io.InputStream

class TranslationRepository(
    private val database: ExternalQuranDatabase,
) {
    companion object {
        private const val AYAH_QUERY_CHUNK = 400
    }

    private val rawDao: TranslationDao = database.translationDao()

    @Volatile
    private var prepared = false
    private val prepareMutex = Mutex()

    private suspend fun dao(): TranslationDao {
        if (!prepared) {
            prepareMutex.withLock {
                if (!prepared) {
                    withContext(Dispatchers.IO) {
                        TranslationLegacyCopy(database).copyIfPresent()
                        importLegacyFiles()
                        syncPrebuilt()
                    }

                    prepared = true
                }
            }
        }

        return rawDao
    }

    suspend fun store(bookInfo: TranslationBookInfoModel, translData: String) {
        storeParsed(dao(), bookInfo, translData)
    }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun store(bookInfo: TranslationBookInfoModel, input: InputStream) {
        val targetDao = dao()

        val root = try {
            JsonHelper.json.decodeFromStream(JsonElement.serializer(), input).jsonObject
        } catch (error: Exception) {
            Logger.saveError(error, "TranslationRepository.store")
            return
        }

        storeObjectPipelined(targetDao, bookInfo, root)
    }

    private suspend fun storeObjectPipelined(
        targetDao: TranslationDao,
        bookInfo: TranslationBookInfoModel,
        root: kotlinx.serialization.json.JsonObject,
    ) {
        val profile = Platform.environment.deviceProfile
        val batchSize = profile.dbInsertBatchSize
        val capacity = profile.importPipelineCapacity
        val bookEntity = bookInfo.toEntity()

        try {
            database.withWriteTransaction {
                targetDao.deleteVerses(bookEntity.slug)
                targetDao.deleteFootnotes(bookEntity.slug)
                targetDao.upsertBook(bookEntity)

                runBoundedPipeline(
                    capacity = capacity,
                    produce = { emit -> emitTranslationChunks(bookEntity.slug, root, batchSize, emit) },
                    consume = { chunk ->
                        if (chunk.verses.isNotEmpty()) targetDao.insertVerses(chunk.verses)
                        if (chunk.footnotes.isNotEmpty()) targetDao.insertFootnotes(chunk.footnotes)
                    },
                )
            }
        } catch (error: Exception) {
            Logger.saveError(error, "TranslationRepository.store")
        }
    }

    private suspend inline fun emitTranslationChunks(
        slug: String,
        root: kotlinx.serialization.json.JsonObject,
        batchSize: Int,
        onChunk: suspend (TranslationChunk) -> Unit,
    ) {
        val chapters = root.safeJsonArray(QuranConstants.KEY_CHAPTER_LIST) ?: return

        var verses = ArrayList<TranslationVerseEntity>(batchSize)
        var footnotes = ArrayList<TranslationFootnoteEntity>()

        for (chapterIndex in 0 until chapters.size) {
            val chapter = chapters.getOrNull(chapterIndex)?.jsonObject ?: continue
            val chapterNo = chapter.safeInt(QuranConstants.KEY_NUMBER, -1)
            val verseList = chapter.safeJsonArray(QuranConstants.KEY_VERSE_LIST) ?: continue

            for (verseIndex in 0 until verseList.size) {
                val verse = verseList.getOrNull(verseIndex)?.jsonObject ?: continue
                val verseNo = verse.safeInt(QuranConstants.KEY_NUMBER, -1)
                if (chapterNo <= 0 || verseNo <= 0) continue

                val ayahId = QuranMeta.getAyahId(chapterNo, verseNo)
                verses.add(
                    TranslationVerseEntity(
                        slug = slug,
                        ayahId = ayahId,
                        text = verse.safeString(QuranConstants.KEY_TRANSLATION_TEXT, ""),
                    ),
                )

                val rawFootnotes = verse.safeJsonArray(QuranConstants.KEY_FOOTNOTE_LIST)
                if (rawFootnotes != null) {
                    footnotes.addAll(
                        TranslationLegacyCopy.footnotesFromJsonArray(
                            slug,
                            ayahId,
                            rawFootnotes,
                        ),
                    )
                }

                if (verses.size >= batchSize) {
                    onChunk(TranslationChunk(verses, footnotes))
                    verses = ArrayList(batchSize)
                    footnotes = ArrayList()
                }
            }
        }

        if (verses.isNotEmpty() || footnotes.isNotEmpty()) {
            onChunk(TranslationChunk(verses, footnotes))
        }
    }

    private class TranslationChunk(
        val verses: List<TranslationVerseEntity>,
        val footnotes: List<TranslationFootnoteEntity>,
    )

    private suspend fun storeParsed(
        targetDao: TranslationDao,
        bookInfo: TranslationBookInfoModel,
        translData: String,
    ) {
        val parsed = try {
            parseTranslation(bookInfo.slug, translData)
        } catch (error: Exception) {
            Logger.saveError(error, "TranslationRepository.store")
            return
        }

        targetDao.replaceSlug(bookInfo.toEntity(), parsed.verses, parsed.footnotes)
    }

    suspend fun delete(slug: String) {
        dao().deleteSlug(slug)
    }

    suspend fun isDownloaded(slug: String): Boolean {
        return dao().bookExists(slug)
    }

    suspend fun getDownloadedSlugs(): Set<String> {
        return dao().getSlugs().toSet()
    }

    suspend fun getBook(slug: String): TranslationBookInfoModel {
        return dao().getBook(slug)?.toModel() ?: TranslationBookInfoModel("")
    }

    suspend fun getBooks(slugs: Set<String>? = null): Map<String, TranslationBookInfoModel> {
        if (slugs?.isEmpty() == true) return emptyMap()

        val books = if (slugs == null) {
            dao().getAllBooks()
        } else {
            dao().getBooks(slugs.toList())
        }

        return books.associate { it.slug to it.toModel() }
    }

    suspend fun getDownloadedBooks(): Map<String, TranslationBookInfoModel> {
        return getBooks().filterKeys { !TranslUtils.isPrebuilt(it) }
    }

    suspend fun getDownloadedBooksBytes(slugs: Collection<String>): Long {
        if (slugs.isEmpty()) return 0L

        val slugList = slugs.toList()
        val targetDao = dao()
        return targetDao.verseBytes(slugList) + targetDao.footnoteBytes(slugList)
    }

    suspend fun getTranslation(
        slug: String,
        chapterNo: Int,
        verseNo: Int,
    ): Translation? {
        return getTranslations(listOf(slug), chapterNo, verseNo).firstOrNull()
    }

    suspend fun getTranslations(
        slugs: Collection<String>,
        chapterNo: Int,
        verseNo: Int,
    ): List<Translation> {
        val ordered = orderedSlugs(slugs)
        if (ordered.isEmpty()) return emptyList()

        val slice = dao().getAyahSlice(ordered, QuranMeta.getAyahId(chapterNo, verseNo))

        return orderBySlug(ordered, join(slice))
    }

    suspend fun getTranslations(
        slugs: Collection<String>,
        chapterNo: Int,
        fromVerse: Int,
        toVerse: Int,
    ): List<List<Translation>> {
        val slots = List((toVerse - fromVerse + 1).coerceAtLeast(0)) { ArrayList<Translation>() }
        val ordered = orderedSlugs(slugs)

        if (ordered.isEmpty() || fromVerse > toVerse) return slots

        val slice = dao().getRangeSlice(
            ordered,
            QuranMeta.getAyahId(chapterNo, fromVerse),
            QuranMeta.getAyahId(chapterNo, toVerse),
        )

        for (translation in orderBySlug(ordered, join(slice))) {
            val index = translation.verseNo - fromVerse
            if (index !in slots.indices) continue
            slots[index].add(translation)
        }

        return slots
    }

    suspend fun getTranslations(
        slugs: Collection<String>,
        chapterNo: Int,
        verses: IntArray,
    ): List<List<Translation>> {
        val slots = List(verses.size) { ArrayList<Translation>() }
        val ordered = orderedSlugs(slugs)

        if (ordered.isEmpty() || verses.isEmpty()) return slots

        val orderedVerses = verses.sorted()
        val slice = dao().getAyahsSlice(
            ordered,
            orderedVerses.map { QuranMeta.getAyahId(chapterNo, it) },
        )

        val byVerse = orderBySlug(ordered, join(slice)).groupBy { it.verseNo }

        orderedVerses.forEachIndexed { index, verseNo ->
            if (index !in slots.indices) return@forEachIndexed
            slots[index].addAll(byVerse[verseNo].orEmpty())
        }

        return slots
    }

    suspend fun getTranslationsByAyahId(
        slugs: Collection<String>,
        ayahIds: Collection<Int>,
    ): Map<Int, List<Translation>> {
        val ordered = orderedSlugs(slugs)

        if (ordered.isEmpty() || ayahIds.isEmpty()) return emptyMap()

        val grouped = LinkedHashMap<Int, MutableList<Translation>>()
        val dao = dao()

        ayahIds.distinct().chunked(AYAH_QUERY_CHUNK).forEach { chunk ->
            val slice = dao.getAyahsSlice(ordered, chunk)
            for (translation in orderBySlug(ordered, join(slice))) {
                val ayahId = QuranMeta.getAyahId(translation.chapterNo, translation.verseNo)
                grouped.getOrPut(ayahId) { ArrayList() }.add(translation)
            }
        }

        return grouped
    }

    suspend fun getFootnotes(
        slug: String,
        chapterNo: Int,
        verseNo: Int,
    ): Map<Int, Footnote> {
        val ayahId = QuranMeta.getAyahId(chapterNo, verseNo)

        return dao().getFootnotes(slug, ayahId).toFootnoteMap()
    }

    suspend fun countVerses(slug: String): Int {
        return dao().countVerses(slug)
    }

    suspend fun getVerseTexts(slug: String): List<TranslationVerseText> {
        return dao().getVerseTexts(slug)
    }

    private suspend fun syncPrebuilt() {
        for (bookInfo in TranslUtils.preBuiltTranslBooksInfo()) {
            val required = if (bookInfo.version > 0) bookInfo.version else 1L
            val current = rawDao.getBook(bookInfo.slug)?.version

            if (current != null && current >= required) continue

            val path = TranslUtils.getPrebuiltTranslPath(bookInfo.slug) ?: continue
            val text = Platform.assets.readAssetText(path)

            storeParsed(rawDao, bookInfo, text)
        }
    }

    private suspend fun importLegacyFiles() {
        val translDir = AppFiles.savedDir(TranslUtils.DIR_NAME)

        if (!AppFiles.exists(translDir)) return

        val pairs = TranslUtils.getTranslInfosAndFilesForMigration(translDir) ?: return

        for (pair in pairs) {
            storeParsed(rawDao, pair.first, AppFiles.readText(pair.second))
        }

        AppFiles.deleteRecursively(translDir)
    }

    private fun join(slice: TranslationSlice): List<Translation> {
        val notes = slice.footnotes.groupBy { it.slug to it.ayahId }

        return slice.verses.map { verse ->
            verse.toTranslation(notes[verse.slug to verse.ayahId].orEmpty())
        }
    }

    private fun orderedSlugs(slugs: Collection<String>): List<String> {
        if (slugs.size <= 1) return slugs.toList()

        val transliterations = ArrayList<String>()
        val others = ArrayList<String>()

        for (slug in slugs) {
            if (TranslUtils.isTransliteration(slug)) {
                transliterations.add(slug)
            } else {
                others.add(slug)
            }
        }

        return transliterations + others
    }

    private fun orderBySlug(
        slugs: List<String>,
        translations: List<Translation>
    ): List<Translation> {
        if (slugs.size <= 1) return translations
        val order = slugs.withIndex().associate { it.value to it.index }

        return translations.sortedWith(
            compareBy(
                { it.chapterNo },
                { it.verseNo },
                { order[it.bookSlug] ?: Int.MAX_VALUE })
        )
    }

    private fun parseTranslation(slug: String, translData: String): ParsedTranslation {
        val root = JsonHelper.json.parseToJsonElement(translData).jsonObject
        return parseTranslationObject(slug, root)
    }

    private fun parseTranslationObject(
        slug: String,
        root: kotlinx.serialization.json.JsonObject,
    ): ParsedTranslation {
        val chapters = root.safeJsonArray(QuranConstants.KEY_CHAPTER_LIST)
            ?: return ParsedTranslation(emptyList(), emptyList())

        val verses = ArrayList<TranslationVerseEntity>()
        val footnotes = ArrayList<TranslationFootnoteEntity>()

        for (chapterIndex in 0 until chapters.size) {
            val chapter = chapters.getOrNull(chapterIndex)?.jsonObject ?: continue
            val chapterNo = chapter.safeInt(QuranConstants.KEY_NUMBER, -1)
            val verseList = chapter.safeJsonArray(QuranConstants.KEY_VERSE_LIST) ?: continue

            for (verseIndex in 0 until verseList.size) {
                val verse = verseList.getOrNull(verseIndex)?.jsonObject ?: continue
                val verseNo = verse.safeInt(QuranConstants.KEY_NUMBER, -1)
                if (chapterNo <= 0 || verseNo <= 0) continue

                val ayahId = QuranMeta.getAyahId(chapterNo, verseNo)
                verses.add(
                    TranslationVerseEntity(
                        slug = slug,
                        ayahId = ayahId,
                        text = verse.safeString(QuranConstants.KEY_TRANSLATION_TEXT, ""),
                    )
                )

                val rawFootnotes = verse.safeJsonArray(QuranConstants.KEY_FOOTNOTE_LIST)
                if (rawFootnotes != null) {
                    footnotes.addAll(
                        TranslationLegacyCopy.footnotesFromJsonArray(
                            slug,
                            ayahId,
                            rawFootnotes,
                        )
                    )
                }
            }
        }

        return ParsedTranslation(verses, footnotes)
    }

    private data class ParsedTranslation(
        val verses: List<TranslationVerseEntity>,
        val footnotes: List<TranslationFootnoteEntity>,
    )
}

fun TranslationBookInfoModel.toEntity(): TranslationBookEntity {
    val storedVersion = TranslationLegacyCopy.normalizeVersion(
        if (version > 0) version else lastUpdated,
    )

    return TranslationBookEntity(
        slug = slug,
        langCode = langCode,
        langName = langName,
        bookName = bookName.orEmpty(),
        authorName = authorName.orEmpty(),
        displayName = displayName.orEmpty(),
        version = storedVersion,
    )
}

fun TranslationBookEntity.toModel(): TranslationBookInfoModel {
    return TranslationBookInfoModel(slug).apply {
        langCode = this@toModel.langCode
        langName = this@toModel.langName
        bookName = this@toModel.bookName
        authorName = this@toModel.authorName
        displayName = this@toModel.displayName
        version = this@toModel.version
        lastUpdated = this@toModel.version
    }
}

private fun TranslationVerseEntity.toTranslation(
    footnotes: List<TranslationFootnoteEntity>,
): Translation {
    val [chapterNo, verseNo] = QuranMeta.getVerseNoFromAyahId(ayahId)

    return Translation().apply {
        this.chapterNo = chapterNo
        this.verseNo = verseNo
        text = this@toTranslation.text
        bookSlug = slug
        isUrdu = TranslUtils.isUrdu(slug)
        this.footnotes = footnotes.toFootnoteMap()
    }
}

private fun List<TranslationFootnoteEntity>.toFootnoteMap(): HashMap<Int, Footnote> {
    val map = HashMap<Int, Footnote>(size)

    for (row in this) {
        val [chapterNo, verseNo] = QuranMeta.getVerseNoFromAyahId(row.ayahId)

        map[row.number] = Footnote().apply {
            this.chapterNo = chapterNo
            this.verseNo = verseNo
            number = row.number
            text = row.text
            bookSlug = row.slug
        }
    }

    return map
}
