package app.bookflow.core.book

import java.security.MessageDigest
import java.util.Locale
import org.jsoup.nodes.Comment
import org.jsoup.nodes.DataNode
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.Range
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser

enum class ParseMode {
    /** Tolerant HTML5 parser with full named-entity decoding and recovery for messy EPUBs. */
    HTML5_TOLERANT,

    /** Strict case-preserving XML parser for well-formed EPUB 3 XHTML chapters. */
    XML_STRICT
}

/**
 * Pure Kotlin parser producing a source-tracked [BookDocument] backed by jsoup.
 *
 * Guarantees:
 * - Never executes scripts or accesses the network (in-memory string parser only).
 * - Never mutates [rawMarkup].
 * - Preserves exact UTF-16 source spans so downstream steps can patch only modified blocks.
 * - Matches BookFlow's body-relative `tag[childIndex]/...` path convention for smooth migration.
 */
object BookDocumentParser {

    private val SKIP_SUBTREE_TAGS = setOf(
        "head", "title", "script", "style", "svg", "noscript", "template"
    )

    private val LEAF_BLOCK_TAGS = setOf(
        "p", "blockquote", "li", "dd", "dt",
        "h1", "h2", "h3", "h4", "h5", "h6",
        "div", "figcaption", "pre", "td", "th"
    )

    private val CONTAINER_BLOCK_TAGS = LEAF_BLOCK_TAGS + setOf(
        "ol", "ul", "dl", "section", "article", "aside",
        "header", "footer", "main", "nav", "figure",
        "table", "thead", "tbody", "tfoot", "tr"
    )

    private val PROTECTED_MEDIA_TAGS = setOf("img", "svg", "math", "picture", "video", "audio")
    private val RUBY_ANNOTATION_TAGS = setOf("rt", "rp")
    private val MULTI_WS_REGEX = Regex("[\\s\\u00A0]+")

    fun parse(
        rawMarkup: String,
        chapterHref: String = "",
        defaultLanguage: String? = null,
        mode: ParseMode = ParseMode.HTML5_TOLERANT
    ): BookDocument {
        val normalizedHref = normalizeHref(chapterHref)
        val diagnostics = ArrayList<String>()

        val parser = when (mode) {
            ParseMode.HTML5_TOLERANT -> Parser.htmlParser().setTrackPosition(true)
            ParseMode.XML_STRICT -> Parser.xmlParser().setTrackPosition(true)
        }
        val doc: Document = parser.parseInput(rawMarkup, "")

        val htmlEl = findFirstElementByLocalName(doc, "html")
        val headEl = findFirstElementByLocalName(doc, "head")
        val bodyEl = when (mode) {
            ParseMode.HTML5_TOLERANT -> doc.body()
            ParseMode.XML_STRICT -> findFirstElementByLocalName(doc, "body")
        } ?: doc

        val title = headEl?.let { findFirstElementByLocalName(it, "title")?.text()?.trim()?.takeIf(String::isNotEmpty) }
            ?: findFirstElementByLocalName(doc, "title")?.text()?.trim()?.takeIf(String::isNotEmpty)

        val rootLang = extractLang(htmlEl) ?: extractLang(bodyEl) ?: defaultLanguage?.trim()?.takeIf(String::isNotEmpty)
        val rootDir = extractDir(bodyEl) ?: extractDir(htmlEl)

        val blocks = ArrayList<BlockNode>()
        var implicitTagCount = 0

        fun visit(
            el: Element,
            pathSegments: List<String>,
            inheritedLang: String?,
            inheritedDir: String?,
            inBody: Boolean,
            inFootnoteContainer: Boolean
        ) {
            val localName = localTagName(el.tagName())
            if (localName in SKIP_SUBTREE_TAGS) return

            val currentLang = extractLang(el) ?: inheritedLang
            val currentDir = extractDir(el) ?: inheritedDir
            val currentInFootnote = inFootnoteContainer || isFootnoteContainer(el)

            val isLeafCandidate = inBody && localName in LEAF_BLOCK_TAGS
            val hasNestedBlock = isLeafCandidate && containsNestedBlock(el)

            if (isLeafCandidate && !hasNestedBlock) {
                val visible = extractText(el, forSpeech = false)
                val hasMedia = containsProtectedMedia(el)
                if (visible.isNotEmpty() || hasMedia) {
                    val spoken = extractText(el, forSpeech = true)
                    val openSpan = el.sourceRange().toSourceSpan()
                    val closeSpan = el.endSourceRange().toSourceSpan()
                    if (openSpan.isImplicit || closeSpan.isImplicit) {
                        implicitTagCount++
                    }
                    val innerStart = if (openSpan.isExplicit && closeSpan.isExplicit && openSpan.endOffset <= closeSpan.startOffset) {
                        openSpan.endOffset
                    } else {
                        -1
                    }
                    val innerEnd = if (innerStart >= 0) closeSpan.startOffset else -1
                    val rawHtml = if (innerStart >= 0 && innerEnd <= rawMarkup.length) {
                        rawMarkup.substring(innerStart, innerEnd)
                    } else {
                        el.html()
                    }
                    val structuralPath = if (pathSegments.isEmpty()) localName else pathSegments.joinToString("/")
                    val elementId = el.id().trim().takeIf { it.isNotEmpty() }
                    val kind = classifyBlockKind(localName)
                    val headingLevel = if (kind == BlockKind.HEADING) localName.substring(1).toIntOrNull() else null
                    val hasInlineMarkup = el.children().isNotEmpty()
                    val footnoteRefs = countFootnoteRefs(el)

                    blocks.add(
                        BlockNode(
                            blockId = computeBlockId(normalizedHref, structuralPath),
                            elementId = elementId,
                            structuralPath = structuralPath,
                            tagName = localName,
                            kind = kind,
                            headingLevel = headingLevel,
                            language = currentLang,
                            direction = currentDir,
                            isFootnoteContainer = currentInFootnote,
                            openTagSpan = openSpan,
                            closeTagSpan = closeSpan,
                            innerStartOffset = innerStart,
                            innerEndOffset = innerEnd,
                            rawHtml = rawHtml,
                            visibleText = visible,
                            spokenText = spoken,
                            hasInlineMarkup = hasInlineMarkup,
                            hasProtectedMedia = hasMedia,
                            footnoteRefCount = footnoteRefs
                        )
                    )
                }
                return
            }

            val children = el.children()
            for (idx in children.indices) {
                val child = children[idx]
                val childLocal = localTagName(child.tagName())
                val childInBody = inBody || childLocal == "body"
                val nextPath = if (childLocal == "body" || !childInBody) {
                    emptyList()
                } else {
                    pathSegments + "$childLocal[$idx]"
                }
                visit(
                    el = child,
                    pathSegments = nextPath,
                    inheritedLang = currentLang,
                    inheritedDir = currentDir,
                    inBody = childInBody,
                    inFootnoteContainer = currentInFootnote
                )
            }
        }

        val startAtBodyRoot = bodyEl !== doc
        visit(
            el = bodyEl,
            pathSegments = emptyList(),
            inheritedLang = rootLang,
            inheritedDir = rootDir,
            inBody = startAtBodyRoot,
            inFootnoteContainer = false
        )

        if (implicitTagCount > 0) {
            diagnostics.add("Recovered $implicitTagCount block(s) with implicit or missing HTML tags.")
        }
        if (blocks.isEmpty()) {
            diagnostics.add("No readable prose blocks extracted from chapter.")
        }

        return BookDocument(
            chapterHref = normalizedHref,
            title = title,
            language = rootLang,
            direction = rootDir,
            originalSource = rawMarkup,
            blocks = blocks,
            parseDiagnostics = diagnostics
        )
    }

    /**
     * Computes a stable deterministic block identifier for `(chapterHref, structuralPath)`.
     */
    fun computeBlockId(chapterHref: String, structuralPath: String): String {
        val normalizedHref = normalizeHref(chapterHref)
        val input = "$normalizedHref|$structuralPath".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(input)
        val hex = StringBuilder(16)
        for (i in 0 until 8) {
            val b = digest[i].toInt() and 0xFF
            hex.append(HEX_CHARS[b ushr 4])
            hex.append(HEX_CHARS[b and 0x0F])
        }
        return "blk_$hex"
    }

    private fun normalizeHref(rawHref: String): String {
        val cleaned = rawHref.replace('\\', '/').trim().trimStart('/')
        return cleaned
    }

    private fun localTagName(tagName: String): String =
        tagName.substringAfter(':').lowercase(Locale.ROOT)

    private fun classifyBlockKind(localName: String): BlockKind = when (localName) {
        "p" -> BlockKind.PARAGRAPH
        "h1", "h2", "h3", "h4", "h5", "h6" -> BlockKind.HEADING
        "blockquote" -> BlockKind.BLOCKQUOTE
        "li" -> BlockKind.LIST_ITEM
        "dd", "dt" -> BlockKind.DEFINITION
        "figcaption" -> BlockKind.FIGCAPTION
        "pre" -> BlockKind.PREFORMATTED
        "td", "th" -> BlockKind.TABLE_CELL
        "div" -> BlockKind.DIV_PROSE
        else -> BlockKind.OTHER
    }

    private fun extractLang(el: Element?): String? {
        if (el == null) return null
        val xmlLang = el.attr("xml:lang").trim()
        if (xmlLang.isNotEmpty()) return xmlLang
        val lang = el.attr("lang").trim()
        return lang.ifEmpty { null }
    }

    private fun extractDir(el: Element?): String? {
        if (el == null) return null
        val dir = el.attr("dir").trim().lowercase(Locale.ROOT)
        return when (dir) {
            "ltr", "rtl", "auto" -> dir
            else -> null
        }
    }

    private fun isFootnoteContainer(el: Element): Boolean {
        val epubType = el.attr("epub:type").lowercase(Locale.ROOT)
        if (epubType.contains("footnote") || epubType.contains("endnote")) return true
        val role = el.attr("role").lowercase(Locale.ROOT)
        return role == "doc-footnote" || role == "doc-endnote"
    }

    private fun isNoterefElement(el: Element): Boolean {
        val epubType = el.attr("epub:type").lowercase(Locale.ROOT)
        if (epubType.contains("noteref")) return true
        val role = el.attr("role").lowercase(Locale.ROOT)
        return role == "doc-noteref"
    }

    private fun containsNestedBlock(el: Element): Boolean {
        for (child in el.children()) {
            val name = localTagName(child.tagName())
            if (name in CONTAINER_BLOCK_TAGS || containsNestedBlock(child)) {
                return true
            }
        }
        return false
    }

    private fun containsProtectedMedia(el: Element): Boolean {
        for (child in el.children()) {
            val name = localTagName(child.tagName())
            if (name in PROTECTED_MEDIA_TAGS) return true
            if (name == "a" && child.hasAttr("href")) return true
            if (containsProtectedMedia(child)) return true
        }
        return false
    }

    private fun countFootnoteRefs(el: Element): Int {
        var count = 0
        for (child in el.children()) {
            if (isNoterefElement(child)) {
                count++
            } else {
                count += countFootnoteRefs(child)
            }
        }
        return count
    }

    private fun findFirstElementByLocalName(root: Element, targetLocalName: String): Element? {
        for (child in root.children()) {
            if (localTagName(child.tagName()) == targetLocalName) return child
            val nested = findFirstElementByLocalName(child, targetLocalName)
            if (nested != null) return nested
        }
        return null
    }

    /**
     * Extracts normalized text from a block element.
     *
     * Unlike naive tag-stripping, inline elements (`<em>`, `<strong>`, `<span>`, `<a>`) join
     * directly with zero injected spaces so words like `un<em>believ</em>able` stay intact.
     * When [forSpeech] is `true`, ruby annotations (`<rt>`, `<rp>`) and semantic footnote markers
     * (`epub:type="noteref"` / `role="doc-noteref"`) are omitted.
     */
    private fun extractText(root: Element, forSpeech: Boolean): String {
        val sb = StringBuilder()

        fun appendNode(node: Node) {
            when (node) {
                is TextNode -> sb.append(node.wholeText)
                is Comment, is DataNode -> Unit
                is Element -> {
                    val name = localTagName(node.tagName())
                    if (name in SKIP_SUBTREE_TAGS) return
                    if (forSpeech && name in RUBY_ANNOTATION_TAGS) return
                    if (forSpeech && isNoterefElement(node)) return
                    if (name == "br") {
                        sb.append(' ')
                        return
                    }
                    for (child in node.childNodes()) {
                        appendNode(child)
                    }
                }
                else -> {
                    for (child in node.childNodes()) {
                        appendNode(child)
                    }
                }
            }
        }

        for (child in root.childNodes()) {
            appendNode(child)
        }
        return sb.toString().replace(MULTI_WS_REGEX, " ").trim()
    }

    private fun Range.toSourceSpan(): SourceSpan {
        if (!isTracked) return SourceSpan.UNTRACKED
        val s = start()
        val e = end()
        return SourceSpan(
            startOffset = startPos(),
            endOffset = endPos(),
            startLine = s.lineNumber(),
            startColumn = s.columnNumber(),
            endLine = e.lineNumber(),
            endColumn = e.columnNumber(),
            isTracked = true,
            isImplicit = isImplicit
        )
    }

    private const val HEX_CHARS = "0123456789abcdef"
}
