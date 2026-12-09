package app.bookflow.migration

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import app.bookflow.reader.style.BundledFontCatalog
import org.json.JSONObject
import java.io.ByteArrayInputStream

data class LegacySpikeResult(
    val status: String,
    val origin: String,
    val dbVersion: Int,
    val storeCounts: Map<String, Int>,
    val legacyFontFamily: String?,
    val mappedFontId: String?,
    val detail: String
)

/**
 * Spec §5.2 step 2: Origin-matched hidden exporter spike using WebViewAssetLoader
 * on exact legacy origin `https://localhost` to verify IndexedDB visibility without modifying legacy data.
 */
class LegacyExporterSpikeRunner(private val context: Context) {

    @SuppressLint("SetJavaScriptEnabled")
    fun runReadOnlySpike(onComplete: (LegacySpikeResult) -> Unit) {
        val wv = WebView(context)
        var finished = false

        fun finish(res: LegacySpikeResult) {
            if (finished) return
            finished = true
            wv.post {
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
            onComplete(res)
        }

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

        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(
                wv,
                "BookFlowMigrationSpike",
                setOf("https://localhost")
            ) { _, msg, origin: Uri, isMainFrame: Boolean, _ ->
                if (!isMainFrame || origin.toString() != "https://localhost") return@addWebMessageListener
                val raw = msg.data ?: return@addWebMessageListener
                val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@addWebMessageListener
                val status = json.optString("status", "ERROR")
                val storesObj = json.optJSONObject("stores")
                val counts = linkedMapOf<String, Int>()
                if (storesObj != null) {
                    val keys = storesObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        counts[k] = storesObj.optInt(k, 0)
                    }
                }
                val legacyFont = json.optString("legacyFontFamily", "").ifBlank { null }
                val mappedFont = legacyFont?.let { BundledFontCatalog.mapLegacyFontChoice(it).resolvedFontId }
                finish(
                    LegacySpikeResult(
                        status = status,
                        origin = json.optString("origin", "https://localhost"),
                        dbVersion = json.optInt("dbVersion", 0),
                        storeCounts = counts,
                        legacyFontFamily = legacyFont,
                        mappedFontId = mappedFont,
                        detail = json.optString("error", "OK")
                    )
                )
            }
        } else {
            finish(
                LegacySpikeResult(
                    status = "UNSUPPORTED",
                    origin = "https://localhost",
                    dbVersion = 0,
                    storeCounts = emptyMap(),
                    legacyFontFamily = null,
                    mappedFontId = null,
                    detail = "WEB_MESSAGE_LISTENER not supported on this WebView"
                )
            )
            return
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
        }

        wv.loadUrl("https://localhost/assets/migration/legacy_exporter_spike.html")
    }
}
