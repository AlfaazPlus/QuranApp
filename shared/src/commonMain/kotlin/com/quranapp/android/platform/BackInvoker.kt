package com.quranapp.android.platform

import androidx.compose.runtime.Composable

@Composable
expect fun rememberBackInvoker(): () -> Unit
