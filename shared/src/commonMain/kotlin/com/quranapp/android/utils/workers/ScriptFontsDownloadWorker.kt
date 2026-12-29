package com.quranapp.android.utils.workers

import com.quranapp.android.api.ApiClient
import com.quranapp.android.api.downloadInventoryTo
import com.quranapp.android.api.models.fonts.FontResourceInfo
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.db.quran.ScriptDataImporter
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.msgDownloadingFonts
import com.quranapp.android.generated.resources.msgExtractingFonts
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
import com.quranapp.android.utils.reader.FontVersionManager
import com.quranapp.android.utils.reader.FontsManifestManager
import com.quranapp.android.utils.reader.QuranScriptUtils
import com.quranapp.android.utils.reader.isScriptReady
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.Source
import okio.Timeout
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.jetbrains.compose.resources.getString
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.time.Duration.Companion.milliseconds

class ScriptFontsDownloadWorker() : TaskWorker {
    companion object {
        const val KEY_SCRIPT = "script_key"
    }

    override suspend fun doWork(context: TaskContext): TaskResult {
        val scriptKey = context.params.get<String>(KEY_SCRIPT) ?: return TaskResult.Failure()

        updateProgress(context, scriptKey, 0)

        return try {
            downloadAndExtract(context, scriptKey)
            TaskResult.Success()
        } catch (_: CancellationException) {
            TaskResult.Cancelled
        } catch (e: Exception) {
            Logger.saveError(e, "KFQPCScriptFontsDownloadWorker")
            TaskResult.Failure()
        }
    }

    private suspend fun mockDownload(
        context: TaskContext,
        scriptKey: String
    ) {
        for (progress in 0..160 step 10) {
            if (context.isCancelled) break

            Logger.d("Mock downloading ${scriptKey}: $progress%")

            updateProgress(context, scriptKey, progress)

            kotlinx.coroutines.delay(1000.milliseconds)
        }
    }

    private suspend fun downloadAndExtract(
        context: TaskContext,
        scriptKey: String
    ) = withContext(Dispatchers.IO) {
        val fontInfo = FontsManifestManager.getFontInfo(scriptKey) as? FontResourceInfo.PageTtf
            ?: throw IllegalStateException("Font manifest missing page_ttf entry for $scriptKey")
        val url = fontInfo.bundle.url
        val fileName = url.substringAfterLast('/').ifBlank { "${scriptKey}.tar.gz" }
        val tempFile =
            Platform.files.filesDirectory / "tmp_${System.currentTimeMillis()}_$fileName"

        try {
            val onProgress: suspend (Long, Long?) -> Unit = { bytesCopied, totalBytes ->
                if (!context.isCancelled) {
                    val progress = if (totalBytes != null && totalBytes > 0L) {
                        ((bytesCopied * 100) / totalBytes).toInt()
                    } else {
                        -1
                    }

                    updateProgress(context, scriptKey, progress)
                }
            }

            if (url.startsWith("ghraw://")) {
                downloadInventoryTo(
                    url = url,
                    path = tempFile,
                    onFailed = {
                        throw IllegalStateException("Font download failed: HTTP ${it.code}")
                    },
                    onProgress = onProgress,
                )
            } else {
                ApiClient.downloadTo(
                    url = url,
                    path = tempFile,
                    onFailed = {
                        throw IllegalStateException("Font download failed: HTTP ${it.code}")
                    },
                    onProgress = onProgress,
                )
            }

            if (context.isCancelled) throw CancellationException("Font download cancelled")

            val fontsDir = QuranScriptUtils.kfqpcFontDir(scriptKey).toFile()

            extractFonts(context, scriptKey, fontInfo.version, tempFile.toFile(), fontsDir)
            
            if (!scriptKey.isScriptReady()) {
                throw IllegalStateException("Font pack import incomplete for $scriptKey")
            }

            FontVersionManager.recordInstalledVersion(scriptKey, fontInfo.version)
        } finally {
            AppFiles.delete(tempFile)
        }
    }

    private suspend fun extractFonts(
        context: TaskContext,
        scriptKey: String,
        scriptVersion: Int,
        tempFile: File,
        fontsDir: File
    ) {
        updateProgress(context, scriptKey, 101)

        if (!fontsDir.exists()) {
            fontsDir.mkdirs()
        }

        val profile = Platform.environment.deviceProfile

        TarArchiveInputStream(
            GZIPInputStream(
                tempFile.inputStream().buffered(profile.ioBufferBytes),
                profile.decompressBufferBytes,
            ),
        ).use { tarIn ->
            var entry = tarIn.nextEntry
            while (entry != null) {
                if (context.isCancelled) throw CancellationException("Font extraction cancelled")

                if (!tarIn.canReadEntryData(entry)) {
                    entry = tarIn.nextEntry
                    continue
                }

                val normalizedName = entry.name.trimStart('/').replace('\\', '/')
                val baseName = normalizedName.substringAfterLast('/')
                if (ScriptDataImporter.isScriptTableEntry(baseName)) {
                    val externalDb = DatabaseProvider.getExternalQuranDatabase()
                    val nonClosingEntrySource = object : Source {
                        private val scratch = ByteArray(profile.decompressBufferBytes)

                        override fun read(sink: Buffer, byteCount: Long): Long {
                            val toRead = minOf(byteCount, scratch.size.toLong()).toInt()
                            val n = tarIn.read(scratch, 0, toRead)
                            if (n <= 0) return -1L
                            sink.write(scratch, 0, n)
                            return n.toLong()
                        }

                        override fun timeout(): Timeout = Timeout.NONE

                        override fun close() = Unit
                    }

                    when (baseName) {
                        ScriptDataImporter.AYAH_WORDS_TSV -> {
                            val registry = DatabaseProvider.getScriptRegistry()
                            val wordOwnerId = FontsManifestManager.wordScriptId(scriptKey)
                            val preserveNewerParentWords = wordOwnerId != scriptKey &&
                                registry.hasWords(wordOwnerId) &&
                                FontVersionManager.getInstalledVersion(wordOwnerId) > scriptVersion

                            if (!preserveNewerParentWords) {
                                ScriptDataImporter.importWordsReplacing(
                                    input = nonClosingEntrySource,
                                    scriptId = wordOwnerId,
                                    db = externalDb,
                                    registry = registry,
                                )
                            }
                        }

                        ScriptDataImporter.MUSHAF_MAP_TSV -> {
                            ScriptDataImporter.importMapReplacing(
                                input = nonClosingEntrySource,
                                packScriptId = scriptKey,
                                db = externalDb,
                                registry = DatabaseProvider.getScriptRegistry(),
                                defaultTarget = ScriptDataImporter.defaultMapTarget(
                                    scriptKey,
                                    normalizedName,
                                ),
                            )
                        }
                    }

                    entry = tarIn.nextEntry
                    continue
                }

                val outFile = File(fontsDir, entry.name)
                outFile.parentFile?.mkdirs()
                outFile.outputStream().buffered(profile.ioBufferBytes).use { out ->
                    tarIn.copyTo(out, profile.ioBufferBytes)
                }

                entry = tarIn.nextEntry
            }
        }
    }

    suspend fun updateProgress(
        context: TaskContext,
        script: String,
        progress: Int,
    ) {
        context.setForeground(
            createForegroundInfo(
                script,
                if (progress in 0..100) progress else null,
                progress > 100
            )
        )

        val extracting = progress > 100 || progress < 0
        context.setProgress(
            if (extracting) TaskProgress.INDETERMINATE else TaskProgress.percent(progress)
        )
    }

    private val contentRoute = SettingRoutes.screen(SettingRoutes.SCRIPT)

    private suspend fun createForegroundInfo(
        scriptKey: String,
        progress: Int?,
        isExtracting: Boolean
    ): ForegroundTaskInfo {
        val subText = if (isExtracting) getString(Res.string.msgExtractingFonts)
        else if (progress != null) "$progress%" else getString(Res.string.textDownloading)

        return ForegroundTaskInfo(
            notificationId = scriptKey.hashCode(),
            title = getString(Res.string.msgDownloadingFonts),
            body = FontsManifestManager.localizedName(scriptKey),
            subText = subText,
            indeterminate = progress == null || isExtracting,
            progressCurrent = progress ?: 0,
            contentRoute = contentRoute,
        )
    }
}
