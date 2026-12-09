package com.quranapp.android.platform.notification

import androidx.compose.runtime.Composable

interface NotificationPermissionState {
    val isGranted: Boolean
    val shouldOpenSettings: Boolean
    fun requestPermission()
}

@Composable
expect fun rememberNotificationPermissionState(): NotificationPermissionState
