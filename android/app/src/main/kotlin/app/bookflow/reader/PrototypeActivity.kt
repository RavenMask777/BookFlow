package app.bookflow.reader

import android.annotation.SuppressLint
import android.content.Intent
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.FrameMetrics
import android.view.KeyEvent
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.reader.controller.ReaderContainer
import app.bookflow.reader.controller.SystemBarsVisibility
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.PreferredLookupApp
import app.bookflow.reader.ui.BookFlowBitmapCache
import app.bookflow.reader.ui.resolveUiPalette
import app.bookflow.reader.webview.ReaderWebViewOwner

class PrototypeActivity : ComponentActivity() {

    private val dispatchers = AppDispatchers()
    private val perfRecorder = PerfRecorder()
    private lateinit var repository: LibraryRepository

    private var frameThread: HandlerThread? = null
    private var frameListener: Window.OnFrameMetricsAvailableListener? = null
    private var displayManager: DisplayManager? = null
    private var displayListener: DisplayManager.DisplayListener? = null
    @Volatile
    private var cachedRefreshRateHz: Float = 60f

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
    private var openedFromExternalIntent by mutableStateOf(false)

    companion object {
        private const val KEY_OPENED_FROM_EXTERNAL_INTENT = "bf_opened_from_external_intent"
    }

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

    private fun applyKeepScreenOn(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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
            val incoming = extractIncomingEpubUri(intent)
            pendingExternalEpubUri = incoming
            openedFromExternalIntent = incoming != null
        } else {
            openedFromExternalIntent = savedInstanceState.getBoolean(KEY_OPENED_FROM_EXTERNAL_INTENT, false)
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
            Box(modifier = Modifier.fillMaxSize().imePadding()) {
                BookFlowAppRoot()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_OPENED_FROM_EXTERNAL_INTENT, openedFromExternalIntent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIncomingEpubUri(intent)?.let { uri ->
            pendingExternalEpubUri = uri
            openedFromExternalIntent = true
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
            (d?.refreshRate?.takeIf { it.isFinite() && it > 1f } ?: 60f).also {
                cachedRefreshRateHz = it
            }
        }.getOrDefault(60f)

    private fun supportedRefreshRatesHz(): List<Float> =
        runCatching {
            val d = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            d?.supportedModes
                ?.mapNotNull { it.refreshRate.takeIf { hz -> hz.isFinite() && hz > 1f } }
                ?.distinct()
                ?.sorted()
                .orEmpty()
        }.getOrDefault(emptyList())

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

    private fun launchExternalTranslate(text: String): Boolean {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val translateIntent = Intent(Intent.ACTION_TRANSLATE).apply {
                putExtra(Intent.EXTRA_TEXT, cleaned)
            }
            if (translateIntent.resolveActivity(packageManager) != null) {
                runCatching { startActivity(translateIntent); return true }
            }
        }
        val processText = Intent(Intent.ACTION_PROCESS_TEXT).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_PROCESS_TEXT, cleaned)
            putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
        }
        if (processText.resolveActivity(packageManager) != null) {
            runCatching { startActivity(Intent.createChooser(processText, "Translate")); return true }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, cleaned)
        }
        runCatching { startActivity(Intent.createChooser(shareIntent, "Translate text")); return true }
        return false
    }

    // ComponentActivity inherits @RestrictTo(LIBRARY_GROUP_PREFIX) from androidx.core;
    // overriding Activity.dispatchKeyEvent is the standard Android API for volume-key page turns.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val container = activeContainer
        if (container != null && (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (container.dispatchKeyEvent(event)) return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun startFrameMetricsCollector(): Boolean {
        if (frameListener != null) return false
        var started = false
        runCatching {
            val initialHz = currentDisplayRefreshHz()
            perfRecorder.updateRefreshRate(initialHz)
            val thread = HandlerThread("bf-framemetrics").apply { start() }
            frameThread = thread
            val handler = Handler(thread.looper)

            val dm = getSystemService(DISPLAY_SERVICE) as? DisplayManager
            displayManager = dm
            val dListener = object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) = Unit
                override fun onDisplayRemoved(displayId: Int) = Unit
                override fun onDisplayChanged(displayId: Int) {
                    if (displayId == Display.DEFAULT_DISPLAY) {
                        val nextHz = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate
                        if (nextHz != null && nextHz.isFinite() && nextHz > 1f) {
                            cachedRefreshRateHz = nextHz
                            perfRecorder.updateRefreshRate(nextHz)
                        }
                    }
                }
            }
            displayListener = dListener
            dm?.registerDisplayListener(dListener, handler)

            val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
                val totalNs = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
                if (totalNs > 0L) {
                    val inputMs = metrics.getMetric(FrameMetrics.INPUT_HANDLING_DURATION).coerceAtLeast(0L) / 1_000_000.0
                    val animMs = metrics.getMetric(FrameMetrics.ANIMATION_DURATION).coerceAtLeast(0L) / 1_000_000.0
                    val layoutMs = metrics.getMetric(FrameMetrics.LAYOUT_MEASURE_DURATION).coerceAtLeast(0L) / 1_000_000.0
                    val drawMs = metrics.getMetric(FrameMetrics.DRAW_DURATION).coerceAtLeast(0L) / 1_000_000.0
                    val syncMs = metrics.getMetric(FrameMetrics.SYNC_DURATION).coerceAtLeast(0L) / 1_000_000.0
                    val cmdMs = metrics.getMetric(FrameMetrics.COMMAND_ISSUE_DURATION).coerceAtLeast(0L) / 1_000_000.0
                    val unkMs = metrics.getMetric(FrameMetrics.UNKNOWN_DELAY_DURATION).coerceAtLeast(0L) / 1_000_000.0
                    val isFirstDraw = metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L
                    val vsyncNs = metrics.getMetric(FrameMetrics.VSYNC_TIMESTAMP)
                    val overlapsCapture = vsyncNs > 0L &&
                        perfRecorder.overlapsCaptureWindow(vsyncNs, vsyncNs + totalNs)
                    perfRecorder.recordFrameMetrics(
                        totalMs = totalNs / 1_000_000.0,
                        refreshRateHz = cachedRefreshRateHz,
                        mainThreadMs = inputMs + animMs + layoutMs + drawMs,
                        syncMs = syncMs,
                        commandIssueMs = cmdMs,
                        unknownDelayMs = unkMs,
                        isFirstDraw = isFirstDraw,
                        isCaptureFrame = overlapsCapture
                    )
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
        displayListener?.let { dl ->
            runCatching { displayManager?.unregisterDisplayListener(dl) }
        }
        displayListener = null
        displayManager = null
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
        val uiRefs = remember { ReaderUiRefs() }

        val controller = remember(scope, libraryState, settingsDraft, readerUiState, uiRefs) {
            ReaderSessionController(
                context = this@PrototypeActivity,
                filesDir = filesDir,
                cacheDir = cacheDir,
                scope = scope,
                dispatchers = dispatchers,
                perfRecorder = perfRecorder,
                repository = repository,
                libraryState = libraryState,
                settingsDraft = settingsDraft,
                readerUiState = readerUiState,
                uiRefs = uiRefs,
                applyWindowBrightness = ::applyWindowBrightness,
                startFrameMetricsCollector = ::startFrameMetricsCollector,
                stopFrameMetricsCollector = ::stopFrameMetricsCollector,
                getSupportedRefreshRatesHz = ::supportedRefreshRatesHz,
                getActiveArchive = { activeArchive },
                setActiveArchive = { activeArchive = it },
                getActiveWebViewOwner = { activeWebViewOwner },
                setActiveWebViewOwner = { activeWebViewOwner = it },
                setActiveContainer = { activeContainer = it }
            )
        }

        DisposableEffect(controller) {
            onDispose { controller.releaseTts() }
        }

        val uiPalette by remember(settingsDraft) {
            derivedStateOf { resolveUiPalette(settingsDraft.prefs.uiTheme, this@PrototypeActivity) }
        }
        val inReader by remember(readerUiState) {
            derivedStateOf { readerUiState.activeBook != null }
        }
        val overlayOpen by remember(readerUiState, libraryState, settingsDraft) {
            derivedStateOf { readerUiState.hasOpenOverlay(libraryState, settingsDraft) }
        }

        val launchers = ImportFlow(
            controller = controller,
            isHydratingInitialState = libraryState.isHydratingInitialState,
            pendingExternalEpubUri = pendingExternalEpubUri,
            onClearPendingExternalEpubUri = { pendingExternalEpubUri = null }
        )

        BenchmarkFlow(
            inReader = inReader,
            developerBenchmarkMode = settingsDraft.prefs.developerBenchmarkMode,
            perfRecorder = perfRecorder,
            readerUiState = readerUiState,
            uiRefs = uiRefs,
            currentDisplayRefreshHz = ::currentDisplayRefreshHz
        )

        ReaderEffectsHost(
            context = this@PrototypeActivity,
            intent = intent,
            pendingExternalEpubUri = pendingExternalEpubUri,
            repository = repository,
            dispatchers = dispatchers,
            libraryState = libraryState,
            settingsDraft = settingsDraft,
            readerUiState = readerUiState,
            uiRefs = uiRefs,
            controller = controller,
            inReader = inReader,
            overlayOpen = overlayOpen,
            isLightPalette = uiPalette.isLight,
            applySystemBars = ::applySystemBars,
            applyWindowBrightness = ::applyWindowBrightness,
            applyKeepScreenOn = ::applyKeepScreenOn,
            registerLifecycleHooks = { onPauseFlush, onResumeClock, onAutoBrightnessEnabled ->
                onActivityPauseFlush = onPauseFlush
                onActivityResumeClock = onResumeClock
                onSystemAutoBrightnessEnabled = onAutoBrightnessEnabled
            }
        )

        BackHandler(enabled = overlayOpen || inReader) {
            when {
                readerUiState.fatalErrorText != null -> readerUiState.fatalErrorText = null
                settingsDraft.activeColorPickerTarget != null -> settingsDraft.activeColorPickerTarget = null
                readerUiState.activeFootnote != null -> readerUiState.activeFootnote = null
                readerUiState.activeImageLongPress != null -> readerUiState.activeImageLongPress = null
                readerUiState.activeEditProvenance != null -> readerUiState.activeEditProvenance = null
                readerUiState.pendingExportChangeReport != null -> {
                    readerUiState.pendingExportChangeReport = null
                    readerUiState.pendingModifiedEpubBook = null
                }
                readerUiState.bookToolsInitialTab != null -> readerUiState.bookToolsInitialTab = null
                readerUiState.lookupTerm != null -> readerUiState.lookupTerm = null
                readerUiState.activeAnnotationPreview != null -> readerUiState.activeAnnotationPreview = null
                readerUiState.noteDraftState != null -> readerUiState.noteDraftState = null
                readerUiState.paragraphDraftState != null -> readerUiState.paragraphDraftState = null
                readerUiState.quoteShareText != null -> readerUiState.quoteShareText = null
                readerUiState.shareTextCandidate != null -> readerUiState.shareTextCandidate = null
                readerUiState.imageGalleryIndex != null -> readerUiState.imageGalleryIndex = null
                readerUiState.showGlossaryDrawer -> readerUiState.showGlossaryDrawer = false
                libraryState.removeConfirmBook != null -> libraryState.removeConfirmBook = null
                libraryState.toolsModalRequest != null -> libraryState.toolsModalRequest = null
                libraryState.infoModalBook != null -> libraryState.infoModalBook = null
                libraryState.showFontLicenses -> libraryState.showFontLicenses = false
                libraryState.showCustomFontsModal -> libraryState.showCustomFontsModal = false
                libraryState.showAppThemeModal -> libraryState.showAppThemeModal = false
                libraryState.showLibrarySettingsModal -> libraryState.showLibrarySettingsModal = false
                libraryState.showAboutModal -> libraryState.showAboutModal = false
                libraryState.showCalendarModal -> libraryState.showCalendarModal = false
                readerUiState.tocDrawerOpen -> {
                    readerUiState.tocDrawerOpen = false
                    readerUiState.chromeVisible = false
                }
                settingsDraft.settingsSheetOpen -> {
                    settingsDraft.settingsSheetOpen = false
                    readerUiState.chromeVisible = false
                }
                readerUiState.activeBook != null -> {
                    val shouldFinishToCaller = openedFromExternalIntent
                    openedFromExternalIntent = false
                    controller.closeReaderToBookshelf()
                    if (shouldFinishToCaller) {
                        finish()
                    }
                }
            }
        }

        MaterialTheme(colorScheme = if (uiPalette.isLight) lightColorScheme() else darkColorScheme()) {
            Box(modifier = Modifier.fillMaxSize()) {
                val bookOpen = readerUiState.activeBook
                if (libraryState.isHydratingInitialState) {
                    Box(modifier = Modifier.fillMaxSize().background(uiPalette.background))
                } else if (bookOpen == null) {
                    BookshelfHost(
                        libraryState = libraryState,
                        settingsDraft = settingsDraft,
                        uiPalette = uiPalette,
                        repository = repository,
                        dispatchers = dispatchers,
                        controller = controller,
                        launchers = launchers,
                        onClearExternalLaunch = { openedFromExternalIntent = false }
                    )
                } else {
                    val chapterTitle = activeArchive?.manifest?.spine
                        ?.getOrNull(readerUiState.currentChapterIdx)?.title
                        ?: "Chapter ${readerUiState.currentChapterIdx + 1}"

                    ReaderChrome(
                        context = this@PrototypeActivity,
                        filesDir = filesDir,
                        bookOpen = bookOpen,
                        chapterTitle = chapterTitle,
                        activeArchive = activeArchive,
                        libraryState = libraryState,
                        settingsDraft = settingsDraft,
                        readerUiState = readerUiState,
                        uiRefs = uiRefs,
                        uiPalette = uiPalette,
                        perfRecorder = perfRecorder,
                        dispatchers = dispatchers,
                        controller = controller,
                        launchers = launchers,
                        applyWindowBrightness = ::applyWindowBrightness,
                        getActiveArchive = { activeArchive },
                        setActiveWebViewOwner = { activeWebViewOwner = it },
                        setActiveContainer = { activeContainer = it },
                        launchExternalTranslate = ::launchExternalTranslate,
                        onClearExternalLaunch = { openedFromExternalIntent = false }
                    )

                    DrawersHost(
                        bookOpen = bookOpen,
                        activeArchive = activeArchive,
                        settingsDraft = settingsDraft,
                        readerUiState = readerUiState,
                        uiRefs = uiRefs,
                        uiPalette = uiPalette,
                        repository = repository,
                        dispatchers = dispatchers,
                        controller = controller,
                        launchers = launchers
                    )

                    SheetsHost(
                        context = this@PrototypeActivity,
                        bookOpen = bookOpen,
                        chapterTitle = chapterTitle,
                        activeArchive = activeArchive,
                        settingsDraft = settingsDraft,
                        readerUiState = readerUiState,
                        uiPalette = uiPalette,
                        repository = repository,
                        dispatchers = dispatchers,
                        controller = controller,
                        launchers = launchers,
                        launchExternalDictionaryLookup = ::launchExternalDictionaryLookup
                    )
                }

                ModalsHost(
                    context = this@PrototypeActivity,
                    cacheDir = cacheDir,
                    libraryState = libraryState,
                    settingsDraft = settingsDraft,
                    readerUiState = readerUiState,
                    uiPalette = uiPalette,
                    repository = repository,
                    perfRecorder = perfRecorder,
                    dispatchers = dispatchers,
                    controller = controller,
                    launchers = launchers
                )
            }
        }
    }
}
