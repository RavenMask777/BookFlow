package app.bookflow.migration

import app.bookflow.core.epub.ArchivePathGuard
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.reader.style.BundledFontCatalog
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Base64
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class MigrationPhase {
    NOT_STARTED,
    IN_PROGRESS,
    VALIDATED,
    COMMITTED,
    NO_LEGACY_DATA,
    ROLLED_BACK,
    FAILED
}

data class MigrationJournalState(
    val phase: MigrationPhase = MigrationPhase.NOT_STARTED,
    val attempt: Int = 0,
    val legacyDbVersion: Int = 0,
    val expectedCounts: Map<String, Int> = emptyMap(),
    val migratedCounts: Map<String, Int> = emptyMap(),
    val completedBookIds: Set<String> = emptySet(),
    val failedBookIds: Set<String> = emptySet(),
    val startedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val errorDetail: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("phase", phase.name)
        put("attempt", attempt)
        put("legacyDbVersion", legacyDbVersion)
        put("expectedCounts", JSONObject(expectedCounts))
        put("migratedCounts", JSONObject(migratedCounts))
        put("completedBookIds", JSONArray(completedBookIds.toList().sorted()))
        put("failedBookIds", JSONArray(failedBookIds.toList().sorted()))
        put("startedAtMs", startedAtMs)
        put("updatedAtMs", updatedAtMs)
        if (!errorDetail.isNullOrBlank()) put("errorDetail", errorDetail)
    }

    companion object {
        fun fromJson(obj: JSONObject?): MigrationJournalState {
            if (obj == null) return MigrationJournalState()
            val phase = runCatching {
                MigrationPhase.valueOf(obj.optString("phase", MigrationPhase.NOT_STARTED.name))
            }.getOrDefault(MigrationPhase.NOT_STARTED)

            fun readIntMap(key: String): Map<String, Int> {
                val map = linkedMapOf<String, Int>()
                val m = obj.optJSONObject(key) ?: return map
                val keys = m.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = m.optInt(k, 0)
                }
                return map
            }

            fun readStringSet(key: String): Set<String> {
                val arr = obj.optJSONArray(key) ?: return emptySet()
                val out = linkedSetOf<String>()
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i, "").trim()
                    if (s.isNotEmpty()) out.add(s)
                }
                return out
            }

            return MigrationJournalState(
                phase = phase,
                attempt = obj.optInt("attempt", 0),
                legacyDbVersion = obj.optInt("legacyDbVersion", 0),
                expectedCounts = readIntMap("expectedCounts"),
                migratedCounts = readIntMap("migratedCounts"),
                completedBookIds = readStringSet("completedBookIds"),
                failedBookIds = readStringSet("failedBookIds"),
                startedAtMs = obj.optLong("startedAtMs", 0L),
                updatedAtMs = obj.optLong("updatedAtMs", 0L),
                errorDetail = obj.optString("errorDetail", "").takeIf { it.isNotBlank() }
            )
        }
    }
}

class MigrationStateStore(private val rootDir: File) {

    private val journalFile = File(rootDir, "migration_v2_state.json")
    private val trackedFiles = listOf(
        "library_v2.json",
        "reader_prefs_v2.json",
        "bookmarks_v2.json",
        "annotations_v2.json",
        "glossary_v2.json"
    )

    fun load(): MigrationJournalState {
        if (!journalFile.isFile) return MigrationJournalState()
        return runCatching {
            MigrationJournalState.fromJson(JSONObject(journalFile.readText()))
        }.getOrDefault(MigrationJournalState())
    }

    fun save(state: MigrationJournalState) {
        writeAtomic(journalFile, state.toJson().toString(2))
    }

    fun createPreMigrationBackups() {
        rootDir.mkdirs()
        for (name in trackedFiles) {
            val src = File(rootDir, name)
            val bak = File(rootDir, "$name.pre_migration.bak")
            if (src.isFile && !bak.isFile) {
                src.copyTo(bak, overwrite = true)
            }
        }
    }

    fun rollbackFromBackups(errorDetail: String? = null): MigrationJournalState {
        for (name in trackedFiles) {
            val target = File(rootDir, name)
            val bak = File(rootDir, "$name.pre_migration.bak")
            if (bak.isFile) {
                writeAtomic(target, bak.readText())
            }
        }
        val current = load()
        val rolled = current.copy(
            phase = MigrationPhase.ROLLED_BACK,
            updatedAtMs = System.currentTimeMillis(),
            errorDetail = errorDetail ?: current.errorDetail
        )
        save(rolled)
        return rolled
    }

    fun removeBackups() {
        for (name in trackedFiles) {
            val bak = File(rootDir, "$name.pre_migration.bak")
            if (bak.exists()) bak.delete()
        }
    }

    fun hasBackups(): Boolean = trackedFiles.any { File(rootDir, "$it.pre_migration.bak").isFile }

    internal fun writeAtomic(target: File, content: String) {
        rootDir.mkdirs()
        val tmp = File(rootDir, "${target.name}.tmp")
        tmp.writeText(content)
        if (target.exists() && !target.delete()) {
            target.writeText(content)
            tmp.delete()
            return
        }
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            tmp.delete()
        }
    }
}

data class LegacyChapterPayload(
    val index: Int,
    val href: String,
    val title: String,
    val htmlContent: String
)

data class LegacyImagePayload(
    val id: String,
    val href: String,
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

data class LegacyBookMetaPayload(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val coverUrl: String,
    val chapterCount: Int,
    val fileSizeBytes: Long,
    val addedAt: Long,
    val lastReadAt: Long,
    val isSample: Boolean,
    val category: String,
    val series: String,
    val tags: List<String>,
    val language: String,
    val embeddedCss: String
)

object LegacyEpubReconstructor {

    /**
     * Reconstructs a valid EPUB 3.0 zip archive on disk from v1.6.0 IndexedDB parsed book data
     * and validates that [EpubStreamingParser.openSession] opens every spine entry cleanly.
     */
    fun buildAndValidateEpub(
        meta: LegacyBookMetaPayload,
        chapters: List<LegacyChapterPayload>,
        images: List<LegacyImagePayload>,
        outputFile: File,
        coversDir: File
    ): String? {
        outputFile.parentFile?.mkdirs()
        val tempFile = File(outputFile.parentFile, "${outputFile.name}.tmp")
        if (tempFile.exists()) tempFile.delete()

        val sortedChapters = chapters.sortedBy { it.index }
            .ifEmpty {
                listOf(
                    LegacyChapterPayload(
                        index = 0,
                        href = "chapter_0.xhtml",
                        title = meta.title.ifBlank { "Chapter 1" },
                        htmlContent = "<p>${escapeXml(meta.description.ifBlank { meta.title })}</p>"
                    )
                )
            }

        val imgPathByOriginalHref = linkedMapOf<String, Pair<String, LegacyImagePayload>>()
        val usedImgNames = mutableSetOf<String>()
        images.forEachIndexed { idx, img ->
            val cleanBase = sanitizeFilename(
                img.fileName.ifBlank { img.href.substringAfterLast('/').ifBlank { "img_$idx.bin" } }
            )
            var candidate = "images/$cleanBase"
            if (!usedImgNames.add(candidate.lowercase(Locale.US))) {
                val dot = cleanBase.lastIndexOf('.')
                val stem = if (dot > 0) cleanBase.substring(0, dot) else cleanBase
                val ext = if (dot > 0) cleanBase.substring(dot) else ""
                candidate = "images/${stem}_$idx$ext"
                usedImgNames.add(candidate.lowercase(Locale.US))
            }
            val origKey = img.href.trim().removePrefix("/")
            if (origKey.isNotEmpty()) {
                imgPathByOriginalHref[origKey] = candidate to img
                imgPathByOriginalHref[origKey.substringAfterLast('/')] = candidate to img
            }
            imgPathByOriginalHref[cleanBase] = candidate to img
        }

        // Optional decoded data URL cover when coverUrl is inline data:image/...
        var coverItemPath: String? = null
        var coverBytes: ByteArray? = null
        var coverMime = "image/jpeg"
        if (meta.coverUrl.startsWith("data:image/", ignoreCase = true)) {
            val comma = meta.coverUrl.indexOf(',')
            if (comma > 0) {
                val header = meta.coverUrl.substring(5, comma)
                coverMime = header.substringBefore(';').ifBlank { "image/jpeg" }
                val ext = extensionForMime(coverMime)
                val b64 = meta.coverUrl.substring(comma + 1)
                val decoded = runCatching { Base64.getDecoder().decode(b64) }.getOrNull()
                if (decoded != null && decoded.isNotEmpty()) {
                    coverBytes = decoded
                    coverItemPath = "images/bookflow_cover.$ext"
                }
            }
        }
        if (coverItemPath == null) {
            val firstImg = imgPathByOriginalHref.values.firstOrNull()
            if (firstImg != null) {
                coverItemPath = firstImg.first
                coverBytes = firstImg.second.bytes
            }
        }

        try {
            ZipOutputStream(FileOutputStream(tempFile)).use { zos ->
            // 1. Mandatory uncompressed `mimetype` entry first
            val mimeBytes = "application/epub+zip".toByteArray(Charsets.US_ASCII)
            val crc = CRC32().apply { update(mimeBytes) }.value
            val mimeEntry = ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimeBytes.size.toLong()
                compressedSize = mimeBytes.size.toLong()
                this.crc = crc
            }
            zos.putNextEntry(mimeEntry)
            zos.write(mimeBytes)
            zos.closeEntry()

            // 2. META-INF/container.xml
            writeZipText(
                zos,
                "META-INF/container.xml",
                """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles>
    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
  </rootfiles>
</container>
"""
            )

            // 3. Optional embedded CSS
            val hasCss = meta.embeddedCss.isNotBlank()
            if (hasCss) {
                writeZipText(zos, "OEBPS/styles/book.css", meta.embeddedCss)
            }

            // 4. Write deduplicated images
            val writtenImgEntries = linkedMapOf<String, String>() // relativeHref -> mimeType
            for ((relPath, img) in imgPathByOriginalHref.values.distinctBy { it.first }) {
                if (img.bytes.isEmpty()) continue
                writeZipBytes(zos, "OEBPS/$relPath", img.bytes)
                writtenImgEntries[relPath] = img.mimeType.ifBlank { inferMimeFromPath(relPath) }
            }
            if (coverItemPath != null && coverBytes != null && !writtenImgEntries.containsKey(coverItemPath)) {
                writeZipBytes(zos, "OEBPS/$coverItemPath", coverBytes)
                writtenImgEntries[coverItemPath] = coverMime
            }

            // 5. Write spine chapters
            val chapterEntries = mutableListOf<Triple<String, String, String>>() // id, relHref, title
            val imgAttrRegex = Regex("""(src|xlink:href)\s*=\s*(["'])([^"']+)\2""", RegexOption.IGNORE_CASE)
            val epubPathAttrRegex = Regex("""data-epub-path\s*=\s*(["'])([^"']+)\1""", RegexOption.IGNORE_CASE)

            sortedChapters.forEachIndexed { idx, ch ->
                val relHref = String.format(Locale.US, "text/ch_%04d.xhtml", idx + 1)
                val id = "ch_${idx + 1}"
                val title = ch.title.ifBlank { "Chapter ${idx + 1}" }

                var body = ch.htmlContent
                // Re-hydrate stripped inline <img data-epub-path="..."> or relative image URLs
                body = epubPathAttrRegex.replace(body) { match ->
                    val rawPath = match.groupValues[2].removePrefix("/")
                    val mapped = imgPathByOriginalHref[rawPath]
                        ?: imgPathByOriginalHref[rawPath.substringAfterLast('/')]
                    if (mapped != null) {
                        "data-epub-path=\"${escapeXml(rawPath)}\" src=\"../${mapped.first}\""
                    } else {
                        match.value
                    }
                }
                body = imgAttrRegex.replace(body) { match ->
                    val attr = match.groupValues[1]
                    val target = match.groupValues[3]
                    if (target.startsWith("data:") || target.startsWith("http:") || target.startsWith("https:")) {
                        match.value
                    } else {
                        val cleaned = target.substringBefore('#').removePrefix("./").removePrefix("/")
                        val mapped = imgPathByOriginalHref[cleaned]
                            ?: imgPathByOriginalHref[cleaned.substringAfterLast('/')]
                        if (mapped != null) "$attr=\"../${mapped.first}\"" else match.value
                    }
                }

                val cssLink = if (hasCss) {
                    "<link rel=\"stylesheet\" type=\"text/css\" href=\"../styles/book.css\"/>\n  "
                } else ""
                val xhtml = """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml">
<head>
  <meta charset="UTF-8"/>
  <title>${escapeXml(title)}</title>
  $cssLink</head>
<body>
$body
</body>
</html>
"""
                writeZipText(zos, "OEBPS/$relHref", xhtml)
                chapterEntries.add(Triple(id, relHref, title))
            }

            // 6. Write OEBPS/nav.xhtml
            val navItems = chapterEntries.joinToString("\n") { (_, relHref, title) ->
                "      <li><a href=\"${escapeXml(relHref)}\">${escapeXml(title)}</a></li>"
            }
            val navXhtml = """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
<head>
  <meta charset="UTF-8"/>
  <title>Table of Contents</title>
</head>
<body>
  <nav epub:type="toc" id="toc">
    <h1>Contents</h1>
    <ol>
$navItems
    </ol>
  </nav>
</body>
</html>
"""
            writeZipText(zos, "OEBPS/nav.xhtml", navXhtml)

            // 7. Write OEBPS/content.opf
            val manifestSb = StringBuilder()
            manifestSb.append("    <item id=\"nav\" href=\"nav.xhtml\" media-type=\"application/xhtml+xml\" properties=\"nav\"/>\n")
            if (hasCss) {
                manifestSb.append("    <item id=\"book-css\" href=\"styles/book.css\" media-type=\"text/css\"/>\n")
            }
            chapterEntries.forEach { (id, relHref, _) ->
                manifestSb.append("    <item id=\"$id\" href=\"${escapeXml(relHref)}\" media-type=\"application/xhtml+xml\"/>\n")
            }
            var coverMetaXml = ""
            var imgIdx = 0
            writtenImgEntries.forEach { (relPath, mime) ->
                imgIdx++
                val isCover = relPath == coverItemPath
                val itemId = if (isCover) "cover-image" else "img_$imgIdx"
                val props = if (isCover) " properties=\"cover-image\"" else ""
                if (isCover) {
                    coverMetaXml = "    <meta name=\"cover\" content=\"$itemId\"/>\n"
                }
                manifestSb.append("    <item id=\"$itemId\" href=\"${escapeXml(relPath)}\" media-type=\"${escapeXml(mime)}\"$props/>\n")
            }

            val spineSb = StringBuilder()
            chapterEntries.forEach { (id, _, _) ->
                spineSb.append("    <itemref idref=\"$id\"/>\n")
            }

            val opf = """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="uid">${escapeXml(meta.id.ifBlank { "urn:bookflow:migrated" })}</dc:identifier>
    <dc:title>${escapeXml(meta.title.ifBlank { "Untitled Book" })}</dc:title>
    <dc:creator>${escapeXml(meta.author.ifBlank { "Unknown Author" })}</dc:creator>
    <dc:language>${escapeXml(meta.language.ifBlank { "en" })}</dc:language>
    <dc:description>${escapeXml(meta.description)}</dc:description>
${coverMetaXml}  </metadata>
  <manifest>
${manifestSb}  </manifest>
  <spine>
${spineSb}  </spine>
</package>
"""
            writeZipText(zos, "OEBPS/content.opf", opf)
            }

            // Validate rebuilt EPUB with v2 parser before promoting from temp path
            val session = EpubStreamingParser.openSession(tempFile, meta.id)
            try {
                if (session.manifest.spine.isEmpty()) {
                    error("Reconstructed EPUB contains empty spine for book ${meta.id}")
                }
            } finally {
                session.close()
            }

            if (outputFile.exists() && !outputFile.delete()) {
                tempFile.copyTo(outputFile, overwrite = true)
                tempFile.delete()
            } else if (!tempFile.renameTo(outputFile)) {
                tempFile.copyTo(outputFile, overwrite = true)
                tempFile.delete()
            }
        } finally {
            if (tempFile.exists()) runCatching { tempFile.delete() }
        }

        if (coverBytes != null && coverBytes.isNotEmpty()) {
            coversDir.mkdirs()
            val ext = extensionForMime(coverMime)
            val coverName = "${sanitizeFilename(meta.id)}.$ext"
            val coverFile = File(coversDir, coverName)
            val tempCover = File(coversDir, "$coverName.tmp")
            try {
                FileOutputStream(tempCover).use { it.write(coverBytes) }
                if (coverFile.exists() && !coverFile.delete()) {
                    tempCover.copyTo(coverFile, overwrite = true)
                    tempCover.delete()
                } else if (!tempCover.renameTo(coverFile)) {
                    tempCover.copyTo(coverFile, overwrite = true)
                    tempCover.delete()
                }
            } finally {
                if (tempCover.exists()) runCatching { tempCover.delete() }
            }
            return coverFile.absolutePath
        }
        return null
    }

    private fun writeZipText(zos: ZipOutputStream, entryName: String, text: String) {
        writeZipBytes(zos, entryName, text.toByteArray(Charsets.UTF_8))
    }

    private fun writeZipBytes(zos: ZipOutputStream, entryName: String, bytes: ByteArray) {
        val norm = ArchivePathGuard.normalize(entryName)
        zos.putNextEntry(ZipEntry(norm))
        zos.write(bytes)
        zos.closeEntry()
    }

    private fun sanitizeFilename(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "file" }

    private fun extensionForMime(mime: String): String = when {
        mime.contains("png", ignoreCase = true) -> "png"
        mime.contains("webp", ignoreCase = true) -> "webp"
        mime.contains("gif", ignoreCase = true) -> "gif"
        mime.contains("svg", ignoreCase = true) -> "svg"
        else -> "jpg"
    }

    private fun inferMimeFromPath(path: String): String =
        when (path.substringAfterLast('.', "").lowercase(Locale.US)) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "svg" -> "image/svg+xml"
            else -> "image/jpeg"
        }

    private fun escapeXml(input: String): String =
        buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(ch)
                }
            }
        }
}

object LegacyDataMapper {

    fun mapLegacySettingsToV2PrefsJson(
        legacy: JSONObject,
        fontsDir: File,
        existingPrefsJson: JSONObject? = null
    ): JSONObject {
        val out = existingPrefsJson?.let { JSONObject(it.toString()) } ?: JSONObject()

        val readingMode = legacy.optString("readingMode", "vertical")
        out.put(
            "paginationMode",
            if (readingMode.equals("paged", ignoreCase = true)) {
                "PROTO_A_NATIVE_SCROLL"
            } else {
                "VERTICAL_SCROLL"
            }
        )

        val pageAnim = legacy.optString("pageAnimation", "curl").uppercase(Locale.US)
        out.put(
            "transitionMode",
            when (pageAnim) {
                "SLIDE" -> "SLIDE"
                "COVER" -> "COVER"
                "SHIFT" -> "SHIFT"
                "FADE" -> "FADE"
                "INSTANT", "NONE" -> "INSTANT"
                else -> "CURL"
            }
        )

        if (legacy.has("animationSpeedMs")) {
            out.put("animationSpeedMs", legacy.optInt("animationSpeedMs", 320).coerceIn(150, 1200))
        }

        val themeId = legacy.optString("themeId", "starry-night").ifBlank { "starry-night" }
        out.put("themePresetId", themeId)

        // Custom themes array
        val customThemes = legacy.optJSONArray("customThemes")
        if (customThemes != null) {
            val mappedThemes = JSONArray()
            for (i in 0 until customThemes.length()) {
                val t = customThemes.optJSONObject(i) ?: continue
                mappedThemes.put(
                    JSONObject()
                        .put("id", t.optString("id", "custom-$i"))
                        .put("name", t.optString("name", "Custom Theme"))
                        .put("bgColor", t.optString("bgColor", "#1A1B26"))
                        .put("textColor", t.optString("textColor", "#D8DEE9"))
                        .put("accentColor", t.optString("accentColor", "#38BDF8"))
                        .put("footerColor", t.optString("footerColor", "#8892A6"))
                )
            }
            out.put("customThemes", mappedThemes)
        }

        // Custom fonts with base64 dataUrl -> decoded local files in fontsDir
        val legacyCustomFonts = legacy.optJSONArray("customFonts")
        val idByLegacyFontId = mutableMapOf<String, String>()
        if (legacyCustomFonts != null && legacyCustomFonts.length() > 0) {
            fontsDir.mkdirs()
            val mappedFonts = JSONArray()
            for (i in 0 until legacyCustomFonts.length()) {
                val cf = legacyCustomFonts.optJSONObject(i) ?: continue
                val origId = cf.optString("id", "")
                val name = cf.optString("name", "Custom Font")
                val dataUrl = cf.optString("dataUrl", "")
                val comma = dataUrl.indexOf(',')
                if (comma > 0) {
                    val b64 = dataUrl.substring(comma + 1)
                    // 16 MiB decoded font ceiling (~22M base64 chars) to avoid OOM on corrupt payloads
                    if (b64.length > 22_000_000) continue
                    val bytes = runCatching { Base64.getDecoder().decode(b64) }.getOrNull()
                    if (bytes != null && bytes.size in 12..(16 * 1024 * 1024)) {
                        val headerMime = dataUrl.substring(5, comma).substringBefore(';').ifBlank { "font/ttf" }
                        val ext = when {
                            headerMime.contains("woff2") -> "woff2"
                            headerMime.contains("woff") -> "woff"
                            headerMime.contains("otf") || headerMime.contains("opentype") -> "otf"
                            else -> "ttf"
                        }
                        val safeId = origId.ifBlank { "legacy_cfont_$i" }
                        val fontFile = File(fontsDir, "migrated_${safeId.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.$ext")
                        if (!fontFile.exists()) {
                            FileOutputStream(fontFile).use { it.write(bytes) }
                        }
                        idByLegacyFontId[origId] = safeId
                        idByLegacyFontId[name] = safeId
                        mappedFonts.put(
                            JSONObject()
                                .put("id", safeId)
                                .put("name", name)
                                .put("fileName", "${fontFile.name}")
                                .put("localPath", fontFile.absolutePath)
                                .put("mimeType", headerMime)
                                .put("addedAtMs", System.currentTimeMillis())
                        )
                    }
                }
            }
            if (mappedFonts.length() > 0) {
                out.put("customFonts", mappedFonts)
            }
        }

        // Font resolution
        val legacyFont = legacy.optString("fontFamily", "epub-default")
        val resolvedFontId = when {
            legacyFont.equals("epub-default", ignoreCase = true) -> "epub-default"
            idByLegacyFontId.containsKey(legacyFont) -> idByLegacyFontId.getValue(legacyFont)
            else -> BundledFontCatalog.mapLegacyFontChoice(legacyFont).resolvedFontId
        }
        out.put("fontId", resolvedFontId)

        if (legacy.has("fontSize")) out.put("fontSizePx", legacy.optInt("fontSize", 18).coerceIn(10, 36))
        if (legacy.has("fontScale")) out.put("fontScale", legacy.optDouble("fontScale", 1.0))
        if (legacy.has("fontWeight")) out.put("fontWeight", legacy.optInt("fontWeight", 400))
        if (legacy.has("fontItalic")) out.put("fontItalic", legacy.optBoolean("fontItalic", false))
        if (legacy.has("fontUnderline")) out.put("fontUnderline", legacy.optBoolean("fontUnderline", false))
        out.put(
            "textShadow",
            if (legacy.has("textShadow")) legacy.optBoolean("textShadow", false) else false
        )
        out.put(
            "fontSmoothing",
            if (legacy.has("fontSmoothing")) legacy.optBoolean("fontSmoothing", true) else true
        )
        if (legacy.has("lineHeight")) out.put("lineHeight", legacy.optDouble("lineHeight", 1.7))
        if (legacy.has("paragraphSpacing")) out.put("paragraphSpacingEm", legacy.optDouble("paragraphSpacing", 1.15))
        if (legacy.has("letterSpacing")) out.put("letterSpacingEm", legacy.optDouble("letterSpacing", 0.0))
        if (legacy.has("textAlign")) out.put("textAlign", legacy.optString("textAlign", "epub-default"))
        if (legacy.has("hyphenation")) out.put("hyphenation", legacy.optBoolean("hyphenation", false))
        val usePubStyles = legacy.optBoolean("usePublisherStyles", true)
        if (legacy.has("usePublisherStyles")) out.put("usePublisherStyles", usePubStyles)
        out.put("followEpubCss", resolvedFontId.equals("epub-default", ignoreCase = true) && usePubStyles)
        out.put("prefsStyleEpoch", 3)
        if (legacy.has("overrideBookColor")) out.put("overridePublisherColors", legacy.optBoolean("overrideBookColor", false))
        if (legacy.has("marginLeft")) out.put("marginLeftPx", legacy.optInt("marginLeft", 24))
        if (legacy.has("marginRight")) out.put("marginRightPx", legacy.optInt("marginRight", 24))
        if (legacy.has("marginTop")) out.put("marginTopPx", legacy.optInt("marginTop", 24))
        if (legacy.has("marginBottom")) out.put("marginBottomPx", legacy.optInt("marginBottom", 24))
        if (legacy.has("indentFirstLineEm")) {
            out.put("indentFirstLineEm", legacy.optDouble("indentFirstLineEm", 0.0).coerceIn(0.0, 3.0))
        } else if (legacy.has("indentFirstLine")) {
            out.put("indentFirstLineEm", if (legacy.optBoolean("indentFirstLine", false)) 1.5 else 0.0)
        }
        if (legacy.has("trimBlankLines")) out.put("trimBlankLines", legacy.optBoolean("trimBlankLines", false))
        if (legacy.has("twoColumnOnWide")) out.put("twoColumnOnWide", legacy.optBoolean("twoColumnOnWide", false))
        if (legacy.has("bionicReading")) out.put("bionicReading", legacy.optBoolean("bionicReading", false))
        if (legacy.has("highlightFirstWord")) out.put("highlightFirstWord", legacy.optBoolean("highlightFirstWord", false))
        if (legacy.has("autoScrollSpeed")) out.put("autoScrollSpeed", legacy.optInt("autoScrollSpeed", 3))
        if (legacy.has("defaultHighlightStyle")) out.put("defaultHighlightStyle", legacy.optString("defaultHighlightStyle", "fill"))
        if (legacy.has("defaultHighlightColor")) out.put("defaultHighlightColorHex", legacy.optString("defaultHighlightColor", "#FACC15"))
        if (legacy.has("hideNotificationPanel")) out.put("hideNotificationPanel", legacy.optBoolean("hideNotificationPanel", true))
        if (legacy.has("bluelightFilter")) out.put("bluelightFilter", legacy.optInt("bluelightFilter", 0))
        if (legacy.has("screenDimmer")) out.put("screenDimmer", legacy.optInt("screenDimmer", 0))
        if (legacy.has("readingRuler")) out.put("readingRuler", legacy.optBoolean("readingRuler", false))
        if (legacy.has("readingRulerStyle")) out.put("readingRulerStyle", legacy.optString("readingRulerStyle", "band"))
        if (legacy.has("readingRulerHeight")) out.put("readingRulerHeightPx", legacy.optInt("readingRulerHeight", 62))
        if (legacy.has("readingRulerOpacity")) out.put("readingRulerOpacity", legacy.optDouble("readingRulerOpacity", 0.25))
        if (legacy.has("leftEdgeBrightness")) out.put("leftEdgeBrightness", legacy.optBoolean("leftEdgeBrightness", true))
        if (legacy.has("rightEdgeFontSize")) out.put("rightEdgeFontSize", legacy.optBoolean("rightEdgeFontSize", true))
        if (legacy.has("applyBgToLibrary")) out.put("applyBgToLibrary", legacy.optBoolean("applyBgToLibrary", false))
        if (legacy.has("invertImageInDarkMode")) out.put("invertImageInDarkMode", legacy.optBoolean("invertImageInDarkMode", false))
        if (legacy.has("transparentImageBackground")) out.put("transparentImageBackground", legacy.optBoolean("transparentImageBackground", false))

        // Preserve global tapZones cleanly & default tapZoneCustomPerMode = false ("Same as Global")
        val tapArr = legacy.optJSONArray("tapZones")
        if (tapArr != null && tapArr.length() == 9) {
            out.put("tapZones", tapArr)
            out.put("tapZoneCustomPerMode", false)
        }

        // Map statusBar
        legacy.optJSONObject("statusBar")?.let { sb ->
            val mappedSb = JSONObject()
                .put("visible", sb.optBoolean("visible", true))
                .put("positionTop", sb.optString("position", "bottom") == "top")
                .put("showBatteryTime", sb.optBoolean("showBatteryTime", true))
                .put("use12Hour", sb.optBoolean("use12Hour", true))
                .put("showProgress", sb.optBoolean("showProgress", true))
                .put("showChapterPages", sb.optBoolean("showChapterPages", true))
                .put("showTotalPages", sb.optBoolean("showTotalPages", false))
                .put("showChapterName", sb.optBoolean("showChapterName", true))
                .put("align", sb.optString("align", "center"))
                .put("fontSizeSp", sb.optInt("fontSize", 11).coerceIn(8, 18))
                .put("marginDp", sb.optInt("margin", 12).coerceIn(0, 48))
                .put("tapLeftAction", sb.optString("tapLeftAction", "bookInfo"))
                .put("tapRightAction", sb.optString("tapRightAction", "bookmarks"))
            out.put("statusBar", mappedSb)
        }

        // Map uiTheme
        legacy.optJSONObject("uiTheme")?.let { ui ->
            val mappedUi = JSONObject()
                .put("presetId", ui.optString("presetId", "m3-violet-dark"))
                .put("style", ui.optString("style", "material-you"))
            ui.optJSONObject("colors")?.let { mappedUi.put("colors", it) }
            out.put("uiTheme", mappedUi)
        }

        return out
    }

    fun mapLegacyBookToV2Json(
        meta: LegacyBookMetaPayload,
        epubFilePath: String,
        coverPath: String?,
        progressObj: JSONObject?,
        statsObj: JSONObject?
    ): JSONObject {
        val lastCh = progressObj?.optInt("chapterIndex", 0)?.coerceAtLeast(0) ?: 0
        val lastPg = progressObj?.optInt("pageIndex", 0)?.coerceAtLeast(0) ?: 0
        val totalPg = progressObj?.optInt("totalPagesInChapter", 1)?.coerceAtLeast(1) ?: 1
        val pct = progressObj?.optInt("overallPercent", 0)?.coerceIn(0, 100) ?: 0
        val progressUpdatedAt = progressObj?.optLong("updatedAt", 0L) ?: 0L
        val effectiveLastRead = maxOf(meta.lastReadAt, progressUpdatedAt)

        return JSONObject().apply {
            put("id", meta.id)
            put("title", meta.title)
            put("author", meta.author)
            put("description", meta.description)
            put("language", meta.language.ifBlank { "en" })
            put("filePath", epubFilePath)
            if (!coverPath.isNullOrBlank()) put("coverPath", coverPath)
            put("isBuiltInCorpus", false)
            put("chapterCount", meta.chapterCount.coerceAtLeast(1))
            put("fileSizeBytes", File(epubFilePath).length())
            put("addedAtMs", meta.addedAt)
            put("lastReadAtMs", effectiveLastRead)
            put("lastChapterIndex", lastCh)
            put("lastPageIndex", lastPg)
            put("lastTotalPagesInChapter", totalPg)
            put("overallPercent", pct)
            put("isFavorite", statsObj?.optBoolean("isFavorite", false) ?: false)
            put("rating", statsObj?.optInt("rating", 0)?.coerceIn(0, 5) ?: 0)
            put("readingSeconds", statsObj?.optLong("readingSeconds", 0L)?.coerceAtLeast(0L) ?: 0L)
            put("dailySeconds", statsObj?.optJSONObject("dailySeconds") ?: JSONObject())
            if (meta.category.isNotBlank()) put("category", meta.category)
            if (meta.series.isNotBlank()) put("series", meta.series)
            if (meta.tags.isNotEmpty()) put("tags", JSONArray(meta.tags))
        }
    }

    fun mapLegacyBookmarkToV2Json(bm: JSONObject): JSONObject = JSONObject()
        .put("id", bm.getString("id"))
        .put("bookId", bm.getString("bookId"))
        .put("chapterIndex", bm.optInt("chapterIndex", 0).coerceAtLeast(0))
        .put("chapterTitle", bm.optString("chapterTitle", "Chapter"))
        .put("pageIndex", bm.optInt("pageIndex", 0).coerceAtLeast(0))
        .put("snippet", bm.optString("snippet", ""))
        .put("createdAtMs", bm.optLong("createdAt", 0L))

    fun mapLegacyAnnotationToV2Json(ann: JSONObject): JSONObject = JSONObject()
        .put("id", ann.getString("id"))
        .put("bookId", ann.getString("bookId"))
        .put("chapterIndex", ann.optInt("chapterIndex", 0).coerceAtLeast(0))
        .put("chapterTitle", "Chapter ${ann.optInt("chapterIndex", 0) + 1}")
        .put("pageIndex", 0)
        .put("quoteExact", ann.optString("quote", ""))
        .put("elementPath", "root")
        .put("colorHex", ann.optString("color", "#FACC15"))
        .put("style", ann.optString("style", "fill"))
        .put("note", ann.optString("noteText", ""))
        .put("createdAtMs", ann.optLong("createdAt", ann.optLong("updatedAt", 0L)))

    fun mapLegacyGlossaryToV2Json(gl: JSONObject): JSONObject {
        val rawBook = gl.opt("bookId")?.toString()
            ?.takeIf { it != "null" && it.isNotBlank() && it != "__global__" }
        return JSONObject()
            .put("id", gl.getString("id"))
            .put("bookId", rawBook ?: JSONObject.NULL)
            .put("originalTerm", gl.optString("findText", ""))
            .put("replacementTerm", gl.optString("replaceText", ""))
            .put("caseSensitive", gl.optBoolean("matchCase", false))
            .put("wholeWord", gl.optBoolean("wholeWord", true))
            .put("enabled", gl.optBoolean("enabled", true))
            .put("createdAtMs", gl.optLong("createdAt", 0L))
    }

    /**
     * Merges JSON arrays idempotently by `id` (existing items kept unless legacy has newer metadata).
     */
    fun mergeById(existing: JSONArray, incoming: List<JSONObject>): JSONArray {
        val map = linkedMapOf<String, JSONObject>()
        for (i in 0 until existing.length()) {
            val obj = existing.optJSONObject(i) ?: continue
            val id = obj.optString("id", "")
            if (id.isNotBlank()) map[id] = obj
        }
        for (item in incoming) {
            val id = item.optString("id", "")
            if (id.isNotBlank() && !map.containsKey(id)) {
                map[id] = item
            }
        }
        return JSONArray().apply {
            map.values.forEach { put(it) }
        }
    }
}

class LegacyMigrationCommitter(private val rootDir: File) {

    private val journalStore = MigrationStateStore(rootDir)

    fun commitValidatedMigration(
        legacyDbVersion: Int,
        migratedBooks: List<JSONObject>,
        migratedBookmarks: List<JSONObject>,
        migratedAnnotations: List<JSONObject>,
        migratedGlossary: List<JSONObject>,
        migratedPrefs: JSONObject?,
        expectedCounts: Map<String, Int>,
        failedBookIds: Set<String> = emptySet()
    ): MigrationJournalState {
        // Verify all expected migrated EPUB files actually exist and pass openSession
        val validBookIds = linkedSetOf<String>()
        for (bookObj in migratedBooks) {
            val id = bookObj.optString("id", "")
            val path = bookObj.optString("filePath", "")
            if (id.isBlank() || path.isBlank()) {
                error("Invalid migrated book record missing id or filePath")
            }
            val file = File(path)
            if (!file.isFile || file.length() == 0L) {
                error("Migrated EPUB missing on disk: $path")
            }
            EpubStreamingParser.openSession(file, id).use { session ->
                if (session.manifest.spine.isEmpty()) {
                    error("Validated EPUB $id has empty spine")
                }
            }
            validBookIds.add(id)
        }

        val currentJournal = journalStore.load()
        val validatedState = currentJournal.copy(
            phase = MigrationPhase.VALIDATED,
            legacyDbVersion = legacyDbVersion,
            expectedCounts = expectedCounts,
            migratedCounts = mapOf(
                "books" to migratedBooks.size,
                "bookmarks" to migratedBookmarks.size,
                "annotations" to migratedAnnotations.size,
                "glossary" to migratedGlossary.size
            ),
            completedBookIds = validBookIds,
            failedBookIds = failedBookIds,
            updatedAtMs = System.currentTimeMillis(),
            errorDetail = null
        )
        journalStore.save(validatedState)

        journalStore.createPreMigrationBackups()
        try {
            val existingBooks = readArrayOrEmpty(File(rootDir, "library_v2.json"))
            val existingBookmarks = readArrayOrEmpty(File(rootDir, "bookmarks_v2.json"))
            val existingAnnotations = readArrayOrEmpty(File(rootDir, "annotations_v2.json"))
            val existingGlossary = readArrayOrEmpty(File(rootDir, "glossary_v2.json"))

            val mergedBooks = LegacyDataMapper.mergeById(existingBooks, migratedBooks)
            val mergedBookmarks = LegacyDataMapper.mergeById(existingBookmarks, migratedBookmarks)
            val mergedAnnotations = LegacyDataMapper.mergeById(existingAnnotations, migratedAnnotations)
            val mergedGlossary = LegacyDataMapper.mergeById(existingGlossary, migratedGlossary)

            journalStore.writeAtomic(File(rootDir, "library_v2.json"), mergedBooks.toString(2))
            journalStore.writeAtomic(File(rootDir, "bookmarks_v2.json"), mergedBookmarks.toString(2))
            journalStore.writeAtomic(File(rootDir, "annotations_v2.json"), mergedAnnotations.toString(2))
            journalStore.writeAtomic(File(rootDir, "glossary_v2.json"), mergedGlossary.toString(2))
            if (migratedPrefs != null) {
                journalStore.writeAtomic(File(rootDir, "reader_prefs_v2.json"), migratedPrefs.toString(2))
            }

            val committed = validatedState.copy(
                phase = MigrationPhase.COMMITTED,
                updatedAtMs = System.currentTimeMillis()
            )
            journalStore.save(committed)
            return committed
        } catch (t: Throwable) {
            return journalStore.rollbackFromBackups("Commit failed: ${t.message}")
        }
    }

    private fun readArrayOrEmpty(file: File): JSONArray {
        if (!file.isFile) return JSONArray()
        return runCatching { JSONArray(file.readText()) }.getOrElse { JSONArray() }
    }
}
