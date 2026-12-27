package app.bookflow.reader.controller

import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PaginationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ControllerInputTest {

    @Test
    fun inputPriorityDeferrsToSelectionThenLinksThenOverlay() {
        val sel = InputPriorityEngine.resolveTap(
            isSelectionActive = true,
            isLinkHit = true,
            isOverlayOpen = true,
            x = 10f, y = 10f,
            viewportWidth = 900, viewportHeight = 1600
        )
        assertEquals(TapOutcome.DEFER_TO_SELECTION, sel.outcome)

        val link = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = true,
            isOverlayOpen = true,
            x = 10f, y = 10f,
            viewportWidth = 900, viewportHeight = 1600
        )
        assertEquals(TapOutcome.DEFER_TO_LINK, link.outcome)

        val overlay = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = false,
            isOverlayOpen = true,
            x = 10f, y = 10f,
            viewportWidth = 900, viewportHeight = 1600
        )
        assertEquals(TapOutcome.DISMISS_OVERLAY, overlay.outcome)
        assertEquals(NineZoneAction.TOGGLE_MENU, overlay.action)
    }

    @Test
    fun nineZoneBoundariesResolveDeterministically() {
        val left = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = false,
            isOverlayOpen = false,
            x = 100f, y = 800f,
            viewportWidth = 900, viewportHeight = 1600
        )
        assertEquals(NineZoneAction.PREV_PAGE, left.action)
        assertEquals(0, left.zoneCol)

        val center = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = false,
            isOverlayOpen = false,
            x = 450f, y = 800f,
            viewportWidth = 900, viewportHeight = 1600
        )
        assertEquals(NineZoneAction.TOGGLE_MENU, center.action)
        assertEquals(1, center.zoneCol)

        val right = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = false,
            isOverlayOpen = false,
            x = 899f, y = 1599f,
            viewportWidth = 900, viewportHeight = 1600
        )
        assertEquals(NineZoneAction.NEXT_PAGE, right.action)
        assertEquals(2, right.zoneCol)
        assertEquals(2, right.zoneRow)
    }

    @Test
    fun customNineZoneGridPreservesChapterTocAndOptionsActions() {
        val customGrid = app.bookflow.core.model.TapZoneGrid(
            listOf(
                NineZoneAction.PREV_CHAPTER, NineZoneAction.TOC, NineZoneAction.NEXT_CHAPTER,
                NineZoneAction.PREV_PAGE, NineZoneAction.OPTIONS, NineZoneAction.NEXT_PAGE,
                NineZoneAction.BOOKMARK, NineZoneAction.TOGGLE_MENU, NineZoneAction.NONE
            )
        )
        val topLeft = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = false,
            isOverlayOpen = false,
            x = 50f, y = 50f,
            viewportWidth = 900, viewportHeight = 1600,
            grid = customGrid
        )
        assertEquals(NineZoneAction.PREV_CHAPTER, topLeft.action)

        val topCenter = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = false,
            isOverlayOpen = false,
            x = 450f, y = 50f,
            viewportWidth = 900, viewportHeight = 1600,
            grid = customGrid
        )
        assertEquals(NineZoneAction.TOC, topCenter.action)

        val topRight = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = false,
            isOverlayOpen = false,
            x = 850f, y = 50f,
            viewportWidth = 900, viewportHeight = 1600,
            grid = customGrid
        )
        assertEquals(NineZoneAction.NEXT_CHAPTER, topRight.action)

        val midCenter = InputPriorityEngine.resolveTap(
            isSelectionActive = false,
            isLinkHit = false,
            isOverlayOpen = false,
            x = 450f, y = 800f,
            viewportWidth = 900, viewportHeight = 1600,
            grid = customGrid
        )
        assertEquals(NineZoneAction.OPTIONS, midCenter.action)
    }

    @Test
    fun edgeClassificationAndClampingStayWithinSafeBounds() {
        assertEquals(EdgeSwipeKind.LEFT_BRIGHTNESS, InputPriorityEngine.classifyEdgeRegion(40f, 1000))
        assertEquals(EdgeSwipeKind.RIGHT_FONT_SIZE, InputPriorityEngine.classifyEdgeRegion(920f, 1000))
        assertEquals(EdgeSwipeKind.NONE, InputPriorityEngine.classifyEdgeRegion(500f, 1000))

        assertEquals(1.0f, InputPriorityEngine.computeAdjustedBrightness(0.8f, -900f, 1000), 0.001f)
        assertEquals(0.02f, InputPriorityEngine.computeAdjustedBrightness(0.1f, 900f, 1000), 0.001f)

        assertEquals(34, InputPriorityEngine.computeAdjustedFontSizePx(28, -900f, 1000))
        assertEquals(12, InputPriorityEngine.computeAdjustedFontSizePx(15, 900f, 1000))
    }

    @Test
    fun hardwareDpadAndVolumeKeysMapCorrectlyPerMode() {
        assertEquals(
            NineZoneAction.NEXT_PAGE,
            InputPriorityEngine.mapHardwareKeyToAction(
                InputPriorityEngine.AndroidKeyCodes.DPAD_RIGHT,
                PaginationMode.PROTO_A_NATIVE_SCROLL
            )
        )
        assertEquals(
            NineZoneAction.PREV_PAGE,
            InputPriorityEngine.mapHardwareKeyToAction(
                InputPriorityEngine.AndroidKeyCodes.VOLUME_UP,
                PaginationMode.PROTO_A_JS_SCROLL
            )
        )
        // Up/Down D-pad scrolls naturally in vertical reading mode instead of overriding page turns
        assertNull(
            InputPriorityEngine.mapHardwareKeyToAction(
                InputPriorityEngine.AndroidKeyCodes.DPAD_DOWN,
                PaginationMode.VERTICAL_SCROLL
            )
        )
    }

    @Test
    fun hardwareKeyInterceptionRespectsOverlaysAndModifiers() {
        assertEquals(
            NineZoneAction.NEXT_PAGE,
            InputPriorityEngine.shouldInterceptHardwareKey(
                keyCode = InputPriorityEngine.AndroidKeyCodes.SPACE,
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                isOverlayOpen = false,
                hasModifierKey = false
            )
        )
        assertNull(
            InputPriorityEngine.shouldInterceptHardwareKey(
                keyCode = InputPriorityEngine.AndroidKeyCodes.SPACE,
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                isOverlayOpen = true,
                hasModifierKey = false
            )
        )
        assertNull(
            InputPriorityEngine.shouldInterceptHardwareKey(
                keyCode = InputPriorityEngine.AndroidKeyCodes.DPAD_RIGHT,
                mode = PaginationMode.PROTO_A_JS_SCROLL,
                isOverlayOpen = false,
                hasModifierKey = true
            )
        )
        assertNull(
            InputPriorityEngine.shouldInterceptHardwareKey(
                keyCode = InputPriorityEngine.AndroidKeyCodes.ENTER,
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                isOverlayOpen = true,
                hasModifierKey = false
            )
        )
    }

    @Test
    fun volumeKeysRespectToggleAndInvertFlags() {
        assertNull(
            InputPriorityEngine.shouldInterceptHardwareKey(
                keyCode = InputPriorityEngine.AndroidKeyCodes.VOLUME_DOWN,
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                isOverlayOpen = false,
                hasModifierKey = false,
                volumeKeyPageTurn = false
            )
        )
        assertNull(
            InputPriorityEngine.mapHardwareKeyToAction(
                keyCode = InputPriorityEngine.AndroidKeyCodes.VOLUME_UP,
                mode = PaginationMode.VERTICAL_SCROLL,
                volumeKeyPageTurn = false
            )
        )
        assertEquals(
            NineZoneAction.PREV_PAGE,
            InputPriorityEngine.mapHardwareKeyToAction(
                keyCode = InputPriorityEngine.AndroidKeyCodes.VOLUME_DOWN,
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                volumeKeyPageTurn = true,
                invertVolumeKeys = true
            )
        )
        assertEquals(
            NineZoneAction.NEXT_PAGE,
            InputPriorityEngine.mapHardwareKeyToAction(
                keyCode = InputPriorityEngine.AndroidKeyCodes.VOLUME_UP,
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                volumeKeyPageTurn = true,
                invertVolumeKeys = true
            )
        )
    }

    @Test
    fun pinchedFontSizeScalesAndClampsSafely() {
        assertEquals(18, InputPriorityEngine.computePinchedFontSizePx(18, 1.0f))
        assertEquals(27, InputPriorityEngine.computePinchedFontSizePx(18, 1.5f))
        assertEquals(36, InputPriorityEngine.computePinchedFontSizePx(24, 5.0f))
        assertEquals(10, InputPriorityEngine.computePinchedFontSizePx(14, 0.1f))
        assertEquals(20, InputPriorityEngine.computePinchedFontSizePx(20, Float.NaN))
    }

    @Test
    fun systemBarPolicyControlsNotificationAndNavBarsIndependently() {
        // Outside reader: both bars always visible
        val bookshelf = SystemBarPolicy.computeVisibility(
            inReader = false,
            overlayOpen = false,
            hideNotificationPanel = true
        )
        assertEquals(SystemBarsVisibility(hideStatusBar = false, hideNavigationBar = false), bookshelf)

        // Inside reader with menu/sheet/drawer open: both bars forced visible
        val menuOpen = SystemBarPolicy.computeVisibility(
            inReader = true,
            overlayOpen = true,
            hideNotificationPanel = true
        )
        assertEquals(SystemBarsVisibility(hideStatusBar = false, hideNavigationBar = false), menuOpen)

        // Distraction-free reading with hideNotificationPanel = true: hide both
        val fullImmersive = SystemBarPolicy.computeVisibility(
            inReader = true,
            overlayOpen = false,
            hideNotificationPanel = true
        )
        assertEquals(SystemBarsVisibility(hideStatusBar = true, hideNavigationBar = true), fullImmersive)

        // Distraction-free reading with hideNotificationPanel = false: keep status bar, hide nav bar
        val keepNotification = SystemBarPolicy.computeVisibility(
            inReader = true,
            overlayOpen = false,
            hideNotificationPanel = false
        )
        assertEquals(SystemBarsVisibility(hideStatusBar = false, hideNavigationBar = true), keepNotification)

        // Contents drawer open in reader with hideNotificationPanel = true: keep both bars hidden
        val tocImmersive = SystemBarPolicy.computeVisibility(
            inReader = true,
            overlayOpen = true,
            hideNotificationPanel = true,
            keepReadingBars = true
        )
        assertEquals(SystemBarsVisibility(hideStatusBar = true, hideNavigationBar = true), tocImmersive)

        // Contents drawer open in reader with hideNotificationPanel = false: keep status bar, hide nav bar
        val tocKeepStatus = SystemBarPolicy.computeVisibility(
            inReader = true,
            overlayOpen = true,
            hideNotificationPanel = false,
            keepReadingBars = true
        )
        assertEquals(SystemBarsVisibility(hideStatusBar = false, hideNavigationBar = true), tocKeepStatus)

        // Outside reader: bars stay visible even if keepReadingBars = true
        val libraryGuard = SystemBarPolicy.computeVisibility(
            inReader = false,
            overlayOpen = true,
            hideNotificationPanel = true,
            keepReadingBars = true
        )
        assertEquals(SystemBarsVisibility(hideStatusBar = false, hideNavigationBar = false), libraryGuard)
    }

    @Test
    fun verticalPullPhysicsTracksBoundaryAnchorProgressAndEaseBack() {
        val anchor = VerticalPullPhysics.computeVerticalPull(
            atTop = false,
            atBottom = true,
            currentY = 1000f,
            anchorY = null,
            currentDirection = null,
            threshold = 100f
        )
        assertEquals(1000f, anchor.anchorY)
        assertNull(anchor.direction)

        // Pull upward 200px at 0.65 resistance => 130px clamped to maxDistance 120px => progress 1.0 (ready)
        val pulled = VerticalPullPhysics.computeVerticalPull(
            atTop = false,
            atBottom = true,
            currentY = 800f,
            anchorY = anchor.anchorY,
            currentDirection = anchor.direction,
            threshold = 100f,
            maxDistance = 120f,
            resistance = 0.65f
        )
        assertEquals(PullDirection.NEXT, pulled.direction)
        assertEquals(120f, pulled.distance, 0.01f)
        assertEquals(1f, pulled.progress, 0.01f)
        assertEquals(true, pulled.isReady)

        // Ease completely back past anchor resets state cleanly
        val easedBack = VerticalPullPhysics.computeVerticalPull(
            atTop = false,
            atBottom = true,
            currentY = 1020f,
            anchorY = pulled.anchorY,
            currentDirection = pulled.direction,
            threshold = 100f
        )
        assertNull(easedBack.direction)
        assertEquals(0f, easedBack.progress, 0.001f)
        assertEquals(false, easedBack.isReady)
    }

    @Test
    fun pageCurlMathComputesBoundedGeometryAndVelocityCommits() {
        val start = PageCurlMath.computePageCurlGeometry(forward = true, rawProgress = 0f, fingerYRatio = 0.5f)
        assertEquals(1f, start.topFoldFraction, 0.001f)
        assertEquals(0f, start.flapWidthFraction, 0.001f)

        val mid = PageCurlMath.computePageCurlGeometry(forward = true, rawProgress = 0.5f, fingerYRatio = 0.85f)
        assertEquals(true, mid.flapWidthFraction in 0.1f..0.32f)
        assertEquals(true, mid.shadowOpacity > 0.5f)
        assertEquals(true, mid.topFoldFraction in 0f..1f)
        assertEquals(true, mid.bottomFoldFraction in 0f..1f)

        val end = PageCurlMath.computePageCurlGeometry(forward = true, rawProgress = 1f, fingerYRatio = 0.5f)
        assertEquals(0f, end.topFoldFraction, 0.001f)
        assertEquals(0f, end.shadowOpacity, 0.001f)

        // Fling velocity overrides small drag distance
        assertEquals(true, PageCurlMath.shouldCommitPageTurn(progress = 0.08f, velocityPxPerMs = -0.6f, forward = true))
        assertEquals(false, PageCurlMath.shouldCommitPageTurn(progress = 0.45f, velocityPxPerMs = 0.6f, forward = true))
        assertEquals(true, PageCurlMath.shouldCommitPageTurn(progress = 0.35f, velocityPxPerMs = 0f, forward = true))
    }

    @Test
    fun pageTransitionModesRemainDistinctIncludingSlideAndCover() {
        val modes = app.bookflow.core.model.PageTransitionMode.entries
        assertEquals(6, modes.size)
        assertEquals(true, modes.contains(app.bookflow.core.model.PageTransitionMode.SLIDE))
        assertEquals(true, modes.contains(app.bookflow.core.model.PageTransitionMode.COVER))
        assertEquals(false, app.bookflow.core.model.PageTransitionMode.SLIDE == app.bookflow.core.model.PageTransitionMode.COVER)
    }

    @Test
    fun transitionTimingRespectsFullDurationRangeAndSmoothEasing() {
        assertEquals(150L, clampAnimationSpeedMs(60L))
        assertEquals(950L, clampAnimationSpeedMs(950L))
        assertEquals(1200L, clampAnimationSpeedMs(2500L))

        // Cubic ease-in-out starts at 0, reaches exact 0.5 midpoint, and ends at 1.0
        assertEquals(0f, computeTransitionEasedFraction(0L, 1000L, smoothInOut = true), 0.001f)
        assertEquals(0.5f, computeTransitionEasedFraction(500L, 1000L, smoothInOut = true), 0.001f)
        assertEquals(1f, computeTransitionEasedFraction(1000L, 1000L, smoothInOut = true), 0.001f)

        // Drag finish scales proportionally with configured animationSpeedMs up to 1200ms
        assertEquals(900L, computeDragFinishDurationMs(0.75f, 1200L))
        assertEquals(120L, computeDragFinishDurationMs(0.05f, 320L))

        // Backward page / previous-chapter drags commit on positive rightward velocity or >32% drag
        assertEquals(true, PageCurlMath.shouldCommitPageTurn(progress = 0.08f, velocityPxPerMs = 0.6f, forward = false))
        assertEquals(false, PageCurlMath.shouldCommitPageTurn(progress = 0.45f, velocityPxPerMs = -0.6f, forward = false))
        val backMid = PageCurlMath.computePageCurlGeometry(forward = false, rawProgress = 0.5f, fingerYRatio = 0.5f)
        assertEquals(true, backMid.topFoldFraction in 0f..1f)
        assertEquals(true, backMid.flapWidthFraction > 0.05f)
    }

    @Test
    fun darkPaperLuminanceThresholdDetectsOledAndDarkThemes() {
        assertEquals(0f, PageCurlMath.computeCurlPaperLuminance(0xFF000000.toInt()), 0.01f)
        assertEquals(255f, PageCurlMath.computeCurlPaperLuminance(0xFFFFFFFF.toInt()), 0.01f)
        assertEquals(true, PageCurlMath.isDarkPaperColor(0xFF000000.toInt()))
        assertEquals(true, PageCurlMath.isDarkPaperColor(0xFF1A1A22.toInt()))
        assertEquals(false, PageCurlMath.isDarkPaperColor(0xFF323232.toInt()))
        assertEquals(false, PageCurlMath.isDarkPaperColor(0xFFF5E6C8.toInt()))
        assertEquals(false, PageCurlMath.isDarkPaperColor(0xFFFFFFFF.toInt()))
    }

    @Test
    fun hardwareKeyboardShortcutsMapAndRespectOverlaysAndModifiers() {
        val codes = InputPriorityEngine.AndroidKeyCodes
        val expected = listOf(
            codes.KEY_J to NineZoneAction.NEXT_PAGE,
            codes.KEY_K to NineZoneAction.PREV_PAGE,
            codes.RIGHT_BRACKET to NineZoneAction.NEXT_CHAPTER,
            codes.LEFT_BRACKET to NineZoneAction.PREV_CHAPTER,
            codes.KEY_T to NineZoneAction.TOC,
            codes.KEY_B to NineZoneAction.BOOKMARK,
            codes.KEY_O to NineZoneAction.OPTIONS,
            codes.KEY_M to NineZoneAction.TOGGLE_MENU
        )
        for ((keyCode, expectedAction) in expected) {
            assertEquals(
                expectedAction,
                InputPriorityEngine.shouldInterceptHardwareKey(
                    keyCode = keyCode,
                    mode = PaginationMode.VERTICAL_SCROLL,
                    isOverlayOpen = false,
                    hasModifierKey = false
                )
            )
            assertNull(
                InputPriorityEngine.shouldInterceptHardwareKey(
                    keyCode = keyCode,
                    mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                    isOverlayOpen = true,
                    hasModifierKey = false
                )
            )
            assertNull(
                InputPriorityEngine.shouldInterceptHardwareKey(
                    keyCode = keyCode,
                    mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                    isOverlayOpen = false,
                    hasModifierKey = true
                )
            )
        }
    }
}
