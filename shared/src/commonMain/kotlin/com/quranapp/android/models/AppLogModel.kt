package com.quranapp.android.models

import okio.Path

data class AppLogModel(
    val datetime: String,
    val place: String,
    val file: Path,
    val log: String,
    val logShort: String
)
