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
}

