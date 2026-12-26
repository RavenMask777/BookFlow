package app.bookflow.core.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSharePromptBuilderTest {

    @Test
    fun buildsSelectionPayloadWithAndWithoutPrompt() {
        val raw = AiSharePromptBuilder.buildSelectionPayload(
            selectedText = "  The gate groaned open.  ",
            preset = AiSharePromptPreset.NONE
        )
        assertEquals("The gate groaned open.", raw)

        val summarized = AiSharePromptBuilder.buildSelectionPayload(
            selectedText = "The gate groaned open.",
            preset = AiSharePromptPreset.SUMMARIZE,
            bookTitle = "Northwatch",
            chapterTitle = "Chapter 3"
        )
        assertTrue(summarized.contains("Summarize"))
        assertTrue(summarized.contains("Source: Northwatch — Chapter 3"))
        assertTrue(summarized.contains("The gate groaned open."))

        val custom = AiSharePromptBuilder.buildSelectionPayload(
            selectedText = "Hello world",
            preset = AiSharePromptPreset.CUSTOM,
            customPrompt = "Translate to French."
        )
        assertTrue(custom.startsWith("Translate to French."))
        assertTrue(custom.contains("Hello world"))
    }

    @Test
    fun buildsChapterPromptAndInlineCopyPayload() {
        assertEquals("", AiSharePromptBuilder.buildChapterPromptText(AiSharePromptPreset.NONE))
        val prompt = AiSharePromptBuilder.buildChapterPromptText(
            preset = AiSharePromptPreset.FIX_GRAMMAR,
            bookTitle = "Glass Harbor",
            chapterTitle = "Arrival"
        )
        assertTrue(prompt.contains("Fix grammar"))
        assertTrue(prompt.contains("Source: Glass Harbor — Arrival"))

        val inline = AiSharePromptBuilder.buildInlineChapterCopyPayload(
            chapterBody = "Mara walked to the pier.",
            preset = AiSharePromptPreset.GLOSSARY,
            bookTitle = "Glass Harbor",
            chapterTitle = "Arrival"
        )
        assertTrue(inline.contains("proper nouns"))
        assertTrue(inline.contains("Mara walked to the pier."))
    }

    @Test
    fun computesWordCountsTokensSizesAndSummaryLine() {
        val sample = "One two three four five six"
        assertEquals(6, AiSharePromptBuilder.countWords(sample))
        assertTrue(AiSharePromptBuilder.estimateTokens(sample) >= 6)
        assertEquals("512 B", AiSharePromptBuilder.formatByteSize(512L))
        assertEquals("2.0 KB", AiSharePromptBuilder.formatByteSize(2048L))
        val summary = AiSharePromptBuilder.formatChapterShareSummary(
            wordCount = 1200,
            approxTokens = 1600,
            paragraphEdits = 2,
            termReplacements = 5
        )
        assertEquals("1,200 words · ~1,600 tokens · 2 paragraph edits, 5 glossary replacements applied", summary)
        val cleanSummary = AiSharePromptBuilder.formatChapterShareSummary(
            wordCount = 1,
            approxTokens = 2,
            paragraphEdits = 0,
            termReplacements = 0
        )
        assertEquals("1 word · ~2 tokens · Original text", cleanSummary)
    }

    @Test
    fun sanitizesUnicodeAndUnsafeShareFilenames() {
        assertEquals(
            "Dune_Messiah_ch4.md",
            AiSharePromptBuilder.sanitizeShareFilename("Dune: Messiah/\\*", 3, ".MD")
        )
        val cjk = AiSharePromptBuilder.sanitizeShareFilename("三体 1", 0, "txt")
        assertTrue(cjk.contains("三体"))
        assertTrue(cjk.endsWith("_ch1.txt"))
        assertFalse(cjk.contains("/"))
    }

    @Test
    fun formatMarkdownPreservesHeadingsQuotesListsAndEdits() {
        val html = """
            <html><body>
              <h1>Arrival</h1>
              <p>OldName stepped onto the dock.</p>
              <blockquote><p>Stay alert.</p></blockquote>
              <ul><li>Lantern</li><li>Rope</li></ul>
              <pre>CODE 01</pre>
            </body></html>
        """.trimIndent()
        val doc = BookPipeline.run(
            originalMarkup = html,
            chapterHref = "ch1.xhtml",
            termRules = listOf(TermRule(original = "OldName", replacement = "Kaelen"))
        )
        val md = doc.formatMarkdown(chapterTitle = "Arrival")
        assertTrue(md.startsWith("# Arrival"))
        assertFalse(md.startsWith("# Arrival\n\n# Arrival"))
        assertTrue(md.contains("Kaelen stepped onto the dock."))
        assertTrue(md.contains("> Stay alert."))
        assertTrue(md.contains("- Lantern"))
        assertTrue(md.contains("```\nCODE 01\n```"))
    }
}
