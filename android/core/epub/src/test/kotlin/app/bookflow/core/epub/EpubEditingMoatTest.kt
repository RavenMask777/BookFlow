package app.bookflow.core.epub

import app.bookflow.core.model.BookManifest
import app.bookflow.core.model.SpineItem
import app.bookflow.core.model.TocEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubEditingMoatTest {

    @Test
    fun consistencyCheckerClustersNearDuplicateProperNames() {
        val chapters = listOf(
            Triple(0, "Chapter 1", "Kaelen walked north. Kaelen met Mara. Kaelin waved."),
            Triple(1, "Chapter 2", "Kaelan spoke with Kaelen about The Citadel and TheCitadel."),
            Triple(2, "Chapter 3", "Kaelen waited. The knights returned. The Knights slept.")
        )
        val clusters = EpubEditingMoatEngine.findProperNameClusters(chapters)
        val kaelen = clusters.firstOrNull { it.canonicalTerm == "Kaelen" }
        assertEquals("Kaelen", kaelen?.canonicalTerm)
        assertEquals(4, kaelen?.canonicalCount)
        val variantTerms = kaelen?.variants?.map { it.term }?.toSet()
        assertEquals(setOf("Kaelin", "Kaelan"), variantTerms)

        // Already replaced variants are excluded
        val filtered = EpubEditingMoatEngine.findProperNameClusters(
            chapters = chapters,
            existingReplacedTerms = setOf("Kaelin", "Kaelan")
        )
        assertTrue(filtered.none { it.canonicalTerm == "Kaelen" })
    }

    @Test
    fun bookWideFindAndReplaceSupportsWholeWordAndCaseSensitivity() {
        val chapters = listOf(
            Triple(0, "Ch 1", "The archmage entered.\n\nThe archive held another archmage."),
            Triple(1, "Ch 2", "ARCHMAGE spoke softly.")
        )
        val matches = EpubEditingMoatEngine.findBookWideReplaceMatches(
            chapters = chapters,
            chapterHrefs = listOf("ch1.xhtml", "ch2.xhtml"),
            query = "archmage",
            caseSensitive = false,
            wholeWord = true
        )
        assertEquals(3, matches.size)
        val replaced = EpubEditingMoatEngine.applyReplaceToParagraph(
            text = "An archmage saw archmages.",
            query = "archmage",
            replacement = "sage",
            caseSensitive = false,
            wholeWord = true
        )
        assertEquals("An sage saw archmages.", replaced)
    }

    @Test
    fun bookHealthReportFindsOversizedImagesUnmanifestedMissingNavAndMissingFonts() {
        val opfXml = """
            <package>
              <manifest>
                <item id="c1" href="text/ch1.xhtml" media-type="application/xhtml+xml"/>
                <item id="c2" href="text/ch2.xhtml" media-type="application/xhtml+xml"/>
                <item id="img1" href="images/huge.png" media-type="image/png"/>
                <item id="css1" href="styles/main.css" media-type="text/css"/>
              </manifest>
            </package>
        """.trimIndent()
        val files = mapOf(
            "OEBPS/content.opf" to opfXml,
            "OEBPS/text/ch1.xhtml" to "<html><body><img src=\"../images/huge.png\"/></body></html>",
            "OEBPS/text/ch2.xhtml" to "<html><body><p>Unlisted</p></body></html>",
            "OEBPS/styles/main.css" to "@font-face { font-family: 'Lost'; src: url('../fonts/missing.woff2'); }"
        )
        val entrySizes = mapOf(
            "mimetype" to 20L,
            "META-INF/container.xml" to 200L,
            "OEBPS/content.opf" to opfXml.length.toLong(),
            "OEBPS/text/ch1.xhtml" to 100L,
            "OEBPS/text/ch2.xhtml" to 100L,
            "OEBPS/images/huge.png" to 2_500_000L,
            "OEBPS/images/orphan.jpg" to 40_000L,
            "OEBPS/styles/main.css" to 120L
        )
        val manifest = BookManifest(
            bookId = "b1",
            title = "Test",
            author = "Author",
            sourceUri = null,
            fileSha256 = "abc",
            opfDir = "OEBPS",
            spine = listOf(
                SpineItem(0, "c1", "OEBPS/text/ch1.xhtml", "Chapter 1"),
                SpineItem(1, "c2", "OEBPS/text/ch2.xhtml", "Chapter 2")
            ),
            toc = listOf(
                TocEntry("Chapter 1", "OEBPS/text/ch1.xhtml", 0),
                TocEntry("Ghost Chapter", "OEBPS/text/ghost.xhtml", 0)
            )
        )

        val report = EpubEditingMoatEngine.analyzeBookHealth(
            manifest = manifest,
            entrySizes = entrySizes,
            readTextEntry = { path -> files[path] }
        )
        val kinds = report.issues.map { it.kind }.toSet()
        assertTrue(HealthIssueKind.OVERSIZED_IMAGE in kinds)
        assertTrue(HealthIssueKind.UNMANIFESTED_FILE in kinds)
        assertTrue(HealthIssueKind.MISSING_NAV_ENTRY in kinds)
        assertTrue(HealthIssueKind.BROKEN_TOC_LINK in kinds)
        assertTrue(HealthIssueKind.MISSING_FONT in kinds)
    }

    @Test
    fun exportChangeReportCountsPerChapterTermsAndParagraphRewrites() {
        val tmp = File.createTempFile("bookflow_moat_", ".epub")
        try {
            ZipOutputStream(FileOutputStream(tmp)).use { zos ->
                zos.putNextEntry(ZipEntry("OEBPS/ch1.xhtml"))
                zos.write("<html><body><p>OldHero met OldHero here.</p><p>Keep me.</p></body></html>".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("OEBPS/ch2.xhtml"))
                zos.write("<html><body><p>Rewrite this line.</p></body></html>".toByteArray())
                zos.closeEntry()
            }
            val manifest = BookManifest(
                bookId = "b1",
                title = "Test",
                author = "Author",
                sourceUri = null,
                fileSha256 = "abc",
                opfDir = "OEBPS",
                spine = listOf(
                    SpineItem(0, "c1", "OEBPS/ch1.xhtml", "Chapter One"),
                    SpineItem(1, "c2", "OEBPS/ch2.xhtml", "Chapter Two")
                ),
                toc = emptyList()
            )
            val report = EpubEditingMoatEngine.buildExportChangeReport(
                sourceEpub = tmp,
                manifest = manifest,
                rules = listOf(TermReplacementSpec("OldHero", "NewHero", caseSensitive = true, wholeWord = true)),
                paragraphEdits = listOf(
                    ParagraphReplacementSpec(
                        chapterHref = "OEBPS/ch2.xhtml",
                        originalText = "Rewrite this line.",
                        editedText = "Rewritten cleanly."
                    )
                )
            )
            assertEquals(2, report.modifiedChapterCount)
            assertEquals(2, report.totalTermReplacements)
            assertEquals(1, report.totalParagraphRewrites)
            assertEquals("2 chapters differ: 2 term replacements, 1 paragraph rewrite", report.formatHeadline())
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun repeatedWordCheckFindsAdjacentDuplicates() {
        val issues = EpubEditingMoatEngine.findRepeatedWords("She walked to the the bright gate gate.")
        assertEquals(2, issues.size)
        assertEquals("the", issues[0].suggestion)
        assertEquals("gate", issues[1].suggestion)
    }
}
