package com.quranapp.android.screens.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.quranapp.android.components.MainBottomNavigationBar
import com.quranapp.android.components.mainBottomNavigationOuterHeight
import com.quranapp.android.components.homepage.AppUpdateRequiredDialog
import com.quranapp.android.components.miscellenous.LastCrashReportDialog
import com.quranapp.android.components.player.RecitationPlayerSheet
import com.quranapp.android.navigation.HomeTab
import com.quranapp.android.preferences.AppPreferences
import com.quranapp.android.screens.reader.ReaderIndexScreen
import com.quranapp.android.utils.app.ResourceUpdateManager
import com.quranapp.android.utils.app.UpdateManager
import kotlinx.coroutines.launch

@Composable
fun MainScreen() {
    val tabs = remember { HomeTab.entries }
    val startTab = remember { AppPreferences.getStartHomeTab() }
    val startIndex = remember(startTab) { tabs.indexOf(startTab).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { tabs.size })
    val currentTab = tabs[pagerState.currentPage]
    val visitedTabs = remember { mutableStateSetOf(startTab) }

    val density = LocalDensity.current
    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarHeight = mainBottomNavigationOuterHeight()
    val bottomBarHeightPx = with(density) { bottomBarHeight.toPx() }

    val bottomBarOffsetPx = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        // Process-start refresh already ran in manager init; these are later cooldown-guarded re-checks.
        UpdateManager.getInstance().ensureAppUpdatesRefreshed()
        ResourceUpdateManager.getInstance().ensureUpdatesChecked()
    }

    LaunchedEffect(bottomBarHeightPx) {
        bottomBarOffsetPx.updateBounds(lowerBound = -bottomBarHeightPx, upperBound = 0f)
    }

    LaunchedEffect(currentTab) {
        visitedTabs.add(currentTab)
        if (bottomBarOffsetPx.value != 0f) {
            bottomBarOffsetPx.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (bottomBarOffsetPx.value != 0f) {
            coroutineScope.launch {
                bottomBarOffsetPx.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = currentTab != startTab,
        onBackCompleted = {
            coroutineScope.launch {
                pagerState.scrollToPage(startIndex)
            }
        },
    )

    val nestedScrollConnection = remember(bottomBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (bottomBarHeightPx <= 0f || consumed.y == 0f) return Offset.Zero
                val nextOffset = (bottomBarOffsetPx.value + consumed.y)
                    .coerceIn(-bottomBarHeightPx, 0f)
                coroutineScope.launch {
                    bottomBarOffsetPx.snapTo(nextOffset)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (bottomBarHeightPx > 0f) {
                    val target = if (-bottomBarOffsetPx.value > bottomBarHeightPx * 0.5f) {
                        -bottomBarHeightPx
                    } else {
                        0f
                    }
                    if (bottomBarOffsetPx.value != target) {
                        bottomBarOffsetPx.animateTo(
                            targetValue = target,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        )
                    }
                }
                return Velocity.Zero
            }
        }
    }

    val collapseOffsetDp = with(density) { (-bottomBarOffsetPx.value).coerceAtLeast(0f).toDp() }
    val visibleBottomBarHeight = (bottomBarHeight - collapseOffsetDp).coerceAtLeast(0.dp)

    LastCrashReportDialog()
    AppUpdateRequiredDialog()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            beyondViewportPageCount = tabs.size - 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val tab = tabs[page]
            if (tab in visitedTabs) {
                when (tab) {
                    HomeTab.HOME -> HomeScreen()
                    HomeTab.QURAN -> ReaderIndexScreen()
                    HomeTab.LIBRARY -> LibraryScreen()
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(navBarBottomInset)
                .background(colorScheme.background),
        )

        MainBottomNavigationBar(
            currentTab = currentTab,
            onSelectTab = { tab ->
                val targetIndex = tabs.indexOf(tab)
                if (targetIndex >= 0 && targetIndex != pagerState.currentPage) {
                    coroutineScope.launch {
                        pagerState.scrollToPage(targetIndex)
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer { translationY = -bottomBarOffsetPx.value },
        )

        RecitationPlayerSheet(
            collapsedBottomInset = visibleBottomBarHeight,
        )
    }
}
