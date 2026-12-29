/*
 * Copyright (c) Faisal Khan (https://github.com/faisalcodes)
 * Created on 1/3/2022.
 * All rights reserved.
 */
package com.quranapp.android.utils.app

import com.quranapp.android.api.ApiClient
import com.quranapp.android.api.JsonHelper
import com.quranapp.android.api.models.AppUpdate
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.AppActionsPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile

data class UpdateBannerDecision(
    val priority: Int,
    val showCriticalDialog: Boolean,
    val showMajorDialog: Boolean,
    val showInlineBanner: Boolean,
    val availableUpdates: List<AppUpdate> = emptyList(),
) {
    val latestUpdate: AppUpdate? = availableUpdates.firstOrNull()
    val hasNotes: Boolean = availableUpdates.any { !it.updateNotes.isNullOrBlank() }
}

class UpdateManager private constructor() {
    companion object {
        const val CRITICAL = 5
        const val MAJOR = 4
        const val MODERATE = 3
        const val MINOR = 2
        const val COSMETIC = 1
        const val NONE = 0

        private const val DIR_NAME = "other"
        private const val AUTO_REFRESH_COOLDOWN_MS = 15 * 60 * 1000L

        @Volatile
        private var INSTANCE: UpdateManager? = null

        fun getInstance(): UpdateManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UpdateManager().also { INSTANCE = it }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()

    private fun updatesFile() = AppFiles.savedFile(DIR_NAME, "app_updates_v2.json")
    private fun legacyUpdatesFile() = AppFiles.savedFile(DIR_NAME, "app_updates.json")

    private val _bannerDecision = MutableStateFlow(getBannerDecision())
    val bannerDecision: StateFlow<UpdateBannerDecision> = _bannerDecision.asStateFlow()

    fun init() {
        // Runs unconditionally on every process start, including onboarding and deep links.
        ensureAppUpdatesRefreshed()
    }

    fun ensureAppUpdatesRefreshed(force: Boolean = false) {
        scope.launch {
            refreshAppUpdatesJson(force)
        }
    }

    private suspend fun refreshAppUpdatesJson(force: Boolean) = withContext(Dispatchers.IO) {
        if (!refreshMutex.tryLock()) return@withContext

        try {
            val cachedDecision = getBannerDecision()
            _bannerDecision.value = cachedDecision

            val now = System.currentTimeMillis()
            val lastChecked = AppActionsPreferences.getAppUpdatesLastCheckedAt()
            val elapsed = now - lastChecked

            // Never skip a network check via cooldown when a cached CRITICAL update would block the user,
            // so a server-side rollback takes effect immediately on the next launch.
            val bypassCooldown = force || cachedDecision.showCriticalDialog

            if (!bypassCooldown && lastChecked > 0L && elapsed in 0L until AUTO_REFRESH_COOLDOWN_MS) {
                return@withContext
            }

            fetchAndSaveUpdates(now)
        } finally {
            refreshMutex.unlock()
        }
    }

    private suspend fun fetchAndSaveUpdates(checkedAt: Long) {
        try {
            val updates = ApiClient.getAppUpdates()
            val updatesString = JsonHelper.json.encodeToString(updates)
            Logger.print("updatesString: $updatesString")

            AppFiles.writeTextAtomic(updatesFile(), updatesString)
            AppActionsPreferences.setAppUpdatesLastCheckedAt(checkedAt)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Logger.saveError(e, "UpdateManager.fetchAndSaveUpdates")
        }

        _bannerDecision.value = getBannerDecision()
    }

    fun getBannerDecision(): UpdateBannerDecision {
        val currentAppVersion = APP_VERSION_CODE.toLong()
        val newerUpdates = getAvailableUpdates()
            .filter { it.version > currentAppVersion }
            .sortedByDescending { it.version }

        val priority = newerUpdates.maxOfOrNull { it.priority } ?: NONE

        return UpdateBannerDecision(
            priority = priority,
            showCriticalDialog = priority == CRITICAL,
            showMajorDialog = priority == MAJOR,
            showInlineBanner = priority in MAJOR downTo COSMETIC,
            availableUpdates = newerUpdates,
        )
    }

    private fun getAvailableUpdates(): List<AppUpdate> {
        MockUpdateManager.mockUpdates()?.let { return it }

        return try {
            val file = updatesFile().toFile()
            val target = if (file.exists() && file.length() > 0L) {
                file
            } else {
                legacyUpdatesFile().toFile()
            }

            if (target.exists() && target.length() > 0L) {
                JsonHelper.json.decodeFromString(target.readText())
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun openAppUpdateListing() {
        Platform.links.openAppUpdateListing()
    }
}
