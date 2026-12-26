package app.bookflow.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import app.bookflow.core.book.BookReplaceEngine
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.epub.BookReplaceMatch
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubEditingMoatEngine
import app.bookflow.core.model.DurableAnchor
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.ParagraphEditRecord
import app.bookflow.reader.ui.ShareSheetMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

data class BatchReplaceUndoSnapshot(
    val addedIds: Set<String>,
    val previousRecords: List<ParagraphEditRecord>,
    val paragraphsChanged: Int,
    val occurrencesReplaced: Int,
    val deleted: Boolean = false
)

/**
 * Self-contained delegate owning in-chapter text selection actions, quick highlights/notes,
 * clipboard/lookup triggers, paragraph edits, quick glossary rules, book-wide replace application,
 * and footnote backlink jumps. Extracted from `ReaderSessionController`.
 */
internal class ReaderSelectionActionsDelegate(
    private val context: Context,
    private val scope: CoroutineScope,
    private val dispatchers: AppDispatchers,
    private val repository: LibraryRepository,
    private val settingsDraft: SettingsDraft,
    private val readerUiState: ReaderUiState,
    private val uiRefs: ReaderUiRefs,
    private val getActiveArchive: () -> EpubArchiveSession?,
    private val onReapplyDecorations: () -> Unit,
    private val onNavigateChapter: (Int, Boolean, String?) -> Unit
) {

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
        scope.launch(dispatchers.ioWrite) { repository.saveAnnotations(nextList) }
        readerUiState.selectedText = ""
        readerUiState.selectionBounds = null
        uiRefs.owner?.clearSelection()
        onReapplyDecorations()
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
        scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
        onReapplyDecorations()
        BookFlowApplication.recordBreadcrumb("glossary_quick_add", "whole=$wholeWord case=$caseSensitive")
        readerUiState.statusMessage = "Rule added: $orig → $repl"
    }

    /**
     * Adds or updates a book glossary rule for the Consistency Checker and returns
     * `(ruleId, previousRuleIfOverwritten)` so the caller can perform a lossless Undo (CON-7).
     */
    fun addConsistencyGlossaryRule(
        bookId: String,
        original: String,
        replacement: String,
        wholeWord: Boolean,
        caseSensitive: Boolean
    ): Pair<String, GlossaryRuleRecord?>? {
        val orig = original.trim()
        val repl = replacement.trim()
        if (orig.isEmpty() || repl.isEmpty() || orig == repl) return null
        val existing = readerUiState.glossary.firstOrNull {
            it.bookId == bookId &&
                it.originalTerm.equals(orig, ignoreCase = !caseSensitive) &&
                it.caseSensitive == caseSensitive
        }
        val now = System.currentTimeMillis()
        val ruleId = existing?.id ?: "gl-$now-${orig.hashCode().toUInt()}"
        val next = if (existing != null) {
            readerUiState.glossary.map { r ->
                if (r.id == existing.id) {
                    r.copy(replacementTerm = repl, wholeWord = wholeWord, enabled = true)
                } else r
            }
        } else {
            val rule = GlossaryRuleRecord(
                id = ruleId,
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
        scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
        onReapplyDecorations()
        BookFlowApplication.recordBreadcrumb("consistency_fix_add", "whole=$wholeWord case=$caseSensitive")
        readerUiState.statusMessage = "Fixed: $orig → $repl"
        return ruleId to existing
    }

    /**
     * Reverts a glossary rule created or overwritten by [addConsistencyGlossaryRule].
     */
    fun undoConsistencyGlossaryRule(
        ruleId: String,
        previousRule: GlossaryRuleRecord?
    ) {
        val next = if (previousRule != null) {
            val exists = readerUiState.glossary.any { it.id == ruleId }
            if (exists) {
                readerUiState.glossary.map { r -> if (r.id == ruleId) previousRule else r }
            } else {
                listOf(previousRule) + readerUiState.glossary
            }
        } else {
            readerUiState.glossary.filterNot { it.id == ruleId }
        }
        readerUiState.glossary = next
        scope.launch(dispatchers.ioWrite) { repository.saveGlossary(next) }
        onReapplyDecorations()
        BookFlowApplication.recordBreadcrumb("consistency_fix_undo", "restored=${previousRule != null}")
        readerUiState.statusMessage = "Fix undone"
    }

    fun applyBookWideReplace(
        book: LocalBookRecord,
        matches: List<BookReplaceMatch>,
        query: String,
        replacement: String,
        caseSensitive: Boolean,
        wholeWord: Boolean,
        preserveCase: Boolean = false,
        allowEmptyReplacement: Boolean = false
    ): BatchReplaceUndoSnapshot? {
        val needle = query.trim()
        if (matches.isEmpty() || needle.isEmpty()) return null
        if (replacement.isEmpty() && !allowEmptyReplacement) return null
        val now = System.currentTimeMillis()
        val updated = readerUiState.paragraphEdits.toMutableList()
        val addedIds = LinkedHashSet<String>()
        val previousRecords = ArrayList<ParagraphEditRecord>()
        val capturedPreviousIds = HashSet<String>()
        var appliedCount = 0
        var totalOccurrences = 0
        for ((idx, match) in matches.withIndex()) {
            val normOrig = match.originalParagraph.replace(WS_NBSP_REGEX, " ").trim()
            if (normOrig.isEmpty()) continue
            val exactPathIdx = if (match.elementPath != "root" && match.elementPath.isNotBlank()) {
                updated.indexOfFirst { rec ->
                    rec.bookId == book.id &&
                        rec.chapterIndex == match.chapterIndex &&
                        rec.elementPath == match.elementPath
                }
            } else {
                -1
            }
            val existingIdx = if (exactPathIdx >= 0) {
                exactPathIdx
            } else {
                updated.indexOfFirst { rec ->
                    rec.bookId == book.id &&
                        rec.chapterIndex == match.chapterIndex &&
                        (rec.elementPath == "root" || match.elementPath == "root") &&
                        rec.originalText.replace(WS_NBSP_REGEX, " ").trim() == normOrig
                }
            }
            val baseText = if (existingIdx >= 0) updated[existingIdx].editedText else match.originalParagraph
            val outcome = BookReplaceEngine.applyReplacement(
                text = baseText,
                query = needle,
                replacement = replacement,
                caseSensitive = caseSensitive,
                wholeWord = wholeWord,
                preserveCase = preserveCase
            )
            if (outcome.replacementCount == 0 || outcome.updatedText == baseText) continue
            if (existingIdx >= 0) {
                val existingRec = updated[existingIdx]
                if (existingRec.id !in addedIds && capturedPreviousIds.add(existingRec.id)) {
                    previousRecords.add(existingRec)
                }
                updated[existingIdx] = existingRec.copy(
                    editedText = outcome.updatedText,
                    enabled = true,
                    updatedAtMs = now
                )
            } else {
                val newId = "pe-$now-$idx-${match.chapterIndex}"
                addedIds.add(newId)
                updated.add(
                    0,
                    ParagraphEditRecord(
                        id = newId,
                        bookId = book.id,
                        chapterIndex = match.chapterIndex,
                        chapterHref = match.chapterHref,
                        chapterTitle = match.chapterTitle,
                        elementPath = match.elementPath,
                        originalText = match.originalParagraph,
                        editedText = outcome.updatedText,
                        enabled = true,
                        updatedAtMs = now
                    )
                )
            }
            appliedCount++
            totalOccurrences += outcome.replacementCount
        }
        if (appliedCount == 0) {
            readerUiState.statusMessage = "No selected paragraphs changed"
            return null
        }
        readerUiState.paragraphEdits = updated
        scope.launch(dispatchers.ioWrite) { repository.saveParagraphEdits(updated) }
        onReapplyDecorations()
        val isDelete = replacement.isEmpty() && allowEmptyReplacement
        BookFlowApplication.recordBreadcrumb("book_replace_apply", "paras=$appliedCount,occ=$totalOccurrences,del=$isDelete")
        readerUiState.statusMessage = BookReplaceEngine.formatApplySummary(appliedCount, totalOccurrences, isDelete)
        return BatchReplaceUndoSnapshot(
            addedIds = addedIds,
            previousRecords = previousRecords,
            paragraphsChanged = appliedCount,
            occurrencesReplaced = totalOccurrences,
            deleted = isDelete
        )
    }

    fun undoLastBookWideReplace(snapshot: BatchReplaceUndoSnapshot) {
        val prevById = snapshot.previousRecords.associateBy { it.id }
        val next = readerUiState.paragraphEdits
            .filterNot { it.id in snapshot.addedIds }
            .map { rec -> prevById[rec.id] ?: rec }
            .toMutableList()
        val presentIds = next.map { it.id }.toSet()
        for (prev in snapshot.previousRecords) {
            if (prev.id !in presentIds) next.add(0, prev)
        }
        readerUiState.paragraphEdits = next
        scope.launch(dispatchers.ioWrite) { repository.saveParagraphEdits(next) }
        onReapplyDecorations()
        BookFlowApplication.recordBreadcrumb("book_replace_undo", "paras=${snapshot.paragraphsChanged}")
        readerUiState.statusMessage = "Undid ${snapshot.paragraphsChanged} paragraph edit${if (snapshot.paragraphsChanged == 1) "" else "s"}"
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
                onNavigateChapter(spineMatch.index, false, frag)
            }
        } else if (frag != null) {
            uiRefs.owner?.goToAnchor(
                DurableAnchor(elementPath = "root", elementId = frag),
                fragment = frag
            )
        }
    }
}
