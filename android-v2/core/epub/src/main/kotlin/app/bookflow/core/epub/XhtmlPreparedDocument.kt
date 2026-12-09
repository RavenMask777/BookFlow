package app.bookflow.core.epub

object XhtmlPreparedDocument {
    private val SCRIPT_TAG_REGEX = Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val SELF_CLOSING_SCRIPT_REGEX = Regex("<script\\b[^>]*/?>", RegexOption.IGNORE_CASE)
    private val EMBED_FRAME_REGEX = Regex("<(iframe|object|embed|applet|base)\\b[^>]*>([\\s\\S]*?</\\1>)?", RegexOption.IGNORE_CASE)
    private val INLINE_EVENT_REGEX = Regex("\\s+on[a-zA-Z]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)", RegexOption.IGNORE_CASE)
    private val JS_URI_REGEX = Regex("(href|src)\\s*=\\s*([\"'])\\s*(?:javascript|vbscript):[^\"']*\\2", RegexOption.IGNORE_CASE)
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
            "base-uri 'none'; " +
            "form-action 'none';"

    fun sanitizeAndPrepare(
        rawXhtml: String,
        sessionId: String,
        nonce: String,
        chapterBaseUrl: String,
        bundledFontsCss: String
    ): String {
        var doc = rawXhtml
            .replace(SCRIPT_TAG_REGEX, "")
            .replace(SELF_CLOSING_SCRIPT_REGEX, "")
            .replace(EMBED_FRAME_REGEX, "")
            .replace(INLINE_EVENT_REGEX, "")
            .replace(JS_URI_REGEX, "$1=$2#$2")

        // Expose sessionId only via documentElement attribute (readable by our nonce-verified runtime)
        doc = if (HTML_TAG_REGEX.containsMatchIn(doc)) {
            replaceFirstMatch(doc, HTML_TAG_REGEX) { match ->
                "<html${match.groupValues[1]} data-bf-session=\"$sessionId\">"
            }
        } else {
            "<html data-bf-session=\"$sessionId\"><head></head><body>$doc</body></html>"
        }

        val cspMeta = "<meta http-equiv=\"Content-Security-Policy\" content=\"${buildCspHeader(nonce)}\" />"
        val baseTag = "<base href=\"$chapterBaseUrl\" />"
        val fontsTag = "<style id=\"bf-bundled-fonts\">$bundledFontsCss</style>"
        val injectionHead = "$cspMeta\n$baseTag\n$fontsTag"

        doc = if (HEAD_OPEN_REGEX.containsMatchIn(doc)) {
            replaceFirstMatch(doc, HEAD_OPEN_REGEX) { match -> "${match.value}\n$injectionHead" }
        } else {
            "<head>$injectionHead</head>$doc"
        }

        val runtimeScript =
            "<script nonce=\"$nonce\" src=\"/_app/runtime/reader_runtime.js\" defer=\"defer\"></script>"

        doc = if (BODY_CLOSE_REGEX.containsMatchIn(doc)) {
            replaceFirstMatch(doc, BODY_CLOSE_REGEX) { "$runtimeScript\n</body>" }
        } else {
            "$doc\n$runtimeScript"
        }

        return doc
    }

    private inline fun replaceFirstMatch(
        input: String,
        regex: Regex,
        transform: (MatchResult) -> String
    ): String {
        val match = regex.find(input) ?: return input
        return input.replaceRange(match.range, transform(match))
    }
}
