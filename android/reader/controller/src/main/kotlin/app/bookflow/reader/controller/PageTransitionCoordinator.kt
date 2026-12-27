package app.bookflow.reader.controller

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import app.bookflow.core.model.PageTransitionMode
import kotlin.math.max
import kotlin.math.min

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

/**
 * Hardware-accelerated transition container:
 * - `FADE`, `SLIDE`, `COVER`, and `SHIFT` animate GPU-layered child Views via RenderNode properties
 *   (`translationX`, `scaleX`, `scaleY`, `alpha`) with zero per-frame Canvas bitmap redraws.
 * - `CURL` renders the tapered cylindrical page-curl mesh on an internal [CurlCanvasView].
 */
class TransitionOverlayView(context: Context) : FrameLayout(context) {
    private var snapshot: Bitmap? = null
    private var lastBoundBitmap: Bitmap? = null
    private var mode: PageTransitionMode = PageTransitionMode.CURL
    private var forward: Boolean = true
    private var progress: Float = 0f // 0..1
    private var fingerYRatio: Float = 0.5f
    private var paperBgColor: Int = Color.WHITE
    private var opaqueBackingColor: Int? = null
    private var lastShadowForward: Boolean? = null
    private var lastShadowWidthPx: Int = -1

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
        visibility = GONE
    }

    private val snapshotImageView = ImageView(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        scaleType = ImageView.ScaleType.FIT_XY
        visibility = GONE
    }

    private val edgeShadowView = View(context).apply {
        layoutParams = LayoutParams(1, ViewGroup.LayoutParams.MATCH_PARENT)
        alpha = 0f
        visibility = GONE
    }

    private val curlCanvasView = CurlCanvasView(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        visibility = GONE
    }

    init {
        visibility = GONE
        addView(veilView)
        addView(snapshotImageView)
        addView(edgeShadowView)
        addView(curlCanvasView)
    }

    fun updateFrame(
        bitmap: Bitmap?,
        transitionMode: PageTransitionMode,
        isForward: Boolean,
        turnProgress: Float,
        touchYRatio: Float,
        paperColor: Int,
        backingColor: Int? = null
    ) {
        snapshot = bitmap
        mode = transitionMode
        forward = isForward
        progress = turnProgress.coerceIn(0f, 1f)
        fingerYRatio = touchYRatio.coerceIn(0.05f, 0.95f)
        paperBgColor = paperColor
        if (opaqueBackingColor != backingColor) {
            opaqueBackingColor = backingColor
            setBackgroundColor(backingColor ?: Color.TRANSPARENT)
        }
        if (visibility != VISIBLE) {
            visibility = VISIBLE
            bringToFront()
        }

        val validBmp = bitmap?.takeIf { !it.isRecycled }
        if (validBmp == null || transitionMode == PageTransitionMode.INSTANT) {
            hideAllLayers()
            return
        }

        if (transitionMode == PageTransitionMode.CURL) {
            hideHardwareLayers()
            curlCanvasView.render(validBmp, isForward, progress, fingerYRatio, paperColor)
            return
        }

        // Hardware RenderNode path for FADE / SLIDE / COVER / SHIFT (zero onDraw bitmap blit)
        if (curlCanvasView.visibility != GONE) {
            curlCanvasView.clear()
        }
        if (snapshotImageView.visibility != VISIBLE) {
            snapshotImageView.visibility = VISIBLE
            snapshotImageView.setLayerType(LAYER_TYPE_HARDWARE, null)
        }
        if (lastBoundBitmap !== validBmp) {
            snapshotImageView.setImageBitmap(validBmp)
            lastBoundBitmap = validBmp
        }

        val w = width.toFloat().coerceAtLeast(validBmp.width.toFloat()).coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(validBmp.height.toFloat()).coerceAtLeast(1f)
        val p = progress

        when (transitionMode) {
            PageTransitionMode.FADE -> {
                veilView.visibility = GONE
                edgeShadowView.visibility = GONE
                snapshotImageView.translationX = 0f
                snapshotImageView.scaleX = 1f
                snapshotImageView.scaleY = 1f
                snapshotImageView.pivotX = w * 0.5f
                snapshotImageView.pivotY = h * 0.5f
                snapshotImageView.alpha = (1f - p).coerceIn(0f, 1f)
            }
            PageTransitionMode.SLIDE -> {
                veilView.visibility = GONE
                val tx = if (isForward) -p * w else p * w
                snapshotImageView.translationX = tx
                snapshotImageView.scaleX = 1f
                snapshotImageView.scaleY = 1f
                snapshotImageView.pivotX = w * 0.5f
                snapshotImageView.pivotY = h * 0.5f
                snapshotImageView.alpha = (1f - p * 0.28f).coerceIn(0f, 1f)

                val shadowAlpha = (48f / 255f) * (1f - p)
                updateEdgeShadow(
                    widthPx = (w * 0.05f).toInt().coerceIn(10, 28),
                    edgeX = if (isForward) w + tx else tx,
                    isForward = isForward,
                    shadowAlpha = shadowAlpha
                )
            }
            PageTransitionMode.COVER -> {
                val tx = if (isForward) -p * w else p * w
                val veilAlpha = (84f / 255f) * (1f - p)
                if (veilAlpha > 0.004f) {
                    if (veilView.visibility != VISIBLE) veilView.visibility = VISIBLE
                    veilView.alpha = veilAlpha.coerceIn(0f, 1f)
                } else {
                    veilView.visibility = GONE
                }

                val liftScale = (1f - 0.024f * p).coerceIn(0.95f, 1f)
                snapshotImageView.pivotX = if (isForward) 0f else w
                snapshotImageView.pivotY = h * 0.5f
                snapshotImageView.scaleX = liftScale
                snapshotImageView.scaleY = liftScale
                snapshotImageView.translationX = tx
                snapshotImageView.alpha = 1f

                val shadowAlpha = (145f / 255f) * (1f - p)
                updateEdgeShadow(
                    widthPx = (w * 0.14f).toInt().coerceIn(22, 64),
                    edgeX = if (isForward) w + tx else tx,
                    isForward = isForward,
                    shadowAlpha = shadowAlpha
                )
            }
            PageTransitionMode.SHIFT -> {
                veilView.visibility = GONE
                edgeShadowView.visibility = GONE
                val tx = if (isForward) -p * w else p * w
                val scale = (1f - p * 0.045f).coerceIn(0.9f, 1f)
                snapshotImageView.pivotX = w * 0.5f
                snapshotImageView.pivotY = h * 0.5f
                snapshotImageView.scaleX = scale
                snapshotImageView.scaleY = scale
                snapshotImageView.translationX = tx
                snapshotImageView.alpha = (1f - p * 0.25f).coerceIn(0f, 1f)
            }
            PageTransitionMode.INSTANT, PageTransitionMode.CURL -> Unit
        }
    }

    private fun updateEdgeShadow(widthPx: Int, edgeX: Float, isForward: Boolean, shadowAlpha: Float) {
        if (shadowAlpha <= 0.004f) {
            edgeShadowView.visibility = GONE
            return
        }
        if (lastShadowForward != isForward) {
            lastShadowForward = isForward
            edgeShadowView.background = if (isForward) shadowForwardDrawable else shadowBackwardDrawable
        }
        if (lastShadowWidthPx != widthPx) {
            lastShadowWidthPx = widthPx
            val lp = edgeShadowView.layoutParams
            lp.width = widthPx
            edgeShadowView.layoutParams = lp
        }
        if (edgeShadowView.visibility != VISIBLE) {
            edgeShadowView.visibility = VISIBLE
        }
        edgeShadowView.translationX = if (isForward) edgeX else edgeX - widthPx
        edgeShadowView.alpha = shadowAlpha.coerceIn(0f, 1f)
    }

    private fun hideHardwareLayers() {
        veilView.visibility = GONE
        veilView.alpha = 0f
        edgeShadowView.visibility = GONE
        edgeShadowView.alpha = 0f
        if (snapshotImageView.visibility != GONE) {
            snapshotImageView.visibility = GONE
            snapshotImageView.setImageBitmap(null)
            snapshotImageView.setLayerType(LAYER_TYPE_NONE, null)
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
        visibility = GONE
    }

    private class CurlCanvasView(context: Context) : View(context) {
        private var snapshot: Bitmap? = null
        private var forward: Boolean = true
        private var progress: Float = 0f
        private var fingerYRatio: Float = 0.5f
        private var paperBgColor: Int = Color.WHITE

        private val frontPath = Path()
        private val revPath = Path()
        private val flapPath = Path()
        private val flapColors = IntArray(4)
        private val flapStops = floatArrayOf(0f, 0.35f, 0.78f, 1f)
        private var cachedShadeSourceColor: Int = Int.MIN_VALUE
        private var cachedDarkCrease: Int = Color.GRAY
        private var cachedHighlight: Int = Color.WHITE
        private var cachedBaseTone: Int = Color.LTGRAY

        private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val flapPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        private val shadowForwardShader = LinearGradient(
            0f, 0f, 1f, 0f,
            intArrayOf(Color.BLACK, Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        private val shadowBackwardShader = LinearGradient(
            0f, 0f, 1f, 0f,
            intArrayOf(Color.TRANSPARENT, Color.BLACK),
            null,
            Shader.TileMode.CLAMP
        )
        private val shaderMatrix = Matrix()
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
            touchYRatio: Float,
            paperColor: Int
        ) {
            snapshot = bitmap
            forward = isForward
            progress = turnProgress
            fingerYRatio = touchYRatio
            paperBgColor = paperColor
            if (visibility != VISIBLE) {
                visibility = VISIBLE
            }
            invalidate()
        }

        fun clear() {
            snapshot = null
            progress = 0f
            visibility = GONE
        }

        private fun ensurePaperShades(color: Int) {
            if (cachedShadeSourceColor == color) return
            cachedShadeSourceColor = color
            cachedFlapShaderKey = Long.MIN_VALUE
            val r = Color.red(color)
            val g = Color.green(color)
            val b = Color.blue(color)
            cachedDarkCrease = Color.rgb((r * 0.72f).toInt(), (g * 0.72f).toInt(), (b * 0.72f).toInt())
            cachedHighlight = Color.rgb(
                min(255, (r * 0.92f + 30).toInt()),
                min(255, (g * 0.92f + 30).toInt()),
                min(255, (b * 0.92f + 30).toInt())
            )
            cachedBaseTone = Color.rgb((r * 0.88f).toInt(), (g * 0.88f).toInt(), (b * 0.88f).toInt())
        }

        private fun applyHorizontalShadowGradient(startX: Float, endX: Float, isForward: Boolean, alpha: Int) {
            val span = (endX - startX).coerceAtLeast(1f)
            val shader = if (isForward) shadowForwardShader else shadowBackwardShader
            shaderMatrix.setScale(span, 1f)
            shaderMatrix.postTranslate(startX, 0f)
            shader.setLocalMatrix(shaderMatrix)
            shadowPaint.shader = shader
            shadowPaint.alpha = alpha.coerceIn(0, 255)
        }

        private fun applyFlapGradient(startX: Float, span: Float, paperColor: Int, isForward: Boolean) {
            ensurePaperShades(paperColor)
            val key = (paperColor.toLong() shl 1) or (if (isForward) 1L else 0L)
            var shader = cachedFlapShader
            if (shader == null || cachedFlapShaderKey != key) {
                flapColors[0] = cachedDarkCrease
                if (isForward) {
                    flapColors[1] = cachedHighlight
                    flapColors[2] = cachedBaseTone
                } else {
                    flapColors[1] = cachedBaseTone
                    flapColors[2] = cachedHighlight
                }
                flapColors[3] = cachedDarkCrease
                shader = LinearGradient(0f, 0f, 1f, 0f, flapColors, flapStops, Shader.TileMode.CLAMP)
                cachedFlapShader = shader
                cachedFlapShaderKey = key
            }
            shaderMatrix.setScale(span.coerceAtLeast(2f), 1f)
            shaderMatrix.postTranslate(startX, 0f)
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
            val p = progress

            val geom = PageCurlMath.computePageCurlGeometry(forward = forward, rawProgress = p, fingerYRatio = fingerYRatio)
            val topFoldX = geom.topFoldFraction * w
            val bottomFoldX = geom.bottomFoldFraction * w
            val outerTopX = geom.flapOuterTopFraction * w
            val outerBottomX = geom.flapOuterBottomFraction * w

            // 1. Outgoing front page clipped at the angled curl crease line
            frontPath.reset()
            if (forward) {
                frontPath.moveTo(0f, 0f)
                frontPath.lineTo(topFoldX, 0f)
                frontPath.lineTo(bottomFoldX, h)
                frontPath.lineTo(0f, h)
            } else {
                frontPath.moveTo(topFoldX, 0f)
                frontPath.lineTo(w, 0f)
                frontPath.lineTo(w, h)
                frontPath.lineTo(bottomFoldX, h)
            }
            frontPath.close()

            canvas.save()
            canvas.clipPath(frontPath)
            bitmapPaint.alpha = 255
            canvas.drawBitmap(bmp, 0f, 0f, bitmapPaint)
            canvas.restore()

            // 2. Ambient drop shadow cast onto underlying revealed page
            val shadowAlpha = (geom.shadowOpacity * 92f).toInt().coerceIn(0, 120)
            if (shadowAlpha > 0) {
                val foldMidX = (topFoldX + bottomFoldX) * 0.5f
                val castWidth = (w * 0.14f).coerceIn(24f, 76f)
                val gradStartX = if (forward) foldMidX else foldMidX - castWidth
                val gradEndX = if (forward) foldMidX + castWidth else foldMidX
                applyHorizontalShadowGradient(gradStartX, gradEndX, forward, shadowAlpha)
                canvas.save()
                revPath.reset()
                if (forward) {
                    revPath.moveTo(topFoldX, 0f)
                    revPath.lineTo(w, 0f)
                    revPath.lineTo(w, h)
                    revPath.lineTo(bottomFoldX, h)
                } else {
                    revPath.moveTo(0f, 0f)
                    revPath.lineTo(topFoldX, 0f)
                    revPath.lineTo(bottomFoldX, h)
                    revPath.lineTo(0f, h)
                }
                revPath.close()
                canvas.clipPath(revPath)
                canvas.drawRect(min(gradStartX, gradEndX), 0f, max(gradStartX, gradEndX), h, shadowPaint)
                canvas.restore()
            }

            // 3. Cylindrical curled back-of-page paper flap
            if (geom.flapWidthFraction > 0.005f) {
                flapPath.reset()
                if (forward) {
                    flapPath.moveTo(outerTopX, 0f)
                    flapPath.lineTo(topFoldX, 0f)
                    flapPath.lineTo(bottomFoldX, h)
                    flapPath.lineTo(outerBottomX, h)
                } else {
                    flapPath.moveTo(topFoldX, 0f)
                    flapPath.lineTo(outerTopX, 0f)
                    flapPath.lineTo(outerBottomX, h)
                    flapPath.lineTo(bottomFoldX, h)
                }
                flapPath.close()

                val flapStartX = min(outerTopX, min(topFoldX, min(outerBottomX, bottomFoldX)))
                val flapEndX = max(outerTopX, max(topFoldX, max(outerBottomX, bottomFoldX)))
                val span = (flapEndX - flapStartX).coerceAtLeast(2f)

                applyFlapGradient(flapStartX, span, paperBgColor, forward)
                canvas.drawPath(flapPath, flapPaint)

                seamPaint.color = Color.argb((65 * geom.shadowOpacity).toInt().coerceIn(0, 90), 0, 0, 0)
                canvas.drawLine(outerTopX, 0f, outerBottomX, h, seamPaint)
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
    private val mainHandler = Handler(Looper.getMainLooper())
    private val snapshotPool = arrayOfNulls<Bitmap>(2)
    private var nextSnapshotSlot = 0
    private val captureCanvas = Canvas()
    private var activeAnimationBitmap: Bitmap? = null
    private var activeFrameCallback: Choreographer.FrameCallback? = null

    // Interactive drag session state
    private var dragActive = false
    private var dragIsCrossChapter = false
    private var dragBitmap: Bitmap? = null
    private var dragMode: PageTransitionMode = PageTransitionMode.CURL
    private var dragForward = true
    private var dragProgress = 0f
    private var dragYRatio = 0.5f
    private var dragPaperColor = Color.WHITE
    private var dragCommitAction: (() -> Unit)? = null
    private var dragRevertAction: (() -> Unit)? = null
    private var dragCommitComplete: (() -> Unit)? = null

    // Async cross-chapter hold/reveal state
    private var pendingChapterActive = false
    private var pendingChapterBitmap: Bitmap? = null
    private var pendingChapterMode: PageTransitionMode = PageTransitionMode.CURL
    private var pendingChapterForward = true
    private var pendingChapterFromProgress = 0f
    private var pendingChapterYRatio = 0.5f
    private var pendingChapterPaperColor = Color.WHITE
    private var pendingChapterDurationMs = 320L
    private var pendingChapterSmoothInOut = true
    private var pendingChapterComplete: (() -> Unit)? = null
    private var pendingTimeoutRunnable: Runnable? = null

    val isDragging: Boolean
        get() = dragActive

    val isWaitingForChapterReveal: Boolean
        get() = pendingChapterActive

    fun captureAndAnimateTransition(
        contentView: View,
        mode: PageTransitionMode,
        forward: Boolean,
        durationMs: Long = 320L,
        paperBgColor: Int = Color.WHITE,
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

        val captured = captureBitmap(contentView, w, h, paperBgColor)
        commitNewPage()

        if (captured == null) {
            onTransitionComplete()
            return
        }

        val yRatio = if (mode == PageTransitionMode.CURL) 0.72f else 0.5f
        runProgressAnimator(
            bmp = captured,
            mode = mode,
            forward = forward,
            fromProgress = 0f,
            toProgress = 1f,
            durationMs = safeDuration,
            touchYRatio = yRatio,
            paperBgColor = paperBgColor,
            backingColor = null,
            smoothInOut = true,
            onEnd = {
                overlayView.clear()
                onTransitionComplete()
            }
        )
    }

    fun captureAndHoldForChapterTransition(
        contentView: View,
        mode: PageTransitionMode,
        forward: Boolean,
        durationMs: Long = 320L,
        paperBgColor: Int = Color.WHITE,
        onTransitionComplete: () -> Unit
    ): Boolean {
        cancel()
        val w = contentView.width
        val h = contentView.height
        if (mode == PageTransitionMode.INSTANT || w <= 0 || h <= 0) {
            return false
        }
        val captured = captureBitmap(contentView, w, h, paperBgColor) ?: return false
        val yRatio = if (mode == PageTransitionMode.CURL) 0.72f else 0.5f
        pendingChapterActive = true
        pendingChapterBitmap = captured
        pendingChapterMode = mode
        pendingChapterForward = forward
        pendingChapterFromProgress = 0f
        pendingChapterYRatio = yRatio
        pendingChapterPaperColor = paperBgColor
        pendingChapterDurationMs = clampAnimationSpeedMs(durationMs)
        pendingChapterSmoothInOut = true
        pendingChapterComplete = onTransitionComplete

        overlayView.updateFrame(
            bitmap = captured,
            transitionMode = mode,
            isForward = forward,
            turnProgress = 0f,
            touchYRatio = yRatio,
            paperColor = paperBgColor,
            backingColor = paperBgColor
        )
        schedulePendingChapterTimeout()
        return true
    }

    fun revealPendingChapterTransition() {
        if (!pendingChapterActive) return
        clearPendingTimeout()
        pendingChapterActive = false
        val bmp = pendingChapterBitmap
        val mode = pendingChapterMode
        val forward = pendingChapterForward
        val fromProgress = pendingChapterFromProgress
        val dur = pendingChapterDurationMs
        val yRatio = pendingChapterYRatio
        val paper = pendingChapterPaperColor
        val smooth = pendingChapterSmoothInOut
        val complete = pendingChapterComplete
        pendingChapterBitmap = null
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
        val captured = captureBitmap(contentView, w, h, paperBgColor) ?: return false
        if (!isCrossChapter) {
            commitNewPage()
        }

        dragActive = true
        dragIsCrossChapter = isCrossChapter
        dragBitmap = captured
        dragMode = mode
        dragForward = forward
        dragProgress = 0.01f
        dragYRatio = touchYRatio.coerceIn(0.05f, 0.95f)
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
            backingColor = if (isCrossChapter) paperBgColor else null
        )
        return true
    }

    fun updateInteractiveDrag(deltaX: Float, touchYRatio: Float, viewportWidth: Int) {
        if (!dragActive) return
        val w = viewportWidth.coerceAtLeast(1).toFloat()
        val raw = if (dragForward) (-deltaX / w) else (deltaX / w)
        dragProgress = raw.coerceIn(0f, 0.98f)
        dragYRatio = touchYRatio.coerceIn(0.05f, 0.95f)
        overlayView.updateFrame(
            bitmap = dragBitmap,
            transitionMode = dragMode,
            isForward = dragForward,
            turnProgress = dragProgress,
            touchYRatio = dragYRatio,
            paperColor = dragPaperColor,
            backingColor = if (dragIsCrossChapter) dragPaperColor else null
        )
    }

    fun finishInteractiveDrag(velocityPxPerMs: Float, animationSpeedMs: Long) {
        if (!dragActive) return
        val bmp = dragBitmap
        val mode = dragMode
        val forward = dragForward
        val p = dragProgress
        val yRatio = dragYRatio
        val paper = dragPaperColor
        val crossChapter = dragIsCrossChapter
        val commitAction = dragCommitAction
        val revert = dragRevertAction
        val complete = dragCommitComplete

        dragActive = false
        dragIsCrossChapter = false
        dragBitmap = null
        dragCommitAction = null
        dragRevertAction = null
        dragCommitComplete = null

        val commit = PageCurlMath.shouldCommitPageTurn(p, velocityPxPerMs, forward)
        val remaining = if (commit) (1f - p) else p
        val dur = computeDragFinishDurationMs(remaining, animationSpeedMs)

        if (crossChapter && commit) {
            if (bmp == null || bmp.isRecycled) {
                overlayView.clear()
                commitAction?.invoke()
                complete?.invoke()
                return
            }
            pendingChapterActive = true
            pendingChapterBitmap = bmp
            pendingChapterMode = mode
            pendingChapterForward = forward
            pendingChapterFromProgress = p
            pendingChapterYRatio = yRatio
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
                backingColor = paper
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
        onEnd: () -> Unit
    ) {
        val choreographer = Choreographer.getInstance()
        activeFrameCallback?.let { choreographer.removeFrameCallback(it) }
        activeFrameCallback = null
        activeAnimationBitmap = bmp

        // Draw initial frame immediately so the outgoing sheet covers the new page before next vsync
        overlayView.updateFrame(bmp, mode, forward, fromProgress, touchYRatio, paperBgColor, backingColor)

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
                } else {
                    val eased = computeTransitionEasedFraction(elapsedMs, durationMs, smoothInOut)
                    val cur = fromProgress + (toProgress - fromProgress) * eased
                    overlayView.updateFrame(bmp, mode, forward, cur, touchYRatio, paperBgColor, backingColor)
                    choreographer.postFrameCallback(this)
                }
            }
        }
        activeFrameCallback = callback
        choreographer.postFrameCallback(callback)
    }

    private fun captureBitmap(
        contentView: View,
        w: Int,
        h: Int,
        paperBgColor: Int = Color.TRANSPARENT
    ): Bitmap? =
        runCatching {
            val t0 = System.nanoTime()
            val config = if (Color.alpha(paperBgColor) == 255) {
                Bitmap.Config.RGB_565
            } else {
                Bitmap.Config.ARGB_8888
            }
            val bmp = acquireBitmap(w, h, config)
            bmp.eraseColor(paperBgColor)
            captureCanvas.setBitmap(bmp)
            try {
                contentView.draw(captureCanvas)
            } finally {
                captureCanvas.setBitmap(null)
            }
            val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0
            lastCaptureMs = elapsedMs
            onCaptureDurationMs?.invoke(elapsedMs)
            bmp
        }.getOrNull()

    private fun isBitmapInUse(bmp: Bitmap?): Boolean =
        bmp != null && (bmp === dragBitmap || bmp === pendingChapterBitmap || bmp === activeAnimationBitmap)

    private fun acquireBitmap(w: Int, h: Int, config: Bitmap.Config): Bitmap {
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
        if (!isBitmapInUse(previous)) {
            previous?.recycle()
        }
        return Bitmap.createBitmap(w, h, config).also {
            snapshotPool[slot] = it
            nextSnapshotSlot = (slot + 1) % snapshotPool.size
        }
    }

    fun cancel() {
        clearPendingTimeout()
        activeFrameCallback?.let {
            Choreographer.getInstance().removeFrameCallback(it)
        }
        activeFrameCallback = null
        activeAnimationBitmap = null
        pendingChapterActive = false
        pendingChapterBitmap = null
        pendingChapterComplete = null
        if (dragActive) {
            val wasCrossChapter = dragIsCrossChapter
            dragActive = false
            dragIsCrossChapter = false
            dragBitmap = null
            dragCommitAction = null
            if (!wasCrossChapter) {
                dragRevertAction?.invoke()
            }
            dragRevertAction = null
            dragCommitComplete = null
        }
        overlayView.clear()
    }

    fun releaseMemory() {
        cancel()
        dragBitmap = null
        pendingChapterBitmap = null
        activeAnimationBitmap = null
        captureCanvas.setBitmap(null)
        for (i in snapshotPool.indices) {
            snapshotPool[i]?.recycle()
            snapshotPool[i] = null
        }
        nextSnapshotSlot = 0
    }
}
