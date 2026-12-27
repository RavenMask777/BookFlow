package app.bookflow.core.epub

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.charset.StandardCharsets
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
 * Clean-room, pure-Kotlin structural validator for on-device EPUB sanity checks post-export (R3-1).
 *
 * Full specification conformance (EPUBCheck) continues to run in CI; this validator catches
 * broken packaging, missing manifest/spine references, duplicate ZIP entries, missing navigation
 * documents, malformed XML, and unsafe archive paths in under a second with zero network calls.
 */
object EpubStructuralValidator {
    private const val EXPECTED_MIMETYPE = "application/epub+zip"
    private const val CONTAINER_PATH = "META-INF/container.xml"
    private const val MAX_METADATA_XML_BYTES = 8 * 1024 * 1024

    fun validate(epubFile: File): EpubValidationReport {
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
                } else {
                    val hasMatchingId = hasIdentifierWithId(opfDoc, uniqueIdRef)
                    if (!hasMatchingId) {
                        issues.add(
                            EpubValidationIssue(
                                severity = EpubValidationSeverity.ERROR,
                                code = "UNIQUE_ID_UNRESOLVED",
                                message = "unique-identifier '$uniqueIdRef' does not match any <dc:identifier id=\"...\"> element.",
                                location = opfPath
                            )
                        )
                    }
                }

                val manifestIds = linkedMapOf<String, String>() // id -> normalized path
                var hasEpub3Nav = false
                var ncxIdFromMediaType: String? = null

                val itemNodes = opfDoc.getElementsByTagNameNS("*", "item")
                for (i in 0 until itemNodes.length) {
                    val el = itemNodes.item(i) as? Element ?: continue
                    val id = el.getAttribute("id").trim()
                    val href = el.getAttribute("href").trim()
                    val mediaType = el.getAttribute("media-type").trim()
                    val properties = el.getAttribute("properties").trim()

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
                    val propsTokens = properties.split(WHITESPACE_REGEX)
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

                // 4. Validate spine itemrefs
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
                            if (idref.isBlank() || !manifestIds.containsKey(idref)) {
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
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                isXIncludeAware = false
                isExpandEntityReferences = false
                runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
            }
            val builder = factory.newDocumentBuilder()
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

    private val WHITESPACE_REGEX = Regex("\\s+")
}
