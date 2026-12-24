package app.bookflow.reader

import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LibrarySafetyChainTest {

    @Test
    fun writeAtomicKeepsPreviousGenerationInBakFile() {
        val tempDir = Files.createTempDirectory("bf-safety-bak").toFile()
        try {
            val repo = LibraryRepository(tempDir)
            repo.savePrefs(AppReaderPrefs(fontSizePx = 18))
            repo.savePrefs(AppReaderPrefs(fontSizePx = 22))

            val primary = File(tempDir, "reader_prefs_v2.json")
            val bak = File(tempDir, "reader_prefs_v2.json.bak")
            assertTrue("Expected primary prefs file", primary.isFile)
            assertTrue("Expected backup prefs file", bak.isFile)
            assertEquals(22, repo.loadPrefs().fontSizePx)

            val bakPrefs = AppReaderPrefs.fromJson(org.json.JSONObject(bak.readText()))
            assertEquals(18, bakPrefs.fontSizePx)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun corruptPrimaryPrefsIsQuarantinedAndRecoversFromBak() {
        val tempDir = Files.createTempDirectory("bf-safety-prefs-corrupt").toFile()
        try {
            val repo = LibraryRepository(tempDir)
            repo.savePrefs(AppReaderPrefs(fontSizePx = 17))
            repo.savePrefs(AppReaderPrefs(fontSizePx = 24))

            val primary = File(tempDir, "reader_prefs_v2.json")
            val badPayload = "{not-valid-json"
            primary.writeText(badPayload)

            val recovered = repo.loadPrefs()
            assertEquals(17, recovered.fontSizePx)
            assertFalse("Corrupt primary should be renamed away", primary.exists())

            val quarantined = tempDir.listFiles { _, name ->
                name.startsWith("reader_prefs_v2.json.corrupt-")
            }.orEmpty()
            assertEquals("Expected one quarantined corrupt file", 1, quarantined.size)
            assertEquals(badPayload, quarantined.first().readText())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun corruptPrimaryLibraryRecoversBooksFromBakAndQuarantinesFile() {
        val tempDir = Files.createTempDirectory("bf-safety-lib-corrupt").toFile()
        try {
            val repo = LibraryRepository(tempDir)
            val epubFile = File(repo.booksDir, "sample.epub").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val bookV1 = LocalBookRecord(
                id = "b1",
                title = "Book V1",
                author = "Author",
                filePath = epubFile.absolutePath,
                lastReadAtMs = 100L
            )
            val bookV2 = bookV1.copy(title = "Book V2", lastReadAtMs = 200L)

            repo.saveBooks(listOf(bookV1))
            repo.saveBooks(listOf(bookV2))

            File(tempDir, "library_v2.json").writeText("[[broken")

            val recovered = repo.loadBooks()
            assertEquals(1, recovered.size)
            assertEquals("Book V1", recovered.first().title)

            val quarantined = tempDir.listFiles { _, name ->
                name.startsWith("library_v2.json.corrupt-")
            }.orEmpty()
            assertEquals(1, quarantined.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun corruptBookmarksWithoutBakQuarantinesAndReturnsEmpty() {
        val tempDir = Files.createTempDirectory("bf-safety-bm-nobak").toFile()
        try {
            val repo = LibraryRepository(tempDir)
            repo.saveBookmarks(
                listOf(
                    BookmarkRecord(
                        id = "bm1",
                        bookId = "b1",
                        chapterIndex = 0,
                        chapterTitle = "Ch 1",
                        pageIndex = 2,
                        snippet = "Once upon a time",
                        createdAtMs = 10L
                    )
                )
            )
            val bak = File(tempDir, "bookmarks_v2.json.bak")
            if (bak.exists()) bak.delete()
            File(tempDir, "bookmarks_v2.json").writeText("{truncated")

            val loaded = repo.loadBookmarks()
            assertTrue(loaded.isEmpty())

            val quarantined = tempDir.listFiles { _, name ->
                name.startsWith("bookmarks_v2.json.corrupt-")
            }.orEmpty()
            assertEquals(1, quarantined.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun missingPrimaryGlossaryRecoversFromBakFile() {
        val tempDir = Files.createTempDirectory("bf-safety-missing-primary").toFile()
        try {
            val repo = LibraryRepository(tempDir)
            val v1Rule = GlossaryRuleRecord(
                id = "g1",
                bookId = "b1",
                originalTerm = "teh",
                replacementTerm = "the",
                createdAtMs = 1L
            )
            val v2Rule = v1Rule.copy(id = "g2", originalTerm = "recieve", replacementTerm = "receive", createdAtMs = 2L)
            repo.saveGlossary(listOf(v1Rule))
            repo.saveGlossary(listOf(v2Rule))

            val primary = File(tempDir, "glossary_v2.json")
            assertTrue(primary.delete())

            val recovered = repo.loadGlossary()
            assertEquals(1, recovered.size)
            assertEquals("teh", recovered.first().originalTerm)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun scaleMarginsWithFontDefaultsTrueAndMigratesFalseWhenMissing() {
        assertTrue(AppReaderPrefs().scaleMarginsWithFont)

        val migrated = AppReaderPrefs.fromJson(org.json.JSONObject().put("fontScale", 0.8))
        assertEquals(0.8f, migrated.fontScale, 0.001f)
        assertFalse(migrated.scaleMarginsWithFont)

        val explicitTrue = AppReaderPrefs.fromJson(AppReaderPrefs(fontScale = 0.8f, scaleMarginsWithFont = true).toJson())
        assertTrue(explicitTrue.scaleMarginsWithFont)
    }

    @Test
    fun scaleMarginsWithFontToggleSkipsNoOpWhenEffectiveMarginsUnchanged() {
        val atFullScaleOff = AppReaderPrefs(fontScale = 1.0f, scaleMarginsWithFont = false)
        val atFullScaleOn = atFullScaleOff.copy(scaleMarginsWithFont = true)
        assertFalse(atFullScaleOn.hasEffectiveMarginChangeFrom(atFullScaleOff))
        assertFalse(atFullScaleOn.hasWebViewStyleChangeFrom(atFullScaleOff))

        val zeroMarginOff = AppReaderPrefs(
            fontScale = 0.8f,
            marginLeftPx = 0,
            marginRightPx = 0,
            marginTopPx = 0,
            marginBottomPx = 0,
            scaleMarginsWithFont = false
        )
        val zeroMarginOn = zeroMarginOff.copy(scaleMarginsWithFont = true)
        assertFalse(zeroMarginOn.hasEffectiveMarginChangeFrom(zeroMarginOff))
        assertFalse(zeroMarginOn.hasWebViewStyleChangeFrom(zeroMarginOff))

        // At 0.95x, 4px * 0.95 = 3.8 -> rounds to 4px (identical payload -> no-op)
        val tinyMarginOff = AppReaderPrefs(
            fontScale = 0.95f,
            marginLeftPx = 4,
            marginRightPx = 4,
            marginTopPx = 4,
            marginBottomPx = 4,
            scaleMarginsWithFont = false
        )
        val tinyMarginOn = tinyMarginOff.copy(scaleMarginsWithFont = true)
        assertFalse(tinyMarginOn.hasWebViewStyleChangeFrom(tinyMarginOff))

        // Default 24px margins at 0.8x change from 24px -> 19px, so re-apply IS required
        val scaledOff = AppReaderPrefs(fontScale = 0.8f, scaleMarginsWithFont = false)
        val scaledOn = scaledOff.copy(scaleMarginsWithFont = true)
        assertEquals(24, scaledOff.effectiveMarginPx(24))
        assertEquals(19, scaledOn.effectiveMarginPx(24))
        assertEquals(19, app.bookflow.core.model.scaleMarginPx(24, 0.8f, true))
        assertTrue(scaledOn.hasEffectiveMarginChangeFrom(scaledOff))
        assertTrue(scaledOn.hasWebViewStyleChangeFrom(scaledOff))

        // Raw margin change at 1.0x still triggers style update
        val widerMargin = atFullScaleOff.copy(marginLeftPx = 28)
        assertTrue(widerMargin.hasWebViewStyleChangeFrom(atFullScaleOff))
    }

    @Test
    fun scaleMarginPxClampsScaleFactorAndResultBounds() {
        assertEquals(24, app.bookflow.core.model.scaleMarginPx(24, 0.5f, false))
        assertEquals(17, app.bookflow.core.model.scaleMarginPx(24, 0.5f, true)) // coerced to 0.7f -> 16.8 -> 17
        assertEquals(120, app.bookflow.core.model.scaleMarginPx(96, 2.5f, true)) // coerced to 2.0f -> 192 -> 120
        assertEquals(0, app.bookflow.core.model.scaleMarginPx(0, 1.8f, true))
    }

    @Test
    fun backupV3PreservesCategorySeriesTagsBookProfilesAndPendingProgress() {
        val srcDir = Files.createTempDirectory("bf-backup-v3-src").toFile()
        val dstDir = Files.createTempDirectory("bf-backup-v3-dst").toFile()
        try {
            val srcRepo = LibraryRepository(srcDir)
            val srcProfiles = app.bookflow.reader.data.BookProfileStore(srcDir)
            val sha = "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789"
            srcProfiles.upsert(
                app.bookflow.core.model.BookProfile(
                    fileSha256 = sha,
                    displayName = "Dune",
                    fontSizePx = 21,
                    lineHeight = 1.65f,
                    updatedAtMs = 5000L
                )
            )
            val book = LocalBookRecord(
                id = "book-abcdef0123456789",
                title = "Dune",
                author = "Frank Herbert",
                filePath = File(srcRepo.booksDir, "dune.epub").absolutePath,
                lastChapterIndex = 4,
                lastPageIndex = 7,
                overallPercent = 42,
                category = "Sci-Fi",
                series = "Dune Chronicles",
                tags = listOf("classic", "desert"),
                fileSha256 = sha
            )
            val json = srcRepo.exportBackupJson(
                books = listOf(book),
                bookmarks = emptyList(),
                prefs = AppReaderPrefs()
            )
            val parsedRoot = org.json.JSONObject(json)
            assertEquals(3, parsedRoot.getInt("version"))

            val dstRepo = LibraryRepository(dstDir)
            val imported = dstRepo.importFullBackupJson(
                jsonText = json,
                currentBooks = emptyList(),
                currentBookmarks = emptyList(),
                currentAnnotations = emptyList(),
                currentGlossary = emptyList()
            )
            assertEquals(0, imported.restoredBooksCount)
            assertEquals(1, imported.pendingBooksCount)
            assertEquals(1, imported.restoredProfilesCount)

            val dstProfile = app.bookflow.reader.data.BookProfileStore(dstDir).get(sha)
            assertEquals(21, dstProfile?.fontSizePx)

            val newlyImported = LocalBookRecord(
                id = "book-abcdef0123456789",
                title = "Dune",
                author = "Frank Herbert",
                filePath = File(dstRepo.booksDir, "dune.epub").absolutePath,
                fileSha256 = sha
            )
            val (merged, applied) = dstRepo.applyPendingProgressToBook(newlyImported)
            assertTrue(applied)
            assertEquals(4, merged.lastChapterIndex)
            assertEquals(7, merged.lastPageIndex)
            assertEquals(42, merged.overallPercent)
            assertEquals("Sci-Fi", merged.category)
            assertEquals("Dune Chronicles", merged.series)
            assertEquals(listOf("classic", "desert"), merged.tags)
            assertTrue(dstRepo.loadPendingBackupProgress().isEmpty())
        } finally {
            srcDir.deleteRecursively()
            dstDir.deleteRecursively()
        }
    }

    @Test
    fun olderBackupDoesNotOverwriteNewerReadingPosition() {
        val srcDir = Files.createTempDirectory("bf-n3-src").toFile()
        val dstDir = Files.createTempDirectory("bf-n3-dst").toFile()
        try {
            val sha = "1111111111111111111111111111111111111111111111111111111111111111"
            val oldBook = LocalBookRecord(
                id = "b-n3",
                title = "Novel",
                author = "Author",
                filePath = File(srcDir, "novel.epub").absolutePath,
                fileSha256 = sha,
                lastChapterIndex = 2,
                lastPageIndex = 3,
                overallPercent = 15,
                lastReadAtMs = 1_000L,
                readingSeconds = 600L
            )
            val json = LibraryRepository(srcDir).exportBackupJson(
                books = listOf(oldBook),
                bookmarks = emptyList(),
                prefs = AppReaderPrefs()
            )
            assertEquals(1_000L, org.json.JSONObject(json).getJSONArray("booksProgress").getJSONObject(0).getLong("lastReadAtMs"))

            val newerLocal = oldBook.copy(
                lastChapterIndex = 9,
                lastPageIndex = 12,
                overallPercent = 74,
                lastReadAtMs = 5_000L,
                readingSeconds = 400L
            )
            val dstRepo = LibraryRepository(dstDir)
            val result = dstRepo.importFullBackupJson(json, listOf(newerLocal), emptyList(), emptyList(), emptyList())
            val merged = result.books.single()
            assertEquals(9, merged.lastChapterIndex)
            assertEquals(12, merged.lastPageIndex)
            assertEquals(74, merged.overallPercent)
            assertEquals(5_000L, merged.lastReadAtMs)
            assertEquals(600L, merged.readingSeconds)

            // Newer backup DOES replace an older local reading position
            val olderLocal = oldBook.copy(
                lastChapterIndex = 0,
                lastPageIndex = 1,
                overallPercent = 2,
                lastReadAtMs = 500L
            )
            val updated = dstRepo.importFullBackupJson(json, listOf(olderLocal), emptyList(), emptyList(), emptyList()).books.single()
            assertEquals(2, updated.lastChapterIndex)
            assertEquals(3, updated.lastPageIndex)
            assertEquals(15, updated.overallPercent)
            assertEquals(1_000L, updated.lastReadAtMs)

            // Legacy v2 backup without lastReadAtMs does not wipe a local book that already has progress
            assertFalse(LibraryRepository.shouldAdoptBackupPosition(localLastReadAtMs = 2_000L, localHasProgress = true, incomingLastReadAtMs = 0L))
            assertTrue(LibraryRepository.shouldAdoptBackupPosition(localLastReadAtMs = 0L, localHasProgress = false, incomingLastReadAtMs = 0L))
        } finally {
            srcDir.deleteRecursively()
            dstDir.deleteRecursively()
        }
    }

    @Test
    fun writeWithCleanupGuardDoesNotDeleteWhenOpenFailsAndDeletesAfterWriteStarts() {
        var deletedOnOpenFailure = false
        val openFailure = runCatching {
            writeWithCleanupGuard(
                openStream = { null },
                onDeletePartial = { deletedOnOpenFailure = true },
                errorMessage = "cannot open",
                writer = { it.write(byteArrayOf(1)) }
            )
        }
        assertTrue(openFailure.isFailure)
        assertFalse("Must not delete existing destination when open fails", deletedOnOpenFailure)

        var deletedOnOpenThrow = false
        val openThrow = runCatching {
            writeWithCleanupGuard(
                openStream = { throw java.io.IOException("denied") },
                onDeletePartial = { deletedOnOpenThrow = true },
                errorMessage = "cannot open",
                writer = { it.write(byteArrayOf(1)) }
            )
        }
        assertTrue(openThrow.isFailure)
        assertFalse("Must not delete existing destination when open throws", deletedOnOpenThrow)

        var deletedAfterWriteStart = false
        val writeFailure = runCatching {
            writeWithCleanupGuard(
                openStream = { java.io.ByteArrayOutputStream() },
                onDeletePartial = { deletedAfterWriteStart = true },
                errorMessage = "cannot open",
                writer = { out ->
                    out.write(byteArrayOf(1, 2, 3))
                    throw java.io.IOException("disk full")
                }
            )
        }
        assertTrue(writeFailure.isFailure)
        assertTrue("Should clean up partial file after writing started", deletedAfterWriteStart)

        // Overwriting a larger file via truncate ("wt") semantics leaves zero trailing bytes
        val target = Files.createTempFile("bf-n1-truncate", ".epub").toFile()
        try {
            target.writeBytes(ByteArray(1024) { 0x5A })
            writeWithCleanupGuard(
                openStream = { java.io.FileOutputStream(target, false) },
                onDeletePartial = { target.delete() },
                errorMessage = "cannot open",
                writer = { out -> out.write("short".toByteArray()) }
            )
            assertEquals("short", target.readText())
        } finally {
            target.delete()
        }
    }

    @Test
    fun keepScreenOnDefaultsFalseAndRoundTripsThroughPrefsJson() {
        assertFalse(AppReaderPrefs().keepScreenOn)
        val roundTripped = AppReaderPrefs.fromJson(AppReaderPrefs(keepScreenOn = true).toJson())
        assertTrue(roundTripped.keepScreenOn)
    }

    @Test
    fun twoColumnOnWideDefaultsTrueAndRespectsExplicitFalse() {
        assertTrue(AppReaderPrefs().twoColumnOnWide)
        val missingField = AppReaderPrefs.fromJson(org.json.JSONObject())
        assertTrue(missingField.twoColumnOnWide)
        val explicitFalse = AppReaderPrefs.fromJson(AppReaderPrefs(twoColumnOnWide = false).toJson())
        assertFalse(explicitFalse.twoColumnOnWide)
    }

    @Test
    fun freeSpacePreflightChecksAndFormatting() {
        val mb = 1024L * 1024L
        assertTrue(hasSufficientFreeSpace(usableBytes = 30L * mb, requiredBytes = 10L * mb, safetyBufferBytes = 16L * mb))
        assertFalse(hasSufficientFreeSpace(usableBytes = 25L * mb, requiredBytes = 10L * mb, safetyBufferBytes = 16L * mb))
        // Overflow guard returns false instead of wrapping negative
        assertFalse(hasSufficientFreeSpace(usableBytes = 100L * mb, requiredBytes = Long.MAX_VALUE, safetyBufferBytes = 16L * mb))
        // Backup rescue buffer allows small JSON exports even when storage is tight
        assertTrue(hasSufficientFreeSpace(usableBytes = 3L * mb, requiredBytes = 256L * 1024L, safetyBufferBytes = MIN_BACKUP_STORAGE_BUFFER_BYTES))
        assertFalse(hasSufficientFreeSpace(usableBytes = 1L * mb, requiredBytes = 256L * 1024L, safetyBufferBytes = MIN_BACKUP_STORAGE_BUFFER_BYTES))

        assertEquals("0.0 MB", formatStorageMb(0L))
        assertEquals("1.5 MB", formatStorageMb(1536L * 1024L))
        assertEquals("26 MB", formatStorageMb(26L * mb))

        val tempDir = Files.createTempDirectory("bf-rel2-space").toFile()
        try {
            val thrown = runCatching {
                requireSufficientFreeSpace(
                    targetDir = tempDir,
                    requiredBytes = Long.MAX_VALUE / 2,
                    actionLabel = "import book"
                )
            }.exceptionOrNull()
            assertTrue("Expected InsufficientStorageException", thrown is InsufficientStorageException)
            assertTrue(thrown!!.message!!.contains("No files were changed"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun startupAutoResumePreservesSavedPanels() {
        assertFalse(shouldResetOpenPanelsOnOpenBook(isStartupAutoResume = true))
        assertTrue(shouldResetOpenPanelsOnOpenBook(isStartupAutoResume = false))
    }
}
