package com.quranapp.android.components.homepage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quranapp.android.api.models.AppUpdate
import com.quranapp.android.components.common.dialogs.BottomSheet
import com.quranapp.android.components.common.markdown.MarkdownText
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_close
import com.quranapp.android.generated.resources.strLabelClose
import com.quranapp.android.generated.resources.strLabelUpdate
import com.quranapp.android.generated.resources.whats_new
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppUpdateNotesSheet(
    isOpen: Boolean,
    updates: List<AppUpdate>,
    onDismiss: () -> Unit,
    onUpdateClick: () -> Unit,
) {
    val notedUpdates = remember(updates) {
        updates.filter { !it.updateNotes.isNullOrBlank() }
    }

    BottomSheet(
        headerArrangement = Arrangement.Start,
        isOpen = isOpen,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                notedUpdates.forEachIndexed { index, update ->
                    if (index > 0) {
                        HorizontalDivider(color = colorScheme.outlineVariant)
                    }

                    AppUpdateNoteSection(update)
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onUpdateClick()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(Res.string.strLabelUpdate))
            }
        }
    }
}

@Composable
internal fun AppUpdateNoteSection(update: AppUpdate) {
    if (update.updateNotes.isNullOrBlank()) {
        return
    }

    val versionLabel = update.versionName?.takeIf { it.isNotBlank() } ?: update.version.toString()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = versionLabel,
            style = typography.labelMedium,
            color = colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )

        MarkdownText(markdown = update.updateNotes)
    }
}
