package com.quranapp.android.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.strLabelSystemDefault
import com.quranapp.android.generated.resources.strLabelThemeDark
import com.quranapp.android.generated.resources.strLabelThemeLight
import com.quranapp.android.platform.AppThemeMode
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.DataStoreManager
import com.quranapp.android.preferences.PrefKey
import com.alfaazplus.peacedesign.theme.colors.BaseColors
import com.alfaazplus.peacedesign.theme.colors.ThemeBlueColors
import com.alfaazplus.peacedesign.theme.colors.ThemeDefaultColors
import com.alfaazplus.peacedesign.theme.colors.ThemeMonoColors
import com.alfaazplus.peacedesign.theme.colors.ThemePurpleColors
import com.alfaazplus.peacedesign.theme.colors.ThemeRedColors
import com.alfaazplus.peacedesign.theme.colors.ThemeVioletColors
import com.alfaazplus.peacedesign.theme.colors.ThemeYellowColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.StringResource

object ThemeUtils {
    val KEY_THEME_MODE =
        PrefKey(stringPreferencesKey("v2.theme_mode"), AppThemeMode.System.storageKey)
    val KEY_THEME_COLOR = PrefKey(stringPreferencesKey("v2.theme_color"), THEME_COLOR_DEFAULT)
    val KEY_THEME_DYNAMIC_COLOR =
        PrefKey(booleanPreferencesKey("v2.theme_dynamic_color"), DEFAULT_DYNAMIC_COLOR)
    val KEY_THEME_AMOLED =
        PrefKey(booleanPreferencesKey("v2.theme_amoled"), DEFAULT_AMOLED)

    const val THEME_COLOR_DEFAULT = "default"
    const val THEME_COLOR_BLUE = "blue"
    const val THEME_COLOR_RED = "red"
    const val THEME_COLOR_PURPLE = "purple"
    const val THEME_COLOR_MONO = "mono"
    const val THEME_COLOR_VIOLET = "violet"
    const val THEME_COLOR_YELLOW = "yellow"
    const val LEGACY_THEME_COLOR_AMOLED = "amoled"

    const val DEFAULT_DYNAMIC_COLOR = false
    const val DEFAULT_AMOLED = false

    fun resolveThemeModeLabel(themeMode: AppThemeMode): StringResource {
        return when (themeMode) {
            AppThemeMode.Light -> Res.string.strLabelThemeLight
            AppThemeMode.Dark -> Res.string.strLabelThemeDark
            AppThemeMode.System -> Res.string.strLabelSystemDefault
        }
    }

    fun applyNightMode(mode: AppThemeMode = getThemeMode()) {
        Platform.environment.applyThemeMode(mode)
    }

    fun getThemeMode(): AppThemeMode {
        return AppThemeMode.fromStorage(DataStoreManager.read(KEY_THEME_MODE))
    }

    suspend fun setThemeMode(themeMode: AppThemeMode) {
        DataStoreManager.write(KEY_THEME_MODE, themeMode.storageKey)
    }

    fun getThemeColor(): String {
        return DataStoreManager.read(KEY_THEME_COLOR)
    }

    fun getDynamicColor(): Boolean {
        return DataStoreManager.read(KEY_THEME_DYNAMIC_COLOR)
    }

    fun getAmoled(): Boolean {
        return DataStoreManager.read(KEY_THEME_AMOLED)
    }

    fun isDynamicColorSupported(): Boolean =
        Platform.environment.isDynamicColorSupported

    fun isDarkTheme(
        themeMode: AppThemeMode = getThemeMode(),
        systemDark: Boolean = Platform.environment.isDarkTheme,
    ): Boolean {
        return when (themeMode) {
            AppThemeMode.Light -> false
            AppThemeMode.Dark -> true
            AppThemeMode.System -> systemDark
        }
    }

    suspend fun setThemeColor(themeColor: String) {
        DataStoreManager.write(KEY_THEME_COLOR, themeColor)
    }

    suspend fun setDynamicColor(isDynamicColor: Boolean) {
        DataStoreManager.write(KEY_THEME_DYNAMIC_COLOR, isDynamicColor)
    }

    suspend fun setAmoled(isAmoled: Boolean) {
        DataStoreManager.write(KEY_THEME_AMOLED, isAmoled)
    }

    suspend fun repairStoredPreferencesIfNeeded() {
        if (getThemeColor() == LEGACY_THEME_COLOR_AMOLED) {
            DataStoreManager.edit {
                this[KEY_THEME_AMOLED.key] = true
                this[KEY_THEME_COLOR.key] = THEME_COLOR_DEFAULT
            }
        }
    }

    fun widgetAppearancePreferencesFlow(): Flow<Triple<String, String, Boolean>> {
        return combine(
            DataStoreManager.flow(KEY_THEME_MODE),
            DataStoreManager.flow(KEY_THEME_COLOR),
            DataStoreManager.flow(KEY_THEME_DYNAMIC_COLOR),
        ) { mode, color, dynamicColor ->
            Triple(mode, color, dynamicColor)
        }.distinctUntilChanged()
    }

    fun palette(isDarkTheme: Boolean, themeColor: String): ColorScheme {
        val preferredColor: BaseColors = when (themeColor) {
            THEME_COLOR_BLUE -> ThemeBlueColors()
            THEME_COLOR_RED -> ThemeRedColors()
            THEME_COLOR_PURPLE -> ThemePurpleColors()
            THEME_COLOR_MONO -> ThemeMonoColors()
            THEME_COLOR_VIOLET -> ThemeVioletColors()
            THEME_COLOR_YELLOW -> ThemeYellowColors()
            else -> ThemeDefaultColors()
        }

        return if (isDarkTheme) preferredColor.darkColors() else preferredColor.lightColors()
    }

    private fun applyAmoled(
        scheme: ColorScheme,
        isDarkTheme: Boolean,
        isAmoled: Boolean,
    ): ColorScheme {
        return if (isDarkTheme && isAmoled) {
            scheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceVariant = Color(0xFF141414),
                surfaceDim = Color.Black,
                surfaceBright = Color(0xFF1A1A1A),
                surfaceTint = Color.Black,
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color.Black,
                surfaceContainer = Color(0xFF0A0A0A),
                surfaceContainerHigh = Color(0xFF121212),
                surfaceContainerHighest = Color(0xFF1A1A1A),
            )
        } else {
            scheme
        }
    }

    fun resolveColorScheme(
        isDark: Boolean? = null,
        themeColor: String = getThemeColor(),
        isDynamicColor: Boolean = getDynamicColor(),
        isAmoled: Boolean = getAmoled(),
        dynamicScheme: ColorScheme? = null,
    ): ColorScheme {
        val dark = isDark ?: isDarkTheme()

        val scheme = if (isDynamicColor && isDynamicColorSupported()) {
            dynamicScheme ?: platformDynamicColorScheme(dark) ?: palette(dark, themeColor)
        } else {
            palette(dark, themeColor)
        }

        return applyAmoled(scheme, dark, isAmoled)
    }
}
