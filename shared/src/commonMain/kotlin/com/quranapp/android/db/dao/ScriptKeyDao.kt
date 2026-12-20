package com.quranapp.android.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.quranapp.android.db.entities.quran.ScriptKeyEntity

@Dao
interface ScriptKeyDao {
    @Query("SELECT * FROM script_keys")
    suspend fun getAll(): List<ScriptKeyEntity>

    @Query(
        """
        SELECT script_key FROM script_keys
        WHERE script_id = :scriptId AND variant = :variant
        LIMIT 1
        """
    )
    suspend fun getKey(scriptId: String, variant: String): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(row: ScriptKeyEntity): Long
}
