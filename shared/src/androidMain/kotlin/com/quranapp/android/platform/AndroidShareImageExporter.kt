package com.quranapp.android.platform

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.quranapp.android.platform.files.PublicDirectory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class AndroidShareImageExporter(
    private val context: Context,
) : ShareImageExporter {
    private val appContext = context.applicationContext ?: context

    override suspend fun share(
        bitmap: VerseBitmap,
        chooserTitle: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val androidBitmap = (bitmap as AndroidVerseBitmap).bitmap
        val uri = writeCachePng(androidBitmap) ?: return@withContext false

        withContext(Dispatchers.Main) {
            try {
                Platform.links.shareImage(
                    uri.toString(),
                    chooserTitle,
                )
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    override suspend fun saveToGallery(bitmap: VerseBitmap): Boolean =
        withContext(Dispatchers.IO) {
            val androidBitmap = (bitmap as AndroidVerseBitmap).bitmap
            try {
                val displayName = "quranapp_share_${System.currentTimeMillis()}.png"
                val bytes = ByteArrayOutputStream().use { out ->
                    if (!androidBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        return@withContext false
                    }
                    out.toByteArray()
                }

                Platform.externalFiles
                    .insert(PublicDirectory.Pictures, "QuranApp", displayName, MIME_PNG)
                    .buffer()
                    .use { it.write(bytes) }

                true
            } catch (_: Exception) {
                false
            } finally {
                recycleQuietly(androidBitmap)
            }
        }

    private fun writeCachePng(bitmap: Bitmap): Uri? {
        return try {
            val dir = File(appContext.cacheDir, EXPORT_DIR).apply { mkdirs() }
            dir.listFiles()?.forEach { old ->
                if (old.isFile) old.delete()
            }
            val file = File(dir, "share_${System.currentTimeMillis()}.png")

            FileOutputStream(file).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    return null
                }
            }

            recycleQuietly(bitmap)

            FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.provider",
                file,
            )
        } catch (_: IOException) {
            recycleQuietly(bitmap)
            null
        }
    }

    private fun recycleQuietly(bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }

    private companion object {
        const val EXPORT_DIR = "share_images"
        const val MIME_PNG = "image/png"
    }
}
