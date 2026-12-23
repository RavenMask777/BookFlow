package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.common.FrameLatencySnapshot
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.controller.PullDirection
import app.bookflow.reader.controller.PullStateUpdate
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.InBookSearchMatch
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.ReadingRulerStyle
import app.bookflow.reader.data.StatusBarTapAction
import app.bookflow.reader.data.computeBookLevelPages
import app.bookflow.reader.data.computeOverallPercentExact
import app.bookflow.reader.data.formatSearchSummaryLabel
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.webview.SelectionBounds
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    book: LocalBookRecord,
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    fontManifest: List<BundledFontFamily>,
    detectedEpubCss: DetectedEpubCss? = null,
    bookFontInventory: EpubBookFontInventory? = null,
    customFontsCss: String = "",
    activeArchive: EpubArchiveSession? = null,
    currentChapterIndex: Int,
    currentChapterTitle: String,
    chapterCount: Int,
    currentPage: Int,
    totalPages: Int,
    overallPercent: Int,
    batteryPercent: Int,
    isCurrentPageBookmarked: Boolean,
    chromeVisible: Boolean,
    settingsSheetOpen: Boolean,
    settingsTab: SettingsTabId,
    tocDrawerOpen: Boolean,
    autoScrollEnabled: Boolean,
    autoScrollPaused: Boolean,
    pullState: PullStateUpdate,
    edgeHudText: String?,
    selectedText: String,
    selectionBounds: SelectionBounds?,
    footnoteLabel: String? = null,
    footnoteBodyText: String = "",
    footnoteAnchorBounds: SelectionBounds? = null,
    searchMatches: List<InBookSearchMatch>,
    lastSearchedQuery: String = "",
    isSearching: Boolean,
    metricsSnap: FrameLatencySnapshot,
    isBenchmarkRunning: Boolean,
    statusMessage: String?,
    webViewContent: @Composable () -> Unit,
    onBackToLibrary: () -> Unit,
    onOpenSettings: (SettingsTabId) -> Unit,
    onCloseSettings: () -> Unit,
    onOpenTocDrawer: (Int) -> Unit,
    onOpenGlossary: () -> Unit,
    onOpenImageGallery: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onJumpToChapter: (Int, String?) -> Unit,
    onRunSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenBookInfo: () -> Unit,
    onOpenFontLicenses: () -> Unit,
    onUpdatePrefs: (next: AppReaderPrefs, preserveAnchor: Boolean, debounceMs: Long) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onToggleAutoScrollPaused: () -> Unit,
    onImportCustomFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onPickCustomTextureClick: () -> Unit,
    onOpenColorPicker: (ColorSlotTarget) -> Unit,
    miscActions: ReaderSettingsMiscActions = ReaderSettingsMiscActions(),
    ttsState: ReaderTtsUiState = ReaderTtsUiState(),
    ttsActions: ReaderTtsActions = ReaderTtsActions(),
    bookProfileState: BookProfileUiState = BookProfileUiState(),
    onQuickHighlightSelection: (String) -> Unit,
    onAddNoteSelection: () -> Unit,
    onCopySelection: () -> Unit,
    onLookupSelection: () -> Unit,
    onTranslateSelection: () -> Unit = {},
    onAddGlossarySelection: () -> Unit,
    onEditParagraphSelection: () -> Unit = {},
    onShareQuoteSelection: () -> Unit,
    onShareTextSelection: () -> Unit = {},
    onShareChapterSelection: () -> Unit = {},
    onClearSelection: () -> Unit,
    onRunBenchmark: () -> Unit,
    onCopyBenchmarkJson: () -> Unit,
    onDismissStatusMessage: () -> Unit,
    onJumpToFootnoteSource: () -> Unit = {},
    onDismissFootnote: () -> Unit = {}
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var overflowExpanded by remember { mutableStateOf(false) }
    var rulerY by remember { mutableFloatStateOf(260f) }
    var readerBoxWidthPx by remember { mutableFloatStateOf(1080f) }
    var readerBoxHeightPx by remember { mutableFloatStateOf(1600f) }
    val density = LocalDensity.current

    val readerBg = Color(parseHexColorInt(prefs.effectiveBgHex()))
    val footerColor = Color(parseHexColorInt(prefs.effectiveFooterHex()))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(readerBg)
    ) {
        // Textured reading paper / starry / linen / custom background spanning behind cutouts seamlessly
        ReaderBackgroundTextureLayer(
            prefs = prefs,
            isDarkSurface = prefs.isDarkReaderTheme(),
            modifier = Modifier.fillMaxSize()
        )

        // Full-bleed reading layout: readerBg + texture extend under camera cutout & system bars seamlessly.
        // Only status bar / prose padding clears the cutout and currently visible system bars.
        val hasTexture = prefs.backgroundTexture.wireId != "none"
        // Keep reading-surface insets independent of transient chrome/system-bar visibility so
        // toggling the floating reader chrome never resizes the WebView or triggers layout jumps.
        val view = LocalView.current
        val topCutoutMetrics = remember(view, readerBoxWidthPx, prefs.hideNotificationPanel) {
            resolveTopCutoutMetrics(view, readerBoxWidthPx.roundToInt())
        }
        val steadyTopInsets = if (prefs.hideNotificationPanel) {
            WindowInsets.displayCutout.only(WindowInsetsSides.Top)
        } else {
            WindowInsets.statusBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Top)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
        ) {
            if (prefs.statusBar.visible && prefs.statusBar.positionTop) {
                val useCutoutInline = prefs.hideNotificationPanel && topCutoutMetrics.safeTopPx > 0
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (hasTexture) Color.Transparent else readerBg)
                        .then(if (useCutoutInline) Modifier else Modifier.windowInsetsPadding(steadyTopInsets))
                ) {
                    MiniStatusBar(
                        prefs = prefs,
                        chapterIndex = currentChapterIndex,
                        chapterCount = chapterCount,
                        chapterTitle = currentChapterTitle,
                        currentPage = currentPage,
                        totalPages = totalPages,
                        batteryPercent = batteryPercent,
                        readerBg = Color.Transparent,
                        footerColor = footerColor,
                        topCutoutMetrics = if (useCutoutInline) topCutoutMetrics else TopCutoutMetrics.NONE,
                        onTapLeft = {
                            when (prefs.statusBar.tapLeftAction) {
                                StatusBarTapAction.BOOK_INFO -> onOpenBookInfo()
                                StatusBarTapAction.BOOKMARKS -> onOpenTocDrawer(1)
                                StatusBarTapAction.TOC -> onOpenTocDrawer(0)
                                StatusBarTapAction.NONE -> Unit
                            }
                        },
                        onTapCenter = { onOpenTocDrawer(0) },
                        onTapRight = {
                            when (prefs.statusBar.tapRightAction) {
                                StatusBarTapAction.BOOK_INFO -> onOpenBookInfo()
                                StatusBarTapAction.BOOKMARKS -> onOpenTocDrawer(1)
                                StatusBarTapAction.TOC -> onOpenTocDrawer(0)
                                StatusBarTapAction.NONE -> Unit
                            }
                        }
                    )
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(steadyTopInsets)
                )
            }

            // Reading Viewport Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { sz ->
                        if (sz.width > 0) readerBoxWidthPx = sz.width.toFloat()
                        if (sz.height > 0) readerBoxHeightPx = sz.height.toFloat()
                    }
            ) {
                webViewContent()

                // Pull-to-Load Previous / Next Chapter Pill in Vertical Mode
                if (pullState.direction != null && pullState.progress > 0.04f) {
                    val isPrev = pullState.direction == PullDirection.PREV
                    val hasTarget = if (isPrev) currentChapterIndex > 0 else currentChapterIndex + 1 < chapterCount
                    PullToLoadIndicator(
                        direction = pullState.direction!!,
                        progress = pullState.progress,
                        isReady = pullState.isReady && hasTarget,
                        hasTarget = hasTarget,
                        palette = palette,
                        modifier = Modifier
                            .align(if (isPrev) Alignment.TopCenter else Alignment.BottomCenter)
                            .padding(vertical = 14.dp)
                    )
                }

                // Reading Ruler Overlay
                if (prefs.readingRuler) {
                    val maxY = (readerBoxHeightPx - prefs.readingRulerHeightPx).coerceAtLeast(80f)
                    val clampedY = rulerY.coerceIn(24f, maxY)
                    ReadingRulerOverlay(
                        style = prefs.readingRulerStyle,
                        heightPx = prefs.readingRulerHeightPx.toFloat(),
                        opacity = prefs.readingRulerOpacity,
                        topY = clampedY,
                        accentColor = palette.primary,
                        onDragY = { delta ->
                            rulerY = (rulerY + delta).coerceIn(24f, maxY)
                        }
                    )
                }

                // Eye-care Bluelight Amber Filter (pure overlay, never blocks touches)
                if (prefs.bluelightFilter > 0) {
                    val amberAlpha = (prefs.bluelightFilter / 100f * 0.45f).coerceIn(0f, 0.35f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFFF9800).copy(alpha = amberAlpha))
                    )
                }

                // Software Screen Dimmer Overlay
                if (prefs.screenDimmer > 0) {
                    val dimAlpha = (prefs.screenDimmer / 100f * 0.85f).coerceIn(0f, 0.72f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = dimAlpha))
                    )
                }

                // Edge Swipe HUD Toast (Brightness / Font Size)
                if (!edgeHudText.isNullOrBlank()) {
                    Surface(
                        color = palette.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(palette.pillRadius),
                        border = BorderStroke(1.dp, palette.primaryBorder),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 18.dp)
                    ) {
                        Text(
                            text = edgeHudText,
                            color = palette.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }

                // Text Selection Context Menu Card (Highlight, Note, Copy, Lookup, Replace, Quote, Share)
                if (selectedText.isNotBlank() && !settingsSheetOpen && !tocDrawerOpen) {
                    var menuWidthPx by remember { mutableIntStateOf(0) }
                    var menuHeightPx by remember { mutableIntStateOf(0) }
                    val edgePadPx = with(density) { 10.dp.toPx() }
                    val aboveGapPx = with(density) { 12.dp.toPx() }
                    val belowHandleClearancePx = with(density) { 30.dp.toPx() }
                    val estW = if (menuWidthPx > 0) menuWidthPx.toFloat() else with(density) { 310.dp.toPx() }
                    val estH = if (menuHeightPx > 0) menuHeightPx.toFloat() else with(density) { 94.dp.toPx() }
                    val maxLeft = (readerBoxWidthPx - estW - edgePadPx).coerceAtLeast(edgePadPx)
                    val maxTop = (readerBoxHeightPx - estH - edgePadPx).coerceAtLeast(edgePadPx)

                    val (menuOffsetX, menuOffsetY) = if (selectionBounds != null) {
                        val selLeftPx = (selectionBounds.left * readerBoxWidthPx).coerceIn(0f, readerBoxWidthPx)
                        val selRightPx = (selectionBounds.right * readerBoxWidthPx).coerceIn(selLeftPx, readerBoxWidthPx)
                        val selTopPx = (selectionBounds.top * readerBoxHeightPx).coerceIn(0f, readerBoxHeightPx)
                        val selBottomPx = (selectionBounds.bottom * readerBoxHeightPx).coerceIn(selTopPx, readerBoxHeightPx)

                        val desiredX = ((selLeftPx + selRightPx) * 0.5f - estW * 0.5f)
                            .coerceIn(edgePadPx, maxLeft)
                        val aboveY = selTopPx - aboveGapPx - estH
                        val belowY = selBottomPx + belowHandleClearancePx
                        val desiredY = when {
                            aboveY >= edgePadPx -> aboveY
                            belowY <= maxTop -> belowY
                            else -> (readerBoxHeightPx - estH) * 0.5f
                        }.coerceIn(edgePadPx, maxTop)
                        desiredX.roundToInt() to desiredY.roundToInt()
                    } else {
                        ((readerBoxWidthPx - estW) * 0.5f).coerceIn(edgePadPx, maxLeft).roundToInt() to
                            (readerBoxHeightPx * 0.65f).coerceIn(edgePadPx, maxTop).roundToInt()
                    }

                    SelectionContextMenuCard(
                        palette = palette,
                        onQuickHighlight = onQuickHighlightSelection,
                        onNote = onAddNoteSelection,
                        onCopy = onCopySelection,
                        onLookup = onLookupSelection,
                        onTranslate = onTranslateSelection,
                        onReplace = onAddGlossarySelection,
                        onEditPara = onEditParagraphSelection,
                        onQuote = onShareQuoteSelection,
                        onShare = onShareTextSelection,
                        onShareChapter = onShareChapterSelection,
                        onClear = onClearSelection,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(menuOffsetX, menuOffsetY) }
                            .onSizeChanged { sz ->
                                if (sz.width > 0) menuWidthPx = sz.width
                                if (sz.height > 0) menuHeightPx = sz.height
                            }
                    )
                }

                // Anchored Footnote Speech-Bubble Popup (attached directly to the tapped reference link)
                if (!footnoteLabel.isNullOrBlank() && !settingsSheetOpen && !tocDrawerOpen) {
                    AnchoredFootnoteOverlay(
                        label = footnoteLabel,
                        bodyText = footnoteBodyText,
                        anchorBounds = footnoteAnchorBounds,
                        containerWidthPx = readerBoxWidthPx,
                        containerHeightPx = readerBoxHeightPx,
                        onJumpToSource = onJumpToFootnoteSource,
                        onDismiss = onDismissFootnote
                    )
                }

                // Auto-Scroll Floating Pill
                if (autoScrollEnabled && !settingsSheetOpen && !tocDrawerOpen) {
                    AutoScrollFloatingPill(
                        speed = prefs.autoScrollSpeed,
                        paused = autoScrollPaused,
                        palette = palette,
                        onTogglePause = onToggleAutoScrollPaused,
                        onAdjustSpeed = { delta ->
                            val nextSpeed = (prefs.autoScrollSpeed + delta).coerceIn(1, 10)
                            onUpdatePrefs(prefs.copy(autoScrollSpeed = nextSpeed), true, 0L)
                        },
                        onStop = { onToggleAutoScroll(false) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (chromeVisible) 128.dp else 14.dp)
                    )
                }

                // Offline Read Aloud (TTS) Floating Pill
                if (ttsState.isActive && !settingsSheetOpen && !tocDrawerOpen) {
                    ReadAloudFloatingPill(
                        ttsState = ttsState,
                        palette = palette,
                        ttsActions = ttsActions,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = when {
                                    autoScrollEnabled && chromeVisible -> 178.dp
                                    autoScrollEnabled -> 66.dp
                                    chromeVisible -> 128.dp
                                    else -> 14.dp
                                }
                            )
                    )
                }

                // Developer Telemetry HUD (hidden unless explicitly enabled)
                if (prefs.developerBenchmarkMode) {
                    Surface(
                        color = Color(0xD911131A),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clickable { onOpenSettings(SettingsTabId.MISC) }
                    ) {
                        val turnText = metricsSnap.lastPageTurnTouchToVisibleMs
                            ?.let { String.format(Locale.US, "%.1f ms", it) } ?: "--"
                        val measText = metricsSnap.lastMeasureMs
                            ?.let { String.format(Locale.US, "%.1f ms", it) } ?: "--"
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.0f Hz | %s | Turn %s | Layout %s | p90 %.1f ms | Blocked %d",
                                metricsSnap.activeRefreshRateHz,
                                prefs.paginationMode.label,
                                turnText,
                                measText,
                                metricsSnap.p90FrameMs,
                                metricsSnap.blockedRemoteCount
                            ),
                            color = Color(0xFFE5E7EB),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (prefs.statusBar.visible && !prefs.statusBar.positionTop) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (hasTexture) Color.Transparent else readerBg)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
                ) {
                    MiniStatusBar(
                        prefs = prefs,
                        chapterIndex = currentChapterIndex,
                        chapterCount = chapterCount,
                        chapterTitle = currentChapterTitle,
                        currentPage = currentPage,
                        totalPages = totalPages,
                        batteryPercent = batteryPercent,
                        readerBg = Color.Transparent,
                        footerColor = footerColor,
                        onTapLeft = {
                            when (prefs.statusBar.tapLeftAction) {
                                StatusBarTapAction.BOOK_INFO -> onOpenBookInfo()
                                StatusBarTapAction.BOOKMARKS -> onOpenTocDrawer(1)
                                StatusBarTapAction.TOC -> onOpenTocDrawer(0)
                                StatusBarTapAction.NONE -> Unit
                            }
                        },
                        onTapCenter = { onOpenTocDrawer(0) },
                        onTapRight = {
                            when (prefs.statusBar.tapRightAction) {
                                StatusBarTapAction.BOOK_INFO -> onOpenBookInfo()
                                StatusBarTapAction.BOOKMARKS -> onOpenTocDrawer(1)
                                StatusBarTapAction.TOC -> onOpenTocDrawer(0)
                                StatusBarTapAction.NONE -> Unit
                            }
                        }
                    )
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
                )
            }
        }

        // Toast/Status Banner
        if (statusMessage != null) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(palette.pillRadius),
                border = BorderStroke(1.dp, palette.primaryBorder),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(bottom = if (chromeVisible) 136.dp else 44.dp)
                    .clickable(onClick = onDismissStatusMessage)
            ) {
                Text(
                    text = statusMessage,
                    color = palette.text,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // v1.6.0 Floating Top & Bottom Chrome
        if (chromeVisible && !settingsSheetOpen && !tocDrawerOpen) {
            // Floating Top Bar (surface extends under status bar / cutout)
            Surface(
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.statusBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        )
                        .padding(bottom = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = onBackToLibrary,
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    BfBackIcon(tint = palette.text, size = 17.dp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = book.title,
                                    color = palette.text,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$currentChapterTitle · ${overallPercent}%",
                                    color = palette.textMuted,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                onClick = { showSearchBar = !showSearchBar },
                                color = if (showSearchBar) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, if (showSearchBar) palette.primaryBorder else palette.border)
                            ) {
                                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                    BfSearchIcon(tint = if (showSearchBar) palette.primary else palette.textMuted, size = 17.dp)
                                }
                            }
                            Surface(
                                onClick = onOpenImageGallery,
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                    BfImageIcon(tint = palette.textMuted, size = 17.dp)
                                }
                            }
                            Surface(
                                onClick = onToggleBookmark,
                                color = if (isCurrentPageBookmarked) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, if (isCurrentPageBookmarked) palette.primaryBorder else palette.border)
                            ) {
                                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                    BfBookmarkIcon(
                                        tint = if (isCurrentPageBookmarked) palette.primary else palette.textMuted,
                                        filled = isCurrentPageBookmarked,
                                        size = 17.dp
                                    )
                                }
                            }
                            Box {
                                Surface(
                                    onClick = { overflowExpanded = true },
                                    color = palette.surfaceCard,
                                    shape = RoundedCornerShape(palette.buttonRadius),
                                    border = BorderStroke(1.dp, palette.border)
                                ) {
                                    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                        BfMoreIcon(tint = palette.textMuted, size = 17.dp)
                                    }
                                }
                                DropdownMenu(
                                    expanded = overflowExpanded,
                                    onDismissRequest = { overflowExpanded = false },
                                    modifier = Modifier.background(palette.surface)
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (ttsState.isActive) "Stop Read Aloud" else "Read Aloud (Offline TTS)",
                                                color = palette.text,
                                                fontSize = 13.sp
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            ttsActions.onStartOrToggle()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (autoScrollEnabled) "Stop Auto-Scroll" else "Start Auto-Scroll",
                                                color = palette.text,
                                                fontSize = 13.sp
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            onToggleAutoScroll(!autoScrollEnabled)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Glossary & Name Replacement", color = palette.text, fontSize = 13.sp) },
                                        onClick = {
                                            overflowExpanded = false
                                            onOpenGlossary()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Highlights & Notes", color = palette.text, fontSize = 13.sp) },
                                        onClick = {
                                            overflowExpanded = false
                                            onOpenTocDrawer(2)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Bookmarks", color = palette.text, fontSize = 13.sp) },
                                        onClick = {
                                            overflowExpanded = false
                                            onOpenTocDrawer(1)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Book Info & Stats", color = palette.text, fontSize = 13.sp) },
                                        onClick = {
                                            overflowExpanded = false
                                            onOpenBookInfo()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (prefs.developerBenchmarkMode) "Hide Performance HUD" else "Show Performance HUD",
                                                color = palette.text,
                                                fontSize = 13.sp
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            onUpdatePrefs(prefs.copy(developerBenchmarkMode = !prefs.developerBenchmarkMode), true, 0L)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Back to Bookshelf", color = palette.text, fontSize = 13.sp) },
                                        onClick = {
                                            overflowExpanded = false
                                            onBackToLibrary()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Expandable In-Book Search Panel
                    if (showSearchBar) {
                        HorizontalDivider(color = palette.border)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = palette.surfaceInput,
                                    shape = RoundedCornerShape(palette.buttonRadius),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.weight(1f).height(40.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        BfSearchIcon(tint = palette.textMuted, size = 15.dp)
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                            if (searchQuery.isEmpty()) {
                                                Text("Search phrase in book...", color = palette.textMuted, fontSize = 12.sp)
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                singleLine = true,
                                                textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                                                cursorBrush = SolidColor(palette.primary),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (searchQuery.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clickable {
                                                        searchQuery = ""
                                                        onClearSearch()
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BfCloseIcon(tint = palette.textMuted, size = 13.dp)
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    onClick = { if (searchQuery.trim().isNotEmpty()) onRunSearch(searchQuery.trim()) },
                                    color = palette.primary,
                                    shape = RoundedCornerShape(palette.buttonRadius)
                                ) {
                                    Text(
                                        text = if (isSearching) "..." else "Find",
                                        color = palette.onPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }

                            if (lastSearchedQuery.isNotBlank() && !isSearching) {
                                Text(
                                    text = formatSearchSummaryLabel(lastSearchedQuery, searchMatches),
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }

                            if (searchMatches.isNotEmpty()) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    itemsIndexed(
                                        items = searchMatches,
                                        key = { idx, hit -> "${hit.chapterIndex}:${hit.fragmentId.orEmpty()}:$idx" }
                                    ) { _, hit ->
                                        Surface(
                                            onClick = {
                                                onJumpToChapter(hit.chapterIndex, hit.fragmentId)
                                                showSearchBar = false
                                            },
                                            color = palette.surfaceCard,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    "${hit.chapterTitle} (${hit.matchCount} hits)",
                                                    color = palette.primary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    hit.snippet,
                                                    color = palette.textMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Bottom Control Bar (surface extends cleanly under navigation bar)
            Surface(
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.navigationBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Chapter scrubber row with compact slim slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onPrevChapter,
                            enabled = currentChapterIndex > 0,
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                BfChevronLeftIcon(
                                    tint = if (currentChapterIndex > 0) palette.text else palette.textMuted.copy(alpha = 0.4f),
                                    size = 15.dp
                                )
                            }
                        }
                        if (chapterCount > 1) {
                            BfCompactSlider(
                                value = currentChapterIndex.toFloat(),
                                valueRange = 0f..(chapterCount - 1).toFloat(),
                                onValueChange = { raw ->
                                    val target = raw.roundToInt().coerceIn(0, chapterCount - 1)
                                    if (target != currentChapterIndex) {
                                        onJumpToChapter(target, null)
                                    }
                                },
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text("Chapter 1 of 1", color = palette.textMuted, fontSize = 11.sp)
                            }
                        }
                        Surface(
                            onClick = onNextChapter,
                            enabled = currentChapterIndex + 1 < chapterCount,
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                BfChevronRightIcon(
                                    tint = if (currentChapterIndex + 1 < chapterCount) palette.text else palette.textMuted.copy(alpha = 0.4f),
                                    size = 15.dp
                                )
                            }
                        }
                    }

                    // 5 Quick Action Buttons matching v1.6.0
                    val isPaged = prefs.paginationMode != PaginationMode.VERTICAL_SCROLL
                    val isDark = prefs.isDarkReaderTheme()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BottomChromeAction(
                            label = "Contents",
                            palette = palette,
                            onClick = { onOpenTocDrawer(0) },
                            modifier = Modifier.weight(1f)
                        ) { BfContentsIcon(tint = palette.text, size = 18.dp) }

                        BottomChromeAction(
                            label = if (isPaged) "Paged" else "Vertical",
                            palette = palette,
                            onClick = {
                                val nextMode = if (isPaged) PaginationMode.VERTICAL_SCROLL else PaginationMode.PROTO_A_NATIVE_SCROLL
                                onUpdatePrefs(prefs.copy(paginationMode = nextMode), true, 0L)
                            },
                            modifier = Modifier.weight(1f)
                        ) { BfReadingModeIcon(tint = palette.text, isPaged = isPaged, size = 18.dp) }

                        BottomChromeAction(
                            label = if (isDark) "Day" else "Night",
                            palette = palette,
                            onClick = {
                                onUpdatePrefs(prefs.toggleDayNight(), false, 0L)
                            },
                            modifier = Modifier.weight(1f)
                        ) { BfSunMoonIcon(tint = palette.text, isDark = isDark, size = 18.dp) }

                        BottomChromeAction(
                            label = "Themes",
                            palette = palette,
                            onClick = { onOpenSettings(SettingsTabId.THEME) },
                            modifier = Modifier.weight(1f)
                        ) { BfPaletteIcon(tint = palette.text, size = 18.dp) }

                        BottomChromeAction(
                            label = if (ttsState.isActive) "Stop" else "Listen",
                            palette = palette,
                            highlighted = ttsState.isActive,
                            onClick = ttsActions.onStartOrToggle,
                            modifier = Modifier.weight(1f)
                        ) {
                            BfHeadphonesIcon(
                                tint = if (ttsState.isActive) palette.primary else palette.text,
                                size = 18.dp
                            )
                        }

                        BottomChromeAction(
                            label = "Options",
                            palette = palette,
                            highlighted = true,
                            onClick = { onOpenSettings(SettingsTabId.VISUAL) },
                            modifier = Modifier.weight(1f)
                        ) { BfSettingsIcon(tint = palette.primary, size = 18.dp) }
                    }
                }
            }
        }

        // 6-Tab Reader Settings Sheet (opaque surface)
        if (settingsSheetOpen) {
            ReaderSettingsSheet(
                prefs = prefs,
                fontManifest = fontManifest,
                palette = palette,
                isBenchmarkRunning = isBenchmarkRunning,
                autoScrollEnabled = autoScrollEnabled,
                batteryPercent = batteryPercent,
                initialTab = settingsTab,
                detectedEpubCss = detectedEpubCss,
                bookKey = book.fileSha256.ifBlank { book.id },
                bookFontInventory = bookFontInventory,
                customFontsCss = customFontsCss,
                archive = activeArchive,
                miscActions = miscActions,
                ttsState = ttsState,
                ttsActions = ttsActions,
                bookProfileState = bookProfileState,
                onUpdatePrefs = onUpdatePrefs,
                onToggleAutoScroll = onToggleAutoScroll,
                onImportCustomFontClick = onImportCustomFontClick,
                onDeleteCustomFont = onDeleteCustomFont,
                onPickCustomTextureClick = onPickCustomTextureClick,
                onOpenColorPicker = onOpenColorPicker,
                onOpenFontLicenses = onOpenFontLicenses,
                onRunBenchmark = onRunBenchmark,
                onCopyBenchmarkJson = onCopyBenchmarkJson,
                onDismiss = onCloseSettings
            )
        }
    }
}

@Composable
private fun PullToLoadIndicator(
    @Suppress("UNUSED_PARAMETER") direction: PullDirection,
    progress: Float,
    isReady: Boolean,
    hasTarget: Boolean,
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier
) {
    if (!hasTarget || progress <= 0.02f) return
    val p = progress.coerceIn(0f, 1f)
    val scale = 0.85f + 0.15f * p
    val ringAlpha = 0.35f + 0.65f * p
    Canvas(
        modifier = modifier
            .size(28.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = ringAlpha
                if (isReady) {
                    rotationZ = 180f
                }
            }
    ) {
        val strokePx = 2.8.dp.toPx()
        drawCircle(
            color = palette.textMuted.copy(alpha = 0.25f),
            style = Stroke(width = strokePx)
        )
        drawArc(
            color = palette.primary,
            startAngle = -90f,
            sweepAngle = p * 360f,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun AutoScrollFloatingPill(
    speed: Int,
    paused: Boolean,
    palette: ResolvedUiPalette,
    onTogglePause: () -> Unit,
    onAdjustSpeed: (Int) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, palette.primaryBorder),
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onTogglePause,
                color = palette.primarySoft,
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    BfPlayPauseIcon(tint = palette.primary, isPlaying = !paused, size = 15.dp)
                }
            }
            SmallStepButton("-", palette = palette) { onAdjustSpeed(-1) }
            Text(
                text = "${speed}x",
                color = palette.text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            SmallStepButton("+", palette = palette) { onAdjustSpeed(1) }
            Surface(
                onClick = onStop,
                color = palette.surfaceCard,
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                    BfCloseIcon(tint = palette.textMuted, size = 13.dp)
                }
            }
        }
    }
}

@Composable
private fun ReadAloudFloatingPill(
    ttsState: ReaderTtsUiState,
    palette: ResolvedUiPalette,
    ttsActions: ReaderTtsActions,
    modifier: Modifier = Modifier
) {
    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, palette.primaryBorder),
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = ttsActions.onPrevParagraph,
                color = palette.surfaceCard,
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                    BfChevronLeftIcon(tint = palette.text, size = 13.dp)
                }
            }
            Surface(
                onClick = ttsActions.onTogglePauseResume,
                color = palette.primarySoft,
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    BfPlayPauseIcon(tint = palette.primary, isPlaying = !ttsState.isPaused, size = 15.dp)
                }
            }
            Surface(
                onClick = ttsActions.onNextParagraph,
                color = palette.surfaceCard,
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                    BfChevronRightIcon(tint = palette.text, size = 13.dp)
                }
            }
            Text(
                text = if (ttsState.totalParagraphs > 0) {
                    "¶ ${ttsState.currentParagraphIndex + 1}/${ttsState.totalParagraphs} · ${String.format(Locale.US, "%.1fx", ttsState.rate)}"
                } else {
                    String.format(Locale.US, "%.1fx", ttsState.rate)
                },
                color = palette.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Surface(
                onClick = ttsActions.onStop,
                color = palette.surfaceCard,
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                    BfCloseIcon(tint = palette.textMuted, size = 13.dp)
                }
            }
        }
    }
}

@Composable
private fun SelectionContextMenuCard(
    palette: ResolvedUiPalette,
    onQuickHighlight: (String) -> Unit,
    onNote: () -> Unit,
    onCopy: () -> Unit,
    onLookup: () -> Unit,
    onTranslate: () -> Unit,
    onReplace: () -> Unit,
    onEditPara: () -> Unit,
    onQuote: () -> Unit,
    onShare: () -> Unit,
    onShareChapter: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = palette.surface.copy(alpha = 0.98f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.primaryBorder),
        shadowElevation = 10.dp,
        modifier = modifier.widthIn(max = 340.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            // Instant highlight color swatches
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Highlight:", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    listOf("#FACC15", "#38BDF8", "#34D399", "#FB7185", "#C084FC").forEach { hex ->
                        Surface(
                            onClick = { onQuickHighlight(hex) },
                            color = Color(parseHexColorInt(hex)),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.size(22.dp)
                        ) {}
                    }
                }
                Spacer(modifier = Modifier.weight(1f, fill = false))
                Surface(onClick = onClear, color = palette.surfaceCard, shape = CircleShape) {
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        BfCloseIcon(tint = palette.textMuted, size = 12.dp)
                    }
                }
            }

            // Action chips row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SelectionActionChip("Copy", palette, onCopy)
                SelectionActionChip("Note", palette, onNote)
                SelectionActionChip("Edit Para", palette, onEditPara)
                SelectionActionChip("Replace", palette, onReplace)
                SelectionActionChip("Share", palette, onShare)
                SelectionActionChip("Share Ch", palette, onShareChapter)
                SelectionActionChip("Lookup", palette, onLookup)
                SelectionActionChip("Translate", palette, onTranslate)
                SelectionActionChip("Quote", palette, onQuote)
            }
        }
    }
}

@Composable
private fun SelectionActionChip(
    label: String,
    palette: ResolvedUiPalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = palette.surfaceCard,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Text(
            text = label,
            color = palette.text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ReaderClockText(
    use12Hour: Boolean,
    color: Color,
    fontSizeSp: Int,
    style: TextStyle
) {
    var clockText by remember { mutableStateOf("") }

    LaunchedEffect(use12Hour) {
        val locale = Locale.getDefault()
        val formatter = SimpleDateFormat(if (use12Hour) "hh:mm a" else "HH:mm", locale)
        while (true) {
            val nowMs = System.currentTimeMillis()
            val formatted = formatter.format(Date(nowMs))
            clockText = if (use12Hour) formatted.lowercase(locale) else formatted
            val delayToNextMinute = (60_000L - (nowMs % 60_000L)).coerceIn(1_000L, 60_000L)
            delay(delayToNextMinute)
        }
    }

    if (clockText.isNotBlank()) {
        Text(
            text = clockText,
            color = color,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Medium,
            style = style,
            maxLines = 1,
            softWrap = false
        )
    }
}

private data class TopCutoutMetrics(
    val safeTopPx: Int = 0,
    val hasCenterCutout: Boolean = false,
    val leftEdgeAvoidPx: Int = 0,
    val rightEdgeAvoidPx: Int = 0
) {
    companion object {
        val NONE = TopCutoutMetrics()
    }
}

private fun resolveTopCutoutMetrics(view: android.view.View, fallbackWidthPx: Int): TopCutoutMetrics {
    val cutout = ViewCompat.getRootWindowInsets(view)?.displayCutout ?: return TopCutoutMetrics.NONE
    val safeTop = cutout.safeInsetTop
    if (safeTop <= 0) return TopCutoutMetrics.NONE
    val width = view.width.takeIf { it > 0 }
        ?: fallbackWidthPx.takeIf { it > 0 }
        ?: view.resources.displayMetrics.widthPixels
    if (width <= 0) return TopCutoutMetrics(safeTopPx = safeTop)
    var hasCenter = false
    var leftAvoid = 0
    var rightAvoid = 0
    cutout.boundingRects.forEach { rect ->
        if (rect.top < safeTop && rect.bottom > 0 && rect.width() > 0) {
            val overlapsCenter = rect.right > width * 0.28f && rect.left < width * 0.72f
            if (overlapsCenter) {
                hasCenter = true
            } else if (rect.left <= width * 0.25f) {
                leftAvoid = maxOf(leftAvoid, rect.right)
            } else if (rect.right >= width * 0.75f) {
                rightAvoid = maxOf(rightAvoid, (width - rect.left).coerceAtLeast(0))
            }
        }
    }
    return TopCutoutMetrics(
        safeTopPx = safeTop,
        hasCenterCutout = hasCenter,
        leftEdgeAvoidPx = leftAvoid,
        rightEdgeAvoidPx = rightAvoid
    )
}

@Composable
private fun MiniStatusBar(
    prefs: AppReaderPrefs,
    chapterIndex: Int,
    chapterCount: Int,
    chapterTitle: String,
    currentPage: Int,
    totalPages: Int,
    batteryPercent: Int,
    readerBg: Color,
    footerColor: Color,
    topCutoutMetrics: TopCutoutMetrics = TopCutoutMetrics.NONE,
    onTapLeft: () -> Unit,
    onTapCenter: () -> Unit,
    onTapRight: () -> Unit
) {
    val sb = prefs.statusBar
    val (bookPage, bookTotal) = remember(chapterIndex, chapterCount, currentPage, totalPages) {
        computeBookLevelPages(chapterIndex, chapterCount, currentPage, totalPages)
    }
    val overallPercentExact = remember(chapterIndex, chapterCount, currentPage, totalPages) {
        computeOverallPercentExact(chapterIndex, chapterCount, currentPage, totalPages)
    }
    val progressText = remember(overallPercentExact) {
        String.format(Locale.US, "%.1f%%", overallPercentExact)
    }
    val statusTextColor = footerColor.copy(alpha = 0.90f)
    val tabularStyle = remember { TextStyle(fontFeatureSettings = "tnum") }

    val showLeftGroup = sb.showBatteryTime
    val showCenterGroup = (sb.showChapterName && chapterTitle.isNotBlank()) ||
        sb.showChapterPages ||
        sb.showTotalPages
    val showRightGroup = sb.showProgress

    @Composable
    fun LeftSlot(modifier: Modifier = Modifier) {
        Row(
            modifier = modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapLeft
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showLeftGroup) {
                if (batteryPercent in 0..100) {
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, footerColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${batteryPercent}%",
                            color = statusTextColor,
                            fontSize = (sb.fontSizeSp - 2).coerceAtLeast(8).sp,
                            style = tabularStyle,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                        )
                    }
                }
                ReaderClockText(
                    use12Hour = sb.use12Hour,
                    color = statusTextColor,
                    fontSizeSp = sb.fontSizeSp,
                    style = tabularStyle
                )
            } else if (sb.tapLeftAction != StatusBarTapAction.NONE) {
                Spacer(modifier = Modifier.width(24.dp).height(18.dp))
            }
        }
    }

    @Composable
    fun CenterSlot(modifier: Modifier = Modifier) {
        Row(
            modifier = modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapCenter
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            if (sb.showChapterName && chapterTitle.isNotBlank()) {
                Text(
                    text = chapterTitle,
                    color = statusTextColor,
                    fontSize = sb.fontSizeSp.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (sb.showChapterPages) {
                Text(
                    text = "(${currentPage + 1}/$totalPages)",
                    color = statusTextColor,
                    fontSize = sb.fontSizeSp.sp,
                    style = tabularStyle,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (sb.showTotalPages) {
                Text(
                    text = "[$bookPage/$bookTotal]",
                    color = statusTextColor,
                    fontSize = sb.fontSizeSp.sp,
                    style = tabularStyle,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    @Composable
    fun RightSlot(modifier: Modifier = Modifier) {
        Box(
            modifier = modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapRight
            ),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (showRightGroup) {
                Text(
                    text = progressText,
                    color = statusTextColor,
                    fontSize = sb.fontSizeSp.sp,
                    fontWeight = FontWeight.Medium,
                    style = tabularStyle,
                    maxLines = 1,
                    softWrap = false
                )
            } else if (sb.tapRightAction != StatusBarTapAction.NONE) {
                Spacer(modifier = Modifier.width(24.dp).height(18.dp))
            }
        }
    }

    val density = LocalDensity.current
    if (topCutoutMetrics.safeTopPx > 0) {
        val cutoutHeightDp = with(density) { topCutoutMetrics.safeTopPx.toDp() }
        val leftExtraDp = with(density) { topCutoutMetrics.leftEdgeAvoidPx.toDp() }
        val rightExtraDp = with(density) { topCutoutMetrics.rightEdgeAvoidPx.toDp() }
        if (topCutoutMetrics.hasCenterCutout) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(readerBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cutoutHeightDp)
                        .padding(
                            start = maxOf(sb.marginDp.dp, leftExtraDp + 6.dp),
                            end = maxOf(sb.marginDp.dp, rightExtraDp + 6.dp)
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LeftSlot()
                    RightSlot()
                }
                if (showCenterGroup) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = sb.marginDp.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CenterSlot()
                    }
                }
            }
        } else {
            CenteredStatusBarLayout(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(readerBg)
                    .heightIn(min = cutoutHeightDp)
                    .padding(
                        start = maxOf(sb.marginDp.dp, leftExtraDp + 6.dp),
                        end = maxOf(sb.marginDp.dp, rightExtraDp + 6.dp),
                        top = 2.dp,
                        bottom = 2.dp
                    ),
                left = { LeftSlot() },
                center = { if (showCenterGroup) CenterSlot() },
                right = { RightSlot() }
            )
        }
    } else {
        CenteredStatusBarLayout(
            modifier = Modifier
                .fillMaxWidth()
                .background(readerBg)
                .padding(horizontal = sb.marginDp.dp, vertical = 5.dp),
            left = { LeftSlot() },
            center = { if (showCenterGroup) CenterSlot() },
            right = { RightSlot() }
        )
    }
}

/**
 * Places [center] at the exact horizontal center of the status bar whenever it fits
 * between [left] and [right], and clamps cleanly into the remaining gap on very long
 * chapter titles so slots never overlap.
 */
@Composable
internal fun CenteredStatusBarLayout(
    modifier: Modifier = Modifier,
    minGap: Dp = 8.dp,
    left: @Composable () -> Unit,
    center: @Composable () -> Unit,
    right: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = {
            Box(contentAlignment = Alignment.CenterStart) { left() }
            Box(contentAlignment = Alignment.Center) { center() }
            Box(contentAlignment = Alignment.CenterEnd) { right() }
        }
    ) { measurables, constraints ->
        val totalWidth = constraints.maxWidth
        val gapPx = minGap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val leftPlaceable = measurables[0].measure(loose)
        val rightPlaceable = measurables[2].measure(loose)
        val leftPad = if (leftPlaceable.width > 0) leftPlaceable.width + gapPx else 0
        val rightPad = if (rightPlaceable.width > 0) rightPlaceable.width + gapPx else 0
        val maxCenterWidth = (totalWidth - leftPad - rightPad).coerceAtLeast(0)
        val centerPlaceable = measurables[1].measure(
            loose.copy(maxWidth = maxCenterWidth)
        )
        val height = maxOf(
            constraints.minHeight,
            leftPlaceable.height,
            centerPlaceable.height,
            rightPlaceable.height
        )
        layout(totalWidth, height) {
            leftPlaceable.placeRelative(0, (height - leftPlaceable.height) / 2)
            rightPlaceable.placeRelative(
                (totalWidth - rightPlaceable.width).coerceAtLeast(0),
                (height - rightPlaceable.height) / 2
            )
            if (centerPlaceable.width > 0) {
                val idealX = (totalWidth - centerPlaceable.width) / 2
                val minX = leftPad
                val maxX = (totalWidth - rightPad - centerPlaceable.width).coerceAtLeast(minX)
                val centerX = idealX.coerceIn(minX, maxX)
                centerPlaceable.placeRelative(centerX, (height - centerPlaceable.height) / 2)
            }
        }
    }
}

@Composable
private fun BottomChromeAction(
    label: String,
    palette: ResolvedUiPalette,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        icon()
        Text(
            text = label,
            color = if (highlighted) palette.primary else palette.textMuted,
            fontSize = 10.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ReadingRulerOverlay(
    style: ReadingRulerStyle,
    heightPx: Float,
    opacity: Float,
    topY: Float,
    accentColor: Color,
    onDragY: (Float) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (style) {
                ReadingRulerStyle.BAND -> {
                    drawRect(
                        color = accentColor.copy(alpha = (opacity * 0.45f).coerceIn(0.06f, 0.4f)),
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, heightPx)
                    )
                }
                ReadingRulerStyle.UNDERLINE -> {
                    drawLine(
                        color = accentColor.copy(alpha = opacity.coerceIn(0.2f, 0.9f)),
                        start = Offset(16f, topY + heightPx),
                        end = Offset(size.width - 16f, topY + heightPx),
                        strokeWidth = 5f
                    )
                }
                ReadingRulerStyle.SPOTLIGHT -> {
                    val shade = Color.Black.copy(alpha = opacity.coerceIn(0.15f, 0.72f))
                    drawRect(color = shade, topLeft = Offset.Zero, size = Size(size.width, topY.coerceAtLeast(0f)))
                    val bottomTop = topY + heightPx
                    if (bottomTop < size.height) {
                        drawRect(color = shade, topLeft = Offset(0f, bottomTop), size = Size(size.width, size.height - bottomTop))
                    }
                }
                ReadingRulerStyle.CLASSIC -> {
                    drawRect(
                        color = Color(0xFFF59E0B).copy(alpha = (opacity * 0.4f).coerceIn(0.08f, 0.35f)),
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, heightPx)
                    )
                    drawLine(
                        color = Color(0xFFF59E0B).copy(alpha = 0.85f),
                        start = Offset(0f, topY),
                        end = Offset(size.width, topY),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = Color(0xFFF59E0B).copy(alpha = 0.85f),
                        start = Offset(0f, topY + heightPx),
                        end = Offset(size.width, topY + heightPx),
                        strokeWidth = 2f
                    )
                }
            }
        }

        // Small draggable handle on right edge so touch on main reading area passes through cleanly
        Surface(
            color = accentColor.copy(alpha = 0.82f),
            shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, (topY + heightPx * 0.25f).roundToInt()) }
                .size(width = 22.dp, height = 34.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        onDragY(dragAmount)
                    }
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("≡", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
