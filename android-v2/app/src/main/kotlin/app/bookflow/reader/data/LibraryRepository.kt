package app.bookflow.reader.data

import app.bookflow.core.epub.EpubArchiveSession
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Atomic JSON file-backed repository under app-private filesDir so imported EPUBs,
 * reading progress, bookmarks, daily reading logs, and v1.6.0 preferences survive restarts.
 */
class LibraryRepository(private val rootDir: File) {

    private val libraryFile = File(rootDir, "library_v2.json")
    private val prefsFile = File(rootDir, "reader_prefs_v2.json")
    private val bookmarksFile = File(rootDir, "bookmarks_v2.json")
    val booksDir = File(rootDir, "books").apply { mkdirs() }
    val coversDir = File(rootDir, "covers").apply { mkdirs() }
    val corpusDir = File(rootDir, "prototype_corpus").apply { mkdirs() }

    fun loadPrefs(): AppReaderPrefs {
        if (!prefsFile.isFile) return AppReaderPrefs()
        return runCatching {
            AppReaderPrefs.fromJson(JSONObject(prefsFile.readText()))
        }.getOrDefault(AppReaderPrefs())
    }

    fun savePrefs(prefs: AppReaderPrefs) {
        writeAtomic(prefsFile, prefs.toJson().toString(2))
    }

    fun loadBooks(): List<LocalBookRecord> {
        if (!libraryFile.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(libraryFile.readText())
            val out = mutableListOf<LocalBookRecord>()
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
        }.getOrDefault(emptyList())
    }

    fun saveBooks(books: List<LocalBookRecord>) {
        val arr = JSONArray()
        books.forEach { arr.put(it.toJson()) }
        writeAtomic(libraryFile, arr.toString(2))
    }

    fun loadBookmarks(): List<BookmarkRecord> {
        if (!bookmarksFile.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(bookmarksFile.readText())
            val out = mutableListOf<BookmarkRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(BookmarkRecord.fromJson(obj))
            }
            out.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveBookmarks(bookmarks: List<BookmarkRecord>) {
        val arr = JSONArray()
        bookmarks.forEach { arr.put(it.toJson()) }
        writeAtomic(bookmarksFile, arr.toString(2))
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
        prefs: AppReaderPrefs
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
                    .put("overallPercent", b.overallPercent)
                    .put("isFavorite", b.isFavorite)
                    .put("rating", b.rating)
                    .put("readingSeconds", b.readingSeconds)
                    .put("dailySeconds", JSONObject(b.dailySeconds))
            )
        }
        root.put("booksProgress", progressArr)
        root.put("bookmarks", JSONArray(bookmarks.map { it.toJson() }))
        root.put("prefs", prefs.toJson())
        return root.toString(2)
    }

    fun importBackupJson(
        jsonText: String,
        currentBooks: List<LocalBookRecord>,
        currentBookmarks: List<BookmarkRecord>
    ): Triple<List<LocalBookRecord>, List<BookmarkRecord>, AppReaderPrefs?> {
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

        return Triple(mergedBooks, mergedBookmarks.sortedByDescending { it.createdAtMs }, prefs)
    }

    private fun writeAtomic(target: File, content: String) {
        rootDir.mkdirs()
        val tmp = File(rootDir, "${target.name}.tmp")
        tmp.writeText(content)
        if (target.exists() && !target.delete()) {
            target.writeText(content)
            tmp.delete()
            return
        }
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            tmp.delete()
        }
    }
}
