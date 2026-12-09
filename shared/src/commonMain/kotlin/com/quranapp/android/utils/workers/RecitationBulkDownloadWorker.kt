package com.quranapp.android.utils.workers

import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.recitationBulkDownloadNotifProgress
import com.quranapp.android.generated.resources.strLabelSurah
import com.quranapp.android.generated.resources.textDownloading
import com.quranapp.android.navigation.SettingRoutes
import com.quranapp.android.task.ForegroundTaskInfo
import com.quranapp.android.task.TaskConstraints
import com.quranapp.android.task.TaskContext
import com.quranapp.android.task.TaskProgress
import com.quranapp.android.task.TaskRequest
import com.quranapp.android.task.TaskResult
import com.quranapp.android.task.TaskWorker
import com.quranapp.android.task.buildTaskParams
import com.quranapp.android.utils.app.AppFiles
import com.quranapp.android.utils.app.Logger
import com.quranapp.android.utils.mediaplayer.ChapterByteProgress
import com.quranapp.android.utils.mediaplayer.RecitationAudioFileDownloader
import com.quranapp.android.utils.mediaplayer.RecitationAudioKind
import com.quranapp.android.utils.mediaplayer.RecitationDownloadProgressBus
import com.quranapp.android.utils.mediaplayer.RecitationModelManager
import com.quranapp.android.utils.mediaplayer.RecitationUtils
import com.quranapp.android.utils.miscellenous.formatFileSize
import com.quranapp.android.utils.quran.QuranMeta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.getString
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class RecitationBulkDownloadWorker() : TaskWorker {

    override suspend fun doWork(context: TaskContext): TaskResult {
        val reciterId = context.params.get<String>(KEY_RECITER_ID)
        val kindName = context.params.get<String>(KEY_KIND)
        val kind = try {
            RecitationAudioKind.valueOf(kindName ?: "")
        } catch (_: Exception) {
            null
        }

        val urlTemplate = context.params.get<String>(KEY_URL_TEMPLATE)
        val displayTitle =
            context.params.get<String>(KEY_DISPLAY_TITLE).orEmpty().ifBlank { "Recitation" }

        if (reciterId == null || kind == null || urlTemplate == null) {
            return TaskResult.Failure()
        }

        val modelManager = RecitationModelManager

        val pendingChapters = buildList {
            for (chapterNo in QuranMeta.chapterRange) {
                val audioFile = modelManager.getRecitationAudioFile(reciterId, chapterNo)

                if (AppFiles.size(audioFile) > 0L) continue

                val url = RecitationUtils.prepareAudioUrl(urlTemplate, chapterNo)
                    ?: continue

                add(
                    PendingChapter(
                        chapterNo = chapterNo,
                        url = url,
                        outputPath = audioFile.toString(),
                    ),
                )
            }
        }

        val total = pendingChapters.size
        if (total == 0) {
            return TaskResult.Success()
        }

        val chapterNames = runCatching {
            DatabaseProvider.getQuranRepository().getChapterNames(
                pendingChapters.map { it.chapterNo },
            )
        }.getOrDefault(emptyMap())

        val completedCount = AtomicInteger(0)
        val completedBytes = AtomicLong(0L)
        val activeProgress = ConcurrentHashMap<Int, ChapterByteProgress>()
        val notificationMutex = kotlinx.coroutines.sync.Mutex()
        var lastNotificationTime = 0L

        suspend fun updateForeground(force: Boolean = false) {
            notificationMutex.withLock {
                val now = System.currentTimeMillis()
                val done = completedCount.get()

                if (force || now - lastNotificationTime >= NOTIFICATION_THROTTLE_MS || done == total) {
                    lastNotificationTime = now
                    val activeSnapshot = activeProgress.entries
                        .sortedBy { it.key }
                        .map { it.key to it.value }
                    val inFlightBytes =
                        activeSnapshot.sumOf { it.second.bytesDownloaded.coerceAtLeast(0L) }
                    val totalDownloadedBytes = completedBytes.get() + inFlightBytes

                    context.setForeground(
                        createEnqueueForegroundInfo(
                            displayTitle = displayTitle,
                            completedCount = done,
                            chapterTotal = total,
                            totalDownloadedBytes = totalDownloadedBytes,
                            activeChapters = activeSnapshot,
                            chapterNames = chapterNames,
                        ),
                    )

                    context.setProgress(TaskProgress.of(done, total))
                }
            }
        }

        updateForeground(force = true)

        val downloader = AdaptiveBulkDownloader()

        return try {
            val summary = withContext(Dispatchers.IO) {
                downloader.run(
                    items = pendingChapters,
                    isCancelled = { context.isCancelled },
                    onItemCompleted = { done, _ ->
                        completedCount.set(done)
                        updateForeground(force = true)
                    },
                    onItemError = { pending, error ->
                        AppFiles.delete(pending.outputPath.toPath())
                        Logger.saveError(error, "RecitationBulkDownload: ${pending.chapterNo}")
                    },
                    downloadItem = { pending ->
                        val outputFile = pending.outputPath.toPath()

                        try {
                            activeProgress[pending.chapterNo] = ChapterByteProgress(0L, -1L)
                            RecitationDownloadProgressBus.set(
                                reciterId,
                                pending.chapterNo,
                                0L,
                                -1L,
                            )
                            RecitationAudioFileDownloader.downloadToFile(
                                pending.url,
                                outputFile,
                            ) { consumed, totalBytes ->
                                activeProgress[pending.chapterNo] =
                                    ChapterByteProgress(consumed, totalBytes)
                                RecitationDownloadProgressBus.set(
                                    reciterId,
                                    pending.chapterNo,
                                    consumed,
                                    totalBytes,
                                )
                                updateForeground()
                            }
                            completedBytes.addAndGet(AppFiles.size(outputFile).coerceAtLeast(0L))
                        } finally {
                            activeProgress.remove(pending.chapterNo)
                            RecitationDownloadProgressBus.clear(reciterId, pending.chapterNo)
                        }
                    },
                )
            }

            if (summary.cancelled) {
                return TaskResult.Cancelled
            }

            completedCount.set(summary.completedCount)
            updateForeground(force = true)

            if (summary.hasRetryableFailures) {
                TaskResult.Failure(retry = true)
            } else {
                TaskResult.Success()
            }
        } catch (_: CancellationException) {
            TaskResult.Cancelled
        } catch (e: Exception) {
            Logger.saveError(e, "RecitationBulkDownload: $reciterId")
            TaskResult.Failure(retry = true)
        }
    }

    private val contentRoute = SettingRoutes.screen(SettingRoutes.RECITATION_DOWNLOAD)

    private suspend fun createEnqueueForegroundInfo(
        displayTitle: String,
        completedCount: Int,
        chapterTotal: Int,
        totalDownloadedBytes: Long,
        activeChapters: List<Pair<Int, ChapterByteProgress>>,
        chapterNames: Map<Int, String>,
    ): ForegroundTaskInfo {
        val max = chapterTotal.coerceAtLeast(1)
        val clampedDone = completedCount.coerceIn(0, max)
        val pct = ((clampedDone * 100L) / max).toInt()
        val downloadingLabel = getString(Res.string.textDownloading)
        val chaptersLine = getString(
            Res.string.recitationBulkDownloadNotifProgress,
            clampedDone,
            chapterTotal,
        )

        val summaryLine = if (totalDownloadedBytes > 0L) {
            "$chaptersLine • ${formatFileSize(totalDownloadedBytes)}"
        } else {
            chaptersLine
        }

        val bigText = if (activeChapters.isEmpty()) {
            summaryLine
        } else {
            buildString {
                append(summaryLine)

                for ([chapterNo, progress] in activeChapters) {
                    append('\n')

                    val label = chapterNames[chapterNo]?.takeIf { it.isNotBlank() }
                        ?: chapterNo.toString()
                    append(getString(Res.string.strLabelSurah, label))

                    if (progress.totalBytes > 0L) {
                        append(" — ")
                        append(formatFileSize(progress.bytesDownloaded))
                        append(" / ")
                        append(formatFileSize(progress.totalBytes))
                    } else if (progress.bytesDownloaded > 0L) {
                        append(" — ")
                        append(formatFileSize(progress.bytesDownloaded))
                    }
                }
            }
        }

        return ForegroundTaskInfo(
            notificationId = displayTitle.hashCode(),
            title = displayTitle,
            subText = "$downloadingLabel • $pct%",
            body = summaryLine,
            bigText = bigText,
            progressCurrent = clampedDone,
            progressTotal = max,
            indeterminate = false,
            contentRoute = contentRoute,
        )
    }

    private data class PendingChapter(
        val chapterNo: Int,
        val url: String,
        val outputPath: String,
    )

    companion object {
        const val TAG = "recitation_bulk_download"
        private const val BULK_TAG_PREFIX = "recitation_bulk_reciter:"
        private const val NOTIFICATION_THROTTLE_MS = 1500L

        private const val KEY_RECITER_ID = "bulk_reciter_id"
        private const val KEY_KIND = "bulk_kind"
        private const val KEY_URL_TEMPLATE = "bulk_url_template"
        private const val KEY_DISPLAY_TITLE = "bulk_display_title"

        const val KEY_BULK_PROGRESS_CHAPTER_NO = "bulk_progress_chapter_no"
        const val KEY_BULK_PROGRESS_RECITER_ID = "bulk_progress_reciter_id"

        fun uniqueWorkName(reciterId: String, kind: RecitationAudioKind): String {
            return "recitation-bulk:$reciterId:${kind.name}"
        }

        fun reciterTag(reciterId: String, kind: RecitationAudioKind): String {
            return "$BULK_TAG_PREFIX${kind.name}:$reciterId"
        }

        fun parseBulkReciterTag(tag: String): Pair<RecitationAudioKind, String>? {
            if (!tag.startsWith(BULK_TAG_PREFIX)) return null

            val rest = tag.removePrefix(BULK_TAG_PREFIX)
            val idx = rest.indexOf(':')

            if (idx <= 0 || idx >= rest.length - 1) return null
            val kindName = rest.substring(0, idx)
            val reciterId = rest.substring(idx + 1)

            val kind = try {
                RecitationAudioKind.valueOf(kindName)
            } catch (_: Exception) {
                return null
            }

            return kind to reciterId
        }

        fun oneTimeRequest(
            reciterId: String,
            kind: RecitationAudioKind,
            urlTemplate: String,
            displayTitle: String,
        ): TaskRequest {
            val params = buildTaskParams {
                put(KEY_RECITER_ID, reciterId)
                put(KEY_KIND, kind.name)
                put(KEY_URL_TEMPLATE, urlTemplate)
                put(KEY_DISPLAY_TITLE, displayTitle)
            }

            return TaskRequest(
                workerClass = RecitationBulkDownloadWorker::class,
                params = params,
                constraints = TaskConstraints.NETWORK,
                tags = setOf(TAG, reciterTag(reciterId, kind)),
            )
        }
    }
}
