package app.bookflow.reader.controller

import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.TapZoneGrid
import kotlin.math.roundToInt

enum class TapOutcome {
    DEFER_TO_SELECTION,
    DEFER_TO_LINK,
    DISMISS_OVERLAY,
    EXECUTE_ZONE_ACTION
}

data class TapDecision(
    val outcome: TapOutcome,
    val action: NineZoneAction? = null,
    val zoneCol: Int = -1,
    val zoneRow: Int = -1
)

enum class EdgeSwipeKind {
    NONE,
    LEFT_BRIGHTNESS,
    RIGHT_FONT_SIZE
}

object InputPriorityEngine {

    /**
     * Spec §11.1 strict priority order:
     * 1. Active text selection
     * 2. Interactive EPUB elements (links/image anchors via WebView HitTestResult)
     * 3. Explicit reader controls/overlays
     * 4. Recognized gestures (handled upstream before single tap)
     * 5. 9-zone tap navigation
     */
    fun resolveTap(
        isSelectionActive: Boolean,
        isLinkHit: Boolean,
        isOverlayOpen: Boolean,
        x: Float,
        y: Float,
        viewportWidth: Int,
        viewportHeight: Int,
        grid: TapZoneGrid = TapZoneGrid()
    ): TapDecision {
        if (isSelectionActive) {
            return TapDecision(outcome = TapOutcome.DEFER_TO_SELECTION)
        }
        if (isLinkHit) {
            return TapDecision(outcome = TapOutcome.DEFER_TO_LINK)
        }
        if (isOverlayOpen) {
            return TapDecision(outcome = TapOutcome.DISMISS_OVERLAY, action = NineZoneAction.TOGGLE_MENU)
        }
        val w = viewportWidth.coerceAtLeast(1).toFloat()
        val h = viewportHeight.coerceAtLeast(1).toFloat()
        val col = ((x.coerceIn(0f, w - 0.01f) / w) * 3f).toInt().coerceIn(0, 2)
        val row = ((y.coerceIn(0f, h - 0.01f) / h) * 3f).toInt().coerceIn(0, 2)
        return TapDecision(
            outcome = TapOutcome.EXECUTE_ZONE_ACTION,
            action = grid.actionAt(col, row),
            zoneCol = col,
            zoneRow = row
        )
    }

    fun classifyEdgeRegion(x: Float, viewportWidth: Int, edgeFraction: Float = 0.14f): EdgeSwipeKind {
        val w = viewportWidth.coerceAtLeast(1).toFloat()
        val ratio = x / w
        return when {
            ratio <= edgeFraction -> EdgeSwipeKind.LEFT_BRIGHTNESS
            ratio >= (1f - edgeFraction) -> EdgeSwipeKind.RIGHT_FONT_SIZE
            else -> EdgeSwipeKind.NONE
        }
    }

    fun computeAdjustedBrightness(startBrightness: Float, deltaY: Float, viewportHeight: Int): Float {
        val base = if (startBrightness < 0f) 0.5f else startBrightness
        val h = viewportHeight.coerceAtLeast(120).toFloat()
        val normalized = (-deltaY / (h * 0.65f))
        return (base + normalized).coerceIn(0.02f, 1.0f)
    }

    fun computeAdjustedFontSizePx(startFontPx: Int, deltaY: Float, viewportHeight: Int): Int {
        val h = viewportHeight.coerceAtLeast(120).toFloat()
        val pxDelta = ((-deltaY / (h * 0.55f)) * 14f).roundToInt()
        return (startFontPx + pxDelta).coerceIn(12, 34)
    }

    fun mapHardwareKeyToAction(keyCode: Int, mode: PaginationMode): NineZoneAction? {
        return when (keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
            android.view.KeyEvent.KEYCODE_PAGE_DOWN,
            android.view.KeyEvent.KEYCODE_VOLUME_DOWN,
            android.view.KeyEvent.KEYCODE_SPACE -> NineZoneAction.NEXT_PAGE

            android.view.KeyEvent.KEYCODE_DPAD_LEFT,
            android.view.KeyEvent.KEYCODE_PAGE_UP,
            android.view.KeyEvent.KEYCODE_VOLUME_UP -> NineZoneAction.PREV_PAGE

            android.view.KeyEvent.KEYCODE_DPAD_DOWN ->
                if (mode == PaginationMode.VERTICAL_SCROLL) null else NineZoneAction.NEXT_PAGE

            android.view.KeyEvent.KEYCODE_DPAD_UP ->
                if (mode == PaginationMode.VERTICAL_SCROLL) null else NineZoneAction.PREV_PAGE

            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
            android.view.KeyEvent.KEYCODE_ENTER -> NineZoneAction.TOGGLE_MENU

            else -> null
        }
    }
}
