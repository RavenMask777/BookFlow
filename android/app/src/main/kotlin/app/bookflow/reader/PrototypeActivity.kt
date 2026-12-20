package app.bookflow.reader

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.FrameMetrics
import android.view.Window
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.epub.EpubTermExportEngine
import app.bookflow.core.epub.ParagraphReplacementSpec
import app.bookflow.core.epub.TermReplacementSpec
import app.bookflow.core.model.BundledFontFamily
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
import app.bookflow.reader.data.ChapterShareFormat
import app.bookflow.reader.data.CorpusDescriptor
import app.bookflow.reader.data.CustomFontRecord
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.ExternalAppTarget
import app.bookflow.reader.data.ExternalShareHelper
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.HighlightStyle
import app.bookflow.reader.data.InBookSearchMatch
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.ParagraphEditRecord
import app.bookflow.reader.data.PreferredLookupApp
import app.bookflow.migration.LegacyBookFlowMigrator
import app.bookflow.migration.MigrationPhase
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.buildCustomFontsCss
import app.bookflow.reader.data.buildEngineTapZoneGrid
import app.bookflow.reader.data.buildFontRoleOverridesJson
import app.bookflow.reader.data.computeOverallPercent
import app.bookflow.reader.data.inferFontMimeType
import app.bookflow.reader.data.isValidFontBinary
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import app.bookflow.reader.data.resolveStartupBookTarget
import app.bookflow.reader.style.BundledFontCatalog
import app.bookflow.reader.ui.AboutBookFlowModal
import app.bookflow.reader.ui.AppThemeModal
import app.bookflow.reader.ui.BookFlowBitmapCache
import app.bookflow.reader.ui.BookInfoModal
import app.bookflow.reader.ui.BookshelfScreen
import app.bookflow.reader.ui.ColorSlotTarget
import app.bookflow.reader.ui.CustomFontsModal
import app.bookflow.reader.ui.DictionaryLookupDialog
import app.bookflow.reader.ui.ErrorDetailDialog
import app.bookflow.reader.ui.FontLicensesDialog
import app.bookflow.reader.ui.GlossaryDrawer
import app.bookflow.reader.ui.HsvColorPickerDialog
import app.bookflow.reader.ui.ImageGalleryModal
import app.bookflow.reader.ui.LibrarySettingsModal
import app.bookflow.reader.ui.NoteEditorDialog
import app.bookflow.reader.ui.NotePopupModal
import app.bookflow.reader.ui.ParagraphEditorDialog
import app.bookflow.reader.ui.QuoteShareModal
import app.bookflow.reader.ui.ReaderScreen
import app.bookflow.reader.ui.ReadingCalendarModal
import app.bookflow.reader.ui.RemoveBookConfirmDialog
import app.bookflow.reader.ui.SettingsTabId
import app.bookflow.reader.ui.ShareSheetMode
import app.bookflow.reader.ui.ShareTextSheetDialog
import app.bookflow.reader.ui.TocAndBookmarksDrawer
import app.bookflow.reader.ui.resolveUiPalette
import app.bookflow.reader.webview.ReaderWebViewCallbacks
import app.bookflow.reader.webview.ReaderWebViewOwner
import app.bookflow.reader.webview.SelectionBounds
import app.bookflow.reader.webview.SelectionParagraphInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    private var currentBrightnessPref: Float = -1f
    private var lastObservedSystemAutoBrightness: Boolean = false
    private var brightnessObserver: ContentObserver? = null
    private var onActivityPauseFlush: (() -> Unit)? = null
    private var onActivityResumeClock: (() -> Unit)? = null
    private var onSystemAutoBrightnessEnabled: (() -> Unit)? = null
    private var pendingExternalEpubUri by mutableStateOf<Uri?>(null)

    private fun extractIncomingEpubUri(incoming: Intent?): Uri? {
        if (incoming == null) return null
        if ((incoming.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return null
        val candidate: Uri = when (incoming.action) {
            Intent.ACTION_VIEW -> incoming.data
            Intent.ACTION_SEND -> {
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    incoming.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                }
                streamUri ?: incoming.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            else -> null
        } ?: return null
        val scheme = candidate.scheme?.lowercase() ?: return null
        return if (scheme == "content" || scheme == "file") candidate else null
    }

    private fun applyWindowBrightness(fraction: Float) {
        currentBrightnessPref = fraction
        val lp = window.attributes
        val target = if (fraction < 0f) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        } else {
            fraction.coerceIn(0.02f, 1.0f)
        }
        if (lp.screenBrightness != target || fraction < 0f) {
            lp.screenBrightness = target
            window.attributes = lp
        }
    }

    private fun syncWithSystemBrightnessState() {
        val nowAuto = isSystemAutoBrightnessEnabled(this)
        val switchedToAuto = !lastObservedSystemAutoBrightness && nowAuto
        lastObservedSystemAutoBrightness = nowAuto
        if (switchedToAuto) {
            onSystemAutoBrightnessEnabled?.invoke()
        } else {
            applyWindowBrightness(currentBrightnessPref)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureEdgeToEdgeWindow()
        repository = LibraryRepository(filesDir)
        lastObservedSystemAutoBrightness = isSystemAutoBrightnessEnabled(this)
        if (savedInstanceState == null) {
            pendingExternalEpubUri = extractIncomingEpubUri(intent)
        }

        if (BuildConfig.DEBUG) {
            startFrameMetricsCollector()
        }

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                syncWithSystemBrightnessState()
            }
        }
        brightnessObserver = observer
        runCatching {
            contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
                false,
                observer
            )
            contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
                false,
                observer
            )
        }

        setContent {
            BookFlowAppRoot()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIncomingEpubUri(intent)?.let { uri ->
            pendingExternalEpubUri = uri
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureEdgeToEdgeWindow()
            applySystemBars(lastBarVisibility, lastLightStatusIcons)
            syncWithSystemBrightnessState()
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

    private fun startFrameMetricsCollector(): Boolean {
        if (frameListener != null) return false
        var started = false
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
            started = true
        }.onFailure {
            stopFrameMetricsCollector()
        }
        return started
    }

    private fun stopFrameMetricsCollector() {
        frameListener?.let {
            runCatching { window.removeOnFrameMetricsAvailableListener(it) }
        }
        frameListener = null
        frameThread?.quitSafely()
        frameThread = null
    }

    override fun onResume() {
        super.onResume()
        perfRecorder.updateRefreshRate(currentDisplayRefreshHz())
        applySystemBars(lastBarVisibility, lastLightStatusIcons)
        syncWithSystemBrightnessState()
        onActivityResumeClock?.invoke()
    }

    override fun onPause() {
        onActivityPauseFlush?.invoke()
        super.onPause()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        BookFlowBitmapCache.trimMemory(level)
        @Suppress("DEPRECATION")
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            activeContainer?.transitionCoordinator?.releaseMemory()
        }
        if (level >= TRIM_MEMORY_BACKGROUND) {
            activeWebViewOwner?.onTrimMemory()
        }
    }

    override fun onDestroy() {
        brightnessObserver?.let {
            runCatching { contentResolver.unregisterContentObserver(it) }
        }
        brightnessObserver = null
        stopFrameMetricsCollector()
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
        val libraryState = rememberLibraryState()
        val settingsDraft = rememberSettingsDraft()
        val readerUiState = rememberReaderUiState { perfRecorder.snapshot() }

        var isHydratingInitialState by libraryState::isHydratingInitialState
        var fontManifest by libraryState::fontManifest
        var books by libraryState::books
        var isImporting by libraryState::isImporting
        var showAppThemeModal by libraryState::showAppThemeModal
        var showLibrarySettingsModal by libraryState::showLibrarySettingsModal
        var showAboutModal by libraryState::showAboutModal
        var showCalendarModal by libraryState::showCalendarModal
        var showFontLicenses by libraryState::showFontLicenses
        var showCustomFontsModal by libraryState::showCustomFontsModal
        var infoModalBook by libraryState::infoModalBook
        var removeConfirmBook by libraryState::removeConfirmBook

        var prefs by settingsDraft::prefs
        var detectedEpubCss by settingsDraft::detectedEpubCss
        var styleVersion by settingsDraft::styleVersion
        var settingsSheetOpen by settingsDraft::settingsSheetOpen
        var settingsTab by settingsDraft::settingsTab
        var activeColorPickerTarget by settingsDraft::activeColorPickerTarget

        var bookmarks by readerUiState::bookmarks
        var annotations by readerUiState::annotations
        var glossary by readerUiState::glossary
        var paragraphEdits by readerUiState::paragraphEdits
        var activeBook by readerUiState::activeBook
        var chromeVisible by readerUiState::chromeVisible
        var tocDrawerOpen by readerUiState::tocDrawerOpen
        var tocDrawerTab by readerUiState::tocDrawerTab
        var fatalErrorText by readerUiState::fatalErrorText
        var statusMessage by readerUiState::statusMessage
        var activeAnnotationPreview by readerUiState::activeAnnotationPreview
        var noteDraftState by readerUiState::noteDraftState
        var paragraphDraftState by readerUiState::paragraphDraftState
        var showGlossaryDrawer by readerUiState::showGlossaryDrawer
        var glossaryPrefill by readerUiState::glossaryPrefill
        var imageGalleryIndex by readerUiState::imageGalleryIndex
        var bookImagePaths by readerUiState::bookImagePaths
        var bookImageRefs by readerUiState::bookImageRefs
        var bookFontInventory by readerUiState::bookFontInventory
        var pendingExportImage by readerUiState::pendingExportImage
        var pendingModifiedEpubBook by readerUiState::pendingModifiedEpubBook
        var quoteShareText by readerUiState::quoteShareText
        var shareTextCandidate by readerUiState::shareTextCandidate
        var shareSheetInitialMode by readerUiState::shareSheetInitialMode
        var activeFootnote by readerUiState::activeFootnote
        var lookupTerm by readerUiState::lookupTerm
        var currentChapterIdx by readerUiState::currentChapterIdx
        var chapterCount by readerUiState::chapterCount
        var currentPage by readerUiState::currentPage
        var totalPages by readerUiState::totalPages
        var lastAnchor by readerUiState::lastAnchor
        var pendingTargetPage by readerUiState::pendingTargetPage
        var pendingFragment by readerUiState::pendingFragment
        var pendingEnterAnimForward by readerUiState::pendingEnterAnimForward
        var selectedText by readerUiState::selectedText
        var selectionBounds by readerUiState::selectionBounds
        var selectionParagraph by readerUiState::selectionParagraph
        var pullState by readerUiState::pullState
        var edgeHudText by readerUiState::edgeHudText
        var autoScrollEnabled by readerUiState::autoScrollEnabled
        var autoScrollPaused by readerUiState::autoScrollPaused
        var batteryPercent by readerUiState::batteryPercent
        var searchMatches by readerUiState::searchMatches
        var lastSearchedQuery by readerUiState::lastSearchedQuery
        var isSearching by readerUiState::isSearching
        var metricsSnap by readerUiState::metricsSnap
        var webViewInfo by readerUiState::webViewInfo
        var isBenchmarkRunning by readerUiState::isBenchmarkRunning

        val uiPalette = remember(prefs.uiTheme) { resolveUiPalette(prefs.uiTheme) }
        val uiRefs = remember { ReaderUiRefs() }

        LaunchedEffect(prefs.customFonts) {
            val targetFonts = prefs.customFonts
            if (targetFonts == uiRefs.cachedCustomFontsList &&
                (targetFonts.isEmpty() || uiRefs.cachedCustomFontsCss.isNotEmpty())
            ) {
                return@LaunchedEffect
            }
            val css = withContext(dispatchers.io) { buildCustomFontsCss(targetFonts) }
            uiRefs.cachedCustomFontsList = targetFonts
            uiRefs.cachedCustomFontsCss = css
        }

        val inReader = activeBook != null
        val overlayOpen = readerUiState.hasOpenOverlay(libraryState, settingsDraft)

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

        // Poll Battery % periodically only when Reader status bar displays battery/time
        LaunchedEffect(inReader, prefs.statusBar.visible, prefs.statusBar.showBatteryTime) {
            if (!inReader || !prefs.statusBar.visible || !prefs.statusBar.showBatteryTime) return@LaunchedEffect
            while (true) {
                batteryPercent = readDeviceBatteryPercent(this@PrototypeActivity)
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
            val paraArr = JSONArray()
            if (bookId != null) {
                paragraphEdits
                    .filter { it.enabled && it.bookId == bookId && it.chapterIndex == chapterIndex }
                    .forEach { paraArr.put(it.toRuntimeJson()) }
            }
            val resolvedFontsCss = if (p.customFonts == uiRefs.cachedCustomFontsList) {
                uiRefs.cachedCustomFontsCss
            } else {
                ""
            }
            val bookKey = activeBook?.let { it.fileSha256.ifBlank { it.id } }?.lowercase().orEmpty()
            val roleOverridesJson = if (bookKey.isNotEmpty()) {
                buildFontRoleOverridesJson(
                    inventory = bookFontInventory,
                    mappings = p.fontRoleMappingsForBook(bookKey),
                    customFonts = p.customFonts,
                    fontManifest = fontManifest
                )
            } else {
                "[]"
            }
            return p.toEngineSettings(
                customFontsCss = resolvedFontsCss,
                fontRoleOverridesJson = roleOverridesJson,
                annotationsJson = annArr.toString(),
                glossaryJson = glossArr.toString(),
                paragraphEditsJson = paraArr.toString(),
                systemFontScale = resources.configuration.fontScale
            )
        }

        LaunchedEffect(prefs.brightnessFraction, activeBook?.id, isHydratingInitialState) {
            if (isHydratingInitialState) return@LaunchedEffect
            val target = if (activeBook != null) prefs.brightnessFraction else -1f
            applyWindowBrightness(target)
        }

        LaunchedEffect(prefs.brightnessFraction, isHydratingInitialState) {
            if (isHydratingInitialState) return@LaunchedEffect
            delay(350L)
            val snapshot = prefs
            withContext(dispatchers.io) {
                repository.savePrefs(snapshot)
            }
        }

        fun persistPrefs(next: AppReaderPrefs, debounceMs: Long = 0L) {
            prefs = next
            uiRefs.container?.updateTapGrid(buildEngineTapZoneGrid(next.tapZonesForMode(next.paginationMode)))
            uiRefs.prefsPersistJob?.cancel()
            if (debounceMs <= 0L) {
                uiRefs.pendingPrefsSnapshot = null
                scope.launch(dispatchers.io) {
                    repository.savePrefs(next)
                }
            } else {
                uiRefs.pendingPrefsSnapshot = next
                uiRefs.prefsPersistJob = scope.launch {
                    delay(debounceMs)
                    val snapshot = uiRefs.pendingPrefsSnapshot ?: return@launch
                    uiRefs.pendingPrefsSnapshot = null
                    withContext(dispatchers.io) {
                        repository.savePrefs(snapshot)
                    }
                }
            }
        }

        fun updateAndApplyPrefs(
            next: AppReaderPrefs,
            preserveAnchor: Boolean = true,
            debounceMs: Long = 0L
        ) {
            val prev = prefs
            persistPrefs(next, debounceMs = debounceMs)
            if (next.brightnessFraction != prev.brightnessFraction) {
                applyWindowBrightness(next.brightnessFraction)
            }
            val book = activeBook ?: return
            if (!next.hasWebViewStyleChangeFrom(prev)) return
            styleVersion += 1
            val ver = styleVersion
            BookFlowApplication.recordBreadcrumb("style_apply", "v=$ver mode=${next.paginationMode.wireName} fs=${next.fontSizePx}")
            val engineSettings = buildEngineSettingsForChapter(next, book.id, currentChapterIdx)
            val targetPage = if (!preserveAnchor) currentPage else null
            val anchorSnapshot = if (preserveAnchor) lastAnchor else null
            uiRefs.pendingAnchorRestoreTarget = anchorSnapshot
            uiRefs.pendingAnchorRestoreOnLayout = preserveAnchor && anchorSnapshot != null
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
            val targetPage = if (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) null else currentPage
            uiRefs.pendingAnchorRestoreOnLayout = false
            uiRefs.pendingAnchorRestoreTarget = null
            uiRefs.owner?.applyStyle(engineSettings, styleVersion, targetPage, scrollToEnd = false)
        }

        fun accumulateElapsedReadingTime(pauseClock: Boolean) {
            val start = uiRefs.sessionSegmentStartMs
            if (uiRefs.sessionBookId != null && start > 0L) {
                val now = SystemClock.elapsedRealtime()
                val elapsedSec = ((now - start) / 1000L).coerceAtLeast(0L)
                if (elapsedSec > 0L) {
                    uiRefs.sessionSegmentStartMs = if (pauseClock) 0L else (start + elapsedSec * 1000L)
                    uiRefs.pendingReadingSeconds += elapsedSec
                    val todayKey = LocalDate.now().toString()
                    uiRefs.pendingDailySeconds[todayKey] =
                        (uiRefs.pendingDailySeconds[todayKey] ?: 0L) + elapsedSec
                } else if (pauseClock) {
                    uiRefs.sessionSegmentStartMs = 0L
                }
            } else if (pauseClock) {
                uiRefs.sessionSegmentStartMs = 0L
            }
        }

        fun flushActiveBookSession(
            persistToDisk: Boolean,
            pauseClock: Boolean = false,
            touchTimestamp: Boolean = true
        ) {
            accumulateElapsedReadingTime(pauseClock)
            val cur = activeBook ?: return
            val hasTimeDelta = uiRefs.pendingReadingSeconds > 0L
            val hasProgressDelta = uiRefs.dirtyProgress ||
                cur.lastChapterIndex != currentChapterIdx ||
                cur.lastPageIndex != currentPage ||
                cur.lastTotalPagesInChapter != totalPages
            if (!hasTimeDelta && !hasProgressDelta && !persistToDisk) return

            val extraSec = uiRefs.pendingReadingSeconds
            val nextDaily = if (uiRefs.pendingDailySeconds.isNotEmpty()) {
                cur.dailySeconds.toMutableMap().apply {
                    uiRefs.pendingDailySeconds.forEach { (day, sec) ->
                        this[day] = (this[day] ?: 0L) + sec
                    }
                }
            } else {
                cur.dailySeconds
            }
            val pct = computeOverallPercent(currentChapterIdx, chapterCount, currentPage, totalPages)
            val updated = cur.copy(
                lastChapterIndex = currentChapterIdx,
                lastPageIndex = currentPage,
                lastTotalPagesInChapter = totalPages,
                overallPercent = pct,
                lastReadAtMs = if (touchTimestamp || hasProgressDelta) System.currentTimeMillis() else cur.lastReadAtMs,
                readingSeconds = cur.readingSeconds + extraSec,
                dailySeconds = nextDaily
            )
            uiRefs.pendingReadingSeconds = 0L
            uiRefs.pendingDailySeconds.clear()
            uiRefs.dirtyProgress = false

            val nextList = books.map { if (it.id == updated.id) updated else it }
            activeBook = updated
            books = nextList
            if (persistToDisk) {
                scope.launch(dispatchers.io) { repository.saveBooks(nextList) }
            }
        }

        fun syncActiveBookProgress(persistToDisk: Boolean = false) {
            if (activeBook == null) return
            uiRefs.dirtyProgress = true
            if (persistToDisk) {
                flushActiveBookSession(persistToDisk = true, pauseClock = false)
            }
        }

        fun navigateChapter(
            idx: Int,
            startAtLastPage: Boolean = false,
            fragment: String? = null,
            explicitTargetPage: Int? = null,
            playEnterAnim: Boolean = true,
            forwardEnter: Boolean = !startAtLastPage,
            preserveTransitionHold: Boolean = false
        ) {
            val archive = activeArchive ?: return
            if (!preserveTransitionHold) {
                uiRefs.container?.transitionCoordinator?.cancel()
            }
            val clamped = idx.coerceIn(0, (archive.manifest.spine.size - 1).coerceAtLeast(0))
            currentChapterIdx = clamped
            detectedEpubCss = null
            lastAnchor = null
            uiRefs.pendingAnchorRestoreOnLayout = false
            uiRefs.pendingAnchorRestoreTarget = null
            selectedText = ""
            selectionBounds = null
            shareTextCandidate = null
            activeAnnotationPreview = null
            pullState = PullStateUpdate()
            pendingFragment = fragment?.ifBlank { null }
            pendingTargetPage = explicitTargetPage ?: if (startAtLastPage) Int.MAX_VALUE else 0
            pendingEnterAnimForward = if (playEnterAnim) forwardEnter else null
            BookFlowApplication.recordBreadcrumb("chapter_open", "ch=$clamped")
            uiRefs.owner?.loadChapter(clamped)
            syncActiveBookProgress(persistToDisk = true)
        }

        fun navigateChapterWithTransition(
            idx: Int,
            startAtLastPage: Boolean = false,
            forwardEnter: Boolean = !startAtLastPage
        ) {
            val container = uiRefs.container
            val useNativeHold = prefs.paginationMode != PaginationMode.VERTICAL_SCROLL &&
                prefs.transitionMode != PageTransitionMode.INSTANT &&
                container != null
            val held = if (useNativeHold) {
                container!!.beginChapterTransitionHold(prefs.transitionMode, forward = forwardEnter)
            } else {
                false
            }
            navigateChapter(
                idx = idx,
                startAtLastPage = startAtLastPage,
                playEnterAnim = !held,
                forwardEnter = forwardEnter,
                preserveTransitionHold = held
            )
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
                    navigateChapterWithTransition(currentChapterIdx + 1, startAtLastPage = false, forwardEnter = true)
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
                    navigateChapterWithTransition(currentChapterIdx - 1, startAtLastPage = true, forwardEnter = false)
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
            if (activeBook != null && activeBook?.id != record.id) {
                flushActiveBookSession(persistToDisk = true, pauseClock = true)
            }
            uiRefs.container?.transitionCoordinator?.cancel()
            uiRefs.benchJob?.cancel()
            isBenchmarkRunning = false
            autoScrollEnabled = false
            autoScrollPaused = false
            uiRefs.openBookJob?.cancel()
            uiRefs.openBookJob = scope.launch {
                runCatching {
                    val file = File(record.filePath)
                    val loaded = withContext(dispatchers.io) {
                        runCatching { File(filesDir, "pending_open_book_id.txt").writeText(record.id) }
                        if (!file.isFile) error("EPUB file not found on device.")
                        EpubStreamingParser.openSession(
                            epubFile = file,
                            bookId = record.id,
                            sourceUri = record.sourceUri,
                            knownSha256 = record.fileSha256.takeIf { it.isNotBlank() }
                        )
                    }
                    val updatedRecord = record.copy(
                        title = loaded.manifest.title,
                        author = loaded.manifest.author,
                        description = loaded.manifest.description,
                        language = loaded.manifest.language,
                        fileSha256 = loaded.manifest.fileSha256,
                        chapterCount = loaded.manifest.spine.size.coerceAtLeast(1),
                        lastReadAtMs = System.currentTimeMillis()
                    )
                    uiRefs.sessionBookId = updatedRecord.id
                    uiRefs.sessionSegmentStartMs = SystemClock.elapsedRealtime()
                    uiRefs.pendingReadingSeconds = 0L
                    uiRefs.pendingDailySeconds.clear()
                    uiRefs.dirtyProgress = false

                    activeBook = updatedRecord
                    isHydratingInitialState = false
                    detectedEpubCss = null
                    chromeVisible = false
                    settingsSheetOpen = false
                    tocDrawerOpen = false
                    showGlossaryDrawer = false
                    imageGalleryIndex = null
                    quoteShareText = null
                    shareTextCandidate = null
                    activeAnnotationPreview = null
                    noteDraftState = null
                    paragraphDraftState = null
                    selectedText = ""
                    selectionBounds = null
                    selectionParagraph = null
                    uiRefs.pendingAnchorRestoreOnLayout = false
                    uiRefs.pendingAnchorRestoreTarget = null
                    pullState = PullStateUpdate()
                    searchMatches = emptyList()
                    lastSearchedQuery = ""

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

                    // Lightweight entry-name listing; full reading-order scan runs lazily on gallery open (G-1)
                    bookImageRefs = emptyList()
                    bookFontInventory = null
                    bookImagePaths = withContext(dispatchers.io) { loaded.listImagePaths() }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    isHydratingInitialState = false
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
            flushActiveBookSession(persistToDisk = true, pauseClock = true)
            uiRefs.sessionBookId = null
            uiRefs.sessionSegmentStartMs = 0L
            uiRefs.pendingReadingSeconds = 0L
            uiRefs.pendingDailySeconds.clear()
            uiRefs.dirtyProgress = false
            chromeVisible = false
            settingsSheetOpen = false
            tocDrawerOpen = false
            showGlossaryDrawer = false
            imageGalleryIndex = null
            quoteShareText = null
            shareTextCandidate = null
            activeAnnotationPreview = null
            noteDraftState = null
            paragraphDraftState = null
            activeFootnote = null
            lookupTerm = null
            selectedText = ""
            selectionBounds = null
            selectionParagraph = null
            uiRefs.pendingAnchorRestoreOnLayout = false
            uiRefs.pendingAnchorRestoreTarget = null
            pullState = PullStateUpdate()
            bookImagePaths = emptyList()
            bookImageRefs = emptyList()
            bookFontInventory = null
            searchMatches = emptyList()
            lastSearchedQuery = ""
            applyWindowBrightness(-1f)
            activeBook = null
            detectedEpubCss = null
            uiRefs.container?.transitionCoordinator?.cancel()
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
                lastReadAtMs = 0L,
                fileSha256 = session.manifest.fileSha256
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

        fun importAndOpenEpubUri(uri: Uri, takePersistablePermission: Boolean) {
            scope.launch {
                isImporting = true
                runCatching {
                    if (takePersistablePermission) {
                        runCatching {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }
                    }
                    val importedRecord = withContext(dispatchers.io) {
                        repository.booksDir.mkdirs()
                        val tmp = File(repository.booksDir, "import-${System.currentTimeMillis()}.epub.tmp")
                        try {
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
                                addedAtMs = System.currentTimeMillis(),
                                fileSha256 = probe.manifest.fileSha256
                            )).copy(
                                title = probe.manifest.title,
                                author = probe.manifest.author,
                                description = probe.manifest.description,
                                filePath = finalFile.absolutePath,
                                coverPath = coverPath ?: prev?.coverPath,
                                fileSha256 = probe.manifest.fileSha256
                            )
                            probe.close()
                            record
                        } catch (t: Throwable) {
                            tmp.delete()
                            throw t
                        }
                    }
                    val nextBooks = listOf(importedRecord) + books.filterNot { it.id == importedRecord.id }
                    books = nextBooks
                    withContext(dispatchers.io) { repository.saveBooks(nextBooks) }
                    openBookRecord(importedRecord)
                }.onFailure { err ->
                    if (!takePersistablePermission) {
                        statusMessage = "Could not open file as EPUB"
                    } else {
                        fatalErrorText = err.stackTraceToString().take(2000)
                    }
                }
                isImporting = false
            }
        }

        val epubImportLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri != null) {
                importAndOpenEpubUri(uri, takePersistablePermission = true)
            }
        }

        val fontPickerMimeTypes = remember {
            arrayOf(
                "font/*",
                "application/font-sfnt",
                "application/x-font-ttf",
                "application/x-font-opentype",
                "application/octet-stream"
            )
        }
        val customFontLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    val fileName = queryUriDisplayName(this@PrototypeActivity, uri, "CustomFont.ttf")
                    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
                    if (ext !in setOf("ttf", "otf", "woff", "woff2")) {
                        statusMessage = "Unsupported font file (select .ttf, .otf, .woff, or .woff2)"
                        return@runCatching
                    }
                    val maxFontBytes = 30L * 1024L * 1024L
                    val bytes = withContext(dispatchers.io) {
                        val declaredLen = runCatching {
                            contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                        }.getOrDefault(-1L)
                        if (declaredLen > maxFontBytes) {
                            error("Font file exceeds 30 MB limit")
                        }
                        contentResolver.openInputStream(uri)?.use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buf = ByteArray(16 * 1024)
                            var total = 0L
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                total += read
                                if (total > maxFontBytes) {
                                    error("Font file exceeds 30 MB limit")
                                }
                                out.write(buf, 0, read)
                            }
                            out.toByteArray()
                        } ?: error("Unable to read font file")
                    }
                    if (!isValidFontBinary(bytes)) {
                        statusMessage = "Invalid or corrupted font binary (select a valid .ttf, .otf, .woff, or .woff2)"
                        return@runCatching
                    }
                    val savedFile = withContext(dispatchers.io) {
                        repository.saveCustomFontFile(fileName, bytes)
                    }
                    val mime = inferFontMimeType(fileName, bytes)
                    val cleanLabel = fileName.substringBeforeLast('.')
                        .replace(SEPARATOR_REGEX, " ")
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
                    val nextFonts = prefs.customFonts + newRecord
                    val rebuiltCss = withContext(dispatchers.io) { buildCustomFontsCss(nextFonts) }
                    uiRefs.cachedCustomFontsList = nextFonts
                    uiRefs.cachedCustomFontsCss = rebuiltCss
                    updateAndApplyPrefs(
                        prefs.copy(
                            customFonts = nextFonts,
                            fontId = fontId,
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

        val handleCustomTextureUri: (Uri?) -> Unit = { uri ->
            if (uri != null) {
                scope.launch {
                    runCatching {
                        val fileName = queryUriDisplayName(this@PrototypeActivity, uri, "texture.jpg")
                        val bytes = withContext(dispatchers.io) {
                            contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                ?: error("Unable to read image")
                        }
                        val savedFile = withContext(dispatchers.io) {
                            repository.saveCustomTextureFile(fileName, bytes)
                        }
                        updateAndApplyPrefs(
                            prefs.copy(
                                backgroundTexture = BackgroundTexturePreset.CUSTOM,
                                customTextureImagePath = savedFile.absolutePath
                            ),
                            preserveAnchor = false,
                            debounceMs = 0L
                        )
                        statusMessage = "Custom texture applied"
                    }.onFailure { err ->
                        statusMessage = "Texture import failed: ${err.message}"
                    }
                }
            }
        }

        val customTextureLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            handleCustomTextureUri(uri)
        }

        val fallbackTextureLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            handleCustomTextureUri(uri)
        }

        val exportBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                runCatching {
                    val json = withContext(dispatchers.io) {
                        repository.exportBackupJson(books, bookmarks, prefs, annotations, glossary, paragraphEdits)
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
                        repository.importFullBackupJson(raw, books, bookmarks, annotations, glossary, paragraphEdits)
                    }
                    books = imported.books
                    bookmarks = imported.bookmarks
                    annotations = imported.annotations
                    glossary = imported.glossary
                    paragraphEdits = imported.paragraphEdits
                    if (imported.prefs != null) {
                        persistPrefs(imported.prefs)
                    }
                    withContext(dispatchers.io) {
                        repository.saveBooks(imported.books)
                        repository.saveBookmarks(imported.bookmarks)
                        repository.saveAnnotations(imported.annotations)
                        repository.saveGlossary(imported.glossary)
                        repository.saveParagraphEdits(imported.paragraphEdits)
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
            val bookParaEdits = paragraphEdits.filter { it.enabled && it.bookId == targetBook.id }
            scope.launch {
                runCatching {
                    val res = withContext(dispatchers.io) {
                        val spineHrefByIdx = if (activeBook?.id == targetBook.id && activeArchive != null) {
                            activeArchive!!.manifest.spine.associate { it.index to it.href }
                        } else if (bookParaEdits.isNotEmpty()) {
                            runCatching {
                                EpubStreamingParser.openSession(
                                    epubFile = File(targetBook.filePath),
                                    bookId = targetBook.id,
                                    knownSha256 = targetBook.fileSha256.takeIf { it.isNotBlank() }
                                ).use { sess ->
                                    sess.manifest.spine.associate { it.index to it.href }
                                }
                            }.getOrDefault(emptyMap())
                        } else {
                            emptyMap()
                        }
                        val paraSpecs = bookParaEdits.map { edit ->
                            edit.toExportSpec(spineHrefByIdx[edit.chapterIndex])
                        }
                        val tempExport = File(cacheDir, "export-${System.currentTimeMillis()}.epub.tmp")
                        BookFlowApplication.recordBreadcrumb("export_start", "rules=${activeSpecs.size}")
                        try {
                            val exportResult = FileOutputStream(tempExport).use { out ->
                                EpubTermExportEngine.exportModifiedEpub(
                                    sourceEpub = File(targetBook.filePath),
                                    outputStream = out,
                                    rules = activeSpecs,
                                    paragraphEdits = paraSpecs
                                )
                            }
                            contentResolver.openOutputStream(uri)?.use { dest ->
                                tempExport.inputStream().use { src -> src.copyTo(dest) }
                            } ?: error("Unable to open destination EPUB stream")
                            exportResult
                        } finally {
                            tempExport.delete()
                        }
                    }
                    statusMessage = "Exported EPUB (${res.replacedParagraphs} paragraphs, ${res.totalReplacements} terms in ${res.modifiedEntryCount} chapters)"
                }.onFailure { err ->
                    fatalErrorText = err.stackTraceToString().take(1800)
                }
            }
        }

        fun shareBytesViaFileProvider(fileName: String, mimeType: String, bytes: ByteArray, chooserTitle: String) {
            scope.launch {
                runCatching {
                    val uri = withContext(dispatchers.io) {
                        val safe = fileName.replace(SAFE_FILENAME_REGEX, "_").ifBlank { "asset.bin" }
                        val dir = File(cacheDir, "shared_assets").apply { mkdirs() }
                        val target = File(dir, safe)
                        FileOutputStream(target).use { it.write(bytes) }
                        FileProvider.getUriForFile(this@PrototypeActivity, "${packageName}.fileprovider", target)
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newRawUri(null, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(intent, chooserTitle))
                }.onFailure { err ->
                    statusMessage = "Share failed: ${err.message}"
                }
            }
        }

        fun shareCurrentChapterFile(format: ChapterShareFormat, directTarget: ExternalAppTarget? = null) {
            val archive = activeArchive ?: return
            val bookOpen = activeBook ?: return
            val spineItem = archive.manifest.spine.getOrNull(currentChapterIdx) ?: return
            val chTitle = spineItem.title.ifBlank { "Chapter ${currentChapterIdx + 1}" }
            val activeSpecs = glossary
                .filter { it.enabled && (it.bookId == null || it.bookId == bookOpen.id) }
                .map {
                    TermReplacementSpec(
                        originalTerm = it.originalTerm,
                        replacementTerm = it.replacementTerm,
                        caseSensitive = it.caseSensitive,
                        wholeWord = it.wholeWord,
                        enabled = it.enabled
                    )
                }
            val chParaSpecs = paragraphEdits
                .filter { it.enabled && it.bookId == bookOpen.id && it.chapterIndex == currentChapterIdx }
                .map { it.toExportSpec(spineItem.href) }

            scope.launch {
                runCatching {
                    val fileUri = withContext(dispatchers.io) {
                        val rawBytes = archive.useRetained { it.readEntryBytes(spineItem.href) }
                            ?: error("Unable to read chapter bytes")
                        val rawXhtml = String(rawBytes, Charsets.UTF_8)
                        val contentText = when (format) {
                            ChapterShareFormat.TXT -> EpubTermExportEngine.extractChapterPlainText(
                                xhtml = rawXhtml,
                                rules = activeSpecs,
                                paragraphEdits = chParaSpecs,
                                chapterTitle = chTitle
                            )
                            ChapterShareFormat.HTML -> EpubTermExportEngine.prepareChapterHtmlForShare(
                                rawXhtml = rawXhtml,
                                rules = activeSpecs,
                                paragraphEdits = chParaSpecs
                            )
                        }
                        val slug = bookOpen.title
                            .replace(SLUG_REGEX, "_")
                            .trim('_')
                            .take(40)
                            .ifBlank { "chapter" }
                        val dir = File(cacheDir, "shared_chapters").apply { mkdirs() }
                        val outFile = File(dir, "${slug}_ch${currentChapterIdx + 1}.${format.extension}")
                        outFile.writeText(contentText, Charsets.UTF_8)
                        FileProvider.getUriForFile(this@PrototypeActivity, "${packageName}.fileprovider", outFile)
                    }
                    val subject = "${bookOpen.title} — $chTitle"
                    if (directTarget != null) {
                        val launched = ExternalShareHelper.launchFileTarget(
                            context = this@PrototypeActivity,
                            target = directTarget,
                            fileUri = fileUri,
                            mimeType = format.mimeType,
                            subject = subject
                        )
                        if (!launched) {
                            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                                type = format.mimeType
                                putExtra(Intent.EXTRA_STREAM, fileUri)
                                putExtra(Intent.EXTRA_SUBJECT, subject)
                                clipData = ClipData.newRawUri(subject, fileUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(fallbackIntent, "Share ${format.label}"))
                        }
                    } else {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = format.mimeType
                            putExtra(Intent.EXTRA_STREAM, fileUri)
                            putExtra(Intent.EXTRA_SUBJECT, subject)
                            clipData = ClipData.newRawUri(subject, fileUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(Intent.createChooser(intent, "Share ${format.label}"))
                    }
                    shareTextCandidate = null
                }.onFailure { err ->
                    statusMessage = "Chapter share failed: ${err.message}"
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
            val bookParaEdits = if (bookId != null) {
                paragraphEdits.filter { it.enabled && it.bookId == bookId }
            } else {
                emptyList()
            }
            uiRefs.searchJob?.cancel()
            uiRefs.searchJob = scope.launch {
                isSearching = true
                val matches = withContext(dispatchers.io) {
                    val compiledReplacer = if (activeSpecs.isEmpty()) {
                        null
                    } else {
                        EpubTermExportEngine.compileTermReplacer(activeSpecs)
                    }
                    val qLower = query.lowercase()
                    val found = mutableListOf<InBookSearchMatch>()
                    for (item in archive.manifest.spine) {
                        ensureActive()
                        val rawBytes = archive.readEntryBytes(item.href) ?: continue
                        val chParaSpecs = bookParaEdits
                            .filter { it.chapterIndex == item.index }
                            .map { it.toExportSpec(item.href) }
                        val xhtmlWithPara = if (chParaSpecs.isEmpty()) {
                            String(rawBytes, Charsets.UTF_8)
                        } else {
                            EpubTermExportEngine.replaceParagraphsInXhtml(
                                String(rawBytes, Charsets.UTF_8),
                                chParaSpecs
                            ).first
                        }
                        val rawPlain = xhtmlWithPara
                            .replace(TAG_STRIPPER_REGEX, " ")
                            .replace(WS_COLLAPSE_REGEX, " ")
                            .trim()
                        val plain = if (compiledReplacer == null) {
                            rawPlain
                        } else {
                            compiledReplacer.replacePlainText(rawPlain).first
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
                lastSearchedQuery = query.trim()
                isSearching = false
            }
        }

        LaunchedEffect(Unit) {
            val migrator = LegacyBookFlowMigrator(this@PrototypeActivity, filesDir)
            val initialBundle = withContext(dispatchers.io) {
                val crashFile = File(filesDir, "last_crash.txt")
                val seenFile = File(filesDir, "last_crash_seen_ts.txt")
                val crashText = if (crashFile.isFile) {
                    val mtime = crashFile.lastModified()
                    val seenTs = if (seenFile.isFile) seenFile.readText().trim().toLongOrNull() ?: 0L else 0L
                    if (mtime > seenTs) {
                        runCatching { seenFile.writeText(mtime.toString()) }
                        runCatching { crashFile.readText() }.getOrNull()
                    } else {
                        null
                    }
                } else null
                val pendingFile = File(filesDir, "pending_open_book_id.txt")
                val crashedId = if (pendingFile.isFile) {
                    runCatching { pendingFile.readText().trim().takeIf { it.isNotEmpty() } }.getOrNull()
                        .also { runCatching { pendingFile.delete() } }
                } else null
                val fonts = BundledFontCatalog.loadManifestFromAssets(this@PrototypeActivity)
                val loadedPrefs = repository.loadPrefs()
                val loadedFontsCss = buildCustomFontsCss(loadedPrefs.customFonts)
                val loadedBooks = repository.loadBooks()
                val loadedBookmarks = repository.loadBookmarks()
                val loadedAnnotations = repository.loadAnnotations()
                val loadedGlossary = repository.loadGlossary()
                val loadedParagraphEdits = repository.loadParagraphEdits()
                val preMigPhase = migrator.currentState().phase
                listOf(
                    crashText,
                    crashedId,
                    fonts,
                    loadedPrefs,
                    loadedFontsCss,
                    loadedBooks,
                    loadedBookmarks,
                    loadedAnnotations,
                    loadedGlossary,
                    preMigPhase,
                    loadedParagraphEdits
                )
            }

            val crashText = initialBundle[0] as String?
            val crashedBookId = initialBundle[1] as String?
            @Suppress("UNCHECKED_CAST")
            fontManifest = initialBundle[2] as List<BundledFontFamily>
            val hydratedPrefs = initialBundle[3] as AppReaderPrefs
            uiRefs.cachedCustomFontsList = hydratedPrefs.customFonts
            uiRefs.cachedCustomFontsCss = initialBundle[4] as String
            prefs = hydratedPrefs
            @Suppress("UNCHECKED_CAST")
            var resolvedBooks = initialBundle[5] as List<LocalBookRecord>
            books = resolvedBooks
            @Suppress("UNCHECKED_CAST")
            bookmarks = initialBundle[6] as List<BookmarkRecord>
            @Suppress("UNCHECKED_CAST")
            annotations = initialBundle[7] as List<AnnotationRecord>
            @Suppress("UNCHECKED_CAST")
            glossary = initialBundle[8] as List<GlossaryRuleRecord>
            val preMigPhase = initialBundle[9] as MigrationPhase
            @Suppress("UNCHECKED_CAST")
            paragraphEdits = initialBundle[10] as List<ParagraphEditRecord>
            if (crashText != null) fatalErrorText = crashText

            // Run idempotent, read-only v1.6.0 IndexedDB migration only if not yet settled
            if (preMigPhase != MigrationPhase.COMMITTED && preMigPhase != MigrationPhase.NO_LEGACY_DATA) {
                val migrationState = runCatching { migrator.runIfNeeded() }.getOrNull()
                if (migrationState?.phase == MigrationPhase.COMMITTED) {
                    val migratedBundle = withContext(dispatchers.io) {
                        val migPrefs = repository.loadPrefs()
                        listOf(
                            migPrefs,
                            buildCustomFontsCss(migPrefs.customFonts),
                            repository.loadBooks(),
                            repository.loadBookmarks(),
                            repository.loadAnnotations(),
                            repository.loadGlossary(),
                            repository.loadParagraphEdits()
                        )
                    }
                    val migPrefs = migratedBundle[0] as AppReaderPrefs
                    uiRefs.cachedCustomFontsList = migPrefs.customFonts
                    uiRefs.cachedCustomFontsCss = migratedBundle[1] as String
                    prefs = migPrefs
                    @Suppress("UNCHECKED_CAST")
                    resolvedBooks = migratedBundle[2] as List<LocalBookRecord>
                    books = resolvedBooks
                    @Suppress("UNCHECKED_CAST")
                    bookmarks = migratedBundle[3] as List<BookmarkRecord>
                    @Suppress("UNCHECKED_CAST")
                    annotations = migratedBundle[4] as List<AnnotationRecord>
                    @Suppress("UNCHECKED_CAST")
                    glossary = migratedBundle[5] as List<GlossaryRuleRecord>
                    @Suppress("UNCHECKED_CAST")
                    paragraphEdits = migratedBundle[6] as List<ParagraphEditRecord>
                }
            }

            // Reopen last read book via v1.6.0 resolveStartupBookTarget parity (graceful fallback to Bookshelf).
            // Skip auto-resume when launched directly to open an external EPUB from a file manager.
            val target = if (resolvedBooks.isNotEmpty() && activeBook == null && pendingExternalEpubUri == null) {
                withContext(dispatchers.io) {
                    resolveStartupBookTarget(
                        books = resolvedBooks,
                        explicitBookId = intent?.getStringExtra("openBookId"),
                        openLibraryOnly = intent?.getBooleanExtra("openLibraryOnly", false) == true,
                        skipBookId = crashedBookId,
                        isBookReadable = { File(it.filePath).isFile }
                    )
                }
            } else null

            if (target != null && activeBook == null) {
                openBookRecord(target, isStartupAutoResume = true)
            } else {
                isHydratingInitialState = false
            }
        }

        LaunchedEffect(pendingExternalEpubUri, isHydratingInitialState) {
            if (isHydratingInitialState) return@LaunchedEffect
            val incomingUri = pendingExternalEpubUri ?: return@LaunchedEffect
            pendingExternalEpubUri = null
            importAndOpenEpubUri(incomingUri, takePersistablePermission = false)
        }

        LaunchedEffect(activeBook?.id) {
            val currentId = activeBook?.id ?: return@LaunchedEffect
            if (uiRefs.sessionBookId != currentId) {
                uiRefs.sessionBookId = currentId
                uiRefs.sessionSegmentStartMs = SystemClock.elapsedRealtime()
                uiRefs.pendingReadingSeconds = 0L
                uiRefs.pendingDailySeconds.clear()
            } else if (uiRefs.sessionSegmentStartMs == 0L) {
                uiRefs.sessionSegmentStartMs = SystemClock.elapsedRealtime()
            }
            while (activeBook?.id == currentId) {
                delay(30_000L)
                flushActiveBookSession(persistToDisk = true, pauseClock = false, touchTimestamp = false)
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
            onActivityPauseFlush = {
                uiRefs.prefsPersistJob?.cancel()
                uiRefs.pendingPrefsSnapshot?.let { pending ->
                    uiRefs.pendingPrefsSnapshot = null
                    scope.launch(dispatchers.io) { repository.savePrefs(pending) }
                }
                flushActiveBookSession(persistToDisk = true, pauseClock = true)
            }
            onActivityResumeClock = {
                if (uiRefs.sessionBookId != null && uiRefs.sessionSegmentStartMs == 0L) {
                    uiRefs.sessionSegmentStartMs = SystemClock.elapsedRealtime()
                }
            }
            onSystemAutoBrightnessEnabled = {
                if (prefs.brightnessFraction >= 0f) {
                    val next = prefs.copy(brightnessFraction = -1f)
                    prefs = next
                    uiRefs.prefsPersistJob?.cancel()
                    uiRefs.pendingPrefsSnapshot = null
                    scope.launch(dispatchers.io) { repository.savePrefs(next) }
                }
                applyWindowBrightness(-1f)
            }
            onDispose {
                onActivityPauseFlush = null
                onActivityResumeClock = null
                onSystemAutoBrightnessEnabled = null
                uiRefs.benchJob?.cancel()
                uiRefs.openBookJob?.cancel()
                uiRefs.styleDebounceJob?.cancel()
                uiRefs.prefsPersistJob?.cancel()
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
                activeAnnotationPreview != null -> activeAnnotationPreview = null
                noteDraftState != null -> noteDraftState = null
                paragraphDraftState != null -> paragraphDraftState = null
                quoteShareText != null -> quoteShareText = null
                shareTextCandidate != null -> shareTextCandidate = null
                imageGalleryIndex != null -> imageGalleryIndex = null
                showGlossaryDrawer -> showGlossaryDrawer = false
                removeConfirmBook != null -> removeConfirmBook = null
                infoModalBook != null -> infoModalBook = null
                showFontLicenses -> showFontLicenses = false
                showCustomFontsModal -> showCustomFontsModal = false
                showAppThemeModal -> showAppThemeModal = false
                showLibrarySettingsModal -> showLibrarySettingsModal = false
                showAboutModal -> showAboutModal = false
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
                if (isHydratingInitialState) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(uiPalette.background)
                    )
                } else if (bookOpen == null) {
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
                            flushActiveBookSession(persistToDisk = false)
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
                        onOpenBookInfo = {
                            flushActiveBookSession(persistToDisk = false)
                            infoModalBook = it
                        },
                        onRequestRemoveBook = { removeConfirmBook = it },
                        onOpenCalendar = {
                            flushActiveBookSession(persistToDisk = false)
                            showCalendarModal = true
                        },
                        onOpenAppTheme = { showAppThemeModal = true },
                        onOpenFonts = { showCustomFontsModal = true },
                        onOpenLibrarySettings = { showLibrarySettingsModal = true },
                        onOpenAbout = { showAboutModal = true },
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
                        bookFontInventory = bookFontInventory,
                        customFontsCss = if (prefs.customFonts == uiRefs.cachedCustomFontsList) uiRefs.cachedCustomFontsCss else "",
                        activeArchive = activeArchive,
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
                        footnoteLabel = activeFootnote?.label,
                        footnoteBodyText = activeFootnote?.bodyText.orEmpty(),
                        footnoteAnchorBounds = activeFootnote?.bounds,
                        searchMatches = searchMatches,
                        lastSearchedQuery = lastSearchedQuery,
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
                                            val shouldRestoreAnchor = uiRefs.pendingAnchorRestoreOnLayout
                                            val anchorToRestore = uiRefs.pendingAnchorRestoreTarget ?: lastAnchor
                                            uiRefs.pendingAnchorRestoreOnLayout = false
                                            uiRefs.pendingAnchorRestoreTarget = null
                                            if (fragToApply != null && owner != null) {
                                                owner.goToAnchor(
                                                    DurableAnchor(elementPath = "root", elementId = fragToApply),
                                                    fragment = fragToApply
                                                )
                                            } else if (shouldRestoreAnchor && anchorToRestore != null && !hadPendingTarget && owner != null) {
                                                owner.goToAnchor(anchorToRestore, alignStart = true)
                                            } else if (mode == PaginationMode.PROTO_A_NATIVE_SCROLL && owner != null && container != null) {
                                                owner.scrollToPageNative(targetIdx, container.width)
                                            }

                                            val enterDir = pendingEnterAnimForward
                                            pendingEnterAnimForward = null
                                            if (container != null && container.hasPendingChapterTransition()) {
                                                if (owner != null) {
                                                    owner.whenNextVisualFrameReady {
                                                        container.revealPendingChapterTransition()
                                                    }
                                                } else {
                                                    container.revealPendingChapterTransition()
                                                }
                                            } else if (enterDir != null && owner != null && (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL || prefs.transitionMode != PageTransitionMode.INSTANT)) {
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
                                            bounds: SelectionBounds?,
                                            paragraph: SelectionParagraphInfo?
                                        ) {
                                            val cleaned = if (active) rawSelectedText.trim() else ""
                                            val normBounds = bounds?.let {
                                                SelectionBounds(
                                                    left = it.left.coerceIn(0f, 1f),
                                                    top = it.top.coerceIn(0f, 1f),
                                                    right = it.right.coerceIn(0f, 1f),
                                                    bottom = it.bottom.coerceIn(0f, 1f)
                                                )
                                            }
                                            selectedText = cleaned
                                            selectionBounds = normBounds
                                            selectionParagraph = if (active) paragraph else null
                                        }

                                        override fun onAnnotationTapped(annotationId: String) {
                                            val match = annotations.firstOrNull { it.id == annotationId } ?: return
                                            activeAnnotationPreview = match
                                        }

                                        override fun onFootnoteLinkTapped(
                                            href: String,
                                            label: String,
                                            inlineFootnoteHtml: String?,
                                            bounds: SelectionBounds?
                                        ) {
                                            activeFootnote = FootnotePopupState(
                                                href = href,
                                                label = label,
                                                bodyText = inlineFootnoteHtml.orEmpty(),
                                                bounds = bounds
                                            )
                                        }

                                        override fun onInternalLinkTapped(href: String) {
                                            val raw = href.trim()
                                            if (raw.isEmpty()) return
                                            val rawPath = raw.substringBefore('#').trim()
                                            val rawFrag = raw.substringAfter('#', "").ifBlank { null }
                                            val frag = rawFrag?.let {
                                                runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it)
                                            }
                                            if (rawPath.isEmpty()) {
                                                if (frag != null) {
                                                    uiRefs.owner?.goToAnchor(
                                                        DurableAnchor(elementPath = "root", elementId = frag),
                                                        fragment = frag
                                                    )
                                                }
                                                return
                                            }
                                            val archive = activeArchive ?: return
                                            val decodedPath = runCatching {
                                                URLDecoder.decode(rawPath, "UTF-8")
                                            }.getOrDefault(rawPath)
                                            val pathName = decodedPath.substringAfterLast('/')
                                            val spineMatch = archive.manifest.spine.firstOrNull {
                                                it.href.equals(decodedPath, ignoreCase = true) ||
                                                    it.href.equals(rawPath, ignoreCase = true) ||
                                                    it.href.substringAfterLast('/').equals(pathName, ignoreCase = true)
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
                                            } else if (frag != null) {
                                                uiRefs.owner?.goToAnchor(
                                                    DurableAnchor(elementPath = "root", elementId = frag),
                                                    fragment = frag
                                                )
                                            }
                                        }

                                        override fun onExternalLinkBlocked(url: String) {
                                            statusMessage = "External link blocked (offline security)"
                                        }

                                        override fun onRendererCrashed(didCrash: Boolean) {
                                            BookFlowApplication.recordBreadcrumb("renderer_crash", "didCrash=$didCrash ch=$currentChapterIdx")
                                            statusMessage = "Reader view crashed — recovering..."
                                            val container = uiRefs.container ?: return
                                            val owner = uiRefs.owner ?: return
                                            container.transitionCoordinator.cancel()
                                            runCatching {
                                                val recreated = owner.createWebView(container.context)
                                                container.attachWebView(recreated)
                                                pendingTargetPage = null
                                                uiRefs.pendingAnchorRestoreTarget = lastAnchor
                                                uiRefs.pendingAnchorRestoreOnLayout = lastAnchor != null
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
                                                            navigateChapterWithTransition(currentChapterIdx + 1, startAtLastPage = false, forwardEnter = true)
                                                        }
                                                    }
                                                    NineZoneAction.PREV_CHAPTER -> {
                                                        if (currentChapterIdx > 0) {
                                                            navigateChapterWithTransition(currentChapterIdx - 1, startAtLastPage = true, forwardEnter = false)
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
                                                            navigateChapterWithTransition(currentChapterIdx + 1, startAtLastPage = false, forwardEnter = true)
                                                        }
                                                    }
                                                    TapZoneChoice.PREV_CHAPTER -> {
                                                        if (currentChapterIdx > 0) {
                                                            navigateChapterWithTransition(currentChapterIdx - 1, startAtLastPage = true, forwardEnter = false)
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

                                            override fun canInteractiveTurn(forward: Boolean): Boolean {
                                                if (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) return false
                                                return if (forward) {
                                                    currentPage + 1 < totalPages || currentChapterIdx + 1 < chapterCount
                                                } else {
                                                    currentPage > 0 || currentChapterIdx > 0
                                                }
                                            }

                                            override fun isCrossChapterTurn(forward: Boolean): Boolean {
                                                if (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) return false
                                                return if (forward) {
                                                    currentPage + 1 >= totalPages && currentChapterIdx + 1 < chapterCount
                                                } else {
                                                    currentPage <= 0 && currentChapterIdx > 0
                                                }
                                            }

                                            override fun commitPageForDrag(forward: Boolean) {
                                                if (forward && currentPage + 1 >= totalPages && currentChapterIdx + 1 < chapterCount) {
                                                    navigateChapter(
                                                        idx = currentChapterIdx + 1,
                                                        startAtLastPage = false,
                                                        playEnterAnim = false,
                                                        forwardEnter = true,
                                                        preserveTransitionHold = true
                                                    )
                                                    return
                                                }
                                                if (!forward && currentPage <= 0 && currentChapterIdx > 0) {
                                                    navigateChapter(
                                                        idx = currentChapterIdx - 1,
                                                        startAtLastPage = true,
                                                        playEnterAnim = false,
                                                        forwardEnter = false,
                                                        preserveTransitionHold = true
                                                    )
                                                    return
                                                }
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

                                            override fun revertPageForDrag(forward: Boolean) {
                                                val restored = if (forward) (currentPage - 1) else (currentPage + 1)
                                                val clamped = restored.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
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
                                            override fun isOverlayOpen(): Boolean = overlayOpen || activeFootnote != null
                                            override fun currentPaginationMode(): PaginationMode = prefs.paginationMode
                                            override fun currentTransitionMode(): PageTransitionMode = prefs.transitionMode
                                            override fun currentAnimationSpeedMs(): Int = prefs.animationSpeedMs
                                            override fun currentReaderBgColorInt(): Int = parseHexColorInt(prefs.effectiveBgHex())
                                            override fun currentBrightness(): Float =
                                                if (prefs.brightnessFraction < 0f) {
                                                    readSystemBrightnessFraction(this@PrototypeActivity)
                                                } else {
                                                    prefs.brightnessFraction
                                                }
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
                                navigateChapterWithTransition(currentChapterIdx - 1, startAtLastPage = false, forwardEnter = false)
                            }
                        },
                        onNextChapter = {
                            if (currentChapterIdx + 1 < chapterCount) {
                                navigateChapterWithTransition(currentChapterIdx + 1, startAtLastPage = false, forwardEnter = true)
                            }
                        },
                        onJumpToChapter = { chIdx, frag ->
                            navigateChapter(chIdx, startAtLastPage = false, fragment = frag)
                        },
                        onRunSearch = { q -> runInBookSearch(q) },
                        onClearSearch = {
                            searchMatches = emptyList()
                            lastSearchedQuery = ""
                        },
                        onOpenBookInfo = {
                            flushActiveBookSession(persistToDisk = false)
                            infoModalBook = bookOpen
                        },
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
                            customFontLauncher.launch(fontPickerMimeTypes)
                        },
                        onDeleteCustomFont = { fontId ->
                            val victim = prefs.customFonts.firstOrNull { it.id == fontId }
                            if (victim != null) {
                                scope.launch {
                                    val nextFonts = prefs.customFonts.filterNot { it.id == fontId }
                                    val rebuiltCss = withContext(dispatchers.io) {
                                        repository.deleteCustomFontFile(victim.localPath)
                                        buildCustomFontsCss(nextFonts)
                                    }
                                    uiRefs.cachedCustomFontsList = nextFonts
                                    uiRefs.cachedCustomFontsCss = rebuiltCss
                                    val nextFontId = if (prefs.fontId == fontId) "epub-default" else prefs.fontId
                                    updateAndApplyPrefs(
                                        prefs.copy(customFonts = nextFonts, fontId = nextFontId),
                                        preserveAnchor = true,
                                        debounceMs = 0L
                                    )
                                }
                            }
                        },
                        onPickCustomTextureClick = {
                            try {
                                customTextureLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } catch (_: ActivityNotFoundException) {
                                fallbackTextureLauncher.launch("image/*")
                            }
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
                                selectionParagraph = null
                                uiRefs.owner?.clearSelection()
                            }
                        },
                        onEditParagraphSelection = {
                            val paraInfo = selectionParagraph
                            val fallbackQuote = selectedText.trim()
                            val rawOrig = paraInfo?.originalText?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackQuote
                            if (rawOrig.isNotBlank()) {
                                val elemPath = paraInfo?.elementPath?.takeIf { it.isNotBlank() }
                                    ?: (lastAnchor?.elementPath ?: "root")
                                val normOrig = rawOrig.replace(WS_NBSP_REGEX, " ").trim()
                                val existingPara = paragraphEdits.firstOrNull { rec ->
                                    rec.bookId == bookOpen.id &&
                                        rec.chapterIndex == currentChapterIdx &&
                                        ((elemPath != "root" && rec.elementPath == elemPath) ||
                                            rec.originalText.replace(WS_NBSP_REGEX, " ").trim() == normOrig)
                                }
                                val chHref = activeArchive?.manifest?.spine?.getOrNull(currentChapterIdx)?.href.orEmpty()
                                paragraphDraftState = ParagraphDraftState(
                                    existingId = existingPara?.id,
                                    bookId = bookOpen.id,
                                    chapterIndex = currentChapterIdx,
                                    chapterHref = existingPara?.chapterHref?.ifBlank { chHref } ?: chHref,
                                    chapterTitle = chapterTitle,
                                    elementPath = existingPara?.elementPath ?: elemPath,
                                    originalText = existingPara?.originalText ?: rawOrig,
                                    initialEditedText = existingPara?.editedText
                                        ?: paraInfo?.currentText?.takeIf { it.isNotBlank() }
                                        ?: rawOrig
                                )
                                selectedText = ""
                                selectionBounds = null
                                selectionParagraph = null
                                uiRefs.owner?.clearSelection()
                            }
                        },
                        onShareQuoteSelection = {
                            val quote = selectedText.trim()
                            if (quote.isNotBlank()) {
                                quoteShareText = quote
                                selectedText = ""
                                selectionBounds = null
                                selectionParagraph = null
                                uiRefs.owner?.clearSelection()
                            }
                        },
                        onShareTextSelection = {
                            val quote = selectedText.trim()
                            if (quote.isNotBlank()) {
                                shareSheetInitialMode = ShareSheetMode.SELECTION
                                shareTextCandidate = quote
                                selectedText = ""
                                selectionBounds = null
                                selectionParagraph = null
                                uiRefs.owner?.clearSelection()
                            }
                        },
                        onShareChapterSelection = {
                            shareSheetInitialMode = ShareSheetMode.CHAPTER_TXT
                            shareTextCandidate = selectedText.trim().ifBlank { chapterTitle }
                            selectedText = ""
                            selectionBounds = null
                            selectionParagraph = null
                            uiRefs.owner?.clearSelection()
                        },
                        onClearSelection = {
                            selectedText = ""
                            selectionBounds = null
                            selectionParagraph = null
                            uiRefs.owner?.clearSelection()
                        },
                        onRunBenchmark = {
                            isBenchmarkRunning = true
                            settingsSheetOpen = false
                            uiRefs.benchJob?.cancel()
                            uiRefs.benchJob = scope.launch {
                                val startedCollectorHere = startFrameMetricsCollector()
                                try {
                                    perfRecorder.reset()
                                    val isPaged = prefs.paginationMode != PaginationMode.VERTICAL_SCROLL
                                    val stepDelayMs = if (!isPaged || prefs.transitionMode == PageTransitionMode.INSTANT) {
                                        220L
                                    } else {
                                        (prefs.animationSpeedMs.toLong().coerceIn(150L, 1200L) + 60L)
                                    }
                                    val steps = minOf(25, (totalPages - 1).coerceAtLeast(10))
                                    for (step in 0 until steps) {
                                        perfRecorder.markTouchDown()
                                        val forward = if (!isPaged) {
                                            step % 2 == 0
                                        } else {
                                            currentPage + 1 < totalPages && (step % 2 == 0 || currentPage == 0)
                                        }
                                        turnPage(forward = forward)
                                        delay(stepDelayMs)
                                    }
                                    uiRefs.lastSeenPerfRevision = perfRecorder.revision
                                    metricsSnap = perfRecorder.snapshot()
                                    statusMessage = "25-turn benchmark complete"
                                } finally {
                                    if (startedCollectorHere) {
                                        stopFrameMetricsCollector()
                                    }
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
                        onDismissStatusMessage = { statusMessage = null },
                        onJumpToFootnoteSource = {
                            val fn = activeFootnote
                            activeFootnote = null
                            val href = fn?.href?.trim().orEmpty()
                            if (href.isNotEmpty()) {
                                val pathOnly = href.substringBefore('#').trim()
                                val frag = href.substringAfter('#', "").ifBlank { null }
                                if (pathOnly.isEmpty()) {
                                    if (frag != null) {
                                        uiRefs.owner?.goToAnchor(
                                            DurableAnchor(elementPath = "root", elementId = frag),
                                            fragment = frag
                                        )
                                    }
                                } else {
                                    val spine = activeArchive?.manifest?.spine.orEmpty()
                                    val pathName = pathOnly.substringAfterLast('/')
                                    val spineMatch = spine.firstOrNull {
                                        it.href.equals(pathOnly, ignoreCase = true) ||
                                            it.href.substringAfterLast('/').equals(pathName, ignoreCase = true)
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
                                    } else if (frag != null) {
                                        uiRefs.owner?.goToAnchor(
                                            DurableAnchor(elementPath = "root", elementId = frag),
                                            fragment = frag
                                        )
                                    }
                                }
                            }
                        },
                        onDismissFootnote = { activeFootnote = null }
                    )

                    LaunchedEffect(activeArchive, tocDrawerOpen, tocDrawerTab, imageGalleryIndex) {
                        val archive = activeArchive ?: return@LaunchedEffect
                        if (bookImageRefs.isNotEmpty()) return@LaunchedEffect
                        val needsOrderedGallery = (tocDrawerOpen && tocDrawerTab == 3) || imageGalleryIndex != null
                        if (!needsOrderedGallery) return@LaunchedEffect
                        val indexed = withContext(dispatchers.io) {
                            archive.buildImageGalleryIndex()
                        }
                        if (activeArchive === archive) {
                            bookImageRefs = indexed
                            if (indexed.isNotEmpty()) {
                                bookImagePaths = indexed.map { it.path }
                            }
                        }
                    }

                    LaunchedEffect(activeArchive, settingsSheetOpen, settingsTab, bookOpen.fileSha256, bookOpen.id) {
                        val archive = activeArchive ?: return@LaunchedEffect
                        if (bookFontInventory != null) return@LaunchedEffect
                        val bookKey = bookOpen.fileSha256.ifBlank { bookOpen.id }.lowercase()
                        val hasSavedMappings = prefs.fontRoleMappingsForBook(bookKey).isNotEmpty()
                        val needsRoles = (settingsSheetOpen && settingsTab == SettingsTabId.VISUAL) || hasSavedMappings
                        if (!needsRoles) return@LaunchedEffect
                        val inventory = withContext(dispatchers.io) {
                            archive.buildFontRoleInventory()
                        }
                        if (activeArchive === archive) {
                            bookFontInventory = inventory
                            if (hasSavedMappings && inventory.roles.isNotEmpty()) {
                                reapplyCurrentChapterDecorations()
                            }
                        }
                    }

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
                            imageRefs = bookImageRefs,
                            readImageBytes = { imgPath -> activeArchive?.readEntryBytes(imgPath) },
                            openImageStream = { imgPath -> activeArchive?.openEntryStream(imgPath) },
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
                            onGoToChapter = { chIdx ->
                                navigateChapter(chIdx, startAtLastPage = false)
                            },
                            onDismiss = { tocDrawerOpen = false }
                        )
                    }

                    if (showGlossaryDrawer) {
                        GlossaryDrawer(
                            bookId = bookOpen.id,
                            prefillOriginal = glossaryPrefill,
                            rules = glossary,
                            paragraphEdits = paragraphEdits,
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
                            onToggleParagraphEdit = { editId ->
                                val next = paragraphEdits.map {
                                    if (it.id == editId) it.copy(enabled = !it.enabled, updatedAtMs = System.currentTimeMillis()) else it
                                }
                                paragraphEdits = next
                                scope.launch(dispatchers.io) { repository.saveParagraphEdits(next) }
                                reapplyCurrentChapterDecorations()
                            },
                            onEditParagraphRecord = { rec ->
                                showGlossaryDrawer = false
                                paragraphDraftState = ParagraphDraftState(
                                    existingId = rec.id,
                                    bookId = rec.bookId,
                                    chapterIndex = rec.chapterIndex,
                                    chapterHref = rec.chapterHref,
                                    chapterTitle = rec.chapterTitle,
                                    elementPath = rec.elementPath,
                                    originalText = rec.originalText,
                                    initialEditedText = rec.editedText
                                )
                            },
                            onDeleteParagraphEdit = { editId ->
                                val next = paragraphEdits.filterNot { it.id == editId }
                                paragraphEdits = next
                                scope.launch(dispatchers.io) { repository.saveParagraphEdits(next) }
                                reapplyCurrentChapterDecorations()
                            },
                            onExportModifiedEpub = {
                                pendingModifiedEpubBook = bookOpen
                                val slug = bookOpen.title.replace(SAFE_FILENAME_REGEX, "_").ifBlank { "book" }
                                exportModifiedEpubLauncher.launch("${slug}_edited.epub")
                            },
                            onDismiss = { showGlossaryDrawer = false }
                        )
                    }

                    imageGalleryIndex?.let { startIdx ->
                        ImageGalleryModal(
                            bookTitle = bookOpen.title,
                            imagePaths = bookImagePaths,
                            imageRefs = bookImageRefs,
                            initialIndex = startIdx,
                            palette = uiPalette,
                            readImageBytes = { imgPath -> activeArchive?.readEntryBytes(imgPath) },
                            openImageStream = { imgPath -> activeArchive?.openEntryStream(imgPath) },
                            onGoToChapter = { chIdx ->
                                navigateChapter(chIdx, startAtLastPage = false)
                            },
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
                                val slug = bookOpen.title.replace(SAFE_FILENAME_REGEX, "_").ifBlank { "book" }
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
                                            saveImageBytesToMediaStoreOrPrivate(
                                                this@PrototypeActivity,
                                                "BookFlow_Quote_$stamp.png",
                                                "image/png",
                                                png
                                            )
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

                    activeAnnotationPreview?.let { ann ->
                        NotePopupModal(
                            annotation = ann,
                            palette = uiPalette,
                            onEdit = {
                                activeAnnotationPreview = null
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
                            onDelete = {
                                val nextList = annotations.filterNot { it.id == ann.id }
                                annotations = nextList
                                scope.launch(dispatchers.io) { repository.saveAnnotations(nextList) }
                                activeAnnotationPreview = null
                                reapplyCurrentChapterDecorations()
                                statusMessage = "Highlight deleted"
                            },
                            onDismiss = { activeAnnotationPreview = null }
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

                    lookupTerm?.let { term ->
                        val chapterMatches = remember(term, currentChapterIdx, activeArchive) {
                            val bytes = activeArchive?.manifest?.spine?.getOrNull(currentChapterIdx)
                                ?.let { activeArchive?.readEntryBytes(it.href) }
                            if (bytes == null) 0
                            else {
                                val plain = String(bytes, Charsets.UTF_8).replace(TAG_STRIPPER_REGEX, " ")
                                var count = 0
                                var fromIdx = 0
                                if (term.isNotEmpty()) {
                                    while (true) {
                                        val hit = plain.indexOf(term, fromIdx, ignoreCase = true)
                                        if (hit < 0) break
                                        count += 1
                                        fromIdx = hit + term.length
                                    }
                                }
                                count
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
                    paragraphDraftState?.let { draft ->
                        ParagraphEditorDialog(
                            bookTitle = bookOpen.title,
                            chapterTitle = draft.chapterTitle,
                            originalText = draft.originalText,
                            initialEditedText = draft.initialEditedText,
                            isExisting = draft.existingId != null,
                            palette = uiPalette,
                            onSave = { updatedText ->
                                val now = System.currentTimeMillis()
                                val nextList = if (draft.existingId != null) {
                                    paragraphEdits.map {
                                        if (it.id == draft.existingId) {
                                            it.copy(
                                                editedText = updatedText,
                                                enabled = true,
                                                updatedAtMs = now
                                            )
                                        } else it
                                    }
                                } else {
                                    val rec = ParagraphEditRecord(
                                        id = "pe-$now",
                                        bookId = draft.bookId,
                                        chapterIndex = draft.chapterIndex,
                                        chapterHref = draft.chapterHref,
                                        chapterTitle = draft.chapterTitle,
                                        elementPath = draft.elementPath,
                                        originalText = draft.originalText,
                                        editedText = updatedText,
                                        enabled = true,
                                        updatedAtMs = now
                                    )
                                    listOf(rec) + paragraphEdits
                                }
                                paragraphEdits = nextList
                                scope.launch(dispatchers.io) { repository.saveParagraphEdits(nextList) }
                                paragraphDraftState = null
                                reapplyCurrentChapterDecorations()
                                statusMessage = if (draft.existingId != null) "Paragraph edit updated" else "Paragraph edit saved"
                            },
                            onDelete = if (draft.existingId != null) {
                                {
                                    val nextList = paragraphEdits.filterNot { it.id == draft.existingId }
                                    paragraphEdits = nextList
                                    scope.launch(dispatchers.io) { repository.saveParagraphEdits(nextList) }
                                    paragraphDraftState = null
                                    reapplyCurrentChapterDecorations()
                                    statusMessage = "Paragraph reverted to original"
                                }
                            } else null,
                            onDismiss = { paragraphDraftState = null }
                        )
                    }

                    shareTextCandidate?.let { textToShare ->
                        ShareTextSheetDialog(
                            selectedText = textToShare,
                            palette = uiPalette,
                            chapterTitle = chapterTitle,
                            initialMode = shareSheetInitialMode,
                            onLaunchTarget = { target ->
                                val ok = ExternalShareHelper.launchTarget(this@PrototypeActivity, target, textToShare)
                                shareTextCandidate = null
                                if (!ok) {
                                    statusMessage = "Unable to open ${target.appLabel}"
                                }
                            },
                            onOpenQuoteCard = {
                                shareTextCandidate = null
                                quoteShareText = textToShare
                            },
                            onSystemShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, textToShare)
                                }
                                runCatching {
                                    startActivity(Intent.createChooser(intent, "Share text"))
                                }
                                shareTextCandidate = null
                            },
                            onLaunchFileTarget = { fmt, target ->
                                shareCurrentChapterFile(fmt, target)
                            },
                            onSystemShareChapterFile = { fmt ->
                                shareCurrentChapterFile(fmt, null)
                            },
                            onDismiss = { shareTextCandidate = null }
                        )
                    }
                }

                // Shared Modals (App Theme, Library Settings, About, Reading Calendar, Book Info, Font Licenses, Remove, Errors)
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

                if (showLibrarySettingsModal) {
                    LibrarySettingsModal(
                        prefs = prefs,
                        palette = uiPalette,
                        isDebugBuild = BuildConfig.DEBUG,
                        onExportBackupClick = {
                            flushActiveBookSession(persistToDisk = false)
                            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            exportBackupLauncher.launch("bookflow-backup-$dateStamp.json")
                        },
                        onImportBackupClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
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
                        },
                        onToggleDeveloperHud = { enabled ->
                            persistPrefs(prefs.copy(developerBenchmarkMode = enabled))
                        },
                        onDismiss = { showLibrarySettingsModal = false }
                    )
                }

                if (showAboutModal) {
                    var diagRunning by remember { mutableStateOf(false) }
                    var diagSummary by remember { mutableStateOf<String?>(null) }
                    var diagRevision by remember { mutableStateOf(0) }
                    val crashReports = remember(diagRevision) {
                        BookFlowApplication.listCrashReports(this@PrototypeActivity)
                    }
                    val lowMemoryExits = remember(diagRevision) {
                        BookFlowApplication.listLowMemoryExits(this@PrototypeActivity)
                    }
                    val latestHarnessReport = remember(diagRevision) {
                        BookFlowApplication.listHarnessReports(this@PrototypeActivity).firstOrNull()
                    }
                    AboutBookFlowModal(
                        fontCount = fontManifest.size,
                        palette = uiPalette,
                        onOpenFontLicenses = { showFontLicenses = true },
                        isDebugBuild = BuildConfig.DEBUG,
                        crashReports = crashReports,
                        lowMemoryExitCount = lowMemoryExits.size,
                        latestHarnessReport = latestHarnessReport,
                        isDiagnosticsRunning = diagRunning,
                        diagnosticsSummary = diagSummary,
                        onRunDiagnostics = {
                            if (diagRunning) return@AboutBookFlowModal
                            diagRunning = true
                            diagSummary = null
                            scope.launch {
                                val targetBook = activeBook ?: books.firstOrNull()
                                val bookFile = targetBook?.filePath?.let { File(it) }?.takeIf { it.isFile }
                                val expectedSpine = targetBook?.chapterCount?.takeIf { it > 0 }
                                val summary = withContext(dispatchers.io) {
                                    val checks = DiagnosticsHarness.runSelfChecks(
                                        cacheDir = cacheDir,
                                        activeBookFile = bookFile,
                                        expectedSpineCount = expectedSpine
                                    )
                                    val header = BookFlowApplication.buildReportHeader(
                                        context = this@PrototypeActivity,
                                        refreshRateHz = perfRecorder.snapshot().activeRefreshRateHz
                                    )
                                    val reportId = "${app.bookflow.core.common.DiagnosticReportWriter.HARNESS_PREFIX}${System.currentTimeMillis()}"
                                    app.bookflow.core.common.DiagnosticReportWriter.writeRetainedReportFiles(
                                        dir = BookFlowApplication.diagnosticsDir(this@PrototypeActivity),
                                        prefix = app.bookflow.core.common.DiagnosticReportWriter.HARNESS_PREFIX,
                                        baseName = reportId,
                                        jsonContent = app.bookflow.core.common.DiagnosticReportWriter.formatHarnessJson(
                                            header = header,
                                            scenarios = emptyList(),
                                            selfChecks = checks
                                        ),
                                        markdownContent = app.bookflow.core.common.DiagnosticReportWriter.formatHarnessMarkdown(
                                            header = header,
                                            scenarios = emptyList(),
                                            selfChecks = checks
                                        )
                                    )
                                    val passed = checks.count { it.passed }
                                    "Self-checks: $passed/${checks.size} passed · saved to diagnostics report"
                                }
                                diagSummary = summary
                                diagRevision += 1
                                diagRunning = false
                            }
                        },
                        onShareDiagnosticFile = { file, subject ->
                            BookFlowApplication.shareDiagnosticFile(this@PrototypeActivity, file, subject)
                        },
                        onDismiss = { showAboutModal = false }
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
                                .replace(LOWER_SLUG_REGEX, "_")
                                .trim('_')
                                .ifBlank { "bookflow_export" }
                            pendingModifiedEpubBook = fresh
                            infoModalBook = null
                            exportModifiedEpubLauncher.launch("${slug}_edited.epub")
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
                            val nextParaEdits = paragraphEdits.filterNot { it.bookId == target.id }
                            books = nextBooks
                            bookmarks = nextBookmarks
                            annotations = nextAnnotations
                            paragraphEdits = nextParaEdits
                            scope.launch(dispatchers.io) {
                                repository.deleteBookFiles(target)
                                repository.saveBooks(nextBooks)
                                repository.saveBookmarks(nextBookmarks)
                                repository.saveAnnotations(nextAnnotations)
                                repository.saveParagraphEdits(nextParaEdits)
                            }
                        },
                        onDismiss = { removeConfirmBook = null }
                    )
                }

                if (showCustomFontsModal) {
                    CustomFontsModal(
                        customFonts = prefs.customFonts,
                        bundledFontCount = fontManifest.size,
                        palette = uiPalette,
                        onImportFontClick = {
                            customFontLauncher.launch(fontPickerMimeTypes)
                        },
                        onDeleteCustomFont = { fontId ->
                            val victim = prefs.customFonts.firstOrNull { it.id == fontId }
                            if (victim != null) {
                                scope.launch {
                                    val nextFonts = prefs.customFonts.filterNot { it.id == fontId }
                                    val rebuiltCss = withContext(dispatchers.io) {
                                        repository.deleteCustomFontFile(victim.localPath)
                                        buildCustomFontsCss(nextFonts)
                                    }
                                    uiRefs.cachedCustomFontsList = nextFonts
                                    uiRefs.cachedCustomFontsCss = rebuiltCss
                                    val nextFontId = if (prefs.fontId == fontId) "epub-default" else prefs.fontId
                                    updateAndApplyPrefs(
                                        prefs.copy(customFonts = nextFonts, fontId = nextFontId),
                                        preserveAnchor = true,
                                        debounceMs = 0L
                                    )
                                }
                            }
                        },
                        onOpenFontLicenses = { showFontLicenses = true },
                        onDismiss = { showCustomFontsModal = false }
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

    companion object {
        private val TAG_STRIPPER_REGEX = Regex("<[^>]+>")
        private val WS_COLLAPSE_REGEX = Regex("\\s+")
        private val WS_NBSP_REGEX = Regex("[\\s\\u00A0]+")
        private val SAFE_FILENAME_REGEX = Regex("[^a-zA-Z0-9._-]")
        private val SLUG_REGEX = Regex("[^a-zA-Z0-9._-]+")
        private val SEPARATOR_REGEX = Regex("[_-]+")
        private val LOWER_SLUG_REGEX = Regex("[^a-z0-9]+")
    }
}
