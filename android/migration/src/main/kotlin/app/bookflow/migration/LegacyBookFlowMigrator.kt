package app.bookflow.migration

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File

data class LegacyMigrationProgress(
    val statusText: String,
    val processedBooks: Int,
    val totalBooks: Int
)

/**
 * Production v1.6.0 -> v2.0.0 IndexedDB streaming migrator.
 * Reads `bookflow_offline_db` on exact legacy origin `https://localhost` in read-only mode,
 * streams books/chapters/images in bounded chunks, reconstructs & validates EPUB 3.0 files,
 * commits atomically with pre-migration backups & rollback, and NEVER modifies or deletes
 * `bookflow_offline_db`.
 */
class LegacyBookFlowMigrator(
    private val context: Context,
    private val filesDir: File
) {
    private val journalStore = MigrationStateStore(filesDir)
    private val booksDir = File(filesDir, "books").apply { mkdirs() }
    private val coversDir = File(filesDir, "covers").apply { mkdirs() }
    private val fontsDir = File(filesDir, "custom_fonts").apply { mkdirs() }

    fun currentState(): MigrationJournalState = journalStore.load()

    suspend fun runIfNeeded(
        forceRetry: Boolean = false,
        onProgress: (LegacyMigrationProgress) -> Unit = {}
    ): MigrationJournalState {
        val current = journalStore.load()
        if (!forceRetry && (current.phase == MigrationPhase.COMMITTED || current.phase == MigrationPhase.NO_LEGACY_DATA)) {
            return current
        }
        return runMigrationInternal(onProgress)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun runMigrationInternal(
        onProgress: (LegacyMigrationProgress) -> Unit
    ): MigrationJournalState {
        val mainHandler = Handler(Looper.getMainLooper())
        val startState = journalStore.load().let { prev ->
            prev.copy(
                phase = MigrationPhase.IN_PROGRESS,
                attempt = prev.attempt + 1,
                startedAtMs = if (prev.startedAtMs > 0L) prev.startedAtMs else System.currentTimeMillis(),
                updatedAtMs = System.currentTimeMillis(),
                errorDetail = null
            )
        }
        journalStore.save(startState)

        val metaDeferred = CompletableDeferred<JSONObject>()
        var activeBookDeferred: CompletableDeferred<JSONObject>? = null
        val activeChapters = mutableListOf<LegacyChapterPayload>()
        val activeImages = mutableListOf<LegacyImagePayload>()
        var webView: WebView? = null

        fun cleanupWebView() {
            mainHandler.post {
                val wv = webView ?: return@post
                webView = null
                runCatching { wv.evaluateJavascript("window.__bfMigFinish && window.__bfMigFinish()", null) }
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.removeAllViews()
                wv.destroy()
            }
        }

        val initError = withContext(Dispatchers.Main) {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                return@withContext "WEB_MESSAGE_LISTENER unsupported"
            }
            val wv = WebView(context)
            webView = wv
            with(wv.settings) {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
            val assetLoader = WebViewAssetLoader.Builder()
                .setDomain("localhost")
                .setHttpAllowed(false)
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .build()

            WebViewCompat.addWebMessageListener(
                wv,
                "BookFlowLegacyMigrator",
                setOf("https://localhost")
            ) { _, msg, origin: Uri, isMainFrame: Boolean, _ ->
                if (!isMainFrame || origin.toString() != "https://localhost") return@addWebMessageListener
                val raw = msg.data ?: return@addWebMessageListener
                val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@addWebMessageListener
                when (json.optString("type")) {
                    "META", "NO_LEGACY_DATA", "ERROR" -> {
                        if (!metaDeferred.isCompleted) metaDeferred.complete(json)
                    }
                    "BOOK_IMAGE" -> {
                        val imgObj = json.optJSONObject("image") ?: return@addWebMessageListener
                        val b64 = imgObj.optString("base64", "")
                        val bytes = if (b64.isNotEmpty()) {
                            runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrElse { ByteArray(0) }
                        } else {
                            ByteArray(0)
                        }
                        if (bytes.isNotEmpty()) {
                            activeImages.add(
                                LegacyImagePayload(
                                    id = imgObj.optString("id", ""),
                                    href = imgObj.optString("href", ""),
                                    fileName = imgObj.optString("fileName", ""),
                                    mimeType = imgObj.optString("mimeType", "image/jpeg"),
                                    bytes = bytes
                                )
                            )
                        }
                    }
                    "BOOK_CHAPTERS_CHUNK" -> {
                        val arr = json.optJSONArray("chapters") ?: return@addWebMessageListener
                        for (i in 0 until arr.length()) {
                            val ch = arr.optJSONObject(i) ?: continue
                            activeChapters.add(
                                LegacyChapterPayload(
                                    index = ch.optInt("index", 0),
                                    href = ch.optString("href", "chapter.xhtml"),
                                    title = ch.optString("title", "Chapter"),
                                    htmlContent = ch.optString("htmlContent", "")
                                )
                            )
                        }
                    }
                    "BOOK_COMPLETE", "BOOK_ERROR" -> {
                        activeBookDeferred?.complete(json)
                    }
                }
            }

            wv.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    val uri = request.url ?: return null
                    if (uri.scheme != "https" || uri.host != "localhost") {
                        return WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                    }
                    return assetLoader.shouldInterceptRequest(uri)
                }

                override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                    val err = JSONObject().put("type", "ERROR").put("error", "Renderer process gone during migration")
                    if (!metaDeferred.isCompleted) metaDeferred.complete(err)
                    activeBookDeferred?.complete(err)
                    return true
                }
            }

            wv.loadUrl("https://localhost/assets/migration/legacy_migrator.html")
            null
        }

        if (initError != null) {
            val failed = startState.copy(
                phase = MigrationPhase.FAILED,
                updatedAtMs = System.currentTimeMillis(),
                errorDetail = initError
            )
            journalStore.save(failed)
            return failed
        }

        return try {
            val metaMsg = withTimeoutOrNull(12_000L) { metaDeferred.await() }
                ?: run {
                    val failed = startState.copy(
                        phase = MigrationPhase.FAILED,
                        updatedAtMs = System.currentTimeMillis(),
                        errorDetail = "Timed out inspecting legacy IndexedDB"
                    )
                    journalStore.save(failed)
                    return failed
                }

            val msgType = metaMsg.optString("type", "ERROR")
            if (msgType == "NO_LEGACY_DATA") {
                val none = startState.copy(
                    phase = MigrationPhase.NO_LEGACY_DATA,
                    updatedAtMs = System.currentTimeMillis(),
                    errorDetail = null
                )
                journalStore.save(none)
                return none
            }
            if (msgType != "META") {
                val failed = startState.copy(
                    phase = MigrationPhase.FAILED,
                    updatedAtMs = System.currentTimeMillis(),
                    errorDetail = metaMsg.optString("error", "Legacy IndexedDB inspection failed")
                )
                journalStore.save(failed)
                return failed
            }

            val dbVersion = metaMsg.optInt("dbVersion", 0)
            val booksArr = metaMsg.optJSONArray("books") ?: JSONArray()
            val progressByBook = indexJsonByKey(metaMsg.optJSONArray("progress"), "bookId")
            val statsByBook = indexJsonByKey(metaMsg.optJSONArray("stats"), "bookId")
            val bookmarksArr = metaMsg.optJSONArray("bookmarks") ?: JSONArray()
            val annotationsArr = metaMsg.optJSONArray("annotations") ?: JSONArray()
            val glossaryArr = metaMsg.optJSONArray("glossary") ?: JSONArray()
            val settingsObj = metaMsg.optJSONObject("settings")

            if (booksArr.length() == 0 && bookmarksArr.length() == 0 && annotationsArr.length() == 0 && glossaryArr.length() == 0 && settingsObj == null) {
                val none = startState.copy(
                    phase = MigrationPhase.NO_LEGACY_DATA,
                    legacyDbVersion = dbVersion,
                    updatedAtMs = System.currentTimeMillis()
                )
                journalStore.save(none)
                return none
            }

            val expectedCounts = mapOf(
                "books" to booksArr.length(),
                "bookmarks" to bookmarksArr.length(),
                "annotations" to annotationsArr.length(),
                "glossary" to glossaryArr.length()
            )
            journalStore.save(startState.copy(legacyDbVersion = dbVersion, expectedCounts = expectedCounts))

            val migratedBooks = mutableListOf<JSONObject>()
            val completedIds = startState.completedBookIds.toMutableSet()
            val failedIds = linkedSetOf<String>()

            for (i in 0 until booksArr.length()) {
                val b = booksArr.optJSONObject(i) ?: continue
                val id = b.optString("id", "").trim()
                if (id.isBlank()) continue
                val title = b.optString("title", "Untitled Book")
                onProgress(LegacyMigrationProgress("Migrating $title...", i, booksArr.length()))

                val meta = LegacyBookMetaPayload(
                    id = id,
                    title = title,
                    author = b.optString("author", "Unknown Author"),
                    description = b.optString("description", ""),
                    coverUrl = b.optString("coverUrl", ""),
                    chapterCount = b.optInt("chapterCount", 1),
                    fileSizeBytes = b.optLong("fileSizeBytes", 0L),
                    addedAt = b.optLong("addedAt", System.currentTimeMillis()),
                    lastReadAt = b.optLong("lastReadAt", 0L),
                    isSample = b.optBoolean("isSample", false),
                    category = b.optString("category", ""),
                    series = b.optString("series", ""),
                    tags = buildList {
                        val tArr = b.optJSONArray("tags")
                        if (tArr != null) {
                            for (t in 0 until tArr.length()) {
                                val s = tArr.optString(t, "").trim()
                                if (s.isNotEmpty()) add(s)
                            }
                        }
                    },
                    language = b.optString("language", "en"),
                    embeddedCss = b.optString("embeddedCss", "")
                )

                val safeBookId = id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val targetEpub = File(booksDir, "migrated_$safeBookId.epub")
                var coverPath: String? = null

                // Resume skip if already reconstructed & valid from interrupted attempt
                val alreadyBuilt = completedIds.contains(id) && targetEpub.isFile && targetEpub.length() > 0L
                if (alreadyBuilt) {
                    coverPath = listOf("jpg", "jpeg", "png", "webp", "gif")
                        .asSequence()
                        .map { ext -> File(coversDir, "$safeBookId.$ext") }
                        .firstOrNull { it.isFile && it.length() > 0L }
                        ?.absolutePath
                } else {
                    activeChapters.clear()
                    activeImages.clear()
                    val bookDone = CompletableDeferred<JSONObject>()
                    activeBookDeferred = bookDone
                    withContext(Dispatchers.Main) {
                        val jsId = JSONObject.quote(id)
                        val reqId = JSONObject.quote("req-$i")
                        webView?.evaluateJavascript("window.__bfMigFetchBook($jsId, $reqId);", null)
                    }
                    val res = withTimeoutOrNull(45_000L) { bookDone.await() }
                    activeBookDeferred = null

                    if (res == null || res.optString("type") != "BOOK_COMPLETE") {
                        failedIds.add(id)
                        continue
                    }

                    coverPath = withContext(Dispatchers.IO) {
                        runCatching {
                            LegacyEpubReconstructor.buildAndValidateEpub(
                                meta = meta,
                                chapters = activeChapters.toList(),
                                images = activeImages.toList(),
                                outputFile = targetEpub,
                                coversDir = coversDir
                            )
                        }.getOrElse {
                            failedIds.add(id)
                            null
                        }
                    }
                    activeChapters.clear()
                    activeImages.clear()
                    if (failedIds.contains(id)) continue
                    completedIds.add(id)
                    journalStore.save(
                        startState.copy(
                            legacyDbVersion = dbVersion,
                            expectedCounts = expectedCounts,
                            completedBookIds = completedIds,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                }

                migratedBooks.add(
                    LegacyDataMapper.mapLegacyBookToV2Json(
                        meta = meta,
                        epubFilePath = targetEpub.absolutePath,
                        coverPath = coverPath,
                        progressObj = progressByBook[id],
                        statsObj = statsByBook[id]
                    )
                )
            }

            val migratedBookmarks = mutableListOf<JSONObject>()
            for (i in 0 until bookmarksArr.length()) {
                bookmarksArr.optJSONObject(i)?.let { bm ->
                    if (bm.optString("id").isNotBlank()) {
                        migratedBookmarks.add(LegacyDataMapper.mapLegacyBookmarkToV2Json(bm))
                    }
                }
            }

            val migratedAnnotations = mutableListOf<JSONObject>()
            for (i in 0 until annotationsArr.length()) {
                annotationsArr.optJSONObject(i)?.let { ann ->
                    if (ann.optString("id").isNotBlank()) {
                        migratedAnnotations.add(LegacyDataMapper.mapLegacyAnnotationToV2Json(ann))
                    }
                }
            }

            val migratedGlossary = mutableListOf<JSONObject>()
            for (i in 0 until glossaryArr.length()) {
                glossaryArr.optJSONObject(i)?.let { gl ->
                    if (gl.optString("id").isNotBlank()) {
                        migratedGlossary.add(LegacyDataMapper.mapLegacyGlossaryToV2Json(gl))
                    }
                }
            }

            val existingPrefsObj = File(filesDir, "reader_prefs_v2.json").takeIf { it.isFile }?.let { f ->
                runCatching { JSONObject(f.readText()) }.getOrNull()
            }
            val mappedPrefs = settingsObj?.let {
                LegacyDataMapper.mapLegacySettingsToV2PrefsJson(it, fontsDir, existingPrefsObj)
            }

            val committer = LegacyMigrationCommitter(filesDir)
            withContext(Dispatchers.IO) {
                committer.commitValidatedMigration(
                    legacyDbVersion = dbVersion,
                    migratedBooks = migratedBooks,
                    migratedBookmarks = migratedBookmarks,
                    migratedAnnotations = migratedAnnotations,
                    migratedGlossary = migratedGlossary,
                    migratedPrefs = mappedPrefs,
                    expectedCounts = expectedCounts,
                    failedBookIds = failedIds
                )
            }
        } catch (t: Throwable) {
            val rolled = if (journalStore.hasBackups()) {
                journalStore.rollbackFromBackups(t.message ?: "Migration exception")
            } else {
                startState.copy(
                    phase = MigrationPhase.FAILED,
                    updatedAtMs = System.currentTimeMillis(),
                    errorDetail = t.message
                ).also { journalStore.save(it) }
            }
            rolled
        } finally {
            cleanupWebView()
        }
    }

    private fun indexJsonByKey(arr: JSONArray?, key: String): Map<String, JSONObject> {
        if (arr == null) return emptyMap()
        val out = linkedMapOf<String, JSONObject>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val k = obj.optString(key, "")
            if (k.isNotBlank()) out[k] = obj
        }
        return out
    }
}
