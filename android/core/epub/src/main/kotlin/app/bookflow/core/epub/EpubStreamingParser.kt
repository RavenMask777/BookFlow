package app.bookflow.core.epub

import app.bookflow.core.model.BookManifest
import app.bookflow.core.model.FontObfuscationAlgorithm
import app.bookflow.core.model.PageListEntry
import app.bookflow.core.model.SpineItem
import app.bookflow.core.model.TocEntry
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.ByteArrayInputStream
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

data class EpubImageRef(
    val path: String,
    val spineIndex: Int?,
    val chapterTitle: String?,
    val indexInChapter: Int
)

class EpubArchiveSession(
    val manifest: BookManifest,
    private val zipFile: ZipFile,
    private val entryLookup: Map<String, String>
) : Closeable {

    private val zipLock = Any()
    private val imageGalleryLock = Any()
    private val fontRoleInventoryLock = Any()
    private val leaseCount = AtomicInteger(1)
    private val ownerClosed = AtomicBoolean(false)

    @Volatile
    private var closed = false

    @Volatile
    private var cachedImageGalleryIndex: List<EpubImageRef>? = null

    @Volatile
    private var cachedFontRoleInventory: EpubBookFontInventory? = null

    val isClosed: Boolean
        get() = closed

    fun activeLeaseCount(): Int = leaseCount.get().coerceAtLeast(0)

    /**
     * Acquires a temporary borrower lease so [close] defers closing the underlying [ZipFile]
     * until all active readers finish. Returns false if the archive is already fully closed.
     */
    fun retain(): Boolean {
        while (true) {
            val current = leaseCount.get()
            if (current <= 0) return false
            if (leaseCount.compareAndSet(current, current + 1)) {
                return true
            }
        }
    }

    /**
     * Releases a borrower lease acquired via [retain]. Closes the [ZipFile] when the final lease ends.
     */
    fun release() {
        while (true) {
            val current = leaseCount.get()
            if (current <= 0) return
            if (leaseCount.compareAndSet(current, current - 1)) {
                if (current == 1) {
                    synchronized(zipLock) {
                        if (!closed) {
                            closed = true
                            runCatching { zipFile.close() }
                        }
                    }
                }
                return
            }
        }
    }

    /**
     * Executes [block] under a retained lease, returning null if the session is already closed.
     */
    inline fun <T> useRetained(block: (EpubArchiveSession) -> T): T? {
        if (!retain()) return null
        return try {
            block(this)
        } finally {
            release()
        }
    }

    fun resolveZipEntryName(rawPath: String): String? {
        val normalized = ArchivePathGuard.normalize(rawPath)
        return resolveNormalizedEntryName(normalized)
    }

    private fun resolveNormalizedEntryName(normalized: String): String? {
        entryLookup[normalized]?.let { return it }
        entryLookup[normalized.lowercase()]?.let { return it }
        return null
    }

    fun readEntryBytes(rawPath: String): ByteArray? {
        if (closed) return null
        val normalized = ArchivePathGuard.normalize(rawPath)
        val entryName = resolveNormalizedEntryName(normalized) ?: return null
        val alg = manifest.obfuscatedFonts[normalized]
            ?: manifest.obfuscatedFonts[entryName]
        val raw = synchronized(zipLock) {
            if (closed) return null
            val entry: ZipEntry = zipFile.getEntry(entryName) ?: return null
            zipFile.getInputStream(entry).use { input ->
                ArchivePathGuard.readBoundedStream(
                    input = input,
                    declaredCompressedSize = entry.compressedSize,
                    expectedSizeHint = entry.size
                )
            }
        }
        return FontDeobfuscator.deobfuscateInPlace(raw, alg, manifest.uniqueIdentifier)
    }

    /**
     * Opens a streaming reader for non-obfuscated entries within [ArchivePathGuard.MAX_ENTRY_BYTES].
     * Retains a lease on this session until the returned stream is closed (idempotently).
     * Returns `null` when the session is closed, the entry is missing, obfuscated, or exceeds the size cap
     * so callers can fall back to [readEntryBytes].
     */
    fun openEntryStream(
        rawPath: String,
        maxBytes: Int = ArchivePathGuard.MAX_ENTRY_BYTES
    ): InputStream? {
        if (closed) return null
        val normalized = runCatching { ArchivePathGuard.normalize(rawPath) }.getOrNull() ?: return null
        val entryName = resolveNormalizedEntryName(normalized) ?: return null
        val alg = manifest.obfuscatedFonts[normalized] ?: manifest.obfuscatedFonts[entryName]
        if (alg != null) return null
        if (!retain()) return null

        val rawStream: InputStream
        val declaredCompressedSize: Long
        try {
            val opened = synchronized(zipLock) {
                if (closed) {
                    null
                } else {
                    val entry: ZipEntry = zipFile.getEntry(entryName) ?: return@synchronized null
                    if (entry.size > maxBytes.toLong()) {
                        return@synchronized null
                    }
                    entry.compressedSize to zipFile.getInputStream(entry)
                }
            }
            if (opened == null) {
                release()
                return null
            }
            declaredCompressedSize = opened.first
            rawStream = opened.second
        } catch (t: Throwable) {
            release()
            throw t
        }

        return object : FilterInputStream(rawStream) {
            private val closedOnce = AtomicBoolean(false)
            private var totalRead = 0L

            private fun checkBounds(bytesRead: Int) {
                if (bytesRead <= 0) return
                totalRead += bytesRead
                if (totalRead > maxBytes.toLong()) {
                    throw ZipBombException("Resource exceeded $maxBytes byte decompression cap")
                }
                if (
                    declaredCompressedSize > 0L &&
                    totalRead >= ArchivePathGuard.RATIO_CHECK_MIN_UNCOMPRESSED_BYTES &&
                    (totalRead.toDouble() / declaredCompressedSize.toDouble()) > ArchivePathGuard.MAX_COMPRESSION_RATIO
                ) {
                    throw ZipBombException("Suspicious compression ratio (> ${ArchivePathGuard.MAX_COMPRESSION_RATIO}:1)")
                }
            }

            override fun read(): Int {
                val b = super.read()
                if (b >= 0) checkBounds(1)
                return b
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val count = super.read(b, off, len)
                if (count > 0) checkBounds(count)
                return count
            }

            override fun close() {
                if (closedOnce.compareAndSet(false, true)) {
                    try {
                        super.close()
                    } finally {
                        release()
                    }
                }
            }
        }
    }

    fun readSpineItemText(spineIndex: Int): String {
        val item = manifest.spine.getOrNull(spineIndex) ?: return ""
        return readEntryBytes(item.href)?.decodeToString().orEmpty()
    }

    fun listImagePaths(): List<String> {
        if (closed) return emptyList()
        val imgExts = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "svg")
        return entryLookup.values
            .distinct()
            .filter { name ->
                val ext = name.substringAfterLast('.', "").lowercase()
                ext in imgExts
            }
            .sorted()
    }

    /**
     * Returns all non-directory archive entry paths mapped to their declared uncompressed byte sizes
     * without decompressing entry payloads (used by the read-only Book Health Report).
     */
    fun listArchiveEntrySizes(): Map<String, Long> {
        if (closed) return emptyMap()
        return synchronized(zipLock) {
            if (closed) return emptyMap()
            val out = LinkedHashMap<String, Long>()
            val entries = zipFile.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (!entry.isDirectory) {
                    out[entry.name] = entry.size
                }
            }
            out
        }
    }

    /**
     * Lazily scans spine documents in reading order to map embedded images to their first
     * appearance (chapter + 1-based illustration index). Unreferenced archive images
     * (cover, decorative, CSS-only) are appended in a trailing group with `spineIndex = null`.
     */
    fun buildImageGalleryIndex(): List<EpubImageRef> {
        if (closed) return emptyList()
        cachedImageGalleryIndex?.let { return it }
        synchronized(imageGalleryLock) {
            cachedImageGalleryIndex?.let { return it }
            if (closed) return emptyList()
            val allPaths = listImagePaths()
            if (allPaths.isEmpty()) {
                cachedImageGalleryIndex = emptyList()
                return emptyList()
            }
            val validImagePaths = allPaths.toSet()
            val seen = HashSet<String>(allPaths.size * 2)
            val ordered = ArrayList<EpubImageRef>(allPaths.size)

            for (item in manifest.spine) {
                if (closed) break
                val media = item.mediaType.lowercase()
                if (!media.contains("html") && !media.contains("xml") && !media.contains("svg")) {
                    continue
                }
                val html = readSpineItemText(item.index)
                if (html.isEmpty()) continue
                val baseDir = if (item.href.contains('/')) item.href.substringBeforeLast('/') else ""
                val chapterLabel = item.title.trim().ifBlank { "Section ${item.index + 1}" }
                var chapterImgCounter = 0

                val matches = IMAGE_REF_REGEX.findAll(html)
                for (m in matches) {
                    val rawSrc = (m.groupValues[1].ifEmpty {
                        m.groupValues[2].ifEmpty { m.groupValues[3] }
                    }).trim()
                    if (rawSrc.isEmpty()) continue
                    val lower = rawSrc.lowercase()
                    if (
                        lower.startsWith("data:") ||
                        lower.startsWith("http://") ||
                        lower.startsWith("https://") ||
                        lower.startsWith("mailto:") ||
                        lower.startsWith("//") ||
                        lower.startsWith("#")
                    ) {
                        continue
                    }
                    val normalized = runCatching { ArchivePathGuard.normalize(rawSrc, baseDir) }.getOrNull() ?: continue
                    val canonical = resolveNormalizedEntryName(normalized) ?: continue
                    if (canonical !in validImagePaths) continue
                    if (seen.add(canonical)) {
                        chapterImgCounter += 1
                        ordered.add(
                            EpubImageRef(
                                path = canonical,
                                spineIndex = item.index,
                                chapterTitle = chapterLabel,
                                indexInChapter = chapterImgCounter
                            )
                        )
                    }
                }
            }

            for (path in allPaths) {
                if (seen.add(path)) {
                    ordered.add(
                        EpubImageRef(
                            path = path,
                            spineIndex = null,
                            chapterTitle = null,
                            indexInChapter = 0
                        )
                    )
                }
            }

            if (!closed) {
                cachedImageGalleryIndex = ordered
            }
            return ordered
        }
    }

    fun listCssPaths(): List<String> {
        if (closed) return emptyList()
        return entryLookup.values
            .distinct()
            .filter { it.substringAfterLast('.', "").equals("css", ignoreCase = true) }
            .sorted()
    }

    /**
     * Lazily scans book stylesheets and early spine documents to discover declared font families,
     * rewrite embedded `@font-face` URLs for the offline preview WebView, and collect real text
     * samples per role (G-3). Zero work happens during book open.
     */
    fun buildFontRoleInventory(): EpubBookFontInventory {
        if (closed) return EpubBookFontInventory.EMPTY
        cachedFontRoleInventory?.let { return it }
        synchronized(fontRoleInventoryLock) {
            cachedFontRoleInventory?.let { return it }
            if (closed) return EpubBookFontInventory.EMPTY

            val stylesheets = listCssPaths().mapNotNull { path ->
                val text = readEntryBytes(path)?.decodeToString() ?: return@mapNotNull null
                if (text.isBlank()) null else EpubFontRoleParser.CssStylesheetInput(path, text)
            }

            val spineDocs = ArrayList<Pair<String, String>>()
            var scanned = 0
            for (item in manifest.spine) {
                if (closed || scanned >= 30) break
                val media = item.mediaType.lowercase()
                if (!media.contains("html") && !media.contains("xml")) continue
                val html = readSpineItemText(item.index)
                if (html.isEmpty()) continue
                val baseDir = if (item.href.contains('/')) item.href.substringBeforeLast('/') else ""
                spineDocs.add(baseDir to html)
                scanned++
            }

            val fallbackSample = manifest.spine.firstOrNull { it.title.isNotBlank() }?.title
                ?: manifest.title.takeIf { it.isNotBlank() }
            val inventory = EpubFontRoleParser.parseInventory(
                stylesheets = stylesheets,
                spineHtmlDocs = spineDocs,
                resolveEntry = { normalized -> resolveNormalizedEntryName(normalized) },
                obfuscatedEntries = manifest.obfuscatedFonts.keys,
                fallbackSampleText = fallbackSample
            )
            if (!closed) {
                cachedFontRoleInventory = inventory
            }
            return inventory
        }
    }

    override fun close() {
        if (ownerClosed.compareAndSet(false, true)) {
            release()
        }
    }

    private companion object {
        val IMAGE_REF_REGEX = Regex(
            """<(?:img\b[^>]*?[\s/]src|image\b[^>]*?[\s/](?:xlink:)?href)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+))""",
            setOf(RegexOption.IGNORE_CASE)
        )
    }
}

object EpubStreamingParser {

    fun openSession(
        epubFile: File,
        bookId: String,
        sourceUri: String? = null,
        knownSha256: String? = null
    ): EpubArchiveSession {
        val sha256 = knownSha256?.trim()?.takeIf { it.length == 64 } ?: computeFileSha256(epubFile)
        val zipFile = ZipFile(epubFile)
        try {
            val lookup = HashMap<String, String>()
            val entries = zipFile.entries()
            var seenEntries = 0
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                seenEntries++
                if (seenEntries > ArchivePathGuard.MAX_ARCHIVE_ENTRIES) {
                    throw ZipBombException("Archive exceeds ${ArchivePathGuard.MAX_ARCHIVE_ENTRIES} entries")
                }
                if (e.isDirectory) continue
                val norm = try {
                    ArchivePathGuard.normalize(e.name)
                } catch (_: UnsafeArchivePathException) {
                    continue
                }
                lookup[norm] = e.name
                lookup.putIfAbsent(norm.lowercase(), e.name)
            }

            val containerBytes = readRawZipEntry(zipFile, lookup, "META-INF/container.xml")
                ?: throw IllegalArgumentException("Missing META-INF/container.xml")
            val opfPath = parseOpfPath(containerBytes)
            val opfDir = if (opfPath.contains('/')) opfPath.substringBeforeLast('/') else ""

            val encryptionBytes = readRawZipEntry(zipFile, lookup, "META-INF/encryption.xml")
            val obfuscatedFonts = if (encryptionBytes != null) {
                parseEncryptionXml(encryptionBytes)
            } else {
                emptyMap()
            }

            val opfBytes = readRawZipEntry(zipFile, lookup, opfPath)
                ?: throw IllegalArgumentException("Missing OPF package at $opfPath")

            val parsedOpf = parseOpf(opfBytes, opfDir)
            val toc = loadToc(zipFile, lookup, parsedOpf.navHref, parsedOpf.ncxHref, parsedOpf.spine)
            val pageList = loadPageList(zipFile, lookup, parsedOpf.navHref, parsedOpf.ncxHref)
            val tocTitleByHref = linkedMapOf<String, String>()
            for (entry in toc) {
                val fileKey = entry.href.substringBefore('#').lowercase()
                val cleanTitle = entry.title.trim()
                if (fileKey.isNotEmpty() && cleanTitle.isNotEmpty()) {
                    tocTitleByHref.putIfAbsent(fileKey, cleanTitle)
                }
            }
            val namedSpine = parsedOpf.spine.map { item ->
                val resolvedTitle = tocTitleByHref[item.href.lowercase()]
                if (resolvedTitle != null) item.copy(title = resolvedTitle) else item
            }

            val manifest = BookManifest(
                bookId = bookId,
                title = parsedOpf.title.ifBlank { epubFile.nameWithoutExtension },
                author = parsedOpf.author.ifBlank { "Unknown Author" },
                sourceUri = sourceUri,
                fileSha256 = sha256,
                opfDir = opfDir,
                spine = namedSpine,
                toc = toc,
                obfuscatedFonts = obfuscatedFonts,
                uniqueIdentifier = parsedOpf.uniqueIdentifier,
                coverHref = parsedOpf.coverHref,
                description = parsedOpf.description,
                language = parsedOpf.language,
                pageProgressionDirection = parsedOpf.pageProgressionDirection,
                pageList = pageList
            )
            return EpubArchiveSession(manifest, zipFile, lookup)
        } catch (t: Throwable) {
            zipFile.close()
            throw t
        }
    }

    private fun readRawZipEntry(zipFile: ZipFile, lookup: Map<String, String>, path: String): ByteArray? {
        val norm = ArchivePathGuard.normalize(path)
        val realName = lookup[norm] ?: lookup[norm.lowercase()] ?: return null
        val entry = zipFile.getEntry(realName) ?: return null
        return zipFile.getInputStream(entry).use {
            ArchivePathGuard.readBoundedStream(
                input = it,
                declaredCompressedSize = entry.compressedSize,
                expectedSizeHint = entry.size
            )
        }
    }

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val BARE_AMPERSAND_REGEX = Regex("&(?!(?:amp|lt|gt|quot|apos|#[0-9]+|#x[0-9a-fA-F]+);)")
    private val HTML_NAMED_ENTITIES = mapOf(
        "&nbsp;" to "&#160;",
        "&mdash;" to "&#8212;",
        "&ndash;" to "&#8211;",
        "&rsquo;" to "&#8217;",
        "&lsquo;" to "&#8216;",
        "&rdquo;" to "&#8221;",
        "&ldquo;" to "&#8220;",
        "&hellip;" to "&#8230;",
        "&copy;" to "&#169;",
        "&reg;" to "&#174;",
        "&trade;" to "&#8482;",
        "&eacute;" to "&#233;",
        "&Eacute;" to "&#201;",
        "&egrave;" to "&#232;",
        "&ecirc;" to "&#234;",
        "&aacute;" to "&#225;",
        "&agrave;" to "&#224;",
        "&acirc;" to "&#226;",
        "&auml;" to "&#228;",
        "&uuml;" to "&#252;",
        "&Uuml;" to "&#220;",
        "&ouml;" to "&#246;",
        "&Ouml;" to "&#214;",
        "&szlig;" to "&#223;",
        "&ccedil;" to "&#231;",
        "&ntilde;" to "&#241;",
        "&laquo;" to "&#171;",
        "&raquo;" to "&#187;",
        "&sect;" to "&#167;",
        "&deg;" to "&#176;",
        "&times;" to "&#215;",
        "&divide;" to "&#247;",
        "&frac12;" to "&#189;",
        "&bull;" to "&#8226;",
        "&ensp;" to "&#8194;",
        "&emsp;" to "&#8195;",
        "&thinsp;" to "&#8201;",
        "&shy;" to "&#173;",
        "&prime;" to "&#8242;",
        "&Prime;" to "&#8243;"
    )

    private fun newSafeDocument(xmlBytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { isXIncludeAware = false }
            runCatching { isExpandEntityReferences = false }
            runCatching { setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
        fun parseOnce(bytes: ByteArray): Document {
            val builder = factory.newDocumentBuilder().apply {
                setEntityResolver { _, _ -> org.xml.sax.InputSource(java.io.StringReader("")) }
            }
            return builder.parse(ByteArrayInputStream(bytes))
        }
        return try {
            parseOnce(xmlBytes)
        } catch (firstErr: org.xml.sax.SAXParseException) {
            var sanitized = xmlBytes.decodeToString().removePrefix("\uFEFF")
            for ((entity, numeric) in HTML_NAMED_ENTITIES) {
                if (sanitized.contains(entity)) {
                    sanitized = sanitized.replace(entity, numeric)
                }
            }
            sanitized = BARE_AMPERSAND_REGEX.replace(sanitized, "&amp;")
            try {
                parseOnce(sanitized.toByteArray(Charsets.UTF_8))
            } catch (_: Throwable) {
                throw firstErr
            }
        }
    }

    private fun parseOpfPath(containerBytes: ByteArray): String {
        val doc = newSafeDocument(containerBytes)
        val roots = doc.getElementsByTagNameNS("*", "rootfile")
        val target = if (roots.length > 0) roots else doc.getElementsByTagName("rootfile")
        for (i in 0 until target.length) {
            val el = target.item(i) as? Element ?: continue
            val fullPath = el.getAttribute("full-path")
            if (fullPath.isNotBlank()) return ArchivePathGuard.normalize(fullPath)
        }
        throw IllegalArgumentException("No rootfile in container.xml")
    }

    private fun parseEncryptionXml(bytes: ByteArray): Map<String, FontObfuscationAlgorithm> {
        val map = mutableMapOf<String, FontObfuscationAlgorithm>()
        val doc = runCatching { newSafeDocument(bytes) }.getOrNull() ?: return map
        val encryptedData = doc.getElementsByTagNameNS("*", "EncryptedData")
        for (i in 0 until encryptedData.length) {
            val node = encryptedData.item(i) as? Element ?: continue
            val methodEl = firstByLocalName(node, "EncryptionMethod") ?: continue
            val algUri = methodEl.getAttribute("Algorithm")
            val alg = when {
                algUri.contains("idpf.org/2008/embedding", ignoreCase = true) -> FontObfuscationAlgorithm.IDPF
                algUri.contains("ns.adobe.com/pdf/enc#RC", ignoreCase = true) -> FontObfuscationAlgorithm.ADOBE
                else -> null
            } ?: continue
            val cipherRef = firstByLocalName(node, "CipherReference") ?: continue
            val uri = cipherRef.getAttribute("URI")
            if (uri.isNotBlank()) {
                runCatching { ArchivePathGuard.normalize(uri) }.getOrNull()?.let { norm ->
                    map[norm] = alg
                }
            }
        }
        return map
    }

    private data class ParsedOpf(
        val title: String,
        val author: String,
        val description: String,
        val language: String,
        val uniqueIdentifier: String?,
        val coverHref: String?,
        val spine: List<SpineItem>,
        val navHref: String?,
        val ncxHref: String?,
        val pageProgressionDirection: String
    )

    private data class ManifestItem(
        val id: String,
        val href: String,
        val mediaType: String,
        val properties: String
    )

    private val HTML_TAG_STRIP_REGEX = Regex("<[^>]+>")

    private fun parseOpf(opfBytes: ByteArray, opfDir: String): ParsedOpf {
        val doc = newSafeDocument(opfBytes)
        val pkg = doc.documentElement
        val uniqueIdAttr = pkg.getAttribute("unique-identifier")

        val title = firstTextByLocalName(doc, "title").orEmpty().trim()
        val author = firstTextByLocalName(doc, "creator").orEmpty().trim()
        val rawDesc = firstTextByLocalName(doc, "description").orEmpty().trim()
        val description = HTML_TAG_STRIP_REGEX.replace(rawDesc, " ").replace(WHITESPACE_REGEX, " ").trim()
        val language = firstTextByLocalName(doc, "language").orEmpty().trim().ifBlank { "en" }

        var uniqueIdentifierValue: String? = null
        val identifiers = doc.getElementsByTagNameNS("*", "identifier")
        for (i in 0 until identifiers.length) {
            val el = identifiers.item(i) as? Element ?: continue
            val id = el.getAttribute("id")
            val txt = el.textContent?.trim().orEmpty()
            if (txt.isNotEmpty() && (uniqueIdentifierValue == null || id == uniqueIdAttr)) {
                uniqueIdentifierValue = txt
            }
        }

        var coverMetaId: String? = null
        val metas = doc.getElementsByTagNameNS("*", "meta")
        val fallbackMetas = if (metas.length > 0) metas else doc.getElementsByTagName("meta")
        for (i in 0 until fallbackMetas.length) {
            val m = fallbackMetas.item(i) as? Element ?: continue
            if (m.getAttribute("name").equals("cover", ignoreCase = true)) {
                val c = m.getAttribute("content").trim()
                if (c.isNotEmpty()) {
                    coverMetaId = c
                    break
                }
            }
        }

        val manifestById = linkedMapOf<String, ManifestItem>()
        var navHref: String? = null
        var ncxHref: String? = null
        var coverImagePropHref: String? = null

        val items = doc.getElementsByTagNameNS("*", "item")
        val fallbackItems = if (items.length > 0) items else doc.getElementsByTagName("item")
        for (i in 0 until fallbackItems.length) {
            val el = fallbackItems.item(i) as? Element ?: continue
            val id = el.getAttribute("id")
            val hrefRaw = el.getAttribute("href")
            if (id.isBlank() || hrefRaw.isBlank()) continue
            val resolvedHref = ArchivePathGuard.normalize(hrefRaw, opfDir)
            val mediaType = el.getAttribute("media-type").ifBlank { "application/xhtml+xml" }
            val properties = el.getAttribute("properties")
            val m = ManifestItem(id, resolvedHref, mediaType, properties)
            manifestById[id] = m
            val propTokens = if (properties.isNotBlank()) properties.trim().split(WHITESPACE_REGEX) else emptyList()
            if (propTokens.contains("nav")) {
                navHref = resolvedHref
            }
            if (propTokens.contains("cover-image") && mediaType.startsWith("image/", ignoreCase = true)) {
                coverImagePropHref = resolvedHref
            }
            if (mediaType == "application/x-dtbncx+xml" || id.equals("ncx", ignoreCase = true)) {
                ncxHref = resolvedHref
            }
        }

        val resolvedCoverHref = coverImagePropHref ?: coverMetaId?.let { id ->
            manifestById[id]?.takeIf { it.mediaType.startsWith("image/", ignoreCase = true) }?.href
        }

        val spineElements = doc.getElementsByTagNameNS("*", "spine")
        val fallbackSpines = if (spineElements.length > 0) spineElements else doc.getElementsByTagName("spine")
        val spineEl = if (fallbackSpines.length > 0) fallbackSpines.item(0) as? Element else null
        val pageProgressionDirection = when (
            spineEl?.getAttribute("page-progression-direction")?.trim()?.lowercase()
        ) {
            "rtl" -> "rtl"
            "ltr" -> "ltr"
            else -> "ltr"
        }

        val spineList = mutableListOf<SpineItem>()
        val itemrefs = doc.getElementsByTagNameNS("*", "itemref")
        val fallbackRefs = if (itemrefs.length > 0) itemrefs else doc.getElementsByTagName("itemref")
        var idx = 0
        for (i in 0 until fallbackRefs.length) {
            val ref = fallbackRefs.item(i) as? Element ?: continue
            val idref = ref.getAttribute("idref")
            val m = manifestById[idref] ?: continue
            val isLinear = !ref.getAttribute("linear").trim().equals("no", ignoreCase = true)
            spineList.add(
                SpineItem(
                    index = idx,
                    id = m.id,
                    href = m.href,
                    title = "Section ${idx + 1}",
                    mediaType = m.mediaType,
                    linear = isLinear
                )
            )
            idx += 1
        }

        return ParsedOpf(
            title = title,
            author = author,
            description = description,
            language = language,
            uniqueIdentifier = uniqueIdentifierValue,
            coverHref = resolvedCoverHref,
            spine = spineList,
            navHref = navHref,
            ncxHref = ncxHref,
            pageProgressionDirection = pageProgressionDirection
        )
    }

    private fun loadToc(
        zipFile: ZipFile,
        lookup: Map<String, String>,
        navHref: String?,
        ncxHref: String?,
        spine: List<SpineItem>
    ): List<TocEntry> {
        if (navHref != null) {
            val navBytes = readRawZipEntry(zipFile, lookup, navHref)
            if (navBytes != null) {
                val navDir = if (navHref.contains('/')) navHref.substringBeforeLast('/') else ""
                val parsed = parseNavToc(navBytes, navDir)
                if (parsed.isNotEmpty()) return parsed
            }
        }
        if (ncxHref != null) {
            val ncxBytes = readRawZipEntry(zipFile, lookup, ncxHref)
            if (ncxBytes != null) {
                val ncxDir = if (ncxHref.contains('/')) ncxHref.substringBeforeLast('/') else ""
                val parsed = parseNcxToc(ncxBytes, ncxDir)
                if (parsed.isNotEmpty()) return parsed
            }
        }
        return spine.map { TocEntry(title = it.title, href = it.href, level = 0) }
    }

    private fun parseNavToc(bytes: ByteArray, baseDir: String): List<TocEntry> {
        val doc = runCatching { newSafeDocument(bytes) }.getOrNull() ?: return emptyList()
        val navNodes = doc.getElementsByTagNameNS("*", "nav").let {
            if (it.length > 0) it else doc.getElementsByTagName("nav")
        }
        var primaryTocNav: Element? = null
        val fallbackNonExcludedNavs = mutableListOf<Element>()
        for (i in 0 until navNodes.length) {
            val nav = navNodes.item(i) as? Element ?: continue
            val epubType = (
                nav.getAttributeNS("http://www.idpf.org/2007/ops", "type")
                    .ifBlank { nav.getAttribute("epub:type") }
                ).lowercase()
            val role = nav.getAttribute("role").lowercase()
            val id = nav.getAttribute("id").lowercase()
            val tokens = epubType.split(WHITESPACE_REGEX).filter { it.isNotBlank() }.toSet()
            val isExcluded = tokens.contains("landmarks") ||
                tokens.contains("page-list") ||
                tokens.contains("loi") ||
                tokens.contains("lot") ||
                role == "doc-pagelist"
            if (isExcluded) continue
            if (tokens.contains("toc") || role == "doc-toc" || id == "toc") {
                if (primaryTocNav == null) primaryTocNav = nav
            } else {
                fallbackNonExcludedNavs.add(nav)
            }
        }

        val targetRoot: Element? = primaryTocNav ?: fallbackNonExcludedNavs.firstOrNull()
        val links = if (targetRoot != null) {
            targetRoot.getElementsByTagNameNS("*", "a").let {
                if (it.length > 0) it else targetRoot.getElementsByTagName("a")
            }
        } else if (navNodes.length == 0) {
            doc.getElementsByTagNameNS("*", "a").let {
                if (it.length > 0) it else doc.getElementsByTagName("a")
            }
        } else {
            return emptyList()
        }

        val out = mutableListOf<TocEntry>()
        for (i in 0 until links.length) {
            val a = links.item(i) as? Element ?: continue
            val href = a.getAttribute("href")
            val label = a.textContent?.replace(WHITESPACE_REGEX, " ")?.trim().orEmpty()
            if (href.isBlank() || label.isBlank()) continue
            val norm = runCatching {
                val frag = href.substringAfter('#', "")
                val path = ArchivePathGuard.normalize(href, baseDir)
                if (frag.isNotEmpty()) "$path#$frag" else path
            }.getOrNull() ?: continue
            out.add(TocEntry(title = label, href = norm, level = 0))
        }
        return out
    }

    private fun parseNcxToc(bytes: ByteArray, baseDir: String): List<TocEntry> {
        val doc = runCatching { newSafeDocument(bytes) }.getOrNull() ?: return emptyList()
        val points = doc.getElementsByTagNameNS("*", "navPoint")
        val fallbackPoints = if (points.length > 0) points else doc.getElementsByTagName("navPoint")
        val out = mutableListOf<TocEntry>()
        for (i in 0 until fallbackPoints.length) {
            val np = fallbackPoints.item(i) as? Element ?: continue
            val textEl = firstByLocalName(np, "text")
            val contentEl = firstByLocalName(np, "content")
            val label = textEl?.textContent?.replace(WHITESPACE_REGEX, " ")?.trim().orEmpty()
            val src = contentEl?.getAttribute("src").orEmpty()
            if (label.isBlank() || src.isBlank()) continue
            val norm = runCatching {
                val frag = src.substringAfter('#', "")
                val path = ArchivePathGuard.normalize(src, baseDir)
                if (frag.isNotEmpty()) "$path#$frag" else path
            }.getOrNull() ?: continue
            out.add(TocEntry(title = label, href = norm, level = 0))
        }
        return out
    }

    private fun loadPageList(
        zipFile: ZipFile,
        lookup: Map<String, String>,
        navHref: String?,
        ncxHref: String?
    ): List<PageListEntry> {
        if (navHref != null) {
            val navBytes = readRawZipEntry(zipFile, lookup, navHref)
            if (navBytes != null) {
                val navDir = if (navHref.contains('/')) navHref.substringBeforeLast('/') else ""
                val parsed = parseNavPageList(navBytes, navDir)
                if (parsed.isNotEmpty()) return parsed
            }
        }
        if (ncxHref != null) {
            val ncxBytes = readRawZipEntry(zipFile, lookup, ncxHref)
            if (ncxBytes != null) {
                val ncxDir = if (ncxHref.contains('/')) ncxHref.substringBeforeLast('/') else ""
                val parsed = parseNcxPageList(ncxBytes, ncxDir)
                if (parsed.isNotEmpty()) return parsed
            }
        }
        return emptyList()
    }

    internal fun parseNavPageList(bytes: ByteArray, baseDir: String): List<PageListEntry> {
        val doc = runCatching { newSafeDocument(bytes) }.getOrNull() ?: return emptyList()
        val navNodes = doc.getElementsByTagNameNS("*", "nav").let {
            if (it.length > 0) it else doc.getElementsByTagName("nav")
        }
        var pageListNav: Element? = null
        for (i in 0 until navNodes.length) {
            val nav = navNodes.item(i) as? Element ?: continue
            val epubType = (
                nav.getAttributeNS("http://www.idpf.org/2007/ops", "type")
                    .ifBlank { nav.getAttribute("epub:type") }
                ).lowercase()
            val role = nav.getAttribute("role").lowercase()
            val tokens = epubType.split(WHITESPACE_REGEX).filter { it.isNotBlank() }.toSet()
            if (tokens.contains("page-list") || role == "doc-pagelist") {
                pageListNav = nav
                break
            }
        }
        val targetRoot = pageListNav ?: return emptyList()
        val links = targetRoot.getElementsByTagNameNS("*", "a").let {
            if (it.length > 0) it else targetRoot.getElementsByTagName("a")
        }
        val out = mutableListOf<PageListEntry>()
        for (i in 0 until links.length) {
            val a = links.item(i) as? Element ?: continue
            val href = a.getAttribute("href")
            val label = a.textContent?.replace(WHITESPACE_REGEX, " ")?.trim().orEmpty()
            if (href.isBlank() || label.isBlank()) continue
            val norm = runCatching {
                val frag = href.substringAfter('#', "")
                val path = ArchivePathGuard.normalize(href, baseDir)
                if (frag.isNotEmpty()) "$path#$frag" else path
            }.getOrNull() ?: continue
            out.add(PageListEntry(label = label, href = norm))
        }
        return out
    }

    internal fun parseNcxPageList(bytes: ByteArray, baseDir: String): List<PageListEntry> {
        val doc = runCatching { newSafeDocument(bytes) }.getOrNull() ?: return emptyList()
        val pageLists = doc.getElementsByTagNameNS("*", "pageList").let {
            if (it.length > 0) it else doc.getElementsByTagName("pageList")
        }
        val root = pageLists.item(0) as? Element ?: return emptyList()
        val targets = root.getElementsByTagNameNS("*", "pageTarget").let {
            if (it.length > 0) it else root.getElementsByTagName("pageTarget")
        }
        val out = mutableListOf<PageListEntry>()
        for (i in 0 until targets.length) {
            val pt = targets.item(i) as? Element ?: continue
            val textEl = firstByLocalName(pt, "text")
            val contentEl = firstByLocalName(pt, "content")
            val label = textEl?.textContent?.replace(WHITESPACE_REGEX, " ")?.trim()
                ?.ifBlank { pt.getAttribute("value").trim() }.orEmpty()
            val src = contentEl?.getAttribute("src").orEmpty()
            if (label.isBlank() || src.isBlank()) continue
            val norm = runCatching {
                val frag = src.substringAfter('#', "")
                val path = ArchivePathGuard.normalize(src, baseDir)
                if (frag.isNotEmpty()) "$path#$frag" else path
            }.getOrNull() ?: continue
            out.add(PageListEntry(label = label, href = norm))
        }
        return out
    }

    private fun firstByLocalName(parent: Element, localName: String): Element? {
        val ns = parent.getElementsByTagNameNS("*", localName)
        if (ns.length > 0) return ns.item(0) as? Element
        val raw = parent.getElementsByTagName(localName)
        return if (raw.length > 0) raw.item(0) as? Element else null
    }

    private fun firstTextByLocalName(doc: Document, localName: String): String? {
        val ns: NodeList = doc.getElementsByTagNameNS("*", localName)
        if (ns.length > 0) return ns.item(0)?.textContent
        val raw: NodeList = doc.getElementsByTagName(localName)
        return if (raw.length > 0) raw.item(0)?.textContent else null
    }

    private fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
