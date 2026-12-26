package app.bookflow.core.book

import java.util.Locale

/**
 * Pure, zero-network prompt preset definition for sharing selections or chapters to external AI apps.
 */
enum class AiSharePromptPreset(
    val id: String,
    val label: String,
    val selectionInstruction: String,
    val chapterInstruction: String
) {
    NONE(
        id = "none",
        label = "None",
        selectionInstruction = "",
        chapterInstruction = ""
    ),
    SUMMARIZE(
        id = "summarize",
        label = "Summarize",
        selectionInstruction = "Summarize the key meaning of this passage clearly in a few bullet points.",
        chapterInstruction = "Summarize the key events, characters, and plot developments of this chapter clearly."
    ),
    RETRANSLATE(
        id = "retranslate",
        label = "Retranslate",
        selectionInstruction = "Smooth out awkward phrasing in this passage so it reads naturally while preserving all proper names and tone.",
        chapterInstruction = "Smooth out awkward phrasing and retranslate this chapter naturally while preserving all character names, terms, and tone."
    ),
    FIX_GRAMMAR(
        id = "fix_grammar",
        label = "Fix Grammar",
        selectionInstruction = "Fix grammar, punctuation, and typos in this passage while keeping the author's voice intact. Do not summarize.",
        chapterInstruction = "Fix grammar, punctuation, and typos in this chapter while keeping the author's voice intact. Do not summarize."
    ),
    EXPLAIN(
        id = "explain",
        label = "Explain",
        selectionInstruction = "Explain this passage, including any idioms, jargon, or cultural context, in plain language.",
        chapterInstruction = "Explain any confusing passages, idioms, or cultural references in this chapter simply."
    ),
    GLOSSARY(
        id = "glossary",
        label = "Glossary",
        selectionInstruction = "Identify any proper nouns, titles, or special terms in this passage and list consistent spellings.",
        chapterInstruction = "List recurring proper nouns, titles, and special terms from this chapter with suggested consistent spellings."
    ),
    CUSTOM(
        id = "custom",
        label = "Custom",
        selectionInstruction = "",
        chapterInstruction = ""
    );

    companion object {
        fun fromId(id: String?): AiSharePromptPreset {
            val clean = id?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return entries.firstOrNull { it.id == clean } ?: NONE
        }
    }
}

/**
 * Pure Kotlin helper for building deterministic AI share payloads, chapter metadata summaries,
 * and safe cache filenames without any network calls or Android dependencies.
 */
object AiSharePromptBuilder {

    private val WORD_SPLIT_REGEX = Regex("\\s+")
    private val UNSAFE_FILE_CHARS_REGEX = Regex("[^\\p{L}\\p{N}_-]+")

    fun resolveInstruction(
        preset: AiSharePromptPreset,
        isChapter: Boolean,
        customPrompt: String = ""
    ): String = when (preset) {
        AiSharePromptPreset.NONE -> ""
        AiSharePromptPreset.CUSTOM -> customPrompt.trim()
        else -> if (isChapter) preset.chapterInstruction else preset.selectionInstruction
    }

    /**
     * Wraps a selected excerpt with the chosen instruction and optional book/chapter context.
     */
    fun buildSelectionPayload(
        selectedText: String,
        preset: AiSharePromptPreset,
        customPrompt: String = "",
        bookTitle: String? = null,
        chapterTitle: String? = null
    ): String {
        val text = selectedText.trim()
        if (text.isEmpty()) return ""
        val instruction = resolveInstruction(preset, isChapter = false, customPrompt = customPrompt)
        if (instruction.isEmpty()) return text

        val header = buildContextHeader(bookTitle, chapterTitle)
        return buildString {
            append(instruction)
            if (header.isNotEmpty()) {
                append("\n\n")
                append(header)
            }
            append("\n\n\"\"\"\n")
            append(text)
            append("\n\"\"\"")
        }
    }

    /**
     * Builds the instruction text attached alongside a chapter file (or copied to clipboard).
     */
    fun buildChapterPromptText(
        preset: AiSharePromptPreset,
        customPrompt: String = "",
        bookTitle: String? = null,
        chapterTitle: String? = null
    ): String {
        val instruction = resolveInstruction(preset, isChapter = true, customPrompt = customPrompt)
        if (instruction.isEmpty()) return ""
        val header = buildContextHeader(bookTitle, chapterTitle)
        return if (header.isNotEmpty()) "$instruction\n\n$header" else instruction
    }

    /**
     * Builds a complete copy-pasteable payload containing the instruction plus full chapter body.
     */
    fun buildInlineChapterCopyPayload(
        chapterBody: String,
        preset: AiSharePromptPreset,
        customPrompt: String = "",
        bookTitle: String? = null,
        chapterTitle: String? = null
    ): String {
        val body = chapterBody.trim()
        if (body.isEmpty()) return ""
        val prompt = buildChapterPromptText(preset, customPrompt, bookTitle, chapterTitle)
        if (prompt.isEmpty()) return body
        return "$prompt\n\n\"\"\"\n$body\n\"\"\""
    }

    private fun buildContextHeader(bookTitle: String?, chapterTitle: String?): String {
        val book = bookTitle?.trim().orEmpty()
        val ch = chapterTitle?.trim().orEmpty()
        return when {
            book.isNotEmpty() && ch.isNotEmpty() -> "Source: $book — $ch"
            book.isNotEmpty() -> "Source: $book"
            ch.isNotEmpty() -> "Chapter: $ch"
            else -> ""
        }
    }

    fun countWords(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(WORD_SPLIT_REGEX).count { it.isNotEmpty() }
    }

    /**
     * Rough token estimate (~1.33 tokens per English word, clamped cleanly against char length).
     */
    fun estimateTokens(text: String): Int {
        if (text.isBlank()) return 0
        val byWords = (countWords(text) * 4 + 2) / 3
        val byChars = (text.length + 3) / 4
        return maxOf(byWords, byChars)
    }

    fun formatByteSize(bytes: Long): String = when {
        bytes < 1024L -> "${bytes.coerceAtLeast(0L)} B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }

    /**
     * Formats a concise chapter readiness summary line for the share dialog.
     */
    fun formatChapterShareSummary(
        wordCount: Int,
        approxTokens: Int,
        paragraphEdits: Int,
        termReplacements: Int
    ): String {
        val wordsLabel = "${formatGroupedInt(wordCount)} ${if (wordCount == 1) "word" else "words"}"
        val tokensLabel = "~${formatGroupedInt(approxTokens)} tokens"
        val editsParts = mutableListOf<String>()
        if (paragraphEdits > 0) {
            editsParts.add("$paragraphEdits paragraph ${if (paragraphEdits == 1) "edit" else "edits"}")
        }
        if (termReplacements > 0) {
            editsParts.add("$termReplacements glossary ${if (termReplacements == 1) "replacement" else "replacements"}")
        }
        val editsLabel = if (editsParts.isEmpty()) "Original text" else editsParts.joinToString(", ") + " applied"
        return "$wordsLabel · $tokensLabel · $editsLabel"
    }

    private fun formatGroupedInt(value: Int): String =
        String.format(Locale.US, "%,d", value.coerceAtLeast(0))

    /**
     * Produces a safe, readable filename stem supporting Unicode titles while blocking path chars.
     */
    fun sanitizeShareFilename(bookTitle: String, chapterIndex: Int, extension: String): String {
        val cleaned = bookTitle
            .trim()
            .replace(UNSAFE_FILE_CHARS_REGEX, "_")
            .trim('_')
            .take(40)
            .ifBlank { "chapter" }
        val ext = extension.trim().trimStart('.').lowercase(Locale.ROOT).ifBlank { "txt" }
        val chNum = (chapterIndex + 1).coerceAtLeast(1)
        return "${cleaned}_ch$chNum.$ext"
    }
}
