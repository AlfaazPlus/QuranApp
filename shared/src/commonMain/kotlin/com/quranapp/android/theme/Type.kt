package com.quranapp.android.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.noto_nastaliq_urdu_regular
import com.quranapp.android.generated.resources.quran_common
import com.quranapp.android.generated.resources.scheherazadenew_regular
import com.quranapp.android.generated.resources.suracon
import com.quranapp.android.platform.Platform

val fontUrdu: FontFamily by lazy {
    Platform.fonts.createFontFamily(Res.font.noto_nastaliq_urdu_regular)
}

val fontArabic: FontFamily by lazy {
    Platform.fonts.createFontFamily(Res.font.scheherazadenew_regular)
}

val fontCommon: FontFamily by lazy {
    Platform.fonts.createFontFamily(Res.font.quran_common)
}

val fontSurah: FontFamily by lazy {
    Platform.fonts.createFontFamily(Res.font.suracon)
}

val appFontFamilyTitle = FontFamily.Default
val appFontFamily = FontFamily.Default

val tightTextStyle = TextStyle(
    lineHeightStyle = LineHeightStyle.Default.copy(
        mode = LineHeightStyle.Mode.Tight,
        alignment = LineHeightStyle.Alignment.Center,
    ),
)

private val defaultPlatformTextStyle = platformTextStyle(includeFontPadding = true)

val appTypography = Typography(
    bodyLarge = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamilyTitle,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamilyTitle,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamilyTitle,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    labelLarge = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),
    displayLarge = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamilyTitle,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp,
    ),
    displayMedium = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamilyTitle,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp,
    ),
    displaySmall = TextStyle(
        platformStyle = defaultPlatformTextStyle,
        fontFamily = appFontFamilyTitle,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
    ),
)

@Composable
fun getAppTypography(): Typography = appTypography

val type @Composable get() = MaterialTheme.typography
