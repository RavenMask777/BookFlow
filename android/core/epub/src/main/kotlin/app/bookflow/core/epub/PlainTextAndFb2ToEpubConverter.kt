package app.bookflow.core.epub

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

data class ConvertedBookImage(
    val id: String,
    val href: String,
    val mediaType: String,
    val bytes: ByteArray
)

data class ConvertedBookChapter(
    val title: String,
    val paragraphs: List<String>,
    val imageHrefs: List<String> = emptyList()
)

data class ConvertedBookDocument(
    val title: String,
    val author: String = "Unknown Author",
    val language: String = "en",
    val description: String = "",
    val chapters: List<ConvertedBookChapter>,
    val images: List<ConvertedBookImage> = emptyList()
)

data class ConvertedEpubSummary(
    val title: String,
    val author: String,
    val language: String,
    val chapterCount: Int,
    val imageCount: Int = 0,
    val outputFile: File
)

/**
 * Pure, offline converter transforming plain-text (`.txt`) and FictionBook (`.fb2`) files
 * into valid EPUB 3.3 archives (uncompressed `mimetype` first, EPUB 3.0 OPF package, `nav.xhtml`,
 * XML-escaped chapter XHTML documents).
 */
object PlainTextAndFb2ToEpubConverter {

    private val CHAPTER_HEADING_REGEX = Regex(
        pattern = "^(?:chapter|part|book|section|prologue|epilogue|preface|introduction|afterword)\\b[^\\n]{0,80}$",
        option = RegexOption.IGNORE_CASE
    )
    private val NUMERIC_HEADING_REGEX = Regex("^\\d{1,4}[.)]\\s+\\S.{0,80}$")
    private val BLANK_LINE_SPLIT = Regex("\\r?\\n[ \\t\\r]*\\n+")
    private val INVALID_XML_CHARS = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\uFFFE\\uFFFF]")

    private const val MAX_CHAPTER_PARAGRAPHS_BEFORE_SPLIT = 180
    private const val MAX_CHAPTER_CHARS_BEFORE_SPLIT = 90_000
    private const val MAX_BINARY_IMAGE_BYTES = 10 * 1024 * 1024
    const val MAX_SOURCE_FILE_BYTES = 50L * 1024L * 1024L

    fun isSupportedExtension(fileNameOrExt: String): Boolean {
        val ext = fileNameOrExt.substringAfterLast('.', fileNameOrExt).lowercase(Locale.US)
        return ext == "txt" || ext == "text" || ext == "fb2"
    }

    internal fun readFileBytesBounded(sourceFile: File, maxBytes: Long = MAX_SOURCE_FILE_BYTES): ByteArray {
        require(maxBytes > 0L) { "maxBytes must be positive" }
        val declaredLen = sourceFile.length()
        if (declaredLen > maxBytes) {
            val maxMb = maxBytes / (1024L * 1024L)
            throw IllegalArgumentException(
                "Source file is too large to convert offline (${declaredLen / (1024L * 1024L)} MB; limit is $maxMb MB)."
            )
        }
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        sourceFile.inputStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    val maxMb = maxBytes / (1024L * 1024L)
                    throw IllegalArgumentException(
                        "Source file exceeded offline conversion size limit ($maxMb MB)."
                    )
                }
                out.write(buf, 0, read)
            }
        }
        return out.toByteArray()
    }

    fun convertFileToEpub(
        sourceFile: File,
        outputFile: File,
        fallbackTitle: String? = null,
        imageEncoder: ((rawBytes: ByteArray, mediaType: String) -> Pair<ByteArray, String>?)? = null,
        maxSourceBytes: Long = MAX_SOURCE_FILE_BYTES
    ): ConvertedEpubSummary {
        val bytes = readFileBytesBounded(sourceFile, maxSourceBytes)
        val ext = sourceFile.extension.lowercase(Locale.US)
        val titleHint = fallbackTitle?.takeIf { it.isNotBlank() }
            ?: sourceFile.nameWithoutExtension.replace('_', ' ').trim().ifBlank { "Imported Book" }
        val doc = when (ext) {
            "fb2" -> parseFb2Bytes(bytes, titleHint, imageEncoder)
            else -> parsePlainTextBytes(bytes, titleHint)
        }
        writeEpub33(doc, outputFile)
        return ConvertedEpubSummary(
            title = doc.title,
            author = doc.author,
            language = doc.language,
            chapterCount = doc.chapters.size,
            imageCount = doc.images.size,
            outputFile = outputFile
        )
    }

    fun parsePlainTextBytes(rawBytes: ByteArray, fallbackTitle: String): ConvertedBookDocument {
        val decoded = decodeTextWithBom(rawBytes)
        val normalized = sanitizeXmlText(decoded).replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isEmpty()) {
            return ConvertedBookDocument(
                title = fallbackTitle.ifBlank { "Imported Text" },
                chapters = listOf(ConvertedBookChapter("Chapter 1", listOf("(Empty document)")))
            )
        }

        val blocks = normalized.split(BLANK_LINE_SPLIT)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val chapters = mutableListOf<ConvertedBookChapter>()
        var currentTitle = "Opening"
        var currentParagraphs = mutableListOf<String>()
        var currentChars = 0

        fun flushChapter() {
            if (currentParagraphs.isEmpty()) return
            val safeTitle = if (chapters.isEmpty() && currentTitle == "Opening") {
                "Chapter 1"
            } else {
                currentTitle
            }
            chapters.add(ConvertedBookChapter(safeTitle, currentParagraphs.toList()))
            currentParagraphs = mutableListOf()
            currentChars = 0
        }

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            val firstLine = lines.first()
            val isHeading = lines.size == 1 && firstLine.length <= 96 && isLikelyChapterHeading(firstLine)
            if (isHeading) {
                flushChapter()
                currentTitle = firstLine
                continue
            }

            // Preserve line breaks inside short poetic/dialogue blocks while joining wrapped prose cleanly.
            val merged = if (lines.size <= 3 && lines.all { it.length <= 68 }) {
                lines.joinToString("\n")
            } else {
                lines.joinToString(" ")
            }
            currentParagraphs.add(merged)
            currentChars += merged.length

            if (currentParagraphs.size >= MAX_CHAPTER_PARAGRAPHS_BEFORE_SPLIT ||
                currentChars >= MAX_CHAPTER_CHARS_BEFORE_SPLIT
            ) {
                flushChapter()
                currentTitle = "Part ${chapters.size + 1}"
            }
        }
        flushChapter()

        if (chapters.isEmpty()) {
            chapters.add(ConvertedBookChapter("Chapter 1", listOf(normalized.take(2000))))
        }

        return ConvertedBookDocument(
            title = fallbackTitle.ifBlank { "Imported Text" },
            author = "Unknown Author",
            language = "en",
            chapters = chapters
        )
    }

    fun parseFb2Bytes(
        rawBytes: ByteArray,
        fallbackTitle: String,
        imageEncoder: ((rawBytes: ByteArray, mediaType: String) -> Pair<ByteArray, String>?)? = null
    ): ConvertedBookDocument {
        val cleanedText = stripLeadingBom(rawBytes)
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isExpandEntityReferences = false
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(cleanedText))
        val root = doc.documentElement

        val imageMap = extractFb2BinaryImages(root, imageEncoder)
        val titleInfo = findFirstElementByLocalName(root, "title-info")
        val title = titleInfo?.let { childText(it, "book-title") }
            ?.takeIf { it.isNotBlank() }
            ?: fallbackTitle.ifBlank { "Imported FB2" }
        val lang = titleInfo?.let { childText(it, "lang") }
            ?.takeIf { it.isNotBlank() }
            ?: "en"
        val annotation = titleInfo?.let { findFirstElementByLocalName(it, "annotation") }
            ?.let { collectPlainText(it) }
            .orEmpty()
        val author = titleInfo?.let { info ->
            val authorEl = findFirstElementByLocalName(info, "author") ?: return@let null
            val parts = listOfNotNull(
                childText(authorEl, "first-name")?.takeIf { it.isNotBlank() },
                childText(authorEl, "middle-name")?.takeIf { it.isNotBlank() },
                childText(authorEl, "last-name")?.takeIf { it.isNotBlank() }
            )
            if (parts.isNotEmpty()) parts.joinToString(" ")
            else childText(authorEl, "nickname")?.takeIf { it.isNotBlank() }
        } ?: "Unknown Author"

        val bodies = findDirectChildrenByLocalName(root, "body")
        val primaryBody = bodies.firstOrNull { !it.getAttribute("name").equals("notes", ignoreCase = true) }
            ?: bodies.firstOrNull()

        val chapters = mutableListOf<ConvertedBookChapter>()
        if (primaryBody != null) {
            extractFb2Sections(primaryBody, imageMap, chapters)
        }
        if (chapters.isEmpty()) {
            val fallbackParagraphs = primaryBody?.let { extractBlockParagraphs(it) }.orEmpty()
            val fallbackImages = primaryBody?.let { extractSectionImageHrefs(it, imageMap) }.orEmpty()
            chapters.add(
                ConvertedBookChapter(
                    title = title,
                    paragraphs = fallbackParagraphs.ifEmpty { listOf("(No readable text found)") },
                    imageHrefs = fallbackImages
                )
            )
        }

        return ConvertedBookDocument(
            title = sanitizeXmlText(title),
            author = sanitizeXmlText(author),
            language = sanitizeXmlText(lang).lowercase(Locale.US).ifBlank { "en" },
            description = sanitizeXmlText(annotation),
            chapters = chapters,
            images = imageMap.values.toList()
        )
    }

    fun writeEpub33(doc: ConvertedBookDocument, outputFile: File) {
        outputFile.parentFile?.mkdirs()
        val tmp = File(outputFile.parentFile, "${outputFile.name}.tmp")
        try {
            FileOutputStream(tmp).use { fos ->
                writeEpub33ToStream(doc, fos)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (outputFile.exists()) outputFile.delete()
            if (!tmp.renameTo(outputFile)) {
                tmp.copyTo(outputFile, overwrite = true)
                tmp.delete()
            }
        } catch (t: Throwable) {
            runCatching { tmp.delete() }
            throw t
        }
    }

    fun writeEpub33ToStream(doc: ConvertedBookDocument, output: OutputStream) {
        val safeTitle = sanitizeXmlText(doc.title.ifBlank { "Imported Book" })
        val safeAuthor = sanitizeXmlText(doc.author.ifBlank { "Unknown Author" })
        val safeLang = sanitizeXmlText(doc.language.ifBlank { "en" })
        val uid = "urn:uuid:${UUID.randomUUID()}"
        val modified = isoUtcTimestamp()
        val chapters = doc.chapters.ifEmpty {
            listOf(ConvertedBookChapter("Chapter 1", listOf("(Empty)")))
        }

        ZipOutputStream(output).use { zip ->
            // EPUB 3.3 requires `mimetype` as the FIRST entry, STORED (uncompressed), no extra fields.
            val mimeBytes = "application/epub+zip".toByteArray(Charsets.US_ASCII)
            val crc = CRC32().apply { update(mimeBytes) }.value
            val mimeEntry = ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimeBytes.size.toLong()
                compressedSize = mimeBytes.size.toLong()
                this.crc = crc
            }
            zip.putNextEntry(mimeEntry)
            zip.write(mimeBytes)
            zip.closeEntry()

            writeUtf8Entry(zip, "META-INF/container.xml", buildContainerXml())
            writeUtf8Entry(zip, "OEBPS/style.css", BASE_CSS)

            doc.images.forEach { img ->
                zip.putNextEntry(ZipEntry("OEBPS/${img.href}"))
                zip.write(img.bytes)
                zip.closeEntry()
            }

            chapters.forEachIndexed { idx, ch ->
                val num = String.format(Locale.US, "%04d", idx + 1)
                val href = "chapter-$num.xhtml"
                writeUtf8Entry(zip, "OEBPS/$href", buildChapterXhtml(ch, safeLang))
            }

            writeUtf8Entry(zip, "OEBPS/nav.xhtml", buildNavXhtml(safeTitle, safeLang, chapters))
            writeUtf8Entry(
                zip,
                "OEBPS/content.opf",
                buildContentOpf(uid, safeTitle, safeAuthor, safeLang, sanitizeXmlText(doc.description), modified, chapters, doc.images)
            )
        }
    }

    internal fun escapeXml(raw: String): String = buildString(raw.length + 16) {
        val clean = sanitizeXmlText(raw)
        for (ch in clean) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    private fun sanitizeXmlText(raw: String): String =
        raw.replace(INVALID_XML_CHARS, "")

    private fun isLikelyChapterHeading(line: String): Boolean =
        CHAPTER_HEADING_REGEX.matches(line) ||
            NUMERIC_HEADING_REGEX.matches(line) ||
            line == "***" || line == "* * *"

    private fun decodeTextWithBom(raw: ByteArray): String {
        if (raw.size >= 3 && raw[0] == 0xEF.toByte() && raw[1] == 0xBB.toByte() && raw[2] == 0xBF.toByte()) {
            return String(raw, 3, raw.size - 3, Charsets.UTF_8)
        }
        if (raw.size >= 2 && raw[0] == 0xFF.toByte() && raw[1] == 0xFE.toByte()) {
            return String(raw, 2, raw.size - 2, Charset.forName("UTF-16LE"))
        }
        if (raw.size >= 2 && raw[0] == 0xFE.toByte() && raw[1] == 0xFF.toByte()) {
            return String(raw, 2, raw.size - 2, Charset.forName("UTF-16BE"))
        }
        return String(raw, Charsets.UTF_8)
    }

    private fun stripLeadingBom(raw: ByteArray): ByteArray =
        if (raw.size >= 3 && raw[0] == 0xEF.toByte() && raw[1] == 0xBB.toByte() && raw[2] == 0xBF.toByte()) {
            raw.copyOfRange(3, raw.size)
        } else {
            raw
        }

    private fun extractFb2BinaryImages(
        root: Element,
        imageEncoder: ((rawBytes: ByteArray, mediaType: String) -> Pair<ByteArray, String>?)?
    ): Map<String, ConvertedBookImage> {
        val binaries = findDirectChildrenByLocalName(root, "binary")
        if (binaries.isEmpty()) return emptyMap()
        val out = LinkedHashMap<String, ConvertedBookImage>()
        val decoder = Base64.getMimeDecoder()
        binaries.forEach { el ->
            val binId = el.getAttribute("id").trim()
            if (binId.isEmpty()) return@forEach
            val rawType = el.getAttribute("content-type").trim().lowercase(Locale.US)
                .ifBlank { "image/jpeg" }
            if (!rawType.startsWith("image/")) return@forEach
            val rawB64 = el.textContent.orEmpty()
            val decoded = runCatching { decoder.decode(rawB64) }.getOrNull() ?: return@forEach
            if (decoded.isEmpty() || decoded.size > MAX_BINARY_IMAGE_BYTES) return@forEach
            val reencoded = imageEncoder?.let { enc -> runCatching { enc(decoded, rawType) }.getOrNull() }
            val finalBytes = reencoded?.first ?: decoded
            val finalType = reencoded?.second?.lowercase(Locale.US) ?: rawType
            val ext = when {
                finalType.contains("webp") -> "webp"
                finalType.contains("png") -> "png"
                finalType.contains("gif") -> "gif"
                finalType.contains("svg") -> "svg"
                else -> "jpg"
            }
            val num = String.format(Locale.US, "%04d", out.size + 1)
            val href = "images/img-$num.$ext"
            out[binId] = ConvertedBookImage(
                id = "img-$num",
                href = href,
                mediaType = finalType,
                bytes = finalBytes
            )
        }
        return out
    }

    private fun extractSectionImageHrefs(parent: Element, imageMap: Map<String, ConvertedBookImage>): List<String> {
        if (imageMap.isEmpty()) return emptyList()
        val out = mutableListOf<String>()
        var node: Node? = parent.firstChild
        while (node != null) {
            if (node is Element && (node.localName == "image" || node.tagName == "image")) {
                val rawRef = node.getAttributeNS("http://www.w3.org/1999/xlink", "href")
                    .ifBlank { node.getAttribute("l:href") }
                    .ifBlank { node.getAttribute("href") }
                val id = rawRef.removePrefix("#").trim()
                imageMap[id]?.let { out.add(it.href) }
            }
            node = node.nextSibling
        }
        return out
    }

    private fun extractFb2Sections(
        parent: Element,
        imageMap: Map<String, ConvertedBookImage>,
        out: MutableList<ConvertedBookChapter>
    ) {
        val sections = findDirectChildrenByLocalName(parent, "section")
        if (sections.isEmpty()) {
            val paras = extractBlockParagraphs(parent)
            val imgs = extractSectionImageHrefs(parent, imageMap)
            if (paras.isNotEmpty() || imgs.isNotEmpty()) {
                val heading = findDirectChildrenByLocalName(parent, "title").firstOrNull()
                    ?.let { collectPlainText(it) }
                    ?.takeIf { it.isNotBlank() }
                    ?: "Chapter ${out.size + 1}"
                out.add(ConvertedBookChapter(sanitizeXmlText(heading), paras, imgs))
            }
            return
        }
        for (sec in sections) {
            val nested = findDirectChildrenByLocalName(sec, "section")
            val heading = findDirectChildrenByLocalName(sec, "title").firstOrNull()
                ?.let { collectPlainText(it) }
                ?.takeIf { it.isNotBlank() }
                ?: "Chapter ${out.size + 1}"
            val directParas = extractBlockParagraphs(sec)
            val directImgs = extractSectionImageHrefs(sec, imageMap)
            if (directParas.isNotEmpty() || directImgs.isNotEmpty()) {
                out.add(ConvertedBookChapter(sanitizeXmlText(heading), directParas, directImgs))
            }
            if (nested.isNotEmpty()) {
                extractFb2Sections(sec, imageMap, out)
            }
        }
    }

    private fun extractBlockParagraphs(parent: Element): List<String> {
        val out = mutableListOf<String>()
        var node: Node? = parent.firstChild
        while (node != null) {
            if (node is Element) {
                when (node.localName ?: node.tagName) {
                    "p", "subtitle", "text-author", "v" -> {
                        val t = collectPlainText(node).trim()
                        if (t.isNotEmpty()) out.add(sanitizeXmlText(t))
                    }
                    "empty-line" -> Unit
                    "poem", "stanza", "cite", "epigraph" -> {
                        out.addAll(extractBlockParagraphs(node))
                    }
                }
            }
            node = node.nextSibling
        }
        return out
    }

    private fun findFirstElementByLocalName(root: Element, name: String): Element? {
        val list = root.getElementsByTagNameNS("*", name)
        if (list.length > 0) return list.item(0) as? Element
        val fallback = root.getElementsByTagName(name)
        return if (fallback.length > 0) fallback.item(0) as? Element else null
    }

    private fun findDirectChildrenByLocalName(parent: Element, name: String): List<Element> {
        val out = mutableListOf<Element>()
        var node: Node? = parent.firstChild
        while (node != null) {
            if (node is Element && (node.localName == name || node.tagName == name)) {
                out.add(node)
            }
            node = node.nextSibling
        }
        return out
    }

    private fun childText(parent: Element, localName: String): String? =
        findFirstElementByLocalName(parent, localName)?.let { collectPlainText(it).trim() }

    private fun collectPlainText(node: Node): String {
        val sb = StringBuilder()
        fun walk(n: Node) {
            when (n.nodeType) {
                Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> sb.append(n.nodeValue.orEmpty())
                Node.ELEMENT_NODE -> {
                    val el = n as Element
                    val tag = el.localName ?: el.tagName
                    var c: Node? = el.firstChild
                    while (c != null) {
                        walk(c)
                        c = c.nextSibling
                    }
                    if (tag == "p" || tag == "v") sb.append(' ')
                }
            }
        }
        walk(node)
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun writeUtf8Entry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContainerXml(): String = """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles>
    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
  </rootfiles>
</container>
"""

    private fun buildChapterXhtml(chapter: ConvertedBookChapter, lang: String): String {
        val titleEsc = escapeXml(chapter.title)
        val body = buildString {
            append("<h1>").append(titleEsc).append("</h1>\n")
            for (href in chapter.imageHrefs) {
                append("<figure><img src=\"").append(escapeXml(href)).append("\" alt=\"\"/></figure>\n")
            }
            for (para in chapter.paragraphs) {
                val lines = para.split('\n')
                append("<p>")
                lines.forEachIndexed { idx, line ->
                    if (idx > 0) append("<br/>")
                    append(escapeXml(line))
                }
                append("</p>\n")
            }
        }
        return """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xml:lang="${escapeXml(lang)}" lang="${escapeXml(lang)}">
<head>
  <meta charset="utf-8"/>
  <title>$titleEsc</title>
  <link rel="stylesheet" type="text/css" href="style.css"/>
</head>
<body>
$body</body>
</html>
"""
    }

    private fun buildNavXhtml(title: String, lang: String, chapters: List<ConvertedBookChapter>): String {
        val items = buildString {
            chapters.forEachIndexed { idx, ch ->
                val num = String.format(Locale.US, "%04d", idx + 1)
                append("      <li><a href=\"chapter-").append(num).append(".xhtml\">")
                append(escapeXml(ch.title))
                append("</a></li>\n")
            }
        }
        return """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="${escapeXml(lang)}" lang="${escapeXml(lang)}">
<head>
  <meta charset="utf-8"/>
  <title>${escapeXml(title)} — Contents</title>
  <link rel="stylesheet" type="text/css" href="style.css"/>
</head>
<body>
  <nav epub:type="toc" id="toc">
    <h1>Contents</h1>
    <ol>
$items    </ol>
  </nav>
</body>
</html>
"""
    }

    private fun buildContentOpf(
        uid: String,
        title: String,
        author: String,
        lang: String,
        description: String,
        modified: String,
        chapters: List<ConvertedBookChapter>,
        images: List<ConvertedBookImage> = emptyList()
    ): String {
        val descXml = if (description.isNotBlank()) {
            "\n    <dc:description>${escapeXml(description)}</dc:description>"
        } else {
            ""
        }
        val manifestItems = buildString {
            chapters.forEachIndexed { idx, _ ->
                val num = String.format(Locale.US, "%04d", idx + 1)
                append("    <item id=\"ch-").append(num).append("\" href=\"chapter-").append(num)
                append(".xhtml\" media-type=\"application/xhtml+xml\"/>\n")
            }
            images.forEach { img ->
                append("    <item id=\"").append(escapeXml(img.id)).append("\" href=\"")
                append(escapeXml(img.href)).append("\" media-type=\"").append(escapeXml(img.mediaType)).append("\"/>\n")
            }
        }
        val spineItems = buildString {
            chapters.forEachIndexed { idx, _ ->
                val num = String.format(Locale.US, "%04d", idx + 1)
                append("    <itemref idref=\"ch-").append(num).append("\"/>\n")
            }
        }
        return """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="pub-id">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="pub-id">${escapeXml(uid)}</dc:identifier>
    <dc:title>${escapeXml(title)}</dc:title>
    <dc:creator>${escapeXml(author)}</dc:creator>
    <dc:language>${escapeXml(lang)}</dc:language>$descXml
    <meta property="dcterms:modified">${escapeXml(modified)}</meta>
  </metadata>
  <manifest>
    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
    <item id="style" href="style.css" media-type="text/css"/>
$manifestItems  </manifest>
  <spine>
$spineItems  </spine>
</package>
"""
    }

    private fun isoUtcTimestamp(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    private const val BASE_CSS = """body { margin: 0; padding: 0; line-height: 1.6; }
h1 { font-size: 1.35em; margin: 1.2em 0 0.8em; }
p { margin: 0 0 0.85em; }
"""
}
