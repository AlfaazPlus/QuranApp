package com.quranapp.android.utils.app

import com.quranapp.android.api.ApiClient
import com.quranapp.android.api.JsonHelper
import com.quranapp.android.api.models.ResourcesVersions
import com.quranapp.android.preferences.AppActionsPreferences
import com.quranapp.android.utils.mediaplayer.RecitationModelManager
import com.quranapp.android.utils.mediaplayer.RecitationVersionManager
import com.quranapp.android.utils.mediaplayer.WbwAudioRepository
import com.quranapp.android.utils.reader.FontVersionManager
import com.quranapp.android.utils.reader.FontsManifestManager
import com.quranapp.android.utils.share.VerseTemplateManager
import com.quranapp.android.utils.tafsir.TafsirManager
import com.quranapp.android.utils.translation.TranslationVersionManager
import com.quranapp.android.utils.wbw.WbwManager
import com.quranapp.android.utils.wbw.WbwVersionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile

enum class ResourceUpdateState {
    IDLE, CHECKING, UPDATING, COMPLETED, FAILED
}

class ResourceUpdateManager private constructor() {
    companion object {
        private const val DIR_NAME = "other"
        private const val AUTO_REFRESH_COOLDOWN_MS = 15 * 60 * 1000L

        @Volatile
        private var INSTANCE: ResourceUpdateManager? = null

        fun getInstance(): ResourceUpdateManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ResourceUpdateManager().also { INSTANCE = it }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()

    private fun versionsFile() = AppFiles.savedFile(DIR_NAME, "resources_versions.json")

    private val _updateState = MutableStateFlow(ResourceUpdateState.IDLE)
    val updateState: StateFlow<ResourceUpdateState> = _updateState.asStateFlow()

    fun init() {
        // Runs unconditionally on every process start, including onboarding and deep links.
        ensureUpdatesChecked()
    }

    fun ensureUpdatesChecked(force: Boolean = false) {
        scope.launch {
            checkAndPerformUpdates(force)
        }
    }

    private fun getLocalVersions(): ResourcesVersions? {
        val file = versionsFile().toFile()
        if (!file.exists() || file.length() == 0L) return null

        return try {
            JsonHelper.json.decodeFromString<ResourcesVersions>(file.readText())
        } catch (e: Exception) {
            null
        }
    }

    suspend fun checkAndPerformUpdates(force: Boolean = false) = withContext(Dispatchers.IO) {
        if (!refreshMutex.tryLock()) return@withContext

        try {
            val localVersions = getLocalVersions()
            val now = System.currentTimeMillis()
            val lastChecked = AppActionsPreferences.getResourceVersionsLastCheckedAt()
            val elapsed = now - lastChecked

            if (!force && localVersions != null && lastChecked > 0L && elapsed in 0L until AUTO_REFRESH_COOLDOWN_MS) {
                return@withContext
            }

            _updateState.value = ResourceUpdateState.CHECKING

            val remoteVersions = ApiClient.getResourcesVersions()
            AppActionsPreferences.setResourceVersionsLastCheckedAt(now)

            if (force || localVersions == null || isAnyUpdateAvailable(localVersions, remoteVersions)) {
                _updateState.value = ResourceUpdateState.UPDATING

                Logger.print("Resources update available: ", remoteVersions)
                val committedVersions = performUpdates(localVersions, remoteVersions, force)
                saveLocalVersions(committedVersions)

                _updateState.value = ResourceUpdateState.COMPLETED
            } else {
                _updateState.value = ResourceUpdateState.IDLE
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Logger.saveError(e, "ResourceUpdateManager.checkAndPerformUpdates")
            _updateState.value = ResourceUpdateState.FAILED
        } finally {
            refreshMutex.unlock()
        }
    }

    private fun isAnyUpdateAvailable(local: ResourcesVersions, remote: ResourcesVersions): Boolean {
        return remote.urlsVersion > local.urlsVersion ||
                remote.translationsVersion > local.translationsVersion ||
                remote.recitationsVersion > local.recitationsVersion ||
                remote.recitationTranslationsVersion > local.recitationTranslationsVersion ||
                remote.tafsirsVersion > local.tafsirsVersion ||
                remote.wbwVersion > local.wbwVersion ||
                remote.wbwAudioVersion > local.wbwAudioVersion ||
                remote.templatesVersion > local.templatesVersion ||
                remote.fontsVersion > local.fontsVersion
    }

    private suspend fun performUpdates(
        local: ResourcesVersions?,
        remote: ResourcesVersions,
        force: Boolean,
    ): ResourcesVersions = withContext(Dispatchers.IO) {
        val base = local ?: ResourcesVersions(
            urlsVersion = 0L,
            translationsVersion = 0L,
            recitationsVersion = 0L,
            recitationTranslationsVersion = 0L,
            tafsirsVersion = 0L,
            wbwVersion = 0L,
            wbwAudioVersion = 0L,
            templatesVersion = 0L,
            fontsVersion = 0L,
        )

        var urlsSucceeded = false
        var recitationsSucceeded = false
        var translationsSucceeded = false
        var tafsirsSucceeded = false
        var wbwSucceeded = false
        var wbwAudioSucceeded = false
        var templatesSucceeded = false
        var fontsSucceeded = false

        supervisorScope {
            // URLs
            launch {
                if (force || local == null || remote.urlsVersion > local.urlsVersion) {
                    try {
                        UrlsManager().refresh()
                        urlsSucceeded = true
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.saveError(e, "ResourceUpdateManager.updateUrls")
                    }
                }
            }

            // Recitations
            launch {
                if (force || local == null || remote.recitationsVersion > local.recitationsVersion ||
                    remote.recitationTranslationsVersion > local.recitationTranslationsVersion
                ) {
                    try {
                        RecitationModelManager.refreshManifests()
                        RecitationVersionManager.get().reconcileAfterManifestRefresh()
                        recitationsSucceeded = true
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.saveError(e, "ResourceUpdateManager.updateRecitations")
                    }
                }
            }

            // Translations
            launch {
                if (force || local == null || remote.translationsVersion > local.translationsVersion) {
                    try {
                        TranslationVersionManager.get().reconcileAfterManifestRefresh(
                            forceFetchManifest = true,
                        )
                        translationsSucceeded = true
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.saveError(e, "ResourceUpdateManager.updateTranslations")
                    }
                }
            }

            // Tafsirs
            launch {
                if (force || local == null || remote.tafsirsVersion > local.tafsirsVersion) {
                    try {
                        TafsirManager.prepare(true) { /* no-op */ }
                        tafsirsSucceeded = true
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.saveError(e, "ResourceUpdateManager.updateTafsirs")
                    }
                }
            }

            // WBW
            launch {
                if (force || local == null || remote.wbwVersion > local.wbwVersion) {
                    try {
                        WbwManager.getAvailable(forceRefresh = true)
                        WbwVersionManager.get().reconcileAfterManifestRefresh()
                        wbwSucceeded = true
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.saveError(e, "ResourceUpdateManager.updateWbw")
                    }
                }
            }

            // WBW chapter word-audio timings
            launch {
                if (force || local == null || remote.wbwAudioVersion > local.wbwAudioVersion) {
                    try {
                        WbwAudioRepository.refreshTimingsFromRemote()
                        wbwAudioSucceeded = true
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.saveError(e, "ResourceUpdateManager.updateWbwAudio")
                    }
                }
            }

            // Templates
            launch {
                if (force || local == null || remote.templatesVersion > local.templatesVersion) {
                    try {
                        VerseTemplateManager.getAvailable(forceRefresh = true)
                        templatesSucceeded = true
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.saveError(e, "ResourceUpdateManager.updateTemplates")
                    }
                }
            }

            // Fonts catalog is small metadata. Pack zips update from each font.version.
            launch {
                if (force || local == null || remote.fontsVersion > local.fontsVersion) {
                    try {
                        FontsManifestManager.getAvailable(forceRefresh = true)
                        FontVersionManager.reconcileAfterManifestRefresh()
                        fontsSucceeded = true
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Logger.saveError(e, "ResourceUpdateManager.updateFonts")
                    }
                }
            }
        }

        // Only advance each version after its refresh succeeds so failed manifests are retried.
        base.copy(
            urlsVersion = if (urlsSucceeded) remote.urlsVersion else base.urlsVersion,
            recitationsVersion = if (recitationsSucceeded) remote.recitationsVersion else base.recitationsVersion,
            recitationTranslationsVersion = if (recitationsSucceeded) {
                remote.recitationTranslationsVersion
            } else {
                base.recitationTranslationsVersion
            },
            translationsVersion = if (translationsSucceeded) remote.translationsVersion else base.translationsVersion,
            tafsirsVersion = if (tafsirsSucceeded) remote.tafsirsVersion else base.tafsirsVersion,
            wbwVersion = if (wbwSucceeded) remote.wbwVersion else base.wbwVersion,
            wbwAudioVersion = if (wbwAudioSucceeded) remote.wbwAudioVersion else base.wbwAudioVersion,
            templatesVersion = if (templatesSucceeded) remote.templatesVersion else base.templatesVersion,
            fontsVersion = if (fontsSucceeded) remote.fontsVersion else base.fontsVersion,
        )
    }

    private fun saveLocalVersions(versions: ResourcesVersions) {
        try {
            AppFiles.writeTextAtomic(versionsFile(), JsonHelper.json.encodeToString(versions))
        } catch (e: Exception) {
            Logger.saveError(e, "ResourceUpdateManager.saveLocalVersions")
        }
    }
}
