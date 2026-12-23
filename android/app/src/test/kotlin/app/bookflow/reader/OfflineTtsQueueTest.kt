package app.bookflow.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineTtsQueueTest {

    @Test
    fun extractsParagraphsAndStripsScriptsAndEntities() {
        val xhtml = """
            <?xml version="1.0" encoding="utf-8"?>
            <html>
              <head><title>Hidden Title</title><style>p { color: red; }</style></head>
              <body>
                <script>alert("ignore");</script>
                <h1>Chapter &amp; Verse</h1>
                <p>First &ldquo;quoted&rdquo; line&#33;</p>
                <p>   </p>
                <p>Second line &mdash; plain &amp; clear.</p>
              </body>
            </html>
        """.trimIndent()

        val paras = OfflineTtsQueue.extractParagraphsFromXhtml(xhtml)
        assertEquals(3, paras.size)
        assertEquals("Chapter & Verse", paras[0])
        assertEquals("First “quoted” line!", paras[1])
        assertEquals("Second line — plain & clear.", paras[2])
    }

    @Test
    fun clampsNavigationRatePitchAndSleepTimers() {
        assertEquals(0.5f, OfflineTtsQueue.clampRate(0.1f), 0.001f)
        assertEquals(2.0f, OfflineTtsQueue.clampRate(3.0f), 0.001f)
        assertEquals(0.7f, OfflineTtsQueue.clampPitch(0.2f), 0.001f)
        assertEquals(1.5f, OfflineTtsQueue.clampPitch(2.4f), 0.001f)

        assertEquals(0, OfflineTtsQueue.prevIndex(0, 5))
        assertEquals(1, OfflineTtsQueue.nextIndex(0, 5))
        assertNull(OfflineTtsQueue.nextIndex(4, 5))

        val now = 100_000L
        val deadline = OfflineTtsQueue.computeDeadlineEpochMs(TtsSleepTimerOption.MIN_15, now)
        assertFalse(OfflineTtsQueue.shouldStopForSleepTimer(TtsSleepTimerOption.MIN_15, deadline, now + 60_000L, false))
        assertTrue(OfflineTtsQueue.shouldStopForSleepTimer(TtsSleepTimerOption.MIN_15, deadline, deadline, false))
        assertTrue(OfflineTtsQueue.shouldStopForSleepTimer(TtsSleepTimerOption.END_OF_CHAPTER, 0L, now, true))
        assertFalse(OfflineTtsQueue.shouldStopForSleepTimer(TtsSleepTimerOption.END_OF_CHAPTER, 0L, now, false))
    }
}
