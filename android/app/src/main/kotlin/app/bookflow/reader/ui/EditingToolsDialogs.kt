package app.bookflow.reader.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.textservice.SentenceSuggestionsInfo
import android.view.textservice.SpellCheckerSession
import android.view.textservice.SuggestionsInfo
import android.view.textservice.TextInfo
import android.view.textservice.TextServicesManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bookflow.core.book.BlockOverride
import app.bookflow.core.book.BookPipeline
import app.bookflow.core.book.BookReplaceEngine
import app.bookflow.core.book.BookSearchEngine
import app.bookflow.core.book.TermRule
import app.bookflow.core.epub.BookHealthIssue
import app.bookflow.core.epub.BookHealthReport
import app.bookflow.core.epub.BookReplaceMatch
import app.bookflow.core.epub.ConsistencyConfidence
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubEditingMoatEngine
import app.bookflow.core.epub.EpubExportChangeReport
import app.bookflow.core.epub.EpubStructuralValidator
import app.bookflow.core.epub.HealthIssueSeverity
import app.bookflow.core.epub.ProperNameCluster
import app.bookflow.reader.BatchReplaceUndoSnapshot
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.ParagraphEditRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.coroutineContext

/**
 * Pre-export receipt listing every chapter modified by active glossary rules and paragraph edits
 * before opening the SAF Save dialog.
 */
@Composable
fun ExportChangeReportDialog(
    report: EpubExportChangeReport,
    palette: ResolvedUiPalette,
    onConfirmExport: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Export Change Report", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Surface(
                    color = palette.primarySoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.primaryBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = report.formatHeadline(),
                        color = palette.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                if (report.chapters.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(report.chapters, key = { it.archivePath }) { ch ->
                            Surface(
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = ch.title,
                                        color = palette.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    val stats = buildList {
                                        if (ch.termReplacements > 0) add("${ch.termReplacements} terms")
                                        if (ch.paragraphRewrites > 0) add("${ch.paragraphRewrites} para")
                                    }.joinToString(" · ")
                                    Text(stats, color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "Creates a new EPUB copy. Your original file remains untouched.",
                    color = palette.textMuted,
                    fontSize = 10.5.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = palette.textMuted, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onConfirmExport,
                        enabled = report.modifiedChapterCount > 0,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save EPUB Copy", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Shown when long-pressing any glossary-replaced term or edited paragraph in the reader.
 */
@Composable
fun EditProvenanceDialog(
    isGlossary: Boolean,
    title: String,
    scopeLabel: String,
    originalText: String,
    currentText: String,
    palette: ResolvedUiPalette,
    onEdit: (() -> Unit)?,
    onDisable: (() -> Unit)?,
    onOpenAllEdits: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isGlossary) "Glossary Rule Provenance" else "Paragraph Edit Provenance",
                    color = palette.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(title, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (scopeLabel.isNotBlank()) {
                    Text(scopeLabel, color = palette.textMuted, fontSize = 11.sp)
                }
                Surface(
                    color = palette.surfaceCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Original: $originalText", color = palette.textMuted, fontSize = 11.5.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        HorizontalDivider(color = palette.border)
                        Text("Shown: $currentText", color = palette.text, fontSize = 12.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (onEdit != null) {
                    Button(
                        onClick = onEdit,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isGlossary) "Edit Rule" else "Edit Paragraph", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (onDisable != null) {
                    OutlinedButton(
                        onClick = onDisable,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isGlossary) "Disable Rule" else "Revert to Original", color = Color(0xFFF87171), fontSize = 12.sp)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenAllEdits,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("All Edits", color = palette.text, fontSize = 11.5.sp)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close", color = palette.textMuted, fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}

/**
 * Three-tab Editing Studio modal: Consistency Checker, Book-Wide Find & Replace, and Book Health Report.
 */

@Composable
fun BookToolsModal(
    archive: EpubArchiveSession,
    bookId: String,
    glossaryRules: List<GlossaryRuleRecord>,
    paragraphEdits: List<ParagraphEditRecord>,
    initialTab: Int,
    palette: ResolvedUiPalette,
    dismissedConsistencyPairs: Set<String> = emptySet(),
    onDismissConsistencyPair: (pairKey: String) -> Unit = {},
    onResetDismissedConsistencyPairs: () -> Unit = {},
    onApplyConsistencyFix: (original: String, replacement: String, wholeWord: Boolean, caseSensitive: Boolean) -> Pair<String, GlossaryRuleRecord?>? = { orig, repl, w, c -> null },
    onUndoConsistencyFix: (ruleId: String, previousRule: GlossaryRuleRecord?) -> Unit = { _, _ -> },
    onAddGlossaryRule: (original: String, replacement: String, wholeWord: Boolean, caseSensitive: Boolean) -> Unit,
    onApplySelectedReplaces: (matches: List<BookReplaceMatch>, query: String, replacement: String, caseSensitive: Boolean, wholeWord: Boolean) -> Unit,
    onApplySelectedReplacesWithUndo: ((matches: List<BookReplaceMatch>, query: String, replacement: String, caseSensitive: Boolean, wholeWord: Boolean, preserveCase: Boolean, allowDelete: Boolean) -> BatchReplaceUndoSnapshot?)? = null,
    onUndoLastBookWideReplace: (BatchReplaceUndoSnapshot) -> Unit = {},
    onJumpToChapter: (Int) -> Unit,
    onOpenImagePath: (String) -> Unit,
    onDismiss: () -> Unit,
    epubFile: File? = null
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val scope = rememberCoroutineScope()

    val activeTermRules = remember(bookId, glossaryRules) {
        glossaryRules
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
    }
    val activeParaEdits = remember(bookId, paragraphEdits) {
        paragraphEdits.filter { it.enabled && it.bookId == bookId }
    }
    val existingReplacedTerms = remember(bookId, glossaryRules) {
        glossaryRules
            .filter { it.enabled && (it.bookId == null || it.bookId == bookId) }
            .map { it.originalTerm }
            .toSet()
    }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Book Editing Tools", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Offline consistency, find & replace, and EPUB health", color = palette.textMuted, fontSize = 10.5.sp)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Consistency", 1 to "Find & Replace", 2 to "Health").forEach { (idx, label) ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            color = if (selected) palette.primarySoft else palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) palette.primary else palette.textMuted,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (activeTab) {
                        0 -> {
                            val scanTotal = archive.manifest.spine.size
                            var consistencyClusters by remember(archive, bookId, existingReplacedTerms, dismissedConsistencyPairs, activeParaEdits) {
                                mutableStateOf<List<ProperNameCluster>?>(null)
                            }
                            var scanDone by remember(archive, bookId, existingReplacedTerms, dismissedConsistencyPairs, activeParaEdits) {
                                mutableIntStateOf(0)
                            }
                            var scanError by remember(archive, bookId, existingReplacedTerms, dismissedConsistencyPairs, activeParaEdits) {
                                mutableStateOf<String?>(null)
                            }

                            LaunchedEffect(archive, bookId, existingReplacedTerms, dismissedConsistencyPairs, activeParaEdits) {
                                consistencyClusters = null
                                scanDone = 0
                                scanError = null
                                val spine = archive.manifest.spine
                                val editsByChapter = activeParaEdits.groupBy { it.chapterIndex }
                                val result = try {
                                    withContext(Dispatchers.Default) {
                                        val scanContext = coroutineContext
                                        var lastPosted = 0
                                        EpubEditingMoatEngine.findProperNameClustersStreaming(
                                            chapterCount = spine.size,
                                            chapterIndexAt = { pos -> spine[pos].index },
                                            chapterTitleAt = { pos -> spine[pos].title.ifBlank { "Chapter ${spine[pos].index + 1}" } },
                                            readChapterPlainText = { pos ->
                                                val item = spine[pos]
                                                val raw = archive.readSpineItemText(item.index)
                                                var text = EpubEditingMoatEngine.extractPlainTextFromXhtml(raw)
                                                val chEdits = editsByChapter[item.index]
                                                if (!chEdits.isNullOrEmpty()) {
                                                    for (edit in chEdits) {
                                                        if (edit.originalText.isNotEmpty() && text.contains(edit.originalText)) {
                                                            text = text.replace(edit.originalText, edit.editedText)
                                                        }
                                                    }
                                                }
                                                text
                                            },
                                            existingReplacedTerms = existingReplacedTerms,
                                            dismissedPairs = dismissedConsistencyPairs,
                                            checkCancelled = { scanContext.ensureActive() },
                                            onProgress = { done, total ->
                                                if (done == total || done - lastPosted >= 16) {
                                                    lastPosted = done
                                                    mainHandler.post { scanDone = done }
                                                }
                                            }
                                        )
                                    }
                                } catch (_: OutOfMemoryError) {
                                    scanError = "Not enough free memory to finish scanning this book."
                                    null
                                }
                                if (result != null) {
                                    scanDone = scanTotal
                                    consistencyClusters = result
                                }
                            }

                            ConsistencyCheckerTab(
                                allClusters = consistencyClusters,
                                chapterCount = scanTotal,
                                scanDone = scanDone,
                                scanError = scanError,
                                dismissedPairs = dismissedConsistencyPairs,
                                palette = palette,
                                onCancelScan = onDismiss,
                                onDismissPair = onDismissConsistencyPair,
                                onResetDismissedPairs = onResetDismissedConsistencyPairs,
                                onApplyFix = { from, to ->
                                    val result = onApplyConsistencyFix(from, to, true, true)
                                    if (result == null) {
                                        onAddGlossaryRule(from, to, true, true)
                                    }
                                    result
                                },
                                onUndoFix = onUndoConsistencyFix,
                                onJumpToChapter = { idx ->
                                    onDismiss()
                                    onJumpToChapter(idx)
                                }
                            )
                        }
                        1 -> BookWideFindReplaceTab(
                            archive = archive,
                            activeTermRules = activeTermRules,
                            activeParaEdits = activeParaEdits,
                            palette = palette,
                            onApplySelected = { matches, q, repl, cs, ww, preserveCase, allowDelete ->
                                if (onApplySelectedReplacesWithUndo != null) {
                                    onApplySelectedReplacesWithUndo(matches, q, repl, cs, ww, preserveCase, allowDelete)
                                } else {
                                    onApplySelectedReplaces(matches, q, repl, cs, ww)
                                    null
                                }
                            },
                            onUndoLastBatch = onUndoLastBookWideReplace,
                            onJumpToChapter = { idx ->
                                onDismiss()
                                onJumpToChapter(idx)
                            }
                        )
                        else -> {
                            var healthReport by remember(archive, epubFile) { mutableStateOf<BookHealthReport?>(null) }
                            LaunchedEffect(archive, epubFile) {
                                healthReport = null
                                healthReport = withContext(Dispatchers.IO) {
                                    val scanContext = coroutineContext
                                    val structural = if (epubFile != null && epubFile.isFile) {
                                        EpubStructuralValidator.validate(
                                            epubFile = epubFile,
                                            checkCancelled = { scanContext.ensureActive() }
                                        )
                                    } else {
                                        null
                                    }
                                    EpubEditingMoatEngine.analyzeBookHealth(
                                        manifest = archive.manifest,
                                        entrySizes = archive.listArchiveEntrySizes(),
                                        readTextEntry = { path -> archive.readEntryBytes(path)?.toString(Charsets.UTF_8) },
                                        structuralReport = structural,
                                        checkCancelled = { scanContext.ensureActive() }
                                    )
                                }
                            }
                            BookHealthReportTab(
                                report = healthReport,
                                palette = palette,
                                onCancel = onDismiss,
                                onJumpToIssue = { issue ->
                                    val imgPath = issue.targetImagePath
                                    val chIdx = issue.targetChapterIndex
                                    when {
                                        imgPath != null -> {
                                            onDismiss()
                                            onOpenImagePath(imgPath)
                                        }
                                        chIdx != null -> {
                                            onDismiss()
                                            onJumpToChapter(chIdx)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    // Keep coroutine scope referenced cleanly if expanded
    @Suppress("UNUSED_EXPRESSION")
    scope
}

@Composable
private fun ConsistencyCheckerTab(
    allClusters: List<ProperNameCluster>?,
    chapterCount: Int,
    scanDone: Int,
    scanError: String?,
    dismissedPairs: Set<String>,
    palette: ResolvedUiPalette,
    onCancelScan: () -> Unit,
    onDismissPair: (pairKey: String) -> Unit,
    onResetDismissedPairs: () -> Unit,
    onApplyFix: (from: String, to: String) -> Pair<String, GlossaryRuleRecord?>?,
    onUndoFix: (ruleId: String, previousRule: GlossaryRuleRecord?) -> Unit,
    onJumpToChapter: (Int) -> Unit
) {
    var showPossible by remember { mutableStateOf(false) }
    var pendingFix by remember { mutableStateOf<ConsistencyFixDraft?>(null) }
    var lastFix by remember { mutableStateOf<LastConsistencyFix?>(null) }

    val resolvedClusters = allClusters ?: emptyList()
    val likelyCount = remember(resolvedClusters) {
        resolvedClusters.sumOf { c -> c.variants.count { it.confidence == ConsistencyConfidence.LIKELY } }
    }
    val possibleCount = remember(resolvedClusters) {
        resolvedClusters.sumOf { c -> c.variants.count { it.confidence == ConsistencyConfidence.POSSIBLE } }
    }
    val visibleClusters = remember(resolvedClusters, showPossible) {
        if (showPossible) {
            resolvedClusters
        } else {
            resolvedClusters.mapNotNull { cluster ->
                val likelyVars = cluster.variants.filter { it.confidence == ConsistencyConfidence.LIKELY }
                if (likelyVars.isEmpty()) null else cluster.copy(variants = likelyVars)
            }
        }
    }

    pendingFix?.let { draft ->
        ConsistencyFixPreviewDialog(
            draft = draft,
            palette = palette,
            onCancel = { pendingFix = null },
            onApply = { fromTerm, toTerm ->
                pendingFix = null
                val applied = onApplyFix(fromTerm, toTerm)
                if (applied != null) {
                    lastFix = LastConsistencyFix(
                        fromTerm = fromTerm,
                        toTerm = toTerm,
                        ruleId = applied.first,
                        previousRule = applied.second
                    )
                }
            }
        )
    }

    if (scanError != null) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(scanError, color = Color(0xFFF87171), fontSize = 12.sp)
            OutlinedButton(
                onClick = onCancelScan,
                shape = RoundedCornerShape(palette.buttonRadius),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Text("Close", color = palette.text, fontSize = 11.5.sp)
            }
        }
        return
    }

    if (allClusters == null) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (chapterCount > 0) {
                        "Scanning chapters… ($scanDone / $chapterCount)"
                    } else {
                        "Scanning chapters for near-duplicate names…"
                    },
                    color = palette.textMuted,
                    fontSize = 12.sp
                )
                Text(
                    text = "Cancel",
                    color = palette.primary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onCancelScan() }
                )
            }
            if (chapterCount > 0) {
                LinearProgressIndicator(
                    progress = { (scanDone.toFloat() / chapterCount.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = palette.primary,
                    trackColor = palette.border
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = palette.primary,
                    trackColor = palette.border
                )
            }
        }
        return
    }

    lastFix?.let { recent ->
        Surface(
            color = palette.primarySoft,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.primaryBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Fixed \"${recent.fromTerm}\" → \"${recent.toTerm}\"",
                    color = palette.text,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Undo",
                    color = palette.primary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        onUndoFix(recent.ruleId, recent.previousRule)
                        lastFix = null
                    }
                )
            }
        }
    }

    // Filter header: Likely shown by default; Possible behind toggle chip (CON-5)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$likelyCount Likely" + if (possibleCount > 0) " · $possibleCount Possible" else "",
            color = palette.textMuted,
            fontSize = 11.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (dismissedPairs.isNotEmpty()) {
                Text(
                    text = "Reset ${dismissedPairs.size} dismissed",
                    color = palette.textMuted,
                    fontSize = 10.5.sp,
                    modifier = Modifier.clickable { onResetDismissedPairs() }
                )
            }
            if (possibleCount > 0) {
                Surface(
                    onClick = { showPossible = !showPossible },
                    color = if (showPossible) palette.primarySoft else palette.surfaceCard,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, if (showPossible) palette.primaryBorder else palette.border)
                ) {
                    Text(
                        text = if (showPossible) "Hide Possible" else "Show Possible ($possibleCount)",
                        color = if (showPossible) palette.primary else palette.textMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (visibleClusters.isEmpty()) {
        val emptyMsg = when {
            resolvedClusters.isEmpty() -> "No likely name typos found across $chapterCount chapters."
            !showPossible && possibleCount > 0 -> "No Likely typos found. $possibleCount Possible pair${if (possibleCount == 1) "" else "s"} hidden."
            else -> "No matching pairs found."
        }
        Text(
            text = emptyMsg,
            color = palette.textMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp)
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(visibleClusters, key = { it.canonicalTerm }) { cluster ->
            Surface(
                color = palette.surfaceCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${cluster.canonicalTerm} (${cluster.canonicalCount}×)",
                            color = palette.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val isLikely = cluster.confidence == ConsistencyConfidence.LIKELY
                        Surface(
                            color = if (isLikely) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (isLikely) palette.primaryBorder else palette.border)
                        ) {
                            Text(
                                text = cluster.confidence.label,
                                color = if (isLikely) palette.primary else palette.textMuted,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    cluster.variants.forEach { variant ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onJumpToChapter(variant.sampleChapterIndex) }
                                ) {
                                    Text(
                                        text = "${variant.term} (${variant.count}×) → ${cluster.canonicalTerm}",
                                        color = palette.text,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val meta = buildString {
                                        if (variant.reason.isNotBlank()) append(variant.reason).append(" · ")
                                        append(variant.sampleChapterTitle)
                                    }
                                    Text(
                                        text = meta,
                                        color = palette.textMuted,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val pairKey = EpubEditingMoatEngine.normalizeConsistencyPairKey(
                                                cluster.canonicalTerm,
                                                variant.term
                                            )
                                            onDismissPair(pairKey)
                                        },
                                        shape = RoundedCornerShape(7.dp),
                                        border = BorderStroke(1.dp, palette.border),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Not the same", color = palette.textMuted, fontSize = 10.sp)
                                    }
                                    Button(
                                        onClick = {
                                            pendingFix = ConsistencyFixDraft(
                                                fromTerm = variant.term,
                                                fromCount = variant.count,
                                                fromChapterTitle = variant.sampleChapterTitle,
                                                fromSampleSentence = variant.sampleSentence,
                                                toTerm = cluster.canonicalTerm,
                                                toCount = cluster.canonicalCount,
                                                toChapterTitle = cluster.canonicalSampleChapterTitle,
                                                toSampleSentence = cluster.canonicalSampleSentence,
                                                confidence = variant.confidence,
                                                reason = variant.reason.ifBlank { variant.confidence.label }
                                            )
                                        },
                                        shape = RoundedCornerShape(7.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.primary,
                                            contentColor = palette.onPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Fix", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class BookReplaceRow(
    val match: BookReplaceMatch,
    val baseText: String,
    val occurrenceCount: Int
)

private val FIND_WS_REGEX = Regex("[\\s\\u00A0]+")

@Composable
private fun BookWideFindReplaceTab(
    archive: EpubArchiveSession,
    activeTermRules: List<TermRule>,
    activeParaEdits: List<ParagraphEditRecord>,
    palette: ResolvedUiPalette,
    onApplySelected: (
        matches: List<BookReplaceMatch>,
        query: String,
        replacement: String,
        caseSensitive: Boolean,
        wholeWord: Boolean,
        preserveCase: Boolean,
        allowDelete: Boolean
    ) -> BatchReplaceUndoSnapshot?,
    onUndoLastBatch: (BatchReplaceUndoSnapshot) -> Unit,
    onJumpToChapter: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var wholeWord by remember { mutableStateOf(true) }
    var preserveCase by remember { mutableStateOf(true) }
    var deleteMode by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<BookReplaceRow>>(emptyList()) }
    var checkedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var hasSearched by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var searchDone by remember { mutableIntStateOf(0) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var lastUndoSnapshot by remember { mutableStateOf<BatchReplaceUndoSnapshot?>(null) }

    DisposableEffect(Unit) {
        onDispose { searchJob?.cancel() }
    }

    val effectiveReplacement = if (deleteMode) "" else replacement
    val effectivePreserveCase = preserveCase && !caseSensitive && !deleteMode
    val canShowPreview = deleteMode || replacement.isNotEmpty()
    val totalSelectedOccurrences = remember(rows, checkedIds) {
        rows.filter { it.match.matchId in checkedIds }.sumOf { it.occurrenceCount }
    }
    val totalSpine = archive.manifest.spine.size

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        lastUndoSnapshot?.let { snap ->
            Surface(
                color = palette.primarySoft,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.primaryBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = BookReplaceEngine.formatApplySummary(
                            paragraphsChanged = snap.paragraphsChanged,
                            occurrencesReplaced = snap.occurrencesReplaced,
                            deleted = snap.deleted
                        ),
                        color = palette.text,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Undo",
                            color = palette.primary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                onUndoLastBatch(snap)
                                lastUndoSnapshot = null
                            }
                        )
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { lastUndoSnapshot = null },
                            contentAlignment = Alignment.Center
                        ) {
                            BfCloseIcon(tint = palette.textMuted, size = 11.dp)
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = palette.surfaceInput,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.weight(1f).height(38.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text("Find across book…", color = palette.textMuted, fontSize = 11.5.sp)
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable {
                                    query = ""
                                    rows = emptyList()
                                    checkedIds = emptySet()
                                    hasSearched = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BfCloseIcon(tint = palette.textMuted, size = 11.dp)
                        }
                    }
                }
            }
            Surface(
                color = if (deleteMode) Color(0x18F87171) else palette.surfaceInput,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (deleteMode) Color(0x88F87171) else palette.border),
                modifier = Modifier.weight(1f).height(38.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                    if (deleteMode) {
                        Text("Matches will be deleted", color = Color(0xFFF87171), fontSize = 11.sp)
                    } else {
                        if (replacement.isEmpty()) Text("Replace with…", color = palette.textMuted, fontSize = 11.5.sp)
                        BasicTextField(
                            value = replacement,
                            onValueChange = { replacement = it },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    onClick = { wholeWord = !wholeWord },
                    color = if (wholeWord) palette.primarySoft else palette.surfaceInput,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (wholeWord) palette.primaryBorder else palette.border)
                ) {
                    Text(
                        if (wholeWord) "Whole Word" else "Substring",
                        color = if (wholeWord) palette.primary else palette.textMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    onClick = { caseSensitive = !caseSensitive },
                    color = if (caseSensitive) palette.primarySoft else palette.surfaceInput,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (caseSensitive) palette.primaryBorder else palette.border)
                ) {
                    Text(
                        "Match Case",
                        color = if (caseSensitive) palette.primary else palette.textMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                if (!caseSensitive && !deleteMode) {
                    Surface(
                        onClick = { preserveCase = !preserveCase },
                        color = if (preserveCase) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (preserveCase) palette.primaryBorder else palette.border)
                    ) {
                        Text(
                            "Keep Case",
                            color = if (preserveCase) palette.primary else palette.textMuted,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                Surface(
                    onClick = { deleteMode = !deleteMode },
                    color = if (deleteMode) Color(0x26F87171) else palette.surfaceInput,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (deleteMode) Color(0x88F87171) else palette.border)
                ) {
                    Text(
                        "Delete",
                        color = if (deleteMode) Color(0xFFF87171) else palette.textMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = {
                    if (isSearching) {
                        searchJob?.cancel()
                        searchJob = null
                        isSearching = false
                        return@Button
                    }
                    val capturedQuery = query
                    val capturedCaseSensitive = caseSensitive
                    val capturedWholeWord = wholeWord
                    val capturedEffectiveReplacement = effectiveReplacement
                    val capturedEffectivePreserveCase = effectivePreserveCase
                    searchJob?.cancel()
                    isSearching = true
                    searchDone = 0
                    searchJob = scope.launch {
                        val found = withContext(Dispatchers.Default) {
                            val scanContext = coroutineContext
                            val results = ArrayList<BookReplaceRow>()
                            val seenEditIds = HashSet<String>()
                            val maxTotal = 200
                            val editsByChapter = activeParaEdits.groupBy { it.chapterIndex }
                            val spine = archive.manifest.spine
                            val canPreFilterRaw = activeTermRules.isEmpty() &&
                                !capturedQuery.contains('&') &&
                                !capturedQuery.contains('\'') &&
                                !capturedQuery.contains('"')
                            val preserveWs = capturedQuery.isNotEmpty() &&
                                (capturedQuery.isBlank() || capturedQuery.first().isWhitespace() || capturedQuery.last().isWhitespace())
                            var lastPosted = 0

                            for (pos in spine.indices) {
                                scanContext.ensureActive()
                                if (results.size >= maxTotal) break
                                val item = spine[pos]
                                val chEdits = editsByChapter[item.index].orEmpty()
                                val raw = archive.readSpineItemText(item.index)
                                val skipDom = canPreFilterRaw && chEdits.isEmpty() &&
                                    !raw.contains(capturedQuery, ignoreCase = !capturedCaseSensitive)
                                if (!skipDom) {
                                    val chOverrides = chEdits.map { rec ->
                                        BlockOverride(
                                            elementPath = rec.elementPath,
                                            originalText = rec.originalText,
                                            editedText = rec.editedText,
                                            enabled = rec.enabled
                                        )
                                    }
                                    val doc = BookPipeline.run(
                                        originalMarkup = raw,
                                        chapterHref = item.href,
                                        paragraphOverrides = chOverrides,
                                        termRules = activeTermRules
                                    )
                                    val chTitle = item.title.ifBlank { "Chapter ${item.index + 1}" }
                                    val candidates = BookSearchEngine.findReplaceCandidates(
                                        document = doc,
                                        query = capturedQuery,
                                        caseSensitive = capturedCaseSensitive,
                                        wholeWord = capturedWholeWord,
                                        maxMatches = maxTotal - results.size,
                                        preserveWhitespace = preserveWs
                                    )
                                    for (c in candidates) {
                                        val normOrig = c.originalText.replace(FIND_WS_REGEX, " ").trim()
                                        val existingEdit = chEdits.firstOrNull { rec ->
                                            c.structuralPath != "root" && c.structuralPath.isNotBlank() && rec.elementPath == c.structuralPath
                                        } ?: chEdits.firstOrNull { rec ->
                                            (rec.elementPath == "root" || c.structuralPath == "root") &&
                                                rec.originalText.replace(FIND_WS_REGEX, " ").trim() == normOrig
                                        }
                                        if (existingEdit != null) seenEditIds.add(existingEdit.id)
                                        val baseText = existingEdit?.editedText ?: c.originalText
                                        val occCount = BookReplaceEngine.countOccurrences(baseText, capturedQuery, capturedCaseSensitive, capturedWholeWord)
                                        if (occCount == 0) continue
                                        results.add(
                                            BookReplaceRow(
                                                match = BookReplaceMatch(
                                                    matchId = "${item.index}:${c.structuralPath}:${c.matchOffset}",
                                                    chapterIndex = item.index,
                                                    chapterHref = item.href,
                                                    chapterTitle = chTitle,
                                                    elementPath = c.structuralPath,
                                                    originalParagraph = c.originalText,
                                                    matchedText = c.matchedText,
                                                    previewSnippet = c.previewSnippet,
                                                    occurrenceIndex = c.occurrenceIndex
                                                ),
                                                baseText = baseText,
                                                occurrenceCount = occCount
                                            )
                                        )
                                    }
                                    for (edit in chEdits) {
                                        if (results.size >= maxTotal) break
                                        if (edit.id in seenEditIds) continue
                                        val occCount = BookReplaceEngine.countOccurrences(edit.editedText, capturedQuery, capturedCaseSensitive, capturedWholeWord)
                                        if (occCount == 0) continue
                                        val preview = BookReplaceEngine.buildBeforeAfterPreview(
                                            baseText = edit.editedText,
                                            query = capturedQuery,
                                            replacement = capturedEffectiveReplacement,
                                            caseSensitive = capturedCaseSensitive,
                                            wholeWord = capturedWholeWord,
                                            preserveCase = capturedEffectivePreserveCase
                                        )
                                        results.add(
                                            BookReplaceRow(
                                                match = BookReplaceMatch(
                                                    matchId = "${edit.chapterIndex}:${edit.elementPath}:edit:${edit.id}",
                                                    chapterIndex = edit.chapterIndex,
                                                    chapterHref = edit.chapterHref,
                                                    chapterTitle = edit.chapterTitle,
                                                    elementPath = edit.elementPath,
                                                    originalParagraph = edit.originalText,
                                                    matchedText = capturedQuery,
                                                    previewSnippet = preview.beforeSnippet,
                                                    occurrenceIndex = 0
                                                ),
                                                baseText = edit.editedText,
                                                occurrenceCount = occCount
                                            )
                                        )
                                    }
                                }
                                val done = pos + 1
                                if (done == spine.size || done - lastPosted >= 16) {
                                    lastPosted = done
                                    mainHandler.post { searchDone = done }
                                }
                            }
                            results
                        }
                        rows = found
                        checkedIds = found.map { it.match.matchId }.toSet()
                        hasSearched = true
                        isSearching = false
                        searchJob = null
                    }
                },
                enabled = isSearching || query.isNotEmpty(),
                shape = RoundedCornerShape(7.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(if (isSearching) "Stop" else "Find", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (isSearching) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Searching chapters… ($searchDone / $totalSpine)",
                    color = palette.textMuted,
                    fontSize = 11.sp
                )
                LinearProgressIndicator(
                    progress = {
                        if (totalSpine > 0) (searchDone.toFloat() / totalSpine.toFloat()).coerceIn(0f, 1f) else 0f
                    },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = palette.primary,
                    trackColor = palette.border
                )
            }
        }

        if (hasSearched) {
            if (rows.isEmpty()) {
                Text("No matches found for \"$query\".", color = palette.textMuted, fontSize = 12.sp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${checkedIds.size}/${rows.size} selected · $totalSelectedOccurrences ${if (totalSelectedOccurrences == 1) "hit" else "hits"}",
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = if (checkedIds.size == rows.size) "Deselect All" else "Select All",
                        color = palette.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            checkedIds = if (checkedIds.size == rows.size) emptySet() else rows.map { it.match.matchId }.toSet()
                        }
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 250.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(rows, key = { it.match.matchId }) { row ->
                        val m = row.match
                        val isChecked = m.matchId in checkedIds
                        val preview = remember(row.baseText, query, effectiveReplacement, caseSensitive, wholeWord, effectivePreserveCase, canShowPreview) {
                            if (canShowPreview) {
                                BookReplaceEngine.buildBeforeAfterPreview(
                                    baseText = row.baseText,
                                    query = query,
                                    replacement = effectiveReplacement,
                                    caseSensitive = caseSensitive,
                                    wholeWord = wholeWord,
                                    preserveCase = effectivePreserveCase
                                )
                            } else null
                        }
                        Surface(
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isChecked) palette.primaryBorder else palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { next ->
                                        checkedIds = if (next) checkedIds + m.matchId else checkedIds - m.matchId
                                    }
                                )
                                Column(
                                    modifier = Modifier.weight(1f).clickable { onJumpToChapter(m.chapterIndex) },
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            m.chapterTitle,
                                            color = palette.primary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (row.occurrenceCount > 1) {
                                            Text(
                                                "${row.occurrenceCount}×",
                                                color = palette.textMuted,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    if (preview != null && preview.changed) {
                                        Text(
                                            text = preview.beforeSnippet,
                                            color = palette.textMuted,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textDecoration = if (deleteMode) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Text(
                                            text = preview.afterSnippet,
                                            color = if (deleteMode) Color(0xFFF87171) else palette.text,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            m.previewSnippet,
                                            color = palette.text,
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        val selected = rows.filter { it.match.matchId in checkedIds }.map { it.match }
                        val snap = onApplySelected(
                            selected,
                            query,
                            effectiveReplacement,
                            caseSensitive,
                            wholeWord,
                            effectivePreserveCase,
                            deleteMode
                        )
                        if (snap != null) {
                            lastUndoSnapshot = snap
                        }
                        rows = emptyList()
                        checkedIds = emptySet()
                        hasSearched = false
                    },
                    enabled = checkedIds.isNotEmpty() && (deleteMode || replacement.isNotEmpty()),
                    shape = RoundedCornerShape(palette.buttonRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (deleteMode) Color(0xFFDC2626) else palette.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (deleteMode) {
                            "Delete $totalSelectedOccurrences Match${if (totalSelectedOccurrences == 1) "" else "es"} in ${checkedIds.size} Paragraph${if (checkedIds.size == 1) "" else "s"}"
                        } else {
                            "Apply to ${checkedIds.size} Paragraph${if (checkedIds.size == 1) "" else "s"} ($totalSelectedOccurrences hit${if (totalSelectedOccurrences == 1) "" else "s"})"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun BookHealthReportTab(
    report: BookHealthReport?,
    palette: ResolvedUiPalette,
    onCancel: () -> Unit = {},
    onJumpToIssue: (BookHealthIssue) -> Unit
) {
    if (report == null) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Inspecting EPUB structure & archive health…", color = palette.textMuted, fontSize = 12.sp)
                Text(
                    text = "Cancel",
                    color = palette.primary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onCancel() }
                )
            }
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = palette.primary,
                trackColor = palette.border
            )
        }
        return
    }
    if (report.issues.isEmpty()) {
        Text(
            "Healthy EPUB: ${report.scannedChapters} chapters and ${report.scannedImages} images checked with zero issues.",
            color = palette.text,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
        )
        return
    }
    val errorCount = report.issues.count { it.severity == HealthIssueSeverity.ERROR }
    val warningCount = report.issues.count { it.severity == HealthIssueSeverity.WARNING }
    val infoCount = report.issues.count { it.severity == HealthIssueSeverity.INFO }
    val summaryParts = buildList {
        if (errorCount > 0) add("$errorCount error${if (errorCount == 1) "" else "s"}")
        if (warningCount > 0) add("$warningCount warning${if (warningCount == 1) "" else "s"}")
        if (infoCount > 0) add("$infoCount info")
    }.joinToString(" · ")
    Text(
        "$summaryParts across ${report.scannedChapters} chapters & ${report.scannedImages} images.",
        color = palette.textMuted,
        fontSize = 11.sp
    )
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(report.issues, key = { it.id }) { issue ->
            val canJump = issue.targetChapterIndex != null || issue.targetImagePath != null
            val borderColor = when (issue.severity) {
                HealthIssueSeverity.ERROR -> Color(0xAAF87171)
                HealthIssueSeverity.WARNING -> Color(0x88F59E0B)
                HealthIssueSeverity.INFO -> palette.border
            }
            val titleColor = when (issue.severity) {
                HealthIssueSeverity.ERROR -> Color(0xFFF87171)
                HealthIssueSeverity.WARNING -> Color(0xFFF59E0B)
                HealthIssueSeverity.INFO -> palette.text
            }
            val severityTag = when (issue.severity) {
                HealthIssueSeverity.ERROR -> "ERROR · "
                HealthIssueSeverity.WARNING -> ""
                HealthIssueSeverity.INFO -> ""
            }
            Surface(
                color = palette.surfaceCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (canJump) Modifier.clickable { onJumpToIssue(issue) } else Modifier)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "$severityTag${issue.kind.label} · ${issue.title}",
                            color = titleColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(issue.detail, color = palette.textMuted, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (canJump) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

data class OfflineSpellSuggestion(
    val original: String,
    val suggestion: String,
    val reason: String,
    val startIndex: Int,
    val endIndex: Int
)

/**
 * Runs offline spell checking via Android's local SpellCheckerSession combined with
 * deterministic repeated-word detection. Zero network permission required.
 */
fun runOfflineSpellCheck(
    context: Context,
    text: String,
    onResult: (List<OfflineSpellSuggestion>) -> Unit
): SpellCheckerSession? {
    val localRepeated = EpubEditingMoatEngine.findRepeatedWords(text).map {
        OfflineSpellSuggestion(
            original = it.original,
            suggestion = it.suggestion,
            reason = it.reason,
            startIndex = it.startIndex,
            endIndex = it.endIndex
        )
    }
    if (text.isBlank()) {
        onResult(emptyList())
        return null
    }
    val tsm = runCatching {
        context.getSystemService(Context.TEXT_SERVICES_MANAGER_SERVICE) as? TextServicesManager
    }.getOrNull()
    if (tsm == null) {
        onResult(localRepeated)
        return null
    }
    val mainHandler = Handler(Looper.getMainLooper())
    val merged = localRepeated.toMutableList()
    var sessionRef: SpellCheckerSession? = null
    val listener = object : SpellCheckerSession.SpellCheckerSessionListener {
        override fun onGetSuggestions(results: Array<out SuggestionsInfo>?) {
            // Sentence API is used below.
        }

        override fun onGetSentenceSuggestions(results: Array<out SentenceSuggestionsInfo>?) {
            val found = mutableListOf<OfflineSpellSuggestion>()
            results?.forEach { sentenceInfo ->
                val count = sentenceInfo.suggestionsCount
                for (i in 0 until count) {
                    val info = sentenceInfo.getSuggestionsInfoAt(i) ?: continue
                    val attrs = info.suggestionsAttributes
                    val looksBad = (attrs and SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO) != 0
                    if (!looksBad || info.suggestionsCount <= 0) continue
                    val start = sentenceInfo.getOffsetAt(i)
                    val len = sentenceInfo.getLengthAt(i)
                    val end = start + len
                    if (start < 0 || end > text.length || len <= 0) continue
                    val orig = text.substring(start, end)
                    val sug = info.getSuggestionAt(0)?.trim().orEmpty()
                    if (sug.isNotEmpty() && !sug.equals(orig, ignoreCase = false)) {
                        found.add(OfflineSpellSuggestion(orig, sug, "Spelling", start, end))
                    }
                }
            }
            mainHandler.post {
                val dedup = (merged + found).distinctBy { "${it.startIndex}:${it.endIndex}:${it.suggestion}" }
                onResult(dedup.sortedBy { it.startIndex })
                runCatching { sessionRef?.close() }
            }
        }
    }
    return runCatching {
        val session = tsm.newSpellCheckerSession(null, Locale.getDefault(), listener, false)
        if (session == null) {
            onResult(localRepeated)
            null
        } else {
            sessionRef = session
            session.getSentenceSuggestions(arrayOf(TextInfo(text)), 3)
            session
        }
    }.getOrElse {
        onResult(localRepeated)
        null
    }
}

@Composable
internal fun SpellCheckSuggestionPanel(
    suggestions: List<OfflineSpellSuggestion>,
    hasChecked: Boolean,
    palette: ResolvedUiPalette,
    onApplySuggestion: (OfflineSpellSuggestion) -> Unit
) {
    if (!hasChecked) return
    if (suggestions.isEmpty()) {
        Text(
            text = "No spelling or repeated-word issues found.",
            color = palette.textMuted,
            fontSize = 10.5.sp
        )
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        suggestions.take(12).forEach { sug ->
            Surface(
                onClick = { onApplySuggestion(sug) },
                color = palette.primarySoft,
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(1.dp, palette.primaryBorder)
            ) {
                Text(
                    text = "${sug.original} → ${sug.suggestion}",
                    color = palette.primary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
