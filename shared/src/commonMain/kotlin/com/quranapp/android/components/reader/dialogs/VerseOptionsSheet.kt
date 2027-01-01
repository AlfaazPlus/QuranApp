package com.quranapp.android.components.reader.dialogs

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.alfaazplus.peacedesign.ui.components.BottomSheetMenuDefaults
import com.quranapp.android.api.ApiConfig
import com.alfaazplus.peacedesign.ui.components.BottomSheetMenu
import com.alfaazplus.peacedesign.ui.components.BottomSheetMenuItem
import com.quranapp.android.components.reader.LocalReaderViewModel
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.db.relations.VerseWithDetails
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.add_to_collection
import com.quranapp.android.generated.resources.dr_icon_footnote
import com.quranapp.android.generated.resources.dr_icon_report_problem
import com.quranapp.android.generated.resources.dr_icon_share
import com.quranapp.android.generated.resources.ic_book_copy
import com.alfaazplus.peacedesign.resources.Res as PeaceRes
import com.alfaazplus.peacedesign.resources.ic_check
import com.quranapp.android.generated.resources.ic_image
import com.quranapp.android.generated.resources.ic_library
import com.quranapp.android.generated.resources.noFootnotesForThisVerse
import com.quranapp.android.generated.resources.noSimilarVerses
import com.quranapp.android.generated.resources.shareAsImage
import com.quranapp.android.generated.resources.similarVerses
import com.quranapp.android.generated.resources.strLabelReport
import com.quranapp.android.generated.resources.strLabelShare
import com.quranapp.android.generated.resources.strTitleFootnotes
import com.quranapp.android.generated.resources.strTitleReaderVerseInformation
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.navigation.AppRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.miscellenous.Keys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun VerseOptionsSheet(
    vwd: VerseWithDetails?,
    onFootnotes: (VerseWithDetails) -> Unit,
    onAddToCollection: (VerseWithDetails) -> Unit,
    onClose: () -> Unit,
) {
    var shareSheetData by remember { mutableStateOf<VerseWithDetails?>(null) }
    var similarVersesSheetData by remember { mutableStateOf<VerseWithDetails?>(null) }

    VerseShareSheet(
        vwd = shareSheetData,
        onDismiss = { shareSheetData = null },
    )

    SimilarVersesSheet(
        sourceVerse = similarVersesSheetData,
        onDismiss = { similarVersesSheetData = null },
    )

    if (vwd == null) {
        return
    }

    VerseOptionsMenuContent(
        verse = vwd,
        onDismiss = onClose,
        onFootnotes = onFootnotes,
        onSimilarVerses = {
            similarVersesSheetData = it
        },
        onShare = {
            shareSheetData = vwd
            onClose()
        },
        onAddToCollection = {
            onAddToCollection(vwd)
            onClose()
        },
    )
}

@Composable
private fun VerseOptionsMenuContent(
    verse: VerseWithDetails,
    onDismiss: () -> Unit,
    onFootnotes: (VerseWithDetails) -> Unit,
    onSimilarVerses: (VerseWithDetails) -> Unit,
    onShare: () -> Unit,
    onAddToCollection: () -> Unit,
) {
    val repository = LocalReaderViewModel.current.repository
    val userRepository = remember { DatabaseProvider.getUserRepository() }
    val appLocale = LocalAppLocale.current
    val scope = rememberCoroutineScope()

    val title = appLocale.format(
        stringResource(Res.string.strTitleReaderVerseInformation),
        verse.chapter.getCurrentName(),
        verse.verseNo,
    )

    val hasFootnotes = remember(verse) {
        verse.translations.any { it.getFootnotesCount() > 0 }
    }

    val hasSimilarVerses by produceState(false, verse.id) {
        value = repository.extrasDao.countSimilarVerses(verse.id) > 0
    }

    val isInCollection by produceState(false, verse.chapterNo, verse.verseNo) {
        value = withContext(Dispatchers.IO) {
            userRepository.collectionIdsForVerse(verse.chapterNo, verse.verseNo)
                .isNotEmpty()
        }
    }

    BottomSheetMenu(
        isOpen = true,
        onDismiss = onDismiss,
        title = title,
        items = {
            listOf(
                BottomSheetMenuItem(
                    text = stringResource(Res.string.strTitleFootnotes),
                    icon = painterResource(Res.drawable.dr_icon_footnote),
                    enabled = hasFootnotes,
                    onDisabledClick = {
                        scope.launch {
                            Platform.messages.show(
                                getString(Res.string.noFootnotesForThisVerse),
                                long = true,
                            )
                        }
                    },
                    onClick = {
                        onDismiss()
                        onFootnotes(verse)
                    },
                ),
                BottomSheetMenuItem(
                    text = stringResource(Res.string.similarVerses),
                    icon = painterResource(Res.drawable.ic_book_copy),
                    enabled = hasSimilarVerses,
                    onDisabledClick = {
                        scope.launch {
                            Platform.messages.show(
                                getString(Res.string.noSimilarVerses),
                                long = true,
                            )
                        }
                    },
                    onClick = {
                        onDismiss()
                        onSimilarVerses(verse)
                    },
                ),
                BottomSheetMenuItem(
                    content = {
                        val itemColor = if (isInCollection) {
                            colorScheme.primary
                        } else {
                            LocalContentColor.current
                        }

                        val label = stringResource(Res.string.add_to_collection)

                        Icon(
                            painter = painterResource(Res.drawable.ic_library),
                            contentDescription = label,
                            tint = itemColor,
                            modifier = Modifier.size(BottomSheetMenuDefaults.iconSize),
                        )

                        Text(
                            text = label,
                            color = itemColor,
                            style = BottomSheetMenuDefaults.labelStyle,
                            modifier = Modifier.weight(1f),
                        )

                        if (isInCollection) {
                            Icon(
                                painter = painterResource(PeaceRes.drawable.ic_check),
                                contentDescription = null,
                                tint = itemColor,
                                modifier = Modifier.size(BottomSheetMenuDefaults.iconSize),
                            )
                        }
                    },
                    onClick = onAddToCollection,
                ),
                BottomSheetMenuItem(
                    text = stringResource(Res.string.shareAsImage),
                    icon = painterResource(Res.drawable.ic_image),
                    onClick = {
                        onDismiss()
                        Platform.navigator.navigate(
                            AppRoute.Screen(
                                screen = AppRoutes.SHARE_AS_IMAGE,
                                extras = mapOf(
                                    Keys.READER_KEY_CHAPTER_NO to verse.chapterNo,
                                    Keys.READER_KEY_VERSE_NO to verse.verseNo,
                                ),
                            )
                        )
                    },
                ),
                BottomSheetMenuItem(
                    text = stringResource(Res.string.strLabelShare),
                    icon = painterResource(Res.drawable.dr_icon_share),
                    onClick = onShare,
                ),
                BottomSheetMenuItem(
                    text = stringResource(Res.string.strLabelReport),
                    icon = painterResource(Res.drawable.dr_icon_report_problem),
                    onClick = {
                        onDismiss()
                        Platform.links.browse(ApiConfig.GITHUB_ISSUES_VERSE_REPORT_URL)
                    },
                ),
            )
        },
    )
}
