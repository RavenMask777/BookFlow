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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.common.FrameLatencySnapshot
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.model.DurableAnchor
import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PageHint
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.ReaderSettings
import app.bookflow.reader.controller.ReaderContainer
import app.bookflow.reader.controller.ReaderControllerListener
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BUILT_IN_CORPUS
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.CorpusDescriptor
import app.bookflow.reader.data.InBookSearchMatch
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.buildEngineTapZoneGrid
import app.bookflow.reader.data.computeOverallPercent
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import app.bookflow.reader.style.BundledFontCatalog
import app.bookflow.reader.ui.AppThemeModal
import app.bookflow.reader.ui.BookInfoModal
import app.bookflow.reader.ui.BookshelfScreen
import app.bookflow.reader.ui.ErrorDetailDialog
import app.bookflow.reader.ui.FontLicensesDialog
import app.bookflow.reader.ui.ReaderScreen
import app.bookflow.reader.ui.ReadingCalendarModal
import app.bookflow.reader.ui.RemoveBookConfirmDialog
import app.bookflow.reader.ui.SettingsTabId
import app.bookflow.reader.ui.TocAndBookmarksDrawer
import app.bookflow.reader.ui.resolveUiPalette
import app.bookflow.reader.webview.ReaderWebViewCallbacks
import app.bookflow.reader.webview.ReaderWebViewOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

class PrototypeActivity : ComponentActivity() {

    private val dispatchers = AppDispatchers()
    private val perfRecorder = PerfRecorder()
    private lateinit var repository: LibraryRepository

    private var frameThread: HandlerThread? = null
    private var frameListener: Window.OnFrameMetricsAvailableListener? = null

    private var activeWebViewOwner: ReaderWebViewOwner? = null
    private var activeContainer: ReaderContainer? = null
    private var activeArchive: EpubArchiveSession? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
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

    private fun applySystemBars(inReader: Boolean, immersive: Boolean, lightStatusIcons: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (inReader && immersive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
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
        var activeBook by remember { mutableStateOf<LocalBookRecord?>(null) }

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

        var currentChapterIdx by remember { mutableIntStateOf(0) }
        var chapterCount by remember { mutableIntStateOf(1) }
        var currentPage by remember { mutableIntStateOf(0) }
        var totalPages by remember { mutableIntStateOf(1) }
        var lastAnchor by remember { mutableStateOf<DurableAnchor?>(null) }
        var pendingTargetPage by remember { mutableStateOf<Int?>(null) }
        var pendingFragment by remember { mutableStateOf<String?>(null) }

        var searchMatches by remember { mutableStateOf<List<InBookSearchMatch>>(emptyList()) }
        var isSearching by remember { mutableStateOf(false) }

        var metricsSnap by remember { mutableStateOf(perfRecorder.snapshot()) }
        var webViewInfo by remember { mutableStateOf("WebView") }
        var isBenchmarkRunning by remember { mutableStateOf(false) }

        val uiPalette = remember(prefs.uiTheme) { resolveUiPalette(prefs.uiTheme) }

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

        // Sync system status bar appearance & fullscreen immersion
        val inReader = activeBook != null
        LaunchedEffect(inReader, prefs.hideNotificationPanel, uiPalette.isLight, prefs.themePresetId, prefs.customBgHex) {
            val lightIcons = if (inReader) !prefs.isDarkReaderTheme() else uiPalette.isLight
            applySystemBars(
                inReader = inReader,
                immersive = prefs.hideNotificationPanel,
                lightStatusIcons = lightIcons
            )
        }

        // Auto-clear brief toast status messages inside reader
        LaunchedEffect(statusMessage) {
            if (statusMessage != null) {
                delay(2800L)
                statusMessage = null
            }
        }

        fun applyWindowBrightness(fraction: Float) {
            val lp = window.attributes
            lp.screenBrightness = if (fraction < 0f) -1f else fraction.coerceIn(0.02f, 1.0f)
            window.attributes = lp
        }

        fun persistPrefs(next: AppReaderPrefs) {
            prefs = next
            uiRefs.container?.updateTapGrid(buildEngineTapZoneGrid(next.tapZones))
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
            if (activeBook == null) return
            styleVersion += 1
            val ver = styleVersion
            val engineSettings = next.toEngineSettings()
            val targetPage = if (!preserveAnchor) currentPage else null
            uiRefs.styleDebounceJob?.cancel()
            if (debounceMs <= 0L) {
                uiRefs.owner?.applyStyle(engineSettings, ver, targetPage)
            } else {
                uiRefs.styleDebounceJob = scope.launch {
                    delay(debounceMs)
                    uiRefs.owner?.applyStyle(engineSettings, ver, targetPage)
                }
            }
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
            explicitTargetPage: Int? = null
        ) {
            val archive = activeArchive ?: return
            val clamped = idx.coerceIn(0, (archive.manifest.spine.size - 1).coerceAtLeast(0))
            currentChapterIdx = clamped
            lastAnchor = null
            pendingFragment = fragment?.ifBlank { null }
            pendingTargetPage = explicitTargetPage ?: if (startAtLastPage) Int.MAX_VALUE else 0
            uiRefs.owner?.loadChapter(clamped)
            syncActiveBookProgress(persistToDisk = true)
        }

        fun turnPage(forward: Boolean) {
            val owner = uiRefs.owner ?: return
            val container = uiRefs.container ?: return
            val mode = prefs.paginationMode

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
                    navigateChapter(currentChapterIdx + 1, startAtLastPage = false)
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
                    navigateChapter(currentChapterIdx - 1, startAtLastPage = true)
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

        fun openBookRecord(record: LocalBookRecord) {
            uiRefs.benchJob?.cancel()
            isBenchmarkRunning = false
            uiRefs.openBookJob?.cancel()
            uiRefs.openBookJob = scope.launch {
                runCatching {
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
                    chromeVisible = false
                    settingsSheetOpen = false
                    tocDrawerOpen = false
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
                    pendingTargetPage = updatedRecord.lastPageIndex.coerceAtLeast(0)
                    perfRecorder.reset()

                    // AndroidView attaches WebViewOwner asynchronously when ReaderScreen mounts; wait briefly if needed
                    var waitCycles = 0
                    while (uiRefs.owner == null && waitCycles < 30) {
                        delay(16L)
                        waitCycles++
                    }
                    val previousArchive = activeArchive
                    val owner = uiRefs.owner
                    owner?.bindArchiveSession(loaded)
                    activeArchive = loaded
                    previousArchive?.close()
                    owner?.loadChapter(targetCh)
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    fatalErrorText = err.stackTraceToString().take(2000)
                }
            }
        }

        fun closeReaderToBookshelf() {
            uiRefs.benchJob?.cancel()
            isBenchmarkRunning = false
            syncActiveBookProgress(persistToDisk = true)
            chromeVisible = false
            settingsSheetOpen = false
            tocDrawerOpen = false
            searchMatches = emptyList()
            applyWindowBrightness(-1f)
            activeBook = null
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

        val exportBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    val json = withContext(dispatchers.io) {
                        repository.exportBackupJson(books, bookmarks, prefs)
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
                    val (mergedBooks, mergedBookmarks, mergedPrefs) = withContext(dispatchers.io) {
                        repository.importBackupJson(raw, books, bookmarks)
                    }
                    books = mergedBooks
                    bookmarks = mergedBookmarks
                    if (mergedPrefs != null) {
                        persistPrefs(mergedPrefs)
                    }
                    withContext(dispatchers.io) {
                        repository.saveBooks(mergedBooks)
                        repository.saveBookmarks(mergedBookmarks)
                    }
                    Toast.makeText(this@PrototypeActivity, "Backup restored cleanly", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    fatalErrorText = err.stackTraceToString().take(1800)
                }
            }
        }

        fun runInBookSearch(query: String) {
            val archive = activeArchive ?: return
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
                        val plain = String(rawBytes, Charsets.UTF_8)
                            .replace(tagStripper, " ")
                            .replace(wsCollapse, " ")
                            .trim()
                        val plainLower = plain.lowercase()
                        var idx = plainLower.indexOf(qLower)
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

        // Check previous crash logs once on start
        LaunchedEffect(Unit) {
            val crashFile = File(filesDir, "last_crash.txt")
            if (crashFile.exists()) {
                fatalErrorText = runCatching { crashFile.readText() }.getOrNull()
                runCatching { crashFile.delete() }
            }
        }

        // Track reading time per 5 seconds while inside an active book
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

        // Poll telemetry HUD at 4 Hz only when developer mode is enabled inside Reader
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
            enabled = fatalErrorText != null || removeConfirmBook != null || infoModalBook != null ||
                showAppThemeModal || showCalendarModal || showFontLicenses ||
                tocDrawerOpen || settingsSheetOpen || chromeVisible || activeBook != null
        ) {
            when {
                fatalErrorText != null -> fatalErrorText = null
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
                        currentChapterIndex = currentChapterIdx,
                        currentChapterTitle = chapterTitle,
                        chapterCount = chapterCount,
                        currentPage = currentPage,
                        totalPages = totalPages,
                        overallPercent = overallPct,
                        isCurrentPageBookmarked = bookmarkedHere,
                        chromeVisible = chromeVisible,
                        settingsSheetOpen = settingsSheetOpen,
                        settingsTab = settingsTab,
                        tocDrawerOpen = tocDrawerOpen,
                        tocDrawerTab = tocDrawerTab,
                        searchMatches = searchMatches,
                        isSearching = isSearching,
                        metricsSnap = metricsSnap,
                        isBenchmarkRunning = isBenchmarkRunning,
                        statusMessage = statusMessage,
                        webViewContent = {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    val callbacks = object : ReaderWebViewCallbacks {
                                        override fun onDocumentReady(sessionId: String) {
                                            styleVersion += 1
                                            uiRefs.owner?.applyStyle(prefs.toEngineSettings(), styleVersion, pendingTargetPage)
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
                                            selectedText: String
                                        ) = Unit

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
                                        tapGrid = buildEngineTapZoneGrid(prefs.tapZones),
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
                                                    NineZoneAction.TOGGLE_MENU -> chromeVisible = !chromeVisible
                                                    NineZoneAction.BOOKMARK -> toggleBookmarkAtCurrentPosition()
                                                    NineZoneAction.NONE -> Unit
                                                }
                                            }

                                            override fun onZoneTapped(col: Int, row: Int, action: NineZoneAction) {
                                                val idx = (row * 3 + col).coerceIn(0, 8)
                                                val rawChoice = prefs.tapZones.getOrElse(idx) { TapZoneChoice.DEFAULT }
                                                when (resolveEffectiveTapZoneChoice(rawChoice, idx)) {
                                                    TapZoneChoice.PREV_PAGE -> turnPage(forward = false)
                                                    TapZoneChoice.NEXT_PAGE -> turnPage(forward = true)
                                                    TapZoneChoice.TOGGLE_CHROME -> chromeVisible = !chromeVisible
                                                    TapZoneChoice.NEXT_CHAPTER -> {
                                                        if (currentChapterIdx + 1 < chapterCount) {
                                                            navigateChapter(currentChapterIdx + 1)
                                                        }
                                                    }
                                                    TapZoneChoice.PREV_CHAPTER -> {
                                                        if (currentChapterIdx > 0) {
                                                            navigateChapter(currentChapterIdx - 1, startAtLastPage = true)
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
                                            }

                                            override fun onFontSizeGesture(newFontSizePx: Int) {
                                                if (newFontSizePx != prefs.fontSizePx) {
                                                    updateAndApplyPrefs(prefs.copy(fontSizePx = newFontSizePx), true, 0L)
                                                }
                                            }

                                            override fun isSelectionActive(): Boolean = owner.isSelectionActive
                                            override fun isOverlayOpen(): Boolean =
                                                chromeVisible || settingsSheetOpen || tocDrawerOpen || infoModalBook != null || showFontLicenses
                                            override fun currentPaginationMode(): PaginationMode = prefs.paginationMode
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
                        onToggleChrome = { chromeVisible = !chromeVisible },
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
                        onToggleBookmark = { toggleBookmarkAtCurrentPosition() },
                        onPrevChapter = {
                            if (currentChapterIdx > 0) navigateChapter(currentChapterIdx - 1)
                        },
                        onNextChapter = {
                            if (currentChapterIdx + 1 < chapterCount) navigateChapter(currentChapterIdx + 1)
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
                        TocAndBookmarksDrawer(
                            bookTitle = bookOpen.title,
                            toc = activeArchive?.manifest?.toc.orEmpty(),
                            spine = activeArchive?.manifest?.spine.orEmpty(),
                            currentChapterIndex = currentChapterIdx,
                            bookmarks = bookBookmarks,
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
                            onDismiss = { tocDrawerOpen = false }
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
                            books = nextBooks
                            bookmarks = nextBookmarks
                            scope.launch(dispatchers.io) {
                                repository.deleteBookFiles(target)
                                repository.saveBooks(nextBooks)
                                repository.saveBookmarks(nextBookmarks)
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
