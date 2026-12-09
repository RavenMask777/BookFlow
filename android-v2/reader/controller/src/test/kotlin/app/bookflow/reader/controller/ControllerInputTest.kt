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
                PaginationMode.PROTO_B_CONTROLLED_LAYOUT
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
}
