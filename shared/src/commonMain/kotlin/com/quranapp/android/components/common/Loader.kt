/*
 * --------------------------------------------------------------------------
 * Project: SunnahApp
 * Created by Faisal Khan (http://github.com/faisalcodes) on July 06, 2023
 *
 * Copyright (c) 2023 All rights reserved.
 * --------------------------------------------------------------------------
 */

package com.quranapp.android.components.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.PeaceCircularLoader

@Composable
fun Loader(
    fill: Boolean = false,
    size: Dp = 36.dp,
) {
    if (fill) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            PeaceCircularLoader(size = size)
        }
    } else {
        PeaceCircularLoader(size = size)
    }
}
