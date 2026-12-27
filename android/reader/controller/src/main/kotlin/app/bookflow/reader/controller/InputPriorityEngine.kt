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

    fun computePinchedFontSizePx(startFontPx: Int, scaleFactor: Float): Int {
        val safeScale = if (scaleFactor.isFinite()) scaleFactor.coerceIn(0.45f, 2.4f) else 1f
        return (startFontPx * safeScale).roundToInt().coerceIn(10, 36)
    }

    object AndroidKeyCodes {
        const val DPAD_UP = 19
        const val DPAD_DOWN = 20
        const val DPAD_LEFT = 21
        const val DPAD_RIGHT = 22
        const val DPAD_CENTER = 23
        const val VOLUME_UP = 24
        const val VOLUME_DOWN = 25
        const val KEY_B = 30
        const val KEY_J = 38
        const val KEY_K = 39
        const val KEY_M = 41
        const val KEY_O = 43
        const val KEY_T = 48
        const val SPACE = 62
        const val ENTER = 66
        const val LEFT_BRACKET = 71
        const val RIGHT_BRACKET = 72
        const val PAGE_UP = 92
        const val PAGE_DOWN = 93
    }

    fun mapHardwareKeyToAction(
        keyCode: Int,
        mode: PaginationMode,
        volumeKeyPageTurn: Boolean = true,
        invertVolumeKeys: Boolean = false
    ): NineZoneAction? {
        return when (keyCode) {
            AndroidKeyCodes.DPAD_RIGHT,
            AndroidKeyCodes.PAGE_DOWN,
            AndroidKeyCodes.SPACE,
            AndroidKeyCodes.KEY_J -> NineZoneAction.NEXT_PAGE

            AndroidKeyCodes.DPAD_LEFT,
            AndroidKeyCodes.PAGE_UP,
            AndroidKeyCodes.KEY_K -> NineZoneAction.PREV_PAGE

            AndroidKeyCodes.RIGHT_BRACKET -> NineZoneAction.NEXT_CHAPTER
            AndroidKeyCodes.LEFT_BRACKET -> NineZoneAction.PREV_CHAPTER
            AndroidKeyCodes.KEY_T -> NineZoneAction.TOC
            AndroidKeyCodes.KEY_B -> NineZoneAction.BOOKMARK
            AndroidKeyCodes.KEY_O -> NineZoneAction.OPTIONS

            AndroidKeyCodes.VOLUME_DOWN ->
                if (!volumeKeyPageTurn) null
                else if (invertVolumeKeys) NineZoneAction.PREV_PAGE
                else NineZoneAction.NEXT_PAGE

            AndroidKeyCodes.VOLUME_UP ->
                if (!volumeKeyPageTurn) null
                else if (invertVolumeKeys) NineZoneAction.NEXT_PAGE
                else NineZoneAction.PREV_PAGE

            AndroidKeyCodes.DPAD_DOWN ->
                if (mode == PaginationMode.VERTICAL_SCROLL) null else NineZoneAction.NEXT_PAGE

            AndroidKeyCodes.DPAD_UP ->
                if (mode == PaginationMode.VERTICAL_SCROLL) null else NineZoneAction.PREV_PAGE

            AndroidKeyCodes.DPAD_CENTER,
            AndroidKeyCodes.ENTER,
            AndroidKeyCodes.KEY_M -> NineZoneAction.TOGGLE_MENU

            else -> null
        }
    }

    fun shouldInterceptHardwareKey(
        keyCode: Int,
        mode: PaginationMode,
        isOverlayOpen: Boolean,
        hasModifierKey: Boolean,
        volumeKeyPageTurn: Boolean = true,
        invertVolumeKeys: Boolean = false
    ): NineZoneAction? {
        if (isOverlayOpen || hasModifierKey) return null
        return mapHardwareKeyToAction(
            keyCode = keyCode,
            mode = mode,
            volumeKeyPageTurn = volumeKeyPageTurn,
            invertVolumeKeys = invertVolumeKeys
        )
    }
}
