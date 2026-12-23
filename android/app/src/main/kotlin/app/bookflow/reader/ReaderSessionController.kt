package app.bookflow.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.core.content.FileProvider
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.ArchivePathGuard
import app.bookflow.core.epub.BookReplaceMatch
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubEditingMoatEngine
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.epub.EpubTermExportEngine
import app.bookflow.core.epub.PlainTextAndFb2ToEpubConverter
import app.bookflow.core.epub.TermReplacementSpec
import app.bookflow.core.model.BookProfile
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.DurableAnchor
import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PageHint
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.ReaderSettings
import app.bookflow.migration.LegacyBookFlowMigrator
import app.bookflow.migration.MigrationPhase
import app.bookflow.reader.controller.PullDirection
import app.bookflow.reader.controller.PullStateUpdate
import app.bookflow.reader.controller.ReaderContainer
import app.bookflow.reader.controller.ReaderControllerListener
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BUILT_IN_CORPUS
import app.bookflow.reader.data.BackgroundTexturePreset
import app.bookflow.reader.data.BookProfileStore
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.ChapterShareFormat
import app.bookflow.reader.data.CorpusDescriptor
import app.bookflow.reader.data.CustomFontRecord
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.ExternalAppTarget
import app.bookflow.reader.data.ExternalShareHelper
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.buildCustomFontsCss
import app.bookflow.reader.data.buildEngineTapZoneGrid
import app.bookflow.reader.data.buildFontRoleOverridesJson
import app.bookflow.reader.data.computeOverallPercent
import app.bookflow.reader.data.inferFontMimeType
import app.bookflow.reader.data.isValidFontBinary
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.InBookSearchMatch
import app.bookflow.reader.data.ParagraphEditRecord
import app.bookflow.reader.data.resolveStartupBookTarget
import app.bookflow.reader.style.BundledFontCatalog
import app.bookflow.reader.ui.BookProfileUiState
import app.bookflow.reader.ui.ReaderTtsActions
import app.bookflow.reader.ui.ReaderTtsUiState
import app.bookflow.reader.ui.SettingsTabId
import app.bookflow.reader.ui.ShareSheetMode
import app.bookflow.reader.webview.ReaderWebViewCallbacks
import app.bookflow.reader.webview.ReaderWebViewOwner
import app.bookflow.reader.webview.SelectionBounds
import app.bookflow.reader.webview.SelectionParagraphInfo
import app.bookflow.reader.webview.VirtualOriginConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

internal val TAG_STRIPPER_REGEX = Regex("<[^>]+>")
internal val WS_COLLAPSE_REGEX = Regex("\\s+")
internal val WS_NBSP_REGEX = Regex("[\\s\\u00A0]+")
internal val SAFE_FILENAME_REGEX = Regex("[^a-zA-Z0-9._-]")
internal val SLUG_REGEX = Regex("[^a-zA-Z0-9._-]+")
internal val SEPARATOR_REGEX = Regex("[_-]+")
internal val LOWER_SLUG_REGEX = Regex("[^a-z0-9]+")

/**
 * Named bridge from the reader WebView into the activity's state holders and session controller.
 * Extracted from PrototypeActivity as A-1 step 3 with identical behavior.
 */
internal class AppReaderWebViewCallbacks(
    private val filesDir: File,
    private val perfRecorder: PerfRecorder,
    private val libraryState: LibraryState,
    private val settingsDraft: SettingsDraft,
    private val readerUiState: ReaderUiState,
    private val uiRefs: ReaderUiRefs,
    private val controller: ReaderSessionController,
    private val getActiveArchive: () -> EpubArchiveSession?
) : ReaderWebViewCallbacks {

    override fun onDocumentReady(sessionId: String) {
        runCatching { File(filesDir, "pending_open_book_id.txt").delete() }
        settingsDraft.styleVersion += 1
        val bookId = readerUiState.activeBook?.id
        val engineSettings = controller.buildEngineSettingsForChapter(
            p = settingsDraft.prefs,
            bookId = bookId,
            chapterIndex = readerUiState.currentChapterIdx
        )
        val goEnd = readerUiState.pendingTargetPage == Int.MAX_VALUE
        uiRefs.owner?.applyStyle(
            engineSettings,
            settingsDraft.styleVersion,
            readerUiState.pendingTargetPage,
            scrollToEnd = goEnd
        )
        controller.continueTtsIfAwaitingChapter()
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
        settingsDraft.detectedEpubCss = detected
        if (settingsDraft.prefs.followEpubCss && detected.hasProse) {
            val synced = settingsDraft.prefs.withDetectedEpubCss(detected)
            if (synced != settingsDraft.prefs) {
                controller.persistPrefs(synced)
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
        readerUiState.totalPages = pageCount
        val hadPendingTarget = readerUiState.pendingTargetPage != null
        val fragToApply = readerUiState.pendingFragment
        readerUiState.pendingFragment = null
        val targetIdx = if (readerUiState.pendingTargetPage == Int.MAX_VALUE) {
            (pageCount - 1).coerceAtLeast(0)
        } else {
            readerUiState.pendingTargetPage ?: currentPageIdx
        }.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        readerUiState.pendingTargetPage = null
        readerUiState.currentPage = targetIdx

        val owner = uiRefs.owner
        val container = uiRefs.container
        val shouldRestoreAnchor = uiRefs.pendingAnchorRestoreOnLayout
        val anchorToRestore = uiRefs.pendingAnchorRestoreTarget ?: readerUiState.lastAnchor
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

        val enterDir = readerUiState.pendingEnterAnimForward
        readerUiState.pendingEnterAnimForward = null
        if (container != null && container.hasPendingChapterTransition()) {
            if (owner != null) {
                owner.whenNextVisualFrameReady {
                    container.revealPendingChapterTransition()
                }
            } else {
                container.revealPendingChapterTransition()
            }
        } else if (enterDir != null && owner != null && (settingsDraft.prefs.paginationMode == PaginationMode.VERTICAL_SCROLL || settingsDraft.prefs.transitionMode != PageTransitionMode.INSTANT)) {
            owner.triggerChapterReveal(enterDir, settingsDraft.prefs.animationSpeedMs)
        }

        controller.syncActiveBookProgress(persistToDisk = false)
        uiRefs.lastSeenPerfRevision = perfRecorder.revision
        readerUiState.metricsSnap = perfRecorder.snapshot()
    }

    override fun onLocationUpdated(
        sessionId: String,
        anchor: DurableAnchor,
        pageHint: PageHint?
    ) {
        readerUiState.lastAnchor = anchor
        if (pageHint != null) {
            readerUiState.currentPage = pageHint.index
            readerUiState.totalPages = pageHint.pageCount
        }
        controller.syncActiveBookProgress(persistToDisk = false)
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
        readerUiState.selectedText = cleaned
        readerUiState.selectionBounds = normBounds
        readerUiState.selectionParagraph = if (active) paragraph else null
    }

    override fun onAnnotationTapped(annotationId: String) {
        val match = readerUiState.annotations.firstOrNull { it.id == annotationId } ?: return
        readerUiState.activeAnnotationPreview = match
    }

    override fun onFootnoteLinkTapped(
        href: String,
        label: String,
        inlineFootnoteHtml: String?,
        bounds: SelectionBounds?
    ) {
        readerUiState.activeFootnote = FootnotePopupState(
            href = href,
            label = label,
            bodyText = inlineFootnoteHtml.orEmpty(),
            bounds = bounds
        )
    }

    override fun onImageLongPressed(src: String, alt: String, caption: String) {
        val archive = getActiveArchive() ?: return
        val raw = src.trim().substringBefore('#').substringBefore('?')
        if (raw.isEmpty() || raw.startsWith("data:", ignoreCase = true)) return
        val bookPrefix = "${VirtualOriginConfig.ORIGIN}/book/"
        val relative = when {
            raw.startsWith(bookPrefix) -> raw.removePrefix(bookPrefix).substringAfter('/', "")
            raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> return
            raw.startsWith("/") -> raw.trimStart('/')
            else -> {
                val chapterDir = archive.manifest.spine
                    .getOrNull(readerUiState.currentChapterIdx)
                    ?.href
                    ?.substringBeforeLast('/', "")
                    .orEmpty()
                if (chapterDir.isNotEmpty()) "$chapterDir/$raw" else raw
            }
        }
        val decoded = runCatching { URLDecoder.decode(relative, "UTF-8") }.getOrDefault(relative)
        val safePath = runCatching { ArchivePathGuard.normalize(decoded) }.getOrNull() ?: return
        if (safePath.isBlank()) return
        val fileName = safePath.substringAfterLast('/').ifBlank { "image.png" }
        readerUiState.activeImageLongPress = ImageLongPressState(
            archivePath = safePath,
            fileName = fileName,
            alt = alt.trim(),
            caption = caption.trim()
        )
    }

    override fun onEditProvenanceTapped(kind: String, id: String, original: String, current: String) {
        val cleanKind = kind.trim().lowercase(Locale.ROOT)
        if (cleanKind != "glossary" && cleanKind != "paragraph") return
        readerUiState.activeEditProvenance = EditProvenanceState(
            kind = cleanKind,
            id = id.trim(),
            original = original,
            current = current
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
        val archive = getActiveArchive() ?: return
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
            if (spineMatch.index == readerUiState.currentChapterIdx && frag != null) {
                uiRefs.owner?.goToAnchor(
                    DurableAnchor(elementPath = "root", elementId = frag),
                    fragment = frag
                )
            } else {
                controller.navigateChapter(spineMatch.index, startAtLastPage = false, fragment = frag)
            }
        } else if (frag != null) {
            uiRefs.owner?.goToAnchor(
                DurableAnchor(elementPath = "root", elementId = frag),
                fragment = frag
            )
        }
    }

    override fun onExternalLinkBlocked(url: String) {
        readerUiState.statusMessage = "External link blocked (offline security)"
    }

    override fun onRendererCrashed(didCrash: Boolean) {
        BookFlowApplication.recordBreadcrumb("renderer_crash", "didCrash=$didCrash ch=${readerUiState.currentChapterIdx}")
        readerUiState.statusMessage = "Reader view crashed — recovering..."
        val container = uiRefs.container ?: return
        val owner = uiRefs.owner ?: return
        container.transitionCoordinator.cancel()
        runCatching {
            val recreated = owner.createWebView(container.context)
            container.attachWebView(recreated)
            readerUiState.pendingTargetPage = null
            uiRefs.pendingAnchorRestoreTarget = readerUiState.lastAnchor
            uiRefs.pendingAnchorRestoreOnLayout = readerUiState.lastAnchor != null
            owner.loadChapter(readerUiState.currentChapterIdx)
        }.onFailure { err ->
            readerUiState.fatalErrorText = err.stackTraceToString().take(1800)
        }
    }

    override fun onBridgeError(code: String) {
        readerUiState.statusMessage = "Reader bridge error: $code"
    }
}

/**
 * Named gesture/key/drag listener bridging `ReaderContainer` to state holders and session controller.
 * Extracted from PrototypeActivity as A-1 step 3 with identical behavior.
 */
internal class AppReaderControllerListener(
    private val context: Context,
    private val libraryState: LibraryState,
    private val settingsDraft: SettingsDraft,
    private val readerUiState: ReaderUiState,
    private val uiRefs: ReaderUiRefs,
    private val owner: ReaderWebViewOwner,
    private val controller: ReaderSessionController,
    private val applyWindowBrightness: (Float) -> Unit
) : ReaderControllerListener {

    override fun onZoneOrKeyAction(action: NineZoneAction) {
        if (settingsDraft.settingsSheetOpen || readerUiState.tocDrawerOpen || readerUiState.chromeVisible) {
            settingsDraft.settingsSheetOpen = false
            readerUiState.tocDrawerOpen = false
            readerUiState.chromeVisible = false
            return
        }
        when (action) {
            NineZoneAction.NEXT_PAGE -> controller.turnPage(forward = true)
            NineZoneAction.PREV_PAGE -> controller.turnPage(forward = false)
            NineZoneAction.NEXT_CHAPTER -> {
                if (readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
                    controller.navigateChapterWithTransition(
                        readerUiState.currentChapterIdx + 1,
                        startAtLastPage = false,
                        forwardEnter = true
                    )
                }
            }
            NineZoneAction.PREV_CHAPTER -> {
                if (readerUiState.currentChapterIdx > 0) {
                    controller.navigateChapterWithTransition(
                        readerUiState.currentChapterIdx - 1,
                        startAtLastPage = true,
                        forwardEnter = false
                    )
                }
            }
            NineZoneAction.TOGGLE_MENU -> readerUiState.chromeVisible = !readerUiState.chromeVisible
            NineZoneAction.BOOKMARK -> controller.toggleBookmarkAtCurrentPosition()
            NineZoneAction.TOC -> {
                readerUiState.tocDrawerTab = 0
                readerUiState.tocDrawerOpen = true
            }
            NineZoneAction.OPTIONS -> {
                settingsDraft.settingsTab = SettingsTabId.VISUAL
                settingsDraft.settingsSheetOpen = true
            }
            NineZoneAction.NONE -> Unit
        }
    }

    override fun onZoneTapped(col: Int, row: Int, action: NineZoneAction) {
        val idx = (row * 3 + col).coerceIn(0, 8)
        val activeZones = settingsDraft.prefs.tapZonesForMode(settingsDraft.prefs.paginationMode)
        val rawChoice = activeZones.getOrElse(idx) { TapZoneChoice.DEFAULT }
        when (resolveEffectiveTapZoneChoice(rawChoice, idx)) {
            TapZoneChoice.PREV_PAGE -> controller.turnPage(forward = false)
            TapZoneChoice.NEXT_PAGE -> controller.turnPage(forward = true)
            TapZoneChoice.TOGGLE_CHROME -> readerUiState.chromeVisible = !readerUiState.chromeVisible
            TapZoneChoice.NEXT_CHAPTER -> {
                if (readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
                    controller.navigateChapterWithTransition(
                        readerUiState.currentChapterIdx + 1,
                        startAtLastPage = false,
                        forwardEnter = true
                    )
                }
            }
            TapZoneChoice.PREV_CHAPTER -> {
                if (readerUiState.currentChapterIdx > 0) {
                    controller.navigateChapterWithTransition(
                        readerUiState.currentChapterIdx - 1,
                        startAtLastPage = true,
                        forwardEnter = false
                    )
                }
            }
            TapZoneChoice.BOOKMARKS -> controller.toggleBookmarkAtCurrentPosition()
            TapZoneChoice.TOC -> {
                readerUiState.tocDrawerTab = 0
                readerUiState.tocDrawerOpen = true
            }
            TapZoneChoice.OPTIONS -> {
                settingsDraft.settingsTab = SettingsTabId.VISUAL
                settingsDraft.settingsSheetOpen = true
            }
            TapZoneChoice.NONE,
            TapZoneChoice.DEFAULT -> Unit
        }
    }

    override fun onBrightnessGesture(newBrightness: Float) {
        settingsDraft.prefs = settingsDraft.prefs.copy(brightnessFraction = newBrightness)
        applyWindowBrightness(newBrightness)
        readerUiState.edgeHudText = "Brightness ${(newBrightness * 100f).roundToInt()}%"
    }

    override fun onFontSizeGesture(newFontSizePx: Int) {
        readerUiState.edgeHudText = "Font Size $newFontSizePx px"
        if (newFontSizePx != settingsDraft.prefs.fontSizePx) {
            controller.updateAndApplyPrefs(
                settingsDraft.prefs.copy(fontSizePx = newFontSizePx, followEpubCss = false),
                preserveAnchor = true,
                debounceMs = 0L
            )
        }
    }

    override fun onVerticalPullChanged(pull: PullStateUpdate) {
        readerUiState.pullState = pull
    }

    override fun onVerticalPullTriggered(direction: PullDirection) {
        if (direction == PullDirection.NEXT && readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
            controller.navigateChapter(
                readerUiState.currentChapterIdx + 1,
                startAtLastPage = false,
                playEnterAnim = true,
                forwardEnter = true
            )
        } else if (direction == PullDirection.PREV && readerUiState.currentChapterIdx > 0) {
            controller.navigateChapter(
                readerUiState.currentChapterIdx - 1,
                startAtLastPage = true,
                playEnterAnim = true,
                forwardEnter = false
            )
        }
    }

    override fun canInteractiveTurnWithinChapter(forward: Boolean): Boolean {
        if (settingsDraft.prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) return false
        return if (forward) {
            readerUiState.currentPage + 1 < readerUiState.totalPages
        } else {
            readerUiState.currentPage > 0
        }
    }

    override fun canInteractiveTurn(forward: Boolean): Boolean {
        if (settingsDraft.prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) return false
        return if (forward) {
            readerUiState.currentPage + 1 < readerUiState.totalPages ||
                readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount
        } else {
            readerUiState.currentPage > 0 || readerUiState.currentChapterIdx > 0
        }
    }

    override fun isCrossChapterTurn(forward: Boolean): Boolean {
        if (settingsDraft.prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) return false
        return if (forward) {
            readerUiState.currentPage + 1 >= readerUiState.totalPages &&
                readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount
        } else {
            readerUiState.currentPage <= 0 && readerUiState.currentChapterIdx > 0
        }
    }

    override fun commitPageForDrag(forward: Boolean) {
        if (forward && readerUiState.currentPage + 1 >= readerUiState.totalPages && readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
            controller.performPageTurnHaptic()
            controller.navigateChapter(
                idx = readerUiState.currentChapterIdx + 1,
                startAtLastPage = false,
                playEnterAnim = false,
                forwardEnter = true,
                preserveTransitionHold = true
            )
            return
        }
        if (!forward && readerUiState.currentPage <= 0 && readerUiState.currentChapterIdx > 0) {
            controller.performPageTurnHaptic()
            controller.navigateChapter(
                idx = readerUiState.currentChapterIdx - 1,
                startAtLastPage = true,
                playEnterAnim = false,
                forwardEnter = false,
                preserveTransitionHold = true
            )
            return
        }
        val target = if (forward) (readerUiState.currentPage + 1) else (readerUiState.currentPage - 1)
        val clamped = target.coerceIn(0, (readerUiState.totalPages - 1).coerceAtLeast(0))
        readerUiState.currentPage = clamped
        controller.performPageTurnHaptic()
        when (settingsDraft.prefs.paginationMode) {
            PaginationMode.PROTO_A_NATIVE_SCROLL ->
                uiRefs.container?.let { c -> owner.scrollToPageNative(clamped, c.width) }
            PaginationMode.PROTO_A_JS_SCROLL ->
                owner.goToPageJs(clamped)
            PaginationMode.VERTICAL_SCROLL -> Unit
        }
        controller.syncActiveBookProgress(persistToDisk = false)
    }

    override fun revertPageForDrag(forward: Boolean) {
        val restored = if (forward) (readerUiState.currentPage - 1) else (readerUiState.currentPage + 1)
        val clamped = restored.coerceIn(0, (readerUiState.totalPages - 1).coerceAtLeast(0))
        readerUiState.currentPage = clamped
        when (settingsDraft.prefs.paginationMode) {
            PaginationMode.PROTO_A_NATIVE_SCROLL ->
                uiRefs.container?.let { c -> owner.scrollToPageNative(clamped, c.width) }
            PaginationMode.PROTO_A_JS_SCROLL ->
                owner.goToPageJs(clamped)
            PaginationMode.VERTICAL_SCROLL -> Unit
        }
        controller.syncActiveBookProgress(persistToDisk = false)
    }

    override fun isSelectionActive(): Boolean = owner.isSelectionActive
    override fun isOverlayOpen(): Boolean =
        readerUiState.hasOpenOverlay(libraryState, settingsDraft) || readerUiState.activeFootnote != null
    override fun currentPaginationMode(): PaginationMode = settingsDraft.prefs.paginationMode
    override fun currentTransitionMode(): PageTransitionMode = settingsDraft.prefs.transitionMode
    override fun currentAnimationSpeedMs(): Int = settingsDraft.prefs.animationSpeedMs
    override fun currentReaderBgColorInt(): Int = parseHexColorInt(settingsDraft.prefs.effectiveBgHex())
    override fun currentBrightness(): Float =
        if (settingsDraft.prefs.brightnessFraction < 0f) {
            readSystemBrightnessFraction(context)
        } else {
            settingsDraft.prefs.brightnessFraction
        }
    override fun currentFontSizePx(): Int = settingsDraft.prefs.fontSizePx
    override fun isLeftEdgeBrightnessEnabled(): Boolean = settingsDraft.prefs.leftEdgeBrightness
    override fun isRightEdgeFontSizeEnabled(): Boolean = settingsDraft.prefs.rightEdgeFontSize
    override fun isVolumeKeyPageTurnEnabled(): Boolean = settingsDraft.prefs.volumeKeyPageTurn
    override fun isVolumeKeysInverted(): Boolean = settingsDraft.prefs.invertVolumeKeys
    override fun isPinchToZoomEnabled(): Boolean = settingsDraft.prefs.pinchToZoomFontSize
    override fun onVolumeKeyPageTurned() {
        if (!readerUiState.volumeKeyHintShown) {
            readerUiState.volumeKeyHintShown = true
            readerUiState.edgeHudText = if (settingsDraft.prefs.invertVolumeKeys) {
                "Volume keys turn pages (inverted)"
            } else {
                "Volume keys turn pages"
            }
        }
    }
}

/**
 * Coordinates imperative reader, library, import/export, sharing, search, and selection actions.
 * Keeps `PrototypeActivity` and regional composables declarative and thin.
 */
internal class ReaderSessionController(
    private val context: Context,
    private val filesDir: File,
    private val cacheDir: File,
    private val scope: CoroutineScope,
    private val dispatchers: AppDispatchers,
    private val perfRecorder: PerfRecorder,
    private val repository: LibraryRepository,
    val libraryState: LibraryState,
    val settingsDraft: SettingsDraft,
    val readerUiState: ReaderUiState,
    val uiRefs: ReaderUiRefs,
    private val applyWindowBrightness: (Float) -> Unit,
    private val startFrameMetricsCollector: () -> Boolean,
    private val stopFrameMetricsCollector: () -> Unit,
    private val getActiveArchive: () -> EpubArchiveSession?,
    private val setActiveArchive: (EpubArchiveSession?) -> Unit,
    private val getActiveWebViewOwner: () -> ReaderWebViewOwner?,
    private val setActiveWebViewOwner: (ReaderWebViewOwner?) -> Unit,
    private val setActiveContainer: (ReaderContainer?) -> Unit
) {

    private val bookProfileStore = BookProfileStore(filesDir)
    private var activeBookProfileKey: String? = null
    private var globalPrefsSnapshot: AppReaderPrefs? = null
    private var ttsAwaitingChapterAdvance: Boolean = false

    val ttsController: OfflineTtsController = OfflineTtsController(
        context = context,
        onStatusMessage = { msg -> readerUiState.statusMessage = msg },
        onChapterFinished = {
            if (readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
                ttsAwaitingChapterAdvance = true
                navigateChapter(readerUiState.currentChapterIdx + 1, startAtLastPage = false)
            } else {
                ttsControllerStopInternal()
                readerUiState.statusMessage = "Reached end of book"
            }
        }
    )

    private fun ttsControllerStopInternal() {
        ttsAwaitingChapterAdvance = false
        ttsController.stop()
    }

    fun releaseTts() {
        ttsAwaitingChapterAdvance = false
        ttsController.release()
    }

    fun startOrToggleTts() {
        if (ttsController.isActive) {
            ttsControllerStopInternal()
            return
        }
        val archive = getActiveArchive() ?: return
        val chIdx = readerUiState.currentChapterIdx
        scope.launch {
            val paras = withContext(dispatchers.io) {
                OfflineTtsQueue.extractParagraphsFromXhtml(archive.readSpineItemText(chIdx))
            }
            ttsController.startWithParagraphs(paras, startIndex = 0)
        }
    }

    fun continueTtsIfAwaitingChapter() {
        if (!ttsAwaitingChapterAdvance || !ttsController.isActive) return
        ttsAwaitingChapterAdvance = false
        val archive = getActiveArchive() ?: return
        val chIdx = readerUiState.currentChapterIdx
        scope.launch {
            val paras = withContext(dispatchers.io) {
                OfflineTtsQueue.extractParagraphsFromXhtml(archive.readSpineItemText(chIdx))
            }
            ttsController.replaceChapterParagraphsAndContinue(paras)
        }
    }

    fun buildTtsUiState(): ReaderTtsUiState = ReaderTtsUiState(
        isActive = ttsController.isActive,
        isPaused = ttsController.isPaused,
        currentParagraphIndex = ttsController.currentParagraphIndex,
        totalParagraphs = ttsController.totalParagraphs,
        previewText = ttsController.currentPreviewText,
        voiceLabel = ttsController.voiceLabel,
        rate = ttsController.rate,
        pitch = ttsController.pitch,
        sleepTimerMinutes = ttsController.sleepTimer.minutes
    )

    fun buildTtsActions(): ReaderTtsActions = ReaderTtsActions(
        onStartOrToggle = { startOrToggleTts() },
        onTogglePauseResume = { ttsController.togglePauseResume() },
        onStop = { ttsControllerStopInternal() },
        onPrevParagraph = { ttsController.prevParagraph() },
        onNextParagraph = { ttsController.nextParagraph() },
        onSetRate = { ttsController.updateRate(it) },
        onSetPitch = { ttsController.updatePitch(it) },
        onSetSleepTimerMinutes = { minutes ->
            val opt = TtsSleepTimerOption.entries.firstOrNull { it.minutes == minutes } ?: TtsSleepTimerOption.OFF
            ttsController.setSleepTimerOption(opt)
        }
    )

    fun buildBookProfileUiState(book: LocalBookRecord): BookProfileUiState {
        val key = BookProfile.normalizeKey(book.fileSha256)
        return BookProfileUiState(
            isCustomActive = readerUiState.perBookProfileActive && activeBookProfileKey == key && key.isNotEmpty(),
            bookKey = key,
            onToggleCustom = { enable -> togglePerBookProfile(book, enable) },
            onResetToGlobal = { togglePerBookProfile(book, false) }
        )
    }

    private fun togglePerBookProfile(book: LocalBookRecord, enable: Boolean) {
        val key = BookProfile.normalizeKey(book.fileSha256)
        if (key.isEmpty()) return
        if (enable) {
            if (globalPrefsSnapshot == null) globalPrefsSnapshot = settingsDraft.prefs
            activeBookProfileKey = key
            readerUiState.perBookProfileActive = true
            val profile = snapshotProfileFromPrefs(key, book.title, settingsDraft.prefs)
            scope.launch(dispatchers.io) { bookProfileStore.upsert(profile) }
            readerUiState.statusMessage = "Custom profile enabled for this book"
        } else {
            val restored = globalPrefsSnapshot ?: settingsDraft.prefs
            activeBookProfileKey = null
            globalPrefsSnapshot = null
            readerUiState.perBookProfileActive = false
            scope.launch(dispatchers.io) { bookProfileStore.remove(key) }
            updateAndApplyPrefs(restored, preserveAnchor = true, debounceMs = 0L)
            readerUiState.statusMessage = "Restored global typography defaults"
        }
    }

    private fun applyBookProfileToPrefs(base: AppReaderPrefs, profile: BookProfile): AppReaderPrefs {
        val resolvedPagination = profile.paginationMode?.let { wire ->
            PaginationMode.entries.firstOrNull { it.wireName == wire }
        } ?: base.paginationMode
        val mh = profile.marginHorizontalPx?.coerceIn(0, 96)
        val mv = profile.marginVerticalPx?.coerceIn(0, 96)
        return base.copy(
            fontId = profile.fontFamilyId?.takeIf { it.isNotBlank() } ?: base.fontId,
            fontSizePx = profile.resolveFontSizePx(base.fontSizePx),
            fontWeight = (profile.fontWeight ?: base.fontWeight).coerceIn(100, 900),
            lineHeight = profile.resolveLineHeight(base.lineHeight),
            paragraphSpacingEm = (profile.paragraphSpacingEm ?: base.paragraphSpacingEm).coerceIn(0f, 3.0f),
            letterSpacingEm = (profile.letterSpacingEm ?: base.letterSpacingEm).coerceIn(-0.1f, 0.5f),
            wordSpacingEm = (profile.wordSpacingEm ?: base.wordSpacingEm).coerceIn(-0.05f, 0.4f),
            marginLeftPx = mh ?: base.marginLeftPx,
            marginRightPx = mh ?: base.marginRightPx,
            marginTopPx = mv ?: base.marginTopPx,
            marginBottomPx = mv ?: base.marginBottomPx,
            condensePercent = profile.resolveCondensePercent(base.condensePercent),
            dropCapMode = profile.dropCapMode?.takeIf { it in setOf("original", "clamp", "off") } ?: base.dropCapMode,
            hangingPunctuation = profile.hangingPunctuation ?: base.hangingPunctuation,
            fontLigatures = profile.fontLigatures ?: base.fontLigatures,
            paginationMode = resolvedPagination
        )
    }

    private fun snapshotProfileFromPrefs(key: String, title: String, p: AppReaderPrefs): BookProfile = BookProfile(
        fileSha256 = key,
        displayName = title,
        fontFamilyId = p.fontId,
        fontSizePx = p.fontSizePx,
        fontWeight = p.fontWeight,
        lineHeight = p.lineHeight,
        paragraphSpacingEm = p.paragraphSpacingEm,
        letterSpacingEm = p.letterSpacingEm,
        wordSpacingEm = p.wordSpacingEm,
        marginHorizontalPx = p.marginLeftPx,
        marginVerticalPx = p.marginTopPx,
        condensePercent = p.condensePercent,
        dropCapMode = p.dropCapMode,
        hangingPunctuation = p.hangingPunctuation,
        fontLigatures = p.fontLigatures,
        paginationMode = p.paginationMode.wireName,
        updatedAtMs = System.currentTimeMillis()
    )

    fun buildEngineSettingsForChapter(
        p: AppReaderPrefs,
        bookId: String?,
        chapterIndex: Int
    ): ReaderSettings {
        val annArr = JSONArray()
        if (bookId != null) {
            readerUiState.annotations
                .filter { it.bookId == bookId && it.chapterIndex == chapterIndex }
                .forEach { annArr.put(it.toRuntimeJson()) }
        }
        val glossArr = JSONArray()
        readerUiState.glossary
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
            readerUiState.paragraphEdits
                .filter { it.enabled && it.bookId == bookId && it.chapterIndex == chapterIndex }
                .forEach { paraArr.put(it.toRuntimeJson()) }
        }
        val resolvedFontsCss = if (p.customFonts == uiRefs.cachedCustomFontsList) {
            uiRefs.cachedCustomFontsCss
        } else {
            ""
        }
        val bookKey = readerUiState.activeBook?.let { it.fileSha256.ifBlank { it.id } }?.lowercase().orEmpty()
        val roleOverridesJson = if (bookKey.isNotEmpty()) {
            buildFontRoleOverridesJson(
                inventory = readerUiState.bookFontInventory,
                mappings = p.fontRoleMappingsForBook(bookKey),
                customFonts = p.customFonts,
                fontManifest = libraryState.fontManifest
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
            systemFontScale = context.resources.configuration.fontScale
        )
    }

    fun persistPrefs(next: AppReaderPrefs, debounceMs: Long = 0L) {
        settingsDraft.prefs = next
        uiRefs.container?.updateTapGrid(buildEngineTapZoneGrid(next.tapZonesForMode(next.paginationMode)))
        val profileKey = activeBookProfileKey
        val activeBook = readerUiState.activeBook
        if (profileKey != null && activeBook != null && readerUiState.perBookProfileActive) {
            val profileSnapshot = snapshotProfileFromPrefs(profileKey, activeBook.title, next)
            uiRefs.prefsPersistJob?.cancel()
            if (debounceMs <= 0L) {
                scope.launch(dispatchers.io) { bookProfileStore.upsert(profileSnapshot) }
            } else {
                uiRefs.prefsPersistJob = scope.launch {
                    delay(debounceMs)
                    withContext(dispatchers.io) { bookProfileStore.upsert(profileSnapshot) }
                }
            }
            return
        }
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
        val prev = settingsDraft.prefs
        persistPrefs(next, debounceMs = debounceMs)
        if (next.brightnessFraction != prev.brightnessFraction) {
            applyWindowBrightness(next.brightnessFraction)
        }
        val book = readerUiState.activeBook ?: return
        if (!next.hasWebViewStyleChangeFrom(prev)) return
        settingsDraft.styleVersion += 1
        val ver = settingsDraft.styleVersion
        BookFlowApplication.recordBreadcrumb("style_apply", "v=$ver mode=${next.paginationMode.wireName} fs=${next.fontSizePx}")
        val engineSettings = buildEngineSettingsForChapter(next, book.id, readerUiState.currentChapterIdx)
        val targetPage = if (!preserveAnchor) readerUiState.currentPage else null
        val anchorSnapshot = if (preserveAnchor) readerUiState.lastAnchor else null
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
        val book = readerUiState.activeBook ?: return
        settingsDraft.styleVersion += 1
        val engineSettings = buildEngineSettingsForChapter(settingsDraft.prefs, book.id, readerUiState.currentChapterIdx)
        val targetPage = if (settingsDraft.prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) null else readerUiState.currentPage
        uiRefs.pendingAnchorRestoreOnLayout = false
        uiRefs.pendingAnchorRestoreTarget = null
        uiRefs.owner?.applyStyle(engineSettings, settingsDraft.styleVersion, targetPage, scrollToEnd = false)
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
        val cur = readerUiState.activeBook ?: return
        val hasTimeDelta = uiRefs.pendingReadingSeconds > 0L
        val hasProgressDelta = uiRefs.dirtyProgress ||
            cur.lastChapterIndex != readerUiState.currentChapterIdx ||
            cur.lastPageIndex != readerUiState.currentPage ||
            cur.lastTotalPagesInChapter != readerUiState.totalPages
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
        val pct = computeOverallPercent(
            readerUiState.currentChapterIdx,
            readerUiState.chapterCount,
            readerUiState.currentPage,
            readerUiState.totalPages
        )
        val savedAnchor = readerUiState.lastAnchor
        val updated = cur.copy(
            lastChapterIndex = readerUiState.currentChapterIdx,
            lastPageIndex = readerUiState.currentPage,
            lastTotalPagesInChapter = readerUiState.totalPages,
            lastAnchorPath = savedAnchor?.elementPath?.takeIf { it.isNotBlank() } ?: cur.lastAnchorPath,
            lastAnchorId = if (savedAnchor != null) savedAnchor.elementId.orEmpty() else cur.lastAnchorId,
            lastChapterProgress = savedAnchor?.chapterProgress?.takeIf { it.isFinite() }?.coerceIn(0.0, 1.0)
                ?: cur.lastChapterProgress,
            overallPercent = pct,
            lastReadAtMs = if (touchTimestamp || hasProgressDelta) System.currentTimeMillis() else cur.lastReadAtMs,
            readingSeconds = cur.readingSeconds + extraSec,
            dailySeconds = nextDaily
        )
        uiRefs.pendingReadingSeconds = 0L
        uiRefs.pendingDailySeconds.clear()
        uiRefs.dirtyProgress = false

        val nextList = libraryState.books.map { if (it.id == updated.id) updated else it }
        readerUiState.activeBook = updated
        libraryState.books = nextList
        if (persistToDisk) {
            scope.launch(dispatchers.io) { repository.saveBooks(nextList) }
        }
    }

    fun syncActiveBookProgress(persistToDisk: Boolean = false) {
        if (readerUiState.activeBook == null) return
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
        val archive = getActiveArchive() ?: return
        if (!preserveTransitionHold) {
            uiRefs.container?.transitionCoordinator?.cancel()
        }
        val clamped = idx.coerceIn(0, (archive.manifest.spine.size - 1).coerceAtLeast(0))
        readerUiState.currentChapterIdx = clamped
        readerUiState.activeBook = readerUiState.activeBook?.copy(
            lastChapterIndex = clamped,
            lastPageIndex = explicitTargetPage ?: 0,
            lastAnchorPath = "",
            lastAnchorId = "",
            lastChapterProgress = if (startAtLastPage) 1.0 else 0.0
        )
        settingsDraft.detectedEpubCss = null
        readerUiState.lastAnchor = null
        uiRefs.pendingAnchorRestoreOnLayout = false
        uiRefs.pendingAnchorRestoreTarget = null
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
        readerUiState.shareTextCandidate = null
        readerUiState.activeAnnotationPreview = null
        readerUiState.pullState = PullStateUpdate()
        readerUiState.pendingFragment = fragment?.ifBlank { null }
        readerUiState.pendingTargetPage = explicitTargetPage ?: if (startAtLastPage) Int.MAX_VALUE else 0
        readerUiState.pendingEnterAnimForward = if (playEnterAnim) forwardEnter else null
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
        val useNativeHold = settingsDraft.prefs.paginationMode != PaginationMode.VERTICAL_SCROLL &&
            settingsDraft.prefs.transitionMode != PageTransitionMode.INSTANT &&
            container != null
        val held = if (useNativeHold) {
            container!!.beginChapterTransitionHold(settingsDraft.prefs.transitionMode, forward = forwardEnter)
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

    fun performPageTurnHaptic() {
        if (!settingsDraft.prefs.hapticsOnPageTurn) return
        uiRefs.container?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun turnPage(forward: Boolean) {
        val owner = uiRefs.owner ?: return
        val container = uiRefs.container ?: return
        val mode = settingsDraft.prefs.paginationMode

        if (mode == PaginationMode.VERTICAL_SCROLL) {
            val wv = owner.webView ?: return
            val dir = if (forward) 1 else -1
            if (wv.canScrollVertically(dir)) {
                val dy = (wv.height * 0.85f).toInt() * dir
                wv.scrollBy(0, dy)
                performPageTurnHaptic()
                perfRecorder.markPageTurnVisible()
            } else if (forward && readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
                performPageTurnHaptic()
                navigateChapter(readerUiState.currentChapterIdx + 1, startAtLastPage = false, playEnterAnim = true, forwardEnter = true)
            } else if (!forward && readerUiState.currentChapterIdx > 0) {
                performPageTurnHaptic()
                navigateChapter(readerUiState.currentChapterIdx - 1, startAtLastPage = true, playEnterAnim = true, forwardEnter = false)
            }
            return
        }

        if (forward) {
            if (readerUiState.currentPage + 1 < readerUiState.totalPages) {
                val target = readerUiState.currentPage + 1
                readerUiState.currentPage = target
                performPageTurnHaptic()
                container.animatePageTurn(settingsDraft.prefs.transitionMode, forward = true) {
                    when (mode) {
                        PaginationMode.PROTO_A_NATIVE_SCROLL ->
                            owner.scrollToPageNative(target, container.width)
                        PaginationMode.PROTO_A_JS_SCROLL ->
                            owner.goToPageJs(target)
                        PaginationMode.VERTICAL_SCROLL -> Unit
                    }
                }
                syncActiveBookProgress(persistToDisk = false)
            } else if (readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
                performPageTurnHaptic()
                navigateChapterWithTransition(readerUiState.currentChapterIdx + 1, startAtLastPage = false, forwardEnter = true)
            }
        } else {
            if (readerUiState.currentPage > 0) {
                val target = readerUiState.currentPage - 1
                readerUiState.currentPage = target
                performPageTurnHaptic()
                container.animatePageTurn(settingsDraft.prefs.transitionMode, forward = false) {
                    when (mode) {
                        PaginationMode.PROTO_A_NATIVE_SCROLL ->
                            owner.scrollToPageNative(target, container.width)
                        PaginationMode.PROTO_A_JS_SCROLL ->
                            owner.goToPageJs(target)
                        PaginationMode.VERTICAL_SCROLL -> Unit
                    }
                }
                syncActiveBookProgress(persistToDisk = false)
            } else if (readerUiState.currentChapterIdx > 0) {
                performPageTurnHaptic()
                navigateChapterWithTransition(readerUiState.currentChapterIdx - 1, startAtLastPage = true, forwardEnter = false)
            }
        }
    }

    fun toggleBookmarkAtCurrentPosition() {
        val book = readerUiState.activeBook ?: return
        val existing = readerUiState.bookmarks.firstOrNull {
            it.bookId == book.id &&
                it.chapterIndex == readerUiState.currentChapterIdx &&
                it.pageIndex == readerUiState.currentPage
        }
        val nextList = if (existing != null) {
            readerUiState.statusMessage = "Bookmark removed"
            readerUiState.bookmarks.filterNot { it.id == existing.id }
        } else {
            val chTitle = getActiveArchive()?.manifest?.spine?.getOrNull(readerUiState.currentChapterIdx)?.title
                ?: "Chapter ${readerUiState.currentChapterIdx + 1}"
            val snippet = readerUiState.lastAnchor?.quoteExact?.take(100).orEmpty()
            readerUiState.statusMessage = "Bookmarked $chTitle · Page ${readerUiState.currentPage + 1}"
            listOf(
                BookmarkRecord(
                    id = "${book.id}-${System.currentTimeMillis()}",
                    bookId = book.id,
                    chapterIndex = readerUiState.currentChapterIdx,
                    chapterTitle = chTitle,
                    pageIndex = readerUiState.currentPage,
                    snippet = snippet,
                    createdAtMs = System.currentTimeMillis()
                )
            ) + readerUiState.bookmarks
        }
        readerUiState.bookmarks = nextList
        scope.launch(dispatchers.io) { repository.saveBookmarks(nextList) }
    }

    fun openBookRecord(record: LocalBookRecord, isStartupAutoResume: Boolean = false) {
        if (readerUiState.activeBook != null && readerUiState.activeBook?.id != record.id) {
            flushActiveBookSession(persistToDisk = true, pauseClock = true)
        }
        uiRefs.container?.transitionCoordinator?.cancel()
        uiRefs.benchJob?.cancel()
        readerUiState.isBenchmarkRunning = false
        readerUiState.autoScrollEnabled = false
        readerUiState.autoScrollPaused = false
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

                readerUiState.activeBook = updatedRecord
                libraryState.isHydratingInitialState = false
                val profileKey = BookProfile.normalizeKey(updatedRecord.fileSha256)
                val loadedProfile = withContext(dispatchers.io) { bookProfileStore.get(profileKey) }
                if (loadedProfile != null && loadedProfile.hasAnyOverride()) {
                    if (globalPrefsSnapshot == null) globalPrefsSnapshot = settingsDraft.prefs
                    activeBookProfileKey = profileKey
                    readerUiState.perBookProfileActive = true
                    settingsDraft.prefs = applyBookProfileToPrefs(globalPrefsSnapshot ?: settingsDraft.prefs, loadedProfile)
                } else {
                    globalPrefsSnapshot?.let { settingsDraft.prefs = it }
                    globalPrefsSnapshot = null
                    activeBookProfileKey = null
                    readerUiState.perBookProfileActive = false
                }
                settingsDraft.detectedEpubCss = null
                readerUiState.chromeVisible = false
                settingsDraft.settingsSheetOpen = false
                readerUiState.tocDrawerOpen = false
                readerUiState.showGlossaryDrawer = false
                readerUiState.imageGalleryIndex = null
                readerUiState.quoteShareText = null
                readerUiState.shareTextCandidate = null
                readerUiState.activeAnnotationPreview = null
                readerUiState.noteDraftState = null
                readerUiState.paragraphDraftState = null
                readerUiState.selectedText = ""
                readerUiState.selectionBounds = null
                readerUiState.selectionParagraph = null
                uiRefs.pendingAnchorRestoreOnLayout = false
                uiRefs.pendingAnchorRestoreTarget = null
                readerUiState.pullState = PullStateUpdate()
                readerUiState.searchMatches = emptyList()
                readerUiState.lastSearchedQuery = ""

                val nextBooks = (listOf(updatedRecord) + libraryState.books.filterNot { it.id == updatedRecord.id })
                libraryState.books = nextBooks
                withContext(dispatchers.io) { repository.saveBooks(nextBooks) }

                readerUiState.chapterCount = loaded.manifest.spine.size.coerceAtLeast(1)
                val targetCh = updatedRecord.lastChapterIndex.coerceIn(0, readerUiState.chapterCount - 1)
                readerUiState.currentChapterIdx = targetCh
                readerUiState.currentPage = updatedRecord.lastPageIndex.coerceAtLeast(0)
                readerUiState.totalPages = updatedRecord.lastTotalPagesInChapter.coerceAtLeast(1)
                val savedVerticalAnchor = if (
                    settingsDraft.prefs.paginationMode == PaginationMode.VERTICAL_SCROLL &&
                    (updatedRecord.lastAnchorPath.isNotBlank() ||
                        updatedRecord.lastAnchorId.isNotBlank() ||
                        updatedRecord.lastChapterProgress >= 0.0)
                ) {
                    DurableAnchor(
                        elementPath = updatedRecord.lastAnchorPath.ifBlank { "root" },
                        elementId = updatedRecord.lastAnchorId.takeIf { it.isNotBlank() },
                        chapterProgress = updatedRecord.lastChapterProgress.coerceIn(0.0, 1.0)
                    )
                } else {
                    null
                }
                readerUiState.lastAnchor = savedVerticalAnchor
                readerUiState.pendingFragment = null
                readerUiState.pendingEnterAnimForward = null
                if (savedVerticalAnchor != null) {
                    readerUiState.pendingTargetPage = null
                    uiRefs.pendingAnchorRestoreTarget = savedVerticalAnchor
                    uiRefs.pendingAnchorRestoreOnLayout = true
                } else {
                    readerUiState.pendingTargetPage = updatedRecord.lastPageIndex.coerceAtLeast(0)
                    uiRefs.pendingAnchorRestoreTarget = null
                    uiRefs.pendingAnchorRestoreOnLayout = false
                }
                perfRecorder.reset()

                var waitCycles = 0
                while (uiRefs.owner == null && waitCycles < 120) {
                    delay(16L)
                    waitCycles++
                }
                val previousArchive = getActiveArchive()
                val owner = uiRefs.owner
                owner?.bindArchiveSession(loaded)
                setActiveArchive(loaded)
                previousArchive?.close()
                owner?.loadChapter(targetCh)

                // Lightweight entry-name listing; full reading-order scan runs lazily on gallery open (G-1)
                readerUiState.bookImageRefs = emptyList()
                readerUiState.bookFontInventory = null
                readerUiState.bookImagePaths = withContext(dispatchers.io) { loaded.listImagePaths() }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                libraryState.isHydratingInitialState = false
                runCatching { File(filesDir, "pending_open_book_id.txt").delete() }
                if (isStartupAutoResume) {
                    readerUiState.activeBook = null
                    readerUiState.statusMessage = "Saved book unavailable — opened Bookshelf"
                } else {
                    readerUiState.fatalErrorText = err.stackTraceToString().take(2000)
                }
            }
        }
    }

    fun closeReaderToBookshelf() {
        uiRefs.benchJob?.cancel()
        readerUiState.isBenchmarkRunning = false
        readerUiState.autoScrollEnabled = false
        readerUiState.autoScrollPaused = false
        ttsControllerStopInternal()
        globalPrefsSnapshot?.let { settingsDraft.prefs = it }
        globalPrefsSnapshot = null
        activeBookProfileKey = null
        readerUiState.perBookProfileActive = false
        runCatching { File(filesDir, "pending_open_book_id.txt").delete() }
        flushActiveBookSession(persistToDisk = true, pauseClock = true)
        uiRefs.sessionBookId = null
        uiRefs.sessionSegmentStartMs = 0L
        uiRefs.pendingReadingSeconds = 0L
        uiRefs.pendingDailySeconds.clear()
        uiRefs.dirtyProgress = false
        readerUiState.chromeVisible = false
        settingsDraft.settingsSheetOpen = false
        readerUiState.tocDrawerOpen = false
        readerUiState.showGlossaryDrawer = false
        readerUiState.imageGalleryIndex = null
        readerUiState.quoteShareText = null
        readerUiState.shareTextCandidate = null
        readerUiState.activeAnnotationPreview = null
        readerUiState.noteDraftState = null
        readerUiState.paragraphDraftState = null
        readerUiState.activeFootnote = null
        readerUiState.lookupTerm = null
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
        readerUiState.selectionParagraph = null
        uiRefs.pendingAnchorRestoreOnLayout = false
        uiRefs.pendingAnchorRestoreTarget = null
        readerUiState.pullState = PullStateUpdate()
        readerUiState.bookImagePaths = emptyList()
        readerUiState.bookImageRefs = emptyList()
        readerUiState.bookFontInventory = null
        readerUiState.searchMatches = emptyList()
        readerUiState.lastSearchedQuery = ""
        applyWindowBrightness(-1f)
        readerUiState.activeBook = null
        settingsDraft.detectedEpubCss = null
        uiRefs.container?.transitionCoordinator?.cancel()
        uiRefs.owner = null
        uiRefs.container = null
        getActiveWebViewOwner()?.destroy()
        setActiveWebViewOwner(null)
        setActiveContainer(null)
        getActiveArchive()?.close()
        setActiveArchive(null)
    }

    private suspend fun copyCorpusToRecord(desc: CorpusDescriptor): LocalBookRecord = withContext(dispatchers.io) {
        val target = File(repository.corpusDir, desc.assetName)
        if (!target.isFile || target.length() == 0L) {
            val tmp = File(repository.corpusDir, "${desc.assetName}.tmp")
            context.assets.open("corpus/${desc.assetName}").use { input ->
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
            libraryState.isImporting = true
            runCatching {
                val existing = libraryState.books.firstOrNull { it.id == desc.id }
                val record = existing ?: copyCorpusToRecord(desc)
                if (existing == null) {
                    val nextBooks = listOf(record) + libraryState.books
                    libraryState.books = nextBooks
                    withContext(dispatchers.io) { repository.saveBooks(nextBooks) }
                }
                openBookRecord(record)
            }.onFailure { err ->
                readerUiState.fatalErrorText = err.stackTraceToString().take(2000)
            }
            libraryState.isImporting = false
        }
    }

    fun loadAllBuiltInCorpus() {
        scope.launch {
            libraryState.isImporting = true
            runCatching {
                val added = mutableListOf<LocalBookRecord>()
                for (desc in BUILT_IN_CORPUS) {
                    if (libraryState.books.none { it.id == desc.id }) {
                        added.add(copyCorpusToRecord(desc))
                    }
                }
                if (added.isNotEmpty()) {
                    val nextBooks = added + libraryState.books
                    libraryState.books = nextBooks
                    withContext(dispatchers.io) { repository.saveBooks(nextBooks) }
                    Toast.makeText(context, "Loaded ${added.size} built-in test books", Toast.LENGTH_SHORT).show()
                }
            }.onFailure { err ->
                readerUiState.fatalErrorText = err.stackTraceToString().take(2000)
            }
            libraryState.isImporting = false
        }
    }

    fun importAndOpenEpubUri(uri: Uri, takePersistablePermission: Boolean) {
        scope.launch {
            libraryState.isImporting = true
            runCatching {
                if (takePersistablePermission) {
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                val importedRecord = withContext(dispatchers.io) {
                    repository.booksDir.mkdirs()
                    val tmp = File(repository.booksDir, "import-${System.currentTimeMillis()}.epub.tmp")
                    val displayName = queryUriDisplayName(context, uri, "imported.epub")
                    val needsConversion = PlainTextAndFb2ToEpubConverter.isSupportedExtension(displayName)
                    val rawTmp = if (needsConversion) {
                        val ext = displayName.substringAfterLast('.', "txt").lowercase(Locale.US)
                        File(repository.booksDir, "import-src-${System.currentTimeMillis()}.$ext.tmp")
                    } else {
                        null
                    }
                    try {
                        val targetWrite = rawTmp ?: tmp
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(targetWrite).use { output -> input.copyTo(output) }
                        } ?: error("Cannot read selected book file")

                        if (rawTmp != null) {
                            val titleHint = displayName.substringBeforeLast('.').replace('_', ' ').trim()
                            PlainTextAndFb2ToEpubConverter.convertFileToEpub(
                                sourceFile = rawTmp,
                                outputFile = tmp,
                                fallbackTitle = titleHint.ifBlank { "Imported Book" }
                            )
                            rawTmp.delete()
                        }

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
                        val prev = libraryState.books.firstOrNull { it.id == bookId }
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
                        rawTmp?.delete()
                        tmp.delete()
                        throw t
                    }
                }
                val nextBooks = listOf(importedRecord) + libraryState.books.filterNot { it.id == importedRecord.id }
                libraryState.books = nextBooks
                withContext(dispatchers.io) { repository.saveBooks(nextBooks) }
                openBookRecord(importedRecord)
            }.onFailure { err ->
                if (!takePersistablePermission) {
                    readerUiState.statusMessage = "Could not open file as EPUB"
                } else {
                    readerUiState.fatalErrorText = err.stackTraceToString().take(2000)
                }
            }
            libraryState.isImporting = false
        }
    }

    fun handleCustomFontUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            runCatching {
                val fileName = queryUriDisplayName(context, uri, "CustomFont.ttf")
                val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
                if (ext !in setOf("ttf", "otf", "woff", "woff2")) {
                    readerUiState.statusMessage = "Unsupported font file (select .ttf, .otf, .woff, or .woff2)"
                    return@runCatching
                }
                val maxFontBytes = 30L * 1024L * 1024L
                val bytes = withContext(dispatchers.io) {
                    val declaredLen = runCatching {
                        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                    }.getOrDefault(-1L)
                    if (declaredLen > maxFontBytes) {
                        error("Font file exceeds 30 MB limit")
                    }
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val out = ByteArrayOutputStream()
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
                    readerUiState.statusMessage = "Invalid or corrupted font binary (select a valid .ttf, .otf, .woff, or .woff2)"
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
                val nextFonts = settingsDraft.prefs.customFonts + newRecord
                val rebuiltCss = withContext(dispatchers.io) { buildCustomFontsCss(nextFonts) }
                uiRefs.cachedCustomFontsList = nextFonts
                uiRefs.cachedCustomFontsCss = rebuiltCss
                updateAndApplyPrefs(
                    settingsDraft.prefs.copy(
                        customFonts = nextFonts,
                        fontId = fontId,
                        followEpubCss = false
                    ),
                    preserveAnchor = true,
                    debounceMs = 0L
                )
                readerUiState.statusMessage = "Imported font: $cleanLabel"
            }.onFailure { err ->
                readerUiState.statusMessage = "Font import failed: ${err.message}"
            }
        }
    }

    fun deleteCustomFont(fontId: String) {
        val victim = settingsDraft.prefs.customFonts.firstOrNull { it.id == fontId } ?: return
        scope.launch {
            val nextFonts = settingsDraft.prefs.customFonts.filterNot { it.id == fontId }
            val rebuiltCss = withContext(dispatchers.io) {
                repository.deleteCustomFontFile(victim.localPath)
                buildCustomFontsCss(nextFonts)
            }
            uiRefs.cachedCustomFontsList = nextFonts
            uiRefs.cachedCustomFontsCss = rebuiltCss
            val nextFontId = if (settingsDraft.prefs.fontId == fontId) "epub-default" else settingsDraft.prefs.fontId
            updateAndApplyPrefs(
                settingsDraft.prefs.copy(customFonts = nextFonts, fontId = nextFontId),
                preserveAnchor = true,
                debounceMs = 0L
            )
        }
    }

    fun handleCustomTextureUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            runCatching {
                val fileName = queryUriDisplayName(context, uri, "texture.jpg")
                val bytes = withContext(dispatchers.io) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to read image")
                }
                val savedFile = withContext(dispatchers.io) {
                    repository.saveCustomTextureFile(fileName, bytes)
                }
                updateAndApplyPrefs(
                    settingsDraft.prefs.copy(
                        backgroundTexture = BackgroundTexturePreset.CUSTOM,
                        customTextureImagePath = savedFile.absolutePath
                    ),
                    preserveAnchor = false,
                    debounceMs = 0L
                )
                readerUiState.statusMessage = "Custom texture applied"
            }.onFailure { err ->
                readerUiState.statusMessage = "Texture import failed: ${err.message}"
            }
        }
    }

    fun handleExportBackupUri(uri: Uri?) {
        val scopedIds = libraryState.pendingExportBookIds
        libraryState.pendingExportBookIds = null
        if (uri == null) return
        scope.launch {
            runCatching {
                val exportBooks = if (scopedIds.isNullOrEmpty()) libraryState.books else libraryState.books.filter { it.id in scopedIds }
                val exportBookmarks = if (scopedIds.isNullOrEmpty()) readerUiState.bookmarks else readerUiState.bookmarks.filter { it.bookId in scopedIds }
                val exportAnnotations = if (scopedIds.isNullOrEmpty()) readerUiState.annotations else readerUiState.annotations.filter { it.bookId in scopedIds }
                val exportEdits = if (scopedIds.isNullOrEmpty()) readerUiState.paragraphEdits else readerUiState.paragraphEdits.filter { it.bookId in scopedIds }
                val json = withContext(dispatchers.io) {
                    repository.exportBackupJson(
                        exportBooks,
                        exportBookmarks,
                        settingsDraft.prefs,
                        exportAnnotations,
                        readerUiState.glossary,
                        exportEdits
                    )
                }
                withContext(dispatchers.io) {
                    writeSafOutputStream(context, uri, "Unable to write backup file") { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                val label = if (scopedIds.isNullOrEmpty()) "Backup exported" else "Exported ${exportBooks.size} selected"
                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                readerUiState.fatalErrorText = err.stackTraceToString().take(1800)
            }
        }
    }

    fun removeBooksByIds(ids: Set<String>) {
        if (ids.isEmpty()) return
        val targets = libraryState.books.filter { it.id in ids }
        if (targets.isEmpty()) return
        if (readerUiState.activeBook?.id in ids) {
            closeReaderToBookshelf()
        }
        val nextBooks = libraryState.books.filterNot { it.id in ids }
        val nextBookmarks = readerUiState.bookmarks.filterNot { it.bookId in ids }
        val nextAnnotations = readerUiState.annotations.filterNot { it.bookId in ids }
        val nextParaEdits = readerUiState.paragraphEdits.filterNot { it.bookId in ids }
        libraryState.books = nextBooks
        readerUiState.bookmarks = nextBookmarks
        readerUiState.annotations = nextAnnotations
        readerUiState.paragraphEdits = nextParaEdits
        scope.launch(dispatchers.io) {
            targets.forEach { repository.deleteBookFiles(it) }
            repository.saveBooks(nextBooks)
            repository.saveBookmarks(nextBookmarks)
            repository.saveAnnotations(nextAnnotations)
            repository.saveParagraphEdits(nextParaEdits)
        }
    }

    fun handleImportBackupUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            runCatching {
                val raw = withContext(dispatchers.io) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to read backup file")
                }
                val imported = withContext(dispatchers.io) {
                    repository.importFullBackupJson(
                        raw,
                        libraryState.books,
                        readerUiState.bookmarks,
                        readerUiState.annotations,
                        readerUiState.glossary,
                        readerUiState.paragraphEdits
                    )
                }
                libraryState.books = imported.books
                readerUiState.bookmarks = imported.bookmarks
                readerUiState.annotations = imported.annotations
                readerUiState.glossary = imported.glossary
                readerUiState.paragraphEdits = imported.paragraphEdits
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
                Toast.makeText(context, "Backup restored cleanly", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                readerUiState.fatalErrorText = err.stackTraceToString().take(1800)
            }
        }
    }

    fun handleSaveGalleryImageUri(uri: Uri?) {
        val pending = readerUiState.pendingExportImage
        readerUiState.pendingExportImage = null
        if (uri == null || pending == null) return
        scope.launch {
            runCatching {
                withContext(dispatchers.io) {
                    writeSafOutputStream(context, uri, "Unable to write image file") { out ->
                        out.write(pending.second)
                    }
                }
                readerUiState.statusMessage = "Saved ${pending.first}"
            }.onFailure { err ->
                readerUiState.statusMessage = "Save failed: ${err.message}"
            }
        }
    }

    fun handleExportAllImagesZipUri(uri: Uri?) {
        val archive = getActiveArchive()
        val paths = readerUiState.bookImagePaths
        if (uri == null || archive == null || paths.isEmpty()) return
        scope.launch {
            runCatching {
                val count = withContext(dispatchers.io) {
                    writeSafOutputStream(context, uri, "Unable to create ZIP archive") { out ->
                        EpubTermExportEngine.exportArchiveImagesAsZip(archive, paths, out)
                    }
                }
                readerUiState.statusMessage = "Exported $count images to ZIP"
            }.onFailure { err ->
                readerUiState.statusMessage = "ZIP export failed: ${err.message}"
            }
        }
    }

    fun openExportChangeReport(targetBook: LocalBookRecord) {
        if (readerUiState.isBuildingExportReport) return
        val sourceFile = File(targetBook.filePath)
        if (!sourceFile.isFile) {
            readerUiState.statusMessage = "Source EPUB file not found"
            return
        }
        val activeSpecs = readerUiState.glossary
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
        val bookParaEdits = readerUiState.paragraphEdits.filter { it.enabled && it.bookId == targetBook.id }
        val activeArchiveSnapshot = getActiveArchive()
        readerUiState.isBuildingExportReport = true
        readerUiState.statusMessage = "Checking chapters before export..."
        scope.launch {
            runCatching {
                withContext(dispatchers.io) {
                    val manifest = if (readerUiState.activeBook?.id == targetBook.id && activeArchiveSnapshot != null) {
                        activeArchiveSnapshot.manifest
                    } else if (bookParaEdits.isNotEmpty() || activeSpecs.isNotEmpty()) {
                        runCatching {
                            EpubStreamingParser.openSession(
                                epubFile = sourceFile,
                                bookId = targetBook.id,
                                knownSha256 = targetBook.fileSha256.takeIf { it.isNotBlank() }
                            ).use { it.manifest }
                        }.getOrNull()
                    } else {
                        null
                    }
                    val spineHrefByIdx = manifest?.spine?.associate { it.index to it.href }.orEmpty()
                    val paraSpecs = bookParaEdits.map { edit ->
                        edit.toExportSpec(spineHrefByIdx[edit.chapterIndex])
                    }
                    EpubEditingMoatEngine.buildExportChangeReport(
                        sourceEpub = sourceFile,
                        manifest = manifest,
                        rules = activeSpecs,
                        paragraphEdits = paraSpecs
                    )
                }
            }.onSuccess { report ->
                readerUiState.isBuildingExportReport = false
                if (report.modifiedChapterCount == 0) {
                    readerUiState.pendingExportChangeReport = null
                    readerUiState.pendingModifiedEpubBook = null
                    readerUiState.statusMessage = "No active edits match this EPUB"
                } else {
                    readerUiState.pendingModifiedEpubBook = targetBook
                    readerUiState.pendingExportChangeReport = report
                }
            }.onFailure { err ->
                readerUiState.isBuildingExportReport = false
                readerUiState.pendingExportChangeReport = null
                readerUiState.pendingModifiedEpubBook = null
                readerUiState.statusMessage = "Could not build change report: ${err.message}"
            }
        }
    }

    fun handleExportModifiedEpubUri(uri: Uri?) {
        val targetBook = readerUiState.pendingModifiedEpubBook ?: readerUiState.activeBook
        readerUiState.pendingModifiedEpubBook = null
        if (uri == null || targetBook == null) return
        val activeSpecs = readerUiState.glossary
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
        val bookParaEdits = readerUiState.paragraphEdits.filter { it.enabled && it.bookId == targetBook.id }
        val activeArchiveSnapshot = getActiveArchive()
        scope.launch {
            runCatching {
                val res = withContext(dispatchers.io) {
                    val spineHrefByIdx = if (readerUiState.activeBook?.id == targetBook.id && activeArchiveSnapshot != null) {
                        activeArchiveSnapshot.manifest.spine.associate { it.index to it.href }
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
                        writeSafOutputStream(context, uri, "Unable to open destination EPUB stream") { dest ->
                            tempExport.inputStream().use { src -> src.copyTo(dest) }
                        }
                        exportResult
                    } finally {
                        tempExport.delete()
                    }
                }
                BookFlowApplication.recordBreadcrumb("export_done", "ch=${res.modifiedEntryCount} terms=${res.totalReplacements} paras=${res.replacedParagraphs}")
                readerUiState.statusMessage = "Exported EPUB (${res.replacedParagraphs} paragraphs, ${res.totalReplacements} terms in ${res.modifiedEntryCount} chapters)"
            }.onFailure { err ->
                BookFlowApplication.recordBreadcrumb("export_fail", err.javaClass.simpleName)
                readerUiState.fatalErrorText = err.stackTraceToString().take(1800)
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
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, chooserTitle))
            }.onFailure { err ->
                readerUiState.statusMessage = "Share failed: ${err.message}"
            }
        }
    }

    fun shareCurrentChapterFile(format: ChapterShareFormat, directTarget: ExternalAppTarget? = null) {
        val archive = getActiveArchive() ?: return
        val bookOpen = readerUiState.activeBook ?: return
        val spineItem = archive.manifest.spine.getOrNull(readerUiState.currentChapterIdx) ?: return
        val chTitle = spineItem.title.ifBlank { "Chapter ${readerUiState.currentChapterIdx + 1}" }
        val activeSpecs = readerUiState.glossary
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
        val chParaSpecs = readerUiState.paragraphEdits
            .filter { it.enabled && it.bookId == bookOpen.id && it.chapterIndex == readerUiState.currentChapterIdx }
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
                    val outFile = File(dir, "${slug}_ch${readerUiState.currentChapterIdx + 1}.${format.extension}")
                    outFile.writeText(contentText, Charsets.UTF_8)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                }
                val subject = "${bookOpen.title} — $chTitle"
                if (directTarget != null) {
                    val launched = ExternalShareHelper.launchFileTarget(
                        context = context,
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
                        context.startActivity(Intent.createChooser(fallbackIntent, "Share ${format.label}"))
                    }
                } else {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = format.mimeType
                        putExtra(Intent.EXTRA_STREAM, fileUri)
                        putExtra(Intent.EXTRA_SUBJECT, subject)
                        clipData = ClipData.newRawUri(subject, fileUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share ${format.label}"))
                }
                readerUiState.shareTextCandidate = null
            }.onFailure { err ->
                readerUiState.statusMessage = "Chapter share failed: ${err.message}"
            }
        }
    }

    fun runInBookSearch(query: String) {
        val archive = getActiveArchive() ?: return
        val bookId = readerUiState.activeBook?.id
        val activeSpecs = readerUiState.glossary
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
            readerUiState.paragraphEdits.filter { it.enabled && it.bookId == bookId }
        } else {
            emptyList()
        }
        uiRefs.searchJob?.cancel()
        uiRefs.searchJob = scope.launch {
            readerUiState.isSearching = true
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
            readerUiState.searchMatches = matches
            readerUiState.lastSearchedQuery = query.trim()
            readerUiState.isSearching = false
        }
    }

    fun runLegacyMigration() {
        scope.launch {
            readerUiState.statusMessage = "Checking legacy v1.6.0 library..."
            val res = runCatching {
                LegacyBookFlowMigrator(context, filesDir).runIfNeeded(forceRetry = true)
            }.getOrNull()
            if (res?.phase == MigrationPhase.COMMITTED) {
                settingsDraft.prefs = withContext(dispatchers.io) { repository.loadPrefs() }
                libraryState.books = withContext(dispatchers.io) { repository.loadBooks() }
                readerUiState.bookmarks = withContext(dispatchers.io) { repository.loadBookmarks() }
                readerUiState.annotations = withContext(dispatchers.io) { repository.loadAnnotations() }
                readerUiState.glossary = withContext(dispatchers.io) { repository.loadGlossary() }
                readerUiState.statusMessage = "Migrated ${res.migratedCounts["books"] ?: 0} legacy books"
            } else if (res?.phase == MigrationPhase.NO_LEGACY_DATA) {
                readerUiState.statusMessage = "No legacy v1.6.0 data found"
            } else {
                readerUiState.statusMessage = "Migration status: ${res?.phase?.name ?: "ERROR"}"
            }
        }
    }

    fun runBenchmark() {
        readerUiState.isBenchmarkRunning = true
        settingsDraft.settingsSheetOpen = false
        uiRefs.benchJob?.cancel()
        uiRefs.benchJob = scope.launch {
            val startedCollectorHere = startFrameMetricsCollector()
            try {
                perfRecorder.reset()
                val isPaged = settingsDraft.prefs.paginationMode != PaginationMode.VERTICAL_SCROLL
                val stepDelayMs = if (!isPaged || settingsDraft.prefs.transitionMode == PageTransitionMode.INSTANT) {
                    220L
                } else {
                    (settingsDraft.prefs.animationSpeedMs.toLong().coerceIn(150L, 1200L) + 60L)
                }
                val steps = minOf(25, (readerUiState.totalPages - 1).coerceAtLeast(10))
                for (step in 0 until steps) {
                    perfRecorder.markTouchDown()
                    val forward = if (!isPaged) {
                        step % 2 == 0
                    } else {
                        readerUiState.currentPage + 1 < readerUiState.totalPages &&
                            (step % 2 == 0 || readerUiState.currentPage == 0)
                    }
                    turnPage(forward = forward)
                    delay(stepDelayMs)
                }
                uiRefs.lastSeenPerfRevision = perfRecorder.revision
                readerUiState.metricsSnap = perfRecorder.snapshot()
                readerUiState.statusMessage = "25-turn benchmark complete"
            } finally {
                if (startedCollectorHere) {
                    stopFrameMetricsCollector()
                }
                readerUiState.isBenchmarkRunning = false
            }
        }
    }

    fun copyBenchmarkJson(bookTitle: String) {
        val report = buildBenchmarkReportJson(
            snap = perfRecorder.snapshot(),
            turnPercentiles = perfRecorder.pageTurnPercentiles(),
            settings = settingsDraft.prefs.toEngineSettings(),
            webViewVersion = readerUiState.webViewInfo,
            bookTitle = bookTitle
        )
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("BookFlow Benchmark", report))
        Toast.makeText(context, "Benchmark report copied", Toast.LENGTH_SHORT).show()
    }

    fun clearSelection() {
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
        readerUiState.selectionParagraph = null
        uiRefs.owner?.clearSelection()
    }

    fun quickHighlightSelection(book: LocalBookRecord, chapterTitle: String, hex: String) {
        val quote = readerUiState.selectedText.trim()
        if (quote.isEmpty()) return
        val newAnn = AnnotationRecord(
            id = "ann-${System.currentTimeMillis()}",
            bookId = book.id,
            chapterIndex = readerUiState.currentChapterIdx,
            chapterTitle = chapterTitle,
            pageIndex = readerUiState.currentPage,
            quoteExact = quote,
            elementPath = readerUiState.lastAnchor?.elementPath ?: "root",
            colorHex = hex,
            style = settingsDraft.prefs.defaultHighlightStyle,
            note = "",
            createdAtMs = System.currentTimeMillis()
        )
        val nextList = listOf(newAnn) + readerUiState.annotations
        readerUiState.annotations = nextList
        scope.launch(dispatchers.io) { repository.saveAnnotations(nextList) }
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
        uiRefs.owner?.clearSelection()
        reapplyCurrentChapterDecorations()
        readerUiState.statusMessage = "Highlighted"
    }

    fun startAddNoteSelection(chapterTitle: String) {
        val quote = readerUiState.selectedText.trim()
        if (quote.isEmpty()) return
        readerUiState.noteDraftState = NoteDraftState(
            quoteExact = quote,
            chapterIndex = readerUiState.currentChapterIdx,
            chapterTitle = chapterTitle,
            pageIndex = readerUiState.currentPage,
            elementPath = readerUiState.lastAnchor?.elementPath ?: "root",
            initialColorHex = settingsDraft.prefs.defaultHighlightColorHex,
            initialStyle = settingsDraft.prefs.defaultHighlightStyle
        )
        uiRefs.owner?.clearSelection()
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
    }

    fun copySelectionToClipboard() {
        val quote = readerUiState.selectedText.trim()
        if (quote.isEmpty()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("BookFlow Selection", quote))
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
        uiRefs.owner?.clearSelection()
        readerUiState.statusMessage = "Copied to clipboard"
    }

    fun lookupSelection() {
        val quote = readerUiState.selectedText.trim()
        if (quote.isEmpty()) return
        readerUiState.lookupTerm = quote.take(80)
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
        uiRefs.owner?.clearSelection()
    }

    fun addGlossaryFromSelection() {
        val quote = readerUiState.selectedText.trim().take(64)
        if (quote.isEmpty()) return
        readerUiState.glossaryPrefill = quote
        readerUiState.showGlossaryDrawer = true
        clearSelection()
    }

    fun editParagraphFromSelection(book: LocalBookRecord, chapterTitle: String) {
        val paraInfo = readerUiState.selectionParagraph
        val fallbackQuote = readerUiState.selectedText.trim()
        val rawOrig = paraInfo?.originalText?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackQuote
        if (rawOrig.isEmpty()) return
        val elemPath = paraInfo?.elementPath?.takeIf { it.isNotBlank() }
            ?: (readerUiState.lastAnchor?.elementPath ?: "root")
        val normOrig = rawOrig.replace(WS_NBSP_REGEX, " ").trim()
        val existingPara = readerUiState.paragraphEdits.firstOrNull { rec ->
            rec.bookId == book.id &&
                rec.chapterIndex == readerUiState.currentChapterIdx &&
                ((elemPath != "root" && rec.elementPath == elemPath) ||
                    rec.originalText.replace(WS_NBSP_REGEX, " ").trim() == normOrig)
        }
        val chHref = getActiveArchive()?.manifest?.spine?.getOrNull(readerUiState.currentChapterIdx)?.href.orEmpty()
        readerUiState.paragraphDraftState = ParagraphDraftState(
            existingId = existingPara?.id,
            bookId = book.id,
            chapterIndex = readerUiState.currentChapterIdx,
            chapterHref = existingPara?.chapterHref?.ifBlank { chHref } ?: chHref,
            chapterTitle = chapterTitle,
            elementPath = existingPara?.elementPath ?: elemPath,
            originalText = existingPara?.originalText ?: rawOrig,
            initialEditedText = existingPara?.editedText
                ?: paraInfo?.currentText?.takeIf { it.isNotBlank() }
                ?: rawOrig
        )
        clearSelection()
    }

    fun addBookGlossaryRuleQuick(
        bookId: String,
        original: String,
        replacement: String,
        wholeWord: Boolean,
        caseSensitive: Boolean
    ) {
        val orig = original.trim()
        val repl = replacement.trim()
        if (orig.isEmpty() || repl.isEmpty() || orig == repl) return
        val existing = readerUiState.glossary.firstOrNull {
            it.bookId == bookId &&
                it.originalTerm.equals(orig, ignoreCase = !caseSensitive) &&
                it.caseSensitive == caseSensitive
        }
        val now = System.currentTimeMillis()
        val next = if (existing != null) {
            readerUiState.glossary.map { r ->
                if (r.id == existing.id) {
                    r.copy(replacementTerm = repl, wholeWord = wholeWord, enabled = true)
                } else r
            }
        } else {
            val rule = GlossaryRuleRecord(
                id = "gl-$now-${orig.hashCode().toUInt()}",
                bookId = bookId,
                originalTerm = orig,
                replacementTerm = repl,
                caseSensitive = caseSensitive,
                wholeWord = wholeWord,
                enabled = true,
                createdAtMs = now
            )
            listOf(rule) + readerUiState.glossary
        }
        readerUiState.glossary = next
        scope.launch(dispatchers.io) { repository.saveGlossary(next) }
        reapplyCurrentChapterDecorations()
        BookFlowApplication.recordBreadcrumb("glossary_quick_add", "whole=$wholeWord case=$caseSensitive")
        readerUiState.statusMessage = "Rule added: $orig → $repl"
    }

    fun applyBookWideReplace(
        book: LocalBookRecord,
        matches: List<BookReplaceMatch>,
        query: String,
        replacement: String,
        caseSensitive: Boolean,
        wholeWord: Boolean
    ) {
        val needle = query.trim()
        if (matches.isEmpty() || needle.isEmpty()) return
        val now = System.currentTimeMillis()
        val updated = readerUiState.paragraphEdits.toMutableList()
        var appliedCount = 0
        for ((idx, match) in matches.withIndex()) {
            val normOrig = match.originalParagraph.replace(WS_NBSP_REGEX, " ").trim()
            if (normOrig.isEmpty()) continue
            val existingIdx = updated.indexOfFirst { rec ->
                rec.bookId == book.id &&
                    rec.chapterIndex == match.chapterIndex &&
                    rec.originalText.replace(WS_NBSP_REGEX, " ").trim() == normOrig
            }
            val baseText = if (existingIdx >= 0) updated[existingIdx].editedText else match.originalParagraph
            val nextEdited = EpubEditingMoatEngine.applyReplaceToParagraph(
                text = baseText,
                query = needle,
                replacement = replacement,
                caseSensitive = caseSensitive,
                wholeWord = wholeWord
            )
            if (nextEdited == baseText) continue
            if (existingIdx >= 0) {
                updated[existingIdx] = updated[existingIdx].copy(
                    editedText = nextEdited,
                    enabled = true,
                    updatedAtMs = now
                )
            } else {
                updated.add(
                    0,
                    ParagraphEditRecord(
                        id = "pe-$now-$idx-${match.chapterIndex}",
                        bookId = book.id,
                        chapterIndex = match.chapterIndex,
                        chapterHref = match.chapterHref,
                        chapterTitle = match.chapterTitle,
                        elementPath = match.elementPath,
                        originalText = match.originalParagraph,
                        editedText = nextEdited,
                        enabled = true,
                        updatedAtMs = now
                    )
                )
            }
            appliedCount++
        }
        if (appliedCount == 0) {
            readerUiState.statusMessage = "No selected paragraphs changed"
            return
        }
        readerUiState.paragraphEdits = updated
        scope.launch(dispatchers.io) { repository.saveParagraphEdits(updated) }
        reapplyCurrentChapterDecorations()
        BookFlowApplication.recordBreadcrumb("book_replace_apply", "paras=$appliedCount")
        readerUiState.statusMessage = "Updated $appliedCount ${if (appliedCount == 1) "paragraph" else "paragraphs"} across book"
    }

    fun shareQuoteFromSelection() {
        val quote = readerUiState.selectedText.trim()
        if (quote.isEmpty()) return
        readerUiState.quoteShareText = quote
        clearSelection()
    }

    fun shareTextFromSelection() {
        val quote = readerUiState.selectedText.trim()
        if (quote.isEmpty()) return
        readerUiState.shareSheetInitialMode = ShareSheetMode.SELECTION
        readerUiState.shareTextCandidate = quote
        clearSelection()
    }

    fun shareChapterFromSelection(chapterTitle: String) {
        readerUiState.shareSheetInitialMode = ShareSheetMode.CHAPTER_TXT
        readerUiState.shareTextCandidate = readerUiState.selectedText.trim().ifBlank { chapterTitle }
        clearSelection()
    }

    fun jumpToFootnoteSource() {
        val fn = readerUiState.activeFootnote
        readerUiState.activeFootnote = null
        val href = fn?.href?.trim().orEmpty()
        if (href.isEmpty()) return
        val pathOnly = href.substringBefore('#').trim()
        val frag = href.substringAfter('#', "").ifBlank { null }
        if (pathOnly.isEmpty()) {
            if (frag != null) {
                uiRefs.owner?.goToAnchor(
                    DurableAnchor(elementPath = "root", elementId = frag),
                    fragment = frag
                )
            }
            return
        }
        val spine = getActiveArchive()?.manifest?.spine.orEmpty()
        val pathName = pathOnly.substringAfterLast('/')
        val spineMatch = spine.firstOrNull {
            it.href.equals(pathOnly, ignoreCase = true) ||
                it.href.substringAfterLast('/').equals(pathName, ignoreCase = true)
        }
        if (spineMatch != null) {
            if (spineMatch.index == readerUiState.currentChapterIdx && frag != null) {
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

    suspend fun hydrateInitialState(
        explicitBookId: String?,
        openLibraryOnly: Boolean,
        hasPendingExternalEpubUri: Boolean
    ) {
        val migrator = LegacyBookFlowMigrator(context, filesDir)
        val initialBundle = withContext(dispatchers.io) {
            val crashFile = File(filesDir, "last_crash.txt")
            val seenFile = File(filesDir, "last_crash_seen_ts.txt")
            val crashText = if (crashFile.isFile) {
                val mtime = crashFile.lastModified()
                val seenTs = if (seenFile.isFile) seenFile.readText().trim().toLongOrNull() ?: 0L else 0L
                if (mtime > seenTs) {
                    runCatching { seenFile.writeText(mtime.toString()) }
                    runCatching { crashFile.readText() }.getOrNull()
                } else null
            } else null
            val pendingFile = File(filesDir, "pending_open_book_id.txt")
            val crashedId = if (pendingFile.isFile) {
                runCatching { pendingFile.readText().trim().takeIf { it.isNotEmpty() } }.getOrNull()
                    .also { runCatching { pendingFile.delete() } }
            } else null
            val loadedPrefs = repository.loadPrefs()
            listOf(
                crashText,
                crashedId,
                BundledFontCatalog.loadManifestFromAssets(context),
                loadedPrefs,
                buildCustomFontsCss(loadedPrefs.customFonts),
                repository.loadBooks(),
                repository.loadBookmarks(),
                repository.loadAnnotations(),
                repository.loadGlossary(),
                migrator.currentState().phase,
                repository.loadParagraphEdits()
            )
        }

        val crashText = initialBundle[0] as String?
        val crashedBookId = initialBundle[1] as String?
        @Suppress("UNCHECKED_CAST")
        libraryState.fontManifest = initialBundle[2] as List<BundledFontFamily>
        val hydratedPrefs = initialBundle[3] as AppReaderPrefs
        uiRefs.cachedCustomFontsList = hydratedPrefs.customFonts
        uiRefs.cachedCustomFontsCss = initialBundle[4] as String
        settingsDraft.prefs = hydratedPrefs
        @Suppress("UNCHECKED_CAST")
        var resolvedBooks = initialBundle[5] as List<LocalBookRecord>
        libraryState.books = resolvedBooks
        @Suppress("UNCHECKED_CAST")
        readerUiState.bookmarks = initialBundle[6] as List<BookmarkRecord>
        @Suppress("UNCHECKED_CAST")
        readerUiState.annotations = initialBundle[7] as List<AnnotationRecord>
        @Suppress("UNCHECKED_CAST")
        readerUiState.glossary = initialBundle[8] as List<GlossaryRuleRecord>
        val preMigPhase = initialBundle[9] as MigrationPhase
        @Suppress("UNCHECKED_CAST")
        readerUiState.paragraphEdits = initialBundle[10] as List<ParagraphEditRecord>
        if (crashText != null) readerUiState.fatalErrorText = crashText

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
                settingsDraft.prefs = migPrefs
                @Suppress("UNCHECKED_CAST")
                resolvedBooks = migratedBundle[2] as List<LocalBookRecord>
                libraryState.books = resolvedBooks
                @Suppress("UNCHECKED_CAST")
                readerUiState.bookmarks = migratedBundle[3] as List<BookmarkRecord>
                @Suppress("UNCHECKED_CAST")
                readerUiState.annotations = migratedBundle[4] as List<AnnotationRecord>
                @Suppress("UNCHECKED_CAST")
                readerUiState.glossary = migratedBundle[5] as List<GlossaryRuleRecord>
                @Suppress("UNCHECKED_CAST")
                readerUiState.paragraphEdits = migratedBundle[6] as List<ParagraphEditRecord>
            }
        }

        val target = if (resolvedBooks.isNotEmpty() && readerUiState.activeBook == null && !hasPendingExternalEpubUri) {
            withContext(dispatchers.io) {
                resolveStartupBookTarget(
                    books = resolvedBooks,
                    explicitBookId = explicitBookId,
                    openLibraryOnly = openLibraryOnly,
                    skipBookId = crashedBookId,
                    isBookReadable = { File(it.filePath).isFile }
                )
            }
        } else null

        if (target != null && readerUiState.activeBook == null) {
            openBookRecord(target, isStartupAutoResume = true)
        } else {
            libraryState.isHydratingInitialState = false
        }
    }
}
