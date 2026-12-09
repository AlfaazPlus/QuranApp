package com.quranapp.android.models

import android.annotation.SuppressLint
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.quranapp.android.html.AppWebViewClient
import com.quranapp.android.utils.app.Logger
import com.quranapp.android.utils.chapterInfo.ChapterInfoJSInterface
import com.quranapp.android.utils.chapterInfo.ChapterInfoWebViewClient
import com.quranapp.android.utils.quranScience.QuranScienceWebViewClient
import com.quranapp.android.utils.webview.TafsirWebViewClient

actual fun htmlContentHandle(): HtmlContentHandle = AndroidHtmlContentHandle()

class AndroidHtmlContentHandle : HtmlContentHandle {
    internal var webView: WebView? = null

    override fun scrollToTop() {
        webView?.scrollTo(0, 0)
    }

    override fun evaluate(script: String) {
        webView?.evaluateJavascript(script, null)
    }
}

class AndroidHtmlContentBindings(
    val client: WebViewClient,
    val chromeClient: WebChromeClient? = null,
    val javaScriptEnabled: Boolean = true,
    val allowFileAccess: Boolean = false,
    val domStorageEnabled: Boolean = false,
    val overScrollMode: Int = View.OVER_SCROLL_NEVER,
    val transparentBackground: Boolean = false,
    val onCreated: (WebView) -> Unit = {},
    val onUpdate: (WebView) -> Unit = {},
) : HtmlContentBindings

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun HtmlContentHost(
    page: HtmlPage?,
    bindings: HtmlContentBindings,
    handle: HtmlContentHandle,
    modifier: Modifier,
    onBeforeLoad: () -> Unit,
) {
    val androidHandle = handle as AndroidHtmlContentHandle
    val currentBindings by rememberUpdatedState(bindings as AndroidHtmlContentBindings)
    val currentPage by rememberUpdatedState(page)
    val currentBeforeLoad by rememberUpdatedState(onBeforeLoad)
    var generation by remember { mutableIntStateOf(0) }

    val recoverFromRenderProcessGone by rememberUpdatedState {
        androidHandle.webView = null
        generation++
    }

    DisposableEffect(currentBindings.client) {
        val client = currentBindings.client as? AppWebViewClient
        client?.onRenderProcessGoneAction = { recoverFromRenderProcessGone() }
        onDispose {
            client?.onRenderProcessGoneAction = null
        }
    }

    key(generation) {
        var loadedKey by remember { mutableStateOf<Any?>(null) }

        AndroidView(
            modifier = modifier,
            factory = { context ->
                WebView(context).apply {
                    val setup = currentBindings

                    if (setup.transparentBackground) {
                        setBackgroundColor(0x00000000)
                    }

                    settings.apply {
                        javaScriptEnabled = setup.javaScriptEnabled
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        useWideViewPort = false
                        allowFileAccess = setup.allowFileAccess
                        allowUniversalAccessFromFileURLs = setup.allowFileAccess
                        domStorageEnabled = setup.domStorageEnabled
                    }

                    overScrollMode = setup.overScrollMode
                    webViewClient = setup.client
                    setup.chromeClient?.let { webChromeClient = it }

                    androidHandle.webView = this
                    setup.onCreated(this)
                }
            },
            update = { webView ->
                currentBindings.onUpdate(webView)

                val next = currentPage ?: return@AndroidView
                if (loadedKey == next.reloadKey) return@AndroidView

                loadedKey = next.reloadKey
                currentBeforeLoad()
                webView.loadDataWithBaseURL(
                    null,
                    next.html,
                    next.mimeType,
                    next.encoding,
                    next.historyUrl,
                )
            },
            onRelease = { webView ->
                if (androidHandle.webView === webView) {
                    androidHandle.webView = null
                    webView.destroy()
                }
            },
        )
    }
}

@Composable
actual fun rememberChapterInfoHtmlBindings(
    data: ChapterInfoContentData,
    onPageFinished: () -> Unit,
    onOpenReference: (chapterNo: Int, fromVerse: Int, toVerse: Int) -> Unit,
): HtmlContentBindings {
    val currentData by rememberUpdatedState(data)
    val currentOnPageFinished by rememberUpdatedState(onPageFinished)
    val currentOnOpenReference by rememberUpdatedState(onOpenReference)

    val webClient = remember {
        ChapterInfoWebViewClient(data) { currentOnPageFinished() }
    }
    val chromeClient = remember {
        object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                val msg = "[${consoleMessage.lineNumber()}] ${consoleMessage.message()}"
                Logger.d(msg)
                return true
            }
        }
    }

    return remember(webClient, chromeClient, data) {
        AndroidHtmlContentBindings(
            client = webClient,
            chromeClient = chromeClient,
            allowFileAccess = true,
            domStorageEnabled = true,
            transparentBackground = true,
            onCreated = { webView ->
                webView.addJavascriptInterface(
                    ChapterInfoJSInterface(
                        { currentData.verseCount },
                    ) { chapterNo, fromVerse, toVerse ->
                        currentOnOpenReference(chapterNo, fromVerse, toVerse)
                    },
                    "ChapterInfoJSInterface",
                )
            },
            onUpdate = {
                webClient.update(data) { currentOnPageFinished() }
            },
        )
    }
}

@Composable
actual fun rememberScienceHtmlBindings(
    scriptCode: String,
    atlasPngImages: Map<String, ByteArray>,
    onOpenReference: (chapterNo: Int, fromVerse: Int, toVerse: Int) -> Unit,
): HtmlContentBindings {
    val currentOnOpenReference by rememberUpdatedState(onOpenReference)

    val webClient = remember {
        QuranScienceWebViewClient(
            atlasPngCache = atlasPngImages,
            quranArabicScriptCode = scriptCode,
            onOpenReference = { c, f, t -> currentOnOpenReference(c, f, t) },
        )
    }
    val chromeClient = remember {
        object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                val msg = "[${consoleMessage.lineNumber()}] ${consoleMessage.message()}"
                Logger.d(msg)
                return true
            }
        }
    }

    return remember(webClient, chromeClient, scriptCode, atlasPngImages) {
        AndroidHtmlContentBindings(
            client = webClient,
            chromeClient = chromeClient,
            javaScriptEnabled = true,
            onUpdate = {
                webClient.update(
                    quranArabicScriptCode = scriptCode,
                    atlasPngCache = atlasPngImages,
                    onOpenReference = { c, f, t -> currentOnOpenReference(c, f, t) },
                )
            },
        )
    }
}

@Composable
actual fun rememberTafsirHtmlBindings(
    tafsirKey: String,
    scriptCode: String,
    atlasPngImages: Map<String, ByteArray>?,
    onPageReady: () -> Unit,
    onOpenReference: (chapterNo: Int, verses: String) -> Unit,
    onScrollChanged: (scrollY: Int) -> Unit,
): HtmlContentBindings {
    val currentOnPageReady by rememberUpdatedState(onPageReady)
    val currentOnOpenReference by rememberUpdatedState(onOpenReference)
    val currentOnScrollChanged by rememberUpdatedState(onScrollChanged)

    val webClient = remember {
        TafsirWebViewClient(
            tafsirKey = tafsirKey,
            quranArabicScriptCode = scriptCode,
            atlasAyahImageCache = atlasPngImages?.takeIf { it.isNotEmpty() },
            onPageReady = { currentOnPageReady() },
            onOpenReference = { chapterNo, verses -> currentOnOpenReference(chapterNo, verses) },
        )
    }
    val chromeClient = remember { WebChromeClient() }

    return remember(webClient, chromeClient, tafsirKey, scriptCode, atlasPngImages) {
        AndroidHtmlContentBindings(
            client = webClient,
            chromeClient = chromeClient,
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS,
            transparentBackground = true,
            onCreated = { webView ->
                webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
                    currentOnScrollChanged(scrollY)
                }
            },
            onUpdate = {
                webClient.update(
                    tafsirKey = tafsirKey,
                    quranArabicScriptCode = scriptCode,
                    atlasAyahImageCache = atlasPngImages?.takeIf { it.isNotEmpty() },
                    onPageReady = { currentOnPageReady() },
                    onOpenReference = { chapterNo, verses ->
                        currentOnOpenReference(chapterNo, verses)
                    },
                )
            },
        )
    }
}
