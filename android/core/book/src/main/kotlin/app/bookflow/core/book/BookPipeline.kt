package app.bookflow.core.book

import java.util.regex.Pattern

data class BlockOverride(
    val blockId: String? = null,
    val elementPath: String? = null,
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
        val effectiveMarkup = if (hasOverride) sourceOverrideMarkup!! else originalMarkup
        val sourceDoc = BookDocumentParser.parse(
            rawMarkup = effectiveMarkup,
            chapterHref = chapterHref,
            defaultLanguage = defaultLanguage,
            mode = mode
        )

        val activeOverridesById = HashMap<String, BlockOverride>()
        val activeOverridesByPath = HashMap<String, BlockOverride>()
        for (override in paragraphOverrides) {
            if (!override.enabled) continue
            override.blockId?.takeIf { it.isNotBlank() }?.let { activeOverridesById[it] = override }
            override.elementPath?.takeIf { it.isNotBlank() }?.let { activeOverridesByPath[it] = override }
        }

        val compiledReplacer = compileTermRules(termRules)
        var totalParaEdits = 0
        var totalTermCount = 0

        val editedBlocks = sourceDoc.blocks.map { block ->
            val matchedOverride = activeOverridesById[block.blockId]
                ?: activeOverridesByPath[block.structuralPath]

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
            if (count == 0 || out == null) return text to 0
            out!!.append(text, lastEnd, text.length)
            return out!!.toString() to count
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

    private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '_'
}
