package com.quranapp.android.viewmodel

import androidx.lifecycle.viewModelScope
import com.quranapp.android.extensions.canProceed
import com.quranapp.android.platform.Platform
import com.quranapp.android.task.TaskState
import com.quranapp.android.utils.app.ResourceUpdateManager
import com.quranapp.android.utils.managers.AtlasDownloadManager
import com.quranapp.android.utils.managers.ScriptFontsDownloadManager
import com.quranapp.android.utils.reader.FontVersionManager
import com.quranapp.android.utils.reader.FontsManifestManager
import com.quranapp.android.utils.reader.QuranScriptUtils
import com.quranapp.android.utils.reader.isScriptReady
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScriptsUiState(
    val scripts: Map<String, List<String>> = QuranScriptUtils.availableScripts(),
    val downloadStates: Map<String, TaskState> = emptyMap(),
    val availableUpdates: Set<String> = emptySet(),
    val downloadedScripts: Set<String>? = null,
    val isRefreshing: Boolean = false,
)

sealed interface ScriptEvent {
    data class DownloadScript(val key: String) : ScriptEvent
    data class DownloadAtlas(val key: String, val densityLevel: Int) : ScriptEvent

    data class CancelDownload(val key: String) : ScriptEvent
    data object Refresh : ScriptEvent
}

class ScriptsViewModel() : AppViewModel() {
    private val _uiState = MutableStateFlow(ScriptsUiState())
    val uiState: StateFlow<ScriptsUiState> = _uiState.asStateFlow()
    private var initialized = false

    fun initialize() {
        if (initialized) {
            viewModelScope.launch { refreshDownloadedScripts() }
            return
        }
        
        initialized = true

        ScriptFontsDownloadManager.initialize()
        AtlasDownloadManager.initialize()
        observeDownloadStates()
        viewModelScope.launch {
            FontVersionManager.availableUpdates.collect { updates ->
                _uiState.update { it.copy(availableUpdates = updates) }
            }
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                syncCatalog(forceRefresh = false)

                if (Platform.networkMonitor.isConnected) {
                    ResourceUpdateManager.getInstance().checkAndPerformUpdates()
                    syncCatalog(forceRefresh = false)
                }
            }
        }
    }

    private suspend fun syncCatalog(forceRefresh: Boolean) {
        val manifest = FontsManifestManager.getAvailable(forceRefresh)
        _uiState.update { state ->
            state.copy(scripts = FontsManifestManager.availableScripts())
        }

        if (manifest != null) {
            val installed = manifest.fonts
                .filter { !it.prebuilt && isScriptInstalled(it.id) }
                .map { it.id }
            FontVersionManager.refreshUpdates(installed)
        }

        refreshDownloadedScripts()
    }

    private suspend fun refreshDownloadedScripts() {
        val keys = _uiState.value.scripts.keys
        val downloaded = withContext(Dispatchers.IO) {
            keys.filter { it.isScriptReady() }.toSet()
        }
        _uiState.update { it.copy(downloadedScripts = downloaded) }
    }

    private fun refreshCatalog() {
        if (_uiState.value.isRefreshing) return

        viewModelScope.launch {
            if (!Platform.networkMonitor.canProceed()) return@launch

            _uiState.update { it.copy(isRefreshing = true) }
            try {
                withContext(Dispatchers.IO) {
                    syncCatalog(forceRefresh = true)
                }
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    private suspend fun isScriptInstalled(scriptId: String): Boolean =
        scriptId.isScriptReady()

    private fun observeDownloadStates() {
        viewModelScope.launch {
            ScriptFontsDownloadManager.observeDownloadsAsFlow().collect { [key, status] ->
                updateDownloadStatus(key, status)
            }
        }
        viewModelScope.launch {
            AtlasDownloadManager.observeDownloadsAsFlow().collect { [key, status] ->
                updateDownloadStatus(key, status)
            }
        }
    }

    suspend fun isAtlasInstalled(script: String): Boolean = withContext(Dispatchers.IO) {
        script.isScriptReady()
    }

    fun onEvent(event: ScriptEvent) {
        when (event) {
            is ScriptEvent.DownloadScript -> downloadScript(event.key)
            is ScriptEvent.DownloadAtlas -> downloadAtlas(event.key, event.densityLevel)
            is ScriptEvent.CancelDownload -> cancelDownload(event.key)
            ScriptEvent.Refresh -> refreshCatalog()
        }
    }

    private fun downloadScript(key: String) {
        viewModelScope.launch {
            if (!Platform.networkMonitor.canProceed()) return@launch

            ScriptFontsDownloadManager.startDownload(key)
            updateDownloadStatus(key, TaskState.Enqueued)
        }
    }

    private fun downloadAtlas(key: String, densityLevel: Int) {
        viewModelScope.launch {
            if (!Platform.networkMonitor.canProceed()) return@launch

            AtlasDownloadManager.startDownload(key, densityLevel)
            updateDownloadStatus(key, TaskState.Enqueued)
        }
    }

    private fun cancelDownload(key: String) {
        ScriptFontsDownloadManager.stopDownload(key)
        AtlasDownloadManager.stopDownload(key)
        updateDownloadStatus(key, TaskState.Cancelled)
    }

    private fun updateDownloadStatus(key: String, status: TaskState) {
        _uiState.update { state ->
            val newDownloadStates = state.downloadStates.toMutableMap()

            when (status) {
                is TaskState.Succeeded, TaskState.Cancelled -> {
                    newDownloadStates.remove(key)
                }

                else -> {
                    newDownloadStates[key] = status
                }
            }

            state.copy(
                downloadStates = newDownloadStates,
            )
        }

        if (status is TaskState.Succeeded) {
            viewModelScope.launch { refreshDownloadedScripts() }
        }
    }
}
