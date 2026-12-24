package app.bookflow.reader.webview

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FontPreviewWebViewFactoryTest {

    @Test
    fun buildPreviewHtmlEscapesDoubleQuotesInSampleFontFamily() {
        val payload = JSONObject()
            .put("backgroundColor", "#161922")
            .put("textColor", "#E6EAF2")
            .put("fontFamilyCss", "'Literata', serif")

        val html = FontPreviewWebViewFactory.buildPreviewHtml(
            stylePayload = payload,
            samples = listOf(
                FontPreviewSample(
                    text = "Sample prose",
                    fontFamilyCss = "\"LOTM Literata\", Georgia, serif"
                )
            ),
            bundledFontsCss = ""
        )

        assertTrue(html.contains("style=\"font-family:&quot;LOTM Literata&quot;, Georgia, serif;\""))
        assertFalse(html.contains("style=\"font-family:\"LOTM Literata\""))
    }
}
