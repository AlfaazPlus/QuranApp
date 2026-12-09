package com.quranapp.android.utils.managers

import com.quranapp.android.platform.Platform
import com.quranapp.android.task.ExistingTaskPolicy
import com.quranapp.android.task.TaskParams
import com.quranapp.android.task.TaskRequest
import com.quranapp.android.task.TaskState
import com.quranapp.android.utils.workers.ScriptFontsDownloadWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

object ScriptFontsDownloadManager {
    private const val TAG = "download_script_font"
    private const val ITEM_TAG_PREFIX = "DownloadScriptFont:"

    private val downloadStates = MutableStateFlow<Map<String, TaskState>>(emptyMap())
    private val downloadEvents = MutableSharedFlow<Pair<String, TaskState>>(extraBufferCapacity = 64)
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

    fun startDownload(script: String) {
        val itemTag = "${ITEM_TAG_PREFIX}$script"
        taskManager.enqueueUnique(
            uniqueName = itemTag,
            policy = ExistingTaskPolicy.KEEP,
            request = TaskRequest(
                workerClass = ScriptFontsDownloadWorker::class,
                params = TaskParams.of(ScriptFontsDownloadWorker.KEY_SCRIPT to script),
                tags = setOf(TAG, itemTag),
            ),
        )
    }

    fun stopDownload(slug: String) {
        taskManager.cancelUnique("${ITEM_TAG_PREFIX}$slug")
    }

    fun observeDownloadsAsFlow(): Flow<Pair<String, TaskState>> = flow {
        for ([script, state] in downloadStates.value) {
            emit(script to state)
        }
        downloadEvents.collect { emit(it) }
    }
}
