package app.bookflow.core.epub

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

enum class EpubValidationSeverity {
    ERROR,
    WARNING
}

data class EpubValidationIssue(
    val severity: EpubValidationSeverity,
    val code: String,
    val message: String,
    val location: String = ""
)

data class EpubValidationReport(
    val issues: List<EpubValidationIssue>,
    val chapterCount: Int,
    val manifestCount: Int,
    val elapsedMs: Long
) {
    val errorCount: Int get() = issues.count { it.severity == EpubValidationSeverity.ERROR }
    val warningCount: Int get() = issues.count { it.severity == EpubValidationSeverity.WARNING }
    val isValid: Boolean get() = errorCount == 0

    fun summaryLine(): String = when {
        isValid && warningCount == 0 -> "EPUB check OK"
        isValid -> "EPUB check OK ($warningCount ${if (warningCount == 1) "warning" else "warnings"})"
        warningCount == 0 -> "EPUB check: $errorCount ${if (errorCount == 1) "issue" else "issues"}"
        else -> "EPUB check: $errorCount ${if (errorCount == 1) "issue" else "issues"}, $warningCount ${if (warningCount == 1) "warning" else "warnings"}"
    }
}

/**
 * Clean-room, pure-Kotlin structural validator for on-device EPUB sanity checks post-export
 * (R3-1) and unified Book Health Report validation (HEALTH-2).
 *
 * Full specification conformance (EPUBCheck) continues to run in CI; this validator catches
 * broken packaging, foreign spine media types, missing landmarks `epub:type`, malformed XHTML,
 * broken local URIs, missing item properties, incompatible images, invalid font signatures,
 * duplicate ZIP entries, missing navigation documents, and unsafe archive paths offline.
 */
object EpubStructuralValidator {
    private const val EXPECTED_MIMETYPE = "application/epub+zip"
    private const val CONTAINER_PATH = "META-INF/container.xml"
    private const val ENCRYPTION_PATH = "META-INF/encryption.xml"
    private const val MAX_METADATA_XML_BYTES = 8 * 1024 * 1024
    private const val MAX_XHTML_BYTES = 8 * 1024 * 1024
    private const val MAX_IMAGE_HEADER_BYTES = 256 * 1024
    private const val MAX_SAFE_IMAGE_PIXELS = 5_600_000L
    private const val EPUB_OPS_NS = "http://www.idpf.org/2007/ops"
    private const val XLINK_NS = "http://www.w3.org/1999/xlink"

    private data class ManifestItemInfo(
        val id: String,
        val normalizedHref: String,
        val mediaType: String,
        val properties: Set<String>,
        val fallbackId: String
    )

    private val CORE_MEDIA_TYPES = setOf(
        "application/xhtml+xml",
        "image/gif",
        "image/jpeg",
        "image/png",
        "image/svg+xml",
        "image/webp",
        "audio/mpeg",
        "audio/mp4",
        "audio/ogg",
        "text/css",
        "application/javascript",
        "text/javascript",
        "application/ecmascript",
        "font/ttf",
        "font/otf",
        "font/woff",
        "font/woff2",
        "application/font-woff",
        "application/font-woff2",
        "application/vnd.ms-opentype",
        "application/font-sfnt",
        "application/x-font-ttf",
        "application/x-font-opentype",
        "application/x-font-woff",
        "application/smil+xml",
        "application/pls+xml",
        "application/x-dtbncx+xml"
    )

    private val FONT_MEDIA_TYPES = setOf(
        "font/ttf",
        "font/otf",
        "font/woff",
        "font/woff2",
        "application/font-woff",
        "application/font-woff2",
        "application/vnd.ms-opentype",
        "application/font-sfnt",
        "application/x-font-ttf",
        "application/x-font-opentype",
        "application/x-font-woff"
    )

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val BCP47_REGEX = Regex("^[A-Za-z]{2,8}(-[A-Za-z0-9]{1,8})*$")
    private val SAFE_HTML5_DOCTYPE_REGEX = Regex(
        "^(\\uFEFF?\\s*(?:<\\?xml[^?]*\\?>\\s*)?)<!DOCTYPE\\s+html\\s*>",
        RegexOption.IGNORE_CASE
    )
    private val EXTERNAL_SCHEME_REGEX = Regex("^(?:https?|mailto|tel|data|javascript):", RegexOption.IGNORE_CASE)

    fun validate(
        epubFile: File,
        checkCancelled: () -> Unit = {}
    ): EpubValidationReport {
        val startedNs = System.nanoTime()
        val issues = mutableListOf<EpubValidationIssue>()
        var chapterCount = 0
        var manifestCount = 0

        if (!epubFile.isFile) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.ERROR,
                    code = "FILE_MISSING",
                    message = "EPUB file does not exist or is unreadable.",
                    location = epubFile.name
                )
            )
            return EpubValidationReport(issues, 0, 0, elapsedMsSince(startedNs))
        }

        try {
            ZipFile(epubFile).use { zip ->
                val entriesByName = linkedMapOf<String, ZipEntry>()
                var firstEntryName: String? = null
                val rawEnum = zip.entries()
                while (rawEnum.hasMoreElements()) {
                    val entry = rawEnum.nextElement()
                    val name = entry.name
                    if (firstEntryName == null) {
                        firstEntryName = name
                    }
                    if (entriesByName.containsKey(name)) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.ERROR,
                                code = "DUPLICATE_ENTRY",
                                message = "Duplicate ZIP entry detected.",
                                location = name
                            )
                        )
                    } else {
                        entriesByName[name] = entry
                    }
                }
                val entriesLower = HashMap<String, String>(entriesByName.size * 2)
                for (name in entriesByName.keys) {
                    entriesLower.putIfAbsent(name.lowercase(Locale.ROOT), name)
                }

                // 1. Validate mimetype entry
                val mimetypeEntry = entriesByName["mimetype"]
                if (mimetypeEntry == null) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "MIMETYPE_MISSING",
                            message = "Missing required 'mimetype' entry at archive root.",
                            location = "mimetype"
                        )
                    )
                } else {
                    if (firstEntryName != "mimetype") {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.WARNING,
                                code = "MIMETYPE_NOT_FIRST",
                                message = "'mimetype' should be the first entry in the EPUB archive.",
                                location = "mimetype"
                            )
                        )
                    }
                    if (mimetypeEntry.method != ZipEntry.STORED) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.WARNING,
                                code = "MIMETYPE_COMPRESSED",
                                message = "'mimetype' should be stored uncompressed.",
                                location = "mimetype"
                            )
                        )
                    }
                    val mimeBytes = zip.getInputStream(mimetypeEntry).use { input ->
                        ArchivePathGuard.readBoundedStream(
                            input = input,
                            declaredCompressedSize = mimetypeEntry.compressedSize,
                            maxBytes = 1024
                        )
                    }
                    val mimeValue = String(mimeBytes, StandardCharsets.US_ASCII)
                    if (mimeValue != EXPECTED_MIMETYPE) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.ERROR,
                                code = "MIMETYPE_INVALID",
                                message = "Expected '$EXPECTED_MIMETYPE' but found '${mimeValue.trim().take(64)}'.",
                                location = "mimetype"
                            )
                        )
                    }
                }

                // 2. Validate META-INF/container.xml
                val containerEntry = entriesByName[CONTAINER_PATH]
                if (containerEntry == null) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "CONTAINER_MISSING",
                            message = "Missing required META-INF/container.xml.",
                            location = CONTAINER_PATH
                        )
                    )
                    return EpubValidationReport(issues, chapterCount, manifestCount, elapsedMsSince(startedNs))
                }

                val containerDoc = parseXmlSafe(zip, containerEntry, CONTAINER_PATH, issues)
                    ?: return EpubValidationReport(issues, chapterCount, manifestCount, elapsedMsSince(startedNs))

                val opfRawPath = findFirstRootfilePath(containerDoc)
                if (opfRawPath.isNullOrBlank()) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "ROOTFILE_MISSING",
                            message = "container.xml does not declare a rootfile full-path.",
                            location = CONTAINER_PATH
                        )
                    )
                    return EpubValidationReport(issues, chapterCount, manifestCount, elapsedMsSince(startedNs))
                }

                val opfPath = try {
                    ArchivePathGuard.normalize(opfRawPath)
                } catch (sec: SecurityException) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "ROOTFILE_UNSAFE",
                            message = sec.message ?: "Unsafe OPF path.",
                            location = opfRawPath
                        )
                    )
                    return EpubValidationReport(issues, chapterCount, manifestCount, elapsedMsSince(startedNs))
                }

                val opfEntry = entriesByName[opfPath]
                if (opfEntry == null) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "OPF_MISSING",
                            message = "Referenced OPF package document not found in archive.",
                            location = opfPath
                        )
                    )
                    return EpubValidationReport(issues, chapterCount, manifestCount, elapsedMsSince(startedNs))
                }

                val obfuscatedPaths = collectEncryptedPaths(zip, entriesByName[ENCRYPTION_PATH])

                // 3. Validate OPF package, metadata, manifest, spine, and navigation
                val opfDoc = parseXmlSafe(zip, opfEntry, opfPath, issues)
                    ?: return EpubValidationReport(issues, chapterCount, manifestCount, elapsedMsSince(startedNs))

                val opfDir = opfPath.substringBeforeLast('/', missingDelimiterValue = "")
                val packageEl = opfDoc.documentElement

                val uniqueIdRef = packageEl?.getAttribute("unique-identifier")?.trim().orEmpty()
                if (uniqueIdRef.isBlank()) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.WARNING,
                            code = "UNIQUE_ID_ATTR_MISSING",
                            message = "OPF <package> is missing unique-identifier attribute.",
                            location = opfPath
                        )
                    )
                } else if (!hasIdentifierWithId(opfDoc, uniqueIdRef)) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "UNIQUE_ID_UNRESOLVED",
                            message = "unique-identifier '$uniqueIdRef' does not match any <dc:identifier id=\"...\"> element.",
                            location = opfPath
                        )
                    )
                }

                validateOpfMetadata(opfDoc, opfPath, issues)

                val manifestIds = linkedMapOf<String, String>() // id -> normalized path
                val manifestItems = linkedMapOf<String, ManifestItemInfo>()
                var hasEpub3Nav = false
                var ncxIdFromMediaType: String? = null

                val itemNodes = opfDoc.getElementsByTagNameNS("*", "item")
                for (i in 0 until itemNodes.length) {
                    checkCancelled()
                    val el = itemNodes.item(i) as? Element ?: continue
                    val id = el.getAttribute("id").trim()
                    val href = el.getAttribute("href").trim()
                    val mediaType = el.getAttribute("media-type").trim()
                    val properties = el.getAttribute("properties").trim()
                    val fallbackId = el.getAttribute("fallback").trim()

                    if (id.isBlank() || href.isBlank()) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.ERROR,
                                code = "MANIFEST_ITEM_INVALID",
                                message = "Manifest item is missing required id or href.",
                                location = opfPath
                            )
                        )
                        continue
                    }

                    manifestCount++
                    val propsTokens = if (properties.isEmpty()) emptySet() else properties.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }.toSet()
                    if ("nav" in propsTokens) {
                        hasEpub3Nav = true
                    }
                    if (mediaType.equals("application/x-dtbncx+xml", ignoreCase = true)) {
                        ncxIdFromMediaType = id
                    }

                    val normalizedHref = try {
                        ArchivePathGuard.normalize(href, opfDir)
                    } catch (sec: SecurityException) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.ERROR,
                                code = "MANIFEST_PATH_UNSAFE",
                                message = sec.message ?: "Unsafe manifest href.",
                                location = href
                            )
                        )
                        continue
                    }

                    if (manifestIds.containsKey(id)) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.ERROR,
                                code = "MANIFEST_DUPLICATE_ID",
                                message = "Duplicate manifest item id '$id'.",
                                location = opfPath
                            )
                        )
                    } else {
                        manifestIds[id] = normalizedHref
                        manifestItems[id] = ManifestItemInfo(
                            id = id,
                            normalizedHref = normalizedHref,
                            mediaType = mediaType.lowercase(Locale.ROOT),
                            properties = propsTokens,
                            fallbackId = fallbackId
                        )
                    }

                    if (!entriesByName.containsKey(normalizedHref)) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.ERROR,
                                code = "MANIFEST_TARGET_MISSING",
                                message = "Manifest item '$id' references missing archive entry.",
                                location = normalizedHref
                            )
                        )
                    }
                }

                // 4. Validate spine itemrefs & foreign media types
                val spineNodes = opfDoc.getElementsByTagNameNS("*", "spine")
                var spineTocAttr = ""
                if (spineNodes.length == 0) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "SPINE_MISSING",
                            message = "OPF document has no <spine> element.",
                            location = opfPath
                        )
                    )
                } else {
                    val spineEl = spineNodes.item(0) as? Element
                    spineTocAttr = spineEl?.getAttribute("toc")?.trim().orEmpty()
                    val itemRefNodes = spineEl?.getElementsByTagNameNS("*", "itemref")
                    if (itemRefNodes != null) {
                        for (i in 0 until itemRefNodes.length) {
                            val refEl = itemRefNodes.item(i) as? Element ?: continue
                            val idref = refEl.getAttribute("idref").trim()
                            val info = manifestItems[idref]
                            if (idref.isBlank() || info == null) {
                                issues.add(
                                    EpubValidationIssue(
                                        severity = EpubValidationSeverity.ERROR,
                                        code = "SPINE_IDREF_UNRESOLVED",
                                        message = "Spine itemref '$idref' does not exist in manifest.",
                                        location = opfPath
                                    )
                                )
                            } else {
                                chapterCount++
                                if (info.mediaType.isNotEmpty() && info.mediaType !in CORE_MEDIA_TYPES &&
                                    !hasCoreMediaFallback(info, manifestItems)
                                ) {
                                    issues.add(
                                        EpubValidationIssue(
                                            severity = EpubValidationSeverity.ERROR,
                                            code = "FOREIGN_MEDIA_TYPE",
                                            message = "Spine item '$idref' uses non-core media type '${info.mediaType}' without a fallback.",
                                            location = info.normalizedHref
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (chapterCount == 0) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.ERROR,
                                code = "SPINE_EMPTY",
                                message = "OPF spine contains zero valid chapters.",
                                location = opfPath
                            )
                        )
                    }
                }

                // 5. Validate EPUB 3 nav or EPUB 2 NCX navigation presence
                val hasValidNcx = (spineTocAttr.isNotBlank() && manifestIds.containsKey(spineTocAttr)) ||
                    (ncxIdFromMediaType != null && manifestIds.containsKey(ncxIdFromMediaType))
                if (!hasEpub3Nav && !hasValidNcx) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.WARNING,
                            code = "NAV_MISSING",
                            message = "No EPUB 3 nav document or EPUB 2 NCX table of contents found.",
                            location = opfPath
                        )
                    )
                }

                // 6. Content checks: XHTML well-formedness, landmarks, local URIs, item properties,
                //    image header compatibility, and font magic bytes.
                for (info in manifestItems.values) {
                    checkCancelled()
                    val entry = entriesByName[info.normalizedHref] ?: continue
                    when {
                        info.mediaType == "application/xhtml+xml" -> {
                            val doc = parseXhtmlSafe(zip, entry, info.normalizedHref, issues)
                            if (doc != null) {
                                if ("nav" in info.properties) {
                                    validateLandmarks(doc, info.normalizedHref, issues)
                                }
                                validateXhtmlProperties(doc, info, issues)
                                validateXhtmlResourceUris(doc, info.normalizedHref, entriesByName, entriesLower, issues)
                            }
                        }
                        info.mediaType == "image/jpeg" || info.mediaType == "image/png" -> {
                            validateImageCompatibility(zip, entry, info, issues)
                        }
                        info.mediaType in FONT_MEDIA_TYPES -> {
                            if (info.normalizedHref !in obfuscatedPaths) {
                                validateFontMagicBytes(zip, entry, info, issues)
                            }
                        }
                    }
                }
            }
        } catch (err: Exception) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.ERROR,
                    code = "ARCHIVE_CORRUPT",
                    message = err.message ?: "Unable to open EPUB archive.",
                    location = epubFile.name
                )
            )
        }

        return EpubValidationReport(
            issues = issues,
            chapterCount = chapterCount,
            manifestCount = manifestCount,
            elapsedMs = elapsedMsSince(startedNs)
        )
    }

    private fun hasCoreMediaFallback(
        start: ManifestItemInfo,
        allItems: Map<String, ManifestItemInfo>
    ): Boolean {
        val visited = HashSet<String>()
        var currentFallback = start.fallbackId
        while (currentFallback.isNotEmpty() && visited.add(currentFallback)) {
            val target = allItems[currentFallback] ?: return false
            if (target.mediaType in CORE_MEDIA_TYPES) return true
            currentFallback = target.fallbackId
        }
        return false
    }

    private fun validateOpfMetadata(
        opfDoc: Document,
        opfPath: String,
        issues: MutableList<EpubValidationIssue>
    ) {
        val titleText = firstElementText(opfDoc, "title")
        if (titleText.isNullOrBlank()) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.WARNING,
                    code = "INVALID_OPF_METADATA",
                    message = "OPF metadata is missing a non-empty <dc:title>.",
                    location = opfPath
                )
            )
        }
        val langText = firstElementText(opfDoc, "language")
        if (langText.isNullOrBlank()) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.WARNING,
                    code = "INVALID_OPF_METADATA",
                    message = "OPF metadata is missing a non-empty <dc:language>.",
                    location = opfPath
                )
            )
        } else if (!BCP47_REGEX.matches(langText.trim())) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.WARNING,
                    code = "INVALID_OPF_METADATA",
                    message = "OPF <dc:language> '$langText' is not a valid BCP-47 language tag.",
                    location = opfPath
                )
            )
        }
    }

    private fun firstElementText(doc: Document, localName: String): String? {
        val nodes = doc.getElementsByTagNameNS("*", localName)
        for (i in 0 until nodes.length) {
            val text = nodes.item(i)?.textContent?.trim()
            if (!text.isNullOrEmpty()) return text
        }
        return null
    }

    private fun getEpubType(el: Element): String {
        val nsAttr = el.getAttributeNS(EPUB_OPS_NS, "type").trim()
        if (nsAttr.isNotEmpty()) return nsAttr
        return el.getAttribute("epub:type").trim()
    }

    private fun validateLandmarks(
        navDoc: Document,
        location: String,
        issues: MutableList<EpubValidationIssue>
    ) {
        val navNodes = navDoc.getElementsByTagNameNS("*", "nav")
        for (i in 0 until navNodes.length) {
            val navEl = navNodes.item(i) as? Element ?: continue
            val navTypes = getEpubType(navEl).split(WHITESPACE_REGEX)
            if ("landmarks" !in navTypes) continue
            val seenTypes = HashSet<String>()
            val links = navEl.getElementsByTagNameNS("*", "a")
            for (j in 0 until links.length) {
                val aEl = links.item(j) as? Element ?: continue
                val linkType = getEpubType(aEl)
                val href = aEl.getAttribute("href").trim()
                if (href.isEmpty()) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "INVALID_LANDMARKS",
                            message = "Landmarks link is missing required href attribute.",
                            location = location
                        )
                    )
                }
                if (linkType.isEmpty()) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.ERROR,
                            code = "INVALID_LANDMARKS",
                            message = "Landmarks link '${aEl.textContent?.trim().orEmpty().take(40)}' is missing required epub:type attribute.",
                            location = location
                        )
                    )
                } else {
                    for (token in linkType.split(WHITESPACE_REGEX)) {
                        if (token.isEmpty()) continue
                        if (!seenTypes.add(token)) {
                            issues.add(
                                EpubValidationIssue(
                                    severity = EpubValidationSeverity.ERROR,
                                    code = "INVALID_LANDMARKS",
                                    message = "Duplicate epub:type '$token' inside landmarks nav.",
                                    location = location
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun validateXhtmlProperties(
        doc: Document,
        info: ManifestItemInfo,
        issues: MutableList<EpubValidationIssue>
    ) {
        if ("mathml" !in info.properties && doc.getElementsByTagNameNS("*", "math").length > 0) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.WARNING,
                    code = "MISSING_ITEM_PROPERTY",
                    message = "Document contains <math> but manifest item lacks properties=\"mathml\".",
                    location = info.normalizedHref
                )
            )
        }
        if ("scripted" !in info.properties && doc.getElementsByTagNameNS("*", "script").length > 0) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.WARNING,
                    code = "MISSING_ITEM_PROPERTY",
                    message = "Document contains <script> but manifest item lacks properties=\"scripted\".",
                    location = info.normalizedHref
                )
            )
        }
    }

    private fun validateXhtmlResourceUris(
        doc: Document,
        location: String,
        entriesByName: Map<String, ZipEntry>,
        entriesLower: Map<String, String>,
        issues: MutableList<EpubValidationIssue>
    ) {
        val baseDir = location.substringBeforeLast('/', "")
        val reported = HashSet<String>()

        fun inspectRef(rawValue: String) {
            val raw = rawValue.trim()
            if (raw.isEmpty() || raw.startsWith("#") || EXTERNAL_SCHEME_REGEX.containsMatchIn(raw)) return
            val pathPart = raw.substringBefore('#').substringBefore('?')
            if (pathPart.isEmpty()) return
            if (pathPart.contains(' ') || pathPart.contains('\t')) {
                if (reported.add("ws:$pathPart")) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.WARNING,
                            code = "INVALID_RESOURCE_URI",
                            message = "Resource URI '$pathPart' contains unescaped whitespace.",
                            location = location
                        )
                    )
                }
                return
            }
            val decoded = decodePercentSafe(pathPart)
            val resolved = try {
                ArchivePathGuard.normalize(decoded, baseDir)
            } catch (_: SecurityException) {
                if (reported.add("unsafe:$pathPart")) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.WARNING,
                            code = "INVALID_RESOURCE_URI",
                            message = "Resource URI '$pathPart' escapes archive root.",
                            location = location
                        )
                    )
                }
                return
            }
            if (!entriesByName.containsKey(resolved) && reported.add("missing:$resolved")) {
                val actualMatch = entriesLower[resolved.lowercase(Locale.ROOT)]
                val msg = if (actualMatch != null) {
                    "Resource URI case mismatch: '$pathPart' vs archive entry '$actualMatch'."
                } else {
                    "Local resource '$pathPart' not found in archive."
                }
                issues.add(
                    EpubValidationIssue(
                        severity = EpubValidationSeverity.WARNING,
                        code = "INVALID_RESOURCE_URI",
                        message = msg,
                        location = location
                    )
                )
            }
        }

        val imgs = doc.getElementsByTagNameNS("*", "img")
        for (i in 0 until imgs.length) {
            val el = imgs.item(i) as? Element ?: continue
            inspectRef(el.getAttribute("src"))
        }
        val svgImages = doc.getElementsByTagNameNS("*", "image")
        for (i in 0 until svgImages.length) {
            val el = svgImages.item(i) as? Element ?: continue
            val href = el.getAttribute("href").ifBlank { el.getAttributeNS(XLINK_NS, "href") }
                .ifBlank { el.getAttribute("xlink:href") }
            inspectRef(href)
        }
        val links = doc.getElementsByTagNameNS("*", "link")
        for (i in 0 until links.length) {
            val el = links.item(i) as? Element ?: continue
            inspectRef(el.getAttribute("href"))
        }
        val anchors = doc.getElementsByTagNameNS("*", "a")
        for (i in 0 until anchors.length) {
            val el = anchors.item(i) as? Element ?: continue
            inspectRef(el.getAttribute("href"))
        }
    }

    private fun decodePercentSafe(path: String): String {
        if (path.indexOf('%') < 0) return path
        return runCatching { URLDecoder.decode(path.replace("+", "%2B"), StandardCharsets.UTF_8.name()) }
            .getOrDefault(path)
    }

    private fun validateImageCompatibility(
        zip: ZipFile,
        entry: ZipEntry,
        info: ManifestItemInfo,
        issues: MutableList<EpubValidationIssue>
    ) {
        val header = readPrefixBytes(zip, entry, if (info.mediaType == "image/png") 32 else MAX_IMAGE_HEADER_BYTES)
        if (header.size < 4) return
        if (info.mediaType == "image/png") {
            if (header.size >= 26 &&
                (header[0].toInt() and 0xFF) == 0x89 &&
                header[1] == 'P'.code.toByte() &&
                header[2] == 'N'.code.toByte() &&
                header[3] == 'G'.code.toByte()
            ) {
                val width = readInt32BE(header, 16)
                val height = readInt32BE(header, 20)
                val colorType = header[25].toInt() and 0xFF
                if (width > 0 && height > 0 && width.toLong() * height.toLong() > MAX_SAFE_IMAGE_PIXELS) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.WARNING,
                            code = "IMAGE_COMPATIBILITY",
                            message = "PNG image exceeds 5.6 MP (${width}x$height).",
                            location = info.normalizedHref
                        )
                    )
                }
                if ("cover-image" in info.properties && (colorType == 6 || colorType == 4)) {
                    issues.add(
                        EpubValidationIssue(
                            severity = EpubValidationSeverity.WARNING,
                            code = "IMAGE_COMPATIBILITY",
                            message = "Cover PNG uses an alpha channel; flatten to opaque RGB for best compatibility.",
                            location = info.normalizedHref
                        )
                    )
                }
            }
            return
        }

        // JPEG header scan (SOF0..SOF15 without reading full bitmap payload)
        if ((header[0].toInt() and 0xFF) != 0xFF || (header[1].toInt() and 0xFF) != 0xD8) return
        var pos = 2
        while (pos + 3 < header.size) {
            if ((header[pos].toInt() and 0xFF) != 0xFF) {
                pos++
                continue
            }
            while (pos < header.size && (header[pos].toInt() and 0xFF) == 0xFF) pos++
            if (pos >= header.size) break
            val marker = header[pos++].toInt() and 0xFF
            if (marker == 0xD9 || marker == 0xDA) break // EOI or SOS
            if (marker == 0x01 || marker in 0xD0..0xD7) continue // standalone marker
            if (pos + 1 >= header.size) break
            val segLen = ((header[pos].toInt() and 0xFF) shl 8) or (header[pos + 1].toInt() and 0xFF)
            if (segLen < 2) break
            if (marker == 0xC0 || marker == 0xC1 || marker == 0xC2 || marker == 0xC3) {
                if (pos + 7 < header.size) {
                    val height = ((header[pos + 3].toInt() and 0xFF) shl 8) or (header[pos + 4].toInt() and 0xFF)
                    val width = ((header[pos + 5].toInt() and 0xFF) shl 8) or (header[pos + 6].toInt() and 0xFF)
                    val components = header[pos + 7].toInt() and 0xFF
                    if (marker == 0xC2) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.WARNING,
                                code = "IMAGE_COMPATIBILITY",
                                message = "Progressive JPEG may fail or render slowly on older e-readers.",
                                location = info.normalizedHref
                            )
                        )
                    }
                    if (components == 4) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.WARNING,
                                code = "IMAGE_COMPATIBILITY",
                                message = "CMYK JPEG is incompatible with many e-readers; convert to sRGB.",
                                location = info.normalizedHref
                            )
                        )
                    }
                    if (width > 0 && height > 0 && width.toLong() * height.toLong() > MAX_SAFE_IMAGE_PIXELS) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.WARNING,
                                code = "IMAGE_COMPATIBILITY",
                                message = "JPEG image exceeds 5.6 MP (${width}x$height).",
                                location = info.normalizedHref
                            )
                        )
                    }
                }
                break
            }
            pos += segLen
        }
    }

    private fun validateFontMagicBytes(
        zip: ZipFile,
        entry: ZipEntry,
        info: ManifestItemInfo,
        issues: MutableList<EpubValidationIssue>
    ) {
        val header = readPrefixBytes(zip, entry, 4)
        if (header.size < 4) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.ERROR,
                    code = "INVALID_FONT",
                    message = "Font file is empty or truncated.",
                    location = info.normalizedHref
                )
            )
            return
        }
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        val tag = String(header, 0, 4, StandardCharsets.US_ASCII)
        val isTtf = (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00) || tag == "true" || tag == "typ1"
        val isOtf = tag == "OTTO"
        val isWoff = tag == "wOFF"
        val isWoff2 = tag == "wOF2"
        val valid = when (info.mediaType) {
            "font/woff2", "application/font-woff2" -> isWoff2
            "font/woff", "application/font-woff", "application/x-font-woff" -> isWoff
            "font/otf", "application/x-font-opentype" -> isOtf || isTtf
            "font/ttf", "application/x-font-ttf" -> isTtf || isOtf
            "application/vnd.ms-opentype", "application/font-sfnt" -> isTtf || isOtf
            else -> isTtf || isOtf || isWoff || isWoff2
        }
        if (!valid) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.ERROR,
                    code = "INVALID_FONT",
                    message = "Font header bytes do not match declared MIME type '${info.mediaType}'.",
                    location = info.normalizedHref
                )
            )
        }
    }

    private fun collectEncryptedPaths(zip: ZipFile, entry: ZipEntry?): Set<String> {
        if (entry == null) return emptySet()
        val doc = parseXmlSafe(zip, entry, ENCRYPTION_PATH, mutableListOf()) ?: return emptySet()
        val refs = doc.getElementsByTagNameNS("*", "CipherReference")
        val out = HashSet<String>()
        for (i in 0 until refs.length) {
            val el = refs.item(i) as? Element ?: continue
            val uri = el.getAttribute("URI").trim()
            if (uri.isNotEmpty()) {
                runCatching { ArchivePathGuard.normalize(uri) }.getOrNull()?.let { out.add(it) }
            }
        }
        return out
    }

    private fun readPrefixBytes(zip: ZipFile, entry: ZipEntry, maxBytes: Int): ByteArray {
        zip.getInputStream(entry).use { input ->
            return readAtMost(input, maxBytes)
        }
    }

    private fun readAtMost(input: InputStream, maxBytes: Int): ByteArray {
        val buf = ByteArray(maxBytes)
        var offset = 0
        while (offset < maxBytes) {
            val read = input.read(buf, offset, maxBytes - offset)
            if (read <= 0) break
            offset += read
        }
        return if (offset == maxBytes) buf else buf.copyOf(offset)
    }

    private fun readInt32BE(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 24) or
            ((buf[offset + 1].toInt() and 0xFF) shl 16) or
            ((buf[offset + 2].toInt() and 0xFF) shl 8) or
            (buf[offset + 3].toInt() and 0xFF)

    private fun newHardenedFactory(): DocumentBuilderFactory =
        DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isXIncludeAware = false
            isExpandEntityReferences = false
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }

    private fun parseXmlSafe(
        zip: ZipFile,
        entry: ZipEntry,
        location: String,
        issues: MutableList<EpubValidationIssue>
    ): Document? {
        return try {
            val bytes = zip.getInputStream(entry).use { input ->
                ArchivePathGuard.readBoundedStream(
                    input = input,
                    declaredCompressedSize = entry.compressedSize,
                    maxBytes = MAX_METADATA_XML_BYTES
                )
            }
            val builder = newHardenedFactory().newDocumentBuilder()
            builder.parse(InputSource(ByteArrayInputStream(bytes)))
        } catch (err: Exception) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.ERROR,
                    code = "XML_MALFORMED",
                    message = err.message ?: "Malformed XML document.",
                    location = location
                )
            )
            null
        }
    }

    /**
     * Parses XHTML with XXE strictly disabled after stripping only a bare, subset-free
     * `<!DOCTYPE html>` declaration so valid EPUB 3 documents do not trip `disallow-doctype-decl`.
     */
    private fun parseXhtmlSafe(
        zip: ZipFile,
        entry: ZipEntry,
        location: String,
        issues: MutableList<EpubValidationIssue>
    ): Document? {
        return try {
            val bytes = zip.getInputStream(entry).use { input ->
                ArchivePathGuard.readBoundedStream(
                    input = input,
                    declaredCompressedSize = entry.compressedSize,
                    maxBytes = MAX_XHTML_BYTES
                )
            }
            val raw = String(bytes, StandardCharsets.UTF_8)
            val sanitized = SAFE_HTML5_DOCTYPE_REGEX.replaceFirst(raw, "$1")
            val builder = newHardenedFactory().newDocumentBuilder()
            builder.parse(InputSource(ByteArrayInputStream(sanitized.toByteArray(StandardCharsets.UTF_8))))
        } catch (err: Exception) {
            issues.add(
                EpubValidationIssue(
                    severity = EpubValidationSeverity.ERROR,
                    code = "MALFORMED_XHTML",
                    message = err.message ?: "Malformed XHTML document.",
                    location = location
                )
            )
            null
        }
    }

    private fun findFirstRootfilePath(containerDoc: Document): String? {
        val nodes = containerDoc.getElementsByTagNameNS("*", "rootfile")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as? Element ?: continue
            val fullPath = el.getAttribute("full-path").trim()
            if (fullPath.isNotEmpty()) return fullPath
        }
        return null
    }

    private fun hasIdentifierWithId(opfDoc: Document, targetId: String): Boolean {
        val nodes = opfDoc.getElementsByTagNameNS("*", "identifier")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as? Element ?: continue
            if (el.getAttribute("id").trim() == targetId) return true
        }
        return false
    }

    private fun elapsedMsSince(startedNs: Long): Long =
        ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
}
