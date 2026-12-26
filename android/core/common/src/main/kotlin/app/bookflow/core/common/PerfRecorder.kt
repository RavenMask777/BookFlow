package app.bookflow.core.common

import kotlin.math.ceil

data class FrameLatencySnapshot(
    val sampleCount: Int,
    val jankFramesOver16Ms: Int,
    val jankFramesOverFrameBudget: Int,
    val p50FrameMs: Double,
    val p90FrameMs: Double,
    val p99FrameMs: Double,
    val maxFrameMs: Double,
    val lastPageTurnTouchToVisibleMs: Double?,
    val lastMeasureMs: Double?,
    val activeRefreshRateHz: Float,
    val blockedRemoteCount: Int,
    val lastChapterPrepareMs: Double? = null,
    val lastChapterSanitizeMs: Double? = null,
    val lastChapterInjectMs: Double? = null,
    val lastChapterCacheHit: Boolean? = null,
    val lastLayoutCacheHit: Boolean? = null,
    val lastCaptureMs: Double? = null
)

/**
 * Lock-protected bounded ring-buffer instrumentation for Phase 1/2 benchmarks
 * (60 Hz / 90 Hz Redmi Note 10T 5G validation). Records frame timings and page-turn
 * touch-to-visible latency without touching book text.
 */
class PerfRecorder(private val capacity: Int = 4096) {
    private val lock = Any()
    private val frameTimesMs = DoubleArray(capacity)
    private var frameCount = 0
    private var frameCursor = 0

    private val pageTurnTimesMs = DoubleArray(capacity)
    private var turnCount = 0
    private var turnCursor = 0

    private var refreshRateHz: Float = 60f
    private var lastTouchDownNs: Long = 0L
    private var lastPageTurnMs: Double? = null
    private var lastMeasureMs: Double? = null
    private var lastChapterPrepareMs: Double? = null
    private var lastChapterSanitizeMs: Double? = null
    private var lastChapterInjectMs: Double? = null
    private var lastChapterCacheHit: Boolean? = null
    private var lastLayoutCacheHit: Boolean? = null
    private var lastCaptureMs: Double? = null
    private var blockedRemoteCount: Int = 0
    @Volatile
    var revision: Long = 0L
        private set

    fun updateRefreshRate(hz: Float) {
        synchronized(lock) {
            if (hz > 1f && refreshRateHz != hz) {
                refreshRateHz = hz
                revision += 1
            }
        }
    }

    fun markTouchDown(nowNs: Long = System.nanoTime()) {
        synchronized(lock) {
            lastTouchDownNs = nowNs
        }
    }

    fun markPageTurnVisible(nowNs: Long = System.nanoTime()) {
        synchronized(lock) {
            if (lastTouchDownNs > 0L && nowNs >= lastTouchDownNs) {
                val ms = (nowNs - lastTouchDownNs) / 1_000_000.0
                lastPageTurnMs = ms
                pageTurnTimesMs[turnCursor] = ms
                turnCursor = (turnCursor + 1) % capacity
                if (turnCount < capacity) turnCount += 1
                lastTouchDownNs = 0L
                revision += 1
            }
        }
    }

    fun recordFrameDurationMs(durationMs: Double) {
        if (!durationMs.isFinite() || durationMs < 0.0) return
        synchronized(lock) {
            frameTimesMs[frameCursor] = durationMs
            frameCursor = (frameCursor + 1) % capacity
            if (frameCount < capacity) frameCount += 1
            revision += 1
        }
    }

    fun recordLayoutMeasureMs(ms: Double) {
        if (!ms.isFinite() || ms < 0.0) return
        synchronized(lock) {
            lastMeasureMs = ms
            revision += 1
        }
    }

    fun recordLayoutCacheHit(hit: Boolean) {
        synchronized(lock) {
            lastLayoutCacheHit = hit
            revision += 1
        }
    }

    fun recordCaptureMs(ms: Double) {
        if (!ms.isFinite() || ms < 0.0) return
        synchronized(lock) {
            lastCaptureMs = ms
            revision += 1
        }
    }

    fun recordChapterPrepare(
        totalMs: Double,
        sanitizeMs: Double,
        injectMs: Double,
        cacheHit: Boolean
    ) {
        if (!totalMs.isFinite() || totalMs < 0.0) return
        synchronized(lock) {
            lastChapterPrepareMs = totalMs
            lastChapterSanitizeMs = sanitizeMs.takeIf { it.isFinite() && it >= 0.0 }
            lastChapterInjectMs = injectMs.takeIf { it.isFinite() && it >= 0.0 }
            lastChapterCacheHit = cacheHit
            revision += 1
        }
    }

    fun incrementBlockedRemote() {
        synchronized(lock) {
            blockedRemoteCount += 1
            revision += 1
        }
    }

    fun reset() {
        synchronized(lock) {
            frameCount = 0
            frameCursor = 0
            turnCount = 0
            turnCursor = 0
            lastTouchDownNs = 0L
            lastPageTurnMs = null
            lastMeasureMs = null
            lastChapterPrepareMs = null
            lastChapterSanitizeMs = null
            lastChapterInjectMs = null
            lastChapterCacheHit = null
            lastLayoutCacheHit = null
            lastCaptureMs = null
            revision += 1
        }
    }

    fun snapshot(): FrameLatencySnapshot = synchronized(lock) {
        if (frameCount == 0) {
            return FrameLatencySnapshot(
                sampleCount = 0,
                jankFramesOver16Ms = 0,
                jankFramesOverFrameBudget = 0,
                p50FrameMs = 0.0,
                p90FrameMs = 0.0,
                p99FrameMs = 0.0,
                maxFrameMs = 0.0,
                lastPageTurnTouchToVisibleMs = lastPageTurnMs,
                lastMeasureMs = lastMeasureMs,
                activeRefreshRateHz = refreshRateHz,
                blockedRemoteCount = blockedRemoteCount,
                lastChapterPrepareMs = lastChapterPrepareMs,
                lastChapterSanitizeMs = lastChapterSanitizeMs,
                lastChapterInjectMs = lastChapterInjectMs,
                lastChapterCacheHit = lastChapterCacheHit,
                lastLayoutCacheHit = lastLayoutCacheHit,
                lastCaptureMs = lastCaptureMs
            )
        }
        val slice = frameTimesMs.copyOf(frameCount)
        slice.sort()
        val budgetMs = 1000.0 / refreshRateHz.coerceAtLeast(30f)
        var over16 = 0
        var overBudget = 0
        val budgetThreshold = budgetMs + 0.5
        for (v in slice) {
            if (v > 16.67) over16 += 1
            if (v > budgetThreshold) overBudget += 1
        }
        return FrameLatencySnapshot(
            sampleCount = frameCount,
            jankFramesOver16Ms = over16,
            jankFramesOverFrameBudget = overBudget,
            p50FrameMs = percentile(slice, 0.50),
            p90FrameMs = percentile(slice, 0.90),
            p99FrameMs = percentile(slice, 0.99),
            maxFrameMs = slice.last(),
            lastPageTurnTouchToVisibleMs = lastPageTurnMs,
            lastMeasureMs = lastMeasureMs,
            activeRefreshRateHz = refreshRateHz,
            blockedRemoteCount = blockedRemoteCount,
            lastChapterPrepareMs = lastChapterPrepareMs,
            lastChapterSanitizeMs = lastChapterSanitizeMs,
            lastChapterInjectMs = lastChapterInjectMs,
            lastChapterCacheHit = lastChapterCacheHit,
            lastLayoutCacheHit = lastLayoutCacheHit,
            lastCaptureMs = lastCaptureMs
        )
    }

    fun pageTurnPercentiles(): Triple<Double, Double, Double> = synchronized(lock) {
        if (turnCount == 0) return Triple(0.0, 0.0, 0.0)
        val sorted = pageTurnTimesMs.copyOf(turnCount)
        sorted.sort()
        Triple(percentile(sorted, 0.50), percentile(sorted, 0.90), percentile(sorted, 0.99))
    }

    private fun percentile(sorted: DoubleArray, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val idx = (ceil(sorted.size * p).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[idx]
    }
}
