package com.quranapp.android.platform

import com.quranapp.android.navigation.AppNavigator
import com.quranapp.android.platform.files.ExternalFiles
import com.quranapp.android.platform.mediaplayer.MediaPlayer
import com.quranapp.android.platform.notification.NotificationManager
import com.quranapp.android.platform.shortcut.ShortcutManager
import com.quranapp.android.platform.widget.WidgetManager
import com.quranapp.android.task.TaskManager
import com.quranapp.platform.AppImageLoader
import kotlin.concurrent.Volatile
import kotlinx.coroutines.flow.StateFlow
import okio.Path
import okio.Source

interface AppAssets {
    /**
     * Reads an asset as bytes.
     */
    suspend fun readAssetBytes(relativePath: String): ByteArray

    /**
     * Reads an asset as text.
     */
    suspend fun readAssetText(relativePath: String): String
    suspend fun readAssetTextOrNull(relativePath: String): String?

    suspend fun assetUri(relativePath: String): String

    suspend fun copyAssetToFile(relativePath: String, destination: Path)
}


interface AppZipReader {
    fun open(path: Path): AppZipArchive
}

interface AppZipArchive : AutoCloseable {
    fun entries(): List<String>

    fun readEntry(path: String): ByteArray

    fun openEntry(path: String): Source

    fun copyEntry(path: String, destination: Path)
}


interface AppFileSystem {
    val zipReader: AppZipReader
    val imageLoader: AppImageLoader
    val filesDirectory: Path
    val cacheDirectory: Path
    val databaseDirectory: Path
    fun resourceDirectory(relativePath: String, create: Boolean = true): Path
}

interface AppLinks {
    fun browse(url: String)
    fun openStore(packageName: String? = null)
    fun openAppUpdateListing()
    fun storeWebLink(packageName: String? = null): String
    fun shareText(text: String, chooserTitle: String? = null)
    fun shareImage(uri: String, chooserTitle: String? = null)
    fun openAppSettings()
}

interface AppMessages {
    fun show(text: String, long: Boolean = false)
    fun showClipboard(text: String)
}

interface NetworkMonitor {
    val isConnectedFlow: StateFlow<Boolean>
    val isConnected: Boolean
}

interface ClipboardManager {
    fun copy(text: String, label: String? = null): Boolean
}

interface SystemServices {
    val taskManager: TaskManager
    val notificationManager: NotificationManager
    val shortcutManager: ShortcutManager
    val clipboardManager: ClipboardManager
    val widgetManager: WidgetManager
}

object Platform {
    @Volatile
    lateinit var assets: AppAssets
        private set

    @Volatile
    lateinit var files: AppFileSystem
        private set

    @Volatile
    lateinit var externalFiles: ExternalFiles
        private set

    @Volatile
    lateinit var fonts: FontLoader
        private set

    @Volatile
    lateinit var audio: MediaPlayer
        private set

    @Volatile
    lateinit var links: AppLinks
        private set

    @Volatile
    lateinit var messages: AppMessages
        private set

    @Volatile
    lateinit var networkMonitor: NetworkMonitor
        private set

    @Volatile
    lateinit var system: SystemServices
        private set

    @Volatile
    lateinit var environment: SystemEnvironment
        private set

    @Volatile
    lateinit var navigator: AppNavigator
        private set

    @Volatile
    lateinit var verseRenderer: VerseRenderer
        private set

    @Volatile
    lateinit var imageExporter: ShareImageExporter
        private set

    fun installFiles(files: AppFileSystem) {
        this.files = files
    }

    fun install(
        assets: AppAssets,
        files: AppFileSystem,
        externalFiles: ExternalFiles,
        fonts: FontLoader,
        audio: MediaPlayer,
        links: AppLinks,
        messages: AppMessages,
        networkMonitor: NetworkMonitor,
        system: SystemServices,
        environment: SystemEnvironment,
        navigator: AppNavigator,
        verseRenderer: VerseRenderer,
        imageExporter: ShareImageExporter,
    ) {
        this.assets = assets
        this.files = files
        this.externalFiles = externalFiles
        this.fonts = fonts
        this.audio = audio
        this.links = links
        this.messages = messages
        this.networkMonitor = networkMonitor
        this.system = system
        this.environment = environment
        this.navigator = navigator
        this.verseRenderer = verseRenderer
        this.imageExporter = imageExporter
    }
}
