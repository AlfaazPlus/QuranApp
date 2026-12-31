package com.quranapp.android.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.IndexMenu
import com.alfaazplus.peacedesign.ui.components.IndexMenuItem
import com.quranapp.android.components.common.dialogs.SimpleTooltip
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.donate
import com.quranapp.android.generated.resources.dr_icon_close
import com.quranapp.android.generated.resources.dr_icon_hamburger
import com.quranapp.android.generated.resources.dr_icon_info
import com.quranapp.android.generated.resources.dr_icon_rate
import com.quranapp.android.generated.resources.dr_icon_settings
import com.quranapp.android.generated.resources.dr_icon_share
import com.quranapp.android.generated.resources.ic_donate
import com.quranapp.android.generated.resources.icon_clean
import com.quranapp.android.generated.resources.icon_import_export
import com.quranapp.android.generated.resources.strDescClose
import com.quranapp.android.generated.resources.strMsgShareApp
import com.quranapp.android.generated.resources.strTitleAboutUs
import com.quranapp.android.generated.resources.strTitleDownloadSunnahApp
import com.quranapp.android.generated.resources.strTitleMenu
import com.quranapp.android.generated.resources.strTitleRateApp
import com.quranapp.android.generated.resources.strTitleSettings
import com.quranapp.android.generated.resources.strTitleShareApp
import com.quranapp.android.generated.resources.sunnahapp_logo_icon
import com.quranapp.android.generated.resources.titleExportData
import com.quranapp.android.generated.resources.titleStorageCleanup
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.navigation.AppRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.app.FeatureBadgeManager
import com.quranapp.android.utils.app.FeatureNode
import com.quranapp.android.utils.app.UrlsManager
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun indexMenuGroups(onDonate: () -> Unit): List<List<IndexMenuItem>> {
    val scope = rememberCoroutineScope()
    val badgeState by FeatureBadgeManager.state.collectAsState()
    val primary = colorScheme.primary

    return listOf(
        listOf(
            IndexMenuItem(
                title = stringResource(Res.string.strTitleSettings),
                icon = painterResource(Res.drawable.dr_icon_settings),
                showBadge = badgeState.shouldShow(FeatureNode.SETTINGS),
                onClick = {
                    Platform.navigator.navigate(AppRoute.Screen(AppRoutes.SETTINGS))
                },
            ),
            IndexMenuItem(
                title = stringResource(Res.string.titleStorageCleanup),
                icon = painterResource(Res.drawable.icon_clean),
                onClick = {
                    Platform.navigator.navigate(AppRoute.Screen(AppRoutes.STORAGE_CLEANUP))
                },
            ),
            IndexMenuItem(
                title = stringResource(Res.string.titleExportData),
                icon = painterResource(Res.drawable.icon_import_export),
                onClick = {
                    Platform.navigator.navigate(AppRoute.Screen(AppRoutes.EXPORT_IMPORT))
                },
            ),
        ),
        listOf(
            IndexMenuItem(
                title = stringResource(Res.string.strTitleAboutUs),
                icon = painterResource(Res.drawable.dr_icon_info),
                onClick = {
                    Platform.navigator.navigate(AppRoute.Screen(AppRoutes.ABOUT))
                },
            ),
            IndexMenuItem(
                title = stringResource(Res.string.strTitleRateApp),
                icon = painterResource(Res.drawable.dr_icon_rate),
                onClick = {
                    Platform.links.openStore()
                },
            ),
            IndexMenuItem(
                title = stringResource(Res.string.strTitleShareApp),
                icon = painterResource(Res.drawable.dr_icon_share),
                onClick = {
                    scope.launch {
                        Platform.links.shareText(
                            text = getString(
                                Res.string.strMsgShareApp,
                                Platform.links.storeWebLink(),
                            ),
                            chooserTitle = getString(Res.string.strTitleShareApp),
                        )
                    }
                },
            ),
            IndexMenuItem(
                title = stringResource(Res.string.strTitleDownloadSunnahApp),
                icon = painterResource(Res.drawable.sunnahapp_logo_icon),
                iconTint = primary,
                onClick = {
                    Platform.links.openStore("com.alfaazplus.sunnah")
                },
            ),
            IndexMenuItem(
                title = stringResource(Res.string.donate),
                icon = painterResource(Res.drawable.ic_donate),
                iconTint = primary,
                onClick = onDonate,
            ),
        ),
    )
}

@Composable
fun IndexMenuButton() {
    var showMenu by rememberSaveable { mutableStateOf(false) }
    val openLink = rememberInfoLinks()
    val badgeState by FeatureBadgeManager.state.collectAsState()
    val menuTitle = stringResource(Res.string.strTitleMenu)

    SimpleTooltip(text = menuTitle) {
        IconButton(
            modifier = Modifier.size(40.dp),
            onClick = {
                showMenu = true
            },
        ) {
            BadgedBox(
                badge = {
                    if (badgeState.shouldShow(FeatureNode.INDEX_MENU)) {
                        Badge(containerColor = colorScheme.primary)
                    }
                },
            ) {
                Icon(
                    painter = painterResource(Res.drawable.dr_icon_hamburger),
                    contentDescription = menuTitle,
                    tint = colorScheme.onSurface,
                )
            }
        }
    }

    IndexMenu(
        isOpen = showMenu,
        onDismiss = {
            showMenu = false
        },
        title = menuTitle,
        icon = painterResource(Res.drawable.dr_icon_hamburger),
        closeIcon = painterResource(Res.drawable.dr_icon_close),
        closeContentDescription = stringResource(Res.string.strDescClose),
        groups = {
            indexMenuGroups(onDonate = { openLink(UrlsManager.URL_KEY_DONATION) })
        },
    )
}
