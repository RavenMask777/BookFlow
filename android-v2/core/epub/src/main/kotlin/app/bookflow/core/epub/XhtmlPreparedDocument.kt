package app.bookflow.core.epub

object XhtmlPreparedDocument {
    private val SCRIPT_TAG_REGEX = Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val SELF_CLOSING_SCRIPT_REGEX = Regex("<script\\b[^>]*/?>", RegexOption.IGNORE_CASE)
    private val EMBED_FRAME_REGEX = Regex("<(iframe|object|embed|applet|base)\\b[^>]*>([\\s\\S]*?</\\1>)?", RegexOption.IGNORE_CASE)
    private val META_HTTP_EQUIV_REGEX = Regex("<meta\\b[^>]*\\bhttp-equiv\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)[^>]*/?>", RegexOption.IGNORE_CASE)
    private val META_VIEWPORT_REGEX = Regex("<meta\\b[^>]*\\bname\\s*=\\s*(?:\"viewport\"|'viewport'|viewport)[^>]*/?>", RegexOption.IGNORE_CASE)
    private val INLINE_EVENT_REGEX = Regex("(?:(?<=\\s)|(?<=/))on[a-zA-Z]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)", RegexOption.IGNORE_CASE)
    private val JS_URI_REGEX = Regex("(href|src)\\s*=\\s*([\"'])\\s*(?:javascript|vbscript):[^\"']*\\2", RegexOption.IGNORE_CASE)
    private val HEAD_SELF_CLOSING_REGEX = Regex("<head\\s*/>", RegexOption.IGNORE_CASE)
    private val HEAD_OPEN_REGEX = Regex("<head\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val BODY_CLOSE_REGEX = Regex("</body>", RegexOption.IGNORE_CASE)
    private val HTML_TAG_REGEX = Regex("<html\\b([^>]*)>", RegexOption.IGNORE_CASE)

    fun buildCspHeader(nonce: String): String =
        "default-src 'none'; " +
            "script-src 'nonce-$nonce'; " +
            "style-src 'self' 'unsafe-inline'; " +
            "font-src 'self' data:; " +
            "img-src 'self' data: blob:; " +
            "object-src 'none'; " +
            "base-uri 'self'; " +
            "form-action 'none';"

    private fun hasInlineEventCandidate(doc: String): Boolean {
        val len = doc.length
        var idx = 1
        while (idx < len - 2) {
            val c0 = doc[idx]
            if ((c0 == 'o' || c0 == 'O') && (doc[idx + 1] == 'n' || doc[idx + 1] == 'N')) {
                val prev = doc[idx - 1]
                if ((prev == '/' || prev.isWhitespace()) && doc[idx + 2].isLetter()) {
                    return true
                }
            }
            idx++
        }
        return false
    }

    fun sanitizeAndPrepare(
        rawXhtml: String,
        sessionId: String,
        nonce: String,
        chapterBaseUrl: String,
        bundledFontsCss: String
    ): String {
        var doc = rawXhtml.removePrefix("\uFEFF")
        if (doc.contains("<script", ignoreCase = true)) {
            doc = doc.replace(SCRIPT_TAG_REGEX, "").replace(SELF_CLOSING_SCRIPT_REGEX, "")
        }
        if (doc.contains("<iframe", ignoreCase = true) ||
            doc.contains("<object", ignoreCase = true) ||
            doc.contains("<embed", ignoreCase = true) ||
            doc.contains("<applet", ignoreCase = true) ||
            doc.contains("<base", ignoreCase = true)
        ) {
            doc = doc.replace(EMBED_FRAME_REGEX, "")
        }
        if (doc.contains("http-equiv", ignoreCase = true)) {
            doc = doc.replace(META_HTTP_EQUIV_REGEX, "")
        }
        if (doc.contains("viewport", ignoreCase = true)) {
            doc = doc.replace(META_VIEWPORT_REGEX, "")
        }
        if (hasInlineEventCandidate(doc)) {
            doc = doc.replace(INLINE_EVENT_REGEX, "")
        }
        if (doc.contains("javascript:", ignoreCase = true) || doc.contains("vbscript:", ignoreCase = true)) {
            doc = doc.replace(JS_URI_REGEX, "$1=$2#$2")
        }

        // Expose sessionId only via documentElement attribute (readable by our nonce-verified runtime)
        val htmlMatch = HTML_TAG_REGEX.find(doc)
        doc = if (htmlMatch != null) {
            doc.replaceRange(htmlMatch.range, "<html${htmlMatch.groupValues[1]} data-bf-session=\"$sessionId\">")
        } else {
            "<html data-bf-session=\"$sessionId\"><head></head><body>$doc</body></html>"
        }

        val cspMeta = "<meta http-equiv=\"Content-Security-Policy\" content=\"${buildCspHeader(nonce)}\" />"
        val viewportMeta = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, minimum-scale=1.0, maximum-scale=1.0, user-scalable=no\" />"
        val baseTag = "<base href=\"$chapterBaseUrl\" />"
        val fontsTag = "<style id=\"bf-bundled-fonts\">$bundledFontsCss</style>"
        val preResetTag = "<style id=\"bf-pre-reset\">html,body{-webkit-text-size-adjust:100%;text-size-adjust:100%;margin:0;padding:0;}</style>"
        val injectionHead = "$cspMeta\n$viewportMeta\n$baseTag\n$preResetTag\n$fontsTag"

        doc = doc.replace(HEAD_SELF_CLOSING_REGEX, "<head></head>")
        val headMatch = HEAD_OPEN_REGEX.find(doc)
        doc = if (headMatch != null) {
            doc.replaceRange(headMatch.range, "${headMatch.value}\n$injectionHead")
        } else {
            val freshHtmlMatch = HTML_TAG_REGEX.find(doc)
            if (freshHtmlMatch != null) {
                doc.replaceRange(freshHtmlMatch.range, "${freshHtmlMatch.value}\n<head>\n$injectionHead\n</head>")
            } else {
                "<head>\n$injectionHead\n</head>\n$doc"
            }
        }

        val runtimeScript =
            "<script nonce=\"$nonce\" src=\"/_app/runtime/reader_runtime.js\" defer=\"defer\"></script>"

        val bodyCloseMatch = BODY_CLOSE_REGEX.find(doc)
        doc = if (bodyCloseMatch != null) {
            doc.replaceRange(bodyCloseMatch.range, "$runtimeScript\n</body>")
        } else {
            "$doc\n$runtimeScript"
        }

        return doc
    }
}
