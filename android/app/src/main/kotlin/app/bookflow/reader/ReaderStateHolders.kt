package app.bookflow.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.bookflow.core.common.FrameLatencySnapshot
import app.bookflow.core.epub.EpubBookFontInventory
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
}

/**
 * Library-level state (shelf inventory, bundled font manifest, and bookshelf-wide modals).
 * Extracted as A-1 step 1 with zero behavior change; ready for A-5 saveable wiring in a follow-up.
 */
@Stable
internal class LibraryState(
    initialHydrating: Boolean = true,
    initialFontManifest: List<BundledFontFamily> = BundledFontCatalog.bundledFamilies
) {
    var isHydratingInitialState by mutableStateOf(initialHydrating)
    var fontManifest by mutableStateOf(initialFontManifest)
    var books by mutableStateOf<List<LocalBookRecord>>(emptyList())
    var isImporting by mutableStateOf(false)

    var showAppThemeModal by mutableStateOf(false)
    var showLibrarySettingsModal by mutableStateOf(false)
    var showAboutModal by mutableStateOf(false)
    var showCalendarModal by mutableStateOf(false)
    var showFontLicenses by mutableStateOf(false)
    var showCustomFontsModal by mutableStateOf(false)
    var infoModalBook by mutableStateOf<LocalBookRecord?>(null)
    var removeConfirmBook by mutableStateOf<LocalBookRecord?>(null)

    fun hasOpenModal(): Boolean =
        showAppThemeModal ||
            showLibrarySettingsModal ||
            showAboutModal ||
            showCalendarModal ||
            showFontLicenses ||
            showCustomFontsModal ||
            infoModalBook != null ||
            removeConfirmBook != null
}

/**
 * Reader style/preferences draft and settings sheet state.
 * Optional initial tab/open parameters keep A-5 (`rememberSaveable`) localized to the factory.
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
}

/**
 * Active-book reading session, overlay, selection, search, and telemetry state.
 * Extracted as A-1 step 1 with zero behavior change; optional initial parameters prepare A-5.
 */
@Stable
internal class ReaderUiState(
    initialMetricsSnap: FrameLatencySnapshot,
    initialTocDrawerOpen: Boolean = false,
    initialTocDrawerTab: Int = 0,
    initialShowGlossaryDrawer: Boolean = false,
    initialLastSearchedQuery: String = ""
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
    var quoteShareText by mutableStateOf<String?>(null)
    var shareTextCandidate by mutableStateOf<String?>(null)
    var shareSheetInitialMode by mutableStateOf(ShareSheetMode.SELECTION)
    var activeFootnote by mutableStateOf<FootnotePopupState?>(null)
    var lookupTerm by mutableStateOf<String?>(null)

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
    var batteryPercent by mutableIntStateOf(100)

    var searchMatches by mutableStateOf<List<InBookSearchMatch>>(emptyList())
    var lastSearchedQuery by mutableStateOf(initialLastSearchedQuery)
    var isSearching by mutableStateOf(false)

    var metricsSnap by mutableStateOf(initialMetricsSnap)
    var webViewInfo by mutableStateOf("WebView")
    var isBenchmarkRunning by mutableStateOf(false)

    fun hasOpenOverlay(libraryState: LibraryState, settingsDraft: SettingsDraft): Boolean =
        chromeVisible ||
            settingsDraft.hasOpenOverlay() ||
            tocDrawerOpen ||
            showGlossaryDrawer ||
            imageGalleryIndex != null ||
            quoteShareText != null ||
            shareTextCandidate != null ||
            activeAnnotationPreview != null ||
            noteDraftState != null ||
            paragraphDraftState != null ||
            lookupTerm != null ||
            libraryState.hasOpenModal() ||
            fatalErrorText != null
}

@Composable
internal fun rememberLibraryState(): LibraryState = remember { LibraryState() }

@Composable
internal fun rememberSettingsDraft(): SettingsDraft = remember { SettingsDraft() }

@Composable
internal fun rememberReaderUiState(
    initialMetricsSnap: () -> FrameLatencySnapshot
): ReaderUiState = remember { ReaderUiState(initialMetricsSnap = initialMetricsSnap()) }
