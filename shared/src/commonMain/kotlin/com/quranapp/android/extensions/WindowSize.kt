package com.quranapp.android.extensions

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

@Composable
fun rememberWindowDpSize(): DpSize {
    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    return with(density) {
        DpSize(containerSize.width.toDp(), containerSize.height.toDp())
    }
}

@Composable
fun isWidthAtLeastMedium(): Boolean = rememberWindowDpSize().width >= 600.dp

@Composable
fun isExpandedTwoPane(): Boolean {
    val size = rememberWindowDpSize()
    return size.width >= 840.dp && size.height >= 480.dp
}
