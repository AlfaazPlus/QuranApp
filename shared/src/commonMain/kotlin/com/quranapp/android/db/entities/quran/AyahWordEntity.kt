package com.quranapp.android.db.entities.quran

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Ignore

@Entity(
    tableName = "ayah_words",
    primaryKeys = ["script_key", "ayah_id", "word_index"],
)
data class AyahWordEntity(
    @ColumnInfo(name = "script_key")
    val scriptKey: Int,

    @ColumnInfo(name = "ayah_id")
    val ayahId: Int,

    @ColumnInfo(name = "word_index")
    val wordIndex: Int,

    @ColumnInfo(name = "text")
    val text: String
) {
    @Ignore
    var isLastWordOfAyah: Boolean = false
}
