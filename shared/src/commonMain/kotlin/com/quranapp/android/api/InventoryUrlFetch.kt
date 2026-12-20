package com.quranapp.android.api

import com.quranapp.android.utils.app.DownloadSourceUtils
import okio.Path

/**
 * Resolves inventory URLs based on current download source preference.
 *
 * - `ghraw://relative/path` - converted into a fully qualified URL with the
 *   active mirror root from [DownloadSourceUtils.getDownloadSourceRoot].
 * - Any other string - returned as-is.
 */
fun resolveInventoryUrl(url: String): String {
    return if (url.startsWith("ghraw://")) {
        val relative = url.removePrefix("ghraw://").trimStart('/')
        SmartProxySwitcher.resolveUrl(
            MirrorTarget.Root(relative),
            DownloadSourceUtils.getEffectiveConcreteProxy(),
        )
    } else {
        url
    }
}

suspend fun downloadInventoryTo(
    url: String,
    path: Path,
    onFailed: ((HttpBody) -> Unit) = {
        throw Exception("Download failed: HTTP ${it.code}")
    },
    onProgress: (suspend (downloaded: Long, total: Long?) -> Unit)? = null,
    validate: ((Path) -> Unit)? = null,
) {
    ApiClient.downloadTo(
        url = resolveInventoryUrl(url),
        path = path,
        onFailed = onFailed,
        onProgress = onProgress,
        validate = validate,
    )
}
