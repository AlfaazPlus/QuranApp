package com.quranapp.android.utils.workers

import com.quranapp.android.utils.mediaplayer.RecitationDownloadHttpException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class AdaptiveBulkDownloaderTest {

    @Test
    fun `empty list returns empty summary`() = runBlocking {
        val downloader = AdaptiveBulkDownloader(
            minRequestIntervalMs = 0L,
            jitterFn = { 0L },
        )

        val summary = downloader.run(emptyList<Int>()) { }

        assertEquals(0, summary.total)
        assertEquals(0, summary.succeeded)
        assertEquals(0, summary.permanentFailures)
        assertEquals(0, summary.retryableFailures)
        assertFalse(summary.cancelled)
    }

    @Test
    fun `bounds concurrency and ramps up from initial to max on consecutive successes`() = runBlocking {
        val downloader = AdaptiveBulkDownloader(
            minConcurrency = 1,
            initialConcurrency = 2,
            maxConcurrency = 3,
            rampUpSuccessThreshold = 4,
            minRequestIntervalMs = 0L,
            jitterFn = { 0L },
        )

        val active = AtomicInteger(0)
        val peakActive = AtomicInteger(0)
        val items = (1..15).toList()

        val summary = downloader.run(items) {
            val current = active.incrementAndGet()
            peakActive.updateAndGet { prev -> maxOf(prev, current) }
            delay(25L)
            active.decrementAndGet()
        }

        assertEquals(15, summary.succeeded)
        assertEquals(0, summary.permanentFailures)
        assertEquals(0, summary.retryableFailures)
        assertFalse(summary.cancelled)
        assertTrue("Expected peak concurrency <= 3, was ${peakActive.get()}", peakActive.get() <= 3)
        assertTrue("Expected peak concurrency >= 2, was ${peakActive.get()}", peakActive.get() >= 2)
    }

    @Test
    fun `rate limit drops concurrency to min, triggers shared cooldown, and retries`() = runBlocking {
        val clock = AtomicLong(1_000L)
        val recordedDelays = mutableListOf<Long>()
        val downloader = AdaptiveBulkDownloader(
            minConcurrency = 1,
            initialConcurrency = 2,
            maxConcurrency = 3,
            rampUpSuccessThreshold = 10,
            minRequestIntervalMs = 0L,
            maxRetriesPerItem = 2,
            baseRateLimitCooldownMs = 4_000L,
            nowMs = { clock.get() },
            delayFn = { ms ->
                synchronized(recordedDelays) { recordedDelays.add(ms) }
                clock.addAndGet(ms)
            },
            jitterFn = { 0L },
        )

        val attempts = mutableMapOf<Int, Int>()
        val activeAfterCooldown = AtomicInteger(0)
        val peakAfterCooldown = AtomicInteger(0)
        val rateLimitTriggeredAt = AtomicLong(Long.MAX_VALUE)

        val summary = downloader.run((1..6).toList()) { chapter ->
            val startedAt = clock.get()
            val afterCooldown = startedAt >= rateLimitTriggeredAt.get()
            if (afterCooldown) {
                val current = activeAfterCooldown.incrementAndGet()
                peakAfterCooldown.updateAndGet { prev -> maxOf(prev, current) }
            }

            try {
                val attempt = synchronized(attempts) {
                    val next = (attempts[chapter] ?: 0) + 1
                    attempts[chapter] = next
                    next
                }
                if (chapter == 1 && attempt == 1) {
                    rateLimitTriggeredAt.compareAndSet(Long.MAX_VALUE, clock.get() + 2_000L)
                    throw RecitationDownloadHttpException(statusCode = 429, retryAfterMs = 2_000L)
                }
                delay(5L)
            } finally {
                if (afterCooldown) {
                    activeAfterCooldown.decrementAndGet()
                }
            }
        }

        assertEquals(6, summary.succeeded)
        assertEquals(0, summary.retryableFailures)
        assertTrue(
            "Expected shared cooldown delay >= 2000ms, got $recordedDelays",
            recordedDelays.any { it >= 2_000L },
        )
        assertEquals(
            "Expected concurrency to drop to 1 after rate limit",
            1,
            peakAfterCooldown.get(),
        )
    }

    @Test
    fun `permanent 404 failure is not retried and does not block other items`() = runBlocking {
        val downloader = AdaptiveBulkDownloader(
            minRequestIntervalMs = 0L,
            maxRetriesPerItem = 2,
            jitterFn = { 0L },
        )

        val attempts = AtomicInteger(0)
        val summary = downloader.run(listOf(1, 2, 3)) { chapter ->
            if (chapter == 2) {
                attempts.incrementAndGet()
                throw RecitationDownloadHttpException(statusCode = 404)
            }
        }

        assertEquals(2, summary.succeeded)
        assertEquals(1, summary.permanentFailures)
        assertEquals(0, summary.retryableFailures)
        assertFalse(summary.hasRetryableFailures)
        assertEquals(1, attempts.get())
    }

    @Test
    fun `exhausted transient retries are reported as retryable failures`() = runBlocking {
        val clock = AtomicLong(0L)
        val downloader = AdaptiveBulkDownloader(
            minRequestIntervalMs = 0L,
            maxRetriesPerItem = 2,
            baseRetryDelayMs = 100L,
            nowMs = { clock.get() },
            delayFn = { clock.addAndGet(it) },
            jitterFn = { 0L },
        )

        val attempts = AtomicInteger(0)
        val summary = downloader.run(listOf(1)) {
            attempts.incrementAndGet()
            throw RecitationDownloadHttpException(statusCode = 500)
        }

        assertEquals(0, summary.succeeded)
        assertEquals(0, summary.permanentFailures)
        assertEquals(1, summary.retryableFailures)
        assertTrue(summary.hasRetryableFailures)
        assertEquals(3, attempts.get())
    }

    @Test
    fun `cancellation stops remaining items`() = runBlocking {
        val cancelled = AtomicBoolean(false)
        val processed = AtomicInteger(0)
        val downloader = AdaptiveBulkDownloader(
            minConcurrency = 1,
            initialConcurrency = 1,
            maxConcurrency = 1,
            minRequestIntervalMs = 0L,
            jitterFn = { 0L },
        )

        val summary = downloader.run(
            items = (1..20).toList(),
            isCancelled = { cancelled.get() },
        ) { chapter ->
            processed.incrementAndGet()
            if (chapter == 2) {
                cancelled.set(true)
            }
        }

        assertTrue(summary.cancelled)
        assertTrue("Expected early stop, processed=${processed.get()}", processed.get() < 20)
    }
}
