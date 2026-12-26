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
        if (query.isEmpty()) return null
        val escaped = Regex.escape(query)
        val prefix = if (wholeWord && isWordChar(query.first())) "(?<![\\p{L}\\p{N}_])" else ""
        val suffix = if (wholeWord && isWordChar(query.last())) "(?![\\p{L}\\p{N}_])" else ""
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

        // NEW-1: Apply replacement on the full baseText first so whole-word boundaries near
        // slice edges match the exact result committed on Apply.
        val ctx = contextChars.coerceAtLeast(10)
        val start = (firstMatch.range.first - ctx).coerceAtLeast(0)
        val end = (firstMatch.range.last + 1 + ctx).coerceAtMost(baseText.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < baseText.length) "…" else ""
        val beforeWindow = baseText.substring(start, end)

        var lengthDeltaBefore = 0
        var lengthDeltaInside = 0
        val fullUpdated = regex.replace(baseText) { match ->
            val replaced = if (preserveCase && !caseSensitive) {
                adaptCase(match.value, replacement)
            } else {
                replacement
            }
            val delta = replaced.length - match.value.length
            if (match.range.last < start) {
                lengthDeltaBefore += delta
            } else if (match.range.first < end) {
                lengthDeltaInside += delta
            }
            replaced
        }
        val afterStart = (start + lengthDeltaBefore).coerceIn(0, fullUpdated.length)
        val afterEnd = (end + lengthDeltaBefore + lengthDeltaInside).coerceIn(afterStart, fullUpdated.length)
        val afterWindow = fullUpdated.substring(afterStart, afterEnd)

        return ReplacePreview(
            beforeSnippet = "$prefix$beforeWindow$suffix",
            afterSnippet = "$prefix$afterWindow$suffix",
            occurrenceCount = totalCount,
            changed = fullUpdated != baseText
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
