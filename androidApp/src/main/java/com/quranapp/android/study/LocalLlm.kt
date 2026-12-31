package com.quranapp.android.study

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** A model that runs on the phone: GGUF through llama.cpp, or a .litertlm bundle through LiteRT-LM. Downloaded once on request, never bundled. */
enum class GgufModel(
    val file: String, val url: String, val bytes: Long, val minRamGb: Int, val rag: Boolean = false,
    /** Writes one short plain-English answer per question; the app attaches the citation itself. */
    val explainer: Boolean = false, val magic: String = "GGUF",
) {
    LFM3("LFM3-1.7B-Q4_K_M.gguf", "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-Q4_K_M.gguf", 1_100_000_000, 4),
    OCC_RAG("OCC-RAG-0.6B-Q4_K_M.gguf", "https://huggingface.co/occ-ai/OCC-RAG-0.6B-GGUF/resolve/main/OCC-RAG-0.6B-Q4_K_M.gguf", 400_000_000, 3, rag = true);

    val liteRt get() = magic == "LITERTLM"
    val runtime get() = if (liteRt) "LiteRT-LM" else "llama.cpp"

    val sizeLabel get() = if (bytes >= 1_000_000_000) "%.1f GB".format(bytes / 1e9) else "${bytes / 1_000_000} MB"
}

internal object LocalLlm {
    @Volatile private var appContext: Context? = null
    private val nativeReady: Boolean by lazy {
        val context = appContext ?: return@lazy false
        try {
            System.loadLibrary("quran_llm")
            nativeInit(context.applicationInfo.nativeLibraryDir)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun attach(context: Context) { appContext = context.applicationContext }

    private fun dir(): File = File(requireNotNull(appContext) { "LocalLlm not attached" }.filesDir, "models").apply { mkdirs() }
    fun file(model: GgufModel) = File(dir(), model.file)
    fun isDownloaded(model: GgufModel) = appContext != null && file(model).let { it.isFile && it.length() > 1_000_000 }

    /** Null when the phone can run it; otherwise a reason to show the user. */
    fun unsupportedReason(model: GgufModel): String? {
        if (appContext == null) return "Not ready."
        if (android.os.Build.SUPPORTED_64_BIT_ABIS.none { it == "arm64-v8a" || it == "x86_64" }) return "This phone needs a 64-bit processor for on-device models."
        return null
    }

    fun lowMemoryWarning(model: GgufModel): String? {
        val context = appContext ?: return null
        val memory = ActivityManager.MemoryInfo().also { (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
        return if (memory.totalMem < model.minRamGb * 900_000_000L) "This phone has less than ${model.minRamGb} GB of RAM, so answers may be slow or fail." else null
    }

    fun delete(model: GgufModel) {
        if (nativeReady) nativeUnload()
        file(model).delete()
        File(dir(), model.file + ".part").delete()
    }

    /** Downloads with resume support. [progress] receives 0..1. */
    suspend fun download(model: GgufModel, progress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val part = File(dir(), model.file + ".part")
        var attempt = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val have = if (part.exists()) part.length() else 0L
            if (dir().usableSpace < model.bytes - have + 200_000_000) throw StudyException("Not enough free storage. This model needs ${model.sizeLabel}.")
            val conn = (URL(model.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000; readTimeout = 30_000; instanceFollowRedirects = true
                if (have > 0) setRequestProperty("Range", "bytes=$have-")
            }
            try {
                val code = conn.responseCode
                if (code == 416) break
                if (code !in 200..299) throw StudyException("Model download failed (HTTP $code).")
                val append = code == 206
                val total = (if (append) have else 0L) + conn.contentLengthLong.coerceAtLeast(0)
                var done = if (append) have else 0L
                conn.inputStream.use { input ->
                    java.io.FileOutputStream(part, append).use { out ->
                        val buffer = ByteArray(256 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            done += n
                            if (total > 0) progress(done.toFloat() / total)
                        }
                    }
                }
                break
            } catch (e: StudyException) {
                throw e
            } catch (e: java.io.IOException) {
                if (++attempt >= 4) throw StudyException("Model download was interrupted. Tap Download to resume.")
            } finally {
                conn.disconnect()
            }
        }
        val magic = part.inputStream().use { ByteArray(model.magic.length).also { b -> it.read(b) }.toString(Charsets.US_ASCII) }
        if (magic != model.magic || (model.liteRt && part.length() != model.bytes)) { part.delete(); throw StudyException("The downloaded model file is not valid.") }
        if (!part.renameTo(file(model))) throw StudyException("Could not save the model file.")
        progress(1f)
    }

    /** Runs one prompt on the phone. [schema] (JSON Schema) constrains the output when given. */
    suspend fun generate(model: GgufModel, system: String, user: String, schema: String?, maxTokens: Int, temp: Float = 0.1f, keepPartial: Boolean = schema != null): String {
        unsupportedReason(model)?.let { throw StudyException(it) }
        if (!isDownloaded(model)) throw StudyException("Download the ${model.sizeLabel} model in AI settings first.")
        val path = file(model).absolutePath
        if (!nativeReady) throw StudyException("On-device models are not available in this build for this phone.")
        val raw = suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { nativeAbort() }
            thread(name = "local-llm", isDaemon = true) {
                try {
                    cont.resume(nativeGenerate(path, system, user, schema.orEmpty(), maxTokens, 8192, temp))
                } catch (t: Throwable) {
                    cont.resumeWithException(t)
                }
            }
        }
        if (raw.startsWith("\u0001")) throw StudyException(raw.drop(1))
        // "\u0002" marks an answer cut off at the length limit: structured callers keep the finished sections.
        if (!raw.startsWith("\u0002")) return raw
        val partial = raw.drop(1)
        if (keepPartial) return partial
        val end = partial.indexOfLast { it == '.' || it == '?' || it == '!' || it == '।' }
        if (end < 40) throw StudyException("The local model reached its response limit.")
        return partial.substring(0, end + 1)
    }

    private external fun nativeInit(libDir: String)
    private external fun nativeAbort()
    private external fun nativeUnload()
    private external fun nativeGenerate(path: String, system: String, user: String, schema: String, maxTokens: Int, nCtx: Int, temp: Float): String
}
