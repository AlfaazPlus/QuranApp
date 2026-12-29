package com.quranapp.android.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.PlatformTextStyle
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.locale.appLocaleFlow
import com.quranapp.android.platform.AppThemeMode
import com.quranapp.android.preferences.DataStoreManager

@Immutable
data class ThemeState(
    val themeMode: AppThemeMode,
    val isDarkTheme: Boolean,
    val themeColor: String,
    val isDynamicColor: Boolean,
    val isAmoled: Boolean,
)

@Composable
fun ThemeUtils.observeThemeState(): ThemeState {
    val prefs = DataStoreManager.observeMultiple(
        ThemeUtils.KEY_THEME_MODE,
        ThemeUtils.KEY_THEME_COLOR,
        ThemeUtils.KEY_THEME_DYNAMIC_COLOR,
        ThemeUtils.KEY_THEME_AMOLED,
    )
    val themeMode = AppThemeMode.fromStorage(prefs.get(ThemeUtils.KEY_THEME_MODE))
    val systemDark = isSystemInDarkTheme()

    return ThemeState(
        themeMode = themeMode,
        isDarkTheme = isDarkTheme(themeMode, systemDark),
        themeColor = prefs.get(ThemeUtils.KEY_THEME_COLOR),
        isDynamicColor = prefs.get(ThemeUtils.KEY_THEME_DYNAMIC_COLOR),
        isAmoled = prefs.get(ThemeUtils.KEY_THEME_AMOLED),
    )
}

@Composable
fun QuranAppTheme(
    content: @Composable () -> Unit,
) {
    val theme = ThemeUtils.observeThemeState()
    val dynamicScheme = if (theme.isDynamicColor) dynamicColorScheme(theme.isDarkTheme) else null
    val colorScheme = ThemeUtils.resolveColorScheme(
        isDark = theme.isDarkTheme,
        themeColor = theme.themeColor,
        isDynamicColor = theme.isDynamicColor,
        isAmoled = theme.isAmoled,
        dynamicScheme = dynamicScheme,
    )
    val appLocale by appLocaleFlow.collectAsState()

    SyncSystemBars(theme.isDarkTheme)

    CompositionLocalProvider(LocalAppLocale provides appLocale) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography,
            content = content,
        )
    }
}

@Composable
fun ThemeUtils.observeThemeMode(): AppThemeMode =
    AppThemeMode.fromStorage(DataStoreManager.observe(ThemeUtils.KEY_THEME_MODE))

@Composable
fun ThemeUtils.observeDarkTheme(): Boolean {
    return isDarkTheme(observeThemeMode(), isSystemInDarkTheme())
}

@Composable
fun ThemeUtils.observeIsMonoPalette(): Boolean {
    val prefs = DataStoreManager.observeMultiple(
        ThemeUtils.KEY_THEME_COLOR,
        ThemeUtils.KEY_THEME_DYNAMIC_COLOR,
    )

    return prefs.get(ThemeUtils.KEY_THEME_COLOR) == ThemeUtils.THEME_COLOR_MONO &&
        !prefs.get(ThemeUtils.KEY_THEME_DYNAMIC_COLOR)
}

@Composable
fun ThemeUtils.observeColorScheme(
    isDarkTheme: Boolean? = null,
): ColorScheme {
    val theme = observeThemeState()

    return resolveColorScheme(
        isDark = isDarkTheme ?: theme.isDarkTheme,
        themeColor = theme.themeColor,
        isDynamicColor = theme.isDynamicColor,
        isAmoled = theme.isAmoled,
    )
}

@Composable
internal expect fun dynamicColorScheme(isDarkTheme: Boolean): ColorScheme?

@Composable
internal expect fun SyncSystemBars(isDarkTheme: Boolean)

@Composable
internal expect fun OverrideSystemBars(isDark: Boolean)

internal expect fun platformTextStyle(includeFontPadding: Boolean): PlatformTextStyle?

internal expect fun platformDynamicColorScheme(isDark: Boolean): ColorScheme?
