package com.quranapp.android.platform.notification

import android.Manifest
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

@OptIn(ExperimentalPermissionsApi::class)
@Composable
actual fun rememberNotificationPermissionState(): NotificationPermissionState {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return GrantedNotificationPermissionState
    }

    val state = rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    return remember(state) { AndroidNotificationPermissionState(state) }
}

private object GrantedNotificationPermissionState : NotificationPermissionState {
    override val isGranted: Boolean = true
    override val shouldOpenSettings: Boolean = false
    override fun requestPermission() = Unit
}

@OptIn(ExperimentalPermissionsApi::class)
private class AndroidNotificationPermissionState(
    private val state: PermissionState,
) : NotificationPermissionState {
    override val isGranted: Boolean
        get() = state.status.isGranted

    override val shouldOpenSettings: Boolean
        get() = !state.status.shouldShowRationale

    override fun requestPermission() {
        state.launchPermissionRequest()
    }
}
