package com.quranapp.android.task

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.quranapp.android.navigation.toIntent
import com.quranapp.android.platform.Platform
import com.quranapp.android.platform.notification.AndroidNotificationManager
import com.quranapp.android.platform.notification.NotificationChannels
import com.quranapp.android.preferences.DataStoreManager
import com.quranapp.android.shared.R
import kotlinx.coroutines.CoroutineScope

/**
 * Standard WorkManager [CoroutineWorker] that bridges execution to [TaskWorker].
 *
 * Instantiated automatically by WorkManager's default factory (requires no custom WorkerFactory).
 */
internal class AndroidTaskWorkerAdapter(
    private val appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val className = inputData.getString(TaskWorkerProvider.KEY_WORKER_CLASS)
            ?: return failureResult("Missing target worker class name")

        val worker = TaskWorkerProvider.create(className)
            ?: return failureResult("Failed to instantiate worker: $className")

        val userParams = inputData.toTaskParams()
        val scope = CoroutineScope(kotlinx.coroutines.currentCoroutineContext())
        val context = AndroidTaskContext(userParams, scope)

        DataStoreManager.awaitLoadedAsync()

        return when (val result = worker.doWork(context)) {
            is TaskResult.Success -> Result.success(result.output.toWorkData())

            is TaskResult.Failure -> {
                val outputData = result.output.toWorkData().mergeErrorMessage(result.message)
                if (result.retry) Result.retry() else Result.failure(outputData)
            }

            is TaskResult.Cancelled -> Result.failure(
                workDataOf(TaskProgressKeys.KEY_ERROR_MESSAGE to "Task cancelled"),
            )
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val defaultInfo = ForegroundTaskInfo(
            notificationId = id.hashCode().let { if (it == 0) 1 else it },
            title = "Working…",
            indeterminate = true,
            showProgress = false,
            channelId = NotificationChannels.CHANNEL_ID_DEFAULT,
        )

        ensureNotificationChannel(appContext, defaultInfo.channelId)

        val foregroundInfo =
            ForegroundNotificationProvider.instance?.buildForegroundInfo(defaultInfo) as? ForegroundInfo
                ?: defaultForegroundInfo(appContext, defaultInfo, id)

        return prepareForegroundInfo(appContext, foregroundInfo)
    }

    // ── Context implementation ────────────────────────────────────────────────

    private inner class AndroidTaskContext(
        override val params: TaskParams,
        override val coroutineScope: CoroutineScope,
    ) : TaskContext {

        override val isCancelled: Boolean
            get() = this@AndroidTaskWorkerAdapter.isStopped

        override suspend fun setProgress(progress: TaskProgress) {
            this@AndroidTaskWorkerAdapter.setProgress(buildProgressData(progress))
        }

        override suspend fun setForeground(info: ForegroundTaskInfo) {
            ensureNotificationChannel(appContext, info.channelId)

            val foregroundInfo =
                ForegroundNotificationProvider.instance?.buildForegroundInfo(info) as? ForegroundInfo
                    ?: defaultForegroundInfo(appContext, info, id)

            this@AndroidTaskWorkerAdapter.setForeground(
                prepareForegroundInfo(appContext, foregroundInfo),
            )
        }
    }

    companion object {
        fun defaultForegroundInfo(
            appContext: Context,
            info: ForegroundTaskInfo,
            workId: java.util.UUID,
        ): ForegroundInfo {
            val notificationId = if (info.notificationId == 0) 1 else info.notificationId

            val builder = NotificationCompat.Builder(appContext, info.channelId).apply {
                setSmallIcon(R.drawable.dr_logo)
                setContentTitle(info.title)
                info.body?.let { setContentText(it) }
                info.bigText?.let {
                    setStyle(NotificationCompat.BigTextStyle().bigText(it))
                }
                info.subText?.let { setSubText(it) }

                if (info.showProgress) {
                    val max = info.progressTotal.coerceAtLeast(1)
                    setProgress(max, info.progressCurrent.coerceIn(0, max), info.indeterminate)
                }

                setOngoing(true)
                setAutoCancel(false)
                setShowWhen(false)
                setCategory(NotificationCompat.CATEGORY_PROGRESS)
                info.contentRoute?.let { route ->
                    val launchIntent = route.toIntent(appContext).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    val pendingIntent = PendingIntent.getActivity(
                        appContext,
                        notificationId,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    setContentIntent(pendingIntent)
                }
                addAction(
                    R.drawable.dr_icon_close,
                    "Cancel",
                    WorkManager.getInstance(appContext).createCancelPendingIntent(workId),
                )
            }

            val notification = builder.build()
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ForegroundInfo(
                    notificationId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                ForegroundInfo(notificationId, notification)
            }
        }

        private fun prepareForegroundInfo(
            appContext: Context,
            info: ForegroundInfo,
        ): ForegroundInfo {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ensureNotificationChannel(appContext, info.notification.channelId)
            }

            if (info.notificationId != 0) return info

            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ForegroundInfo(1, info.notification, info.foregroundServiceType)
            } else {
                ForegroundInfo(1, info.notification)
            }
        }

        private fun ensureNotificationChannel(appContext: Context, channelId: String?) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || channelId == null) return

            val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(channelId) != null) return

            val existing = Platform.system.notificationManager as? AndroidNotificationManager
            if (existing != null) {
                existing.createDefaultChannels()
            } else {
                AndroidNotificationManager(appContext).createDefaultChannels()
            }

            if (manager.getNotificationChannel(channelId) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        channelId,
                        NotificationManager.IMPORTANCE_LOW,
                    ),
                )
            }
        }
    }
}

private fun failureResult(message: String): androidx.work.ListenableWorker.Result =
    androidx.work.ListenableWorker.Result.failure(
        workDataOf(TaskProgressKeys.KEY_ERROR_MESSAGE to message),
    )

private fun Data.mergeErrorMessage(message: String?): Data {
    if (message == null) return this
    val builder = Data.Builder()
    builder.putAll(this)
    builder.putString(TaskProgressKeys.KEY_ERROR_MESSAGE, message)
    return builder.build()
}

internal fun buildProgressData(progress: TaskProgress): Data =
    workDataOf(
        TaskProgressKeys.KEY_PROGRESS_CURRENT to progress.current,
        TaskProgressKeys.KEY_PROGRESS_TOTAL to progress.total,
        TaskProgressKeys.KEY_INDETERMINATE to progress.indeterminate,
        TaskProgressKeys.KEY_PROGRESS_MESSAGE to (progress.message ?: ""),
    )
