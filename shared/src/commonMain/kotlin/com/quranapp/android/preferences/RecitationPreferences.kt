package com.quranapp.android.preferences

import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quranapp.android.models.ChapterVersePair
import com.quranapp.android.utils.mediaplayer.AudioEndBehaviour
import com.quranapp.android.utils.mediaplayer.AudioOption

object RecitationPreferences {
    const val RECITATION_MIN_REPEAT_COUNT = 0
    const val RECITATION_DEFAULT_REPEAT_COUNT = 0
    const val RECITATION_DEFAULT_VERSE_GROUP_SIZE = 1

    const val RECITATION_DEFAULT_SPEED: Float = 1.0f

    val KEY_RECITER = PrefKey(stringPreferencesKey("key.recitation.reciter"), "")
    val KEY_TRANSLATION_RECITER =
        PrefKey(stringPreferencesKey("key.recitation_translation.reciter"), "")
    val KEY_SPEED = PrefKey(floatPreferencesKey("key.recitation.speed"), RECITATION_DEFAULT_SPEED)
    val KEY_REPEAT_COUNT =
        PrefKey(intPreferencesKey("key.recitation.repeat_count"), RECITATION_DEFAULT_REPEAT_COUNT)
    val KEY_AUDIO_OPTION =
        PrefKey(stringPreferencesKey("key.recitation.option_audio"), AudioOption.DEFAULT.value)
    val KEY_AUDIO_END_BEHAVIOUR = PrefKey(
        stringPreferencesKey("key.recitation.end_behaviour"),
        AudioEndBehaviour.DEFAULT.value,
    )
    val KEY_VERSE_GROUP_SIZE = PrefKey(
        intPreferencesKey("key.recitation.verse_group_size"),
        RECITATION_DEFAULT_VERSE_GROUP_SIZE,
    )

    val KEY_LAST_PLAYED_CHAPTER = PrefKey(intPreferencesKey("recitation_last_played_chapter"), -1)
    val KEY_LAST_PLAYED_VERSE = PrefKey(intPreferencesKey("recitation_last_played_verse"), -1)

    suspend fun getReciterId(): String? {
        val raw = DataStoreManager.readFirst(KEY_RECITER)

        return raw.ifEmpty { null }
    }

    suspend fun setReciterId(id: String) {
        DataStoreManager.write(KEY_RECITER, id)
    }

    suspend fun getTranslationReciterId(): String? {
        val raw = DataStoreManager.readFirst(KEY_TRANSLATION_RECITER)

        return raw.ifEmpty { null }
    }

    suspend fun setTranslationReciterId(id: String) {
        DataStoreManager.write(KEY_TRANSLATION_RECITER, id)
    }

    suspend fun getSpeed(): Float {
        return DataStoreManager.readFirst(KEY_SPEED).coerceAtLeast(0.1f)
    }

    suspend fun setSpeed(speed: Float) {
        DataStoreManager.write(KEY_SPEED, speed)
    }

    suspend fun getRepeatCount(): Int {
        return DataStoreManager.readFirst(KEY_REPEAT_COUNT).coerceAtLeast(0)
    }

    suspend fun setRepeatCount(repeatCount: Int) {
        DataStoreManager.write(KEY_REPEAT_COUNT, repeatCount.coerceAtLeast(0))
    }

    suspend fun getAudioOption(): AudioOption {
        return AudioOption.fromValue(DataStoreManager.readFirst(KEY_AUDIO_OPTION))
    }

    suspend fun setAudioOption(option: AudioOption) {
        DataStoreManager.write(KEY_AUDIO_OPTION, option.value)
    }

    suspend fun getAudioEndBehaviour(): AudioEndBehaviour {
        return AudioEndBehaviour.fromValue(DataStoreManager.readFirst(KEY_AUDIO_END_BEHAVIOUR))
    }

    suspend fun setAudioEndBehaviour(option: AudioEndBehaviour) {
        DataStoreManager.write(KEY_AUDIO_END_BEHAVIOUR, option.value)
    }

    suspend fun getVerseGroupSize(): Int {
        return DataStoreManager.readFirst(KEY_VERSE_GROUP_SIZE).coerceAtLeast(1)
    }

    suspend fun setVerseGroupSize(size: Int) {
        DataStoreManager.write(KEY_VERSE_GROUP_SIZE, size.coerceAtLeast(1))
    }

    suspend fun setLastPlayedVerse(chapterNo: Int, verseNo: Int) {
        DataStoreManager.write(KEY_LAST_PLAYED_CHAPTER, chapterNo)
        DataStoreManager.write(KEY_LAST_PLAYED_VERSE, verseNo)
    }

    suspend fun getLastPlayedVerse(): ChapterVersePair? {
        val chapter = DataStoreManager.readFirst(KEY_LAST_PLAYED_CHAPTER)
        val verse = DataStoreManager.readFirst(KEY_LAST_PLAYED_VERSE)

        if (chapter == -1 || verse == -1) return null

        return ChapterVersePair(chapter, verse)
    }

    @Composable
    fun observeReciterId(): String? {
        val raw = DataStoreManager.observe(KEY_RECITER)

        return raw.ifEmpty { null }
    }

    @Composable
    fun observeTranslationReciterId(): String? {
        val raw = DataStoreManager.observe(KEY_TRANSLATION_RECITER)

        return raw.ifEmpty { null }
    }

    @Composable
    fun observeSpeed(): Float {
        return DataStoreManager.observe(KEY_SPEED)
    }

    @Composable
    fun observeRepeatCount(): Int {
        return DataStoreManager.observe(KEY_REPEAT_COUNT).coerceAtLeast(0)
    }

    @Composable
    fun observeAudioOption(): AudioOption {
        return AudioOption.fromValue(DataStoreManager.observe(KEY_AUDIO_OPTION))
    }

    @Composable
    fun observeAudioEndBehaviour(): AudioEndBehaviour {
        return AudioEndBehaviour.fromValue(DataStoreManager.observe(KEY_AUDIO_END_BEHAVIOUR))
    }

    @Composable
    fun observeVerseGroupSize(): Int {
        return DataStoreManager.observe(KEY_VERSE_GROUP_SIZE)
    }
}
