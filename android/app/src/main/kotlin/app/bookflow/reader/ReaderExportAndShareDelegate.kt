package app.bookflow.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import app.bookflow.core.book.AiSharePromptBuilder
import app.bookflow.core.book.AiSharePromptPreset
import app.bookflow.core.book.BlockOverride
import app.bookflow.core.book.BookPipeline
import app.bookflow.core.book.EditedBookDocument
import app.bookflow.core.book.ExportableAnnotation
import app.bookflow.core.book.ExportableBookmark
import app.bookflow.core.book.GlossaryConflictStrategy
import app.bookflow.core.book.GlossaryPackFormat
import app.bookflow.core.book.GlossaryTransferEngine
import app.bookflow.core.book.GlossaryTransferEntry
import app.bookflow.core.book.NotesExportFormat
import app.bookflow.core.book.ReadingNotesExporter
import app.bookflow.core.book.TermRule
import app.bookflow.core.common.AppDispatchers
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubEditingMoatEngine
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.epub.EpubStructuralValidator
import app.bookflow.core.epub.EpubTermExportEngine
import app.bookflow.core.epub.TermReplacementSpec
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.ChapterShareFormat
import app.bookflow.reader.data.ExternalAppTarget
import app.bookflow.reader.data.ExternalShareHelper
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ChapterSharePreview(
    val chapterTitle: String,
    val wordCount: Int,
    val approxTokens: Int,
    val paragraphEdits: Int,
    val termReplacements: Int,
    val estimatedBytes: Long
)

data class PendingNotesExport(
    val bookTitle: String,
    val bookAuthor: String,
    val annotations: List<AnnotationRecord>,
    val bookmarks: List<BookmarkRecord>,
    val format: NotesExportFormat
)

/**
 * Self-contained delegate owning SAF backup import/export, gallery image saving,
 * change-report generation, modified EPUB export, and FileProvider chapter/asset sharing.
 * Extracted from `ReaderSessionController` to keep session orchestration focused and readable.
 */
internal class ReaderExportAndShareDelegate(
    private val context: Context,
    private val cacheDir: File,
    private val scope: CoroutineScope,
    private val dispatchers: AppDispatchers,
    private val repository: LibraryRepository,
    private val libraryState: LibraryState,
    private val settingsDraft: SettingsDraft,
    private val readerUiState: ReaderUiState,
    private val getActiveArchive: () -> EpubArchiveSession?,
    private val onPersistPrefs: (AppReaderPrefs) -> Unit,
    private val onReapplyDecorations: () -> Unit = {}
) {

    private val backupMutex = Mutex()

    private fun recordExportLog(
        kind: ExportLogKind,
        status: ExportLogStatus,
        label: String,
        detail: String = "",
        validationValid: Boolean? = null,
        validationSummary: String? = null
    ) {
        readerUiState.exportLog.record(
            kind = kind,
            status = status,
            label = label,
            detail = detail,
            validationValid = validationValid,
            validationSummary = validationSummary
        )
        readerUiState.exportLogRevision++
    }

    fun handleExportBackupUri(uri: Uri?) {
        val scopedIds = libraryState.pendingExportBookIds
        libraryState.pendingExportBookIds = null
        val scopeLabel = if (scopedIds.isNullOrEmpty()) "Full backup" else "${scopedIds.size} selected books"
        if (uri == null) {
            recordExportLog(ExportLogKind.BACKUP, ExportLogStatus.CANCELLED, scopeLabel, "Picker cancelled")
            return
        }
        if (!backupMutex.tryLock()) {
            recordExportLog(ExportLogKind.BACKUP, ExportLogStatus.CANCELLED, scopeLabel, "Backup already in progress")
            Toast.makeText(context, "Backup already in progress", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            try {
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
                    val jsonBytes = json.toByteArray(Charsets.UTF_8)
                    withContext(dispatchers.io) {
                        requireSufficientFreeSpace(
                            targetDir = repository.booksDir,
                            requiredBytes = jsonBytes.size.toLong(),
                            actionLabel = "export backup",
                            safetyBufferBytes = MIN_BACKUP_STORAGE_BUFFER_BYTES
                        )
                        writeSafOutputStream(context, uri, "Unable to write backup file") { out ->
                            out.write(jsonBytes)
                        }
                    }
                    val label = if (scopedIds.isNullOrEmpty()) "Backup exported" else "Exported ${exportBooks.size} selected"
                    recordExportLog(
                        ExportLogKind.BACKUP,
                        ExportLogStatus.DONE,
                        scopeLabel,
                        "${exportBooks.size} ${if (exportBooks.size == 1) "book" else "books"}"
                    )
                    Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    recordExportLog(
                        ExportLogKind.BACKUP,
                        ExportLogStatus.FAILED,
                        scopeLabel,
                        err.message ?: err.javaClass.simpleName
                    )
                    if (err is InsufficientStorageException) {
                        readerUiState.statusMessage = err.message
                        Toast.makeText(context, err.message, Toast.LENGTH_LONG).show()
                    } else {
                        readerUiState.fatalErrorText = err.stackTraceToString().take(1800)
                    }
                }
            } finally {
                backupMutex.unlock()
            }
        }
    }

    fun handleImportBackupUri(uri: Uri?) {
        if (uri == null) return
        if (!backupMutex.tryLock()) {
            Toast.makeText(context, "Backup already in progress", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            try {
                runCatching {
                val raw = withContext(dispatchers.io) {
                    val declaredLen = queryUriDeclaredSizeBytes(context, uri)
                    if (declaredLen > MAX_BACKUP_IMPORT_BYTES) {
                        error("Backup file exceeds ${MAX_BACKUP_IMPORT_BYTES / (1024L * 1024L)} MB limit")
                    }
                    requireSufficientFreeSpace(
                        targetDir = repository.booksDir,
                        requiredBytes = declaredLen.coerceAtLeast(256L * 1024L),
                        actionLabel = "restore backup",
                        safetyBufferBytes = MIN_BACKUP_STORAGE_BUFFER_BYTES
                    )
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        readInputStreamBounded(input, MAX_BACKUP_IMPORT_BYTES, "Backup file")
                    }?.toString(Charsets.UTF_8)
                        ?: error("Unable to read backup file")
                }
                val imported = withContext(dispatchers.ioWrite) {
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
                    val mergedPrefs = imported.prefs.mergeDismissedConsistencyPairsFrom(
                        settingsDraft.prefs.dismissedConsistencyPairs
                    )
                    onPersistPrefs(mergedPrefs)
                }
                withContext(dispatchers.ioWrite) {
                    repository.saveBooks(imported.books)
                    repository.saveBookmarks(imported.bookmarks)
                    repository.saveAnnotations(imported.annotations)
                    repository.saveGlossary(imported.glossary)
                    repository.saveParagraphEdits(imported.paragraphEdits)
                }
                val msg = if (imported.pendingBooksCount > 0) {
                    "${imported.restoredBooksCount} restored, ${imported.pendingBooksCount} waiting for their books"
                } else {
                    "Backup restored cleanly"
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    if (err is InsufficientStorageException) {
                        readerUiState.statusMessage = err.message
                        Toast.makeText(context, err.message, Toast.LENGTH_LONG).show()
                    } else {
                        readerUiState.fatalErrorText = err.stackTraceToString().take(1800)
                    }
                }
            } finally {
                backupMutex.unlock()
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
        if (archive == null || paths.isEmpty()) return
        val bookLabel = readerUiState.activeBook?.title ?: "Images ZIP"
        if (uri == null) {
            recordExportLog(ExportLogKind.IMAGES_ZIP, ExportLogStatus.CANCELLED, bookLabel, "Picker cancelled")
            return
        }
        scope.launch {
            runCatching {
                val count = withContext(dispatchers.io) {
                    requireSufficientFreeSpace(
                        targetDir = cacheDir,
                        requiredBytes = (paths.size.toLong() * 256L * 1024L).coerceAtLeast(1024L * 1024L),
                        actionLabel = "export images",
                        safetyBufferBytes = MIN_BACKUP_STORAGE_BUFFER_BYTES
                    )
                    writeSafOutputStream(context, uri, "Unable to create ZIP archive") { out ->
                        EpubTermExportEngine.exportArchiveImagesAsZip(archive, paths, out)
                    }
                }
                recordExportLog(ExportLogKind.IMAGES_ZIP, ExportLogStatus.DONE, bookLabel, "$count images")
                readerUiState.statusMessage = "Exported $count images to ZIP"
            }.onFailure { err ->
                recordExportLog(
                    ExportLogKind.IMAGES_ZIP,
                    ExportLogStatus.FAILED,
                    bookLabel,
                    err.message ?: err.javaClass.simpleName
                )
                readerUiState.statusMessage = if (err is InsufficientStorageException) {
                    err.message
                } else {
                    "ZIP export failed: ${err.message}"
                }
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
        if (targetBook == null) return
        if (uri == null) {
            recordExportLog(ExportLogKind.MODIFIED_EPUB, ExportLogStatus.CANCELLED, targetBook.title, "Picker cancelled")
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
        scope.launch {
            runCatching {
                val (res, validation) = withContext(dispatchers.io) {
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
                    val sourceFile = File(targetBook.filePath)
                    requireSufficientFreeSpace(
                        targetDir = cacheDir,
                        requiredBytes = sourceFile.length().coerceAtLeast(1024L * 1024L),
                        actionLabel = "export EPUB"
                    )
                    val tempExport = File(cacheDir, "export-${System.currentTimeMillis()}.epub.tmp")
                    BookFlowApplication.recordBreadcrumb("export_start", "rules=${activeSpecs.size}")
                    try {
                        val exportResult = FileOutputStream(tempExport).use { out ->
                            EpubTermExportEngine.exportModifiedEpub(
                                sourceEpub = sourceFile,
                                outputStream = out,
                                rules = activeSpecs,
                                paragraphEdits = paraSpecs
                            )
                        }
                        val validationReport = EpubStructuralValidator.validate(tempExport)
                        writeSafOutputStream(context, uri, "Unable to open destination EPUB stream") { dest ->
                            tempExport.inputStream().use { src -> src.copyTo(dest) }
                        }
                        exportResult to validationReport
                    } finally {
                        tempExport.delete()
                    }
                }
                val summary = validation.summaryLine()
                BookFlowApplication.recordBreadcrumb(
                    "export_done",
                    "ch=${res.modifiedEntryCount} terms=${res.totalReplacements} paras=${res.replacedParagraphs} valid=${validation.isValid} err=${validation.errorCount} warn=${validation.warningCount}"
                )
                recordExportLog(
                    kind = ExportLogKind.MODIFIED_EPUB,
                    status = ExportLogStatus.DONE,
                    label = targetBook.title,
                    detail = "${res.replacedParagraphs} paragraphs, ${res.totalReplacements} terms in ${res.modifiedEntryCount} chapters",
                    validationValid = validation.isValid,
                    validationSummary = summary
                )
                readerUiState.statusMessage = "Exported EPUB (${res.replacedParagraphs} paragraphs, ${res.totalReplacements} terms in ${res.modifiedEntryCount} chapters) · $summary"
            }.onFailure { err ->
                BookFlowApplication.recordBreadcrumb("export_fail", err.javaClass.simpleName)
                recordExportLog(
                    ExportLogKind.MODIFIED_EPUB,
                    ExportLogStatus.FAILED,
                    targetBook.title,
                    err.message ?: err.javaClass.simpleName
                )
                if (err is InsufficientStorageException) {
                    readerUiState.statusMessage = err.message
                    Toast.makeText(context, err.message, Toast.LENGTH_LONG).show()
                } else {
                    readerUiState.fatalErrorText = err.stackTraceToString().take(1800)
                }
            }
        }
    }

    fun shareBytesViaFileProvider(fileName: String, mimeType: String, bytes: ByteArray, chooserTitle: String) {
        scope.launch {
            runCatching {
                val uri = withContext(dispatchers.io) {
                    val baseName = fileName.substringAfterLast('/').substringAfterLast('\\')
                    val safe = baseName
                        .replace(SAFE_FILENAME_REGEX, "_")
                        .trim('.')
                        .ifBlank { "asset.bin" }
                    val dir = File(cacheDir, "shared_assets").apply { mkdirs() }
                    pruneSharedChapterCache(dir)
                    val target = File(dir, safe)
                    val tempFile = File(dir, "$safe.tmp")
                    try {
                        FileOutputStream(tempFile).use { it.write(bytes) }
                        if (target.exists() && !target.delete()) {
                            tempFile.copyTo(target, overwrite = true)
                            tempFile.delete()
                        } else if (!tempFile.renameTo(target)) {
                            tempFile.copyTo(target, overwrite = true)
                            tempFile.delete()
                        }
                    } finally {
                        if (tempFile.exists()) runCatching { tempFile.delete() }
                    }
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

    private fun buildChapterDocument(
        archive: EpubArchiveSession,
        bookId: String,
        chapterIndex: Int,
        href: String
    ): Pair<String, EditedBookDocument> {
        val rawBytes = archive.useRetained { it.readEntryBytes(href) }
            ?: error("Unable to read chapter bytes")
        val rawXhtml = String(rawBytes, Charsets.UTF_8)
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
        val paraOverrides = readerUiState.paragraphEdits
            .filter { it.enabled && it.bookId == bookId && it.chapterIndex == chapterIndex }
            .map { edit ->
                BlockOverride(
                    elementPath = edit.elementPath,
                    originalText = edit.originalText,
                    editedText = edit.editedText,
                    enabled = edit.enabled
                )
            }
        val doc = BookPipeline.run(
            originalMarkup = rawXhtml,
            chapterHref = href,
            paragraphOverrides = paraOverrides,
            termRules = termRules
        )
        return rawXhtml to doc
    }

    private fun pruneSharedChapterCache(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
        val cutoffMs = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        val sorted = files.sortedByDescending { it.lastModified() }
        sorted.forEachIndexed { idx, file ->
            if (idx >= 10 || file.lastModified() < cutoffMs) {
                runCatching { file.delete() }
            }
        }
    }

    private fun copyTextToClipboard(label: String, text: String) {
        runCatching {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cb?.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }

    suspend fun loadChapterSharePreview(format: ChapterShareFormat): ChapterSharePreview? {
        val archive = getActiveArchive() ?: return null
        val bookOpen = readerUiState.activeBook ?: return null
        val chIdx = readerUiState.currentChapterIdx
        val spineItem = archive.manifest.spine.getOrNull(chIdx) ?: return null
        val chTitle = spineItem.title.ifBlank { "Chapter ${chIdx + 1}" }
        return withContext(dispatchers.io) {
            runCatching {
                val (rawXhtml, doc) = buildChapterDocument(archive, bookOpen.id, chIdx, spineItem.href)
                val plain = doc.formatPlainText(chapterTitle = chTitle)
                val sizeBytes = when (format) {
                    ChapterShareFormat.TXT -> plain.toByteArray(Charsets.UTF_8).size.toLong()
                    ChapterShareFormat.MARKDOWN -> doc.formatMarkdown(chapterTitle = chTitle).toByteArray(Charsets.UTF_8).size.toLong()
                    ChapterShareFormat.HTML -> {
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
                            .filter { it.enabled && it.bookId == bookOpen.id && it.chapterIndex == chIdx }
                            .map { it.toExportSpec(spineItem.href) }
                        EpubTermExportEngine.prepareChapterHtmlForShare(
                            rawXhtml = rawXhtml,
                            rules = activeSpecs,
                            paragraphEdits = chParaSpecs
                        ).toByteArray(Charsets.UTF_8).size.toLong()
                    }
                }
                ChapterSharePreview(
                    chapterTitle = chTitle,
                    wordCount = AiSharePromptBuilder.countWords(plain),
                    approxTokens = AiSharePromptBuilder.estimateTokens(plain),
                    paragraphEdits = doc.totalParagraphEdits,
                    termReplacements = doc.totalTermReplacements,
                    estimatedBytes = sizeBytes
                )
            }.getOrNull()
        }
    }

    fun copyCurrentChapterWithPrompt(
        format: ChapterShareFormat,
        preset: AiSharePromptPreset,
        customPrompt: String
    ) {
        val archive = getActiveArchive() ?: return
        val bookOpen = readerUiState.activeBook ?: return
        val chIdx = readerUiState.currentChapterIdx
        val spineItem = archive.manifest.spine.getOrNull(chIdx) ?: return
        val chTitle = spineItem.title.ifBlank { "Chapter ${chIdx + 1}" }
        scope.launch {
            runCatching {
                val payload = withContext(dispatchers.io) {
                    val (rawXhtml, doc) = buildChapterDocument(archive, bookOpen.id, chIdx, spineItem.href)
                    val body = when (format) {
                        ChapterShareFormat.TXT -> doc.formatPlainText(chapterTitle = chTitle)
                        ChapterShareFormat.MARKDOWN -> doc.formatMarkdown(chapterTitle = chTitle)
                        ChapterShareFormat.HTML -> {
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
                                .filter { it.enabled && it.bookId == bookOpen.id && it.chapterIndex == chIdx }
                                .map { it.toExportSpec(spineItem.href) }
                            EpubTermExportEngine.prepareChapterHtmlForShare(
                                rawXhtml = rawXhtml,
                                rules = activeSpecs,
                                paragraphEdits = chParaSpecs
                            )
                        }
                    }
                    AiSharePromptBuilder.buildInlineChapterCopyPayload(
                        chapterBody = body,
                        preset = preset,
                        customPrompt = customPrompt,
                        bookTitle = bookOpen.title,
                        chapterTitle = chTitle
                    )
                }
                copyTextToClipboard("${bookOpen.title} — $chTitle", payload)
                val label = if (preset == AiSharePromptPreset.NONE) "Chapter copied" else "Chapter + prompt copied"
                readerUiState.statusMessage = label
                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                readerUiState.shareTextCandidate = null
            }.onFailure { err ->
                readerUiState.statusMessage = "Copy failed: ${err.message}"
            }
        }
    }

    fun shareCurrentChapterFile(
        format: ChapterShareFormat,
        directTarget: ExternalAppTarget? = null,
        promptText: String? = null,
        copyPromptToClipboard: Boolean = false
    ) {
        val archive = getActiveArchive() ?: return
        val bookOpen = readerUiState.activeBook ?: return
        val chIdx = readerUiState.currentChapterIdx
        val spineItem = archive.manifest.spine.getOrNull(chIdx) ?: return
        val chTitle = spineItem.title.ifBlank { "Chapter ${chIdx + 1}" }
        val cleanPrompt = promptText?.trim().orEmpty()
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
            .filter { it.enabled && it.bookId == bookOpen.id && it.chapterIndex == chIdx }
            .map { it.toExportSpec(spineItem.href) }

        scope.launch {
            runCatching {
                val fileUri = withContext(dispatchers.io) {
                    val (rawXhtml, doc) = buildChapterDocument(archive, bookOpen.id, chIdx, spineItem.href)
                    val contentText = when (format) {
                        ChapterShareFormat.TXT -> doc.formatPlainText(chapterTitle = chTitle)
                        ChapterShareFormat.MARKDOWN -> doc.formatMarkdown(chapterTitle = chTitle)
                        ChapterShareFormat.HTML -> EpubTermExportEngine.prepareChapterHtmlForShare(
                            rawXhtml = rawXhtml,
                            rules = activeSpecs,
                            paragraphEdits = chParaSpecs
                        )
                    }
                    val dir = File(cacheDir, "shared_chapters").apply { mkdirs() }
                    pruneSharedChapterCache(dir)
                    val fileName = AiSharePromptBuilder.sanitizeShareFilename(
                        bookTitle = bookOpen.title,
                        chapterIndex = chIdx,
                        extension = format.extension
                    )
                    val outFile = File(dir, fileName)
                    outFile.writeText(contentText, Charsets.UTF_8)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                }
                if (cleanPrompt.isNotEmpty() && copyPromptToClipboard) {
                    copyTextToClipboard("AI Prompt", cleanPrompt)
                    Toast.makeText(
                        context,
                        "Prompt copied — paste if app skips attachment text",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                val subject = "${bookOpen.title} — $chTitle"
                fun launchChooser() {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = format.mimeType
                        putExtra(Intent.EXTRA_STREAM, fileUri)
                        putExtra(Intent.EXTRA_SUBJECT, subject)
                        if (cleanPrompt.isNotEmpty()) {
                            putExtra(Intent.EXTRA_TEXT, cleanPrompt)
                        }
                        clipData = ClipData.newRawUri(subject, fileUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share ${format.label}"))
                }
                if (directTarget != null) {
                    val launched = ExternalShareHelper.launchFileTarget(
                        context = context,
                        target = directTarget,
                        fileUri = fileUri,
                        mimeType = format.mimeType,
                        subject = subject,
                        promptText = cleanPrompt.ifEmpty { null }
                    )
                    if (!launched) launchChooser()
                } else {
                    launchChooser()
                }
                readerUiState.shareTextCandidate = null
            }.onFailure { err ->
                readerUiState.statusMessage = "Chapter share failed: ${err.message}"
            }
        }
    }

    fun handleExportGlossaryUri(uri: Uri?) {
        val pending = readerUiState.pendingGlossaryExport
        readerUiState.pendingGlossaryExport = null
        if (pending == null) return
        val (rulesToExport, format, bookTitle) = pending
        val logLabel = bookTitle?.takeIf { it.isNotBlank() } ?: "Glossary"
        if (uri == null) {
            recordExportLog(ExportLogKind.GLOSSARY, ExportLogStatus.CANCELLED, logLabel, "Picker cancelled")
            return
        }
        scope.launch {
            runCatching {
                val entries = rulesToExport.map { r ->
                    GlossaryTransferEntry(
                        originalTerm = r.originalTerm,
                        replacementTerm = r.replacementTerm,
                        caseSensitive = r.caseSensitive,
                        wholeWord = r.wholeWord,
                        enabled = r.enabled,
                        isGlobal = r.bookId == null
                    )
                }
                val content = withContext(dispatchers.default) {
                    GlossaryTransferEngine.export(
                        entries = entries,
                        format = format,
                        bookTitle = bookTitle,
                        exportedAtMs = System.currentTimeMillis()
                    )
                }
                val bytes = content.toByteArray(Charsets.UTF_8)
                withContext(dispatchers.io) {
                    requireSufficientFreeSpace(
                        targetDir = repository.booksDir,
                        requiredBytes = bytes.size.toLong(),
                        actionLabel = "export glossary",
                        safetyBufferBytes = 128L * 1024L
                    )
                    writeSafOutputStream(context, uri, "Unable to write glossary file") { out ->
                        out.write(bytes)
                    }
                }
                val ruleLabel = if (entries.size == 1) "rule" else "rules"
                recordExportLog(ExportLogKind.GLOSSARY, ExportLogStatus.DONE, logLabel, "${entries.size} $ruleLabel")
                Toast.makeText(context, "Exported ${entries.size} glossary $ruleLabel", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                val msg = "Glossary export failed: ${err.message ?: "unknown error"}"
                recordExportLog(ExportLogKind.GLOSSARY, ExportLogStatus.FAILED, logLabel, err.message ?: err.javaClass.simpleName)
                readerUiState.statusMessage = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun handleImportGlossaryUri(uri: Uri?) {
        val pending = readerUiState.pendingGlossaryImport
        readerUiState.pendingGlossaryImport = null
        if (uri == null) return
        val targetBookId = pending?.first ?: readerUiState.activeBook?.id
        val strategy = pending?.second ?: GlossaryConflictStrategy.SKIP_EXISTING
        scope.launch {
            runCatching {
                val (fileName, rawText) = withContext(dispatchers.io) {
                    val maxBytes = GlossaryTransferEngine.MAX_IMPORT_BYTES.toLong()
                    val declaredLen = queryUriDeclaredSizeBytes(context, uri)
                    if (declaredLen > maxBytes) {
                        error("Glossary file exceeds ${maxBytes / (1024L * 1024L)} MB limit")
                    }
                    val displayName = queryUriDisplayName(context, uri)
                    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                        readInputStreamBounded(input, maxBytes, "Glossary file")
                    } ?: error("Unable to read glossary file")
                    displayName to bytes.toString(Charsets.UTF_8)
                }
                val parsed = withContext(dispatchers.default) {
                    GlossaryTransferEngine.parse(rawText, fileName)
                }
                val now = System.currentTimeMillis()
                val mergeResult = GlossaryTransferEngine.mergeRules(
                    existing = readerUiState.glossary,
                    incoming = parsed.entries,
                    targetBookId = targetBookId,
                    strategy = strategy,
                    keyOf = { rule ->
                        GlossaryTransferEngine.normalizeRuleKey(
                            rule.originalTerm,
                            rule.caseSensitive,
                            rule.wholeWord,
                            rule.bookId
                        )
                    },
                    createNew = { entry, resolvedBookId, idx ->
                        GlossaryRuleRecord(
                            id = "gl-${now}-$idx",
                            bookId = resolvedBookId,
                            originalTerm = entry.originalTerm.trim(),
                            replacementTerm = entry.replacementTerm.trim(),
                            caseSensitive = entry.caseSensitive,
                            wholeWord = entry.wholeWord,
                            enabled = entry.enabled,
                            createdAtMs = now
                        )
                    },
                    updateExisting = { current, entry, resolvedBookId ->
                        current.copy(
                            bookId = resolvedBookId,
                            originalTerm = entry.originalTerm.trim(),
                            replacementTerm = entry.replacementTerm.trim(),
                            caseSensitive = entry.caseSensitive,
                            wholeWord = entry.wholeWord,
                            enabled = entry.enabled
                        )
                    }
                )
                readerUiState.glossary = mergeResult.merged
                withContext(dispatchers.ioWrite) {
                    repository.saveGlossary(mergeResult.merged)
                }
                if (mergeResult.added > 0 || mergeResult.updated > 0) {
                    onReapplyDecorations()
                }
                val summary = GlossaryTransferEngine.formatImportSummary(
                    added = mergeResult.added,
                    updated = mergeResult.updated,
                    skipped = mergeResult.skipped,
                    invalid = parsed.skippedInvalid,
                    truncated = parsed.truncated
                )
                Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
            }.onFailure { err ->
                val msg = "Glossary import failed: ${err.message ?: "invalid file"}"
                readerUiState.statusMessage = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun copyBookNotes(
        bookTitle: String,
        bookAuthor: String,
        annotations: List<AnnotationRecord>,
        bookmarks: List<BookmarkRecord>
    ) {
        val markdown = ReadingNotesExporter.export(
            bookTitle = bookTitle,
            bookAuthor = bookAuthor,
            annotations = annotations.map { it.toExportable() },
            bookmarks = bookmarks.map { it.toExportable() },
            format = NotesExportFormat.MARKDOWN,
            exportedAtMs = System.currentTimeMillis()
        )
        copyTextToClipboard("$bookTitle Notes", markdown)
        val total = annotations.size + bookmarks.size
        Toast.makeText(
            context,
            "Copied $total ${if (total == 1) "item" else "items"} as Markdown",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun handleExportNotesUri(uri: Uri?) {
        val pending = readerUiState.pendingNotesExport
        readerUiState.pendingNotesExport = null
        if (pending == null) return
        val logLabel = pending.bookTitle.ifBlank { "Notes" }
        if (uri == null) {
            recordExportLog(ExportLogKind.NOTES, ExportLogStatus.CANCELLED, logLabel, "Picker cancelled")
            return
        }
        scope.launch {
            runCatching {
                val content = withContext(dispatchers.default) {
                    ReadingNotesExporter.export(
                        bookTitle = pending.bookTitle,
                        bookAuthor = pending.bookAuthor,
                        annotations = pending.annotations.map { it.toExportable() },
                        bookmarks = pending.bookmarks.map { it.toExportable() },
                        format = pending.format,
                        exportedAtMs = System.currentTimeMillis()
                    )
                }
                val bytes = content.toByteArray(Charsets.UTF_8)
                withContext(dispatchers.io) {
                    requireSufficientFreeSpace(
                        targetDir = repository.booksDir,
                        requiredBytes = bytes.size.toLong(),
                        actionLabel = "export notes",
                        safetyBufferBytes = 128L * 1024L
                    )
                    writeSafOutputStream(context, uri, "Unable to write notes file") { out ->
                        out.write(bytes)
                    }
                }
                val itemCount = pending.annotations.size + pending.bookmarks.size
                recordExportLog(
                    ExportLogKind.NOTES,
                    ExportLogStatus.DONE,
                    logLabel,
                    "$itemCount items (${pending.format.extension.uppercase()})"
                )
                Toast.makeText(
                    context,
                    "Exported notes (${pending.format.extension.uppercase()})",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                val msg = "Notes export failed: ${err.message ?: "unknown error"}"
                recordExportLog(ExportLogKind.NOTES, ExportLogStatus.FAILED, logLabel, err.message ?: err.javaClass.simpleName)
                readerUiState.statusMessage = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun AnnotationRecord.toExportable() = ExportableAnnotation(
        chapterIndex = chapterIndex,
        chapterTitle = chapterTitle,
        pageIndex = pageIndex,
        quoteExact = quoteExact,
        note = note,
        styleLabel = style.label,
        colorHex = colorHex,
        createdAtMs = createdAtMs
    )

    private fun BookmarkRecord.toExportable() = ExportableBookmark(
        chapterIndex = chapterIndex,
        chapterTitle = chapterTitle,
        pageIndex = pageIndex,
        snippet = snippet,
        createdAtMs = createdAtMs
    )

    private fun queryUriDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
}
