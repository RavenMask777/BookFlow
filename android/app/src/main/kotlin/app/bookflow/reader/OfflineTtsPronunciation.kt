package app.bookflow.reader

import java.util.Locale

enum class SpeakAsRuleScope {
    GLOBAL,
    BOOK
}

/**
 * Non-destructive Read Aloud pronunciation rule ("speak as").
 * Transforms only the utterance sent to Android's offline TextToSpeech engine;
 * displayed prose, anchors, edits, and exported EPUB files remain untouched.
 */
data class SpeakAsRule(
    val id: String,
    val matchText: String,
    val speakAs: String,
    val scope: SpeakAsRuleScope = SpeakAsRuleScope.GLOBAL,
    val bookSha256: String? = null,
    val caseSensitive: Boolean = false,
    val wholeWord: Boolean = true,
    val enabled: Boolean = true
)

/**
 * Maps a contiguous slice of `spokenText` back to the corresponding slice of `displayText`.
 * Identity spans advance 1:1; replaced spans map any word inside `speakAs` back to the
 * original displayed token so word highlighting never drifts out of sync.
 */
data class SpokenSegmentMapping(
    val spokenStart: Int,
    val spokenEnd: Int,
    val displayStart: Int,
    val displayEnd: Int,
    val isReplacement: Boolean
)

data class SpokenTextTransform(
    val displayText: String,
    val spokenText: String,
    val segments: List<SpokenSegmentMapping>
) {
    /**
     * Projects an Android TTS `onRangeStart(start, end)` span from `spokenText` onto
     * `displayText`. Returns `(spokenStart, spokenEnd)` clamped when no mapping exists.
     */
    fun mapSpokenRangeToDisplay(spokenStart: Int, spokenEnd: Int): Pair<Int, Int> {
        if (displayText.isEmpty() || spokenStart < 0 || spokenEnd <= spokenStart) {
            return spokenStart to spokenEnd
        }
        if (segments.isEmpty()) {
            val s = spokenStart.coerceIn(0, displayText.length)
            val e = spokenEnd.coerceIn(s, displayText.length)
            return s to e
        }
        val clampedStart = spokenStart.coerceIn(0, spokenText.length)
        val clampedEnd = spokenEnd.coerceIn(clampedStart, spokenText.length)
        var mappedStart = -1
        var mappedEnd = -1
        for (seg in segments) {
            if (seg.spokenEnd <= clampedStart || seg.spokenStart >= clampedEnd) continue
            val segStart = if (seg.isReplacement) {
                seg.displayStart
            } else {
                val localOffset = (clampedStart - seg.spokenStart).coerceAtLeast(0)
                (seg.displayStart + localOffset).coerceIn(seg.displayStart, seg.displayEnd)
            }
            val segEnd = if (seg.isReplacement) {
                seg.displayEnd
            } else {
                val localEnd = (clampedEnd - seg.spokenStart).coerceAtMost(seg.spokenEnd - seg.spokenStart)
                (seg.displayStart + localEnd).coerceIn(segStart, seg.displayEnd)
            }
            if (mappedStart < 0 || segStart < mappedStart) mappedStart = segStart
            if (segEnd > mappedEnd) mappedEnd = segEnd
        }
        if (mappedStart < 0 || mappedEnd <= mappedStart) {
            val ratioStart = ((clampedStart.toDouble() / spokenText.length.coerceAtLeast(1)) * displayText.length).toInt()
            val ratioEnd = ((clampedEnd.toDouble() / spokenText.length.coerceAtLeast(1)) * displayText.length).toInt()
            val s = ratioStart.coerceIn(0, displayText.length)
            val e = ratioEnd.coerceIn(s, displayText.length)
            return s to e
        }
        return mappedStart.coerceIn(0, displayText.length) to mappedEnd.coerceIn(mappedStart, displayText.length)
    }
}

/**
 * Pure, zero-permission pronunciation engine for offline Read Aloud.
 * Uses literal longest-match-first scanning (no regex compilation or ReDoS exposure).
 */
object TtsPronunciationEngine {

    private fun normalizeSha(raw: String?): String =
        raw?.trim()?.lowercase(Locale.ROOT).orEmpty()

    private fun isWordChar(ch: Char): Boolean =
        ch.isLetterOrDigit() || ch == '_'

    /**
     * Returns active rules applicable to `bookSha256`, sorted longest-match-first.
     * When a book-scoped rule and global rule have the same match length, the book rule wins.
     */
    fun filterApplicable(
        rules: List<SpeakAsRule>,
        bookSha256: String?
    ): List<SpeakAsRule> {
        if (rules.isEmpty()) return emptyList()
        val targetSha = normalizeSha(bookSha256)
        return rules
            .withIndex()
            .filter { (_, rule) ->
                if (!rule.enabled || rule.matchText.isEmpty()) return@filter false
                if (rule.speakAs == rule.matchText) return@filter false
                when (rule.scope) {
                    SpeakAsRuleScope.GLOBAL -> true
                    SpeakAsRuleScope.BOOK -> {
                        val ruleSha = normalizeSha(rule.bookSha256)
                        ruleSha.isNotEmpty() && ruleSha == targetSha
                    }
                }
            }
            .sortedWith(
                compareByDescending<IndexedValue<SpeakAsRule>> { it.value.matchText.length }
                    .thenByDescending { if (it.value.scope == SpeakAsRuleScope.BOOK) 1 else 0 }
                    .thenBy { it.index }
            )
            .map { it.value }
    }

    /**
     * Applies applicable `SpeakAsRule` entries in a single non-overlapping pass and
     * records exact segment mappings for highlight synchronization.
     */
    fun apply(
        displayText: String,
        rules: List<SpeakAsRule>,
        bookSha256: String? = null
    ): SpokenTextTransform {
        if (displayText.isEmpty() || rules.isEmpty()) {
            return SpokenTextTransform(displayText, displayText, emptyList())
        }
        val applicable = filterApplicable(rules, bookSha256)
        if (applicable.isEmpty()) {
            return SpokenTextTransform(displayText, displayText, emptyList())
        }

        val out = StringBuilder(displayText.length + 16)
        val segments = mutableListOf<SpokenSegmentMapping>()
        var changed = false
        var pos = 0
        var identityStart = -1
        var spokenIdentityStart = -1

        fun flushIdentity(endDisplay: Int) {
            if (identityStart >= 0 && endDisplay > identityStart) {
                val len = endDisplay - identityStart
                segments.add(
                    SpokenSegmentMapping(
                        spokenStart = spokenIdentityStart,
                        spokenEnd = spokenIdentityStart + len,
                        displayStart = identityStart,
                        displayEnd = endDisplay,
                        isReplacement = false
                    )
                )
            }
            identityStart = -1
            spokenIdentityStart = -1
        }

        while (pos < displayText.length) {
            val matchedRule = findFirstMatchAt(displayText, pos, applicable)
            if (matchedRule != null) {
                flushIdentity(pos)
                val matchLen = matchedRule.matchText.length
                val spokenStart = out.length
                out.append(matchedRule.speakAs)
                val spokenEnd = out.length
                segments.add(
                    SpokenSegmentMapping(
                        spokenStart = spokenStart,
                        spokenEnd = spokenEnd,
                        displayStart = pos,
                        displayEnd = pos + matchLen,
                        isReplacement = true
                    )
                )
                changed = true
                pos += matchLen
            } else {
                if (identityStart < 0) {
                    identityStart = pos
                    spokenIdentityStart = out.length
                }
                out.append(displayText[pos])
                pos++
            }
        }
        flushIdentity(displayText.length)

        return if (!changed) {
            SpokenTextTransform(displayText, displayText, emptyList())
        } else {
            SpokenTextTransform(displayText, out.toString(), segments)
        }
    }

    private fun findFirstMatchAt(
        text: String,
        pos: Int,
        sortedRules: List<SpeakAsRule>
    ): SpeakAsRule? {
        for (rule in sortedRules) {
            val needle = rule.matchText
            val len = needle.length
            if (pos + len > text.length) continue
            if (!text.regionMatches(pos, needle, 0, len, ignoreCase = !rule.caseSensitive)) continue
            if (rule.wholeWord) {
                if (isWordChar(needle.first()) && pos > 0 && isWordChar(text[pos - 1])) continue
                val afterIdx = pos + len
                if (isWordChar(needle.last()) && afterIdx < text.length && isWordChar(text[afterIdx])) continue
            }
            return rule
        }
        return null
    }
}
