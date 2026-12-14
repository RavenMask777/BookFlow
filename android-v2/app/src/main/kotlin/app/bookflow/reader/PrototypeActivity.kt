package app.bookflow.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.FrameMetrics
import android.view.Window
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.common.FrameLatencySnapshot
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.epub.EpubTermExportEngine
import app.bookflow.core.epub.TermReplacementSpec
import app.bookflow.core.model.DurableAnchor
import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PageHint
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.ReaderSettings
import app.bookflow.reader.controller.PullDirection
import app.bookflow.reader.controller.PullStateUpdate
import app.bookflow.reader.controller.ReaderContainer
import app.bookflow.reader.controller.ReaderControllerListener
import app.bookflow.reader.controller.SystemBarPolicy
import app.bookflow.reader.controller.SystemBarsVisibility
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BUILT_IN_CORPUS
import app.bookflow.reader.data.BackgroundTexturePreset
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.CorpusDescriptor
import app.bookflow.reader.data.CustomFontRecord
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.HighlightStyle
import app.bookflow.reader.data.InBookSearchMatch
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.PreferredLookupApp
import app.bookflow.migration.LegacyBookFlowMigrator
import app.bookflow.migration.MigrationPhase
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.buildCustomFontsCss
import app.bookflow.reader.data.buildEngineTapZoneGrid
import app.bookflow.reader.data.computeOverallPercent
import app.bookflow.reader.data.inferFontMimeType
import app.bookflow.reader.data.isValidFontBinary
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import app.bookflow.reader.data.resolveStartupBookTarget
import app.bookflow.reader.style.BundledFontCatalog
import app.bookflow.reader.ui.AppThemeModal
import app.bookflow.reader.ui.BookInfoModal
import app.bookflow.reader.ui.BookshelfScreen
import app.bookflow.reader.ui.ColorSlotTarget
import app.bookflow.reader.ui.DictionaryLookupDialog
import app.bookflow.reader.ui.ErrorDetailDialog
import app.bookflow.reader.ui.FontLicensesDialog
import app.bookflow.reader.ui.FootnotePopupModal
import app.bookflow.reader.ui.GlossaryDrawer
import app.bookflow.reader.ui.HsvColorPickerDialog
import app.bookflow.reader.ui.ImageGalleryModal
import app.bookflow.reader.ui.NoteEditorDialog
import app.bookflow.reader.ui.QuoteShareModal
import app.bookflow.reader.ui.ReaderScreen
import app.bookflow.reader.ui.ReadingCalendarModal
import app.bookflow.reader.ui.RemoveBookConfirmDialog
import app.bookflow.reader.ui.SettingsTabId
import app.bookflow.reader.ui.TocAndBookmarksDrawer
import app.bookflow.reader.ui.resolveUiPalette
import app.bookflow.reader.webview.ReaderWebViewCallbacks
import app.bookflow.reader.webview.ReaderWebViewOwner
import app.bookflow.reader.webview.SelectionBounds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class NoteDraftState(
    val existingId: String? = null,
    val quoteExact: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val pageIndex: Int,
    val elementPath: String = "root",
    val initialColorHex: String,
    val initialStyle: HighlightStyle,
    val initialNote: String = ""
)

private data class FootnotePopupState(
    val href: String,
    val label: String,
    val bodyText: String
)

class PrototypeActivity : ComponentActivity() {

    private val dispatchers = AppDispatchers()
    private val perfRecorder = PerfRecorder()
    private lateinit var repository: LibraryRepository

    private var frameThread: HandlerThread? = null
    private var frameListener: Window.OnFrameMetricsAvailableListener? = null

    private var activeWebViewOwner: ReaderWebViewOwner? = null
    private var activeContainer: ReaderContainer? = null
    private var activeArchive: EpubArchiveSession? = null

    private var lastBarVisibility = SystemBarsVisibility(hideStatusBar = false, hideNavigationBar = false)
    private var lastLightStatusIcons = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureEdgeToEdgeWindow()
        repository = LibraryRepository(filesDir)

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                File(filesDir, "last_crash.txt").writeText(throwable.stackTraceToString().take(4000))
            }
            previousHandler?.uncaughtException(thread, throwable)
        }

        startFrameMetricsCollector()

        setContent {
            BookFlowAppRoot()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureEdgeToEdgeWindow()
            applySystemBars(lastBarVisibility, lastLightStatusIcons)
        }
    }

    private fun configureEdgeToEdgeWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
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

    private fun readBatteryPercent(): Int =
        runCatching {
            val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 100
        }.getOrDefault(100)

    private fun queryDisplayName(uri: Uri, fallback: String): String {
        runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { fallback } ?: fallback
    }

    private fun savePngOrImageBytes(fileName: String, mimeType: String, bytes: ByteArray): String {
        val cleanName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "bookflow_image.png" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cv = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, cleanName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BookFlow")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                cv.clear()
                cv.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(uri, cv, null, null)
                return "Pictures/BookFlow/$cleanName"
            }
        }
        val outDir = File(filesDir, "saved_media").apply { mkdirs() }
        val target = File(outDir, cleanName)
        FileOutputStream(target).use { it.write(bytes) }
        return target.absolutePath
    }

    private fun renderQuoteCardPngBytes(
        quote: String,
        bookTitle: String,
        author: String,
        chapterTitle: String,
        bgHex: String,
        textHex: String,
        accentHex: String
    ): ByteArray {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgColor = parseHexColorInt(bgHex, 0xFF10141E.toInt())
        val fgColor = parseHexColorInt(textHex, 0xFFE2E8F0.toInt())
        val accColor = parseHexColorInt(accentHex, 0xFF38BDF8.toInt())

        canvas.drawColor(bgColor)

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(88f, 110f, 180f, 120f, 5f, 5f, accentPaint)

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            textSize = 44f
        }
        val bodyWidth = width - 176
        val displayQuote = "\"${quote.trim().take(520)}\""
        val quoteLayout = StaticLayout.Builder.obtain(displayQuote, 0, displayQuote.length, quotePaint, bodyWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(14f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(88f, 180f)
        quoteLayout.draw(canvas)
        canvas.restore()

        val divY = (height - 230f).coerceAtLeast(220f + quoteLayout.height + 40f)
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accColor and 0x00FFFFFF) or 0x55000000
            strokeWidth = 2f
        }
        canvas.drawLine(88f, divY, (width - 88f), divY, divPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accColor
            textSize = 34f
            isFakeBoldText = true
        }
        canvas.drawText(bookTitle.take(42), 88f, divY + 58f, titlePaint)

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (fgColor and 0x00FFFFFF) or 0xAA000000.toInt()
            textSize = 27f
        }
        canvas.drawText("$author · $chapterTitle".take(54), 88f, divY + 104f, metaPaint)

        val out = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    private fun launchExternalDictionaryLookup(term: String, preferred: PreferredLookupApp): Boolean {
        val cleaned = term.trim()
        if (cleaned.isEmpty()) return false
        val pkg = preferred.packageName
        if (pkg != null) {
            val targeted = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, cleaned)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (targeted.resolveActivity(packageManager) != null) {
                runCatching { startActivity(targeted); return true }
            }
            val processText = Intent(Intent.ACTION_PROCESS_TEXT).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_PROCESS_TEXT, cleaned)
                putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (processText.resolveActivity(packageManager) != null) {
                runCatching { startActivity(processText); return true }
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, cleaned)
        }
        val chooser = Intent.createChooser(shareIntent, "Look up \"$cleaned\"")
        runCatching { startActivity(chooser); return true }
        return false
    }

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
        applySystemBars(lastBarVisibility, lastLightStatusIcons)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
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

    private fun applySystemBars(visibility: SystemBarsVisibility, lightStatusIcons: Boolean) {
        lastBarVisibility = visibility
        lastLightStatusIcons = lightStatusIcons
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visibility.hideStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
        if (visibility.hideNavigationBar) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
        controller.isAppearanceLightStatusBars = lightStatusIcons
        controller.isAppearanceLightNavigationBars = lightStatusIcons
    }

    @Composable
    private fun BookFlowAppRoot() {
        val scope = rememberCoroutineScope()
        val fontManifest = remember { BundledFontCatalog.loadManifestFromAssets(this@PrototypeActivity) }

        var prefs by remember { mutableStateOf(repository.loadPrefs()) }
        var books by remember { mutableStateOf(repository.loadBooks()) }
        var bookmarks by remember { mutableStateOf(repository.loadBookmarks()) }
        var annotations by remember { mutableStateOf(repository.loadAnnotations()) }
        var glossary by remember { mutableStateOf(repository.loadGlossary()) }
        var activeBook by remember { mutableStateOf<LocalBookRecord?>(null) }
        var detectedEpubCss by remember { mutableStateOf<DetectedEpubCss?>(null) }

        var isImporting by remember { mutableStateOf(false) }
        var styleVersion by remember { mutableIntStateOf(1) }
        var chromeVisible by remember { mutableStateOf(false) }
        var settingsSheetOpen by remember { mutableStateOf(false) }
        var settingsTab by remember { mutableStateOf(SettingsTabId.VISUAL) }
        var tocDrawerOpen by remember { mutableStateOf(false) }
        var tocDrawerTab by remember { mutableIntStateOf(0) }

        var showAppThemeModal by remember { mutableStateOf(false) }
        var showCalendarModal by remember { mutableStateOf(false) }
        var showFontLicenses by remember { mutableStateOf(false) }
        var infoModalBook by remember { mutableStateOf<LocalBookRecord?>(null) }
        var removeConfirmBook by remember { mutableStateOf<LocalBookRecord?>(null) }
        var fatalErrorText by remember { mutableStateOf<String?>(null) }
        var statusMessage by remember { mutableStateOf<String?>(null) }

        var activeColorPickerTarget by remember { mutableStateOf<ColorSlotTarget?>(null) }
        var noteDraftState by remember { mutableStateOf<NoteDraftState?>(null) }
        var showGlossaryDrawer by remember { mutableStateOf(false) }
        var glossaryPrefill by remember { mutableStateOf("") }
        var imageGalleryIndex by remember { mutableStateOf<Int?>(null) }
        var bookImagePaths by remember { mutableStateOf<List<String>>(emptyList()) }
        var pendingExportImage by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }
        var pendingModifiedEpubBook by remember { mutableStateOf<LocalBookRecord?>(null) }
        var quoteShareText by remember { mutableStateOf<String?>(null) }
        var activeFootnote by remember { mutableStateOf<FootnotePopupState?>(null) }
        var lookupTerm by remember { mutableStateOf<String?>(null) }

        var currentChapterIdx by remember { mutableIntStateOf(0) }
        var chapterCount by remember { mutableIntStateOf(1) }
        var currentPage by remember { mutableIntStateOf(0) }
        var totalPages by remember { mutableIntStateOf(1) }
        var lastAnchor by remember { mutableStateOf<DurableAnchor?>(null) }
        var pendingTargetPage by remember { mutableStateOf<Int?>(null) }
        var pendingFragment by remember { mutableStateOf<String?>(null) }
        var pendingEnterAnimForward by remember { mutableStateOf<Boolean?>(null) }

        var selectedText by remember { mutableStateOf("") }
        var selectionBounds by remember { mutableStateOf<SelectionBounds?>(null) }
        var pullState by remember { mutableStateOf(PullStateUpdate()) }
        var edgeHudText by remember { mutableStateOf<String?>(null) }
        var autoScrollEnabled by remember { mutableStateOf(false) }
        var autoScrollPaused by remember { mutableStateOf(false) }
        var batteryPercent by remember { mutableIntStateOf(readBatteryPercent()) }

        var searchMatches by remember { mutableStateOf<List<InBookSearchMatch>>(emptyList()) }
        var isSearching by remember { mutableStateOf(false) }

        var metricsSnap by remember { mutableStateOf(perfRecorder.snapshot()) }
        var webViewInfo by remember { mutableStateOf("WebView") }
        var isBenchmarkRunning by remember { mutableStateOf(false) }

        val uiPalette = remember(prefs.uiTheme) { resolveUiPalette(prefs.uiTheme) }
        val customFontsCss = remember(prefs.customFonts) { buildCustomFontsCss(prefs.customFonts) }

        val uiRefs = remember {
            object {
                var container: ReaderContainer? = null
                var owner: ReaderWebViewOwner? = null
                var openBookJob: Job? = null
                var benchJob: Job? = null
                var styleDebounceJob: Job? = null
                var searchJob: Job? = null
                var lastSeenPerfRevision: Long = -1L
            }
        }

        val inReader = activeBook != null
        val overlayOpen = chromeVisible ||
            settingsSheetOpen ||
            tocDrawerOpen ||
            showGlossaryDrawer ||
            imageGalleryIndex != null ||
            quoteShareText != null ||
            noteDraftState != null ||
            activeFootnote != null ||
            lookupTerm != null ||
            activeColorPickerTarget != null ||
            infoModalBook != null ||
            removeConfirmBook != null ||
            showFontLicenses ||
            showAppThemeModal ||
            showCalendarModal ||
            fatalErrorText != null

        // Sync dynamic System Bar visibility (Notification Panel + Android Bottom Navigation)
        LaunchedEffect(
            inReader,
            overlayOpen,
            prefs.hideNotificationPanel,
            uiPalette.isLight,
            prefs.themePresetId,
            prefs.customBgHex,
            prefs.uiTheme.colors.background
        ) {
            val lightIcons = when {
                !inReader -> uiPalette.isLight
                overlayOpen -> uiPalette.isLight
                else -> !prefs.isDarkReaderTheme()
            }
            val barVis = SystemBarPolicy.computeVisibility(
                inReader = inReader,
                overlayOpen = overlayOpen,
                hideNotificationPanel = prefs.hideNotificationPanel
            )
            applySystemBars(barVis, lightIcons)
        }

        // Poll Battery % periodically inside Reader
        LaunchedEffect(inReader) {
            if (!inReader) return@LaunchedEffect
            while (true) {
                batteryPercent = readBatteryPercent()
                delay(60_000L)
            }
        }

        // Auto-clear brief toast & HUD messages
        LaunchedEffect(statusMessage) {
            if (statusMessage != null) {
                delay(2800L)
                statusMessage = null
            }
        }
        LaunchedEffect(edgeHudText) {
            if (edgeHudText != null) {
                delay(1200L)
                edgeHudText = null
            }
        }

        fun buildEngineSettingsForChapter(
            p: AppReaderPrefs,
            bookId: String?,
            chapterIndex: Int
        ): ReaderSettings {
            val annArr = JSONArray()
            if (bookId != null) {
                annotations
                    .filter { it.bookId == bookId && it.chapterIndex == chapterIndex }
                    .forEach { annArr.put(it.toRuntimeJson()) }
            }
            val glossArr = JSONArray()
            glossary
                .filter { it.enabled && (it.bookId == null || it.bookId == bookId) }
                .forEach { rule ->
                    glossArr.put(
                        JSONObject()
                            .put("id", rule.id)
                            .put("originalTerm", rule.originalTerm)
                            .put("replacementTerm", rule.replacementTerm)
                            .put("caseSensitive", rule.caseSensitive)
                            .put("wholeWord", rule.wholeWord)
                            .put("enabled", rule.enabled)
                    )
                }
            return p.toEngineSettings(
                customFontsCss = buildCustomFontsCss(p.customFonts),
                annotationsJson = annArr.toString(),
                glossaryJson = glossArr.toString(),
                systemFontScale = resources.configuration.fontScale
            )
        }

        fun applyWindowBrightness(fraction: Float) {
            val lp = window.attributes
            lp.screenBrightness = if (fraction < 0f) -1f else fraction.coerceIn(0.02f, 1.0f)
            window.attributes = lp
        }

        fun persistPrefs(next: AppReaderPrefs) {
            prefs = next
            uiRefs.container?.updateTapGrid(buildEngineTapZoneGrid(next.tapZonesForMode(next.paginationMode)))
            scope.launch(dispatchers.io) {
                repository.savePrefs(next)
            }
        }

        fun updateAndApplyPrefs(
            next: AppReaderPrefs,
            preserveAnchor: Boolean = true,
            debounceMs: Long = 0L
        ) {
            persistPrefs(next)
            val book = activeBook ?: return
            styleVersion += 1
            val ver = styleVersion
            val engineSettings = buildEngineSettingsForChapter(next, book.id, currentChapterIdx)
            val targetPage = if (!preserveAnchor) currentPage else null
            uiRefs.styleDebounceJob?.cancel()
            if (debounceMs <= 0L) {
                uiRefs.owner?.applyStyle(engineSettings, ver, targetPage, scrollToEnd = false)
            } else {
                uiRefs.styleDebounceJob = scope.launch {
                    delay(debounceMs)
                    uiRefs.owner?.applyStyle(engineSettings, ver, targetPage, scrollToEnd = false)
                }
            }
        }

        fun reapplyCurrentChapterDecorations() {
            val book = activeBook ?: return
            styleVersion += 1
            val engineSettings = buildEngineSettingsForChapter(prefs, book.id, currentChapterIdx)
            uiRefs.owner?.applyStyle(engineSettings, styleVersion, currentPage, scrollToEnd = false)
        }

        fun syncActiveBookProgress(persistToDisk: Boolean = false) {
            val cur = activeBook ?: return
            val pct = computeOverallPercent(currentChapterIdx, chapterCount, currentPage, totalPages)
            val updated = cur.copy(
                lastChapterIndex = currentChapterIdx,
                lastPageIndex = currentPage,
                lastTotalPagesInChapter = totalPages,
                overallPercent = pct,
                lastReadAtMs = System.currentTimeMillis()
            )
            activeBook = updated
            val nextList = books.map { if (it.id == updated.id) updated else it }
            books = nextList
            if (persistToDisk) {
                scope.launch(dispatchers.io) { repository.saveBooks(nextList) }
            }
        }

        fun navigateChapter(
            idx: Int,
            startAtLastPage: Boolean = false,
            fragment: String? = null,
            explicitTargetPage: Int? = null,
            playEnterAnim: Boolean = true,
            forwardEnter: Boolean = !startAtLastPage
        ) {
            val archive = activeArchive ?: return
            val clamped = idx.coerceIn(0, (archive.manifest.spine.size - 1).coerceAtLeast(0))
            currentChapterIdx = clamped
            detectedEpubCss = null
            lastAnchor = null
            selectedText = ""
            selectionBounds = null
            pullState = PullStateUpdate()
            pendingFragment = fragment?.ifBlank { null }
            pendingTargetPage = explicitTargetPage ?: if (startAtLastPage) Int.MAX_VALUE else 0
            pendingEnterAnimForward = if (playEnterAnim) forwardEnter else null
            uiRefs.owner?.loadChapter(clamped)
            syncActiveBookProgress(persistToDisk = true)
        }

        fun turnPage(forward: Boolean) {
            val owner = uiRefs.owner ?: return
            val container = uiRefs.container ?: return
            val mode = prefs.paginationMode

            if (mode == PaginationMode.VERTICAL_SCROLL) {
                val wv = owner.webView ?: return
                val dir = if (forward) 1 else -1
                if (wv.canScrollVertically(dir)) {
                    val dy = (wv.height * 0.85f).toInt() * dir
                    wv.scrollBy(0, dy)
                    perfRecorder.markPageTurnVisible()
                } else if (forward && currentChapterIdx + 1 < chapterCount) {
                    navigateChapter(currentChapterIdx + 1, startAtLastPage = false, playEnterAnim = true, forwardEnter = true)
                } else if (!forward && currentChapterIdx > 0) {
                    navigateChapter(currentChapterIdx - 1, startAtLastPage = true, playEnterAnim = true, forwardEnter = false)
                }
                return
            }

            if (forward) {
                if (currentPage + 1 < totalPages) {
                    val target = currentPage + 1
                    currentPage = target
                    container.animatePageTurn(prefs.transitionMode, forward = true) {
                        when (mode) {
                            PaginationMode.PROTO_A_NATIVE_SCROLL ->
                                owner.scrollToPageNative(target, container.width)
                            PaginationMode.PROTO_A_JS_SCROLL,
                            PaginationMode.PROTO_B_CONTROLLED_LAYOUT ->
                                owner.goToPageJs(target)
                            PaginationMode.VERTICAL_SCROLL -> Unit
                        }
                    }
                    syncActiveBookProgress(persistToDisk = false)
                } else if (currentChapterIdx + 1 < chapterCount) {
                    navigateChapter(currentChapterIdx + 1, startAtLastPage = false, playEnterAnim = true, forwardEnter = true)
                }
            } else {
                if (currentPage > 0) {
                    val target = currentPage - 1
                    currentPage = target
                    container.animatePageTurn(prefs.transitionMode, forward = false) {
                        when (mode) {
                            PaginationMode.PROTO_A_NATIVE_SCROLL ->
                                owner.scrollToPageNative(target, container.width)
                            PaginationMode.PROTO_A_JS_SCROLL,
                            PaginationMode.PROTO_B_CONTROLLED_LAYOUT ->
                                owner.goToPageJs(target)
                            PaginationMode.VERTICAL_SCROLL -> Unit
                        }
                    }
                    syncActiveBookProgress(persistToDisk = false)
                } else if (currentChapterIdx > 0) {
                    navigateChapter(currentChapterIdx - 1, startAtLastPage = true, playEnterAnim = true, forwardEnter = false)
                }
            }
        }

        // Auto-Scroll loop inside Reader
        LaunchedEffect(autoScrollEnabled, autoScrollPaused, overlayOpen, prefs.autoScrollSpeed, prefs.paginationMode, activeBook?.id) {
            if (!inReader || !autoScrollEnabled || autoScrollPaused || overlayOpen) return@LaunchedEffect
            if (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) {
                var accum = 0f
                val density = resources.displayMetrics.density
                while (true) {
                    delay(16L)
                    val wv = uiRefs.owner?.webView ?: continue
                    if (wv.canScrollVertically(1)) {
                        accum += (0.55f + prefs.autoScrollSpeed * 0.42f) * density
                        val px = accum.toInt()
                        if (px >= 1) {
                            accum -= px
                            wv.scrollBy(0, px)
                        }
                    } else if (currentChapterIdx + 1 < chapterCount) {
                        delay(700L)
                        navigateChapter(currentChapterIdx + 1, startAtLastPage = false, playEnterAnim = true, forwardEnter = true)
                        delay(600L)
                    } else {
                        autoScrollEnabled = false
                        statusMessage = "Reached end of book"
                        break
                    }
                }
            } else {
                val intervalMs = (13_000L - prefs.autoScrollSpeed * 1_050L).coerceAtLeast(2_200L)
                while (true) {
                    delay(intervalMs)
                    if (currentPage + 1 < totalPages || currentChapterIdx + 1 < chapterCount) {
                        turnPage(forward = true)
                    } else {
                        autoScrollEnabled = false
                        statusMessage = "Reached end of book"
                        break
                    }
                }
            }
        }

        fun toggleBookmarkAtCurrentPosition() {
            val book = activeBook ?: return
            val existing = bookmarks.firstOrNull {
                it.bookId == book.id && it.chapterIndex == currentChapterIdx && it.pageIndex == currentPage
            }
            val nextList = if (existing != null) {
                statusMessage = "Bookmark removed"
                bookmarks.filterNot { it.id == existing.id }
            } else {
                val chTitle = activeArchive?.manifest?.spine?.getOrNull(currentChapterIdx)?.title
                    ?: "Chapter ${currentChapterIdx + 1}"
                val snippet = lastAnchor?.quoteExact?.take(100).orEmpty()
                statusMessage = "Bookmarked $chTitle · Page ${currentPage + 1}"
                listOf(
                    BookmarkRecord(
                        id = "${book.id}-${System.currentTimeMillis()}",
                        bookId = book.id,
                        chapterIndex = currentChapterIdx,
                        chapterTitle = chTitle,
                        pageIndex = currentPage,
                        snippet = snippet,
                        createdAtMs = System.currentTimeMillis()
                    )
                ) + bookmarks
            }
            bookmarks = nextList
            scope.launch(dispatchers.io) { repository.saveBookmarks(nextList) }
        }

        fun openBookRecord(record: LocalBookRecord, isStartupAutoResume: Boolean = false) {
            uiRefs.benchJob?.cancel()
            isBenchmarkRunning = false
            autoScrollEnabled = false
            autoScrollPaused = false
            uiRefs.openBookJob?.cancel()
            uiRefs.openBookJob = scope.launch {
                runCatching {
                    withContext(dispatchers.io) {
                        runCatching { File(filesDir, "pending_open_book_id.txt").writeText(record.id) }
                    }
                    val file = File(record.filePath)
                    if (!file.isFile) error("EPUB file not found on device.")
                    val loaded = withContext(dispatchers.io) {
                        EpubStreamingParser.openSession(
                            epubFile = file,
                            bookId = record.id,
                            sourceUri = record.sourceUri
                        )
                    }
                    val updatedRecord = record.copy(
                        title = loaded.manifest.title,
                        author = loaded.manifest.author,
                        description = loaded.manifest.description,
                        language = loaded.manifest.language,
                        chapterCount = loaded.manifest.spine.size.coerceAtLeast(1),
                        lastReadAtMs = System.currentTimeMillis()
                    )
                    activeBook = updatedRecord
                    detectedEpubCss = null
                    chromeVisible = false
                    settingsSheetOpen = false
                    tocDrawerOpen = false
                    showGlossaryDrawer = false
                    imageGalleryIndex = null
                    quoteShareText = null
                    noteDraftState = null
                    selectedText = ""
                    selectionBounds = null
                    pullState = PullStateUpdate()
                    searchMatches = emptyList()

                    val nextBooks = (listOf(updatedRecord) + books.filterNot { it.id == updatedRecord.id })
                    books = nextBooks
                    withContext(dispatchers.io) { repository.saveBooks(nextBooks) }

                    chapterCount = loaded.manifest.spine.size.coerceAtLeast(1)
                    val targetCh = updatedRecord.lastChapterIndex.coerceIn(0, chapterCount - 1)
                    currentChapterIdx = targetCh
                    currentPage = updatedRecord.lastPageIndex.coerceAtLeast(0)
                    totalPages = updatedRecord.lastTotalPagesInChapter.coerceAtLeast(1)
                    lastAnchor = null
                    pendingFragment = null
                    pendingEnterAnimForward = null
                    pendingTargetPage = updatedRecord.lastPageIndex.coerceAtLeast(0)
                    perfRecorder.reset()

                    var waitCycles = 0
                    while (uiRefs.owner == null && waitCycles < 120) {
                        delay(16L)
                        waitCycles++
                    }
                    val previousArchive = activeArchive
                    val owner = uiRefs.owner
                    owner?.bindArchiveSession(loaded)
                    activeArchive = loaded
                    previousArchive?.close()
                    owner?.loadChapter(targetCh)

                    // Enumerate all embedded image paths lazily (no artificial count or 3MB cap)
                    bookImagePaths = loaded.listImagePaths()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    runCatching { File(filesDir, "pending_open_book_id.txt").delete() }
                    if (isStartupAutoResume) {
                        activeBook = null
                        statusMessage = "Saved book unavailable — opened Bookshelf"
                    } else {
                        fatalErrorText = err.stackTraceToString().take(2000)
                    }
                }
            }
        }

        fun closeReaderToBookshelf() {
            uiRefs.benchJob?.cancel()
            isBenchmarkRunning = false
            autoScrollEnabled = false
            autoScrollPaused = false
            runCatching { File(filesDir, "pending_open_book_id.txt").delete() }
            syncActiveBookProgress(persistToDisk = true)
            chromeVisible = false
            settingsSheetOpen = false
            tocDrawerOpen = false
            showGlossaryDrawer = false
            imageGalleryIndex = null
            quoteShareText = null
            noteDraftState = null
            activeFootnote = null
            lookupTerm = null
            selectedText = ""
            selectionBounds = null
            pullState = PullStateUpdate()
            bookImagePaths = emptyList()
            searchMatches = emptyList()
            applyWindowBrightness(-1f)
            activeBook = null
            detectedEpubCss = null
            uiRefs.owner = null
            uiRefs.container = null
            activeWebViewOwner?.destroy()
            activeWebViewOwner = null
            activeContainer = null
            activeArchive?.close()
            activeArchive = null
        }

        suspend fun copyCorpusToRecord(desc: CorpusDescriptor): LocalBookRecord = withContext(dispatchers.io) {
            val target = File(repository.corpusDir, desc.assetName)
            if (!target.isFile || target.length() == 0L) {
                val tmp = File(repository.corpusDir, "${desc.assetName}.tmp")
                assets.open("corpus/${desc.assetName}").use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
            }
            val session = EpubStreamingParser.openSession(
                epubFile = target,
                bookId = desc.id,
                sourceUri = "asset://corpus/${desc.assetName}"
            )
            val coverPath = repository.extractCoverIfPresent(session, desc.id)
            val rec = LocalBookRecord(
                id = desc.id,
                title = session.manifest.title,
                author = session.manifest.author,
                description = session.manifest.description,
                language = session.manifest.language,
                filePath = target.absolutePath,
                coverPath = coverPath,
                sourceUri = "asset://corpus/${desc.assetName}",
                corpusAssetName = desc.assetName,
                isBuiltInCorpus = true,
                chapterCount = session.manifest.spine.size.coerceAtLeast(1),
                fileSizeBytes = target.length(),
                addedAtMs = System.currentTimeMillis(),
                lastReadAtMs = 0L
            )
            session.close()
            rec
        }

        fun openBuiltInCorpus(desc: CorpusDescriptor) {
            scope.launch {
                isImporting = true
                runCatching {
                    val existing = books.firstOrNull { it.id == desc.id }
                    val record = existing ?: copyCorpusToRecord(desc)
                    if (existing == null) {
                        val nextBooks = listOf(record) + books
                        books = nextBooks
                        withContext(dispatchers.io) { repository.saveBooks(nextBooks) }
                    }
                    openBookRecord(record)
                }.onFailure { err ->
                    fatalErrorText = err.stackTraceToString().take(2000)
                }
                isImporting = false
            }
        }

        fun loadAllBuiltInCorpus() {
            scope.launch {
                isImporting = true
                runCatching {
                    val added = mutableListOf<LocalBookRecord>()
                    for (desc in BUILT_IN_CORPUS) {
                        if (books.none { it.id == desc.id }) {
                            added.add(copyCorpusToRecord(desc))
                        }
                    }
                    if (added.isNotEmpty()) {
                        val nextBooks = added + books
                        books = nextBooks
                        withContext(dispatchers.io) { repository.saveBooks(nextBooks) }
                        Toast.makeText(this@PrototypeActivity, "Loaded ${added.size} built-in test books", Toast.LENGTH_SHORT).show()
                    }
                }.onFailure { err ->
                    fatalErrorText = err.stackTraceToString().take(2000)
                }
                isImporting = false
            }
        }

        val epubImportLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                isImporting = true
                runCatching {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val importedRecord = withContext(dispatchers.io) {
                        val tmp = File(repository.booksDir, "import-${System.currentTimeMillis()}.epub.tmp")
                        contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(tmp).use { output -> input.copyTo(output) }
                        } ?: error("Cannot read selected EPUB file")

                        val probe = EpubStreamingParser.openSession(
                            epubFile = tmp,
                            bookId = "probe",
                            sourceUri = uri.toString()
                        )
                        val bookId = "book-${probe.manifest.fileSha256.take(16)}"
                        val finalFile = File(repository.booksDir, "$bookId.epub")
                        if (!finalFile.exists() || finalFile.length() == 0L) {
                            if (finalFile.exists()) finalFile.delete()
                            if (!tmp.renameTo(finalFile)) {
                                tmp.copyTo(finalFile, overwrite = true)
                                tmp.delete()
                            }
                        } else {
                            tmp.delete()
                        }
                        val coverPath = repository.extractCoverIfPresent(probe, bookId)
                        val prev = books.firstOrNull { it.id == bookId }
                        val record = (prev ?: LocalBookRecord(
                            id = bookId,
                            title = probe.manifest.title,
                            author = probe.manifest.author,
                            description = probe.manifest.description,
                            language = probe.manifest.language,
                            filePath = finalFile.absolutePath,
                            coverPath = coverPath,
                            sourceUri = uri.toString(),
                            chapterCount = probe.manifest.spine.size.coerceAtLeast(1),
                            fileSizeBytes = finalFile.length(),
                            addedAtMs = System.currentTimeMillis()
                        )).copy(
                            title = probe.manifest.title,
                            author = probe.manifest.author,
                            description = probe.manifest.description,
                            filePath = finalFile.absolutePath,
                            coverPath = coverPath ?: prev?.coverPath
                        )
                        probe.close()
                        record
                    }
                    val nextBooks = listOf(importedRecord) + books.filterNot { it.id == importedRecord.id }
                    books = nextBooks
                    withContext(dispatchers.io) { repository.saveBooks(nextBooks) }
                    openBookRecord(importedRecord)
                }.onFailure { err ->
                    fatalErrorText = err.stackTraceToString().take(2000)
                }
                isImporting = false
            }
        }

        val customFontLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    val fileName = queryDisplayName(uri, "CustomFont.ttf")
                    val bytes = withContext(dispatchers.io) {
                        contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("Unable to read font file")
                    }
                    if (!isValidFontBinary(bytes)) {
                        statusMessage = "Unsupported font format (select .ttf, .otf, .woff, or .woff2)"
                        return@runCatching
                    }
                    val savedFile = withContext(dispatchers.io) {
                        repository.saveCustomFontFile(fileName, bytes)
                    }
                    val mime = inferFontMimeType(fileName, bytes)
                    val cleanLabel = fileName.substringBeforeLast('.')
                        .replace(Regex("[_-]+"), " ")
                        .trim()
                        .ifBlank { "Custom Font" }
                        .take(36)
                    val fontId = "cfont-${System.currentTimeMillis()}"
                    val newRecord = CustomFontRecord(
                        id = fontId,
                        name = cleanLabel,
                        fileName = fileName,
                        localPath = savedFile.absolutePath,
                        mimeType = mime,
                        addedAtMs = System.currentTimeMillis()
                    )
                    updateAndApplyPrefs(
                        prefs.copy(
                            customFonts = prefs.customFonts + newRecord,
                            fontId = fontId,
                            usePublisherStyles = false,
                            followEpubCss = false
                        ),
                        preserveAnchor = true,
                        debounceMs = 0L
                    )
                    statusMessage = "Imported font: $cleanLabel"
                }.onFailure { err ->
                    statusMessage = "Font import failed: ${err.message}"
                }
            }
        }

        val customTextureLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    val fileName = queryDisplayName(uri, "texture.jpg")
                    val bytes = withContext(dispatchers.io) {
                        contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("Unable to read image")
                    }
                    val savedFile = withContext(dispatchers.io) {
                        repository.saveCustomTextureFile(fileName, bytes)
                    }
                    persistPrefs(
                        prefs.copy(
                            backgroundTexture = BackgroundTexturePreset.CUSTOM,
                            customTextureImagePath = savedFile.absolutePath
                        )
                    )
                    statusMessage = "Custom texture applied"
                }.onFailure { err ->
                    statusMessage = "Texture import failed: ${err.message}"
                }
            }
        }

        val exportBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    val json = withContext(dispatchers.io) {
                        repository.exportBackupJson(books, bookmarks, prefs, annotations, glossary)
                    }
                    withContext(dispatchers.io) {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to write backup file")
                    }
                    Toast.makeText(this@PrototypeActivity, "Backup exported", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    fatalErrorText = err.stackTraceToString().take(1800)
                }
            }
        }

        val importBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    val raw = withContext(dispatchers.io) {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Unable to read backup file")
                    }
                    val imported = withContext(dispatchers.io) {
                        repository.importFullBackupJson(raw, books, bookmarks, annotations, glossary)
                    }
                    books = imported.books
                    bookmarks = imported.bookmarks
                    annotations = imported.annotations
                    glossary = imported.glossary
                    if (imported.prefs != null) {
                        persistPrefs(imported.prefs)
                    }
                    withContext(dispatchers.io) {
                        repository.saveBooks(imported.books)
                        repository.saveBookmarks(imported.bookmarks)
                        repository.saveAnnotations(imported.annotations)
                        repository.saveGlossary(imported.glossary)
                    }
                    Toast.makeText(this@PrototypeActivity, "Backup restored cleanly", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    fatalErrorText = err.stackTraceToString().take(1800)
                }
            }
        }

        val saveGalleryImageLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("*/*")
        ) { uri: Uri? ->
            val pending = pendingExportImage
            pendingExportImage = null
            if (uri == null || pending == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    withContext(dispatchers.io) {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(pending.second)
                        } ?: error("Unable to write image file")
                    }
                    statusMessage = "Saved ${pending.first}"
                }.onFailure { err ->
                    statusMessage = "Save failed: ${err.message}"
                }
            }
        }

        val exportAllImagesZipLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/zip")
        ) { uri: Uri? ->
            val archive = activeArchive
            val paths = bookImagePaths
            if (uri == null || archive == null || paths.isEmpty()) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    val count = withContext(dispatchers.io) {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            EpubTermExportEngine.exportArchiveImagesAsZip(archive, paths, out)
                        } ?: error("Unable to create ZIP archive")
                    }
                    statusMessage = "Exported $count images to ZIP"
                }.onFailure { err ->
                    statusMessage = "ZIP export failed: ${err.message}"
                }
            }
        }

        val exportModifiedEpubLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/epub+zip")
        ) { uri: Uri? ->
            val targetBook = pendingModifiedEpubBook ?: activeBook
            pendingModifiedEpubBook = null
            if (uri == null || targetBook == null) return@rememberLauncherForActivityResult
            val activeSpecs = glossary
                .filter { it.enabled && (it.bookId == null || it.bookId == targetBook.id) }
                .map {
                    TermReplacementSpec(
                        originalTerm = it.originalTerm,
                        replacementTerm = it.replacementTerm,
                        caseSensitive = it.caseSensitive,
                        wholeWord = it.wholeWord,
                        enabled = it.enabled
                    )
                }
            scope.launch {
                runCatching {
                    val res = withContext(dispatchers.io) {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            EpubTermExportEngine.exportModifiedEpub(
                                sourceEpub = File(targetBook.filePath),
                                outputStream = out,
                                rules = activeSpecs
                            )
                        } ?: error("Unable to open destination EPUB stream")
                    }
                    statusMessage = "Exported EPUB copy (${res.totalReplacements} replacements in ${res.modifiedEntryCount} chapters)"
                }.onFailure { err ->
                    fatalErrorText = err.stackTraceToString().take(1800)
                }
            }
        }

        fun shareBytesViaFileProvider(fileName: String, mimeType: String, bytes: ByteArray, chooserTitle: String) {
            scope.launch {
                runCatching {
                    val uri = withContext(dispatchers.io) {
                        val safe = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "asset.bin" }
                        val dir = File(cacheDir, "shared_assets").apply { mkdirs() }
                        val target = File(dir, safe)
                        FileOutputStream(target).use { it.write(bytes) }
                        FileProvider.getUriForFile(this@PrototypeActivity, "${packageName}.fileprovider", target)
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(intent, chooserTitle))
                }.onFailure { err ->
                    statusMessage = "Share failed: ${err.message}"
                }
            }
        }

        fun runInBookSearch(query: String) {
            val archive = activeArchive ?: return
            val bookId = activeBook?.id
            val activeSpecs = glossary
                .filter { it.enabled && (it.bookId == null || it.bookId == bookId) }
                .map {
                    TermReplacementSpec(
                        originalTerm = it.originalTerm,
                        replacementTerm = it.replacementTerm,
                        caseSensitive = it.caseSensitive,
                        wholeWord = it.wholeWord,
                        enabled = it.enabled
                    )
                }
            uiRefs.searchJob?.cancel()
            uiRefs.searchJob = scope.launch {
                isSearching = true
                val matches = withContext(dispatchers.io) {
                    val tagStripper = Regex("<[^>]+>")
                    val wsCollapse = Regex("\\s+")
                    val qLower = query.lowercase()
                    val found = mutableListOf<InBookSearchMatch>()
                    for (item in archive.manifest.spine) {
                        val rawBytes = archive.readEntryBytes(item.href) ?: continue
                        val rawPlain = String(rawBytes, Charsets.UTF_8)
                            .replace(tagStripper, " ")
                            .replace(wsCollapse, " ")
                            .trim()
                        val plain = if (activeSpecs.isEmpty()) {
                            rawPlain
                        } else {
                            EpubTermExportEngine.splitAndReplacePlainText(rawPlain, activeSpecs).first
                        }
                        val plainLower = plain.lowercase()
                        val idx = plainLower.indexOf(qLower)
                        if (idx >= 0) {
                            var count = 0
                            var scan = idx
                            while (scan >= 0) {
                                count++
                                scan = plainLower.indexOf(qLower, scan + qLower.length.coerceAtLeast(1))
                            }
                            val start = (idx - 36).coerceAtLeast(0)
                            val end = (idx + query.length + 72).coerceAtMost(plain.length)
                            val snippet = (if (start > 0) "…" else "") +
                                plain.substring(start, end) +
                                (if (end < plain.length) "…" else "")
                            found.add(
                                InBookSearchMatch(
                                    chapterIndex = item.index,
                                    chapterTitle = item.title,
                                    fragmentId = null,
                                    snippet = snippet,
                                    matchCount = count
                                )
                            )
                            if (found.size >= 40) break
                        }
                    }
                    found
                }
                searchMatches = matches
                isSearching = false
            }
        }

        LaunchedEffect(Unit) {
            val crashFile = File(filesDir, "last_crash.txt")
            if (crashFile.exists()) {
                fatalErrorText = runCatching { crashFile.readText() }.getOrNull()
                runCatching { crashFile.delete() }
            }
            val pendingFile = File(filesDir, "pending_open_book_id.txt")
            val crashedBookId = if (pendingFile.isFile) {
                runCatching { pendingFile.readText().trim().takeIf { it.isNotEmpty() } }.getOrNull().also {
                    runCatching { pendingFile.delete() }
                }
            } else null

            // Run idempotent, read-only v1.6.0 IndexedDB migration if not yet committed
            val migrator = LegacyBookFlowMigrator(this@PrototypeActivity, filesDir)
            val migrationState = runCatching { migrator.runIfNeeded() }.getOrNull()
            if (migrationState?.phase == MigrationPhase.COMMITTED) {
                val (p, b, bm, ann, gl) = withContext(dispatchers.io) {
                    listOf(
                        repository.loadPrefs(),
                        repository.loadBooks(),
                        repository.loadBookmarks(),
                        repository.loadAnnotations(),
                        repository.loadGlossary()
                    )
                }
                @Suppress("UNCHECKED_CAST")
                prefs = p as AppReaderPrefs
                @Suppress("UNCHECKED_CAST")
                books = b as List<LocalBookRecord>
                @Suppress("UNCHECKED_CAST")
                bookmarks = bm as List<BookmarkRecord>
                @Suppress("UNCHECKED_CAST")
                annotations = ann as List<AnnotationRecord>
                @Suppress("UNCHECKED_CAST")
                glossary = gl as List<GlossaryRuleRecord>
            }

            // Reopen last read book via v1.6.0 resolveStartupBookTarget parity (graceful fallback to Bookshelf)
            val currentBooks = withContext(dispatchers.io) { repository.loadBooks() }
            if (currentBooks.isNotEmpty()) {
                books = currentBooks
                val target = resolveStartupBookTarget(
                    books = currentBooks,
                    explicitBookId = intent?.getStringExtra("openBookId"),
                    openLibraryOnly = intent?.getBooleanExtra("openLibraryOnly", false) == true,
                    skipBookId = crashedBookId,
                    isBookReadable = { File(it.filePath).isFile }
                )
                if (target != null && activeBook == null) {
                    openBookRecord(target, isStartupAutoResume = true)
                }
            }
        }

        LaunchedEffect(activeBook?.id) {
            val currentId = activeBook?.id ?: return@LaunchedEffect
            var ticks = 0
            while (activeBook?.id == currentId) {
                delay(5_000L)
                val todayKey = LocalDate.now().toString()
                val cur = activeBook ?: break
                val nextDaily = cur.dailySeconds.toMutableMap()
                nextDaily[todayKey] = (nextDaily[todayKey] ?: 0L) + 5L
                val updated = cur.copy(
                    readingSeconds = cur.readingSeconds + 5L,
                    dailySeconds = nextDaily
                )
                activeBook = updated
                val nextList = books.map { if (it.id == updated.id) updated else it }
                books = nextList
                ticks++
                if (ticks % 3 == 0) {
                    withContext(dispatchers.io) { repository.saveBooks(nextList) }
                }
            }
        }

        DisposableEffect(inReader, prefs.developerBenchmarkMode) {
            val job = if (inReader && prefs.developerBenchmarkMode) {
                scope.launch {
                    while (true) {
                        perfRecorder.updateRefreshRate(currentDisplayRefreshHz())
                        val rev = perfRecorder.revision
                        if (rev != uiRefs.lastSeenPerfRevision) {
                            uiRefs.lastSeenPerfRevision = rev
                            metricsSnap = perfRecorder.snapshot()
                        }
                        delay(250L)
                    }
                }
            } else null

            onDispose {
                job?.cancel()
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                uiRefs.benchJob?.cancel()
                uiRefs.openBookJob?.cancel()
                uiRefs.styleDebounceJob?.cancel()
                uiRefs.searchJob?.cancel()
            }
        }

        BackHandler(
            enabled = overlayOpen || activeBook != null
        ) {
            when {
                fatalErrorText != null -> fatalErrorText = null
                activeColorPickerTarget != null -> activeColorPickerTarget = null
                activeFootnote != null -> activeFootnote = null
                lookupTerm != null -> lookupTerm = null
                noteDraftState != null -> noteDraftState = null
                quoteShareText != null -> quoteShareText = null
                imageGalleryIndex != null -> imageGalleryIndex = null
                showGlossaryDrawer -> showGlossaryDrawer = false
                removeConfirmBook != null -> removeConfirmBook = null
                infoModalBook != null -> infoModalBook = null
                showFontLicenses -> showFontLicenses = false
                showAppThemeModal -> showAppThemeModal = false
                showCalendarModal -> showCalendarModal = false
                tocDrawerOpen -> tocDrawerOpen = false
                settingsSheetOpen -> settingsSheetOpen = false
                chromeVisible -> chromeVisible = false
                activeBook != null -> closeReaderToBookshelf()
            }
        }

        MaterialTheme(colorScheme = if (uiPalette.isLight) lightColorScheme() else darkColorScheme()) {
            Box(modifier = Modifier.fillMaxSize()) {
                val bookOpen = activeBook
                if (bookOpen == null) {
                    BookshelfScreen(
                        books = books,
                        prefs = prefs,
                        palette = uiPalette,
                        isImporting = isImporting,
                        onOpenBook = { openBookRecord(it) },
                        onOpenCorpus = { openBuiltInCorpus(it) },
                        onLoadAllCorpus = { loadAllBuiltInCorpus() },
                        onImportEpubClick = {
                            epubImportLauncher.launch(arrayOf("application/epub+zip", "*/*"))
                        },
                        onExportBackupClick = {
                            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            exportBackupLauncher.launch("bookflow-backup-$dateStamp.json")
                        },
                        onImportBackupClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onToggleFavorite = { target ->
                            val nextBooks = books.map {
                                if (it.id == target.id) it.copy(isFavorite = !it.isFavorite) else it
                            }
                            books = nextBooks
                            scope.launch(dispatchers.io) { repository.saveBooks(nextBooks) }
                        },
                        onOpenBookInfo = { infoModalBook = it },
                        onRequestRemoveBook = { removeConfirmBook = it },
                        onOpenCalendar = { showCalendarModal = true },
                        onOpenAppTheme = { showAppThemeModal = true },
                        onOpenFontLicenses = { showFontLicenses = true },
                        onToggleDeveloperHud = { enabled ->
                            persistPrefs(prefs.copy(developerBenchmarkMode = enabled))
                        },
                        onChangeShelfFilter = { nextFilter ->
                            persistPrefs(prefs.copy(shelfFilter = nextFilter))
                        },
                        onChangeShelfViewMode = { grid ->
                            persistPrefs(prefs.copy(shelfIsGridView = grid))
                        },
                        onRunLegacyMigration = {
                            scope.launch {
                                statusMessage = "Checking legacy v1.6.0 library..."
                                val res = runCatching {
                                    LegacyBookFlowMigrator(this@PrototypeActivity, filesDir).runIfNeeded(forceRetry = true)
                                }.getOrNull()
                                if (res?.phase == MigrationPhase.COMMITTED) {
                                    prefs = withContext(dispatchers.io) { repository.loadPrefs() }
                                    books = withContext(dispatchers.io) { repository.loadBooks() }
                                    bookmarks = withContext(dispatchers.io) { repository.loadBookmarks() }
                                    annotations = withContext(dispatchers.io) { repository.loadAnnotations() }
                                    glossary = withContext(dispatchers.io) { repository.loadGlossary() }
                                    statusMessage = "Migrated ${res.migratedCounts["books"] ?: 0} legacy books"
                                } else if (res?.phase == MigrationPhase.NO_LEGACY_DATA) {
                                    statusMessage = "No legacy v1.6.0 data found"
                                } else {
                                    statusMessage = "Migration status: ${res?.phase?.name ?: "ERROR"}"
                                }
                            }
                        }
                    )
                } else {
                    val chapterTitle = activeArchive?.manifest?.spine?.getOrNull(currentChapterIdx)?.title
                        ?: "Chapter ${currentChapterIdx + 1}"
                    val bookmarkedHere = bookmarks.any {
                        it.bookId == bookOpen.id && it.chapterIndex == currentChapterIdx && it.pageIndex == currentPage
                    }
                    val overallPct = computeOverallPercent(currentChapterIdx, chapterCount, currentPage, totalPages)

                    ReaderScreen(
                        book = bookOpen,
                        prefs = prefs,
                        palette = uiPalette,
                        fontManifest = fontManifest,
                        detectedEpubCss = detectedEpubCss,
                        currentChapterIndex = currentChapterIdx,
                        currentChapterTitle = chapterTitle,
                        chapterCount = chapterCount,
                        currentPage = currentPage,
                        totalPages = totalPages,
                        overallPercent = overallPct,
                        batteryPercent = batteryPercent,
                        isCurrentPageBookmarked = bookmarkedHere,
                        chromeVisible = chromeVisible,
                        settingsSheetOpen = settingsSheetOpen,
                        settingsTab = settingsTab,
                        tocDrawerOpen = tocDrawerOpen,
                        autoScrollEnabled = autoScrollEnabled,
                        autoScrollPaused = autoScrollPaused,
                        pullState = pullState,
                        edgeHudText = edgeHudText,
                        selectedText = selectedText,
                        selectionBounds = selectionBounds,
                        searchMatches = searchMatches,
                        isSearching = isSearching,
                        metricsSnap = metricsSnap,
                        isBenchmarkRunning = isBenchmarkRunning,
                        statusMessage = statusMessage,
                        webViewContent = {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                update = { container ->
                                    container.updateTapGrid(
                                        buildEngineTapZoneGrid(prefs.tapZonesForMode(prefs.paginationMode))
                                    )
                                },
                                factory = { ctx ->
                                    val callbacks = object : ReaderWebViewCallbacks {
                                        override fun onDocumentReady(sessionId: String) {
                                            runCatching { File(filesDir, "pending_open_book_id.txt").delete() }
                                            styleVersion += 1
                                            val bookId = activeBook?.id
                                            val engineSettings = buildEngineSettingsForChapter(prefs, bookId, currentChapterIdx)
                                            val goEnd = pendingTargetPage == Int.MAX_VALUE
                                            uiRefs.owner?.applyStyle(engineSettings, styleVersion, pendingTargetPage, scrollToEnd = goEnd)
                                        }

                                        override fun onEpubCssInspected(
                                            sessionId: String,
                                            hasProse: Boolean,
                                            fontSizePx: Int,
                                            fontWeight: Int,
                                            fontItalic: Boolean,
                                            fontUnderline: Boolean,
                                            textShadow: Boolean,
                                            lineHeight: Float,
                                            paragraphSpacingEm: Float,
                                            letterSpacingEm: Float,
                                            textAlign: String,
                                            hyphenation: Boolean,
                                            zoomScale: Float
                                        ) {
                                            val detected = DetectedEpubCss(
                                                hasProse = hasProse,
                                                fontSizePx = fontSizePx,
                                                fontWeight = fontWeight,
                                                fontItalic = fontItalic,
                                                fontUnderline = fontUnderline,
                                                textShadow = textShadow,
                                                lineHeight = lineHeight,
                                                paragraphSpacingEm = paragraphSpacingEm,
                                                letterSpacingEm = letterSpacingEm,
                                                textAlign = textAlign,
                                                hyphenation = hyphenation,
                                                zoomScale = zoomScale
                                            )
                                            detectedEpubCss = detected
                                            if (prefs.followEpubCss && detected.hasProse) {
                                                val synced = prefs.withDetectedEpubCss(detected)
                                                if (synced != prefs) {
                                                    persistPrefs(synced)
                                                }
                                            }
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

                                            val enterDir = pendingEnterAnimForward
                                            pendingEnterAnimForward = null
                                            if (enterDir != null && owner != null && prefs.transitionMode != PageTransitionMode.INSTANT) {
                                                owner.triggerChapterReveal(enterDir, prefs.animationSpeedMs)
                                            }

                                            syncActiveBookProgress(persistToDisk = false)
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
                                            syncActiveBookProgress(persistToDisk = false)
                                        }

                                        override fun onSelectionChanged(
                                            sessionId: String,
                                            active: Boolean,
                                            rawSelectedText: String,
                                            bounds: SelectionBounds?
                                        ) {
                                            val cleaned = if (active) rawSelectedText.trim() else ""
                                            val density = resources.displayMetrics.density.coerceAtLeast(1f)
                                            val vhDp = ((uiRefs.owner?.webView?.height ?: 1400).toFloat() / density).coerceAtLeast(200f)
                                            val normBounds = bounds?.let {
                                                SelectionBounds(
                                                    left = it.left,
                                                    top = (it.top / vhDp).coerceIn(0f, 1f),
                                                    right = it.right,
                                                    bottom = (it.bottom / vhDp).coerceIn(0f, 1f)
                                                )
                                            }
                                            selectedText = cleaned
                                            selectionBounds = normBounds
                                        }

                                        override fun onAnnotationTapped(annotationId: String) {
                                            val match = annotations.firstOrNull { it.id == annotationId } ?: return
                                            noteDraftState = NoteDraftState(
                                                existingId = match.id,
                                                quoteExact = match.quoteExact,
                                                chapterIndex = match.chapterIndex,
                                                chapterTitle = match.chapterTitle,
                                                pageIndex = match.pageIndex,
                                                elementPath = match.elementPath,
                                                initialColorHex = match.colorHex,
                                                initialStyle = match.style,
                                                initialNote = match.note
                                            )
                                        }

                                        override fun onFootnoteLinkTapped(
                                            href: String,
                                            label: String,
                                            inlineFootnoteHtml: String?
                                        ) {
                                            activeFootnote = FootnotePopupState(
                                                href = href,
                                                label = label,
                                                bodyText = inlineFootnoteHtml.orEmpty()
                                            )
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
                                            statusMessage = "External link blocked (offline security)"
                                        }

                                        override fun onRendererCrashed(didCrash: Boolean) {
                                            statusMessage = "Reader view crashed — recovering..."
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
                                            statusMessage = "Reader bridge error: $code"
                                        }
                                    }

                                    val owner = ReaderWebViewOwner(ctx, perfRecorder, callbacks)
                                    webViewInfo = owner.getWebViewPackageVersion()
                                    activeArchive?.let { owner.bindArchiveSession(it) }
                                    activeWebViewOwner = owner
                                    uiRefs.owner = owner

                                    val container = ReaderContainer(
                                        context = ctx,
                                        perfRecorder = perfRecorder,
                                        tapGrid = buildEngineTapZoneGrid(prefs.tapZonesForMode(prefs.paginationMode)),
                                        listener = object : ReaderControllerListener {
                                            override fun onZoneOrKeyAction(action: NineZoneAction) {
                                                if (settingsSheetOpen || tocDrawerOpen || chromeVisible) {
                                                    settingsSheetOpen = false
                                                    tocDrawerOpen = false
                                                    chromeVisible = false
                                                    return
                                                }
                                                when (action) {
                                                    NineZoneAction.NEXT_PAGE -> turnPage(forward = true)
                                                    NineZoneAction.PREV_PAGE -> turnPage(forward = false)
                                                    NineZoneAction.NEXT_CHAPTER -> {
                                                        if (currentChapterIdx + 1 < chapterCount) {
                                                            navigateChapter(currentChapterIdx + 1, playEnterAnim = true, forwardEnter = true)
                                                        }
                                                    }
                                                    NineZoneAction.PREV_CHAPTER -> {
                                                        if (currentChapterIdx > 0) {
                                                            navigateChapter(currentChapterIdx - 1, startAtLastPage = true, playEnterAnim = true, forwardEnter = false)
                                                        }
                                                    }
                                                    NineZoneAction.TOGGLE_MENU -> chromeVisible = !chromeVisible
                                                    NineZoneAction.BOOKMARK -> toggleBookmarkAtCurrentPosition()
                                                    NineZoneAction.TOC -> {
                                                        tocDrawerTab = 0
                                                        tocDrawerOpen = true
                                                    }
                                                    NineZoneAction.OPTIONS -> {
                                                        settingsTab = SettingsTabId.VISUAL
                                                        settingsSheetOpen = true
                                                    }
                                                    NineZoneAction.NONE -> Unit
                                                }
                                            }

                                            override fun onZoneTapped(col: Int, row: Int, action: NineZoneAction) {
                                                val idx = (row * 3 + col).coerceIn(0, 8)
                                                val activeZones = prefs.tapZonesForMode(prefs.paginationMode)
                                                val rawChoice = activeZones.getOrElse(idx) { TapZoneChoice.DEFAULT }
                                                when (resolveEffectiveTapZoneChoice(rawChoice, idx)) {
                                                    TapZoneChoice.PREV_PAGE -> turnPage(forward = false)
                                                    TapZoneChoice.NEXT_PAGE -> turnPage(forward = true)
                                                    TapZoneChoice.TOGGLE_CHROME -> chromeVisible = !chromeVisible
                                                    TapZoneChoice.NEXT_CHAPTER -> {
                                                        if (currentChapterIdx + 1 < chapterCount) {
                                                            navigateChapter(currentChapterIdx + 1, playEnterAnim = true, forwardEnter = true)
                                                        }
                                                    }
                                                    TapZoneChoice.PREV_CHAPTER -> {
                                                        if (currentChapterIdx > 0) {
                                                            navigateChapter(currentChapterIdx - 1, startAtLastPage = true, playEnterAnim = true, forwardEnter = false)
                                                        }
                                                    }
                                                    TapZoneChoice.BOOKMARKS -> toggleBookmarkAtCurrentPosition()
                                                    TapZoneChoice.TOC -> {
                                                        tocDrawerTab = 0
                                                        tocDrawerOpen = true
                                                    }
                                                    TapZoneChoice.OPTIONS -> {
                                                        settingsTab = SettingsTabId.VISUAL
                                                        settingsSheetOpen = true
                                                    }
                                                    TapZoneChoice.NONE,
                                                    TapZoneChoice.DEFAULT -> Unit
                                                }
                                            }

                                            override fun onBrightnessGesture(newBrightness: Float) {
                                                prefs = prefs.copy(brightnessFraction = newBrightness)
                                                applyWindowBrightness(newBrightness)
                                                edgeHudText = "Brightness ${(newBrightness * 100f).roundToInt()}%"
                                            }

                                            override fun onFontSizeGesture(newFontSizePx: Int) {
                                                edgeHudText = "Font Size $newFontSizePx px"
                                                if (newFontSizePx != prefs.fontSizePx) {
                                                    updateAndApplyPrefs(
                                                        prefs.copy(fontSizePx = newFontSizePx, followEpubCss = false),
                                                        true,
                                                        0L
                                                    )
                                                }
                                            }

                                            override fun onVerticalPullChanged(pull: PullStateUpdate) {
                                                pullState = pull
                                            }

                                            override fun onVerticalPullTriggered(direction: PullDirection) {
                                                if (direction == PullDirection.NEXT && currentChapterIdx + 1 < chapterCount) {
                                                    navigateChapter(currentChapterIdx + 1, startAtLastPage = false, playEnterAnim = true, forwardEnter = true)
                                                } else if (direction == PullDirection.PREV && currentChapterIdx > 0) {
                                                    navigateChapter(currentChapterIdx - 1, startAtLastPage = true, playEnterAnim = true, forwardEnter = false)
                                                }
                                            }

                                            override fun canInteractiveTurnWithinChapter(forward: Boolean): Boolean {
                                                if (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) return false
                                                return if (forward) currentPage + 1 < totalPages else currentPage > 0
                                            }

                                            override fun commitPageForDrag(forward: Boolean) {
                                                val target = if (forward) (currentPage + 1) else (currentPage - 1)
                                                val clamped = target.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                                                currentPage = clamped
                                                when (prefs.paginationMode) {
                                                    PaginationMode.PROTO_A_NATIVE_SCROLL ->
                                                        uiRefs.container?.let { c -> owner.scrollToPageNative(clamped, c.width) }
                                                    PaginationMode.PROTO_A_JS_SCROLL,
                                                    PaginationMode.PROTO_B_CONTROLLED_LAYOUT ->
                                                        owner.goToPageJs(clamped)
                                                    PaginationMode.VERTICAL_SCROLL -> Unit
                                                }
                                                syncActiveBookProgress(persistToDisk = false)
                                            }

                                            override fun isSelectionActive(): Boolean = owner.isSelectionActive
                                            override fun isOverlayOpen(): Boolean = overlayOpen
                                            override fun currentPaginationMode(): PaginationMode = prefs.paginationMode
                                            override fun currentTransitionMode(): PageTransitionMode = prefs.transitionMode
                                            override fun currentAnimationSpeedMs(): Int = prefs.animationSpeedMs
                                            override fun currentReaderBgColorInt(): Int = parseHexColorInt(prefs.effectiveBgHex())
                                            override fun currentBrightness(): Float = prefs.brightnessFraction
                                            override fun currentFontSizePx(): Int = prefs.fontSizePx
                                            override fun isLeftEdgeBrightnessEnabled(): Boolean = prefs.leftEdgeBrightness
                                            override fun isRightEdgeFontSizeEnabled(): Boolean = prefs.rightEdgeFontSize
                                        }
                                    )
                                    runCatching {
                                        val wv = owner.createWebView(ctx)
                                        container.attachWebView(wv)
                                    }.onFailure { err ->
                                        fatalErrorText = err.stackTraceToString().take(1800)
                                    }
                                    activeContainer = container
                                    uiRefs.container = container
                                    container
                                }
                            )
                        },
                        onBackToLibrary = { closeReaderToBookshelf() },
                        onOpenSettings = { tab ->
                            settingsTab = tab
                            settingsSheetOpen = true
                            chromeVisible = false
                        },
                        onCloseSettings = { settingsSheetOpen = false },
                        onOpenTocDrawer = { tab ->
                            tocDrawerTab = tab
                            tocDrawerOpen = true
                            chromeVisible = false
                        },
                        onOpenGlossary = {
                            glossaryPrefill = ""
                            showGlossaryDrawer = true
                            chromeVisible = false
                        },
                        onOpenImageGallery = {
                            imageGalleryIndex = -1
                            chromeVisible = false
                        },
                        onToggleBookmark = { toggleBookmarkAtCurrentPosition() },
                        onPrevChapter = {
                            if (currentChapterIdx > 0) {
                                navigateChapter(currentChapterIdx - 1, startAtLastPage = false, playEnterAnim = true, forwardEnter = false)
                            }
                        },
                        onNextChapter = {
                            if (currentChapterIdx + 1 < chapterCount) {
                                navigateChapter(currentChapterIdx + 1, startAtLastPage = false, playEnterAnim = true, forwardEnter = true)
                            }
                        },
                        onJumpToChapter = { chIdx, frag ->
                            navigateChapter(chIdx, startAtLastPage = false, fragment = frag)
                        },
                        onRunSearch = { q -> runInBookSearch(q) },
                        onClearSearch = { searchMatches = emptyList() },
                        onOpenBookInfo = { infoModalBook = bookOpen },
                        onOpenFontLicenses = { showFontLicenses = true },
                        onUpdatePrefs = { next, preserve, debounce ->
                            updateAndApplyPrefs(next, preserve, debounce)
                        },
                        onToggleAutoScroll = { enabled ->
                            autoScrollEnabled = enabled
                            autoScrollPaused = false
                            if (enabled) chromeVisible = false
                        },
                        onToggleAutoScrollPaused = { autoScrollPaused = !autoScrollPaused },
                        onImportCustomFontClick = {
                            customFontLauncher.launch(arrayOf("*/*"))
                        },
                        onDeleteCustomFont = { fontId ->
                            val victim = prefs.customFonts.firstOrNull { it.id == fontId }
                            if (victim != null) {
                                scope.launch(dispatchers.io) {
                                    repository.deleteCustomFontFile(victim.localPath)
                                }
                                val nextFonts = prefs.customFonts.filterNot { it.id == fontId }
                                val nextFontId = if (prefs.fontId == fontId) "epub-default" else prefs.fontId
                                updateAndApplyPrefs(
                                    prefs.copy(customFonts = nextFonts, fontId = nextFontId),
                                    preserveAnchor = true,
                                    debounceMs = 0L
                                )
                            }
                        },
                        onPickCustomTextureClick = {
                            customTextureLauncher.launch(arrayOf("image/*"))
                        },
                        onOpenColorPicker = { target ->
                            activeColorPickerTarget = target
                        },
                        onQuickHighlightSelection = { hex ->
                            val quote = selectedText.trim()
                            if (quote.isNotBlank()) {
                                val newAnn = AnnotationRecord(
                                    id = "ann-${System.currentTimeMillis()}",
                                    bookId = bookOpen.id,
                                    chapterIndex = currentChapterIdx,
                                    chapterTitle = chapterTitle,
                                    pageIndex = currentPage,
                                    quoteExact = quote,
                                    elementPath = lastAnchor?.elementPath ?: "root",
                                    colorHex = hex,
                                    style = prefs.defaultHighlightStyle,
                                    note = "",
                                    createdAtMs = System.currentTimeMillis()
                                )
                                val nextList = listOf(newAnn) + annotations
                                annotations = nextList
                                scope.launch(dispatchers.io) { repository.saveAnnotations(nextList) }
                                selectedText = ""
                                selectionBounds = null
                                uiRefs.owner?.clearSelection()
                                reapplyCurrentChapterDecorations()
                                statusMessage = "Highlighted"
                            }
                        },
                        onAddNoteSelection = {
                            val quote = selectedText.trim()
                            if (quote.isNotBlank()) {
                                noteDraftState = NoteDraftState(
                                    quoteExact = quote,
                                    chapterIndex = currentChapterIdx,
                                    chapterTitle = chapterTitle,
                                    pageIndex = currentPage,
                                    elementPath = lastAnchor?.elementPath ?: "root",
                                    initialColorHex = prefs.defaultHighlightColorHex,
                                    initialStyle = prefs.defaultHighlightStyle
                                )
                                uiRefs.owner?.clearSelection()
                                selectedText = ""
                                selectionBounds = null
                            }
                        },
                        onCopySelection = {
                            val quote = selectedText.trim()
                            if (quote.isNotBlank()) {
                                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("BookFlow Selection", quote))
                                selectedText = ""
                                selectionBounds = null
                                uiRefs.owner?.clearSelection()
                                statusMessage = "Copied to clipboard"
                            }
                        },
                        onLookupSelection = {
                            val quote = selectedText.trim()
                            if (quote.isNotBlank()) {
                                lookupTerm = quote.take(80)
                                selectedText = ""
                                selectionBounds = null
                                uiRefs.owner?.clearSelection()
                            }
                        },
                        onAddGlossarySelection = {
                            val quote = selectedText.trim().take(64)
                            if (quote.isNotBlank()) {
                                glossaryPrefill = quote
                                showGlossaryDrawer = true
                                selectedText = ""
                                selectionBounds = null
                                uiRefs.owner?.clearSelection()
                            }
                        },
                        onShareQuoteSelection = {
                            val quote = selectedText.trim()
                            if (quote.isNotBlank()) {
                                quoteShareText = quote
                                selectedText = ""
                                selectionBounds = null
                                uiRefs.owner?.clearSelection()
                            }
                        },
                        onClearSelection = {
                            selectedText = ""
                            selectionBounds = null
                            uiRefs.owner?.clearSelection()
                        },
                        onRunBenchmark = {
                            isBenchmarkRunning = true
                            settingsSheetOpen = false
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
                                    statusMessage = "25-turn benchmark complete"
                                } finally {
                                    isBenchmarkRunning = false
                                }
                            }
                        },
                        onCopyBenchmarkJson = {
                            val report = buildBenchmarkReportJson(
                                snap = perfRecorder.snapshot(),
                                turnPercentiles = perfRecorder.pageTurnPercentiles(),
                                settings = prefs.toEngineSettings(),
                                webViewVersion = webViewInfo,
                                bookTitle = bookOpen.title
                            )
                            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("BookFlow Benchmark", report))
                            Toast.makeText(this@PrototypeActivity, "Benchmark report copied", Toast.LENGTH_SHORT).show()
                        },
                        onDismissStatusMessage = { statusMessage = null }
                    )

                    if (tocDrawerOpen) {
                        val bookBookmarks = remember(bookmarks, bookOpen.id) {
                            bookmarks.filter { it.bookId == bookOpen.id }
                        }
                        val bookAnnotations = remember(annotations, bookOpen.id) {
                            annotations.filter { it.bookId == bookOpen.id }
                        }
                        TocAndBookmarksDrawer(
                            bookTitle = bookOpen.title,
                            toc = activeArchive?.manifest?.toc.orEmpty(),
                            spine = activeArchive?.manifest?.spine.orEmpty(),
                            currentChapterIndex = currentChapterIdx,
                            bookmarks = bookBookmarks,
                            annotations = bookAnnotations,
                            imagePaths = bookImagePaths,
                            readImageBytes = { imgPath -> activeArchive?.readEntryBytes(imgPath) },
                            palette = uiPalette,
                            initialTab = tocDrawerTab,
                            onSelectTocHref = { href ->
                                val pathOnly = href.substringBefore('#')
                                val frag = href.substringAfter('#', "").ifBlank { null }
                                val match = activeArchive?.manifest?.spine?.firstOrNull {
                                    it.href.equals(pathOnly, ignoreCase = true)
                                }
                                if (match != null) {
                                    if (match.index == currentChapterIdx && frag != null) {
                                        uiRefs.owner?.goToAnchor(
                                            DurableAnchor(elementPath = "root", elementId = frag),
                                            fragment = frag
                                        )
                                    } else {
                                        navigateChapter(match.index, startAtLastPage = false, fragment = frag)
                                    }
                                }
                            },
                            onSelectSpineIndex = { idx ->
                                navigateChapter(idx, startAtLastPage = false)
                            },
                            onSelectBookmark = { bm ->
                                navigateChapter(bm.chapterIndex, startAtLastPage = false, explicitTargetPage = bm.pageIndex)
                            },
                            onDeleteBookmark = { bmId ->
                                val nextList = bookmarks.filterNot { it.id == bmId }
                                bookmarks = nextList
                                scope.launch(dispatchers.io) { repository.saveBookmarks(nextList) }
                            },
                            onSelectAnnotation = { ann ->
                                navigateChapter(ann.chapterIndex, startAtLastPage = false, explicitTargetPage = ann.pageIndex)
                            },
                            onEditAnnotation = { ann ->
                                tocDrawerOpen = false
                                noteDraftState = NoteDraftState(
                                    existingId = ann.id,
                                    quoteExact = ann.quoteExact,
                                    chapterIndex = ann.chapterIndex,
                                    chapterTitle = ann.chapterTitle,
                                    pageIndex = ann.pageIndex,
                                    elementPath = ann.elementPath,
                                    initialColorHex = ann.colorHex,
                                    initialStyle = ann.style,
                                    initialNote = ann.note
                                )
                            },
                            onDeleteAnnotation = { annId ->
                                val nextList = annotations.filterNot { it.id == annId }
                                annotations = nextList
                                scope.launch(dispatchers.io) { repository.saveAnnotations(nextList) }
                                reapplyCurrentChapterDecorations()
                            },
                            onOpenImageGallery = { imgIdx ->
                                imageGalleryIndex = imgIdx
                            },
                            onDismiss = { tocDrawerOpen = false }
                        )
                    }

                    if (showGlossaryDrawer) {
                        GlossaryDrawer(
                            bookId = bookOpen.id,
                            prefillOriginal = glossaryPrefill,
                            rules = glossary,
                            palette = uiPalette,
                            onAddRule = { orig, repl, caseSens, wholeW, isGlobal ->
                                val rule = GlossaryRuleRecord(
                                    id = "gl-${System.currentTimeMillis()}",
                                    bookId = if (isGlobal) null else bookOpen.id,
                                    originalTerm = orig,
                                    replacementTerm = repl,
                                    caseSensitive = caseSens,
                                    wholeWord = wholeW,
                                    enabled = true,
                                    createdAtMs = System.currentTimeMillis()
                                )
                                val next = listOf(rule) + glossary
                                glossary = next
                                scope.launch(dispatchers.io) { repository.saveGlossary(next) }
                                reapplyCurrentChapterDecorations()
                            },
                            onEditRule = { ruleId, orig, repl, caseSens, wholeW, isGlobal ->
                                val next = glossary.map { r ->
                                    if (r.id == ruleId) {
                                        r.copy(
                                            bookId = if (isGlobal) null else bookOpen.id,
                                            originalTerm = orig,
                                            replacementTerm = repl,
                                            caseSensitive = caseSens,
                                            wholeWord = wholeW
                                        )
                                    } else r
                                }
                                glossary = next
                                scope.launch(dispatchers.io) { repository.saveGlossary(next) }
                                reapplyCurrentChapterDecorations()
                            },
                            onToggleRule = { ruleId ->
                                val next = glossary.map {
                                    if (it.id == ruleId) it.copy(enabled = !it.enabled) else it
                                }
                                glossary = next
                                scope.launch(dispatchers.io) { repository.saveGlossary(next) }
                                reapplyCurrentChapterDecorations()
                            },
                            onDeleteRule = { ruleId ->
                                val next = glossary.filterNot { it.id == ruleId }
                                glossary = next
                                scope.launch(dispatchers.io) { repository.saveGlossary(next) }
                                reapplyCurrentChapterDecorations()
                            },
                            onExportModifiedEpub = {
                                pendingModifiedEpubBook = bookOpen
                                val slug = bookOpen.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "book" }
                                exportModifiedEpubLauncher.launch("${slug}_glossary.epub")
                            },
                            onDismiss = { showGlossaryDrawer = false }
                        )
                    }

                    imageGalleryIndex?.let { startIdx ->
                        ImageGalleryModal(
                            bookTitle = bookOpen.title,
                            imagePaths = bookImagePaths,
                            initialIndex = startIdx,
                            palette = uiPalette,
                            readImageBytes = { imgPath -> activeArchive?.readEntryBytes(imgPath) },
                            onSaveImage = { fileName, bytes ->
                                pendingExportImage = fileName to bytes
                                saveGalleryImageLauncher.launch(fileName)
                            },
                            onShareImage = { fileName, bytes ->
                                val ext = fileName.substringAfterLast('.', "png").lowercase()
                                val mime = when (ext) {
                                    "jpg", "jpeg" -> "image/jpeg"
                                    "webp" -> "image/webp"
                                    "gif" -> "image/gif"
                                    "svg" -> "image/svg+xml"
                                    else -> "image/png"
                                }
                                shareBytesViaFileProvider(fileName, mime, bytes, "Share $fileName")
                            },
                            onExportAllImages = {
                                val slug = bookOpen.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "book" }
                                exportAllImagesZipLauncher.launch("${slug}-images.zip")
                            },
                            onDismiss = { imageGalleryIndex = null }
                        )
                    }

                    quoteShareText?.let { quote ->
                        QuoteShareModal(
                            quote = quote,
                            bookTitle = bookOpen.title,
                            author = bookOpen.author,
                            chapterTitle = chapterTitle,
                            bgHex = prefs.effectiveBgHex(),
                            textHex = prefs.effectiveTextHex(),
                            accentHex = prefs.effectiveLinkHex(),
                            palette = uiPalette,
                            onSaveQuoteCard = {
                                scope.launch {
                                    runCatching {
                                        val png = withContext(dispatchers.io) {
                                            renderQuoteCardPngBytes(
                                                quote = quote,
                                                bookTitle = bookOpen.title,
                                                author = bookOpen.author,
                                                chapterTitle = chapterTitle,
                                                bgHex = prefs.effectiveBgHex(),
                                                textHex = prefs.effectiveTextHex(),
                                                accentHex = prefs.effectiveLinkHex()
                                            )
                                        }
                                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                                        val saved = withContext(dispatchers.io) {
                                            savePngOrImageBytes("BookFlow_Quote_$stamp.png", "image/png", png)
                                        }
                                        quoteShareText = null
                                        statusMessage = "Saved quote card to $saved"
                                    }.onFailure { err ->
                                        statusMessage = "Save card failed: ${err.message}"
                                    }
                                }
                            },
                            onShareText = {
                                val text = "\"$quote\"\n— ${bookOpen.title} (${bookOpen.author})"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                runCatching {
                                    startActivity(Intent.createChooser(intent, "Share Quote"))
                                }
                                quoteShareText = null
                            },
                            onDismiss = { quoteShareText = null }
                        )
                    }

                    noteDraftState?.let { draft ->
                        NoteEditorDialog(
                            initialQuote = draft.quoteExact,
                            initialNote = draft.initialNote,
                            initialColorHex = draft.initialColorHex,
                            initialStyle = draft.initialStyle,
                            isExisting = draft.existingId != null,
                            palette = uiPalette,
                            onSave = { colorHex, style, noteText ->
                                val nextList = if (draft.existingId != null) {
                                    annotations.map {
                                        if (it.id == draft.existingId) {
                                            it.copy(colorHex = colorHex, style = style, note = noteText)
                                        } else it
                                    }
                                } else {
                                    val rec = AnnotationRecord(
                                        id = "ann-${System.currentTimeMillis()}",
                                        bookId = bookOpen.id,
                                        chapterIndex = draft.chapterIndex,
                                        chapterTitle = draft.chapterTitle,
                                        pageIndex = draft.pageIndex,
                                        quoteExact = draft.quoteExact,
                                        elementPath = draft.elementPath,
                                        colorHex = colorHex,
                                        style = style,
                                        note = noteText,
                                        createdAtMs = System.currentTimeMillis()
                                    )
                                    listOf(rec) + annotations
                                }
                                annotations = nextList
                                scope.launch(dispatchers.io) { repository.saveAnnotations(nextList) }
                                noteDraftState = null
                                reapplyCurrentChapterDecorations()
                                statusMessage = if (draft.existingId != null) "Note updated" else "Note saved"
                            },
                            onDelete = if (draft.existingId != null) {
                                {
                                    val nextList = annotations.filterNot { it.id == draft.existingId }
                                    annotations = nextList
                                    scope.launch(dispatchers.io) { repository.saveAnnotations(nextList) }
                                    noteDraftState = null
                                    reapplyCurrentChapterDecorations()
                                    statusMessage = "Highlight deleted"
                                }
                            } else null,
                            onDismiss = { noteDraftState = null }
                        )
                    }

                    activeFootnote?.let { fn ->
                        FootnotePopupModal(
                            label = fn.label,
                            bodyText = fn.bodyText,
                            palette = uiPalette,
                            onJumpToSource = {
                                val frag = fn.href.removePrefix("#").ifBlank { null }
                                activeFootnote = null
                                if (frag != null) {
                                    uiRefs.owner?.goToAnchor(
                                        DurableAnchor(elementPath = "root", elementId = frag),
                                        fragment = frag
                                    )
                                }
                            },
                            onDismiss = { activeFootnote = null }
                        )
                    }

                    lookupTerm?.let { term ->
                        val chapterMatches = remember(term, currentChapterIdx, activeArchive) {
                            val bytes = activeArchive?.manifest?.spine?.getOrNull(currentChapterIdx)
                                ?.let { activeArchive?.readEntryBytes(it.href) }
                            if (bytes == null) 0
                            else {
                                val plain = String(bytes, Charsets.UTF_8).replace(Regex("<[^>]+>"), " ")
                                Regex(Regex.escape(term), RegexOption.IGNORE_CASE).findAll(plain).count()
                            }
                        }
                        DictionaryLookupDialog(
                            term = term,
                            chapterOccurrences = chapterMatches,
                            preferredAppLabel = prefs.preferredLookupApp.label,
                            palette = uiPalette,
                            onSearchInBook = {
                                lookupTerm = null
                                chromeVisible = true
                                runInBookSearch(term)
                            },
                            onAddGlossary = {
                                lookupTerm = null
                                glossaryPrefill = term
                                showGlossaryDrawer = true
                            },
                            onLaunchExternal = {
                                val ok = launchExternalDictionaryLookup(term, prefs.preferredLookupApp)
                                if (!ok) {
                                    statusMessage = "No compatible external dictionary app found"
                                }
                                lookupTerm = null
                            },
                            onDismiss = { lookupTerm = null }
                        )
                    }

                    activeColorPickerTarget?.let { target ->
                        val initialHex = when (target) {
                            ColorSlotTarget.READER_BG -> prefs.effectiveBgHex()
                            ColorSlotTarget.READER_TEXT -> prefs.effectiveTextHex()
                            ColorSlotTarget.READER_LINK -> prefs.effectiveLinkHex()
                            ColorSlotTarget.READER_FOOTER -> prefs.effectiveFooterHex()
                            ColorSlotTarget.HIGHLIGHT_DEFAULT -> prefs.defaultHighlightColorHex
                        }
                        HsvColorPickerDialog(
                            title = target.label,
                            initialHex = initialHex,
                            palette = uiPalette,
                            onApplyHex = { newHex ->
                                activeColorPickerTarget = null
                                val next = when (target) {
                                    ColorSlotTarget.READER_BG -> prefs.copy(customBgHex = newHex, overridePublisherColors = true)
                                    ColorSlotTarget.READER_TEXT -> prefs.copy(customTextHex = newHex, overridePublisherColors = true)
                                    ColorSlotTarget.READER_LINK -> prefs.copy(customLinkHex = newHex, overridePublisherColors = true)
                                    ColorSlotTarget.READER_FOOTER -> prefs.copy(customFooterHex = newHex)
                                    ColorSlotTarget.HIGHLIGHT_DEFAULT -> prefs.copy(defaultHighlightColorHex = newHex)
                                }
                                updateAndApplyPrefs(next, preserveAnchor = true, debounceMs = 0L)
                            },
                            onDismiss = { activeColorPickerTarget = null }
                        )
                    }
                }

                // Shared Modals (App Theme, Reading Calendar, Book Info, Font Licenses, Remove, Errors)
                if (showAppThemeModal) {
                    AppThemeModal(
                        config = prefs.uiTheme,
                        palette = uiPalette,
                        onUpdateConfig = { nextTheme ->
                            persistPrefs(prefs.copy(uiTheme = nextTheme))
                        },
                        onDismiss = { showAppThemeModal = false }
                    )
                }

                if (showCalendarModal) {
                    ReadingCalendarModal(
                        books = books,
                        palette = uiPalette,
                        onDismiss = { showCalendarModal = false }
                    )
                }

                infoModalBook?.let { target ->
                    val fresh = books.firstOrNull { it.id == target.id } ?: target
                    BookInfoModal(
                        book = fresh,
                        palette = uiPalette,
                        onOpenBook = {
                            infoModalBook = null
                            if (activeBook?.id != fresh.id) {
                                openBookRecord(fresh)
                            }
                        },
                        onToggleFavorite = {
                            val nextBooks = books.map {
                                if (it.id == fresh.id) it.copy(isFavorite = !it.isFavorite) else it
                            }
                            books = nextBooks
                            if (activeBook?.id == fresh.id) activeBook = activeBook?.copy(isFavorite = !fresh.isFavorite)
                            scope.launch(dispatchers.io) { repository.saveBooks(nextBooks) }
                        },
                        onSetRating = { newRating ->
                            val nextBooks = books.map {
                                if (it.id == fresh.id) it.copy(rating = newRating) else it
                            }
                            books = nextBooks
                            if (activeBook?.id == fresh.id) activeBook = activeBook?.copy(rating = newRating)
                            scope.launch(dispatchers.io) { repository.saveBooks(nextBooks) }
                        },
                        onUpdateMetadata = { category, series, tags ->
                            val nextBooks = books.map {
                                if (it.id == fresh.id) it.copy(category = category, series = series, tags = tags) else it
                            }
                            books = nextBooks
                            if (activeBook?.id == fresh.id) {
                                activeBook = activeBook?.copy(category = category, series = series, tags = tags)
                            }
                            scope.launch(dispatchers.io) { repository.saveBooks(nextBooks) }
                            statusMessage = "Book metadata saved"
                        },
                        onExportModifiedEpub = {
                            val slug = fresh.title.lowercase()
                                .replace(Regex("[^a-z0-9]+"), "_")
                                .trim('_')
                                .ifBlank { "bookflow_export" }
                            pendingModifiedEpubBook = fresh
                            infoModalBook = null
                            exportModifiedEpubLauncher.launch("${slug}_glossary.epub")
                        },
                        onRemoveBook = {
                            infoModalBook = null
                            removeConfirmBook = fresh
                        },
                        onDismiss = { infoModalBook = null }
                    )
                }

                removeConfirmBook?.let { target ->
                    RemoveBookConfirmDialog(
                        book = target,
                        palette = uiPalette,
                        onConfirm = {
                            removeConfirmBook = null
                            if (activeBook?.id == target.id) {
                                closeReaderToBookshelf()
                            }
                            val nextBooks = books.filterNot { it.id == target.id }
                            val nextBookmarks = bookmarks.filterNot { it.bookId == target.id }
                            val nextAnnotations = annotations.filterNot { it.bookId == target.id }
                            books = nextBooks
                            bookmarks = nextBookmarks
                            annotations = nextAnnotations
                            scope.launch(dispatchers.io) {
                                repository.deleteBookFiles(target)
                                repository.saveBooks(nextBooks)
                                repository.saveBookmarks(nextBookmarks)
                                repository.saveAnnotations(nextAnnotations)
                            }
                        },
                        onDismiss = { removeConfirmBook = null }
                    )
                }

                if (showFontLicenses) {
                    FontLicensesDialog(
                        fontManifest = fontManifest,
                        palette = uiPalette,
                        onDismiss = { showFontLicenses = false }
                    )
                }

                fatalErrorText?.let { details ->
                    ErrorDetailDialog(
                        title = "BookFlow Error",
                        details = details,
                        palette = uiPalette,
                        onDismiss = { fatalErrorText = null }
                    )
                }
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
