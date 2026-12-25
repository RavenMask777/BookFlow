package app.bookflow.core.book

/**
 * Source span inside the original, unmodified chapter markup.
 * Offsets are 0-based UTF-16 indices (matching Kotlin/Java [String] indexing);
 * line and column numbers are 1-based.
 */
data class SourceSpan(
    val startOffset: Int,
    val endOffset: Int,
    val startLine: Int,
    val startColumn: Int,
    val endLine: Int,
    val endColumn: Int,
    val isTracked: Boolean,
    val isImplicit: Boolean
) {
    /**
     * Returns the exact unmodified substring from [source] when this span is explicitly tracked
     * and falls within bounds, or `null` for untracked / parser-synthesized ranges.
     */
    fun slice(source: String): String? {
        if (!isTracked || isImplicit) return null
        if (startOffset < 0 || endOffset < startOffset || endOffset > source.length) return null
        return source.substring(startOffset, endOffset)
    }

    val isExplicit: Boolean
        get() = isTracked && !isImplicit && startOffset >= 0 && endOffset >= startOffset

    companion object {
        val UNTRACKED = SourceSpan(
            startOffset = -1,
            endOffset = -1,
            startLine = -1,
            startColumn = -1,
            endLine = -1,
            endColumn = -1,
            isTracked = false,
            isImplicit = false
        )
    }
}
