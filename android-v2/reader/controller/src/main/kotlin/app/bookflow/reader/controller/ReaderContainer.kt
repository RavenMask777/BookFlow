package app.bookflow.reader.controller

import android.content.Context
import android.os.SystemClock
import android.view.Choreographer
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ImageView
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.TapZoneGrid
import kotlin.math.abs

interface ReaderControllerListener {
    fun onZoneOrKeyAction(action: NineZoneAction)
    fun onZoneTapped(col: Int, row: Int, action: NineZoneAction) {
        onZoneOrKeyAction(action)
    }
    fun onBrightnessGesture(newBrightness: Float)
    fun onFontSizeGesture(newFontSizePx: Int)
    fun isSelectionActive(): Boolean
    fun isOverlayOpen(): Boolean
    fun currentPaginationMode(): PaginationMode
    fun currentBrightness(): Float
    fun currentFontSizePx(): Int
    fun isLeftEdgeBrightnessEnabled(): Boolean = true
    fun isRightEdgeFontSizeEnabled(): Boolean = true
}

/**
 * Native FrameLayout wrapping the reader WebView and a snapshot transition ImageView.
 * Owns touch, tap-zone, swipe, edge-gesture (Choreographer-coalesced), and hardware keys.
 */
class ReaderContainer(
    context: Context,
    private val perfRecorder: PerfRecorder,
    private val listener: ReaderControllerListener,
    private val tapGrid: TapZoneGrid = TapZoneGrid()
) : FrameLayout(context) {

    private val transitionOverlay = ImageView(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        scaleType = ImageView.ScaleType.FIT_XY
        visibility = GONE
    }

    val transitionCoordinator = PageTransitionCoordinator(transitionOverlay)
    private var attachedWebView: WebView? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var trackingEdge = EdgeSwipeKind.NONE
    private var edgeActivated = false
    private var edgeStartBrightness = 0.5f
    private var edgeStartFontPx = 18
    private var pendingBrightness: Float? = null
    private var pendingFontPx: Int? = null
    private var choreographerScheduled = false

    private var lastHardwareKeyActionMs = 0L

    private val frameCallback = Choreographer.FrameCallback {
        choreographerScheduled = false
        pendingBrightness?.let {
            pendingBrightness = null
            listener.onBrightnessGesture(it)
        }
        pendingFontPx?.let {
            pendingFontPx = null
            listener.onFontSizeGesture(it)
        }
    }

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                val wv = attachedWebView ?: return false
                val hit = wv.hitTestResult
                val isLink = hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                    hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE ||
                    hit.type == WebView.HitTestResult.EMAIL_TYPE ||
                    hit.type == WebView.HitTestResult.PHONE_TYPE

                val decision = InputPriorityEngine.resolveTap(
                    isSelectionActive = listener.isSelectionActive(),
                    isLinkHit = isLink,
                    isOverlayOpen = listener.isOverlayOpen(),
                    x = e.x,
                    y = e.y,
                    viewportWidth = width,
                    viewportHeight = height,
                    grid = currentTapGrid
                )
                return when (decision.outcome) {
                    TapOutcome.DEFER_TO_SELECTION,
                    TapOutcome.DEFER_TO_LINK -> false
                    TapOutcome.DISMISS_OVERLAY -> {
                        decision.action?.let { listener.onZoneOrKeyAction(it) }
                        true
                    }
                    TapOutcome.EXECUTE_ZONE_ACTION -> {
                        decision.action?.let { listener.onZoneTapped(decision.zoneCol, decision.zoneRow, it) }
                        true
                    }
                }
            }

            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (e1 == null || listener.isSelectionActive() || listener.isOverlayOpen()) {
                    return false
                }
                if (listener.currentPaginationMode() == PaginationMode.VERTICAL_SCROLL) {
                    return false
                }
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                if (abs(dx) > touchSlop * 2 && abs(dx) > abs(dy) * 1.25f && abs(velocityX) > 250f) {
                    if (dx < 0) listener.onZoneOrKeyAction(NineZoneAction.NEXT_PAGE)
                    else listener.onZoneOrKeyAction(NineZoneAction.PREV_PAGE)
                    return true
                }
                return false
            }
        }
    )

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        descendantFocusability = FOCUS_AFTER_DESCENDANTS
        addView(transitionOverlay)
    }

    @Volatile
    private var currentTapGrid: TapZoneGrid = tapGrid

    fun updateTapGrid(next: TapZoneGrid) {
        currentTapGrid = next
    }

    fun attachWebView(webView: WebView) {
        attachedWebView?.let { removeView(it) }
        attachedWebView = webView
        // Place WebView beneath transitionOverlay so snapshot overlay animates above it
        addView(webView, 0)
    }

    fun animatePageTurn(
        mode: PageTransitionMode,
        forward: Boolean,
        commitNewPage: () -> Unit
    ) {
        val wv = attachedWebView
        if (wv == null) {
            commitNewPage()
            perfRecorder.markPageTurnVisible()
            return
        }
        transitionCoordinator.captureAndAnimateTransition(
            contentView = wv,
            mode = mode,
            forward = forward,
            commitNewPage = commitNewPage,
            onTransitionComplete = {
                perfRecorder.markPageTurnVisible()
            }
        )
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            perfRecorder.markTouchDown()
            downX = ev.x
            downY = ev.y
            edgeActivated = false
            trackingEdge = if (listener.isOverlayOpen() || listener.isSelectionActive()) {
                EdgeSwipeKind.NONE
            } else {
                when (val candidate = InputPriorityEngine.classifyEdgeRegion(ev.x, width)) {
                    EdgeSwipeKind.LEFT_BRIGHTNESS ->
                        if (listener.isLeftEdgeBrightnessEnabled()) candidate else EdgeSwipeKind.NONE
                    EdgeSwipeKind.RIGHT_FONT_SIZE ->
                        if (listener.isRightEdgeFontSizeEnabled()) candidate else EdgeSwipeKind.NONE
                    EdgeSwipeKind.NONE -> EdgeSwipeKind.NONE
                }
            }
            edgeStartBrightness = listener.currentBrightness()
            edgeStartFontPx = listener.currentFontSizePx()
        }

        if (trackingEdge != EdgeSwipeKind.NONE && ev.actionMasked == MotionEvent.ACTION_MOVE) {
            val dx = ev.x - downX
            val dy = ev.y - downY
            if (!edgeActivated && abs(dy) > touchSlop && abs(dy) > abs(dx) * 1.4f) {
                edgeActivated = true
            }
            if (edgeActivated) {
                when (trackingEdge) {
                    EdgeSwipeKind.LEFT_BRIGHTNESS -> {
                        pendingBrightness = InputPriorityEngine.computeAdjustedBrightness(
                            edgeStartBrightness,
                            dy,
                            height
                        )
                    }
                    EdgeSwipeKind.RIGHT_FONT_SIZE -> {
                        pendingFontPx = InputPriorityEngine.computeAdjustedFontSizePx(
                            edgeStartFontPx,
                            dy,
                            height
                        )
                    }
                    EdgeSwipeKind.NONE -> Unit
                }
                scheduleEdgeChoreographer()
                return true
            }
        }

        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            if (edgeActivated) {
                edgeActivated = false
                trackingEdge = EdgeSwipeKind.NONE
                return true
            }
            trackingEdge = EdgeSwipeKind.NONE
        }

        // Handle immediate single-tap zones & horizontal swipes unless selection or link is active
        val handledByDetector = gestureDetector.onTouchEvent(ev)
        if (handledByDetector) {
            val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val mapped = InputPriorityEngine.mapHardwareKeyToAction(
                event.keyCode,
                listener.currentPaginationMode()
            )
            if (mapped != null) {
                val now = SystemClock.uptimeMillis()
                // Throttle key repeat so held D-pad/Volume keys cannot flood transitions or JS
                val minIntervalMs = if (event.repeatCount > 0) 140L else 0L
                if (now - lastHardwareKeyActionMs >= minIntervalMs) {
                    lastHardwareKeyActionMs = now
                    perfRecorder.markTouchDown()
                    listener.onZoneOrKeyAction(mapped)
                }
                return true
            }
        } else if (event.action == KeyEvent.ACTION_UP) {
            val mapped = InputPriorityEngine.mapHardwareKeyToAction(
                event.keyCode,
                listener.currentPaginationMode()
            )
            if (mapped != null) return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun scheduleEdgeChoreographer() {
        if (!choreographerScheduled) {
            choreographerScheduled = true
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
    }

    override fun onDetachedFromWindow() {
        choreographerScheduled = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        transitionCoordinator.releaseMemory()
        super.onDetachedFromWindow()
    }
}
