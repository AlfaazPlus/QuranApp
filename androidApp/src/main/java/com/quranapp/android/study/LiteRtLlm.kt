package com.quranapp.android.study

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Runs a .litertlm bundle on the CPU with Google's LiteRT-LM. The GPU backend crashes while loading Zikrify. */
internal object LiteRtLlm {
    private val lock = Mutex()
    private var engine: Engine? = null
    private var loadedPath: String? = null

    @Synchronized fun close() {
        runCatching { engine?.close() }
        engine = null
        loadedPath = null
    }

    @Synchronized private fun engineFor(path: String, cacheDir: String): Engine {
        engine?.takeIf { loadedPath == path }?.let { return it }
        close()
        return Engine(EngineConfig(modelPath = path, backend = Backend.CPU(), maxNumTokens = 4096, cacheDir = cacheDir))
            .also { it.initialize(); engine = it; loadedPath = path }
    }

    /** One fresh conversation per prompt. [temp] of zero means greedy decoding. */
    suspend fun generate(path: String, cacheDir: String, system: String, user: String, maxTokens: Int, temp: Float): String = lock.withLock {
        val active = AtomicReference<Conversation?>()
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { runCatching { active.get()?.cancelProcess() } }
            thread(name = "litert-llm", isDaemon = true) {
                try {
                    val sampler = if (temp <= 0f) SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0, seed = 42)
                    else SamplerConfig(topK = 40, topP = 0.9, temperature = temp.toDouble(), seed = 0)
                    val config = ConversationConfig(
                        systemInstruction = if (system.isBlank()) null else Contents.of(system),
                        samplerConfig = sampler, maxOutputToken = maxTokens, thinkingConfig = ThinkingConfig(false),
                    )
                    val text = engineFor(path, cacheDir).createConversation(config).use { conversation ->
                        active.set(conversation)
                        if (!cont.isActive) throw CancellationException()
                        conversation.sendMessage(user).contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }
                    }
                    cont.resume(text.trim())
                } catch (e: CancellationException) {
                    cont.cancel(e)
                } catch (t: Throwable) {
                    android.util.Log.w("LiteRtLlm", "generation failed", t)
                    close()
                    if (cont.isActive) cont.resumeWithException(StudyException("The on-device model could not run on this phone. It needs about 6 GB of RAM."))
                }
            }
        }
    }
}
