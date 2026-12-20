package com.quranapp.android.repository

import com.quranapp.android.db.ChapterVerseBatch
import com.quranapp.android.db.ExternalQuranDatabase
import com.quranapp.android.db.QuranDatabase
import com.quranapp.android.db.entities.quran.AyahEntity
import com.quranapp.android.db.entities.quran.AyahWordEntity
import com.quranapp.android.db.entities.quran.MushafLineType
import com.quranapp.android.db.entities.quran.MushafMapEntity
import com.quranapp.android.db.entities.quran.NavigationType
import com.quranapp.android.db.entities.quran.SurahEntity
import com.quranapp.android.db.entities.wbw.WbwWordEntity
import com.quranapp.android.db.quran.ScriptRegistry
import com.quranapp.android.db.relations.NavigationUnit
import com.quranapp.android.db.relations.NavigationUnitRange
import com.quranapp.android.db.relations.SurahWithLocalizations
import com.quranapp.android.db.relations.VerseWithDetails
import com.quranapp.android.locale.appFallbackLanguageCodes
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.search.SearchNormalizer
import com.quranapp.android.utils.quran.QuranMeta
import com.quranapp.android.utils.reader.layoutScriptId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

private val SURAH_NON_ALNUM_REGEX = Regex("[^\\p{L}\\p{N}\\s]")
private val SURAH_WHITESPACE_REGEX = Regex("\\s+")

class QuranRepository(
    private val database: QuranDatabase,
    private val extDatabase: ExternalQuranDatabase,
    private val scriptRegistry: ScriptRegistry,
) {
    companion object {
        private const val ARBITRARY_BATCH_CHUNK_SIZE = 400
        private const val MAX_SURAH_SEARCH_RESULTS = 20
    }

    private val mushafDao get() = extDatabase.mushafDao()
    private val arabicSearchDao get() = database.arabicSearchDao()
    private val ayahDao get() = database.ayahDao()
    private val ayahWordDao get() = extDatabase.ayahWordDao()
    private val surahDao get() = database.surahDao()
    private val surahSearchDao get() = database.surahSearchDao()
    private val navigationDao get() = database.navigationDao()
    private val wbwDao get() = extDatabase.wbwDao()
    val extrasDao get() = database.extrasDao()

    suspend fun resolveWordKey(scriptId: String): Int? =
        scriptRegistry.wordKey(scriptId, create = false)

    suspend fun resolveMushafId(scriptId: String): Int? =
        scriptRegistry.mushafIdForLayoutKey(scriptId, create = false)

    suspend fun getNumberOfPages(scriptId: String): Int {
        val mushafId = resolveMushafId(scriptId) ?: return 0
        return mushafDao.getNumberOfPages(mushafId) ?: 0
    }

    suspend fun getPageLines(scriptId: String, pageNo: Int): List<MushafMapEntity> {
        if (pageNo <= 0) return emptyList()
        val mushafId = resolveMushafId(scriptId) ?: return emptyList()
        return mushafDao.getPageLines(mushafId, pageNo)
    }

    suspend fun getJuzForMushafPages(
        scriptId: String,
        pageNumbers: List<Int>,
    ): Map<Int, Int> {
        if (pageNumbers.isEmpty()) return emptyMap()

        val mushafId = resolveMushafId(scriptId) ?: return emptyMap()
        val firstAyahs = mushafDao.getFirstStartAyahIdForPages(mushafId, pageNumbers)
        if (firstAyahs.isEmpty()) return emptyMap()

        val juzByAyahId = firstAyahs.map { it.startAyahId }.distinct()
            .chunked(ARBITRARY_BATCH_CHUNK_SIZE)
            .flatMap { ayahDao.getAyahsByIds(it) }
            .associate { it.ayahId to it.juzNo }

        val out = HashMap<Int, Int>(firstAyahs.size)
        for (row in firstAyahs) {
            juzByAyahId[row.startAyahId]?.let { out[row.pageNumber] = it }
        }
        return out
    }

    suspend fun getHizbForMushafPages(
        scriptId: String,
        pageNumbers: List<Int>,
    ): Map<Int, List<Int>> {
        if (pageNumbers.isEmpty()) return emptyMap()

        val mushafId = resolveMushafId(scriptId) ?: return emptyMap()
        val pageAyahs = mushafDao.getDistinctStartAyahIdsForPages(
            mushafId,
            pageNumbers,
        )
        if (pageAyahs.isEmpty()) return emptyMap()

        val hizbByAyahId = pageAyahs.map { it.startAyahId }.distinct()
            .chunked(ARBITRARY_BATCH_CHUNK_SIZE)
            .flatMap { ayahDao.getAyahsByIds(it) }
            .associate { it.ayahId to it.hizbNo }

        return pageAyahs
            .groupBy { it.pageNumber }
            .mapValues { (_, rows) ->
                rows.mapNotNull { hizbByAyahId[it.startAyahId] }.distinct().sorted()
            }
    }

    private suspend fun getPagesForAyahIds(
        scriptId: String,
        ayahIds: List<Int>,
    ): Map<Int, Int> {
        if (ayahIds.isEmpty()) return emptyMap()

        val mushafId = resolveMushafId(scriptId) ?: return emptyMap()
        val minAyahId = ayahIds.min()
        val maxAyahId = ayahIds.max()
        val mapRows = mushafDao.getMapRowsOverlappingAyahRange(
            mushafId,
            minAyahId,
            maxAyahId,
        )
        if (mapRows.isEmpty()) return emptyMap()

        val result = HashMap<Int, Int>(ayahIds.size)
        for (ayahId in ayahIds) {
            for (row in mapRows) {
                val start = row.startAyahId ?: continue
                val end = row.endAyahId ?: continue
                if (ayahId in start..end) {
                    result[ayahId] = row.pageNumber
                    break
                }
            }
        }
        return result
    }

    suspend fun getSurah(
        chapterNo: Int,
    ): SurahEntity? {
        return surahDao.getSurah(chapterNo)
    }

    suspend fun getSurahWithLocalizations(
        chapterNo: Int,
    ): SurahWithLocalizations? {
        return surahDao.getSurahWithLocalization(chapterNo)
    }

    suspend fun getAyah(
        chapterNo: Int,
        verseNo: Int,
    ): AyahEntity? {
        return ayahDao.getAyah(chapterNo, verseNo)
    }

    suspend fun getAyahById(ayahId: Int): AyahEntity? = ayahDao.getAyahById(ayahId)

    suspend fun getVerseWithDetails(
        chapterNo: Int,
        verseNo: Int,
        scriptCode: String? = null,
        arabicEnabled: Boolean,
    ): VerseWithDetails? {
        val script = scriptCode ?: ReaderPreferences.getQuranScript()

        val batch =
            loadVersesBatch(chapterNo, verseNo, verseNo, script, arabicEnabled) ?: return null

        val ayah = batch.ayahByVerseNo[verseNo] ?: return null
        val words = batch.wordsByVerseNo[verseNo] ?: emptyList()

        return VerseWithDetails(
            words = words,
            pageNo = batch.pageByVerseNo[verseNo] ?: 0,
            verse = ayah,
            chapter = batch.surah
        )
    }

    suspend fun loadVersesBatch(
        chapterNo: Int,
        fromVerse: Int,
        toVerse: Int,
        scriptCode: String,
        arabicEnabled: Boolean,
    ): ChapterVerseBatch? {
        val surah = surahDao.getSurahWithLocalization(chapterNo) ?: return null

        val lo = minOf(fromVerse, toVerse)
        val hi = minOf(maxOf(fromVerse, toVerse), surah.surah.ayahCount)

        val ayahs = ayahDao.getAyahsInRange(chapterNo, lo, hi)

        if (ayahs.isEmpty()) return null

        val layoutId = layoutIdForScript(scriptCode)
        val ayahByVerse = ayahs.associateBy { it.ayahNo }
        val verseIds = ayahs.map { it.ayahId }

        val pageByAyahId = if (verseIds.isNotEmpty()) {
            getPagesForAyahIds(layoutId, verseIds)
        } else {
            emptyMap()
        }

        val pageByVerse = HashMap<Int, Int>(ayahs.size)

        for (a in ayahs) {
            pageByVerse[a.ayahNo] = pageByAyahId[a.ayahId] ?: -1
        }

        val wordKey = resolveWordKey(scriptCode)
        val wordsFlat = if (arabicEnabled && verseIds.isNotEmpty() && wordKey != null) {
            ayahWordDao.getWordsForAyahs(verseIds, wordKey)
        } else {
            emptyList()
        }

        val wordsByAyahId = groupWordsByAyahIdWithLastFlags(wordsFlat)

        val wordsByVerse = HashMap<Int, List<AyahWordEntity>>(ayahs.size)
        for (a in ayahs) {
            wordsByVerse[a.ayahNo] = wordsByAyahId[a.ayahId] ?: emptyList()
        }

        return ChapterVerseBatch(
            surah = surah,
            ayahByVerseNo = ayahByVerse,
            wordsByVerseNo = wordsByVerse,
            pageByVerseNo = pageByVerse,
        )
    }

    /**
     * Batched load for an arbitrary set of verse numbers in one chapter (e.g. quick reference).
     */
    suspend fun loadArbitraryVersesBatch(
        chapterNo: Int,
        verseNos: List<Int>,
        scriptCode: String,
        arabicEnabled: Boolean,
    ): ChapterVerseBatch? {
        val distinct = verseNos.asSequence()
            .filter { it > 0 }
            .distinct()
            .sorted()
            .toList()
        if (distinct.isEmpty()) return null

        if (distinct.isContiguousRange()) {
            return loadVersesBatch(
                chapterNo = chapterNo,
                fromVerse = distinct.first(),
                toVerse = distinct.last(),
                scriptCode = scriptCode,
                arabicEnabled = arabicEnabled,
            )
        }

        val ayahIds = distinct.map { QuranMeta.getAyahId(chapterNo, it) }
        val ayahs = ayahIds.chunked(ARBITRARY_BATCH_CHUNK_SIZE).flatMap { idsChunk ->
            ayahDao.getAyahsByIds(idsChunk)
        }

        if (ayahs.isEmpty()) return null

        val surah = surahDao.getSurahWithLocalization(chapterNo) ?: return null

        val layoutId = layoutIdForScript(scriptCode)
        val ayahByVerse = ayahs.associateBy { it.ayahNo }
        val verseIds = ayahs.map { it.ayahId }

        val wordKey = resolveWordKey(scriptCode)
        val wordsFlat = if (arabicEnabled && wordKey != null) {
            verseIds.chunked(ARBITRARY_BATCH_CHUNK_SIZE).flatMap { verseIdChunk ->
                ayahWordDao.getWordsForAyahs(verseIdChunk, wordKey)
            }
        } else emptyList()

        val wordsByAyahId = groupWordsByAyahIdWithLastFlags(wordsFlat)

        val pageByAyahId = if (verseIds.isNotEmpty()) {
            getPagesForAyahIds(layoutId, verseIds)
        } else {
            emptyMap()
        }

        val pageByVerse = HashMap<Int, Int>(ayahs.size)

        for (a in ayahs) {
            pageByVerse[a.ayahNo] = pageByAyahId[a.ayahId] ?: -1
        }

        val wordsByVerse = HashMap<Int, List<AyahWordEntity>>(ayahs.size)

        for (a in ayahs) {
            wordsByVerse[a.ayahNo] = wordsByAyahId[a.ayahId] ?: emptyList()
        }

        return ChapterVerseBatch(
            surah = surah,
            ayahByVerseNo = ayahByVerse,
            wordsByVerseNo = wordsByVerse,
            pageByVerseNo = pageByVerse,
        )
    }

    suspend fun getWordsForAyah(
        chapterNo: Int,
        verseNo: Int,
        scriptCode: String
    ): List<AyahWordEntity> {
        val ayahId = QuranMeta.getAyahId(chapterNo, verseNo)
        return getWordsForAyahById(ayahId, scriptCode)
    }

    suspend fun getWordsForAyahById(ayahId: Int, scriptCode: String): List<AyahWordEntity> {
        val wordKey = resolveWordKey(scriptCode) ?: return emptyList()
        val words = ayahWordDao.getWordsForAyahById(ayahId, wordKey)
            .sortedBy { it.wordIndex }

        val lastWordIndex = words.lastOrNull()?.wordIndex

        return words.map {
            it.apply {
                isLastWordOfAyah = it.wordIndex == lastWordIndex
            }
        }
    }

    suspend fun getWbwWordsForAyahs(
        wbwId: String,
        ayahIds: List<Int>,
        wbwTranslation: Boolean,
        wbwTransliteration: Boolean,
    ): Map<Int, Map<Int, WbwWordEntity>> {
        if (wbwId.isBlank() || ayahIds.isEmpty()) return emptyMap()

        val rows = wbwDao.getWordsForAyahs(wbwId, ayahIds.distinct())

        if (rows.isEmpty()) return emptyMap()

        val byAyah = LinkedHashMap<Int, MutableMap<Int, WbwWordEntity>>()

        for (row in rows) {
            byAyah.getOrPut(row.ayahId) { LinkedHashMap() }[row.wordIndex] = row.copy(
                translation = if (wbwTranslation) row.translation else null,
                transliteration = if (wbwTransliteration) row.transliteration else null,
            )
        }

        return byAyah.mapValues { it.value.toMap() }
    }

    suspend fun resolveMushafLineWords(
        row: MushafMapEntity,
        scriptCode: String,
        wordCache: Map<Int, List<AyahWordEntity>>? = null,
    ): List<AyahWordEntity> {
        if (row.lineType != MushafLineType.ayah) return emptyList()

        val startAyah = row.startAyahId ?: return emptyList()
        val endAyah = row.endAyahId ?: return emptyList()
        val startWi = row.startWordIndex ?: return emptyList()
        val endWi = row.endWordIndex ?: return emptyList()

        if (startAyah > endAyah) return emptyList()

        val wordKey = resolveWordKey(scriptCode) ?: return emptyList()

        if (startAyah == endAyah) {
            val lastWordIndex = if (wordCache != null) {
                (wordCache[startAyah] ?: getWordsForAyahById(startAyah, scriptCode))
                    .lastOrNull()?.wordIndex
            } else {
                ayahWordDao.getLastWordIndexForAyah(startAyah, wordKey)
            }

            val words = if (wordCache != null) {
                (wordCache[startAyah] ?: getWordsForAyahById(startAyah, scriptCode))
                    .asSequence()
                    .filter { it.wordIndex in startWi..endWi }
                    .sortedBy { it.wordIndex }
                    .toList()
            } else {
                ayahWordDao.getWordsForAyahByIndexRange(
                    startAyah,
                    wordKey,
                    startWi,
                    endWi,
                )
            }

            return words.map {
                it.apply {
                    isLastWordOfAyah = lastWordIndex != null && wordIndex == lastWordIndex
                }
            }
        }

        val out = ArrayList<AyahWordEntity>(32)

        if (wordCache != null) {
            (wordCache[startAyah] ?: getWordsForAyahById(startAyah, scriptCode))
                .asSequence()
                .filter { it.wordIndex >= startWi }
                .sortedBy { it.wordIndex }
                .mapTo(out) { it }
        } else {
            getWordsForAyahById(startAyah, scriptCode)
                .asSequence()
                .filter { it.wordIndex >= startWi }
                .sortedBy { it.wordIndex }
                .mapTo(out) { it }
        }

        if (endAyah - startAyah > 1) {
            val middle = ayahDao.getAyahsStrictlyBetween(startAyah, endAyah)

            if (wordCache != null) {
                for (ayah in middle) {
                    (wordCache[ayah.ayahId] ?: getWordsForAyahById(ayah.ayahId, scriptCode))
                        .mapTo(out) { it }
                }
            } else {
                val middleIds = middle.map { it.ayahId }
                if (middleIds.isNotEmpty()) {
                    val flat = ayahWordDao.getWordsForAyahs(middleIds, wordKey)
                    val byId = groupWordsByAyahIdWithLastFlags(flat)
                    for (ayah in middle) {
                        byId[ayah.ayahId]?.mapTo(out) { it }
                    }
                }
            }
        }

        if (wordCache != null) {
            (wordCache[endAyah] ?: getWordsForAyahById(endAyah, scriptCode))
                .asSequence()
                .filter { it.wordIndex <= endWi }
                .sortedBy { it.wordIndex }
                .mapTo(out) { it }
        } else {
            getWordsForAyahById(endAyah, scriptCode)
                .asSequence()
                .filter { it.wordIndex <= endWi }
                .sortedBy { it.wordIndex }
                .mapTo(out) { it }
        }

        return out
    }

    private fun groupWordsByAyahIdWithLastFlags(
        flat: List<AyahWordEntity>,
    ): Map<Int, List<AyahWordEntity>> {
        if (flat.isEmpty()) return emptyMap()

        val grouped = flat.groupBy { it.ayahId }
        val out = HashMap<Int, List<AyahWordEntity>>(grouped.size)

        for ((ayahId, list) in grouped) {
            val sorted = list.sortedBy { it.wordIndex }
            val last = sorted.lastOrNull()?.wordIndex
            out[ayahId] = sorted.map { w ->
                w.apply {
                    isLastWordOfAyah = last != null && w.wordIndex == last
                }
            }
        }

        return out
    }

    suspend fun getChapterVerseRangesInJuz(juzNo: Int): List<Pair<Int, IntRange>> {
        if (juzNo <= 0) return emptyList()

        val ayahs = ayahDao.getAyahsByJuz(juzNo)

        if (ayahs.isEmpty()) return emptyList()

        return ayahs.groupBy { it.surahNo }
            .entries
            .sortedBy { it.key }
            .map { (surahNo, list) ->
                val minAyah = list.minOf { it.ayahNo }
                val maxAyah = list.maxOf { it.ayahNo }
                surahNo to (minAyah..maxAyah)
            }
    }

    suspend fun getOrderedSurahNosOnMushafPage(scriptId: String, pageNo: Int): List<Int> {
        if (scriptId.isEmpty() || pageNo <= 0) return emptyList()

        val rows = getPageLines(scriptId, pageNo)

        val idsNeedingLookup = rows.mapNotNull { row ->
            if (row.surahNo != null && row.surahNo > 0) null
            else row.startAyahId?.takeIf { it > 0 }
        }.distinct()

        val ayahById = if (idsNeedingLookup.isNotEmpty()) {
            ayahDao.getAyahsByIds(idsNeedingLookup).associateBy { it.ayahId }
        } else {
            emptyMap()
        }

        val ordered = LinkedHashSet<Int>()

        for (row in rows) {
            val surahNo = row.surahNo?.takeIf { it > 0 }
                ?: row.startAyahId?.let { ayahById[it]?.surahNo }
            if (surahNo != null && surahNo > 0) {
                ordered.add(surahNo)
            }
        }

        return ordered.toList()
    }

    suspend fun getChapterNamesOnMushafPage(
        scriptId: String,
        pageNo: Int,
    ): String {
        val surahNos = getOrderedSurahNosOnMushafPage(scriptId, pageNo)
        if (surahNos.isEmpty()) return ""

        val withLocs = surahDao.getSurahsWithLocalizationsByNos(surahNos)
        val byNo = withLocs.associateBy { it.surah.surahNo }

        return buildString {
            for (surahNo in surahNos) {
                if (isNotEmpty()) append(", ")
                append(byNo[surahNo]?.getCurrentName().orEmpty())
            }
        }
    }

    suspend fun getPageLinesGroupedForPages(
        scriptId: String,
        pageNumbers: List<Int>,
    ): Map<Int, List<MushafMapEntity>> {
        if (pageNumbers.isEmpty()) return emptyMap()
        val mushafId = resolveMushafId(scriptId) ?: return emptyMap()
        val rows = mushafDao.getPageLinesForPages(mushafId, pageNumbers)
        return rows.groupBy { it.pageNumber }
    }

    /**
     * Ayah ids covered by a mushaf ayah line, in canonical order (matches preload semantics).
     */
    suspend fun ayahIdsForMushafAyahLine(row: MushafMapEntity): List<Int> {
        if (row.lineType != MushafLineType.ayah) return emptyList()

        val startAyah = row.startAyahId ?: return emptyList()
        val endAyah = row.endAyahId ?: return emptyList()

        if (row.startWordIndex == null || row.endWordIndex == null) return emptyList()

        if (startAyah > endAyah) return emptyList()

        return if (startAyah == endAyah) {
            listOf(startAyah)
        } else {
            buildList {
                add(startAyah)

                if (endAyah - startAyah > 1) {
                    val middle = ayahDao.getAyahsStrictlyBetween(startAyah, endAyah)
                    for (ayah in middle) {
                        add(ayah.ayahId)
                    }
                }

                add(endAyah)
            }
        }
    }

    suspend fun getSurahsWithLocalizationsByChapterNos(
        chapterNos: List<Int>,
    ): Map<Int, SurahWithLocalizations> {
        if (chapterNos.isEmpty()) return emptyMap()

        return surahDao.getSurahsWithLocalizationsByNos(chapterNos)
            .associateBy { it.surah.surahNo }
    }

    suspend fun getAyahEntitiesForMushafAyahLines(rows: List<MushafMapEntity>): Map<Int, AyahEntity> {
        val allIds = LinkedHashSet<Int>()
        val intervals = mutableListOf<Pair<Int, Int>>()

        for (row in rows) {
            if (row.lineType != MushafLineType.ayah) continue
            val start = row.startAyahId ?: continue
            val end = row.endAyahId ?: continue
            if (row.startWordIndex == null || row.endWordIndex == null) continue
            if (start > end) continue
            if (start == end) {
                allIds.add(start)
            } else {
                allIds.add(start)
                allIds.add(end)
                intervals.add(start to end)
            }
        }

        val byId = HashMap<Int, AyahEntity>()

        if (allIds.isNotEmpty()) {
            for (a in ayahDao.getAyahsByIds(allIds.toList())) {
                byId[a.ayahId] = a
            }
        }

        for ([s, e] in mergeAyahIdIntervals(intervals)) {
            if (e - s > 1) {
                for (a in ayahDao.getAyahsStrictlyBetween(s, e)) {
                    byId[a.ayahId] = a
                }
            }
        }

        return byId
    }

    /**
     * Preloads full-word lists for all ayahs touched by mushaf ayah lines (for a prefetch batch).
     */
    suspend fun preloadMushafLineWordCache(
        ayahLineRows: List<MushafMapEntity>,
        scriptCode: String,
    ): Map<Int, List<AyahWordEntity>> {
        val ids = LinkedHashSet<Int>()

        for (row in ayahLineRows) {
            if (row.lineType != MushafLineType.ayah) continue
            val startAyah = row.startAyahId ?: continue
            val endAyah = row.endAyahId ?: continue
            if (row.startWordIndex == null || row.endWordIndex == null) continue
            if (startAyah > endAyah) continue
            if (startAyah == endAyah) {
                ids.add(startAyah)
            } else {
                ids.add(startAyah)
                ids.add(endAyah)
                if (endAyah - startAyah > 1) {
                    val middle = ayahDao.getAyahsStrictlyBetween(startAyah, endAyah)
                    for (ayah in middle) ids.add(ayah.ayahId)
                }
            }
        }

        if (ids.isEmpty()) return emptyMap()
        val wordKey = resolveWordKey(scriptCode) ?: return emptyMap()
        val flat = ayahWordDao.getWordsForAyahs(ids.toList(), wordKey)
        return groupWordsByAyahIdWithLastFlags(flat)
    }

    fun getAllSurahs(): Flow<List<SurahWithLocalizations>> {
        return surahDao.getAllSurahsWithLocalizations()
    }

    suspend fun getSurahNosWithSajdah(): Set<Int> {
        return ayahDao.getDistinctSurahNosWithSajdah().toSet()
    }

    suspend fun getJuzNosForChapter(chapterNo: Int): List<Int> {
        return ayahDao.getDistinctJuzNosForSurah(chapterNo)
    }

    fun getJuzs() = getRangesResolved(NavigationType.juz)

    fun getHizbs() = getRangesResolved(NavigationType.hizb)

    fun getRubs() = getRangesResolved(NavigationType.rub)
    fun getManzil() = getRangesResolved(NavigationType.manzil)

    private fun getRangesResolved(type: NavigationType): Flow<List<NavigationUnit>> {
        return combine(
            navigationDao.getRanges(type),
            surahDao.getAllSurahsWithLocalizations()
        ) { ranges, surahs ->
            val surahsByNo = surahs.associateBy { it.surah.surahNo }

            ranges.groupBy { it.type to it.unitNo }
                .map { [key, ranges] ->
                    val [type, unitNo] = key

                    NavigationUnit(
                        type = type,
                        unitNo = unitNo,
                        ranges = ranges
                            .sortedBy { it.surahNo }
                            .mapNotNull { range ->
                                surahsByNo[range.surahNo]?.let { surah ->
                                    NavigationUnitRange(
                                        surah = surah,
                                        startAyah = range.startAyah,
                                        endAyah = range.endAyah
                                    )
                                }
                            }
                    )
                }
                .sortedWith(compareBy<NavigationUnit> { it.type.name }.thenBy { it.unitNo })
        }
    }

    suspend fun arabicTextSearch(
        ftsQuery: String,
        limit: Int,
        offset: Int,
    ) = arabicSearchDao.pageMatchedAyahs(ftsQuery, limit, offset)

    suspend fun searchSurahNos(query: String): List<Int> {
        val raw = query.trim()
        if (raw.isBlank()) return emptyList()

        val normalized = SearchNormalizer.normalize(raw)
            .replace(SURAH_NON_ALNUM_REGEX, " ")
            .replace(SURAH_WHITESPACE_REGEX, " ")
            .trim()

        val tokens = normalized.split(" ").filter { it.isNotBlank() }
        val chapterNo = raw.toIntOrNull()?.takeIf { QuranMeta.isChapterValid(it) }
        val ordered = linkedSetOf<Int>()

        chapterNo?.let { ordered += it }

        if (tokens.isNotEmpty()) {
            val ftsQuery = tokens.joinToString(" ") { "$it*" }
            val ftsOrQuery = if (tokens.size > 1) tokens.joinToString(" OR ") { "$it*" } else null

            val ftsResults = try {
                surahSearchDao.searchSurahNos(ftsQuery).map { it.surahNo }
            } catch (_: Exception) {
                emptyList()
            }

            ordered += ftsResults.filter { QuranMeta.isChapterValid(it) }

            if (ordered.size < MAX_SURAH_SEARCH_RESULTS && ftsOrQuery != null) {
                val ftsOrResults = try {
                    surahSearchDao.searchSurahNos(ftsOrQuery).map { it.surahNo }
                } catch (_: Exception) {
                    emptyList()
                }
                ordered += ftsOrResults.filter { QuranMeta.isChapterValid(it) }
            }

            if (ordered.size < MAX_SURAH_SEARCH_RESULTS) {
                val likeResults =
                    surahSearchDao.searchSurahNosByAlias(normalized).map { it.surahNo }
                ordered += likeResults.filter { QuranMeta.isChapterValid(it) }
            }
        }

        return ordered.take(MAX_SURAH_SEARCH_RESULTS)
    }

    suspend fun searchSurahs(query: String): List<SurahWithLocalizations> {
        val surahNos = searchSurahNos(query)
        if (surahNos.isEmpty()) return emptyList()

        val byNo = surahDao.getSurahsWithLocalizationsByNos(surahNos)
            .associateBy { it.surah.surahNo }

        return surahNos.mapNotNull { byNo[it] }
    }

    suspend fun getChapterName(
        chapterNo: Int,
    ): String {
        if (chapterNo <= 0) return ""

        return appFallbackLanguageCodes()
            .firstNotNullOfOrNull { code ->
                surahDao.getLocalization(chapterNo, code)
                    ?.name
                    ?.takeIf { it.isNotBlank() }
            }
            .orEmpty()
    }

    suspend fun getChapterNames(chapterNos: List<Int>): Map<Int, String> {
        if (chapterNos.isEmpty()) return emptyMap()

        val result = mutableMapOf<Int, String>()

        for (code in appFallbackLanguageCodes()) {
            val remaining = chapterNos.filter { it !in result.keys }
            if (remaining.isEmpty()) break

            val localizations = surahDao.getLocalizations(remaining, code)

            localizations.forEach { entity ->
                val name = entity.name

                if (!name.isNullOrBlank()) {
                    result[entity.surahNo] = name
                }
            }
        }

        return result
    }

    suspend fun currentLayoutScriptId(scriptCode: String? = null): String {
        val script = scriptCode ?: ReaderPreferences.getQuranScript()
        return layoutIdForScript(script)
    }

    private suspend fun layoutIdForScript(scriptCode: String): String {
        val currentScript = ReaderPreferences.getQuranScript()
        val variant = ReaderPreferences.getQuranScriptVariant()
            ?.takeIf { scriptCode == currentScript }
        return scriptCode.layoutScriptId(variant)
    }

    suspend fun getFirstPageOfChapter(chapterNo: Int, scriptCode: String? = null): Int? {
        if (chapterNo <= 0) return null
        val mushafId = resolveMushafId(currentLayoutScriptId(scriptCode)) ?: return null

        return mushafDao.getFirstPageOfChapter(mushafId, chapterNo)
    }

    suspend fun getPageForVerse(surahNo: Int, ayahNo: Int, scriptId: String): Int? {
        if (surahNo <= 0 || ayahNo <= 0) return null
        val mushafId = resolveMushafId(scriptId) ?: return null

        return mushafDao.getPageForVerse(
            mushafId,
            ayahId = QuranMeta.getAyahId(surahNo, ayahNo),
        )
    }

    suspend fun getFirstPageOfJuz(juzNo: Int, scriptCode: String? = null): Int? {
        if (juzNo <= 0) return null
        val mushafId = resolveMushafId(currentLayoutScriptId(scriptCode)) ?: return null
        val ayahIds = ayahDao.getAyahsByJuz(juzNo).map { it.ayahId }
        if (ayahIds.isEmpty()) return null

        return ayahIds.chunked(ARBITRARY_BATCH_CHUNK_SIZE)
            .mapNotNull { mushafDao.getFirstPageForAyahIds(mushafId, it) }
            .minOrNull()
    }

    suspend fun getFirstPageOfHizb(hizbNo: Int, scriptCode: String? = null): Int? {
        if (hizbNo <= 0) return null
        val mushafId = resolveMushafId(currentLayoutScriptId(scriptCode)) ?: return null
        val ayahIds = ayahDao.getAyahsByHizb(hizbNo).map { it.ayahId }
        if (ayahIds.isEmpty()) return null

        return ayahIds.chunked(ARBITRARY_BATCH_CHUNK_SIZE)
            .mapNotNull { mushafDao.getFirstPageForAyahIds(mushafId, it) }
            .minOrNull()
    }

    suspend fun getChapterVerseRangesInHizb(hizbNo: Int): List<Pair<Int, IntRange>> {
        if (hizbNo <= 0) return emptyList()

        val ayahs = ayahDao.getAyahsByHizb(hizbNo)
        if (ayahs.isEmpty()) return emptyList()

        return ayahs.groupBy { it.surahNo }
            .entries
            .sortedBy { it.key }
            .map { (surahNo, list) ->
                val minAyah = list.minOf { it.ayahNo }
                val maxAyah = list.maxOf { it.ayahNo }
                surahNo to (minAyah..maxAyah)
            }
    }

    suspend fun getFirstAyahIdOnPage(pageNo: Int): Int? {
        return getFirstAyahIdOnPage(currentLayoutScriptId(), pageNo)
    }

    suspend fun getFirstAyahIdOnPage(scriptId: String, pageNo: Int): Int? {
        if (pageNo <= 0) return null
        val mushafId = resolveMushafId(scriptId) ?: return null
        return mushafDao.getFirstAyahIdOnPage(mushafId, pageNo)
    }

    suspend fun getChapterVerseCount(chapterNo: Int): Int {
        if (!QuranMeta.isChapterValid(chapterNo)) return 0

        return surahDao.getSurah(chapterNo)?.ayahCount ?: 0
    }

    suspend fun isVerseValid4Chapter(chapterNo: Int, verseNo: Int): Boolean {
        return getSurah(chapterNo)?.isVerseValid(verseNo) == true
    }
}

private fun List<Int>.isContiguousRange(): Boolean {
    if (size <= 1) return true
    for (i in 1 until size) {
        if (this[i] != this[i - 1] + 1) return false
    }
    return true
}

private fun mergeAyahIdIntervals(intervals: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    if (intervals.isEmpty()) return emptyList()

    val sorted = intervals.sortedBy { it.first }
    val out = mutableListOf<Pair<Int, Int>>()
    var cs = sorted[0].first
    var ce = sorted[0].second

    for (i in 1 until sorted.size) {
        val [s, e] = sorted[i]

        if (s <= ce) {
            ce = maxOf(ce, e)
        } else {
            out.add(cs to ce)
            cs = s
            ce = e
        }
    }

    out.add(cs to ce)

    return out
}
