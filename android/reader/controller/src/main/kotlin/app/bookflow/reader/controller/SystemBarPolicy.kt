package app.bookflow.reader.controller

/**
 * Pure policy deciding independent visibility of Android status bar (notification panel)
 * and Android system navigation bar, matching BookFlow v1.6.0 edge-to-edge behavior.
 */
data class SystemBarsVisibility(
    val hideStatusBar: Boolean,
    val hideNavigationBar: Boolean
) {
    val anyHidden: Boolean
        get() = hideStatusBar || hideNavigationBar
}

object SystemBarPolicy {
    /**
     * - Outside the reader (bookshelf/library), BOTH status & navigation bars are always visible.
     * - Inside the reader when any overlay/chrome/sheet/drawer/dialog is open (unless
     *   [keepReadingBars] is true for the Contents panel alone), BOTH bars are shown immediately.
     * - During distraction-free reading (inReader && (!overlayOpen || keepReadingBars)), navigation
     *   bar is hidden with transient swipe reveal, and status bar is hidden iff `hideNotificationPanel == true`.
     */
    fun computeVisibility(
        inReader: Boolean,
        overlayOpen: Boolean,
        hideNotificationPanel: Boolean,
        keepReadingBars: Boolean = false
    ): SystemBarsVisibility {
        if (!inReader || (overlayOpen && !keepReadingBars)) {
            return SystemBarsVisibility(
                hideStatusBar = false,
                hideNavigationBar = false
            )
        }
        return SystemBarsVisibility(
            hideStatusBar = hideNotificationPanel,
            hideNavigationBar = true
        )
    }
}
