package com.quranapp.android.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.MainAppBar
import com.quranapp.android.components.mainBottomNavigationOuterHeight
import com.quranapp.android.components.homepage.AutoBackupDeletedBanner
import com.quranapp.android.components.homepage.HomeUpdatesBanner
import com.quranapp.android.components.homepage.HomeSectionFeaturedReading
import com.quranapp.android.components.homepage.HomeSectionVersesCollections
import com.quranapp.android.components.homepage.HomeTabbedSection
import com.quranapp.android.components.player.MINI_PLAYER_HEIGHT

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import com.quranapp.android.components.homepage.HomeCompactBanner
import com.quranapp.android.components.homepage.HomeCompactBannerIconBadge
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import com.quranapp.android.generated.resources.ic_book_open_text
import com.quranapp.android.generated.resources.learn_to_read
import com.quranapp.android.generated.resources.learn_to_read_subtitle
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.platform.Platform
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val HOME_HISTORY_LIMIT = 10

@Composable
fun HomeScreen() {
    Scaffold(
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        topBar = { MainAppBar() },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 64.dp)
                .padding(bottom = MINI_PLAYER_HEIGHT)
                .padding(bottom = mainBottomNavigationOuterHeight()),
        ) {
            HomeUpdatesBanner()
            AutoBackupDeletedBanner()

            LearnToReadEntry()

            HomeTabbedSection()

            HomeSectionFeaturedReading()

            HomeSectionVersesCollections()
        }
    }
}

@Composable
private fun LearnToReadEntry() {
    HomeCompactBanner(
        onClick = {
            Platform.navigator.navigate(
                AppRoute.Screen(screen = "com.quranapp.android.activities.ActivityLearn"),
            )
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeCompactBannerIconBadge(accentColor = colorScheme.primary) {
                Icon(
                    painter = painterResource(Res.drawable.ic_book_open_text),
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.learn_to_read),
                    style = typography.titleMedium,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.learn_to_read_subtitle),
                    style = typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(Res.drawable.dr_icon_chevron_right),
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
