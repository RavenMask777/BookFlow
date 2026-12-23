package app.bookflow.reader.data

import app.bookflow.core.epub.EpubArchiveSession
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

data class BackupImportResult(
    val books: List<LocalBookRecord>,
    val bookmarks: List<BookmarkRecord>,
    val prefs: AppReaderPrefs?,
    val annotations: List<AnnotationRecord>,
    val glossary: List<GlossaryRuleRecord>,
    val paragraphEdits: List<ParagraphEditRecord> = emptyList()
)

/**
 * Atomic JSON file-backed repository under app-private filesDir so imported EPUBs,
 * reading progress, bookmarks, annotations, glossary rules, custom fonts/textures,
 * daily reading logs, and v1.6.0 preferences survive restarts.
 */
class LibraryRepository(private val rootDir: File) {

    private val libraryFile = File(rootDir, "library_v2.json")
    private val prefsFile = File(rootDir, "reader_prefs_v2.json")
    private val bookmarksFile = File(rootDir, "bookmarks_v2.json")
    private val annotationsFile = File(rootDir, "annotations_v2.json")
    private val glossaryFile = File(rootDir, "glossary_v2.json")
    private val paragraphEditsFile = File(rootDir, "paragraph_edits_v2.json")

    val booksDir = File(rootDir, "books").apply { mkdirs() }
    val coversDir = File(rootDir, "covers").apply { mkdirs() }
    val corpusDir = File(rootDir, "prototype_corpus").apply { mkdirs() }
    val fontsDir = File(rootDir, "custom_fonts").apply { mkdirs() }
    val texturesDir = File(rootDir, "textures").apply { mkdirs() }

    private val fileLocks = ConcurrentHashMap<String, Any>()
    private val lastWrittenContent = ConcurrentHashMap<String, String>()

    private fun lockFor(file: File): Any =
        fileLocks.computeIfAbsent(file.absolutePath) { Any() }

    private fun backupFileFor(target: File): File = File(target.parentFile ?: rootDir, "${target.name}.bak")

    private fun isSmallDedupeFile(target: File): Boolean =
        target == prefsFile || target == glossaryFile

    private fun <T> readJsonWithBackup(
        file: File,
        defaultValue: T,
        parser: (String) -> T
    ): T {
        if (!file.isFile) {
            val bak = backupFileFor(file)
            if (!bak.isFile) return defaultValue
            return runCatching { parser(bak.readText()) }.getOrDefault(defaultValue)
        }
        val primary = runCatching { parser(file.readText()) }
        if (primary.isSuccess) return primary.getOrThrow()

        // Preserve the unreadable file rather than letting the next save silently erase it.
        runCatching {
            val corrupt = File(file.parentFile ?: rootDir, "${file.name}.corrupt-${System.currentTimeMillis()}")
            file.renameTo(corrupt)
        }
        val bak = backupFileFor(file)
        if (bak.isFile) {
            val recovered = runCatching { parser(bak.readText()) }
            if (recovered.isSuccess) return recovered.getOrThrow()
        }
        return defaultValue
    }

    fun loadPrefs(): AppReaderPrefs = synchronized(lockFor(prefsFile)) {
        lastWrittenContent.remove(prefsFile.absolutePath)
        return readJsonWithBackup(prefsFile, AppReaderPrefs()) { text ->
            AppReaderPrefs.fromJson(JSONObject(text))
        }
    }

    fun savePrefs(prefs: AppReaderPrefs) {
        writeAtomic(prefsFile, prefs.toJson().toString())
    }

    fun loadBooks(): List<LocalBookRecord> = synchronized(lockFor(libraryFile)) {
        lastWrittenContent.remove(libraryFile.absolutePath)
        return readJsonWithBackup(libraryFile, emptyList()) { text ->
            val arr = JSONArray(text)
            val out = ArrayList<LocalBookRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val record = LocalBookRecord.fromJson(obj)
                if (File(record.filePath).isFile) {
                    out.add(record)
                }
            }
            out.sortedWith(
                compareByDescending<LocalBookRecord> { it.lastReadAtMs }
                    .thenByDescending { it.addedAtMs }
            )
        }
    }

    fun saveBooks(books: List<LocalBookRecord>) {
        val arr = JSONArray()
        books.forEach { arr.put(it.toJson()) }
        writeAtomic(libraryFile, arr.toString())
    }

    fun loadBookmarks(): List<BookmarkRecord> = synchronized(lockFor(bookmarksFile)) {
        lastWrittenContent.remove(bookmarksFile.absolutePath)
        return readJsonWithBackup(bookmarksFile, emptyList()) { text ->
            val arr = JSONArray(text)
            val out = ArrayList<BookmarkRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(BookmarkRecord.fromJson(obj))
            }
            out.sortedByDescending { it.createdAtMs }
        }
    }

    fun saveBookmarks(bookmarks: List<BookmarkRecord>) {
        val arr = JSONArray()
        bookmarks.forEach { arr.put(it.toJson()) }
        writeAtomic(bookmarksFile, arr.toString())
    }

    fun loadAnnotations(): List<AnnotationRecord> = synchronized(lockFor(annotationsFile)) {
        lastWrittenContent.remove(annotationsFile.absolutePath)
        return readJsonWithBackup(annotationsFile, emptyList()) { text ->
            val arr = JSONArray(text)
            val out = ArrayList<AnnotationRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(AnnotationRecord.fromJson(obj))
            }
            out.sortedByDescending { it.createdAtMs }
        }
    }

    fun saveAnnotations(annotations: List<AnnotationRecord>) {
        val arr = JSONArray()
        annotations.forEach { arr.put(it.toJson()) }
        writeAtomic(annotationsFile, arr.toString())
    }

    fun loadGlossary(): List<GlossaryRuleRecord> = synchronized(lockFor(glossaryFile)) {
        lastWrittenContent.remove(glossaryFile.absolutePath)
        return readJsonWithBackup(glossaryFile, emptyList()) { text ->
            val arr = JSONArray(text)
            val out = ArrayList<GlossaryRuleRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(GlossaryRuleRecord.fromJson(obj))
            }
            out
        }
    }

    fun saveGlossary(rules: List<GlossaryRuleRecord>) {
        val arr = JSONArray()
        rules.forEach { arr.put(it.toJson()) }
        writeAtomic(glossaryFile, arr.toString())
    }

    fun loadParagraphEdits(): List<ParagraphEditRecord> = synchronized(lockFor(paragraphEditsFile)) {
        lastWrittenContent.remove(paragraphEditsFile.absolutePath)
        return readJsonWithBackup(paragraphEditsFile, emptyList()) { text ->
            val arr = JSONArray(text)
            val out = ArrayList<ParagraphEditRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(ParagraphEditRecord.fromJson(obj))
            }
            out.sortedByDescending { it.updatedAtMs }
        }
    }

    fun saveParagraphEdits(edits: List<ParagraphEditRecord>) {
        val arr = JSONArray()
        edits.forEach { arr.put(it.toJson()) }
        writeAtomic(paragraphEditsFile, arr.toString())
    }

    fun saveCustomFontFile(fileName: String, bytes: ByteArray): File {
        fontsDir.mkdirs()
        val safeName = fileName.replace(SAFE_FILENAME_REGEX, "_").ifBlank { "custom_font.ttf" }
        val target = File(fontsDir, "${System.currentTimeMillis()}_$safeName")
        FileOutputStream(target).use { it.write(bytes) }
        return target
    }

    fun deleteCustomFontFile(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun saveCustomTextureFile(fileName: String, bytes: ByteArray): File {
        texturesDir.mkdirs()
        val safeName = fileName.replace(SAFE_FILENAME_REGEX, "_").ifBlank { "texture.jpg" }
        val target = File(texturesDir, "bg_${System.currentTimeMillis()}_$safeName")
        FileOutputStream(target).use { it.write(bytes) }
        return target
    }

    fun extractCoverIfPresent(session: EpubArchiveSession, bookId: String): String? {
        val href = session.manifest.coverHref ?: return null
        val bytes = session.readEntryBytes(href) ?: return null
        if (bytes.isEmpty()) return null
        val ext = href.substringAfterLast('.', "jpg").lowercase().take(5)
        val out = File(coversDir, "$bookId.$ext")
        return runCatching {
            FileOutputStream(out).use { it.write(bytes) }
            out.absolutePath
        }.getOrNull()
    }

    fun deleteBookFiles(record: LocalBookRecord) {
        if (!record.isBuiltInCorpus) {
            runCatching { File(record.filePath).delete() }
        }
        record.coverPath?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    fun exportBackupJson(
        books: List<LocalBookRecord>,
        bookmarks: List<BookmarkRecord>,
        prefs: AppReaderPrefs,
        annotations: List<AnnotationRecord> = emptyList(),
        glossary: List<GlossaryRuleRecord> = emptyList(),
        paragraphEdits: List<ParagraphEditRecord> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())
        val progressArr = JSONArray()
        books.forEach { b ->
            progressArr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("title", b.title)
                    .put("lastChapterIndex", b.lastChapterIndex)
                    .put("lastPageIndex", b.lastPageIndex)
                    .put("lastTotalPagesInChapter", b.lastTotalPagesInChapter)
                    .put("lastAnchorPath", b.lastAnchorPath)
                    .put("lastAnchorId", b.lastAnchorId)
                    .put("lastChapterProgress", b.lastChapterProgress)
                    .put("overallPercent", b.overallPercent)
                    .put("isFavorite", b.isFavorite)
                    .put("rating", b.rating)
                    .put("readingSeconds", b.readingSeconds)
                    .put("dailySeconds", JSONObject(b.dailySeconds))
            )
        }
        root.put("booksProgress", progressArr)
        root.put("bookmarks", JSONArray(bookmarks.map { it.toJson() }))
        root.put("annotations", JSONArray(annotations.map { it.toJson() }))
        root.put("glossary", JSONArray(glossary.map { it.toJson() }))
        root.put("paragraphEdits", JSONArray(paragraphEdits.map { it.toJson() }))
        root.put("prefs", prefs.toJson())
        return root.toString(2)
    }

    fun importBackupJson(
        jsonText: String,
        currentBooks: List<LocalBookRecord>,
        currentBookmarks: List<BookmarkRecord>
    ): Triple<List<LocalBookRecord>, List<BookmarkRecord>, AppReaderPrefs?> {
        val full = importFullBackupJson(jsonText, currentBooks, currentBookmarks, emptyList(), emptyList(), emptyList())
        return Triple(full.books, full.bookmarks, full.prefs)
    }

    fun importFullBackupJson(
        jsonText: String,
        currentBooks: List<LocalBookRecord>,
        currentBookmarks: List<BookmarkRecord>,
        currentAnnotations: List<AnnotationRecord>,
        currentGlossary: List<GlossaryRuleRecord>,
        currentParagraphEdits: List<ParagraphEditRecord> = emptyList()
    ): BackupImportResult {
        val root = JSONObject(jsonText)
        val prefs = root.optJSONObject("prefs")?.let { AppReaderPrefs.fromJson(it) }

        val progressById = mutableMapOf<String, JSONObject>()
        val progressArr = root.optJSONArray("booksProgress")
        if (progressArr != null) {
            for (i in 0 until progressArr.length()) {
                val obj = progressArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isNotBlank()) progressById[id] = obj
            }
        }

        val mergedBooks = currentBooks.map { book ->
            val p = progressById[book.id] ?: return@map book
            val importedDaily = mutableMapOf<String, Long>()
            importedDaily.putAll(book.dailySeconds)
            val dailyObj = p.optJSONObject("dailySeconds")
            if (dailyObj != null) {
                val keys = dailyObj.keys()
                while (keys.hasNext()) {
                    val day = keys.next()
                    val v = dailyObj.optLong(day, 0L)
                    if (v > (importedDaily[day] ?: 0L)) importedDaily[day] = v
                }
            }
            book.copy(
                lastChapterIndex = p.optInt("lastChapterIndex", book.lastChapterIndex),
                lastPageIndex = p.optInt("lastPageIndex", book.lastPageIndex),
                lastTotalPagesInChapter = p.optInt("lastTotalPagesInChapter", book.lastTotalPagesInChapter),
                lastAnchorPath = p.optString("lastAnchorPath", book.lastAnchorPath),
                lastAnchorId = p.optString("lastAnchorId", book.lastAnchorId),
                lastChapterProgress = if (p.has("lastChapterProgress")) {
                    p.optDouble("lastChapterProgress", book.lastChapterProgress).takeIf { it.isFinite() }?.coerceIn(-1.0, 1.0) ?: book.lastChapterProgress
                } else {
                    book.lastChapterProgress
                },
                overallPercent = p.optInt("overallPercent", book.overallPercent),
                isFavorite = p.optBoolean("isFavorite", book.isFavorite),
                rating = p.optInt("rating", book.rating).coerceIn(0, 5),
                readingSeconds = maxOf(book.readingSeconds, p.optLong("readingSeconds", 0L)),
                dailySeconds = importedDaily
            )
        }

        val importedBmArr = root.optJSONArray("bookmarks")
        val mergedBookmarks = currentBookmarks.toMutableList()
        if (importedBmArr != null) {
            val existingIds = mergedBookmarks.map { it.id }.toMutableSet()
            for (i in 0 until importedBmArr.length()) {
                val obj = importedBmArr.optJSONObject(i) ?: continue
                val bm = BookmarkRecord.fromJson(obj)
                if (existingIds.add(bm.id)) mergedBookmarks.add(bm)
            }
        }

        val importedAnnArr = root.optJSONArray("annotations")
        val mergedAnnotations = currentAnnotations.toMutableList()
        if (importedAnnArr != null) {
            val existingIds = mergedAnnotations.map { it.id }.toMutableSet()
            for (i in 0 until importedAnnArr.length()) {
                val obj = importedAnnArr.optJSONObject(i) ?: continue
                val ann = AnnotationRecord.fromJson(obj)
                if (existingIds.add(ann.id)) mergedAnnotations.add(ann)
            }
        }

        val importedGlossArr = root.optJSONArray("glossary")
        val mergedGlossary = currentGlossary.toMutableList()
        if (importedGlossArr != null) {
            val existingIds = mergedGlossary.map { it.id }.toMutableSet()
            for (i in 0 until importedGlossArr.length()) {
                val obj = importedGlossArr.optJSONObject(i) ?: continue
                val rule = GlossaryRuleRecord.fromJson(obj)
                if (existingIds.add(rule.id)) mergedGlossary.add(rule)
            }
        }

        val importedParaArr = root.optJSONArray("paragraphEdits")
        val mergedParaEdits = currentParagraphEdits.toMutableList()
        if (importedParaArr != null) {
            val existingIds = mergedParaEdits.map { it.id }.toMutableSet()
            for (i in 0 until importedParaArr.length()) {
                val obj = importedParaArr.optJSONObject(i) ?: continue
                val edit = ParagraphEditRecord.fromJson(obj)
                if (existingIds.add(edit.id)) mergedParaEdits.add(edit)
            }
        }

        return BackupImportResult(
            books = mergedBooks,
            bookmarks = mergedBookmarks.sortedByDescending { it.createdAtMs },
            prefs = prefs,
            annotations = mergedAnnotations.sortedByDescending { it.createdAtMs },
            glossary = mergedGlossary,
            paragraphEdits = mergedParaEdits.sortedByDescending { it.updatedAtMs }
        )
    }

    private fun writeAtomic(target: File, content: String) {
        val key = target.absolutePath
        val dedupeSmall = isSmallDedupeFile(target)
        synchronized(lockFor(target)) {
            if (dedupeSmall && lastWrittenContent[key] == content && target.isFile) {
                return
            }
            rootDir.mkdirs()
            val tmp = File(rootDir, "${target.name}.tmp")
            val bak = backupFileFor(target)
            tmp.writeText(content)
            if (target.isFile && target.length() > 0L) {
                runCatching { target.copyTo(bak, overwrite = true) }
            }
            if (target.exists() && !target.delete()) {
                target.writeText(content)
                tmp.delete()
                if (dedupeSmall) lastWrittenContent[key] = content
                return
            }
            if (!tmp.renameTo(target)) {
                target.writeText(content)
                tmp.delete()
            }
            if (dedupeSmall) lastWrittenContent[key] = content
        }
    }

    companion object {
        private val SAFE_FILENAME_REGEX = Regex("[^a-zA-Z0-9._-]")
    }
}
