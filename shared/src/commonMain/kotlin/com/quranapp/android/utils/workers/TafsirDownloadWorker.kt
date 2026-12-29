package com.quranapp.android.utils.workers

import com.alfaazplus.peacedesign.device.DeviceTier

import com.quranapp.android.api.ApiClient
import com.quranapp.android.api.JsonHelper
import com.quranapp.android.api.models.tafsir.TafsirInfoModel
import com.quranapp.android.api.models.tafsir.TafsirResponseModel
import com.quranapp.android.db.tafsir.QuranTafsirDBHelper
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.textDownloading
import com.quranapp.android.navigation.SettingRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.task.ForegroundTaskInfo
import com.quranapp.android.task.TaskContext
import com.quranapp.android.task.TaskProgress
import com.quranapp.android.task.TaskResult
import com.quranapp.android.task.TaskWorker
import com.quranapp.android.utils.app.AppFiles
import com.quranapp.android.utils.app.Logger
import com.quranapp.android.utils.quran.QuranMeta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import org.jetbrains.compose.resources.getString
import kotlin.time.Duration.Companion.milliseconds

class TafsirDownloadWorker() : TaskWorker {

    override suspend fun doWork(context: TaskContext): TaskResult {
        val bookInfoJson = context.params.get<String>("bookInfo") ?: return TaskResult.Failure()
        val tafsirInfo = Json.decodeFromString<TafsirInfoModel>(bookInfoJson)

        context.setForeground(createForegroundInfo(tafsirInfo, 0))

        return try {
            download(context, tafsirInfo)
            TaskResult.Success()
        } catch (_: CancellationException) {
            TaskResult.Cancelled
        } catch (e: Exception) {
            e.printStackTrace()
            Logger.saveError(e, "TafsirDownloadWorker")
            TaskResult.Failure()
        }
    }

    private suspend fun mockDownload(
        context: TaskContext,
        bookInfo: TafsirInfoModel
    ) {
        for (progress in 0..100 step 5) {
            if (context.isCancelled) break

            Logger.d("Mock downloading ${bookInfo.key}: $progress%")

            context.setProgress(TaskProgress.percent(progress))
            context.setForeground(createForegroundInfo(bookInfo, progress))

            delay(2000.milliseconds)
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    private suspend fun download(
        context: TaskContext,
        bookInfo: TafsirInfoModel
    ) = withContext(Dispatchers.IO) {
        val profile = Platform.environment.deviceProfile
        // max=10 is supported by the server; scale batch size with device tier.
        val batchSize = when (profile.tier) {
            DeviceTier.LOW -> 3
            DeviceTier.MEDIUM -> 6
            DeviceTier.HIGH -> 10
        }
        val chapterRange = QuranMeta.chapterRange
        val downloadedChapters = BooleanArray(chapterRange.last + 1)

        val dbHelper = QuranTafsirDBHelper()

        try {
            for (start in chapterRange step batchSize) {
                ensureActive()

                if (context.isCancelled) throw CancellationException("Tafsir download cancelled")

                val end = (start + batchSize - 1).coerceAtMost(chapterRange.last)

                if ((start..end).all { downloadedChapters[it] }) {
                    Logger.d("Tafsir ${bookInfo.key} chapters $start-$end already downloaded, skipping")
                    continue
                }

                val range = "$start-$end"
                Logger.d("Downloading tafsir ${bookInfo.key} chapters $range")

                val tmpFile = Platform.files.cacheDirectory /
                    "tafsir_${bookInfo.key}_$range.${System.currentTimeMillis()}.tmp"

                val response = try {
                    ApiClient.downloadTo(
                        url = ApiClient.tafsirsByChapterUrl(bookInfo.key, range),
                        path = tmpFile,
                    )

                    tmpFile.toFile().inputStream().buffered(profile.ioBufferBytes).use { input ->
                        JsonHelper.json.decodeFromStream<TafsirResponseModel>(input)
                    }
                } finally {
                    AppFiles.delete(tmpFile)
                }

                dbHelper.storeTafsirs(response.tafsirs, response.version, response.timestamp1)

                for (chapter in response.surahs) {
                    if (chapter in chapterRange) {
                        downloadedChapters[chapter] = true
                    }
                }

                val progress = ((end * 100) / chapterRange.last)
                context.setProgress(TaskProgress.percent(progress))
                context.setForeground(createForegroundInfo(bookInfo, progress))
            }

            if (context.isCancelled) throw CancellationException("Tafsir download cancelled")

            dbHelper.storeTafsirInfo(bookInfo.apply {
                isDownloaded = true
            })
        } finally {
            dbHelper.close()
        }
    }

    private val contentRoute = SettingRoutes.screen(SettingRoutes.TAFSIR)

    private suspend fun createForegroundInfo(
        bookInfo: TafsirInfoModel,
        progress: Int?
    ): ForegroundTaskInfo {
        return ForegroundTaskInfo(
            notificationId = bookInfo.key.hashCode(),
            title = getString(Res.string.textDownloading),
            body = bookInfo.author,
            indeterminate = progress == null,
            progressCurrent = progress ?: 0,
            contentRoute = contentRoute,
        )
    }
}
