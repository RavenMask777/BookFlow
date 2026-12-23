package app.bookflow.reader

import java.util.Locale
import kotlin.math.roundToInt

enum class TtsSleepTimerOption(val minutes: Int, val label: String) {
    OFF(0, "Off"),
    MIN_15(15, "15m"),
    MIN_30(30, "30m"),
    MIN_45(45, "45m"),
    MIN_60(60, "60m"),
    END_OF_CHAPTER(-1, "End Ch")
}

data class TtsPlaybackConfig(
    val rate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val sleepTimer: TtsSleepTimerOption = TtsSleepTimerOption.OFF
) {
    fun normalized(): TtsPlaybackConfig = copy(
        rate = OfflineTtsQueue.clampRate(rate),
        pitch = OfflineTtsQueue.clampPitch(pitch)
    )
}

/**
 * Pure, unit-testable helper for BookFlow's strictly offline in-process Text-to-Speech queue.
 * Contains zero Android framework dependencies.
 */
object OfflineTtsQueue {
    const val MIN_RATE = 0.5f
    const val MAX_RATE = 2.0f
    const val MIN_PITCH = 0.7f
    const val MAX_PITCH = 1.5f
    const val MAX_UTTERANCE_CHARS = 3_600

    private val HEAD_REGEX = Regex("<head\\b[^>]*>[\\s\\S]*?</head>", RegexOption.IGNORE_CASE)
    private val SCRIPT_STYLE_REGEX = Regex("<(script|style|svg|noscript)\\b[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE)
    private val COMMENT_REGEX = Regex("<!--[\\s\\S]*?-->")
    private val BLOCK_BREAK_REGEX = Regex(
        "</?(?:p|div|section|article|blockquote|h[1-6]|li|tr|br|hr|figcaption|aside|header|footer)\\b[^>]*>",
        RegexOption.IGNORE_CASE
    )
    private val ANY_TAG_REGEX = Regex("<[^>]+>")
    private val NUMERIC_ENTITY_REGEX = Regex("&#(x?[0-9a-fA-F]+);")
    private val WHITESPACE_REGEX = Regex("[ \\t\\r\\f\\u00A0]+")

    fun clampRate(rate: Float): Float =
        ((rate.coerceIn(MIN_RATE, MAX_RATE) * 20f).roundToInt() / 20f).coerceIn(MIN_RATE, MAX_RATE)

    fun clampPitch(pitch: Float): Float =
        ((pitch.coerceIn(MIN_PITCH, MAX_PITCH) * 20f).roundToInt() / 20f).coerceIn(MIN_PITCH, MAX_PITCH)

    fun formatMultiplier(value: Float): String =
        String.format(Locale.US, "%.2fx", value).replace(".00x", ".0x")

    fun clampIndex(index: Int, total: Int): Int =
        if (total <= 0) 0 else index.coerceIn(0, total - 1)

    fun nextIndex(currentIndex: Int, total: Int): Int? =
        if (total <= 0 || currentIndex + 1 >= total) null else (currentIndex + 1).coerceAtLeast(0)

    fun prevIndex(currentIndex: Int, total: Int): Int =
        if (total <= 0) 0 else (currentIndex - 1).coerceAtLeast(0)

    fun shouldStopForSleepTimer(
        option: TtsSleepTimerOption,
        deadlineEpochMs: Long,
        nowEpochMs: Long,
        reachedChapterEnd: Boolean
    ): Boolean = when (option) {
        TtsSleepTimerOption.OFF -> false
        TtsSleepTimerOption.END_OF_CHAPTER -> reachedChapterEnd
        else -> deadlineEpochMs > 0L && nowEpochMs >= deadlineEpochMs
    }

    fun computeDeadlineEpochMs(option: TtsSleepTimerOption, nowEpochMs: Long): Long =
        if (option.minutes > 0) nowEpochMs + option.minutes * 60_000L else 0L

    fun extractParagraphsFromXhtml(xhtml: String): List<String> {
        if (xhtml.isBlank()) return emptyList()
        val bodyOnly = xhtml
            .replace(COMMENT_REGEX, " ")
            .replace(HEAD_REGEX, " ")
            .replace(SCRIPT_STYLE_REGEX, " ")
            .replace(BLOCK_BREAK_REGEX, "\n")
            .replace(ANY_TAG_REGEX, " ")

        val decoded = decodeHtmlEntities(bodyOnly)
        val out = mutableListOf<String>()
        for (line in decoded.split('\n')) {
            val cleaned = line.replace(WHITESPACE_REGEX, " ").trim()
            if (cleaned.isEmpty()) continue
            if (cleaned.length <= MAX_UTTERANCE_CHARS) {
                out.add(cleaned)
            } else {
                out.addAll(splitLongParagraph(cleaned, MAX_UTTERANCE_CHARS))
            }
        }
        return out
    }

    internal fun splitLongParagraph(text: String, maxChars: Int): List<String> {
        val result = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val end = (start + maxChars).coerceAtMost(text.length)
            if (end == text.length) {
                result.add(text.substring(start).trim())
                break
            }
            val window = text.substring(start, end)
            val sentenceBreak = maxOf(
                window.lastIndexOf(". "),
                window.lastIndexOf("! "),
                window.lastIndexOf("? "),
                window.lastIndexOf("; ")
            )
            val splitOffset = when {
                sentenceBreak >= maxChars / 2 -> sentenceBreak + 1
                else -> window.lastIndexOf(' ').takeIf { it >= maxChars / 2 } ?: end - start
            }
            val chunk = text.substring(start, start + splitOffset).trim()
            if (chunk.isNotEmpty()) result.add(chunk)
            start += splitOffset
            while (start < text.length && text[start].isWhitespace()) start++
        }
        return result
    }

    internal fun decodeHtmlEntities(input: String): String {
        val named = input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "…")
            .replace("&ldquo;", "“")
            .replace("&rdquo;", "”")
            .replace("&lsquo;", "‘")
            .replace("&rsquo;", "’")

        return NUMERIC_ENTITY_REGEX.replace(named) { match ->
            val token = match.groupValues[1]
            val codePoint = runCatching {
                if (token.startsWith("x", ignoreCase = true)) {
                    token.substring(1).toInt(16)
                } else {
                    token.toInt(10)
                }
            }.getOrNull()
            if (codePoint != null && codePoint in 1..0x10FFFF) {
                String(Character.toChars(codePoint))
            } else {
                match.value
            }
        }
    }
}
