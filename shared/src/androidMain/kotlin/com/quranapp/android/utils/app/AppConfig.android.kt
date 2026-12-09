package com.quranapp.android.utils.app

import com.quranapp.android.shared.BuildConfig

actual val IS_DEBUG: Boolean
    get() = BuildConfig.DEBUG

actual val APP_VERSION_CODE: Int = BuildConfig.VERSION_CODE
actual val APP_VERSION_NAME: String
    get() = if (IS_DEBUG) "${BuildConfig.VERSION_NAME}-debug" else BuildConfig.VERSION_NAME
