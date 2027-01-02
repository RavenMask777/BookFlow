package app.bookflow.reader

import app.bookflow.core.book.BlockOverride
import app.bookflow.core.book.TermRule
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineTtsQueueTest {

    @Test
    fun extractsParagraphsAndStripsScriptsAndEntities() {
        val xhtml = """
            <?xml version="1.0" encoding="utf-8"?>
            <html>
              <head><title>Hidden Title</title><style>p { color: red; }</style></head>
              <body>
                <script>alert("ignore");</script>
                <h1>Chapter &amp; Verse</h1>
                <p>First &ldquo;quoted&rdquo; line&#33;</p>
                <p>   </p>
                <p>Second line &mdash; plain &amp; clear.</p>
              </body>
            </html>
        """.trimIndent()

        val paras = OfflineTtsQueue.extractParagraphsFromXhtml(xhtml)
        assertEquals(3, paras.size)
        assertEquals("Chapter & Verse", paras[0])
        assertEquals("First “quoted” line!", paras[1])
        assertEquals("Second line — plain & clear.", paras[2])
    }

    @Test
    fun clampsNavigationRatePitchAndSleepTimers() {
        assertEquals(0.5f, OfflineTtsQueue.clampRate(0.1f), 0.001f)
        assertEquals(2.0f, OfflineTtsQueue.clampRate(3.0f), 0.001f)
        assertEquals(0.7f, OfflineTtsQueue.clampPitch(0.2f), 0.001f)
        assertEquals(1.5f, OfflineTtsQueue.clampPitch(2.4f), 0.001f)

        assertEquals(0, OfflineTtsQueue.prevIndex(0, 5))
        assertEquals(1, OfflineTtsQueue.nextIndex(0, 5))
        assertNull(OfflineTtsQueue.nextIndex(4, 5))

        val now = 100_000L
        val deadline = OfflineTtsQueue.computeDeadlineEpochMs(TtsSleepTimerOption.MIN_15, now)
        assertFalse(OfflineTtsQueue.shouldStopForSleepTimer(TtsSleepTimerOption.MIN_15, deadline, now + 60_000L, false))
        assertTrue(OfflineTtsQueue.shouldStopForSleepTimer(TtsSleepTimerOption.MIN_15, deadline, deadline, false))
        assertTrue(OfflineTtsQueue.shouldStopForSleepTimer(TtsSleepTimerOption.END_OF_CHAPTER, 0L, now, true))
        assertFalse(OfflineTtsQueue.shouldStopForSleepTimer(TtsSleepTimerOption.END_OF_CHAPTER, 0L, now, false))
    }

    @Test
    fun speaksEditedProseAndFiltersRubyNoterefsAndFootnotes() {
        val xhtml = """
            <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
            <body>
              <p>An un<em>believ</em><strong>able</strong> day for Kaelen<sup epub:type="noteref"><a href="#n1">1</a></sup> reading <ruby>日本語<rt>にほんご</rt></ruby>.</p>
              <p>Yes.</p>
              <aside epub:type="footnote" id="n1"><p>Skip footnote text.</p></aside>
            </body>
            </html>
        """.trimIndent()

        val paras = OfflineTtsQueue.extractParagraphsFromXhtml(
            xhtml = xhtml,
            chapterHref = "OEBPS/ch1.xhtml",
            paragraphOverrides = listOf(
                BlockOverride(elementPath = "root", originalText = "Yes.", editedText = "Ask Kaelen now.")
            ),
            termRules = listOf(
                TermRule(original = "Kaelen", replacement = "Caelan", wholeWord = true)
            )
        )

        assertEquals(2, paras.size)
        assertEquals("An unbelievable day for Caelan reading 日本語.", paras[0])
        assertEquals("Ask Caelan now.", paras[1])
    }

    @Test
    fun selectsVoiceMatchingBookLanguageBeforeDeviceFallback() {
        val voices = listOf(
            Locale.forLanguageTag("en-US"),
            Locale.forLanguageTag("fr-CA"),
            Locale.forLanguageTag("pt-BR"),
            Locale.forLanguageTag("ja-JP")
        )

        assertEquals(2, OfflineTtsQueue.selectPreferredVoiceIndex(voices, "pt_BR", Locale.US))
        assertEquals(1, OfflineTtsQueue.selectPreferredVoiceIndex(voices, "fr-FR", Locale.US))
        assertEquals(0, OfflineTtsQueue.selectPreferredVoiceIndex(voices, "de-DE", Locale.US))
        assertEquals(3, OfflineTtsQueue.selectPreferredVoiceIndex(voices, "und", Locale.JAPAN))
        assertEquals(1, OfflineTtsQueue.selectPreferredVoiceIndex(voices, null, Locale.FRANCE))
        assertEquals(0, OfflineTtsQueue.selectPreferredVoiceIndex(voices, "   ", Locale.GERMANY))
        assertEquals(-1, OfflineTtsQueue.selectPreferredVoiceIndex(emptyList(), "en-US", Locale.US))
    }

    @Test
    fun extractChapterForSpeechUsesChapterLangAndFallsBackToBookLang() {
        val withChapterLang = """
            <html xmlns="http://www.w3.org/1999/xhtml" xml:lang="fr-FR">
            <body><p>Bonjour le monde.</p></body>
            </html>
        """.trimIndent()
        val resChapter = OfflineTtsQueue.extractChapterForSpeech(
            xhtml = withChapterLang,
            chapterHref = "OEBPS/ch1.xhtml",
            defaultLanguage = "en"
        )
        assertEquals(listOf("Bonjour le monde."), resChapter.paragraphs)
        assertEquals("fr-FR", resChapter.languageTag)

        val withoutChapterLang = """
            <html xmlns="http://www.w3.org/1999/xhtml">
            <body><p>Hello world.</p></body>
            </html>
        """.trimIndent()
        val resFallback = OfflineTtsQueue.extractChapterForSpeech(
            xhtml = withoutChapterLang,
            chapterHref = "OEBPS/ch2.xhtml",
            defaultLanguage = "en-GB"
        )
        assertEquals(listOf("Hello world."), resFallback.paragraphs)
        assertEquals("en-GB", resFallback.languageTag)
    }

    @Test
    fun extractChapterForSpeechStartsAtVisibleAnchor() {
        val xhtml = """
            <html xmlns="http://www.w3.org/1999/xhtml">
            <body>
              <p id="p-open">Opening line of the chapter.</p>
              <p>Second paragraph with distinct phrasing.</p>
              <p id="p-mid">Third paragraph anchored by quote text.</p>
              <p>Fourth paragraph near the bottom of the chapter.</p>
            </body>
            </html>
        """.trimIndent()

        // 1. Exact elementId wins.
        val byId = OfflineTtsQueue.extractChapterForSpeech(
            xhtml = xhtml,
            anchorElementId = "p-mid",
            anchorElementPath = "p[0]",
            anchorChapterProgress = 0.0
        )
        assertEquals(2, byId.startIndex)

        // 2. Exact structural path (excluding "root") matches next.
        val byPath = OfflineTtsQueue.extractChapterForSpeech(
            xhtml = xhtml,
            anchorElementPath = "p[1]",
            anchorChapterProgress = 0.9
        )
        assertEquals(1, byPath.startIndex)

        // 3. Normalized quote substring fallback when path is "root".
        val byQuote = OfflineTtsQueue.extractChapterForSpeech(
            xhtml = xhtml,
            anchorElementPath = "root",
            anchorQuoteExact = "Anchored   by quote TEXT."
        )
        assertEquals(2, byQuote.startIndex)

        // 4. Proportional chapter progress fallback when no id/path/quote matches.
        val byProgress = OfflineTtsQueue.extractChapterForSpeech(
            xhtml = xhtml,
            anchorElementPath = "root",
            anchorChapterProgress = 1.0
        )
        assertEquals(3, byProgress.startIndex)

        // 5. Default starts at paragraph 0.
        val defaultStart = OfflineTtsQueue.extractChapterForSpeech(xhtml = xhtml)
        assertEquals(0, defaultStart.startIndex)
    }

    @Test
    fun extractChapterForSpeechEmitsAlignedUtteranceMetaIncludingLongSplits() {
        val longSentence = "This is a long sentence for speech chunk splitting. "
        val longParagraph = longSentence.repeat(90).trim()
        assertTrue(longParagraph.length > OfflineTtsQueue.MAX_UTTERANCE_CHARS)

        val xhtml = """
            <html xmlns="http://www.w3.org/1999/xhtml">
            <body>
              <p id="short-one">Short intro.</p>
              <p id="long-two">$longParagraph</p>
              <p>Final closing note.</p>
            </body>
            </html>
        """.trimIndent()

        val result = OfflineTtsQueue.extractChapterForSpeech(xhtml = xhtml)
        assertTrue(result.paragraphs.size >= 4)
        assertEquals(result.paragraphs.size, result.utteranceMeta.size)
        assertEquals("short-one", result.utteranceMeta.first().elementId)
        assertEquals("p[0]", result.utteranceMeta.first().structuralPath)
        assertEquals("long-two", result.utteranceMeta[1].elementId)
        assertTrue(result.utteranceMeta[1].isSubChunk)
        assertEquals(0, result.utteranceMeta[1].chunkOffsetHint)
        assertEquals("long-two", result.utteranceMeta[result.utteranceMeta.size - 2].elementId)
        assertTrue(result.utteranceMeta[result.utteranceMeta.size - 2].isSubChunk)
        assertTrue(result.utteranceMeta[result.utteranceMeta.size - 2].chunkOffsetHint > 0)
        assertNull(result.utteranceMeta.last().elementId)
        assertFalse(result.utteranceMeta.last().isSubChunk)
        assertEquals("p[2]", result.utteranceMeta.last().structuralPath)
    }

    @Test
    fun extractChapterForSpeechSplitsDoubleBrGiantBlockIntoSubParagraphs() {
        val xhtml = """
            <html xmlns="http://www.w3.org/1999/xhtml">
            <body>
              <h1>Chapter 1: The Dragon Awakens</h1>
              <p id="ch1p">First paragraph about the lake.<br/><br/>Second paragraph about silver and gold.<br/> <br/>Third paragraph about Doomwing resting.</p>
            </body>
            </html>
        """.trimIndent()

        val result = OfflineTtsQueue.extractChapterForSpeech(
            xhtml = xhtml,
            anchorElementPath = "root",
            anchorQuoteExact = "silver and gold"
        )
        assertEquals(4, result.paragraphs.size)
        assertEquals("Chapter 1: The Dragon Awakens", result.paragraphs[0])
        assertEquals("First paragraph about the lake.", result.paragraphs[1])
        assertEquals("Second paragraph about silver and gold.", result.paragraphs[2])
        assertEquals("Third paragraph about Doomwing resting.", result.paragraphs[3])
        assertEquals(2, result.startIndex)
        assertFalse(result.utteranceMeta[0].isSubChunk)
        assertTrue(result.utteranceMeta[1].isSubChunk)
        assertTrue(result.utteranceMeta[2].isSubChunk)
        assertTrue(result.utteranceMeta[3].isSubChunk)
        assertEquals("ch1p", result.utteranceMeta[2].elementId)
        assertEquals("p[1]", result.utteranceMeta[2].structuralPath)
        assertTrue(result.utteranceMeta[2].chunkOffsetHint > result.utteranceMeta[1].chunkOffsetHint)
        assertTrue(result.utteranceMeta[3].chunkOffsetHint > result.utteranceMeta[2].chunkOffsetHint)
    }
}
