package com.quranapp.android.utils.extensions

import android.content.Context
import android.util.DisplayMetrics
import android.util.TypedValue
import androidx.annotation.Dimension
import androidx.annotation.Px


fun Context.getDisplayMetrics(): DisplayMetrics = resources.displayMetrics

@Dimension
fun Context.dp2px(@Dimension(unit = Dimension.DP) dpValue: Float): Int {
    return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dpValue, getDisplayMetrics())
        .toInt()
}

/**
 * @param spValue int value in SP
 * @return int value in [Px]
 */
@Dimension
fun Context.sp2px(@Dimension(unit = Dimension.SP) spValue: Float): Int {
    return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, spValue, getDisplayMetrics())
        .toInt()
}
