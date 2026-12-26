package app.bookflow.core.book

import java.util.Locale

data class ReplacePreview(
    val beforeSnippet: String,
    val afterSnippet: String,
    val occurrenceCount: Int,
    val changed: Boolean
)

data class ReplaceApplyOutcome(
    val updatedText: String,
    val replacementCount: Int
)

/**
 * Pure Kotlin, zero-network helper for safe literal book-wide find & replace,
 * smart case preservation, occurrence counting, and before/after context previews.
 */
object BookReplaceEngine {

    fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '_'

    fun buildPattern(
        query: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Regex? {
        val needle = query.trim()
        if (needle.isEmpty()) return null
        val escaped = Regex.escape(needle)
        val prefix = if (wholeWord && isWordChar(needle.first())) "(?<![\\p{L}\\p{N}_])" else ""
        val suffix = if (wholeWord && isWordChar(needle.last())) "(?![\\p{L}\\p{N}_])" else ""
        val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
        return Regex("$prefix$escaped$suffix", opts)
    }

    fun countOccurrences(
        text: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Int {
        if (text.isEmpty()) return 0
        val regex = buildPattern(query, caseSensitive, wholeWord) ?: return 0
        return regex.findAll(text).count()
    }

    fun adaptCase(matched: String, replacement: String): String {
        if (replacement.isEmpty() || matched.isEmpty()) return replacement
        val matchedLetters = matched.filter { it.isLetter() }
        if (matchedLetters.isEmpty()) return replacement

        if (matchedLetters.length >= 2 && matchedLetters.all { it.isUpperCase() }) {
            return replacement.uppercase(Locale.ROOT)
        }
        val firstLetter = matchedLetters.first()
        val restLower = matchedLetters.drop(1).all { it.isLowerCase() }
        if (firstLetter.isUpperCase() && restLower) {
            val idx = replacement.indexOfFirst { it.isLetter() }
            if (idx < 0) return replacement
            val upper = replacement[idx].uppercaseChar()
            return replacement.substring(0, idx) + upper + replacement.substring(idx + 1)
        }
        val hasInternalUpper = replacement.drop(1).any { it.isUpperCase() }
        if (matchedLetters.all { it.isLowerCase() } && !hasInternalUpper) {
            return replacement.lowercase(Locale.ROOT)
        }
        return replacement
    }

    fun applyReplacement(
        text: String,
        query: String,
        replacement: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false,
        preserveCase: Boolean = false
    ): ReplaceApplyOutcome {
        if (text.isEmpty()) return ReplaceApplyOutcome(text, 0)
        val regex = buildPattern(query, caseSensitive, wholeWord) ?: return ReplaceApplyOutcome(text, 0)
        var count = 0
        val updated = regex.replace(text) { match ->
            count++
            if (preserveCase && !caseSensitive) {
                adaptCase(match.value, replacement)
            } else {
                replacement
            }
        }
        return ReplaceApplyOutcome(updatedText = updated, replacementCount = count)
    }

    fun buildBeforeAfterPreview(
        baseText: String,
        query: String,
        replacement: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false,
        preserveCase: Boolean = false,
        contextChars: Int = 34
    ): ReplacePreview {
        val regex = buildPattern(query, caseSensitive, wholeWord)
            ?: return ReplacePreview("", "", 0, false)
        val firstMatch = regex.find(baseText)
            ?: return ReplacePreview("", "", 0, false)
        val totalCount = regex.findAll(baseText).count()

        val ctx = contextChars.coerceAtLeast(10)
        val start = (firstMatch.range.first - ctx).coerceAtLeast(0)
        val end = (firstMatch.range.last + 1 + ctx).coerceAtMost(baseText.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < baseText.length) "…" else ""
        val beforeWindow = baseText.substring(start, end)
        val afterOutcome = applyReplacement(
            text = beforeWindow,
            query = query,
            replacement = replacement,
            caseSensitive = caseSensitive,
            wholeWord = wholeWord,
            preserveCase = preserveCase
        )
        val beforeSnippet = "$prefix$beforeWindow$suffix"
        val afterSnippet = "$prefix${afterOutcome.updatedText}$suffix"
        return ReplacePreview(
            beforeSnippet = beforeSnippet,
            afterSnippet = afterSnippet,
            occurrenceCount = totalCount,
            changed = afterOutcome.updatedText != beforeWindow
        )
    }

    fun formatApplySummary(
        paragraphsChanged: Int,
        occurrencesReplaced: Int,
        deleted: Boolean
    ): String {
        val pLabel = if (paragraphsChanged == 1) "paragraph" else "paragraphs"
        val oLabel = if (occurrencesReplaced == 1) "match" else "matches"
        val verb = if (deleted) "Deleted" else "Replaced"
        return "$verb $occurrencesReplaced $oLabel across $paragraphsChanged $pLabel"
    }
}
