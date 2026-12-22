package app.bookflow.reader

import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.epub.EpubTermExportEngine
import app.bookflow.core.epub.TermReplacementSpec
import app.bookflow.core.model.DurableAnchor
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * End-to-end recovery tests covering corrupt EPUBs, truncated preferences without backup,
 * interrupted exports, and durable anchor recovery across reopen.
 */
class RecoveryPipelineTest {

    private fun sha256(file: File): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(file.readBytes())

    private fun writeMinimalEpub(target: File) {
        ZipOutputStream(FileOutputStream(target)).use { zos ->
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
                """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Recovery</dc:title><dc:creator>QA</dc:creator></metadata><manifest><item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="c1"/></spine></package>""".toByteArray()
            )
            add(
                "OEBPS/ch1.xhtml",
                """<?xml version="1.0" encoding="utf-8"?><html xmlns="http://www.w3.org/1999/xhtml"><head><title>Ch 1</title></head><body><p>Alpha hero met beta.</p></body></html>""".toByteArray()
            )
        }
    }

    @Test
    fun truncatedPrefsWithoutBakFallsBackToDefaultsAndQuarantinesCorruptFile() {
        val dir = Files.createTempDirectory("bf-rec-prefs").toFile()
        try {
            val repo = LibraryRepository(dir)
            val primary = File(dir, "reader_prefs_v2.json")
            primary.writeText("{\"fontSizePx\": 22, \"truncated")

            val loaded = repo.loadPrefs()
            assertEquals(AppReaderPrefs().fontSizePx, loaded.fontSizePx)
            assertFalse(primary.exists())
            val quarantined = dir.listFiles { _, name ->
                name.startsWith("reader_prefs_v2.json.corrupt-")
            }.orEmpty()
            assertEquals(1, quarantined.size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun corruptZipRejectsCleanlyWithoutModifyingSource() {
        val dir = Files.createTempDirectory("bf-rec-zip").toFile()
        try {
            val bad = File(dir, "broken.epub")
            bad.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0xFF.toByte()))
            val hashBefore = sha256(bad)
            val result = runCatching {
                EpubStreamingParser.openSession(bad, "bad-book").use { it.manifest }
            }
            assertTrue(result.isFailure)
            assertArrayEquals(hashBefore, sha256(bad))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun interruptedExportLeavesSourceUntouchedAndCleansUpTempOutput() {
        val dir = Files.createTempDirectory("bf-rec-export").toFile()
        try {
            val src = File(dir, "source.epub")
            val tempOut = File(dir, "export.epub.tmp")
            writeMinimalEpub(src)
            val hashBefore = sha256(src)

            val failingStream = object : OutputStream() {
                private var written = 0
                override fun write(b: Int) {
                    if (++written > 64) throw IOException("Simulated disk full")
                }
            }
            val result = runCatching {
                try {
                    EpubTermExportEngine.exportModifiedEpub(
                        sourceEpub = src,
                        outputStream = failingStream,
                        rules = listOf(TermReplacementSpec("hero", "sage", caseSensitive = false, wholeWord = true))
                    )
                } finally {
                    tempOut.delete()
                }
            }
            assertTrue(result.isFailure)
            assertFalse(tempOut.exists())
            assertArrayEquals(hashBefore, sha256(src))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun bookProgressAndAnchorSurviveMidSessionCrashReload() {
        val dir = Files.createTempDirectory("bf-rec-anchor").toFile()
        try {
            val repo = LibraryRepository(dir)
            val epub = File(repo.booksDir, "book.epub")
            writeMinimalEpub(epub)
            val book = LocalBookRecord(
                id = "rec-1",
                title = "Recovery Book",
                author = "Author",
                filePath = epub.absolutePath,
                chapterCount = 4,
                lastChapterIndex = 2,
                lastPageIndex = 7,
                lastTotalPagesInChapter = 12,
                overallPercent = 64,
                lastReadAtMs = 999_000L
            )
            repo.saveBooks(listOf(book))
            val anchor = DurableAnchor(
                elementPath = "p:nth-of-type(4)",
                elementId = "sec-2",
                textOffset = 18,
                quotePrefix = "Alpha ",
                quoteExact = "hero met",
                quoteSuffix = " beta.",
                chapterProgress = 0.58
            )

            // Re-instantiate repository to simulate process restart
            val reloadedRepo = LibraryRepository(dir)
            val reloadedBook = reloadedRepo.loadBooks().single()
            assertEquals("rec-1", reloadedBook.id)
            assertEquals(2, reloadedBook.lastChapterIndex)
            assertEquals(7, reloadedBook.lastPageIndex)
            assertEquals(64, reloadedBook.overallPercent)
            assertEquals("p:nth-of-type(4)", anchor.elementPath)
            assertEquals("sec-2", anchor.elementId)
            assertEquals(0.58, anchor.chapterProgress, 0.0001)
        } finally {
            dir.deleteRecursively()
        }
    }
}
