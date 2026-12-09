package com.quranapp.android

import android.content.Context
import android.content.pm.ApplicationInfo
import com.quranapp.android.shared.BuildConfig

object AndroidAppContext {
    @Volatile
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
        BuildConfig.DEBUG =
            (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    fun get(): Context {
        check(::appContext.isInitialized) {
            "AndroidAppContext is not initialized"
        }

        return appContext
    }
}
