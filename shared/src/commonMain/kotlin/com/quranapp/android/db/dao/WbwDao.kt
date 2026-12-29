package com.quranapp.android.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.alfaazplus.peacedesign.device.DeviceTier
import com.alfaazplus.peacedesign.device.forEachBatch
import com.quranapp.android.platform.Platform
import com.quranapp.android.db.entities.wbw.WbwAudioTimingEntity
import com.quranapp.android.db.entities.wbw.WbwWordEntity

@Dao
interface WbwDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWords(words: List<WbwWordEntity>)

    @Query("DELETE FROM wbw_words WHERE wbw_id = :wbwId")
    suspend fun deleteByWbwId(wbwId: String)

    @Transaction
    suspend fun replaceByWbwId(wbwId: String, words: List<WbwWordEntity>) {
        deleteByWbwId(wbwId)

        if (words.isNotEmpty()) {
            upsertWords(words)
        }
    }

    @Query(
        """
        SELECT * FROM wbw_words
        WHERE ayah_id = :ayahId AND wbw_id = :wbwId
        ORDER BY word_index ASC
        """
    )
    suspend fun getWordsForAyah(
        ayahId: Int,
        wbwId: String
    ): List<WbwWordEntity>

    @Query(
        """
        SELECT * FROM wbw_words
        WHERE wbw_id = :wbwId AND ayah_id IN (:ayahIds)
        ORDER BY ayah_id ASC, word_index ASC
        """
    )
    suspend fun getWordsForAyahs(
        wbwId: String,
        ayahIds: List<Int>,
    ): List<WbwWordEntity>

    @Query(
        """
        SELECT DISTINCT wbw_id
        FROM wbw_words
        WHERE wbw_id IN (:wbwIds)
        """
    )
    suspend fun getDownloadedWbwIds(wbwIds: List<String>): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimings(timings: List<WbwAudioTimingEntity>)

    @Query("DELETE FROM wbw_audio_timing WHERE audio_id = :audioId")
    suspend fun deleteTimingByAudioId(audioId: String)

    @Query(
        """
        SELECT * FROM wbw_audio_timing
        WHERE audio_id = :audioId AND ayah_id = :ayahId AND word_index = :wordIndex
        LIMIT 1
        """,
    )
    suspend fun getWordTiming(audioId: String, ayahId: Int, wordIndex: Int): WbwAudioTimingEntity?

    @Query("SELECT COUNT(*) FROM wbw_audio_timing WHERE audio_id = :audioId")
    suspend fun getTimingCount(audioId: String): Int

    @Transaction
    suspend fun replaceTimingByAudioId(audioId: String, timings: List<WbwAudioTimingEntity>) {
        deleteTimingByAudioId(audioId)

        if (timings.isEmpty()) return

        val profile = Platform.environment.deviceProfile
        // Narrow timing rows (~77k records) can use larger batches on MEDIUM/HIGH.
        val batchSize = when (profile.tier) {
            DeviceTier.LOW -> profile.dbInsertBatchSize
            DeviceTier.MEDIUM -> 750
            DeviceTier.HIGH -> 1200
        }

        timings.forEachBatch(batchSize) { upsertTimings(it) }
    }
}
