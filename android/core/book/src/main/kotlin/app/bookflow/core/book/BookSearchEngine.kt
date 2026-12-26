package app.bookflow.core.book

/**
 * Individual matched occurrence snippet inside a chapter returned by [BookSearchEngine.searchChapter].
 */
data class SearchMatchSnippet(
    val fragmentId: String?,
    val snippet: String,
    val matchStart: Int,
    val matchEnd: Int,
    val structuralPath: String = "",
    val quoteExact: String = ""
)

/**
 * Match summary for a chapter searched through BookFlow's canonical `:core:book` pipeline.
 */
data class ChapterSearchHit(
    val matchCount: Int,
    val firstFragmentId: String?,
    val snippet: String,
    val matchStartInSnippet: Int = 0,
    val matchEndInSnippet: Int = 0,
    val occurrences: List<SearchMatchSnippet> = emptyList(),
    val firstStructuralPath: String = "",
    val firstQuoteExact: String = ""
)

/**
 * Pure-Kotlin search helper operating directly on an [EditedBookDocument].
 *
 * Searching the canonical edited document guarantees:
 * - `<head>`, `<title>`, `<style>`, `<script>`, and `<svg>` source text are never searched.
 * - Inline tags (`<em>`, `<strong>`, `<span>`) join cleanly so words match across formatting.
 * - HTML entities are decoded before matching.
 * - Active paragraph edits and term rules match what the reader sees on screen.
 */
object BookSearchEngine {

    const val DEFAULT_MAX_CHAPTER_RESULTS: Int = 200
    const val DEFAULT_MAX_SNIPPETS_PER_CHAPTER: Int = 6
    const val DEFAULT_MAX_RECENT_SEARCHES: Int = 6

    fun searchChapter(
        document: EditedBookDocument,
        query: String,
        caseSensitive: Boolean = false,
        snippetBefore: Int = 36,
        snippetAfter: Int = 72,
        wholeWord: Boolean = false,
        maxSnippetsPerChapter: Int = DEFAULT_MAX_SNIPPETS_PER_CHAPTER,
        preserveWhitespace: Boolean = false
    ): ChapterSearchHit? {
        val needle = if (preserveWhitespace) query else query.trim()
        if (needle.isEmpty()) return null

        val ignoreCase = !caseSensitive
        val snippetCap = maxSnippetsPerChapter.coerceAtLeast(1)
        var totalCount = 0
        var firstFragmentId: String? = null
        var firstStructuralPath = ""
        var firstQuoteExact = ""
        var firstSnippet: String? = null
        var firstMatchStart = 0
        var firstMatchEnd = 0
        val occurrences = ArrayList<SearchMatchSnippet>()

        for (edited in document.blocks) {
            val text = edited.effectiveText
            if (text.isEmpty()) continue
            val fragId = edited.block.elementId?.takeIf { it.isNotBlank() }
            val structPath = edited.block.structuralPath

            var scan = text.indexOf(needle, startIndex = 0, ignoreCase = ignoreCase)
            while (scan >= 0) {
                val end = scan + needle.length
                val prevOk = !wholeWord || isWordBoundaryBefore(text, scan)
                val nextOk = !wholeWord || isWordBoundaryAfter(text, end)
                if (prevOk && nextOk) {
                    totalCount++
                    if (firstSnippet == null || occurrences.size < snippetCap) {
                        val snStart = (scan - snippetBefore).coerceAtLeast(0)
                        val snEnd = (end + snippetAfter).coerceAtMost(text.length)
                        val prefix = if (snStart > 0) "…" else ""
                        val suffix = if (snEnd < text.length) "…" else ""
                        val builtSnippet = prefix + text.substring(snStart, snEnd) + suffix
                        val hlStart = prefix.length + (scan - snStart)
                        val hlEnd = (hlStart + needle.length).coerceAtMost(builtSnippet.length)
                        val exact = text.substring(scan, end)

                        if (firstSnippet == null) {
                            firstFragmentId = fragId
                            firstStructuralPath = structPath
                            firstQuoteExact = exact
                            firstSnippet = builtSnippet
                            firstMatchStart = hlStart
                            firstMatchEnd = hlEnd
                        }
                        if (occurrences.size < snippetCap) {
                            occurrences.add(
                                SearchMatchSnippet(
                                    fragmentId = fragId,
                                    snippet = builtSnippet,
                                    matchStart = hlStart,
                                    matchEnd = hlEnd,
                                    structuralPath = structPath,
                                    quoteExact = exact
                                )
                            )
                        }
                    }
                    scan = text.indexOf(needle, startIndex = end, ignoreCase = ignoreCase)
                } else {
                    scan = text.indexOf(needle, startIndex = scan + 1, ignoreCase = ignoreCase)
                }
            }
        }

        if (totalCount == 0 || firstSnippet == null) return null
        return ChapterSearchHit(
            matchCount = totalCount,
            firstFragmentId = firstFragmentId,
            snippet = firstSnippet,
            matchStartInSnippet = firstMatchStart,
            matchEndInSnippet = firstMatchEnd,
            occurrences = occurrences,
            firstStructuralPath = firstStructuralPath,
            firstQuoteExact = firstQuoteExact
        )
    }

    fun countOccurrencesInChapter(
        document: EditedBookDocument,
        term: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false,
        preserveWhitespace: Boolean = false
    ): Int = searchChapter(
        document = document,
        query = term,
        caseSensitive = caseSensitive,
        wholeWord = wholeWord,
        maxSnippetsPerChapter = 1,
        preserveWhitespace = preserveWhitespace
    )?.matchCount ?: 0

    /**
     * Finds every match range of [query] inside [snippet] respecting [caseSensitive] and
     * [wholeWord] rules. Always includes [guaranteedRange] (when valid) and guards secondary
     * whole-word hits against clipped leading/trailing ellipsis boundaries (`V219-3`).
     */
    fun findSnippetHighlightRanges(
        snippet: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false,
        guaranteedRange: IntRange? = null,
        preserveWhitespace: Boolean = false
    ): List<IntRange> {
        val needle = if (preserveWhitespace) query else query.trim()
        if (snippet.isEmpty()) return emptyList()
        val ranges = ArrayList<IntRange>()
        val validGuaranteed = guaranteedRange?.let { r ->
            val s = r.first
            val e = r.last + 1
            if (s in 0 until snippet.length && e in (s + 1)..snippet.length) s until e else null
        }
        if (validGuaranteed != null) {
            ranges.add(validGuaranteed)
        }
        if (needle.isNotEmpty()) {
            val ignoreCase = !caseSensitive
            val clippedStart = snippet.startsWith("…")
            val clippedEnd = snippet.endsWith("…")
            var scan = snippet.indexOf(needle, startIndex = 0, ignoreCase = ignoreCase)
            while (scan >= 0) {
                val end = scan + needle.length
                val touchesClippedStart = wholeWord && clippedStart && scan == 1
                val touchesClippedEnd = wholeWord && clippedEnd && end == snippet.length - 1
                val prevOk = !wholeWord || (!touchesClippedStart && isWordBoundaryBefore(snippet, scan))
                val nextOk = !wholeWord || (!touchesClippedEnd && isWordBoundaryAfter(snippet, end))
                if (prevOk && nextOk) {
                    val candidate = scan until end
                    if (validGuaranteed == null || candidate.last < validGuaranteed.first || candidate.first > validGuaranteed.last) {
                        ranges.add(candidate)
                    }
                    scan = snippet.indexOf(needle, startIndex = end, ignoreCase = ignoreCase)
                } else {
                    scan = snippet.indexOf(needle, startIndex = scan + 1, ignoreCase = ignoreCase)
                }
            }
        }
        return ranges.sortedBy { it.first }
    }

    /**
     * Formats a concise, human-readable summary for the reader search bar.
     */
    fun formatSearchScopeSummary(
        query: String,
        totalHits: Int,
        chapterCount: Int,
        currentChapterOnly: Boolean = false,
        truncated: Boolean = false
    ): String {
        val cleanQuery = if (query.isBlank()) "" else query.trim()
        if (cleanQuery.isEmpty() && query.isEmpty()) return ""
        val displayQuery = cleanQuery.ifEmpty { query }
        val scopeLabel = if (currentChapterOnly) "this chapter" else "this book"
        if (totalHits <= 0 || chapterCount <= 0) {
            return "No \"$displayQuery\" found in $scopeLabel"
        }
        val hitWord = if (totalHits == 1) "match" else "matches"
        return if (currentChapterOnly) {
            "$totalHits $hitWord for \"$displayQuery\" in this chapter"
        } else {
            val chWord = if (chapterCount == 1) "chapter" else "chapters"
            val plus = if (truncated) "+" else ""
            "$totalHits$plus $hitWord across $chapterCount$plus $chWord"
        }
    }

    /**
     * Prepends [query] to [history] after trimming, case-insensitively deduplicating, and capping
     * length at [maxItems].
     */
    fun pushRecentSearch(
        history: List<String>,
        query: String,
        maxItems: Int = DEFAULT_MAX_RECENT_SEARCHES
    ): List<String> {
        val clean = query.trim()
        if (clean.isEmpty() || maxItems <= 0) return history.take(maxItems.coerceAtLeast(0))
        val out = ArrayList<String>(maxItems)
        out.add(clean)
        for (item in history) {
            val trimmed = item.trim()
            if (trimmed.isEmpty() || trimmed.equals(clean, ignoreCase = true)) continue
            out.add(trimmed)
            if (out.size >= maxItems) break
        }
        return out
    }

    /**
     * Scans a single parsed chapter for Book-wide Find & Replace hits while preserving each
     * matching block's exact body-relative [BlockNode.structuralPath].
     *
     * Matches against each block's pre-term-rule source text (`block.visibleText`) so every
     * produced edit record matches both live WebView rendering and `BookPipeline` cleanly without
     * fighting glossary term rules.
     */
    fun findReplaceCandidates(
        document: EditedBookDocument,
        query: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false,
        maxMatches: Int = 200,
        preserveWhitespace: Boolean = false
    ): List<BlockReplaceCandidate> {
        val needle = if (preserveWhitespace) query else query.trim()
        if (needle.isEmpty() || maxMatches <= 0) return emptyList()

        val ignoreCase = !caseSensitive
        val results = ArrayList<BlockReplaceCandidate>()
        val seenParaCounts = HashMap<String, Int>()

        for (edited in document.blocks) {
            if (results.size >= maxMatches) break
            // Source text stored in ParagraphEditRecord.originalText is always the block's pre-term text.
            val sourceText = edited.block.visibleText
            if (sourceText.isEmpty()) continue
            val occIdx = seenParaCounts[sourceText] ?: 0
            seenParaCounts[sourceText] = occIdx + 1

            var hit = sourceText.indexOf(needle, startIndex = 0, ignoreCase = ignoreCase)
            while (hit >= 0) {
                val end = hit + needle.length
                val prevOk = !wholeWord || isWordBoundaryBefore(sourceText, hit)
                val nextOk = !wholeWord || isWordBoundaryAfter(sourceText, end)
                if (prevOk && nextOk) {
                    val snStart = (hit - 38).coerceAtLeast(0)
                    val snEnd = (end + 38).coerceAtMost(sourceText.length)
                    val prefix = if (snStart > 0) "…" else ""
                    val suffix = if (snEnd < sourceText.length) "…" else ""
                    results.add(
                        BlockReplaceCandidate(
                            blockId = edited.block.blockId,
                            structuralPath = edited.block.structuralPath,
                            originalText = sourceText,
                            matchedText = sourceText.substring(hit, end),
                            previewSnippet = "$prefix${sourceText.substring(snStart, snEnd)}$suffix",
                            occurrenceIndex = occIdx,
                            matchOffset = hit
                        )
                    )
                    break // One entry per block so paragraph edits map 1:1.
                }
                hit = sourceText.indexOf(needle, startIndex = hit + 1, ignoreCase = ignoreCase)
            }
        }
        return results
    }

    internal fun isWordCodePoint(cp: Int): Boolean {
        if (cp == '_'.code || Character.isLetterOrDigit(cp)) return true
        return when (Character.getType(cp).toByte()) {
            Character.NON_SPACING_MARK,
            Character.COMBINING_SPACING_MARK,
            Character.ENCLOSING_MARK -> true
            else -> false
        }
    }

    private fun isWordBoundaryBefore(text: String, index: Int): Boolean =
        index <= 0 || !isWordCodePoint(Character.codePointBefore(text, index))

    private fun isWordBoundaryAfter(text: String, endIndex: Int): Boolean =
        endIndex >= text.length || !isWordCodePoint(Character.codePointAt(text, endIndex))

    private fun isWordChar(ch: Char): Boolean = isWordCodePoint(ch.code)
}

/**
 * Exact-path match returned by [BookSearchEngine.findReplaceCandidates] for non-destructive
 * bulk paragraph edits.
 */
data class BlockReplaceCandidate(
    val blockId: String,
    val structuralPath: String,
    val originalText: String,
    val matchedText: String,
    val previewSnippet: String,
    val occurrenceIndex: Int,
    val matchOffset: Int
)
