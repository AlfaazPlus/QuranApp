package com.quranapp.android.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_home
import com.quranapp.android.generated.resources.ic_library
import com.quranapp.android.generated.resources.library
import com.quranapp.android.generated.resources.quran_kareem
import com.quranapp.android.generated.resources.strLabelNavHome
import com.quranapp.android.generated.resources.strTitleQuran
import com.quranapp.android.navigation.HomeTab
import com.quranapp.android.theme.alpha
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

val MainBottomNavBarHeight = 70.dp

@Composable
fun mainBottomNavigationOuterHeight(): Dp {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return MainBottomNavBarHeight + navBarBottom
}

@Composable
fun MainBottomNavigationBar(
    currentTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colorScheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(MainBottomNavBarHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {

            BottomItem(
                Res.string.strLabelNavHome,
                Res.drawable.dr_icon_home,
                currentTab == HomeTab.HOME,
            ) {
                onSelectTab(HomeTab.HOME)
            }

            val isQuranSelected = currentTab == HomeTab.QURAN

            Box(
                modifier = Modifier
                    .height(52.dp)
                    .width(140.dp)
                    .clip(CircleShape)
                    .background(if (isQuranSelected) colorScheme.primary else Color.Transparent)
                    .border(
                        1.dp,
                        if (isQuranSelected) Color.Transparent else colorScheme.outlineVariant,
                        CircleShape
                    )
                    .clickable {
                        onSelectTab(HomeTab.QURAN)
                    }
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(Res.drawable.quran_kareem),
                    contentDescription = stringResource(Res.string.strTitleQuran),
                    tint = if (isQuranSelected) colorScheme.onPrimary
                    else colorScheme.onSurface.alpha(0.75f)
                )
            }

            BottomItem(
                Res.string.library, Res.drawable.ic_library,
                currentTab == HomeTab.LIBRARY,
            ) {
                onSelectTab(HomeTab.LIBRARY)
            }
        }
    }
}

@Composable
private fun RowScope.BottomItem(
    title: StringResource,
    icon: DrawableResource,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val tint = if (isActive) colorScheme.primary else colorScheme.onSurface.alpha(0.75f)

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painterResource(icon),
            contentDescription = stringResource(title),
            tint = tint
        )
        Text(
            stringResource(title),
            style = typography.labelSmall,
            color = tint
        )
    }
}
