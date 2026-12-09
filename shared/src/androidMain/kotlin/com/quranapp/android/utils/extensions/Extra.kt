package com.quranapp.android.utils.extensions

import android.content.Intent
import com.quranapp.android.api.JsonHelper

inline fun <reified T> Intent.kotlinSerializableExtra(key: String): T? =
    getStringExtra(key)?.let { JsonHelper.json.decodeFromString(it) }
