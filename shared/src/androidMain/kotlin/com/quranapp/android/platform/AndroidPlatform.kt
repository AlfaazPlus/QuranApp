package com.quranapp.android.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.net.toUri
import com.quranapp.android.api.ApiConfig
import com.quranapp.android.db.QURAN_DATABASE_NAME
import com.quranapp.android.navigation.AndroidAppNavigator
import com.quranapp.android.platform.clipboard.AndroidClipboardManager
import com.quranapp.android.platform.files.AndroidExternalFiles
import com.quranapp.android.platform.mediaplayer.AndroidMediaPlayer
import com.quranapp.android.platform.notification.AndroidNotificationManager
import com.quranapp.android.platform.shortcut.AndroidShortcutManager
import com.quranapp.android.platform.widget.AndroidWidgetManager
import com.quranapp.android.resources.ComposeResourceFiles
import com.quranapp.android.task.AndroidTaskManager
import com.quranapp.platform.AppImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import okio.Path.Companion.toPath
import okio.Source
import okio.buffer
import okio.source
import java.io.File
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipFile

private val androidPlatformInstalled = AtomicBoolean(false)
private val mainHandler = Handler(Looper.getMainLooper())

private fun runOnMainThread(block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
        block()
    } else {
        mainHandler.post(block)
    }
}

fun installAndroidFileSystem(context: Context) {
    // Called from Application.attachBaseContext, where applicationContext is still null.
    ComposeResourceFiles.install(context)
    Platform.installFiles(AndroidAppFileSystem(context))
}

fun installAndroidPlatform(context: Context, isPlayBuild: Boolean = false) {
    val app = context.applicationContext ?: context
    ComposeResourceFiles.install(app)

    if (!androidPlatformInstalled.compareAndSet(false, true)) return

    Platform.install(
        assets = AndroidAppAssets(app),
        files = AndroidAppFileSystem(app),
        externalFiles = AndroidExternalFiles(app),
        fonts = AndroidFontLoader(),
        audio = AndroidMediaPlayer(app),
        links = AndroidAppLinks(app, isPlayBuild),
        messages = AndroidAppMessages(app),
        networkMonitor = AndroidNetworkMonitor(app),
        system = AndroidSystemServices(app),
        environment = AndroidSystemEnvironment(app),
        navigator = AndroidAppNavigator(app),
        verseRenderer = AndroidVerseRenderer(),
        imageExporter = AndroidShareImageExporter(app),
    )
}

private class AndroidAppMessages(
    private val context: Context,
) : AppMessages {
    private var toast: WeakReference<Toast>? = null

    override fun show(text: String, long: Boolean) {
        showToast(text, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT)
    }

    override fun showClipboard(text: String) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            show(text)
        }
    }

    private fun showToast(text: String, duration: Int) {
        runOnMainThread {
            try {
                toast?.get()?.cancel()
            } catch (_: Exception) {
            }

            val next = Toast.makeText(context, text, duration)
            toast = WeakReference(next)
            next.show()
        }
    }
}

class AndroidZipReader : AppZipReader {

    override fun open(path: Path): AppZipArchive {
        return AndroidZipArchive(path)
    }
}

private class AndroidZipArchive(path: Path) : AppZipArchive {
    private val zipFile = ZipFile(path.toFile())

    private val entries = zipFile.entries().asSequence()
        .filterNot { it.isDirectory }
        .associateBy { normalizeZipPath(it.name) }

    override fun entries(): List<String> = entries.keys.toList()

    override fun readEntry(path: String): ByteArray {
        val entry = findEntry(path)

        return zipFile.getInputStream(entry).use { input ->
            input.readBytes()
        }
    }

    override fun openEntry(path: String): Source {
        val entry = findEntry(path)

        return zipFile.getInputStream(entry).source()
    }

    override fun copyEntry(path: String, destination: Path) {
        destination.parent?.let { FileSystem.SYSTEM.createDirectories(it) }

        openEntry(path).use { source ->
            FileSystem.SYSTEM.sink(destination).buffer().use { sink ->
                sink.writeAll(source)
            }
        }
    }

    private fun findEntry(path: String) =
        entries[normalizeZipPath(path)]
            ?: error("ZIP entry not found: $path")

    override fun close() {
        zipFile.close()
    }

    private fun normalizeZipPath(path: String): String {
        return path.trimStart('/').replace('\\', '/')
    }
}

private class AndroidAppAssets(
    private val appContext: Context,
) : DefaultAppAssets() {
    override suspend fun copyAssetToFile(relativePath: String, destination: Path) {
        withContext(Dispatchers.IO) {
            destination.parent?.let { FileSystem.SYSTEM.createDirectories(it) }

            val uri = assetUri(relativePath)
            if (uri.startsWith(ANDROID_ASSET_PREFIX)) {
                val assetPath = uri.removePrefix(ANDROID_ASSET_PREFIX)

                appContext.assets.open(assetPath).source().use { source ->
                    FileSystem.SYSTEM.sink(destination).buffer().use { sink ->
                        sink.writeAll(source)
                    }
                }
            } else {
                super.copyAssetToFile(relativePath, destination)
            }
        }
    }

    private companion object {
        const val ANDROID_ASSET_PREFIX = "file:///android_asset/"
    }
}

private class AndroidAppFileSystem(
    context: Context,
) : AppFileSystem {
    private val appContext = context.applicationContext ?: context

    override val zipReader: AppZipReader
        get() = AndroidZipReader()

    override val imageLoader: AppImageLoader by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        createAppImageLoader(appContext)
    }

    override val filesDirectory: Path
        get() = appContext.filesDir.toOkioPath()

    override val cacheDirectory: Path
        get() = appContext.cacheDir.toOkioPath()

    override val databaseDirectory: Path =
        appContext.getDatabasePath(QURAN_DATABASE_NAME)
            .parentFile!!
            .absolutePath
            .toPath()

    override fun resourceDirectory(relativePath: String, create: Boolean): Path {
        val directory = File(appContext.filesDir, relativePath)

        if (create && !directory.exists()) {
            directory.mkdirs()
        }

        return directory.toOkioPath()
    }
}

private class AppUpdateTarget(
    val play: Boolean = false,
    val storePackage: String? = null,
)

private class AndroidAppLinks(
    private val context: Context,
    private val isPlayBuild: Boolean,
) : AppLinks {
    @Volatile
    private var cachedUpdateTarget: AppUpdateTarget? = null

    override fun browse(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        start(intent)
    }

    override fun openStore(packageName: String?) {
        val market =
            Intent(Intent.ACTION_VIEW, storeLink(packageName, market = true).toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        try {
            context.startActivity(market)
        } catch (_: ActivityNotFoundException) {
            browse(storeLink(packageName, market = false))
        }
    }

    override fun openAppUpdateListing() {
        val target = resolveAppUpdateTarget()

        if (target.play) {
            browse(storeLink(packageName = null, market = false))
            return
        }

        val storePackage = target.storePackage
        if (storePackage != null && openStoreListing(storePackage)) return

        browse(ApiConfig.GITHUB_RELEASES_LATEST_URL)
    }

    private fun resolveAppUpdateTarget(): AppUpdateTarget {
        cachedUpdateTarget?.let { return it }

        val target = if (isPlayBuild) {
            AppUpdateTarget(play = true)
        } else {
            resolveNonPlayUpdateTarget()
        }

        cachedUpdateTarget = target
        return target
    }

    private fun resolveNonPlayUpdateTarget(): AppUpdateTarget {
        val appPackage = context.packageName
        val names = arrayOfNulls<String>(3)
        var count = 0

        try {
            val pm = context.packageManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val info = pm.getInstallSourceInfo(appPackage)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    names[count++] = info.updateOwnerPackageName
                }

                names[count++] = info.installingPackageName
                names[count++] = info.initiatingPackageName
            } else {
                @Suppress("DEPRECATION")
                names[count++] = pm.getInstallerPackageName(appPackage)
            }
        } catch (_: Exception) {
            return AppUpdateTarget()
        }

        var fromPlay = false
        var storePackage: String? = null

        for (i in 0 until count) {
            val raw = names[i] ?: continue
            val name = normalizeStorePackage(raw)

            if (name == PLAY_STORE_PACKAGE) {
                fromPlay = true
                break
            }

            if (storePackage == null && isStoreCandidate(name, appPackage)) {
                storePackage = name
            }
        }

        return if (fromPlay) {
            AppUpdateTarget(play = true)
        } else {
            AppUpdateTarget(storePackage = storePackage)
        }
    }

    private fun normalizeStorePackage(packageName: String): String {
        return when (packageName) {
            "org.fdroid.fdroid.privileged" -> "org.fdroid.fdroid"
            "com.aurora.services" -> "com.aurora.store"
            else -> packageName
        }
    }

    private fun isStoreCandidate(packageName: String, appPackage: String): Boolean {
        if (packageName.isBlank() || packageName == appPackage) return false
        if (packageName == "com.android.shell") return false

        return !packageName.endsWith(".packageinstaller")
    }

    private fun openStoreListing(storePackage: String): Boolean {
        val intent = Intent(
            Intent.ACTION_VIEW,
            storeLink(packageName = null, market = true).toUri(),
        ).apply {
            setPackage(storePackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private companion object {
        const val PLAY_STORE_PACKAGE = "com.android.vending"
    }

    override fun storeWebLink(packageName: String?): String {
        return storeLink(packageName, market = false)
    }

    override fun shareText(text: String, chooserTitle: String?) {
        share(mimeType = "text/plain", chooserTitle = chooserTitle) {
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    override fun shareImage(uri: String, chooserTitle: String?) {
        share(mimeType = "image/*", chooserTitle = chooserTitle) {
            putExtra(Intent.EXTRA_STREAM, uri.toUri())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun share(
        mimeType: String,
        chooserTitle: String?,
        fill: Intent.() -> Unit,
    ) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            fill()
        }

        val chooser = Intent.createChooser(send, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        start(chooser)
    }

    override fun openAppSettings() {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        start(intent)
    }

    private fun storeLink(packageName: String?, market: Boolean): String {
        val pkg = packageName ?: context.packageName.replace(".debug", "")
        return if (market) {
            "market://details?id=$pkg"
        } else {
            "https://play.google.com/store/apps/details?id=$pkg"
        }
    }

    private fun start(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            runOnMainThread {
                Toast.makeText(context, "Failed to open.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

class AndroidNetworkMonitor(
    private val context: Context
) : NetworkMonitor {
    private val connectivityManager: ConnectivityManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }

    private val _isConnected: MutableStateFlow<Boolean> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        MutableStateFlow(checkConnection()).also {
            connectivityManager.registerDefaultNetworkCallback(callback)
        }
    }

    override val isConnectedFlow: StateFlow<Boolean>
        get() = _isConnected
    override val isConnected: Boolean
        get() = checkConnection()

    private fun checkConnection(): Boolean {
        val network = connectivityManager.activeNetwork
            ?: return false

        val capabilities =
            connectivityManager.getNetworkCapabilities(network)
                ?: return false

        if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) {
            return false
        }

        // INTERNET means the network is configured for internet access.
        // VALIDATED can stay false while that access still works, including
        // while the system probe is pending or cannot reach its check URL.
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isConnected.value = checkConnection()
        }

        override fun onLost(network: Network) {
            _isConnected.value = checkConnection()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            capabilities: NetworkCapabilities
        ) {
            _isConnected.value = checkConnection()
        }
    }
}

class AndroidSystemServices(private val app: Context) : SystemServices {
    override val taskManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AndroidTaskManager(app)
    }

    override val notificationManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AndroidNotificationManager(app)
    }

    override val shortcutManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AndroidShortcutManager(app)
    }

    override val clipboardManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AndroidClipboardManager(app)
    }

    override val widgetManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AndroidWidgetManager(app)
    }
}
