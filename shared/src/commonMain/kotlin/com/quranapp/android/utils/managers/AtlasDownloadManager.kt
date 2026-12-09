package com.quranapp.android.utils.managers

import com.quranapp.android.platform.Platform
import com.quranapp.android.task.ExistingTaskPolicy
import com.quranapp.android.task.TaskParams
import com.quranapp.android.task.TaskRequest
import com.quranapp.android.task.TaskState
import com.quranapp.android.utils.workers.AtlasDownloadWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

object AtlasDownloadManager {
    private const val TAG = "download_script_atlas"
    private const val ITEM_TAG_PREFIX = "DownloadAtlas:"

    private val downloadStates = MutableStateFlow<Map<String, TaskState>>(emptyMap())
    private val downloadEvents =
        MutableSharedFlow<Pair<String, TaskState>>(extraBufferCapacity = 64)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null

    private val taskManager get() = Platform.system.taskManager

    fun initialize() {
        if (observeJob?.isActive == true) return

        observeJob = scope.launch {
            taskManager.infosByTag(TAG).collect { infos ->
                val previous = downloadStates.value
                val active = mutableMapOf<String, TaskState>()
                val finished = mutableListOf<Pair<String, TaskState>>()

                for (info in infos) {
                    val key = info.tags.firstOrNull { it.startsWith(ITEM_TAG_PREFIX) }
                        ?.removePrefix(ITEM_TAG_PREFIX) ?: continue

                    if (!info.state.isFinished) {
                        active[key] = info.state
                    } else if (key !in active && previous[key]?.isFinished == false) {
                        finished.add(key to info.state)
                    }
                }

                downloadStates.value = active

                for ([key, state] in active) {
                    downloadEvents.emit(key to state)
                }

                for (event in finished) {
                    downloadEvents.emit(event)
                }
            }
        }
    }

    fun startDownload(scriptKey: String, densityLevel: Int) {
        val itemTag = "${ITEM_TAG_PREFIX}$scriptKey"

        taskManager.enqueueUnique(
            uniqueName = itemTag,
            policy = ExistingTaskPolicy.REPLACE,
            request = TaskRequest(
                workerClass = AtlasDownloadWorker::class,
                params = TaskParams.of(
                    "scriptKey" to scriptKey,
                    "densityLevel" to densityLevel,
                ),
                tags = setOf(TAG, itemTag),
            ),
        )
    }

    fun stopDownload(scriptKey: String) {
        taskManager.cancelUnique("${ITEM_TAG_PREFIX}$scriptKey")
    }

    fun observeDownloadsAsFlow(): Flow<Pair<String, TaskState>> = flow {
        for ([scriptKey, state] in downloadStates.value) {
            emit(scriptKey to state)
        }

        downloadEvents.collect { emit(it) }
    }
}
