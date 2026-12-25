package app.bookflow.core.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookDocumentParserTest {

    @Test
    fun parsesWellFormedXhtmlWithExactSourceSpans() {
        val xhtml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE html>
            <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="en">
            <head><title>Chapter One</title></head>
            <body>
              <h1 id="ch1">The Arrival</h1>
              <p class="lead">It was <em>a quiet</em> evening at Caf&eacute; Noir &mdash; truly peaceful.</p>
            </body>
            </html>
        """.trimIndent()

        val doc = BookDocumentParser.parse(xhtml, chapterHref = "OEBPS/text/ch1.xhtml")
        assertEquals("OEBPS/text/ch1.xhtml", doc.chapterHref)
        assertEquals("Chapter One", doc.title)
        assertEquals("en", doc.language)
        assertEquals(2, doc.blocks.size)

        val heading = doc.blocks[0]
        assertEquals(BlockKind.HEADING, heading.kind)
        assertEquals(1, heading.headingLevel)
        assertEquals("ch1", heading.elementId)
        assertEquals("h1[0]", heading.structuralPath)
        assertEquals("The Arrival", heading.visibleText)
        assertEquals("<h1 id=\"ch1\">The Arrival</h1>", heading.sliceOriginalOuter(xhtml))
        assertEquals("The Arrival", heading.sliceOriginalInner(xhtml))

        val para = doc.blocks[1]
        assertEquals(BlockKind.PARAGRAPH, para.kind)
        assertEquals("p[1]", para.structuralPath)
        assertEquals("It was a quiet evening at Café Noir — truly peaceful.", para.visibleText)
        assertTrue(para.hasInlineMarkup)
        assertEquals(
            "It was <em>a quiet</em> evening at Caf&eacute; Noir &mdash; truly peaceful.",
            para.sliceOriginalInner(xhtml)
        )
        assertTrue(para.openTagSpan.isExplicit)
        assertTrue(para.closeTagSpan.isExplicit)
        assertTrue(para.openTagSpan.startLine > 1)
    }

    @Test
    fun recoversGracefullyFromMessyBrokenHtml() {
        val messy = """
            <HTML><BODY>
            <P>First paragraph without close tag
            <P>Second <i>unclosed italic paragraph with stray & ampersand
            <div><p>Nested inside div</p></div>
            <div>Leaf div prose</div>
            </BODY>
        """.trimIndent()

        val doc = BookDocumentParser.parse(messy, chapterHref = "text/messy.html")
        assertEquals(4, doc.blocks.size)
        assertEquals("First paragraph without close tag", doc.blocks[0].visibleText)
        assertTrue(doc.blocks[1].visibleText.contains("unclosed italic paragraph with stray & ampersand"))
        // Parent div containing <p> is NOT duplicated; only leaf blocks are emitted.
        assertEquals("Nested inside div", doc.blocks[2].visibleText)
        assertEquals("div[2]/p[0]", doc.blocks[2].structuralPath)
        assertEquals("Leaf div prose", doc.blocks[3].visibleText)
        assertEquals(BlockKind.DIV_PROSE, doc.blocks[3].kind)
        assertTrue(doc.parseDiagnostics.isNotEmpty())
    }

    @Test
    fun spokenTextPreservesWordsAcrossInlineTagsAndFiltersRubyAndNoterefs() {
        val xhtml = """
            <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
            <body>
              <p>An un<em>believ</em><strong>able</strong> day<sup epub:type="noteref"><a href="#n1">1</a></sup> with <ruby>日本語<rt>にほんご</rt></ruby> text.</p>
              <aside epub:type="footnote" id="n1"><p>Footnote body that speech skips.</p></aside>
            </body>
            </html>
        """.trimIndent()

        val doc = BookDocumentParser.parse(xhtml, chapterHref = "OEBPS/ch2.xhtml")
        val prose = doc.blocks[0]
        assertEquals("An unbelievable day with 日本語 text.", prose.spokenText)
        assertEquals(1, prose.footnoteRefCount)
        assertTrue(prose.hasProtectedMedia)

        val footnote = doc.blocks[1]
        assertTrue(footnote.isFootnoteContainer)

        val spoken = doc.extractSpokenParagraphs()
        assertEquals(1, spoken.size)
        assertEquals("An unbelievable day with 日本語 text.", spoken[0].text)
    }

    @Test
    fun blockIdsAreDeterministicAndUniquePerPath() {
        val xhtml = "<body><p>Alpha</p><p>Beta</p></body>"
        val first = BookDocumentParser.parse(xhtml, chapterHref = "OEBPS/ch1.xhtml")
        val second = BookDocumentParser.parse(xhtml, chapterHref = "/OEBPS\\ch1.xhtml")

        assertEquals(first.blocks[0].blockId, second.blocks[0].blockId)
        assertEquals(first.blocks[1].blockId, second.blocks[1].blockId)
        assertNotEquals(first.blocks[0].blockId, first.blocks[1].blockId)
        assertNotNull(first.findBlockById(first.blocks[0].blockId))
        assertNotNull(first.findBlockByPath("p[1]"))
        assertNull(first.findBlockByElementId("missing"))
    }

    @Test
    fun pipelineAppliesSourceOverrideParagraphEditsAndTermRulesInOrder() {
        val original = "<body><p>Original text with Kaelen.</p><pre>val name = \"Kaelen\"</pre></body>"
        val overrideHtml = "<body><p>Overridden text with Kaelen.</p><pre>val name = \"Kaelen\"</pre></body>"

        val baseDoc = BookDocumentParser.parse(overrideHtml, chapterHref = "ch1.xhtml")
        val p0Id = baseDoc.blocks[0].blockId

        val edited = BookPipeline.run(
            originalMarkup = original,
            chapterHref = "ch1.xhtml",
            sourceOverrideMarkup = overrideHtml,
            paragraphOverrides = listOf(
                BlockOverride(blockId = p0Id, editedText = "Edited Kaelen meets Kaelen.")
            ),
            termRules = listOf(
                TermRule(original = "Kaelen", replacement = "Caelan", wholeWord = true)
            )
        )

        assertTrue(edited.hasSourceOverride)
        assertEquals(1, edited.totalParagraphEdits)
        assertEquals(2, edited.totalTermReplacements)
        assertEquals("Edited Caelan meets Caelan.", edited.blocks[0].effectiveText)
        assertEquals("Edited Caelan meets Caelan.", edited.blocks[0].effectiveSpokenText)
        // Preformatted code blocks stay untouched by term rules.
        assertEquals("val name = \"Kaelen\"", edited.blocks[1].effectiveText)
        assertEquals(0, edited.blocks[1].termReplacementCount)
        assertFalse(edited.source.originalSource == original)
    }

    @Test
    fun strictXmlModeParsesNamespacedXhtmlWithPositions() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml">
              <head><title>XML Strict</title></head>
              <body>
                <p id="p1" xml:lang="fr">Bonjour &amp; salut.</p>
              </body>
            </html>
        """.trimIndent()

        val doc = BookDocumentParser.parse(
            rawMarkup = xml,
            chapterHref = "OEBPS/xml.xhtml",
            mode = ParseMode.XML_STRICT
        )
        assertEquals(1, doc.blocks.size)
        assertEquals("fr", doc.blocks[0].language)
        assertEquals("Bonjour & salut.", doc.blocks[0].visibleText)
        assertTrue(doc.blocks[0].openTagSpan.isExplicit)
    }

    @Test
    fun pipelineUsesTwoPassSingleConsumeMatching() {
        val xhtml = "<body><p>Yes.</p><p>No.</p><p>Yes.</p></body>"
        val edited = BookPipeline.run(
            originalMarkup = xhtml,
            chapterHref = "OEBPS/ch3.xhtml",
            paragraphOverrides = listOf(
                // Exact structural path at p[2] must NOT be stolen by earlier identical p[0].
                BlockOverride(elementPath = "p[2]", originalText = "Yes.", editedText = "Indeed."),
                // Generic "root" fallback consumes only the first remaining matching block (p[0]).
                BlockOverride(elementPath = "root", originalText = "Yes.", editedText = "Certainly.")
            )
        )

        assertEquals(2, edited.totalParagraphEdits)
        assertEquals("Certainly.", edited.blocks[0].effectiveText)
        assertEquals("No.", edited.blocks[1].effectiveText)
        assertEquals("Indeed.", edited.blocks[2].effectiveText)
    }

    @Test
    fun formatPlainTextPrependsMissingTitleAndSkipsDuplicateHeading() {
        val withHeading = "<body><h1>Chapter One</h1><p>Opening line.</p></body>"
        val docWithHeading = BookPipeline.run(originalMarkup = withHeading, chapterHref = "ch1.xhtml")
        assertEquals(
            "Chapter One\n\nOpening line.",
            docWithHeading.formatPlainText(chapterTitle = "chapter one")
        )

        val withoutHeading = "<body><p>Opening line.</p><p>Second line.</p></body>"
        val docWithoutHeading = BookPipeline.run(originalMarkup = withoutHeading, chapterHref = "ch2.xhtml")
        assertEquals(
            "Chapter Two\n\nOpening line.\n\nSecond line.",
            docWithoutHeading.formatPlainText(chapterTitle = "Chapter Two")
        )
    }
}
