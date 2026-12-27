package app.bookflow.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class PerfRecorderStressTest {

    @Test
    fun concurrentWritersAndSnapshotReadersMaintainBoundedRingBufferAndZeroExceptions() {
        val capacity = 300
        val recorder = PerfRecorder(capacity = capacity)
        recorder.updateRefreshRate(90f)
        val errors = CopyOnWriteArrayList<Throwable>()

        val writers = (0 until 4).map { tid ->
            Thread {
                try {
                    for (i in 1..10_000) {
                        recorder.recordFrameDurationMs(((i + tid) % 35).toDouble() + 2.5)
                        if (i % 50 == 0) {
                            recorder.markTouchDown(1_000_000L)
                            recorder.markPageTurnVisible(1_000_000L + ((i % 25) + 1) * 1_000_000L)
                            recorder.recordLayoutMeasureMs(4.2)
                        }
                        if (i == 4000 && tid == 0) {
                            recorder.reset()
                        }
                    }
                } catch (t: Throwable) {
                    errors.add(t)
                }
            }
        }

        val readers = (0 until 2).map {
            Thread {
                try {
                    for (i in 0 until 500) {
                        val snap = recorder.snapshot()
                        assertTrue(snap.sampleCount in 0..capacity)
                        assertTrue(snap.p50FrameMs <= snap.p90FrameMs + 0.001)
                        assertTrue(snap.p90FrameMs <= snap.p99FrameMs + 0.001)
                        assertTrue(snap.p99FrameMs <= snap.maxFrameMs + 0.001)
                        val turns = recorder.pageTurnPercentiles()
                        assertTrue(turns.first <= turns.second + 0.001)
                        assertTrue(turns.second <= turns.third + 0.001)
                    }
                } catch (t: Throwable) {
                    errors.add(t)
                }
            }
        }

        writers.forEach { it.start() }
        readers.forEach { it.start() }
        writers.forEach { it.join(10_000) }
        readers.forEach { it.join(10_000) }

        assertTrue("Unexpected thread errors: $errors", errors.isEmpty())
        val finalSnap = recorder.snapshot()
        assertEquals(capacity, finalSnap.sampleCount)
        assertTrue(recorder.revision > 0L)
    }

    @Test
    fun ringBufferOverwritesOldestSamplesCleanlyWithoutShiftingOrCorrupting() {
        val rec = PerfRecorder(capacity = 4)
        rec.recordFrameDurationMs(100.0)
        rec.recordFrameDurationMs(100.0)
        rec.recordFrameDurationMs(10.0)
        rec.recordFrameDurationMs(10.0)
        rec.recordFrameDurationMs(10.0)
        rec.recordFrameDurationMs(10.0)
        val snap = rec.snapshot()
        assertEquals(4, snap.sampleCount)
        assertEquals(10.0, snap.p99FrameMs, 0.01)
        assertEquals(10.0, snap.maxFrameMs, 0.01)
    }

    @Test
    fun chapterPrepareAndLayoutCacheMarksRecordAndResetCleanly() {
        val rec = PerfRecorder(capacity = 8)
        rec.recordChapterPrepare(totalMs = 12.5, sanitizeMs = 10.2, injectMs = 2.3, cacheHit = false)
        rec.recordLayoutCacheHit(true)

        val snap = rec.snapshot()
        assertEquals(12.5, snap.lastChapterPrepareMs ?: -1.0, 0.001)
        assertEquals(10.2, snap.lastChapterSanitizeMs ?: -1.0, 0.001)
        assertEquals(2.3, snap.lastChapterInjectMs ?: -1.0, 0.001)
        assertEquals(false, snap.lastChapterCacheHit)
        assertEquals(true, snap.lastLayoutCacheHit)

        rec.recordChapterPrepare(totalMs = 1.4, sanitizeMs = 0.0, injectMs = 1.4, cacheHit = true)
        assertEquals(true, rec.snapshot().lastChapterCacheHit)

        rec.reset()
        val cleared = rec.snapshot()
        assertEquals(null, cleared.lastChapterPrepareMs)
        assertEquals(null, cleared.lastChapterSanitizeMs)
        assertEquals(null, cleared.lastChapterInjectMs)
        assertEquals(null, cleared.lastChapterCacheHit)
        assertEquals(null, cleared.lastLayoutCacheHit)
    }

    @Test
    fun captureMsAndExpandedDefaultCapacityWorkCleanly() {
        val rec = PerfRecorder()
        for (i in 0 until 1200) {
            rec.recordFrameDurationMs(8.5)
        }
        assertEquals(1200, rec.snapshot().sampleCount)
        rec.recordCaptureMs(6.75)
        assertEquals(6.75, rec.snapshot().lastCaptureMs ?: -1.0, 0.001)
        rec.reset()
        assertEquals(null, rec.snapshot().lastCaptureMs)
    }

    @Test
    fun resetFrameMetricsPreservesLayoutAndChapterPrepareTelemetry() {
        val rec = PerfRecorder(capacity = 32)
        rec.recordLayoutMeasureMs(14.2)
        rec.recordLayoutCacheHit(true)
        rec.recordChapterPrepare(totalMs = 9.5, sanitizeMs = 7.0, injectMs = 2.5, cacheHit = false)
        rec.recordFrameMetrics(totalMs = 11.0, refreshRateHz = 90f, isFirstDraw = true)
        rec.recordCaptureMs(6.2, startNs = 1_000L, endNs = 7_000_000L)
        rec.markTouchDown(10_000L)
        rec.markPageTurnVisible(50_010_000L)

        rec.resetFrameMetrics()
        val snap = rec.snapshot()

        // Frame, capture, and turn buffers reset cleanly
        assertEquals(0, snap.sampleCount)
        assertEquals(0, snap.captureStats.sampleCount)
        assertEquals(null, snap.lastCaptureMs)
        assertEquals(null, snap.lastPageTurnTouchToVisibleMs)
        assertEquals(0, snap.frameBreakdown.firstDrawCount)
        assertEquals(false, rec.overlapsCaptureWindow(2_000L, 3_000L))

        // Style/layout measure & chapter-prepare telemetry survive benchmark warm-up reset
        assertEquals(14.2, snap.lastMeasureMs ?: -1.0, 0.001)
        assertEquals(true, snap.lastLayoutCacheHit)
        assertEquals(9.5, snap.lastChapterPrepareMs ?: -1.0, 0.001)
        assertEquals(7.0, snap.lastChapterSanitizeMs ?: -1.0, 0.001)
        assertEquals(2.5, snap.lastChapterInjectMs ?: -1.0, 0.001)
        assertEquals(false, snap.lastChapterCacheHit)
    }

    @Test
    fun perFrameRefreshRateBudgetTracksMixedHzJankAndMinMedianMax() {
        val rec = PerfRecorder(capacity = 16)
        // 30 Hz budget = 33.83ms -> 28ms is NOT jank
        rec.recordFrameMetrics(totalMs = 28.0, refreshRateHz = 30f)
        // 60 Hz budget = 17.17ms -> 15ms is NOT jank
        rec.recordFrameMetrics(totalMs = 15.0, refreshRateHz = 60f)
        // 60 Hz budget = 17.17ms -> 20ms IS jank (and >16.67ms)
        rec.recordFrameMetrics(totalMs = 20.0, refreshRateHz = 60f)
        // 90 Hz budget = 11.61ms -> 14ms IS jank over active budget, NOT >16.67ms
        rec.recordFrameMetrics(totalMs = 14.0, refreshRateHz = 90f)
        // 90 Hz budget = 11.61ms -> 9ms is NOT jank
        rec.recordFrameMetrics(totalMs = 9.0, refreshRateHz = 90f)

        val snap = rec.snapshot()
        assertEquals(5, snap.sampleCount)
        assertEquals(30f, snap.minRefreshRateHz, 0.01f)
        assertEquals(60f, snap.medianRefreshRateHz, 0.01f)
        assertEquals(90f, snap.maxRefreshRateHz, 0.01f)
        assertEquals(2, snap.jankFramesOver16Ms) // 28ms and 20ms
        assertEquals(2, snap.jankFramesOverFrameBudget) // 20ms @60Hz and 14ms @90Hz
    }

    @Test
    fun captureWindowOverlapExcludesCaptureFramesFromSteadyStateAndRecordsStageBreakdown() {
        val rec = PerfRecorder(capacity = 32)
        rec.recordCaptureMs(22.0, startNs = 100_000_000L, endNs = 122_000_000L)
        rec.recordCaptureMs(30.0, startNs = 500_000_000L, endNs = 530_000_000L)
        assertTrue(rec.overlapsCaptureWindow(95_000_000L, 105_000_000L))
        assertTrue(rec.overlapsCaptureWindow(510_000_000L, 520_000_000L))
        assertEquals(false, rec.overlapsCaptureWindow(200_000_000L, 210_000_000L))
        assertEquals(false, rec.overlapsCaptureWindow(0L, 10_000_000L))

        rec.recordFrameMetrics(
            totalMs = 42.0,
            refreshRateHz = 90f,
            mainThreadMs = 30.0,
            syncMs = 4.0,
            commandIssueMs = 5.0,
            unknownDelayMs = 3.0,
            isFirstDraw = true,
            isCaptureFrame = true
        )
        rec.recordFrameMetrics(
            totalMs = 8.0,
            refreshRateHz = 90f,
            mainThreadMs = 3.5,
            syncMs = 1.2,
            commandIssueMs = 2.0,
            unknownDelayMs = 0.8,
            isFirstDraw = false,
            isCaptureFrame = false
        )
        rec.recordFrameMetrics(
            totalMs = 10.0,
            refreshRateHz = 90f,
            mainThreadMs = 4.5,
            syncMs = 1.8,
            commandIssueMs = 2.5,
            unknownDelayMs = 1.2,
            isFirstDraw = false,
            isCaptureFrame = false
        )

        val snap = rec.snapshot()
        assertEquals(2, snap.captureStats.sampleCount)
        assertEquals(22.0, snap.captureStats.p50Ms, 0.001)
        assertEquals(30.0, snap.captureStats.maxMs, 0.001)
        assertEquals(3, snap.sampleCount)
        assertEquals(2, snap.steadyStateSampleCount)
        assertEquals(8.0, snap.steadyStateP50Ms, 0.001)
        assertEquals(10.0, snap.steadyStateMaxMs, 0.001)
        assertEquals(1, snap.frameBreakdown.firstDrawCount)
        assertEquals(4.5, snap.frameBreakdown.mainThreadP50Ms, 0.001)
        assertEquals(30.0, snap.frameBreakdown.mainThreadP99Ms, 0.001)
        assertEquals(1.8, snap.frameBreakdown.syncP50Ms, 0.001)
        assertEquals(4.0, snap.frameBreakdown.syncP99Ms, 0.001)
        assertEquals(2.5, snap.frameBreakdown.commandIssueP50Ms, 0.001)
        assertEquals(5.0, snap.frameBreakdown.commandIssueP99Ms, 0.001)
        assertEquals(1.2, snap.frameBreakdown.unknownDelayP50Ms, 0.001)
        assertEquals(3.0, snap.frameBreakdown.unknownDelayP99Ms, 0.001)
    }
}


