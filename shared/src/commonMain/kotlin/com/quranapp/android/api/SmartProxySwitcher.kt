package com.quranapp.android.api

import com.quranapp.android.preferences.AppPreferences
import com.quranapp.android.utils.app.APP_VERSION_CODE
import com.quranapp.android.utils.app.DownloadSourceUtils
import com.quranapp.android.utils.app.Logger
import com.quranapp.android.utils.app.ResourceDownloadProxy
import com.quranapp.android.utils.exceptions.HttpNotFoundException
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class ProxyHttpException(val code: Int) : Exception("HTTP $code")

class ProxyTransportException(cause: Throwable) : Exception(cause.message, cause)

sealed interface ProxyProbeResult {
    data object Idle : ProxyProbeResult
    data object Testing : ProxyProbeResult
    data class Reachable(val latencyMs: Long) : ProxyProbeResult
    data class Failed(val reason: String) : ProxyProbeResult
}

sealed interface MirrorTarget {
    data class Repo(val relativePath: String) : MirrorTarget
    data class Root(val relativePath: String) : MirrorTarget
}

interface ProxyStateStore {
    fun getPrimary(): ResourceDownloadProxy
    suspend fun setPrimary(proxy: ResourceDownloadProxy)
    fun getActive(): ResourceDownloadProxy?
    suspend fun setActive(proxy: ResourceDownloadProxy?)
    fun getFallbackReason(): String?
    suspend fun setFallbackReason(reason: String?)
    fun onActiveProxyChanged() {}
}

interface ProxyProber {
    suspend fun probe(url: String, timeoutMs: Long): Long
}

private object AppPreferencesProxyStateStore : ProxyStateStore {
    override fun getPrimary(): ResourceDownloadProxy = AppPreferences.getResourceDownloadProxy()

    override suspend fun setPrimary(proxy: ResourceDownloadProxy) {
        AppPreferences.setResourceDownloadProxy(proxy)
    }

    override fun getActive(): ResourceDownloadProxy? = AppPreferences.getActiveResourceDownloadProxy()

    override suspend fun setActive(proxy: ResourceDownloadProxy?) {
        AppPreferences.setActiveResourceDownloadProxy(proxy)
    }

    override fun getFallbackReason(): String? = AppPreferences.getProxyFallbackReason()

    override suspend fun setFallbackReason(reason: String?) {
        AppPreferences.setProxyFallbackReason(reason)
    }

    override fun onActiveProxyChanged() {
        DownloadSourceUtils.resetDownloadSourceBaseUrl()
    }
}

private class KtorProxyProber(private val clientProvider: () -> HttpClient) : ProxyProber {
    override suspend fun probe(url: String, timeoutMs: Long): Long {
        val mark = TimeSource.Monotonic.markNow()
        clientProvider().prepareGet(url) {
            header("X-QuranApp-Version", APP_VERSION_CODE)
            timeout {
                connectTimeoutMillis = timeoutMs
                socketTimeoutMillis = timeoutMs
                requestTimeoutMillis = timeoutMs
            }
        }.execute { response ->
            val code = response.status.value
            if (!response.status.isSuccess()) {
                throw ProxyHttpException(code)
            }
        }
        return mark.elapsedNow().inWholeMilliseconds.coerceAtLeast(1L)
    }
}

class SmartProxyEngine(
    private val store: ProxyStateStore,
    private val prober: ProxyProber,
    private val slowThresholdMs: Long = DEFAULT_SLOW_THRESHOLD_MS,
    private val probeTimeoutMs: Long = DEFAULT_PROBE_TIMEOUT_MS,
    private val log: (String) -> Unit = { Logger.d(it) },
) {
    private val switchMutex = Mutex()
    private var selectionGeneration: Long = 0L

    private val _probeResults = MutableStateFlow<Map<ResourceDownloadProxy, ProxyProbeResult>>(emptyMap())
    val probeResults: StateFlow<Map<ResourceDownloadProxy, ProxyProbeResult>> = _probeResults.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    fun getEffectiveConcreteProxy(): ResourceDownloadProxy {
        return store.getActive()
            ?: store.getPrimary().takeIf { it.isConcrete }
            ?: ResourceDownloadProxy.ALFAAZ_PLUS
    }

    suspend fun selectPrimary(proxy: ResourceDownloadProxy) {
        switchMutex.withLock {
            selectionGeneration++
            store.setPrimary(proxy)
            if (proxy.isConcrete) {
                store.setActive(proxy)
            } else {
                store.setActive(fastestReachableFrom(_probeResults.value))
            }
            store.setFallbackReason(null)
            store.onActiveProxyChanged()
        }
    }

    suspend fun resetToPrimary() {
        switchMutex.withLock {
            selectionGeneration++
            val primary = store.getPrimary()
            if (primary.isConcrete) {
                store.setActive(primary)
            } else {
                store.setActive(null)
            }
            store.setFallbackReason(null)
            store.onActiveProxyChanged()
        }
    }

    suspend fun probeAllMirrors(
        target: MirrorTarget = DEFAULT_PROBE_TARGET,
    ): Map<ResourceDownloadProxy, ProxyProbeResult> = coroutineScope {
        _isProbing.value = true
        val testingMap = ResourceDownloadProxy.concreteEntries.associateWith { ProxyProbeResult.Testing }
        _probeResults.value = testingMap

        try {
            val entries = ResourceDownloadProxy.concreteEntries.map { proxy ->
                async {
                    val result = runCatching {
                        prober.probe(resolveUrl(target, proxy), probeTimeoutMs)
                    }.fold(
                        onSuccess = { ProxyProbeResult.Reachable(it) },
                        onFailure = { e ->
                            if (e is CancellationException) throw e
                            ProxyProbeResult.Failed(formatReason(e))
                        },
                    )
                    proxy to result
                }
            }.awaitAll().toMap()

            _probeResults.value = entries

            if (store.getPrimary() == ResourceDownloadProxy.AUTO) {
                val fastest = fastestReachableFrom(entries)
                if (fastest != null) {
                    switchMutex.withLock {
                        if (store.getPrimary() == ResourceDownloadProxy.AUTO) {
                            store.setActive(fastest)
                            store.setFallbackReason(null)
                            store.onActiveProxyChanged()
                        }
                    }
                }
            }

            entries
        } finally {
            _isProbing.value = false
        }
    }

    suspend fun executeText(
        url: String,
        block: suspend (resolvedUrl: String) -> String,
    ): String {
        val target = parseMirrorTarget(url) ?: return block(url)
        val [startProxy, startGen] = prepareStartProxy(target)

        return executeWithHedge(
            target = target,
            primaryProxy = startProxy,
            startGeneration = startGen,
            block = block,
        )
    }

    suspend fun <T> executeStream(
        url: String,
        block: suspend (resolvedUrl: String) -> T,
    ): T {
        val target = parseMirrorTarget(url) ?: return block(url)
        val [startProxy, startGen] = prepareStartProxy(target)

        return try {
            block(resolveUrl(target, startProxy))
        } catch (e: Throwable) {
            if (e is CancellationException || !isProxyFailure(e)) throw e

            val nextProxy = selectBestProxy(
                failedProxy = startProxy,
                target = target,
                reason = formatReason(e),
                startGeneration = startGen,
                excludeFailed = true,
            )

            executeSequentialFallback(
                target = target,
                firstCandidate = nextProxy,
                tried = setOf(startProxy),
                lastError = e,
                block = block,
            )
        }
    }

    private suspend fun prepareStartProxy(target: MirrorTarget): Pair<ResourceDownloadProxy, Long> {
        val needsInitialAutoPick = switchMutex.withLock {
            store.getPrimary() == ResourceDownloadProxy.AUTO && store.getActive() == null
        }
        if (needsInitialAutoPick) {
            val genBefore = switchMutex.withLock { selectionGeneration }
            selectBestProxy(
                failedProxy = null,
                target = target,
                reason = null,
                startGeneration = genBefore,
                excludeFailed = false,
            )
        }
        return switchMutex.withLock {
            getEffectiveConcreteProxy() to selectionGeneration
        }
    }

    private suspend fun <T> executeWithHedge(
        target: MirrorTarget,
        primaryProxy: ResourceDownloadProxy,
        startGeneration: Long,
        block: suspend (resolvedUrl: String) -> T,
    ): T = supervisorScope {
        val primaryDeferred = async {
            runCatching { block(resolveUrl(target, primaryProxy)) }
        }

        val fastResult = withTimeoutOrNull(slowThresholdMs.milliseconds) {
            primaryDeferred.await()
        }

        if (fastResult != null) {
            fastResult.fold(
                onSuccess = { return@supervisorScope it },
                onFailure = { error ->
                    if (error is CancellationException || !isProxyFailure(error)) throw error
                    val nextProxy = selectBestProxy(
                        failedProxy = primaryProxy,
                        target = target,
                        reason = formatReason(error),
                        startGeneration = startGeneration,
                        excludeFailed = true,
                    )
                    return@supervisorScope executeSequentialFallback(
                        target = target,
                        firstCandidate = nextProxy,
                        tried = setOf(primaryProxy),
                        lastError = error,
                        block = block,
                    )
                },
            )
        }

        // Primary is slow; race a coalesced probe of other proxies against primary finishing.
        val switchDeferred = async {
            selectBestProxy(
                failedProxy = primaryProxy,
                target = target,
                reason = "Slow response (>${slowThresholdMs}ms)",
                startGeneration = startGeneration,
                excludeFailed = true,
            )
        }

        val raceOutcome = select<SlowRaceOutcome<T>> {
            primaryDeferred.onAwait { result ->
                SlowRaceOutcome.PrimaryCompleted(result)
            }
            switchDeferred.onAwait { winner ->
                SlowRaceOutcome.Switched(winner)
            }
        }

        when (raceOutcome) {
            is SlowRaceOutcome.PrimaryCompleted -> {
                val result = raceOutcome.result
                if (result.isSuccess) {
                    switchDeferred.cancel()
                    return@supervisorScope result.getOrThrow()
                }
                val error = result.exceptionOrNull()!!
                if (error is CancellationException || !isProxyFailure(error)) {
                    switchDeferred.cancel()
                    throw error
                }
                val nextProxy = switchDeferred.await()
                return@supervisorScope executeSequentialFallback(
                    target = target,
                    firstCandidate = nextProxy,
                    tried = setOf(primaryProxy),
                    lastError = error,
                    block = block,
                )
            }

            is SlowRaceOutcome.Switched -> {
                val nextProxy = raceOutcome.winner
                if (nextProxy != null && nextProxy != primaryProxy) {
                    primaryDeferred.cancel()
                    return@supervisorScope executeSequentialFallback(
                        target = target,
                        firstCandidate = nextProxy,
                        tried = setOf(primaryProxy),
                        lastError = null,
                        block = block,
                    )
                }
                // No other proxy was reachable; wait for primary as last resort.
                val fallbackResult = primaryDeferred.await()
                fallbackResult.getOrThrow()
            }
        }
    }

    private suspend fun <T> executeSequentialFallback(
        target: MirrorTarget,
        firstCandidate: ResourceDownloadProxy?,
        tried: Set<ResourceDownloadProxy>,
        lastError: Throwable?,
        block: suspend (resolvedUrl: String) -> T,
    ): T {
        val attempted = tried.toMutableSet()
        var currentError: Throwable? = lastError

        val candidates = buildList {
            if (firstCandidate != null && firstCandidate !in attempted) {
                add(firstCandidate)
            }
            ResourceDownloadProxy.concreteEntries.forEach { proxy ->
                if (proxy !in attempted && proxy != firstCandidate) {
                    add(proxy)
                }
            }
        }

        for (candidate in candidates) {
            attempted.add(candidate)
            try {
                val result = block(resolveUrl(target, candidate))
                // If an earlier fallback failed and this one succeeded, make sure this one is persisted.
                if (candidate != firstCandidate) {
                    switchMutex.withLock {
                        store.setActive(candidate)
                        store.onActiveProxyChanged()
                    }
                }
                return result
            } catch (e: Throwable) {
                if (e is CancellationException || !isProxyFailure(e)) throw e
                currentError = e
                log("SmartProxySwitcher: $candidate failed (${formatReason(e)})")
            }
        }

        throw currentError ?: IllegalStateException("All download sources failed")
    }

    private fun fastestReachableFrom(
        results: Map<ResourceDownloadProxy, ProxyProbeResult>,
    ): ResourceDownloadProxy? {
        return results.entries
            .mapNotNull { (proxy, result) ->
                (result as? ProxyProbeResult.Reachable)?.let { proxy to it.latencyMs }
            }
            .minByOrNull { it.second }
            ?.first
    }

    /**
     * Coalesces concurrent failover probes behind [switchMutex] so multiple simultaneous
     * failures on the same [failedProxy] only trigger one mirror race.
     */
    private suspend fun selectBestProxy(
        failedProxy: ResourceDownloadProxy?,
        target: MirrorTarget,
        reason: String?,
        startGeneration: Long,
        excludeFailed: Boolean,
    ): ResourceDownloadProxy? = switchMutex.withLock {
        if (selectionGeneration != startGeneration) {
            return@withLock getEffectiveConcreteProxy()
        }

        if (failedProxy == null) {
            store.getActive()?.let { return@withLock it }
        } else {
            val currentActive = store.getActive() ?: getEffectiveConcreteProxy()
            if (currentActive != failedProxy) {
                return@withLock currentActive
            }
        }

        val candidates = ResourceDownloadProxy.concreteEntries.filter {
            !excludeFailed || it != failedProxy
        }
        if (candidates.isEmpty()) return@withLock null

        val winner = raceFastestReachable(candidates, target)
        if (winner != null) {
            store.setActive(winner)
            val primary = store.getPrimary()
            if (primary.isConcrete && winner != primary && reason != null) {
                store.setFallbackReason("${DownloadSourceUtils.getDownloadSourceDisplayName(primary)}: $reason")
            } else {
                store.setFallbackReason(null)
            }
            store.onActiveProxyChanged()
            log("SmartProxySwitcher: switched to $winner (reason=$reason)")
        }
        winner
    }

    private suspend fun raceFastestReachable(
        candidates: List<ResourceDownloadProxy>,
        target: MirrorTarget,
    ): ResourceDownloadProxy? = supervisorScope {
        val winnerDeferred = CompletableDeferred<ResourceDownloadProxy?>()
        val jobs = candidates.map { proxy ->
            async {
                try {
                    val latency = prober.probe(resolveUrl(target, proxy), probeTimeoutMs)
                    _probeResults.value = _probeResults.value + (proxy to ProxyProbeResult.Reachable(latency))
                    winnerDeferred.complete(proxy)
                } catch (e: Throwable) {
                    if (e !is CancellationException) {
                        _probeResults.value = _probeResults.value + (proxy to ProxyProbeResult.Failed(formatReason(e)))
                    }
                }
            }
        }

        val monitor = async {
            jobs.joinAll()
            winnerDeferred.complete(null)
        }

        val winner = winnerDeferred.await()
        monitor.cancel()
        jobs.forEach { it.cancel() }
        winner
    }

    private sealed interface SlowRaceOutcome<out T> {
        data class PrimaryCompleted<T>(val result: Result<T>) : SlowRaceOutcome<T>
        data class Switched(val winner: ResourceDownloadProxy?) : SlowRaceOutcome<Nothing>
    }

    companion object {
        const val DEFAULT_SLOW_THRESHOLD_MS = 2_500L
        const val DEFAULT_PROBE_TIMEOUT_MS = 5_000L
        val DEFAULT_PROBE_TARGET = MirrorTarget.Repo("inventory/versions/resources_versions.json")

        fun parseMirrorTarget(url: String): MirrorTarget? {
            if (url.startsWith("ghraw://")) {
                return MirrorTarget.Root(url.removePrefix("ghraw://").trimStart('/'))
            }

            val baseMatches = listOf(
                ApiConfig.GH_PROXY_BASE_URL,
                ApiConfig.JS_DELIVR_BASE_URL,
                ApiConfig.GH_RAW_BASE_URL,
            )
            for (base in baseMatches) {
                if (url.startsWith(base)) {
                    return MirrorTarget.Repo(url.removePrefix(base).trimStart('/'))
                }
            }

            val rootMatches = listOf(
                ApiConfig.GH_PROXY_ROOT,
                ApiConfig.JS_DELIVR_ROOT,
                ApiConfig.GH_RAW_ROOT,
            )
            for (root in rootMatches) {
                if (url.startsWith(root)) {
                    val rawRelative = url.removePrefix(root).trimStart('/')
                    val canonical = if (root == ApiConfig.JS_DELIVR_ROOT) {
                        normalizeJsDelivrRootPath(rawRelative)
                    } else {
                        rawRelative
                    }
                    return MirrorTarget.Root(canonical)
                }
            }

            return null
        }

        fun resolveUrl(target: MirrorTarget, proxy: ResourceDownloadProxy): String {
            return when (target) {
                is MirrorTarget.Repo -> {
                    val base = DownloadSourceUtils.getDownloadSourceBaseUrl(proxy).trimEnd('/')
                    "$base/${target.relativePath.trimStart('/')}"
                }

                is MirrorTarget.Root -> {
                    val root = DownloadSourceUtils.getDownloadSourceRoot(proxy).trimEnd('/')
                    val relative = target.relativePath.trimStart('/')
                    val formatted = if (proxy == ResourceDownloadProxy.JSDELIVR) {
                        formatRootPathForJsDelivr(relative)
                    } else {
                        relative
                    }
                    "$root/$formatted"
                }
            }
        }

        private fun formatRootPathForJsDelivr(canonicalPath: String): String {
            val parts = canonicalPath.split('/', limit = 4)
            if (parts.size < 4) return canonicalPath
            val [owner, repo, branch, rest] = parts
            if (repo.contains('@')) return canonicalPath
            return "$owner/$repo@$branch/$rest"
        }

        private fun normalizeJsDelivrRootPath(jsDelivrPath: String): String {
            val parts = jsDelivrPath.split('/', limit = 3)
            if (parts.size < 3) return jsDelivrPath
            val [owner, repoAndBranch, rest] = parts
            val atIndex = repoAndBranch.indexOf('@')
            if (atIndex <= 0 || atIndex >= repoAndBranch.lastIndex) return jsDelivrPath
            val repo = repoAndBranch.substring(0, atIndex)
            val branch = repoAndBranch.substring(atIndex + 1)
            return "$owner/$repo/$branch/$rest"
        }

        fun isProxyFailure(error: Throwable): Boolean {
            return when (error) {
                is HttpNotFoundException -> false
                is ProxyHttpException -> error.code != 404
                is ProxyTransportException -> true
                else -> false
            }
        }

        fun formatReason(error: Throwable): String {
            return when (error) {
                is ProxyHttpException -> "HTTP ${error.code}"
                else -> error.message?.takeIf { it.isNotBlank() }?.take(60)
                    ?: error::class.simpleName
                    ?: "Connection error"
            }
        }
    }
}

object SmartProxySwitcher {
    private val engine = SmartProxyEngine(
        store = AppPreferencesProxyStateStore,
        prober = KtorProxyProber { ApiClient.client },
    )

    val probeResults: StateFlow<Map<ResourceDownloadProxy, ProxyProbeResult>> = engine.probeResults
    val isProbing: StateFlow<Boolean> = engine.isProbing

    fun resolveUrl(target: MirrorTarget, proxy: ResourceDownloadProxy): String =
        SmartProxyEngine.resolveUrl(target, proxy)

    fun getEffectiveConcreteProxy(): ResourceDownloadProxy = engine.getEffectiveConcreteProxy()

    suspend fun selectPrimary(proxy: ResourceDownloadProxy) = engine.selectPrimary(proxy)

    suspend fun resetToPrimary() = engine.resetToPrimary()

    suspend fun probeAllMirrors(): Map<ResourceDownloadProxy, ProxyProbeResult> = engine.probeAllMirrors()

    suspend fun executeText(
        url: String,
        block: suspend (resolvedUrl: String) -> String,
    ): String = engine.executeText(url, block)

    suspend fun <T> executeStream(
        url: String,
        block: suspend (resolvedUrl: String) -> T,
    ): T = engine.executeStream(url, block)
}
