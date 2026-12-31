package com.quranapp.android.learn

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.noto_sans_bengali
import com.quranapp.android.platform.Platform
import com.quranapp.android.theme.appTypography

private val fontBengali by lazy { Platform.fonts.createFontFamily(Res.font.noto_sans_bengali) }

internal val bengaliTypography: Typography by lazy {
    fun TextStyle.bengali() = copy(fontFamily = fontBengali, lineHeight = fontSize * 1.6f)
    with(appTypography) {
        copy(
            displayLarge = displayLarge.bengali(), displayMedium = displayMedium.bengali(), displaySmall = displaySmall.bengali(),
            headlineLarge = headlineLarge.bengali(), headlineMedium = headlineMedium.bengali(), headlineSmall = headlineSmall.bengali(),
            titleLarge = titleLarge.bengali(), titleMedium = titleMedium.bengali(), titleSmall = titleSmall.bengali(),
            bodyLarge = bodyLarge.bengali(), bodyMedium = bodyMedium.bengali(), bodySmall = bodySmall.bengali(),
            labelLarge = labelLarge.bengali(), labelMedium = labelMedium.bengali(), labelSmall = labelSmall.bengali(),
        )
    }
}
