package app.bookflow.core.common

import kotlin.math.ceil

enum class CapturePath(val wireId: String) {
    PIXEL_COPY("pixel_copy"),
    SOFTWARE("software")
}

data class CaptureLatencyStats(
    val sampleCount: Int = 0,
    val p50Ms: Double = 0.0,
    val p90Ms: Double = 0.0,
    val p99Ms: Double = 0.0,
    val maxMs: Double = 0.0,
    val pixelCopyCount: Int = 0,
    val softwareFallbackCount: Int = 0,
    val lastCapturePath: String? = null
)

data class FrameBreakdownStats(
    val mainThreadP50Ms: Double = 0.0,
    val mainThreadP99Ms: Double = 0.0,
    val syncP50Ms: Double = 0.0,
    val syncP99Ms: Double = 0.0,
    val commandIssueP50Ms: Double = 0.0,
    val commandIssueP99Ms: Double = 0.0,
    val unknownDelayP50Ms: Double = 0.0,
    val unknownDelayP99Ms: Double = 0.0,
    val firstDrawCount: Int = 0
)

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
    val lastCaptureMs: Double? = null,
    val minRefreshRateHz: Float = activeRefreshRateHz,
    val medianRefreshRateHz: Float = activeRefreshRateHz,
    val maxRefreshRateHz: Float = activeRefreshRateHz,
    val steadyStateSampleCount: Int = 0,
    val steadyStateP50Ms: Double = 0.0,
    val steadyStateP99Ms: Double = 0.0,
    val steadyStateMaxMs: Double = 0.0,
    val captureStats: CaptureLatencyStats = CaptureLatencyStats(),
    val frameBreakdown: FrameBreakdownStats = FrameBreakdownStats(),
    val lastColdChapterPrepareMs: Double? = null,
    val lastWarmChapterPrepareMs: Double? = null
)

/**
 * Lock-protected bounded ring-buffer instrumentation for Phase 1/2 benchmarks
 * (30/50/60/90/120 Hz adaptive-sync validation). Records frame timings, per-frame
 * vsync budget jank, pipeline stage breakdown, capture stalls, and page-turn
 * touch-to-visible latency without touching book text.
 */
class PerfRecorder(private val capacity: Int = 4096) {
    private val lock = Any()
    private val frameTimesMs = DoubleArray(capacity)
    private val frameRefreshRatesHz = FloatArray(capacity)
    private val frameMainThreadMs = DoubleArray(capacity)
    private val frameSyncMs = DoubleArray(capacity)
    private val frameCommandIssueMs = DoubleArray(capacity)
    private val frameUnknownDelayMs = DoubleArray(capacity)
    private val frameIsCapture = BooleanArray(capacity)
    private var frameCount = 0
    private var frameCursor = 0
    private var firstDrawCount = 0

    private val pageTurnTimesMs = DoubleArray(capacity)
    private var turnCount = 0
    private var turnCursor = 0

    private val captureCapacity = capacity.coerceAtMost(512).coerceAtLeast(16)
    private val captureTimesMs = DoubleArray(captureCapacity)
    private var captureCount = 0
    private var captureCursor = 0

    // Small ring of recent software-capture wall-time windows (System.nanoTime()) to
    // separate capture-frame stalls from steady-state animation frames cleanly.
    private val captureWindowStartNs = LongArray(16)
    private val captureWindowEndNs = LongArray(16)
    private var captureWindowCursor = 0
    private var captureWindowCount = 0

    private var refreshRateHz: Float = 60f
    private var lastTouchDownNs: Long = 0L
    private var lastPageTurnMs: Double? = null
    private var lastMeasureMs: Double? = null
    private var lastChapterPrepareMs: Double? = null
    private var lastColdChapterPrepareMs: Double? = null
    private var lastWarmChapterPrepareMs: Double? = null
    private var lastChapterSanitizeMs: Double? = null
    private var lastChapterInjectMs: Double? = null
    private var lastChapterCacheHit: Boolean? = null
    private var lastLayoutCacheHit: Boolean? = null
    private var lastCaptureMs: Double? = null
    private var pixelCopyCount: Int = 0
    private var softwareFallbackCount: Int = 0
    private var lastCapturePath: String? = null
    private var blockedRemoteCount: Int = 0

    @Volatile
    var revision: Long = 0L
        private set

    fun updateRefreshRate(hz: Float) {
        synchronized(lock) {
            if (hz.isFinite() && hz > 1f && refreshRateHz != hz) {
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
        recordFrameMetrics(totalMs = durationMs)
    }

    fun recordFrameMetrics(
        totalMs: Double,
        refreshRateHz: Float = this.refreshRateHz,
        mainThreadMs: Double = 0.0,
        syncMs: Double = 0.0,
        commandIssueMs: Double = 0.0,
        unknownDelayMs: Double = 0.0,
        isFirstDraw: Boolean = false,
        isCaptureFrame: Boolean = false
    ) {
        if (!totalMs.isFinite() || totalMs < 0.0) return
        synchronized(lock) {
            val effectiveHz = if (refreshRateHz.isFinite() && refreshRateHz > 1f) {
                refreshRateHz
            } else {
                this.refreshRateHz
            }
            frameTimesMs[frameCursor] = totalMs
            frameRefreshRatesHz[frameCursor] = effectiveHz
            frameMainThreadMs[frameCursor] = sanitizeNonNegative(mainThreadMs)
            frameSyncMs[frameCursor] = sanitizeNonNegative(syncMs)
            frameCommandIssueMs[frameCursor] = sanitizeNonNegative(commandIssueMs)
            frameUnknownDelayMs[frameCursor] = sanitizeNonNegative(unknownDelayMs)
            frameIsCapture[frameCursor] = isCaptureFrame
            frameCursor = (frameCursor + 1) % capacity
            if (frameCount < capacity) frameCount += 1
            if (isFirstDraw) firstDrawCount += 1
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

    fun recordCaptureMs(ms: Double, startNs: Long = 0L, endNs: Long = 0L, path: CapturePath? = null) {
        if (!ms.isFinite() || ms < 0.0) return
        synchronized(lock) {
            lastCaptureMs = ms
            if (path != null) {
                lastCapturePath = path.wireId
                when (path) {
                    CapturePath.PIXEL_COPY -> pixelCopyCount += 1
                    CapturePath.SOFTWARE -> softwareFallbackCount += 1
                }
            }
            captureTimesMs[captureCursor] = ms
            captureCursor = (captureCursor + 1) % captureCapacity
            if (captureCount < captureCapacity) captureCount += 1
            if (startNs > 0L && endNs >= startNs) {
                captureWindowStartNs[captureWindowCursor] = startNs
                captureWindowEndNs[captureWindowCursor] = endNs
                captureWindowCursor = (captureWindowCursor + 1) % captureWindowStartNs.size
                if (captureWindowCount < captureWindowStartNs.size) captureWindowCount += 1
            }
            revision += 1
        }
    }

    /**
     * Returns true when a FrameMetrics frame interval [frameStartNs, frameEndNs] overlaps a
     * recorded software bitmap capture window.
     */
    fun overlapsCaptureWindow(frameStartNs: Long, frameEndNs: Long): Boolean {
        if (frameStartNs <= 0L || frameEndNs < frameStartNs) return false
        synchronized(lock) {
            for (i in 0 until captureWindowCount) {
                val capStart = captureWindowStartNs[i]
                val capEnd = captureWindowEndNs[i]
                if (capStart <= frameEndNs && capEnd >= frameStartNs) {
                    return true
                }
            }
            return false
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
            if (cacheHit) {
                lastWarmChapterPrepareMs = totalMs
            } else {
                lastColdChapterPrepareMs = totalMs
            }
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

    /**
     * Clears frame, capture, and page-turn timing buffers while preserving the latest
     * style/layout measure and chapter-prepare metrics recorded right before a benchmark run.
     */
    fun resetFrameMetrics() {
        synchronized(lock) {
            frameCount = 0
            frameCursor = 0
            firstDrawCount = 0
            turnCount = 0
            turnCursor = 0
            captureCount = 0
            captureCursor = 0
            captureWindowCount = 0
            captureWindowCursor = 0
            lastTouchDownNs = 0L
            lastPageTurnMs = null
            lastCaptureMs = null
            pixelCopyCount = 0
            softwareFallbackCount = 0
            lastCapturePath = null
            revision += 1
        }
    }

    fun reset() {
        synchronized(lock) {
            frameCount = 0
            frameCursor = 0
            firstDrawCount = 0
            turnCount = 0
            turnCursor = 0
            captureCount = 0
            captureCursor = 0
            captureWindowCount = 0
            captureWindowCursor = 0
            lastTouchDownNs = 0L
            lastPageTurnMs = null
            lastMeasureMs = null
            lastChapterPrepareMs = null
            lastColdChapterPrepareMs = null
            lastWarmChapterPrepareMs = null
            lastChapterSanitizeMs = null
            lastChapterInjectMs = null
            lastChapterCacheHit = null
            lastLayoutCacheHit = null
            lastCaptureMs = null
            pixelCopyCount = 0
            softwareFallbackCount = 0
            lastCapturePath = null
            revision += 1
        }
    }

    fun snapshot(): FrameLatencySnapshot = synchronized(lock) {
        val captureStats = buildCaptureStatsLocked()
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
                lastCaptureMs = lastCaptureMs,
                captureStats = captureStats,
                lastColdChapterPrepareMs = lastColdChapterPrepareMs,
                lastWarmChapterPrepareMs = lastWarmChapterPrepareMs
            )
        }
        val slice = frameTimesMs.copyOf(frameCount)
        slice.sort()
        val hzSlice = frameRefreshRatesHz.copyOf(frameCount)
        var over16 = 0
        var overBudget = 0
        var steadyCount = 0
        val steadyBuf = DoubleArray(frameCount)
        for (i in 0 until frameCount) {
            val v = frameTimesMs[i]
            val frameHz = hzSlice[i].coerceAtLeast(30f)
            val budgetThreshold = (1000.0 / frameHz) + 0.5
            if (v > 16.67) over16 += 1
            if (v > budgetThreshold) overBudget += 1
            if (!frameIsCapture[i]) {
                steadyBuf[steadyCount] = v
                steadyCount += 1
            }
        }
        hzSlice.sort()
        val minHz = hzSlice.first()
        val medianHz = hzSlice[((hzSlice.size - 1) / 2).coerceIn(0, hzSlice.lastIndex)]
        val maxHz = hzSlice.last()

        val steadySlice = if (steadyCount > 0) steadyBuf.copyOf(steadyCount).also { it.sort() } else DoubleArray(0)
        val mainSlice = frameMainThreadMs.copyOf(frameCount).also { it.sort() }
        val syncSlice = frameSyncMs.copyOf(frameCount).also { it.sort() }
        val cmdSlice = frameCommandIssueMs.copyOf(frameCount).also { it.sort() }
        val unkSlice = frameUnknownDelayMs.copyOf(frameCount).also { it.sort() }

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
            lastCaptureMs = lastCaptureMs,
            minRefreshRateHz = minHz,
            medianRefreshRateHz = medianHz,
            maxRefreshRateHz = maxHz,
            steadyStateSampleCount = steadyCount,
            steadyStateP50Ms = percentile(steadySlice, 0.50),
            steadyStateP99Ms = percentile(steadySlice, 0.99),
            steadyStateMaxMs = steadySlice.lastOrNull() ?: 0.0,
            captureStats = captureStats,
            frameBreakdown = FrameBreakdownStats(
                mainThreadP50Ms = percentile(mainSlice, 0.50),
                mainThreadP99Ms = percentile(mainSlice, 0.99),
                syncP50Ms = percentile(syncSlice, 0.50),
                syncP99Ms = percentile(syncSlice, 0.99),
                commandIssueP50Ms = percentile(cmdSlice, 0.50),
                commandIssueP99Ms = percentile(cmdSlice, 0.99),
                unknownDelayP50Ms = percentile(unkSlice, 0.50),
                unknownDelayP99Ms = percentile(unkSlice, 0.99),
                firstDrawCount = firstDrawCount
            ),
            lastColdChapterPrepareMs = lastColdChapterPrepareMs,
            lastWarmChapterPrepareMs = lastWarmChapterPrepareMs
        )
    }

    fun pageTurnPercentiles(): Triple<Double, Double, Double> = synchronized(lock) {
        if (turnCount == 0) return Triple(0.0, 0.0, 0.0)
        val sorted = pageTurnTimesMs.copyOf(turnCount)
        sorted.sort()
        Triple(percentile(sorted, 0.50), percentile(sorted, 0.90), percentile(sorted, 0.99))
    }

    private fun buildCaptureStatsLocked(): CaptureLatencyStats {
        if (captureCount == 0) return CaptureLatencyStats()
        val sorted = captureTimesMs.copyOf(captureCount)
        sorted.sort()
        return CaptureLatencyStats(
            sampleCount = captureCount,
            p50Ms = percentile(sorted, 0.50),
            p90Ms = percentile(sorted, 0.90),
            p99Ms = percentile(sorted, 0.99),
            maxMs = sorted.last(),
            pixelCopyCount = pixelCopyCount,
            softwareFallbackCount = softwareFallbackCount,
            lastCapturePath = lastCapturePath
        )
    }

    private fun sanitizeNonNegative(value: Double): Double =
        if (value.isFinite() && value >= 0.0) value else 0.0

    private fun percentile(sorted: DoubleArray, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val idx = (ceil(sorted.size * p).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[idx]
    }
}
