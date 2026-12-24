package app.bookflow.core.epub

import java.net.URLEncoder

data class EpubFontRole(
    val familyKey: String,
    val familyName: String,
    val rawFontFamily: String,
    val selectors: List<String>,
    val sampleText: String,
    val roleLabel: String,
    val isBodyRole: Boolean = false,
    val isDecorative: Boolean = false
)

data class EpubBookFontInventory(
    val roles: List<EpubFontRole>,
    val publisherFontFaceCss: String,
    val bodyFamilyName: String? = null,
    val bodyFontFamilyCss: String? = null
) {
    companion object {
        val EMPTY = EpubBookFontInventory(
            roles = emptyList(),
            publisherFontFaceCss = "",
            bodyFamilyName = null,
            bodyFontFamilyCss = null
        )
    }
}

/**
 * Pure Kotlin stylesheet parser for per-role font mapping (G-3).
 * Extracts `@font-face` declarations (rewritten to `/book-font/...` for offline WebView previews),
 * groups `selector { font-family: X }` rules by normalized primary family name, and collects a
 * real sample snippet from the book's spine documents for each discovered role.
 */
object EpubFontRoleParser {

    private const val DEFAULT_SAMPLE_TEXT = "AaBbCc 123 · The quick brown fox jumps over the lazy dog."
    private const val MAX_SAMPLE_CHARS = 96
    private const val MAX_SPINE_DOCS_FOR_SAMPLES = 30
    private const val MAX_INLINE_STYLE_DOCS = 6

    private val CSS_COMMENT_REGEX = Regex("""/\*[\s\S]*?\*/""")
    private val STYLE_TAG_REGEX = Regex("""<style\b[^>]*>([\s\S]*?)</style>""", RegexOption.IGNORE_CASE)
    private val FONT_FAMILY_DECL_REGEX = Regex("""(?:^|;)\s*font-family\s*:\s*([^;{}]+)""", RegexOption.IGNORE_CASE)
    private val CSS_URL_REGEX = Regex("""url\(\s*(?:"([^"]*)"|'([^']*)'|([^)\s'"]+))\s*\)""", RegexOption.IGNORE_CASE)
    private val IMPORTANT_SUFFIX_REGEX = Regex("""\s*!important\s*$""", RegexOption.IGNORE_CASE)
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val TAG_STRIP_REGEX = Regex("""<[^>]+>""")
    private val NUMERIC_ENTITY_REGEX = Regex("""&#(x?[0-9a-fA-F]+);""")
    private val SIMPLE_SELECTOR_REGEX = Regex("""^(?:([a-zA-Z][a-zA-Z0-9_-]*))?((?:\.[a-zA-Z0-9_-]+)*)$""")
    private val CLASS_SPLIT_REGEX = Regex("""\.([a-zA-Z0-9_-]+)""")

    private val GENERIC_SKIP_VALUES = setOf(
        "inherit", "initial", "unset", "revert", "revert-layer"
    )

    data class CssStylesheetInput(
        val path: String,
        val css: String
    )

    fun normalizeFamilyKey(rawValue: String): String {
        val primary = extractPrimaryFamilyName(rawValue)
        return primary.trim().lowercase().replace(WHITESPACE_REGEX, " ")
    }

    fun extractPrimaryFamilyName(rawValue: String): String {
        val cleaned = rawValue.replace(IMPORTANT_SUFFIX_REGEX, "").trim()
        if (cleaned.isEmpty()) return ""
        val firstPart = splitTopLevelComma(cleaned).firstOrNull()?.trim().orEmpty()
        return firstPart.trim('\'', '"', ' ').replace(WHITESPACE_REGEX, " ")
    }

    fun sanitizeCssValue(rawValue: String): String {
        return rawValue
            .replace(IMPORTANT_SUFFIX_REGEX, "")
            .replace(Regex("""</style""", RegexOption.IGNORE_CASE), "")
            .replace(";", "")
            .replace("{", "")
            .replace("}", "")
            .replace("<", "")
            .replace(">", "")
            .trim()
    }

    fun sanitizeSelector(rawSelector: String): String {
        val trimmed = rawSelector.replace(WHITESPACE_REGEX, " ").trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.contains('{') || trimmed.contains('}') || trimmed.contains(';') ||
            trimmed.contains('<') || trimmed.contains('>') || trimmed.startsWith("@")
        ) {
            return ""
        }
        return trimmed
    }

    private fun splitTopLevelComma(input: String): List<String> {
        val parts = ArrayList<String>()
        var start = 0
        var parenDepth = 0
        var bracketDepth = 0
        var quote: Char? = null
        for (i in input.indices) {
            val ch = input[i]
            if (quote != null) {
                if (ch == '\\' && i + 1 < input.length) continue
                if (ch == quote) quote = null
                continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                '(' -> parenDepth++
                ')' -> if (parenDepth > 0) parenDepth--
                '[' -> bracketDepth++
                ']' -> if (bracketDepth > 0) bracketDepth--
                ',' -> if (parenDepth == 0 && bracketDepth == 0) {
                    val seg = input.substring(start, i).trim()
                    if (seg.isNotEmpty()) parts.add(seg)
                    start = i + 1
                }
            }
        }
        val tail = input.substring(start).trim()
        if (tail.isNotEmpty()) parts.add(tail)
        return parts
    }

    private fun stripComments(css: String): String =
        CSS_COMMENT_REGEX.replace(css, " ")

    private data class MutableRole(
        val familyKey: String,
        val familyName: String,
        val rawFontFamily: String,
        val selectors: LinkedHashSet<String> = LinkedHashSet(),
        var isBodyRole: Boolean = false,
        var paragraphTextChars: Long = 0L
    )

    private fun parseCssBlocks(
        rawCss: String,
        baseDir: String,
        rolesByKey: LinkedHashMap<String, MutableRole>,
        fontFacesOut: StringBuilder,
        resolveEntry: (String) -> String?,
        obfuscatedEntries: Set<String>
    ) {
        val css = stripComments(rawCss)
        val len = css.length
        var i = 0
        while (i < len) {
            while (i < len && css[i].isWhitespace()) i++
            if (i >= len) break
            val braceOpen = css.indexOf('{', i)
            if (braceOpen < 0) break
            val prelude = css.substring(i, braceOpen).replace(WHITESPACE_REGEX, " ").trim()
            val braceClose = findMatchingBrace(css, braceOpen)
            if (braceClose < 0) break
            val body = css.substring(braceOpen + 1, braceClose)
            i = braceClose + 1

            if (prelude.isEmpty()) continue
            val lowerPrelude = prelude.lowercase()
            when {
                lowerPrelude.startsWith("@font-face") -> {
                    val rewritten = rewriteFontFaceBlock(
                        prelude = prelude,
                        body = body,
                        baseDir = baseDir,
                        resolveEntry = resolveEntry,
                        obfuscatedEntries = obfuscatedEntries
                    )
                    if (rewritten.isNotEmpty()) {
                        fontFacesOut.append(rewritten).append('\n')
                    }
                }
                lowerPrelude.startsWith("@media") ||
                    lowerPrelude.startsWith("@supports") ||
                    lowerPrelude.startsWith("@layer") -> {
                    parseCssBlocks(body, baseDir, rolesByKey, fontFacesOut, resolveEntry, obfuscatedEntries)
                }
                lowerPrelude.startsWith("@") -> {
                    // Skip @keyframes, @page, @charset, @import, @namespace, etc.
                }
                else -> {
                    val declMatch = FONT_FAMILY_DECL_REGEX.findAll(body).lastOrNull() ?: continue
                    val rawFamily = sanitizeCssValue(declMatch.groupValues[1])
                    if (rawFamily.isEmpty()) continue
                    val familyName = extractPrimaryFamilyName(rawFamily)
                    if (familyName.isEmpty()) continue
                    val familyKey = familyName.lowercase()
                    if (familyKey in GENERIC_SKIP_VALUES) continue

                    val selectors = splitTopLevelComma(prelude)
                        .mapNotNull { sanitizeSelector(it).takeIf { s -> s.isNotEmpty() } }
                        .filter { sel ->
                            val ls = sel.lowercase()
                            ls != ":root" && ls != "html"
                        }
                    if (selectors.isEmpty()) continue

                    val role = rolesByKey.getOrPut(familyKey) {
                        MutableRole(
                            familyKey = familyKey,
                            familyName = familyName,
                            rawFontFamily = rawFamily
                        )
                    }
                    for (sel in selectors) {
                        role.selectors.add(sel)
                        val ls = sel.lowercase()
                        if (ls == "body" || ls == "html body") {
                            role.isBodyRole = true
                        }
                    }
                }
            }
        }
    }

    private fun findMatchingBrace(text: String, openIndex: Int): Int {
        var depth = 0
        var quote: Char? = null
        var i = openIndex
        while (i < text.length) {
            val ch = text[i]
            if (quote != null) {
                if (ch == '\\' && i + 1 < text.length) {
                    i += 2
                    continue
                }
                if (ch == quote) quote = null
                i++
                continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
            i++
        }
        return -1
    }

    private fun rewriteFontFaceBlock(
        prelude: String,
        body: String,
        baseDir: String,
        resolveEntry: (String) -> String?,
        obfuscatedEntries: Set<String>
    ): String {
        val safeBody = body.replace(Regex("""</style""", RegexOption.IGNORE_CASE), "")
        var hasValidSrc = false
        val rewritten = CSS_URL_REGEX.replace(safeBody) { m ->
            val rawUrl = (m.groupValues[1].ifEmpty {
                m.groupValues[2].ifEmpty { m.groupValues[3] }
            }).trim()
            val lower = rawUrl.lowercase()
            if (lower.startsWith("data:")) {
                hasValidSrc = true
                m.value
            } else if (
                lower.startsWith("http://") ||
                lower.startsWith("https://") ||
                lower.startsWith("//") ||
                lower.startsWith("javascript:")
            ) {
                "url('')"
            } else {
                val normalized = runCatching { ArchivePathGuard.normalize(rawUrl, baseDir) }.getOrNull()
                val resolved = normalized?.let(resolveEntry)
                if (resolved != null && resolved !in obfuscatedEntries && resolved.lowercase() !in obfuscatedEntries) {
                    hasValidSrc = true
                    val encoded = resolved.split('/').joinToString("/") { seg ->
                        URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
                    }
                    "url('/book-font/$encoded')"
                } else {
                    "url('')"
                }
            }
        }
        if (!hasValidSrc) return ""
        return "$prelude { $rewritten }"
    }

    fun inferRoleLabel(familyName: String, selectors: List<String>, isBodyRole: Boolean): String {
        if (isBodyRole) return "Body"
        val joined = (familyName + " " + selectors.joinToString(" ")).lowercase()
        val joinedWithoutTitlePage = joined.replace("titlepage", "").replace("title-page", "")
        val rightMostTargets = selectors.map { raw ->
            raw.substringBefore(':')
                .split(Regex("""[\s>+~]+"""))
                .lastOrNull { it.isNotBlank() }
                ?.trim()
                ?.lowercase()
                .orEmpty()
        }
        val targetsHeading = rightMostTargets.any { t ->
            t in setOf("h1", "h2", "h3", "h4", "h5", "h6") ||
                t.startsWith("h1.") || t.startsWith("h2.") || t.startsWith("h3.") ||
                t.startsWith("h4.") || t.startsWith("h5.") || t.startsWith("h6.")
        }
        return when {
            joined.contains("ornament") || joined.contains("chapter-end") ||
                joined.contains("divider") || joined.contains("flourish") ||
                joined.contains("asterism") -> "Decorative"
            joined.contains("mono") || joined.contains("code") || joined.contains("terminal") ||
                joined.contains("console") || rightMostTargets.any { it == "pre" || it == "code" } -> "Monospace"
            joined.contains("scrawl") || joined.contains("hand") || joined.contains("script") ||
                joined.contains("cursive") || joined.contains("diary") || joined.contains("note") -> "Handwritten"
            targetsHeading ||
                Regex("""\b(heading|display|title)\b""").containsMatchIn(joinedWithoutTitlePage) -> "Headings"
            joined.contains("panel") || joined.contains("system") || joined.contains("stat") ||
                joined.contains("window") -> "Panel"
            joined.contains("quote") || joined.contains("epigraph") -> "Quote"
            else -> {
                val hintClass = selectors
                    .firstOrNull { it.contains('.') }
                    ?.substringAfterLast('.')
                    ?.replace(Regex("""[^a-zA-Z0-9_-]"""), "")
                    ?.takeIf { it.isNotBlank() && it.length <= 20 }
                if (hintClass != null) ".$hintClass" else "Role"
            }
        }
    }

    /**
     * Plain-English label for readers with zero technical jargon or CSS selectors (never `.calibre`).
     */
    fun displayNameForRole(role: EpubFontRole): String {
        if (role.isBodyRole) return "Story text"
        if (role.isDecorative || role.roleLabel.equals("Decorative", ignoreCase = true)) return "Decorative"
        val joined = (role.familyName + " " + role.selectors.joinToString(" ")).lowercase()
        val hasChapterNum = Regex("""\b(chapter[-_]?num(?:ber)?|chap[-_]?num|ch[-_]?num|chnum|chapnum|number)\b""")
            .containsMatchIn(joined)
        val hasTitlePage = Regex("""\b(title[-_]?page|half[-_]?title|byline|subtitle|book[-_]?title|author[-_]?name)\b""")
            .containsMatchIn(joined)
        val rightMostTargets = role.selectors.map { raw ->
            raw.substringBefore(':')
                .split(Regex("""[\s>+~]+"""))
                .lastOrNull { it.isNotBlank() }
                ?.trim()
                ?.lowercase()
                .orEmpty()
        }
        val targetsHeading = rightMostTargets.any { t ->
            t in setOf("h1", "h2", "h3", "h4", "h5", "h6") ||
                t.startsWith("h1.") || t.startsWith("h2.") || t.startsWith("h3.") ||
                t.startsWith("h4.") || t.startsWith("h5.") || t.startsWith("h6.")
        }
        return when {
            hasChapterNum -> "Chapter numbers"
            role.roleLabel.equals("Headings", ignoreCase = true) || targetsHeading -> "Chapter titles"
            hasTitlePage -> "Title page"
            role.roleLabel.equals("Quote", ignoreCase = true) || joined.contains("quote") || joined.contains("epigraph") -> "Quotes"
            role.roleLabel.equals("Panel", ignoreCase = true) || joined.contains("panel") || joined.contains("system") || joined.contains("stat") || joined.contains("window") -> "Game panels"
            role.roleLabel.equals("Handwritten", ignoreCase = true) -> "Handwriting"
            role.roleLabel.equals("Monospace", ignoreCase = true) -> "Code"
            else -> "Other text"
        }
    }

    /** Primary roles shown directly on Screen 1 ("Fonts in this book"). */
    fun isPrimaryFontRole(role: EpubFontRole): Boolean {
        if (role.isDecorative) return false
        return displayNameForRole(role) in setOf("Story text", "Chapter titles", "Chapter numbers")
    }

    fun parseInventory(
        stylesheets: List<CssStylesheetInput>,
        spineHtmlDocs: List<Pair<String, String>>, // (baseDir, html)
        resolveEntry: (String) -> String? = { null },
        obfuscatedEntries: Set<String> = emptySet(),
        fallbackSampleText: String? = null
    ): EpubBookFontInventory {
        val rolesByKey = LinkedHashMap<String, MutableRole>()
        val fontFaces = StringBuilder()

        for (sheet in stylesheets) {
            val baseDir = if (sheet.path.contains('/')) sheet.path.substringBeforeLast('/') else ""
            parseCssBlocks(
                rawCss = sheet.css,
                baseDir = baseDir,
                rolesByKey = rolesByKey,
                fontFacesOut = fontFaces,
                resolveEntry = resolveEntry,
                obfuscatedEntries = obfuscatedEntries
            )
        }

        // Also scan inline <style> blocks inside the first few spine documents.
        for ((baseDir, html) in spineHtmlDocs.take(MAX_INLINE_STYLE_DOCS)) {
            if (!html.contains("<style", ignoreCase = true)) continue
            for (m in STYLE_TAG_REGEX.findAll(html)) {
                parseCssBlocks(
                    rawCss = m.groupValues[1],
                    baseDir = baseDir,
                    rolesByKey = rolesByKey,
                    fontFacesOut = fontFaces,
                    resolveEntry = resolveEntry,
                    obfuscatedEntries = obfuscatedEntries
                )
            }
        }

        if (rolesByKey.isEmpty()) {
            return EpubBookFontInventory(
                roles = emptyList(),
                publisherFontFaceCss = fontFaces.toString().trim(),
                bodyFamilyName = null,
                bodyFontFamilyCss = null
            )
        }

        // Extract real sample snippets from the book's chapters.
        val samplesByKey = HashMap<String, String>()
        val fallbackShortSamples = HashMap<String, String>()
        val remainingKeys = rolesByKey.keys.toMutableSet()

        for ((_, html) in spineHtmlDocs.take(MAX_SPINE_DOCS_FOR_SAMPLES)) {
            if (remainingKeys.isEmpty()) break
            extractSamplesFromHtml(
                html = html,
                rolesByKey = rolesByKey,
                remainingKeys = remainingKeys,
                samplesOut = samplesByKey,
                shortSamplesOut = fallbackShortSamples
            )
        }

        val bodyRole = rolesByKey.values.firstOrNull { it.isBodyRole }
            ?: rolesByKey.values
                .filter { r -> inferRoleLabel(r.familyName, r.selectors.toList(), false) != "Decorative" }
                .filter { it.paragraphTextChars > 0L }
                .maxByOrNull { it.paragraphTextChars }
            ?: rolesByKey.values.firstOrNull { r ->
                r.selectors.any { it.equals("p", ignoreCase = true) }
            }
            ?: rolesByKey.values.firstOrNull { r ->
                r.selectors.any { sel ->
                    val ls = sel.lowercase()
                    ls.startsWith("body.") && !ls.contains("titlepage") && !ls.contains("title-page")
                }
            }

        val resolvedFallback = fallbackSampleText?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_SAMPLE_TEXT

        val rawRoles = rolesByKey.values.map { r ->
            val sample = samplesByKey[r.familyKey]
                ?: fallbackShortSamples[r.familyKey]
                ?: resolvedFallback
            val isBody = r === bodyRole
            val label = inferRoleLabel(r.familyName, r.selectors.toList(), isBody)
            val decorative = !isBody && label == "Decorative"
            EpubFontRole(
                familyKey = r.familyKey,
                familyName = r.familyName,
                rawFontFamily = r.rawFontFamily,
                selectors = r.selectors.toList(),
                sampleText = sample,
                roleLabel = label,
                isBodyRole = isBody,
                isDecorative = decorative
            )
        }
        val roles = rawRoles.filterNot { it.isDecorative } + rawRoles.filter { it.isDecorative }

        return EpubBookFontInventory(
            roles = roles,
            publisherFontFaceCss = fontFaces.toString().trim(),
            bodyFamilyName = bodyRole?.familyName,
            bodyFontFamilyCss = bodyRole?.rawFontFamily
        )
    }

    private data class ElementSelectorMatcher(
        val tagName: String?,
        val classes: Set<String>,
        val bodyProseOnly: Boolean = false
    ) {
        fun matches(tag: String, classAttr: Set<String>): Boolean {
            if (bodyProseOnly) {
                return tag.equals("p", ignoreCase = true) && classAttr.isEmpty()
            }
            if (tagName != null && !tagName.equals(tag, ignoreCase = true)) return false
            if (classes.isNotEmpty() && !classes.all { it in classAttr }) return false
            return tagName != null || classes.isNotEmpty()
        }
    }

    private fun compileSimpleMatchers(selectors: Collection<String>): List<ElementSelectorMatcher> {
        val out = ArrayList<ElementSelectorMatcher>()
        for (raw in selectors) {
            // Use the right-most compound selector segment as a practical HTML element matcher.
            val target = raw
                .substringBefore(':') // drop pseudo-classes/elements
                .split(Regex("""[\s>+~]+"""))
                .lastOrNull { it.isNotBlank() }
                ?: continue
            val m = SIMPLE_SELECTOR_REGEX.matchEntire(target.trim()) ?: continue
            val tag = m.groupValues[1].lowercase().takeIf { it.isNotEmpty() }
            val classPart = m.groupValues[2]
            val classes = if (classPart.isEmpty()) {
                emptySet()
            } else {
                CLASS_SPLIT_REGEX.findAll(classPart).map { it.groupValues[1].lowercase() }.toSet()
            }
            if (tag == "body" && classes.isEmpty()) {
                // Scanning starts inside <body>, so sample ordinary unclassed prose paragraphs.
                out.add(ElementSelectorMatcher(tagName = "p", classes = emptySet(), bodyProseOnly = true))
            } else if (tag != null || classes.isNotEmpty()) {
                out.add(ElementSelectorMatcher(tag, classes))
            }
        }
        return out
    }

    private fun extractSamplesFromHtml(
        html: String,
        rolesByKey: Map<String, MutableRole>,
        remainingKeys: MutableSet<String>,
        samplesOut: MutableMap<String, String>,
        shortSamplesOut: MutableMap<String, String>
    ) {
        val bodyStartIdx = html.indexOf("<body", ignoreCase = true)
        val scanStart = if (bodyStartIdx >= 0) {
            val gt = html.indexOf('>', bodyStartIdx)
            if (gt >= 0) gt + 1 else bodyStartIdx
        } else {
            0
        }
        val allMatchersByKey = rolesByKey.mapValues { (_, role) -> compileSimpleMatchers(role.selectors) }
        if (allMatchersByKey.isEmpty()) return
        val len = html.length
        var i = scanStart
        while (i < len) {
            val lt = html.indexOf('<', i)
            if (lt < 0) break
            if (lt + 1 >= len) break
            val next = html[lt + 1]
            if (next == '!' || next == '?' || next == '/') {
                val gt = html.indexOf('>', lt + 1)
                i = if (gt >= 0) gt + 1 else len
                continue
            }
            val gt = findTagEnd(html, lt + 1)
            if (gt < 0) break
            val tagContent = html.substring(lt + 1, gt)
            val selfClosing = tagContent.trimEnd().endsWith("/")
            val tagNameEnd = tagContent.indexOfFirst { it.isWhitespace() || it == '/' }.let { if (it < 0) tagContent.length else it }
            val tagName = tagContent.substring(0, tagNameEnd).lowercase()
            i = gt + 1

            if (tagName == "script" || tagName == "style" || tagName == "head") {
                val closeIdx = html.indexOf("</$tagName", i, ignoreCase = true)
                if (closeIdx >= 0) {
                    val closeGt = html.indexOf('>', closeIdx)
                    i = if (closeGt >= 0) closeGt + 1 else len
                }
                continue
            }
            if (selfClosing) continue

            val attrPart = if (tagNameEnd < tagContent.length) tagContent.substring(tagNameEnd) else ""
            val classSet = extractClassTokens(attrPart)

            val needSample = remainingKeys.isNotEmpty()
            val isParagraph = tagName == "p"
            if (!needSample && !isParagraph) continue

            val sampleKeys = if (needSample) {
                remainingKeys.filter { key ->
                    allMatchersByKey[key]?.any { it.matches(tagName, classSet) } == true
                }
            } else {
                emptyList()
            }
            val coverageKeys = if (isParagraph) {
                rolesByKey.keys.filter { key ->
                    allMatchersByKey[key]?.any { it.matches(tagName, classSet) } == true
                }
            } else {
                emptyList()
            }

            if (sampleKeys.isNotEmpty() || coverageKeys.isNotEmpty()) {
                val innerText = extractElementPreviewText(html, i, tagName)
                if (innerText.isNotEmpty()) {
                    for (key in coverageKeys) {
                        rolesByKey[key]?.let { it.paragraphTextChars += innerText.length.toLong() }
                    }
                    if (sampleKeys.isNotEmpty() && innerText.length >= 3) {
                        val trimmed = if (innerText.length > MAX_SAMPLE_CHARS) {
                            innerText.substring(0, MAX_SAMPLE_CHARS - 1).trimEnd() + "…"
                        } else {
                            innerText
                        }
                        for (key in sampleKeys) {
                            if (innerText.length >= 10) {
                                samplesOut[key] = trimmed
                                remainingKeys.remove(key)
                            } else {
                                shortSamplesOut.putIfAbsent(key, trimmed)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun findTagEnd(html: String, startIdx: Int): Int {
        var quote: Char? = null
        var i = startIdx
        while (i < html.length) {
            val ch = html[i]
            if (quote != null) {
                if (ch == quote) quote = null
            } else if (ch == '"' || ch == '\'') {
                quote = ch
            } else if (ch == '>') {
                return i
            }
            i++
        }
        return -1
    }

    private fun extractClassTokens(attrPart: String): Set<String> {
        if (!attrPart.contains("class", ignoreCase = true)) return emptySet()
        val classRegex = Regex("""\bclass\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+))""", RegexOption.IGNORE_CASE)
        val m = classRegex.find(attrPart) ?: return emptySet()
        val raw = m.groupValues[1].ifEmpty { m.groupValues[2].ifEmpty { m.groupValues[3] } }
        return raw.split(WHITESPACE_REGEX).mapNotNull { it.trim().lowercase().takeIf { t -> t.isNotEmpty() } }.toSet()
    }

    private fun extractElementPreviewText(html: String, startAfterOpenTag: Int, tagName: String): String {
        val windowEnd = minOf(html.length, startAfterOpenTag + 1200)
        val closeIdx = html.indexOf("</$tagName", startAfterOpenTag, ignoreCase = true)
        val sliceEnd = if (closeIdx in startAfterOpenTag until windowEnd) closeIdx else windowEnd
        if (sliceEnd <= startAfterOpenTag) return ""
        val rawSlice = html.substring(startAfterOpenTag, sliceEnd)
        val withoutTags = TAG_STRIP_REGEX.replace(rawSlice, " ")
        return decodeBasicEntities(withoutTags).replace(WHITESPACE_REGEX, " ").trim()
    }

    private fun decodeBasicEntities(input: String): String {
        if (!input.contains('&')) return input
        var out = input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
        if (out.contains("&#")) {
            out = NUMERIC_ENTITY_REGEX.replace(out) { m ->
                val raw = m.groupValues[1]
                val cp = if (raw.startsWith("x", true)) {
                    raw.substring(1).toIntOrNull(16)
                } else {
                    raw.toIntOrNull(10)
                }
                if (cp != null && cp in 32..0x10FFFF) {
                    String(Character.toChars(cp))
                } else {
                    ""
                }
            }
        }
        return out
    }
}
