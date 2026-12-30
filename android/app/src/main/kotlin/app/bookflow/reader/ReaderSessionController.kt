package app.bookflow.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.widget.Toast
import app.bookflow.core.book.BlockOverride
import app.bookflow.core.book.BookPipeline
import app.bookflow.core.book.BookSearchEngine
import app.bookflow.core.book.TermRule
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.ArchivePathGuard
import app.bookflow.core.epub.BookReplaceMatch
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.epub.EpubTermExportEngine
import app.bookflow.core.epub.PlainTextAndFb2ToEpubConverter
import app.bookflow.core.epub.TermReplacementSpec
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
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.ChapterShareFormat
import app.bookflow.reader.data.CorpusDescriptor
import app.bookflow.reader.data.CustomFontRecord
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.ExternalAppTarget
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
import app.bookflow.reader.data.InBookSearchOccurrence
import app.bookflow.reader.data.ParagraphEditRecord
import app.bookflow.reader.data.resolveStartupBookTarget
import app.bookflow.reader.style.BundledFontCatalog
import app.bookflow.reader.ui.BookProfileUiState
import app.bookflow.reader.ui.ReaderTtsActions
import app.bookflow.reader.ui.ReaderTtsUiState
import app.bookflow.reader.ui.SettingsTabId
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
        uiRefs.suppressNextVerticalLocation = false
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
            if (mode == PaginationMode.VERTICAL_SCROLL) {
                uiRefs.suppressNextVerticalLocation = true
            }
            owner.goToAnchor(anchorToRestore, alignStart = true)
        } else if (mode == PaginationMode.PROTO_A_NATIVE_SCROLL && owner != null && container != null) {
            uiRefs.lastNativePageTurnTarget = targetIdx
            uiRefs.lastNativePageTurnAtMs = SystemClock.uptimeMillis()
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
        if (owner != null && !readerUiState.isBenchmarkRunning && (pageCount <= 2 || targetIdx >= pageCount - 2)) {
            owner.prefetchChapter(readerUiState.currentChapterIdx + 1)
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
        if (uiRefs.suppressNextVerticalLocation) {
            uiRefs.suppressNextVerticalLocation = false
            return
        }
        readerUiState.lastAnchor = anchor
        if (pageHint != null) {
            readerUiState.totalPages = pageHint.pageCount
            val transitionActive = uiRefs.container?.transitionCoordinator?.isTransitionActive == true
            val msSinceTurn = SystemClock.uptimeMillis() - uiRefs.lastNativePageTurnAtMs
            val acceptPage = shouldAcceptLocationPageHint(
                mode = settingsDraft.prefs.paginationMode,
                hintPageIndex = pageHint.index,
                transitionActive = transitionActive,
                lastNativeTargetPage = uiRefs.lastNativePageTurnTarget,
                msSinceNativeTurn = msSinceTurn
            )
            if (acceptPage) {
                readerUiState.currentPage = pageHint.index
                if (pageHint.index == uiRefs.lastNativePageTurnTarget) {
                    uiRefs.lastNativePageTurnTarget = null
                }
            }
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

    override fun onTtsAnchorRect(topRatio: Float, bottomRatio: Float) {
        controller.handleTtsAnchorRect(topRatio, bottomRatio)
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
            val restoreAnchor = uiRefs.pendingAnchorRestoreTarget
                ?: readerUiState.lastAnchor
                ?: readerUiState.activeBook?.takeIf {
                    settingsDraft.prefs.paginationMode == PaginationMode.VERTICAL_SCROLL &&
                        it.lastChapterIndex == readerUiState.currentChapterIdx &&
                        (it.lastAnchorPath.isNotBlank() || it.lastAnchorId.isNotBlank() || it.lastChapterProgress > 0.0)
                }?.let { book ->
                    DurableAnchor(
                        elementPath = book.lastAnchorPath.ifBlank { "root" },
                        elementId = book.lastAnchorId.takeIf { it.isNotBlank() },
                        chapterProgress = book.lastChapterProgress.coerceIn(0.0, 1.0)
                    )
                }
            readerUiState.pendingTargetPage = null
            uiRefs.suppressNextVerticalLocation = false
            uiRefs.pendingAnchorRestoreTarget = restoreAnchor
            uiRefs.pendingAnchorRestoreOnLayout = restoreAnchor != null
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
        controller.executeTapZoneCell(idx)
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
                settingsDraft.prefs.copy(fontSizePx = newFontSizePx),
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
        uiRefs.lastNativePageTurnTarget = clamped
        uiRefs.lastNativePageTurnAtMs = SystemClock.uptimeMillis()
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
        uiRefs.lastNativePageTurnTarget = clamped
        uiRefs.lastNativePageTurnAtMs = SystemClock.uptimeMillis()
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
    override fun isDragBlockedByOverlay(): Boolean =
        readerUiState.hasModalOverlay(libraryState, settingsDraft) || readerUiState.activeFootnote != null
    override fun currentPaginationMode(): PaginationMode = settingsDraft.prefs.paginationMode
    override fun currentTransitionMode(): PageTransitionMode = settingsDraft.prefs.transitionMode
    override fun currentAnimationSpeedMs(): Int = settingsDraft.prefs.animationSpeedMs
    override fun currentReaderBgColorInt(): Int = parseHexColorInt(settingsDraft.prefs.effectiveBgHex())
    override fun currentHasBackgroundTexture(): Boolean = settingsDraft.prefs.backgroundTexture.wireId != "none"
    override fun currentReaderBgTextureBitmap(): android.graphics.Bitmap? =
        app.bookflow.reader.ui.resolveCachedReaderBackgroundTexture(settingsDraft.prefs)?.first
    override fun currentReaderBgTextureAlpha(): Float =
        app.bookflow.reader.ui.resolveCachedReaderBackgroundTexture(settingsDraft.prefs)?.second ?: 1f
    override fun canUseWindowPixelCopy(): Boolean =
        !isOverlayOpen() &&
            !readerUiState.isBenchmarkRunning &&
            !readerUiState.chromeVisible &&
            !settingsDraft.prefs.readingRuler &&
            settingsDraft.prefs.bluelightFilter == 0 &&
            !settingsDraft.prefs.developerBenchmarkMode &&
            readerUiState.pullState.direction == null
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
    private val getSupportedRefreshRatesHz: () -> List<Float> = { emptyList() },
    private val getActiveArchive: () -> EpubArchiveSession?,
    private val setActiveArchive: (EpubArchiveSession?) -> Unit,
    private val getActiveWebViewOwner: () -> ReaderWebViewOwner?,
    private val setActiveWebViewOwner: (ReaderWebViewOwner?) -> Unit,
    private val setActiveContainer: (ReaderContainer?) -> Unit
) {

    private val ttsAndProfile = ReaderTtsAndProfileDelegate(
        context = context,
        filesDir = filesDir,
        scope = scope,
        dispatchers = dispatchers,
        settingsDraft = settingsDraft,
        readerUiState = readerUiState,
        uiRefs = uiRefs,
        getActiveArchive = getActiveArchive,
        onNavigateChapter = { nextIdx -> navigateChapter(nextIdx, startAtLastPage = false) },
        onApplyPrefs = { next, preserve, debounce -> updateAndApplyPrefs(next, preserve, debounce) },
        onPersistPrefs = { next, debounce -> persistPrefs(next, debounce) }
    )

    fun releaseTts() = ttsAndProfile.releaseTts()
    fun startOrToggleTts() = ttsAndProfile.startOrToggleTts()
    fun continueTtsIfAwaitingChapter() = ttsAndProfile.continueTtsIfAwaitingChapter()
    fun isTtsSpeaking(): Boolean = ttsAndProfile.isTtsSpeaking()
    fun handleTtsAnchorRect(topRatio: Float, bottomRatio: Float) {
        if (!ttsAndProfile.isTtsOnCurrentChapter()) return
        if (!topRatio.isFinite() || !bottomRatio.isFinite()) return
        readerUiState.ttsLineTopRatio = topRatio.coerceIn(0f, 1f)
        readerUiState.ttsLineBottomRatio = bottomRatio.coerceIn(topRatio.coerceIn(0f, 1f), 1f)
    }
    fun buildTtsUiState(): ReaderTtsUiState = ttsAndProfile.buildTtsUiState()
    fun buildTtsActions(): ReaderTtsActions = ttsAndProfile.buildTtsActions()
    fun buildBookProfileUiState(book: LocalBookRecord): BookProfileUiState =
        ttsAndProfile.buildBookProfileUiState(book)

    fun executeTapZoneCell(cellIndex: Int) {
        val idx = cellIndex.coerceIn(0, 8)
        val activeZones = settingsDraft.prefs.tapZonesForMode(settingsDraft.prefs.paginationMode)
        val rawChoice = activeZones.getOrElse(idx) { TapZoneChoice.DEFAULT }
        when (resolveEffectiveTapZoneChoice(rawChoice, idx)) {
            TapZoneChoice.PREV_PAGE -> turnPage(forward = false)
            TapZoneChoice.NEXT_PAGE -> turnPage(forward = true)
            TapZoneChoice.TOGGLE_CHROME -> readerUiState.chromeVisible = !readerUiState.chromeVisible
            TapZoneChoice.NEXT_CHAPTER -> {
                if (readerUiState.currentChapterIdx + 1 < readerUiState.chapterCount) {
                    navigateChapterWithTransition(
                        readerUiState.currentChapterIdx + 1,
                        startAtLastPage = false,
                        forwardEnter = true
                    )
                }
            }
            TapZoneChoice.PREV_CHAPTER -> {
                if (readerUiState.currentChapterIdx > 0) {
                    navigateChapterWithTransition(
                        readerUiState.currentChapterIdx - 1,
                        startAtLastPage = true,
                        forwardEnter = false
                    )
                }
            }
            TapZoneChoice.BOOKMARKS -> toggleBookmarkAtCurrentPosition()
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

    private val exportAndShare = ReaderExportAndShareDelegate(
        context = context,
        cacheDir = cacheDir,
        scope = scope,
        dispatchers = dispatchers,
        repository = repository,
        libraryState = libraryState,
        settingsDraft = settingsDraft,
        readerUiState = readerUiState,
        getActiveArchive = getActiveArchive,
        onPersistPrefs = { next -> persistPrefs(next) },
        onReapplyDecorations = { reapplyCurrentChapterDecorations() }
    )

    private val selectionActions = ReaderSelectionActionsDelegate(
        context = context,
        scope = scope,
        dispatchers = dispatchers,
        repository = repository,
        settingsDraft = settingsDraft,
        readerUiState = readerUiState,
        uiRefs = uiRefs,
        getActiveArchive = getActiveArchive,
        onReapplyDecorations = { reapplyCurrentChapterDecorations() },
        onNavigateChapter = { idx, startAtLastPage, fragment ->
            navigateChapter(idx, startAtLastPage = startAtLastPage, fragment = fragment)
        }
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
        val globalToPersist = ttsAndProfile.persistProfileIfActive(next, debounceMs) ?: next
        uiRefs.prefsPersistJob?.cancel()
        if (debounceMs <= 0L) {
            uiRefs.pendingPrefsSnapshot = null
            scope.launch(dispatchers.ioWrite) {
                repository.savePrefs(globalToPersist)
            }
        } else {
            uiRefs.pendingPrefsSnapshot = globalToPersist
            uiRefs.prefsPersistJob = scope.launch {
                delay(debounceMs)
                val snapshot = uiRefs.pendingPrefsSnapshot ?: return@launch
                uiRefs.pendingPrefsSnapshot = null
                withContext(dispatchers.ioWrite) {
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
        val modeChangedAtStart = next.paginationMode != prev.paginationMode && readerUiState.currentPage == 0
        val effectivePreserveAnchor = preserveAnchor && !modeChangedAtStart
        val targetPage = when {
            modeChangedAtStart -> 0
            !effectivePreserveAnchor -> readerUiState.currentPage
            else -> null
        }
        val anchorSnapshot = if (effectivePreserveAnchor) readerUiState.lastAnchor else null
        uiRefs.pendingAnchorRestoreTarget = anchorSnapshot
        uiRefs.pendingAnchorRestoreOnLayout = effectivePreserveAnchor && anchorSnapshot != null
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
            scope.launch(dispatchers.ioWrite) { repository.saveBooks(nextList) }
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
        preserveTransitionHold: Boolean = false,
        anchorOverride: DurableAnchor? = null
    ) {
        val archive = getActiveArchive() ?: return
        if (!preserveTransitionHold) {
            uiRefs.container?.transitionCoordinator?.cancel()
        }
        val clamped = idx.coerceIn(0, (archive.manifest.spine.size - 1).coerceAtLeast(0))
        if (!ttsAndProfile.isTtsOnCurrentChapter() || clamped != readerUiState.currentChapterIdx) {
            ttsAndProfile.clearHighlightOverlayOnly()
        }
        readerUiState.currentChapterIdx = clamped
        readerUiState.activeBook = readerUiState.activeBook?.copy(
            lastChapterIndex = clamped,
            lastPageIndex = explicitTargetPage ?: 0,
            lastAnchorPath = anchorOverride?.elementPath.orEmpty(),
            lastAnchorId = anchorOverride?.elementId.orEmpty(),
            lastChapterProgress = if (startAtLastPage) 1.0 else 0.0
        )
        settingsDraft.detectedEpubCss = null
        readerUiState.lastAnchor = null
        uiRefs.pendingAnchorRestoreOnLayout = anchorOverride != null
        uiRefs.pendingAnchorRestoreTarget = anchorOverride
        uiRefs.suppressNextVerticalLocation = false
        uiRefs.lastNativePageTurnTarget = null
        uiRefs.lastNativePageTurnAtMs = 0L
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
        readerUiState.shareTextCandidate = null
        readerUiState.activeAnnotationPreview = null
        readerUiState.pullState = PullStateUpdate()
        readerUiState.pendingFragment = if (anchorOverride != null) null else fragment?.ifBlank { null }
        readerUiState.pendingTargetPage = if (anchorOverride != null) {
            null
        } else {
            explicitTargetPage ?: if (startAtLastPage) Int.MAX_VALUE else 0
        }
        readerUiState.pendingEnterAnimForward = if (playEnterAnim) forwardEnter else null
        BookFlowApplication.recordBreadcrumb("chapter_open", "ch=$clamped")
        uiRefs.owner?.loadChapter(clamped)
        syncActiveBookProgress(persistToDisk = true)
    }

    fun jumpToSearchHit(
        chapterIndex: Int,
        fragmentId: String?,
        structuralPath: String = "",
        quoteExact: String = ""
    ) {
        val cleanFrag = fragmentId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPath = structuralPath.trim()
        val hasBlockAnchor = cleanFrag == null && (cleanPath.isNotEmpty() || quoteExact.isNotBlank())
        val anchor = if (hasBlockAnchor) {
            DurableAnchor(
                elementPath = cleanPath.ifEmpty { "root" },
                elementId = null,
                quoteExact = quoteExact.take(120)
            )
        } else {
            null
        }
        if (chapterIndex == readerUiState.currentChapterIdx && anchor != null) {
            uiRefs.owner?.goToAnchor(anchor, alignStart = true)
        } else {
            navigateChapter(
                idx = chapterIndex,
                startAtLastPage = false,
                fragment = cleanFrag,
                playEnterAnim = anchor == null,
                anchorOverride = anchor
            )
        }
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
        val held = if (useNativeHold && container != null) {
            container.beginChapterTransitionHold(settingsDraft.prefs.transitionMode, forward = forwardEnter)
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

    fun turnPage(forward: Boolean, onTransitionComplete: (() -> Unit)? = null) {
        val owner = uiRefs.owner ?: run { onTransitionComplete?.invoke(); return }
        val container = uiRefs.container ?: run { onTransitionComplete?.invoke(); return }
        val mode = settingsDraft.prefs.paginationMode

        if (mode == PaginationMode.VERTICAL_SCROLL) {
            val wv = owner.webView ?: run { onTransitionComplete?.invoke(); return }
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
            onTransitionComplete?.invoke()
            return
        }

        if (forward) {
            if (readerUiState.currentPage + 1 < readerUiState.totalPages) {
                val target = readerUiState.currentPage + 1
                readerUiState.currentPage = target
                uiRefs.lastNativePageTurnTarget = target
                uiRefs.lastNativePageTurnAtMs = SystemClock.uptimeMillis()
                performPageTurnHaptic()
                container.animatePageTurn(
                    mode = settingsDraft.prefs.transitionMode,
                    forward = true,
                    onTransitionComplete = onTransitionComplete
                ) {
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
                onTransitionComplete?.invoke()
            } else {
                onTransitionComplete?.invoke()
            }
        } else {
            if (readerUiState.currentPage > 0) {
                val target = readerUiState.currentPage - 1
                readerUiState.currentPage = target
                uiRefs.lastNativePageTurnTarget = target
                uiRefs.lastNativePageTurnAtMs = SystemClock.uptimeMillis()
                performPageTurnHaptic()
                container.animatePageTurn(
                    mode = settingsDraft.prefs.transitionMode,
                    forward = false,
                    onTransitionComplete = onTransitionComplete
                ) {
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
                onTransitionComplete?.invoke()
            } else {
                onTransitionComplete?.invoke()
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
        scope.launch(dispatchers.ioWrite) { repository.saveBookmarks(nextList) }
    }

    fun openBookRecord(record: LocalBookRecord, isStartupAutoResume: Boolean = false) {
        if (readerUiState.activeBook != null && readerUiState.activeBook?.id != record.id) {
            ttsAndProfile.stopTts()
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

                val chapterCount = loaded.manifest.spine.size.coerceAtLeast(1)
                val targetCh = updatedRecord.lastChapterIndex.coerceIn(0, chapterCount - 1)
                BookFlowApplication.recordBreadcrumb(
                    "resume",
                    "book=${updatedRecord.id} ch=$targetCh page=${updatedRecord.lastPageIndex} auto=$isStartupAutoResume"
                )
                readerUiState.chapterCount = chapterCount
                readerUiState.currentChapterIdx = targetCh
                readerUiState.currentPage = updatedRecord.lastPageIndex.coerceAtLeast(0)
                readerUiState.totalPages = updatedRecord.lastTotalPagesInChapter.coerceAtLeast(1)
                readerUiState.lastAnchor = null

                readerUiState.activeBook = updatedRecord
                libraryState.isHydratingInitialState = false
                ttsAndProfile.applyProfileForOpenedBook(updatedRecord)
                settingsDraft.detectedEpubCss = null
                readerUiState.chromeVisible = false
                if (shouldResetOpenPanelsOnOpenBook(isStartupAutoResume)) {
                    settingsDraft.settingsSheetOpen = false
                    readerUiState.tocDrawerOpen = false
                    readerUiState.showGlossaryDrawer = false
                    clearInBookSearch(cancelJob = true)
                    readerUiState.searchTruncated = false
                    readerUiState.recentSearches = emptyList()
                    readerUiState.searchQueryPrefill = null
                }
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
                uiRefs.suppressNextVerticalLocation = false
                readerUiState.pullState = PullStateUpdate()

                val nextBooks = (listOf(updatedRecord) + libraryState.books.filterNot { it.id == updatedRecord.id })
                libraryState.books = nextBooks
                withContext(dispatchers.ioWrite) { repository.saveBooks(nextBooks) }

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
        ttsAndProfile.stopTts()
        ttsAndProfile.restoreGlobalPrefsOnClose()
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
        uiRefs.suppressNextVerticalLocation = false
        readerUiState.pullState = PullStateUpdate()
        readerUiState.bookImagePaths = emptyList()
        readerUiState.bookImageRefs = emptyList()
        readerUiState.bookFontInventory = null
        clearInBookSearch(cancelJob = true)
        readerUiState.recentSearches = emptyList()
        readerUiState.searchQueryPrefill = null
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
                    withContext(dispatchers.ioWrite) { repository.saveBooks(nextBooks) }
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
                    withContext(dispatchers.ioWrite) { repository.saveBooks(nextBooks) }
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
                val importOutcome = withContext(dispatchers.io) {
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
                        val maxImportBytes = if (needsConversion) MAX_CONVERTIBLE_BOOK_IMPORT_BYTES else MAX_EPUB_IMPORT_BYTES
                        val importLabel = if (needsConversion) "Book file" else "EPUB file"
                        val declaredLen = queryUriDeclaredSizeBytes(context, uri)
                        if (declaredLen > maxImportBytes) {
                            error("$importLabel exceeds ${maxImportBytes / (1024L * 1024L)} MB limit")
                        }
                        val estimatedWriteBytes = if (declaredLen > 0L) {
                            if (needsConversion) declaredLen * 2L else declaredLen
                        } else {
                            2L * 1024L * 1024L
                        }
                        requireSufficientFreeSpace(
                            targetDir = repository.booksDir,
                            requiredBytes = estimatedWriteBytes,
                            actionLabel = "import book"
                        )
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(targetWrite).use { output ->
                                copyStreamBounded(input, output, maxImportBytes, importLabel)
                            }
                        } ?: error("Cannot read selected book file")

                        if (rawTmp != null) {
                            val titleHint = displayName.substringBeforeLast('.').replace('_', ' ').trim()
                            PlainTextAndFb2ToEpubConverter.convertFileToEpub(
                                sourceFile = rawTmp,
                                outputFile = tmp,
                                fallbackTitle = titleHint.ifBlank { "Imported Book" },
                                imageEncoder = OfflineImageWebpEncoder::reencodeIfBeneficial
                            )
                            rawTmp.delete()
                        }

                        val probe = EpubStreamingParser.openSession(
                            epubFile = tmp,
                            bookId = "probe",
                            sourceUri = uri.toString()
                        )
                        try {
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
                            val baseRecord = (prev ?: LocalBookRecord(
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
                            val (recordWithPending, appliedPending) = repository.applyPendingProgressToBook(baseRecord)
                            recordWithPending to appliedPending
                        } finally {
                            probe.close()
                        }
                    } catch (t: Throwable) {
                        rawTmp?.delete()
                        tmp.delete()
                        throw t
                    }
                }
                val (importedRecord, appliedPendingProgress) = importOutcome
                val nextBooks = listOf(importedRecord) + libraryState.books.filterNot { it.id == importedRecord.id }
                libraryState.books = nextBooks
                withContext(dispatchers.ioWrite) { repository.saveBooks(nextBooks) }
                if (appliedPendingProgress) {
                    Toast.makeText(context, "Restored saved reading progress", Toast.LENGTH_SHORT).show()
                }
                openBookRecord(importedRecord)
            }.onFailure { err ->
                if (err is InsufficientStorageException) {
                    readerUiState.statusMessage = err.message
                    Toast.makeText(context, err.message, Toast.LENGTH_LONG).show()
                } else if (!takePersistablePermission) {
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
                    val declaredLen = queryUriDeclaredSizeBytes(context, uri)
                    if (declaredLen > maxFontBytes) {
                        error("Font file exceeds 30 MB limit")
                    }
                    requireSufficientFreeSpace(
                        targetDir = repository.booksDir,
                        requiredBytes = declaredLen.coerceAtLeast(1024L * 1024L),
                        actionLabel = "import font"
                    )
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
                        fontId = fontId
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
                    val declaredLen = queryUriDeclaredSizeBytes(context, uri)
                    if (declaredLen > MAX_TEXTURE_IMPORT_BYTES) {
                        error("Texture image exceeds ${MAX_TEXTURE_IMPORT_BYTES / (1024L * 1024L)} MB limit")
                    }
                    requireSufficientFreeSpace(
                        targetDir = repository.booksDir,
                        requiredBytes = declaredLen.coerceAtLeast(1024L * 1024L),
                        actionLabel = "import texture"
                    )
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        readInputStreamBounded(input, MAX_TEXTURE_IMPORT_BYTES, "Texture image")
                    } ?: error("Unable to read image")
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

    fun handleExportBackupUri(uri: Uri?) = exportAndShare.handleExportBackupUri(uri)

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
        scope.launch(dispatchers.ioWrite) {
            targets.forEach { repository.deleteBookFiles(it) }
            repository.saveBooks(nextBooks)
            repository.saveBookmarks(nextBookmarks)
            repository.saveAnnotations(nextAnnotations)
            repository.saveParagraphEdits(nextParaEdits)
        }
    }

    fun handleImportBackupUri(uri: Uri?) = exportAndShare.handleImportBackupUri(uri)

    fun handleExportGlossaryUri(uri: Uri?) = exportAndShare.handleExportGlossaryUri(uri)

    fun handleImportGlossaryUri(uri: Uri?) = exportAndShare.handleImportGlossaryUri(uri)

    fun handleExportNotesUri(uri: Uri?) = exportAndShare.handleExportNotesUri(uri)

    fun copyBookNotes(
        bookTitle: String,
        bookAuthor: String,
        annotations: List<app.bookflow.reader.data.AnnotationRecord>,
        bookmarks: List<app.bookflow.reader.data.BookmarkRecord>
    ) = exportAndShare.copyBookNotes(bookTitle, bookAuthor, annotations, bookmarks)

    fun handleSaveGalleryImageUri(uri: Uri?) = exportAndShare.handleSaveGalleryImageUri(uri)

    fun handleExportAllImagesZipUri(uri: Uri?) = exportAndShare.handleExportAllImagesZipUri(uri)

    fun openExportChangeReport(targetBook: LocalBookRecord) =
        exportAndShare.openExportChangeReport(targetBook)

    fun handleExportModifiedEpubUri(uri: Uri?) = exportAndShare.handleExportModifiedEpubUri(uri)

    fun shareBytesViaFileProvider(fileName: String, mimeType: String, bytes: ByteArray, chooserTitle: String) =
        exportAndShare.shareBytesViaFileProvider(fileName, mimeType, bytes, chooserTitle)

    fun shareCurrentChapterFile(
        format: ChapterShareFormat,
        directTarget: ExternalAppTarget? = null,
        promptText: String? = null,
        copyPromptToClipboard: Boolean = false
    ) = exportAndShare.shareCurrentChapterFile(format, directTarget, promptText, copyPromptToClipboard)

    suspend fun loadChapterSharePreview(format: ChapterShareFormat): ChapterSharePreview? =
        exportAndShare.loadChapterSharePreview(format)

    fun copyCurrentChapterWithPrompt(
        format: ChapterShareFormat,
        preset: app.bookflow.core.book.AiSharePromptPreset,
        customPrompt: String
    ) = exportAndShare.copyCurrentChapterWithPrompt(format, preset, customPrompt)

    fun clearInBookSearch(cancelJob: Boolean = true) {
        if (cancelJob) uiRefs.searchJob?.cancel()
        readerUiState.searchMatches = emptyList()
        readerUiState.lastSearchedQuery = ""
        readerUiState.isSearching = false
        readerUiState.searchTruncated = false
        readerUiState.searchProgressText = ""
        readerUiState.activeSearchMatchIndex = -1
    }

    fun openSearchWithQuery(query: String) {
        val trimmed = query.trim()
        readerUiState.chromeVisible = true
        readerUiState.searchQueryPrefill = trimmed
        readerUiState.searchOpenRequestSeq += 1
        if (trimmed.isNotEmpty()) {
            runInBookSearch(trimmed)
        }
    }

    private fun decodeChapterMarkupBytes(rawBytes: ByteArray): String {
        if (rawBytes.size >= 2) {
            val b0 = rawBytes[0].toInt() and 0xFF
            val b1 = rawBytes[1].toInt() and 0xFF
            if (b0 == 0xFE && b1 == 0xFF) return String(rawBytes, Charsets.UTF_16BE)
            if (b0 == 0xFF && b1 == 0xFE) return String(rawBytes, Charsets.UTF_16LE)
        }
        val probeLen = minOf(rawBytes.size, 256)
        val header = String(rawBytes, 0, probeLen, Charsets.ISO_8859_1)
        val encMatch = Regex("""encoding\s*=\s*["']([A-Za-z0-9._-]+)["']""", RegexOption.IGNORE_CASE).find(header)
        val declared = encMatch?.groupValues?.getOrNull(1)
        if (!declared.isNullOrBlank() && !declared.equals("UTF-8", ignoreCase = true)) {
            val cs = runCatching { java.nio.charset.Charset.forName(declared) }.getOrNull()
            if (cs != null) return String(rawBytes, cs)
        }
        return String(rawBytes, Charsets.UTF_8)
    }

    fun runInBookSearch(
        query: String,
        caseSensitive: Boolean = readerUiState.searchCaseSensitive,
        wholeWord: Boolean = readerUiState.searchWholeWord,
        currentChapterOnly: Boolean = readerUiState.searchCurrentChapterOnly
    ) {
        // V219-8: Always persist option toggles even if no archive is currently open.
        readerUiState.searchCaseSensitive = caseSensitive
        readerUiState.searchWholeWord = wholeWord
        readerUiState.searchCurrentChapterOnly = currentChapterOnly

        val archive = getActiveArchive() ?: return
        val preserveWhitespace = query.isNotEmpty() &&
            (query.isBlank() || query.first().isWhitespace() || query.last().isWhitespace())
        val effectiveQuery = if (preserveWhitespace) query else query.trim()
        if (effectiveQuery.isEmpty()) {
            clearInBookSearch(cancelJob = true)
            return
        }
        if (!preserveWhitespace) {
            readerUiState.recentSearches = BookSearchEngine.pushRecentSearch(
                history = readerUiState.recentSearches,
                query = effectiveQuery
            )
        }
        val bookId = readerUiState.activeBook?.id
        val currentChIdx = readerUiState.currentChapterIdx
        val termRules = readerUiState.glossary
            .filter { it.enabled && (it.bookId == null || it.bookId == bookId) }
            .map { rule ->
                TermRule(
                    original = rule.originalTerm,
                    replacement = rule.replacementTerm,
                    caseSensitive = rule.caseSensitive,
                    wholeWord = rule.wholeWord,
                    enabled = rule.enabled
                )
            }
        val paraOverridesByChapter = if (bookId != null) {
            readerUiState.paragraphEdits
                .filter { it.enabled && it.bookId == bookId }
                .groupBy(
                    keySelector = { it.chapterIndex },
                    valueTransform = { rec ->
                        BlockOverride(
                            elementPath = rec.elementPath,
                            originalText = rec.originalText,
                            editedText = rec.editedText,
                            enabled = rec.enabled
                        )
                    }
                )
        } else {
            emptyMap()
        }
        val targetSpine = if (currentChapterOnly) {
            archive.manifest.spine.filter { it.index == currentChIdx }
        } else {
            archive.manifest.spine
        }
        val maxSnippets = if (currentChapterOnly) 25 else BookSearchEngine.DEFAULT_MAX_SNIPPETS_PER_CHAPTER
        val maxChapters = BookSearchEngine.DEFAULT_MAX_CHAPTER_RESULTS

        uiRefs.searchJob?.cancel()
        uiRefs.searchJob = scope.launch {
            readerUiState.isSearching = true
            readerUiState.searchTruncated = false
            readerUiState.searchProgressText = if (targetSpine.size > 16) "Searching 0 / ${targetSpine.size}..." else ""
            readerUiState.activeSearchMatchIndex = -1
            val totalToScan = targetSpine.size
            val (matches, truncated) = withContext(dispatchers.io) {
                val found = mutableListOf<InBookSearchMatch>()
                var hitCap = false
                for ((scanIdx, item) in targetSpine.withIndex()) {
                    ensureActive()
                    if (totalToScan > 16 && (scanIdx == 0 || (scanIdx + 1) % 16 == 0 || scanIdx == totalToScan - 1)) {
                        withContext(dispatchers.main) {
                            readerUiState.searchProgressText = "Searching ${scanIdx + 1} / $totalToScan..."
                        }
                    }
                    val rawBytes = archive.readEntryBytes(item.href) ?: continue
                    val editedDoc = BookPipeline.run(
                        originalMarkup = decodeChapterMarkupBytes(rawBytes),
                        chapterHref = item.href,
                        paragraphOverrides = paraOverridesByChapter[item.index].orEmpty(),
                        termRules = termRules
                    )
                    val hit = BookSearchEngine.searchChapter(
                        document = editedDoc,
                        query = effectiveQuery,
                        caseSensitive = caseSensitive,
                        wholeWord = wholeWord,
                        maxSnippetsPerChapter = maxSnippets,
                        preserveWhitespace = preserveWhitespace
                    ) ?: continue
                    if (found.size >= maxChapters) {
                        hitCap = true
                        break
                    }
                    found.add(
                        InBookSearchMatch(
                            chapterIndex = item.index,
                            chapterTitle = item.title,
                            fragmentId = hit.firstFragmentId,
                            snippet = hit.snippet,
                            matchCount = hit.matchCount,
                            matchStartInSnippet = hit.matchStartInSnippet,
                            matchEndInSnippet = hit.matchEndInSnippet,
                            occurrences = hit.occurrences.map { occ ->
                                InBookSearchOccurrence(
                                    fragmentId = occ.fragmentId,
                                    snippet = occ.snippet,
                                    matchStart = occ.matchStart,
                                    matchEnd = occ.matchEnd,
                                    structuralPath = occ.structuralPath,
                                    quoteExact = occ.quoteExact
                                )
                            },
                            firstStructuralPath = hit.firstStructuralPath,
                            firstQuoteExact = hit.firstQuoteExact
                        )
                    )
                }
                found to hitCap
            }
            readerUiState.searchMatches = matches
            readerUiState.searchTruncated = truncated
            readerUiState.lastSearchedQuery = effectiveQuery
            readerUiState.searchProgressText = ""
            readerUiState.isSearching = false
            readerUiState.activeSearchMatchIndex = if (matches.isNotEmpty()) 0 else -1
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
                val isPaged = settingsDraft.prefs.paginationMode != PaginationMode.VERTICAL_SCROLL
                val maxWaitMs = if (!isPaged || settingsDraft.prefs.transitionMode == PageTransitionMode.INSTANT) {
                    220L
                } else {
                    (settingsDraft.prefs.animationSpeedMs.toLong().coerceIn(150L, 1200L) + 600L)
                }
                val warmupTurns = 2
                for (warmup in 0 until warmupTurns) {
                    val forward = chooseBenchmarkTurnDirection(
                        step = warmup,
                        currentPage = readerUiState.currentPage,
                        totalPages = readerUiState.totalPages,
                        isPaged = isPaged
                    )
                    if (!isPaged || settingsDraft.prefs.transitionMode == PageTransitionMode.INSTANT) {
                        turnPage(forward = forward)
                        delay(220L)
                    } else {
                        val done = kotlinx.coroutines.CompletableDeferred<Unit>()
                        turnPage(forward = forward) { done.complete(Unit) }
                        kotlinx.coroutines.withTimeoutOrNull(maxWaitMs) { done.await() }
                        delay(24L)
                    }
                }
                // Preserve layout/chapter-prepare metrics from before the sweep.
                perfRecorder.resetFrameMetrics()
                val steps = minOf(25, (readerUiState.totalPages - 1).coerceAtLeast(10))
                for (step in 0 until steps) {
                    perfRecorder.markTouchDown()
                    val forward = chooseBenchmarkTurnDirection(
                        step = step,
                        currentPage = readerUiState.currentPage,
                        totalPages = readerUiState.totalPages,
                        isPaged = isPaged
                    )
                    if (!isPaged || settingsDraft.prefs.transitionMode == PageTransitionMode.INSTANT) {
                        turnPage(forward = forward)
                        delay(220L)
                    } else {
                        val done = kotlinx.coroutines.CompletableDeferred<Unit>()
                        turnPage(forward = forward) { done.complete(Unit) }
                        kotlinx.coroutines.withTimeoutOrNull(maxWaitMs) { done.await() }
                        delay(24L)
                    }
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

    fun cancelBenchmark() {
        uiRefs.benchJob?.cancel()
        uiRefs.benchJob = null
        uiRefs.container?.transitionCoordinator?.cancel()
        readerUiState.isBenchmarkRunning = false
        readerUiState.benchmarkProgressStep = 0
        readerUiState.benchmarkProgressTotal = 0
        readerUiState.benchmarkProgressLabel = ""
        readerUiState.statusMessage = "Benchmark cancelled"
    }

    fun runAllInOneBenchmark(bookTitle: String) {
        val book = readerUiState.activeBook ?: return
        val originalPrefs = settingsDraft.prefs
        val originalChapterIdx = readerUiState.currentChapterIdx
        val originalPage = readerUiState.currentPage
        val originalAnchor = readerUiState.lastAnchor
        val queue: List<Triple<String, PaginationMode, PageTransitionMode>> = listOf(
            Triple("VERTICAL_SCROLL", PaginationMode.VERTICAL_SCROLL, PageTransitionMode.INSTANT),
            Triple("INSTANT", PaginationMode.PROTO_A_NATIVE_SCROLL, PageTransitionMode.INSTANT),
            Triple("CURL", PaginationMode.PROTO_A_NATIVE_SCROLL, PageTransitionMode.CURL),
            Triple("COVER", PaginationMode.PROTO_A_NATIVE_SCROLL, PageTransitionMode.COVER),
            Triple("FADE", PaginationMode.PROTO_A_NATIVE_SCROLL, PageTransitionMode.FADE),
            Triple("SHIFT", PaginationMode.PROTO_A_NATIVE_SCROLL, PageTransitionMode.SHIFT),
            Triple("SLIDE", PaginationMode.PROTO_A_NATIVE_SCROLL, PageTransitionMode.SLIDE)
        )

        readerUiState.isBenchmarkRunning = true
        readerUiState.benchmarkProgressStep = 0
        readerUiState.benchmarkProgressTotal = queue.size
        readerUiState.benchmarkProgressLabel = "Preparing..."
        settingsDraft.settingsSheetOpen = false
        readerUiState.chromeVisible = false

        uiRefs.benchJob?.cancel()
        uiRefs.benchJob = scope.launch {
            val startedCollectorHere = startFrameMetricsCollector()
            val modeReports = ArrayList<org.json.JSONObject>(queue.size)
            try {
                for ((idx, entry) in queue.withIndex()) {
                    val (label, paginationMode, transitionMode) = entry
                    readerUiState.benchmarkProgressStep = idx + 1
                    readerUiState.benchmarkProgressLabel = label

                    val modePrefs = originalPrefs.copy(
                        paginationMode = paginationMode,
                        transitionMode = transitionMode
                    )
                    settingsDraft.prefs = modePrefs
                    settingsDraft.styleVersion += 1
                    val engineSettings = buildEngineSettingsForChapter(modePrefs, book.id, originalChapterIdx)
                    uiRefs.pendingAnchorRestoreOnLayout = false
                    uiRefs.pendingAnchorRestoreTarget = null
                    uiRefs.owner?.applyStyle(engineSettings, settingsDraft.styleVersion, targetPage = 0, scrollToEnd = false)
                    delay(280L)

                    val isPaged = paginationMode != PaginationMode.VERTICAL_SCROLL
                    val maxWaitMs = if (!isPaged || transitionMode == PageTransitionMode.INSTANT) {
                        220L
                    } else {
                        (modePrefs.animationSpeedMs.toLong().coerceIn(150L, 1200L) + 600L)
                    }
                    val warmupTurns = 2
                    for (warmup in 0 until warmupTurns) {
                        val forward = chooseBenchmarkTurnDirection(
                            step = warmup,
                            currentPage = readerUiState.currentPage,
                            totalPages = readerUiState.totalPages,
                            isPaged = isPaged
                        )
                        if (!isPaged || transitionMode == PageTransitionMode.INSTANT) {
                            turnPage(forward = forward)
                            delay(220L)
                        } else {
                            val done = kotlinx.coroutines.CompletableDeferred<Unit>()
                            turnPage(forward = forward) { done.complete(Unit) }
                            kotlinx.coroutines.withTimeoutOrNull(maxWaitMs) { done.await() }
                            delay(24L)
                        }
                    }

                    // Preserve layout/chapter-prepare metrics captured during applyStyle().
                    perfRecorder.resetFrameMetrics()
                    val preJavaHeapMb = readJavaHeapUsedMb()
                    val steps = minOf(25, (readerUiState.totalPages - 1).coerceAtLeast(10))
                    for (step in 0 until steps) {
                        perfRecorder.markTouchDown()
                        val forward = chooseBenchmarkTurnDirection(
                            step = step,
                            currentPage = readerUiState.currentPage,
                            totalPages = readerUiState.totalPages,
                            isPaged = isPaged
                        )
                        if (!isPaged || transitionMode == PageTransitionMode.INSTANT) {
                            turnPage(forward = forward)
                            delay(220L)
                        } else {
                            val done = kotlinx.coroutines.CompletableDeferred<Unit>()
                            turnPage(forward = forward) { done.complete(Unit) }
                            kotlinx.coroutines.withTimeoutOrNull(maxWaitMs) { done.await() }
                            delay(24L)
                        }
                    }

                    val snap = perfRecorder.snapshot()
                    val turnPct = perfRecorder.pageTurnPercentiles()
                    modeReports.add(
                        buildBenchmarkModeJsonObject(
                            snap = snap,
                            turnPercentiles = turnPct,
                            settings = modePrefs.toEngineSettings(),
                            webViewVersion = readerUiState.webViewInfo,
                            bookTitle = bookTitle,
                            label = label,
                            preJavaHeapUsedMb = preJavaHeapMb,
                            supportedRefreshRatesHz = getSupportedRefreshRatesHz(),
                            warmupTurnsDiscarded = warmupTurns
                        )
                    )
                }

                val combinedJson = buildAllInOneBenchmarkReportJson(
                    bookTitle = bookTitle,
                    webViewVersion = readerUiState.webViewInfo,
                    modeReports = modeReports
                )
                val ts = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US).format(java.util.Date())
                val fileName = "BookFlow_Benchmark_${BuildConfig.VERSION_NAME}_${ts}.json"
                val savedLocation = withContext(dispatchers.ioWrite) {
                    runCatching {
                        saveBenchmarkJsonToDownloadsOrPrivate(context, fileName, combinedJson)
                    }.getOrNull()
                }
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("BookFlow 7-Mode Benchmark", combinedJson))
                readerUiState.statusMessage = if (savedLocation != null) {
                    "7-mode benchmark saved to $savedLocation"
                } else {
                    "7-mode benchmark complete (copied to clipboard)"
                }
                Toast.makeText(
                    context,
                    readerUiState.statusMessage ?: "7-mode benchmark complete",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                if (startedCollectorHere) {
                    stopFrameMetricsCollector()
                }
                // BENCH-AUTO-4: Always restore exact user mode, speed, chapter, and reading position.
                settingsDraft.prefs = originalPrefs
                settingsDraft.styleVersion += 1
                val restoreSettings = buildEngineSettingsForChapter(originalPrefs, book.id, originalChapterIdx)
                if (readerUiState.currentChapterIdx != originalChapterIdx) {
                    navigateChapter(
                        idx = originalChapterIdx,
                        startAtLastPage = false,
                        explicitTargetPage = if (originalAnchor != null) null else originalPage,
                        playEnterAnim = false,
                        anchorOverride = originalAnchor
                    )
                } else {
                    uiRefs.pendingAnchorRestoreTarget = originalAnchor
                    uiRefs.pendingAnchorRestoreOnLayout = originalAnchor != null
                    uiRefs.owner?.applyStyle(
                        restoreSettings,
                        settingsDraft.styleVersion,
                        targetPage = if (originalAnchor != null) null else originalPage,
                        scrollToEnd = false
                    )
                }
                uiRefs.lastSeenPerfRevision = perfRecorder.revision
                readerUiState.metricsSnap = perfRecorder.snapshot()
                readerUiState.isBenchmarkRunning = false
                readerUiState.benchmarkProgressStep = 0
                readerUiState.benchmarkProgressTotal = 0
                readerUiState.benchmarkProgressLabel = ""
            }
        }
    }

    fun copyBenchmarkJson(bookTitle: String) {
        val report = buildBenchmarkReportJson(
            snap = perfRecorder.snapshot(),
            turnPercentiles = perfRecorder.pageTurnPercentiles(),
            settings = settingsDraft.prefs.toEngineSettings(),
            webViewVersion = readerUiState.webViewInfo,
            bookTitle = bookTitle,
            supportedRefreshRatesHz = getSupportedRefreshRatesHz()
        )
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("BookFlow Benchmark", report))
        Toast.makeText(context, "Benchmark report copied", Toast.LENGTH_SHORT).show()
    }

    fun clearSelection() = selectionActions.clearSelection()

    fun quickHighlightSelection(book: LocalBookRecord, chapterTitle: String, hex: String) =
        selectionActions.quickHighlightSelection(book, chapterTitle, hex)

    fun startAddNoteSelection(chapterTitle: String) =
        selectionActions.startAddNoteSelection(chapterTitle)

    fun copySelectionToClipboard() = selectionActions.copySelectionToClipboard()

    fun lookupSelection() = selectionActions.lookupSelection()

    fun addGlossaryFromSelection() = selectionActions.addGlossaryFromSelection()

    fun editParagraphFromSelection(book: LocalBookRecord, chapterTitle: String) =
        selectionActions.editParagraphFromSelection(book, chapterTitle)

    fun addBookGlossaryRuleQuick(
        bookId: String,
        original: String,
        replacement: String,
        wholeWord: Boolean,
        caseSensitive: Boolean
    ) = selectionActions.addBookGlossaryRuleQuick(bookId, original, replacement, wholeWord, caseSensitive)

    fun addConsistencyGlossaryRule(
        bookId: String,
        original: String,
        replacement: String,
        wholeWord: Boolean,
        caseSensitive: Boolean
    ): Pair<String, GlossaryRuleRecord?>? =
        selectionActions.addConsistencyGlossaryRule(bookId, original, replacement, wholeWord, caseSensitive)

    fun undoConsistencyGlossaryRule(
        ruleId: String,
        previousRule: GlossaryRuleRecord?
    ) = selectionActions.undoConsistencyGlossaryRule(ruleId, previousRule)

    fun applyBookWideReplace(
        book: LocalBookRecord,
        matches: List<BookReplaceMatch>,
        query: String,
        replacement: String,
        caseSensitive: Boolean,
        wholeWord: Boolean,
        preserveCase: Boolean = false,
        allowEmptyReplacement: Boolean = false
    ): BatchReplaceUndoSnapshot? = selectionActions.applyBookWideReplace(
        book = book,
        matches = matches,
        query = query,
        replacement = replacement,
        caseSensitive = caseSensitive,
        wholeWord = wholeWord,
        preserveCase = preserveCase,
        allowEmptyReplacement = allowEmptyReplacement
    )

    fun undoLastBookWideReplace(snapshot: BatchReplaceUndoSnapshot) =
        selectionActions.undoLastBookWideReplace(snapshot)

    fun shareQuoteFromSelection() = selectionActions.shareQuoteFromSelection()

    fun shareTextFromSelection() = selectionActions.shareTextFromSelection()

    fun shareChapterFromSelection(chapterTitle: String) =
        selectionActions.shareChapterFromSelection(chapterTitle)

    fun jumpToFootnoteSource() = selectionActions.jumpToFootnoteSource()

    private data class StartupHydrationBundle(
        val crashText: String?,
        val crashedBookId: String?,
        val fontManifest: List<BundledFontFamily>,
        val prefs: AppReaderPrefs,
        val customFontsCss: String,
        val books: List<LocalBookRecord>,
        val bookmarks: List<BookmarkRecord>,
        val annotations: List<AnnotationRecord>,
        val glossary: List<GlossaryRuleRecord>,
        val preMigrationPhase: MigrationPhase,
        val paragraphEdits: List<ParagraphEditRecord>
    )

    private data class MigratedHydrationBundle(
        val prefs: AppReaderPrefs,
        val customFontsCss: String,
        val books: List<LocalBookRecord>,
        val bookmarks: List<BookmarkRecord>,
        val annotations: List<AnnotationRecord>,
        val glossary: List<GlossaryRuleRecord>,
        val paragraphEdits: List<ParagraphEditRecord>
    )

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
            StartupHydrationBundle(
                crashText = crashText,
                crashedBookId = crashedId,
                fontManifest = BundledFontCatalog.loadManifestFromAssets(context),
                prefs = loadedPrefs,
                customFontsCss = buildCustomFontsCss(loadedPrefs.customFonts),
                books = repository.loadBooks(),
                bookmarks = repository.loadBookmarks(),
                annotations = repository.loadAnnotations(),
                glossary = repository.loadGlossary(),
                preMigrationPhase = migrator.currentState().phase,
                paragraphEdits = repository.loadParagraphEdits()
            )
        }

        val crashText = initialBundle.crashText
        val crashedBookId = initialBundle.crashedBookId
        libraryState.fontManifest = initialBundle.fontManifest
        val hydratedPrefs = initialBundle.prefs
        uiRefs.cachedCustomFontsList = hydratedPrefs.customFonts
        uiRefs.cachedCustomFontsCss = initialBundle.customFontsCss
        settingsDraft.prefs = hydratedPrefs
        var resolvedBooks = initialBundle.books
        libraryState.books = resolvedBooks
        readerUiState.bookmarks = initialBundle.bookmarks
        readerUiState.annotations = initialBundle.annotations
        readerUiState.glossary = initialBundle.glossary
        val preMigPhase = initialBundle.preMigrationPhase
        readerUiState.paragraphEdits = initialBundle.paragraphEdits
        if (crashText != null) readerUiState.fatalErrorText = crashText

        if (preMigPhase != MigrationPhase.COMMITTED && preMigPhase != MigrationPhase.NO_LEGACY_DATA) {
            val migrationState = runCatching { migrator.runIfNeeded() }.getOrNull()
            if (migrationState?.phase == MigrationPhase.COMMITTED) {
                val migratedBundle = withContext(dispatchers.io) {
                    val migPrefs = repository.loadPrefs()
                    MigratedHydrationBundle(
                        prefs = migPrefs,
                        customFontsCss = buildCustomFontsCss(migPrefs.customFonts),
                        books = repository.loadBooks(),
                        bookmarks = repository.loadBookmarks(),
                        annotations = repository.loadAnnotations(),
                        glossary = repository.loadGlossary(),
                        paragraphEdits = repository.loadParagraphEdits()
                    )
                }
                val migPrefs = migratedBundle.prefs
                uiRefs.cachedCustomFontsList = migPrefs.customFonts
                uiRefs.cachedCustomFontsCss = migratedBundle.customFontsCss
                settingsDraft.prefs = migPrefs
                resolvedBooks = migratedBundle.books
                libraryState.books = resolvedBooks
                readerUiState.bookmarks = migratedBundle.bookmarks
                readerUiState.annotations = migratedBundle.annotations
                readerUiState.glossary = migratedBundle.glossary
                readerUiState.paragraphEdits = migratedBundle.paragraphEdits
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
