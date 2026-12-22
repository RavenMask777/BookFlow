package app.bookflow.core.epub

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random

/**
 * Deterministic property-based and adversarial fuzz tests for BookFlow's XHTML sanitizer,
 * archive path guard, and streaming ZIP parser.
 */
class EpubFuzzAndPropertyTest {

    @Test
    fun fuzzSanitizerAlwaysStripsScriptsHandlersAndFramesAndStampsCsp() {
        val rng = Random(0x0B00CF10AL.toLong())
        val payloads = listOf(
            "<script>alert(1)</script>",
            "<SCRIPT SRC=\"https://evil.example/x.js\"></SCRIPT>",
            "<script/x>fetch('https://evil.example')</script>",
            "<img src=x onerror=\"alert(1)\"/>",
            "<a href=\"javascript:alert(1)\" onclick='steal()'>click</a>",
            "<a href=\"VBSCRIPT:msgbox(1)\">vb</a>",
            "<iframe src=\"https://evil.example\"></iframe>",
            "<object data=\"bad.swf\"></object>",
            "<embed src=\"bad.svg\"/>",
            "<base href=\"https://evil.example/\"/>",
            "<meta http-equiv=\"refresh\" content=\"0;url=https://evil.example\"/>",
            "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src *\"/>",
            "<p>Safe prose with &amp; entities and <em onmouseover=\"x()\">emphasis</em>.</p>",
            "<svg xmlns=\"http://www.w3.org/2000/svg\"><circle cx=\"5\" cy=\"5\" r=\"4\"/></svg>",
            "<div style=\"color:#111\">Unicode: 日本語 — café — Κόσμος</div>"
        )

        repeat(200) { iter ->
            val chunkCount = 1 + rng.nextInt(8)
            val body = buildString {
                repeat(chunkCount) {
                    append(payloads[rng.nextInt(payloads.size)])
                    if (rng.nextBoolean()) append('\n')
                    if (rng.nextInt(5) == 0) append("</p><p>")
                }
            }
            val wrapInHtml = rng.nextBoolean()
            val raw = if (wrapInHtml) {
                "<?xml version=\"1.0\"?><html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>F$iter</title></head><body>$body</body></html>"
            } else {
                body
            }
            val nonce = "nonce-$iter-${rng.nextInt(99999)}"
            val prepared = XhtmlPreparedDocument.sanitizeAndPrepare(
                rawXhtml = raw,
                sessionId = "sess-$iter",
                nonce = nonce,
                chapterBaseUrl = "https://bookflow.invalid/book/b1/OEBPS/ch1.xhtml",
                bundledFontsCss = "",
                language = "en"
            )

            assertTrue("CSP header missing on iter $iter", prepared.contains("Content-Security-Policy"))
            assertTrue("Nonce missing on iter $iter", prepared.contains("nonce-$nonce"))
            assertTrue("default-src 'none' missing on iter $iter", prepared.contains("default-src 'none'"))
            assertFalse("Un-nonced script survived on iter $iter", Regex("<script(?![^>]*nonce=\"$nonce\")\\b", RegexOption.IGNORE_CASE).containsMatchIn(prepared))
            assertFalse("iframe survived on iter $iter", prepared.contains("<iframe", ignoreCase = true))
            assertFalse("object survived on iter $iter", prepared.contains("<object", ignoreCase = true))
            assertFalse("embed survived on iter $iter", prepared.contains("<embed", ignoreCase = true))
            assertFalse("onerror survived on iter $iter", Regex("\\bonerror\\s*=", RegexOption.IGNORE_CASE).containsMatchIn(prepared))
            assertFalse("onclick survived on iter $iter", Regex("\\bonclick\\s*=", RegexOption.IGNORE_CASE).containsMatchIn(prepared))
            assertFalse("onmouseover survived on iter $iter", Regex("\\bonmouseover\\s*=", RegexOption.IGNORE_CASE).containsMatchIn(prepared))
            assertFalse("javascript: href survived on iter $iter", Regex("href\\s*=\\s*[\"']\\s*javascript:", RegexOption.IGNORE_CASE).containsMatchIn(prepared))
            assertFalse("http-equiv refresh survived on iter $iter", Regex("http-equiv\\s*=\\s*[\"']?refresh", RegexOption.IGNORE_CASE).containsMatchIn(prepared))
        }
    }

    @Test
    fun fuzzArchivePathGuardBlocksTraversalAndControlChars() {
        val maliciousPaths = listOf(
            "../etc/passwd",
            "OEBPS/../../secret.txt",
            "OEBPS/text/../../../keys",
            "..\\windows\\system32\\cmd.exe",
            "OEBPS/\u0000evil.xhtml",
            "OEBPS/%2e%2e/secret.xhtml",
            "OEBPS/%2e%2e%2fsecret.xhtml",
            "/etc/passwd"
        )
        for (raw in maliciousPaths) {
            val outcome = runCatching { ArchivePathGuard.normalize(raw) }
            if (outcome.isSuccess) {
                val clean = outcome.getOrThrow()
                assertFalse("Traversal segment leaked from '$raw' -> '$clean'", clean.contains(".."))
                assertFalse("NUL leaked from '$raw'", clean.contains('\u0000'))
                assertFalse("Leading slash leaked from '$raw' -> '$clean'", clean.startsWith('/'))
            }
        }
    }

    @Test
    fun malformedZipAndTraversalEntriesFailSafelyWithoutCrash() {
        val garbage = File.createTempFile("bf-fuzz-garbage", ".epub")
        val traversalZip = File.createTempFile("bf-fuzz-traversal", ".epub")
        garbage.deleteOnExit()
        traversalZip.deleteOnExit()
        try {
            val rng = Random(42L)
            garbage.writeBytes(ByteArray(512) { rng.nextInt(256).toByte() })
            val garbageRes = runCatching {
                EpubStreamingParser.openSession(garbage, "fuzz-garbage").use { it.manifest }
            }
            assertTrue("Random garbage bytes must fail to parse as EPUB", garbageRes.isFailure)

            ZipOutputStream(FileOutputStream(traversalZip)).use { zos ->
                fun put(name: String, content: String) {
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                put("../evil.txt", "nope")
                put("META-INF/container.xml", """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>""")
                put("OEBPS/content.opf", """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Safe</dc:title></metadata><manifest><item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="c1"/></spine></package>""")
                put("OEBPS/ch1.xhtml", """<html><body><p>Hello safe world.</p></body></html>""")
            }
            EpubStreamingParser.openSession(traversalZip, "fuzz-traversal").use { sess ->
                assertTrue(sess.manifest.spine.isNotEmpty())
                val escapedRead = runCatching { sess.readEntryBytes("../evil.txt") }.getOrNull()
                assertTrue("Traversal entry must never be readable", escapedRead == null)
            }
        } finally {
            garbage.delete()
            traversalZip.delete()
        }
    }
}
