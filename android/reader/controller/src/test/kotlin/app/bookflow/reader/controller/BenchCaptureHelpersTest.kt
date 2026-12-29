package app.bookflow.reader.controller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BenchCaptureHelpersTest {

    @Test
    fun computePixelCopySourceRect_returnsExactBoundsWhenInsideWindow() {
        val rect = computePixelCopySourceRect(
            viewLeftInWindow = 0,
            viewTopInWindow = 88,
            viewWidth = 1080,
            viewHeight = 2200,
            windowWidth = 1080,
            windowHeight = 2400
        )
        assertNotNull(rect)
        assertEquals(0, rect!!.left)
        assertEquals(88, rect.top)
        assertEquals(1080, rect.right)
        assertEquals(2288, rect.bottom)
        assertEquals(1080, rect.width)
        assertEquals(2200, rect.height)
    }

    @Test
    fun computePixelCopySourceRect_clipsAndRejectsDegenerateOrOffscreenViews() {
        val clipped = computePixelCopySourceRect(
            viewLeftInWindow = -20,
            viewTopInWindow = 100,
            viewWidth = 1080,
            viewHeight = 2000,
            windowWidth = 1080,
            windowHeight = 2400
        )
        assertNotNull(clipped)
        assertEquals(0, clipped!!.left)
        assertEquals(1060, clipped.width)

        assertNull(computePixelCopySourceRect(0, 0, 1, 200, 1080, 2400))
        assertNull(computePixelCopySourceRect(1200, 0, 500, 500, 1080, 2400))
        assertNull(computePixelCopySourceRect(0, 0, 500, 500, 0, 2400))
    }

    @Test
    fun transitionTimingHelpers_stayWithinSafeBounds() {
        assertEquals(150L, clampAnimationSpeedMs(10L))
        assertEquals(320L, clampAnimationSpeedMs(320L))
        assertEquals(1200L, clampAnimationSpeedMs(5000L))

        assertEquals(0f, computeTransitionEasedFraction(0L, 320L, smoothInOut = true), 0.0001f)
        assertEquals(0.5f, computeTransitionEasedFraction(160L, 320L, smoothInOut = true), 0.0001f)
        assertEquals(1f, computeTransitionEasedFraction(320L, 320L, smoothInOut = true), 0.0001f)
        assertTrue(computeTransitionEasedFraction(80L, 320L, smoothInOut = false) > 0.25f)

        assertEquals(120L, computeDragFinishDurationMs(0.05f, 320L))
        assertEquals(320L, computeDragFinishDurationMs(1.0f, 320L))
    }
}
