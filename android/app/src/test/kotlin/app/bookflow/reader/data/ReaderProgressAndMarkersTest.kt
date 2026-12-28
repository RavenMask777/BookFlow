package app.bookflow.reader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderProgressAndMarkersTest {

    @Test
    fun computesChapterPercentSafelyAcrossBounds() {
        assertEquals(25.0f, computeChapterPercentExact(pageIndex = 0, totalPagesInChapter = 4), 0.001f)
        assertEquals(100.0f, computeChapterPercentExact(pageIndex = 3, totalPagesInChapter = 4), 0.001f)
        assertEquals(100.0f, computeChapterPercentExact(pageIndex = 9, totalPagesInChapter = 4), 0.001f)
        assertEquals(100.0f, computeChapterPercentExact(pageIndex = 0, totalPagesInChapter = 0), 0.001f)
    }

    @Test
    fun computesScrubberMarkerFractionsDeduplicatedSortedAndBounded() {
        assertTrue(computeScrubberMarkerFractions(listOf(0, 1), chapterCount = 1).isEmpty())
        assertTrue(computeScrubberMarkerFractions(emptyList(), chapterCount = 10).isEmpty())

        val fractions = computeScrubberMarkerFractions(
            chapterIndices = listOf(4, 2, 2, -1, 10, 0),
            chapterCount = 5
        )
        assertEquals(3, fractions.size)
        assertEquals(0.0f, fractions[0], 0.0001f)
        assertEquals(0.5f, fractions[1], 0.0001f)
        assertEquals(1.0f, fractions[2], 0.0001f)
    }

    @Test
    fun downsamplesScrubberMarkersForVeryLongBooks() {
        val allChapters = (0 until 500).toList()
        val fractions = computeScrubberMarkerFractions(allChapters, chapterCount = 500, maxMarkers = 20)
        assertEquals(20, fractions.size)
        assertEquals(0.0f, fractions.first(), 0.0001f)
        assertEquals(1.0f, fractions.last(), 0.0001f)
        for (i in 1 until fractions.size) {
            assertTrue(fractions[i] > fractions[i - 1])
        }
    }

    @Test
    fun statusBarShowChapterProgressRoundTripsThroughJson() {
        val defaultCfg = StatusBarConfig.fromJson(null)
        assertFalse(defaultCfg.showChapterProgress)

        val enabledCfg = defaultCfg.copy(showChapterProgress = true)
        val restored = StatusBarConfig.fromJson(enabledCfg.toJson())
        assertTrue(restored.showChapterProgress)
    }
}
