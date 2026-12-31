package app.bookflow.reader

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import app.bookflow.core.book.BlockOverride
import app.bookflow.core.book.BookPipeline
import app.bookflow.core.book.BookSearchEngine
import app.bookflow.core.book.GlossaryTransferEngine
import app.bookflow.core.book.ReadingNotesExporter
import app.bookflow.core.book.TermRule
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.common.DiagnosticReportWriter
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.model.DurableAnchor
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.controller.ReaderContainer
import app.bookflow.reader.controller.SystemBarPolicy
import app.bookflow.reader.controller.SystemBarsVisibility
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.ExternalShareHelper
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.ParagraphEditRecord
import app.bookflow.reader.data.PreferredLookupApp
import app.bookflow.reader.data.buildCustomFontsCss
import app.bookflow.reader.data.buildEngineTapZoneGrid
import app.bookflow.reader.data.computeOverallPercent
import app.bookflow.reader.ui.AboutBookFlowModal
import app.bookflow.reader.ui.AppThemeModal
import app.bookflow.reader.ui.BookInfoModal
import app.bookflow.reader.ui.BookshelfScreen
import app.bookflow.reader.ui.BookToolsModal
import app.bookflow.reader.ui.ColorSlotTarget
import app.bookflow.reader.ui.CustomFontsModal
import app.bookflow.reader.ui.DictionaryLookupDialog
import app.bookflow.reader.ui.EditProvenanceDialog
import app.bookflow.reader.ui.ErrorDetailDialog
import app.bookflow.reader.ui.ExportChangeReportDialog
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
import app.bookflow.reader.ui.ReaderSettingsMiscActions
import app.bookflow.reader.ui.ReadingCalendarModal
import app.bookflow.reader.ui.RemoveBookConfirmDialog
import app.bookflow.reader.ui.SettingsTabId
import app.bookflow.reader.ui.ShareTextSheetDialog
import app.bookflow.reader.ui.TocAndBookmarksDrawer
import app.bookflow.reader.ui.ResolvedUiPalette
import app.bookflow.reader.webview.ReaderWebViewOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal class ReaderLaunchers(
    val fontPickerMimeTypes: Array<String>,
    val epubImport: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val customFont: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val customTexture: ManagedActivityResultLauncher<PickVisualMediaRequest, Uri?>,
    val fallbackTexture: ManagedActivityResultLauncher<String, Uri?>,
    val exportBackup: ManagedActivityResultLauncher<String, Uri?>,
    val importBackup: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val saveGalleryImage: ManagedActivityResultLauncher<String, Uri?>,
    val exportAllImagesZip: ManagedActivityResultLauncher<String, Uri?>,
    val exportModifiedEpub: ManagedActivityResultLauncher<String, Uri?>,
    val exportGlossary: ManagedActivityResultLauncher<String, Uri?>,
    val importGlossary: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val exportNotes: ManagedActivityResultLauncher<String, Uri?>
) {
    fun launchExportBackup() {
        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        exportBackup.launch("bookflow-backup-$dateStamp.json")
    }

    fun launchCustomTexturePicker() {
        try {
            customTexture.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            fallbackTexture.launch("image/*")
        }
    }
}

/**
 * Owns all document/media ActivityResult launchers and incoming external EPUB URI import handling.
 */
@Composable
internal fun ImportFlow(
    controller: ReaderSessionController,
    isHydratingInitialState: Boolean,
    pendingExternalEpubUri: Uri?,
    onClearPendingExternalEpubUri: () -> Unit
): ReaderLaunchers {
    val epubImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            controller.importAndOpenEpubUri(uri, takePersistablePermission = true)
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
    ) { uri: Uri? -> controller.handleCustomFontUri(uri) }

    val customTextureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? -> controller.handleCustomTextureUri(uri) }

    val fallbackTextureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? -> controller.handleCustomTextureUri(uri) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? -> controller.handleExportBackupUri(uri) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> controller.handleImportBackupUri(uri) }

    val saveGalleryImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? -> controller.handleSaveGalleryImageUri(uri) }

    val exportAllImagesZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? -> controller.handleExportAllImagesZipUri(uri) }

    val exportModifiedEpubLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/epub+zip")
    ) { uri: Uri? -> controller.handleExportModifiedEpubUri(uri) }

    val exportGlossaryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? -> controller.handleExportGlossaryUri(uri) }

    val importGlossaryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> controller.handleImportGlossaryUri(uri) }

    val exportNotesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? -> controller.handleExportNotesUri(uri) }

    LaunchedEffect(pendingExternalEpubUri, isHydratingInitialState) {
        if (isHydratingInitialState) return@LaunchedEffect
        val incomingUri = pendingExternalEpubUri ?: return@LaunchedEffect
        onClearPendingExternalEpubUri()
        controller.importAndOpenEpubUri(incomingUri, takePersistablePermission = false)
    }

    return remember(
        fontPickerMimeTypes,
        epubImportLauncher,
        customFontLauncher,
        customTextureLauncher,
        fallbackTextureLauncher,
        exportBackupLauncher,
        importBackupLauncher,
        saveGalleryImageLauncher,
        exportAllImagesZipLauncher,
        exportModifiedEpubLauncher,
        exportGlossaryLauncher,
        importGlossaryLauncher,
        exportNotesLauncher
    ) {
        ReaderLaunchers(
            fontPickerMimeTypes = fontPickerMimeTypes,
            epubImport = epubImportLauncher,
            customFont = customFontLauncher,
            customTexture = customTextureLauncher,
            fallbackTexture = fallbackTextureLauncher,
            exportBackup = exportBackupLauncher,
            importBackup = importBackupLauncher,
            saveGalleryImage = saveGalleryImageLauncher,
            exportAllImagesZip = exportAllImagesZipLauncher,
            exportModifiedEpub = exportModifiedEpubLauncher,
            exportGlossary = exportGlossaryLauncher,
            importGlossary = importGlossaryLauncher,
            exportNotes = exportNotesLauncher
        )
    }
}

/**
 * Polls `PerfRecorder` snapshots only while the reader and developer benchmark HUD are active.
 */
@Composable
internal fun BenchmarkFlow(
    inReader: Boolean,
    developerBenchmarkMode: Boolean,
    perfRecorder: PerfRecorder,
    readerUiState: ReaderUiState,
    uiRefs: ReaderUiRefs,
    currentDisplayRefreshHz: () -> Float
) {
    val scope = rememberCoroutineScope()
    DisposableEffect(inReader, developerBenchmarkMode) {
        val job = if (inReader && developerBenchmarkMode) {
            scope.launch {
                while (true) {
                    perfRecorder.updateRefreshRate(currentDisplayRefreshHz())
                    val rev = perfRecorder.revision
                    if (rev != uiRefs.lastSeenPerfRevision) {
                        uiRefs.lastSeenPerfRevision = rev
                        readerUiState.metricsSnap = perfRecorder.snapshot()
                    }
                    delay(250L)
                }
            }
        } else null
        onDispose {
            job?.cancel()
        }
    }
}

@Composable
internal fun BookshelfHost(
    libraryState: LibraryState,
    settingsDraft: SettingsDraft,
    uiPalette: ResolvedUiPalette,
    repository: LibraryRepository,
    dispatchers: AppDispatchers,
    controller: ReaderSessionController,
    launchers: ReaderLaunchers,
    onClearExternalLaunch: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    BookshelfScreen(
        books = libraryState.books,
        prefs = settingsDraft.prefs,
        palette = uiPalette,
        isImporting = libraryState.isImporting,
        onOpenBook = {
            onClearExternalLaunch()
            controller.openBookRecord(it)
        },
        onOpenCorpus = {
            onClearExternalLaunch()
            controller.openBuiltInCorpus(it)
        },
        onLoadAllCorpus = { controller.loadAllBuiltInCorpus() },
        onImportEpubClick = {
            launchers.epubImport.launch(arrayOf("application/epub+zip", "*/*"))
        },
        onExportBackupClick = {
            controller.flushActiveBookSession(persistToDisk = false)
            launchers.launchExportBackup()
        },
        onImportBackupClick = {
            launchers.importBackup.launch(arrayOf("application/json", "*/*"))
        },
        onToggleFavorite = { target ->
            val nextBooks = libraryState.books.map {
                if (it.id == target.id) it.copy(isFavorite = !it.isFavorite) else it
            }
            libraryState.books = nextBooks
            scope.launch(dispatchers.ioWrite) { repository.saveBooks(nextBooks) }
        },
        onOpenBookInfo = {
            controller.flushActiveBookSession(persistToDisk = false)
            libraryState.infoModalBook = it
        },
        onOpenBookTools = { target, tab ->
            controller.flushActiveBookSession(persistToDisk = false)
            libraryState.toolsModalRequest = target to tab
        },
        onRequestRemoveBook = { libraryState.removeConfirmBook = it },
        onOpenCalendar = {
            controller.flushActiveBookSession(persistToDisk = false)
            libraryState.showCalendarModal = true
        },
        onOpenAppTheme = { libraryState.showAppThemeModal = true },
        onOpenFonts = { libraryState.showCustomFontsModal = true },
        onOpenLibrarySettings = { libraryState.showLibrarySettingsModal = true },
        onOpenAbout = { libraryState.showAboutModal = true },
        onOpenFontLicenses = { libraryState.showFontLicenses = true },
        onToggleDeveloperHud = { enabled ->
            controller.persistPrefs(settingsDraft.prefs.copy(developerBenchmarkMode = enabled))
        },
        onChangeShelfFilter = { nextFilter ->
            controller.persistPrefs(settingsDraft.prefs.copy(shelfFilter = nextFilter))
        },
        onChangeShelfSort = { nextSort ->
            controller.persistPrefs(settingsDraft.prefs.copy(shelfSort = nextSort))
        },
        onChangeShelfGroupBySeries = { grouped ->
            controller.persistPrefs(settingsDraft.prefs.copy(shelfGroupBySeries = grouped))
        },
        onChangeShelfViewMode = { grid ->
            controller.persistPrefs(settingsDraft.prefs.copy(shelfIsGridView = grid))
        },
        onBatchExportBooks = { ids ->
            controller.flushActiveBookSession(persistToDisk = false)
            libraryState.pendingExportBookIds = ids
            launchers.launchExportBackup()
        },
        onBatchRemoveBooks = { ids ->
            controller.removeBooksByIds(ids)
        },
        onRunLegacyMigration = { controller.runLegacyMigration() }
    )
}

/**
 * Active reading chrome, WebView hosting via named listener classes, and lazy archive indexing.
 */
@Composable
internal fun ReaderChrome(
    context: Context,
    filesDir: File,
    bookOpen: LocalBookRecord,
    chapterTitle: String,
    activeArchive: EpubArchiveSession?,
    libraryState: LibraryState,
    settingsDraft: SettingsDraft,
    readerUiState: ReaderUiState,
    uiRefs: ReaderUiRefs,
    uiPalette: ResolvedUiPalette,
    perfRecorder: PerfRecorder,
    dispatchers: AppDispatchers,
    controller: ReaderSessionController,
    launchers: ReaderLaunchers,
    applyWindowBrightness: (Float) -> Unit,
    getActiveArchive: () -> EpubArchiveSession?,
    setActiveWebViewOwner: (ReaderWebViewOwner?) -> Unit,
    setActiveContainer: (ReaderContainer?) -> Unit,
    launchExternalTranslate: (String) -> Boolean = { false },
    onClearExternalLaunch: () -> Unit = {}
) {
    val bookmarkedHere by remember(readerUiState, bookOpen.id) {
        derivedStateOf {
            readerUiState.bookmarks.any {
                it.bookId == bookOpen.id &&
                    it.chapterIndex == readerUiState.currentChapterIdx &&
                    it.pageIndex == readerUiState.currentPage
            }
        }
    }
    val overallPct by remember(readerUiState) {
        derivedStateOf {
            computeOverallPercent(
                readerUiState.currentChapterIdx,
                readerUiState.chapterCount,
                readerUiState.currentPage,
                readerUiState.totalPages
            )
        }
    }
    val resolvedCustomFontsCss = if (settingsDraft.prefs.customFonts == uiRefs.cachedCustomFontsList) {
        uiRefs.cachedCustomFontsCss
    } else {
        ""
    }

    LaunchedEffect(activeArchive, readerUiState.tocDrawerOpen, readerUiState.tocDrawerTab, readerUiState.imageGalleryIndex) {
        val archive = activeArchive ?: return@LaunchedEffect
        if (readerUiState.bookImageRefs.isNotEmpty()) return@LaunchedEffect
        val needsOrderedGallery = (readerUiState.tocDrawerOpen && readerUiState.tocDrawerTab == 3) ||
            readerUiState.imageGalleryIndex != null
        if (!needsOrderedGallery) return@LaunchedEffect
        val indexed = withContext(dispatchers.io) { archive.buildImageGalleryIndex() }
        if (getActiveArchive() === archive) {
            readerUiState.bookImageRefs = indexed
            if (indexed.isNotEmpty()) {
                readerUiState.bookImagePaths = indexed.map { it.path }
            }
        }
    }

    LaunchedEffect(
        activeArchive,
        settingsDraft.settingsSheetOpen,
        settingsDraft.settingsTab,
        bookOpen.fileSha256,
        bookOpen.id
    ) {
        val archive = activeArchive ?: return@LaunchedEffect
        if (readerUiState.bookFontInventory != null) return@LaunchedEffect
        val bookKey = bookOpen.fileSha256.ifBlank { bookOpen.id }.lowercase()
        val hasSavedMappings = settingsDraft.prefs.fontRoleMappingsForBook(bookKey).isNotEmpty()
        val needsRoles = (settingsDraft.settingsSheetOpen && settingsDraft.settingsTab == SettingsTabId.VISUAL) || hasSavedMappings
        if (!needsRoles) return@LaunchedEffect
        val inventory = withContext(dispatchers.io) { archive.buildFontRoleInventory() }
        if (getActiveArchive() === archive) {
            readerUiState.bookFontInventory = inventory
            if (hasSavedMappings && inventory.roles.isNotEmpty()) {
                controller.reapplyCurrentChapterDecorations()
            }
        }
    }

    ReaderScreen(
        book = bookOpen,
        prefs = settingsDraft.prefs,
        palette = uiPalette,
        fontManifest = libraryState.fontManifest,
        detectedEpubCss = settingsDraft.detectedEpubCss,
        bookFontInventory = readerUiState.bookFontInventory,
        customFontsCss = resolvedCustomFontsCss,
        activeArchive = activeArchive,
        currentChapterIndex = readerUiState.currentChapterIdx,
        currentChapterTitle = chapterTitle,
        chapterCount = readerUiState.chapterCount,
        currentPage = readerUiState.currentPage,
        totalPages = readerUiState.totalPages,
        overallPercent = overallPct,
        batteryPercent = readerUiState.batteryPercent,
        isCurrentPageBookmarked = bookmarkedHere,
        chromeVisible = readerUiState.chromeVisible,
        settingsSheetOpen = settingsDraft.settingsSheetOpen,
        settingsTab = settingsDraft.settingsTab,
        tocDrawerOpen = readerUiState.tocDrawerOpen,
        autoScrollEnabled = readerUiState.autoScrollEnabled,
        autoScrollPaused = readerUiState.autoScrollPaused,
        pullState = readerUiState.pullState,
        edgeHudText = readerUiState.edgeHudText,
        selectedText = readerUiState.selectedText,
        selectionBounds = readerUiState.selectionBounds,
        footnoteLabel = readerUiState.activeFootnote?.label,
        footnoteBodyText = readerUiState.activeFootnote?.bodyText.orEmpty(),
        footnoteAnchorBounds = readerUiState.activeFootnote?.bounds,
        searchMatches = readerUiState.searchMatches,
        lastSearchedQuery = readerUiState.lastSearchedQuery,
        isSearching = readerUiState.isSearching,
        searchCaseSensitive = readerUiState.searchCaseSensitive,
        searchWholeWord = readerUiState.searchWholeWord,
        searchCurrentChapterOnly = readerUiState.searchCurrentChapterOnly,
        searchTruncated = readerUiState.searchTruncated,
        recentSearches = readerUiState.recentSearches,
        activeSearchMatchIndex = readerUiState.activeSearchMatchIndex,
        searchOpenRequestSeq = readerUiState.searchOpenRequestSeq,
        searchQueryPrefill = readerUiState.searchQueryPrefill,
        searchProgressText = readerUiState.searchProgressText,
        metricsSnap = readerUiState.metricsSnap,
        isBenchmarkRunning = readerUiState.isBenchmarkRunning,
        statusMessage = readerUiState.statusMessage,
        bookmarkChapters = remember(readerUiState.bookmarks, bookOpen.id) {
            readerUiState.bookmarks.filter { it.bookId == bookOpen.id }.map { it.chapterIndex }
        },
        editedChapters = remember(readerUiState.paragraphEdits, bookOpen.id) {
            readerUiState.paragraphEdits.filter { it.enabled && it.bookId == bookOpen.id }.map { it.chapterIndex }
        },
        webViewContent = {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                update = { container ->
                    container.updateTapGrid(
                        buildEngineTapZoneGrid(settingsDraft.prefs.tapZonesForMode(settingsDraft.prefs.paginationMode))
                    )
                },
                factory = { ctx ->
                    val callbacks = AppReaderWebViewCallbacks(
                        filesDir = filesDir,
                        perfRecorder = perfRecorder,
                        libraryState = libraryState,
                        settingsDraft = settingsDraft,
                        readerUiState = readerUiState,
                        uiRefs = uiRefs,
                        controller = controller,
                        getActiveArchive = getActiveArchive
                    )
                    val owner = ReaderWebViewOwner(ctx, perfRecorder, callbacks)
                    readerUiState.webViewInfo = owner.getWebViewPackageVersion()
                    getActiveArchive()?.let { owner.bindArchiveSession(it) }
                    setActiveWebViewOwner(owner)
                    uiRefs.owner = owner

                    val listener = AppReaderControllerListener(
                        context = context,
                        libraryState = libraryState,
                        settingsDraft = settingsDraft,
                        readerUiState = readerUiState,
                        uiRefs = uiRefs,
                        owner = owner,
                        controller = controller,
                        applyWindowBrightness = applyWindowBrightness
                    )
                    val container = ReaderContainer(
                        context = ctx,
                        perfRecorder = perfRecorder,
                        tapGrid = buildEngineTapZoneGrid(settingsDraft.prefs.tapZonesForMode(settingsDraft.prefs.paginationMode)),
                        listener = listener
                    )
                    runCatching {
                        val wv = owner.createWebView(ctx)
                        container.attachWebView(wv)
                    }.onFailure { err ->
                        readerUiState.fatalErrorText = err.stackTraceToString().take(1800)
                    }
                    container.transitionCoordinator.onCaptureTimingWithPath = { ms, startNs, endNs, usedPixelCopy ->
                        val path = if (usedPixelCopy) {
                            app.bookflow.core.common.CapturePath.PIXEL_COPY
                        } else {
                            app.bookflow.core.common.CapturePath.SOFTWARE
                        }
                        perfRecorder.recordCaptureMs(ms, startNs, endNs, path)
                    }
                    setActiveContainer(container)
                    uiRefs.container = container
                    container
                }
            )
        },
        onBackToLibrary = {
            onClearExternalLaunch()
            controller.closeReaderToBookshelf()
        },
        onOpenSettings = { tab ->
            settingsDraft.settingsTab = tab
            settingsDraft.settingsSheetOpen = true
            readerUiState.chromeVisible = false
        },
        onCloseSettings = { settingsDraft.settingsSheetOpen = false },
        onOpenTocDrawer = { tab ->
            readerUiState.tocDrawerTab = tab
            readerUiState.tocDrawerOpen = true
            readerUiState.chromeVisible = false
        },
        onOpenGlossary = {
            readerUiState.glossaryPrefill = ""
            readerUiState.showGlossaryDrawer = true
            readerUiState.chromeVisible = false
        },
        onOpenConsistency = {
            readerUiState.bookToolsInitialTab = 0
            readerUiState.chromeVisible = false
        },
        onOpenBookHealth = {
            readerUiState.bookToolsInitialTab = 2
            readerUiState.chromeVisible = false
        },
        onOpenImageGallery = {
            readerUiState.imageGalleryIndex = -1
            readerUiState.chromeVisible = false
        },
        onToggleBookmark = { controller.toggleBookmarkAtCurrentPosition() },
        onPrevChapter = {
            if (readerUiState.currentChapterIdx > 0) {
                controller.navigateChapterWithTransition(readerUiState.currentChapterIdx - 1, startAtLastPage = false, forwardEnter = false)
            }
        },
        onNextChapter = {
            if (readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
                controller.navigateChapterWithTransition(readerUiState.currentChapterIdx + 1, startAtLastPage = false, forwardEnter = true)
            }
        },
        onJumpToChapter = { chIdx, frag ->
            controller.navigateChapter(chIdx, startAtLastPage = false, fragment = frag)
        },
        onRunSearch = { q -> controller.runInBookSearch(q) },
        onRunSearchWithOptions = { q, cs, ww, chOnly ->
            controller.runInBookSearch(
                query = q,
                caseSensitive = cs,
                wholeWord = ww,
                currentChapterOnly = chOnly
            )
        },
        onClearSearch = { controller.clearInBookSearch(cancelJob = true) },
        onClearRecentSearches = { readerUiState.recentSearches = emptyList() },
        onSetActiveSearchMatchIndex = { idx -> readerUiState.activeSearchMatchIndex = idx },
        onJumpToSearchHit = { chIdx, fragId, structPath, quote ->
            controller.jumpToSearchHit(chIdx, fragId, structPath, quote)
        },
        onOpenBookInfo = {
            controller.flushActiveBookSession(persistToDisk = false)
            libraryState.infoModalBook = bookOpen
        },
        onOpenFontLicenses = { libraryState.showFontLicenses = true },
        onUpdatePrefs = { next, preserve, debounce ->
            controller.updateAndApplyPrefs(next, preserve, debounce)
        },
        onToggleAutoScroll = { enabled ->
            readerUiState.autoScrollEnabled = enabled
            readerUiState.autoScrollPaused = false
            if (enabled) readerUiState.chromeVisible = false
        },
        onToggleAutoScrollPaused = { readerUiState.autoScrollPaused = !readerUiState.autoScrollPaused },
        onImportCustomFontClick = { launchers.customFont.launch(launchers.fontPickerMimeTypes) },
        onDeleteCustomFont = { fontId -> controller.deleteCustomFont(fontId) },
        onPickCustomTextureClick = { launchers.launchCustomTexturePicker() },
        onOpenColorPicker = { target -> settingsDraft.activeColorPickerTarget = target },
        onTopLeftCornerTap = { controller.executeTapZoneCell(0) },
        onTopRightCornerTap = { controller.executeTapZoneCell(2) },
        miscActions = ReaderSettingsMiscActions(
            onExportBackupClick = {
                controller.flushActiveBookSession(persistToDisk = false)
                libraryState.pendingExportBookIds = null
                launchers.launchExportBackup()
            },
            onImportBackupClick = {
                launchers.importBackup.launch(arrayOf("application/json", "*/*"))
            },
            onRunLegacyMigration = { controller.runLegacyMigration() },
            onOpenAbout = { libraryState.showAboutModal = true }
        ),
        ttsState = controller.buildTtsUiState(),
        ttsActions = controller.buildTtsActions(),
        bookProfileState = controller.buildBookProfileUiState(bookOpen),
        onQuickHighlightSelection = { hex -> controller.quickHighlightSelection(bookOpen, chapterTitle, hex) },
        onAddNoteSelection = { controller.startAddNoteSelection(chapterTitle) },
        onCopySelection = { controller.copySelectionToClipboard() },
        onLookupSelection = { controller.lookupSelection() },
        onTranslateSelection = {
            val text = readerUiState.selectedText.trim()
            if (text.isNotEmpty()) {
                val ok = launchExternalTranslate(text)
                if (!ok) {
                    readerUiState.statusMessage =
                        "No offline translate app found — BookFlow stays offline (no network permission or model downloads)"
                }
                controller.clearSelection()
            }
        },
        onAddGlossarySelection = { controller.addGlossaryFromSelection() },
        onEditParagraphSelection = { controller.editParagraphFromSelection(bookOpen, chapterTitle) },
        onShareQuoteSelection = { controller.shareQuoteFromSelection() },
        onShareTextSelection = { controller.shareTextFromSelection() },
        onShareChapterSelection = { controller.shareChapterFromSelection(chapterTitle) },
        onClearSelection = { controller.clearSelection() },
        onRunBenchmark = { controller.runBenchmark() },
        onRunAllInOneBenchmark = { controller.runAllInOneBenchmark(bookOpen.title) },
        onCancelBenchmark = { controller.cancelBenchmark() },
        benchmarkProgressStep = readerUiState.benchmarkProgressStep,
        benchmarkProgressTotal = readerUiState.benchmarkProgressTotal,
        benchmarkProgressLabel = readerUiState.benchmarkProgressLabel,
        onCopyBenchmarkJson = { controller.copyBenchmarkJson(bookOpen.title) },
        onDismissStatusMessage = { readerUiState.statusMessage = null },
        onJumpToFootnoteSource = { controller.jumpToFootnoteSource() },
        onDismissFootnote = { readerUiState.activeFootnote = null }
    )
}

/**
 * Reader-scoped slide-in drawers and the full-screen image gallery.
 */
@Composable
internal fun DrawersHost(
    bookOpen: LocalBookRecord,
    activeArchive: EpubArchiveSession?,
    settingsDraft: SettingsDraft,
    readerUiState: ReaderUiState,
    uiRefs: ReaderUiRefs,
    uiPalette: ResolvedUiPalette,
    repository: LibraryRepository,
    dispatchers: AppDispatchers,
    controller: ReaderSessionController,
    launchers: ReaderLaunchers
) {
    val scope = rememberCoroutineScope()

    if (readerUiState.tocDrawerOpen) {
        val bookBookmarks by remember(readerUiState, bookOpen.id) {
            derivedStateOf { readerUiState.bookmarks.filter { it.bookId == bookOpen.id } }
        }
        val bookAnnotations by remember(readerUiState, bookOpen.id) {
            derivedStateOf { readerUiState.annotations.filter { it.bookId == bookOpen.id } }
        }
        TocAndBookmarksDrawer(
            bookTitle = bookOpen.title,
            toc = activeArchive?.manifest?.toc.orEmpty(),
            spine = activeArchive?.manifest?.spine.orEmpty(),
            currentChapterIndex = readerUiState.currentChapterIdx,
            bookmarks = bookBookmarks,
            annotations = bookAnnotations,
            imagePaths = readerUiState.bookImagePaths,
            imageRefs = readerUiState.bookImageRefs,
            readImageBytes = { imgPath -> activeArchive?.readEntryBytes(imgPath) },
            openImageStream = { imgPath -> activeArchive?.openEntryStream(imgPath) },
            palette = uiPalette,
            initialTab = readerUiState.tocDrawerTab,
            pageList = activeArchive?.manifest?.pageList.orEmpty(),
            onSelectTocHref = { href ->
                val pathOnly = href.substringBefore('#')
                val frag = href.substringAfter('#', "").ifBlank { null }
                val match = activeArchive?.manifest?.spine?.firstOrNull {
                    it.href.equals(pathOnly, ignoreCase = true)
                }
                if (match != null) {
                    if (match.index == readerUiState.currentChapterIdx && frag != null) {
                        uiRefs.owner?.goToAnchor(
                            DurableAnchor(elementPath = "root", elementId = frag),
                            fragment = frag
                        )
                    } else {
                        controller.navigateChapter(match.index, startAtLastPage = false, fragment = frag)
                    }
                }
            },
            onSelectSpineIndex = { idx -> controller.navigateChapter(idx, startAtLastPage = false) },
            onSelectBookmark = { bm ->
                controller.navigateChapter(bm.chapterIndex, startAtLastPage = false, explicitTargetPage = bm.pageIndex)
            },
            onDeleteBookmark = { bmId ->
                val nextList = readerUiState.bookmarks.filterNot { it.id == bmId }
                readerUiState.bookmarks = nextList
                scope.launch(dispatchers.ioWrite) { repository.saveBookmarks(nextList) }
            },
            onSelectAnnotation = { ann ->
                controller.navigateChapter(ann.chapterIndex, startAtLastPage = false, explicitTargetPage = ann.pageIndex)
            },
            onEditAnnotation = { ann ->
                readerUiState.tocDrawerOpen = false
                readerUiState.noteDraftState = NoteDraftState(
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
                val nextList = readerUiState.annotations.filterNot { it.id == annId }
                readerUiState.annotations = nextList
                scope.launch(dispatchers.ioWrite) { repository.saveAnnotations(nextList) }
                controller.reapplyCurrentChapterDecorations()
            },
            onOpenImageGallery = { imgIdx -> readerUiState.imageGalleryIndex = imgIdx },
            onGoToChapter = { chIdx -> controller.navigateChapter(chIdx, startAtLastPage = false) },
            onCopyNotes = { exportAnns, exportBms ->
                controller.copyBookNotes(bookOpen.title, bookOpen.author, exportAnns, exportBms)
            },
            onExportNotes = { exportAnns, exportBms, format ->
                readerUiState.pendingNotesExport = PendingNotesExport(
                    bookTitle = bookOpen.title,
                    bookAuthor = bookOpen.author,
                    annotations = exportAnns,
                    bookmarks = exportBms,
                    format = format
                )
                val suggestedName = ReadingNotesExporter.buildExportFileName(bookOpen.title, format)
                launchers.exportNotes.launch(suggestedName)
            },
            onDismiss = { readerUiState.tocDrawerOpen = false }
        )
    }

    if (readerUiState.showGlossaryDrawer) {
        GlossaryDrawer(
            bookId = bookOpen.id,
            prefillOriginal = readerUiState.glossaryPrefill,
            rules = readerUiState.glossary,
            paragraphEdits = readerUiState.paragraphEdits,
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
                val next = listOf(rule) + readerUiState.glossary
                readerUiState.glossary = next
                scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
                controller.reapplyCurrentChapterDecorations()
            },
            onEditRule = { ruleId, orig, repl, caseSens, wholeW, isGlobal ->
                val next = readerUiState.glossary.map { r ->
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
                readerUiState.glossary = next
                scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
                controller.reapplyCurrentChapterDecorations()
            },
            onToggleRule = { ruleId ->
                val next = readerUiState.glossary.map {
                    if (it.id == ruleId) it.copy(enabled = !it.enabled) else it
                }
                readerUiState.glossary = next
                scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
                controller.reapplyCurrentChapterDecorations()
            },
            onDeleteRule = { ruleId ->
                val next = readerUiState.glossary.filterNot { it.id == ruleId }
                readerUiState.glossary = next
                scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
                controller.reapplyCurrentChapterDecorations()
            },
            onSetAllRulesEnabled = { enabled ->
                val next = readerUiState.glossary.map { rule ->
                    if (rule.bookId == null || rule.bookId == bookOpen.id) {
                        rule.copy(enabled = enabled)
                    } else rule
                }
                readerUiState.glossary = next
                scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
                controller.reapplyCurrentChapterDecorations()
            },
            onClearDisabledRules = {
                val next = readerUiState.glossary.filterNot { rule ->
                    !rule.enabled && (rule.bookId == null || rule.bookId == bookOpen.id)
                }
                readerUiState.glossary = next
                scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
                controller.reapplyCurrentChapterDecorations()
            },
            onExportGlossary = { rulesToExport, format ->
                readerUiState.pendingGlossaryExport = Triple(rulesToExport, format, bookOpen.title)
                val suggestedName = GlossaryTransferEngine.buildExportFileName(bookOpen.title, format)
                launchers.exportGlossary.launch(suggestedName)
            },
            onImportGlossary = { strategy ->
                readerUiState.pendingGlossaryImport = bookOpen.id to strategy
                launchers.importGlossary.launch(arrayOf("*/*"))
            },
            onToggleParagraphEdit = { editId ->
                val next = readerUiState.paragraphEdits.map {
                    if (it.id == editId) it.copy(enabled = !it.enabled, updatedAtMs = System.currentTimeMillis()) else it
                }
                readerUiState.paragraphEdits = next
                scope.launch(dispatchers.ioWrite) { repository.saveParagraphEdits(next) }
                controller.reapplyCurrentChapterDecorations()
            },
            onEditParagraphRecord = { rec ->
                readerUiState.showGlossaryDrawer = false
                readerUiState.paragraphDraftState = ParagraphDraftState(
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
                val next = readerUiState.paragraphEdits.filterNot { it.id == editId }
                readerUiState.paragraphEdits = next
                scope.launch(dispatchers.ioWrite) { repository.saveParagraphEdits(next) }
                controller.reapplyCurrentChapterDecorations()
            },
            onExportModifiedEpub = {
                controller.openExportChangeReport(bookOpen)
            },
            onOpenBookTools = { tab ->
                readerUiState.showGlossaryDrawer = false
                readerUiState.bookToolsInitialTab = tab
            },
            onDismiss = { readerUiState.showGlossaryDrawer = false }
        )
    }

    readerUiState.imageGalleryIndex?.let { startIdx ->
        ImageGalleryModal(
            bookTitle = bookOpen.title,
            imagePaths = readerUiState.bookImagePaths,
            imageRefs = readerUiState.bookImageRefs,
            initialIndex = startIdx,
            palette = uiPalette,
            defaultImageRenderMode = settingsDraft.prefs.imageRenderMode,
            defaultWhiteDimPercent = settingsDraft.prefs.imageWhiteDimPercent,
            isDarkTheme = settingsDraft.prefs.isDarkReaderTheme(),
            readImageBytes = { imgPath -> activeArchive?.readEntryBytes(imgPath) },
            openImageStream = { imgPath -> activeArchive?.openEntryStream(imgPath) },
            onGoToChapter = { chIdx -> controller.navigateChapter(chIdx, startAtLastPage = false) },
            onSaveImage = { fileName, bytes ->
                readerUiState.pendingExportImage = fileName to bytes
                launchers.saveGalleryImage.launch(fileName)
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
                controller.shareBytesViaFileProvider(fileName, mime, bytes, "Share $fileName")
            },
            onExportAllImages = {
                val slug = bookOpen.title.replace(SAFE_FILENAME_REGEX, "_").ifBlank { "book" }
                launchers.exportAllImagesZip.launch("${slug}-images.zip")
            },
            onDismiss = { readerUiState.imageGalleryIndex = null }
        )
    }
}

/**
 * Reader-scoped dialogs and action sheets (quote card, notes, lookup, color picker, paragraph edit, share).
 */
@Composable
internal fun SheetsHost(
    context: Context,
    bookOpen: LocalBookRecord,
    chapterTitle: String,
    activeArchive: EpubArchiveSession?,
    settingsDraft: SettingsDraft,
    readerUiState: ReaderUiState,
    uiPalette: ResolvedUiPalette,
    repository: LibraryRepository,
    dispatchers: AppDispatchers,
    controller: ReaderSessionController,
    launchers: ReaderLaunchers,
    launchExternalDictionaryLookup: (String, PreferredLookupApp) -> Boolean
) {
    val scope = rememberCoroutineScope()

    readerUiState.quoteShareText?.let { quote ->
        QuoteShareModal(
            quote = quote,
            bookTitle = bookOpen.title,
            author = bookOpen.author,
            chapterTitle = chapterTitle,
            bgHex = settingsDraft.prefs.effectiveBgHex(),
            textHex = settingsDraft.prefs.effectiveTextHex(),
            accentHex = settingsDraft.prefs.effectiveLinkHex(),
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
                                bgHex = settingsDraft.prefs.effectiveBgHex(),
                                textHex = settingsDraft.prefs.effectiveTextHex(),
                                accentHex = settingsDraft.prefs.effectiveLinkHex()
                            )
                        }
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        val saved = withContext(dispatchers.io) {
                            saveImageBytesToMediaStoreOrPrivate(context, "BookFlow_Quote_$stamp.png", "image/png", png)
                        }
                        readerUiState.quoteShareText = null
                        readerUiState.statusMessage = "Saved quote card to $saved"
                    }.onFailure { err ->
                        readerUiState.statusMessage = "Save card failed: ${err.message}"
                    }
                }
            },
            onShareText = {
                val text = "\"$quote\"\n— ${bookOpen.title} (${bookOpen.author})"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                runCatching { context.startActivity(Intent.createChooser(intent, "Share Quote")) }
                readerUiState.quoteShareText = null
            },
            onDismiss = { readerUiState.quoteShareText = null }
        )
    }

    readerUiState.activeAnnotationPreview?.let { ann ->
        NotePopupModal(
            annotation = ann,
            palette = uiPalette,
            onEdit = {
                readerUiState.activeAnnotationPreview = null
                readerUiState.noteDraftState = NoteDraftState(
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
                val nextList = readerUiState.annotations.filterNot { it.id == ann.id }
                readerUiState.annotations = nextList
                scope.launch(dispatchers.ioWrite) { repository.saveAnnotations(nextList) }
                readerUiState.activeAnnotationPreview = null
                controller.reapplyCurrentChapterDecorations()
                readerUiState.statusMessage = "Highlight deleted"
            },
            onDismiss = { readerUiState.activeAnnotationPreview = null }
        )
    }

    readerUiState.noteDraftState?.let { draft ->
        NoteEditorDialog(
            initialQuote = draft.quoteExact,
            initialNote = draft.initialNote,
            initialColorHex = draft.initialColorHex,
            initialStyle = draft.initialStyle,
            isExisting = draft.existingId != null,
            palette = uiPalette,
            onSave = { colorHex, style, noteText ->
                val nextList = if (draft.existingId != null) {
                    readerUiState.annotations.map {
                        if (it.id == draft.existingId) it.copy(colorHex = colorHex, style = style, note = noteText) else it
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
                    listOf(rec) + readerUiState.annotations
                }
                readerUiState.annotations = nextList
                scope.launch(dispatchers.ioWrite) { repository.saveAnnotations(nextList) }
                readerUiState.noteDraftState = null
                controller.reapplyCurrentChapterDecorations()
                readerUiState.statusMessage = if (draft.existingId != null) "Note updated" else "Note saved"
            },
            onDelete = if (draft.existingId != null) {
                {
                    val nextList = readerUiState.annotations.filterNot { it.id == draft.existingId }
                    readerUiState.annotations = nextList
                    scope.launch(dispatchers.ioWrite) { repository.saveAnnotations(nextList) }
                    readerUiState.noteDraftState = null
                    controller.reapplyCurrentChapterDecorations()
                    readerUiState.statusMessage = "Highlight deleted"
                }
            } else null,
            onDismiss = { readerUiState.noteDraftState = null }
        )
    }

    readerUiState.lookupTerm?.let { term ->
        var chapterMatches by remember(term, readerUiState.currentChapterIdx, activeArchive) {
            mutableIntStateOf(0)
        }
        val lookupBookId = readerUiState.activeBook?.id
        val lookupChapterIdx = readerUiState.currentChapterIdx
        val lookupChapterHref = activeArchive?.manifest?.spine
            ?.getOrNull(lookupChapterIdx)?.href.orEmpty()
        val lookupParaOverrides = remember(lookupBookId, lookupChapterIdx, readerUiState.paragraphEdits) {
            if (lookupBookId == null) {
                emptyList()
            } else {
                readerUiState.paragraphEdits
                    .filter { it.enabled && it.bookId == lookupBookId && it.chapterIndex == lookupChapterIdx }
                    .map { rec ->
                        BlockOverride(
                            elementPath = rec.elementPath,
                            originalText = rec.originalText,
                            editedText = rec.editedText,
                            enabled = rec.enabled
                        )
                    }
            }
        }
        val lookupTermRules = remember(lookupBookId, readerUiState.glossary) {
            readerUiState.glossary
                .filter { it.enabled && (it.bookId == null || it.bookId == lookupBookId) }
                .map { rule ->
                    TermRule(
                        original = rule.originalTerm,
                        replacement = rule.replacementTerm,
                        caseSensitive = rule.caseSensitive,
                        wholeWord = rule.wholeWord,
                        enabled = rule.enabled
                    )
                }
        }
        LaunchedEffect(term, lookupChapterHref, activeArchive, lookupParaOverrides, lookupTermRules) {
            chapterMatches = withContext(dispatchers.io) {
                val archive = activeArchive ?: return@withContext 0
                if (lookupChapterHref.isEmpty()) return@withContext 0
                val bytes = archive.readEntryBytes(lookupChapterHref) ?: return@withContext 0
                val editedDoc = BookPipeline.run(
                    originalMarkup = String(bytes, Charsets.UTF_8),
                    chapterHref = lookupChapterHref,
                    paragraphOverrides = lookupParaOverrides,
                    termRules = lookupTermRules
                )
                BookSearchEngine.countOccurrencesInChapter(editedDoc, term)
            }
        }
        DictionaryLookupDialog(
            term = term,
            chapterOccurrences = chapterMatches,
            preferredAppLabel = settingsDraft.prefs.preferredLookupApp.label,
            palette = uiPalette,
            onSearchInBook = {
                readerUiState.lookupTerm = null
                controller.openSearchWithQuery(term)
            },
            onAddGlossary = {
                readerUiState.lookupTerm = null
                readerUiState.glossaryPrefill = term
                readerUiState.showGlossaryDrawer = true
            },
            onLaunchExternal = {
                val ok = launchExternalDictionaryLookup(term, settingsDraft.prefs.preferredLookupApp)
                if (!ok) readerUiState.statusMessage = "No compatible external dictionary app found"
                readerUiState.lookupTerm = null
            },
            onDismiss = { readerUiState.lookupTerm = null }
        )
    }

    settingsDraft.activeColorPickerTarget?.let { target ->
        val initialHex = when (target) {
            ColorSlotTarget.READER_BG -> settingsDraft.prefs.effectiveBgHex()
            ColorSlotTarget.READER_TEXT -> settingsDraft.prefs.effectiveTextHex()
            ColorSlotTarget.READER_LINK -> settingsDraft.prefs.effectiveLinkHex()
            ColorSlotTarget.READER_FOOTER -> settingsDraft.prefs.effectiveFooterHex()
            ColorSlotTarget.HIGHLIGHT_DEFAULT -> settingsDraft.prefs.defaultHighlightColorHex
        }
        HsvColorPickerDialog(
            title = target.label,
            initialHex = initialHex,
            palette = uiPalette,
            onApplyHex = { newHex ->
                settingsDraft.activeColorPickerTarget = null
                val next = when (target) {
                    ColorSlotTarget.READER_BG -> settingsDraft.prefs.copy(customBgHex = newHex, overridePublisherColors = true)
                    ColorSlotTarget.READER_TEXT -> settingsDraft.prefs.copy(customTextHex = newHex, overridePublisherColors = true)
                    ColorSlotTarget.READER_LINK -> settingsDraft.prefs.copy(customLinkHex = newHex, overridePublisherColors = true)
                    ColorSlotTarget.READER_FOOTER -> settingsDraft.prefs.copy(customFooterHex = newHex)
                    ColorSlotTarget.HIGHLIGHT_DEFAULT -> settingsDraft.prefs.copy(defaultHighlightColorHex = newHex)
                }
                controller.updateAndApplyPrefs(next, preserveAnchor = true, debounceMs = 0L)
            },
            onDismiss = { settingsDraft.activeColorPickerTarget = null }
        )
    }

    readerUiState.paragraphDraftState?.let { draft ->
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
                    readerUiState.paragraphEdits.map {
                        if (it.id == draft.existingId) it.copy(editedText = updatedText, enabled = true, updatedAtMs = now) else it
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
                    listOf(rec) + readerUiState.paragraphEdits
                }
                readerUiState.paragraphEdits = nextList
                scope.launch(dispatchers.ioWrite) { repository.saveParagraphEdits(nextList) }
                readerUiState.paragraphDraftState = null
                controller.reapplyCurrentChapterDecorations()
                readerUiState.statusMessage = if (draft.existingId != null) "Paragraph edit updated" else "Paragraph edit saved"
            },
            onDelete = if (draft.existingId != null) {
                {
                    val nextList = readerUiState.paragraphEdits.filterNot { it.id == draft.existingId }
                    readerUiState.paragraphEdits = nextList
                    scope.launch(dispatchers.ioWrite) { repository.saveParagraphEdits(nextList) }
                    readerUiState.paragraphDraftState = null
                    controller.reapplyCurrentChapterDecorations()
                    readerUiState.statusMessage = "Paragraph reverted to original"
                }
            } else null,
            onDismiss = { readerUiState.paragraphDraftState = null }
        )
    }

    readerUiState.shareTextCandidate?.let { textToShare ->
        ShareTextSheetDialog(
            selectedText = textToShare,
            palette = uiPalette,
            bookTitle = bookOpen.title,
            chapterTitle = chapterTitle,
            initialMode = readerUiState.shareSheetInitialMode,
            initialPromptPresetId = settingsDraft.prefs.aiSharePromptPresetId,
            initialCustomPrompt = settingsDraft.prefs.aiShareCustomPrompt,
            initialCopyPromptOnFile = settingsDraft.prefs.aiShareCopyPromptOnFile,
            onPromptPrefsChanged = { presetId, customPrompt, copyPromptOnFile ->
                controller.persistPrefs(
                    settingsDraft.prefs.copy(
                        aiSharePromptPresetId = presetId,
                        aiShareCustomPrompt = customPrompt,
                        aiShareCopyPromptOnFile = copyPromptOnFile
                    ),
                    debounceMs = 250L
                )
            },
            onLoadChapterPreview = { fmt -> controller.loadChapterSharePreview(fmt) },
            onCopyChapterWithPrompt = { fmt, preset, customPrompt ->
                controller.copyCurrentChapterWithPrompt(fmt, preset, customPrompt)
            },
            onLaunchTarget = { target ->
                val ok = ExternalShareHelper.launchTarget(context, target, textToShare)
                readerUiState.shareTextCandidate = null
                if (!ok) readerUiState.statusMessage = "Unable to open ${target.appLabel}"
            },
            onLaunchTargetWithText = { target, payload ->
                val ok = ExternalShareHelper.launchTarget(context, target, payload)
                readerUiState.shareTextCandidate = null
                if (!ok) readerUiState.statusMessage = "Unable to open ${target.appLabel}"
            },
            onOpenQuoteCard = {
                readerUiState.shareTextCandidate = null
                readerUiState.quoteShareText = textToShare
            },
            onSystemShare = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, textToShare)
                }
                runCatching { context.startActivity(Intent.createChooser(intent, "Share text")) }
                readerUiState.shareTextCandidate = null
            },
            onSystemShareWithText = { payload ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, payload)
                }
                runCatching { context.startActivity(Intent.createChooser(intent, "Share text")) }
                readerUiState.shareTextCandidate = null
            },
            onLaunchFileTargetWithPrompt = { fmt, target, prompt, copyPrompt ->
                controller.shareCurrentChapterFile(fmt, target, prompt, copyPrompt)
            },
            onSystemShareChapterFileWithPrompt = { fmt, prompt, copyPrompt ->
                controller.shareCurrentChapterFile(fmt, null, prompt, copyPrompt)
            },
            onDismiss = { readerUiState.shareTextCandidate = null }
        )
    }

    readerUiState.activeImageLongPress?.let { img ->
        val captionOrAlt = img.caption.ifBlank { img.alt }
        ImageLongPressDialog(
            fileName = img.fileName,
            caption = captionOrAlt,
            palette = uiPalette,
            onSaveImage = {
                readerUiState.activeImageLongPress = null
                val archive = activeArchive
                if (archive == null) {
                    readerUiState.statusMessage = "No active book archive"
                } else {
                    scope.launch {
                        val bytes = withContext(dispatchers.io) {
                            runCatching { archive.readEntryBytes(img.archivePath) }.getOrNull()
                        }
                        if (bytes == null || bytes.isEmpty()) {
                            readerUiState.statusMessage = "Could not read image from EPUB"
                        } else {
                            readerUiState.pendingExportImage = img.fileName to bytes
                            launchers.saveGalleryImage.launch(img.fileName)
                        }
                    }
                }
            },
            onCopyCaption = {
                readerUiState.activeImageLongPress = null
                if (captionOrAlt.isNotBlank()) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("BookFlow Image Caption", captionOrAlt))
                    readerUiState.statusMessage = "Caption copied"
                }
            },
            onOpenInGallery = {
                readerUiState.activeImageLongPress = null
                val archive = activeArchive
                scope.launch {
                    var paths = readerUiState.bookImagePaths
                    if (paths.isEmpty() && archive != null) {
                        val indexed = withContext(dispatchers.io) { archive.buildImageGalleryIndex() }
                        readerUiState.bookImageRefs = indexed
                        paths = indexed.map { it.path }
                        readerUiState.bookImagePaths = paths
                    }
                    val idx = paths.indexOfFirst {
                        it.equals(img.archivePath, ignoreCase = true) ||
                            it.substringAfterLast('/').equals(img.fileName, ignoreCase = true)
                    }
                    readerUiState.imageGalleryIndex = if (idx >= 0) idx else 0
                }
            },
            onDismiss = { readerUiState.activeImageLongPress = null }
        )
    }

    readerUiState.activeEditProvenance?.let { prov ->
        val isGlossary = prov.kind == "glossary"
        val matchingRule = if (isGlossary) {
            readerUiState.glossary.firstOrNull { it.id == prov.id }
                ?: readerUiState.glossary.firstOrNull {
                    it.enabled &&
                        (it.bookId == null || it.bookId == bookOpen.id) &&
                        it.originalTerm.equals(prov.original.trim(), ignoreCase = !it.caseSensitive)
                }
        } else {
            null
        }
        val matchingPara = if (!isGlossary) {
            val normProvOrig = prov.original.replace(WS_NBSP_REGEX, " ").trim()
            readerUiState.paragraphEdits.firstOrNull { it.id == prov.id }
                ?: readerUiState.paragraphEdits.firstOrNull {
                    it.bookId == bookOpen.id &&
                        it.chapterIndex == readerUiState.currentChapterIdx &&
                        it.originalText.replace(WS_NBSP_REGEX, " ").trim() == normProvOrig
                }
        } else {
            null
        }
        val title = if (isGlossary) {
            if (matchingRule != null) "${matchingRule.originalTerm} → ${matchingRule.replacementTerm}" else "Glossary Replacement"
        } else {
            matchingPara?.chapterTitle?.takeIf { it.isNotBlank() } ?: chapterTitle
        }
        val scopeLabel = if (isGlossary) {
            when {
                matchingRule == null -> "Rule not found in current glossary"
                matchingRule.bookId == null -> "Global rule · ${if (matchingRule.wholeWord) "Whole word" else "Substring"}${if (matchingRule.caseSensitive) " · Case-sensitive" else ""}"
                else -> "This book · ${if (matchingRule.wholeWord) "Whole word" else "Substring"}${if (matchingRule.caseSensitive) " · Case-sensitive" else ""}"
            }
        } else {
            if (matchingPara != null) "Non-destructive paragraph rewrite (Chapter ${matchingPara.chapterIndex + 1})" else "Original rewrite record not found"
        }
        EditProvenanceDialog(
            isGlossary = isGlossary,
            title = title,
            scopeLabel = scopeLabel,
            originalText = matchingRule?.originalTerm ?: matchingPara?.originalText ?: prov.original,
            currentText = matchingRule?.replacementTerm ?: matchingPara?.editedText ?: prov.current,
            palette = uiPalette,
            onEdit = if (isGlossary && matchingRule != null) {
                {
                    readerUiState.activeEditProvenance = null
                    readerUiState.glossaryPrefill = matchingRule.originalTerm
                    readerUiState.showGlossaryDrawer = true
                }
            } else if (!isGlossary && matchingPara != null) {
                {
                    readerUiState.activeEditProvenance = null
                    readerUiState.paragraphDraftState = ParagraphDraftState(
                        existingId = matchingPara.id,
                        bookId = matchingPara.bookId,
                        chapterIndex = matchingPara.chapterIndex,
                        chapterHref = matchingPara.chapterHref,
                        chapterTitle = matchingPara.chapterTitle,
                        elementPath = matchingPara.elementPath,
                        originalText = matchingPara.originalText,
                        initialEditedText = matchingPara.editedText
                    )
                }
            } else {
                null
            },
            onDisable = if (isGlossary && matchingRule != null && matchingRule.enabled) {
                {
                    val next = readerUiState.glossary.map {
                        if (it.id == matchingRule.id) it.copy(enabled = false) else it
                    }
                    readerUiState.glossary = next
                    readerUiState.activeEditProvenance = null
                    scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
                    controller.reapplyCurrentChapterDecorations()
                    readerUiState.statusMessage = "Disabled rule: ${matchingRule.originalTerm}"
                }
            } else if (!isGlossary && matchingPara != null) {
                {
                    val next = readerUiState.paragraphEdits.filterNot { it.id == matchingPara.id }
                    readerUiState.paragraphEdits = next
                    readerUiState.activeEditProvenance = null
                    scope.launch(dispatchers.ioWrite) { repository.saveParagraphEdits(next) }
                    controller.reapplyCurrentChapterDecorations()
                    readerUiState.statusMessage = "Reverted paragraph to original"
                }
            } else {
                null
            },
            onOpenAllEdits = {
                readerUiState.activeEditProvenance = null
                readerUiState.showGlossaryDrawer = true
            },
            onDismiss = { readerUiState.activeEditProvenance = null }
        )
    }

    val toolsTab = readerUiState.bookToolsInitialTab
    if (toolsTab != null && activeArchive != null) {
        BookToolsModal(
            archive = activeArchive,
            bookId = bookOpen.id,
            glossaryRules = readerUiState.glossary,
            paragraphEdits = readerUiState.paragraphEdits,
            initialTab = toolsTab,
            palette = uiPalette,
            dismissedConsistencyPairs = settingsDraft.prefs.dismissedConsistencyPairsForBook(bookOpen.id),
            onDismissConsistencyPair = { pairKey ->
                controller.persistPrefs(settingsDraft.prefs.withDismissedConsistencyPair(bookOpen.id, pairKey))
            },
            onResetDismissedConsistencyPairs = {
                controller.persistPrefs(settingsDraft.prefs.clearDismissedConsistencyPairsForBook(bookOpen.id))
            },
            onApplyConsistencyFix = { orig, repl, wholeW, caseSens ->
                controller.addConsistencyGlossaryRule(
                    bookId = bookOpen.id,
                    original = orig,
                    replacement = repl,
                    wholeWord = wholeW,
                    caseSensitive = caseSens
                )
            },
            onUndoConsistencyFix = { ruleId, previousRule ->
                controller.undoConsistencyGlossaryRule(ruleId = ruleId, previousRule = previousRule)
            },
            onAddGlossaryRule = { orig, repl, wholeW, caseSens ->
                controller.addBookGlossaryRuleQuick(
                    bookId = bookOpen.id,
                    original = orig,
                    replacement = repl,
                    wholeWord = wholeW,
                    caseSensitive = caseSens
                )
            },
            onApplySelectedReplaces = { matches, query, repl, caseSens, wholeW ->
                controller.applyBookWideReplace(
                    book = bookOpen,
                    matches = matches,
                    query = query,
                    replacement = repl,
                    caseSensitive = caseSens,
                    wholeWord = wholeW
                )
                readerUiState.bookToolsInitialTab = null
            },
            onApplySelectedReplacesWithUndo = { matches, query, repl, caseSens, wholeW, preserveCase, allowDelete ->
                controller.applyBookWideReplace(
                    book = bookOpen,
                    matches = matches,
                    query = query,
                    replacement = repl,
                    caseSensitive = caseSens,
                    wholeWord = wholeW,
                    preserveCase = preserveCase,
                    allowEmptyReplacement = allowDelete
                )
            },
            onUndoLastBookWideReplace = { snapshot ->
                controller.undoLastBookWideReplace(snapshot)
            },
            onJumpToChapter = { chIdx ->
                readerUiState.bookToolsInitialTab = null
                controller.navigateChapter(chIdx, startAtLastPage = false)
            },
            onOpenImagePath = { imgPath ->
                readerUiState.bookToolsInitialTab = null
                scope.launch {
                    var paths = readerUiState.bookImagePaths
                    if (paths.isEmpty()) {
                        val indexed = withContext(dispatchers.io) { activeArchive.buildImageGalleryIndex() }
                        readerUiState.bookImageRefs = indexed
                        paths = indexed.map { it.path }
                        readerUiState.bookImagePaths = paths
                    }
                    val targetName = imgPath.substringAfterLast('/')
                    val idx = paths.indexOfFirst {
                        it.equals(imgPath, ignoreCase = true) ||
                            it.substringAfterLast('/').equals(targetName, ignoreCase = true)
                    }
                    readerUiState.imageGalleryIndex = if (idx >= 0) idx else 0
                }
            },
            onDismiss = { readerUiState.bookToolsInitialTab = null },
            epubFile = File(bookOpen.filePath)
        )
    }
}

@Composable
private fun ImageLongPressDialog(
    fileName: String,
    caption: String,
    palette: ResolvedUiPalette,
    onSaveImage: () -> Unit,
    onCopyCaption: () -> Unit,
    onOpenInGallery: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = fileName,
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (caption.isNotBlank()) {
                    Text(
                        text = caption,
                        color = palette.textMuted,
                        fontSize = 11.5.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onSaveImage,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Image", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                if (caption.isNotBlank()) {
                    OutlinedButton(
                        onClick = onCopyCaption,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Copy Caption", color = palette.text, fontSize = 12.5.sp)
                    }
                }
                OutlinedButton(
                    onClick = onOpenInGallery,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open in Gallery", color = palette.text, fontSize = 12.5.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text("Close", color = palette.textMuted, fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutModalHost(
    context: Context,
    cacheDir: File,
    libraryState: LibraryState,
    readerUiState: ReaderUiState,
    uiPalette: ResolvedUiPalette,
    perfRecorder: PerfRecorder,
    dispatchers: AppDispatchers
) {
    val scope = rememberCoroutineScope()
    var diagRunning by remember { mutableStateOf(false) }
    var diagSummary by rememberSaveable { mutableStateOf<String?>(null) }
    var diagRevision by rememberSaveable { mutableIntStateOf(0) }
    val crashReports = remember(diagRevision) { BookFlowApplication.listCrashReports(context) }
    val lowMemoryExits = remember(diagRevision) { BookFlowApplication.listLowMemoryExits(context) }
    val latestHarnessReport = remember(diagRevision) {
        BookFlowApplication.listHarnessReports(context).firstOrNull()
    }
    AboutBookFlowModal(
        fontCount = libraryState.fontManifest.size,
        palette = uiPalette,
        onOpenFontLicenses = { libraryState.showFontLicenses = true },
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
                val targetBook = readerUiState.activeBook ?: libraryState.books.firstOrNull()
                val bookFile = targetBook?.filePath?.let { File(it) }?.takeIf { it.isFile }
                val expectedSpine = targetBook?.chapterCount?.takeIf { it > 0 }
                val summary = withContext(dispatchers.io) {
                    val checks = DiagnosticsHarness.runSelfChecks(
                        cacheDir = cacheDir,
                        activeBookFile = bookFile,
                        expectedSpineCount = expectedSpine
                    )
                    val header = BookFlowApplication.buildReportHeader(
                        context = context,
                        refreshRateHz = perfRecorder.snapshot().activeRefreshRateHz
                    )
                    val reportId = "${DiagnosticReportWriter.HARNESS_PREFIX}${System.currentTimeMillis()}"
                    DiagnosticReportWriter.writeRetainedReportFiles(
                        dir = BookFlowApplication.diagnosticsDir(context),
                        prefix = DiagnosticReportWriter.HARNESS_PREFIX,
                        baseName = reportId,
                        jsonContent = DiagnosticReportWriter.formatHarnessJson(
                            header = header,
                            scenarios = emptyList(),
                            selfChecks = checks
                        ),
                        markdownContent = DiagnosticReportWriter.formatHarnessMarkdown(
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
            BookFlowApplication.shareDiagnosticFile(context, file, subject)
        },
        onDismiss = { libraryState.showAboutModal = false }
    )
}

/**
 * Shared library/app modals (theme, settings, about, calendar, book info, remove, fonts, errors).
 */
@Composable
internal fun ModalsHost(
    context: Context,
    cacheDir: File,
    libraryState: LibraryState,
    settingsDraft: SettingsDraft,
    readerUiState: ReaderUiState,
    uiPalette: ResolvedUiPalette,
    repository: LibraryRepository,
    perfRecorder: PerfRecorder,
    dispatchers: AppDispatchers,
    controller: ReaderSessionController,
    launchers: ReaderLaunchers
) {
    val scope = rememberCoroutineScope()

    if (libraryState.showAppThemeModal) {
        AppThemeModal(
            config = settingsDraft.prefs.uiTheme,
            palette = uiPalette,
            onUpdateConfig = { nextTheme ->
                controller.persistPrefs(settingsDraft.prefs.copy(uiTheme = nextTheme))
            },
            onDismiss = { libraryState.showAppThemeModal = false }
        )
    }

    if (libraryState.showLibrarySettingsModal) {
        LibrarySettingsModal(
            prefs = settingsDraft.prefs,
            palette = uiPalette,
            isDebugBuild = BuildConfig.DEBUG,
            onExportBackupClick = {
                controller.flushActiveBookSession(persistToDisk = false)
                launchers.launchExportBackup()
            },
            onImportBackupClick = {
                launchers.importBackup.launch(arrayOf("application/json", "*/*"))
            },
            onRunLegacyMigration = { controller.runLegacyMigration() },
            onToggleDeveloperHud = { enabled ->
                controller.persistPrefs(settingsDraft.prefs.copy(developerBenchmarkMode = enabled))
            },
            onDismiss = { libraryState.showLibrarySettingsModal = false }
        )
    }

    if (libraryState.showAboutModal) {
        AboutModalHost(
            context = context,
            cacheDir = cacheDir,
            libraryState = libraryState,
            readerUiState = readerUiState,
            uiPalette = uiPalette,
            perfRecorder = perfRecorder,
            dispatchers = dispatchers
        )
    }

    if (libraryState.showCalendarModal) {
        ReadingCalendarModal(
            books = libraryState.books,
            palette = uiPalette,
            onDismiss = { libraryState.showCalendarModal = false }
        )
    }

    libraryState.infoModalBook?.let { target ->
        val fresh = libraryState.books.firstOrNull { it.id == target.id } ?: target
        BookInfoModal(
            book = fresh,
            palette = uiPalette,
            onOpenBook = {
                libraryState.infoModalBook = null
                if (readerUiState.activeBook?.id != fresh.id) {
                    controller.openBookRecord(fresh)
                }
            },
            onToggleFavorite = {
                val nextBooks = libraryState.books.map {
                    if (it.id == fresh.id) it.copy(isFavorite = !it.isFavorite) else it
                }
                libraryState.books = nextBooks
                if (readerUiState.activeBook?.id == fresh.id) {
                    readerUiState.activeBook = readerUiState.activeBook?.copy(isFavorite = !fresh.isFavorite)
                }
                scope.launch(dispatchers.ioWrite) { repository.saveBooks(nextBooks) }
            },
            onSetRating = { newRating ->
                val nextBooks = libraryState.books.map {
                    if (it.id == fresh.id) it.copy(rating = newRating) else it
                }
                libraryState.books = nextBooks
                if (readerUiState.activeBook?.id == fresh.id) {
                    readerUiState.activeBook = readerUiState.activeBook?.copy(rating = newRating)
                }
                scope.launch(dispatchers.ioWrite) { repository.saveBooks(nextBooks) }
            },
            onUpdateMetadata = { category, series, tags ->
                val nextBooks = libraryState.books.map {
                    if (it.id == fresh.id) it.copy(category = category, series = series, tags = tags) else it
                }
                libraryState.books = nextBooks
                if (readerUiState.activeBook?.id == fresh.id) {
                    readerUiState.activeBook = readerUiState.activeBook?.copy(category = category, series = series, tags = tags)
                }
                scope.launch(dispatchers.ioWrite) { repository.saveBooks(nextBooks) }
                readerUiState.statusMessage = "Book metadata saved"
            },
            onExportModifiedEpub = {
                libraryState.infoModalBook = null
                controller.openExportChangeReport(fresh)
            },
            onRemoveBook = {
                libraryState.infoModalBook = null
                libraryState.removeConfirmBook = fresh
            },
            onDismiss = { libraryState.infoModalBook = null }
        )
    }

    libraryState.toolsModalRequest?.let { (target, initialTab) ->
        val freshBook = libraryState.books.firstOrNull { it.id == target.id } ?: target
        var ephemeralArchive by remember(freshBook.id, freshBook.filePath) {
            mutableStateOf<EpubArchiveSession?>(null)
        }
        var openError by remember(freshBook.id, freshBook.filePath) {
            mutableStateOf<String?>(null)
        }

        DisposableEffect(freshBook.id, freshBook.filePath) {
            var disposed = false
            var localSession: EpubArchiveSession? = null
            val job = scope.launch(dispatchers.io) {
                val openedResult = runCatching {
                    val file = File(freshBook.filePath)
                    require(file.isFile) { "EPUB file not found on device." }
                    EpubStreamingParser.openSession(
                        epubFile = file,
                        bookId = freshBook.id,
                        sourceUri = freshBook.sourceUri,
                        knownSha256 = freshBook.fileSha256.ifBlank { null }
                    )
                }
                withContext(dispatchers.main) {
                    val opened = openedResult.getOrNull()
                    if (disposed) {
                        runCatching { opened?.close() }
                    } else if (opened != null) {
                        localSession = opened
                        ephemeralArchive = opened
                    } else {
                        openError = openedResult.exceptionOrNull()?.message ?: "Could not open EPUB."
                    }
                }
            }
            onDispose {
                disposed = true
                job.cancel()
                val toClose = localSession ?: ephemeralArchive
                ephemeralArchive = null
                if (toClose != null) {
                    runCatching { toClose.close() }
                }
            }
        }

        val readyArchive = ephemeralArchive
        if (readyArchive != null) {
            BookToolsModal(
                archive = readyArchive,
                bookId = freshBook.id,
                glossaryRules = readerUiState.glossary,
                paragraphEdits = readerUiState.paragraphEdits,
                initialTab = initialTab,
                palette = uiPalette,
                dismissedConsistencyPairs = settingsDraft.prefs.dismissedConsistencyPairsForBook(freshBook.id),
                onDismissConsistencyPair = { pairKey ->
                    controller.persistPrefs(settingsDraft.prefs.withDismissedConsistencyPair(freshBook.id, pairKey))
                },
                onResetDismissedConsistencyPairs = {
                    controller.persistPrefs(settingsDraft.prefs.clearDismissedConsistencyPairsForBook(freshBook.id))
                },
                onApplyConsistencyFix = { orig, repl, wholeW, caseSens ->
                    controller.addConsistencyGlossaryRule(
                        bookId = freshBook.id,
                        original = orig,
                        replacement = repl,
                        wholeWord = wholeW,
                        caseSensitive = caseSens
                    )
                },
                onUndoConsistencyFix = { ruleId, previousRule ->
                    controller.undoConsistencyGlossaryRule(ruleId = ruleId, previousRule = previousRule)
                },
                onAddGlossaryRule = { orig, repl, wholeW, caseSens ->
                    controller.addBookGlossaryRuleQuick(
                        bookId = freshBook.id,
                        original = orig,
                        replacement = repl,
                        wholeWord = wholeW,
                        caseSensitive = caseSens
                    )
                },
                onApplySelectedReplaces = { matches, query, repl, caseSens, wholeW ->
                    controller.applyBookWideReplace(
                        book = freshBook,
                        matches = matches,
                        query = query,
                        replacement = repl,
                        caseSensitive = caseSens,
                        wholeWord = wholeW
                    )
                    libraryState.toolsModalRequest = null
                },
                onApplySelectedReplacesWithUndo = { matches, query, repl, caseSens, wholeW, preserveCase, allowDelete ->
                    controller.applyBookWideReplace(
                        book = freshBook,
                        matches = matches,
                        query = query,
                        replacement = repl,
                        caseSensitive = caseSens,
                        wholeWord = wholeW,
                        preserveCase = preserveCase,
                        allowEmptyReplacement = allowDelete
                    )
                },
                onUndoLastBookWideReplace = { snapshot ->
                    controller.undoLastBookWideReplace(snapshot)
                },
                onJumpToChapter = { _ ->
                    libraryState.toolsModalRequest = null
                    controller.openBookRecord(freshBook)
                },
                onOpenImagePath = { _ ->
                    libraryState.toolsModalRequest = null
                    controller.openBookRecord(freshBook)
                },
                onDismiss = { libraryState.toolsModalRequest = null },
                epubFile = File(freshBook.filePath)
            )
        } else {
            Dialog(onDismissRequest = { libraryState.toolsModalRequest = null }) {
                Surface(
                    color = uiPalette.surface,
                    shape = RoundedCornerShape(uiPalette.cardRadius),
                    border = BorderStroke(1.dp, uiPalette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (initialTab == 2) "EPUB Health" else "Name Consistency",
                            color = uiPalette.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = openError ?: "Opening ${freshBook.title}…",
                            color = uiPalette.textMuted,
                            fontSize = 12.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = { libraryState.toolsModalRequest = null },
                            shape = RoundedCornerShape(uiPalette.buttonRadius),
                            border = BorderStroke(1.dp, uiPalette.border)
                        ) {
                            Text(if (openError != null) "Close" else "Cancel", color = uiPalette.text, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    libraryState.removeConfirmBook?.let { target ->
        RemoveBookConfirmDialog(
            book = target,
            palette = uiPalette,
            onConfirm = {
                libraryState.removeConfirmBook = null
                if (readerUiState.activeBook?.id == target.id) {
                    controller.closeReaderToBookshelf()
                }
                val nextBooks = libraryState.books.filterNot { it.id == target.id }
                val nextBookmarks = readerUiState.bookmarks.filterNot { it.bookId == target.id }
                val nextAnnotations = readerUiState.annotations.filterNot { it.bookId == target.id }
                val nextParaEdits = readerUiState.paragraphEdits.filterNot { it.bookId == target.id }
                libraryState.books = nextBooks
                readerUiState.bookmarks = nextBookmarks
                readerUiState.annotations = nextAnnotations
                readerUiState.paragraphEdits = nextParaEdits
                scope.launch(dispatchers.ioWrite) {
                    repository.deleteBookFiles(target)
                    repository.saveBooks(nextBooks)
                    repository.saveBookmarks(nextBookmarks)
                    repository.saveAnnotations(nextAnnotations)
                    repository.saveParagraphEdits(nextParaEdits)
                }
            },
            onDismiss = { libraryState.removeConfirmBook = null }
        )
    }

    if (libraryState.showCustomFontsModal) {
        CustomFontsModal(
            customFonts = settingsDraft.prefs.customFonts,
            bundledFontCount = libraryState.fontManifest.size,
            palette = uiPalette,
            onImportFontClick = { launchers.customFont.launch(launchers.fontPickerMimeTypes) },
            onDeleteCustomFont = { fontId -> controller.deleteCustomFont(fontId) },
            onOpenFontLicenses = { libraryState.showFontLicenses = true },
            onDismiss = { libraryState.showCustomFontsModal = false }
        )
    }

    if (libraryState.showFontLicenses) {
        FontLicensesDialog(
            fontManifest = libraryState.fontManifest,
            palette = uiPalette,
            onDismiss = { libraryState.showFontLicenses = false }
        )
    }

    readerUiState.pendingExportChangeReport?.let { report ->
        val targetBook = readerUiState.pendingModifiedEpubBook ?: readerUiState.activeBook
        ExportChangeReportDialog(
            report = report,
            palette = uiPalette,
            onConfirmExport = {
                readerUiState.pendingExportChangeReport = null
                if (targetBook != null) {
                    readerUiState.pendingModifiedEpubBook = targetBook
                    val slug = targetBook.title.lowercase(Locale.ROOT)
                        .replace(LOWER_SLUG_REGEX, "_")
                        .trim('_')
                        .ifBlank { "bookflow_export" }
                    launchers.exportModifiedEpub.launch("${slug}_edited.epub")
                }
            },
            onDismiss = {
                readerUiState.pendingExportChangeReport = null
                readerUiState.pendingModifiedEpubBook = null
            }
        )
    }

    readerUiState.fatalErrorText?.let { details ->
        ErrorDetailDialog(
            title = "BookFlow Error",
            details = details,
            palette = uiPalette,
            onDismiss = { readerUiState.fatalErrorText = null }
        )
    }
}

/**
 * Coordinates lifecycle-bound reader side effects (fonts CSS, system bars, battery,
 * transient HUD timers, brightness, auto-scroll, startup hydration, and session flushing).
 */
@Composable
internal fun ReaderEffectsHost(
    context: Context,
    intent: Intent?,
    pendingExternalEpubUri: Uri?,
    repository: LibraryRepository,
    dispatchers: AppDispatchers,
    libraryState: LibraryState,
    settingsDraft: SettingsDraft,
    readerUiState: ReaderUiState,
    uiRefs: ReaderUiRefs,
    controller: ReaderSessionController,
    inReader: Boolean,
    overlayOpen: Boolean,
    isLightPalette: Boolean,
    applySystemBars: (SystemBarsVisibility, Boolean) -> Unit,
    applyWindowBrightness: (Float) -> Unit,
    applyKeepScreenOn: (Boolean) -> Unit = {},
    registerLifecycleHooks: (
        onPauseFlush: (() -> Unit)?,
        onResumeClock: (() -> Unit)?,
        onAutoBrightnessEnabled: (() -> Unit)?
    ) -> Unit
) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(settingsDraft.prefs.customFonts) {
        val targetFonts = settingsDraft.prefs.customFonts
        if (targetFonts == uiRefs.cachedCustomFontsList &&
            (targetFonts.isEmpty() || uiRefs.cachedCustomFontsCss.isNotEmpty())
        ) return@LaunchedEffect
        val css = withContext(dispatchers.io) { buildCustomFontsCss(targetFonts) }
        uiRefs.cachedCustomFontsList = targetFonts
        uiRefs.cachedCustomFontsCss = css
    }

    val keepReadingBars by remember(readerUiState, libraryState, settingsDraft) {
        derivedStateOf { readerUiState.keepsReadingSystemBars(libraryState, settingsDraft) }
    }
    LaunchedEffect(
        inReader,
        overlayOpen,
        keepReadingBars,
        settingsDraft.prefs.hideNotificationPanel,
        isLightPalette,
        settingsDraft.prefs.themePresetId,
        settingsDraft.prefs.customBgHex,
        settingsDraft.prefs.uiTheme.colors.background
    ) {
        val showOverlayBars = overlayOpen && !keepReadingBars
        val lightIcons = if (!inReader || showOverlayBars) isLightPalette else !settingsDraft.prefs.isDarkReaderTheme()
        val barVis = SystemBarPolicy.computeVisibility(
            inReader = inReader,
            overlayOpen = overlayOpen,
            hideNotificationPanel = settingsDraft.prefs.hideNotificationPanel,
            keepReadingBars = keepReadingBars
        )
        applySystemBars(barVis, lightIcons)
    }

    LaunchedEffect(inReader, settingsDraft.prefs.statusBar.visible, settingsDraft.prefs.statusBar.showBatteryTime) {
        if (!inReader || !settingsDraft.prefs.statusBar.visible || !settingsDraft.prefs.statusBar.showBatteryTime) {
            return@LaunchedEffect
        }
        while (true) {
            readerUiState.batteryPercent = readDeviceBatteryPercent(context)
            delay(60_000L)
        }
    }

    LaunchedEffect(readerUiState.statusMessage) {
        if (readerUiState.statusMessage != null) {
            delay(2800L)
            readerUiState.statusMessage = null
        }
    }

    LaunchedEffect(readerUiState.edgeHudText) {
        if (readerUiState.edgeHudText != null) {
            delay(1200L)
            readerUiState.edgeHudText = null
        }
    }

    LaunchedEffect(settingsDraft.prefs.brightnessFraction, readerUiState.activeBook?.id, libraryState.isHydratingInitialState) {
        if (libraryState.isHydratingInitialState) return@LaunchedEffect
        applyWindowBrightness(if (readerUiState.activeBook != null) settingsDraft.prefs.brightnessFraction else -1f)
    }

    LaunchedEffect(
        settingsDraft.prefs.keepScreenOn,
        readerUiState.activeBook?.id,
        readerUiState.isBenchmarkRunning,
        libraryState.isHydratingInitialState
    ) {
        if (libraryState.isHydratingInitialState) return@LaunchedEffect
        applyKeepScreenOn(
            readerUiState.isBenchmarkRunning ||
                (readerUiState.activeBook != null && settingsDraft.prefs.keepScreenOn)
        )
    }

    LaunchedEffect(settingsDraft.prefs.brightnessFraction, libraryState.isHydratingInitialState) {
        if (libraryState.isHydratingInitialState) return@LaunchedEffect
        delay(350L)
        val snapshot = settingsDraft.prefs
        withContext(dispatchers.ioWrite) { repository.savePrefs(snapshot) }
    }

    val isTtsSpeakingNow = controller.isTtsSpeaking()
    LaunchedEffect(
        readerUiState.autoScrollEnabled,
        readerUiState.autoScrollPaused,
        isTtsSpeakingNow,
        overlayOpen,
        settingsDraft.prefs.autoScrollSpeed,
        settingsDraft.prefs.paginationMode,
        readerUiState.activeBook?.id
    ) {
        if (!inReader || !readerUiState.autoScrollEnabled || readerUiState.autoScrollPaused || isTtsSpeakingNow || overlayOpen) {
            return@LaunchedEffect
        }
        if (settingsDraft.prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) {
            var accum = 0f
            val density = context.resources.displayMetrics.density
            while (true) {
                delay(16L)
                val wv = uiRefs.owner?.webView ?: continue
                if (wv.canScrollVertically(1)) {
                    accum += (0.55f + settingsDraft.prefs.autoScrollSpeed * 0.42f) * density
                    val px = accum.toInt()
                    if (px >= 1) {
                        accum -= px
                        wv.scrollBy(0, px)
                    }
                } else if (readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
                    delay(700L)
                    controller.navigateChapter(
                        readerUiState.currentChapterIdx + 1,
                        startAtLastPage = false,
                        playEnterAnim = true,
                        forwardEnter = true
                    )
                    delay(600L)
                } else {
                    readerUiState.autoScrollEnabled = false
                    readerUiState.statusMessage = "Reached end of book"
                    break
                }
            }
        } else {
            val intervalMs = (13_000L - settingsDraft.prefs.autoScrollSpeed * 1_050L).coerceAtLeast(2_200L)
            while (true) {
                delay(intervalMs)
                if (readerUiState.currentPage + 1 < readerUiState.totalPages ||
                    readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount
                ) {
                    controller.turnPage(forward = true)
                } else {
                    readerUiState.autoScrollEnabled = false
                    readerUiState.statusMessage = "Reached end of book"
                    break
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        controller.hydrateInitialState(
            explicitBookId = intent?.getStringExtra("openBookId"),
            openLibraryOnly = intent?.getBooleanExtra("openLibraryOnly", false) == true,
            hasPendingExternalEpubUri = pendingExternalEpubUri != null
        )
    }

    LaunchedEffect(readerUiState.activeBook?.id) {
        val currentId = readerUiState.activeBook?.id ?: return@LaunchedEffect
        if (uiRefs.sessionBookId != currentId) {
            uiRefs.sessionBookId = currentId
            uiRefs.sessionSegmentStartMs = SystemClock.elapsedRealtime()
            uiRefs.pendingReadingSeconds = 0L
            uiRefs.pendingDailySeconds.clear()
        } else if (uiRefs.sessionSegmentStartMs == 0L) {
            uiRefs.sessionSegmentStartMs = SystemClock.elapsedRealtime()
        }
        while (readerUiState.activeBook?.id == currentId) {
            delay(30_000L)
            controller.flushActiveBookSession(persistToDisk = true, pauseClock = false, touchTimestamp = false)
        }
    }

    DisposableEffect(Unit) {
        registerLifecycleHooks(
            {
                if (readerUiState.isBenchmarkRunning) {
                    controller.cancelBenchmark()
                }
                uiRefs.prefsPersistJob?.cancel()
                uiRefs.pendingPrefsSnapshot?.let { pending ->
                    uiRefs.pendingPrefsSnapshot = null
                    scope.launch(dispatchers.ioWrite) { repository.savePrefs(pending) }
                }
                controller.flushActiveBookSession(persistToDisk = true, pauseClock = true)
            },
            {
                if (uiRefs.sessionBookId != null && uiRefs.sessionSegmentStartMs == 0L) {
                    uiRefs.sessionSegmentStartMs = SystemClock.elapsedRealtime()
                }
            },
            {
                if (settingsDraft.prefs.brightnessFraction >= 0f) {
                    val next = settingsDraft.prefs.copy(brightnessFraction = -1f)
                    settingsDraft.prefs = next
                    uiRefs.prefsPersistJob?.cancel()
                    uiRefs.pendingPrefsSnapshot = null
                    scope.launch(dispatchers.ioWrite) { repository.savePrefs(next) }
                }
                applyWindowBrightness(-1f)
            }
        )
        onDispose {
            registerLifecycleHooks(null, null, null)
            uiRefs.benchJob?.cancel()
            uiRefs.openBookJob?.cancel()
            uiRefs.styleDebounceJob?.cancel()
            uiRefs.prefsPersistJob?.cancel()
            uiRefs.searchJob?.cancel()
        }
    }
}
