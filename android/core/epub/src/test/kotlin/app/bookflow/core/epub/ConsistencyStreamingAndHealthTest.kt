package app.bookflow.core.epub

import app.bookflow.core.model.BookManifest
import app.bookflow.core.model.SpineItem
import app.bookflow.core.model.TocEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsistencyStreamingAndHealthTest {

    @Test
    fun streamingMatchesInMemoryAndComputesExactCoOccurrence() {
        val chapters = listOf(
            Triple(
                0,
                "Chapter 1",
                """
                The scout followed Kaelen across the valley.

                By dusk Kaelen reached the gate, and Kaelin stood nearby.

                Later Kaelin met Kaelen by the tower again.

                Alone on the ridge, Kaelen watched the stars.
                """.trimIndent()
            ),
            Triple(
                1,
                "Chapter 2",
                """
                Inside the hall, Elena spoke with Elena's mentor about Elenor.

                That morning Elenor arrived late.

                Every evening Elenor trained alone while Elena read maps.
                """.trimIndent()
            )
        )

        val inMemory = EpubEditingMoatEngine.findProperNameClusters(chapters)
        val progressCalls = mutableListOf<Pair<Int, Int>>()
        val streaming = EpubEditingMoatEngine.findProperNameClustersStreaming(
            chapterCount = chapters.size,
            chapterIndexAt = { idx -> chapters[idx].first },
            chapterTitleAt = { idx -> chapters[idx].second },
            readChapterPlainText = { idx -> chapters[idx].third },
            onProgress = { done, total -> progressCalls.add(done to total) }
        )

        assertEquals(inMemory, streaming)
        assertEquals(listOf(1 to 2, 2 to 2), progressCalls)
        val kaelen = streaming.first { it.canonicalTerm == "Kaelen" }
        val kaelin = kaelen.variants.first { it.term == "Kaelin" }
        assertEquals(2, kaelin.coOccurrenceParagraphs)
        assertEquals(ConsistencyConfidence.POSSIBLE, kaelin.confidence)
    }

    @Test
    fun streamingCheckCancelledAbortsBeforeReadingRemainingChapters() {
        var reads = 0
        var threw = false
        try {
            EpubEditingMoatEngine.findProperNameClustersStreaming(
                chapterCount = 10,
                chapterIndexAt = { it },
                chapterTitleAt = { "Chapter ${it + 1}" },
                readChapterPlainText = {
                    reads++
                    "Kaelen walked down the road. Kaelin followed."
                },
                checkCancelled = {
                    if (reads >= 2) throw InterruptedException("cancelled")
                }
            )
        } catch (_: InterruptedException) {
            threw = true
        }
        assertTrue(threw)
        assertEquals(2, reads)
    }

    @Test
    fun extractPlainTextFromXhtmlStripsNoiseAndDecodesEntities() {
        val xhtml = """
            <html>
              <head><title>IgnoredHead</title><style>.x{color:red;}</style></head>
              <body>
                <!-- IgnoredComment -->
                <script>var BadName = 1;</script>
                <p>Kaelen &amp; Lyra&#39;s sword shone.</p>
                <p>Then &quot;Kaelin&quot; arrived&#x21;</p>
              </body>
            </html>
        """.trimIndent()
        val text = EpubEditingMoatEngine.extractPlainTextFromXhtml(xhtml)
        assertFalse(text.contains("IgnoredHead"))
        assertFalse(text.contains("IgnoredComment"))
        assertFalse(text.contains("BadName"))
        assertTrue(text.contains("Kaelen & Lyra's sword shone."))
        assertTrue(text.contains("Then \"Kaelin\" arrived!"))
    }

    @Test
    fun healthReportSkipsFrontMatterMissingNavButFlagsBodyChapters() {
        val manifest = BookManifest(
            bookId = "book-1",
            title = "Sample Novel",
            author = "Author",
            sourceUri = null,
            fileSha256 = "0".repeat(64),
            opfDir = "OEBPS",
            spine = listOf(
                SpineItem(index = 0, id = "s0", href = "OEBPS/cover.xhtml", title = "", linear = true, mediaType = "application/xhtml+xml"),
                SpineItem(index = 1, id = "s1", href = "OEBPS/01_titlepage.xhtml", title = "", linear = true, mediaType = "application/xhtml+xml"),
                SpineItem(index = 2, id = "s2", href = "OEBPS/synopsis.xhtml", title = "", linear = true, mediaType = "application/xhtml+xml"),
                SpineItem(index = 3, id = "s3", href = "OEBPS/inline_toc.xhtml", title = "", linear = true, mediaType = "application/xhtml+xml"),
                SpineItem(index = 4, id = "s4", href = "OEBPS/ch1.xhtml", title = "Chapter 1", linear = true, mediaType = "application/xhtml+xml"),
                SpineItem(index = 5, id = "s5", href = "OEBPS/ch2.xhtml", title = "Chapter 2", linear = true, mediaType = "application/xhtml+xml")
            ),
            toc = listOf(
                TocEntry(title = "Chapter 1", href = "OEBPS/ch1.xhtml", level = 0)
            )
        )
        val report = EpubEditingMoatEngine.analyzeBookHealth(
            manifest = manifest,
            entrySizes = manifest.spine.associate { it.href to 1024L },
            readTextEntry = { "" }
        )
        val navIssues = report.issues.filter { it.kind == HealthIssueKind.MISSING_NAV_ENTRY }
        assertEquals(1, navIssues.size)
        assertEquals("OEBPS/ch2.xhtml", navIssues.first().archivePath)
    }
}
