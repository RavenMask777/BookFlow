package app.bookflow.reader

import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.EpubStreamingParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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

    @Test
    fun allBundledCorpusEpubsParseWithoutErrors() {
        val corpusDir = listOf(
            File("src/main/assets/corpus"),
            File("app/src/main/assets/corpus"),
            File("android-v2/app/src/main/assets/corpus")
        ).firstOrNull { it.isDirectory }
        requireNotNull(corpusDir) { "Could not locate bundled corpus EPUB directory" }

        val expected = listOf(
            "01-literary-latin-ext.epub",
            "02-stress-long-chapter.epub",
            "03-rtl-cjk-ruby.epub"
        )
        for (fileName in expected) {
            val epub = File(corpusDir, fileName)
            assertTrue("Missing corpus EPUB $fileName", epub.isFile)
            EpubStreamingParser.openSession(epub, fileName).use { session ->
                assertTrue("Empty spine in $fileName", session.manifest.spine.isNotEmpty())
                assertTrue("Empty TOC in $fileName", session.manifest.toc.isNotEmpty())
            }
        }
    }
}
