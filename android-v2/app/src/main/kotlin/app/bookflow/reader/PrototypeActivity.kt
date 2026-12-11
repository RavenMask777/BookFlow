package app.bookflow.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.common.FrameLatencySnapshot
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.DurableAnchor
import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PageHint
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.ReaderSettings
import app.bookflow.core.model.ReaderThemeMode
import app.bookflow.migration.LegacyExporterSpikeRunner
import app.bookflow.migration.LegacySpikeResult
import app.bookflow.reader.controller.ReaderContainer
import app.bookflow.reader.controller.ReaderControllerListener
import app.bookflow.reader.style.BundledFontCatalog
import app.bookflow.reader.webview.ReaderWebViewCallbacks
import app.bookflow.reader.webview.ReaderWebViewOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class CorpusDescriptor(
    val id: String,
    val label: String,
    val assetName: String
)

class PrototypeActivity : ComponentActivity() {

    private val dispatchers = AppDispatchers()
    private val perfRecorder = PerfRecorder()
    private var frameThread: HandlerThread? = null
    private var frameListener: Window.OnFrameMetricsAvailableListener? = null

    private var activeWebViewOwner: ReaderWebViewOwner? = null
    private var activeContainer: ReaderContainer? = null
    private var activeArchive: EpubArchiveSession? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                File(filesDir, "last_crash.txt").writeText(throwable.stackTraceToString().take(4000))
            }
            previousHandler?.uncaughtException(thread, throwable)
        }

        startFrameMetricsCollector()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                PrototypeAppScreen()
            }
        }
    }

    private fun currentDisplayRefreshHz(): Float =
        runCatching {
            val d = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            d?.refreshRate ?: 60f
        }.getOrDefault(60f)

    private fun startFrameMetricsCollector() {
        runCatching {
            perfRecorder.updateRefreshRate(currentDisplayRefreshHz())
            val thread = HandlerThread("bf-framemetrics").apply { start() }
            frameThread = thread
            val handler = Handler(thread.looper)
            val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
                val totalNs = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
                if (totalNs > 0) {
                    perfRecorder.recordFrameDurationMs(totalNs / 1_000_000.0)
                }
            }
            frameListener = listener
            window.addOnFrameMetricsAvailableListener(listener, handler)
        }
    }

    override fun onResume() {
        super.onResume()
        perfRecorder.updateRefreshRate(currentDisplayRefreshHz())
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_MODERATE) {
            activeWebViewOwner?.onTrimMemory()
            activeContainer?.transitionCoordinator?.releaseMemory()
        }
    }

    override fun onDestroy() {
        frameListener?.let {
            runCatching { window.removeOnFrameMetricsAvailableListener(it) }
        }
        frameListener = null
        frameThread?.quitSafely()
        frameThread = null
        activeContainer?.transitionCoordinator?.releaseMemory()
        activeContainer = null
        activeWebViewOwner?.destroy()
        activeWebViewOwner = null
        activeArchive?.close()
        activeArchive = null
        super.onDestroy()
    }

    @Composable
    private fun PrototypeAppScreen() {
        val scope = rememberCoroutineScope()
        val fontManifest = remember { BundledFontCatalog.loadManifestFromAssets(this@PrototypeActivity) }
        val builtInCorpus = remember {
            listOf(
                CorpusDescriptor("latin-ext", "I. Latin-Ext + SVG", "01-literary-latin-ext.epub"),
                CorpusDescriptor("stress", "II. Long Chapter + Table", "02-stress-long-chapter.epub"),
                CorpusDescriptor("multiscript", "III. RTL · CJK · Ruby", "03-rtl-cjk-ruby.epub")
            )
        }

        var settings by remember { mutableStateOf(ReaderSettings()) }
        var styleVersion by remember { mutableIntStateOf(1) }
        var showMenu by remember { mutableStateOf(false) }
        var showHud by remember { mutableStateOf(true) }
        var showToc by remember { mutableStateOf(false) }
        var showLicenses by remember { mutableStateOf(false) }
        var selectedLicenseFamily by remember { mutableStateOf<BundledFontFamily?>(null) }
        var spikeResult by remember { mutableStateOf<LegacySpikeResult?>(null) }
        var bookTitle by remember { mutableStateOf("Loading Corpus...") }
        var currentChapterIdx by remember { mutableIntStateOf(0) }
        var chapterCount by remember { mutableIntStateOf(1) }
        var currentPage by remember { mutableIntStateOf(0) }
        var totalPages by remember { mutableIntStateOf(1) }
        var lastAnchor by remember { mutableStateOf<DurableAnchor?>(null) }
        var pendingTargetPage by remember { mutableStateOf<Int?>(null) }
        var pendingFragment by remember { mutableStateOf<String?>(null) }
        var metricsSnap by remember { mutableStateOf(perfRecorder.snapshot()) }
        var webViewInfo by remember { mutableStateOf("WebView") }
        var statusMessage by remember { mutableStateOf<String?>(null) }
        var fatalErrorText by remember { mutableStateOf<String?>(null) }
        var isBenchmarkRunning by remember { mutableStateOf(false) }

        val uiRefs = remember {
            object {
                var container: ReaderContainer? = null
                var owner: ReaderWebViewOwner? = null
                var openBookJob: Job? = null
                var benchJob: Job? = null
                var styleDebounceJob: Job? = null
                var lastSeenPerfRevision: Long = -1L
            }
        }

        fun applyWindowBrightness(fraction: Float) {
            val lp = window.attributes
            lp.screenBrightness = if (fraction < 0f) -1f else fraction.coerceIn(0.02f, 1.0f)
            window.attributes = lp
        }

        fun updateAndApplySettings(
            next: ReaderSettings,
            preserveAnchor: Boolean = true,
            debounceMs: Long = 0L
        ) {
            settings = next
            styleVersion += 1
            val ver = styleVersion
            val targetPage = if (!preserveAnchor) currentPage else null
            uiRefs.styleDebounceJob?.cancel()
            if (debounceMs <= 0L) {
                uiRefs.owner?.applyStyle(next, ver, targetPage)
            } else {
                uiRefs.styleDebounceJob = scope.launch {
                    delay(debounceMs)
                    uiRefs.owner?.applyStyle(next, ver, targetPage)
                }
            }
        }

        fun navigateChapter(
            idx: Int,
            startAtLastPage: Boolean = false,
            fragment: String? = null
        ) {
            val archive = activeArchive ?: return
            val clamped = idx.coerceIn(0, (archive.manifest.spine.size - 1).coerceAtLeast(0))
            currentChapterIdx = clamped
            lastAnchor = null
            pendingFragment = fragment?.ifBlank { null }
            pendingTargetPage = if (startAtLastPage) Int.MAX_VALUE else 0
            uiRefs.owner?.loadChapter(clamped)
        }

        fun turnPage(forward: Boolean) {
            val owner = uiRefs.owner ?: return
            val container = uiRefs.container ?: return
            val mode = settings.paginationMode

            if (mode == PaginationMode.VERTICAL_SCROLL) {
                val wv = owner.webView ?: return
                val dy = if (forward) (wv.height * 0.85f).toInt() else -(wv.height * 0.85f).toInt()
                wv.scrollBy(0, dy)
                perfRecorder.markPageTurnVisible()
                return
            }

            if (forward) {
                if (currentPage + 1 < totalPages) {
                    val target = currentPage + 1
                    currentPage = target
                    container.animatePageTurn(settings.transitionMode, forward = true) {
                        when (mode) {
                            PaginationMode.PROTO_A_NATIVE_SCROLL ->
                                owner.scrollToPageNative(target, container.width)
                            PaginationMode.PROTO_A_JS_SCROLL,
                            PaginationMode.PROTO_B_CONTROLLED_LAYOUT ->
                                owner.goToPageJs(target)
                            PaginationMode.VERTICAL_SCROLL -> Unit
                        }
                    }
                } else if (currentChapterIdx + 1 < chapterCount) {
                    navigateChapter(currentChapterIdx + 1, startAtLastPage = false)
                }
            } else {
                if (currentPage > 0) {
                    val target = currentPage - 1
                    currentPage = target
                    container.animatePageTurn(settings.transitionMode, forward = false) {
                        when (mode) {
                            PaginationMode.PROTO_A_NATIVE_SCROLL ->
                                owner.scrollToPageNative(target, container.width)
                            PaginationMode.PROTO_A_JS_SCROLL,
                            PaginationMode.PROTO_B_CONTROLLED_LAYOUT ->
                                owner.goToPageJs(target)
                            PaginationMode.VERTICAL_SCROLL -> Unit
                        }
                    }
                } else if (currentChapterIdx > 0) {
                    navigateChapter(currentChapterIdx - 1, startAtLastPage = true)
                }
            }
        }

        fun openEpubFile(file: File, sourceUri: String?) {
            uiRefs.benchJob?.cancel()
            isBenchmarkRunning = false
            uiRefs.openBookJob?.cancel()
            uiRefs.openBookJob = scope.launch {
                runCatching {
                    val loaded = withContext(dispatchers.io) {
                        EpubStreamingParser.openSession(
                            epubFile = file,
                            bookId = file.nameWithoutExtension,
                            sourceUri = sourceUri
                        )
                    }
                    val previousArchive = activeArchive
                    val owner = uiRefs.owner
                    owner?.bindArchiveSession(loaded)
                    activeArchive = loaded
                    previousArchive?.close()

                    bookTitle = loaded.manifest.title
                    chapterCount = loaded.manifest.spine.size.coerceAtLeast(1)
                    currentChapterIdx = 0
                    currentPage = 0
                    lastAnchor = null
                    pendingFragment = null
                    pendingTargetPage = 0
                    perfRecorder.reset()

                    owner?.loadChapter(0)
                }.onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    bookTitle = "Load error"
                    fatalErrorText = err.stackTraceToString().take(1800)
                    statusMessage = "Failed to open EPUB: ${err.message ?: err.javaClass.simpleName}"
                }
            }
        }

        fun openBuiltInCorpus(desc: CorpusDescriptor) {
            uiRefs.openBookJob?.cancel()
            uiRefs.openBookJob = scope.launch {
                runCatching {
                    val outFile = withContext(dispatchers.io) {
                        val dir = File(filesDir, "prototype_corpus").apply { mkdirs() }
                        val target = File(dir, desc.assetName)
                        if (!target.isFile || target.length() == 0L) {
                            val tmp = File(dir, "${desc.assetName}.tmp")
                            assets.open("corpus/${desc.assetName}").use { input ->
                                FileOutputStream(tmp).use { output -> input.copyTo(output) }
                            }
                            if (target.exists()) target.delete()
                            tmp.renameTo(target)
                        }
                        target
                    }
                    openEpubFile(outFile, sourceUri = "asset://corpus/${desc.assetName}")
                }.onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    bookTitle = "Corpus error"
                    fatalErrorText = err.stackTraceToString().take(1800)
                    statusMessage = "Failed to open corpus: ${err.message ?: err.javaClass.simpleName}"
                }
            }
        }

        val safLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val copied = withContext(dispatchers.io) {
                        // Decision D4: copy into app-private storage so reading never fails on revoked SAF grants
                        val dir = File(filesDir, "imported_books").apply { mkdirs() }
                        val tmp = File(dir, "import-${System.currentTimeMillis()}.epub.tmp")
                        contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(tmp).use { output -> input.copyTo(output) }
                        } ?: error("Cannot open SAF URI stream")
                        val stableName = "imported-${uri.toString().hashCode().toUInt().toString(16)}.epub"
                        val out = File(dir, stableName)
                        if (out.exists()) out.delete()
                        if (!tmp.renameTo(out)) {
                            tmp.copyTo(out, overwrite = true)
                            tmp.delete()
                        }
                        // Prune stale prototype temp files older than last 3 imports
                        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(3)?.forEach { old ->
                            runCatching { old.delete() }
                        }
                        out
                    }
                    openEpubFile(copied, sourceUri = uri.toString())
                }.onFailure { err ->
                    statusMessage = "SAF import failed: ${err.message ?: err.javaClass.simpleName}"
                }
            }
        }

        LaunchedEffect(Unit) {
            val crashFile = File(filesDir, "last_crash.txt")
            if (crashFile.exists()) {
                fatalErrorText = runCatching { crashFile.readText() }.getOrNull()
                runCatching { crashFile.delete() }
            }
            uiRefs.owner?.let { owner ->
                webViewInfo = owner.getWebViewPackageVersion()
            }
            openBuiltInCorpus(builtInCorpus[0])
        }

        // Poll HUD metrics cleanly at 4 Hz only when samples changed (never inside hot input path)
        DisposableEffect(Unit) {
            val job = scope.launch {
                while (true) {
                    if (showHud) {
                        perfRecorder.updateRefreshRate(currentDisplayRefreshHz())
                        val rev = perfRecorder.revision
                        if (rev != uiRefs.lastSeenPerfRevision) {
                            uiRefs.lastSeenPerfRevision = rev
                            metricsSnap = perfRecorder.snapshot()
                        }
                    }
                    delay(250L)
                }
            }
            onDispose {
                uiRefs.benchJob?.cancel()
                uiRefs.openBookJob?.cancel()
                uiRefs.styleDebounceJob?.cancel()
                job.cancel()
            }
        }

        BackHandler(enabled = showMenu || showToc || showLicenses || spikeResult != null || fatalErrorText != null) {
            when {
                fatalErrorText != null -> fatalErrorText = null
                selectedLicenseFamily != null -> selectedLicenseFamily = null
                showLicenses -> showLicenses = false
                showToc -> showToc = false
                spikeResult != null -> spikeResult = null
                showMenu -> showMenu = false
            }
        }

        val themeBg = Color(android.graphics.Color.parseColor(settings.themeMode.backgroundHex))
        val themeFg = Color(android.graphics.Color.parseColor(settings.themeMode.textHex))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(themeBg)
                .safeDrawingPadding()
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val callbacks = object : ReaderWebViewCallbacks {
                        override fun onDocumentReady(sessionId: String) {
                            styleVersion += 1
                            uiRefs.owner?.applyStyle(settings, styleVersion, pendingTargetPage)
                        }

                        override fun onLayoutMeasured(
                            sessionId: String,
                            mode: PaginationMode,
                            layoutVersion: Int,
                            pageCount: Int,
                            currentPageIdx: Int,
                            viewportWidth: Int,
                            viewportHeight: Int,
                            pageBreaksY: List<Int>,
                            measureMs: Double
                        ) {
                            totalPages = pageCount
                            val hadPendingTarget = pendingTargetPage != null
                            val fragToApply = pendingFragment
                            pendingFragment = null
                            val targetIdx = if (pendingTargetPage == Int.MAX_VALUE) {
                                (pageCount - 1).coerceAtLeast(0)
                            } else {
                                pendingTargetPage ?: currentPageIdx
                            }.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                            pendingTargetPage = null
                            currentPage = targetIdx

                            val owner = uiRefs.owner
                            val container = uiRefs.container
                            if (fragToApply != null && owner != null) {
                                owner.goToAnchor(
                                    DurableAnchor(elementPath = "root", elementId = fragToApply),
                                    fragment = fragToApply
                                )
                            } else if (mode == PaginationMode.PROTO_A_NATIVE_SCROLL && owner != null && container != null) {
                                owner.scrollToPageNative(targetIdx, container.width)
                            } else if (lastAnchor != null && !hadPendingTarget) {
                                owner?.goToAnchor(lastAnchor!!)
                            }
                            uiRefs.lastSeenPerfRevision = perfRecorder.revision
                            metricsSnap = perfRecorder.snapshot()
                        }

                        override fun onLocationUpdated(
                            sessionId: String,
                            anchor: DurableAnchor,
                            pageHint: PageHint?
                        ) {
                            lastAnchor = anchor
                            if (pageHint != null) {
                                currentPage = pageHint.index
                                totalPages = pageHint.pageCount
                            }
                        }

                        override fun onSelectionChanged(
                            sessionId: String,
                            active: Boolean,
                            selectedText: String
                        ) {
                            // InputPriorityEngine queries owner.isSelectionActive natively
                        }

                        override fun onInternalLinkTapped(href: String) {
                            val archive = activeArchive ?: return
                            val pathOnly = href.substringBefore('#')
                            val frag = href.substringAfter('#', "").ifBlank { null }
                            val spineMatch = archive.manifest.spine.firstOrNull {
                                it.href.equals(pathOnly, ignoreCase = true)
                            }
                            if (spineMatch != null) {
                                if (spineMatch.index == currentChapterIdx && frag != null) {
                                    uiRefs.owner?.goToAnchor(
                                        DurableAnchor(elementPath = "root", elementId = frag),
                                        fragment = frag
                                    )
                                } else {
                                    navigateChapter(spineMatch.index, startAtLastPage = false, fragment = frag)
                                }
                            }
                        }

                        override fun onExternalLinkBlocked(url: String) {
                            statusMessage = "External link blocked (offline isolation): $url"
                        }

                        override fun onRendererCrashed(didCrash: Boolean) {
                            statusMessage = "WebView renderer gone (didCrash=$didCrash) — recovering..."
                            val container = uiRefs.container ?: return
                            val owner = uiRefs.owner ?: return
                            runCatching {
                                val recreated = owner.createWebView(container.context)
                                container.attachWebView(recreated)
                                owner.loadChapter(currentChapterIdx)
                            }.onFailure { err ->
                                fatalErrorText = err.stackTraceToString().take(1800)
                            }
                        }

                        override fun onBridgeError(code: String) {
                            statusMessage = "Bridge error: $code"
                        }
                    }

                    val owner = ReaderWebViewOwner(ctx, perfRecorder, callbacks)
                    activeWebViewOwner = owner
                    uiRefs.owner = owner

                    val container = ReaderContainer(
                        context = ctx,
                        perfRecorder = perfRecorder,
                        listener = object : ReaderControllerListener {
                            override fun onZoneOrKeyAction(action: NineZoneAction) {
                                when (action) {
                                    NineZoneAction.NEXT_PAGE -> turnPage(forward = true)
                                    NineZoneAction.PREV_PAGE -> turnPage(forward = false)
                                    NineZoneAction.TOGGLE_MENU -> showMenu = !showMenu
                                    NineZoneAction.BOOKMARK -> statusMessage = "Bookmark marker at page ${currentPage + 1}"
                                    NineZoneAction.NONE -> Unit
                                }
                            }

                            override fun onBrightnessGesture(newBrightness: Float) {
                                settings = settings.copy(brightnessFraction = newBrightness)
                                applyWindowBrightness(newBrightness)
                            }

                            override fun onFontSizeGesture(newFontSizePx: Int) {
                                if (newFontSizePx != settings.fontSizePx) {
                                    updateAndApplySettings(settings.copy(fontSizePx = newFontSizePx))
                                }
                            }

                            override fun isSelectionActive(): Boolean = owner.isSelectionActive
                            override fun isOverlayOpen(): Boolean = showMenu || showToc || showLicenses || spikeResult != null
                            override fun currentPaginationMode(): PaginationMode = settings.paginationMode
                            override fun currentBrightness(): Float = settings.brightnessFraction
                            override fun currentFontSizePx(): Int = settings.fontSizePx
                        }
                    )
                    runCatching {
                        val wv = owner.createWebView(ctx)
                        container.attachWebView(wv)
                    }.onFailure { err ->
                        fatalErrorText = err.stackTraceToString().take(1800)
                        statusMessage = "WebView init failed: ${err.message}"
                    }
                    activeContainer = container
                    uiRefs.container = container
                    container
                }
            )

            // Bottom progress strip
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$bookTitle · Ch ${currentChapterIdx + 1}/$chapterCount",
                    color = themeFg.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
                Text(
                    text = "Page ${currentPage + 1} / $totalPages",
                    color = themeFg.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Phase 1 Prototype Benchmarking HUD (toggleable)
            if (showHud) {
                Surface(
                    color = Color(0xCC11131A),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clickable { showMenu = true }
                ) {
                    val turnText = metricsSnap.lastPageTurnTouchToVisibleMs
                        ?.let { String.format(Locale.US, "%.1f ms", it) } ?: "--"
                    val measText = metricsSnap.lastMeasureMs
                        ?.let { String.format(Locale.US, "%.1f ms", it) } ?: "--"
                    Text(
                        text = String.format(
                            Locale.US,
                            "BookFlow 2.0 Beta | %.0f Hz | %s\nTurn: %s | Layout: %s | Frame p50/p90/p99: %.1f/%.1f/%.1f ms | Blocked: %d\nTap center or here for Prototype Controls",
                            metricsSnap.activeRefreshRateHz,
                            settings.paginationMode.label,
                            turnText,
                            measText,
                            metricsSnap.p50FrameMs,
                            metricsSnap.p90FrameMs,
                            metricsSnap.p99FrameMs,
                            metricsSnap.blockedRemoteCount
                        ),
                        color = Color(0xFFE5E7EB),
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            statusMessage?.let { msg ->
                Surface(
                    color = Color(0xE61F2937),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 36.dp)
                        .clickable { statusMessage = null }
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Prototype Control Sheet
            if (showMenu) {
                Surface(
                    color = Color(0xF5141720),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BookFlow 2.0 Prototype Controls", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { showHud = !showHud }) {
                                    Text(if (showHud) "Hide HUD" else "Show HUD")
                                }
                                TextButton(onClick = { showMenu = false }) { Text("Close") }
                            }
                        }

                        Text("Pagination Prototype (A vs B)", fontSize = 12.sp, color = Color(0xFF9CA3AF))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PaginationMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.paginationMode == mode,
                                    onClick = { updateAndApplySettings(settings.copy(paginationMode = mode)) },
                                    label = { Text(mode.label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Native Transition", fontSize = 12.sp, color = Color(0xFF9CA3AF))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PageTransitionMode.entries.forEach { tr ->
                                FilterChip(
                                    selected = settings.transitionMode == tr,
                                    onClick = { settings = settings.copy(transitionMode = tr) },
                                    label = { Text(tr.label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Theme", fontSize = 12.sp, color = Color(0xFF9CA3AF))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReaderThemeMode.entries.forEach { theme ->
                                FilterChip(
                                    selected = settings.themeMode == theme,
                                    onClick = { updateAndApplySettings(settings.copy(themeMode = theme), preserveAnchor = false) },
                                    label = { Text(theme.label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Bundled Offline Fonts (11 OFL-1.1 · Latin + Latin-Ext)", fontSize = 12.sp, color = Color(0xFF9CA3AF))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            fontManifest.forEach { font ->
                                FilterChip(
                                    selected = settings.fontId == font.id,
                                    onClick = { updateAndApplySettings(settings.copy(fontId = font.id)) },
                                    label = { Text("${font.familyName} (${font.category})", fontSize = 11.sp) }
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Font ${settings.fontSizePx}px", fontSize = 12.sp, color = Color.White)
                            Slider(
                                value = settings.fontSizePx.toFloat(),
                                onValueChange = {
                                    updateAndApplySettings(settings.copy(fontSizePx = it.toInt()), debounceMs = 80L)
                                },
                                valueRange = 12f..32f,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Line ${String.format(Locale.US, "%.2f", settings.lineHeight)}", fontSize = 12.sp, color = Color.White)
                            Slider(
                                value = settings.lineHeight,
                                onValueChange = {
                                    updateAndApplySettings(settings.copy(lineHeight = it), debounceMs = 80L)
                                },
                                valueRange = 1.2f..2.2f,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider()

                        Text("Test Corpus & Real EPUB Picker", fontSize = 12.sp, color = Color(0xFF9CA3AF))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            builtInCorpus.forEach { c ->
                                OutlinedButton(onClick = {
                                    openBuiltInCorpus(c)
                                    showMenu = false
                                }) {
                                    Text(c.label, fontSize = 11.sp)
                                }
                            }
                            Button(onClick = {
                                safLauncher.launch(arrayOf("application/epub+zip", "*/*"))
                            }) {
                                Text("Open EPUB (SAF)", fontSize = 11.sp)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showToc = true }, modifier = Modifier.weight(1f)) {
                                Text("TOC", fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { showLicenses = true }, modifier = Modifier.weight(1f)) {
                                Text("Font Licenses", fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = {
                                LegacyExporterSpikeRunner(this@PrototypeActivity).runReadOnlySpike { res ->
                                    spikeResult = res
                                }
                            }, modifier = Modifier.weight(1f)) {
                                Text("Legacy Spike", fontSize = 11.sp)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = !isBenchmarkRunning,
                                onClick = {
                                    isBenchmarkRunning = true
                                    showMenu = false
                                    uiRefs.benchJob?.cancel()
                                    uiRefs.benchJob = scope.launch {
                                        try {
                                            perfRecorder.reset()
                                            val steps = minOf(25, (totalPages - 1).coerceAtLeast(10))
                                            for (step in 0 until steps) {
                                                perfRecorder.markTouchDown()
                                                turnPage(forward = currentPage + 1 < totalPages && (step % 2 == 0 || currentPage == 0))
                                                delay(220L)
                                            }
                                            uiRefs.lastSeenPerfRevision = perfRecorder.revision
                                            metricsSnap = perfRecorder.snapshot()
                                            statusMessage = "25-turn bench complete — see HUD / Copy Report"
                                        } finally {
                                            isBenchmarkRunning = false
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isBenchmarkRunning) "Running..." else "Run 25-Turn Bench", fontSize = 11.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    val report = buildBenchmarkReportJson(
                                        snap = perfRecorder.snapshot(),
                                        turnPercentiles = perfRecorder.pageTurnPercentiles(),
                                        settings = settings,
                                        webViewVersion = webViewInfo,
                                        bookTitle = bookTitle
                                    )
                                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("BookFlow Benchmark", report))
                                    Toast.makeText(this@PrototypeActivity, "Benchmark report copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Copy Bench JSON", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            if (showToc) {
                val tocItems = activeArchive?.manifest?.toc.orEmpty()
                AlertDialog(
                    onDismissRequest = { showToc = false },
                    title = { Text("Table of Contents") },
                    text = {
                        LazyColumn(modifier = Modifier.height(320.dp)) {
                            items(tocItems) { entry ->
                                Text(
                                    text = entry.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val pathOnly = entry.href.substringBefore('#')
                                            val frag = entry.href.substringAfter('#', "").ifBlank { null }
                                            val target = activeArchive?.manifest?.spine?.firstOrNull {
                                                it.href.equals(pathOnly, ignoreCase = true)
                                            }
                                            if (target != null) {
                                                if (target.index == currentChapterIdx && frag != null) {
                                                    uiRefs.owner?.goToAnchor(
                                                        DurableAnchor(elementPath = "root", elementId = frag),
                                                        fragment = frag
                                                    )
                                                } else {
                                                    navigateChapter(target.index, startAtLastPage = false, fragment = frag)
                                                }
                                            }
                                            showToc = false
                                            showMenu = false
                                        }
                                        .padding(vertical = 10.dp)
                                )
                                HorizontalDivider()
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showToc = false }) { Text("Close") }
                    }
                )
            }

            if (showLicenses) {
                val totalBytes = fontManifest.sumOf { fam -> fam.woff2Files.sumOf { it.bytes } }
                AlertDialog(
                    onDismissRequest = { showLicenses = false },
                    title = {
                        Text("Offline Fonts & Licenses (${fontManifest.size} OFL-1.1)")
                    },
                    text = {
                        Column(modifier = Modifier.height(360.dp)) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Bundled WOFF2 (Latin + Latin-Ext): %.2f MiB (%d bytes). Tap any font to view its OFL-1.1 text.",
                                    totalBytes / (1024.0 * 1024.0),
                                    totalBytes
                                ),
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyColumn {
                                items(fontManifest) { fam ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedLicenseFamily = fam }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text("${fam.familyName} (${fam.category})", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${fam.sourcePackage} · ${fam.licenseId} · ${fam.woff2Files.size} WOFF2 files",
                                            fontSize = 11.sp,
                                            color = Color(0xFF9CA3AF)
                                        )
                                    }
                                    HorizontalDivider()
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showLicenses = false }) { Text("Close") }
                    }
                )
            }

            selectedLicenseFamily?.let { fam ->
                val text = remember(fam) {
                    BundledFontCatalog.readLicenseText(this@PrototypeActivity, fam)
                }
                AlertDialog(
                    onDismissRequest = { selectedLicenseFamily = null },
                    title = { Text("${fam.familyName} — ${fam.licenseId}") },
                    text = {
                        Column(modifier = Modifier.height(340.dp).verticalScroll(rememberScrollState())) {
                            Text(text, fontSize = 11.sp)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { selectedLicenseFamily = null }) { Text("Back") }
                    }
                )
            }

            spikeResult?.let { res ->
                AlertDialog(
                    onDismissRequest = { spikeResult = null },
                    title = { Text("Legacy Origin Spike (https://localhost)") },
                    text = {
                        Text(
                            "Status: ${res.status}\n" +
                                "Origin: ${res.origin}\n" +
                                "DB Version: ${res.dbVersion}\n" +
                                "Stores: ${res.storeCounts}\n" +
                                "Legacy Font: ${res.legacyFontFamily ?: "none"} -> Mapped: ${res.mappedFontId ?: "n/a"}\n" +
                                "Detail: ${res.detail}"
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { spikeResult = null }) { Text("OK") }
                    }
                )
            }

            fatalErrorText?.let { errText ->
                AlertDialog(
                    onDismissRequest = { fatalErrorText = null },
                    title = { Text("BookFlow Prototype Error") },
                    text = {
                        Column(modifier = Modifier.height(280.dp).verticalScroll(rememberScrollState())) {
                            Text(errText, fontSize = 11.sp)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("BookFlow Error", errText))
                            Toast.makeText(this@PrototypeActivity, "Error copied", Toast.LENGTH_SHORT).show()
                        }) { Text("Copy") }
                    },
                    confirmButton = {
                        TextButton(onClick = { fatalErrorText = null }) { Text("Dismiss") }
                    }
                )
            }
        }
    }

    private fun buildBenchmarkReportJson(
        snap: FrameLatencySnapshot,
        turnPercentiles: Triple<Double, Double, Double>,
        settings: ReaderSettings,
        webViewVersion: String,
        bookTitle: String
    ): String {
        val obj = JSONObject()
        obj.put("device", "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})")
        obj.put("appVersion", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        obj.put("webView", webViewVersion)
        obj.put("refreshRateHz", snap.activeRefreshRateHz)
        obj.put("paginationMode", settings.paginationMode.wireName)
        obj.put("transitionMode", settings.transitionMode.name)
        obj.put("fontId", settings.fontId)
        obj.put("fontSizePx", settings.fontSizePx)
        obj.put("book", bookTitle)
        obj.put("frameSamples", snap.sampleCount)
        obj.put("frameP50Ms", snap.p50FrameMs)
        obj.put("frameP90Ms", snap.p90FrameMs)
        obj.put("frameP99Ms", snap.p99FrameMs)
        obj.put("frameMaxMs", snap.maxFrameMs)
        obj.put("jankOver16Ms", snap.jankFramesOver16Ms)
        obj.put("jankOverActiveBudget", snap.jankFramesOverFrameBudget)
        obj.put("pageTurnP50Ms", turnPercentiles.first)
        obj.put("pageTurnP90Ms", turnPercentiles.second)
        obj.put("pageTurnP99Ms", turnPercentiles.third)
        obj.put("lastMeasureMs", snap.lastMeasureMs)
        obj.put("blockedRemoteRequests", snap.blockedRemoteCount)
        return obj.toString(2)
    }
}
