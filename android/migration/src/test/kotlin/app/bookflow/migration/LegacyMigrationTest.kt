package app.bookflow.migration

import app.bookflow.core.epub.EpubStreamingParser
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LegacyMigrationTest {

    @Test
    fun legacyEpubReconstructorProducesValidReadableEpubWithImages() {
        val tempDir = Files.createTempDirectory("bf-migrate-epub-test").toFile()
        try {
            val tinyPng = byteArrayOf(
                0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
                0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
                0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, 0xC4.toByte(), 0x89.toByte()
            )
            val meta = LegacyBookMetaPayload(
                id = "legacy-book-1",
                title = "Legacy Journey",
                author = "Ada",
                description = "A migrated story",
                coverUrl = "",
                chapterCount = 2,
                fileSizeBytes = 2048L,
                addedAt = 1000L,
                lastReadAt = 2000L,
                isSample = false,
                category = "Sci-Fi",
                series = "Voyage #1",
                tags = listOf("space", "classic"),
                language = "en",
                embeddedCss = "p { line-height: 1.6; }"
            )
            val chapters = listOf(
                LegacyChapterPayload(
                    index = 0,
                    href = "ch1.xhtml",
                    title = "Arrival",
                    htmlContent = "<p>Hello world</p><img data-epub-path=\"images/pic.png\" alt=\"pic\"/>"
                ),
                LegacyChapterPayload(
                    index = 1,
                    href = "ch2.xhtml",
                    title = "Departure",
                    htmlContent = "<p>Second chapter text.</p>"
                )
            )
            val images = listOf(
                LegacyImagePayload(
                    id = "img-1",
                    href = "images/pic.png",
                    fileName = "pic.png",
                    mimeType = "image/png",
                    bytes = tinyPng
                )
            )

            val epubOut = File(tempDir, "books/legacy-book-1.epub")
            val coversDir = File(tempDir, "covers")
            val coverPath = LegacyEpubReconstructor.buildAndValidateEpub(
                meta = meta,
                chapters = chapters,
                images = images,
                outputFile = epubOut,
                coversDir = coversDir
            )

            assertTrue(epubOut.isFile)
            assertNotNull(coverPath)
            assertTrue(File(coverPath!!).isFile)

            EpubStreamingParser.openSession(epubOut, meta.id).use { session ->
                assertEquals("Legacy Journey", session.manifest.title)
                assertEquals(2, session.manifest.spine.size)
                val ch0 = session.readSpineItemText(0)
                assertTrue(ch0.contains("Hello world"))
                assertTrue(ch0.contains("src=\"../images/pic.png\""))
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun legacyDataMapperMapsSettingsGlossaryAndMetadataAccurately() {
        val tempDir = Files.createTempDirectory("bf-migrate-map-test").toFile()
        try {
            val fontsDir = File(tempDir, "fonts")
            val fakeTtf = ByteArray(16).apply {
                this[0] = 0x00; this[1] = 0x01; this[2] = 0x00; this[3] = 0x00
            }
            val b64Font = java.util.Base64.getEncoder().encodeToString(fakeTtf)

            val legacySettings = JSONObject()
                .put("readingMode", "paged")
                .put("pageAnimation", "cover")
                .put("themeId", "warm-sepia")
                .put("fontFamily", "cf-1")
                .put("fontSize", 21)
                .put("lineHeight", 1.9)
                .put("overrideBookColor", true)
                .put("hideNotificationPanel", false)
                .put(
                    "customFonts",
                    JSONArray().put(
                        JSONObject()
                            .put("id", "cf-1")
                            .put("name", "LegacySerif")
                            .put("dataUrl", "data:font/ttf;base64,$b64Font")
                    )
                )
                .put(
                    "tapZones",
                    JSONArray(
                        listOf(
                            "prevChapter", "toggleChrome", "nextChapter",
                            "prevPage", "options", "nextPage",
                            "bookmarks", "toc", "none"
                        )
                    )
                )

            val mappedPrefs = LegacyDataMapper.mapLegacySettingsToV2PrefsJson(legacySettings, fontsDir)
            assertEquals("PROTO_A_NATIVE_SCROLL", mappedPrefs.getString("paginationMode"))
            assertEquals("COVER", mappedPrefs.getString("transitionMode"))
            assertEquals("cf-1", mappedPrefs.getString("fontId"))
            assertEquals(21, mappedPrefs.getInt("fontSizePx"))
            assertFalse(mappedPrefs.getBoolean("hideNotificationPanel"))
            assertFalse(mappedPrefs.getBoolean("tapZoneCustomPerMode"))
            assertFalse(mappedPrefs.getBoolean("textShadow"))
            assertTrue(mappedPrefs.getBoolean("fontSmoothing"))
            assertEquals(3, mappedPrefs.getInt("prefsStyleEpoch"))
            assertEquals(9, mappedPrefs.getJSONArray("tapZones").length())
            assertEquals(1, mappedPrefs.getJSONArray("customFonts").length())

            val mappedGlobalRule = LegacyDataMapper.mapLegacyGlossaryToV2Json(
                JSONObject()
                    .put("id", "gl-1")
                    .put("bookId", "__global__")
                    .put("findText", "Hero")
                    .put("replaceText", "Champion")
                    .put("matchCase", true)
                    .put("wholeWord", false)
                    .put("enabled", true)
            )
            assertTrue(mappedGlobalRule.isNull("bookId"))
            assertEquals("Hero", mappedGlobalRule.getString("originalTerm"))
            assertEquals("Champion", mappedGlobalRule.getString("replacementTerm"))
            assertTrue(mappedGlobalRule.getBoolean("caseSensitive"))
            assertFalse(mappedGlobalRule.getBoolean("wholeWord"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun legacyMigrationCommitterIsIdempotentAndSupportsRollback() {
        val tempDir = Files.createTempDirectory("bf-migrate-commit-test").toFile()
        try {
            val epubFile = File(tempDir, "books/b1.epub")
            LegacyEpubReconstructor.buildAndValidateEpub(
                meta = LegacyBookMetaPayload(
                    id = "b1",
                    title = "Book One",
                    author = "Author",
                    description = "",
                    coverUrl = "",
                    chapterCount = 1,
                    fileSizeBytes = 100L,
                    addedAt = 1L,
                    lastReadAt = 2L,
                    isSample = false,
                    category = "",
                    series = "",
                    tags = emptyList(),
                    language = "en",
                    embeddedCss = ""
                ),
                chapters = listOf(LegacyChapterPayload(0, "ch1.xhtml", "Ch 1", "<p>Body</p>")),
                images = emptyList(),
                outputFile = epubFile,
                coversDir = File(tempDir, "covers")
            )

            // Pre-existing v2 library entry
            val store = MigrationStateStore(tempDir)
            store.writeAtomic(
                File(tempDir, "library_v2.json"),
                JSONArray().put(JSONObject().put("id", "existing-v2").put("title", "V2 Book")).toString()
            )

            val committer = LegacyMigrationCommitter(tempDir)
            val bookJson = LegacyDataMapper.mapLegacyBookToV2Json(
                meta = LegacyBookMetaPayload(
                    id = "b1", title = "Book One", author = "Author", description = "",
                    coverUrl = "", chapterCount = 1, fileSizeBytes = 100L, addedAt = 1L,
                    lastReadAt = 2L, isSample = false, category = "", series = "",
                    tags = emptyList(), language = "en", embeddedCss = ""
                ),
                epubFilePath = epubFile.absolutePath,
                coverPath = null,
                progressObj = JSONObject().put("chapterIndex", 0).put("pageIndex", 3).put("overallPercent", 40),
                statsObj = JSONObject().put("isFavorite", true).put("rating", 4)
            )

            val state1 = committer.commitValidatedMigration(
                legacyDbVersion = 4,
                migratedBooks = listOf(bookJson),
                migratedBookmarks = emptyList(),
                migratedAnnotations = emptyList(),
                migratedGlossary = emptyList(),
                migratedPrefs = JSONObject().put("fontSizePx", 20),
                expectedCounts = mapOf("books" to 1)
            )
            assertEquals(MigrationPhase.COMMITTED, state1.phase)
            val afterFirst = JSONArray(File(tempDir, "library_v2.json").readText())
            assertEquals(2, afterFirst.length())

            // Re-running migration does not create duplicates
            committer.commitValidatedMigration(
                legacyDbVersion = 4,
                migratedBooks = listOf(bookJson),
                migratedBookmarks = emptyList(),
                migratedAnnotations = emptyList(),
                migratedGlossary = emptyList(),
                migratedPrefs = null,
                expectedCounts = mapOf("books" to 1)
            )
            val afterSecond = JSONArray(File(tempDir, "library_v2.json").readText())
            assertEquals(2, afterSecond.length())

            // Rollback restores pre-migration state
            val rolledBack = store.rollbackFromBackups("Simulated fault")
            assertEquals(MigrationPhase.ROLLED_BACK, rolledBack.phase)
            val restored = JSONArray(File(tempDir, "library_v2.json").readText())
            assertEquals(1, restored.length())
            assertEquals("existing-v2", restored.getJSONObject(0).getString("id"))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
