package app.bookflow.core.book

import java.util.regex.Pattern

data class BlockOverride(
    val blockId: String? = null,
    val elementPath: String? = null,
    val originalText: String? = null,
    val editedText: String,
    val enabled: Boolean = true
)

data class TermRule(
    val original: String,
    val replacement: String,
    val caseSensitive: Boolean = false,
    val wholeWord: Boolean = true,
    val enabled: Boolean = true
)

data class EditedBlock(
    val block: BlockNode,
    val effectiveText: String,
    val effectiveSpokenText: String,
    val wasParagraphEdited: Boolean,
    val termReplacementCount: Int
)

/**
 * Result of running BookFlow's canonical single-pipeline stage sequence:
 * `Original -> Source override -> Paragraph edits -> Term rules -> Edited document`.
 */
data class EditedBookDocument(
    val source: BookDocument,
    val hasSourceOverride: Boolean,
    val blocks: List<EditedBlock>,
    val totalParagraphEdits: Int,
    val totalTermReplacements: Int
) {
    fun extractPlainText(): String =
        blocks.asSequence()
            .map { it.effectiveText }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")

    fun formatPlainText(chapterTitle: String? = null): String {
        val body = extractPlainText()
        val title = chapterTitle?.trim().orEmpty()
        if (title.isEmpty()) return body
        if (body.isEmpty()) return title
        val firstNonEmpty = blocks.firstOrNull { it.effectiveText.isNotEmpty() }?.effectiveText
        return if (firstNonEmpty != null && firstNonEmpty.equals(title, ignoreCase = true)) {
            body
        } else {
            "$title\n\n$body"
        }
    }

    /**
     * Renders the edited chapter as clean Markdown preserving heading levels, blockquotes,
     * list items, and preformatted blocks with active paragraph edits and glossary rules applied.
     */
    fun formatMarkdown(chapterTitle: String? = null): String {
        val rendered = blocks.mapNotNull { eb ->
            val text = eb.effectiveText
            if (text.isEmpty()) return@mapNotNull null
            val inBlockquote = eb.block.kind == BlockKind.BLOCKQUOTE ||
                eb.block.structuralPath.split('/').any { seg ->
                    seg.substringBefore('[').equals("blockquote", ignoreCase = true)
                }
            when {
                eb.block.kind == BlockKind.HEADING -> {
                    val lvl = (eb.block.headingLevel ?: 2).coerceIn(1, 6)
                    "${"#".repeat(lvl)} $text"
                }
                inBlockquote -> text.lines().joinToString("\n") { "> $it" }
                eb.block.kind == BlockKind.LIST_ITEM -> "- $text"
                eb.block.kind == BlockKind.PREFORMATTED -> "```\n$text\n```"
                else -> text
            }
        }
        val body = rendered.joinToString("\n\n")
        val title = chapterTitle?.trim().orEmpty()
        if (title.isEmpty()) return body
        if (body.isEmpty()) return "# $title"
        val firstNonEmpty = blocks.firstOrNull { it.effectiveText.isNotEmpty() }
        val startsWithSameTitle = firstNonEmpty != null &&
            firstNonEmpty.block.kind == BlockKind.HEADING &&
            firstNonEmpty.effectiveText.equals(title, ignoreCase = true)
        return if (startsWithSameTitle) body else "# $title\n\n$body"
    }

    fun extractSpokenParagraphs(): List<SpokenBlock> =
        blocks.asSequence()
            .filter { it.effectiveSpokenText.isNotEmpty() && !it.block.isFootnoteContainer }
            .map {
                SpokenBlock(
                    blockId = it.block.blockId,
                    structuralPath = it.block.structuralPath,
                    text = it.effectiveSpokenText,
                    language = it.block.language ?: source.language
                )
            }
            .toList()
}

/**
 * Canonical pure-Kotlin transformation pipeline for Phase 9:
 * `Original -> Source override -> Paragraph edits -> Term rules -> Edited document`.
 */
object BookPipeline {

    fun run(
        originalMarkup: String,
        chapterHref: String = "",
        sourceOverrideMarkup: String? = null,
        defaultLanguage: String? = null,
        mode: ParseMode = ParseMode.HTML5_TOLERANT,
        paragraphOverrides: List<BlockOverride> = emptyList(),
        termRules: List<TermRule> = emptyList()
    ): EditedBookDocument {
        val hasOverride = !sourceOverrideMarkup.isNullOrEmpty()
        val effectiveMarkup = sourceOverrideMarkup.takeIf { !it.isNullOrEmpty() } ?: originalMarkup
        val sourceDoc = BookDocumentParser.parse(
            rawMarkup = effectiveMarkup,
            chapterHref = chapterHref,
            defaultLanguage = defaultLanguage,
            mode = mode
        )

        val activeOverrides = paragraphOverrides.filter { it.enabled }
        val consumedIndices = BooleanArray(activeOverrides.size)
        val matchedOverrides = arrayOfNulls<BlockOverride>(sourceDoc.blocks.size)
        val normalizedBlockTexts = Array(sourceDoc.blocks.size) { idx ->
            normalizeMatchText(sourceDoc.blocks[idx].visibleText)
        }

        // Pass 1: exact blockId or structuralPath matches (skipping generic "root").
        for (bIdx in sourceDoc.blocks.indices) {
            val block = sourceDoc.blocks[bIdx]
            val blockNorm = normalizedBlockTexts[bIdx]
            var matchedIdx = -1
            for (i in activeOverrides.indices) {
                if (consumedIndices[i]) continue
                val ov = activeOverrides[i]
                if (!ov.blockId.isNullOrBlank() && ov.blockId == block.blockId) {
                    matchedIdx = i
                    break
                }
            }
            if (matchedIdx < 0) {
                for (i in activeOverrides.indices) {
                    if (consumedIndices[i]) continue
                    val ov = activeOverrides[i]
                    val path = ov.elementPath?.trim().orEmpty()
                    if (path.isNotEmpty() && path != "root" && path == block.structuralPath) {
                        val ovOrig = ov.originalText?.let(::normalizeMatchText).orEmpty()
                        if (ovOrig.isEmpty() || ovOrig == blockNorm) {
                            matchedIdx = i
                            break
                        }
                    }
                }
            }
            if (matchedIdx >= 0) {
                consumedIndices[matchedIdx] = true
                matchedOverrides[bIdx] = activeOverrides[matchedIdx]
            }
        }

        // Pass 2: single-consume normalized originalText fallback for remaining unmatched blocks.
        for (bIdx in sourceDoc.blocks.indices) {
            if (matchedOverrides[bIdx] != null) continue
            val blockNorm = normalizedBlockTexts[bIdx]
            if (blockNorm.isEmpty()) continue
            for (i in activeOverrides.indices) {
                if (consumedIndices[i]) continue
                val ov = activeOverrides[i]
                val ovOrig = ov.originalText?.let(::normalizeMatchText).orEmpty()
                if (ovOrig.isNotEmpty() && ovOrig == blockNorm) {
                    consumedIndices[i] = true
                    matchedOverrides[bIdx] = ov
                    break
                }
            }
        }

        val compiledReplacer = compileTermRules(termRules)
        var totalParaEdits = 0
        var totalTermCount = 0

        val editedBlocks = sourceDoc.blocks.mapIndexed { bIdx, block ->
            val matchedOverride = matchedOverrides[bIdx]

            val afterParagraphVisible = if (matchedOverride != null) {
                totalParaEdits++
                matchedOverride.editedText.trim()
            } else {
                block.visibleText
            }
            val afterParagraphSpoken = if (matchedOverride != null) {
                matchedOverride.editedText.trim()
            } else {
                block.spokenText
            }

            // Skip term replacement inside preformatted code blocks.
            val (finalVisible, visibleCount) = if (compiledReplacer != null && block.kind != BlockKind.PREFORMATTED) {
                compiledReplacer.replace(afterParagraphVisible)
            } else {
                afterParagraphVisible to 0
            }
            val (finalSpoken, _) = if (compiledReplacer != null && block.kind != BlockKind.PREFORMATTED) {
                if (afterParagraphSpoken == afterParagraphVisible) {
                    finalVisible to visibleCount
                } else {
                    compiledReplacer.replace(afterParagraphSpoken)
                }
            } else {
                afterParagraphSpoken to 0
            }

            totalTermCount += visibleCount
            EditedBlock(
                block = block,
                effectiveText = finalVisible,
                effectiveSpokenText = finalSpoken,
                wasParagraphEdited = matchedOverride != null,
                termReplacementCount = visibleCount
            )
        }

        return EditedBookDocument(
            source = sourceDoc,
            hasSourceOverride = hasOverride,
            blocks = editedBlocks,
            totalParagraphEdits = totalParaEdits,
            totalTermReplacements = totalTermCount
        )
    }

    private class CompiledRules(
        private val active: List<TermRule>,
        private val combinedPattern: Pattern
    ) {
        fun replace(text: String): Pair<String, Int> {
            if (text.isEmpty()) return text to 0
            val matcher = combinedPattern.matcher(text)
            var lastEnd = 0
            var count = 0
            var out: StringBuilder? = null

            while (matcher.find()) {
                var matched: TermRule? = null
                for (i in active.indices) {
                    if (matcher.start(i + 1) >= 0) {
                        matched = active[i]
                        break
                    }
                }
                if (matched == null) continue
                val sb = out ?: StringBuilder(text.length + 16).also { out = it }
                sb.append(text, lastEnd, matcher.start())
                sb.append(matched.replacement)
                lastEnd = matcher.end()
                count++
            }
            val result = out
            if (count == 0 || result == null) return text to 0
            result.append(text, lastEnd, text.length)
            return result.toString() to count
        }
    }

    private fun compileTermRules(rules: List<TermRule>): CompiledRules? {
        val active = rules
            .filter { it.enabled && it.original.isNotEmpty() && it.original != it.replacement }
            .withIndex()
            .sortedWith(compareByDescending<IndexedValue<TermRule>> { it.value.original.length }.thenBy { it.index })
            .map { it.value }
        if (active.isEmpty()) return null

        val parts = active.map { rule ->
            val escaped = Pattern.quote(rule.original)
            val prefix = if (rule.wholeWord && isWordChar(rule.original.first())) "(?<![\\p{L}\\p{N}_])" else ""
            val suffix = if (rule.wholeWord && isWordChar(rule.original.last())) "(?![\\p{L}\\p{N}_])" else ""
            val caseFlag = if (rule.caseSensitive) "(?-i:$escaped)" else "(?i:$escaped)"
            "($prefix$caseFlag$suffix)"
        }
        return CompiledRules(active, Pattern.compile(parts.joinToString("|"), Pattern.UNICODE_CASE))
    }

    private val MULTI_WS_REGEX = Regex("[\\s\\u00A0]+")

    private fun normalizeMatchText(text: String): String =
        text.replace(MULTI_WS_REGEX, " ").trim()

    private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '_'
}
