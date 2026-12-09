package com.quranapp.android.utils.miscellenous

import android.text.format.DateFormat as AndroidDateFormat
import com.quranapp.android.locale.AppLocale
import com.quranapp.android.locale.platformLocale
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date

internal actual fun platformFormatLocalizedTime(epochMillis: Long, locale: AppLocale): String {
    return DateFormat.getTimeInstance(DateFormat.SHORT, locale.platformLocale)
        .format(Date(epochMillis))
}

internal actual fun platformFormatLocalizedDate(
    epochMillis: Long,
    includeYear: Boolean,
    locale: AppLocale,
): String {
    val javaLocale = locale.platformLocale
    val skeleton = if (includeYear) "d MMM yyyy" else "d MMM"
    val pattern = AndroidDateFormat.getBestDateTimePattern(javaLocale, skeleton)
    return SimpleDateFormat(pattern, javaLocale).format(Date(epochMillis))
}
