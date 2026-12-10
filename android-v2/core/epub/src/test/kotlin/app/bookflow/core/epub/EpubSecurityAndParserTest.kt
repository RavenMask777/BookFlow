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
}
