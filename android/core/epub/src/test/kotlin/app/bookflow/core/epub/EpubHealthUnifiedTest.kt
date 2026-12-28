package app.bookflow.core.epub

import app.bookflow.core.model.BookManifest
import app.bookflow.core.model.SpineItem
import app.bookflow.core.model.TocEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubHealthUnifiedTest {

    private fun writeBinaryEpub(entries: List<Pair<String, ByteArray>>): File {
        val file = File.createTempFile("bf-health-", ".epub")
        file.deleteOnExit()
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            entries.forEachIndexed { idx, (name, bytes) ->
                val entry = ZipEntry(name)
                if (idx == 0 && name == "mimetype") {
                    entry.method = ZipEntry.STORED
                    entry.size = bytes.size.toLong()
                    entry.compressedSize = bytes.size.toLong()
                    entry.crc = CRC32().apply { update(bytes) }.value
                }
                zos.putNextEntry(entry)
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return file
    }

    private fun text(s: String): ByteArray = s.toByteArray(StandardCharsets.UTF_8)

    private fun baseContainer(): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
          <rootfiles>
            <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
          </rootfiles>
        </container>
    """.trimIndent()

    @Test
    fun acceptsValidEpub3WithHtml5Doctype() {
        val epub = writeBinaryEpub(
            listOf(
                "mimetype" to text("application/epub+zip"),
                "META-INF/container.xml" to text(baseContainer()),
                "OEBPS/content.opf" to text(
                    """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:identifier id="uid">urn:uuid:ok</dc:identifier>
                        <dc:title>Valid Book</dc:title>
                        <dc:language>en-US</dc:language>
                      </metadata>
                      <manifest>
                        <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                        <item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine><itemref idref="ch1"/></spine>
                    </package>
                    """.trimIndent()
                ),
                "OEBPS/nav.xhtml" to text(
                    """
                    <!DOCTYPE html>
                    <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
                      <body>
                        <nav epub:type="landmarks"><ol><li><a epub:type="bodymatter" href="ch1.xhtml">Start</a></li></ol></nav>
                      </body>
                    </html>
                    """.trimIndent()
                ),
                "OEBPS/ch1.xhtml" to text(
                    """
                    <!DOCTYPE html>
                    <html xmlns="http://www.w3.org/1999/xhtml"><body><p>Hello world.</p></body></html>
                    """.trimIndent()
                )
            )
        )
        val report = EpubStructuralValidator.validate(epub)
        assertTrue(report.isValid)
        assertEquals(0, report.warningCount)
    }

    @Test
    fun detectsForeignSpineMediaTypeLandmarksErrorsMalformedXhtmlAndInvalidAssets() {
        // Minimal progressive CMYK JPEG header (SOF2 = FF C2, 4 components)
        val badJpeg = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(),
            0xFF.toByte(), 0xC2.toByte(),
            0x00, 0x14, // length = 20
            0x08,       // precision
            0x00, 0x10, // height = 16
            0x00, 0x10, // width = 16
            0x04        // CMYK (4 components)
        ) + ByteArray(16)

        // Minimal RGBA PNG cover header (colorType = 6)
        val rgbaCoverPng = byteArrayOf(
            0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 'I'.code.toByte(), 'H'.code.toByte(), 'D'.code.toByte(), 'R'.code.toByte(),
            0x00, 0x00, 0x00, 0x10, // width 16
            0x00, 0x00, 0x00, 0x10, // height 16
            0x08, 0x06, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
        )

        val epub = writeBinaryEpub(
            listOf(
                "mimetype" to text("application/epub+zip"),
                "META-INF/container.xml" to text(baseContainer()),
                "OEBPS/content.opf" to text(
                    """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:identifier id="uid">urn:uuid:bad</dc:identifier>
                      </metadata>
                      <manifest>
                        <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                        <item id="lic" href="license.txt" media-type="text/plain"/>
                        <item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
                        <item id="broken" href="broken.xhtml" media-type="application/xhtml+xml"/>
                        <item id="img" href="bad.jpg" media-type="image/jpeg"/>
                        <item id="cov" href="cover.png" media-type="image/png" properties="cover-image"/>
                        <item id="fnt" href="bad.woff2" media-type="font/woff2"/>
                      </manifest>
                      <spine>
                        <itemref idref="lic"/>
                        <itemref idref="ch1"/>
                        <itemref idref="broken"/>
                      </spine>
                    </package>
                    """.trimIndent()
                ),
                "OEBPS/nav.xhtml" to text(
                    """
                    <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
                      <body>
                        <nav epub:type="landmarks">
                          <ol>
                            <li><a href="ch1.xhtml">Missing Type</a></li>
                            <li><a epub:type="toc" href="ch1.xhtml">One</a></li>
                            <li><a epub:type="toc" href="ch1.xhtml">Dup</a></li>
                          </ol>
                        </nav>
                      </body>
                    </html>
                    """.trimIndent()
                ),
                "OEBPS/license.txt" to text("MIT license"),
                "OEBPS/ch1.xhtml" to text(
                    """
                    <html xmlns="http://www.w3.org/1999/xhtml">
                      <body>
                        <img src="missing.png" alt="x"/>
                        <script type="text/javascript">var a = 1;</script>
                      </body>
                    </html>
                    """.trimIndent()
                ),
                "OEBPS/broken.xhtml" to text("<html><body><p>Unclosed</body></html>"),
                "OEBPS/bad.jpg" to badJpeg,
                "OEBPS/cover.png" to rgbaCoverPng,
                "OEBPS/bad.woff2" to text("NOT_A_WOFF2_FILE")
            )
        )

        val structural = EpubStructuralValidator.validate(epub)
        assertFalse(structural.isValid)
        val codes = structural.issues.map { it.code }.toSet()
        assertTrue("FOREIGN_MEDIA_TYPE" in codes)
        assertTrue("INVALID_LANDMARKS" in codes)
        assertTrue("MALFORMED_XHTML" in codes)
        assertTrue("INVALID_RESOURCE_URI" in codes)
        assertTrue("MISSING_ITEM_PROPERTY" in codes)
        assertTrue("INVALID_OPF_METADATA" in codes)
        assertTrue("IMAGE_COMPATIBILITY" in codes)
        assertTrue("INVALID_FONT" in codes)

        // Verify unified BookHealthReport merges, adds CSS_OVERRIDE_BLOAT, and sorts ERROR first
        val manifest = BookManifest(
            bookId = "b1",
            title = "Bad Book",
            author = "A",
            sourceUri = null,
            fileSha256 = "0".repeat(64),
            opfDir = "OEBPS",
            spine = listOf(SpineItem(0, "ch1", "OEBPS/ch1.xhtml", "Ch 1", "application/xhtml+xml", true)),
            toc = listOf(TocEntry("Ch 1", "OEBPS/ch1.xhtml", 0))
        )
        val bloatedCss = (1..25).joinToString("\n") { ".c$it { color: red !important; }" }
        val health = EpubEditingMoatEngine.analyzeBookHealth(
            manifest = manifest,
            entrySizes = mapOf("OEBPS/ch1.xhtml" to 100L, "OEBPS/style.css" to bloatedCss.length.toLong(), "OEBPS/bad.jpg" to badJpeg.size.toLong()),
            readTextEntry = { path -> if (path.endsWith(".css")) bloatedCss else "" },
            structuralReport = structural
        )
        assertEquals(HealthIssueSeverity.ERROR, health.issues.first().severity)
        assertTrue(health.issues.any { it.kind == HealthIssueKind.FOREIGN_MEDIA_TYPE })
        assertTrue(health.issues.any { it.kind == HealthIssueKind.CSS_OVERRIDE_BLOAT })
    }

    @Test
    fun rejectsEntityExpansionDoctypeInXhtml() {
        val epub = writeBinaryEpub(
            listOf(
                "mimetype" to text("application/epub+zip"),
                "META-INF/container.xml" to text(baseContainer()),
                "OEBPS/content.opf" to text(
                    """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:identifier id="uid">urn:uuid:xxe</dc:identifier>
                        <dc:title>XXE Test</dc:title>
                        <dc:language>en</dc:language>
                      </metadata>
                      <manifest>
                        <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                        <item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine><itemref idref="ch1"/></spine>
                    </package>
                    """.trimIndent()
                ),
                "OEBPS/nav.xhtml" to text("<html xmlns=\"http://www.w3.org/1999/xhtml\"><body/></html>"),
                "OEBPS/ch1.xhtml" to text("<!DOCTYPE html [ <!ENTITY xxe \"boom\"> ]><html xmlns=\"http://www.w3.org/1999/xhtml\"><body><p>&xxe;</p></body></html>")
            )
        )
        val report = EpubStructuralValidator.validate(epub)
        assertTrue(report.issues.any { it.code == "MALFORMED_XHTML" })
    }
}
