package app.bookflow.core.epub

import app.bookflow.core.model.FontObfuscationAlgorithm
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubSecurityAndParserTest {

    @Test(expected = UnsafeArchivePathException::class)
    fun rejectsTraversalOutsideArchiveRoot() {
        ArchivePathGuard.normalize("../../../etc/passwd", "OEBPS/Text")
    }

    @Test(expected = UnsafeArchivePathException::class)
    fun rejectsNullBytesAndAbsolutePaths() {
        ArchivePathGuard.normalize("chapters/ch1.xhtml%00.png")
    }

    @Test
    fun normalizesBackslashesAndRelativeSegmentsSafely() {
        val normalized = ArchivePathGuard.normalize("..\\Images\\cover%2001.jpg#top", "OEBPS/Text")
        assertEquals("OEBPS/Images/cover 01.jpg", normalized)
        val withinRoot = ArchivePathGuard.normalize("../../META-INF/container.xml", "OEBPS/Text")
        assertEquals("META-INF/container.xml", withinRoot)
    }

    @Test(expected = ZipBombException::class)
    fun rejectsOversizedDecompressionStream() {
        val data = ByteArray(1024 * 128)
        ArchivePathGuard.readBoundedStream(ByteArrayInputStream(data), maxBytes = 64 * 1024)
    }

    @Test
    fun idpfAndAdobeDeobfuscationRoundTripsCleanly() {
        val original = "wOF2-TEST-FONT-HEADER".encodeToByteArray() + ByteArray(1200) { (it % 127).toByte() }
        val uid = "urn:uuid:12345678-1234-5678-1234-567812345678"

        val idpfObf = FontDeobfuscator.deobfuscate(original, FontObfuscationAlgorithm.IDPF, uid)
        assertFalse(idpfObf.contentEquals(original))
        assertArrayEquals(original, FontDeobfuscator.deobfuscate(idpfObf, FontObfuscationAlgorithm.IDPF, uid))

        val adobeObf = FontDeobfuscator.deobfuscate(original, FontObfuscationAlgorithm.ADOBE, uid)
        assertFalse(adobeObf.contentEquals(original))
        assertArrayEquals(original, FontDeobfuscator.deobfuscate(adobeObf, FontObfuscationAlgorithm.ADOBE, uid))
    }

    @Test
    fun parsesStreamingEpubAndStripsUnsafeScripts() {
        val tmp = File.createTempFile("bookflow-test", ".epub")
        tmp.deleteOnExit()
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip")
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Test Book</dc:title><dc:creator>Test Author</dc:creator><dc:identifier id="uid">urn:uuid:12345678-1234-5678-1234-567812345678</dc:identifier></metadata><manifest><item id="ch1" href="Text/ch1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="ch1"/></spine></package>"""
            )
            add(
                "OEBPS/Text/ch1.xhtml",
                """<html xmlns="http://www.w3.org/1999/xhtml"><head><title>Ch1</title></head><body><p onclick="evil()">Hello</p><script>alert(1)</script></body></html>"""
            )
        }

        EpubStreamingParser.openSession(tmp, "b1").use { session ->
            assertEquals("Test Book", session.manifest.title)
            assertEquals("Test Author", session.manifest.author)
            assertEquals(1, session.manifest.spine.size)
            val raw = session.readEntryBytes(session.manifest.spine[0].href)!!.decodeToString()
            val prepared = XhtmlPreparedDocument.sanitizeAndPrepare(
                rawXhtml = raw,
                sessionId = "s-1",
                nonce = "nonce123",
                chapterBaseUrl = "https://reader.bookflow.invalid/book/s-1/OEBPS/Text/",
                bundledFontsCss = ""
            )
            assertFalse(prepared.contains("alert(1)"))
            assertFalse(prepared.contains("onclick="))
            assertTrue(prepared.contains("nonce=\"nonce123\""))
            assertTrue(prepared.contains("data-bf-session=\"s-1\""))
            assertTrue(prepared.contains("base-uri 'self'"))
        }
    }

    @Test
    fun recoversFromUnescapedAmpersandsAndHtmlEntitiesInOpf() {
        val tmp = File.createTempFile("bookflow-dirty-xml", ".epub")
        tmp.deleteOnExit()
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip")
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Tales & Legends&nbsp;&mdash;&nbsp;Vol 1</dc:title><dc:creator>Smith & Co</dc:creator></metadata><manifest><item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="ch1"/></spine></package>"""
            )
            add("OEBPS/ch1.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><body><p>Ok</p></body></html>""")
        }

        EpubStreamingParser.openSession(tmp, "b-dirty").use { session ->
            assertEquals("Tales & Legends\u00A0\u2014\u00A0Vol 1", session.manifest.title)
            assertEquals("Smith & Co", session.manifest.author)
            assertEquals(1, session.manifest.spine.size)
        }
    }

    @Test
    fun recoversFromEuropeanEntitiesAndUnknownAmpersandExpressionsInOpf() {
        val tmp = File.createTempFile("bookflow-intl-xml", ".epub")
        tmp.deleteOnExit()
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip")
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Caf&eacute; R&D; &uuml;ber &szlig;</dc:title><dc:creator>A &amp; B</dc:creator></metadata><manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="cover-image&#9;nav"/><item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="ch1"/></spine></package>"""
            )
            add("OEBPS/nav.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><body><nav><ol><li><a href="ch1.xhtml#s1">Intro &amp; End</a></li></ol></nav></body></html>""")
            add("OEBPS/ch1.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><body><p id="s1">Ok</p></body></html>""")
        }

        EpubStreamingParser.openSession(tmp, "b-intl").use { session ->
            assertEquals("Caf\u00E9 R&D; \u00FCber \u00DF", session.manifest.title)
            val tocHref = session.manifest.toc.first().href
            assertEquals("OEBPS/ch1.xhtml#s1", tocHref)
            assertEquals(session.manifest.spine.first().href, tocHref.substringBefore('#'))
        }
    }

    @Test
    fun sanitizerHandlesBomMissingHeadSlashEventsMetaRefreshAndLargeChapterUnderStress() {
        val maliciousNoHead = "\uFEFF<!DOCTYPE html><html><body>" +
            "<meta http-equiv=\"refresh\" content=\"0;url=https://evil.example\">" +
            "<img/onload=alert(1) src=\"cover.jpg\"/>" +
            "<p onclick='evil()'>Safe text</p>" +
            "</body></html>"
        val prepared = XhtmlPreparedDocument.sanitizeAndPrepare(
            rawXhtml = maliciousNoHead,
            sessionId = "s-sec",
            nonce = "n-1",
            chapterBaseUrl = "https://reader.bookflow.invalid/book/s-sec/",
            bundledFontsCss = ""
        )
        assertFalse(prepared.startsWith("\uFEFF"))
        assertFalse(prepared.contains("http-equiv=\"refresh\"", ignoreCase = true))
        assertFalse(prepared.contains("onload=", ignoreCase = true))
        assertFalse(prepared.contains("onclick=", ignoreCase = true))
        val htmlIdx = prepared.indexOf("<html", ignoreCase = true)
        val headIdx = prepared.indexOf("<head>", ignoreCase = true)
        assertTrue("Injected <head> must sit inside <html>", headIdx > htmlIdx)

        // ~1 MiB chapter stress test (8,000 paragraphs)
        val bigSb = StringBuilder(1024 * 1024)
        bigSb.append("<html xmlns=\"http://www.w3.org/1999/xhtml\"><head/><body>")
        for (i in 0 until 8000) {
            bigSb.append("<p>Paragraph ").append(i).append(" — Latin-Ext ąćęłńóśźż testing stress throughput cleanly.</p>")
        }
        bigSb.append("</body></html>")
        val t0 = System.nanoTime()
        val bigOut = XhtmlPreparedDocument.sanitizeAndPrepare(
            rawXhtml = bigSb.toString(),
            sessionId = "s-big",
            nonce = "n-big",
            chapterBaseUrl = "https://reader.bookflow.invalid/book/s-big/",
            bundledFontsCss = "@font-face{font-family:'Literata';}"
        )
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0
        assertTrue(bigOut.contains("Content-Security-Policy"))
        assertFalse(bigOut.contains("<head/>"))
        assertTrue("1 MiB sanitize should complete rapidly, took ${elapsedMs}ms", elapsedMs < 3000.0)
    }

    @Test
    fun archiveSessionSupportsConcurrentReadsAndSafeCloseWithoutThrowing() {
        val tmp = File.createTempFile("bookflow-concurrent", ".epub")
        tmp.deleteOnExit()
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip")
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Concurrent</dc:title><dc:creator>Stress</dc:creator></metadata><manifest><item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/><item id="css" href="style.css" media-type="text/css"/></manifest><spine><itemref idref="ch1"/></spine></package>"""
            )
            add("OEBPS/style.css", "body { line-height: 1.5; }".repeat(500))
            add("OEBPS/ch1.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><body>${"<p>Line</p>".repeat(500)}</body></html>""")
        }

        val session = EpubStreamingParser.openSession(tmp, "b-conc")
        val errors = java.util.concurrent.CopyOnWriteArrayList<Throwable>()
        val threads = (0 until 8).map { tid ->
            Thread {
                try {
                    for (i in 0 until 150) {
                        val target = if ((i + tid) % 2 == 0) "OEBPS/ch1.xhtml" else "OEBPS/style.css"
                        val data = session.readEntryBytes(target)
                        if (data != null && data.isEmpty()) {
                            errors.add(IllegalStateException("Unexpected empty byte array"))
                        }
                    }
                } catch (t: Throwable) {
                    errors.add(t)
                }
            }
        }
        threads.forEach { it.start() }
        Thread.sleep(5)
        // Close concurrently while Chromium IO worker threads are reading
        session.close()
        threads.forEach { it.join(5000) }
        assertTrue("Expected zero exceptions under concurrent read+close, got: $errors", errors.isEmpty())
        assertEquals(null, session.readEntryBytes("OEBPS/ch1.xhtml"))
    }

    @Test
    fun ignoresLandmarksAndPageListNavsAndPrefersPrimaryTocChapterTitle() {
        val tmp = File.createTempFile("bookflow-nav-landmarks", ".epub")
        tmp.deleteOnExit()
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip")
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Book</dc:title><dc:creator>Author</dc:creator></metadata><manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/><item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/><item id="ch2" href="ch2.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="ch1"/><itemref idref="ch2"/></spine></package>"""
            )
            add(
                "OEBPS/nav.xhtml",
                """<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><body>
                    <nav epub:type="toc" id="toc"><ol>
                        <li><a href="ch1.xhtml">Chapter 1</a></li>
                        <li><a href="ch1.xhtml#sub1">Part B</a></li>
                        <li><a href="ch2.xhtml">Chapter 2</a></li>
                    </ol></nav>
                    <nav epub:type="landmarks"><ol>
                        <li><a epub:type="bodymatter" href="ch1.xhtml">Start of Story</a></li>
                    </ol></nav>
                    <nav epub:type="page-list"><ol>
                        <li><a href="ch1.xhtml#p1">1</a></li>
                    </ol></nav>
                </body></html>"""
            )
            add("OEBPS/ch1.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><body><p id="sub1">Hi</p></body></html>""")
            add("OEBPS/ch2.xhtml", """<html xmlns="http://www.w3.org/1999/xhtml"><body><p>Next</p></body></html>""")
        }

        EpubStreamingParser.openSession(tmp, "b-nav").use { session ->
            assertEquals("Chapter 1", session.manifest.spine[0].title)
            assertEquals("Chapter 2", session.manifest.spine[1].title)
            val tocTitles = session.manifest.toc.map { it.title }
            assertEquals(listOf("Chapter 1", "Part B", "Chapter 2"), tocTitles)
            assertFalse(tocTitles.contains("Start of Story"))
            assertFalse(tocTitles.contains("1"))
        }
    }

    @Test
    fun fastPathSanitizerGuardsPreserveCleanChaptersAndCatchEdgeVectors() {
        val edgeHtml = "\uFEFF<html><body>" +
            "<BASE href=\"https://evil.invalid/\">" +
            "<meta\nhttp-equiv=\"refresh\" content=\"0;url=http://bad\">" +
            "<SCRIPT>evil()</SCRIPT>" +
            "<img\nonload=\"hack()\" src=\"cover.png\"/>" +
            "<svg/onload=hack2()><a href='vbscript:msgbox(1)'>bad</a></svg>" +
            "<p onclick=bad3()>Prose stays safe.</p>" +
            "</body></html>"

        val cleaned = XhtmlPreparedDocument.sanitizeAndPrepare(
            rawXhtml = edgeHtml,
            sessionId = "s-edge",
            nonce = "n-edge",
            chapterBaseUrl = "https://reader.bookflow.invalid/book/s-edge/",
            bundledFontsCss = ""
        )
        assertFalse(cleaned.contains("https://evil.invalid"))
        assertFalse(cleaned.contains("http-equiv=\"refresh\"", ignoreCase = true))
        assertFalse(cleaned.contains("evil()"))
        assertFalse(cleaned.contains("onload=", ignoreCase = true))
        assertFalse(cleaned.contains("onclick=", ignoreCase = true))
        assertFalse(cleaned.contains("vbscript:", ignoreCase = true))
        assertTrue(cleaned.contains("Prose stays safe."))
    }

    @Test
    fun sanitizerExpandsSelfClosingNonVoidXhtmlTagsWithoutBreakingVoidOrSvgElements() {
        val xhtml = """
            <html xmlns="http://www.w3.org/1999/xhtml">
            <head/>
            <body>
                <p>Before footnote.<a id="ref1" href="#fn1">†</a><sup class="fn"/><small/></p>
                <span style="font-size:0.75em"/>
                <div class="footnote-spacer" title="a /> b"/>
                <p>After footnote.<br/><img src="art.png" alt="x"/><hr/></p>
                <svg viewBox="0 0 10 10"><path d="M0 0 L10 10"/></svg>
            </body>
            </html>
        """.trimIndent()

        val out = XhtmlPreparedDocument.sanitizeAndPrepare(
            rawXhtml = xhtml,
            sessionId = "s-fn",
            nonce = "n-fn",
            chapterBaseUrl = "https://reader.bookflow.invalid/book/s-fn/",
            bundledFontsCss = ""
        )

        assertTrue(out.contains("<sup class=\"fn\"></sup>"))
        assertTrue(out.contains("<small></small>"))
        assertTrue(out.contains("<span style=\"font-size:0.75em\"></span>"))
        assertTrue(out.contains("<div class=\"footnote-spacer\" title=\"a /> b\"></div>"))
        assertTrue(out.contains("<br/>"))
        assertTrue(out.contains("<img src=\"art.png\" alt=\"x\"/>"))
        assertTrue(out.contains("<hr/>"))
        assertTrue(out.contains("<path d=\"M0 0 L10 10\"/>"))
    }

    @Test
    fun adversarialSanitizerCasesStaySafeAndPreserveTextContent() {
        data class Case(
            val name: String,
            val input: String,
            val language: String? = null,
            val mustContain: List<String> = emptyList(),
            val mustNotContain: List<String> = emptyList()
        )

        val cases = listOf(
            Case(
                name = "quoted-gt-inside-attribute",
                input = "<html><body><p title=\"a>b\" onclick=\"evil()\">Safe text</p></body></html>",
                mustContain = listOf("title=\"a>b\"", "Safe text"),
                mustNotContain = listOf("onclick=")
            ),
            Case(
                name = "unclosed-tag-at-eof",
                input = "<html><body><div class=\"note\" onclick=\"x\"",
                mustContain = listOf("<div class=\"note\"")
            ),
            Case(
                name = "comment-containing-markup",
                input = "<html><body><!-- <script>alert(1)</script> onclick=\"x\" --><p>After comment</p></body></html>",
                mustContain = listOf("After comment")
            ),
            Case(
                name = "cdata-section-preserved",
                input = "<html><body><![CDATA[ 1 < 2 && onclick=\"x\" ]]><p>After CDATA</p></body></html>",
                mustContain = listOf("<![CDATA[", "After CDATA")
            ),
            Case(
                name = "pre-code-literal-examples-preserved",
                input = "<html><body><pre><code>element.onclick = fn; href=\"javascript:void(0)\"</code></pre></body></html>",
                mustContain = listOf("element.onclick = fn; href=\"javascript:void(0)\"")
            ),
            Case(
                name = "pre-tag-real-onclick-stripped-escaped-script-kept",
                input = "<html><body><pre onclick=\"evil()\"><code>&lt;script src=\"x\"&gt;</code></pre></body></html>",
                mustContain = listOf("&lt;script src=\"x\"&gt;"),
                mustNotContain = listOf("onclick=")
            ),
            Case(
                name = "unescaped-script-inside-pre-still-stripped",
                input = "<html><body><pre><script>evil()</script>ok</pre></body></html>",
                mustContain = listOf("<pre>ok</pre>"),
                mustNotContain = listOf("evil()")
            ),
            Case(
                name = "processing-instruction-preserved",
                input = "<?xml version=\"1.0\" encoding=\"utf-8\"?><html><body><p>Hello</p></body></html>",
                mustContain = listOf("<?xml version=\"1.0\" encoding=\"utf-8\"?>", "Hello")
            ),
            Case(
                name = "injects-valid-opf-lang-when-missing",
                input = "<html><body><p>Bonjour</p></body></html>",
                language = "fr-FR",
                mustContain = listOf("lang=\"fr-FR\"")
            ),
            Case(
                name = "does-not-duplicate-existing-lang",
                input = "<html lang=\"de\"><body><p>Hallo</p></body></html>",
                language = "fr-FR",
                mustContain = listOf("lang=\"de\""),
                mustNotContain = listOf("lang=\"fr-FR\"")
            ),
            Case(
                name = "rejects-malicious-opf-lang",
                input = "<html><body><p>Hello</p></body></html>",
                language = "en\" onclick=\"evil()",
                mustNotContain = listOf("onclick=")
            )
        )

        for (case in cases) {
            val out = XhtmlPreparedDocument.sanitizeAndPrepare(
                rawXhtml = case.input,
                sessionId = "s-adv",
                nonce = "n-adv",
                chapterBaseUrl = "https://reader.bookflow.invalid/book/s-adv/",
                bundledFontsCss = "",
                language = case.language
            )
            for (needle in case.mustContain) {
                assertTrue("${case.name}: missing '$needle'", out.contains(needle))
            }
            for (forbidden in case.mustNotContain) {
                assertFalse("${case.name}: unexpectedly contained '$forbidden'", out.contains(forbidden, ignoreCase = true))
            }
        }
    }

    @Test
    fun inlineEventPrecheckSkipsOrdinaryEnglishProse() {
        assertFalse(XhtmlPreparedDocument.hasInlineEventCandidate("<p>The one and only time, once on the hill.</p>"))
        assertFalse(XhtmlPreparedDocument.hasInlineEventCandidate("<p>Ongoing online honor.</p>"))
        assertTrue(XhtmlPreparedDocument.hasInlineEventCandidate("<img onload=\"hack()\" src=\"a.png\"/>"))
        assertTrue(XhtmlPreparedDocument.hasInlineEventCandidate("<svg/onload = hack()>"))
        assertTrue(XhtmlPreparedDocument.hasInlineEventCandidate("<p onclick=bad()>x</p>"))
    }

    @Test
    fun stageASinglePassPreScanHandlesMixedCaseAndLeavesCleanChaptersIntact() {
        val clean = "<html><head></head><body><p>Plain prose with javascript words and viewport mention.</p></body></html>"
        val cleanOut = XhtmlPreparedDocument.sanitizeStageA(clean, language = "en")
        assertTrue(cleanOut.contains("lang=\"en\""))
        assertTrue(cleanOut.contains("Plain prose with javascript words and viewport mention."))

        val mixed = "\uFEFF<html><HEAD/><body>" +
            "<IFRAME src=\"https://evil.example\"></IFRAME>" +
            "<ScRiPt>bad()</ScRiPt>" +
            "<META HTTP-EQUIV=\"refresh\" CONTENT=\"0;url=http://bad\">" +
            "<META NAME=\"VIEWPORT\" CONTENT=\"width=999\">" +
            "<a HREF='JaVaScRiPt:alert(1)' ONCLICK=\"evil()\">Click</a>" +
            "<span class=\"note\"/>" +
            "</body></html>"
        val mixedOut = XhtmlPreparedDocument.sanitizeStageA(mixed)
        assertFalse(mixedOut.contains("evil.example", ignoreCase = true))
        assertFalse(mixedOut.contains("bad()", ignoreCase = true))
        assertFalse(mixedOut.contains("http-equiv", ignoreCase = true))
        assertFalse(mixedOut.contains("width=999", ignoreCase = true))
        assertFalse(mixedOut.contains("javascript:", ignoreCase = true))
        assertFalse(mixedOut.contains("onclick=", ignoreCase = true))
        assertTrue(mixedOut.contains("<span class=\"note\"></span>"))
        assertFalse(mixedOut.contains("<HEAD/>", ignoreCase = true))
    }

    @Test
    fun stageAIsSessionAndNonceFreeAndStageBInjectsFreshEnvelopePerLoad() {
        val raw = "<html><head/><body onload=\"evil()\"><script>bad()</script><p>Chapter text</p></body></html>"
        val stageA = XhtmlPreparedDocument.sanitizeStageA(rawXhtml = raw, language = "ja")
        assertFalse(stageA.contains("data-bf-session"))
        assertFalse(stageA.contains("Content-Security-Policy"))
        assertFalse(stageA.contains("nonce="))
        assertFalse(stageA.contains("onload=", ignoreCase = true))
        assertFalse(stageA.contains("<script", ignoreCase = true))
        assertTrue(stageA.contains("lang=\"ja\""))
        assertTrue(stageA.contains("Chapter text"))

        val load1 = XhtmlPreparedDocument.injectRuntimeEnvelope(
            stageAHtml = stageA,
            sessionId = "sess-1",
            nonce = "nonce-111",
            chapterBaseUrl = "https://reader.bookflow.invalid/book/sess-1/",
            bundledFontsCss = "@font-face{font-family:'A';}"
        )
        val load2 = XhtmlPreparedDocument.injectRuntimeEnvelope(
            stageAHtml = stageA,
            sessionId = "sess-2",
            nonce = "nonce-222",
            chapterBaseUrl = "https://reader.bookflow.invalid/book/sess-2/",
            bundledFontsCss = "@font-face{font-family:'B';}"
        )

        assertTrue(load1.contains("data-bf-session=\"sess-1\""))
        assertTrue(load1.contains("nonce=\"nonce-111\""))
        assertFalse(load1.contains("sess-2"))
        assertTrue(load2.contains("data-bf-session=\"sess-2\""))
        assertTrue(load2.contains("nonce=\"nonce-222\""))
        assertFalse(load2.contains("sess-1"))
        assertFalse(load2.contains("nonce-111"))
    }

    @Test
    fun archiveSessionRefCountingDefersZipCloseUntilLastLeaseEnds() {
        val tmp = File.createTempFile("bf-refcount", ".epub")
        tmp.deleteOnExit()
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            zos.putNextEntry(ZipEntry("mimetype"))
            zos.write("application/epub+zip".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("META-INF/container.xml"))
            zos.write("<container version=\"1.0\" xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\"><rootfiles><rootfile full-path=\"OEBPS/content.opf\"/></rootfiles></container>".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zos.write("<package xmlns=\"http://www.idpf.org/2007/opf\" version=\"3.0\"><metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>Ref Test</dc:title></metadata><manifest><item id=\"c1\" href=\"ch1.xhtml\" media-type=\"application/xhtml+xml\"/></manifest><spine><itemref idref=\"c1\"/></spine></package>".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/ch1.xhtml"))
            zos.write("<html><body><p>Retained stream ok.</p></body></html>".toByteArray())
            zos.closeEntry()
        }

        val session = EpubStreamingParser.openSession(tmp, "b-ref")
        assertEquals(1, session.activeLeaseCount())
        assertFalse(session.isClosed)

        assertTrue(session.retain())
        assertEquals(2, session.activeLeaseCount())

        // Owner close decrements 2 -> 1 without closing the underlying ZipFile
        session.close()
        session.close() // idempotent: must not double-decrement!
        assertEquals(1, session.activeLeaseCount())
        assertFalse(session.isClosed)
        assertTrue(session.readSpineItemText(0).contains("Retained stream ok."))

        // Final release decrements 1 -> 0 and closes the underlying ZipFile
        session.release()
        assertEquals(0, session.activeLeaseCount())
        assertTrue(session.isClosed)
        assertFalse(session.retain())
        assertEquals(null, session.useRetained { it.readSpineItemText(0) })
        assertEquals("", session.readSpineItemText(0))
    }

    @Test
    fun openEntryStreamStreamsAndReleasesLeaseIdempotently() {
        val tmp = File.createTempFile("bf-stream", ".epub")
        tmp.deleteOnExit()
        val payload = ByteArray(4096) { (it % 251).toByte() }
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            zos.putNextEntry(ZipEntry("mimetype"))
            zos.write("application/epub+zip".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("META-INF/container.xml"))
            zos.write("<container version=\"1.0\" xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\"><rootfiles><rootfile full-path=\"OEBPS/content.opf\"/></rootfiles></container>".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zos.write("<package xmlns=\"http://www.idpf.org/opf\" version=\"3.0\"><metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>Stream Test</dc:title></metadata><manifest><item id=\"img\" href=\"cover.bin\" media-type=\"application/octet-stream\"/><item id=\"c1\" href=\"ch1.xhtml\" media-type=\"application/xhtml+xml\"/></manifest><spine><itemref idref=\"c1\"/></spine></package>".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/ch1.xhtml"))
            zos.write("<html><body><p>ok</p></body></html>".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("OEBPS/cover.bin"))
            zos.write(payload)
            zos.closeEntry()
        }

        val session = EpubStreamingParser.openSession(tmp, "b-stream")
        assertEquals(null, session.openEntryStream("OEBPS/cover.bin", maxBytes = 1024))
        assertEquals(1, session.activeLeaseCount())

        val stream = session.openEntryStream("OEBPS/cover.bin")!!
        assertEquals(2, session.activeLeaseCount())

        // Owner closes while Chromium still holds the stream
        session.close()
        assertEquals(1, session.activeLeaseCount())
        assertFalse(session.isClosed)

        val readBytes = stream.readBytes()
        assertTrue(payload.contentEquals(readBytes))

        // Closing the stream twice must release only once
        stream.close()
        stream.close()
        assertEquals(0, session.activeLeaseCount())
        assertTrue(session.isClosed)
        assertEquals(null, session.openEntryStream("OEBPS/cover.bin"))
    }

    @Test
    fun buildImageGalleryIndexOrdersBySpineDeduplicatesDecodesAndAppendsUnreferenced() {
        val tmp = File.createTempFile("bf-gallery-order", ".epub")
        tmp.deleteOnExit()
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip")
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>"""
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Gallery Order</dc:title></metadata><manifest>
                    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                    <item id="c1" href="Text/ch1.xhtml" media-type="application/xhtml+xml"/>
                    <item id="c2" href="Text/sub/ch2.xhtml" media-type="application/xhtml+xml"/>
                    <item id="img_z" href="Images/z-first.png" media-type="image/png"/>
                    <item id="img_space" href="Images/my art.jpg" media-type="image/jpeg"/>
                    <item id="img_sub" href="Images/nested/a-second.webp" media-type="image/webp"/>
                    <item id="img_un" href="Images/cover-unused.png" media-type="image/png"/>
                </manifest><spine><itemref idref="c1"/><itemref idref="c2"/></spine></package>"""
            )
            add(
                "OEBPS/nav.xhtml",
                """<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><body><nav epub:type="toc"><ol>
                    <li><a href="Text/ch1.xhtml">Chapter One</a></li>
                </ol></nav></body></html>"""
            )
            add(
                "OEBPS/Text/ch1.xhtml",
                """<html xmlns="http://www.w3.org/1999/xhtml"><body>
                    <img src="../Images/z-first.png" alt="first"/>
                    <img data-src="../Images/cover-unused.png" src="../Images/my%20art.jpg" alt="spaced"/>
                </body></html>"""
            )
            add(
                "OEBPS/Text/sub/ch2.xhtml",
                """<html xmlns="http://www.w3.org/1999/xhtml"><body>
                    <img src="../../Images/z-first.png" alt="duplicate"/>
                    <svg><image xlink:href="../../Images/nested/a-second.webp"/></svg>
                </body></html>"""
            )
            add("OEBPS/Images/z-first.png", "png1")
            add("OEBPS/Images/my art.jpg", "jpg2")
            add("OEBPS/Images/nested/a-second.webp", "webp3")
            add("OEBPS/Images/cover-unused.png", "png-unused")
        }

        EpubStreamingParser.openSession(tmp, "b-gallery").use { session ->
            val refs = session.buildImageGalleryIndex()
            assertEquals(
                listOf(
                    "OEBPS/Images/z-first.png",
                    "OEBPS/Images/my art.jpg",
                    "OEBPS/Images/nested/a-second.webp",
                    "OEBPS/Images/cover-unused.png"
                ),
                refs.map { it.path }
            )
            assertEquals(0, refs[0].spineIndex)
            assertEquals("Chapter One", refs[0].chapterTitle)
            assertEquals(1, refs[0].indexInChapter)

            assertEquals(0, refs[1].spineIndex)
            assertEquals("Chapter One", refs[1].chapterTitle)
            assertEquals(2, refs[1].indexInChapter)

            // Duplicate z-first.png stayed in ch1; ch2's first unique image is a-second.webp with fallback label
            assertEquals(1, refs[2].spineIndex)
            assertEquals("Section 2", refs[2].chapterTitle)
            assertEquals(1, refs[2].indexInChapter)

            // data-src must not cause cover-unused.png to be treated as referenced
            assertEquals(null, refs[3].spineIndex)
            assertEquals(null, refs[3].chapterTitle)
            assertEquals(0, refs[3].indexInChapter)

            // Cached result should return identical list on repeat call
            assertEquals(refs, session.buildImageGalleryIndex())
        }
    }

    @Test
    fun buildFontRoleInventoryGroupsByFamilyExtractsRealSamplesAndRewritesFontFaces() {
        val tmp = File.createTempFile("bf-font-roles", ".epub")
        tmp.deleteOnExit()
        ZipOutputStream(FileOutputStream(tmp)).use { zos ->
            fun add(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("mimetype", "application/epub+zip")
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>"""
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Multi Font</dc:title></metadata><manifest>
                    <item id="css" href="Styles/book.css" media-type="text/css"/>
                    <item id="f1" href="Fonts/Mono.woff2" media-type="font/woff2"/>
                    <item id="c1" href="Text/ch1.xhtml" media-type="application/xhtml+xml"/>
                </manifest><spine><itemref idref="c1"/></spine></package>"""
            )
            add("OEBPS/Fonts/Mono.woff2", "wOF2dummy")
            add(
                "OEBPS/Styles/book.css",
                """
                /* comment with font-family: Fake; */
                @font-face { font-family: 'JetBrains Mono'; src: url('../Fonts/Mono.woff2') format('woff2'); }
                @font-face { font-family: 'RemoteBad'; src: url('https://evil.example/font.woff2'); }
                :root { font-family: inherit; }
                body { font-family: "Open Sans", sans-serif; }
                .mono, .bx-terminal { font-family: 'JetBrains Mono', monospace; }
                .scrawl { font-family: 'Patrick Hand', cursive; }
                """.trimIndent()
            )
            add(
                "OEBPS/Text/ch1.xhtml",
                """<html><head><style>.note { font-family: 'JetBrains Mono', monospace; }</style></head><body>
                    <p>This is ordinary narrative prose from the opening scene.</p>
                    <div class="bx-terminal">[SYSTEM] Objective updated: escape the corridor.</div>
                    <p class="scrawl">Don't open the basement door after midnight.</p>
                </body></html>"""
            )
        }

        EpubStreamingParser.openSession(tmp, "b-roles").use { session ->
            val inv = session.buildFontRoleInventory()
            assertEquals(3, inv.roles.size)
            assertEquals("Open Sans", inv.bodyFamilyName)
            assertTrue(inv.publisherFontFaceCss.contains("/book-font/OEBPS/Fonts/Mono.woff2"))
            assertFalse(inv.publisherFontFaceCss.contains("evil.example"))

            val body = inv.roles.first { it.familyKey == "open sans" }
            assertTrue(body.isBodyRole)
            assertEquals("Body", body.roleLabel)
            assertTrue(body.sampleText.contains("ordinary narrative prose"))

            val mono = inv.roles.first { it.familyKey == "jetbrains mono" }
            assertEquals(listOf(".mono", ".bx-terminal", ".note"), mono.selectors)
            assertEquals("Monospace", mono.roleLabel)
            assertTrue(mono.sampleText.contains("[SYSTEM] Objective updated"))

            val scrawl = inv.roles.first { it.familyKey == "patrick hand" }
            assertEquals("Handwritten", scrawl.roleLabel)
            assertTrue(scrawl.sampleText.contains("basement door after midnight"))

            // Cached result must match
            assertEquals(inv, session.buildFontRoleInventory())
        }

        // U-4 / D-4: titlepage must not mislabel roles as Headings, and ornament selectors label as Decorative.
        assertEquals(
            "Decorative",
            EpubFontRoleParser.inferRoleLabel(
                "LOTM Ornament",
                listOf("h1.chapter-heading .ornament", "p.chapter-end"),
                isBodyRole = false
            )
        )
        assertEquals(
            ".calibre",
            EpubFontRoleParser.inferRoleLabel(
                "LOTM Literata",
                listOf("html.calibre", "body.calibre1", "body.titlepage"),
                isBodyRole = false
            )
        )
        assertEquals(
            "Headings",
            EpubFontRoleParser.inferRoleLabel(
                "FoglihtenNo07",
                listOf("h1", "h2", "h1.chapter-heading"),
                isBodyRole = false
            )
        )
        val groupedInv = EpubFontRoleParser.parseInventory(
            stylesheets = listOf(
                EpubFontRoleParser.CssStylesheetInput(
                    "book.css",
                    """
                    .ornament { font-family: 'LOTM Ornament', serif; }
                    body { font-family: 'Literata', serif; }
                    .mono { font-family: 'JetBrains Mono', monospace; }
                    """.trimIndent()
                )
            ),
            spineHtmlDocs = emptyList()
        )
        assertTrue(groupedInv.roles.last().isDecorative)
        assertEquals("Decorative", groupedInv.roles.last().roleLabel)
        assertFalse(groupedInv.roles.first().isDecorative)
    }

    @Test
    fun displayNameForRoleNeverExposesCssClassAndBodyCoverageDetectsStoryText() {
        val calibreRole = EpubFontRole(
            familyKey = "lotm literata",
            familyName = "LOTM Literata",
            rawFontFamily = "'LOTM Literata', serif",
            selectors = listOf("html.calibre", "body.calibre1"),
            sampleText = "Sample",
            roleLabel = ".calibre",
            isBodyRole = false
        )
        val display = EpubFontRoleParser.displayNameForRole(calibreRole)
        assertFalse(display.startsWith("."))
        assertFalse(display.contains("calibre", ignoreCase = true))

        val inv = EpubFontRoleParser.parseInventory(
            stylesheets = listOf(
                EpubFontRoleParser.CssStylesheetInput(
                    "styles.css",
                    """
                    body.titlepage { font-family: 'Title Font', serif; }
                    .story-copy { font-family: 'Story Literata', serif; }
                    h1.ch { font-family: 'Foglihten', serif; }
                    """.trimIndent()
                )
            ),
            spineHtmlDocs = listOf(
                "" to ("<html><body><p class=\"story-copy\">" + "A long sentence of ordinary story narration. ".repeat(10) + "</p></body></html>")
            ),
            fallbackSampleText = "Chapter One: The Lantern"
        )
        val bodyRole = inv.roles.firstOrNull { it.isBodyRole }
        assertEquals("story literata", bodyRole?.familyKey)
        assertEquals("Story text", EpubFontRoleParser.displayNameForRole(bodyRole!!))
        val headingRole = inv.roles.firstOrNull { it.familyKey == "foglihten" }
        assertEquals("Chapter One: The Lantern", headingRole?.sampleText)
    }

    @Test
    fun sanitizerBlocksObfuscatedUrisWhitespaceClosersAndEscapesBaseHref() {
        val raw = """
            <html><body>
            <script>bad1()</script >
            <iframe src="https://evil.invalid">fallback</iframe >
            <a href=javascript:alert(1)>unquoted</a>
            <a href="&#106;ava&#9;script&#58;alert(2)">entity</a>
            <a xlink:href="vbscript:msgbox(3)">xlink</a>
            <form action="data:text/html,<script>alert(4)</script>"><button formaction="javascript:alert(5)">Go</button></form>
            <img src="art/panel.png" data-src="javascript:keep-benign-data-attr" alt="Panel"/>
            <a href="https://example.org/chapter#sec">Safe link</a>
            </body></html>
        """.trimIndent()

        val out = XhtmlPreparedDocument.sanitizeAndPrepare(
            rawXhtml = raw,
            sessionId = "s-b5\"test",
            nonce = "n-b5",
            chapterBaseUrl = "https://reader.bookflow.invalid/book/s-b5/a\"b&c/",
            bundledFontsCss = ""
        )

        assertFalse(out.contains("bad1()"))
        assertFalse(out.contains("evil.invalid"))
        assertFalse(out.contains("javascript:alert", ignoreCase = true))
        assertFalse(out.contains("&#106;ava", ignoreCase = true))
        assertFalse(out.contains("vbscript:", ignoreCase = true))
        assertFalse(out.contains("data:text/html", ignoreCase = true))
        assertTrue(out.contains("data-src=\"javascript:keep-benign-data-attr\""))
        assertTrue(out.contains("href=\"https://example.org/chapter#sec\""))
        assertTrue(out.contains("<base href=\"https://reader.bookflow.invalid/book/s-b5/a&quot;b&amp;c/\" />"))
        assertTrue(out.contains("data-bf-session=\"s-b5&quot;test\""))
    }

    @Test
    fun copyBoundedStreamCopiesValidBytesAndRejectsCaps() {
        val payload = ByteArray(1024) { (it % 127).toByte() }
        val sink = java.io.ByteArrayOutputStream()
        val copied = ArchivePathGuard.copyBoundedStream(
            input = java.io.ByteArrayInputStream(payload),
            output = sink,
            declaredCompressedSize = 1024L,
            maxBytes = 2048
        )
        assertEquals(1024L, copied)
        assertEquals(1024, sink.size())

        var threwMax = false
        try {
            ArchivePathGuard.copyBoundedStream(
                input = java.io.ByteArrayInputStream(ByteArray(2048)),
                output = java.io.ByteArrayOutputStream(),
                declaredCompressedSize = 2048L,
                maxBytes = 1024
            )
        } catch (_: ZipBombException) {
            threwMax = true
        }
        assertTrue("Expected ZipBombException when maxBytes is exceeded", threwMax)

        var threwRatio = false
        try {
            ArchivePathGuard.copyBoundedStream(
                input = java.io.ByteArrayInputStream(ByteArray(1024 * 1024 + 16)),
                output = java.io.ByteArrayOutputStream(),
                declaredCompressedSize = 100L,
                maxBytes = ArchivePathGuard.MAX_ENTRY_BYTES
            )
        } catch (_: ZipBombException) {
            threwRatio = true
        }
        assertTrue("Expected ZipBombException when compression ratio exceeds cap", threwRatio)
    }
}
