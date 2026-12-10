package com.quranapp.android.api

import com.quranapp.android.utils.app.ResourceDownloadProxy
import com.quranapp.android.utils.exceptions.HttpNotFoundException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class SmartProxySwitcherTest {

    private class FakeProxyStateStore(
        initialPrimary: ResourceDownloadProxy = ResourceDownloadProxy.ALFAAZ_PLUS,
        initialActive: ResourceDownloadProxy? = null,
    ) : ProxyStateStore {
        private var primary: ResourceDownloadProxy = initialPrimary
        private var active: ResourceDownloadProxy? = initialActive
        private var reason: String? = null

        override fun getPrimary(): ResourceDownloadProxy = primary
        override suspend fun setPrimary(proxy: ResourceDownloadProxy) {
            primary = proxy
        }

        override fun getActive(): ResourceDownloadProxy? = active
        override suspend fun setActive(proxy: ResourceDownloadProxy?) {
            active = proxy
        }

        override fun getFallbackReason(): String? = reason
        override suspend fun setFallbackReason(reason: String?) {
            this.reason = reason
        }
    }

    @Test
    fun primarySucceedsFast_noSwitchOrProbe() = runBlocking {
        val store = FakeProxyStateStore(ResourceDownloadProxy.ALFAAZ_PLUS)
        val probeCount = AtomicInteger(0)
        val prober = object : ProxyProber {
            override suspend fun probe(url: String, timeoutMs: Long): Long {
                probeCount.incrementAndGet()
                return 10L
            }
        }
        val engine = SmartProxyEngine(store, prober, slowThresholdMs = 500L, log = {})

        val result = engine.executeText("https://gh-proxy.alfaazplus.com/AlfaazPlus/QuranApp/master/a.json") { url ->
            assertTrue(url.startsWith(ApiConfig.GH_PROXY_BASE_URL))
            "ok"
        }

        assertEquals("ok", result)
        assertEquals(0, probeCount.get())
        assertNull(store.getFallbackReason())
    }

    @Test
    fun primaryFails_switchesToFastestReachableAndPersists() = runBlocking {
        val store = FakeProxyStateStore(ResourceDownloadProxy.ALFAAZ_PLUS)
        val prober = object : ProxyProber {
            override suspend fun probe(url: String, timeoutMs: Long): Long {
                return when {
                    url.startsWith(ApiConfig.JS_DELIVR_BASE_URL) -> {
                        delay(15L)
                        15L
                    }
                    url.startsWith(ApiConfig.GH_RAW_BASE_URL) -> {
                        delay(80L)
                        80L
                    }
                    else -> throw ProxyHttpException(502)
                }
            }
        }
        val engine = SmartProxyEngine(store, prober, slowThresholdMs = 500L, log = {})

        val result = engine.executeText("https://gh-proxy.alfaazplus.com/AlfaazPlus/QuranApp/master/a.json") { url ->
            if (url.startsWith(ApiConfig.GH_PROXY_BASE_URL)) {
                throw ProxyHttpException(502)
            }
            "from:$url"
        }

        assertTrue(result.startsWith("from:${ApiConfig.JS_DELIVR_BASE_URL}"))
        assertEquals(ResourceDownloadProxy.JSDELIVR, store.getActive())
        assertTrue(store.getFallbackReason()?.contains("HTTP 502") == true)

        // Simulate app restart with persisted store
        val restartedEngine = SmartProxyEngine(store, prober, slowThresholdMs = 500L, log = {})
        assertEquals(ResourceDownloadProxy.JSDELIVR, restartedEngine.getEffectiveConcreteProxy())
    }

    @Test
    fun primarySlow_hedgesAndSwitchesToFasterMirror() = runBlocking {
        val store = FakeProxyStateStore(ResourceDownloadProxy.ALFAAZ_PLUS)
        val prober = object : ProxyProber {
            override suspend fun probe(url: String, timeoutMs: Long): Long {
                return if (url.startsWith(ApiConfig.JS_DELIVR_BASE_URL)) {
                    delay(10L)
                    10L
                } else {
                    delay(200L)
                    200L
                }
            }
        }
        val engine = SmartProxyEngine(store, prober, slowThresholdMs = 60L, log = {})

        val result = engine.executeText("https://gh-proxy.alfaazplus.com/AlfaazPlus/QuranApp/master/a.json") { url ->
            if (url.startsWith(ApiConfig.GH_PROXY_BASE_URL)) {
                delay(500L)
                "slow"
            } else {
                "fast:$url"
            }
        }

        assertTrue(result.startsWith("fast:${ApiConfig.JS_DELIVR_BASE_URL}"))
        assertEquals(ResourceDownloadProxy.JSDELIVR, store.getActive())
    }

    @Test
    fun concurrentFailures_coalesceIntoSingleProbeRound() = runBlocking {
        val store = FakeProxyStateStore(ResourceDownloadProxy.ALFAAZ_PLUS)
        val probeCalls = AtomicInteger(0)
        val prober = object : ProxyProber {
            override suspend fun probe(url: String, timeoutMs: Long): Long {
                probeCalls.incrementAndGet()
                delay(30L)
                return if (url.startsWith(ApiConfig.GH_RAW_BASE_URL)) 20L else 100L
            }
        }
        val engine = SmartProxyEngine(store, prober, slowThresholdMs = 500L, log = {})

        val results = (1..10).map { idx ->
            async {
                engine.executeText("https://gh-proxy.alfaazplus.com/AlfaazPlus/QuranApp/master/$idx.json") { url ->
                    if (url.startsWith(ApiConfig.GH_PROXY_BASE_URL)) {
                        throw ProxyHttpException(503)
                    }
                    "ok-$idx"
                }
            }
        }.awaitAll()

        assertEquals(10, results.size)
        assertEquals(ResourceDownloadProxy.GITHUB, store.getActive())
        // Only 1 round of probes for the 2 remaining proxies (not 10x2 = 20)
        assertTrue("Expected <= 2 probe calls, got ${probeCalls.get()}", probeCalls.get() <= 2)
    }

    @Test
    fun autoMode_picksAndPersistsFastestMirror() = runBlocking {
        val store = FakeProxyStateStore(ResourceDownloadProxy.AUTO, initialActive = null)
        val prober = object : ProxyProber {
            override suspend fun probe(url: String, timeoutMs: Long): Long {
                return when {
                    url.startsWith(ApiConfig.JS_DELIVR_BASE_URL) -> {
                        delay(10L)
                        10L
                    }
                    url.startsWith(ApiConfig.GH_PROXY_BASE_URL) -> {
                        delay(80L)
                        80L
                    }
                    else -> {
                        delay(120L)
                        120L
                    }
                }
            }
        }
        val engine = SmartProxyEngine(store, prober, log = {})

        val result = engine.executeText("https://gh-proxy.alfaazplus.com/AlfaazPlus/QuranApp/master/a.json") { url ->
            url
        }

        assertTrue(result.startsWith(ApiConfig.JS_DELIVR_BASE_URL))
        assertEquals(ResourceDownloadProxy.JSDELIVR, store.getActive())
        assertNull(store.getFallbackReason())
    }

    @Test
    fun nonMirrorUrl_bypassesProxySwitching() = runBlocking {
        val store = FakeProxyStateStore(ResourceDownloadProxy.ALFAAZ_PLUS)
        val prober = object : ProxyProber {
            override suspend fun probe(url: String, timeoutMs: Long): Long = 10L
        }
        val engine = SmartProxyEngine(store, prober, log = {})

        val directUrl = "https://api.alfaazplus.com/quran/tafsirs"
        val result = engine.executeText(directUrl) { url -> url }
        assertEquals(directUrl, result)
    }

    @Test
    fun httpNotFound_doesNotSwitchProxy() = runBlocking {
        val store = FakeProxyStateStore(ResourceDownloadProxy.ALFAAZ_PLUS)
        val probeCount = AtomicInteger(0)
        val prober = object : ProxyProber {
            override suspend fun probe(url: String, timeoutMs: Long): Long {
                probeCount.incrementAndGet()
                return 10L
            }
        }
        val engine = SmartProxyEngine(store, prober, log = {})

        var thrown: HttpNotFoundException? = null
        try {
            engine.executeStream("ghraw://AlfaazPlus/QuranApp/master/missing.json") {
                throw HttpNotFoundException()
            }
        } catch (e: HttpNotFoundException) {
            thrown = e
        }

        assertNotNull(thrown)
        assertEquals(0, probeCount.get())
    }

    @Test
    fun userSelectionDuringSlowSwitch_doesNotGetOverwritten() = runBlocking {
        val store = FakeProxyStateStore(ResourceDownloadProxy.ALFAAZ_PLUS)
        val prober = object : ProxyProber {
            override suspend fun probe(url: String, timeoutMs: Long): Long {
                delay(120L)
                return 120L
            }
        }
        val engine = SmartProxyEngine(store, prober, slowThresholdMs = 30L, log = {})

        val requestJob = async {
            engine.executeText("https://gh-proxy.alfaazplus.com/AlfaazPlus/QuranApp/master/a.json") { url ->
                delay(200L)
                "from:$url"
            }
        }

        // Let slowThresholdMs elapse so probe starts, then user manually selects GITHUB
        delay(50L)
        engine.selectPrimary(ResourceDownloadProxy.GITHUB)
        requestJob.await()

        assertEquals(ResourceDownloadProxy.GITHUB, store.getPrimary())
        assertEquals(ResourceDownloadProxy.GITHUB, store.getActive())
        assertNull(store.getFallbackReason())
    }

    @Test
    fun ghrawUrl_formatsAtBranchForJsDelivrAndNormalizesBack() {
        val ghraw = "ghraw://AlfaazPlus/QuranAppInventory/master/audio_timings/abdul_basit.json.gz"
        val target = SmartProxyEngine.parseMirrorTarget(ghraw)!!

        val jsDelivrUrl = SmartProxyEngine.resolveUrl(target, ResourceDownloadProxy.JSDELIVR)
        assertEquals(
            "https://cdn.jsdelivr.net/gh/AlfaazPlus/QuranAppInventory@master/audio_timings/abdul_basit.json.gz",
            jsDelivrUrl,
        )

        val parsedBack = SmartProxyEngine.parseMirrorTarget(jsDelivrUrl)!!
        val githubUrl = SmartProxyEngine.resolveUrl(parsedBack, ResourceDownloadProxy.GITHUB)
        assertEquals(
            "https://raw.githubusercontent.com/AlfaazPlus/QuranAppInventory/master/audio_timings/abdul_basit.json.gz",
            githubUrl,
        )
    }
}
