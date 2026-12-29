package app.bookflow.reader.controller

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

data class CurlGeometry(
    val forward: Boolean,
    val progress: Float,
    val topFoldFraction: Float, // 0..1
    val bottomFoldFraction: Float, // 0..1
    val flapOuterTopFraction: Float, // 0..1
    val flapOuterBottomFraction: Float, // 0..1
    val flapWidthFraction: Float, // 0..0.32
    val shadowXFraction: Float,
    val shadowAngleDeg: Float,
    val shadowOpacity: Float
)

/**
 * Reusable zero-allocation scratch buffer populated by [PageCurlMath.computeCornerCurl2D].
 *
 * Clipping a 4-vertex page rectangle against one crease half-plane yields at most 5 vertices
 * (arrays sized to 8 for safety across degenerate boundary cases).
 */
class Curl2DBuffer {
    var active: Boolean = false
    var forward: Boolean = true
    var progress: Float = 0f

    // Corner anchor C and spine-clamped dragged corner target T
    var cornerX: Float = 0f
    var cornerY: Float = 0f
    var targetX: Float = 0f
    var targetY: Float = 0f

    // Crease line midpoint M, unit normal n̂ (pointing toward peeled corner C), and line constant c
    // Crease equation: nx * x + ny * y + c = 0, i.e. (P - M) · n̂ = 0
    var midX: Float = 0f
    var midY: Float = 0f
    var normalX: Float = 1f
    var normalY: Float = 0f
    var lineC: Float = 0f

    // Angle of crease normal (+n̂) in degrees for LinearGradient rotation (atan2(ny, nx))
    var shadowAngleDeg: Float = 0f
    var shadowOpacity: Float = 0f

    // Maximum perpendicular thickness of the reflected flap (used to scale the flap depth gradient)
    var flapSpanPx: Float = 0f

    // 2D line-reflection Matrix coefficients (row-major 3x3 affine part) reflecting across crease:
    // x' = reflectM0 * x + reflectM1 * y + reflectM2
    // y' = reflectM3 * x + reflectM4 * y + reflectM5
    var reflectM0: Float = 1f
    var reflectM1: Float = 0f
    var reflectM2: Float = 0f
    var reflectM3: Float = 0f
    var reflectM4: Float = 1f
    var reflectM5: Float = 0f

    // Clipped flat outgoing page polygon: (P - M) · n̂ <= 0
    var flatCount: Int = 0
    val flatX = FloatArray(8)
    val flatY = FloatArray(8)

    // Clipped revealed incoming page polygon: (P - M) · n̂ >= 0
    var revealedCount: Int = 0
    val revealedX = FloatArray(8)
    val revealedY = FloatArray(8)

    // Reflected underside paper flap polygon (reflection of revealed polygon across crease line)
    var flapCount: Int = 0
    val flapX = FloatArray(8)
    val flapY = FloatArray(8)

    // Scratch arrays reused internally by Sutherland-Hodgman clipper (zero per-frame allocations)
    internal val rectX = FloatArray(4)
    internal val rectY = FloatArray(4)

    fun reset() {
        active = false
        flatCount = 0
        revealedCount = 0
        flapCount = 0
        flapSpanPx = 0f
        shadowOpacity = 0f
    }

    /** Copies the 3x3 row-major reflection affine matrix into a 9-element array for Matrix.setValues. */
    fun writeReflectMatrixValues(out: FloatArray) {
        out[0] = reflectM0
        out[1] = reflectM1
        out[2] = reflectM2
        out[3] = reflectM3
        out[4] = reflectM4
        out[5] = reflectM5
        out[6] = 0f
        out[7] = 0f
        out[8] = 1f
    }
}

/**
 * Page-curl geometry math for BookFlow's native 2D Canvas curl renderer.
 * Includes both the legacy cylindrical 1D API ([computePageCurlGeometry]) and the
 * N1-B perpendicular-bisector 2D corner-curl engine ([computeCornerCurl2D]).
 */
object PageCurlMath {

    /** Default lower-corner peel anchor fraction used on tap turns and mid-band short drags (N1-10). */
    const val DEFAULT_CORNER_ANCHOR_RATIO: Float = 0.85f

    /**
     * Resolves the corner anchor Y coordinate (in px) for a curl gesture.
     * - Tap turns and mid-band horizontal drags seed [DEFAULT_CORNER_ANCHOR_RATIO] * height for an organic peel.
     * - Upper-band drags anchor near the top corner; lower-band drags anchor near the bottom corner.
     */
    fun resolveCurlAnchorY(
        touchY: Float,
        height: Float,
        deltaY: Float = 0f,
        isTapTurn: Boolean = false
    ): Float {
        if (height <= 0f) return 0f
        if (isTapTurn) return height * DEFAULT_CORNER_ANCHOR_RATIO
        val ratio = (touchY / height).coerceIn(0f, 1f)
        return when {
            ratio < 0.34f -> (touchY.coerceIn(0f, height * 0.25f))
            ratio > 0.66f -> (touchY.coerceIn(height * 0.75f, height))
            abs(deltaY) < height * 0.04f -> height * DEFAULT_CORNER_ANCHOR_RATIO
            deltaY < 0f -> height * DEFAULT_CORNER_ANCHOR_RATIO
            else -> height * (1f - DEFAULT_CORNER_ANCHOR_RATIO)
        }
    }

    /**
     * Clamps a dragged corner target point (tx, ty) to the physical spine circles centered at
     * the opposite spine edge endpoints (spineX, 0) and (spineX, height), plus the same-row
     * spine point (spineX, anchorY), so the page never detaches past its binding edge.
     */
    private fun clampPointToCircle(
        px: Float,
        py: Float,
        cx: Float,
        cy: Float,
        maxRadius: Float,
        out: FloatArray
    ) {
        val dx = px - cx
        val dy = py - cy
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (dist > maxRadius && dist > 1e-4f) {
            val scale = maxRadius / dist
            out[0] = cx + dx * scale
            out[1] = cy + dy * scale
        } else {
            out[0] = px
            out[1] = py
        }
    }

    /**
     * Clips a 4-vertex page rectangle `[0, w] x [0, h]` against the half-plane
     * `nx * x + ny * y + c <= 0` (when [keepNegative] is true) or `>= 0` (when false).
     * Writes vertices into [outX]/[outY] with zero heap allocations and returns vertex count (0..5).
     */
    fun clipRectAgainstCrease(
        width: Float,
        height: Float,
        nx: Float,
        ny: Float,
        c: Float,
        keepNegative: Boolean,
        outX: FloatArray,
        outY: FloatArray,
        rectScratchX: FloatArray,
        rectScratchY: FloatArray
    ): Int {
        rectScratchX[0] = 0f; rectScratchY[0] = 0f
        rectScratchX[1] = width; rectScratchY[1] = 0f
        rectScratchX[2] = width; rectScratchY[2] = height
        rectScratchX[3] = 0f; rectScratchY[3] = height

        val sign = if (keepNegative) -1f else 1f
        var count = 0
        var prevX = rectScratchX[3]
        var prevY = rectScratchY[3]
        var prevVal = (nx * prevX + ny * prevY + c) * sign

        for (i in 0 until 4) {
            val currX = rectScratchX[i]
            val currY = rectScratchY[i]
            val currVal = (nx * currX + ny * currY + c) * sign
            val prevIn = prevVal >= 0f
            val currIn = currVal >= 0f

            if (currIn) {
                if (!prevIn) {
                    val denom = prevVal - currVal
                    val t = if (abs(denom) > 1e-6f) (prevVal / denom).coerceIn(0f, 1f) else 0f
                    if (count < outX.size) {
                        outX[count] = prevX + (currX - prevX) * t
                        outY[count] = prevY + (currY - prevY) * t
                        count++
                    }
                }
                if (count < outX.size) {
                    outX[count] = currX
                    outY[count] = currY
                    count++
                }
            } else if (prevIn) {
                val denom = prevVal - currVal
                val t = if (abs(denom) > 1e-6f) (prevVal / denom).coerceIn(0f, 1f) else 0f
                if (count < outX.size) {
                    outX[count] = prevX + (currX - prevX) * t
                    outY[count] = prevY + (currY - prevY) * t
                    count++
                }
            }

            prevX = currX
            prevY = currY
            prevVal = currVal
        }
        return count
    }

    /**
     * Computes exact 2D perpendicular-bisector corner-curl geometry into [out] with zero allocations.
     *
     * When [dragDeltaX] is `Float.NaN` (automatic tap/chapter turn), drives a smooth corner arc
     * seeded from [anchorY] (defaulting to `0.85 * height` for natural diagonal lift).
     * When [dragDeltaX] is finite (interactive drag or drag-release animation), positions the
     * dragged corner relative to `(cornerX, anchorY)` with physical spine-radius clamping.
     */
    fun computeCornerCurl2D(
        width: Float,
        height: Float,
        forward: Boolean,
        rawProgress: Float,
        anchorY: Float = height * DEFAULT_CORNER_ANCHOR_RATIO,
        dragDeltaX: Float = Float.NaN,
        dragDeltaY: Float = 0f,
        out: Curl2DBuffer
    ) {
        if (width <= 1f || height <= 1f) {
            out.reset()
            return
        }

        val p = rawProgress.coerceIn(0f, 1f)
        val clampedAnchorY = anchorY.coerceIn(0f, height)
        val cornerX = if (forward) width else 0f
        val spineX = if (forward) 0f else width

        out.forward = forward
        out.progress = p
        out.cornerX = cornerX
        out.cornerY = clampedAnchorY

        // Boundary rest states: full flat page at p == 0, fully turned away at p == 1
        if (p <= 0.0005f) {
            out.active = false
            out.flatCount = 4
            out.flatX[0] = 0f; out.flatY[0] = 0f
            out.flatX[1] = width; out.flatY[1] = 0f
            out.flatX[2] = width; out.flatY[2] = height
            out.flatX[3] = 0f; out.flatY[3] = height
            out.revealedCount = 0
            out.flapCount = 0
            out.flapSpanPx = 0f
            out.shadowOpacity = 0f
            out.targetX = cornerX
            out.targetY = clampedAnchorY
            out.midX = cornerX
            out.midY = clampedAnchorY
            out.normalX = if (forward) 1f else -1f
            out.normalY = 0f
            out.lineC = -out.normalX * cornerX
            out.shadowAngleDeg = if (forward) 0f else 180f
            out.reflectM0 = 1f; out.reflectM1 = 0f; out.reflectM2 = 0f
            out.reflectM3 = 0f; out.reflectM4 = 1f; out.reflectM5 = 0f
            return
        }

        if (p >= 0.9995f) {
            out.active = false
            out.flatCount = 0
            out.revealedCount = 4
            out.revealedX[0] = 0f; out.revealedY[0] = 0f
            out.revealedX[1] = width; out.revealedY[1] = 0f
            out.revealedX[2] = width; out.revealedY[2] = height
            out.revealedX[3] = 0f; out.revealedY[3] = height
            out.flapCount = 0
            out.flapSpanPx = 0f
            out.shadowOpacity = 0f
            out.targetX = if (forward) -width else width * 2f
            out.targetY = clampedAnchorY
            out.midX = spineX
            out.midY = clampedAnchorY
            out.normalX = if (forward) 1f else -1f
            out.normalY = 0f
            out.lineC = -out.normalX * spineX
            out.shadowAngleDeg = if (forward) 0f else 180f
            out.reflectM0 = 1f; out.reflectM1 = 0f; out.reflectM2 = 0f
            out.reflectM3 = 0f; out.reflectM4 = 1f; out.reflectM5 = 0f
            return
        }

        val env = sin(PI * p).toFloat()
        var tx: Float
        var ty: Float
        if (dragDeltaX.isNaN()) {
            // Natural tap-turn corner arc: lower anchor peels upward-inward, upper anchor peels downward-inward
            val arcSign = if (clampedAnchorY >= height * 0.5f) -1f else 1f
            val maxArc = min(height * 0.14f, width * 0.30f)
            tx = if (forward) width * (1f - 2f * p) else width * (2f * p)
            ty = clampedAnchorY + arcSign * env * maxArc
        } else {
            // Interactive finger drag relative to corner C (multiplier 2 maps full-width drag to full page turn)
            tx = cornerX + dragDeltaX * 2f
            ty = clampedAnchorY + dragDeltaY * 0.55f
        }

        // Prevent corner from passing behind its own resting edge
        if (forward) {
            tx = min(tx, width - 0.5f)
        } else {
            tx = max(tx, 0.5f)
        }

        // Spine-clamped drag radius against opposite top corner, bottom corner, and same-row spine point
        val clampScratch = out.rectX
        val rTop = hypot((cornerX - spineX).toDouble(), clampedAnchorY.toDouble()).toFloat()
        val rBottom = hypot((cornerX - spineX).toDouble(), (height - clampedAnchorY).toDouble()).toFloat()
        clampPointToCircle(tx, ty, spineX, 0f, rTop, clampScratch)
        tx = clampScratch[0]; ty = clampScratch[1]
        clampPointToCircle(tx, ty, spineX, height, rBottom, clampScratch)
        tx = clampScratch[0]; ty = clampScratch[1]
        clampPointToCircle(tx, ty, spineX, clampedAnchorY, width, clampScratch)
        tx = clampScratch[0]; ty = clampScratch[1]

        val vx = cornerX - tx
        val vy = clampedAnchorY - ty
        val len = hypot(vx.toDouble(), vy.toDouble()).toFloat()
        if (len < 1e-3f) {
            out.reset()
            return
        }

        val nx = vx / len
        val ny = vy / len
        val mx = 0.5f * (cornerX + tx)
        val my = 0.5f * (clampedAnchorY + ty)
        val c = -(nx * mx + ny * my)

        out.active = true
        out.targetX = tx
        out.targetY = ty
        out.midX = mx
        out.midY = my
        out.normalX = nx
        out.normalY = ny
        out.lineC = c
        out.shadowAngleDeg = (atan2(ny.toDouble(), nx.toDouble()) * (180.0 / PI)).toFloat()
        out.shadowOpacity = (env * 1.15f).coerceIn(0f, 0.92f)

        // Exact 2D line-reflection matrix across nx * x + ny * y + c = 0
        out.reflectM0 = 1f - 2f * nx * nx
        out.reflectM1 = -2f * nx * ny
        out.reflectM2 = -2f * nx * c
        out.reflectM3 = -2f * nx * ny
        out.reflectM4 = 1f - 2f * ny * ny
        out.reflectM5 = -2f * ny * c

        // Sutherland-Hodgman zero-allocation clips for flat (d <= 0) and revealed/peeled (d >= 0) polygons
        out.flatCount = clipRectAgainstCrease(
            width, height, nx, ny, c, keepNegative = true,
            outX = out.flatX, outY = out.flatY,
            rectScratchX = out.rectX, rectScratchY = out.rectY
        )
        out.revealedCount = clipRectAgainstCrease(
            width, height, nx, ny, c, keepNegative = false,
            outX = out.revealedX, outY = out.revealedY,
            rectScratchX = out.rectX, rectScratchY = out.rectY
        )

        // Reflect revealed/peeled polygon vertices across the crease to form the turned paper flap
        var maxSpan = 0f
        val rCount = out.revealedCount
        out.flapCount = rCount
        for (i in 0 until rCount) {
            val px = out.revealedX[i]
            val py = out.revealedY[i]
            val d = nx * px + ny * py + c
            out.flapX[i] = px - 2f * d * nx
            out.flapY[i] = py - 2f * d * ny
            if (d > maxSpan) maxSpan = d
        }
        out.flapSpanPx = maxSpan
    }

    fun computePageCurlGeometry(
        forward: Boolean,
        rawProgress: Float,
        fingerYRatio: Float = 0.5f
    ): CurlGeometry {
        val p = rawProgress.coerceIn(0f, 1f)
        val yRatio = fingerYRatio.coerceIn(0.05f, 0.95f)

        // Tapered tilt envelope peaks mid-turn and settles straight at boundaries (0 and 1)
        val envelope = sin(PI * p).toFloat()
        val tilt = (yRatio - 0.5f) * 0.34f * envelope

        // Spine crease line from top (y=0) to bottom (y=height)
        val baseFold = if (forward) (1f - p) else p
        val topFold = (baseFold + tilt).coerceIn(0f, 1f)
        val bottomFold = (baseFold - tilt).coerceIn(0f, 1f)

        // Curled flap width grows rapidly at start, peaks ~28% mid-turn, tapers cleanly at end
        val flapWidth = (sin(PI * p.toDouble().pow(0.72)).toFloat() * 0.28f).coerceIn(0f, 0.32f)

        val flapOffset = if (forward) -flapWidth else flapWidth
        val flapOuterTop = (topFold + flapOffset).coerceIn(0f, 1f)
        val flapOuterBottom = (bottomFold + flapOffset).coerceIn(0f, 1f)

        val dx = (bottomFold - topFold) * 100f
        val shadowAngleDeg = (atan2(dx.toDouble(), 100.0) * (180.0 / PI) * -1.0).toFloat()
        val shadowX = (topFold + bottomFold) * 0.5f
        val shadowOpacity = (envelope * 1.15f).coerceIn(0f, 0.92f)

        return CurlGeometry(
            forward = forward,
            progress = p,
            topFoldFraction = topFold,
            bottomFoldFraction = bottomFold,
            flapOuterTopFraction = flapOuterTop,
            flapOuterBottomFraction = flapOuterBottom,
            flapWidthFraction = flapWidth,
            shadowXFraction = shadowX,
            shadowAngleDeg = shadowAngleDeg,
            shadowOpacity = shadowOpacity
        )
    }

    /**
     * Determines whether a dragged page turn should commit to the target page or spring back
     * based on drag distance progress (0..1) and horizontal release velocity (px/ms).
     */
    fun shouldCommitPageTurn(
        progress: Float,
        velocityPxPerMs: Float,
        forward: Boolean
    ): Boolean {
        val directionalVelocity = if (forward) -velocityPxPerMs else velocityPxPerMs
        if (directionalVelocity >= 0.35f) return true
        if (directionalVelocity <= -0.35f) return false
        return progress >= 0.3f
    }

    /**
     * Computes ITU-R BT.601 luminance (0..255) from a packed ARGB integer without Android framework calls.
     */
    fun computeCurlPaperLuminance(argb: Int): Float {
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    /**
     * Returns true when a reader theme background is near-black/OLED and curl flaps need lifted charcoal shading.
     */
    fun isDarkPaperColor(argb: Int): Boolean = computeCurlPaperLuminance(argb) < 40f
}
