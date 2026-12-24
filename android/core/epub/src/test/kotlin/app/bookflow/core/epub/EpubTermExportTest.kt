package app.bookflow.core.epub

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class EpubTermExportTest {

    private fun sha256(file: File): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest()
    }

    @Test
    fun splitAndReplacePlainTextRespectsLongestMatchWholeWordAndNoCascade() {
        val rules = listOf(
            TermReplacementSpec("Hero", "Champion", caseSensitive = true, wholeWord = true),
            TermReplacementSpec("Heroic Sword", "Blade of Champion", caseSensitive = false, wholeWord = true),
            TermReplacementSpec("Champion", "Victor", caseSensitive = false, wholeWord = true),
            TermReplacementSpec("Disabled", "Ignored", enabled = false)
        )
        val (out, count) = EpubTermExportEngine.splitAndReplacePlainText(
            "Hero lifted the heroic sword while hero and Disabled watched.",
            rules
        )
        assertEquals(2, count)
        assertEquals("Champion lifted the Blade of Champion while hero and Disabled watched.", out)
    }

    @Test
    fun replaceVisibleProseInXhtmlProtectsMarkupAttributesHeadScriptsStylesAndSvg() {
        val xhtml = """
            <?xml version="1.0" encoding="utf-8"?>
            <!DOCTYPE html>
            <html xmlns="http://www.w3.org/1999/xhtml">
            <head>
              <title>Hero Chronicle</title>
              <style>.Hero { color: #111; }</style>
              <script>var Hero = "Hero";</script>
            </head>
            <body>
              <!-- Hero comment untouched -->
              <svg viewBox="0 0 10 10"><text>Hero</text></svg>
              <p id="Hero" class="Hero-line"><a href="Hero.xhtml">The Hero&rsquo;s sword</a> met Hero.</p>
            </body>
            </html>
        """.trimIndent()

        val rules = listOf(
            TermReplacementSpec("Hero", "Alden", caseSensitive = false, wholeWord = true)
        )
        val (out, count) = EpubTermExportEngine.replaceVisibleProseInXhtml(xhtml, rules)

        assertEquals(2, count)
        assertTrue(out.contains("<title>Hero Chronicle</title>"))
        assertTrue(out.contains("<style>.Hero { color: #111; }</style>"))
        assertTrue(out.contains("var Hero = \"Hero\";"))
        assertTrue(out.contains("<!-- Hero comment untouched -->"))
        assertTrue(out.contains("<svg viewBox=\"0 0 10 10\"><text>Hero</text></svg>"))
        assertTrue(out.contains("<p id=\"Hero\" class=\"Hero-line\"><a href=\"Hero.xhtml\">"))
        assertTrue(out.contains("The Alden\u2019s sword"))
        assertTrue(out.contains("met Alden."))
        assertFalse(out.contains("met Hero."))
    }

    @Test
    fun exportModifiedEpubWritesOcfCompliantCopyAndLeavesSourceByteIdentical() {
        val src = File.createTempFile("bf-src", ".epub")
        val dst = File.createTempFile("bf-dst", ".epub")
        src.deleteOnExit()
        dst.deleteOnExit()

        val fakePng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02)
        val svgContent = """<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"><circle cx="5" cy="5" r="4"/></svg>"""
        val cssContent = "body { font-family: serif; }"

        ZipOutputStream(FileOutputStream(src)).use { zos ->
            fun add(name: String, data: ByteArray) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(data)
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip".toByteArray(Charsets.US_ASCII))
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>""".toByteArray()
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Glossary Test</dc:title><dc:creator>Author</dc:creator></metadata><manifest><item id="ch1" href="Text/ch1.xhtml" media-type="application/xhtml+xml"/><item id="css" href="Styles/style.css" media-type="text/css"/><item id="svg" href="Images/diagram.svg" media-type="image/svg+xml"/><item id="png" href="Images/cover.png" media-type="image/png"/></manifest><spine><itemref idref="ch1"/></spine></package>""".toByteArray()
            )
            add(
                "OEBPS/Text/ch1.xhtml",
                """<?xml version="1.0" encoding="utf-8"?><html xmlns="http://www.w3.org/1999/xhtml"><head><title>Hero Title</title></head><body><p>Hero spoke to Hero.</p></body></html>""".toByteArray()
            )
            add("OEBPS/Styles/style.css", cssContent.toByteArray())
            add("OEBPS/Images/diagram.svg", svgContent.toByteArray())
            add("OEBPS/Images/cover.png", fakePng)
        }

        val sourceHashBefore = sha256(src)
        val rules = listOf(TermReplacementSpec("Hero", "Kael", caseSensitive = true, wholeWord = true))

        val preview = EpubTermExportEngine.previewReplacementSummary(src, rules)
        assertEquals(1, preview.modifiedEntryCount)
        assertEquals(2, preview.totalReplacements)

        val exportRes = FileOutputStream(dst).use { out ->
            EpubTermExportEngine.exportModifiedEpub(src, out, rules)
        }
        assertEquals(1, exportRes.modifiedEntryCount)
        assertEquals(2, exportRes.totalReplacements)
        assertTrue(exportRes.outputBytesWritten > 0L)

        // Original EPUB MUST remain untouched & byte-for-byte identical
        assertArrayEquals(sourceHashBefore, sha256(src))

        // Verify mimetype is FIRST and STORED uncompressed per EPUB OCF spec
        ZipFile(dst).use { zip ->
            val entries = zip.entries().toList()
            assertEquals("mimetype", entries.first().name)
            assertEquals(ZipEntry.STORED, entries.first().method)
            assertEquals("application/epub+zip", String(zip.getInputStream(entries.first()).readBytes(), Charsets.US_ASCII))
            val ch1Out = String(zip.getInputStream(zip.getEntry("OEBPS/Text/ch1.xhtml")).readBytes(), Charsets.UTF_8)
            assertTrue(ch1Out.contains("<title>Hero Title</title>"))
            assertTrue(ch1Out.contains("<p>Kael spoke to Kael.</p>"))
            assertArrayEquals(fakePng, zip.getInputStream(zip.getEntry("OEBPS/Images/cover.png")).readBytes())
            assertEquals(cssContent, String(zip.getInputStream(zip.getEntry("OEBPS/Styles/style.css")).readBytes(), Charsets.UTF_8))
        }

        // Verify exported EPUB parses cleanly and lists SVG + PNG in image gallery
        EpubStreamingParser.openSession(dst, "exported-copy").use { session ->
            val images = session.listImagePaths()
            assertTrue(images.contains("OEBPS/Images/cover.png"))
            assertTrue(images.contains("OEBPS/Images/diagram.svg"))

            val imgZipOut = ByteArrayOutputStream()
            val zippedCount = EpubTermExportEngine.exportArchiveImagesAsZip(session, images, imgZipOut)
            assertEquals(2, zippedCount)
            assertTrue(imgZipOut.size() > 0)
        }
    }

    @Test
    fun benchmarkLargeChapterGlossaryXhtmlRewriteCompletesQuickly() {
        val sb = StringBuilder(400_000)
        sb.append("<html xmlns=\"http://www.w3.org/1999/xhtml\"><body>")
        for (i in 0 until 5000) {
            sb.append("<p data-idx=\"").append(i).append("\">Hero").append(i % 25)
                .append(" walked across the courtyard with quiet resolve.</p>")
        }
        sb.append("</body></html>")

        val rules = (0 until 25).map { idx ->
            TermReplacementSpec("Hero$idx", "Champion$idx", caseSensitive = true, wholeWord = true)
        }

        val t0 = System.nanoTime()
        val (out, count) = EpubTermExportEngine.replaceVisibleProseInXhtml(sb.toString(), rules)
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0

        assertEquals(5000, count)
        assertTrue(out.contains("Champion0"))
        assertTrue("Expected 5000-paragraph XHTML glossary rewrite < 2000ms, took ${elapsedMs}ms", elapsedMs < 2000.0)
    }

    @Test
    fun compiledTermReplacerMatchesOneShotAndRunsMultiChapterStress() {
        val rules = (0 until 25).map { idx ->
            TermReplacementSpec(
                originalTerm = "Knight$idx",
                replacementTerm = "Paladin$idx",
                caseSensitive = idx % 2 == 0,
                wholeWord = true
            )
        }
        val compiled = EpubTermExportEngine.compileTermReplacer(rules)
        assertTrue(compiled != null)

        val chapterBody = StringBuilder(16_000).apply {
            append("<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>Knight0</title></head><body>")
            for (p in 0 until 40) {
                append("<p data-i=\"").append(p).append("\">Knight").append(p % 25)
                    .append(" and Knight").append((p + 7) % 25)
                    .append(" crossed the valley cleanly.</p>")
            }
            append("</body></html>")
        }.toString()

        val oneShot = EpubTermExportEngine.replaceVisibleProseInXhtml(chapterBody, rules)
        val reused = compiled!!.replaceVisibleProseInXhtml(chapterBody)
        assertEquals(oneShot.second, reused.second)
        assertEquals(oneShot.first, reused.first)

        val t0 = System.nanoTime()
        var totalHits = 0
        for (ch in 0 until 50) {
            totalHits += compiled.replaceVisibleProseInXhtml(chapterBody).second
        }
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0
        assertEquals(50 * 80, totalHits)
        assertTrue("Expected 50-chapter compiled XHTML replacement < 1500ms, took ${elapsedMs}ms", elapsedMs < 1500.0)
    }

    @Test
    fun replaceParagraphsInXhtmlPreservesAttributesAndHandlesWhitespaceAndLineBreaks() {
        val xhtml = """
            <?xml version="1.0" encoding="utf-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml">
            <head><title>Chapter 1</title></head>
            <body>
              <p class="mt-2 indent" data-id="p1">  The <em>ancient</em>
                blade   hummed quietly in the dark.  </p>
              <p class="mt-2" data-id="p2">Untouched second paragraph.</p>
            </body>
            </html>
        """.trimIndent()

        val edits = listOf(
            ParagraphReplacementSpec(
                chapterHref = "OEBPS/Text/ch1.xhtml",
                originalText = "The ancient blade hummed quietly in the dark.",
                editedText = "Line one fixed.\nLine two <clear> & ready."
            )
        )

        val (out, count) = EpubTermExportEngine.replaceParagraphsInXhtml(xhtml, edits)
        assertEquals(1, count)
        assertTrue(out.contains("""<p class="mt-2 indent" data-id="p1">Line one fixed.<br/>Line two &lt;clear&gt; &amp; ready.</p>"""))
        assertTrue(out.contains("""<p class="mt-2" data-id="p2">Untouched second paragraph.</p>"""))
        assertTrue(out.contains("<title>Chapter 1</title>"))
    }

    @Test
    fun exportModifiedEpubCombinesParagraphEditsAndGlossaryRulesAndPreparesShareFormats() {
        val src = File.createTempFile("bf-para-src", ".epub")
        val dst = File.createTempFile("bf-para-dst", ".epub")
        src.deleteOnExit()
        dst.deleteOnExit()

        val ch1Xhtml = """<?xml version="1.0" encoding="utf-8"?><html xmlns="http://www.w3.org/1999/xhtml"><head><title>Ch 1</title><script>var keep="ok";</script></head><body><h1>Chapter One</h1><p class="prose">Machine translated Hero line one.</p><p class="prose">Second sentence stays intact.</p></body></html>"""
        ZipOutputStream(FileOutputStream(src)).use { zos ->
            fun add(name: String, data: ByteArray) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(data)
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip".toByteArray(Charsets.US_ASCII))
            add("META-INF/container.xml", """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>""".toByteArray())
            add("OEBPS/content.opf", """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Para Test</dc:title></metadata><manifest><item id="ch1" href="Text/ch1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="ch1"/></spine></package>""".toByteArray())
            add("OEBPS/Text/ch1.xhtml", ch1Xhtml.toByteArray())
        }

        val paraEdits = listOf(
            ParagraphReplacementSpec(
                chapterHref = "OEBPS/Text/ch1.xhtml",
                originalText = "Machine translated Hero line one.",
                editedText = "Cleanly translated Hero paragraph."
            )
        )
        val rules = listOf(TermReplacementSpec("Hero", "Aria", caseSensitive = true, wholeWord = true))

        val preview = EpubTermExportEngine.previewReplacementSummary(src, rules, paraEdits)
        assertEquals(1, preview.modifiedEntryCount)
        assertEquals(1, preview.replacedParagraphs)
        assertEquals(1, preview.totalReplacements)

        val result = FileOutputStream(dst).use { out ->
            EpubTermExportEngine.exportModifiedEpub(src, out, rules, paraEdits)
        }
        assertEquals(1, result.replacedParagraphs)
        assertEquals(1, result.totalReplacements)

        ZipFile(dst).use { zip ->
            val exported = String(zip.getInputStream(zip.getEntry("OEBPS/Text/ch1.xhtml")).readBytes(), Charsets.UTF_8)
            assertTrue(exported.contains("""<p class="prose">Cleanly translated Aria paragraph.</p>"""))
            assertTrue(exported.contains("""<p class="prose">Second sentence stays intact.</p>"""))
        }

        val plain = EpubTermExportEngine.extractChapterPlainText(ch1Xhtml, rules, paraEdits, chapterTitle = "Chapter 1")
        assertTrue(plain.startsWith("Chapter 1\n\nChapter One"))
        assertTrue(plain.contains("Cleanly translated Aria paragraph."))
        assertTrue(plain.contains("Second sentence stays intact."))

        val cleanHtml = EpubTermExportEngine.prepareChapterHtmlForShare(ch1Xhtml, rules, paraEdits)
        assertFalse(cleanHtml.contains("<script"))
        assertTrue(cleanHtml.contains("""<p class="prose">Cleanly translated Aria paragraph.</p>"""))
    }

    @Test
    fun replaceParagraphsInXhtmlMatchesSharedSingleConsumeAndOccurrenceSpec() {
        val xhtml = """
            <?xml version="1.0" encoding="utf-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml">
            <head><title>Duplicates</title></head>
            <body>
              <p>Yes.</p>
              <p>Middle line.</p>
              <p>Yes.</p>
            </body>
            </html>
        """.trimIndent()

        // 1. Single text-only edit consumes once -> replaces ONLY the first "Yes."
        val (onceOut, onceCount) = EpubTermExportEngine.replaceParagraphsInXhtml(
            xhtml,
            listOf(ParagraphReplacementSpec(originalText = "Yes.", editedText = "Indeed."))
        )
        assertEquals(1, onceCount)
        assertTrue(onceOut.contains("<p>Indeed.</p>"))
        assertTrue(onceOut.contains("<p>Yes.</p>"))

        // 2. Single occurrenceIndex = 1 edit -> replaces ONLY the second "Yes."
        val (occOut, occCount) = EpubTermExportEngine.replaceParagraphsInXhtml(
            xhtml,
            listOf(ParagraphReplacementSpec(originalText = "Yes.", editedText = "Agreed.", occurrenceIndex = 1))
        )
        assertEquals(1, occCount)
        assertTrue(occOut.indexOf("<p>Yes.</p>") < occOut.indexOf("<p>Agreed.</p>"))

        // 3. Two distinct edits targeting p[0] and p[2] -> each paragraph receives its own edit
        val (bothOut, bothCount) = EpubTermExportEngine.replaceParagraphsInXhtml(
            xhtml,
            listOf(
                ParagraphReplacementSpec(elementPath = "p[0]", originalText = "Yes.", editedText = "First edit."),
                ParagraphReplacementSpec(elementPath = "p[2]", originalText = "Yes.", editedText = "Second edit.")
            )
        )
        assertEquals(2, bothCount)
        assertTrue(bothOut.contains("<p>First edit.</p>"))
        assertTrue(bothOut.contains("<p>Second edit.</p>"))
        assertTrue(bothOut.contains("<p>Middle line.</p>"))
    }

    @Test
    fun goldenExportRoundTripsValidEpub3Structure() {
        val src = File.createTempFile("bf-golden-src", ".epub")
        val dst = File.createTempFile("bf-golden-dst", ".epub")
        src.deleteOnExit()
        dst.deleteOnExit()
        try {
            ZipOutputStream(FileOutputStream(src)).use { zos ->
                fun put(name: String, content: String) {
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                put("mimetype", "application/epub+zip")
                put(
                    "META-INF/container.xml",
                    """<?xml version="1.0" encoding="UTF-8"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/package.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
                )
                put(
                    "OEBPS/package.opf",
                    """<?xml version="1.0" encoding="UTF-8"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="uid">urn:uuid:11111111-2222-3333-4444-555555555555</dc:identifier><dc:title>Golden Book</dc:title><dc:language>en</dc:language></metadata><manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/><item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="ch1"/></spine></package>"""
                )
                put(
                    "OEBPS/nav.xhtml",
                    """<?xml version="1.0" encoding="UTF-8"?><html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><head><title>Nav</title></head><body><nav epub:type="toc"><ol><li><a href="ch1.xhtml">Chapter One</a></li></ol></nav></body></html>"""
                )
                put(
                    "OEBPS/ch1.xhtml",
                    """<?xml version="1.0" encoding="UTF-8"?><html xmlns="http://www.w3.org/1999/xhtml"><head><title>Chapter One</title></head><body><p>Kaelin spoke to Mara.</p><p>Rewrite me please.</p></body></html>"""
                )
            }

            val res = FileOutputStream(dst).use { out ->
                EpubTermExportEngine.exportModifiedEpub(
                    sourceEpub = src,
                    outputStream = out,
                    rules = listOf(TermReplacementSpec("Kaelin", "Kaelen", caseSensitive = true, wholeWord = true)),
                    paragraphEdits = listOf(
                        ParagraphReplacementSpec(
                            chapterHref = "OEBPS/ch1.xhtml",
                            originalText = "Rewrite me please.",
                            editedText = "Rewritten cleanly."
                        )
                    )
                )
            }
            assertEquals(1, res.modifiedEntryCount)
            assertEquals(1, res.totalReplacements)
            assertEquals(1, res.replacedParagraphs)

            ZipFile(dst).use { zip ->
                val entries = zip.entries().toList()
                assertEquals("mimetype", entries.first().name)
                assertEquals(ZipEntry.STORED, entries.first().method)
                assertTrue(zip.getEntry("META-INF/container.xml") != null)
                assertTrue(zip.getEntry("OEBPS/package.opf") != null)
                assertTrue(zip.getEntry("OEBPS/nav.xhtml") != null)
                val ch1 = zip.getInputStream(zip.getEntry("OEBPS/ch1.xhtml")).use { it.readBytes() }.toString(Charsets.UTF_8)
                assertTrue(ch1.contains("Kaelen spoke to Mara."))
                assertTrue(ch1.contains("Rewritten cleanly."))
                assertTrue(ch1.contains("</html>"))
            }

            EpubStreamingParser.openSession(dst, "golden-exported").use { sess ->
                assertEquals("Golden Book", sess.manifest.title)
                assertEquals(1, sess.manifest.spine.size)
            }
        } finally {
            src.delete()
            dst.delete()
        }
    }

    @Test
    fun preserveInlineMarkupOnParagraphEdit() {
        val xhtml = """<html><body><p>Hello <em>bright</em> world<a id="fn1" href="#n1">1</a> with <img src="ornament.png" alt=""/> charm.</p></body></html>"""
        val (out, count) = EpubTermExportEngine.replaceParagraphsInXhtml(
            xhtml,
            listOf(
                ParagraphReplacementSpec(
                    chapterHref = null,
                    originalText = "Hello bright world1 with charm.",
                    editedText = "Greetings bright planet1 with grace."
                )
            )
        )
        assertEquals(1, count)
        assertTrue(out.contains("<em>bright</em>"))
        assertTrue(out.contains("""<a id="fn1" href="#n1">1</a>"""))
        assertTrue(out.contains("""<img src="ornament.png" alt=""/>"""))
        assertTrue(out.contains("Greetings "))
        assertTrue(out.contains(" planet"))
        assertTrue(out.contains(" grace."))
    }

    @Test
    fun replaceTermsMatchesNamedHtmlEntitiesAndPreservesAccents() {
        val xhtml = """<html><body><p>At Caf&eacute; Kaelin we met again.</p></body></html>"""
        val kaelin = EpubTermExportEngine.compileTermReplacer(
            listOf(TermReplacementSpec("Kaelin", "Kaelen", caseSensitive = true, wholeWord = true))
        )!!
        val (out1, c1) = kaelin.replaceVisibleProseInXhtml(xhtml)
        assertEquals(1, c1)
        assertTrue(out1.contains("Caf&eacute; Kaelen") || out1.contains("Café Kaelen"))

        val cafe = EpubTermExportEngine.compileTermReplacer(
            listOf(TermReplacementSpec("Café", "Bistro", caseSensitive = true, wholeWord = true))
        )!!
        val (out2, c2) = cafe.replaceVisibleProseInXhtml(xhtml)
        assertEquals(1, c2)
        assertTrue(out2.contains("At Bistro Kaelin"))
    }
}

