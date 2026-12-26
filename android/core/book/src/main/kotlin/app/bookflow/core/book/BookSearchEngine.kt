package app.bookflow.core.book

/**
 * Individual matched occurrence snippet inside a chapter returned by [BookSearchEngine.searchChapter].
 */
data class SearchMatchSnippet(
    val fragmentId: String?,
    val snippet: String,
    val matchStart: Int,
    val matchEnd: Int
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
    val occurrences: List<SearchMatchSnippet> = emptyList()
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
        maxSnippetsPerChapter: Int = DEFAULT_MAX_SNIPPETS_PER_CHAPTER
    ): ChapterSearchHit? {
        val needle = query.trim()
        if (needle.isEmpty()) return null

        val ignoreCase = !caseSensitive
        val snippetCap = maxSnippetsPerChapter.coerceAtLeast(1)
        var totalCount = 0
        var firstFragmentId: String? = null
        var firstSnippet: String? = null
        var firstMatchStart = 0
        var firstMatchEnd = 0
        val occurrences = ArrayList<SearchMatchSnippet>()

        for (edited in document.blocks) {
            val text = edited.effectiveText
            if (text.isEmpty()) continue
            val fragId = edited.block.elementId?.takeIf { it.isNotBlank() }

            var scan = text.indexOf(needle, startIndex = 0, ignoreCase = ignoreCase)
            while (scan >= 0) {
                val end = scan + needle.length
                val prevOk = !wholeWord || scan == 0 || !isWordChar(text[scan - 1])
                val nextOk = !wholeWord || end >= text.length || !isWordChar(text[end])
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

                        if (firstSnippet == null) {
                            firstFragmentId = fragId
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
                                    matchEnd = hlEnd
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
            occurrences = occurrences
        )
    }

    fun countOccurrencesInChapter(
        document: EditedBookDocument,
        term: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Int = searchChapter(
        document = document,
        query = term,
        caseSensitive = caseSensitive,
        wholeWord = wholeWord,
        maxSnippetsPerChapter = 1
    )?.matchCount ?: 0

    /**
     * Finds every match range of [query] inside [snippet] respecting [caseSensitive] and
     * [wholeWord] rules so UI snippets can highlight all visible occurrences cleanly.
     */
    fun findSnippetHighlightRanges(
        snippet: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): List<IntRange> {
        val needle = query.trim()
        if (snippet.isEmpty() || needle.isEmpty()) return emptyList()
        val ignoreCase = !caseSensitive
        val ranges = ArrayList<IntRange>()
        var scan = snippet.indexOf(needle, startIndex = 0, ignoreCase = ignoreCase)
        while (scan >= 0) {
            val end = scan + needle.length
            val prevOk = !wholeWord || scan == 0 || !isWordChar(snippet[scan - 1])
            val nextOk = !wholeWord || end >= snippet.length || !isWordChar(snippet[end])
            if (prevOk && nextOk) {
                ranges.add(scan until end)
                scan = snippet.indexOf(needle, startIndex = end, ignoreCase = ignoreCase)
            } else {
                scan = snippet.indexOf(needle, startIndex = scan + 1, ignoreCase = ignoreCase)
            }
        }
        return ranges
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
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return ""
        val scopeLabel = if (currentChapterOnly) "this chapter" else "this book"
        if (totalHits <= 0 || chapterCount <= 0) {
            return "No \"$cleanQuery\" found in $scopeLabel"
        }
        val hitWord = if (totalHits == 1) "match" else "matches"
        return if (currentChapterOnly) {
            "$totalHits $hitWord for \"$cleanQuery\" in this chapter"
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
        maxMatches: Int = 200
    ): List<BlockReplaceCandidate> {
        val needle = query.trim()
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
                val prevOk = !wholeWord || hit == 0 || !isWordChar(sourceText[hit - 1])
                val nextOk = !wholeWord || end >= sourceText.length || !isWordChar(sourceText[end])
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

    private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '_'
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
