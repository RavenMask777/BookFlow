package app.bookflow.reader.controller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class PageCurl2DMathTest {

    private fun applyReflect(buf: Curl2DBuffer, x: Float, y: Float): Pair<Float, Float> {
        val rx = buf.reflectM0 * x + buf.reflectM1 * y + buf.reflectM2
        val ry = buf.reflectM3 * x + buf.reflectM4 * y + buf.reflectM5
        return rx to ry
    }

    @Test
    fun boundaryStatesStayFlatAndFreeOfArtifacts() {
        val buf = Curl2DBuffer()
        val w = 1080f
        val h = 2400f

        for (forward in listOf(true, false)) {
            PageCurlMath.computeCornerCurl2D(w, h, forward, rawProgress = 0f, out = buf)
            assertFalse(buf.active)
            assertEquals(4, buf.flatCount)
            assertEquals(0, buf.revealedCount)
            assertEquals(0, buf.flapCount)
            assertEquals(0f, buf.shadowOpacity, 0.0001f)

            PageCurlMath.computeCornerCurl2D(w, h, forward, rawProgress = 1f, out = buf)
            assertFalse(buf.active)
            assertEquals(0, buf.flatCount)
            assertEquals(4, buf.revealedCount)
            assertEquals(0, buf.flapCount)
            assertEquals(0f, buf.shadowOpacity, 0.0001f)
        }

        PageCurlMath.computeCornerCurl2D(0f, h, forward = true, rawProgress = 0.5f, out = buf)
        assertFalse(buf.active)
        assertEquals(0, buf.flatCount)
    }

    @Test
    fun perpendicularBisectorCreaseAndPolygonBoundsHoldAcrossProgress() {
        val buf = Curl2DBuffer()
        val w = 1080f
        val h = 2400f
        val progresses = listOf(0.08f, 0.2f, 0.35f, 0.5f, 0.72f, 0.9f)

        for (forward in listOf(true, false)) {
            for (p in progresses) {
                PageCurlMath.computeCornerCurl2D(
                    width = w,
                    height = h,
                    forward = forward,
                    rawProgress = p,
                    anchorY = h * PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO,
                    dragDeltaX = Float.NaN,
                    dragDeltaY = 0f,
                    out = buf
                )
                assertTrue("Expected active curl at p=$p forward=$forward", buf.active)

                // Unit normal check
                val nLen = hypot(buf.normalX.toDouble(), buf.normalY.toDouble()).toFloat()
                assertEquals(1f, nLen, 0.001f)

                // Crease passes through midpoint of corner C and dragged target T
                assertEquals(0.5f * (buf.cornerX + buf.targetX), buf.midX, 0.05f)
                assertEquals(0.5f * (buf.cornerY + buf.targetY), buf.midY, 0.05f)
                val dMid = buf.normalX * buf.midX + buf.normalY * buf.midY + buf.lineC
                assertEquals(0f, dMid, 0.05f)

                // Clipping a rectangle against a single half-plane yields <= 5 vertices
                assertTrue("flatCount=${buf.flatCount}", buf.flatCount in 3..5)
                assertTrue("revealedCount=${buf.revealedCount}", buf.revealedCount in 3..5)
                assertEquals(buf.revealedCount, buf.flapCount)
                assertTrue(buf.flapSpanPx > 0f)

                for (i in 0 until buf.flatCount) {
                    val x = buf.flatX[i]
                    val y = buf.flatY[i]
                    assertTrue(x.isFinite() && y.isFinite())
                    assertTrue(x in -0.5f..(w + 0.5f))
                    assertTrue(y in -0.5f..(h + 0.5f))
                    val d = buf.normalX * x + buf.normalY * y + buf.lineC
                    assertTrue("flat vertex on wrong side d=$d", d <= 0.25f)
                }

                for (i in 0 until buf.revealedCount) {
                    val x = buf.revealedX[i]
                    val y = buf.revealedY[i]
                    assertTrue(x.isFinite() && y.isFinite())
                    assertTrue(x in -0.5f..(w + 0.5f))
                    assertTrue(y in -0.5f..(h + 0.5f))
                    val d = buf.normalX * x + buf.normalY * y + buf.lineC
                    assertTrue("revealed vertex on wrong side d=$d", d >= -0.25f)
                }

                for (i in 0 until buf.flapCount) {
                    val x = buf.flapX[i]
                    val y = buf.flapY[i]
                    assertTrue(x.isFinite() && y.isFinite())
                    val d = buf.normalX * x + buf.normalY * y + buf.lineC
                    assertTrue("reflected flap vertex on wrong side d=$d", d <= 0.25f)
                }
            }
        }
    }

    @Test
    fun lineReflectionMatrixIsExactInvolutionWithFixedCrease() {
        val buf = Curl2DBuffer()
        val w = 1080f
        val h = 2400f
        PageCurlMath.computeCornerCurl2D(
            width = w,
            height = h,
            forward = true,
            rawProgress = 0.42f,
            anchorY = h * 0.85f,
            dragDeltaX = -420f,
            dragDeltaY = -360f,
            out = buf
        )
        assertTrue(buf.active)

        // Proper orientation-reversing reflection has determinant -1
        val det = buf.reflectM0 * buf.reflectM4 - buf.reflectM1 * buf.reflectM3
        assertEquals(-1f, det, 0.001f)

        // writeReflectMatrixValues matches scalar coefficients
        val values = FloatArray(9)
        buf.writeReflectMatrixValues(values)
        assertEquals(buf.reflectM0, values[0], 0f)
        assertEquals(buf.reflectM1, values[1], 0f)
        assertEquals(buf.reflectM2, values[2], 0f)
        assertEquals(buf.reflectM3, values[3], 0f)
        assertEquals(buf.reflectM4, values[4], 0f)
        assertEquals(buf.reflectM5, values[5], 0f)
        assertEquals(1f, values[8], 0f)

        // Points on the crease stay fixed
        val (fx, fy) = applyReflect(buf, buf.midX, buf.midY)
        assertEquals(buf.midX, fx, 0.1f)
        assertEquals(buf.midY, fy, 0.1f)

        // Original corner reflects exactly onto target point T
        val (cx, cy) = applyReflect(buf, buf.cornerX, buf.cornerY)
        assertEquals(buf.targetX, cx, 0.2f)
        assertEquals(buf.targetY, cy, 0.2f)

        // Applying reflection twice returns original point (R(R(P)) == P)
        val px = 735f
        val py = 1240f
        val (mx, my) = applyReflect(buf, px, py)
        val (rx, ry) = applyReflect(buf, mx, my)
        assertEquals(px, rx, 0.2f)
        assertEquals(py, ry, 0.2f)
    }

    @Test
    fun spineClampingPreventsDetachmentUnderExtremeDrags() {
        val buf = Curl2DBuffer()
        val w = 1080f
        val h = 2400f
        val anchorY = h * 0.85f

        PageCurlMath.computeCornerCurl2D(
            width = w,
            height = h,
            forward = true,
            rawProgress = 0.9f,
            anchorY = anchorY,
            dragDeltaX = -2500f,
            dragDeltaY = -2200f,
            out = buf
        )
        assertTrue(buf.active)

        val rTop = hypot(w.toDouble(), anchorY.toDouble()).toFloat()
        val rBottom = hypot(w.toDouble(), (h - anchorY).toDouble()).toFloat()
        val dTop = hypot(buf.targetX.toDouble(), buf.targetY.toDouble()).toFloat()
        val dBottom = hypot(buf.targetX.toDouble(), (buf.targetY - h).toDouble()).toFloat()
        val dRow = hypot(buf.targetX.toDouble(), (buf.targetY - anchorY).toDouble()).toFloat()

        assertTrue("dTop=$dTop > rTop=$rTop", dTop <= rTop + 1f)
        assertTrue("dBottom=$dBottom > rBottom=$rBottom", dBottom <= rBottom + 1f)
        assertTrue("dRow=$dRow > w=$w", dRow <= w + 1f)
    }

    @Test
    fun tapTurnCornerAnchorCreatesAngledMidTurnArcAndCleanAnchors() {
        val h = 2400f
        val w = 1080f

        assertEquals(h * PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO, PageCurlMath.resolveCurlAnchorY(1200f, h, isTapTurn = true), 0.1f)
        assertEquals(h * PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO, PageCurlMath.resolveCurlAnchorY(1200f, h, deltaY = -20f, isTapTurn = false), 0.1f)
        assertTrue(PageCurlMath.resolveCurlAnchorY(200f, h, isTapTurn = false) <= h * 0.25f)
        assertTrue(PageCurlMath.resolveCurlAnchorY(2200f, h, isTapTurn = false) >= h * 0.75f)

        val buf = Curl2DBuffer()
        PageCurlMath.computeCornerCurl2D(
            width = w,
            height = h,
            forward = true,
            rawProgress = 0.45f,
            anchorY = h * PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO,
            out = buf
        )
        assertTrue(buf.active)
        assertTrue("Expected natural diagonal crease tilt, got angle=${buf.shadowAngleDeg}", abs(buf.shadowAngleDeg) > 5f)
        assertTrue("Lower-corner peel should angle normal downward (+ny)", buf.normalY > 0.05f)
    }
}
