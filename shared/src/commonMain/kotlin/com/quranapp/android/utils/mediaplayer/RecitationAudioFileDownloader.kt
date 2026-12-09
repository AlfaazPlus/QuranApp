package com.quranapp.android.utils.mediaplayer

import com.quranapp.android.api.ApiClient
import com.quranapp.android.utils.app.AppFiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path

internal class RecitationDownloadHttpException(
    val statusCode: Int,
    val retryAfterMs: Long? = null,
    message: String = if (statusCode == 404) {
        "Audio file not found"
    } else {
        "Download failed: HTTP $statusCode"
    },
) : IllegalStateException(message) {
    val isRateLimited: Boolean
        get() = statusCode == 429 || statusCode == 503

    val isRetryable: Boolean
        get() = statusCode == 408 || statusCode == 429 || statusCode >= 500
}

internal object RecitationAudioFileDownloader {
    suspend fun downloadToFile(
        urlStr: String,
        finalFile: Path,
        onProgress: (suspend (Long, Long) -> Unit)? = null,
    ) = withContext(Dispatchers.IO) {
        val parent = finalFile.parent
            ?: throw IllegalStateException("Output path has no parent directory")

        FileSystem.SYSTEM.createDirectories(parent)

        val tmpFile = parent / "${finalFile.name}.part"

        if (AppFiles.exists(tmpFile)) {
            AppFiles.delete(tmpFile)
        }

        try {
            ApiClient.downloadTo(
                url = urlStr,
                path = tmpFile,
                onFailed = { body ->
                    val retryAfterMs = parseRetryAfterMs(body.header("Retry-After"))
                    throw RecitationDownloadHttpException(
                        statusCode = body.code,
                        retryAfterMs = retryAfterMs,
                    )
                },
                onProgress = onProgress?.let { progress ->
                    { downloaded, total ->
                        progress(downloaded, total ?: -1L)
                    }
                },
            )

            if (AppFiles.size(tmpFile) <= 0L) {
                AppFiles.delete(tmpFile)
                throw IllegalStateException("Download produced empty file")
            }

            if (AppFiles.exists(finalFile)) {
                AppFiles.delete(finalFile)
            }

            AppFiles.move(tmpFile, finalFile)
        } catch (e: CancellationException) {
            AppFiles.delete(tmpFile)
            throw e
        } catch (e: Exception) {
            AppFiles.delete(tmpFile)
            throw e
        }
    }

    private fun parseRetryAfterMs(headerValue: String?): Long? {
        val seconds = headerValue?.trim()?.toLongOrNull() ?: return null
        return (seconds * 1000L).coerceAtLeast(0L)
    }
}
