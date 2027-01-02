package app.bookflow.reader.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.view.ActionMode
import android.view.Choreographer
import android.view.Menu
import android.view.MenuInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.PopupMenu
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.epub.ArchivePathGuard
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.XhtmlPreparedDocument
import app.bookflow.core.model.DurableAnchor
import app.bookflow.core.model.PageHint
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.ReaderSettings
import app.bookflow.reader.style.ReaderStyleEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class SelectionBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class SelectionParagraphInfo(
    val elementPath: String,
    val originalText: String,
    val currentText: String
)

interface ReaderWebViewCallbacks {
    fun onDocumentReady(sessionId: String)
    fun onLayoutMeasured(
        sessionId: String,
        mode: PaginationMode,
        layoutVersion: Int,
        pageCount: Int,
        currentPage: Int,
        viewportWidth: Int,
        viewportHeight: Int,
        pageBreaksY: List<Int>,
        measureMs: Double
    )
    fun onLocationUpdated(sessionId: String, anchor: DurableAnchor, pageHint: PageHint?)
    fun onSelectionChanged(
        sessionId: String,
        active: Boolean,
        selectedText: String,
        bounds: SelectionBounds? = null,
        paragraph: SelectionParagraphInfo? = null
    )
    fun onAnnotationTapped(annotationId: String) {}
    fun onFootnoteLinkTapped(
        href: String,
        label: String,
        inlineFootnoteHtml: String?,
        bounds: SelectionBounds? = null
    ) {}
    fun onImageLongPressed(src: String, alt: String, caption: String) {}
    fun onEditProvenanceTapped(kind: String, id: String, original: String, current: String) {}
    fun onTtsAnchorRect(topRatio: Float, bottomRatio: Float) {}
    fun onEpubCssInspected(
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
    ) {}
    fun onInternalLinkTapped(href: String)
    fun onExternalLinkBlocked(url: String)
    fun onRendererCrashed(didCrash: Boolean)
    fun onBridgeError(code: String)
}

/**
 * Owns the single WebView rendering surface for BookFlow 2.0.
 * Enforces virtual origin isolation, CSP, session-scoped stale-callback protection,
 * remote request blocking, WebMessageCompat bridge, deterministic style replay, and crash recovery.
 */
class ReaderWebViewOwner(
    private val context: Context,
    private val perfRecorder: PerfRecorder,
    private val callbacks: ReaderWebViewCallbacks
) {
    private data class PendingStyleCommand(
        val settings: ReaderSettings,
        val styleVersion: Int,
        val targetPage: Int?,
        val scrollToEnd: Boolean
    )

    private val random = SecureRandom()
    private val bundledFontsCss: String by lazy { ReaderStyleEngine.buildFontFaceCss() }

    var webView: WebView? = null
        private set

    @Volatile
    var activeSessionId: String = newSessionId()
        private set

    @Volatile
    private var activeNonce: String = newNonce()
    @Volatile
    private var activeArchive: EpubArchiveSession? = null
    private var replyProxy: JavaScriptReplyProxy? = null
    private var selectionActiveFlag: Boolean = false
    private var documentReadyForSession: Boolean = false
    private var pendingResetScrollOnCommit: Boolean = false
    private var pendingStyleCommand: PendingStyleCommand? = null
    private val stageACacheLock = Any()
    private val stageACache = object : LinkedHashMap<String, String>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            return size > 4
        }
    }

    @Volatile
    var activeTextZoomPercent: Int = 100
        private set

    val isSelectionActive: Boolean
        get() = selectionActiveFlag

    fun syncTextZoomFromConfig(targetContext: Context = context): Int {
        val sysScale = targetContext.resources.configuration.fontScale.coerceIn(0.75f, 1.35f)
        val zoomPct = Math.round(sysScale * 100f).coerceIn(75, 135)
        activeTextZoomPercent = zoomPct
        webView?.settings?.let { ws ->
            if (ws.textZoom != zoomPct) {
                ws.textZoom = zoomPct
            }
        }
        return zoomPct
    }

    fun getWebViewPackageVersion(): String {
        val pkg = WebViewCompat.getCurrentWebViewPackage(context)
        return pkg?.let { "${it.packageName} ${it.versionName}" } ?: "unknown"
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun createWebView(containerContext: Context): WebView {
        destroy()
        val wv = BookFlowWebView(containerContext).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFocusable = true
            isFocusableInTouchMode = true
        }

        with(wv.settings) {
            // Required strictly for the bundled, CSP-nonce-verified reader_runtime.js.
            // Publisher scripts are stripped and blocked by Content-Security-Policy.
            javaScriptEnabled = true
            javaScriptCanOpenWindowsAutomatically = false
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            domStorageEnabled = false
            @Suppress("DEPRECATION")
            databaseEnabled = false
            // Chapter HTML strictly returns Cache-Control: no-store while immutable app fonts & runtime JS are cached.
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = true
            // Exact CSS-pixel 1:1 viewport fidelity while aligning font zoom to Android system fontScale
            useWideViewPort = true
            loadWithOverviewMode = false
            layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
            textZoom = syncTextZoomFromConfig(containerContext)
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                @Suppress("DEPRECATION")
                WebSettingsCompat.setForceDark(this, WebSettingsCompat.FORCE_DARK_OFF)
            }
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(this, false)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // BookFlow declares zero INTERNET permission, so Safe Browsing cannot run.
                safeBrowsingEnabled = false
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            wv.isForceDarkAllowed = false
        }

        configureBridge(wv)
        wv.webViewClient = createWebViewClient()
        webView = wv
        return wv
    }

    fun bindArchiveSession(session: EpubArchiveSession?): String {
        if (activeArchive !== session) {
            synchronized(stageACacheLock) {
                stageACache.clear()
            }
        }
        activeArchive = session
        activeSessionId = newSessionId()
        activeNonce = newNonce()
        replyProxy = null
        selectionActiveFlag = false
        documentReadyForSession = false
        pendingStyleCommand = null
        return activeSessionId
    }

    fun loadChapter(spineIndex: Int) {
        val archive = activeArchive ?: return
        val item = archive.manifest.spine.getOrNull(spineIndex) ?: return
        val wv = webView ?: return
        syncTextZoomFromConfig(wv.context)
        activeSessionId = newSessionId()
        activeNonce = newNonce()
        replyProxy = null
        selectionActiveFlag = false
        documentReadyForSession = false
        pendingResetScrollOnCommit = true
        pendingStyleCommand = null
        wv.loadUrl(VirtualOriginConfig.chapterUrl(activeSessionId, item.href))
    }

    fun applyStyle(
        settings: ReaderSettings,
        styleVersion: Int,
        targetPage: Int? = null,
        scrollToEnd: Boolean = false
    ) {
        val cmd = PendingStyleCommand(settings, styleVersion, targetPage, scrollToEnd)
        if (!documentReadyForSession) {
            pendingStyleCommand = cmd
            return
        }
        pendingStyleCommand = null
        val payload = ReaderStyleEngine.buildApplyStylePayload(settings, styleVersion, targetPage, scrollToEnd)
        sendCommand("applyStyle", payload)
    }

    fun requestMeasure(targetPage: Int? = null) {
        val payload = JSONObject()
        if (targetPage != null) payload.put("targetPage", targetPage)
        sendCommand("measure", payload)
    }

    fun goToPageJs(index: Int) {
        sendCommand("goToPage", JSONObject().put("index", index))
    }

    fun goToChapterEndVertical() {
        sendCommand("goToEnd", JSONObject())
    }

    fun clearSelection() {
        selectionActiveFlag = false
        sendCommand("clearSelection", JSONObject())
    }

    fun triggerChapterReveal(forward: Boolean, durationMs: Int) {
        sendCommand(
            "chapterEnter",
            JSONObject()
                .put("forward", forward)
                .put("durationMs", durationMs.coerceIn(150, 1200))
        )
    }

    fun updateTtsHighlight(
        elementId: String?,
        elementPath: String,
        text: String,
        wordStart: Int,
        wordEnd: Int,
        followScroll: Boolean = true,
        chunkOffsetHint: Int = -1,
        isSubChunk: Boolean = false
    ) {
        val payload = JSONObject().apply {
            put("active", true)
            if (!elementId.isNullOrBlank()) put("elementId", elementId)
            put("elementPath", elementPath)
            put("text", text.take(4000))
            put("wordStart", wordStart)
            put("wordEnd", wordEnd)
            put("followScroll", followScroll)
            if (chunkOffsetHint >= 0) put("chunkOffsetHint", chunkOffsetHint)
            if (isSubChunk) put("isSubChunk", true)
        }
        sendCommand("ttsHighlight", payload)
    }

    fun clearTtsHighlight() {
        sendCommand("ttsHighlight", JSONObject().put("active", false))
    }

    fun goToAnchor(anchor: DurableAnchor, fragment: String? = null, alignStart: Boolean = false) {
        val payload = JSONObject().apply {
            put("elementPath", anchor.elementPath)
            if (anchor.elementId != null) put("elementId", anchor.elementId)
            put("chapterProgress", anchor.chapterProgress)
            if (!fragment.isNullOrBlank()) put("fragment", fragment)
            if (alignStart) put("align", "start")
        }
        sendCommand("goToAnchor", payload)
    }

    /**
     * Computes a non-negative, overflow-safe horizontal pixel offset for native WebView paging.
     */
    private fun computeNativePageScrollOffsetX(pageIndex: Int, viewportWidthPx: Int): Int {
        if (viewportWidthPx <= 0 || pageIndex <= 0) return 0
        val raw = pageIndex.toLong() * viewportWidthPx.toLong()
        return raw.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    }

    /**
     * Native scroll without JS round-trip for Prototype A (Native Scroll).
     */
    fun scrollToPageNative(pageIndex: Int, viewportWidthPx: Int) {
        val wv = webView ?: return
        val effectiveWidth = wv.width.takeIf { it > 0 } ?: viewportWidthPx
        if (effectiveWidth <= 0) return
        val targetX = computeNativePageScrollOffsetX(pageIndex, effectiveWidth)
        wv.scrollTo(targetX, 0)
    }

    /**
     * Invokes [onReady] once local/embedded fonts settle and Chromium commits and draws the current
     * DOM/scroll visual state, with a bounded timeout fallback so held transitions never stall.
     */
    fun whenNextVisualFrameReady(timeoutMs: Long = 180L, onReady: () -> Unit) {
        val wv = webView
        if (wv == null) {
            onReady()
            return
        }
        val fired = AtomicBoolean(false)
        val finish: () -> Unit = {
            if (fired.compareAndSet(false, true)) {
                onReady()
            }
        }
        wv.postDelayed(finish, timeoutMs.coerceAtLeast(32L))
        val scheduleVisualCommit: () -> Unit = {
            if (!fired.get()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    wv.postVisualStateCallback(
                        System.nanoTime(),
                        object : WebView.VisualStateCallback() {
                            override fun onComplete(requestId: Long) {
                                if (!fired.get()) {
                                    Choreographer.getInstance().postFrameCallback { finish() }
                                }
                            }
                        }
                    )
                } else {
                    Choreographer.getInstance().postFrameCallback { finish() }
                }
            }
        }
        wv.post {
            if (fired.get()) return@post
            runCatching {
                wv.evaluateJavascript(
                    "(document.fonts && document.fonts.status === 'loading') ? 'loading' : 'ready'"
                ) { state ->
                    if (fired.get()) return@evaluateJavascript
                    if (state != null && state.contains("loading")) {
                        wv.postDelayed({ scheduleVisualCommit() }, 36L)
                    } else {
                        scheduleVisualCommit()
                    }
                }
            }.onFailure {
                scheduleVisualCommit()
            }
        }
    }

    fun sendCommand(type: String, payload: JSONObject) {
        val wv = webView ?: return
        val msg = JSONObject().apply {
            put("sessionId", activeSessionId)
            put("type", type)
            put("payload", payload)
        }.toString()

        val dispatch: () -> Unit = {
            val proxy = replyProxy
            if (proxy != null && WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                proxy.postMessage(msg)
            } else {
                val escaped = JSONObject.quote(msg)
                wv.evaluateJavascript("window.postMessage($escaped, '${VirtualOriginConfig.ORIGIN}');", null)
            }
        }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            dispatch()
        } else {
            wv.post(dispatch)
        }
    }

    /**
     * Pre-sanitizes and caches Stage A HTML for an adjacent chapter on a daemon thread,
     * skipping work when already cached or when the device reports low memory.
     */
    private val prefetchInFlight = ConcurrentHashMap.newKeySet<String>()
    private val prefetchExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "bf-prefetch").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY
        }
    }

    fun prefetchChapter(spineIndex: Int) {
        val archive = activeArchive ?: return
        val item = archive.manifest.spine.getOrNull(spineIndex) ?: return
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        if (am != null) {
            val info = android.app.ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            if (info.lowMemory) return
        }
        val safePath = runCatching { ArchivePathGuard.normalize(item.href) }.getOrNull() ?: return
        val cacheKey = "${archive.manifest.fileSha256}|$safePath|${archive.manifest.language}"
        val alreadyCached = synchronized(stageACacheLock) { stageACache.containsKey(cacheKey) }
        if (alreadyCached || !prefetchInFlight.add(cacheKey)) return
        val lang = archive.manifest.language
        runCatching {
            prefetchExecutor.execute {
                try {
                    if (activeArchive !== archive) return@execute
                    val bytes = archive.useRetained { it.readEntryBytes(safePath) } ?: return@execute
                    val freshStageA = XhtmlPreparedDocument.sanitizeStageA(
                        rawXhtml = bytes.decodeToString(),
                        language = lang
                    )
                    synchronized(stageACacheLock) {
                        if (activeArchive === archive) {
                            stageACache[cacheKey] = freshStageA
                        }
                    }
                } catch (_: Throwable) {
                    // Best-effort prefetch; foreground load reports real errors.
                } finally {
                    prefetchInFlight.remove(cacheKey)
                }
            }
        }.onFailure {
            prefetchInFlight.remove(cacheKey)
        }
    }

    fun onTrimMemory() {
        synchronized(stageACacheLock) {
            stageACache.clear()
        }
        webView?.clearCache(false)
    }

    fun destroy() {
        prefetchExecutor.shutdownNow()
        prefetchInFlight.clear()
        synchronized(stageACacheLock) {
            stageACache.clear()
        }
        replyProxy = null
        documentReadyForSession = false
        pendingStyleCommand = null
        webView?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.loadUrl("about:blank")
            wv.clearHistory()
            wv.removeAllViews()
            wv.destroy()
        }
        webView = null
    }

    private fun configureBridge(wv: WebView) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(
                wv,
                "BookFlowBridge",
                setOf(VirtualOriginConfig.ORIGIN)
            ) { _, message: WebMessageCompat, sourceOrigin: Uri, isMainFrame: Boolean, proxy ->
                if (!isMainFrame || sourceOrigin.toString() != VirtualOriginConfig.ORIGIN) {
                    return@addWebMessageListener
                }
                replyProxy = proxy
                val raw = message.data ?: return@addWebMessageListener
                handleIncomingMessage(raw)
            }
        }
    }

    private fun handleIncomingMessage(rawJson: String) {
        if (rawJson.length > 1_048_576) return
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return
        val msgSession = root.optString("sessionId", "")
        if (msgSession != activeSessionId) return

        val type = root.optString("type", "")
        val payload = root.optJSONObject("payload") ?: JSONObject()

        when (type) {
            "ready" -> {
                documentReadyForSession = true
                if (pendingResetScrollOnCommit) {
                    pendingResetScrollOnCommit = false
                    webView?.scrollTo(0, 0)
                }
                val buffered = pendingStyleCommand
                pendingStyleCommand = null
                callbacks.onDocumentReady(msgSession)
                if (buffered != null) {
                    applyStyle(buffered.settings, buffered.styleVersion, buffered.targetPage, buffered.scrollToEnd)
                }
            }
            "layout" -> {
                val modeStr = payload.optString("mode", PaginationMode.VERTICAL_SCROLL.wireName)
                val mode = PaginationMode.fromWireName(modeStr)
                val breaksArr: JSONArray? = payload.optJSONArray("pageBreaksY")
                val breaks = mutableListOf<Int>()
                if (breaksArr != null) {
                    for (i in 0 until breaksArr.length()) {
                        breaks.add(breaksArr.optInt(i, 0))
                    }
                }
                val measureMs = payload.optDouble("measureMs", 0.0)
                perfRecorder.recordLayoutMeasureMs(measureMs)
                if (payload.has("layoutCacheHit")) {
                    perfRecorder.recordLayoutCacheHit(payload.optBoolean("layoutCacheHit", false))
                }
                callbacks.onLayoutMeasured(
                    sessionId = msgSession,
                    mode = mode,
                    layoutVersion = payload.optInt("layoutVersion", 1),
                    pageCount = payload.optInt("pageCount", 1).coerceAtLeast(1),
                    currentPage = payload.optInt("currentPage", 0).coerceAtLeast(0),
                    viewportWidth = payload.optInt("viewportWidth", 360),
                    viewportHeight = payload.optInt("viewportHeight", 640),
                    pageBreaksY = breaks,
                    measureMs = measureMs
                )
            }
            "location" -> {
                val anchorObj = payload.optJSONObject("anchor") ?: return
                val anchor = DurableAnchor(
                    elementPath = anchorObj.optString("elementPath", "root").take(256),
                    elementId = anchorObj.optString("elementId", "").ifBlank { null },
                    textOffset = anchorObj.optInt("textOffset", 0).coerceAtLeast(0),
                    quotePrefix = anchorObj.optString("quotePrefix", "").take(96),
                    quoteExact = anchorObj.optString("quoteExact", "").take(128),
                    quoteSuffix = anchorObj.optString("quoteSuffix", "").take(96),
                    chapterProgress = anchorObj.optDouble("chapterProgress", 0.0).coerceIn(0.0, 1.0)
                )
                val hintObj = payload.optJSONObject("pageHint")
                val hint = hintObj?.let {
                    PageHint(
                        index = it.optInt("index", 0).coerceAtLeast(0),
                        pageCount = it.optInt("pageCount", 1).coerceAtLeast(1),
                        layoutVersion = it.optInt("layoutVersion", 1),
                        viewportWidth = it.optInt("viewportWidth", 360),
                        viewportHeight = it.optInt("viewportHeight", 640)
                    )
                }
                callbacks.onLocationUpdated(msgSession, anchor, hint)
            }
            "selection" -> {
                val active = payload.optBoolean("active", false)
                selectionActiveFlag = active
                val rectObj = payload.optJSONObject("rect")
                val bounds = if (rectObj != null) {
                    SelectionBounds(
                        left = rectObj.optDouble("left", 0.0).toFloat(),
                        top = rectObj.optDouble("top", 0.0).toFloat(),
                        right = rectObj.optDouble("right", 0.0).toFloat(),
                        bottom = rectObj.optDouble("bottom", 0.0).toFloat()
                    )
                } else null
                val paraObj = payload.optJSONObject("paragraph")
                val paraInfo = if (active && paraObj != null) {
                    val orig = paraObj.optString("originalText", "")
                    val cur = paraObj.optString("currentText", "")
                    if (orig.isNotBlank() || cur.isNotBlank()) {
                        SelectionParagraphInfo(
                            elementPath = paraObj.optString("elementPath", "root").ifBlank { "root" },
                            originalText = orig,
                            currentText = cur
                        )
                    } else null
                } else null
                callbacks.onSelectionChanged(msgSession, active, payload.optString("text", ""), bounds, paraInfo)
            }
            "annotationTapped" -> {
                val annId = payload.optString("id", "").ifBlank { return }
                callbacks.onAnnotationTapped(annId)
            }
            "footnoteTapped" -> {
                val href = payload.optString("href", "")
                val label = payload.optString("label", "Footnote")
                val inlineHtml = payload.optString("inlineHtml", "").ifBlank { null }
                val b = payload.optJSONObject("bounds")
                val bounds = if (b != null) {
                    SelectionBounds(
                        left = b.optDouble("left", 0.0).toFloat(),
                        top = b.optDouble("top", 0.0).toFloat(),
                        right = b.optDouble("right", 0.0).toFloat(),
                        bottom = b.optDouble("bottom", 0.0).toFloat()
                    )
                } else null
                callbacks.onFootnoteLinkTapped(href, label, inlineHtml, bounds)
            }
            "epubCss" -> {
                callbacks.onEpubCssInspected(
                    sessionId = msgSession,
                    hasProse = payload.optBoolean("hasProse", false),
                    fontSizePx = payload.optInt("fontSizePx", 18).coerceIn(10, 36),
                    fontWeight = payload.optInt("fontWeight", 400).coerceIn(300, 800),
                    fontItalic = payload.optBoolean("fontItalic", false),
                    fontUnderline = payload.optBoolean("fontUnderline", false),
                    textShadow = payload.optBoolean("textShadow", false),
                    lineHeight = payload.optDouble("lineHeight", 1.7).toFloat().coerceIn(1.0f, 3.0f),
                    paragraphSpacingEm = payload.optDouble("paragraphSpacingEm", 1.15).toFloat().coerceIn(0f, 3.0f),
                    letterSpacingEm = payload.optDouble("letterSpacingEm", 0.0).toFloat().coerceIn(-0.05f, 0.5f),
                    textAlign = payload.optString("textAlign", "epub-default"),
                    hyphenation = payload.optBoolean("hyphenation", false),
                    zoomScale = payload.optDouble("zoomScale", 1.0).toFloat().coerceIn(0.5f, 2.0f)
                )
            }
            "imageLongPressed" -> {
                val src = payload.optString("src", "").take(1024).ifBlank { return }
                val alt = payload.optString("alt", "").take(320)
                val caption = payload.optString("caption", "").take(640)
                callbacks.onImageLongPressed(src, alt, caption)
            }
            "editProvenance" -> {
                val kind = payload.optString("kind", "").take(24).ifBlank { return }
                val id = payload.optString("id", "").take(128).ifBlank { return }
                val orig = payload.optString("original", "").take(640)
                val cur = payload.optString("current", "").take(640)
                callbacks.onEditProvenanceTapped(kind, id, orig, cur)
            }
            "fontsSettled" -> {
                // Layout remeasure is emitted immediately before fontsSettled in readerRuntime.ts.
                Unit
            }
            "ttsAnchorRect" -> {
                val top = payload.optDouble("top", -1.0).toFloat()
                val bottom = payload.optDouble("bottom", top.toDouble()).toFloat()
                if (top.isFinite() && bottom.isFinite() && top in 0f..1f && bottom in 0f..1f) {
                    callbacks.onTtsAnchorRect(top, bottom.coerceAtLeast(top))
                }
            }
            "error" -> callbacks.onBridgeError(payload.optString("code", "UNKNOWN"))
        }
    }

    private fun createWebViewClient(): WebViewClient = object : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest
        ): WebResourceResponse? {
            val uri = request.url ?: return blockedResponse()
            if (uri.scheme != VirtualOriginConfig.SCHEME || uri.host != VirtualOriginConfig.HOST) {
                perfRecorder.incrementBlockedRemote()
                return blockedResponse()
            }
            val encodedPath = uri.encodedPath ?: return notFoundResponse()
            return when {
                encodedPath == "/_app/runtime/reader_runtime.js" -> serveAppAsset(
                    "runtime/reader_runtime.js",
                    "application/javascript"
                )
                encodedPath == "/_app/runtime/reader_images.js" -> serveAppAsset(
                    "runtime/reader_images.js",
                    "application/javascript"
                )
                encodedPath == "/_app/runtime/reader_extras.js" -> serveAppAsset(
                    "runtime/reader_extras.js",
                    "application/javascript"
                )
                encodedPath.startsWith("/_app/fonts/") -> {
                    val fontFile = encodedPath.removePrefix("/_app/fonts/")
                    if (fontFile.contains("..") || fontFile.contains('/')) {
                        blockedResponse()
                    } else {
                        serveAppAsset("fonts/$fontFile", "font/woff2")
                    }
                }
                encodedPath.startsWith("/book/") -> serveBookResource(encodedPath.removePrefix("/book/"))
                else -> notFoundResponse()
            }
        }

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest): Boolean {
            val uri = request.url ?: return true
            if (uri.scheme == VirtualOriginConfig.SCHEME && uri.host == VirtualOriginConfig.HOST) {
                val path = uri.encodedPath.orEmpty()
                val prefix = "/book/$activeSessionId/"
                if (path.startsWith(prefix)) {
                    val relative = path.removePrefix(prefix) +
                        (uri.fragment?.let { "#$it" } ?: "")
                    callbacks.onInternalLinkTapped(relative)
                }
                return true
            }
            callbacks.onExternalLinkBlocked(uri.toString())
            return true
        }

        override fun onPageCommitVisible(view: WebView?, url: String?) {
            super.onPageCommitVisible(view, url)
            if (pendingResetScrollOnCommit) {
                pendingResetScrollOnCommit = false
                view?.scrollTo(0, 0)
            }
        }

        override fun onRenderProcessGone(
            view: WebView?,
            detail: RenderProcessGoneDetail?
        ): Boolean {
            val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                detail?.didCrash() ?: true
            } else {
                true
            }
            callbacks.onRendererCrashed(didCrash)
            return true
        }
    }

    private fun serveAppAsset(assetPath: String, mimeType: String): WebResourceResponse {
        return try {
            val stream = context.assets.open(assetPath)
            WebResourceResponse(
                mimeType,
                null,
                200,
                "OK",
                mapOf("Cache-Control" to "public, max-age=86400, immutable"),
                stream
            )
        } catch (_: Throwable) {
            notFoundResponse()
        }
    }

    private fun serveBookResource(sessionAndPath: String): WebResourceResponse {
        val slash = sessionAndPath.indexOf('/')
        if (slash <= 0) return notFoundResponse()
        val reqSession = sessionAndPath.substring(0, slash)
        if (reqSession != activeSessionId) return blockedResponse()
        val rawResourcePath = sessionAndPath.substring(slash + 1)

        val archive = activeArchive ?: return notFoundResponse()
        val safePath = runCatching { ArchivePathGuard.normalize(rawResourcePath) }.getOrNull()
            ?: return blockedResponse()
        val mime = VirtualOriginConfig.mimeTypeForPath(safePath)
        if (mime != "application/xhtml+xml" && mime != "text/html") {
            val stream = runCatching { archive.openEntryStream(safePath) }.getOrNull()
            if (stream != null) {
                return WebResourceResponse(
                    mime,
                    null,
                    200,
                    "OK",
                    mapOf("Cache-Control" to "private, max-age=3600"),
                    stream
                )
            }
        }

        if (mime == "application/xhtml+xml" || mime == "text/html") {
            val tStartNs = System.nanoTime()
            val cacheKey = "${archive.manifest.fileSha256}|$safePath|${archive.manifest.language}"
            var cacheHit = false
            var stageAHtml = synchronized(stageACacheLock) {
                stageACache[cacheKey]?.also { cacheHit = true }
            }
            val sanitizeMs = if (stageAHtml == null) {
                val bytes = runCatching {
                    archive.useRetained { it.readEntryBytes(safePath) }
                }.getOrNull() ?: return notFoundResponse()
                val tSanStart = System.nanoTime()
                val freshStageA = XhtmlPreparedDocument.sanitizeStageA(
                    rawXhtml = bytes.decodeToString(),
                    language = archive.manifest.language
                )
                val elapsed = (System.nanoTime() - tSanStart) / 1_000_000.0
                synchronized(stageACacheLock) {
                    stageACache[cacheKey] = freshStageA
                }
                stageAHtml = freshStageA
                elapsed
            } else {
                0.0
            }

            val dir = if (safePath.contains('/')) {
                safePath.substringBeforeLast('/')
                    .split('/')
                    .filter { it.isNotEmpty() }
                    .joinToString("/") { Uri.encode(it) } + "/"
            } else {
                ""
            }
            val tInjectStart = System.nanoTime()
            val resolvedStageAHtml = stageAHtml ?: return notFoundResponse()
            val prepared = XhtmlPreparedDocument.injectRuntimeEnvelope(
                stageAHtml = resolvedStageAHtml,
                sessionId = activeSessionId,
                nonce = activeNonce,
                chapterBaseUrl = "${VirtualOriginConfig.ORIGIN}/book/$activeSessionId/$dir",
                bundledFontsCss = bundledFontsCss
            )
            val injectMs = (System.nanoTime() - tInjectStart) / 1_000_000.0
            val totalMs = (System.nanoTime() - tStartNs) / 1_000_000.0
            perfRecorder.recordChapterPrepare(
                totalMs = totalMs,
                sanitizeMs = sanitizeMs,
                injectMs = injectMs,
                cacheHit = cacheHit
            )
            return WebResourceResponse(
                "text/html",
                "UTF-8",
                200,
                "OK",
                mapOf(
                    "Content-Security-Policy" to XhtmlPreparedDocument.buildCspHeader(activeNonce),
                    "Cache-Control" to "no-store"
                ),
                ByteArrayInputStream(prepared.toByteArray(Charsets.UTF_8))
            )
        }

        val bytes = runCatching {
            archive.useRetained { it.readEntryBytes(safePath) }
        }.getOrNull() ?: return notFoundResponse()
        return WebResourceResponse(
            mime,
            null,
            200,
            "OK",
            mapOf("Cache-Control" to "private, max-age=3600"),
            ByteArrayInputStream(bytes)
        )
    }

    private fun blockedResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "UTF-8",
        403,
        "Forbidden",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )

    private fun notFoundResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "UTF-8",
        404,
        "Not Found",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )

    private fun newSessionId(): String = UUID.randomUUID().toString()

    private fun newNonce(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    /**
     * Suppresses Android's native floating WebView text-selection ActionMode bar while preserving
     * Chromium selection state and drag handles so only BookFlow's anchored context menu is displayed.
     */
    private class BookFlowWebView(context: Context) : WebView(context) {
        override fun startActionMode(callback: ActionMode.Callback?): ActionMode? {
            return startSilentActionMode(callback)
        }

        override fun startActionMode(callback: ActionMode.Callback?, type: Int): ActionMode? {
            return startSilentActionMode(callback)
        }

        private fun startSilentActionMode(callback: ActionMode.Callback?): ActionMode? {
            if (callback == null) return null
            val silentMenu: Menu = PopupMenu(context, this).menu
            val mode = object : ActionMode() {
                private var titleText: CharSequence? = null
                private var subtitleText: CharSequence? = null
                private var customViewRef: View? = null

                override fun setTitle(title: CharSequence?) {
                    titleText = title
                }

                override fun setTitle(resId: Int) {
                    titleText = runCatching { context.getText(resId) }.getOrNull()
                }

                override fun setSubtitle(subtitle: CharSequence?) {
                    subtitleText = subtitle
                }

                override fun setSubtitle(resId: Int) {
                    subtitleText = runCatching { context.getText(resId) }.getOrNull()
                }

                override fun setCustomView(view: View?) {
                    customViewRef = view
                }

                override fun invalidate() {
                    callback.onPrepareActionMode(this, silentMenu)
                }

                override fun finish() {
                    callback.onDestroyActionMode(this)
                }

                override fun getMenu(): Menu = silentMenu
                override fun getTitle(): CharSequence? = titleText
                override fun getSubtitle(): CharSequence? = subtitleText
                override fun getCustomView(): View? = customViewRef
                override fun getMenuInflater(): MenuInflater = MenuInflater(context)
            }
            if (!callback.onCreateActionMode(mode, silentMenu)) return null
            callback.onPrepareActionMode(mode, silentMenu)
            return mode
        }
    }
}
