package com.quranapp.android.utils.reader

import com.quranapp.android.api.models.fonts.FontResourceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object FontVersionManager {
    private val lock = Mutex()

    private val _availableUpdates = MutableStateFlow<Set<String>>(emptySet())
    val availableUpdates: StateFlow<Set<String>> = _availableUpdates.asStateFlow()

    suspend fun getInstalledVersion(scriptId: String): Int = lock.withLock {
        FontVersionStore.loadAll()[scriptId]?.version ?: 0
    }

    suspend fun clearInstalledVersion(scriptId: String) {
        lock.withLock {
            val stored = FontVersionStore.loadAll()
            if (stored.remove(scriptId) == null) return
            
            FontVersionStore.saveAll(stored)
            
            if (scriptId in _availableUpdates.value) {
                _availableUpdates.value = _availableUpdates.value - scriptId
            }
        }
    }

    suspend fun recordInstalledVersion(scriptId: String, version: Int) {
        lock.withLock {
            val stored = FontVersionStore.loadAll()
            stored[scriptId] = FontVersionEntry(version)
            FontVersionStore.saveAll(stored)

            if (scriptId in _availableUpdates.value) {
                _availableUpdates.value = _availableUpdates.value - scriptId
            }
        }
    }

    suspend fun getAvailableUpdates(
        installedScriptIds: Collection<String>,
        forceRefresh: Boolean = false,
    ): List<FontResourceInfo> {
        val manifest = FontsManifestManager.getAvailable(forceRefresh) ?: return emptyList()
        val installedSet = installedScriptIds.toSet()
        val stored = lock.withLock {
            val stored = FontVersionStore.loadAll()
            var changed = false

            for (info in manifest.fonts) {
                if (info.prebuilt || info.id !in installedSet || stored[info.id] != null) continue
                stored[info.id] = FontVersionEntry(info.version)
                changed = true
            }

            if (changed) FontVersionStore.saveAll(stored)
            stored
        }

        return manifest.fonts.filter { info ->
            !info.prebuilt &&
                info.id in installedSet &&
                info.version > (stored[info.id]?.version ?: 0)
        }
    }

    suspend fun refreshUpdates(
        installedScriptIds: Collection<String>,
        forceRefresh: Boolean = false,
    ): Set<String> {
        val updates = getAvailableUpdates(installedScriptIds, forceRefresh)
            .mapTo(LinkedHashSet()) { it.id }

        _availableUpdates.value = updates
        return updates
    }

    suspend fun refreshOutdatedState() = withContext(Dispatchers.IO) {
        val manifest = FontsManifestManager.getAvailable(forceRefresh = false) ?: return@withContext
        val stored = lock.withLock { FontVersionStore.loadAll() }
        if (stored.isEmpty()) {
            _availableUpdates.value = emptySet()
            return@withContext
        }

        val candidates = manifest.fonts.filter { info ->
            val storedEntry = stored[info.id] ?: return@filter false
            !info.prebuilt && info.version > storedEntry.version
        }

        if (candidates.isEmpty()) {
            _availableUpdates.value = emptySet()
            return@withContext
        }

        val updates = candidates
            .filter { it.id.isScriptReady() }
            .mapTo(LinkedHashSet()) { it.id }

        _availableUpdates.value = updates
    }

    suspend fun reconcileAfterManifestRefresh() = refreshOutdatedState()

    fun hasUpdate(scriptId: String): Boolean = scriptId in _availableUpdates.value
}
