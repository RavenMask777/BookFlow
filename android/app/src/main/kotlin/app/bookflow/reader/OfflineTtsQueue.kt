package app.bookflow.reader

import app.bookflow.core.book.BlockOverride
import app.bookflow.core.book.BookPipeline
import app.bookflow.core.book.TermRule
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

    /**
     * Extracts speech-ready paragraphs through BookFlow's canonical `:core:book` pipeline so Read
     * Aloud matches edited prose (paragraph edits + term rules), joins inline tags cleanly without
     * splitting words, strips `<rt>`/`<rp>` ruby text and `noteref` markers, and skips footnote
     * containers.
     */
    fun extractParagraphsFromXhtml(
        xhtml: String,
        chapterHref: String = "",
        paragraphOverrides: List<BlockOverride> = emptyList(),
        termRules: List<TermRule> = emptyList()
    ): List<String> {
        if (xhtml.isBlank()) return emptyList()
        val editedDoc = BookPipeline.run(
            originalMarkup = xhtml,
            chapterHref = chapterHref,
            paragraphOverrides = paragraphOverrides,
            termRules = termRules
        )
        val out = mutableListOf<String>()
        for (block in editedDoc.extractSpokenParagraphs()) {
            val cleaned = block.text.trim()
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
}
