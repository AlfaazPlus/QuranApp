package com.quranapp.android.platform

interface ShareImageExporter {
    suspend fun share(
        bitmap: VerseBitmap,
        chooserTitle: String,
    ): Boolean

    suspend fun saveToGallery(
        bitmap: VerseBitmap,
    ): Boolean
}
