package com.quranapp.android.components.homepage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.quranapp.android.components.common.dialogs.AlertDialog
import com.quranapp.android.components.common.dialogs.AlertDialogAction
import com.quranapp.android.components.common.dialogs.AlertDialogActionStyle
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_update_app
import com.quranapp.android.generated.resources.strLabelUpdate
import com.quranapp.android.generated.resources.strMsgUpdateAvailable2Continue
import com.quranapp.android.utils.app.UpdateManager
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppUpdateRequiredDialog() {
    val updateManager = remember { UpdateManager.getInstance() }
    val bannerDecision by updateManager.bannerDecision.collectAsState()
    if (!bannerDecision.showCriticalDialog) return

    val notedUpdates = remember(bannerDecision.availableUpdates) {
        bannerDecision.availableUpdates.filter { !it.updateNotes.isNullOrBlank() }
    }

    AlertDialog(
        isOpen = true,
        onClose = {},
        title = "",
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
        actions = listOf(
            AlertDialogAction(
                text = stringResource(Res.string.strLabelUpdate),
                style = AlertDialogActionStyle.Danger,
                dismissOnClick = false,
                onClick = updateManager::openAppUpdateListing,
            ),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                painter = painterResource(Res.drawable.dr_icon_update_app),
                contentDescription = null,
                tint = null,
                modifier = Modifier.size(64.dp),
            )

            Text(
                text = stringResource(Res.string.strMsgUpdateAvailable2Continue),
                style = typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = colorScheme.onSurface,
            )

            if (notedUpdates.isNotEmpty()) {
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    notedUpdates.forEachIndexed { index, update ->
                        if (index > 0) {
                            HorizontalDivider(color = colorScheme.outlineVariant)
                        }

                        AppUpdateNoteSection(update)
                    }
                }
            }
        }
    }
}
