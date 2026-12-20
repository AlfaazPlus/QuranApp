package com.quranapp.android.db.dao

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.quranapp.android.db.entities.quran.MushafMapEntity

data class PageAyahIdProjection(
    @ColumnInfo(name = "page_number")
    val pageNumber: Int,
    @ColumnInfo(name = "start_ayah_id")
    val startAyahId: Int,
)

@Dao
interface MushafDao {
    @Query("SELECT MAX(page_number) FROM mushaf_map WHERE mushaf_id = :mushafId")
    suspend fun getNumberOfPages(mushafId: Int): Int?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM mushaf_map
            WHERE mushaf_id = :mushafId
            LIMIT 1
        )
        """
    )
    suspend fun hasMap(mushafId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMapRows(rows: List<MushafMapEntity>)

    @Query("DELETE FROM mushaf_map WHERE mushaf_id = :mushafId")
    suspend fun deleteMap(mushafId: Int)

    @Query(
        """
        SELECT * FROM mushaf_map
        WHERE mushaf_id = :mushafId AND page_number = :pageNumber
        ORDER BY line_number ASC
        """
    )
    suspend fun getPageLines(mushafId: Int, pageNumber: Int): List<MushafMapEntity>

    @Query(
        """
        SELECT MIN(m.page_number) FROM mushaf_map AS m
        WHERE m.mushaf_id = :mushafId AND m.surah_no = :chapterNo
        """
    )
    suspend fun getFirstPageOfChapter(mushafId: Int, chapterNo: Int): Int?

    @Query(
        """
        SELECT m.page_number FROM mushaf_map AS m
        WHERE m.mushaf_id = :mushafId
          AND :ayahId BETWEEN m.start_ayah_id AND m.end_ayah_id
        LIMIT 1
        """
    )
    suspend fun getPageForVerse(mushafId: Int, ayahId: Int): Int?

    @Query(
        """
        SELECT MIN(m.page_number) FROM mushaf_map AS m
        WHERE m.mushaf_id = :mushafId
          AND m.start_ayah_id IN (:ayahIds)
        """
    )
    suspend fun getFirstPageForAyahIds(mushafId: Int, ayahIds: List<Int>): Int?

    @Query(
        """
        SELECT MIN(m.start_ayah_id) FROM mushaf_map AS m
        WHERE m.mushaf_id = :mushafId AND m.page_number = :pageNo
          AND m.start_ayah_id IS NOT NULL
        """
    )
    suspend fun getFirstAyahIdOnPage(mushafId: Int, pageNo: Int): Int?

    @Query(
        """
        SELECT * FROM mushaf_map
        WHERE mushaf_id = :mushafId AND page_number IN (:pageNumbers)
        ORDER BY page_number ASC, line_number ASC
        """
    )
    suspend fun getPageLinesForPages(
        mushafId: Int,
        pageNumbers: List<Int>,
    ): List<MushafMapEntity>

    @Query(
        """
        SELECT m.page_number, m.start_ayah_id
        FROM mushaf_map m
        WHERE m.mushaf_id = :mushafId AND m.page_number IN (:pageNumbers)
          AND m.start_ayah_id IS NOT NULL
          AND m.line_number = (
            SELECT MIN(m2.line_number) FROM mushaf_map m2
            WHERE m2.mushaf_id = :mushafId AND m2.page_number = m.page_number
              AND m2.start_ayah_id IS NOT NULL
          )
        """
    )
    suspend fun getFirstStartAyahIdForPages(
        mushafId: Int,
        pageNumbers: List<Int>,
    ): List<PageAyahIdProjection>

    @Query(
        """
        SELECT DISTINCT m.page_number, m.start_ayah_id
        FROM mushaf_map m
        WHERE m.mushaf_id = :mushafId AND m.page_number IN (:pageNumbers)
          AND m.start_ayah_id IS NOT NULL
        ORDER BY m.page_number ASC, m.start_ayah_id ASC
        """
    )
    suspend fun getDistinctStartAyahIdsForPages(
        mushafId: Int,
        pageNumbers: List<Int>,
    ): List<PageAyahIdProjection>

    @Query(
        """
        SELECT * FROM mushaf_map
        WHERE mushaf_id = :mushafId
          AND start_ayah_id IS NOT NULL
          AND end_ayah_id IS NOT NULL
          AND start_ayah_id <= :maxAyahId
          AND end_ayah_id >= :minAyahId
        ORDER BY page_number ASC
        """
    )
    suspend fun getMapRowsOverlappingAyahRange(
        mushafId: Int,
        minAyahId: Int,
        maxAyahId: Int,
    ): List<MushafMapEntity>
}
