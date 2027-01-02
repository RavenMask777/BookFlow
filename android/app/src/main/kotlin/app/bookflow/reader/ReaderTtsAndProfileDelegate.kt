package app.bookflow.reader

import android.content.Context
import app.bookflow.core.book.BlockOverride
import app.bookflow.core.book.TermRule
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.model.BookProfile
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BookProfileStore
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.ui.BookProfileUiState
import app.bookflow.reader.ui.ReaderTtsActions
import app.bookflow.reader.ui.ReaderTtsUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Self-contained delegate owning strictly offline in-process TTS playback state
 * and per-book typography profile persistence (`BookProfileStore`).
 * Extracted from `ReaderSessionController` as the first incremental modular split.
 */
internal class ReaderTtsAndProfileDelegate(
    context: Context,
    filesDir: File,
    private val scope: CoroutineScope,
    private val dispatchers: AppDispatchers,
    private val settingsDraft: SettingsDraft,
    private val readerUiState: ReaderUiState,
    private val uiRefs: ReaderUiRefs,
    private val getActiveArchive: () -> EpubArchiveSession?,
    private val onNavigateChapter: (Int) -> Unit,
    private val onApplyPrefs: (AppReaderPrefs, Boolean, Long) -> Unit,
    private val onPersistPrefs: (AppReaderPrefs, Long) -> Unit
) {
    private val bookProfileStore = BookProfileStore(filesDir)
    private var activeBookProfileKey: String? = null
    private var globalPrefsSnapshot: AppReaderPrefs? = null
    private var ttsAwaitingChapterAdvance: Boolean = false
    private var ttsChapterIdx: Int = -1
    private var profilePersistJob: Job? = null

    val ttsController: OfflineTtsController = OfflineTtsController(
        context = context,
        onStatusMessage = { msg -> readerUiState.statusMessage = msg },
        onChapterFinished = {
            val finishedChapterIdx = if (ttsChapterIdx >= 0) ttsChapterIdx else readerUiState.currentChapterIdx
            val archive = getActiveArchive()
            if (archive == null) {
                stopTts()
                return@OfflineTtsController
            }
            val nextStartIdx = finishedChapterIdx + 1
            if (nextStartIdx >= readerUiState.chapterCount) {
                stopTts()
                readerUiState.statusMessage = "Reached end of book"
                return@OfflineTtsController
            }
            val userStillOnFinishedChapter = readerUiState.currentChapterIdx == finishedChapterIdx
            advanceToNextReadableChapter(
                archive = archive,
                startIdx = nextStartIdx,
                followInUi = userStillOnFinishedChapter
            )
        },
        onSpeechHighlight = { update ->
            if (update == null) {
                readerUiState.ttsLineTopRatio = null
                readerUiState.ttsLineBottomRatio = null
                uiRefs.owner?.clearTtsHighlight()
            } else if (ttsChapterIdx == readerUiState.currentChapterIdx) {
                uiRefs.owner?.updateTtsHighlight(
                    elementId = update.elementId,
                    elementPath = update.structuralPath,
                    text = update.text,
                    wordStart = update.wordStart,
                    wordEnd = update.wordEnd,
                    followScroll = true,
                    chunkOffsetHint = update.chunkOffsetHint,
                    isSubChunk = update.isSubChunk
                )
            }
        }
    )

    fun isTtsSpeaking(): Boolean = ttsController.isActive && !ttsController.isPaused

    fun isTtsOnCurrentChapter(): Boolean =
        ttsController.isActive && ttsChapterIdx == readerUiState.currentChapterIdx

    fun clearHighlightOverlayOnly() {
        readerUiState.ttsLineTopRatio = null
        readerUiState.ttsLineBottomRatio = null
        uiRefs.owner?.clearTtsHighlight()
    }

    fun stopTts() {
        ttsAwaitingChapterAdvance = false
        ttsChapterIdx = -1
        readerUiState.ttsLineTopRatio = null
        readerUiState.ttsLineBottomRatio = null
        ttsController.stop()
    }

    fun releaseTts() {
        ttsAwaitingChapterAdvance = false
        ttsChapterIdx = -1
        readerUiState.ttsLineTopRatio = null
        readerUiState.ttsLineBottomRatio = null
        ttsController.release()
    }

    fun startOrToggleTts() {
        if (ttsController.isActive) {
            stopTts()
            return
        }
        val archive = getActiveArchive() ?: return
        val startIdx = readerUiState.currentChapterIdx
        val defaultLang = archive.manifest.language
        ttsController.applySavedSpeechSettings(
            savedRate = settingsDraft.prefs.ttsRate,
            savedPitch = settingsDraft.prefs.ttsPitch
        )
        val anchor = readerUiState.lastAnchor
        val fallbackProgress = if (readerUiState.totalPages > 1) {
            readerUiState.currentPage.toDouble() / (readerUiState.totalPages - 1)
        } else {
            0.0
        }
        val (chapterHref, paraOverrides, termRules) = snapshotPipelineInputsForChapter(archive, startIdx)
        scope.launch {
            val spoken = withContext(dispatchers.io) {
                OfflineTtsQueue.extractChapterForSpeech(
                    xhtml = archive.readSpineItemText(startIdx),
                    chapterHref = chapterHref,
                    defaultLanguage = defaultLang,
                    paragraphOverrides = paraOverrides,
                    termRules = termRules,
                    anchorElementId = anchor?.elementId,
                    anchorElementPath = anchor?.elementPath,
                    anchorQuoteExact = anchor?.quoteExact,
                    anchorChapterProgress = anchor?.chapterProgress ?: fallbackProgress
                )
            }
            if (spoken.paragraphs.isNotEmpty()) {
                ttsChapterIdx = startIdx
                ttsController.startWithParagraphs(
                    newParagraphs = spoken.paragraphs,
                    startIndex = spoken.startIndex,
                    languageTag = spoken.languageTag,
                    newUtteranceMeta = spoken.utteranceMeta
                )
            } else {
                // Skip empty cover/title/illustration chapters and start on the next readable one.
                advanceToNextReadableChapter(
                    archive = archive,
                    startIdx = startIdx + 1,
                    followInUi = true,
                    startingNewSession = true
                )
            }
        }
    }

    private fun advanceToNextReadableChapter(
        archive: EpubArchiveSession,
        startIdx: Int,
        followInUi: Boolean,
        startingNewSession: Boolean = false
    ) {
        val totalChapters = archive.manifest.spine.size
        val defaultLang = archive.manifest.language
        val inputsByChapter = (startIdx until totalChapters).map { idx ->
            idx to snapshotPipelineInputsForChapter(archive, idx)
        }
        scope.launch {
            val found = withContext(dispatchers.io) {
                var match: Pair<Int, OfflineTtsQueue.SpokenChapterResult>? = null
                for ((idx, triple) in inputsByChapter) {
                    val (href, paraOverrides, termRules) = triple
                    val spoken = OfflineTtsQueue.extractChapterForSpeech(
                        xhtml = archive.readSpineItemText(idx),
                        chapterHref = href,
                        defaultLanguage = defaultLang,
                        paragraphOverrides = paraOverrides,
                        termRules = termRules
                    )
                    if (spoken.paragraphs.isNotEmpty()) {
                        match = idx to spoken
                        break
                    }
                }
                match
            }
            if (found == null) {
                stopTts()
                readerUiState.statusMessage = if (startingNewSession) {
                    "No readable text found in remaining chapters"
                } else {
                    "Reached end of book"
                }
                return@launch
            }
            val (nextIdx, spoken) = found
            ttsChapterIdx = nextIdx
            if (startingNewSession) {
                ttsController.startWithParagraphs(
                    newParagraphs = spoken.paragraphs,
                    startIndex = 0,
                    languageTag = spoken.languageTag,
                    newUtteranceMeta = spoken.utteranceMeta
                )
            } else {
                ttsController.replaceChapterParagraphsAndContinue(
                    newParagraphs = spoken.paragraphs,
                    languageTag = spoken.languageTag,
                    newUtteranceMeta = spoken.utteranceMeta
                )
            }
            if (followInUi && readerUiState.currentChapterIdx != nextIdx) {
                ttsAwaitingChapterAdvance = false
                onNavigateChapter(nextIdx)
            }
        }
    }

    fun continueTtsIfAwaitingChapter() {
        if (!ttsAwaitingChapterAdvance || !ttsController.isActive) return
        ttsAwaitingChapterAdvance = false
        val archive = getActiveArchive() ?: return
        val chIdx = if (ttsChapterIdx >= 0) ttsChapterIdx else readerUiState.currentChapterIdx
        advanceToNextReadableChapter(archive = archive, startIdx = chIdx, followInUi = false)
    }

    private fun snapshotPipelineInputsForChapter(
        archive: EpubArchiveSession,
        chapterIdx: Int
    ): Triple<String, List<BlockOverride>, List<TermRule>> {
        val bookId = readerUiState.activeBook?.id
        val chapterHref = archive.manifest.spine.getOrNull(chapterIdx)?.href.orEmpty()
        val paraOverrides = if (bookId != null) {
            readerUiState.paragraphEdits
                .filter { it.enabled && it.bookId == bookId && it.chapterIndex == chapterIdx }
                .map { rec ->
                    BlockOverride(
                        elementPath = rec.elementPath,
                        originalText = rec.originalText,
                        editedText = rec.editedText,
                        enabled = rec.enabled
                    )
                }
        } else {
            emptyList()
        }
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
        return Triple(chapterHref, paraOverrides, termRules)
    }

    fun buildTtsUiState(): ReaderTtsUiState {
        val onActiveChapter = isTtsOnCurrentChapter()
        return ReaderTtsUiState(
            isActive = ttsController.isActive,
            isPaused = ttsController.isPaused,
            currentParagraphIndex = ttsController.currentParagraphIndex,
            totalParagraphs = ttsController.totalParagraphs,
            previewText = ttsController.currentPreviewText,
            voiceLabel = ttsController.voiceLabel,
            rate = if (ttsController.isActive) ttsController.rate else OfflineTtsQueue.clampRate(settingsDraft.prefs.ttsRate),
            pitch = if (ttsController.isActive) ttsController.pitch else OfflineTtsQueue.clampPitch(settingsDraft.prefs.ttsPitch),
            sleepTimerMinutes = ttsController.sleepTimer.minutes,
            activeLineTopRatio = if (onActiveChapter) readerUiState.ttsLineTopRatio else null,
            activeLineBottomRatio = if (onActiveChapter) readerUiState.ttsLineBottomRatio else null
        )
    }

    fun buildTtsActions(): ReaderTtsActions = ReaderTtsActions(
        onStartOrToggle = { startOrToggleTts() },
        onTogglePauseResume = { ttsController.togglePauseResume() },
        onStop = { stopTts() },
        onPrevParagraph = { ttsController.prevParagraph() },
        onNextParagraph = { ttsController.nextParagraph() },
        onSetRate = { nextRate ->
            val clamped = OfflineTtsQueue.clampRate(nextRate)
            ttsController.updateRate(clamped)
            onPersistPrefs(settingsDraft.prefs.copy(ttsRate = clamped), 150L)
        },
        onSetPitch = { nextPitch ->
            val clamped = OfflineTtsQueue.clampPitch(nextPitch)
            ttsController.updatePitch(clamped)
            onPersistPrefs(settingsDraft.prefs.copy(ttsPitch = clamped), 150L)
        },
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

    suspend fun applyProfileForOpenedBook(record: LocalBookRecord) {
        val profileKey = BookProfile.normalizeKey(record.fileSha256)
        val loadedProfile = withContext(dispatchers.io) { bookProfileStore.get(profileKey) }
        if (loadedProfile != null && loadedProfile.hasAnyOverride()) {
            if (globalPrefsSnapshot == null) globalPrefsSnapshot = settingsDraft.prefs
            activeBookProfileKey = profileKey
            readerUiState.perBookProfileActive = true
            settingsDraft.prefs = applyBookProfileToPrefs(globalPrefsSnapshot ?: settingsDraft.prefs, loadedProfile)
        } else {
            restoreGlobalPrefsOnClose()
        }
    }

    fun restoreGlobalPrefsOnClose() {
        globalPrefsSnapshot?.let { settingsDraft.prefs = it }
        globalPrefsSnapshot = null
        activeBookProfileKey = null
        readerUiState.perBookProfileActive = false
    }

    /**
     * When a per-book profile is active, saves typography overrides into `BookProfileStore` and
     * returns the updated global preferences snapshot (keeping global typography untouched) so
     * non-typography settings like themes, status bar, and gestures are never silently dropped.
     */
    fun persistProfileIfActive(next: AppReaderPrefs, debounceMs: Long): AppReaderPrefs? {
        val profileKey = activeBookProfileKey ?: return null
        val activeBook = readerUiState.activeBook ?: return null
        if (!readerUiState.perBookProfileActive) return null
        val baseGlobal = globalPrefsSnapshot ?: next
        val mergedGlobal = next.copy(
            fontId = baseGlobal.fontId,
            fontSizePx = baseGlobal.fontSizePx,
            fontWeight = baseGlobal.fontWeight,
            lineHeight = baseGlobal.lineHeight,
            paragraphSpacingEm = baseGlobal.paragraphSpacingEm,
            letterSpacingEm = baseGlobal.letterSpacingEm,
            wordSpacingEm = baseGlobal.wordSpacingEm,
            marginLeftPx = baseGlobal.marginLeftPx,
            marginRightPx = baseGlobal.marginRightPx,
            marginTopPx = baseGlobal.marginTopPx,
            marginBottomPx = baseGlobal.marginBottomPx,
            condensePercent = baseGlobal.condensePercent,
            panelScalePercent = baseGlobal.panelScalePercent,
            dropCapMode = baseGlobal.dropCapMode,
            hangingPunctuation = baseGlobal.hangingPunctuation,
            fontLigatures = baseGlobal.fontLigatures,
            paginationMode = baseGlobal.paginationMode
        )
        globalPrefsSnapshot = mergedGlobal
        val profileSnapshot = snapshotProfileFromPrefs(profileKey, activeBook.title, next)
        profilePersistJob?.cancel()
        if (debounceMs <= 0L) {
            scope.launch(dispatchers.ioWrite) { bookProfileStore.upsert(profileSnapshot) }
        } else {
            profilePersistJob = scope.launch {
                delay(debounceMs)
                withContext(dispatchers.ioWrite) { bookProfileStore.upsert(profileSnapshot) }
            }
        }
        return mergedGlobal
    }

    private fun togglePerBookProfile(book: LocalBookRecord, enable: Boolean) {
        val key = BookProfile.normalizeKey(book.fileSha256)
        if (key.isEmpty()) return
        if (enable) {
            if (globalPrefsSnapshot == null) globalPrefsSnapshot = settingsDraft.prefs
            activeBookProfileKey = key
            readerUiState.perBookProfileActive = true
            val profile = snapshotProfileFromPrefs(key, book.title, settingsDraft.prefs)
            scope.launch(dispatchers.ioWrite) { bookProfileStore.upsert(profile) }
            readerUiState.statusMessage = "Custom profile enabled for this book"
        } else {
            val restored = globalPrefsSnapshot ?: settingsDraft.prefs
            restoreGlobalPrefsOnClose()
            scope.launch(dispatchers.ioWrite) { bookProfileStore.remove(key) }
            onApplyPrefs(restored, true, 0L)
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
            panelScalePercent = profile.resolvePanelScalePercent(base.panelScalePercent),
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
        panelScalePercent = p.panelScalePercent,
        dropCapMode = p.dropCapMode,
        hangingPunctuation = p.hangingPunctuation,
        fontLigatures = p.fontLigatures,
        paginationMode = p.paginationMode.wireName,
        updatedAtMs = System.currentTimeMillis()
    )
}
