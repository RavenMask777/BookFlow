package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.common.FrameLatencySnapshot
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.InBookSearchMatch
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.ReadingRulerStyle
import app.bookflow.reader.data.StatusBarTapAction
import app.bookflow.reader.data.parseHexColorInt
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
    currentChapterIndex: Int,
    currentChapterTitle: String,
    chapterCount: Int,
    currentPage: Int,
    totalPages: Int,
    overallPercent: Int,
    isCurrentPageBookmarked: Boolean,
    chromeVisible: Boolean,
    settingsSheetOpen: Boolean,
    settingsTab: SettingsTabId,
    tocDrawerOpen: Boolean,
    tocDrawerTab: Int,
    searchMatches: List<InBookSearchMatch>,
    isSearching: Boolean,
    metricsSnap: FrameLatencySnapshot,
    isBenchmarkRunning: Boolean,
    statusMessage: String?,
    webViewContent: @Composable () -> Unit,
    onBackToLibrary: () -> Unit,
    onToggleChrome: () -> Unit,
    onOpenSettings: (SettingsTabId) -> Unit,
    onCloseSettings: () -> Unit,
    onOpenTocDrawer: (Int) -> Unit,
    onToggleBookmark: () -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onJumpToChapter: (Int, String?) -> Unit,
    onRunSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenBookInfo: () -> Unit,
    onOpenFontLicenses: () -> Unit,
    onUpdatePrefs: (next: AppReaderPrefs, preserveAnchor: Boolean, debounceMs: Long) -> Unit,
    onRunBenchmark: () -> Unit,
    onCopyBenchmarkJson: () -> Unit,
    onDismissStatusMessage: () -> Unit
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var overflowExpanded by remember { mutableStateOf(false) }
    var clockText by remember { mutableStateOf("") }
    var rulerY by remember { mutableFloatStateOf(260f) }
    var readerBoxHeightPx by remember { mutableFloatStateOf(1600f) }

    LaunchedEffect(prefs.statusBar.use12Hour, prefs.statusBar.showBatteryTime) {
        if (!prefs.statusBar.showBatteryTime) return@LaunchedEffect
        while (true) {
            val fmt = if (prefs.statusBar.use12Hour) "h:mm a" else "HH:mm"
            clockText = SimpleDateFormat(fmt, Locale.getDefault()).format(Date())
            delay(15_000L)
        }
    }

    val readerBg = Color(parseHexColorInt(prefs.effectiveBgHex()))
    val footerColor = Color(parseHexColorInt(prefs.effectiveFooterHex()))

    val rootPaddingModifier = if (prefs.hideNotificationPanel) {
        Modifier.fillMaxSize()
    } else {
        Modifier.fillMaxSize().safeDrawingPadding()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(readerBg)
    ) {
        // Dedicated non-overlapping Column: Status bar sits OUTSIDE WebView Box(weight(1f))
        Column(modifier = rootPaddingModifier) {
            if (prefs.statusBar.visible && prefs.statusBar.positionTop) {
                MiniStatusBar(
                    prefs = prefs,
                    chapterTitle = currentChapterTitle,
                    currentPage = currentPage,
                    totalPages = totalPages,
                    overallPercent = overallPercent,
                    clockText = clockText,
                    readerBg = readerBg,
                    footerColor = footerColor,
                    onTapLeft = {
                        when (prefs.statusBar.tapLeftAction) {
                            StatusBarTapAction.BOOK_INFO -> onOpenBookInfo()
                            StatusBarTapAction.BOOKMARKS -> onOpenTocDrawer(1)
                            StatusBarTapAction.TOC -> onOpenTocDrawer(0)
                            StatusBarTapAction.NONE -> Unit
                        }
                    },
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

            // Reading Viewport Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { sz ->
                        if (sz.height > 0) readerBoxHeightPx = sz.height.toFloat()
                    }
            ) {
                webViewContent()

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

                // Developer Telemetry HUD (hidden unless explicitly enabled)
                if (prefs.developerBenchmarkMode) {
                    Surface(
                        color = Color(0xD911131A),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clickable { onOpenSettings(SettingsTabId.FOCUS) }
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
                MiniStatusBar(
                    prefs = prefs,
                    chapterTitle = currentChapterTitle,
                    currentPage = currentPage,
                    totalPages = totalPages,
                    overallPercent = overallPercent,
                    clockText = clockText,
                    readerBg = readerBg,
                    footerColor = footerColor,
                    onTapLeft = {
                        when (prefs.statusBar.tapLeftAction) {
                            StatusBarTapAction.BOOK_INFO -> onOpenBookInfo()
                            StatusBarTapAction.BOOKMARKS -> onOpenTocDrawer(1)
                            StatusBarTapAction.TOC -> onOpenTocDrawer(0)
                            StatusBarTapAction.NONE -> Unit
                        }
                    },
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
            // Floating Top Bar
            Surface(
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.safeDrawingPadding().padding(bottom = 2.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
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
                                Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                    BfBackIcon(tint = palette.text, size = 18.dp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = book.title,
                                    color = palette.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$currentChapterTitle · ${overallPercent}%",
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { showSearchBar = !showSearchBar },
                                color = if (showSearchBar) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, if (showSearchBar) palette.primaryBorder else palette.border)
                            ) {
                                Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                    BfSearchIcon(tint = if (showSearchBar) palette.primary else palette.textMuted, size = 17.dp)
                                }
                            }
                            Surface(
                                onClick = onToggleBookmark,
                                color = if (isCurrentPageBookmarked) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, if (isCurrentPageBookmarked) palette.primaryBorder else palette.border)
                            ) {
                                Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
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
                                    Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                        BfMoreIcon(tint = palette.textMuted, size = 17.dp)
                                    }
                                }
                                DropdownMenu(
                                    expanded = overflowExpanded,
                                    onDismissRequest = { overflowExpanded = false },
                                    modifier = Modifier.background(palette.surface)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Book Info & Stats", color = palette.text, fontSize = 13.sp) },
                                        onClick = {
                                            overflowExpanded = false
                                            onOpenBookInfo()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Bookmarks (${book.title.take(12)}...)", color = palette.text, fontSize = 13.sp) },
                                        onClick = {
                                            overflowExpanded = false
                                            onOpenTocDrawer(1)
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

                            if (searchMatches.isNotEmpty()) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(searchMatches) { hit ->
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

            // Floating Bottom Control Bar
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
                        .safeDrawingPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Chapter scrubber row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onPrevChapter,
                            enabled = currentChapterIndex > 0,
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                BfChevronLeftIcon(
                                    tint = if (currentChapterIndex > 0) palette.text else palette.textMuted.copy(alpha = 0.4f),
                                    size = 16.dp
                                )
                            }
                        }
                        if (chapterCount > 1) {
                            Slider(
                                value = currentChapterIndex.toFloat(),
                                onValueChange = { onJumpToChapter(it.roundToInt().coerceIn(0, chapterCount - 1), null) },
                                valueRange = 0f..(chapterCount - 1).toFloat(),
                                steps = (chapterCount - 2).coerceAtLeast(0),
                                modifier = Modifier.weight(1f).height(28.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.primary,
                                    activeTrackColor = palette.primary,
                                    inactiveTrackColor = palette.border
                                )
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
                            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                BfChevronRightIcon(
                                    tint = if (currentChapterIndex + 1 < chapterCount) palette.text else palette.textMuted.copy(alpha = 0.4f),
                                    size = 16.dp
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
                            label = if (isPaged) "Paged" else "Scroll",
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

        // 5-Tab Reader Settings Sheet (opaque surface)
        if (settingsSheetOpen) {
            ReaderSettingsSheet(
                prefs = prefs,
                fontManifest = fontManifest,
                palette = palette,
                isBenchmarkRunning = isBenchmarkRunning,
                initialTab = settingsTab,
                onUpdatePrefs = onUpdatePrefs,
                onOpenFontLicenses = onOpenFontLicenses,
                onRunBenchmark = onRunBenchmark,
                onCopyBenchmarkJson = onCopyBenchmarkJson,
                onDismiss = onCloseSettings
            )
        }
    }
}

@Composable
private fun MiniStatusBar(
    prefs: AppReaderPrefs,
    chapterTitle: String,
    currentPage: Int,
    totalPages: Int,
    overallPercent: Int,
    clockText: String,
    readerBg: Color,
    footerColor: Color,
    onTapLeft: () -> Unit,
    onTapRight: () -> Unit
) {
    val sb = prefs.statusBar
    val parts = buildList {
        if (sb.showChapterName && chapterTitle.isNotBlank()) add(chapterTitle)
        if (sb.showChapterPages) add("Page ${currentPage + 1}/$totalPages")
        if (sb.showProgress) add("$overallPercent%")
        if (sb.showBatteryTime && clockText.isNotBlank()) add(clockText)
    }
    val text = parts.joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(readerBg)
            .padding(horizontal = sb.marginDp.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(0.22f)
                .height(18.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTapLeft
                )
        )
        Text(
            text = text,
            color = footerColor,
            fontSize = sb.fontSizeSp.sp,
            textAlign = when (sb.align) {
                "left" -> TextAlign.Start
                "right" -> TextAlign.End
                else -> TextAlign.Center
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.56f)
        )
        Box(
            modifier = Modifier
                .weight(0.22f)
                .height(18.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTapRight
                )
        )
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
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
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
