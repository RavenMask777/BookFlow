package app.bookflow.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.bookflow.core.book.GlossaryConflictStrategy
import app.bookflow.core.book.GlossaryPackFormat
import app.bookflow.core.common.FrameLatencySnapshot
import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.epub.EpubExportChangeReport
import app.bookflow.core.epub.EpubImageRef
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.DurableAnchor
import app.bookflow.reader.controller.PullStateUpdate
import app.bookflow.reader.controller.ReaderContainer
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.CustomFontRecord
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.HighlightStyle
import app.bookflow.reader.data.InBookSearchMatch
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.ParagraphEditRecord
import app.bookflow.reader.style.BundledFontCatalog
import app.bookflow.reader.ui.ColorSlotTarget
import app.bookflow.reader.ui.SettingsTabId
import app.bookflow.reader.ui.ShareSheetMode
import app.bookflow.reader.webview.ReaderWebViewOwner
import app.bookflow.reader.webview.SelectionBounds
import app.bookflow.reader.webview.SelectionParagraphInfo
import kotlinx.coroutines.Job

internal data class NoteDraftState(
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

internal data class FootnotePopupState(
    val href: String,
    val label: String,
    val bodyText: String,
    val bounds: SelectionBounds? = null
)

internal data class ImageLongPressState(
    val archivePath: String,
    val fileName: String,
    val alt: String,
    val caption: String
)

internal data class EditProvenanceState(
    val kind: String,
    val id: String,
    val original: String,
    val current: String
)

internal data class ParagraphDraftState(
    val existingId: String? = null,
    val bookId: String,
    val chapterIndex: Int,
    val chapterHref: String,
    val chapterTitle: String,
    val elementPath: String,
    val originalText: String,
    val initialEditedText: String
)

/**
 * Non-snapshot imperative handles owned by the root reader host across recompositions.
 */
internal class ReaderUiRefs {
    var container: ReaderContainer? = null
    var owner: ReaderWebViewOwner? = null
    var openBookJob: Job? = null
    var benchJob: Job? = null
    var styleDebounceJob: Job? = null
    var prefsPersistJob: Job? = null
    var pendingPrefsSnapshot: AppReaderPrefs? = null
    var searchJob: Job? = null
    var lastSeenPerfRevision: Long = -1L
    var cachedCustomFontsList: List<CustomFontRecord> = emptyList()
    var cachedCustomFontsCss: String = ""
    var sessionBookId: String? = null
    var sessionSegmentStartMs: Long = 0L
    var pendingReadingSeconds: Long = 0L
    val pendingDailySeconds = linkedMapOf<String, Long>()
    var dirtyProgress: Boolean = false
    var pendingAnchorRestoreOnLayout: Boolean = false
    var pendingAnchorRestoreTarget: DurableAnchor? = null
    var suppressNextVerticalLocation: Boolean = false
    var lastNativePageTurnTarget: Int? = null
    var lastNativePageTurnAtMs: Long = 0L
}

/**
 * Library-level state (shelf inventory, bundled font manifest, and bookshelf-wide modals).
 * Cheap modal visibility flags survive process death via `rememberSaveable` (A-5).
 */
@Stable
internal class LibraryState(
    initialHydrating: Boolean = true,
    initialFontManifest: List<BundledFontFamily> = BundledFontCatalog.bundledFamilies,
    initialShowAppThemeModal: Boolean = false,
    initialShowLibrarySettingsModal: Boolean = false,
    initialShowAboutModal: Boolean = false,
    initialShowCalendarModal: Boolean = false,
    initialShowFontLicenses: Boolean = false,
    initialShowCustomFontsModal: Boolean = false
) {
    var isHydratingInitialState by mutableStateOf(initialHydrating)
    var fontManifest by mutableStateOf(initialFontManifest)
    var books by mutableStateOf<List<LocalBookRecord>>(emptyList())
    var isImporting by mutableStateOf(false)

    var showAppThemeModal by mutableStateOf(initialShowAppThemeModal)
    var showLibrarySettingsModal by mutableStateOf(initialShowLibrarySettingsModal)
    var showAboutModal by mutableStateOf(initialShowAboutModal)
    var showCalendarModal by mutableStateOf(initialShowCalendarModal)
    var showFontLicenses by mutableStateOf(initialShowFontLicenses)
    var showCustomFontsModal by mutableStateOf(initialShowCustomFontsModal)
    var infoModalBook by mutableStateOf<LocalBookRecord?>(null)
    var toolsModalRequest by mutableStateOf<Pair<LocalBookRecord, Int>?>(null)
    var removeConfirmBook by mutableStateOf<LocalBookRecord?>(null)
    var pendingExportBookIds by mutableStateOf<Set<String>?>(null)

    fun hasOpenModal(): Boolean =
        showAppThemeModal ||
            showLibrarySettingsModal ||
            showAboutModal ||
            showCalendarModal ||
            showFontLicenses ||
            showCustomFontsModal ||
            infoModalBook != null ||
            toolsModalRequest != null ||
            removeConfirmBook != null

    companion object {
        val Saver = listSaver<LibraryState, Boolean>(
            save = { state ->
                listOf(
                    state.showAppThemeModal,
                    state.showLibrarySettingsModal,
                    state.showAboutModal,
                    state.showCalendarModal,
                    state.showFontLicenses,
                    state.showCustomFontsModal
                )
            },
            restore = { saved ->
                LibraryState(
                    initialShowAppThemeModal = saved.getOrElse(0) { false },
                    initialShowLibrarySettingsModal = saved.getOrElse(1) { false },
                    initialShowAboutModal = saved.getOrElse(2) { false },
                    initialShowCalendarModal = saved.getOrElse(3) { false },
                    initialShowFontLicenses = saved.getOrElse(4) { false },
                    initialShowCustomFontsModal = saved.getOrElse(5) { false }
                )
            }
        )
    }
}

/**
 * Reader style/preferences draft and settings sheet state.
 * Open sheet flag and active tab enum survive process death via `rememberSaveable` (A-5).
 */
@Stable
internal class SettingsDraft(
    initialPrefs: AppReaderPrefs = AppReaderPrefs(),
    initialSheetOpen: Boolean = false,
    initialTab: SettingsTabId = SettingsTabId.VISUAL
) {
    var prefs by mutableStateOf(initialPrefs)
    var detectedEpubCss by mutableStateOf<DetectedEpubCss?>(null)
    var styleVersion by mutableIntStateOf(1)
    var settingsSheetOpen by mutableStateOf(initialSheetOpen)
    var settingsTab by mutableStateOf(initialTab)
    var activeColorPickerTarget by mutableStateOf<ColorSlotTarget?>(null)

    fun hasOpenOverlay(): Boolean =
        settingsSheetOpen || activeColorPickerTarget != null

    companion object {
        val Saver = listSaver<SettingsDraft, Any>(
            save = { state ->
                listOf(
                    state.settingsSheetOpen,
                    state.settingsTab.name
                )
            },
            restore = { saved ->
                val tabName = saved.getOrNull(1) as? String
                val tab = SettingsTabId.entries.firstOrNull { it.name == tabName } ?: SettingsTabId.VISUAL
                SettingsDraft(
                    initialSheetOpen = (saved.getOrNull(0) as? Boolean) ?: false,
                    initialTab = tab
                )
            }
        )
    }
}

/**
 * Active-book reading session, overlay, selection, search, and telemetry state.
 * Cheap user-visible UI state (open drawers, tab index, search query, share mode) survives
 * process death via `rememberSaveable` (A-5).
 */
@Stable
internal class ReaderUiState(
    initialMetricsSnap: FrameLatencySnapshot,
    initialTocDrawerOpen: Boolean = false,
    initialTocDrawerTab: Int = 0,
    initialShowGlossaryDrawer: Boolean = false,
    initialLastSearchedQuery: String = "",
    initialShareSheetMode: ShareSheetMode = ShareSheetMode.SELECTION
) {
    var bookmarks by mutableStateOf<List<BookmarkRecord>>(emptyList())
    var annotations by mutableStateOf<List<AnnotationRecord>>(emptyList())
    var glossary by mutableStateOf<List<GlossaryRuleRecord>>(emptyList())
    var paragraphEdits by mutableStateOf<List<ParagraphEditRecord>>(emptyList())
    var activeBook by mutableStateOf<LocalBookRecord?>(null)

    var chromeVisible by mutableStateOf(false)
    var tocDrawerOpen by mutableStateOf(initialTocDrawerOpen)
    var tocDrawerTab by mutableIntStateOf(initialTocDrawerTab)
    var fatalErrorText by mutableStateOf<String?>(null)
    var statusMessage by mutableStateOf<String?>(null)

    var activeAnnotationPreview by mutableStateOf<AnnotationRecord?>(null)
    var noteDraftState by mutableStateOf<NoteDraftState?>(null)
    var paragraphDraftState by mutableStateOf<ParagraphDraftState?>(null)
    var showGlossaryDrawer by mutableStateOf(initialShowGlossaryDrawer)
    var glossaryPrefill by mutableStateOf("")
    var imageGalleryIndex by mutableStateOf<Int?>(null)
    var bookImagePaths by mutableStateOf<List<String>>(emptyList())
    var bookImageRefs by mutableStateOf<List<EpubImageRef>>(emptyList())
    var bookFontInventory by mutableStateOf<EpubBookFontInventory?>(null)
    var pendingExportImage by mutableStateOf<Pair<String, ByteArray>?>(null)
    var pendingModifiedEpubBook by mutableStateOf<LocalBookRecord?>(null)
    var pendingGlossaryExport by mutableStateOf<Triple<List<GlossaryRuleRecord>, GlossaryPackFormat, String?>?>(null)
    var pendingGlossaryImport by mutableStateOf<Pair<String?, GlossaryConflictStrategy>?>(null)
    var pendingNotesExport by mutableStateOf<PendingNotesExport?>(null)
    var quoteShareText by mutableStateOf<String?>(null)
    var shareTextCandidate by mutableStateOf<String?>(null)
    var shareSheetInitialMode by mutableStateOf(initialShareSheetMode)
    var activeFootnote by mutableStateOf<FootnotePopupState?>(null)
    var activeImageLongPress by mutableStateOf<ImageLongPressState?>(null)
    var activeEditProvenance by mutableStateOf<EditProvenanceState?>(null)
    var pendingExportChangeReport by mutableStateOf<EpubExportChangeReport?>(null)
    var isBuildingExportReport by mutableStateOf(false)
    val exportLog = SessionExportLog()
    var exportLogRevision by mutableIntStateOf(0)
    var bookToolsInitialTab by mutableStateOf<Int?>(null)
    var lookupTerm by mutableStateOf<String?>(null)
    var volumeKeyHintShown by mutableStateOf(false)

    var currentChapterIdx by mutableIntStateOf(0)
    var chapterCount by mutableIntStateOf(1)
    var currentPage by mutableIntStateOf(0)
    var totalPages by mutableIntStateOf(1)
    var lastAnchor by mutableStateOf<DurableAnchor?>(null)
    var pendingTargetPage by mutableStateOf<Int?>(null)
    var pendingFragment by mutableStateOf<String?>(null)
    var pendingEnterAnimForward by mutableStateOf<Boolean?>(null)

    var selectedText by mutableStateOf("")
    var selectionBounds by mutableStateOf<SelectionBounds?>(null)
    var selectionParagraph by mutableStateOf<SelectionParagraphInfo?>(null)
    var pullState by mutableStateOf(PullStateUpdate())
    var edgeHudText by mutableStateOf<String?>(null)
    var autoScrollEnabled by mutableStateOf(false)
    var autoScrollPaused by mutableStateOf(false)
    var ttsLineTopRatio by mutableStateOf<Float?>(null)
    var ttsLineBottomRatio by mutableStateOf<Float?>(null)
    var perBookProfileActive by mutableStateOf(false)
    var batteryPercent by mutableIntStateOf(100)

    var searchMatches by mutableStateOf<List<InBookSearchMatch>>(emptyList())
    var lastSearchedQuery by mutableStateOf(initialLastSearchedQuery)
    var isSearching by mutableStateOf(false)
    var searchCaseSensitive by mutableStateOf(false)
    var searchWholeWord by mutableStateOf(false)
    var searchCurrentChapterOnly by mutableStateOf(false)
    var searchTruncated by mutableStateOf(false)
    var searchProgressText by mutableStateOf("")
    var recentSearches by mutableStateOf<List<String>>(emptyList())
    var activeSearchMatchIndex by mutableIntStateOf(-1)
    var searchOpenRequestSeq by mutableIntStateOf(0)
    var searchQueryPrefill by mutableStateOf<String?>(null)

    var metricsSnap by mutableStateOf(initialMetricsSnap)
    var webViewInfo by mutableStateOf("WebView")
    var isBenchmarkRunning by mutableStateOf(false)
    var benchmarkProgressStep by mutableIntStateOf(0)
    var benchmarkProgressTotal by mutableIntStateOf(0)
    var benchmarkProgressLabel by mutableStateOf("")

    fun hasBlockingModalOverlay(libraryState: LibraryState, settingsDraft: SettingsDraft): Boolean =
        settingsDraft.hasOpenOverlay() ||
            showGlossaryDrawer ||
            imageGalleryIndex != null ||
            quoteShareText != null ||
            shareTextCandidate != null ||
            activeAnnotationPreview != null ||
            noteDraftState != null ||
            paragraphDraftState != null ||
            lookupTerm != null ||
            activeImageLongPress != null ||
            activeEditProvenance != null ||
            pendingExportChangeReport != null ||
            bookToolsInitialTab != null ||
            libraryState.hasOpenModal() ||
            fatalErrorText != null

    fun hasModalOverlay(libraryState: LibraryState, settingsDraft: SettingsDraft): Boolean =
        tocDrawerOpen || hasBlockingModalOverlay(libraryState, settingsDraft)

    fun hasNonTocOverlay(libraryState: LibraryState, settingsDraft: SettingsDraft): Boolean =
        chromeVisible || hasBlockingModalOverlay(libraryState, settingsDraft)

    fun hasOpenOverlay(libraryState: LibraryState, settingsDraft: SettingsDraft): Boolean =
        tocDrawerOpen || hasNonTocOverlay(libraryState, settingsDraft)

    fun keepsReadingSystemBars(libraryState: LibraryState, settingsDraft: SettingsDraft): Boolean =
        tocDrawerOpen && !hasNonTocOverlay(libraryState, settingsDraft)

    companion object {
        fun saver(initialMetricsSnap: () -> FrameLatencySnapshot) = listSaver<ReaderUiState, Any>(
            save = { state ->
                listOf(
                    state.tocDrawerOpen,
                    state.tocDrawerTab,
                    state.showGlossaryDrawer,
                    state.lastSearchedQuery,
                    state.shareSheetInitialMode.name
                )
            },
            restore = { saved ->
                val modeName = saved.getOrNull(4) as? String
                val shareMode = ShareSheetMode.entries.firstOrNull { it.name == modeName }
                    ?: ShareSheetMode.SELECTION
                ReaderUiState(
                    initialMetricsSnap = initialMetricsSnap(),
                    initialTocDrawerOpen = (saved.getOrNull(0) as? Boolean) ?: false,
                    initialTocDrawerTab = (saved.getOrNull(1) as? Int) ?: 0,
                    initialShowGlossaryDrawer = (saved.getOrNull(2) as? Boolean) ?: false,
                    initialLastSearchedQuery = (saved.getOrNull(3) as? String).orEmpty(),
                    initialShareSheetMode = shareMode
                )
            }
        )
    }
}

@Composable
internal fun rememberLibraryState(): LibraryState =
    rememberSaveable(saver = LibraryState.Saver) { LibraryState() }

@Composable
internal fun rememberSettingsDraft(): SettingsDraft =
    rememberSaveable(saver = SettingsDraft.Saver) { SettingsDraft() }

@Composable
internal fun rememberReaderUiState(
    initialMetricsSnap: () -> FrameLatencySnapshot
): ReaderUiState = rememberSaveable(saver = ReaderUiState.saver(initialMetricsSnap)) {
    ReaderUiState(initialMetricsSnap = initialMetricsSnap())
}
