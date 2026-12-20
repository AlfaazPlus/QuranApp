package com.quranapp.android.db

import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.quranapp.android.db.converters.QuranConverters
import com.quranapp.android.db.dao.AtlasWordShapeDao
import com.quranapp.android.db.dao.AyahWordDao
import com.quranapp.android.db.dao.MushafDao
import com.quranapp.android.db.dao.ScriptKeyDao
import com.quranapp.android.db.dao.TranslationDao
import com.quranapp.android.db.dao.WbwDao
import com.quranapp.android.db.entities.atlas.AtlasBundleEntity
import com.quranapp.android.db.entities.atlas.AtlasWordShapeEntity
import com.quranapp.android.db.entities.quran.AyahWordEntity
import com.quranapp.android.db.entities.quran.MushafMapEntity
import com.quranapp.android.db.entities.quran.ScriptKeyEntity
import com.quranapp.android.db.entities.translation.TranslationBookEntity
import com.quranapp.android.db.entities.translation.TranslationFootnoteEntity
import com.quranapp.android.db.entities.translation.TranslationVerseEntity
import com.quranapp.android.db.entities.wbw.WbwAudioTimingEntity
import com.quranapp.android.db.entities.wbw.WbwWordEntity

@Database(
    entities = [
        WbwWordEntity::class,
        WbwAudioTimingEntity::class,
        AtlasBundleEntity::class,
        AtlasWordShapeEntity::class,
        ScriptKeyEntity::class,
        AyahWordEntity::class,
        MushafMapEntity::class,
        TranslationBookEntity::class,
        TranslationVerseEntity::class,
        TranslationFootnoteEntity::class,
    ],
    version = 6,
    exportSchema = true
)
@ColumnTypeConverters(QuranConverters::class)
@ConstructedBy(ExternalQuranDatabaseConstructor::class)
abstract class ExternalQuranDatabase : RoomDatabase() {
    abstract fun wbwDao(): WbwDao
    abstract fun atlasWordShapeDao(): AtlasWordShapeDao
    abstract fun scriptKeyDao(): ScriptKeyDao
    abstract fun ayahWordDao(): AyahWordDao
    abstract fun mushafDao(): MushafDao
    abstract fun translationDao(): TranslationDao
}

@Suppress("KotlinNoActualForExpect")
expect object ExternalQuranDatabaseConstructor : RoomDatabaseConstructor<ExternalQuranDatabase>
