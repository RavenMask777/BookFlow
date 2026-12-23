package app.bookflow.core.epub

/**
 * Pure threshold-based planner for Phase 6 spine chunking (Z-4).
 *
 * Oversized XHTML spine documents degrade WebView layout and pagination latency.
 * This planner computes deterministic chunk boundaries along safe block tags without
 * mutating the live archive or breaking existing durable anchors.
 */
data class SpineChunkSpec(
    val sourceSpineIndex: Int,
    val chunkIndex: Int,
    val startCharOffset: Int,
    val endCharOffset: Int,
    val estimatedBytes: Int
)

data class SpineChunkPlan(
    val sourceSpineIndex: Int,
    val totalChars: Int,
    val chunks: List<SpineChunkSpec>
) {
    val requiresSplitting: Boolean get() = chunks.size > 1
}

object SpineChunkPlanner {
    const val DEFAULT_SPLIT_THRESHOLD_CHARS: Int = 180_000
    const val DEFAULT_TARGET_CHUNK_CHARS: Int = 96_000

    private val SAFE_BOUNDARY_CLOSE_TAGS = listOf("</p>", "</div>", "</section>", "</article>", "</blockquote>", "</li>")

    fun planChapter(
        spineIndex: Int,
        xhtml: String,
        splitThresholdChars: Int = DEFAULT_SPLIT_THRESHOLD_CHARS,
        targetChunkChars: Int = DEFAULT_TARGET_CHUNK_CHARS
    ): SpineChunkPlan {
        val len = xhtml.length
        if (len == 0) {
            return SpineChunkPlan(
                sourceSpineIndex = spineIndex,
                totalChars = 0,
                chunks = listOf(SpineChunkSpec(spineIndex, 0, 0, 0, 0))
            )
        }
        val safeThreshold = splitThresholdChars.coerceAtLeast(4_096)
        val safeTarget = targetChunkChars.coerceIn(2_048, safeThreshold)
        if (len <= safeThreshold) {
            return SpineChunkPlan(
                sourceSpineIndex = spineIndex,
                totalChars = len,
                chunks = listOf(
                    SpineChunkSpec(
                        sourceSpineIndex = spineIndex,
                        chunkIndex = 0,
                        startCharOffset = 0,
                        endCharOffset = len,
                        estimatedBytes = xhtml.toByteArray(Charsets.UTF_8).size
                    )
                )
            )
        }

        val chunks = mutableListOf<SpineChunkSpec>()
        var cursor = 0
        var chunkIdx = 0
        while (cursor < len) {
            val remaining = len - cursor
            if (remaining <= safeThreshold) {
                val slice = xhtml.substring(cursor, len)
                chunks.add(
                    SpineChunkSpec(
                        sourceSpineIndex = spineIndex,
                        chunkIndex = chunkIdx,
                        startCharOffset = cursor,
                        endCharOffset = len,
                        estimatedBytes = slice.toByteArray(Charsets.UTF_8).size
                    )
                )
                break
            }

            val idealEnd = (cursor + safeTarget).coerceAtMost(len)
            val searchEnd = (cursor + safeThreshold).coerceAtMost(len)
            val splitAt = findSafeBlockBoundary(xhtml, idealEnd, searchEnd) ?: idealEnd
            val end = splitAt.coerceIn(cursor + 1, len)
            val slice = xhtml.substring(cursor, end)
            chunks.add(
                SpineChunkSpec(
                    sourceSpineIndex = spineIndex,
                    chunkIndex = chunkIdx,
                    startCharOffset = cursor,
                    endCharOffset = end,
                    estimatedBytes = slice.toByteArray(Charsets.UTF_8).size
                )
            )
            cursor = end
            chunkIdx++
        }

        return SpineChunkPlan(
            sourceSpineIndex = spineIndex,
            totalChars = len,
            chunks = chunks
        )
    }

    private fun findSafeBlockBoundary(xhtml: String, fromIndex: Int, toIndex: Int): Int? {
        var best = -1
        for (tag in SAFE_BOUNDARY_CLOSE_TAGS) {
            val found = xhtml.indexOf(tag, startIndex = fromIndex, ignoreCase = true)
            if (found in fromIndex until toIndex) {
                val candidate = found + tag.length
                if (best == -1 || candidate < best) {
                    best = candidate
                }
            }
        }
        return if (best > 0) best else null
    }
}
