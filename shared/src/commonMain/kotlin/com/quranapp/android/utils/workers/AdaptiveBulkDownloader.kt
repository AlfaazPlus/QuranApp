package com.quranapp.android.utils.workers

import com.quranapp.android.utils.mediaplayer.RecitationDownloadHttpException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import kotlin.math.min
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

internal data class BulkDownloadSummary(
    val total: Int,
    val succeeded: Int,
    val permanentFailures: Int,
    val retryableFailures: Int,
    val cancelled: Boolean,
) {
    val completedCount: Int
        get() = succeeded + permanentFailures + retryableFailures

    val hasRetryableFailures: Boolean
        get() = retryableFailures > 0
}

internal enum class ItemFailureKind {
    /** Non-retryable (e.g. 404). Does not throttle other downloads. */
    PERMANENT,

    /** Transient network/server failure (e.g. IOException, 5xx, 408). */
    TRANSIENT,

    /** Server rate-limit or overload (429, 503). Triggers shared cooldown. */
    RATE_LIMITED,
}

internal class AdaptiveBulkDownloader(
    private val minConcurrency: Int = 1,
    private val initialConcurrency: Int = 2,
    private val maxConcurrency: Int = 3,
    private val rampUpSuccessThreshold: Int = 4,
    private val minRequestIntervalMs: Long = 120L,
    private val maxRetriesPerItem: Int = 2,
    private val baseRetryDelayMs: Long = 1_500L,
    private val baseRateLimitCooldownMs: Long = 4_000L,
    private val maxCooldownMs: Long = 60_000L,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val delayFn: suspend (Long) -> Unit = { delay(it.milliseconds) },
    private val jitterFn: (Long) -> Long = { maxJitter ->
        if (maxJitter <= 0L) 0L else Random.nextLong(0L, maxJitter + 1L)
    },
) {
    private data class QueuedItem<T>(
        val value: T,
        val attempt: Int = 0,
        val readyAtMs: Long = 0L,
    )

    private data class PoolSignal(
        val version: Long = 0L,
        val finished: Boolean = false,
    )

    suspend fun <T> run(
        items: List<T>,
        isCancelled: () -> Boolean = { false },
        onItemCompleted: suspend (completedCount: Int, total: Int) -> Unit = { _, _ -> },
        onItemError: (T, Throwable) -> Unit = { _, _ -> },
        downloadItem: suspend (T) -> Unit,
    ): BulkDownloadSummary {
        if (items.isEmpty()) {
            return BulkDownloadSummary(
                total = 0,
                succeeded = 0,
                permanentFailures = 0,
                retryableFailures = 0,
                cancelled = isCancelled(),
            )
        }

        val total = items.size
        val mutex = Mutex()
        val queue = ArrayDeque<QueuedItem<T>>(total)
        for (item in items) {
            queue.addLast(QueuedItem(item))
        }

        val signal = MutableStateFlow(PoolSignal())
        var version = 0L
        var inFlight = 0
        var limit = initialConcurrency.coerceIn(minConcurrency, maxConcurrency)
        var consecutiveSuccesses = 0
        var rateLimitStreak = 0
        var cooldownUntilMs = 0L
        var nextRequestAtMs = 0L
        var succeeded = 0
        var permanentFailures = 0
        var retryableFailures = 0
        var finished = false
        var cancelled = false

        fun emitSignalLocked() {
            version++
            signal.value = PoolSignal(version = version, finished = finished)
        }

        suspend fun markCancelled() {
            mutex.withLock {
                cancelled = true
                finished = true
                emitSignalLocked()
            }
        }

        suspend fun acquireItem(workerIndex: Int): QueuedItem<T>? {
            while (true) {
                currentCoroutineContext().ensureActive()
                if (isCancelled()) {
                    markCancelled()
                    return null
                }

                var item: QueuedItem<T>? = null
                var delayMs = 0L
                var waitVersion = -1L

                mutex.withLock {
                    if (finished) return null
                    if (isCancelled()) {
                        cancelled = true
                        finished = true
                        emitSignalLocked()
                        return null
                    }
                    if (queue.isEmpty() && inFlight == 0) {
                        finished = true
                        emitSignalLocked()
                        return null
                    }

                    if (workerIndex >= limit || queue.isEmpty()) {
                        waitVersion = version
                    } else {
                        val now = nowMs()
                        val earliest = maxOf(
                            cooldownUntilMs,
                            nextRequestAtMs,
                            queue.first().readyAtMs,
                        )
                        if (now < earliest) {
                            delayMs = earliest - now
                        } else {
                            item = queue.removeFirst()
                            inFlight++
                            nextRequestAtMs = now + minRequestIntervalMs
                        }
                    }
                }

                if (item != null) return item

                if (delayMs > 0L) {
                    delayFn(delayMs)
                } else if (waitVersion >= 0L) {
                    signal.first { it.finished || it.version > waitVersion }
                }
            }
        }

        suspend fun onSuccess(): Int {
            return mutex.withLock {
                inFlight--
                succeeded++
                rateLimitStreak = 0
                consecutiveSuccesses++

                if (limit < maxConcurrency && consecutiveSuccesses >= rampUpSuccessThreshold) {
                    limit++
                    consecutiveSuccesses = 0
                }

                if (queue.isEmpty() && inFlight == 0) {
                    finished = true
                }
                emitSignalLocked()
                succeeded + permanentFailures + retryableFailures
            }
        }

        suspend fun onFailure(queued: QueuedItem<T>, error: Throwable): Int? {
            val classification = classifyError(error)
            val retryAfterMs = (error as? RecitationDownloadHttpException)?.retryAfterMs

            return mutex.withLock {
                inFlight--
                val now = nowMs()

                when (classification) {
                    ItemFailureKind.PERMANENT -> {
                        permanentFailures++
                        if (queue.isEmpty() && inFlight == 0) {
                            finished = true
                        }
                        emitSignalLocked()
                        succeeded + permanentFailures + retryableFailures
                    }

                    ItemFailureKind.RATE_LIMITED -> {
                        consecutiveSuccesses = 0
                        rateLimitStreak++
                        limit = minConcurrency

                        val expBackoff = safeShift(baseRateLimitCooldownMs, rateLimitStreak - 1)
                        val rawCooldown = retryAfterMs ?: expBackoff
                        val cooldown = (rawCooldown + jitterFn(1_000L))
                            .coerceIn(1_000L, maxCooldownMs)
                        cooldownUntilMs = maxOf(cooldownUntilMs, now + cooldown)

                        if (queued.attempt < maxRetriesPerItem) {
                            queue.addLast(
                                queued.copy(
                                    attempt = queued.attempt + 1,
                                    readyAtMs = cooldownUntilMs,
                                ),
                            )
                            emitSignalLocked()
                            null
                        } else {
                            retryableFailures++
                            if (queue.isEmpty() && inFlight == 0) {
                                finished = true
                            }
                            emitSignalLocked()
                            succeeded + permanentFailures + retryableFailures
                        }
                    }

                    ItemFailureKind.TRANSIENT -> {
                        consecutiveSuccesses = 0
                        if (limit > minConcurrency) {
                            limit--
                        }

                        if (queued.attempt < maxRetriesPerItem) {
                            val backoff = safeShift(baseRetryDelayMs, queued.attempt)
                            val readyAt = now + (backoff + jitterFn(500L))
                                .coerceAtMost(maxCooldownMs)
                            queue.addLast(
                                queued.copy(
                                    attempt = queued.attempt + 1,
                                    readyAtMs = readyAt,
                                ),
                            )
                            emitSignalLocked()
                            null
                        } else {
                            retryableFailures++
                            if (queue.isEmpty() && inFlight == 0) {
                                finished = true
                            }
                            emitSignalLocked()
                            succeeded + permanentFailures + retryableFailures
                        }
                    }
                }
            }
        }

        val workerCount = min(maxConcurrency, total).coerceAtLeast(1)

        coroutineScope {
            repeat(workerCount) { workerIndex ->
                launch {
                    while (true) {
                        val queued = acquireItem(workerIndex) ?: break
                        try {
                            downloadItem(queued.value)
                            val done = onSuccess()
                            onItemCompleted(done, total)
                        } catch (e: CancellationException) {
                            markCancelled()
                            throw e
                        } catch (e: Throwable) {
                            onItemError(queued.value, e)
                            val done = onFailure(queued, e)
                            if (done != null) {
                                onItemCompleted(done, total)
                            }
                        }
                    }
                }
            }
        }

        return BulkDownloadSummary(
            total = total,
            succeeded = succeeded,
            permanentFailures = permanentFailures,
            retryableFailures = retryableFailures,
            cancelled = cancelled || isCancelled(),
        )
    }

    private fun classifyError(error: Throwable): ItemFailureKind {
        return when (error) {
            is RecitationDownloadHttpException -> when {
                error.isRateLimited -> ItemFailureKind.RATE_LIMITED
                error.isRetryable -> ItemFailureKind.TRANSIENT
                else -> ItemFailureKind.PERMANENT
            }

            is IOException -> ItemFailureKind.TRANSIENT
            else -> ItemFailureKind.TRANSIENT
        }
    }

    private fun safeShift(base: Long, shift: Int): Long {
        if (shift <= 0) return base
        val clamped = shift.coerceAtMost(10)
        return (base shl clamped).coerceAtMost(maxCooldownMs)
    }
}
