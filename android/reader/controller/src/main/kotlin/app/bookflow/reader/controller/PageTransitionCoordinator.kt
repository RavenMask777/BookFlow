package app.bookflow.reader.controller

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import app.bookflow.core.model.PageTransitionMode
import kotlin.math.min
import kotlin.math.roundToInt

internal fun clampAnimationSpeedMs(durationMs: Long): Long = durationMs.coerceIn(150L, 1200L)

internal fun computeTransitionEasedFraction(
    elapsedMs: Long,
    durationMs: Long,
    smoothInOut: Boolean
): Float {
    val safeDur = durationMs.coerceAtLeast(1L).toFloat()
    val t = (elapsedMs.toFloat() / safeDur).coerceIn(0f, 1f)
    return if (smoothInOut) {
        if (t < 0.5f) {
            4f * t * t * t
        } else {
            val inv = -2f * t + 2f
            1f - (inv * inv * inv) * 0.5f
        }
    } else {
        val inv = 1f - t
        1f - inv * inv
    }
}

internal fun computeDragFinishDurationMs(
    remainingFraction: Float,
    animationSpeedMs: Long
): Long {
    val base = clampAnimationSpeedMs(animationSpeedMs)
    val scaled = (remainingFraction.coerceIn(0f, 1f) * base).toLong()
    return scaled.coerceIn(120L, base)
}

internal data class PixelCopyBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/**
 * Computes a window-clipped source rectangle for PixelCopy, returning null when the
 * view lies outside the window or collapses below 2x2 px.
 */
internal fun computePixelCopySourceRect(
    viewLeftInWindow: Int,
    viewTopInWindow: Int,
    viewWidth: Int,
    viewHeight: Int,
    windowWidth: Int,
    windowHeight: Int
): PixelCopyBounds? {
    if (viewWidth < 2 || viewHeight < 2 || windowWidth < 2 || windowHeight < 2) return null
    val left = viewLeftInWindow.coerceIn(0, windowWidth)
    val top = viewTopInWindow.coerceIn(0, windowHeight)
    val right = (viewLeftInWindow + viewWidth).coerceIn(0, windowWidth)
    val bottom = (viewTopInWindow + viewHeight).coerceIn(0, windowHeight)
    if (right - left < 2 || bottom - top < 2) return null
    return PixelCopyBounds(left, top, right, bottom)
}

/**
 * Computes a center-crop source rectangle matching Compose ContentScale.Crop semantics
 * when drawing a cached background texture onto a destination viewport of [dstW] x [dstH].
 */
internal fun computeCenterCropSrcRect(
    srcW: Int,
    srcH: Int,
    dstW: Int,
    dstH: Int
): PixelCopyBounds? {
    if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) return null
    val srcAspect = srcW.toFloat() / srcH.toFloat()
    val dstAspect = dstW.toFloat() / dstH.toFloat()
    return if (srcAspect > dstAspect) {
        val cropW = (srcH.toFloat() * dstAspect).roundToInt().coerceIn(1, srcW)
        val left = (srcW - cropW) / 2
        PixelCopyBounds(left, 0, left + cropW, srcH)
    } else {
        val cropH = (srcW.toFloat() / dstAspect).roundToInt().coerceIn(1, srcH)
        val top = (srcH - cropH) / 2
        PixelCopyBounds(0, top, srcW, top + cropH)
    }
}

private fun resolveActivityWindow(context: Context?): Window? {
    var current = context
    var hops = 0
    while (current != null && hops < 12) {
        if (current is Activity) return current.window
        current = (current as? ContextWrapper)?.baseContext
        hops += 1
    }
    return null
}

/**
 * Hardware-accelerated transition container:
 * - `FADE`, `SLIDE`, `COVER`, and `SHIFT` animate GPU-layered child Views via RenderNode properties
 *   (`translationX`, `scaleX`, `scaleY`, `alpha`) with zero per-frame Canvas bitmap redraws.
 * - `CURL` renders the tapered cylindrical page-curl mesh on an internal [CurlCanvasView].
 */
class TransitionOverlayView(context: Context) : FrameLayout(context) {
    private var snapshot: Bitmap? = null
    private var lastBoundBitmap: Bitmap? = null
    private var activeIncomingView: View? = null
    private var incomingBackingView: View? = null
    private var lastBackingBgColor: Int? = null
    private var lastIncomingBgColor: Int? = null
    private var incomingOnTop: Boolean = false
    private var veilAboveSnapshot: Boolean = false
    private var mode: PageTransitionMode = PageTransitionMode.CURL
    private var forward: Boolean = true
    private var progress: Float = 0f // 0..1
    private var fingerYRatio: Float = 0.5f
    private var paperBgColor: Int = Color.WHITE
    private var opaqueBackingColor: Int? = null
    private var lastShadowForward: Boolean? = null
    private var curlAnchorYRatio: Float = PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO
    private var curlDragDeltaX: Float = Float.NaN
    private var curlDragDeltaY: Float = 0f

    private val shadowForwardDrawable = GradientDrawable(
        GradientDrawable.Orientation.LEFT_RIGHT,
        intArrayOf(Color.BLACK, Color.TRANSPARENT)
    )
    private val shadowBackwardDrawable = GradientDrawable(
        GradientDrawable.Orientation.RIGHT_LEFT,
        intArrayOf(Color.BLACK, Color.TRANSPARENT)
    )

    private val veilView = View(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        setBackgroundColor(Color.BLACK)
        alpha = 0f
        translationZ = 0f
        visibility = GONE
    }

    private val snapshotImageView = ImageView(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        scaleType = ImageView.ScaleType.FIT_XY
        // BENCH-1: Single flat bitmap — modulate alpha in the texture shader without an offscreen FBO.
        forceHasOverlappingRendering(false)
        translationZ = 0f
        visibility = GONE
    }

    private val edgeShadowView = View(context).apply {
        layoutParams = LayoutParams(MAX_EDGE_SHADOW_WIDTH_PX, ViewGroup.LayoutParams.MATCH_PARENT)
        alpha = 0f
        translationZ = 2f
        visibility = GONE
    }

    private val curlCanvasView = CurlCanvasView(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        translationZ = 3f
        visibility = GONE
    }

    init {
        visibility = GONE
        // Fixed static child order: dynamic stacking uses RenderNode translationZ (zero requestLayout).
        addView(snapshotImageView)
        addView(veilView)
        addView(edgeShadowView)
        addView(curlCanvasView)
    }

    fun attachIncomingBackingView(view: View?) {
        incomingBackingView = view
        lastBackingBgColor = null
    }

    fun updateFrame(
        bitmap: Bitmap?,
        transitionMode: PageTransitionMode,
        isForward: Boolean,
        turnProgress: Float,
        touchYRatio: Float,
        paperColor: Int,
        backingColor: Int? = null,
        incomingView: View? = null,
        dragDeltaX: Float = Float.NaN,
        dragDeltaY: Float = 0f,
        anchorYRatio: Float = PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO
    ) {
        snapshot = bitmap
        mode = transitionMode
        forward = isForward
        progress = turnProgress.coerceIn(0f, 1f)
        fingerYRatio = touchYRatio.coerceIn(0.05f, 0.95f)
        curlAnchorYRatio = anchorYRatio.coerceIn(0f, 1f)
        curlDragDeltaX = dragDeltaX
        curlDragDeltaY = dragDeltaY
        paperBgColor = paperColor
        if (opaqueBackingColor != backingColor) {
            opaqueBackingColor = backingColor
            setBackgroundColor(backingColor ?: Color.TRANSPARENT)
        }
        if (visibility != VISIBLE) {
            visibility = VISIBLE
            if (!incomingOnTop && translationZ != 1f) {
                translationZ = 1f
            }
        }

        val validBmp = bitmap?.takeIf { !it.isRecycled }
        if (validBmp == null || transitionMode == PageTransitionMode.INSTANT) {
            hideAllLayers()
            return
        }

        if (activeIncomingView !== incomingView) {
            resetIncomingView(activeIncomingView)
            activeIncomingView = incomingView
        }

        if (transitionMode == PageTransitionMode.CURL) {
            hideHardwareLayers()
            curlCanvasView.render(
                bitmap = validBmp,
                isForward = isForward,
                turnProgress = progress,
                anchorRatio = curlAnchorYRatio,
                deltaX = curlDragDeltaX,
                deltaY = curlDragDeltaY,
                paperColor = paperColor
            )
            return
        }

        // Hardware RenderNode path for FADE / SLIDE / COVER / SHIFT (zero onDraw bitmap blit,
        // no per-turn setLayerType FBO allocation churn).
        if (curlCanvasView.visibility != GONE) {
            curlCanvasView.clear()
        }
        if (snapshotImageView.visibility != VISIBLE) {
            snapshotImageView.visibility = VISIBLE
        }
        if (lastBoundBitmap !== validBmp) {
            snapshotImageView.setImageBitmap(validBmp)
            lastBoundBitmap = validBmp
        }

        val w = width.toFloat().coerceAtLeast(validBmp.width.toFloat()).coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(validBmp.height.toFloat()).coerceAtLeast(1f)
        val p = progress
        val isHeldBack = backingColor != null

        when (transitionMode) {
            PageTransitionMode.FADE -> {
                setIncomingOnTop(false)
                setVeilAboveSnapshot(false)
                veilView.visibility = GONE
                edgeShadowView.visibility = GONE
                snapshotImageView.translationX = 0f
                snapshotImageView.scaleX = 1f
                snapshotImageView.scaleY = 1f
                snapshotImageView.pivotX = w * 0.5f
                snapshotImageView.pivotY = h * 0.5f
                snapshotImageView.alpha = (1f - p).coerceIn(0f, 1f)

                incomingView?.let { iv ->
                    iv.pivotX = w * 0.5f
                    iv.pivotY = h * 0.5f
                    iv.translationX = 0f
                    iv.scaleX = 1f
                    iv.scaleY = 1f
                    // BENCH-1: Keep WebView opaque so HWUI skips a full-screen offscreen alpha FBO layer.
                    iv.alpha = 1f
                    applyIncomingBackground(iv, Color.TRANSPARENT)
                }
            }
            PageTransitionMode.SLIDE -> {
                setIncomingOnTop(false)
                setVeilAboveSnapshot(false)
                veilView.visibility = GONE
                val outTx = if (isForward) -p * w else p * w
                val inTx = if (isForward) (1f - p) * w else -(1f - p) * w

                snapshotImageView.pivotX = w * 0.5f
                snapshotImageView.pivotY = h * 0.5f
                snapshotImageView.scaleX = 1f
                snapshotImageView.scaleY = 1f
                snapshotImageView.translationX = outTx
                snapshotImageView.alpha = 1f

                incomingView?.let { iv ->
                    iv.pivotX = w * 0.5f
                    iv.pivotY = h * 0.5f
                    iv.scaleX = 1f
                    iv.scaleY = 1f
                    iv.translationX = if (isHeldBack) 0f else inTx
                    iv.alpha = 1f
                    applyIncomingBackground(iv, Color.TRANSPARENT)
                }

                val shadowAlpha = (90f / 255f) * (1f - p * 0.4f)
                updateEdgeShadow(
                    widthPx = (w * 0.045f).toInt().coerceIn(8, 26),
                    edgeX = if (isForward) w + outTx else outTx,
                    isForward = isForward,
                    shadowAlpha = shadowAlpha
                )
            }
            PageTransitionMode.COVER -> {
                if (isForward && !isHeldBack && incomingView != null) {
                    // Forward COVER: outgoing stays underneath, scales down & dims while incoming card slides over it
                    setVeilAboveSnapshot(true)
                    setIncomingOnTop(true)

                    val dimAlpha = 0.42f * p
                    if (dimAlpha > 0.004f) {
                        if (veilView.visibility != VISIBLE) veilView.visibility = VISIBLE
                        veilView.alpha = dimAlpha.coerceIn(0f, 1f)
                    } else {
                        veilView.visibility = GONE
                    }

                    val outScale = (1f - 0.06f * p).coerceIn(0.92f, 1f)
                    snapshotImageView.pivotX = w * 0.5f
                    snapshotImageView.pivotY = h * 0.5f
                    snapshotImageView.scaleX = outScale
                    snapshotImageView.scaleY = outScale
                    snapshotImageView.translationX = 0f
                    snapshotImageView.alpha = 1f

                    val inTx = (1f - p) * w
                    incomingView.pivotX = w * 0.5f
                    incomingView.pivotY = h * 0.5f
                    incomingView.scaleX = 1f
                    incomingView.scaleY = 1f
                    incomingView.translationX = inTx
                    incomingView.alpha = 1f
                    // Opaque backing prevents outgoing text from bleeding through textured themes
                    // without mutating the Chromium WebView backing store when sibling view is attached.
                    applyIncomingBacking(incomingView, paperColor, inTx, w, h)

                    val shadowAlpha = (165f / 255f) * (1f - p * 0.35f)
                    updateEdgeShadow(
                        widthPx = (w * 0.12f).toInt().coerceIn(20, MAX_EDGE_SHADOW_WIDTH_PX),
                        edgeX = inTx,
                        isForward = false,
                        shadowAlpha = shadowAlpha
                    )
                } else {
                    // Backward COVER (or held cross-chapter start): outgoing card slides off right, uncovering incoming underneath
                    setIncomingOnTop(false)
                    setVeilAboveSnapshot(false)

                    val veilAlpha = 0.42f * (1f - p)
                    if (veilAlpha > 0.004f) {
                        if (veilView.visibility != VISIBLE) veilView.visibility = VISIBLE
                        veilView.alpha = veilAlpha.coerceIn(0f, 1f)
                    } else {
                        veilView.visibility = GONE
                    }

                    val outTx = if (isForward) -p * w else p * w
                    snapshotImageView.pivotX = w * 0.5f
                    snapshotImageView.pivotY = h * 0.5f
                    snapshotImageView.scaleX = 1f
                    snapshotImageView.scaleY = 1f
                    snapshotImageView.translationX = outTx
                    snapshotImageView.alpha = 1f

                    incomingView?.let { iv ->
                        val inScale = if (isHeldBack) 1f else (0.94f + 0.06f * p).coerceIn(0.92f, 1f)
                        iv.pivotX = w * 0.5f
                        iv.pivotY = h * 0.5f
                        iv.scaleX = inScale
                        iv.scaleY = inScale
                        iv.translationX = 0f
                        iv.alpha = 1f
                        applyIncomingBackground(iv, Color.TRANSPARENT)
                    }

                    val shadowAlpha = (165f / 255f) * (1f - p * 0.35f)
                    updateEdgeShadow(
                        widthPx = (w * 0.12f).toInt().coerceIn(20, 60),
                        edgeX = if (isForward) w + outTx else outTx,
                        isForward = isForward,
                        shadowAlpha = shadowAlpha
                    )
                }
            }
            PageTransitionMode.SHIFT -> {
                setIncomingOnTop(false)
                setVeilAboveSnapshot(false)
                veilView.visibility = GONE

                val outTx = if (isForward) -p * w else p * w
                snapshotImageView.pivotX = w * 0.5f
                snapshotImageView.pivotY = h * 0.5f
                snapshotImageView.scaleX = 1f
                snapshotImageView.scaleY = 1f
                snapshotImageView.translationX = outTx
                snapshotImageView.alpha = (1f - 0.35f * p).coerceIn(0f, 1f)

                incomingView?.let { iv ->
                    val inTx = if (isHeldBack) 0f else if (isForward) (1f - p) * w * 0.28f else -(1f - p) * w * 0.28f
                    val inScale = if (isHeldBack) 1f else (0.96f + 0.04f * p).coerceIn(0.94f, 1f)
                    iv.pivotX = w * 0.5f
                    iv.pivotY = h * 0.5f
                    iv.scaleX = inScale
                    iv.scaleY = inScale
                    iv.translationX = inTx
                    // BENCH-1: Keep WebView opaque so SHIFT depth parallax avoids an extra offscreen alpha FBO.
                    iv.alpha = 1f
                    applyIncomingBackground(iv, Color.TRANSPARENT)
                }

                val shadowAlpha = (110f / 255f) * (1f - p * 0.5f)
                updateEdgeShadow(
                    widthPx = (w * 0.08f).toInt().coerceIn(14, 42),
                    edgeX = if (isForward) w + outTx else outTx,
                    isForward = isForward,
                    shadowAlpha = shadowAlpha
                )
            }
            PageTransitionMode.INSTANT, PageTransitionMode.CURL -> Unit
        }
    }

    private fun setIncomingOnTop(onTop: Boolean) {
        if (incomingOnTop == onTop) return
        incomingOnTop = onTop
        val iv = activeIncomingView
        if (onTop) {
            translationZ = 0f
            incomingBackingView?.translationZ = 1f
            iv?.translationZ = 2f
        } else {
            iv?.translationZ = 0f
            incomingBackingView?.translationZ = 0f
            translationZ = if (visibility == VISIBLE) 1f else 0f
            hideIncomingBacking()
        }
    }

    private fun setVeilAboveSnapshot(above: Boolean) {
        if (veilAboveSnapshot == above) return
        veilAboveSnapshot = above
        veilView.translationZ = if (above) 1f else 0f
    }

    private fun applyIncomingBacking(view: View, color: Int, tx: Float, w: Float, h: Float) {
        val backing = incomingBackingView
        if (backing != null && backing.parent === parent) {
            if (lastBackingBgColor != color) {
                lastBackingBgColor = color
                backing.setBackgroundColor(color)
            }
            if (backing.visibility != VISIBLE) {
                backing.visibility = VISIBLE
            }
            backing.pivotX = w * 0.5f
            backing.pivotY = h * 0.5f
            backing.translationX = tx
            backing.scaleX = 1f
            backing.scaleY = 1f
            backing.alpha = 1f
            backing.translationZ = 1f
            applyIncomingBackground(view, Color.TRANSPARENT)
        } else {
            applyIncomingBackground(view, color)
        }
    }

    private fun hideIncomingBacking() {
        incomingBackingView?.let { backing ->
            if (backing.visibility != GONE) {
                backing.visibility = GONE
                backing.translationX = 0f
                backing.scaleX = 1f
                backing.scaleY = 1f
                backing.alpha = 1f
                backing.translationZ = 0f
            }
        }
    }

    private fun applyIncomingBackground(view: View, color: Int) {
        if (lastIncomingBgColor != color) {
            lastIncomingBgColor = color
            view.setBackgroundColor(color)
        }
    }

    private fun resetIncomingView(view: View?) {
        if (view != null) {
            view.translationX = 0f
            view.translationZ = 0f
            view.scaleX = 1f
            view.scaleY = 1f
            view.alpha = 1f
            if (view.width > 0 && view.height > 0) {
                view.pivotX = view.width * 0.5f
                view.pivotY = view.height * 0.5f
            }
            if (lastIncomingBgColor != null && lastIncomingBgColor != Color.TRANSPARENT) {
                view.setBackgroundColor(Color.TRANSPARENT)
            }
        }
        hideIncomingBacking()
        lastIncomingBgColor = null
        incomingOnTop = false
        translationZ = if (visibility == VISIBLE) 1f else 0f
    }

    private fun updateEdgeShadow(widthPx: Int, edgeX: Float, isForward: Boolean, shadowAlpha: Float) {
        if (shadowAlpha <= 0.004f) {
            edgeShadowView.visibility = GONE
            return
        }
        val clampedWidth = widthPx.coerceIn(1, MAX_EDGE_SHADOW_WIDTH_PX).toFloat()
        if (lastShadowForward != isForward) {
            lastShadowForward = isForward
            edgeShadowView.background = if (isForward) shadowForwardDrawable else shadowBackwardDrawable
        }
        if (edgeShadowView.visibility != VISIBLE) {
            edgeShadowView.visibility = VISIBLE
        }
        val baseW = MAX_EDGE_SHADOW_WIDTH_PX.toFloat()
        edgeShadowView.pivotX = if (isForward) 0f else baseW
        edgeShadowView.scaleX = clampedWidth / baseW
        edgeShadowView.translationX = if (isForward) edgeX else edgeX - baseW
        edgeShadowView.alpha = shadowAlpha.coerceIn(0f, 1f)
    }

    private fun hideHardwareLayers() {
        setVeilAboveSnapshot(false)
        resetIncomingView(activeIncomingView)
        veilView.visibility = GONE
        veilView.alpha = 0f
        edgeShadowView.visibility = GONE
        edgeShadowView.alpha = 0f
        if (snapshotImageView.visibility != GONE) {
            snapshotImageView.visibility = GONE
            snapshotImageView.setImageBitmap(null)
            snapshotImageView.translationX = 0f
            snapshotImageView.scaleX = 1f
            snapshotImageView.scaleY = 1f
            snapshotImageView.alpha = 1f
        }
        lastBoundBitmap = null
    }

    private fun hideAllLayers() {
        hideHardwareLayers()
        if (curlCanvasView.visibility != GONE) {
            curlCanvasView.clear()
        }
    }

    fun clear() {
        snapshot = null
        progress = 0f
        opaqueBackingColor = null
        setBackgroundColor(Color.TRANSPARENT)
        hideAllLayers()
        activeIncomingView = null
        translationZ = 0f
        visibility = GONE
    }

    companion object {
        internal const val MAX_EDGE_SHADOW_WIDTH_PX = 60
    }

    private class CurlCanvasView(context: Context) : View(context) {
        private var snapshot: Bitmap? = null
        private var forward: Boolean = true
        private var progress: Float = 0f
        private var anchorYRatio: Float = PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO
        private var dragDeltaX: Float = Float.NaN
        private var dragDeltaY: Float = 0f
        private var paperBgColor: Int = Color.WHITE

        private val curlBuffer = Curl2DBuffer()
        private val reflectValues = FloatArray(9)
        private val frontPath = Path()
        private val revPath = Path()
        private val flapPath = Path()
        private val flapColors = IntArray(4)
        private val flapStops = floatArrayOf(0f, 0.35f, 0.78f, 1f)
        private var cachedShadeSourceColor: Int = Int.MIN_VALUE
        private var cachedIsDarkPaper: Boolean = false
        private var cachedDarkCrease: Int = Color.GRAY
        private var cachedHighlight: Int = Color.WHITE
        private var cachedBaseTone: Int = Color.LTGRAY

        // BENCH-1: Unfiltered 1:1 front draw avoids bilinear texture sampling; keep filtering for rotated flap.
        private val frontBitmapPaint = Paint(0)
        private val flapBitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
        private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val flapPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // Tight crease contact shadow fading perpendicularly (+n̂) onto the revealed page
        private val contactShadowShader = LinearGradient(
            0f, 0f, 1f, 0f,
            intArrayOf(
                Color.argb(255, 0, 0, 0),
                Color.argb(118, 0, 0, 0),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.26f, 1f),
            Shader.TileMode.CLAMP
        )
        private val shaderMatrix = Matrix()
        private val flapMirrorMatrix = Matrix()
        private var cachedFlapShaderKey: Long = Long.MIN_VALUE
        private var cachedFlapShader: LinearGradient? = null

        init {
            setWillNotDraw(false)
            visibility = GONE
        }

        fun render(
            bitmap: Bitmap,
            isForward: Boolean,
            turnProgress: Float,
            anchorRatio: Float,
            deltaX: Float,
            deltaY: Float,
            paperColor: Int
        ) {
            snapshot = bitmap
            forward = isForward
            progress = turnProgress
            anchorYRatio = anchorRatio
            dragDeltaX = deltaX
            dragDeltaY = deltaY
            paperBgColor = paperColor
            if (visibility != VISIBLE) {
                visibility = VISIBLE
            }
            invalidate()
        }

        fun clear() {
            snapshot = null
            progress = 0f
            dragDeltaX = Float.NaN
            dragDeltaY = 0f
            curlBuffer.reset()
            visibility = GONE
        }

        private fun ensurePaperShades(color: Int) {
            if (cachedShadeSourceColor == color) return
            cachedShadeSourceColor = color
            cachedFlapShaderKey = Long.MIN_VALUE
            val r = Color.red(color)
            val g = Color.green(color)
            val b = Color.blue(color)
            if (PageCurlMath.isDarkPaperColor(color)) {
                // N1-9: Matte OLED charcoal underside (#141417 -> #28282E -> #202025 -> #141417)
                cachedIsDarkPaper = true
                cachedDarkCrease = Color.rgb(0x14, 0x14, 0x17)
                cachedBaseTone = Color.rgb(0x20, 0x20, 0x25)
                cachedHighlight = Color.rgb(0x28, 0x28, 0x2E)
            } else {
                cachedIsDarkPaper = false
                cachedDarkCrease = Color.rgb((r * 0.76f).toInt(), (g * 0.76f).toInt(), (b * 0.76f).toInt())
                cachedHighlight = Color.rgb(
                    min(255, (r * 0.94f + 22).toInt()),
                    min(255, (g * 0.94f + 22).toInt()),
                    min(255, (b * 0.94f + 22).toInt())
                )
                cachedBaseTone = Color.rgb((r * 0.90f).toInt(), (g * 0.90f).toInt(), (b * 0.90f).toInt())
            }
        }

        private fun fillPolygonPath(path: Path, xs: FloatArray, ys: FloatArray, count: Int) {
            path.reset()
            if (count < 3) return
            path.moveTo(xs[0], ys[0])
            for (i in 1 until count) {
                path.lineTo(xs[i], ys[i])
            }
            path.close()
        }

        private fun applyRotatedShadowGradient(
            midX: Float,
            midY: Float,
            angleDeg: Float,
            castSpan: Float,
            alpha: Int
        ) {
            shaderMatrix.setScale(castSpan.coerceAtLeast(2f), 1f)
            shaderMatrix.postRotate(angleDeg)
            shaderMatrix.postTranslate(midX, midY)
            contactShadowShader.setLocalMatrix(shaderMatrix)
            shadowPaint.shader = contactShadowShader
            shadowPaint.alpha = alpha.coerceIn(0, 255)
        }

        private fun applyRotatedFlapGradient(
            midX: Float,
            midY: Float,
            angleDeg: Float,
            flapSpan: Float,
            paperColor: Int
        ) {
            ensurePaperShades(paperColor)
            val key = paperColor.toLong()
            var shader = cachedFlapShader
            if (shader == null || cachedFlapShaderKey != key) {
                // Stop 0 sits directly on the crease line; stop 1 sits at the outer curled edge (-n̂).
                flapColors[0] = cachedDarkCrease
                flapColors[1] = cachedHighlight
                flapColors[2] = cachedBaseTone
                flapColors[3] = cachedDarkCrease
                shader = LinearGradient(0f, 0f, 1f, 0f, flapColors, flapStops, Shader.TileMode.CLAMP)
                cachedFlapShader = shader
                cachedFlapShaderKey = key
            }
            shaderMatrix.setScale(flapSpan.coerceAtLeast(2f), 1f)
            shaderMatrix.postRotate(angleDeg + 180f)
            shaderMatrix.postTranslate(midX, midY)
            shader.setLocalMatrix(shaderMatrix)
            flapPaint.shader = shader
            flapPaint.alpha = 255
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val bmp = snapshot ?: return
            if (bmp.isRecycled) return
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 1f || h <= 1f) return

            ensurePaperShades(paperBgColor)

            PageCurlMath.computeCornerCurl2D(
                width = w,
                height = h,
                forward = forward,
                rawProgress = progress,
                anchorY = anchorYRatio * h,
                dragDeltaX = dragDeltaX,
                dragDeltaY = dragDeltaY,
                out = curlBuffer
            )

            if (!curlBuffer.active) {
                if (curlBuffer.flatCount >= 4) {
                    frontBitmapPaint.alpha = 255
                    canvas.drawBitmap(bmp, 0f, 0f, frontBitmapPaint)
                }
                return
            }

            // 1. Outgoing front page clipped against the crease half-plane (P - M) · n̂ <= 0
            if (curlBuffer.flatCount >= 3) {
                fillPolygonPath(frontPath, curlBuffer.flatX, curlBuffer.flatY, curlBuffer.flatCount)
                canvas.save()
                canvas.clipPath(frontPath)
                frontBitmapPaint.alpha = 255
                canvas.drawBitmap(bmp, 0f, 0f, frontBitmapPaint)
                canvas.restore()
            }

            // 2. Rotated tight crease contact shadow cast onto revealed page (P - M) · n̂ >= 0
            val shadowBase = if (cachedIsDarkPaper) 172f else 128f
            val shadowAlpha = (curlBuffer.shadowOpacity * shadowBase).toInt().coerceIn(0, 180)
            if (shadowAlpha > 0 && curlBuffer.revealedCount >= 3) {
                fillPolygonPath(revPath, curlBuffer.revealedX, curlBuffer.revealedY, curlBuffer.revealedCount)
                val castSpan = (w * 0.14f).coerceIn(24f, 80f)
                applyRotatedShadowGradient(
                    midX = curlBuffer.midX,
                    midY = curlBuffer.midY,
                    angleDeg = curlBuffer.shadowAngleDeg,
                    castSpan = castSpan,
                    alpha = shadowAlpha
                )
                canvas.drawPath(revPath, shadowPaint)
            }

            // 3. Reflected curled underside paper flap (zero-alloc Sutherland-Hodgman polygon)
            if (curlBuffer.flapCount >= 3 && curlBuffer.flapSpanPx > 1f) {
                fillPolygonPath(flapPath, curlBuffer.flapX, curlBuffer.flapY, curlBuffer.flapCount)

                // Matte underside gradient rotated perpendicular to the angled crease
                applyRotatedFlapGradient(
                    midX = curlBuffer.midX,
                    midY = curlBuffer.midY,
                    angleDeg = curlBuffer.shadowAngleDeg,
                    flapSpan = curlBuffer.flapSpanPx,
                    paperColor = paperBgColor
                )
                canvas.drawPath(flapPath, flapPaint)

                // N1-7: True 2D line-reflection matrix across crease (P - M) · n̂ = 0
                curlBuffer.writeReflectMatrixValues(reflectValues)
                flapMirrorMatrix.setValues(reflectValues)
                canvas.save()
                canvas.clipPath(flapPath)
                // N1-9: Subtle underside bleed-through (26 on OLED dark, 30 on light paper)
                flapBitmapPaint.alpha = if (cachedIsDarkPaper) 26 else 30
                canvas.drawBitmap(bmp, flapMirrorMatrix, flapBitmapPaint)
                canvas.restore()

                // N1-9: Subtle hairline edge only (max alpha 24 on dark OLED — no lavender seam glow)
                seamPaint.color = if (cachedIsDarkPaper) {
                    Color.argb((24f * curlBuffer.shadowOpacity).toInt().coerceIn(0, 24), 208, 208, 220)
                } else {
                    Color.argb((42f * curlBuffer.shadowOpacity).toInt().coerceIn(0, 42), 0, 0, 0)
                }
                canvas.drawPath(flapPath, seamPaint)
            }
        }
    }
}

/**
 * Coordinates native Kotlin page-turn transitions (both tap/key turns and interactive finger drag)
 * using an outgoing hardware-accelerated bitmap snapshot rendered via TransitionOverlayView.
 *
 * Uses Choreographer frame timestamps anchored on the FIRST rendered frame after commitNewPage(),
 * so WebView capture/commit latency never eats into the configured duration and system animator
 * duration scaling cannot collapse transitions to instant jumps.
 */
class PageTransitionCoordinator(private val overlayView: TransitionOverlayView) {

    @Volatile
    var lastCaptureMs: Double? = null
        private set

    var onCaptureDurationMs: ((Double) -> Unit)? = null
    var onCaptureTiming: ((Double, Long, Long) -> Unit)? = null
    var onCaptureTimingWithPath: ((Double, Long, Long, Boolean) -> Unit)? = null
    /**
     * Supplies the cached reader background texture bitmap and effective alpha (0..1)
     * so software page-turn snapshots composite the same texture shown behind transparent WebViews.
     * Returned bitmaps remain owned by the caller's cache and are never recycled here.
     */
    var backgroundTextureProvider: (() -> Pair<Bitmap, Float>?)? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val snapshotPool = arrayOfNulls<Bitmap>(2)
    private val retiredBitmaps = ArrayList<Bitmap>(2)
    private var nextSnapshotSlot = 0
    private val captureCanvas = Canvas()
    private val bgTexturePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val bgTextureSrcRect = Rect()
    private val bgTextureDstRect = Rect()
    private val captureLocationInWindow = IntArray(2)
    private val captureSrcRect = Rect()
    private var activeCaptureToken: Long = 0L
    private var pendingCaptureBitmap: Bitmap? = null
    private var activeAnimationBitmap: Bitmap? = null
    private var activeFrameCallback: Choreographer.FrameCallback? = null

    fun attachIncomingBackingView(view: View?) {
        overlayView.attachIncomingBackingView(view)
    }

    // Interactive drag session state
    private var dragActive = false
    private var dragIsCrossChapter = false
    private var dragBitmap: Bitmap? = null
    private var dragIncomingView: View? = null
    private var dragMode: PageTransitionMode = PageTransitionMode.CURL
    private var dragForward = true
    private var dragProgress = 0f
    private var dragYRatio = 0.5f
    private var dragAnchorYRatio = PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO
    private var dragDeltaX = 0f
    private var dragDeltaY = 0f
    private var dragViewportWidth = 1
    private var dragPaperColor = Color.WHITE
    private var dragCommitAction: (() -> Unit)? = null
    private var dragRevertAction: (() -> Unit)? = null
    private var dragCommitComplete: (() -> Unit)? = null

    // Async cross-chapter hold/reveal state
    private var pendingChapterActive = false
    private var pendingChapterBitmap: Bitmap? = null
    private var pendingChapterIncomingView: View? = null
    private var pendingChapterMode: PageTransitionMode = PageTransitionMode.CURL
    private var pendingChapterForward = true
    private var pendingChapterFromProgress = 0f
    private var pendingChapterYRatio = 0.5f
    private var pendingChapterAnchorYRatio = PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO
    private var pendingChapterFromDeltaX = Float.NaN
    private var pendingChapterFromDeltaY = 0f
    private var pendingChapterTargetDeltaX = Float.NaN
    private var pendingChapterPaperColor = Color.WHITE
    private var pendingChapterDurationMs = 320L
    private var pendingChapterSmoothInOut = true
    private var pendingChapterComplete: (() -> Unit)? = null
    private var pendingTimeoutRunnable: Runnable? = null

    val isDragging: Boolean
        get() = dragActive

    val isWaitingForChapterReveal: Boolean
        get() = pendingChapterActive

    val isTransitionActive: Boolean
        get() = dragActive || pendingChapterActive || activeFrameCallback != null

    fun captureAndAnimateTransition(
        contentView: View,
        mode: PageTransitionMode,
        forward: Boolean,
        durationMs: Long = 320L,
        paperBgColor: Int = Color.WHITE,
        hasBackgroundTexture: Boolean = false,
        allowPixelCopy: Boolean = false,
        commitNewPage: () -> Unit,
        onTransitionComplete: () -> Unit
    ) {
        cancel()
        val w = contentView.width
        val h = contentView.height
        val safeDuration = clampAnimationSpeedMs(durationMs)
        if (mode == PageTransitionMode.INSTANT || w <= 0 || h <= 0) {
            commitNewPage()
            onTransitionComplete()
            return
        }

        val startAnimator: (Bitmap?) -> Unit = { captured ->
            commitNewPage()
            if (captured == null) {
                onTransitionComplete()
            } else {
                // N1-10: Seed tap turns with lower-corner anchor (0.85 * h) for a natural peel arc
                val anchorRatio = if (mode == PageTransitionMode.CURL) PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO else 0.5f
                runProgressAnimator(
                    bmp = captured,
                    mode = mode,
                    forward = forward,
                    fromProgress = 0f,
                    toProgress = 1f,
                    durationMs = safeDuration,
                    touchYRatio = anchorRatio,
                    paperBgColor = paperBgColor,
                    backingColor = null,
                    smoothInOut = true,
                    incomingView = contentView,
                    anchorYRatio = anchorRatio,
                    fromDeltaX = Float.NaN,
                    fromDeltaY = 0f,
                    toDeltaX = Float.NaN,
                    onEnd = {
                        overlayView.clear()
                        onTransitionComplete()
                    }
                )
            }
        }

        if (allowPixelCopy && tryCaptureWithPixelCopy(contentView, w, h, paperBgColor, hasBackgroundTexture, startAnimator)) {
            return
        }

        startAnimator(captureBitmap(contentView, w, h, paperBgColor, preferArgb8888 = hasBackgroundTexture))
    }

    fun captureAndHoldForChapterTransition(
        contentView: View,
        mode: PageTransitionMode,
        forward: Boolean,
        durationMs: Long = 320L,
        paperBgColor: Int = Color.WHITE,
        hasBackgroundTexture: Boolean = false,
        onTransitionComplete: () -> Unit
    ): Boolean {
        cancel()
        val w = contentView.width
        val h = contentView.height
        if (mode == PageTransitionMode.INSTANT || w <= 0 || h <= 0) {
            return false
        }
        val captured = captureBitmap(contentView, w, h, paperBgColor, preferArgb8888 = hasBackgroundTexture) ?: return false
        val anchorRatio = if (mode == PageTransitionMode.CURL) PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO else 0.5f
        pendingChapterActive = true
        pendingChapterBitmap = captured
        pendingChapterIncomingView = contentView
        pendingChapterMode = mode
        pendingChapterForward = forward
        pendingChapterFromProgress = 0f
        pendingChapterYRatio = anchorRatio
        pendingChapterAnchorYRatio = anchorRatio
        pendingChapterFromDeltaX = Float.NaN
        pendingChapterFromDeltaY = 0f
        pendingChapterTargetDeltaX = Float.NaN
        pendingChapterPaperColor = paperBgColor
        pendingChapterDurationMs = clampAnimationSpeedMs(durationMs)
        pendingChapterSmoothInOut = true
        pendingChapterComplete = onTransitionComplete

        overlayView.updateFrame(
            bitmap = captured,
            transitionMode = mode,
            isForward = forward,
            turnProgress = 0f,
            touchYRatio = anchorRatio,
            paperColor = paperBgColor,
            backingColor = paperBgColor,
            incomingView = contentView,
            dragDeltaX = Float.NaN,
            dragDeltaY = 0f,
            anchorYRatio = anchorRatio
        )
        schedulePendingChapterTimeout()
        return true
    }

    fun revealPendingChapterTransition() {
        if (!pendingChapterActive) return
        clearPendingTimeout()
        pendingChapterActive = false
        val bmp = pendingChapterBitmap
        val incoming = pendingChapterIncomingView
        val mode = pendingChapterMode
        val forward = pendingChapterForward
        val fromProgress = pendingChapterFromProgress
        val dur = pendingChapterDurationMs
        val yRatio = pendingChapterYRatio
        val anchorRatio = pendingChapterAnchorYRatio
        val fromDx = pendingChapterFromDeltaX
        val fromDy = pendingChapterFromDeltaY
        val toDx = pendingChapterTargetDeltaX
        val paper = pendingChapterPaperColor
        val smooth = pendingChapterSmoothInOut
        val complete = pendingChapterComplete
        pendingChapterBitmap = null
        pendingChapterIncomingView = null
        pendingChapterComplete = null

        if (bmp == null || bmp.isRecycled) {
            overlayView.clear()
            complete?.invoke()
            return
        }

        runProgressAnimator(
            bmp = bmp,
            mode = mode,
            forward = forward,
            fromProgress = fromProgress,
            toProgress = 1f,
            durationMs = dur,
            touchYRatio = yRatio,
            paperBgColor = paper,
            backingColor = null,
            smoothInOut = smooth,
            incomingView = incoming,
            anchorYRatio = anchorRatio,
            fromDeltaX = fromDx,
            fromDeltaY = fromDy,
            toDeltaX = toDx,
            onEnd = {
                overlayView.clear()
                complete?.invoke()
            }
        )
    }

    fun beginInteractiveDrag(
        contentView: View,
        mode: PageTransitionMode,
        forward: Boolean,
        touchYRatio: Float,
        paperBgColor: Int,
        isCrossChapter: Boolean = false,
        hasBackgroundTexture: Boolean = false,
        initialDeltaX: Float = 0f,
        initialDeltaY: Float = 0f,
        downY: Float = Float.NaN,
        commitNewPage: () -> Unit,
        revertOldPage: () -> Unit,
        onCommitComplete: () -> Unit
    ): Boolean {
        cancel()
        val w = contentView.width
        val h = contentView.height
        if (mode == PageTransitionMode.INSTANT || w <= 0 || h <= 0) {
            return false
        }
        val captured = captureBitmap(contentView, w, h, paperBgColor, preferArgb8888 = hasBackgroundTexture) ?: return false
        if (!isCrossChapter) {
            commitNewPage()
        }

        val resolvedTouchY = if (downY.isNaN()) touchYRatio * h.toFloat() else downY
        val anchorY = PageCurlMath.resolveCurlAnchorY(
            touchY = resolvedTouchY,
            height = h.toFloat(),
            deltaY = initialDeltaY,
            isTapTurn = false
        )
        val anchorRatio = (anchorY / h.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

        dragActive = true
        dragIsCrossChapter = isCrossChapter
        dragBitmap = captured
        dragIncomingView = contentView
        dragMode = mode
        dragForward = forward
        dragProgress = 0.01f
        dragYRatio = touchYRatio.coerceIn(0.05f, 0.95f)
        dragAnchorYRatio = anchorRatio
        dragDeltaX = initialDeltaX
        dragDeltaY = initialDeltaY
        dragViewportWidth = w
        dragPaperColor = paperBgColor
        dragCommitAction = if (isCrossChapter) commitNewPage else null
        dragRevertAction = revertOldPage
        dragCommitComplete = onCommitComplete

        overlayView.updateFrame(
            bitmap = captured,
            transitionMode = mode,
            isForward = forward,
            turnProgress = dragProgress,
            touchYRatio = dragYRatio,
            paperColor = paperBgColor,
            backingColor = if (isCrossChapter) paperBgColor else null,
            incomingView = contentView,
            dragDeltaX = dragDeltaX,
            dragDeltaY = dragDeltaY,
            anchorYRatio = dragAnchorYRatio
        )
        return true
    }

    fun updateInteractiveDrag(
        deltaX: Float,
        touchYRatio: Float,
        viewportWidth: Int,
        deltaY: Float = 0f
    ) {
        if (!dragActive) return
        val w = viewportWidth.coerceAtLeast(1).toFloat()
        val raw = if (dragForward) (-deltaX / w) else (deltaX / w)
        dragProgress = raw.coerceIn(0f, 0.98f)
        dragYRatio = touchYRatio.coerceIn(0.05f, 0.95f)
        dragDeltaX = deltaX
        dragDeltaY = deltaY
        dragViewportWidth = viewportWidth.coerceAtLeast(1)
        overlayView.updateFrame(
            bitmap = dragBitmap,
            transitionMode = dragMode,
            isForward = dragForward,
            turnProgress = dragProgress,
            touchYRatio = dragYRatio,
            paperColor = dragPaperColor,
            backingColor = if (dragIsCrossChapter) dragPaperColor else null,
            incomingView = dragIncomingView,
            dragDeltaX = dragDeltaX,
            dragDeltaY = dragDeltaY,
            anchorYRatio = dragAnchorYRatio
        )
    }

    fun finishInteractiveDrag(velocityPxPerMs: Float, animationSpeedMs: Long) {
        if (!dragActive) return
        val bmp = dragBitmap
        val incoming = dragIncomingView
        val mode = dragMode
        val forward = dragForward
        val p = dragProgress
        val yRatio = dragYRatio
        val anchorRatio = dragAnchorYRatio
        val releaseDx = dragDeltaX
        val releaseDy = dragDeltaY
        val vpWidth = dragViewportWidth.coerceAtLeast(1).toFloat()
        val paper = dragPaperColor
        val crossChapter = dragIsCrossChapter
        val commitAction = dragCommitAction
        val revert = dragRevertAction
        val complete = dragCommitComplete

        dragActive = false
        dragIsCrossChapter = false
        dragBitmap = null
        dragIncomingView = null
        dragCommitAction = null
        dragRevertAction = null
        dragCommitComplete = null

        val commit = PageCurlMath.shouldCommitPageTurn(p, velocityPxPerMs, forward)
        val remaining = if (commit) (1f - p) else p
        val dur = computeDragFinishDurationMs(remaining, animationSpeedMs)
        val targetDx = if (commit) (if (forward) -vpWidth else vpWidth) else 0f

        if (crossChapter && commit) {
            if (bmp == null || bmp.isRecycled) {
                overlayView.clear()
                commitAction?.invoke()
                complete?.invoke()
                return
            }
            pendingChapterActive = true
            pendingChapterBitmap = bmp
            pendingChapterIncomingView = incoming
            pendingChapterMode = mode
            pendingChapterForward = forward
            pendingChapterFromProgress = p
            pendingChapterYRatio = yRatio
            pendingChapterAnchorYRatio = anchorRatio
            pendingChapterFromDeltaX = releaseDx
            pendingChapterFromDeltaY = releaseDy
            pendingChapterTargetDeltaX = targetDx
            pendingChapterPaperColor = paper
            pendingChapterDurationMs = dur
            pendingChapterSmoothInOut = false
            pendingChapterComplete = complete

            overlayView.updateFrame(
                bitmap = bmp,
                transitionMode = mode,
                isForward = forward,
                turnProgress = p,
                touchYRatio = yRatio,
                paperColor = paper,
                backingColor = paper,
                incomingView = incoming,
                dragDeltaX = releaseDx,
                dragDeltaY = releaseDy,
                anchorYRatio = anchorRatio
            )
            schedulePendingChapterTimeout()
            commitAction?.invoke()
            return
        }

        if (bmp == null || bmp.isRecycled) {
            if (!commit) revert?.invoke() else complete?.invoke()
            overlayView.clear()
            return
        }

        runProgressAnimator(
            bmp = bmp,
            mode = mode,
            forward = forward,
            fromProgress = p,
            toProgress = if (commit) 1f else 0f,
            durationMs = dur,
            touchYRatio = yRatio,
            paperBgColor = paper,
            backingColor = if (crossChapter) paper else null,
            smoothInOut = false,
            incomingView = incoming,
            anchorYRatio = anchorRatio,
            fromDeltaX = releaseDx,
            fromDeltaY = releaseDy,
            toDeltaX = targetDx,
            onEnd = {
                overlayView.clear()
                if (commit) complete?.invoke() else if (!crossChapter) revert?.invoke()
            }
        )
    }

    private fun schedulePendingChapterTimeout() {
        clearPendingTimeout()
        val runnable = Runnable {
            if (pendingChapterActive) {
                revealPendingChapterTransition()
            }
        }
        pendingTimeoutRunnable = runnable
        mainHandler.postDelayed(runnable, 1500L)
    }

    private fun clearPendingTimeout() {
        pendingTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingTimeoutRunnable = null
    }

    private fun runProgressAnimator(
        bmp: Bitmap,
        mode: PageTransitionMode,
        forward: Boolean,
        fromProgress: Float,
        toProgress: Float,
        durationMs: Long,
        touchYRatio: Float,
        paperBgColor: Int,
        backingColor: Int?,
        smoothInOut: Boolean,
        incomingView: View? = null,
        anchorYRatio: Float = PageCurlMath.DEFAULT_CORNER_ANCHOR_RATIO,
        fromDeltaX: Float = Float.NaN,
        fromDeltaY: Float = 0f,
        toDeltaX: Float = Float.NaN,
        onEnd: () -> Unit
    ) {
        val choreographer = Choreographer.getInstance()
        activeFrameCallback?.let { choreographer.removeFrameCallback(it) }
        activeFrameCallback = null
        activeAnimationBitmap = bmp

        val interpolateDrag = !fromDeltaX.isNaN() && !toDeltaX.isNaN()

        // Draw initial frame immediately so the outgoing sheet covers the new page before next vsync
        overlayView.updateFrame(
            bitmap = bmp,
            transitionMode = mode,
            isForward = forward,
            turnProgress = fromProgress,
            touchYRatio = touchYRatio,
            paperColor = paperBgColor,
            backingColor = backingColor,
            incomingView = incomingView,
            dragDeltaX = if (interpolateDrag) fromDeltaX else Float.NaN,
            dragDeltaY = if (interpolateDrag) fromDeltaY else 0f,
            anchorYRatio = anchorYRatio
        )

        var startNanos = -1L
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (activeFrameCallback !== this) return
                if (startNanos < 0L) {
                    startNanos = frameTimeNanos
                    choreographer.postFrameCallback(this)
                    return
                }
                val elapsedMs = ((frameTimeNanos - startNanos) / 1_000_000L).coerceAtLeast(0L)
                if (elapsedMs >= durationMs) {
                    activeFrameCallback = null
                    activeAnimationBitmap = null
                    onEnd()
                    recycleRetiredBitmaps()
                    trimIdleSnapshotPool()
                } else {
                    val eased = computeTransitionEasedFraction(elapsedMs, durationMs, smoothInOut)
                    val cur = fromProgress + (toProgress - fromProgress) * eased
                    val curDx = if (interpolateDrag) fromDeltaX + (toDeltaX - fromDeltaX) * eased else Float.NaN
                    val curDy = if (interpolateDrag) fromDeltaY * (1f - eased) else 0f
                    overlayView.updateFrame(
                        bitmap = bmp,
                        transitionMode = mode,
                        isForward = forward,
                        turnProgress = cur,
                        touchYRatio = touchYRatio,
                        paperColor = paperBgColor,
                        backingColor = backingColor,
                        incomingView = incomingView,
                        dragDeltaX = curDx,
                        dragDeltaY = curDy,
                        anchorYRatio = anchorYRatio
                    )
                    choreographer.postFrameCallback(this)
                }
            }
        }
        activeFrameCallback = callback
        choreographer.postFrameCallback(callback)
    }

    private fun tryCaptureWithPixelCopy(
        contentView: View,
        w: Int,
        h: Int,
        paperBgColor: Int,
        preferArgb8888: Boolean,
        onCaptured: (Bitmap?) -> Unit
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        if (!contentView.isAttachedToWindow || overlayView.visibility == View.VISIBLE) return false
        val window = resolveActivityWindow(contentView.context) ?: return false
        val decor = window.decorView
        contentView.getLocationInWindow(captureLocationInWindow)
        val bounds = computePixelCopySourceRect(
            viewLeftInWindow = captureLocationInWindow[0],
            viewTopInWindow = captureLocationInWindow[1],
            viewWidth = w,
            viewHeight = h,
            windowWidth = decor.width,
            windowHeight = decor.height
        ) ?: return false
        // PixelCopy only supports exact view-aligned dimensions when unclipped inside the window.
        if (bounds.width != w || bounds.height != h) return false

        captureSrcRect.set(bounds.left, bounds.top, bounds.right, bounds.bottom)
        val token = ++activeCaptureToken
        val t0 = System.nanoTime()
        val destBmp = runCatching {
            acquireBitmap(w, h, Bitmap.Config.ARGB_8888)
        }.getOrNull() ?: return false
        pendingCaptureBitmap = destBmp

        return runCatching {
            PixelCopy.request(
                window,
                captureSrcRect,
                destBmp,
                { copyResult ->
                    if (pendingCaptureBitmap === destBmp) {
                        pendingCaptureBitmap = null
                    }
                    if (token != activeCaptureToken) {
                        recycleRetiredBitmaps()
                        trimIdleSnapshotPool()
                        return@request
                    }
                    val t1 = System.nanoTime()
                    val elapsedMs = (t1 - t0) / 1_000_000.0
                    if (copyResult == PixelCopy.SUCCESS && !destBmp.isRecycled) {
                        destBmp.prepareToDraw()
                        lastCaptureMs = elapsedMs
                        onCaptureTiming?.invoke(elapsedMs, t0, t1)
                        onCaptureTimingWithPath?.invoke(elapsedMs, t0, t1, true)
                        onCaptureDurationMs?.invoke(elapsedMs)
                        onCaptured(destBmp)
                    } else {
                        val fallback = captureBitmap(contentView, w, h, paperBgColor, preferArgb8888 = preferArgb8888)
                        if (fallback !== destBmp && !isBitmapInUse(destBmp)) {
                            for (i in snapshotPool.indices) {
                                if (snapshotPool[i] === destBmp) snapshotPool[i] = null
                            }
                            if (!destBmp.isRecycled) destBmp.recycle()
                        }
                        onCaptured(fallback)
                    }
                },
                mainHandler
            )
            true
        }.getOrElse {
            if (pendingCaptureBitmap === destBmp) {
                pendingCaptureBitmap = null
            }
            if (token == activeCaptureToken) {
                activeCaptureToken += 1
            }
            if (!isBitmapInUse(destBmp)) {
                for (i in snapshotPool.indices) {
                    if (snapshotPool[i] === destBmp) snapshotPool[i] = null
                }
                if (!destBmp.isRecycled) destBmp.recycle()
            }
            false
        }
    }

    private fun captureBitmap(
        contentView: View,
        w: Int,
        h: Int,
        paperBgColor: Int = Color.TRANSPARENT,
        preferArgb8888: Boolean = false
    ): Bitmap? =
        runCatching {
            val t0 = System.nanoTime()
            val texPair = if (preferArgb8888) {
                backgroundTextureProvider?.invoke()
            } else {
                null
            }
            val texBitmap = texPair?.first?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
            val config = if ((texBitmap != null || !preferArgb8888) && Color.alpha(paperBgColor) == 255) {
                Bitmap.Config.RGB_565
            } else {
                Bitmap.Config.ARGB_8888
            }
            val bmp = acquireBitmap(w, h, config)
            bmp.eraseColor(paperBgColor)
            captureCanvas.setBitmap(bmp)
            val saveCount = captureCanvas.save()
            try {
                if (texBitmap != null && texPair != null) {
                    val crop = computeCenterCropSrcRect(texBitmap.width, texBitmap.height, w, h)
                    if (crop != null) {
                        bgTextureSrcRect.set(crop.left, crop.top, crop.right, crop.bottom)
                        bgTextureDstRect.set(0, 0, w, h)
                        bgTexturePaint.alpha = (texPair.second.coerceIn(0f, 1f) * 255f).toInt()
                        captureCanvas.drawBitmap(texBitmap, bgTextureSrcRect, bgTextureDstRect, bgTexturePaint)
                    }
                }
                // ANIM-1: View.draw(canvas) does not apply mScrollX/mScrollY on root draws,
                // so Page 2+ (native WebView scrollX > 0) would otherwise miss the bitmap bounds.
                captureCanvas.translate(-contentView.scrollX.toFloat(), -contentView.scrollY.toFloat())
                contentView.draw(captureCanvas)
            } finally {
                captureCanvas.restoreToCount(saveCount)
                captureCanvas.setBitmap(null)
            }
            // BENCH-1: Start async GPU texture upload before frame 0 sync.
            bmp.prepareToDraw()
            val t1 = System.nanoTime()
            val elapsedMs = (t1 - t0) / 1_000_000.0
            lastCaptureMs = elapsedMs
            onCaptureTiming?.invoke(elapsedMs, t0, t1)
            onCaptureTimingWithPath?.invoke(elapsedMs, t0, t1, false)
            onCaptureDurationMs?.invoke(elapsedMs)
            bmp
        }.getOrNull()

    private fun isBitmapInUse(bmp: Bitmap?): Boolean =
        bmp != null && (
            bmp === dragBitmap ||
                bmp === pendingChapterBitmap ||
                bmp === activeAnimationBitmap ||
                bmp === pendingCaptureBitmap
            )

    private fun recycleRetiredBitmaps() {
        if (retiredBitmaps.isEmpty()) return
        val iter = retiredBitmaps.iterator()
        while (iter.hasNext()) {
            val bmp = iter.next()
            if (!isBitmapInUse(bmp)) {
                if (!bmp.isRecycled) bmp.recycle()
                iter.remove()
            }
        }
    }

    /**
     * Releases secondary unused snapshot slots once no transition is active (BENCH-1),
     * keeping at most one warm buffer to avoid per-turn allocation churn while cutting
     * idle graphics PSS in half on 4 GB devices.
     */
    private fun trimIdleSnapshotPool() {
        if (isTransitionActive) return
        var keptOne = false
        for (i in snapshotPool.indices) {
            val bmp = snapshotPool[i] ?: continue
            if (isBitmapInUse(bmp)) {
                keptOne = true
                continue
            }
            if (!keptOne && !bmp.isRecycled) {
                keptOne = true
            } else {
                if (!bmp.isRecycled) bmp.recycle()
                snapshotPool[i] = null
            }
        }
        nextSnapshotSlot = 0
    }

    private fun acquireBitmap(w: Int, h: Int, config: Bitmap.Config): Bitmap {
        recycleRetiredBitmaps()
        for (offset in snapshotPool.indices) {
            val idx = (nextSnapshotSlot + offset) % snapshotPool.size
            val candidate = snapshotPool[idx]
            if (!isBitmapInUse(candidate) && candidate != null && !candidate.isRecycled &&
                candidate.width == w && candidate.height == h && candidate.config == config
            ) {
                nextSnapshotSlot = (idx + 1) % snapshotPool.size
                return candidate
            }
        }
        val slot = nextSnapshotSlot % snapshotPool.size
        val previous = snapshotPool[slot]
        if (previous != null) {
            if (isBitmapInUse(previous)) {
                if (!retiredBitmaps.any { it === previous }) {
                    retiredBitmaps.add(previous)
                }
            } else if (!previous.isRecycled) {
                previous.recycle()
            }
        }
        return Bitmap.createBitmap(w, h, config).also {
            snapshotPool[slot] = it
            nextSnapshotSlot = (slot + 1) % snapshotPool.size
        }
    }

    fun cancel() {
        activeCaptureToken += 1
        clearPendingTimeout()
        activeFrameCallback?.let {
            Choreographer.getInstance().removeFrameCallback(it)
        }
        activeFrameCallback = null
        activeAnimationBitmap = null
        pendingChapterActive = false
        pendingChapterBitmap = null
        pendingChapterIncomingView = null
        pendingChapterComplete = null
        if (dragActive) {
            val wasCrossChapter = dragIsCrossChapter
            dragActive = false
            dragIsCrossChapter = false
            dragBitmap = null
            dragIncomingView = null
            dragCommitAction = null
            if (!wasCrossChapter) {
                dragRevertAction?.invoke()
            }
            dragRevertAction = null
            dragCommitComplete = null
        }
        overlayView.clear()
        recycleRetiredBitmaps()
        trimIdleSnapshotPool()
    }

    fun releaseMemory() {
        cancel()
        dragBitmap = null
        dragIncomingView = null
        pendingChapterBitmap = null
        pendingChapterIncomingView = null
        activeAnimationBitmap = null
        captureCanvas.setBitmap(null)
        recycleRetiredBitmaps()
        val iter = retiredBitmaps.iterator()
        while (iter.hasNext()) {
            val bmp = iter.next()
            if (bmp === pendingCaptureBitmap) continue
            if (!bmp.isRecycled) bmp.recycle()
            iter.remove()
        }
        for (i in snapshotPool.indices) {
            val bmp = snapshotPool[i]
            if (bmp != null) {
                if (bmp === pendingCaptureBitmap) {
                    if (!retiredBitmaps.any { it === bmp }) retiredBitmaps.add(bmp)
                } else if (!bmp.isRecycled) {
                    bmp.recycle()
                }
            }
            snapshotPool[i] = null
        }
        nextSnapshotSlot = 0
    }
}
