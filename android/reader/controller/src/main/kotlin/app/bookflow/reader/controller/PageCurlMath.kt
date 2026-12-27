package app.bookflow.reader.controller

import kotlin.math.PI
import kotlin.math.atan2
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
 * 1:1 Kotlin port of BookFlow v1.6.0 `pageCurlMath.ts`.
 * Computes cylindrical + corner-tilted page curl geometry driven directly by
 * drag/animation progress (0..1) and vertical touch ratio (0..1).
 */
object PageCurlMath {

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
