package com.quranapp.android.theme

import android.app.Activity
import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.core.view.WindowCompat
import com.quranapp.android.AndroidAppContext

fun ThemeUtils.colorSchemeFromPreferences(
    context: Context,
    isDark: Boolean? = null,
    themeColor: String = getThemeColor(),
    isDynamicColor: Boolean = getDynamicColor(),
): ColorScheme {
    val dark = isDark ?: isDarkTheme()
    if (isDynamicColor && isDynamicColorSupported()) {
        return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    return palette(dark, themeColor)
}

internal actual fun platformDynamicColorScheme(isDark: Boolean): ColorScheme? {
    if (!ThemeUtils.isDynamicColorSupported()) return null
    val context = AndroidAppContext.get()
    return if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}

@Composable
internal actual fun dynamicColorScheme(isDarkTheme: Boolean): ColorScheme? {
    if (!ThemeUtils.isDynamicColorSupported()) return null
    val context = LocalContext.current
    return if (isDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}

@Composable
internal actual fun SyncSystemBars(isDarkTheme: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !isDarkTheme
            isAppearanceLightNavigationBars = !isDarkTheme
        }
    }
}

@Composable
internal actual fun OverrideSystemBars(isDark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return

    DisposableEffect(view, isDark) {
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)

        val previousLightNav = controller.isAppearanceLightNavigationBars
        val previousLightStatus = controller.isAppearanceLightStatusBars

        controller.isAppearanceLightNavigationBars = !isDark
        controller.isAppearanceLightStatusBars = !isDark

        onDispose {
            controller.isAppearanceLightNavigationBars = previousLightNav
            controller.isAppearanceLightStatusBars = previousLightStatus
        }
    }
}

internal actual fun platformTextStyle(includeFontPadding: Boolean): PlatformTextStyle? =
    PlatformTextStyle(includeFontPadding = includeFontPadding)
