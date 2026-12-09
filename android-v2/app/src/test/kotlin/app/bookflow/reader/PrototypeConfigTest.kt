package app.bookflow.reader

import app.bookflow.core.common.PerfRecorder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrototypeConfigTest {

    @Test
    fun perfRecorderCalculatesPercentilesAccurately() {
        val rec = PerfRecorder(capacity = 100)
        rec.updateRefreshRate(90f)
        for (i in 1..100) {
            rec.recordFrameDurationMs(i.toDouble())
        }
        val snap = rec.snapshot()
        assertEquals(100, snap.sampleCount)
        assertEquals(90f, snap.activeRefreshRateHz, 0.01f)
        assertEquals(50.0, snap.p50FrameMs, 0.5)
        assertEquals(90.0, snap.p90FrameMs, 0.5)
        assertEquals(99.0, snap.p99FrameMs, 0.5)
        assertTrue(snap.jankFramesOver16Ms > 0)
    }
}
