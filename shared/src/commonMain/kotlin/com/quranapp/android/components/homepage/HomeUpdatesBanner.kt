package com.quranapp.android.components.homepage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.app_name
import com.quranapp.android.generated.resources.dr_icon_chevron_down
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import com.quranapp.android.generated.resources.dr_icon_update_app
import com.quranapp.android.generated.resources.nUpdates
import com.quranapp.android.generated.resources.strLabelUpdate
import com.quranapp.android.generated.resources.strTitleRecitations
import com.quranapp.android.generated.resources.strTitleScripts
import com.quranapp.android.generated.resources.strTitleTranslations
import com.quranapp.android.generated.resources.updateAvailable
import com.quranapp.android.generated.resources.whats_new
import com.quranapp.android.generated.resources.wordByWord
import com.quranapp.android.navigation.SettingRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.app.MockUpdateManager
import com.quranapp.android.utils.app.UpdateBannerDecision
import com.quranapp.android.utils.app.UpdateManager
import com.quranapp.android.utils.mediaplayer.RecitationVersionManager
import com.quranapp.android.utils.reader.FontVersionManager
import com.quranapp.android.utils.translation.TranslationVersionManager
import com.quranapp.android.utils.wbw.WbwVersionManager
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Immutable
internal data class HomeUpdatesSummary(
    val bannerDecision: UpdateBannerDecision,
    val recitationCount: Int,
    val translationCount: Int,
    val wbwCount: Int,
    val fontCount: Int,
) {
    val showAppUpdate: Boolean = bannerDecision.showInlineBanner
    val hasResourceUpdates: Boolean = recitationCount > 0 || translationCount > 0 || wbwCount > 0 || fontCount > 0
    val hasAnyUpdate: Boolean = showAppUpdate || hasResourceUpdates
    val updateCount: Int = (if (showAppUpdate) 1 else 0) +
            (if (recitationCount > 0) 1 else 0) +
            (if (translationCount > 0) 1 else 0) +
            (if (wbwCount > 0) 1 else 0) +
            (if (fontCount > 0) 1 else 0)
}

@Composable
internal fun rememberHomeUpdatesSummary(
    updateManager: UpdateManager = remember { UpdateManager.getInstance() },
): HomeUpdatesSummary {
    val bannerDecision by updateManager.bannerDecision.collectAsState()

    val recitationManager = remember { RecitationVersionManager.get() }
    val translationManager = remember { TranslationVersionManager.get() }
    val wbwManager = remember { WbwVersionManager.get() }

    LaunchedEffect(Unit) {
        recitationManager.refreshOutdatedState()
        translationManager.refreshOutdatedState()
        wbwManager.refreshOutdatedState()
        FontVersionManager.refreshOutdatedState()
    }

    val recitationState by recitationManager.updateUiState.collectAsState()
    val translationState by translationManager.updateUiState.collectAsState()
    val wbwState by wbwManager.updateUiState.collectAsState()
    val fontUpdates by FontVersionManager.availableUpdates.collectAsState()

    val mockResources = remember { MockUpdateManager.mockResourceCounts() }
    val recitationCount = mockResources?.recitations ?: recitationState.outdatedReciters.size
    val translationCount = mockResources?.translations ?: translationState.outdatedSlugs.size
    val wbwCount = mockResources?.wbw ?: wbwState.outdatedLanguageIds.size
    val fontCount = mockResources?.fonts ?: fontUpdates.size

    return HomeUpdatesSummary(
        bannerDecision = bannerDecision,
        recitationCount = recitationCount,
        translationCount = translationCount,
        wbwCount = wbwCount,
        fontCount = fontCount,
    )
}

@Composable
fun HomeUpdatesBanner() {
    val updateManager = remember { UpdateManager.getInstance() }
    val summary = rememberHomeUpdatesSummary(updateManager)
    val bannerDecision = summary.bannerDecision

    if (!summary.hasAnyUpdate) return

    var showNotesSheet by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    val openRoute: (String) -> Unit = { targetRoute ->
        Platform.navigator.navigate(SettingRoutes.screen(targetRoute))
    }

    HomeCompactBanner(
        onClick = { expanded = !expanded }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Res.drawable.dr_icon_update_app),
                contentDescription = null,
                tint = null,
                modifier = Modifier.size(28.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.updateAvailable),
                    style = typography.titleSmall,
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = pluralStringResource(
                        Res.plurals.nUpdates,
                        summary.updateCount,
                        summary.updateCount,
                    ),
                    style = typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                painter = painterResource(Res.drawable.dr_icon_chevron_down),
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
            )
        }

        if (expanded) {
            HorizontalDivider(
                color = colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            Column {
                val rows = buildList<@Composable () -> Unit> {
                    if (summary.showAppUpdate) {
                        add {
                            UpdateListRow(
                                title = stringResource(Res.string.app_name),
                                subtitle = bannerDecision.latestUpdate?.versionName?.takeIf { it.isNotBlank() },
                                action = if (bannerDecision.hasNotes) {
                                    stringResource(Res.string.whats_new)
                                } else {
                                    stringResource(Res.string.strLabelUpdate)
                                },
                                onClick = {
                                    if (bannerDecision.hasNotes) showNotesSheet = true
                                    else updateManager.openAppUpdateListing()
                                },
                            )
                        }
                    }

                    if (summary.recitationCount > 0) {
                        add {
                            UpdateListRow(
                                title = stringResource(Res.string.strTitleRecitations),
                                subtitle = pluralStringResource(
                                    Res.plurals.nUpdates,
                                    summary.recitationCount,
                                    summary.recitationCount,
                                ),
                                onClick = { openRoute(SettingRoutes.RECITATION_DOWNLOAD) },
                            )
                        }
                    }

                    if (summary.translationCount > 0) {
                        add {
                            UpdateListRow(
                                title = stringResource(Res.string.strTitleTranslations),
                                subtitle = pluralStringResource(
                                    Res.plurals.nUpdates,
                                    summary.translationCount,
                                    summary.translationCount,
                                ),
                                onClick = { openRoute(SettingRoutes.TRANSLATIONS) },
                            )
                        }
                    }

                    if (summary.wbwCount > 0) {
                        add {
                            UpdateListRow(
                                title = stringResource(Res.string.wordByWord),
                                subtitle = pluralStringResource(
                                    Res.plurals.nUpdates,
                                    summary.wbwCount,
                                    summary.wbwCount,
                                ),
                                onClick = { openRoute(SettingRoutes.WWB) },
                            )
                        }
                    }

                    if (summary.fontCount > 0) {
                        add {
                            UpdateListRow(
                                title = stringResource(Res.string.strTitleScripts),
                                subtitle = pluralStringResource(
                                    Res.plurals.nUpdates,
                                    summary.fontCount,
                                    summary.fontCount,
                                ),
                                onClick = { openRoute(SettingRoutes.SCRIPT) },
                            )
                        }
                    }
                }

                rows.forEachIndexed { index, row ->
                    if (index > 0) UpdateRowDivider()
                    row()
                }
            }
        }
    }

    if (showNotesSheet && bannerDecision.hasNotes) {
        AppUpdateNotesSheet(
            isOpen = true,
            updates = bannerDecision.availableUpdates,
            onDismiss = { showNotesSheet = false },
            onUpdateClick = { updateManager.openAppUpdateListing() },
        )
    }
}

@Composable
private fun UpdateListRow(
    title: String,
    subtitle: String? = null,
    action: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = typography.labelMedium,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }

        if (action != null) {
            Surface(
                shape = shapes.extraExtraLarge,
                color = colorScheme.primaryContainer,
            ) {
                Text(
                    text = action,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = typography.labelSmall,
                    maxLines = 1,
                )
            }
        } else {
            Icon(
                painter = painterResource(Res.drawable.dr_icon_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun UpdateRowDivider() {
    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
}
