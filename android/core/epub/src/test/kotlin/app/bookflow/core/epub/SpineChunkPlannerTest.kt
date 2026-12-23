package app.bookflow.core.epub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpineChunkPlannerTest {

    @Test
    fun normalChapterStaysSingleChunk() {
        val xhtml = "<html><body><p>Hello world.</p></body></html>"
        val plan = SpineChunkPlanner.planChapter(spineIndex = 0, xhtml = xhtml)
        assertFalse(plan.requiresSplitting)
        assertEquals(1, plan.chunks.size)
        assertEquals(0, plan.chunks[0].startCharOffset)
        assertEquals(xhtml.length, plan.chunks[0].endCharOffset)
    }

    @Test
    fun oversizedChapterSplitsOnBlockBoundariesCoveringAllChars() {
        val para = "<p>" + "alpha beta gamma delta ".repeat(12) + "</p>"
        val xhtml = "<html><body>" + para.repeat(50) + "</body></html>"
        val plan = SpineChunkPlanner.planChapter(
            spineIndex = 3,
            xhtml = xhtml,
            splitThresholdChars = 5_000,
            targetChunkChars = 2_500
        )
        assertTrue(plan.requiresSplitting)
        assertTrue(plan.chunks.size >= 3)
        assertEquals(0, plan.chunks.first().startCharOffset)
        assertEquals(xhtml.length, plan.chunks.last().endCharOffset)
        for (i in 0 until plan.chunks.size - 1) {
            val cur = plan.chunks[i]
            val next = plan.chunks[i + 1]
            assertEquals(cur.endCharOffset, next.startCharOffset)
            assertTrue(xhtml.substring(0, cur.endCharOffset).endsWith("</p>"))
        }
    }
}
