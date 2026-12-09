package com.quranapp.android.html

import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.webkit.WebViewClientCompat
import com.quranapp.android.platform.Platform
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.MissingResourceException
import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.URLConnection

open class AppWebViewClient : WebViewClientCompat() {
    @Volatile
    var onRenderProcessGoneAction: (() -> Unit)? = null

    protected fun interceptAssetsFileRequest(request: WebResourceRequest): WebResourceResponse {
        val relativePath = request.url.path?.trimStart('/').orEmpty()
        val headers = request.requestHeaders.toMutableMap()
        headers["Access-Control-Allow-Origin"] = "*"

        if (relativePath.isEmpty()) {
            return notFoundResponse(headers)
        }

        val bytes = try {
            runBlocking { Platform.assets.readAssetBytes(relativePath) }
        } catch (_: MissingResourceException) {
            return notFoundResponse(headers)
        } catch (_: IOException) {
            return notFoundResponse(headers)
        }

        return WebResourceResponse(
            URLConnection.guessContentTypeFromName(request.url.path),
            "utf-8",
            200,
            "OK",
            headers,
            bytes.inputStream(),
        )
    }

    private fun notFoundResponse(headers: Map<String, String>): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            404,
            "Not Found",
            headers,
            ByteArrayInputStream(ByteArray(0)),
        )
    }

    final override fun onRenderProcessGone(
        view: WebView,
        detail: RenderProcessGoneDetail,
    ): Boolean {
        (view.parent as? ViewGroup)?.removeView(view)
        view.destroy()
        onRenderProcessGoneAction?.invoke()
        return true
    }
}
