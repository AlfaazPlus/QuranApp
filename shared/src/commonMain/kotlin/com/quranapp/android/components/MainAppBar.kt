package com.quranapp.android.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.amoledAppBarBottomBorder
import com.quranapp.android.components.common.dialogs.SimpleTooltip
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.app_name
import com.quranapp.android.generated.resources.dr_icon_search
import com.quranapp.android.generated.resources.logo_full_dark
import com.quranapp.android.generated.resources.logo_full_light
import com.quranapp.android.generated.resources.strLabelNavSearch
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.navigation.AppRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.theme.observeDarkTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppBar() {
    val isDark = ThemeUtils.observeDarkTheme()

    TopAppBar(
        modifier = Modifier
            .shadow(4.dp)
            .amoledAppBarBottomBorder(),
        title = {
            Image(
                painter = painterResource(
                    if (isDark) Res.drawable.logo_full_light else Res.drawable.logo_full_dark
                ),
                contentDescription = stringResource(Res.string.app_name),
                modifier = Modifier.height(32.dp),
                contentScale = ContentScale.Fit,
            )
        },
        actions = {
            SimpleTooltip(text = stringResource(Res.string.strLabelNavSearch)) {
                IconButton(
                    modifier = Modifier.size(40.dp),
                    onClick = {
                        Platform.navigator.navigate(AppRoute.Screen(AppRoutes.SEARCH))
                    }
                ) {
                    Icon(
                        painter = painterResource(
                            Res.drawable.dr_icon_search
                        ),
                        contentDescription = stringResource(Res.string.strLabelNavSearch),
                        tint = colorScheme.onSurface
                    )
                }
            }

            IndexMenuButton()
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.surfaceContainer),
    )
}
