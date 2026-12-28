package app.bookflow.core.epub

import app.bookflow.core.model.BookManifest
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile
import kotlin.math.abs
import kotlin.math.min

/**
 * Per-chapter diff summary shown inside the pre-export change receipt.
 */
data class ChapterChangeEntry(
    val archivePath: String,
    val title: String,
    val spineIndex: Int?,
    val termReplacements: Int,
    val paragraphRewrites: Int
)

/**
 * Pre-export receipt built read-only before launching the SAF destination picker.
 */
data class EpubExportChangeReport(
    val modifiedChapterCount: Int,
    val totalTermReplacements: Int,
    val totalParagraphRewrites: Int,
    val chapters: List<ChapterChangeEntry>
) {
    fun formatHeadline(): String {
        if (modifiedChapterCount == 0) return "No chapters differ from the original EPUB."
        val chWord = if (modifiedChapterCount == 1) "chapter differs" else "chapters differ"
        val parts = mutableListOf<String>()
        if (totalTermReplacements > 0) {
            parts.add("$totalTermReplacements term ${if (totalTermReplacements == 1) "replacement" else "replacements"}")
        }
        if (totalParagraphRewrites > 0) {
            parts.add("$totalParagraphRewrites paragraph ${if (totalParagraphRewrites == 1) "rewrite" else "rewrites"}")
        }
        val detail = if (parts.isEmpty()) "0 changes" else parts.joinToString(", ")
        return "$modifiedChapterCount $chWord: $detail"
    }
}

/**
 * A single observed spelling variant of a near-duplicate proper name.
 */
data class ProperNameVariant(
    val term: String,
    val count: Int,
    val sampleChapterIndex: Int,
    val sampleChapterTitle: String,
    val sampleSentence: String = "",
    val confidence: ConsistencyConfidence = ConsistencyConfidence.LIKELY,
    val reason: String = "",
    val coOccurrenceParagraphs: Int = 0
)

/**
 * A cluster of near-duplicate proper names (e.g. Kaelen / Kaelin / Kaelan).
 */
data class ProperNameCluster(
    val canonicalTerm: String,
    val canonicalCount: Int,
    val variants: List<ProperNameVariant>,
    val totalOccurrences: Int,
    val canonicalSampleChapterIndex: Int = 0,
    val canonicalSampleChapterTitle: String = "Chapter 1",
    val canonicalSampleSentence: String = "",
    val confidence: ConsistencyConfidence = ConsistencyConfidence.LIKELY
)

/**
 * A single match inside the book-wide find & replace match list.
 */
data class BookReplaceMatch(
    val matchId: String,
    val chapterIndex: Int,
    val chapterHref: String,
    val chapterTitle: String,
    val elementPath: String,
    val originalParagraph: String,
    val matchedText: String,
    val previewSnippet: String,
    val occurrenceIndex: Int
)

enum class HealthIssueSeverity {
    ERROR,
    WARNING,
    INFO
}

enum class HealthIssueKind(val label: String) {
    STRUCTURAL_ERROR("EPUB Structure"),
    FOREIGN_MEDIA_TYPE("Foreign Media Type"),
    INVALID_LANDMARKS("Invalid Landmarks"),
    MALFORMED_XHTML("Malformed XHTML"),
    INVALID_RESOURCE_URI("Invalid Resource URI"),
    MISSING_ITEM_PROPERTY("Missing Item Property"),
    INVALID_OPF_METADATA("Invalid OPF Metadata"),
    IMAGE_COMPATIBILITY("Image Compatibility"),
    INVALID_FONT("Invalid Font"),
    OVERSIZED_IMAGE("Oversized Image"),
    UNMANIFESTED_FILE("Unmanifested File"),
    MISSING_NAV_ENTRY("Missing Nav Entry"),
    BROKEN_TOC_LINK("Broken TOC Link"),
    MISSING_FONT("Missing Font"),
    CSS_OVERRIDE_BLOAT("CSS Override Bloat")
}

/**
 * Actionable book health finding that jumps straight to its chapter or image source.
 */
data class BookHealthIssue(
    val id: String,
    val kind: HealthIssueKind,
    val severity: HealthIssueSeverity,
    val title: String,
    val detail: String,
    val archivePath: String? = null,
    val targetChapterIndex: Int? = null,
    val targetImagePath: String? = null
)

data class BookHealthReport(
    val scannedChapters: Int,
    val scannedImages: Int,
    val issues: List<BookHealthIssue>
)

/**
 * Deterministic offline suggestion for repeated adjacent words ("the the").
 */
data class LocalSpellIssue(
    val original: String,
    val suggestion: String,
    val reason: String,
    val startIndex: Int,
    val endIndex: Int
)

/**
 * Pure, zero-network EPUB editing analysis engines powering BookFlow's Phase 3 Editing Moat:
 * 1. Pre-export change report
 * 2. Proper-name consistency checker (bounded Levenshtein clusters)
 * 3. Book-wide find & replace matcher
 * 4. Book health report (oversized images, unmanifested files, nav gaps, missing fonts)
 * 5. Deterministic repeated-word / doubled-space helper feeding paragraph edits
 */
object EpubEditingMoatEngine {

    private val REPEATED_WORD_REGEX = Regex("\\b([A-Za-z]{2,})\\s+\\1\\b", RegexOption.IGNORE_CASE)
    private val CSS_FONT_FACE_REGEX = Regex("@font-face\\s*\\{([^}]*)\\}", RegexOption.IGNORE_CASE)
    private val CSS_URL_REGEX = Regex("url\\(\\s*['\"]?([^'\")]+)['\"]?\\s*\\)", RegexOption.IGNORE_CASE)
    private val OPF_ITEM_HREF_REGEX = Regex("<item\\b[^>]*\\bhref\\s*=\\s*['\"]([^'\"]+)['\"][^>]*/?>", RegexOption.IGNORE_CASE)
    private val MULTI_WS_REGEX = Regex("[\\s\\u00A0]+")
    private val ATTR_REF_REGEX = Regex("(?:src|xlink:href|href)\\s*=\\s*['\"]([^'\"]+)['\"]", RegexOption.IGNORE_CASE)
    private val CSS_IMPORTANT_REGEX = Regex("!\\s*important\\b", RegexOption.IGNORE_CASE)
    private val HTML_COMMENT_REGEX = Regex("<!--[\\s\\S]*?-->")
    private val NON_PROSE_BLOCK_REGEX = Regex("<(head|script|style)\\b[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE)
    private val BLOCK_BREAK_TAG_REGEX = Regex("</?(?:p|div|h[1-6]|li|blockquote|section|article|tr|br|hr|dt|dd|figcaption)\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val ANY_TAG_REGEX = Regex("<[^>]+>")
    private val NUMERIC_ENTITY_REGEX = Regex("&#(x[0-9a-fA-F]+|\\d+);")
    private val LEADING_INDEX_PREFIX_REGEX = Regex("^\\d+[-_\\s]*")
    private val FRONT_MATTER_STEMS = setOf(
        "cover", "coverpage", "title", "titlepage", "title-page", "title_page",
        "halftitle", "half-title", "half_title", "copyright", "colophon",
        "dedication", "epigraph", "synopsis", "blurb", "description", "summary",
        "inline_toc", "inlinetoc", "toc", "nav", "contents", "tableofcontents",
        "frontmatter", "front-matter", "front_matter", "acknowledgment",
        "acknowledgements", "acknowledgments", "preface", "foreword", "about", "info"
    )
    private val FRONT_MATTER_TITLE_PREFIXES = listOf(
        "cover", "title page", "titlepage", "half title", "copyright", "colophon",
        "dedication", "epigraph", "synopsis", "blurb", "table of contents",
        "contents", "acknowledgment", "acknowledgement", "about this book", "book info"
    )

    internal fun isFrontMatterSpineItem(href: String, title: String, spineIndex: Int): Boolean {
        val stem = href.substringAfterLast('/').substringBeforeLast('.').trim().lowercase(Locale.ROOT)
        if (stem in FRONT_MATTER_STEMS) return true
        val strippedStem = stem.replace(LEADING_INDEX_PREFIX_REGEX, "")
        if (strippedStem.isNotEmpty() && strippedStem in FRONT_MATTER_STEMS) return true
        if (spineIndex < 10) {
            val cleanTitle = title.trim().lowercase(Locale.ROOT)
            if (FRONT_MATTER_TITLE_PREFIXES.any { cleanTitle == it || cleanTitle.startsWith("$it ") || cleanTitle.startsWith("$it:") }) {
                return true
            }
        }
        return false
    }

    private fun normalizePath(path: String): String =
        runCatching { ArchivePathGuard.normalize(path) }
            .getOrDefault(path.replace('\\', '/').trimStart('/'))

    private fun resolveRelativePath(baseDir: String, rawRef: String): String {
        val clean = rawRef.substringBefore('#').substringBefore('?').trim()
        if (clean.isEmpty()) return ""
        val combined = if (clean.startsWith('/') || baseDir.isEmpty()) {
            clean.trimStart('/')
        } else {
            "${baseDir.trimEnd('/')}/$clean"
        }
        return normalizePath(combined)
    }

    /**
     * Builds a read-only per-chapter change receipt showing exactly what active glossary rules
     * and paragraph edits will rewrite inside a copied EPUB.
     */
    fun buildExportChangeReport(
        sourceEpub: File,
        manifest: BookManifest?,
        rules: List<TermReplacementSpec>,
        paragraphEdits: List<ParagraphReplacementSpec>
    ): EpubExportChangeReport {
        val compiled = EpubTermExportEngine.compileTermReplacer(rules)
        val activeParaEdits = paragraphEdits.filter {
            it.enabled &&
                EpubTermExportEngine.normalizeParagraphKey(it.originalText).isNotEmpty() &&
                it.editedText.isNotBlank()
        }
        if ((compiled == null && activeParaEdits.isEmpty()) || !sourceEpub.isFile) {
            return EpubExportChangeReport(0, 0, 0, emptyList())
        }

        val spineByPath = LinkedHashMap<String, Pair<Int, String>>()
        manifest?.spine?.forEach { item ->
            spineByPath[normalizePath(item.href).lowercase(Locale.ROOT)] = item.index to item.title
        }

        val chapters = mutableListOf<ChapterChangeEntry>()
        var totalTerms = 0
        var totalParas = 0

        ZipFile(sourceEpub).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                val ext = entry.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (ext != "xhtml" && ext != "html" && ext != "htm" && ext != "ncx") continue
                val normEntry = normalizePath(entry.name)
                val xhtml = zip.getInputStream(entry).use {
                    ArchivePathGuard.readBoundedStream(it, entry.compressedSize, expectedSizeHint = entry.size)
                }.toString(Charsets.UTF_8)
                val entryEdits = activeParaEdits.filter { spec ->
                    val target = spec.chapterHref?.takeIf { it.isNotBlank() } ?: return@filter true
                    normalizePath(target).equals(normEntry, ignoreCase = true)
                }
                val (afterPara, paraCount) = if (entryEdits.isNotEmpty()) {
                    EpubTermExportEngine.replaceParagraphsInXhtml(xhtml, entryEdits)
                } else {
                    xhtml to 0
                }
                val (_, termCount) = compiled?.replaceVisibleProseInXhtml(afterPara) ?: (afterPara to 0)
                if (paraCount > 0 || termCount > 0) {
                    val spineMatch = spineByPath[normEntry.lowercase(Locale.ROOT)]
                    chapters.add(
                        ChapterChangeEntry(
                            archivePath = normEntry,
                            title = spineMatch?.second?.takeIf { it.isNotBlank() }
                                ?: normEntry.substringAfterLast('/'),
                            spineIndex = spineMatch?.first,
                            termReplacements = termCount,
                            paragraphRewrites = paraCount
                        )
                    )
                    totalTerms += termCount
                    totalParas += paraCount
                }
            }
        }

        chapters.sortWith(compareBy({ it.spineIndex ?: Int.MAX_VALUE }, { it.archivePath }))
        return EpubExportChangeReport(
            modifiedChapterCount = chapters.size,
            totalTermReplacements = totalTerms,
            totalParagraphRewrites = totalParas,
            chapters = chapters
        )
    }

    /**
     * Bounded Levenshtein distance for short proper-name tokens.
     * Returns `maxDistance + 1` early if the strings cannot match within [maxDistance].
     */
    fun boundedLevenshtein(a: String, b: String, maxDistance: Int): Int {
        if (a == b) return 0
        if (abs(a.length - b.length) > maxDistance) return maxDistance + 1
        val m = a.length
        val n = b.length
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            var rowMin = curr[0]
            val ac = a[i - 1]
            for (j in 1..n) {
                val cost = if (ac == b[j - 1]) 0 else 1
                val valCell = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
                curr[j] = valCell
                if (valCell < rowMin) rowMin = valCell
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }

    /**
     * Normalized unordered key for persisting "Not the same" consistency pairs per book (CON-7).
     */
    fun normalizeConsistencyPairKey(a: String, b: String): String =
        ConsistencyAnalyzer.normalizePairKey(a, b)

    /**
     * Scans visible chapter prose for near-duplicate proper names (e.g. Kaelen / Kaelin / Kaelan)
     * using CON-1..CON-4 heuristics. Active glossary originals and per-book dismissed pairs are excluded.
     */
    fun findProperNameClusters(
        chapters: List<Triple<Int, String, String>>, // (chapterIndex, chapterTitle, plainText)
        existingReplacedTerms: Set<String> = emptySet(),
        minCanonicalCount: Int = 2,
        dismissedPairs: Set<String> = emptySet()
    ): List<ProperNameCluster> = ConsistencyAnalyzer.findClusters(
        chapters = chapters,
        existingReplacedTerms = existingReplacedTerms,
        minCanonicalCount = minCanonicalCount,
        dismissedPairs = dismissedPairs
    )

    /**
     * Low-heap streaming wrapper around [ConsistencyAnalyzer.findClustersStreaming] so large
     * books never hold all chapter ASTs or plain text in memory at once.
     */
    fun findProperNameClustersStreaming(
        chapterCount: Int,
        chapterIndexAt: (Int) -> Int,
        chapterTitleAt: (Int) -> String,
        readChapterPlainText: (Int) -> String,
        existingReplacedTerms: Set<String> = emptySet(),
        minCanonicalCount: Int = 2,
        dismissedPairs: Set<String> = emptySet(),
        checkCancelled: () -> Unit = {},
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): List<ProperNameCluster> = ConsistencyAnalyzer.findClustersStreaming(
        chapterCount = chapterCount,
        chapterIndexAt = chapterIndexAt,
        chapterTitleAt = chapterTitleAt,
        readChapterPlainText = readChapterPlainText,
        existingReplacedTerms = existingReplacedTerms,
        minCanonicalCount = minCanonicalCount,
        dismissedPairs = dismissedPairs,
        checkCancelled = checkCancelled,
        onProgress = onProgress
    )

    /**
     * Lightweight, zero-AST HTML/XHTML to paragraph-delimited plain-text converter for
     * streaming scans (keeps `<script>`, `<style>`, `<head>` and comments out of prose).
     */
    fun extractPlainTextFromXhtml(raw: String): String {
        if (raw.isEmpty()) return ""
        val withoutNoise = raw
            .replace(HTML_COMMENT_REGEX, " ")
            .replace(NON_PROSE_BLOCK_REGEX, " ")
        val withBreaks = withoutNoise
            .replace(BLOCK_BREAK_TAG_REGEX, "\n\n")
            .replace(ANY_TAG_REGEX, "")
        if (withBreaks.indexOf('&') < 0) return withBreaks
        val decoded = withBreaks
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
        return if (decoded.indexOf("&#") < 0) {
            decoded
        } else {
            NUMERIC_ENTITY_REGEX.replace(decoded) { m ->
                val rawNum = m.groupValues[1]
                val codePoint = if (rawNum.startsWith("x", ignoreCase = true)) {
                    rawNum.substring(1).toIntOrNull(16)
                } else {
                    rawNum.toIntOrNull(10)
                }
                if (codePoint != null && codePoint in 1..0x10FFFF) {
                    String(Character.toChars(codePoint))
                } else {
                    m.value
                }
            }
        }
    }

    private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '_'

    /**
     * Scans visible paragraphs across chapters for a search query so the user can review and
     * toggle individual occurrences before committing edits.
     */
    fun findBookWideReplaceMatches(
        chapters: List<Triple<Int, String, String>>, // (chapterIndex, chapterTitle, plainText)
        chapterHrefs: List<String>,
        query: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false,
        maxMatches: Int = 200
    ): List<BookReplaceMatch> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        val results = mutableListOf<BookReplaceMatch>()
        val compareNeedle = if (caseSensitive) needle else needle.lowercase(Locale.ROOT)

        for ((chIdx, chTitle, plainText) in chapters) {
            if (results.size >= maxMatches) break
            val href = chapterHrefs.getOrElse(chIdx) { "" }
            val paragraphs = plainText.split(Regex("\\n{2,}"))
                .map { it.replace(MULTI_WS_REGEX, " ").trim() }
                .filter { it.isNotEmpty() }
            val seenParaCounts = HashMap<String, Int>()

            for (para in paragraphs) {
                if (results.size >= maxMatches) break
                val occIdx = seenParaCounts[para] ?: 0
                seenParaCounts[para] = occIdx + 1

                val haystack = if (caseSensitive) para else para.lowercase(Locale.ROOT)
                var hit = haystack.indexOf(compareNeedle, 0)
                while (hit >= 0) {
                    val end = hit + needle.length
                    val prevOk = !wholeWord || hit == 0 || !isWordChar(para[hit - 1])
                    val nextOk = !wholeWord || end >= para.length || !isWordChar(para[end])
                    if (prevOk && nextOk) {
                        val snStart = (hit - 38).coerceAtLeast(0)
                        val snEnd = (end + 38).coerceAtMost(para.length)
                        val prefix = if (snStart > 0) "…" else ""
                        val suffix = if (snEnd < para.length) "…" else ""
                        val snippet = "$prefix${para.substring(snStart, snEnd)}$suffix"
                        results.add(
                            BookReplaceMatch(
                                matchId = "$chIdx:$occIdx:$hit",
                                chapterIndex = chIdx,
                                chapterHref = href,
                                chapterTitle = chTitle,
                                elementPath = "root",
                                originalParagraph = para,
                                matchedText = para.substring(hit, end),
                                previewSnippet = snippet,
                                occurrenceIndex = occIdx
                            )
                        )
                        break // One entry per paragraph occurrence so paragraph edits map 1:1
                    }
                    hit = haystack.indexOf(compareNeedle, hit + 1)
                }
            }
        }
        return results
    }

    /**
     * Replaces all matching occurrences inside a single paragraph text respecting case/wholeWord.
     */
    fun applyReplaceToParagraph(
        text: String,
        query: String,
        replacement: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): String {
        val needle = query.trim()
        if (needle.isEmpty() || text.isEmpty()) return text
        val escaped = Regex.escape(needle)
        val prefix = if (wholeWord && isWordChar(needle.first())) "(?<![\\p{L}\\p{N}_])" else ""
        val suffix = if (wholeWord && isWordChar(needle.last())) "(?![\\p{L}\\p{N}_])" else ""
        val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
        val regex = Regex("$prefix$escaped$suffix", opts)
        return regex.replace(text) { replacement }
    }

    /**
     * Runs read-only EPUB health checks:
     * - Oversized images (> [maxImageBytes])
     * - Unmanifested files inside the archive
     * - Spine chapters missing from TOC navigation + broken TOC links
     * - Declared `@font-face` font URLs missing from the archive
     */
    fun analyzeBookHealth(
        manifest: BookManifest,
        entrySizes: Map<String, Long>,
        readTextEntry: (String) -> String?,
        maxImageBytes: Long = 1_500_000L,
        structuralReport: EpubValidationReport? = null,
        checkCancelled: () -> Unit = {}
    ): BookHealthReport {
        val issues = mutableListOf<BookHealthIssue>()
        val normalizedEntries = entrySizes.entries.associate { normalizePath(it.key) to it.value }
        val lowerToActual = normalizedEntries.keys.associateBy { it.lowercase(Locale.ROOT) }
        val imgExts = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "svg")
        var scannedImages = 0

        // 1. Oversized images
        val spineByLowerHref = HashMap<String, Int>(manifest.spine.size * 2)
        val spineFirstImage = HashMap<String, Int>()
        val imageRefsByPath = HashMap<String, Int>()
        manifest.spine.forEach { item ->
            checkCancelled()
            spineByLowerHref[normalizePath(item.href).lowercase(Locale.ROOT)] = item.index
            val dir = item.href.substringBeforeLast('/', "")
            val text = readTextEntry(item.href).orEmpty()
            for (mr in ATTR_REF_REGEX.findAll(text)) {
                val raw = mr.groupValues[1]
                if (raw.startsWith("data:") || raw.startsWith("http://") || raw.startsWith("https://")) continue
                val resolved = resolveRelativePath(dir, raw).lowercase(Locale.ROOT)
                imageRefsByPath.putIfAbsent(resolved, item.index)
                spineFirstImage.putIfAbsent(resolved, item.index)
            }
        }

        for ((path, sizeBytes) in normalizedEntries) {
            val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (ext in imgExts) {
                scannedImages++
                if (sizeBytes > maxImageBytes) {
                    val mb = String.format(Locale.US, "%.2f MB", sizeBytes / (1024.0 * 1024.0))
                    val chIdx = imageRefsByPath[path.lowercase(Locale.ROOT)]
                    issues.add(
                        BookHealthIssue(
                            id = "img:$path",
                            kind = HealthIssueKind.OVERSIZED_IMAGE,
                            severity = HealthIssueSeverity.WARNING,
                            title = path.substringAfterLast('/'),
                            detail = "$mb uncompressed (threshold ${String.format(Locale.US, "%.1f MB", maxImageBytes / (1024.0 * 1024.0))})",
                            archivePath = path,
                            targetChapterIndex = chIdx,
                            targetImagePath = path
                        )
                    )
                }
            }
        }

        // 2. Unmanifested files (compare ZIP contents against OPF manifest hrefs)
        val opfPath = normalizedEntries.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
        if (opfPath != null) {
            val opfDir = opfPath.substringBeforeLast('/', "")
            val opfXml = readTextEntry(opfPath).orEmpty()
            val manifestPaths = HashSet<String>()
            manifestPaths.add(opfPath.lowercase(Locale.ROOT))
            for (mr in OPF_ITEM_HREF_REGEX.findAll(opfXml)) {
                val resolved = resolveRelativePath(opfDir, mr.groupValues[1])
                if (resolved.isNotEmpty()) manifestPaths.add(resolved.lowercase(Locale.ROOT))
            }
            for (path in normalizedEntries.keys) {
                val lower = path.lowercase(Locale.ROOT)
                if (lower == "mimetype" || lower.startsWith("meta-inf/") || lower.endsWith(".opf") || lower.endsWith(".ncx")) {
                    continue
                }
                if (lower !in manifestPaths) {
                    val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    issues.add(
                        BookHealthIssue(
                            id = "unman:$path",
                            kind = HealthIssueKind.UNMANIFESTED_FILE,
                            severity = HealthIssueSeverity.INFO,
                            title = path.substringAfterLast('/'),
                            detail = "Not listed in OPF manifest ($path)",
                            archivePath = path,
                            targetImagePath = if (ext in imgExts) path else null
                        )
                    )
                }
            }
        }

        // 3. Missing nav entries & broken TOC links
        val spineByLower = manifest.spine.associateBy { normalizePath(it.href).lowercase(Locale.ROOT) }
        val tocCovered = HashSet<String>()
        for (toc in manifest.toc) {
            val normToc = normalizePath(toc.href.substringBefore('#')).lowercase(Locale.ROOT)
            if (normToc.isEmpty()) continue
            if (normToc in spineByLower) {
                tocCovered.add(normToc)
            } else if (normToc !in lowerToActual) {
                issues.add(
                    BookHealthIssue(
                        id = "brokentoc:${toc.href}",
                        kind = HealthIssueKind.BROKEN_TOC_LINK,
                        severity = HealthIssueSeverity.WARNING,
                        title = toc.title.ifBlank { toc.href },
                        detail = "TOC entry points to missing file (${toc.href})",
                        archivePath = toc.href
                    )
                )
            }
        }
        for (item in manifest.spine) {
            if (!item.linear) continue
            val norm = normalizePath(item.href).lowercase(Locale.ROOT)
            if (norm !in tocCovered && manifest.toc.isNotEmpty() &&
                !isFrontMatterSpineItem(item.href, item.title, item.index)
            ) {
                issues.add(
                    BookHealthIssue(
                        id = "missingnav:${item.href}",
                        kind = HealthIssueKind.MISSING_NAV_ENTRY,
                        severity = HealthIssueSeverity.INFO,
                        title = item.title.ifBlank { item.href.substringAfterLast('/') },
                        detail = "Spine chapter #${item.index + 1} has no TOC link",
                        archivePath = item.href,
                        targetChapterIndex = item.index
                    )
                )
            }
        }

        // 4. Declared-but-missing @font-face font URLs & CSS !important bloat
        val reportedMissingFonts = HashSet<String>()
        for (cssPath in normalizedEntries.keys.filter { it.endsWith(".css", ignoreCase = true) }) {
            checkCancelled()
            val cssDir = cssPath.substringBeforeLast('/', "")
            val cssText = readTextEntry(cssPath).orEmpty()
            val importantCount = CSS_IMPORTANT_REGEX.findAll(cssText).count()
            if (importantCount > 20) {
                issues.add(
                    BookHealthIssue(
                        id = "cssbloat:$cssPath",
                        kind = HealthIssueKind.CSS_OVERRIDE_BLOAT,
                        severity = HealthIssueSeverity.INFO,
                        title = cssPath.substringAfterLast('/'),
                        detail = "$importantCount !important declarations may override reader typography.",
                        archivePath = cssPath
                    )
                )
            }
            for (block in CSS_FONT_FACE_REGEX.findAll(cssText)) {
                val body = block.groupValues[1]
                for (urlMatch in CSS_URL_REGEX.findAll(body)) {
                    val rawUrl = urlMatch.groupValues[1].trim()
                    if (rawUrl.isEmpty() || rawUrl.startsWith("data:") || rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                        continue
                    }
                    val resolved = resolveRelativePath(cssDir, rawUrl)
                    val lower = resolved.lowercase(Locale.ROOT)
                    if (lower !in lowerToActual && reportedMissingFonts.add(lower)) {
                        issues.add(
                            BookHealthIssue(
                                id = "font:$resolved",
                                kind = HealthIssueKind.MISSING_FONT,
                                severity = HealthIssueSeverity.WARNING,
                                title = resolved.substringAfterLast('/'),
                                detail = "Declared in ${cssPath.substringAfterLast('/')} but missing from EPUB",
                                archivePath = resolved
                            )
                        )
                    }
                }
            }
        }

        // 5. Merge unified EpubStructuralValidator findings (HEALTH-2)
        if (structuralReport != null) {
            structuralReport.issues.forEachIndexed { idx, v ->
                val mappedKind = when (v.code) {
                    "FOREIGN_MEDIA_TYPE" -> HealthIssueKind.FOREIGN_MEDIA_TYPE
                    "INVALID_LANDMARKS" -> HealthIssueKind.INVALID_LANDMARKS
                    "MALFORMED_XHTML" -> HealthIssueKind.MALFORMED_XHTML
                    "INVALID_RESOURCE_URI" -> HealthIssueKind.INVALID_RESOURCE_URI
                    "MISSING_ITEM_PROPERTY" -> HealthIssueKind.MISSING_ITEM_PROPERTY
                    "INVALID_OPF_METADATA" -> HealthIssueKind.INVALID_OPF_METADATA
                    "IMAGE_COMPATIBILITY" -> HealthIssueKind.IMAGE_COMPATIBILITY
                    "INVALID_FONT" -> HealthIssueKind.INVALID_FONT
                    else -> HealthIssueKind.STRUCTURAL_ERROR
                }
                val mappedSeverity = when (v.severity) {
                    EpubValidationSeverity.ERROR -> HealthIssueSeverity.ERROR
                    EpubValidationSeverity.WARNING -> HealthIssueSeverity.WARNING
                }
                val normLoc = normalizePath(v.location)
                val lowerLoc = normLoc.lowercase(Locale.ROOT)
                val ext = normLoc.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val targetImg = if (ext in imgExts && lowerLoc in lowerToActual) lowerToActual[lowerLoc] else null
                val targetCh = spineByLowerHref[lowerLoc]
                issues.add(
                    BookHealthIssue(
                        id = "struct:${v.code}:$normLoc:$idx",
                        kind = mappedKind,
                        severity = mappedSeverity,
                        title = normLoc.substringAfterLast('/').ifBlank { v.code },
                        detail = v.message,
                        archivePath = normLoc.ifBlank { null },
                        targetChapterIndex = targetCh,
                        targetImagePath = targetImg
                    )
                )
            }
        }

        val sortedIssues = issues.sortedWith(
            compareBy<BookHealthIssue> { it.severity.ordinal }
                .thenBy { it.kind.ordinal }
                .thenBy { it.title }
        )
        return BookHealthReport(
            scannedChapters = manifest.spine.size,
            scannedImages = scannedImages,
            issues = sortedIssues
        )
    }

    /**
     * Deterministic offline repeated-word check ("the the") feeding the paragraph edit pipeline.
     * Runs immediately even when no Android SpellCheckerService is installed on the device.
     */
    fun findRepeatedWords(text: String): List<LocalSpellIssue> {
        if (text.isEmpty()) return emptyList()
        val out = mutableListOf<LocalSpellIssue>()
        var match = REPEATED_WORD_REGEX.find(text)
        while (match != null) {
            val repeated = match.value
            val single = match.groupValues[1]
            out.add(
                LocalSpellIssue(
                    original = repeated,
                    suggestion = single,
                    reason = "Repeated word",
                    startIndex = match.range.first,
                    endIndex = match.range.last + 1
                )
            )
            match = match.next()
        }
        return out
    }
}
