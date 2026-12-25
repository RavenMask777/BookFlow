package app.bookflow.core.book

/**
 * First-match summary for a chapter searched through BookFlow's canonical `:core:book` pipeline.
 */
data class ChapterSearchHit(
    val matchCount: Int,
    val firstFragmentId: String?,
    val snippet: String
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

    fun searchChapter(
        document: EditedBookDocument,
        query: String,
        caseSensitive: Boolean = false,
        snippetBefore: Int = 36,
        snippetAfter: Int = 72
    ): ChapterSearchHit? {
        val needle = query.trim()
        if (needle.isEmpty()) return null

        val ignoreCase = !caseSensitive
        var totalCount = 0
        var firstFragmentId: String? = null
        var firstSnippet: String? = null

        for (edited in document.blocks) {
            val text = edited.effectiveText
            if (text.isEmpty()) continue
            var scan = text.indexOf(needle, startIndex = 0, ignoreCase = ignoreCase)
            if (scan < 0) continue

            if (firstSnippet == null) {
                firstFragmentId = edited.block.elementId?.takeIf { it.isNotBlank() }
                val start = (scan - snippetBefore).coerceAtLeast(0)
                val end = (scan + needle.length + snippetAfter).coerceAtMost(text.length)
                firstSnippet = (if (start > 0) "…" else "") +
                    text.substring(start, end) +
                    (if (end < text.length) "…" else "")
            }

            while (scan >= 0) {
                totalCount++
                scan = text.indexOf(needle, startIndex = scan + needle.length, ignoreCase = ignoreCase)
            }
        }

        if (totalCount == 0 || firstSnippet == null) return null
        return ChapterSearchHit(
            matchCount = totalCount,
            firstFragmentId = firstFragmentId,
            snippet = firstSnippet
        )
    }

    fun countOccurrencesInChapter(
        document: EditedBookDocument,
        term: String,
        caseSensitive: Boolean = false
    ): Int = searchChapter(document, term, caseSensitive = caseSensitive)?.matchCount ?: 0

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
