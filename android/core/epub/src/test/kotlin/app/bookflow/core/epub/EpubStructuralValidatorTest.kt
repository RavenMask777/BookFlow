package app.bookflow.core.epub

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

class EpubStructuralValidatorTest {

    private fun writeEpub(entries: List<Pair<String, String>>, storeMimetypeFirst: Boolean = true): File {
        val file = File.createTempFile("bf-validator-", ".epub")
        file.deleteOnExit()
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            entries.forEachIndexed { idx, (name, body) ->
                val bytes = body.toByteArray(StandardCharsets.UTF_8)
                val entry = ZipEntry(name)
                if (storeMimetypeFirst && idx == 0 && name == "mimetype") {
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

    private fun minimalValidEntries(): List<Pair<String, String>> = listOf(
        "mimetype" to "application/epub+zip",
        "META-INF/container.xml" to """
            <?xml version="1.0" encoding="UTF-8"?>
            <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
              <rootfiles>
                <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
              </rootfiles>
            </container>
        """.trimIndent(),
        "OEBPS/content.opf" to """
            <?xml version="1.0" encoding="UTF-8"?>
            <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
              <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                <dc:identifier id="uid">urn:uuid:12345</dc:identifier>
                <dc:title>Test Book</dc:title>
                <dc:language>en</dc:language>
              </metadata>
              <manifest>
                <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                <item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
              </manifest>
              <spine>
                <itemref idref="ch1"/>
              </spine>
            </package>
        """.trimIndent(),
        "OEBPS/nav.xhtml" to "<html xmlns=\"http://www.w3.org/1999/xhtml\"><body/></html>",
        "OEBPS/ch1.xhtml" to "<html xmlns=\"http://www.w3.org/1999/xhtml\"><body><p>Hello</p></body></html>"
    )

    @Test
    fun acceptsValidEpub3WithZeroIssues() {
        val epub = writeEpub(minimalValidEntries())
        val report = EpubStructuralValidator.validate(epub)
        assertTrue(report.isValid)
        assertEquals(0, report.errorCount)
        assertEquals(0, report.warningCount)
        assertEquals(1, report.chapterCount)
        assertEquals(2, report.manifestCount)
        assertEquals("EPUB check OK", report.summaryLine())
    }

    @Test
    fun detectsMissingManifestTargetAndBrokenSpineIdref() {
        val entries = minimalValidEntries().map { (k, v) ->
            if (k == "OEBPS/content.opf") {
                k to v.replace(
                    "<itemref idref=\"ch1\"/>",
                    "<itemref idref=\"ch1\"/><itemref idref=\"ghost\"/>"
                )
            } else k to v
        }.filterNot { it.first == "OEBPS/ch1.xhtml" }

        val report = EpubStructuralValidator.validate(writeEpub(entries))
        assertFalse(report.isValid)
        val codes = report.issues.map { it.code }.toSet()
        assertTrue("MANIFEST_TARGET_MISSING" in codes)
        assertTrue("SPINE_IDREF_UNRESOLVED" in codes)
    }

    @Test
    fun warnsWhenMimetypeIsNotFirstOrCompressed() {
        val reordered = minimalValidEntries().drop(1) + minimalValidEntries().first()
        val report = EpubStructuralValidator.validate(writeEpub(reordered, storeMimetypeFirst = false))
        assertTrue(report.isValid)
        val codes = report.issues.map { it.code }.toSet()
        assertTrue("MIMETYPE_NOT_FIRST" in codes)
        assertTrue("MIMETYPE_COMPRESSED" in codes)
    }

    @Test
    fun detectsMalformedOpfXml() {
        val entries = minimalValidEntries().map { (k, v) ->
            if (k == "OEBPS/content.opf") k to "<package><broken></package>" else k to v
        }
        val report = EpubStructuralValidator.validate(writeEpub(entries))
        assertFalse(report.isValid)
        assertTrue(report.issues.any { it.code == "XML_MALFORMED" })
    }

    @Test
    fun rejectsMissingFileCleanly() {
        val missing = File("/tmp/does-not-exist-bookflow-validator.epub")
        val report = EpubStructuralValidator.validate(missing)
        assertFalse(report.isValid)
        assertTrue(report.issues.any { it.code == "FILE_MISSING" })
    }
}
