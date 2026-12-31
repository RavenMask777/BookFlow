package app.bookflow.core.epub

import java.io.File
import java.io.OutputStream
import java.util.Locale
import java.util.regex.Pattern
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

data class TermReplacementSpec(
    val originalTerm: String,
    val replacementTerm: String,
    val caseSensitive: Boolean = false,
    val wholeWord: Boolean = true,
    val enabled: Boolean = true
)

data class ParagraphReplacementSpec(
    val chapterHref: String? = null,
    val elementPath: String = "root",
    val originalText: String,
    val editedText: String,
    val enabled: Boolean = true,
    val occurrenceIndex: Int? = null
)

data class EpubTermExportResult(
    val modifiedEntryCount: Int,
    val totalReplacements: Int,
    val outputBytesWritten: Long,
    val replacedParagraphs: Int = 0
)

/**
 * Non-destructive EPUB term & paragraph replacement & export engine.
 * Never alters the source EPUB file; streams a new EPUB copy where active paragraph edits
 * and glossary rules are applied strictly to visible prose text while keeping XML structure,
 * tags, classes, attributes, scripts, styles, SVGs, CSS, fonts, and images intact.
 */
object EpubTermExportEngine {

    private val SKIP_TAGS = setOf("head", "title", "script", "style", "svg", "noscript", "template", "pre", "code")
    private val VOID_TAGS = setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr")
    private val PARAGRAPH_LEAF_TAGS = setOf("p", "blockquote", "li", "dd", "dt", "h1", "h2", "h3", "h4", "h5", "h6", "div", "figcaption")
    private val BLOCK_TAGS = PARAGRAPH_LEAF_TAGS + setOf("ol", "ul", "dl", "section", "article", "aside", "header", "footer", "main", "nav", "figure", "table", "thead", "tbody", "tfoot", "tr", "td", "th", "pre")
    private val XML_ENTITY_REGEX = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z][a-zA-Z0-9]*);")
    private val MULTI_WS_REGEX = Regex("[\\s\\u00A0]+")
    private val SCRIPT_BLOCK_REGEX = Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val BODY_OPEN_REGEX = Regex("<body\\b", RegexOption.IGNORE_CASE)

    private val COMMON_ENTITIES = HtmlNamedEntities.MAP

    private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '_'

    internal fun normalizeParagraphKey(text: String): String =
        text.replace(MULTI_WS_REGEX, " ").trim()

    fun compileActiveRules(rules: List<TermReplacementSpec>): List<TermReplacementSpec> =
        rules
            .filter { it.enabled && it.originalTerm.isNotEmpty() && it.originalTerm != it.replacementTerm }
            .withIndex()
            .sortedWith(compareByDescending<IndexedValue<TermReplacementSpec>> { it.value.originalTerm.length }.thenBy { it.index })
            .map { it.value }

    class CompiledTermReplacer internal constructor(
        private val active: List<TermReplacementSpec>,
        private val combinedPattern: Pattern
    ) {
        /**
         * Global, non-overlapping, longest-match-first plain text replacement.
         * Replacement output is never re-scanned by subsequent rules.
         */
        fun replacePlainText(text: String): Pair<String, Int> {
            if (text.isEmpty()) return text to 0
            val matcher = combinedPattern.matcher(text)

            var lastEnd = 0
            var count = 0
            var out: StringBuilder? = null

            while (matcher.find()) {
                var matchedRule: TermReplacementSpec? = null
                for (i in active.indices) {
                    if (matcher.start(i + 1) >= 0) {
                        matchedRule = active[i]
                        break
                    }
                }
                if (matchedRule == null) continue
                val sb = out ?: StringBuilder(text.length + 32).also { out = it }
                sb.append(text, lastEnd, matcher.start())
                sb.append(matchedRule.replacementTerm)
                lastEnd = matcher.end()
                count++
            }

            val result = out
            if (count == 0 || result == null) return text to 0
            result.append(text, lastEnd, text.length)
            return result.toString() to count
        }

        /**
         * Replaces visible prose text nodes inside XHTML/HTML/NCX documents while preserving:
         * - XML prolog, DOCTYPE, CDATA, comments
         * - Tags and attributes (never modifies id, class, href, alt, src, etc.)
         * - <head>, <title>, <script>, <style>, <svg>, <noscript>, <template> subtrees
         * Chunks with zero rule matches remain byte-for-byte identical.
         */
        fun replaceVisibleProseInXhtml(xhtml: String): Pair<String, Int> {
            if (xhtml.isEmpty()) return xhtml to 0

            val out = StringBuilder(xhtml.length + 64)
            val skipStack = ArrayList<String>()
            var totalReplaced = 0
            var i = 0
            val n = xhtml.length

            while (i < n) {
                val ch = xhtml[i]
                if (ch == '<') {
                    when {
                        xhtml.startsWith("<!--", i) -> {
                            val end = xhtml.indexOf("-->", i + 4)
                            val stop = if (end >= 0) end + 3 else n
                            out.append(xhtml, i, stop)
                            i = stop
                        }
                        xhtml.startsWith("<![CDATA[", i) -> {
                            val end = xhtml.indexOf("]]>", i + 9)
                            val stop = if (end >= 0) end + 3 else n
                            out.append(xhtml, i, stop)
                            i = stop
                        }
                        xhtml.startsWith("<?", i) -> {
                            val end = xhtml.indexOf("?>", i + 2)
                            val stop = if (end >= 0) end + 2 else n
                            out.append(xhtml, i, stop)
                            i = stop
                        }
                        xhtml.startsWith("<!", i) -> {
                            val end = findTagEnd(xhtml, i + 2)
                            out.append(xhtml, i, end)
                            i = end
                        }
                        else -> {
                            val end = findTagEnd(xhtml, i + 1)
                            val rawTag = xhtml.substring(i, end)
                            updateSkipStack(rawTag, skipStack)
                            out.append(rawTag)
                            i = end
                        }
                    }
                } else {
                    val nextTag = xhtml.indexOf('<', i)
                    val stop = if (nextTag >= 0) nextTag else n
                    if (skipStack.isNotEmpty() || isSliceBlank(xhtml, i, stop)) {
                        out.append(xhtml, i, stop)
                    } else {
                        val rawChunk = xhtml.substring(i, stop)
                        val decoded = decodeEntitiesForMatching(rawChunk)
                        val (replaced, count) = replacePlainText(decoded)
                        if (count > 0) {
                            totalReplaced += count
                            out.append(escapeXmlText(replaced))
                        } else {
                            out.append(rawChunk)
                        }
                    }
                    i = stop
                }
            }

            if (totalReplaced == 0) return xhtml to 0
            return out.toString() to totalReplaced
        }
    }

    fun compileTermReplacer(rules: List<TermReplacementSpec>): CompiledTermReplacer? {
        val active = compileActiveRules(rules)
        if (active.isEmpty()) return null
        val patternParts = active.map { rule ->
            val escaped = Pattern.quote(rule.originalTerm)
            val prefix = if (rule.wholeWord && isWordChar(rule.originalTerm.first())) "(?<![\\p{L}\\p{N}_])" else ""
            val suffix = if (rule.wholeWord && isWordChar(rule.originalTerm.last())) "(?![\\p{L}\\p{N}_])" else ""
            val caseFlag = if (rule.caseSensitive) "(?-i:$escaped)" else "(?i:$escaped)"
            "($prefix$caseFlag$suffix)"
        }
        val combined = Pattern.compile(patternParts.joinToString("|"), Pattern.UNICODE_CASE)
        return CompiledTermReplacer(active, combined)
    }

    /**
     * Global, non-overlapping, longest-match-first plain text replacement.
     * Replacement output is never re-scanned by subsequent rules.
     */
    fun splitAndReplacePlainText(text: String, rules: List<TermReplacementSpec>): Pair<String, Int> {
        if (text.isEmpty()) return text to 0
        val compiled = compileTermReplacer(rules) ?: return text to 0
        return compiled.replacePlainText(text)
    }

    private fun isSliceBlank(s: String, start: Int, end: Int): Boolean {
        for (idx in start until end) {
            if (!s[idx].isWhitespace()) return false
        }
        return true
    }

    internal fun decodeEntitiesForMatching(rawChunk: String): String {
        if (!rawChunk.contains('&')) return rawChunk
        return XML_ENTITY_REGEX.replace(rawChunk) { mr ->
            val key = mr.groupValues[1]
            when {
                key.startsWith("#x", ignoreCase = true) -> {
                    val cp = key.substring(2).toIntOrNull(16)
                    if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else mr.value
                }
                key.startsWith("#") -> {
                    val cp = key.substring(1).toIntOrNull(10)
                    if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else mr.value
                }
                else -> COMMON_ENTITIES[key] ?: mr.value
            }
        }
    }

    internal fun escapeXmlText(text: String): String {
        val sb = StringBuilder(text.length + 8)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun formatEditedParagraphInnerXhtml(editedText: String): String {
        val normalized = editedText.replace("\r\n", "\n").replace('\r', '\n').trim()
        val lines = normalized.split('\n')
        return lines.joinToString("<br/>") { escapeXmlText(it) }
    }

    private sealed class InnerSegment {
        data class Markup(val raw: String, val isBr: Boolean = false) : InnerSegment()
        data class TextNode(
            val raw: String,
            val decoded: String,
            val start: Int,
            val end: Int
        ) : InnerSegment()
    }

    private data class TextSpanDiff(
        val origStart: Int,
        val origEnd: Int,
        val replacement: String
    )

    /**
     * Computes word-level (with char-level trimming) non-overlapping diffs between [orig] and [edited]
     * so inline HTML tags (`<em>`, `<strong>`, `<a href>`, `<img/>`, `id=...`) surrounding untouched
     * text stay intact during paragraph edits (BUG-1).
     */
    private fun computeTextDiffs(orig: String, edited: String): List<TextSpanDiff> {
        if (orig == edited) return emptyList()
        var p = 0
        val minLen = minOf(orig.length, edited.length)
        while (p < minLen && orig[p] == edited[p]) p++
        var sOrig = orig.length
        var sEdit = edited.length
        while (sOrig > p && sEdit > p && orig[sOrig - 1] == edited[sEdit - 1]) {
            sOrig--
            sEdit--
        }
        val origMid = orig.substring(p, sOrig)
        val editMid = edited.substring(p, sEdit)
        // Tokenize the changed middle region by word/non-word boundaries to support multiple disjoint edits.
        val tokenRegex = Regex("""\S+|\s+""")
        val oTokens = tokenRegex.findAll(origMid).toList()
        val eTokens = tokenRegex.findAll(editMid).toList()
        val m = oTokens.size
        val n = eTokens.size
        if (m == 0 || n == 0 || m.toLong() * n.toLong() > 160_000L) {
            return listOf(TextSpanDiff(p, sOrig, editMid))
        }
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in m - 1 downTo 0) {
            for (j in n - 1 downTo 0) {
                dp[i][j] = if (oTokens[i].value == eTokens[j].value) {
                    1 + dp[i + 1][j + 1]
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }
        val rawDiffs = ArrayList<TextSpanDiff>()
        var i = 0
        var j = 0
        var oCursor = p
        var eCursor = p
        var pendingOrigStart = -1
        var pendingOrigEnd = -1
        val pendingRepl = StringBuilder()

        fun flushPending() {
            if (pendingOrigStart >= 0) {
                var aStart = pendingOrigStart
                var aEnd = pendingOrigEnd
                var repl = pendingRepl.toString()
                // Trim shared leading/trailing characters so edits beside inline tags (e.g. "world1" -> "planet1")
                // never pull adjacent footnote markers or punctuation out of their tags.
                var lead = 0
                val maxLead = minOf(aEnd - aStart, repl.length)
                while (lead < maxLead && orig[aStart + lead] == repl[lead]) lead++
                var tail = 0
                val maxTail = minOf((aEnd - aStart) - lead, repl.length - lead)
                while (tail < maxTail && orig[aEnd - 1 - tail] == repl[repl.length - 1 - tail]) tail++
                aStart += lead
                aEnd -= tail
                repl = repl.substring(lead, repl.length - tail)
                if (aStart < aEnd || repl.isNotEmpty()) {
                    rawDiffs.add(TextSpanDiff(aStart, aEnd, repl))
                }
                pendingOrigStart = -1
                pendingOrigEnd = -1
                pendingRepl.setLength(0)
            }
        }

        while (i < m && j < n) {
            if (oTokens[i].value == eTokens[j].value) {
                flushPending()
                oCursor += oTokens[i].value.length
                eCursor += eTokens[j].value.length
                i++
                j++
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                if (pendingOrigStart < 0) {
                    pendingOrigStart = oCursor
                    pendingOrigEnd = oCursor
                }
                oCursor += oTokens[i].value.length
                pendingOrigEnd = oCursor
                i++
            } else {
                if (pendingOrigStart < 0) {
                    pendingOrigStart = oCursor
                    pendingOrigEnd = oCursor
                }
                pendingRepl.append(eTokens[j].value)
                eCursor += eTokens[j].value.length
                j++
            }
        }
        while (i < m) {
            if (pendingOrigStart < 0) {
                pendingOrigStart = oCursor
                pendingOrigEnd = oCursor
            }
            oCursor += oTokens[i].value.length
            pendingOrigEnd = oCursor
            i++
        }
        while (j < n) {
            if (pendingOrigStart < 0) {
                pendingOrigStart = oCursor
                pendingOrigEnd = oCursor
            }
            pendingRepl.append(eTokens[j].value)
            eCursor += eTokens[j].value.length
            j++
        }
        flushPending()
        return rawDiffs
    }

    /**
     * Rewrites inner XHTML of a paragraph while preserving inline tags, attributes, images,
     * IDs, footnote links, and untouched XML entities (BUG-1).
     */
    internal fun rewriteParagraphInnerPreservingMarkup(innerRaw: String, editedText: String): String {
        if (innerRaw.indexOf('<') < 0) {
            return formatEditedParagraphInnerXhtml(editedText)
        }
        val normalizedEdited = editedText.replace("\r\n", "\n").replace('\r', '\n').trim()
        val segments = ArrayList<InnerSegment>()
        val visible = StringBuilder(innerRaw.length)
        val skipStack = ArrayList<String>()
        var prevVisibleSpace = false
        var i = 0
        val len = innerRaw.length
        while (i < len) {
            if (innerRaw[i] == '<') {
                val stop = when {
                    innerRaw.startsWith("<!--", i) -> innerRaw.indexOf("-->", i + 4).let { if (it >= 0) it + 3 else len }
                    innerRaw.startsWith("<![CDATA[", i) -> innerRaw.indexOf("]]>", i + 9).let { if (it >= 0) it + 3 else len }
                    innerRaw.startsWith("<?", i) -> innerRaw.indexOf("?>", i + 2).let { if (it >= 0) it + 2 else len }
                    innerRaw.startsWith("<!", i) -> findTagEnd(innerRaw, i + 2)
                    else -> findTagEnd(innerRaw, i + 1)
                }
                val rawTag = innerRaw.substring(i, stop)
                val wasSkipping = skipStack.isNotEmpty()
                if (!rawTag.startsWith("<!--") && !rawTag.startsWith("<![CDATA[") && !rawTag.startsWith("<?") && !rawTag.startsWith("<!")) {
                    updateSkipStack(rawTag, skipStack)
                }
                val parsed = if (!wasSkipping) extractTagName(rawTag) else null
                val isBr = parsed != null && !parsed.first && parsed.second.first == "br"
                segments.add(InnerSegment.Markup(rawTag, isBr = isBr))
                if (isBr && skipStack.isEmpty() && !prevVisibleSpace) {
                    visible.append(' ')
                    prevVisibleSpace = true
                }
                i = stop
            } else {
                val nextTag = innerRaw.indexOf('<', i)
                val stop = if (nextTag >= 0) nextTag else len
                val rawChunk = innerRaw.substring(i, stop)
                if (skipStack.isNotEmpty()) {
                    segments.add(InnerSegment.Markup(rawChunk))
                } else {
                    // Preserve leading whitespace verbatim as Markup when the previous visible char
                    // was already whitespace (e.g. `" with " + <img/> + " charm."`) so visible matches
                    // browser-collapsed paragraph text 1:1 without eating spaces around inline images.
                    val decodedFull = decodeEntitiesForMatching(rawChunk)
                    val collapsedLeadWs = if (prevVisibleSpace) {
                        var k = 0
                        while (k < decodedFull.length && decodedFull[k].isWhitespace()) k++
                        k
                    } else {
                        0
                    }
                    if (collapsedLeadWs > 0 && decodedFull == rawChunk) {
                        segments.add(InnerSegment.Markup(rawChunk.substring(0, collapsedLeadWs)))
                        val restRaw = rawChunk.substring(collapsedLeadWs)
                        if (restRaw.isNotEmpty()) {
                            val startOff = visible.length
                            visible.append(restRaw)
                            segments.add(InnerSegment.TextNode(restRaw, restRaw, startOff, visible.length))
                            prevVisibleSpace = restRaw.last().isWhitespace()
                        }
                    } else if (collapsedLeadWs > 0) {
                        // Raw chunk contains entities: split decoded text cleanly
                        val restDec = decodedFull.substring(collapsedLeadWs)
                        if (restDec.isEmpty()) {
                            segments.add(InnerSegment.Markup(rawChunk))
                        } else {
                            val startOff = visible.length
                            visible.append(restDec)
                            segments.add(InnerSegment.TextNode(rawChunk, restDec, startOff, visible.length))
                            prevVisibleSpace = restDec.last().isWhitespace()
                        }
                    } else {
                        val startOff = visible.length
                        visible.append(decodedFull)
                        segments.add(InnerSegment.TextNode(rawChunk, decodedFull, startOff, visible.length))
                        if (decodedFull.isNotEmpty()) {
                            prevVisibleSpace = decodedFull.last().isWhitespace()
                        }
                    }
                }
                i = stop
            }
        }

        val origVisible = visible.toString()
        val leadingWs = origVisible.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) 0 else it }
        val trailingWs = origVisible.indexOfLast { !it.isWhitespace() }.let { if (it < 0) origVisible.length else it + 1 }
        val origTrimmed = origVisible.substring(leadingWs, trailingWs)
        val diffs = computeTextDiffs(origTrimmed, normalizedEdited).map {
            TextSpanDiff(it.origStart + leadingWs, it.origEnd + leadingWs, it.replacement)
        }
        if (diffs.isEmpty()) return innerRaw

        // On a complete rewrite where no original word survives and there are no protected
        // elements (images, SVGs, or links/anchors), emit clean formatted XHTML without empty inline tags
        // or leftover leading/trailing whitespace.
        val hasProtectedTag = segments.any { seg ->
            seg is InnerSegment.Markup && (
                seg.raw.contains("<img", ignoreCase = true) ||
                    seg.raw.contains("<svg", ignoreCase = true) ||
                    Regex("""<a[\s>]""", RegexOption.IGNORE_CASE).containsMatchIn(seg.raw)
                )
        }
        if (!hasProtectedTag) {
            val origMask = BooleanArray(origVisible.length) { true }
            for (d in diffs) {
                for (idx in d.origStart until minOf(d.origEnd, origMask.size)) {
                    origMask[idx] = false
                }
            }
            val wordRanges = Regex("""[\p{L}\p{N}]+""").findAll(origVisible)
            val keptAnyWord = wordRanges.any { m ->
                m.range.all { idx -> idx < origMask.size && origMask[idx] }
            }
            if (!keptAnyWord) {
                return formatEditedParagraphInnerXhtml(editedText)
            }
        }

        val out = StringBuilder(innerRaw.length + normalizedEdited.length)
        var diffIdx = 0
        for (seg in segments) {
            when (seg) {
                is InnerSegment.Markup -> out.append(seg.raw)
                is InnerSegment.TextNode -> {
                    val nodeStart = seg.start
                    val nodeEnd = seg.end
                    var cursor = nodeStart
                    var touched = false
                    while (diffIdx < diffs.size) {
                        val d = diffs[diffIdx]
                        // Pure insertion anchored at this node's start/inside this node
                        val isPureInsertHere = d.origStart == d.origEnd && d.origStart in nodeStart..nodeEnd &&
                            (nodeEnd > nodeStart || d.origStart == nodeStart)
                        if (!isPureInsertHere && d.origEnd <= nodeStart) {
                            diffIdx++
                            continue
                        }
                        if (!isPureInsertHere && d.origStart >= nodeEnd) break
                        touched = true
                        val overlapStart = maxOf(nodeStart, d.origStart)
                        val overlapEnd = minOf(nodeEnd, d.origEnd)
                        if (overlapStart > cursor) {
                            out.append(escapeXmlText(seg.decoded.substring(cursor - nodeStart, overlapStart - nodeStart)))
                        }
                        if (d.origStart >= nodeStart && d.origStart <= nodeEnd) {
                            val lines = d.replacement.split('\n')
                            out.append(lines.joinToString("<br/>") { escapeXmlText(it) })
                        }
                        cursor = maxOf(cursor, overlapEnd)
                        if (d.origEnd <= nodeEnd) {
                            diffIdx++
                            if (d.origEnd == nodeEnd && d.origStart == d.origEnd) break
                        } else {
                            break
                        }
                    }
                    if (!touched) {
                        out.append(seg.raw)
                    } else if (cursor < nodeEnd) {
                        out.append(escapeXmlText(seg.decoded.substring(cursor - nodeStart, nodeEnd - nodeStart)))
                    }
                }
            }
        }
        // Append any trailing pure insertion beyond the last text node
        while (diffIdx < diffs.size) {
            val d = diffs[diffIdx++]
            if (d.replacement.isNotEmpty()) {
                out.append(d.replacement.split('\n').joinToString("<br/>") { escapeXmlText(it) })
            }
        }
        return out.toString()
    }

    private data class OpenElementFrame(
        val tagName: String,
        val innerOutStart: Int,
        val pathSegment: String = "",
        val inBody: Boolean = false,
        var childElementCount: Int = 0,
        var hasNestedBlock: Boolean = false
    )

    private fun extractTagName(rawTag: String): Pair<Boolean, Pair<String, Boolean>>? {
        if (rawTag.length < 3) return null
        val inner = rawTag.substring(1, rawTag.length - 1).trim()
        if (inner.isEmpty()) return null
        val isClosing = inner.startsWith('/')
        val isSelfClosing = !isClosing && inner.endsWith('/')
        val body = if (isClosing) inner.substring(1).trim() else inner
        val nameEnd = body.indexOfFirst { it.isWhitespace() || it == '/' }
        val rawName = if (nameEnd >= 0) body.substring(0, nameEnd) else body
        val localName = rawName.substringAfter(':').lowercase(Locale.ROOT)
        if (localName.isEmpty()) return null
        return isClosing to (localName to isSelfClosing)
    }

    private fun extractInnerVisibleText(innerRaw: String): String {
        if (innerRaw.isEmpty()) return ""
        val sb = StringBuilder(innerRaw.length)
        val skipStack = ArrayList<String>()
        var i = 0
        val n = innerRaw.length
        while (i < n) {
            if (innerRaw[i] == '<') {
                when {
                    innerRaw.startsWith("<!--", i) -> {
                        val end = innerRaw.indexOf("-->", i + 4)
                        i = if (end >= 0) end + 3 else n
                    }
                    innerRaw.startsWith("<![CDATA[", i) -> {
                        val end = innerRaw.indexOf("]]>", i + 9)
                        i = if (end >= 0) end + 3 else n
                    }
                    innerRaw.startsWith("<?", i) -> {
                        val end = innerRaw.indexOf("?>", i + 2)
                        i = if (end >= 0) end + 2 else n
                    }
                    innerRaw.startsWith("<!", i) -> {
                        i = findTagEnd(innerRaw, i + 2)
                    }
                    else -> {
                        val end = findTagEnd(innerRaw, i + 1)
                        val rawTag = innerRaw.substring(i, end)
                        updateSkipStack(rawTag, skipStack)
                        val parsed = extractTagName(rawTag)
                        if (parsed != null && !parsed.first && parsed.second.first == "br") {
                            sb.append(' ')
                        }
                        i = end
                    }
                }
            } else {
                val nextTag = innerRaw.indexOf('<', i)
                val stop = if (nextTag >= 0) nextTag else n
                if (skipStack.isEmpty()) {
                    sb.append(decodeEntitiesForMatching(innerRaw.substring(i, stop)))
                }
                i = stop
            }
        }
        return sb.toString()
    }

    /**
     * Shared D-1 matching spec (mirrored by runtime `findMatchingParagraphEdit`):
     * 1. Exact `(elementPath + originalText)` hit (when elementPath != "root").
     * 2. Exact `(occurrenceIndex + originalText)` hit (when occurrenceIndex != null).
     * 3. First unconsumed normalized `originalText` fallback (for specs without occurrenceIndex).
     * Each edit is consumed at most once so duplicate paragraphs in the same chapter are never clobbered.
     */
    internal fun findMatchingParagraphEditIndex(
        activeEdits: List<ParagraphReplacementSpec>,
        normalizedKeys: List<String>,
        consumed: BooleanArray,
        elementPath: String,
        normalizedCandidateText: String,
        occurrenceIndex: Int
    ): Int {
        if (normalizedCandidateText.isEmpty() || activeEdits.isEmpty()) return -1
        var occurrenceFallback = -1
        var textFallback = -1
        for (idx in activeEdits.indices) {
            if (consumed[idx]) continue
            if (normalizedKeys[idx] != normalizedCandidateText) continue
            val spec = activeEdits[idx]
            if (spec.elementPath.isNotBlank() && spec.elementPath != "root" && spec.elementPath == elementPath) {
                return idx
            }
            if (occurrenceFallback < 0 && spec.occurrenceIndex != null && spec.occurrenceIndex == occurrenceIndex) {
                occurrenceFallback = idx
            } else if (textFallback < 0 && spec.occurrenceIndex == null) {
                textFallback = idx
            }
        }
        return if (occurrenceFallback >= 0) occurrenceFallback else textFallback
    }

    /**
     * Replaces matching leaf paragraph blocks inside XHTML/HTML documents while preserving the
     * exact opening and closing tags, classes, styles, attributes, and surrounding CSS layout.
     * Each edit is consumed at most once following the shared D-1 precedence spec.
     */
    fun replaceParagraphsInXhtml(
        xhtml: String,
        edits: List<ParagraphReplacementSpec>
    ): Pair<String, Int> {
        if (xhtml.isEmpty()) return xhtml to 0
        val activeEdits = edits.filter { spec ->
            spec.enabled &&
                normalizeParagraphKey(spec.originalText).isNotEmpty() &&
                spec.editedText.isNotBlank() &&
                normalizeParagraphKey(spec.originalText) != normalizeParagraphKey(spec.editedText)
        }
        if (activeEdits.isEmpty()) return xhtml to 0

        val normalizedKeys = activeEdits.map { normalizeParagraphKey(it.originalText) }
        val consumed = BooleanArray(activeEdits.size)
        val seenOccurrences = HashMap<String, Int>()
        val hasExplicitBody = BODY_OPEN_REGEX.containsMatchIn(xhtml)

        val out = StringBuilder(xhtml.length + 128)
        val skipStack = ArrayList<String>()
        val openStack = ArrayList<OpenElementFrame>()
        var replacedCount = 0
        var i = 0
        val n = xhtml.length

        while (i < n) {
            if (xhtml[i] == '<') {
                when {
                    xhtml.startsWith("<!--", i) -> {
                        val end = xhtml.indexOf("-->", i + 4)
                        val stop = if (end >= 0) end + 3 else n
                        out.append(xhtml, i, stop)
                        i = stop
                    }
                    xhtml.startsWith("<![CDATA[", i) -> {
                        val end = xhtml.indexOf("]]>", i + 9)
                        val stop = if (end >= 0) end + 3 else n
                        out.append(xhtml, i, stop)
                        i = stop
                    }
                    xhtml.startsWith("<?", i) -> {
                        val end = xhtml.indexOf("?>", i + 2)
                        val stop = if (end >= 0) end + 2 else n
                        out.append(xhtml, i, stop)
                        i = stop
                    }
                    xhtml.startsWith("<!", i) -> {
                        val end = findTagEnd(xhtml, i + 2)
                        out.append(xhtml, i, end)
                        i = end
                    }
                    else -> {
                        val end = findTagEnd(xhtml, i + 1)
                        val rawTag = xhtml.substring(i, end)
                        val wasSkipping = skipStack.isNotEmpty()
                        updateSkipStack(rawTag, skipStack)
                        val parsed = extractTagName(rawTag)
                        if (parsed == null || wasSkipping || skipStack.isNotEmpty()) {
                            out.append(rawTag)
                            i = end
                            continue
                        }

                        val (isClosing, tagMeta) = parsed
                        val (localName, isSelfClosing) = tagMeta
                        if (isClosing) {
                            val matchIdx = openStack.indexOfLast { it.tagName == localName }
                            if (matchIdx >= 0) {
                                val frame = openStack[matchIdx]
                                val bodyRelativePath = if (frame.inBody) {
                                    buildString {
                                        for (k in 0..matchIdx) {
                                            val seg = openStack[k].pathSegment
                                            if (seg.isNotEmpty()) {
                                                if (isNotEmpty()) append('/')
                                                append(seg)
                                            }
                                        }
                                    }.ifEmpty { "root" }
                                } else {
                                    "root"
                                }
                                while (openStack.size > matchIdx) {
                                    openStack.removeAt(openStack.lastIndex)
                                }
                                if (!frame.hasNestedBlock && localName in PARAGRAPH_LEAF_TAGS) {
                                    val innerRaw = out.substring(frame.innerOutStart, out.length)
                                    val normalizedVisible = normalizeParagraphKey(extractInnerVisibleText(innerRaw))
                                    if (normalizedVisible.isNotEmpty()) {
                                        val occIdx = seenOccurrences[normalizedVisible] ?: 0
                                        seenOccurrences[normalizedVisible] = occIdx + 1
                                        val matchedIdx = findMatchingParagraphEditIndex(
                                            activeEdits = activeEdits,
                                            normalizedKeys = normalizedKeys,
                                            consumed = consumed,
                                            elementPath = bodyRelativePath,
                                            normalizedCandidateText = normalizedVisible,
                                            occurrenceIndex = occIdx
                                        )
                                        if (matchedIdx >= 0) {
                                            consumed[matchedIdx] = true
                                            out.setLength(frame.innerOutStart)
                                            out.append(rewriteParagraphInnerPreservingMarkup(innerRaw, activeEdits[matchedIdx].editedText))
                                            replacedCount++
                                        }
                                    }
                                }
                            }
                            out.append(rawTag)
                        } else {
                            val parentFrame = openStack.lastOrNull()
                            val childIdx = parentFrame?.childElementCount ?: 0
                            if (parentFrame != null) {
                                parentFrame.childElementCount = childIdx + 1
                            }
                            val insideBody = when {
                                localName == "body" -> true
                                parentFrame != null -> parentFrame.inBody
                                else -> !hasExplicitBody
                            }
                            val pathSeg = if (localName == "body" || !insideBody) {
                                ""
                            } else {
                                "$localName[$childIdx]"
                            }
                            if (!isSelfClosing && localName !in VOID_TAGS) {
                                if (localName in BLOCK_TAGS) {
                                    for (frame in openStack) {
                                        frame.hasNestedBlock = true
                                    }
                                }
                                out.append(rawTag)
                                openStack.add(
                                    OpenElementFrame(
                                        tagName = localName,
                                        innerOutStart = out.length,
                                        pathSegment = pathSeg,
                                        inBody = insideBody
                                    )
                                )
                            } else {
                                out.append(rawTag)
                            }
                        }
                        i = end
                    }
                }
            } else {
                val nextTag = xhtml.indexOf('<', i)
                val stop = if (nextTag >= 0) nextTag else n
                out.append(xhtml, i, stop)
                i = stop
            }
        }

        if (replacedCount == 0) return xhtml to 0
        return out.toString() to replacedCount
    }

    /**
     * Replaces visible prose text nodes inside XHTML/HTML/NCX documents while preserving:
     * - XML prolog, DOCTYPE, CDATA, comments
     * - Tags and attributes (never modifies id, class, href, alt, src, etc.)
     * - <head>, <title>, <script>, <style>, <svg>, <noscript>, <template> subtrees
     * Chunks with zero rule matches remain byte-for-byte identical.
     */
    fun replaceVisibleProseInXhtml(xhtml: String, rules: List<TermReplacementSpec>): Pair<String, Int> {
        if (xhtml.isEmpty()) return xhtml to 0
        val compiled = compileTermReplacer(rules) ?: return xhtml to 0
        return compiled.replaceVisibleProseInXhtml(xhtml)
    }

    /**
     * Prepares clean, editable UTF-8 chapter HTML for sharing with external AI chatbots:
     * applies active paragraph overrides first, then glossary rules, and strips `<script>` blocks.
     */
    fun prepareChapterHtmlForShare(
        rawXhtml: String,
        rules: List<TermReplacementSpec> = emptyList(),
        paragraphEdits: List<ParagraphReplacementSpec> = emptyList()
    ): String {
        if (rawXhtml.isEmpty()) return rawXhtml
        val afterParagraphs = replaceParagraphsInXhtml(rawXhtml, paragraphEdits).first
        val afterTerms = replaceVisibleProseInXhtml(afterParagraphs, rules).first
        return SCRIPT_BLOCK_REGEX.replace(afterTerms, "")
    }

    /**
     * Extracts clean plain-text chapter prose (paragraphs separated by blank lines, line breaks
     * preserved) after applying active paragraph edits and glossary rules.
     */
    fun extractChapterPlainText(
        xhtml: String,
        rules: List<TermReplacementSpec> = emptyList(),
        paragraphEdits: List<ParagraphReplacementSpec> = emptyList(),
        chapterTitle: String? = null
    ): String {
        if (xhtml.isBlank()) return ""
        val afterParagraphs = replaceParagraphsInXhtml(xhtml, paragraphEdits).first
        val effectiveXhtml = replaceVisibleProseInXhtml(afterParagraphs, rules).first

        val sb = StringBuilder(effectiveXhtml.length / 2)
        val skipStack = ArrayList<String>()
        var hasBodyTag = false
        var insideBody = false
        var i = 0
        val n = effectiveXhtml.length

        // Detect whether explicit <body> exists so head text outside skip tags doesn't leak
        hasBodyTag = BODY_OPEN_REGEX.containsMatchIn(effectiveXhtml)

        fun appendParagraphBreak() {
            val len = sb.length
            if (len == 0) return
            val endsWithTwo = len >= 2 && sb[len - 1] == '\n' && sb[len - 2] == '\n'
            if (!endsWithTwo) {
                if (sb[len - 1] == '\n') sb.append('\n') else sb.append("\n\n")
            }
        }

        while (i < n) {
            if (effectiveXhtml[i] == '<') {
                when {
                    effectiveXhtml.startsWith("<!--", i) -> {
                        val end = effectiveXhtml.indexOf("-->", i + 4)
                        i = if (end >= 0) end + 3 else n
                    }
                    effectiveXhtml.startsWith("<![CDATA[", i) -> {
                        val end = effectiveXhtml.indexOf("]]>", i + 9)
                        i = if (end >= 0) end + 3 else n
                    }
                    effectiveXhtml.startsWith("<?", i) -> {
                        val end = effectiveXhtml.indexOf("?>", i + 2)
                        i = if (end >= 0) end + 2 else n
                    }
                    effectiveXhtml.startsWith("<!", i) -> {
                        i = findTagEnd(effectiveXhtml, i + 2)
                    }
                    else -> {
                        val end = findTagEnd(effectiveXhtml, i + 1)
                        val rawTag = effectiveXhtml.substring(i, end)
                        updateSkipStack(rawTag, skipStack)
                        val parsed = extractTagName(rawTag)
                        if (parsed != null) {
                            val (isClosing, tagMeta) = parsed
                            val localName = tagMeta.first
                            if (localName == "body") {
                                insideBody = !isClosing
                            } else if ((!hasBodyTag || insideBody) && skipStack.isEmpty()) {
                                if (localName == "br" && !isClosing) {
                                    if (sb.isNotEmpty() && sb[sb.length - 1] != '\n') sb.append('\n')
                                } else if (localName in BLOCK_TAGS) {
                                    appendParagraphBreak()
                                }
                            }
                        }
                        i = end
                    }
                }
            } else {
                val nextTag = effectiveXhtml.indexOf('<', i)
                val stop = if (nextTag >= 0) nextTag else n
                if ((!hasBodyTag || insideBody) && skipStack.isEmpty()) {
                    val decoded = decodeEntitiesForMatching(effectiveXhtml.substring(i, stop))
                    val cleaned = decoded.replace(MULTI_WS_REGEX, " ")
                    if (cleaned.isNotEmpty()) {
                        if (cleaned == " ") {
                            if (sb.isNotEmpty() && !sb[sb.length - 1].isWhitespace()) {
                                sb.append(' ')
                            }
                        } else {
                            val startTrimmed = if (sb.isEmpty() || sb[sb.length - 1].isWhitespace()) {
                                cleaned.trimStart()
                            } else {
                                cleaned
                            }
                            sb.append(startTrimmed)
                        }
                    }
                }
                i = stop
            }
        }

        val bodyText = sb.toString()
            .lines()
            .map { it.trim() }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

        val cleanTitle = chapterTitle?.trim()?.takeIf { it.isNotEmpty() }
        return if (cleanTitle != null && bodyText.isNotEmpty() && !bodyText.startsWith(cleanTitle)) {
            "$cleanTitle\n\n$bodyText"
        } else {
            bodyText
        }
    }

    private fun findTagEnd(s: String, start: Int): Int {
        var quote: Char? = null
        var idx = start
        val len = s.length
        while (idx < len) {
            val c = s[idx]
            if (quote != null) {
                if (c == quote) quote = null
            } else {
                if (c == '"' || c == '\'') {
                    quote = c
                } else if (c == '>') {
                    return idx + 1
                }
            }
            idx++
        }
        return len
    }

    private fun updateSkipStack(rawTag: String, skipStack: ArrayList<String>) {
        if (rawTag.length < 3) return
        val inner = rawTag.substring(1, rawTag.length - 1).trim()
        if (inner.isEmpty()) return
        val isClosing = inner.startsWith('/')
        val body = if (isClosing) inner.substring(1).trim() else inner
        val nameEnd = body.indexOfFirst { it.isWhitespace() || it == '/' }
        val rawName = if (nameEnd >= 0) body.substring(0, nameEnd) else body
        val localName = rawName.substringAfter(':').lowercase(Locale.ROOT)
        if (localName !in SKIP_TAGS) return

        if (isClosing) {
            val lastIdx = skipStack.lastIndexOf(localName)
            if (lastIdx >= 0) {
                for (k in skipStack.lastIndex downTo lastIdx) {
                    skipStack.removeAt(k)
                }
            }
        } else if (!inner.endsWith('/')) {
            skipStack.add(localName)
        }
    }

    private fun isProseArchiveEntry(entryName: String): Boolean {
        val ext = entryName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext == "xhtml" || ext == "html" || ext == "htm" || ext == "ncx"
    }

    private fun normalizeArchiveKey(path: String): String =
        runCatching { ArchivePathGuard.normalize(path) }.getOrDefault(path.replace('\\', '/').trimStart('/'))

    private fun filterParagraphEditsForEntry(
        entryName: String,
        activeEdits: List<ParagraphReplacementSpec>
    ): List<ParagraphReplacementSpec> {
        if (activeEdits.isEmpty()) return emptyList()
        val entryKey = normalizeArchiveKey(entryName)
        return activeEdits.filter { spec ->
            val targetHref = spec.chapterHref?.takeIf { it.isNotBlank() } ?: return@filter true
            normalizeArchiveKey(targetHref) == entryKey
        }
    }

    /**
     * Scans prose files in [sourceEpub] in read-only mode to estimate how many entries,
     * occurrences, and paragraphs active glossary rules and paragraph edits will modify during export.
     */
    fun previewReplacementSummary(
        sourceEpub: File,
        rules: List<TermReplacementSpec>,
        paragraphEdits: List<ParagraphReplacementSpec> = emptyList()
    ): EpubTermExportResult {
        val compiled = compileTermReplacer(rules)
        val activeParaEdits = paragraphEdits.filter {
            it.enabled && normalizeParagraphKey(it.originalText).isNotEmpty() && it.editedText.isNotBlank()
        }
        if ((compiled == null && activeParaEdits.isEmpty()) || !sourceEpub.isFile) {
            return EpubTermExportResult(modifiedEntryCount = 0, totalReplacements = 0, outputBytesWritten = 0L, replacedParagraphs = 0)
        }
        var modifiedEntries = 0
        var totalReplacements = 0
        var totalReplacedParagraphs = 0
        ZipFile(sourceEpub).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || !isProseArchiveEntry(entry.name)) continue
                val bytes = zip.getInputStream(entry).use {
                    ArchivePathGuard.readBoundedStream(it, entry.compressedSize, expectedSizeHint = entry.size)
                }
                var text = String(bytes, Charsets.UTF_8)
                val entryEdits = filterParagraphEditsForEntry(entry.name, activeParaEdits)
                val (afterPara, paraCount) = if (entryEdits.isNotEmpty()) {
                    replaceParagraphsInXhtml(text, entryEdits)
                } else {
                    text to 0
                }
                text = afterPara
                val (_, termCount) = compiled?.replaceVisibleProseInXhtml(text) ?: (text to 0)
                if (paraCount > 0 || termCount > 0) {
                    modifiedEntries++
                    totalReplacements += termCount
                    totalReplacedParagraphs += paraCount
                }
            }
        }
        return EpubTermExportResult(
            modifiedEntryCount = modifiedEntries,
            totalReplacements = totalReplacements,
            outputBytesWritten = 0L,
            replacedParagraphs = totalReplacedParagraphs
        )
    }

    /**
     * Creates a new modified EPUB ZIP copy streamed to [outputStream].
     * Strictly guarantees:
     * - [sourceEpub] is opened read-only and never modified.
     * - `mimetype` entry is written first as uncompressed ZipEntry.STORED per EPUB OCF spec.
     * - Active paragraph overrides and glossary rules rewrite only visible prose text nodes in XHTML/HTML/NCX entries.
     * - Fonts, CSS, images, META-INF, OPF, and unmatched entries are copied byte-for-byte.
     */
    fun exportModifiedEpub(
        sourceEpub: File,
        outputStream: OutputStream,
        rules: List<TermReplacementSpec>,
        paragraphEdits: List<ParagraphReplacementSpec> = emptyList()
    ): EpubTermExportResult {
        require(sourceEpub.isFile) { "Source EPUB file does not exist: ${sourceEpub.absolutePath}" }
        val compiled = compileTermReplacer(rules)
        val activeParaEdits = paragraphEdits.filter {
            it.enabled && normalizeParagraphKey(it.originalText).isNotEmpty() && it.editedText.isNotBlank()
        }
        var modifiedEntries = 0
        var totalReplacements = 0
        var totalReplacedParagraphs = 0

        val countingOut = CountingOutputStream(outputStream)
        ZipFile(sourceEpub).use { zip ->
            ZipOutputStream(countingOut).use { zos ->
                val allEntries = ArrayList<ZipEntry>()
                val rawEntries = zip.entries()
                var totalEntries = 0
                while (rawEntries.hasMoreElements()) {
                    val entry = rawEntries.nextElement()
                    totalEntries++
                    if (totalEntries > ArchivePathGuard.MAX_ARCHIVE_ENTRIES) {
                        throw ZipBombException("Archive exceeds ${ArchivePathGuard.MAX_ARCHIVE_ENTRIES} entries")
                    }
                    if (!entry.isDirectory) allEntries.add(entry)
                }
                val mimetypeEntry = allEntries.firstOrNull { it.name.equals("mimetype", ignoreCase = true) }
                val mimeBytes = if (mimetypeEntry != null) {
                    zip.getInputStream(mimetypeEntry).use {
                        ArchivePathGuard.readBoundedStream(it, mimetypeEntry.compressedSize, maxBytes = 4096)
                    }
                } else {
                    "application/epub+zip".toByteArray(Charsets.US_ASCII)
                }
                writeStoredEntry(zos, "mimetype", mimeBytes)

                for (entry in allEntries) {
                    if (entry.name.equals("mimetype", ignoreCase = true)) continue
                    val copyEntry = ZipEntry(entry.name).apply {
                        if (entry.time > 0L) time = entry.time
                    }
                    val shouldInspect = (compiled != null || activeParaEdits.isNotEmpty()) && isProseArchiveEntry(entry.name)
                    if (!shouldInspect) {
                        zos.putNextEntry(copyEntry)
                        zip.getInputStream(entry).use {
                            ArchivePathGuard.copyBoundedStream(it, zos, entry.compressedSize)
                        }
                        zos.closeEntry()
                        continue
                    }

                    val rawBytes = zip.getInputStream(entry).use {
                        ArchivePathGuard.readBoundedStream(it, entry.compressedSize, expectedSizeHint = entry.size)
                    }
                    val originalText = String(rawBytes, Charsets.UTF_8)
                    val entryEdits = filterParagraphEditsForEntry(entry.name, activeParaEdits)
                    val (afterPara, paraCount) = if (entryEdits.isNotEmpty()) {
                        replaceParagraphsInXhtml(originalText, entryEdits)
                    } else {
                        originalText to 0
                    }
                    val (afterTerms, termCount) = compiled?.replaceVisibleProseInXhtml(afterPara) ?: (afterPara to 0)
                    val outBytes = if (paraCount > 0 || termCount > 0) {
                        modifiedEntries++
                        totalReplacedParagraphs += paraCount
                        totalReplacements += termCount
                        afterTerms.toByteArray(Charsets.UTF_8)
                    } else {
                        rawBytes
                    }

                    zos.putNextEntry(copyEntry)
                    zos.write(outBytes)
                    zos.closeEntry()
                }
            }
        }

        return EpubTermExportResult(
            modifiedEntryCount = modifiedEntries,
            totalReplacements = totalReplacements,
            outputBytesWritten = countingOut.bytesWritten,
            replacedParagraphs = totalReplacedParagraphs
        )
    }

    fun exportArchiveImagesAsZip(
        archive: EpubArchiveSession,
        imagePaths: List<String>,
        outputStream: OutputStream
    ): Int {
        return archive.useRetained { retained ->
            var added = 0
            val usedNames = HashSet<String>()
            ZipOutputStream(outputStream).use { zos ->
                for (path in imagePaths) {
                    val bytes = retained.readEntryBytes(path) ?: continue
                    if (bytes.isEmpty()) continue
                    val baseName = path.substringAfterLast('/').ifBlank { "image_${added + 1}.bin" }
                    var zipEntryName = baseName
                    var suffix = 2
                    while (!usedNames.add(zipEntryName.lowercase(Locale.ROOT))) {
                        val stem = baseName.substringBeforeLast('.', baseName)
                        val ext = baseName.substringAfterLast('.', "")
                        zipEntryName = if (ext.isNotEmpty() && ext != baseName) "${stem}_${suffix}.$ext" else "${stem}_$suffix"
                        suffix++
                    }
                    zos.putNextEntry(ZipEntry(zipEntryName))
                    zos.write(bytes)
                    zos.closeEntry()
                    added++
                }
            }
            added
        } ?: 0
    }

    private fun writeStoredEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        val crc = CRC32().apply { update(data) }.value
        val stored = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = data.size.toLong()
            compressedSize = data.size.toLong()
            this.crc = crc
        }
        zos.putNextEntry(stored)
        zos.write(data)
        zos.closeEntry()
    }

    private class CountingOutputStream(private val delegate: OutputStream) : OutputStream() {
        var bytesWritten: Long = 0L
            private set

        override fun write(b: Int) {
            delegate.write(b)
            bytesWritten++
        }

        override fun write(b: ByteArray) {
            delegate.write(b)
            bytesWritten += b.size
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            delegate.write(b, off, len)
            bytesWritten += len
        }

        override fun flush() {
            delegate.flush()
        }

        override fun close() {
            // Do not close outer OutputStream when used inside ZipOutputStream unless caller owns it
            delegate.flush()
        }
    }
}
