package app.bookflow.reader.ui

import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.reader.webview.FontPreviewSample
import app.bookflow.reader.webview.FontPreviewWebViewFactory
import app.bookflow.reader.webview.VirtualOriginConfig
import org.json.JSONObject

/**
 * Shared Compose host for [FontPreviewWebViewFactory].
 * Used by both the live Font Family preview card and every G-3 per-role sample row so
 * bundled WOFF2 faces, imported custom fonts, and publisher embedded fonts render identically
 * to the main reader WebView.
 */
@Composable
fun FontPreviewWebView(
    stylePayload: JSONObject,
    samples: List<FontPreviewSample>,
    publisherFontFaceCss: String = "",
    publisherBodyFontFamilyCss: String = "",
    archive: EpubArchiveSession? = null,
    paddingHorizontalPx: Int = 10,
    paddingVerticalPx: Int = 8,
    maxLines: Int = 2,
    fontSizeOverridePx: Float? = null,
    modifier: Modifier = Modifier
) {
    val currentArchive = rememberUpdatedState(archive)
    val html = remember(
        stylePayload.toString(),
        samples,
        publisherFontFaceCss,
        publisherBodyFontFamilyCss,
        paddingHorizontalPx,
        paddingVerticalPx,
        maxLines,
        fontSizeOverridePx
    ) {
        FontPreviewWebViewFactory.buildPreviewHtml(
            stylePayload = stylePayload,
            samples = samples,
            publisherFontFaceCss = publisherFontFaceCss,
            publisherBodyFontFamilyCss = publisherBodyFontFamilyCss,
            paddingHorizontalPx = paddingHorizontalPx,
            paddingVerticalPx = paddingVerticalPx,
            maxLines = maxLines,
            fontSizeOverridePx = fontSizeOverridePx
        )
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            FontPreviewWebViewFactory.createPreviewWebView(
                context = ctx,
                archiveProvider = { currentArchive.value }
            ).also { wv ->
                wv.tag = html
                wv.loadDataWithBaseURL(
                    "${VirtualOriginConfig.ORIGIN}/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        update = { wv: WebView ->
            if (wv.tag != html) {
                wv.tag = html
                wv.loadDataWithBaseURL(
                    "${VirtualOriginConfig.ORIGIN}/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        onRelease = { wv: WebView ->
            wv.stopLoading()
            wv.destroy()
        }
    )
}
