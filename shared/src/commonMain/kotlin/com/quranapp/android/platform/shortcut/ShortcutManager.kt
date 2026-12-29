package com.quranapp.android.platform.shortcut

import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.continue_reading_2
import com.quranapp.android.generated.resources.strTitleVOTD
import com.quranapp.android.utils.quran.QuranMeta
import com.quranapp.android.utils.reader.ReadType
import com.quranapp.android.utils.reader.ReaderLaunchParams
import org.jetbrains.compose.resources.getString

/**
 * Platform-agnostic interface for publishing and removing application shortcuts.
 */
interface ShortcutManager {
    fun pushShortcut(shortcut: AppShortcut)
    fun removeShortcuts(ids: List<String>)
    fun removeShortcut(id: String) = removeShortcuts(listOf(id))
    fun removeAllShortcuts()
    fun getDynamicShortcuts(): List<AppShortcut> = emptyList()
    fun isDynamicShortcutsSupported(): Boolean
    fun disableShortcuts(ids: List<String>, disabledMessage: String? = null) {}
    fun enableShortcuts(ids: List<String>) {}

    suspend fun pushVotdShortcut(chapterNo: Int, verseNo: Int)
    suspend fun pushLastVersesShortcut(
        readType: String,
        readerMode: String?,
        chapterNo: Int,
        fromVerseNo: Int,
        divisionNo: Int? = null,
    )
}

/**
 * Common base implementation of [ShortcutManager] containing cross-platform
 * business logic for shortcut creation, string resolution, and payload preparation.
 */
abstract class BaseShortcutManager : ShortcutManager {

    override fun removeShortcut(id: String) {
        removeShortcuts(listOf(id))
    }

    override fun getDynamicShortcuts(): List<AppShortcut> = emptyList()

    override fun disableShortcuts(ids: List<String>, disabledMessage: String?) {}

    override fun enableShortcuts(ids: List<String>) {}

    override suspend fun pushVotdShortcut(chapterNo: Int, verseNo: Int) {
        val label = try {
            getString(Res.string.strTitleVOTD)
        } catch (_: Exception) {
            "Verse of the Day"
        }

        val shortcut = AppShortcut(
            id = ShortcutConstants.ID_VOTD,
            shortLabel = label,
            longLabel = label,
            icon = ShortcutIcon.Resource(name = "dr_ic_shortcut_votd"),
            intent = ShortcutIntent.Activity(
                destination = ShortcutConstants.DESTINATION_READER,
                action = "android.intent.action.VIEW",
                extras = mapOf(
                    ReaderLaunchParams.KEY_READ_TYPE to ReadType.Chapter.value,
                    ReaderLaunchParams.KEY_CHAPTER_NO to chapterNo,
                    ReaderLaunchParams.KEY_INITIAL_VERSE_CHAPTER to chapterNo,
                    ReaderLaunchParams.KEY_INITIAL_VERSE_NO to verseNo,
                ),
            ),
        )

        pushShortcut(shortcut)
    }

    override suspend fun pushLastVersesShortcut(
        readType: String,
        readerMode: String?,
        chapterNo: Int,
        fromVerseNo: Int,
        divisionNo: Int?,
    ) {
        val resolvedReadType = ReadType.fromValue(readType.lowercase())
        val isValid = when (resolvedReadType) {
            ReadType.Chapter -> QuranMeta.isChapterValid(chapterNo)
            ReadType.Juz -> QuranMeta.isJuzValid(divisionNo)
            ReadType.Hizb -> QuranMeta.isHizbValid(divisionNo)
        }

        if (!isValid) {
            removeShortcut(ShortcutConstants.ID_LAST_VERSES)
            return
        }

        val label = try {
            getString(Res.string.continue_reading_2)
        } catch (_: Exception) {
            "Continue Reading"
        }

        val extras = mutableMapOf<String, Any?>(
            ReaderLaunchParams.KEY_READ_TYPE to resolvedReadType.value,
            ReaderLaunchParams.KEY_INITIAL_VERSE_CHAPTER to chapterNo,
            ReaderLaunchParams.KEY_INITIAL_VERSE_NO to fromVerseNo,
        )

        if (!readerMode.isNullOrEmpty()) {
            extras[ReaderLaunchParams.KEY_READER_MODE] = readerMode
        }

        when (resolvedReadType) {
            ReadType.Chapter -> extras[ReaderLaunchParams.KEY_CHAPTER_NO] = chapterNo
            ReadType.Juz -> divisionNo?.takeIf { it > 0 }?.let {
                extras[ReaderLaunchParams.KEY_JUZ_NO] = it
            }

            ReadType.Hizb -> divisionNo?.takeIf { it > 0 }?.let {
                extras[ReaderLaunchParams.KEY_HIZB_NO] = it
            }
        }

        val shortcut = AppShortcut(
            id = ShortcutConstants.ID_LAST_VERSES,
            shortLabel = label,
            longLabel = label,
            icon = ShortcutIcon.Resource(name = "icon_launcher"),
            intent = ShortcutIntent.Activity(
                destination = ShortcutConstants.DESTINATION_READER,
                action = "android.intent.action.VIEW",
                extras = extras,
            ),
        )

        pushShortcut(shortcut)
    }
}
