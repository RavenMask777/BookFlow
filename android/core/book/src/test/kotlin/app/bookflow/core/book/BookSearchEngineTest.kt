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
}
