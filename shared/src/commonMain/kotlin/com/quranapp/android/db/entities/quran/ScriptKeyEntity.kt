package com.quranapp.android.db.entities.quran

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "script_keys",
    indices = [
        Index(value = ["script_id", "variant"], unique = true),
    ],
)
data class ScriptKeyEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "script_key")
    val scriptKey: Int = 0,

    @ColumnInfo(name = "script_id")
    val scriptId: String,

    @ColumnInfo(name = "variant")
    val variant: String = "",
)
