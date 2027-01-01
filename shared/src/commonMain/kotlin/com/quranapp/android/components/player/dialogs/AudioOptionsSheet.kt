package com.quranapp.android.components.player.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.AlertCard
import com.quranapp.android.components.common.RadioItem
import com.alfaazplus.peacedesign.ui.components.BottomSheet
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.audioBothArabicTranslation
import com.quranapp.android.generated.resources.audioOnlyArabic
import com.quranapp.android.generated.resources.audioOnlyTranslation
import com.quranapp.android.generated.resources.audioOption
import com.quranapp.android.generated.resources.dr_icon_settings
import com.quranapp.android.generated.resources.msgRecitationGroupSize
import com.quranapp.android.generated.resources.titleRecitationGroupSize
import com.quranapp.android.preferences.RecitationPreferences
import com.quranapp.android.utils.mediaplayer.AudioOption
import com.quranapp.android.utils.mediaplayer.RecitationController
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioOptionsSheet(
    controller: RecitationController,
    isOpen: Boolean,
    onClose: () -> Unit,
) {
    val selectedAudioOption = RecitationPreferences.observeAudioOption()
    val selectedVerseGroupSize = RecitationPreferences.observeVerseGroupSize()
    val coroutineScope = rememberCoroutineScope()

    val items = listOf(
        Pair(AudioOption.ONLY_QURAN, Res.string.audioOnlyArabic),
        Pair(AudioOption.ONLY_TRANSLATION, Res.string.audioOnlyTranslation),
        Pair(AudioOption.BOTH, Res.string.audioBothArabicTranslation),
    )

    val verseGroupSizes = listOf(1, 2, 3, 5, 10)
    val sizeOptionEnabled = selectedAudioOption == AudioOption.BOTH
    val sizeOptionOpacity = if (sizeOptionEnabled) 1f else 0.5f

    BottomSheet(
        isOpen = isOpen,
        onDismiss = onClose,
        icon = painterResource(Res.drawable.dr_icon_settings),
        title = stringResource(Res.string.audioOption),
    ) {
        Column(
            modifier = Modifier
                .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 48.dp)
                .verticalScroll(
                    rememberScrollState()
                ),
        ) {
            items.forEach { (option, title) ->
                RadioItem(
                    title = title,
                    selected = option == selectedAudioOption,
                    onClick = {
                        coroutineScope.launch {
                            RecitationPreferences.setAudioOption(option)
                            controller.setAudioOption(option)
                        }
                    },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(Res.string.titleRecitationGroupSize),
                style = typography.titleSmall,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .alpha(sizeOptionOpacity),
                color = colorScheme.primary
            )

            AlertCard(
                modifier = Modifier.alpha(sizeOptionOpacity)
            ) {
                Text(
                    text = stringResource(Res.string.msgRecitationGroupSize),
                    style = typography.bodyMedium
                )
            }

            FlowRow(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .alpha(sizeOptionOpacity)
            ) {
                verseGroupSizes.forEach { size ->
                    FilterChip(
                        selected = size == selectedVerseGroupSize,
                        enabled = sizeOptionEnabled,
                        onClick = {
                            if (sizeOptionEnabled) {
                                coroutineScope.launch {
                                    RecitationPreferences.setVerseGroupSize(size)
                                    controller.setVerseGroupSize(size)
                                }
                            }
                        },
                        label = { Text(size.toString()) },
                        modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colorScheme.primary,
                            selectedLabelColor = colorScheme.onPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = size == selectedVerseGroupSize,
                            borderColor = colorScheme.outlineVariant,
                        ),
                    )
                }
            }
        }
    }
}
