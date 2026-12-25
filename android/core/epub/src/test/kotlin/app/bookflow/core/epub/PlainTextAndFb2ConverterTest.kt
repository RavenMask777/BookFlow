package app.bookflow.core.epub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class PlainTextAndFb2ConverterTest {

    @Test
    fun plainTextSplitsChaptersAndWritesValidEpub33Order() {
        val raw = """
            Chapter 1: Awakening

            First paragraph with <angle> & "quotes".

            Second paragraph continues the scene.

            Chapter 2: Journey

            The road stretched out before them.
        """.trimIndent()

        val doc = PlainTextAndFb2ToEpubConverter.parsePlainTextBytes(raw.toByteArray(Charsets.UTF_8), "Sample Novel")
        assertEquals("Sample Novel", doc.title)
        assertEquals(2, doc.chapters.size)
        assertEquals("Chapter 1: Awakening", doc.chapters[0].title)
        assertEquals("Chapter 2: Journey", doc.chapters[1].title)

        val baos = ByteArrayOutputStream()
        PlainTextAndFb2ToEpubConverter.writeEpub33ToStream(doc, baos)
        val entries = mutableListOf<Pair<String, Int>>()
        val payloads = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entries.add(e.name to e.method)
                payloads[e.name] = zis.readBytes().decodeToString()
                e = zis.nextEntry
            }
        }

        assertEquals("mimetype", entries.first().first)
        assertEquals(ZipEntry.STORED, entries.first().second)
        assertEquals("application/epub+zip", payloads["mimetype"])
        assertTrue(payloads.containsKey("META-INF/container.xml"))
        assertTrue(payloads.containsKey("OEBPS/content.opf"))
        assertTrue(payloads.containsKey("OEBPS/nav.xhtml"))
        assertTrue(payloads["OEBPS/chapter-0001.xhtml"]!!.contains("&lt;angle&gt; &amp; &quot;quotes&quot;"))
        assertTrue(payloads["OEBPS/content.opf"]!!.contains("version=\"3.0\""))
        assertTrue(payloads["OEBPS/nav.xhtml"]!!.contains("Chapter 2: Journey"))
    }

    @Test
    fun fb2ExtractsMetadataAndSectionsSafely() {
        val fb2 = """
            <?xml version="1.0" encoding="utf-8"?>
            <FictionBook xmlns="http://www.gribuser.ru/xml/fictionbook/2.0">
              <description>
                <title-info>
                  <author><first-name>Jane</first-name><last-name>Doe</last-name></author>
                  <book-title>Glass Harbor</book-title>
                  <lang>en</lang>
                  <annotation><p>A coastal mystery.</p></annotation>
                </title-info>
              </description>
              <body>
                <section>
                  <title><p>One</p></title>
                  <p>Fog rolled past the breakwater.</p>
                </section>
                <section>
                  <title><p>Two</p></title>
                  <p>Lanterns blinked from the pier.</p>
                </section>
              </body>
            </FictionBook>
        """.trimIndent()

        val doc = PlainTextAndFb2ToEpubConverter.parseFb2Bytes(fb2.toByteArray(Charsets.UTF_8), "Fallback")
        assertEquals("Glass Harbor", doc.title)
        assertEquals("Jane Doe", doc.author)
        assertEquals("en", doc.language)
        assertEquals("A coastal mystery.", doc.description)
        assertEquals(2, doc.chapters.size)
        assertEquals("One", doc.chapters[0].title)
        assertEquals("Fog rolled past the breakwater.", doc.chapters[0].paragraphs.first())
    }

    @Test
    fun fb2ExtractsBinaryImagesAndAppliesEncoderHook() {
        val b64 = java.util.Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3, 4, 5))
        val fb2 = """
            <?xml version="1.0" encoding="utf-8"?>
            <FictionBook xmlns="http://www.gribuser.ru/xml/fictionbook/2.0" xmlns:l="http://www.w3.org/1999/xlink">
              <description><title-info><book-title>Illustrated</book-title><lang>en</lang></title-info></description>
              <body>
                <section>
                  <title><p>Plate I</p></title>
                  <image l:href="#img1"/>
                  <p>Caption text below.</p>
                </section>
              </body>
              <binary id="img1" content-type="image/png">$b64</binary>
            </FictionBook>
        """.trimIndent()

        val doc = PlainTextAndFb2ToEpubConverter.parseFb2Bytes(
            fb2.toByteArray(Charsets.UTF_8),
            "Fallback",
            imageEncoder = { _, _ -> byteArrayOf(9, 8, 7) to "image/webp" }
        )
        assertEquals(1, doc.images.size)
        assertEquals("image/webp", doc.images[0].mediaType)
        assertEquals("images/img-0001.webp", doc.images[0].href)
        assertEquals(listOf("images/img-0001.webp"), doc.chapters[0].imageHrefs)

        val baos = ByteArrayOutputStream()
        PlainTextAndFb2ToEpubConverter.writeEpub33ToStream(doc, baos)
        val names = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                names.add(e.name)
                e = zis.nextEntry
            }
        }
        assertTrue(names.contains("OEBPS/images/img-0001.webp"))
    }

    @Test
    fun boundedReaderRejectsOversizedFile() {
        val temp = kotlin.io.path.createTempFile("bookflow-cap-", ".txt").toFile()
        try {
            temp.writeBytes(ByteArray(2048) { 'A'.code.toByte() })
            val ok = PlainTextAndFb2ToEpubConverter.readFileBytesBounded(temp, maxBytes = 2048L)
            assertEquals(2048, ok.size)

            var threw = false
            try {
                PlainTextAndFb2ToEpubConverter.readFileBytesBounded(temp, maxBytes = 1024L)
            } catch (_: IllegalArgumentException) {
                threw = true
            }
            assertTrue("Expected oversized file to be rejected before loading into RAM", threw)
        } finally {
            temp.delete()
        }
    }
}
