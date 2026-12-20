package com.quranapp.android.utils.reader

object QuranScripts {
    const val UTHMANI = "uthmani"
    const val DEFAULT = UTHMANI

    fun coerce(scriptCode: String): String =
        scriptCode.ifBlank { DEFAULT }
}
