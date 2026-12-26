package app.bookflow.core.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookSearchEngineTest {

    @Test
    fun searchesEditedDocumentAcrossInlineTagsAndEntitiesWhileSkippingHeadAndScripts() {
        val xhtml = """
            <html>
              <head>
                <title>Secret Kaelen Title</title>
                <style>.kaelen { color: red; }</style>
              </head>
              <body>
                <script>const hero = "Kaelen";</script>
                <h2 id="scene-2">Caf&eacute; Encounter</h2>
                <p id="p-unbelievable">An un<em>believ</em><strong>able</strong> story about Kaelen and Kaelen.</p>
                <p>Wait.</p>
                <pre>val original = "Kaelen"</pre>
              </body>
            </html>
        """.trimIndent()

        val edited = BookPipeline.run(
            originalMarkup = xhtml,
            chapterHref = "OEBPS/ch4.xhtml",
            paragraphOverrides = listOf(
                BlockOverride(elementPath = "root", originalText = "Wait.", editedText = "Find Caelan at dawn.")
            ),
            termRules = listOf(
                TermRule(original = "Kaelen", replacement = "Caelan", wholeWord = true)
            )
        )

        // Replaced term matches edited prose (2 in p + 1 in paragraph edit = 3).
        val caelanHit = BookSearchEngine.searchChapter(edited, "caelan")
        assertNotNull(caelanHit)
        assertEquals(3, caelanHit!!.matchCount)
        assertEquals("p-unbelievable", caelanHit.firstFragmentId)
        assertTrue(caelanHit.snippet.contains("Caelan"))

        // Original term only remains inside protected <pre>, never from <head>/<style>/<script>.
        assertEquals(1, BookSearchEngine.countOccurrencesInChapter(edited, "Kaelen"))

        // Inline tags join cleanly without spaces.
        val inlineHit = BookSearchEngine.searchChapter(edited, "unbelievable")
        assertNotNull(inlineHit)
        assertEquals(1, inlineHit!!.matchCount)
        assertEquals("p-unbelievable", inlineHit.firstFragmentId)

        // Named HTML entities decode before search.
        val entityHit = BookSearchEngine.searchChapter(edited, "Café")
        assertNotNull(entityHit)
        assertEquals("scene-2", entityHit!!.firstFragmentId)

        // Blank or absent queries return null.
        assertNull(BookSearchEngine.searchChapter(edited, "   "))
        assertNull(BookSearchEngine.searchChapter(edited, "nonexistent-phrase"))
    }

    @Test
    fun findsReplaceCandidatesWithExactStructuralPaths() {
        val xhtml = """
            <html><body>
              <p>Hello Kaelen.</p>
              <p>Kaelensky is unrelated.</p>
              <div><p>Hello Kaelen.</p></div>
            </body></html>
        """.trimIndent()

        val edited = BookPipeline.run(
            originalMarkup = xhtml,
            chapterHref = "OEBPS/ch5.xhtml",
            termRules = listOf(TermRule(original = "Kaelen", replacement = "Caelan", wholeWord = true))
        )

        val candidates = BookSearchEngine.findReplaceCandidates(
            document = edited,
            query = "Kaelen",
            caseSensitive = false,
            wholeWord = true
        )

        assertEquals(2, candidates.size)
        assertEquals("p[0]", candidates[0].structuralPath)
        assertEquals(0, candidates[0].occurrenceIndex)
        assertEquals("Hello Kaelen.", candidates[0].originalText)

        assertEquals("div[2]/p[0]", candidates[1].structuralPath)
        assertEquals(1, candidates[1].occurrenceIndex)
        assertEquals("Hello Kaelen.", candidates[1].originalText)
    }

    @Test
    fun supportsWholeWordCaseSensitivityAndOccurrenceSnippets() {
        val xhtml = """
            <html><body>
              <p id="p1">Sunlit sundown brings the sun and Sun back.</p>
              <p id="p2">A café in the evening; another CAFÉ nearby.</p>
              <p id="p3">Second sun mention here.</p>
              <p id="p4">Third sun mention here.</p>
            </body></html>
        """.trimIndent()

        val doc = BookPipeline.run(originalMarkup = xhtml, chapterHref = "OEBPS/ch6.xhtml")

        // Whole-word case-insensitive excludes "Sunlit" and "sundown".
        val wholeHit = BookSearchEngine.searchChapter(
            document = doc,
            query = "sun",
            caseSensitive = false,
            wholeWord = true,
            maxSnippetsPerChapter = 3
        )
        assertNotNull(wholeHit)
        assertEquals(4, wholeHit!!.matchCount)
        assertEquals(3, wholeHit.occurrences.size)
        assertEquals("p1", wholeHit.firstFragmentId)
        assertEquals(
            "sun",
            wholeHit.snippet.substring(wholeHit.matchStartInSnippet, wholeHit.matchEndInSnippet)
        )

        // Whole-word case-sensitive matches only exact "Sun".
        val exactHit = BookSearchEngine.searchChapter(
            document = doc,
            query = "Sun",
            caseSensitive = true,
            wholeWord = true
        )
        assertNotNull(exactHit)
        assertEquals(1, exactHit!!.matchCount)
        assertEquals(
            "Sun",
            exactHit.snippet.substring(exactHit.matchStartInSnippet, exactHit.matchEndInSnippet)
        )

        // Unicode accented word boundary matching works for café / CAFÉ.
        assertEquals(
            2,
            BookSearchEngine.countOccurrencesInChapter(doc, "café", caseSensitive = false, wholeWord = true)
        )
        assertEquals(
            1,
            BookSearchEngine.countOccurrencesInChapter(doc, "café", caseSensitive = true, wholeWord = true)
        )
    }

    @Test
    fun findsHighlightRangesFormatsSummariesAndDeduplicatesHistory() {
        val ranges = BookSearchEngine.findSnippetHighlightRanges(
            snippet = "Sunlit sun and SUN shine.",
            query = "sun",
            caseSensitive = false,
            wholeWord = true
        )
        assertEquals(listOf(7 until 10, 15 until 18), ranges)
        assertTrue(BookSearchEngine.findSnippetHighlightRanges("abc", "   ").isEmpty())

        assertEquals(
            "",
            BookSearchEngine.formatSearchScopeSummary("   ", 0, 0)
        )
        assertEquals(
            "No \"qi\" found in this chapter",
            BookSearchEngine.formatSearchScopeSummary("qi", 0, 0, currentChapterOnly = true)
        )
        assertEquals(
            "1 match for \"qi\" in this chapter",
            BookSearchEngine.formatSearchScopeSummary("qi", 1, 1, currentChapterOnly = true)
        )
        assertEquals(
            "200+ matches across 200+ chapters",
            BookSearchEngine.formatSearchScopeSummary("qi", 200, 200, currentChapterOnly = false, truncated = true)
        )

        val history1 = BookSearchEngine.pushRecentSearch(listOf("Kaelen", "Dao", "Sword"), "  kaelen ", maxItems = 3)
        assertEquals(listOf("kaelen", "Dao", "Sword"), history1)
        val history2 = BookSearchEngine.pushRecentSearch(history1, "Lotus", maxItems = 3)
        assertEquals(listOf("Lotus", "kaelen", "Dao"), history2)
        assertEquals(listOf("Lotus", "kaelen", "Dao"), BookSearchEngine.pushRecentSearch(history2, "   ", maxItems = 3))
    }

    @Test
    fun v219RegressionsAnchorFallbackEllipsisGuardCombiningMarksAndWhitespace() {
        val xhtml = """
            <html><body>
              <p>A paragraph without any id holding double spaces and café.</p>
              <p>Combining cafe&#x0301;x must not match.</p>
            </body></html>
        """.trimIndent()
        val doc = BookPipeline.run(originalMarkup = xhtml, chapterHref = "OEBPS/reg.xhtml")

        // V219-2: structuralPath and quoteExact populated even without HTML id.
        val noIdHit = BookSearchEngine.searchChapter(doc, "double")
        assertNotNull(noIdHit)
        assertNull(noIdHit!!.firstFragmentId)
        assertEquals("p[0]", noIdHit.firstStructuralPath)
        assertEquals("double", noIdHit.firstQuoteExact)
        assertEquals("p[0]", noIdHit.occurrences.first().structuralPath)

        // V219-3: Clipped ellipsis edge rejects unverified secondary whole-word hit,
        // while guaranteedRange is always preserved.
        val clipped = BookSearchEngine.findSnippetHighlightRanges(
            snippet = "…sun here and sun again…",
            query = "sun",
            caseSensitive = false,
            wholeWord = true,
            guaranteedRange = 14 until 17
        )
        assertEquals(listOf(14 until 17), clipped)

        // V219-5: Combining mark after "cafe" prevents false whole-word match.
        val cafeHit = BookSearchEngine.searchChapter(doc, "cafe", caseSensitive = false, wholeWord = true)
        assertNull(cafeHit)

        // NEW-2: preserveWhitespace finds intentional double spaces on edited text & raw blocks.
        val spacedDoc = BookPipeline.run(
            originalMarkup = xhtml,
            chapterHref = "OEBPS/reg.xhtml",
            paragraphOverrides = listOf(
                BlockOverride(
                    elementPath = "p[0]",
                    originalText = "A paragraph without any id holding double spaces and café.",
                    editedText = "Text with double  spaces preserved."
                )
            )
        )
        assertNull(BookSearchEngine.searchChapter(spacedDoc, "  ", preserveWhitespace = false))
        val wsHit = BookSearchEngine.searchChapter(spacedDoc, "  ", preserveWhitespace = true)
        assertNotNull(wsHit)
        assertEquals(1, wsHit!!.matchCount)
        assertEquals(
            "1 match for \"  \" in this chapter",
            BookSearchEngine.formatSearchScopeSummary("  ", 1, 1, currentChapterOnly = true, preserveWhitespace = true)
        )
        val rawSpaceBlock = doc.blocks.first().let { eb ->
            eb.copy(block = eb.block.copy(visibleText = "Source with double  spaces."))
        }
        val rawSpaceDoc = doc.copy(blocks = listOf(rawSpaceBlock))
        assertEquals(1, BookSearchEngine.findReplaceCandidates(rawSpaceDoc, "  ", preserveWhitespace = true).size)
    }
}
