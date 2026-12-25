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
}
