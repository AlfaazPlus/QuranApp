package com.quranapp.android.components.library

import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import com.quranapp.android.db.entities.user.ReadHistoryEntity
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.ic_mode_mushaf
import com.quranapp.android.generated.resources.ic_mode_translation
import com.quranapp.android.generated.resources.ic_mode_verse
import com.quranapp.android.generated.resources.labelHizbNo
import com.quranapp.android.generated.resources.strLabelJuzNo
import com.quranapp.android.generated.resources.strLabelPageNo
import com.quranapp.android.generated.resources.strLabelSurah
import com.quranapp.android.generated.resources.strLabelVerseNo
import com.quranapp.android.generated.resources.strLabelVerses
import com.quranapp.android.reader.ReaderMode
import com.quranapp.android.utils.reader.ReadType
import com.quranapp.android.utils.reader.getQuranScriptName
import org.jetbrains.compose.resources.stringResource

@Composable
fun ReadHistoryEntity.titleLabel(chapterName: String): String {
    if (readerMode == ReaderMode.Reading.value || readerMode == ReaderMode.Translation.value) {
        return pageNo?.let { stringResource(Res.string.strLabelPageNo, it) } ?: "-"
    } else {
        return when (ReadType.fromValue(readType)) {
            ReadType.Chapter -> stringResource(
                Res.string.strLabelSurah,
                chapterName
            )

            ReadType.Juz -> stringResource(Res.string.strLabelJuzNo, divisionNo)
            ReadType.Hizb -> stringResource(Res.string.labelHizbNo, divisionNo)
        }
    }
}

@Composable
fun ReaderMode.accentColor() = when (this) {
    ReaderMode.VerseByVerse -> colorScheme.primary
    ReaderMode.Reading -> colorScheme.secondary
    ReaderMode.Translation -> colorScheme.tertiary
}

fun ReaderMode.iconRes() = when (this) {
    ReaderMode.Reading -> Res.drawable.ic_mode_mushaf
    ReaderMode.Translation -> Res.drawable.ic_mode_translation
    ReaderMode.VerseByVerse -> Res.drawable.ic_mode_verse
}

@Composable
fun ReadHistoryEntity.subtitleLabel(chapterName: String): String? {
    val verseLabel = if (fromVerseNo == toVerseNo) {
        stringResource(Res.string.strLabelVerseNo, fromVerseNo)
    } else {
        stringResource(Res.string.strLabelVerses, fromVerseNo, toVerseNo)
    }
    if (readerMode == ReaderMode.Reading.value || readerMode == ReaderMode.Translation.value) {
        val location = if (chapterNo > 0 && fromVerseNo > 0) {
            val chapterLabel = chapterName.ifBlank { chapterNo.toString() }
            "$chapterLabel · $verseLabel"
        } else null

        val scriptLabel = mushafCode?.getQuranScriptName()

        return listOfNotNull(location, scriptLabel)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { "-" }
    } else {
        return when (ReadType.fromValue(readType)) {
            ReadType.Chapter -> verseLabel
            ReadType.Juz,
            ReadType.Hizb -> chapterName.takeIf { it.isNotBlank() }?.let {
                it + ": " + verseLabel
            }
        }
    }
}
