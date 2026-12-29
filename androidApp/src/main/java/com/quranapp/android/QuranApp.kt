package com.quranapp.android

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import android.webkit.WebView
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.db.UserDataMigrationManager
import com.quranapp.android.db.createDatabaseBuilders
import com.quranapp.android.locale.refreshAppLocale
import com.quranapp.android.platform.Platform
import com.quranapp.android.platform.installAndroidFileSystem
import com.quranapp.android.platform.installAndroidPlatform
import com.quranapp.android.preferences.DataStoreManager
import com.quranapp.android.preferences.migrateLegacySharedPreferencesIfNeeded
import com.quranapp.android.preferences.repairStoredPreferencesIfNeeded
import com.quranapp.android.search.SearchIndexScheduler
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.utils.app.DownloadSourceUtils
import com.quranapp.android.utils.app.FeatureBadgeManager
import com.quranapp.android.utils.app.ResourceUpdateManager
import com.quranapp.android.utils.app.UpdateManager
import com.quranapp.android.utils.exceptions.CustomExceptionHandler
import com.quranapp.android.utils.mediaplayer.RecitationModelManager
import com.quranapp.android.utils.mediaplayer.WbwAudioRepository
import com.quranapp.android.widgets.AppWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath

class QuranApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun attachBaseContext(base: Context) {
        initBeforeBaseAttach(base)
        super.attachBaseContext(base)
    }

    private fun initBeforeBaseAttach(base: Context) {
        installAndroidFileSystem(base)
    }

    override fun onCreate() {
        super.onCreate()
        AndroidAppContext.init(this)

        installAndroidPlatform(this, isPlayBuild = BuildConfig.IS_PLAY_BUILD)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val process = getProcessName()
            if (packageName != process) WebView.setDataDirectorySuffix(process)
        }

        // Handler for uncaught exceptions
        Thread.setDefaultUncaughtExceptionHandler(CustomExceptionHandler(this))

        val builders = createDatabaseBuilders(applicationContext)
        DatabaseProvider.prewarmCoreAsync(builders)
        DataStoreManager.initAsync(filesDir.toOkioPath())

        appScope.launch {
            DataStoreManager.awaitLoadedAsync()

            val pkgInfo = runCatching { packageManager.getPackageInfo(packageName, 0) }.getOrNull()
            val isUpgradeInstall = pkgInfo != null
                    && pkgInfo.lastUpdateTime > pkgInfo.firstInstallTime + 60_000L
            FeatureBadgeManager.init(isUpgradeInstall = isUpgradeInstall)

            DownloadSourceUtils.resetDownloadSourceBaseUrl()

            ResourceUpdateManager.getInstance().init()
            UpdateManager.getInstance().init()

            // Ensure notification channels exist without blocking main-thread startup.
            Platform.system.notificationManager

            AppWidgets.startObservers(this@QuranApp)

            DatabaseProvider.initialize(builders)
            migrateLegacySharedPreferencesIfNeeded(this@QuranApp)
            repairStoredPreferencesIfNeeded()

            // Migrations
            RecitationModelManager.migrateLegacyData()
            WbwAudioRepository.migrateLegacyData()
            UserDataMigrationManager(this@QuranApp).migrate()

            SearchIndexScheduler.scheduleTranslationSearchIndexIfNeeded()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)

        val shouldClearCaches = level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL

        if (shouldClearCaches) {
            Platform.files.imageLoader.clear()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        Platform.files.imageLoader.clear()
    }

    companion object {
        @Volatile
        private var uiPreferencesApplied = false

        @JvmStatic
        fun ensureUiPreferencesReady(context: Context) {
            if (uiPreferencesApplied) return

            DataStoreManager.awaitLoaded()
            runBlocking {
                migrateLegacySharedPreferencesIfNeeded(context.applicationContext ?: context)
            }
            refreshAppLocale()
            ThemeUtils.applyNightMode()

            uiPreferencesApplied = true
        }
    }
}
