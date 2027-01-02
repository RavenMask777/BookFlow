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

    data class SpokenUtteranceMeta(
        val elementId: String?,
        val structuralPath: String,
        val spokenText: String? = null,
        val pronunciationSegments: List<SpokenSegmentMapping> = emptyList(),
        val chunkOffsetHint: Int = -1,
        val isSubChunk: Boolean = false
    )

    data class SpokenChapterResult(
        val paragraphs: List<String>,
        val languageTag: String?,
        val startIndex: Int = 0,
        val utteranceMeta: List<SpokenUtteranceMeta> = emptyList()
    )

    private data class EmittedBlockAnchor(
        val elementId: String?,
        val structuralPath: String,
        val normalizedText: String,
        val firstChunkIndex: Int
    )

    private val MULTI_WS_REGEX = Regex("[\\s\\u00A0]+")
    private val BR_PARA_BREAK_REGEX = Regex(
        "(?:<br\\s*/?>\\s*(?:&nbsp;|\\u00A0|\\s)*){2,}",
        setOf(RegexOption.IGNORE_CASE)
    )

    private fun normalizeAnchorText(text: String): String =
        text.replace(MULTI_WS_REGEX, " ").trim().lowercase(Locale.ROOT)

    /**
     * Extracts speech-ready paragraphs, detected chapter language, and starting utterance index
     * through BookFlow's canonical `:core:book` pipeline so Read Aloud matches edited prose,
     * selects a matching offline voice, and starts at the reader's visible paragraph.
     */
    fun extractChapterForSpeech(
        xhtml: String,
        chapterHref: String = "",
        defaultLanguage: String? = null,
        paragraphOverrides: List<BlockOverride> = emptyList(),
        termRules: List<TermRule> = emptyList(),
        anchorElementId: String? = null,
        anchorElementPath: String? = null,
        anchorQuoteExact: String? = null,
        anchorChapterProgress: Double = 0.0,
        pronunciationRules: List<SpeakAsRule> = emptyList(),
        bookSha256: String? = null
    ): SpokenChapterResult {
        if (xhtml.isBlank()) {
            return SpokenChapterResult(
                paragraphs = emptyList(),
                languageTag = defaultLanguage?.trim()?.takeIf { it.isNotEmpty() },
                startIndex = 0
            )
        }
        val editedDoc = BookPipeline.run(
            originalMarkup = xhtml,
            chapterHref = chapterHref,
            defaultLanguage = defaultLanguage,
            paragraphOverrides = paragraphOverrides,
            termRules = termRules
        )
        val out = mutableListOf<String>()
        val metaOut = mutableListOf<SpokenUtteranceMeta>()
        val anchors = mutableListOf<EmittedBlockAnchor>()
        val applicablePronunciation = TtsPronunciationEngine.filterApplicable(pronunciationRules, bookSha256)
        for (editedBlock in editedDoc.blocks) {
            val block = editedBlock.block
            if (block.isFootnoteContainer) continue
            val cleaned = editedBlock.effectiveSpokenText.trim()
            if (cleaned.isEmpty()) continue
            val subParagraphs = if (!editedBlock.wasParagraphEdited && BR_PARA_BREAK_REGEX.containsMatchIn(block.rawHtml)) {
                splitBrDelimitedBlockForSpeech(
                    rawHtml = block.rawHtml,
                    chapterHref = chapterHref,
                    defaultLanguage = block.language ?: defaultLanguage,
                    termRules = termRules
                )
            } else {
                emptyList()
            }
            val segments = if (subParagraphs.size >= 2) subParagraphs else listOf(cleaned)
            val blockIsSplit = segments.size >= 2
            var runningOffset = 0
            for (segText in segments) {
                val segClean = segText.trim()
                if (segClean.isEmpty()) continue
                val segOffsetInBlock = if (blockIsSplit) {
                    val found = cleaned.indexOf(segClean, runningOffset.coerceAtMost(cleaned.length))
                    if (found >= 0) found else runningOffset
                } else {
                    0
                }
                val firstChunkIndex = out.size
                anchors.add(
                    EmittedBlockAnchor(
                        elementId = block.elementId,
                        structuralPath = block.structuralPath,
                        normalizedText = normalizeAnchorText(segClean),
                        firstChunkIndex = firstChunkIndex
                    )
                )
                val chunksWithOffsets = if (segClean.length <= MAX_UTTERANCE_CHARS) {
                    listOf(segClean to segOffsetInBlock)
                } else {
                    splitLongParagraphWithOffsets(segClean, MAX_UTTERANCE_CHARS, segOffsetInBlock)
                }
                val isSub = blockIsSplit || chunksWithOffsets.size > 1
                for ((chunk, offsetHint) in chunksWithOffsets) {
                    val baseMeta = SpokenUtteranceMeta(
                        elementId = block.elementId,
                        structuralPath = block.structuralPath,
                        chunkOffsetHint = if (isSub) offsetHint else -1,
                        isSubChunk = isSub
                    )
                    out.add(chunk)
                    if (applicablePronunciation.isEmpty()) {
                        metaOut.add(baseMeta)
                    } else {
                        val transform = TtsPronunciationEngine.apply(chunk, applicablePronunciation, bookSha256)
                        if (transform.segments.isEmpty()) {
                            metaOut.add(baseMeta)
                        } else {
                            metaOut.add(
                                baseMeta.copy(
                                    spokenText = transform.spokenText,
                                    pronunciationSegments = transform.segments
                                )
                            )
                        }
                    }
                }
                runningOffset = segOffsetInBlock + segClean.length
            }
        }
        val lang = editedDoc.source.language?.trim()?.takeIf { it.isNotEmpty() }
            ?: defaultLanguage?.trim()?.takeIf { it.isNotEmpty() }
        val startIndex = resolveStartParagraphIndex(
            anchors = anchors,
            totalParagraphs = out.size,
            anchorElementId = anchorElementId,
            anchorElementPath = anchorElementPath,
            anchorQuoteExact = anchorQuoteExact,
            anchorChapterProgress = anchorChapterProgress
        )
        return SpokenChapterResult(out, lang, startIndex, metaOut)
    }

    private fun resolveStartParagraphIndex(
        anchors: List<EmittedBlockAnchor>,
        totalParagraphs: Int,
        anchorElementId: String?,
        anchorElementPath: String?,
        anchorQuoteExact: String?,
        anchorChapterProgress: Double
    ): Int {
        if (totalParagraphs <= 1 || anchors.isEmpty()) return 0
        val id = anchorElementId?.trim().orEmpty()
        if (id.isNotEmpty()) {
            anchors.firstOrNull { !it.elementId.isNullOrBlank() && it.elementId == id }
                ?.let { return it.firstChunkIndex.coerceIn(0, totalParagraphs - 1) }
        }
        val path = anchorElementPath?.trim().orEmpty()
        if (path.isNotEmpty() && path != "root") {
            anchors.firstOrNull { it.structuralPath == path }
                ?.let { return it.firstChunkIndex.coerceIn(0, totalParagraphs - 1) }
        }
        val quote = anchorQuoteExact?.let(::normalizeAnchorText).orEmpty()
        if (quote.length >= 6) {
            anchors.firstOrNull { it.normalizedText.contains(quote) }
                ?.let { return it.firstChunkIndex.coerceIn(0, totalParagraphs - 1) }
        }
        if (anchorChapterProgress.isFinite() && anchorChapterProgress > 0.02) {
            val ratio = anchorChapterProgress.coerceIn(0.0, 1.0)
            return ((totalParagraphs - 1) * ratio).roundToInt().coerceIn(0, totalParagraphs - 1)
        }
        return 0
    }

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
    ): List<String> = extractChapterForSpeech(
        xhtml = xhtml,
        chapterHref = chapterHref,
        paragraphOverrides = paragraphOverrides,
        termRules = termRules
    ).paragraphs

    /**
     * Selects the best offline voice index: prefers book/chapter language (exact locale, then base
     * language), falling back to the device locale (exact, then base language), then index `0`.
     */
    fun selectPreferredVoiceIndex(
        voiceLocales: List<Locale>,
        preferredLanguageTag: String?,
        deviceLocale: Locale = Locale.getDefault()
    ): Int {
        if (voiceLocales.isEmpty()) return -1
        val targetLocale = preferredLanguageTag
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.replace('_', '-')
            ?.let { runCatching { Locale.forLanguageTag(it) }.getOrNull() }
            ?.takeIf { it.language.isNotBlank() && !it.language.equals("und", ignoreCase = true) }

        fun findExact(locale: Locale): Int =
            if (locale.country.isBlank()) -1 else voiceLocales.indexOfFirst {
                it.language.equals(locale.language, ignoreCase = true) &&
                    it.country.equals(locale.country, ignoreCase = true)
            }

        fun findLanguage(locale: Locale): Int = voiceLocales.indexOfFirst {
            it.language.equals(locale.language, ignoreCase = true)
        }

        if (targetLocale != null) {
            findExact(targetLocale).takeIf { it >= 0 }?.let { return it }
            findLanguage(targetLocale).takeIf { it >= 0 }?.let { return it }
        }
        findExact(deviceLocale).takeIf { it >= 0 }?.let { return it }
        findLanguage(deviceLocale).takeIf { it >= 0 }?.let { return it }
        return 0
    }

    private fun splitBrDelimitedBlockForSpeech(
        rawHtml: String,
        chapterHref: String,
        defaultLanguage: String?,
        termRules: List<TermRule>
    ): List<String> {
        val rawParts = rawHtml.split(BR_PARA_BREAK_REGEX)
        if (rawParts.size < 2) return emptyList()
        val out = mutableListOf<String>()
        for (part in rawParts) {
            val trimmed = part.trim()
            if (trimmed.isEmpty()) continue
            val parsed = BookPipeline.run(
                originalMarkup = "<body><p>$trimmed</p></body>",
                chapterHref = chapterHref,
                defaultLanguage = defaultLanguage,
                termRules = termRules
            )
            val spoken = parsed.extractSpokenParagraphs()
                .map { it.text.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
            if (spoken.isNotEmpty()) out.add(spoken)
        }
        return if (out.size >= 2) out else emptyList()
    }

    internal fun splitLongParagraph(text: String, maxChars: Int): List<String> =
        splitLongParagraphWithOffsets(text, maxChars, baseOffset = 0).map { it.first }

    private fun splitLongParagraphWithOffsets(
        text: String,
        maxChars: Int,
        baseOffset: Int
    ): List<Pair<String, Int>> {
        val result = mutableListOf<Pair<String, Int>>()
        var start = 0
        while (start < text.length) {
            val end = (start + maxChars).coerceAtMost(text.length)
            if (end == text.length) {
                val tail = text.substring(start).trim()
                if (tail.isNotEmpty()) result.add(tail to (baseOffset + start))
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
            if (chunk.isNotEmpty()) result.add(chunk to (baseOffset + start))
            start += splitOffset
            while (start < text.length && text[start].isWhitespace()) start++
        }
        return result
    }
}
