package com.quranapp.android.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.quranapp.android.db.entities.quran.AyahWordEntity

@Dao
interface AyahWordDao {
    @Query(
        """
        SELECT *
        FROM ayah_words
        WHERE script_key = :scriptKey
          AND ayah_id = :ayahId
        ORDER BY word_index
        """
    )
    suspend fun getWordsForAyahById(
        ayahId: Int,
        scriptKey: Int
    ): List<AyahWordEntity>

    @Query(
        """
        SELECT *
        FROM ayah_words
        WHERE script_key = :scriptKey
          AND ayah_id = :ayahId
          AND word_index BETWEEN :startIndex AND :endIndex
        ORDER BY word_index
        """
    )
    suspend fun getWordsForAyahByIndexRange(
        ayahId: Int,
        scriptKey: Int,
        startIndex: Int,
        endIndex: Int
    ): List<AyahWordEntity>

    @Query(
        """
        SELECT MAX(word_index)
        FROM ayah_words
        WHERE script_key = :scriptKey
          AND ayah_id = :ayahId
        """
    )
    suspend fun getLastWordIndexForAyah(
        ayahId: Int,
        scriptKey: Int
    ): Int?

    @Query(
        """
        SELECT *
        FROM ayah_words
        WHERE script_key = :scriptKey
          AND ayah_id IN (:ayahIds)
        ORDER BY ayah_id ASC, word_index ASC
        """
    )
    suspend fun getWordsForAyahs(
        ayahIds: List<Int>,
        scriptKey: Int,
    ): List<AyahWordEntity>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM ayah_words
            WHERE script_key = :scriptKey
            LIMIT 1
        )
        """
    )
    suspend fun hasWords(scriptKey: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWords(rows: List<AyahWordEntity>)

    @Query("DELETE FROM ayah_words WHERE script_key = :scriptKey")
    suspend fun deleteWords(scriptKey: Int)
}
