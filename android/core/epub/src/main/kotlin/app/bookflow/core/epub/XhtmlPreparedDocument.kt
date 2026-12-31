package app.bookflow.core.epub

object XhtmlPreparedDocument {
    private val SCRIPT_TAG_REGEX = Regex("<script\\b[^>]*>[\\s\\S]*?</script\\s*>", RegexOption.IGNORE_CASE)
    private val SELF_CLOSING_SCRIPT_REGEX = Regex("<script\\b[^>]*/?>", RegexOption.IGNORE_CASE)
    private val EMBED_FRAME_REGEX = Regex("<(iframe|object|embed|applet|base)\\b[^>]*>([\\s\\S]*?</\\1\\s*>)?", RegexOption.IGNORE_CASE)
    private val META_HTTP_EQUIV_REGEX = Regex("<meta\\b[^>]*\\bhttp-equiv\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)[^>]*/?>", RegexOption.IGNORE_CASE)
    private val META_VIEWPORT_REGEX = Regex("<meta\\b[^>]*\\bname\\s*=\\s*(?:\"viewport\"|'viewport'|viewport)[^>]*/?>", RegexOption.IGNORE_CASE)
    private val INLINE_EVENT_REGEX = Regex("(?:(?<=\\s)|(?<=/))on[a-zA-Z]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)", RegexOption.IGNORE_CASE)
    private val URI_ATTR_REGEX = Regex(
        "(?:(?<=\\s)|(?<=/))((?:xlink:)?href|src|formaction|action)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))",
        RegexOption.IGNORE_CASE
    )
    private val NUMERIC_ENTITY_REGEX = Regex("&#(?:x([0-9a-fA-F]+)|([0-9]+));?")
    private val HEAD_SELF_CLOSING_REGEX = Regex("<head\\s*/>", RegexOption.IGNORE_CASE)
    private val HEAD_OPEN_REGEX = Regex("<head\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val BODY_CLOSE_REGEX = Regex("</body>", RegexOption.IGNORE_CASE)
    private val HTML_TAG_REGEX = Regex("<html\\b([^>]*)>", RegexOption.IGNORE_CASE)
    private val HTML_LANG_ATTR_REGEX = Regex("\\b(?:xml:)?lang\\s*=", RegexOption.IGNORE_CASE)
    private val LANG_TAG_REGEX = Regex("^[a-zA-Z]{2,3}(?:-[a-zA-Z0-9]{2,8})*$")

    fun buildCspHeader(nonce: String): String =
        "default-src 'none'; " +
            "script-src 'nonce-$nonce'; " +
            "style-src 'self' 'unsafe-inline'; " +
            "font-src 'self' data:; " +
            "img-src 'self' data: blob:; " +
            "media-src 'self' data: blob:; " +
            "object-src 'none'; " +
            "base-uri 'self'; " +
            "form-action 'none';"

    private data class StageAScanFlags(
        val hasSelfClosingSlash: Boolean,
        val hasScriptTag: Boolean,
        val hasEmbedFrameOrBase: Boolean,
        val hasHttpEquiv: Boolean,
        val hasViewport: Boolean,
        val hasInlineEvent: Boolean,
        val hasScriptUri: Boolean
    )

    private fun matchesIgnoreCase(text: String, start: Int, lowerNeedle: String): Boolean {
        val needleLen = lowerNeedle.length
        if (start + needleLen > text.length) return false
        for (k in 0 until needleLen) {
            val c = text[start + k]
            val lc = if (c in 'A'..'Z') (c.code + 32).toChar() else c
            if (lc != lowerNeedle[k]) return false
        }
        return true
    }

    private fun isInlineEventAt(doc: String, idx: Int): Boolean {
        val len = doc.length
        if (idx < 1 || idx >= len - 3) return false
        val prev = doc[idx - 1]
        if (prev != '/' && !prev.isWhitespace()) return false
        if (!matchesIgnoreCase(doc, idx, "on") || !doc[idx + 2].isLetter()) return false
        var j = idx + 3
        while (j < len && doc[j].isLetter()) j++
        while (j < len && doc[j].isWhitespace()) j++
        return j < len && doc[j] == '='
    }

    private fun scanStageACandidates(doc: String): StageAScanFlags {
        val len = doc.length
        var hasSelfClosingSlash = false
        var hasScriptTag = false
        var hasEmbedFrameOrBase = false
        var hasHttpEquiv = false
        var hasViewport = false
        var hasInlineEvent = false
        var hasScriptUri = false

        var i = 0
        while (i < len) {
            val c = doc[i]
            val lc = if (c in 'A'..'Z') (c.code + 32).toChar() else c
            when (lc) {
                '/' -> {
                    if (!hasSelfClosingSlash && i + 1 < len && doc[i + 1] == '>') {
                        hasSelfClosingSlash = true
                    }
                }
                '<' -> {
                    if (!hasScriptTag && matchesIgnoreCase(doc, i, "<script")) {
                        hasScriptTag = true
                    } else if (
                        !hasEmbedFrameOrBase && (
                            matchesIgnoreCase(doc, i, "<iframe") ||
                                matchesIgnoreCase(doc, i, "<object") ||
                                matchesIgnoreCase(doc, i, "<embed") ||
                                matchesIgnoreCase(doc, i, "<applet") ||
                                matchesIgnoreCase(doc, i, "<base")
                            )
                    ) {
                        hasEmbedFrameOrBase = true
                    }
                }
                'h' -> {
                    if (!hasHttpEquiv && matchesIgnoreCase(doc, i, "http-equiv")) {
                        hasHttpEquiv = true
                    }
                }
                'v' -> {
                    if (!hasViewport && matchesIgnoreCase(doc, i, "viewport")) {
                        hasViewport = true
                    } else if (!hasScriptUri && matchesIgnoreCase(doc, i, "vbscript")) {
                        hasScriptUri = true
                    }
                }
                'j' -> {
                    if (!hasScriptUri && matchesIgnoreCase(doc, i, "javascript")) {
                        hasScriptUri = true
                    }
                }
                'd' -> {
                    if (!hasScriptUri && matchesIgnoreCase(doc, i, "data:")) {
                        hasScriptUri = true
                    }
                }
                '&' -> {
                    if (!hasScriptUri && i + 2 < len && doc[i + 1] == '#') {
                        hasScriptUri = true
                    }
                }
                'o' -> {
                    if (!hasInlineEvent && isInlineEventAt(doc, i)) {
                        hasInlineEvent = true
                    }
                }
            }
            i++
        }
        return StageAScanFlags(
            hasSelfClosingSlash = hasSelfClosingSlash,
            hasScriptTag = hasScriptTag,
            hasEmbedFrameOrBase = hasEmbedFrameOrBase,
            hasHttpEquiv = hasHttpEquiv,
            hasViewport = hasViewport,
            hasInlineEvent = hasInlineEvent,
            hasScriptUri = hasScriptUri
        )
    }

    internal fun hasInlineEventCandidate(doc: String): Boolean {
        val len = doc.length
        var idx = 1
        while (idx < len - 3) {
            val c0 = doc[idx]
            if ((c0 == 'o' || c0 == 'O') && isInlineEventAt(doc, idx)) {
                return true
            }
            idx++
        }
        return false
    }

    private fun sanitizeOpeningTagAttributes(
        doc: String,
        stripInlineEvents: Boolean,
        stripJsUris: Boolean
    ): String {
        if (!stripInlineEvents && !stripJsUris) return doc
        val len = doc.length
        val out = StringBuilder(len)
        var i = 0
        while (i < len) {
            val lt = doc.indexOf('<', i)
            if (lt < 0) {
                out.append(doc, i, len)
                break
            }
            if (lt > i) {
                out.append(doc, i, lt)
            }
            if (lt + 1 >= len) {
                out.append('<')
                break
            }
            val next = doc[lt + 1]
            if (next == '!') {
                if (doc.startsWith("<!--", lt)) {
                    val endComment = doc.indexOf("-->", lt + 4)
                    val endIdx = if (endComment >= 0) endComment + 3 else len
                    out.append(doc, lt, endIdx)
                    i = endIdx
                } else {
                    val gt = doc.indexOf('>', lt + 2)
                    val endIdx = if (gt >= 0) gt + 1 else len
                    out.append(doc, lt, endIdx)
                    i = endIdx
                }
                continue
            }
            if (next == '?') {
                val endPi = doc.indexOf("?>", lt + 2)
                val endIdx = if (endPi >= 0) endPi + 2 else (doc.indexOf('>', lt + 2).let { if (it >= 0) it + 1 else len })
                out.append(doc, lt, endIdx)
                i = endIdx
                continue
            }
            if (next == '/' || !next.isLetter()) {
                val gt = if (next == '/') doc.indexOf('>', lt + 2) else -1
                if (gt >= 0) {
                    out.append(doc, lt, gt + 1)
                    i = gt + 1
                } else {
                    out.append('<')
                    i = lt + 1
                }
                continue
            }

            var j = lt + 1
            var quote = '\u0000'
            while (j < len) {
                val ch = doc[j]
                if (quote != '\u0000') {
                    if (ch == quote) quote = '\u0000'
                } else {
                    if (ch == '"' || ch == '\'') quote = ch
                    else if (ch == '>') break
                }
                j++
            }
            if (j >= len) {
                out.append(doc, lt, len)
                break
            }
            var tag = doc.substring(lt, j + 1)
            if (stripInlineEvents && hasInlineEventCandidate(tag)) {
                tag = tag.replace(INLINE_EVENT_REGEX, "")
            }
            if (stripJsUris) {
                tag = URI_ATTR_REGEX.replace(tag) { m ->
                    val attrName = m.groupValues[1]
                    val dqVal = m.groups[2]?.value
                    val sqVal = m.groups[3]?.value
                    val rawVal = dqVal ?: sqVal ?: m.groupValues[4]
                    if (isUnsafeUriAttributeValue(rawVal)) {
                        val q = if (sqVal != null) "'" else "\""
                        "$attrName=$q#$q"
                    } else {
                        m.value
                    }
                }
            }
            out.append(tag)
            i = j + 1
        }
        return out.toString()
    }

    private fun isUnsafeUriAttributeValue(rawVal: String): Boolean {
        if (rawVal.isEmpty()) return false
        val decoded = if (rawVal.indexOf('&') >= 0) {
            NUMERIC_ENTITY_REGEX.replace(rawVal) { m ->
                val codePoint = if (m.groupValues[1].isNotEmpty()) {
                    m.groupValues[1].toIntOrNull(16)
                } else {
                    m.groupValues[2].toIntOrNull(10)
                }
                if (codePoint != null && codePoint in 0..0x10FFFF) {
                    String(Character.toChars(codePoint))
                } else {
                    m.value
                }
            }.replace("&colon;", ":", ignoreCase = true)
                .replace("&tab;", "", ignoreCase = true)
                .replace("&newline;", "", ignoreCase = true)
        } else {
            rawVal
        }
        val compact = buildString(decoded.length) {
            for (ch in decoded) {
                if (ch.code > 0x20 && ch.code != 0x7F) {
                    append(if (ch in 'A'..'Z') (ch.code + 32).toChar() else ch)
                }
                if (length >= 24) break
            }
        }
        return compact.startsWith("javascript:") ||
            compact.startsWith("vbscript:") ||
            compact.startsWith("data:text/html") ||
            compact.startsWith("data:application/xhtml")
    }

    private fun escapeHtmlAttr(value: String): String =
        buildString(value.length + 8) {
            for (ch in value) {
                when (ch) {
                    '&' -> append("&amp;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    else -> append(ch)
                }
            }
        }

    private val HTML_VOID_TAGS = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "param", "source", "track", "wbr"
    )

    internal fun expandSelfClosingNonVoidHtmlTags(html: String): String {
        if (!html.contains("/>")) return html
        val len = html.length
        val out = StringBuilder(len + 64)
        var i = 0
        var foreignDepth = 0

        fun findTagEndOutsideQuotes(startIdx: Int): Int {
            var j = startIdx
            var quote = '\u0000'
            while (j < len) {
                val ch = html[j]
                if (quote != '\u0000') {
                    if (ch == quote) quote = '\u0000'
                } else {
                    if (ch == '"' || ch == '\'') quote = ch
                    else if (ch == '>') return j
                }
                j++
            }
            return -1
        }

        while (i < len) {
            val lt = html.indexOf('<', i)
            if (lt < 0) {
                out.append(html, i, len)
                break
            }
            if (lt > i) {
                out.append(html, i, lt)
            }
            if (lt + 1 >= len) {
                out.append('<')
                break
            }
            val next = html[lt + 1]
            if (next == '!') {
                if (html.startsWith("<!--", lt)) {
                    val endComment = html.indexOf("-->", lt + 4)
                    val endIdx = if (endComment >= 0) endComment + 3 else len
                    out.append(html, lt, endIdx)
                    i = endIdx
                } else {
                    val gt = html.indexOf('>', lt + 2)
                    val endIdx = if (gt >= 0) gt + 1 else len
                    out.append(html, lt, endIdx)
                    i = endIdx
                }
                continue
            }
            if (next == '?') {
                val endPi = html.indexOf("?>", lt + 2)
                val endIdx = if (endPi >= 0) endPi + 2 else (html.indexOf('>', lt + 2).let { if (it >= 0) it + 1 else len })
                out.append(html, lt, endIdx)
                i = endIdx
                continue
            }

            val isClosing = next == '/'
            var nameStart = if (isClosing) lt + 2 else lt + 1
            if (nameStart >= len || !html[nameStart].isLetter()) {
                out.append('<')
                i = lt + 1
                continue
            }
            var nameEnd = nameStart + 1
            while (nameEnd < len) {
                val c = html[nameEnd]
                if (c.isLetterOrDigit() || c == '-' || c == '_' || c == ':') {
                    nameEnd++
                } else {
                    break
                }
            }
            val tagName = html.substring(nameStart, nameEnd)
            val lowerTag = tagName.lowercase(java.util.Locale.US)
            val gt = findTagEndOutsideQuotes(nameEnd)
            if (gt < 0) {
                out.append(html, lt, len)
                break
            }

            if (isClosing) {
                if (foreignDepth > 0 && (lowerTag == "svg" || lowerTag == "math")) {
                    foreignDepth--
                }
                out.append(html, lt, gt + 1)
                i = gt + 1
                continue
            }

            val slashIdx = gt - 1
            val isSelfClosing = slashIdx >= nameEnd && html[slashIdx] == '/'

            if (!isSelfClosing && (lowerTag == "script" || lowerTag == "style")) {
                val closeTag = if (lowerTag == "script") "</script>" else "</style>"
                val closeIdx = html.indexOf(closeTag, gt + 1, ignoreCase = true)
                val endIdx = if (closeIdx >= 0) closeIdx + closeTag.length else len
                out.append(html, lt, endIdx)
                i = endIdx
                continue
            }

            if (foreignDepth > 0) {
                if (!isSelfClosing && (lowerTag == "svg" || lowerTag == "math")) {
                    foreignDepth++
                }
                out.append(html, lt, gt + 1)
                i = gt + 1
                continue
            }

            if (isSelfClosing && lowerTag !in HTML_VOID_TAGS) {
                out.append(html, lt, slashIdx)
                out.append("></").append(tagName).append('>')
                i = gt + 1
                continue
            }

            if (!isSelfClosing && (lowerTag == "svg" || lowerTag == "math")) {
                foreignDepth++
            }
            out.append(html, lt, gt + 1)
            i = gt + 1
        }
        return out.toString()
    }

    /**
     * Stage A (cache-safe): strips dangerous markup/attributes, normalizes self-closing tags,
     * and applies validated OPF language metadata. Contains NO sessionId, nonce, base URL,
     * or style inputs so outputs can be safely cached per archive chapter.
     */
    private fun replaceOutsideComments(doc: String, regex: Regex, replacement: String = ""): String {
        if (!doc.contains("<!--")) return doc.replace(regex, replacement)
        val out = StringBuilder(doc.length)
        var i = 0
        while (i < doc.length) {
            val cStart = doc.indexOf("<!--", i)
            if (cStart < 0) {
                out.append(doc.substring(i).replace(regex, replacement))
                break
            }
            if (cStart > i) {
                out.append(doc.substring(i, cStart).replace(regex, replacement))
            }
            val cEnd = doc.indexOf("-->", cStart + 4)
            val endIdx = if (cEnd >= 0) cEnd + 3 else doc.length
            out.append(doc, cStart, endIdx)
            i = endIdx
        }
        return out.toString()
    }

    private fun findOutsideComments(doc: String, regex: Regex): MatchResult? {
        if (!doc.contains("<!--")) return regex.find(doc)
        var i = 0
        while (i < doc.length) {
            val cStart = doc.indexOf("<!--", i)
            val segEnd = if (cStart < 0) doc.length else cStart
            if (segEnd > i) {
                val m = regex.find(doc.substring(i, segEnd))
                if (m != null) return regex.find(doc, i + m.range.first)
            }
            if (cStart < 0) break
            val cEnd = doc.indexOf("-->", cStart + 4)
            i = if (cEnd >= 0) cEnd + 3 else doc.length
        }
        return null
    }

    fun sanitizeStageA(
        rawXhtml: String,
        language: String? = null
    ): String {
        var doc = rawXhtml.removePrefix("\uFEFF")
        val flags = scanStageACandidates(doc)
        if (flags.hasSelfClosingSlash) {
            doc = expandSelfClosingNonVoidHtmlTags(doc)
        }
        if (flags.hasScriptTag) {
            doc = replaceOutsideComments(replaceOutsideComments(doc, SCRIPT_TAG_REGEX), SELF_CLOSING_SCRIPT_REGEX)
        }
        if (flags.hasEmbedFrameOrBase) {
            doc = replaceOutsideComments(doc, EMBED_FRAME_REGEX)
        }
        if (flags.hasHttpEquiv) {
            doc = replaceOutsideComments(doc, META_HTTP_EQUIV_REGEX)
        }
        if (flags.hasViewport) {
            doc = replaceOutsideComments(doc, META_VIEWPORT_REGEX)
        }
        if (flags.hasInlineEvent || flags.hasScriptUri) {
            doc = sanitizeOpeningTagAttributes(doc, flags.hasInlineEvent, flags.hasScriptUri)
        }

        val safeLang = language?.trim()?.takeIf { LANG_TAG_REGEX.matches(it) }
        val htmlMatch = findOutsideComments(doc, HTML_TAG_REGEX)
        doc = if (htmlMatch != null) {
            val attrs = htmlMatch.groupValues[1]
            if (safeLang != null && !HTML_LANG_ATTR_REGEX.containsMatchIn(attrs)) {
                doc.replaceRange(htmlMatch.range, "<html$attrs lang=\"$safeLang\">")
            } else {
                doc
            }
        } else {
            val langAttr = if (safeLang != null) " lang=\"$safeLang\"" else ""
            "<html$langAttr><head></head><body>$doc</body></html>"
        }

        return if (flags.hasSelfClosingSlash) {
            doc.replace(HEAD_SELF_CLOSING_REGEX, "<head></head>")
        } else {
            doc
        }
    }

    /**
     * Stage B (never cached): binds fresh per-load sessionId, CSP nonce, base href,
     * pre-reset CSS, bundled font faces, and the nonce-verified reader runtime script.
     */
    fun injectRuntimeEnvelope(
        stageAHtml: String,
        sessionId: String,
        nonce: String,
        chapterBaseUrl: String,
        bundledFontsCss: String
    ): String {
        val safeSessionId = escapeHtmlAttr(sessionId)
        val safeNonce = escapeHtmlAttr(nonce)
        val safeBaseUrl = escapeHtmlAttr(chapterBaseUrl)
        val htmlMatch = findOutsideComments(stageAHtml, HTML_TAG_REGEX)
        var doc = if (htmlMatch != null) {
            val attrs = htmlMatch.groupValues[1]
            stageAHtml.replaceRange(htmlMatch.range, "<html$attrs data-bf-session=\"$safeSessionId\">")
        } else {
            "<html data-bf-session=\"$safeSessionId\"><head></head><body>$stageAHtml</body></html>"
        }

        val cspMeta = "<meta http-equiv=\"Content-Security-Policy\" content=\"${buildCspHeader(safeNonce)}\" />"
        val viewportMeta = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, minimum-scale=1.0, maximum-scale=1.0, user-scalable=no\" />"
        val baseTag = "<base href=\"$safeBaseUrl\" />"
        val fontsTag = "<style id=\"bf-bundled-fonts\">$bundledFontsCss</style>"
        val preResetTag = "<style id=\"bf-pre-reset\">html,body{-webkit-text-size-adjust:100%;text-size-adjust:100%;margin:0;padding:0;}</style>"
        val injectionHead = "$cspMeta\n$viewportMeta\n$baseTag\n$preResetTag\n$fontsTag"

        val headMatch = findOutsideComments(doc, HEAD_OPEN_REGEX)
        doc = if (headMatch != null) {
            doc.replaceRange(headMatch.range, "${headMatch.value}\n$injectionHead")
        } else {
            val freshHtmlMatch = findOutsideComments(doc, HTML_TAG_REGEX)
            if (freshHtmlMatch != null) {
                doc.replaceRange(freshHtmlMatch.range, "${freshHtmlMatch.value}\n<head>\n$injectionHead\n</head>")
            } else {
                "<head>\n$injectionHead\n</head>\n$doc"
            }
        }

        val runtimeScript =
            "<script nonce=\"$safeNonce\" src=\"/_app/runtime/reader_runtime.js\" defer=\"defer\"></script>"

        val bodyCloseMatch = findOutsideComments(doc, BODY_CLOSE_REGEX)
        doc = if (bodyCloseMatch != null) {
            doc.replaceRange(bodyCloseMatch.range, "$runtimeScript\n</body>")
        } else {
            "$doc\n$runtimeScript"
        }

        return doc
    }

    fun sanitizeAndPrepare(
        rawXhtml: String,
        sessionId: String,
        nonce: String,
        chapterBaseUrl: String,
        bundledFontsCss: String,
        language: String? = null
    ): String {
        val stageA = sanitizeStageA(rawXhtml = rawXhtml, language = language)
        return injectRuntimeEnvelope(
            stageAHtml = stageA,
            sessionId = sessionId,
            nonce = nonce,
            chapterBaseUrl = chapterBaseUrl,
            bundledFontsCss = bundledFontsCss
        )
    }
}

