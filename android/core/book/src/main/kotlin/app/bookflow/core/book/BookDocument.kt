package app.bookflow.core.book

enum class BlockKind {
    PARAGRAPH,
    HEADING,
    BLOCKQUOTE,
    LIST_ITEM,
    DEFINITION,
    FIGCAPTION,
    PREFORMATTED,
    TABLE_CELL,
    DIV_PROSE,
    OTHER
}

/**
 * Single spoken utterance unit produced from the canonical document model.
 */
data class SpokenBlock(
    val blockId: String,
    val structuralPath: String,
    val text: String,
    val language: String? = null
)

/**
 * Leaf prose or structural block extracted from a parsed chapter without mutating the source.
 *
 * [blockId] is deterministically derived from normalized `chapterHref` + `structuralPath` so
 * screen rendering, read aloud, search, sharing, and export can reference the same block.
 */
data class BlockNode(
    val blockId: String,
    val elementId: String? = null,
    val structuralPath: String,
    val tagName: String,
    val kind: BlockKind,
    val headingLevel: Int? = null,
    val language: String? = null,
    val direction: String? = null,
    val isFootnoteContainer: Boolean = false,
    val openTagSpan: SourceSpan = SourceSpan.UNTRACKED,
    val closeTagSpan: SourceSpan = SourceSpan.UNTRACKED,
    val innerStartOffset: Int = -1,
    val innerEndOffset: Int = -1,
    val rawHtml: String = "",
    val visibleText: String = "",
    val spokenText: String = "",
    val hasInlineMarkup: Boolean = false,
    val hasProtectedMedia: Boolean = false,
    val footnoteRefCount: Int = 0
) {
    /**
     * Exact unmodified inner HTML slice from [source] when both opening and closing tags were
     * explicitly tracked by the parser, or `null` when tags were implicit/untracked.
     */
    fun sliceOriginalInner(source: String): String? {
        if (innerStartOffset < 0 || innerEndOffset < innerStartOffset || innerEndOffset > source.length) {
            return null
        }
        return source.substring(innerStartOffset, innerEndOffset)
    }

    /**
     * Exact unmodified outer element slice from [source] when both opening and closing tags were
     * explicitly tracked, or `null` otherwise.
     */
    fun sliceOriginalOuter(source: String): String? {
        if (!openTagSpan.isExplicit || !closeTagSpan.isExplicit) return null
        val start = openTagSpan.startOffset
        val end = closeTagSpan.endOffset
        if (start < 0 || end < start || end > source.length) return null
        return source.substring(start, end)
    }
}

/**
 * Canonical parsed representation of one chapter in BookFlow's single document pipeline.
 * The original chapter source is retained untouched in [originalSource].
 */
data class BookDocument(
    val chapterHref: String,
    val title: String?,
    val language: String?,
    val direction: String?,
    val originalSource: String,
    val blocks: List<BlockNode>,
    val parseDiagnostics: List<String> = emptyList()
) {
    private val blocksById: Map<String, BlockNode> by lazy(LazyThreadSafetyMode.NONE) {
        blocks.associateBy { it.blockId }
    }

    private val blocksByPath: Map<String, BlockNode> by lazy(LazyThreadSafetyMode.NONE) {
        blocks.associateBy { it.structuralPath }
    }

    fun findBlockById(blockId: String): BlockNode? = blocksById[blockId]

    fun findBlockByPath(structuralPath: String): BlockNode? = blocksByPath[structuralPath]

    fun findBlockByElementId(elementId: String): BlockNode? =
        if (elementId.isEmpty()) null else blocks.firstOrNull { it.elementId == elementId }

    fun extractPlainText(): String =
        blocks.asSequence()
            .map { it.visibleText }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")

    fun extractSpokenParagraphs(): List<SpokenBlock> =
        blocks.asSequence()
            .filter { it.spokenText.isNotEmpty() && !it.isFootnoteContainer }
            .map {
                SpokenBlock(
                    blockId = it.blockId,
                    structuralPath = it.structuralPath,
                    text = it.spokenText,
                    language = it.language ?: language
                )
            }
            .toList()
}
