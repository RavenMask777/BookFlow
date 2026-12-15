package app.bookflow.reader.controller

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.view.View
import android.view.animation.DecelerateInterpolator
import app.bookflow.core.model.PageTransitionMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Custom hardware-accelerated Canvas View rendering realistic Apple Page Curl (tapered cylinder +
 * back-page paper gradient + crease drop shadow), Slide, Cover, Shift, and Fade overlays.
 */
class TransitionOverlayView(context: Context) : View(context) {
    private var snapshot: Bitmap? = null
    private var mode: PageTransitionMode = PageTransitionMode.CURL
    private var forward: Boolean = true
    private var progress: Float = 0f // 0..1
    private var fingerYRatio: Float = 0.5f
    private var paperBgColor: Int = Color.WHITE

    private val frontPath = Path()
    private val revPath = Path()
    private val flapPath = Path()
    private val twoColors = IntArray(2)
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

    private fun ensurePaperShades(color: Int) {
        if (cachedShadeSourceColor == color) return
        cachedShadeSourceColor = color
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

    init {
        setWillNotDraw(false)
        setLayerType(LAYER_TYPE_HARDWARE, null)
        visibility = GONE
    }

    fun updateFrame(
        bitmap: Bitmap?,
        transitionMode: PageTransitionMode,
        isForward: Boolean,
        turnProgress: Float,
        touchYRatio: Float,
        paperColor: Int
    ) {
        snapshot = bitmap
        mode = transitionMode
        forward = isForward
        progress = turnProgress.coerceIn(0f, 1f)
        fingerYRatio = touchYRatio.coerceIn(0.05f, 0.95f)
        paperBgColor = paperColor
        visibility = VISIBLE
        invalidate()
    }

    fun clear() {
        snapshot = null
        progress = 0f
        visibility = GONE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bmp = snapshot ?: return
        if (bmp.isRecycled) return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 1f || h <= 1f) return
        val p = progress

        when (mode) {
            PageTransitionMode.INSTANT -> Unit
            PageTransitionMode.FADE -> {
                bitmapPaint.alpha = ((1f - p) * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(bmp, 0f, 0f, bitmapPaint)
                bitmapPaint.alpha = 255
            }
            PageTransitionMode.SLIDE -> {
                val tx = if (forward) -p * w else p * w
                canvas.save()
                canvas.translate(tx, 0f)
                bitmapPaint.alpha = ((1f - p * 0.28f) * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(bmp, 0f, 0f, bitmapPaint)
                bitmapPaint.alpha = 255
                canvas.restore()

                val edgeX = if (forward) w + tx else tx
                val shadowW = (w * 0.05f).coerceIn(10f, 28f)
                val sx0 = if (forward) edgeX else edgeX - shadowW
                val sx1 = if (forward) edgeX + shadowW else edgeX
                val edgeShadow = Color.argb((48 * (1f - p)).toInt().coerceIn(0, 48), 0, 0, 0)
                if (forward) {
                    twoColors[0] = edgeShadow
                    twoColors[1] = Color.TRANSPARENT
                } else {
                    twoColors[0] = Color.TRANSPARENT
                    twoColors[1] = edgeShadow
                }
                shadowPaint.shader = LinearGradient(sx0, 0f, sx1, 0f, twoColors, null, Shader.TileMode.CLAMP)
                canvas.drawRect(sx0, 0f, sx1, h, shadowPaint)
            }
            PageTransitionMode.COVER -> {
                val tx = if (forward) -p * w else p * w
                // Subtle ambient dim on the newly revealed underlying page
                val veilAlpha = (84f * (1f - p)).toInt().coerceIn(0, 84)
                if (veilAlpha > 0) {
                    val revLeft = if (forward) (w + tx).coerceAtLeast(0f) else 0f
                    val revRight = if (forward) w else tx.coerceAtMost(w)
                    if (revRight > revLeft) {
                        shadowPaint.shader = null
                        shadowPaint.color = Color.argb(veilAlpha, 0, 0, 0)
                        canvas.drawRect(revLeft, 0f, revRight, h, shadowPaint)
                    }
                }

                val liftScale = (1f - 0.024f * p).coerceIn(0.95f, 1f)
                canvas.save()
                canvas.translate(tx, 0f)
                canvas.scale(liftScale, liftScale, if (forward) 0f else w, h * 0.5f)
                bitmapPaint.alpha = 255
                canvas.drawBitmap(bmp, 0f, 0f, bitmapPaint)
                canvas.restore()

                // Deep layered book-cover drop shadow cast onto incoming sheet
                val edgeX = if (forward) w + tx else tx
                val shadowW = (w * 0.14f).coerceIn(22f, 64f)
                val sx0 = if (forward) edgeX else edgeX - shadowW
                val sx1 = if (forward) edgeX + shadowW else edgeX
                val shadowAlpha = (145 * (1f - p)).toInt().coerceIn(0, 145)
                val edgeShadow = Color.argb(shadowAlpha, 0, 0, 0)
                if (forward) {
                    twoColors[0] = edgeShadow
                    twoColors[1] = Color.TRANSPARENT
                } else {
                    twoColors[0] = Color.TRANSPARENT
                    twoColors[1] = edgeShadow
                }
                shadowPaint.shader = LinearGradient(sx0, 0f, sx1, 0f, twoColors, null, Shader.TileMode.CLAMP)
                canvas.drawRect(sx0, 0f, sx1, h, shadowPaint)
            }
            PageTransitionMode.SHIFT -> {
                val tx = if (forward) -p * w else p * w
                val scale = (1f - p * 0.045f).coerceIn(0.9f, 1f)
                canvas.save()
                canvas.translate(tx, 0f)
                canvas.scale(scale, scale, w * 0.5f, h * 0.5f)
                bitmapPaint.alpha = ((1f - p * 0.25f) * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(bmp, 0f, 0f, bitmapPaint)
                bitmapPaint.alpha = 255
                canvas.restore()
            }
            PageTransitionMode.CURL -> {
                drawApplePageCurl(canvas, bmp, w, h, p)
            }
        }
    }

    private fun drawApplePageCurl(canvas: Canvas, bmp: Bitmap, w: Float, h: Float, p: Float) {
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
            val edgeShadow = Color.argb(shadowAlpha, 0, 0, 0)
            if (forward) {
                twoColors[0] = edgeShadow
                twoColors[1] = Color.TRANSPARENT
            } else {
                twoColors[0] = Color.TRANSPARENT
                twoColors[1] = edgeShadow
            }
            shadowPaint.shader = LinearGradient(gradStartX, 0f, gradEndX, 0f, twoColors, null, Shader.TileMode.CLAMP)
            canvas.save()
            // Clip shadow only to revealed region (outside frontPath)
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

            ensurePaperShades(paperBgColor)
            flapColors[0] = cachedDarkCrease
            if (forward) {
                flapColors[1] = cachedHighlight
                flapColors[2] = cachedBaseTone
            } else {
                flapColors[1] = cachedBaseTone
                flapColors[2] = cachedHighlight
            }
            flapColors[3] = cachedDarkCrease

            flapPaint.shader = LinearGradient(
                flapStartX, 0f, flapStartX + span, 0f,
                flapColors,
                flapStops,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(flapPath, flapPaint)

            seamPaint.color = Color.argb((65 * geom.shadowOpacity).toInt().coerceIn(0, 90), 0, 0, 0)
            canvas.drawLine(outerTopX, 0f, outerBottomX, h, seamPaint)
        }
    }
}

/**
 * Coordinates native Kotlin page-turn transitions (both tap/key turns and interactive finger drag)
 * using an outgoing hardware-accelerated bitmap snapshot rendered via TransitionOverlayView.
 */
class PageTransitionCoordinator(private val overlayView: TransitionOverlayView) {
    private var reusableBitmap: Bitmap? = null
    private var activeAnimator: ValueAnimator? = null
    private val interpolator = DecelerateInterpolator(1.5f)

    // Interactive drag session state
    private var dragActive = false
    private var dragBitmap: Bitmap? = null
    private var dragMode: PageTransitionMode = PageTransitionMode.CURL
    private var dragForward = true
    private var dragProgress = 0f
    private var dragYRatio = 0.5f
    private var dragPaperColor = Color.WHITE
    private var dragRevertAction: (() -> Unit)? = null
    private var dragCommitComplete: (() -> Unit)? = null

    val isDragging: Boolean
        get() = dragActive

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
        val safeDuration = durationMs.coerceIn(120L, 650L)
        if (mode == PageTransitionMode.INSTANT || w <= 0 || h <= 0) {
            commitNewPage()
            onTransitionComplete()
            return
        }

        val captured = captureBitmap(contentView, w, h)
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
            onEnd = {
                overlayView.clear()
                onTransitionComplete()
            }
        )
    }

    fun beginInteractiveDrag(
        contentView: View,
        mode: PageTransitionMode,
        forward: Boolean,
        touchYRatio: Float,
        paperBgColor: Int,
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
        val captured = captureBitmap(contentView, w, h) ?: return false
        commitNewPage()

        dragActive = true
        dragBitmap = captured
        dragMode = mode
        dragForward = forward
        dragProgress = 0.01f
        dragYRatio = touchYRatio.coerceIn(0.05f, 0.95f)
        dragPaperColor = paperBgColor
        dragRevertAction = revertOldPage
        dragCommitComplete = onCommitComplete

        overlayView.updateFrame(captured, mode, forward, dragProgress, dragYRatio, paperBgColor)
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
            paperColor = dragPaperColor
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
        val revert = dragRevertAction
        val complete = dragCommitComplete

        dragActive = false
        dragRevertAction = null
        dragCommitComplete = null

        val commit = PageCurlMath.shouldCommitPageTurn(p, velocityPxPerMs, forward)
        val remaining = if (commit) (1f - p) else p
        val dur = ((remaining * animationSpeedMs.coerceIn(120L, 650L)).toLong()).coerceIn(90L, 360L)

        if (bmp == null) {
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
            onEnd = {
                overlayView.clear()
                if (commit) complete?.invoke() else revert?.invoke()
            }
        )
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
        onEnd: () -> Unit
    ) {
        val anim = ValueAnimator.ofFloat(fromProgress, toProgress).apply {
            duration = durationMs
            interpolator = this@PageTransitionCoordinator.interpolator
            addUpdateListener { va ->
                val cur = va.animatedValue as Float
                overlayView.updateFrame(bmp, mode, forward, cur, touchYRatio, paperBgColor)
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                    overlayView.clear()
                }
                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled) onEnd()
                }
            })
        }
        activeAnimator = anim
        anim.start()
    }

    private fun captureBitmap(contentView: View, w: Int, h: Int): Bitmap? =
        runCatching {
            val bmp = acquireBitmap(w, h)
            bmp.eraseColor(Color.TRANSPARENT)
            val canvas = Canvas(bmp)
            contentView.draw(canvas)
            bmp
        }.getOrNull()

    private fun acquireBitmap(w: Int, h: Int): Bitmap {
        val existing = reusableBitmap
        if (existing != null && !existing.isRecycled && existing.width == w && existing.height == h) {
            return existing
        }
        existing?.recycle()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            reusableBitmap = it
        }
    }

    fun cancel() {
        activeAnimator?.cancel()
        activeAnimator = null
        if (dragActive) {
            dragActive = false
            dragRevertAction?.invoke()
            dragRevertAction = null
            dragCommitComplete = null
        }
        overlayView.clear()
    }

    fun releaseMemory() {
        cancel()
        dragBitmap = null
        reusableBitmap?.recycle()
        reusableBitmap = null
    }
}
