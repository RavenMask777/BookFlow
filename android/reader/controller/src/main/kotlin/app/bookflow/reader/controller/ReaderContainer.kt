package app.bookflow.reader.controller

import android.content.Context
import android.graphics.Color
import android.os.SystemClock
import android.view.Choreographer
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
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
    fun onVerticalPullChanged(pull: PullStateUpdate) {}
    fun onVerticalPullTriggered(direction: PullDirection) {}
    fun canInteractiveTurnWithinChapter(forward: Boolean): Boolean = false
    fun canInteractiveTurn(forward: Boolean): Boolean = canInteractiveTurnWithinChapter(forward)
    fun isCrossChapterTurn(forward: Boolean): Boolean = false
    fun commitPageForDrag(forward: Boolean) {}
    fun revertPageForDrag(forward: Boolean) {}
    fun isSelectionActive(): Boolean
    fun isOverlayOpen(): Boolean
    fun isDragBlockedByOverlay(): Boolean = isOverlayOpen()
    fun currentPaginationMode(): PaginationMode
    fun currentTransitionMode(): PageTransitionMode = PageTransitionMode.CURL
    fun currentAnimationSpeedMs(): Int = 320
    fun currentReaderBgColorInt(): Int = Color.WHITE
    fun currentHasBackgroundTexture(): Boolean = false
    fun currentReaderBgTextureBitmap(): android.graphics.Bitmap? = null
    fun currentReaderBgTextureAlpha(): Float = 1f
    fun canUseWindowPixelCopy(): Boolean = false
    fun currentBrightness(): Float
    fun currentFontSizePx(): Int
    fun isLeftEdgeBrightnessEnabled(): Boolean = true
    fun isRightEdgeFontSizeEnabled(): Boolean = true
    fun isVolumeKeyPageTurnEnabled(): Boolean = true
    fun isVolumeKeysInverted(): Boolean = false
    fun isPinchToZoomEnabled(): Boolean = true
    fun onVolumeKeyPageTurned() {}
}

/**
 * Native FrameLayout wrapping the reader WebView and GPU-accelerated TransitionOverlayView.
 * Owns touch priority, 9-zone taps, live finger-following curl/slide drag, vertical overscroll
 * pull-to-load chapter physics, Choreographer edge swipes, and throttled hardware keys.
 */
class ReaderContainer(
    context: Context,
    private val perfRecorder: PerfRecorder,
    private val listener: ReaderControllerListener,
    private val tapGrid: TapZoneGrid = TapZoneGrid()
) : FrameLayout(context) {

    private val incomingBackingView = View(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        visibility = View.GONE
    }

    private val transitionOverlay = TransitionOverlayView(context).apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    val transitionCoordinator = PageTransitionCoordinator(transitionOverlay).also {
        it.attachIncomingBackingView(incomingBackingView)
        it.backgroundTextureProvider = {
            val bmp = listener.currentReaderBgTextureBitmap()
            if (bmp != null) bmp to listener.currentReaderBgTextureAlpha() else null
        }
    }
    private var attachedWebView: WebView? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val pullThresholdPx = resources.displayMetrics.density * 72f
    private val pullMaxDistancePx = resources.displayMetrics.density * 124f

    private var downX = 0f
    private var downY = 0f
    private var trackingEdge = EdgeSwipeKind.NONE
    private var edgeActivated = false
    private var edgeStartBrightness = 0.5f
    private var edgeStartFontPx = 18
    private var pendingBrightness: Float? = null
    private var pendingFontPx: Int? = null
    private var choreographerScheduled = false

    // Horizontal interactive page drag state
    private var horizontalDragAttempted = false
    private var horizontalDragActive = false
    private var horizontalDragAbsorbed = false
    private var horizontalDragForward = true
    private var velocityTracker: VelocityTracker? = null

    // Vertical overscroll pull-to-load state
    private var pullState = PullStateUpdate()

    private var lastHardwareKeyActionMs = 0L
    private var interceptedHardwareKeyCode = KeyEvent.KEYCODE_UNKNOWN

    // Two-finger pinch-to-zoom font size state
    private var pinchActive = false
    private var pinchStartFontPx = 18
    private var pinchAccumulatedScale = 1f
    private var pinchLastDispatchedPx = -1
    private val scaleGestureDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                if (!listener.isPinchToZoomEnabled() || listener.isOverlayOpen() || listener.isSelectionActive()) {
                    return false
                }
                pinchActive = true
                pinchStartFontPx = listener.currentFontSizePx()
                pinchAccumulatedScale = 1f
                pinchLastDispatchedPx = pinchStartFontPx
                trackingEdge = EdgeSwipeKind.NONE
                edgeActivated = false
                horizontalDragAttempted = true
                horizontalDragActive = false
                horizontalDragAbsorbed = false
                resetPullState()
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                if (!pinchActive || !listener.isPinchToZoomEnabled()) return false
                pinchAccumulatedScale = (pinchAccumulatedScale * detector.scaleFactor).coerceIn(0.45f, 2.4f)
                val targetPx = InputPriorityEngine.computePinchedFontSizePx(
                    startFontPx = pinchStartFontPx,
                    scaleFactor = pinchAccumulatedScale
                )
                if (targetPx != pinchLastDispatchedPx) {
                    pinchLastDispatchedPx = targetPx
                    pendingFontPx = targetPx
                    scheduleEdgeChoreographer()
                }
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                pinchActive = false
                pinchAccumulatedScale = 1f
                pinchLastDispatchedPx = -1
            }
        }
    )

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
                if (e1 == null || listener.isSelectionActive() || listener.isDragBlockedByOverlay()) {
                    return false
                }
                if (horizontalDragActive || transitionCoordinator.isDragging) {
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
        clipChildren = true
        clipToPadding = true
        addView(incomingBackingView)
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
        onTransitionComplete: (() -> Unit)? = null,
        commitNewPage: () -> Unit
    ) {
        val wv = attachedWebView
        if (wv == null) {
            commitNewPage()
            perfRecorder.markPageTurnVisible()
            onTransitionComplete?.invoke()
            return
        }
        transitionCoordinator.captureAndAnimateTransition(
            contentView = wv,
            mode = mode,
            forward = forward,
            durationMs = listener.currentAnimationSpeedMs().toLong(),
            paperBgColor = listener.currentReaderBgColorInt(),
            hasBackgroundTexture = listener.currentHasBackgroundTexture(),
            allowPixelCopy = listener.canUseWindowPixelCopy(),
            commitNewPage = commitNewPage,
            onTransitionComplete = {
                perfRecorder.markPageTurnVisible()
                onTransitionComplete?.invoke()
            }
        )
    }

    fun beginChapterTransitionHold(
        mode: PageTransitionMode,
        forward: Boolean
    ): Boolean {
        val wv = attachedWebView ?: return false
        return transitionCoordinator.captureAndHoldForChapterTransition(
            contentView = wv,
            mode = mode,
            forward = forward,
            durationMs = listener.currentAnimationSpeedMs().toLong(),
            paperBgColor = listener.currentReaderBgColorInt(),
            hasBackgroundTexture = listener.currentHasBackgroundTexture(),
            onTransitionComplete = {
                perfRecorder.markPageTurnVisible()
            }
        )
    }

    fun hasPendingChapterTransition(): Boolean = transitionCoordinator.isWaitingForChapterReveal

    fun revealPendingChapterTransition() {
        transitionCoordinator.revealPendingChapterTransition()
    }

    private fun resetPullState() {
        if (pullState.direction != null || pullState.anchorY != null || pullState.progress > 0f) {
            pullState = PullStateUpdate()
            listener.onVerticalPullChanged(pullState)
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val action = ev.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            perfRecorder.markTouchDown()
            downX = ev.x
            downY = ev.y
            edgeActivated = false
            horizontalDragAttempted = false
            horizontalDragActive = false
            horizontalDragAbsorbed = false
            velocityTracker?.recycle()
            velocityTracker = VelocityTracker.obtain().also { it.addMovement(ev) }
            resetPullState()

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
            pinchActive = false
            pinchAccumulatedScale = 1f
            pinchLastDispatchedPx = -1
        } else {
            velocityTracker?.addMovement(ev)
        }

        // 0. Two-finger Pinch-to-Zoom Font Size
        if (listener.isPinchToZoomEnabled() && !listener.isOverlayOpen() && !listener.isSelectionActive()) {
            scaleGestureDetector.onTouchEvent(ev)
            if (pinchActive || ev.pointerCount >= 2) {
                if (pinchActive && (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_MOVE)) {
                    if (action == MotionEvent.ACTION_POINTER_DOWN) {
                        val cancel = MotionEvent.obtain(ev).apply { this.action = MotionEvent.ACTION_CANCEL }
                        super.dispatchTouchEvent(cancel)
                        cancel.recycle()
                    }
                    return true
                }
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    pinchActive = false
                    pinchAccumulatedScale = 1f
                    pinchLastDispatchedPx = -1
                    velocityTracker?.recycle()
                    velocityTracker = null
                    return true
                }
            }
        }

        // 1. Edge Swipes (Brightness / Font Size)
        if (trackingEdge != EdgeSwipeKind.NONE && action == MotionEvent.ACTION_MOVE && !horizontalDragActive) {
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

        val mode = listener.currentPaginationMode()

        // 2. Vertical Overscroll Pull-to-Load Chapter Navigation in VERTICAL_SCROLL mode
        val pullWebView = attachedWebView
        if (mode == PaginationMode.VERTICAL_SCROLL &&
            !edgeActivated &&
            !listener.isOverlayOpen() &&
            !listener.isSelectionActive() &&
            pullWebView != null
        ) {
            val wv = pullWebView
            when (action) {
                MotionEvent.ACTION_MOVE -> {
                    val atTop = !wv.canScrollVertically(-1)
                    val atBottom = !wv.canScrollVertically(1)
                    val nextPull = VerticalPullPhysics.computeVerticalPull(
                        atTop = atTop,
                        atBottom = atBottom,
                        currentY = ev.y,
                        anchorY = pullState.anchorY,
                        currentDirection = pullState.direction,
                        threshold = pullThresholdPx,
                        maxDistance = pullMaxDistancePx
                    )
                    if (nextPull != pullState) {
                        pullState = nextPull
                        listener.onVerticalPullChanged(nextPull)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val dir = pullState.direction
                    val ready = pullState.isReady
                    resetPullState()
                    if (ready && dir != null) {
                        listener.onVerticalPullTriggered(dir)
                        val cancel = MotionEvent.obtain(ev).apply { this.action = MotionEvent.ACTION_CANCEL }
                        super.dispatchTouchEvent(cancel)
                        cancel.recycle()
                        return true
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    resetPullState()
                }
            }
        }

        // 3. Interactive Finger-Following Page Curl / Slide Drag in Paged Modes
        val dragWebView = attachedWebView
        if (mode != PaginationMode.VERTICAL_SCROLL &&
            !edgeActivated &&
            !listener.isDragBlockedByOverlay() &&
            !listener.isSelectionActive() &&
            dragWebView != null
        ) {
            val wv = dragWebView
            if (action == MotionEvent.ACTION_MOVE) {
                val dx = ev.x - downX
                val dy = ev.y - downY
                if (!horizontalDragActive && !horizontalDragAttempted && abs(dx) > touchSlop && abs(dx) > abs(dy) * 1.25f) {
                    horizontalDragAttempted = true
                    val forward = dx < 0f
                    val transitionMode = listener.currentTransitionMode()
                    val canTurn = listener.canInteractiveTurn(forward)
                    if (transitionMode != PageTransitionMode.INSTANT && canTurn) {
                        val isCrossChapter = listener.isCrossChapterTurn(forward)
                        val started = transitionCoordinator.beginInteractiveDrag(
                            contentView = wv,
                            mode = transitionMode,
                            forward = forward,
                            touchYRatio = (ev.y / height.coerceAtLeast(1).toFloat()),
                            paperBgColor = listener.currentReaderBgColorInt(),
                            isCrossChapter = isCrossChapter,
                            hasBackgroundTexture = listener.currentHasBackgroundTexture(),
                            initialDeltaX = dx,
                            initialDeltaY = dy,
                            downY = downY,
                            commitNewPage = { listener.commitPageForDrag(forward) },
                            revertOldPage = { listener.revertPageForDrag(forward) },
                            onCommitComplete = { perfRecorder.markPageTurnVisible() }
                        )
                        if (started) {
                            horizontalDragActive = true
                            horizontalDragForward = forward
                            val cancel = MotionEvent.obtain(ev).apply { this.action = MotionEvent.ACTION_CANCEL }
                            super.dispatchTouchEvent(cancel)
                            cancel.recycle()
                        } else {
                            horizontalDragAbsorbed = true
                            horizontalDragForward = forward
                            val cancel = MotionEvent.obtain(ev).apply { this.action = MotionEvent.ACTION_CANCEL }
                            super.dispatchTouchEvent(cancel)
                            cancel.recycle()
                        }
                    } else {
                        // Even in INSTANT mode or at first/last page of book, cancel WebView touch
                        // so overflow-x: auto never natively pans between CSS columns.
                        horizontalDragAbsorbed = true
                        horizontalDragForward = forward
                        val cancel = MotionEvent.obtain(ev).apply { this.action = MotionEvent.ACTION_CANCEL }
                        super.dispatchTouchEvent(cancel)
                        cancel.recycle()
                    }
                }
                if (horizontalDragActive) {
                    transitionCoordinator.updateInteractiveDrag(
                        deltaX = dx,
                        touchYRatio = ev.y / height.coerceAtLeast(1).toFloat(),
                        viewportWidth = width,
                        deltaY = dy
                    )
                    return true
                }
                if (horizontalDragAbsorbed) {
                    return true
                }
            } else if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && horizontalDragActive) {
                horizontalDragActive = false
                velocityTracker?.computeCurrentVelocity(1) // px per ms
                val vx = if (action == MotionEvent.ACTION_CANCEL) 0f else (velocityTracker?.xVelocity ?: 0f)
                velocityTracker?.recycle()
                velocityTracker = null
                transitionCoordinator.finishInteractiveDrag(
                    velocityPxPerMs = vx,
                    animationSpeedMs = listener.currentAnimationSpeedMs().toLong()
                )
                return true
            } else if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && horizontalDragAbsorbed) {
                horizontalDragAbsorbed = false
                velocityTracker?.computeCurrentVelocity(1)
                val vx = if (action == MotionEvent.ACTION_CANCEL) 0f else (velocityTracker?.xVelocity ?: 0f)
                velocityTracker?.recycle()
                velocityTracker = null
                if (action == MotionEvent.ACTION_UP && listener.canInteractiveTurn(horizontalDragForward)) {
                    val progress = (abs(ev.x - downX) / width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    if (PageCurlMath.shouldCommitPageTurn(progress, vx, horizontalDragForward)) {
                        listener.onZoneOrKeyAction(
                            if (horizontalDragForward) NineZoneAction.NEXT_PAGE else NineZoneAction.PREV_PAGE
                        )
                    }
                }
                return true
            }
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (horizontalDragActive) {
                horizontalDragActive = false
                transitionCoordinator.cancel()
            }
            horizontalDragAbsorbed = false
            velocityTracker?.recycle()
            velocityTracker = null
            if (edgeActivated) {
                edgeActivated = false
                trackingEdge = EdgeSwipeKind.NONE
                return true
            }
            trackingEdge = EdgeSwipeKind.NONE
        }

        // 4. Tap Zones & Fling (when interactive drag did not already claim gesture)
        val handledByDetector = gestureDetector.onTouchEvent(ev)
        if (handledByDetector) {
            val cancel = MotionEvent.obtain(ev).apply { this.action = MotionEvent.ACTION_CANCEL }
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val hasModifier = event.isCtrlPressed || event.isAltPressed || event.isMetaPressed
        val volumeEnabled = listener.isVolumeKeyPageTurnEnabled()
        val volumeInverted = listener.isVolumeKeysInverted()
        if (event.action == KeyEvent.ACTION_DOWN) {
            val mapped = InputPriorityEngine.shouldInterceptHardwareKey(
                keyCode = event.keyCode,
                mode = listener.currentPaginationMode(),
                isOverlayOpen = listener.isOverlayOpen(),
                hasModifierKey = hasModifier,
                volumeKeyPageTurn = volumeEnabled,
                invertVolumeKeys = volumeInverted
            )
            if (mapped != null) {
                interceptedHardwareKeyCode = event.keyCode
                val now = SystemClock.uptimeMillis()
                // Throttle key repeat so held D-pad/Volume keys cannot flood transitions or JS
                val minIntervalMs = if (event.repeatCount > 0) 140L else 0L
                if (now - lastHardwareKeyActionMs >= minIntervalMs) {
                    lastHardwareKeyActionMs = now
                    perfRecorder.markTouchDown()
                    if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                        listener.onVolumeKeyPageTurned()
                    }
                    listener.onZoneOrKeyAction(mapped)
                }
                return true
            }
            interceptedHardwareKeyCode = KeyEvent.KEYCODE_UNKNOWN
        } else if (event.action == KeyEvent.ACTION_UP) {
            if (interceptedHardwareKeyCode == event.keyCode) {
                interceptedHardwareKeyCode = KeyEvent.KEYCODE_UNKNOWN
                return true
            }
            val mapped = InputPriorityEngine.shouldInterceptHardwareKey(
                keyCode = event.keyCode,
                mode = listener.currentPaginationMode(),
                isOverlayOpen = listener.isOverlayOpen(),
                hasModifierKey = hasModifier,
                volumeKeyPageTurn = volumeEnabled,
                invertVolumeKeys = volumeInverted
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
        velocityTracker?.recycle()
        velocityTracker = null
        transitionCoordinator.releaseMemory()
        super.onDetachedFromWindow()
    }
}
