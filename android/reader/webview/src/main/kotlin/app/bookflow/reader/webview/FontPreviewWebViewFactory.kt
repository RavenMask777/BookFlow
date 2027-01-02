package app.bookflow.reader.webview

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import app.bookflow.core.epub.ArchivePathGuard
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.reader.style.ReaderStyleEngine
import org.json.JSONObject
import java.io.ByteArrayInputStream
import kotlin.math.roundToInt

data class FontPreviewSample(
    val text: String,
    val fontFamilyCss: String? = null
)

/**
 * Shared offline HTML/CSS renderer and hardened WebView factory for live font previews
 * and per-role font mapping samples (G-3). Runs with JavaScript disabled so there is no
 * script surface; all font assets load strictly from VirtualOriginConfig.
 */
object FontPreviewWebViewFactory {

    private val STYLE_CLOSE_REGEX = Regex("""</style""", RegexOption.IGNORE_CASE)
    private val DANGEROUS_CSS_REGEX = Regex("""[;{}<>]""")
    private val FONT_DISPLAY_BLOCK_REGEX = Regex("""font-display\s*:\s*block\s*;?""", RegexOption.IGNORE_CASE)

    const val PREVIEW_CSP =
        "default-src 'none'; style-src 'self' 'unsafe-inline'; font-src 'self' data:; img-src 'none'; script-src 'none';"
    const val PREVIEW_PATH_PREFIX = "/_app/preview/"
    const val BUNDLED_FONTS_CSS_PATH = "/_app/preview-bundled-fonts.css"
    const val CUSTOM_FONTS_CSS_PATH = "/_app/preview-custom-fonts.css"
    const val PUB_FONTS_CSS_PATH = "/_app/preview-pub-fonts.css"

    val cachedBundledFontsCss: String by lazy {
        forPreviewCss(ReaderStyleEngine.buildFontFaceCss())
    }

    /**
     * Thread-safe holder backing a single preview WebView so updates swap HTML and CSS
     * via VirtualOriginConfig interception rather than loadDataWithBaseURL.
     */
    class PreviewDocumentHandle internal constructor(
        private val webView: WebView
    ) {
        @Volatile
        internal var currentHtml: String = ""

        @Volatile
        internal var customFontsCss: String = ""

        @Volatile
        internal var publisherFontFaceCss: String = ""

        private var version: Long = 0L
        private var lastKey: String = ""

        fun load(
            html: String,
            customFontsCss: String = "",
            publisherFontFaceCss: String = ""
        ) {
            val safeCustom = forPreviewCss(customFontsCss)
            val safePub = forPreviewCss(publisherFontFaceCss)
            val customHash = safeCustom.hashCode()
            val pubHash = safePub.hashCode()
            val key = "${html.hashCode()}|${html.length}|$customHash|$pubHash"
            if (key == lastKey && currentHtml == html) return
            lastKey = key
            this.customFontsCss = safeCustom
            this.publisherFontFaceCss = safePub
            this.currentHtml = html
            val nextVersion = ++version
            webView.loadUrl("${VirtualOriginConfig.ORIGIN}${PREVIEW_PATH_PREFIX}$nextVersion")
        }
    }

    private fun escapeHtml(raw: String): String {
        val sb = StringBuilder(raw.length + 16)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun sanitizeCssBlock(raw: String): String =
        raw.replace(STYLE_CLOSE_REGEX, "")

    internal fun forPreviewCss(raw: String): String {
        if (raw.isEmpty()) return ""
        return sanitizeCssBlock(raw).replace(FONT_DISPLAY_BLOCK_REGEX, "font-display: swap;")
    }

    private fun sanitizeCssValue(raw: String, fallback: String): String {
        val clean = raw.replace(STYLE_CLOSE_REGEX, "").replace(DANGEROUS_CSS_REGEX, "").trim()
        return if (clean.isEmpty()) fallback else clean
    }

    /**
     * Builds a self-contained HTML+CSS document fed the same style payload JSON as the
     * main reader runtime (`ReaderStyleEngine.buildApplyStylePayload`).
     *
     * When [useExternalFontSheets] is true, font-face CSS is loaded via same-origin
     * `<link rel="stylesheet">` endpoints served by [shouldInterceptRequest] so the HTML
     * document stays tiny even when large custom fonts are imported.
     */
    fun buildPreviewHtml(
        stylePayload: JSONObject,
        samples: List<FontPreviewSample>,
        bundledFontsCss: String = cachedBundledFontsCss,
        publisherFontFaceCss: String = "",
        publisherBodyFontFamilyCss: String = "",
        paddingHorizontalPx: Int = 10,
        paddingVerticalPx: Int = 8,
        maxLines: Int = 2,
        fontSizeOverridePx: Float? = null,
        useExternalFontSheets: Boolean = false
    ): String {
        val bg = sanitizeCssValue(stylePayload.optString("backgroundColor", "#161922"), "#161922")
        val fg = sanitizeCssValue(stylePayload.optString("textColor", "#E6EAF2"), "#E6EAF2")
        val isEpubDefault = stylePayload.optBoolean("isEpubDefault", true)
        val rawBodyFont = if (isEpubDefault && publisherBodyFontFamilyCss.isNotBlank()) {
            publisherBodyFontFamilyCss
        } else {
            stylePayload.optString("fontFamilyCss", "'Literata', 'Noto Serif', Georgia, serif")
        }
        val bodyFont = sanitizeCssValue(rawBodyFont, "serif")
        val customFontsCss = forPreviewCss(stylePayload.optString("customFontsCss", ""))
        val safeBundledCss = forPreviewCss(bundledFontsCss)
        val safePubFaces = forPreviewCss(publisherFontFaceCss)

        val basePx = stylePayload.optDouble("fontSizePx", 18.0)
        val scale = stylePayload.optDouble("fontScale", 1.0).coerceIn(0.7, 2.0)
        val effectivePx = fontSizeOverridePx?.coerceIn(11f, 24f)
            ?: (basePx * scale).roundToInt().coerceIn(11, 22).toFloat()
        val weight = stylePayload.optInt("fontWeight", 400).coerceIn(300, 800)
        val italic = if (stylePayload.optBoolean("fontItalic", false)) "italic" else "normal"
        val underline = if (stylePayload.optBoolean("fontUnderline", false)) "underline" else "none"
        val isDark = stylePayload.optBoolean("isDarkTheme", false)
        val shadow = if (stylePayload.optBoolean("textShadow", false)) {
            if (isDark) "0 1px 2px rgba(0,0,0,0.65)" else "0 1px 1px rgba(0,0,0,0.22)"
        } else {
            "none"
        }
        val ligatures = if (stylePayload.optBoolean("fontLigatures", true)) {
            "common-ligatures contextual"
        } else {
            "none"
        }
        val smoothing = if (stylePayload.optBoolean("fontSmoothing", true)) {
            "text-rendering: auto; font-kerning: normal; font-variant-ligatures: $ligatures; font-optical-sizing: auto;"
        } else {
            "text-rendering: auto; font-kerning: normal; font-variant-ligatures: $ligatures; font-optical-sizing: none;"
        }
        val letterSpacingEm = stylePayload.optDouble("letterSpacingEm", 0.0).coerceIn(-0.05, 0.5)
        val rawCondense = stylePayload.optInt("condensePercent", 100).coerceIn(75, 125)
        val condensePercent = ((rawCondense + 2) / 5) * 5
        val condenseCss = if (condensePercent != 100) {
            val scale = condensePercent / 100.0
            val widthPct = ((100.0 / scale) * 10000.0).toInt() / 10000.0
            "width:${widthPct}%;transform:scaleX(${scale});transform-origin:left top;"
        } else {
            ""
        }
        val lineHeight = stylePayload.optDouble("lineHeight", 1.45).coerceIn(1.1, 2.2).coerceAtMost(1.55)
        val padH = paddingHorizontalPx.coerceIn(0, 32)
        val padV = paddingVerticalPx.coerceIn(0, 24)
        val clampLines = maxLines.coerceIn(1, 4)

        val itemsHtml = StringBuilder()
        val effectiveSamples = if (samples.isEmpty()) {
            listOf(FontPreviewSample("AaBbCc 123 · The quick brown fox jumps over the lazy dog."))
        } else {
            samples
        }
        for (sample in effectiveSamples) {
            val sampleFont = sample.fontFamilyCss?.takeIf { it.isNotBlank() }
                ?.let { sanitizeCssValue(it, bodyFont) }
                ?: bodyFont
            itemsHtml.append("<div class=\"sample\" style=\"font-family:")
                .append(escapeHtml(sampleFont))
                .append(";\">")
                .append(escapeHtml(sample.text))
                .append("</div>")
        }

        val extraCapacity = if (useExternalFontSheets) 1400 else {
            safeBundledCss.length + customFontsCss.length + safePubFaces.length + 1200
        }
        return buildString(extraCapacity) {
            append("<!DOCTYPE html><html><head>")
            append("<meta charset=\"utf-8\" />")
            append("<meta http-equiv=\"Content-Security-Policy\" content=\"").append(PREVIEW_CSP).append("\" />")
            append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no\" />")
            if (useExternalFontSheets) {
                append("<link rel=\"stylesheet\" href=\"").append(BUNDLED_FONTS_CSS_PATH).append("\" />")
                if (safePubFaces.isNotEmpty()) {
                    append("<link rel=\"stylesheet\" href=\"").append(PUB_FONTS_CSS_PATH)
                        .append("?v=").append(safePubFaces.hashCode()).append("\" />")
                }
                if (customFontsCss.isNotEmpty()) {
                    append("<link rel=\"stylesheet\" href=\"").append(CUSTOM_FONTS_CSS_PATH)
                        .append("?v=").append(customFontsCss.hashCode()).append("\" />")
                }
            }
            append("<style>")
            if (!useExternalFontSheets) {
                append(safeBundledCss).append('\n')
                if (safePubFaces.isNotEmpty()) append(safePubFaces).append('\n')
                if (customFontsCss.isNotEmpty()) append(customFontsCss).append('\n')
            }
            append("html,body{margin:0;padding:0;background:").append(bg).append(";color:").append(fg)
                .append(";overflow:hidden;-webkit-text-size-adjust:100%;text-size-adjust:100%;}\n")
            append("body{padding:").append(padV).append("px ").append(padH).append("px;box-sizing:border-box;}\n")
            append(".sample{font-size:").append(effectivePx).append("px;")
                .append("font-weight:").append(weight).append(";")
                .append("font-style:").append(italic).append(";")
                .append("text-decoration:").append(underline).append(";")
                .append("text-shadow:").append(shadow).append(";")
                .append("letter-spacing:").append(letterSpacingEm).append("em;")
                .append("line-height:").append(lineHeight).append(";")
                .append(condenseCss)
                .append(smoothing)
                .append("display:-webkit-box;-webkit-line-clamp:").append(clampLines)
                .append(";-webkit-box-orient:vertical;overflow:hidden;text-overflow:ellipsis;word-break:break-word;}\n")
            append("</style></head><body>")
            append(itemsHtml)
            append("</body></html>")
        }
    }

    fun createPreviewWebView(
        context: Context,
        archiveProvider: () -> EpubArchiveSession?
    ): Pair<WebView, PreviewDocumentHandle> {
        val wv = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFocusable = false
            isFocusableInTouchMode = false
        }
        val handle = PreviewDocumentHandle(wv)

        with(wv.settings) {
            javaScriptEnabled = false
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
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = false
            layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
            textZoom = 100
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                @Suppress("DEPRECATION")
                WebSettingsCompat.setForceDark(this, WebSettingsCompat.FORCE_DARK_OFF)
            }
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(this, false)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = false
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            wv.isForceDarkAllowed = false
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest
            ): WebResourceResponse? {
                val uri = request.url ?: return blockedResponse()
                if (uri.scheme != VirtualOriginConfig.SCHEME || uri.host != VirtualOriginConfig.HOST) {
                    return blockedResponse()
                }
                val encodedPath = uri.encodedPath ?: return notFoundResponse()
                return when {
                    encodedPath.startsWith(PREVIEW_PATH_PREFIX) -> WebResourceResponse(
                        "text/html",
                        "UTF-8",
                        200,
                        "OK",
                        mapOf(
                            "Content-Security-Policy" to PREVIEW_CSP,
                            "Cache-Control" to "no-store"
                        ),
                        ByteArrayInputStream(handle.currentHtml.toByteArray(Charsets.UTF_8))
                    )
                    encodedPath == BUNDLED_FONTS_CSS_PATH -> serveCss(
                        cachedBundledFontsCss,
                        "public, max-age=86400, immutable"
                    )
                    encodedPath == CUSTOM_FONTS_CSS_PATH -> serveCss(
                        handle.customFontsCss,
                        "private, max-age=3600"
                    )
                    encodedPath == PUB_FONTS_CSS_PATH -> serveCss(
                        handle.publisherFontFaceCss,
                        "private, max-age=3600"
                    )
                    encodedPath == "/favicon.ico" -> noContentResponse()
                    encodedPath.startsWith("/_app/fonts/") -> {
                        val fontFile = encodedPath.removePrefix("/_app/fonts/")
                        if (fontFile.contains("..") || fontFile.contains('/')) {
                            blockedResponse()
                        } else {
                            serveAppFont(context, "fonts/$fontFile")
                        }
                    }
                    encodedPath.startsWith("/book-font/") -> {
                        val archive = archiveProvider() ?: return notFoundResponse()
                        val rawPath = encodedPath.removePrefix("/book-font/")
                        val safePath = runCatching { ArchivePathGuard.normalize(rawPath) }.getOrNull()
                            ?: return blockedResponse()
                        val mime = VirtualOriginConfig.mimeTypeForPath(safePath)
                        val stream = runCatching { archive.openEntryStream(safePath) }.getOrNull()
                        if (stream != null) {
                            WebResourceResponse(
                                mime,
                                null,
                                200,
                                "OK",
                                mapOf("Cache-Control" to "private, max-age=3600"),
                                stream
                            )
                        } else {
                            val bytes = runCatching {
                                archive.useRetained { it.readEntryBytes(safePath) }
                            }.getOrNull() ?: return notFoundResponse()
                            WebResourceResponse(
                                mime,
                                null,
                                200,
                                "OK",
                                mapOf("Cache-Control" to "private, max-age=3600"),
                                ByteArrayInputStream(bytes)
                            )
                        }
                    }
                    else -> notFoundResponse()
                }
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest): Boolean = true
        }
        return wv to handle
    }

    private fun serveCss(css: String, cacheControl: String): WebResourceResponse = WebResourceResponse(
        "text/css",
        "UTF-8",
        200,
        "OK",
        mapOf("Cache-Control" to cacheControl),
        ByteArrayInputStream(css.toByteArray(Charsets.UTF_8))
    )

    private fun serveAppFont(context: Context, assetPath: String): WebResourceResponse {
        return try {
            val stream = context.assets.open(assetPath)
            WebResourceResponse(
                "font/woff2",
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

    private fun noContentResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "UTF-8",
        204,
        "No Content",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )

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
}
