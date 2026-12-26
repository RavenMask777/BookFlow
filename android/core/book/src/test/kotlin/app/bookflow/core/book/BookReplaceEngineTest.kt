package app.bookflow.core.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookReplaceEngineTest {

    @Test
    fun adaptCaseHandlesUpperTitleLowerAndInternalCaps() {
        assertEquals("SHADE", BookReplaceEngine.adaptCase("SHADOW", "shade"))
        assertEquals("Shade", BookReplaceEngine.adaptCase("Shadow", "shade"))
        assertEquals("shade", BookReplaceEngine.adaptCase("shadow", "Shade"))
        // Preserve intentional internal capitals like McDonald or iPhone when matched is lowercase.
        assertEquals("iPhone", BookReplaceEngine.adaptCase("phone", "iPhone"))
        assertEquals("", BookReplaceEngine.adaptCase("SHADOW", ""))
    }

    @Test
    fun applyReplacementPreservesCaseCountsOccurrencesAndTreatsDollarLiterally() {
        val input = "Shadow rose. Every shadow feared the SHADOW of shadows."
        val outcome = BookReplaceEngine.applyReplacement(
            text = input,
            query = "shadow",
            replacement = "\$shade",
            caseSensitive = false,
            wholeWord = true,
            preserveCase = true
        )
        assertEquals(3, outcome.replacementCount)
        assertEquals("\$Shade rose. Every \$shade feared the \$SHADE of shadows.", outcome.updatedText)
    }

    @Test
    fun applyReplacementHandlesRegexMetacharactersAndDeleteMode() {
        val input = "Note [TL: fix later] stayed here [TL: fix later]."
        val outcome = BookReplaceEngine.applyReplacement(
            text = input,
            query = "[TL: fix later]",
            replacement = "",
            caseSensitive = true,
            wholeWord = false,
            preserveCase = false
        )
        assertEquals(2, outcome.replacementCount)
        assertEquals("Note  stayed here .", outcome.updatedText)
    }

    @Test
    fun countOccurrencesRespectsWholeWordAndCaseSensitivity() {
        val text = "Cat, cat, category, CAT."
        assertEquals(3, BookReplaceEngine.countOccurrences(text, "cat", caseSensitive = false, wholeWord = true))
        assertEquals(4, BookReplaceEngine.countOccurrences(text, "cat", caseSensitive = false, wholeWord = false))
        assertEquals(1, BookReplaceEngine.countOccurrences(text, "cat", caseSensitive = true, wholeWord = true))
        assertEquals(0, BookReplaceEngine.countOccurrences(text, "   ", caseSensitive = false, wholeWord = true))
    }

    @Test
    fun buildBeforeAfterPreviewShowsWindowAndAccurateChangeFlag() {
        val base = "A very long opening sentence before Kaelin arrived at the gate and waited silently."
        val preview = BookReplaceEngine.buildBeforeAfterPreview(
            baseText = base,
            query = "kaelin",
            replacement = "caelen",
            caseSensitive = false,
            wholeWord = true,
            preserveCase = true,
            contextChars = 16
        )
        assertTrue(preview.changed)
        assertEquals(1, preview.occurrenceCount)
        assertTrue(preview.beforeSnippet.contains("Kaelin"))
        assertTrue(preview.afterSnippet.contains("Caelen"))
        assertTrue(preview.beforeSnippet.startsWith("…"))
        assertTrue(preview.beforeSnippet.endsWith("…"))

        val noop = BookReplaceEngine.buildBeforeAfterPreview(
            baseText = base,
            query = "Kaelin",
            replacement = "Kaelin",
            caseSensitive = true,
            wholeWord = true,
            preserveCase = false
        )
        assertFalse(noop.changed)
    }

    @Test
    fun formatApplySummaryHandlesSingularPluralAndDelete() {
        assertEquals("Replaced 1 match across 1 paragraph", BookReplaceEngine.formatApplySummary(1, 1, deleted = false))
        assertEquals("Replaced 5 matches across 3 paragraphs", BookReplaceEngine.formatApplySummary(3, 5, deleted = false))
        assertEquals("Deleted 2 matches across 2 paragraphs", BookReplaceEngine.formatApplySummary(2, 2, deleted = true))
    }

    @Test
    fun whitespaceCleanupAndWindowBoundaryPreviewRegressions() {
        // NEW-2: Double-space cleanup and space-before-period cleanup work without trimming query.
        val ws = BookReplaceEngine.applyReplacement("Hello  world .", "  ", " ")
        assertEquals(1, ws.replacementCount)
        assertEquals("Hello world .", ws.updatedText)
        val dot = BookReplaceEngine.applyReplacement(ws.updatedText, " .", ".")
        assertEquals(1, dot.replacementCount)
        assertEquals("Hello world.", dot.updatedText)

        // NEW-1: Preview respects whole-word boundaries on the FULL baseText before slicing.
        // At contextChars=10, "cats" in "wildcats" would be clipped to "cat" if sliced first!
        val full = "wildcat and cat appear together near the edge"
        val preview = BookReplaceEngine.buildBeforeAfterPreview(
            baseText = full,
            query = "cat",
            replacement = "dog",
            caseSensitive = false,
            wholeWord = true,
            preserveCase = false,
            contextChars = 10
        )
        assertTrue(preview.afterSnippet.contains("dog"))
        assertFalse(preview.afterSnippet.contains("wilddog"))
    }
}
