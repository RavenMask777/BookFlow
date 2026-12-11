package app.bookflow.reader

import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.MATERIAL_UI_PRESETS
import app.bookflow.reader.data.ReadingRulerStyle
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.UiStyleMode
import app.bookflow.reader.data.UiThemeConfig
import app.bookflow.reader.data.buildAnnualReadingSummary
import app.bookflow.reader.data.buildEngineTapZoneGrid
import app.bookflow.reader.data.buildReadingCalendarMonth
import app.bookflow.reader.data.computeOverallPercent
import app.bookflow.reader.data.formatDurationShort
import app.bookflow.reader.data.isLightHexColor
import app.bookflow.reader.data.mixHex
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class UiAndLibraryModelTest {

    @Test
    fun appReaderPrefsJsonRoundTripPreservesAllV16Fields() {
        val original = AppReaderPrefs(
            paginationMode = PaginationMode.PROTO_A_NATIVE_SCROLL,
            themePresetId = "warm-sepia",
            customBgHex = "#112233",
            customTextHex = "#EEDDCC",
            fontId = "literata",
            fontSizePx = 22,
            fontScale = 1.25f,
            fontWeight = 500,
            fontItalic = true,
            fontUnderline = true,
            textShadow = true,
            lineHeight = 1.85f,
            paragraphSpacingEm = 1.3f,
            letterSpacingEm = 0.08f,
            textAlign = "justify",
            hyphenation = true,
            usePublisherStyles = false,
            overridePublisherColors = true,
            marginLeftPx = 30,
            marginRightPx = 28,
            marginTopPx = 32,
            marginBottomPx = 26,
            indentFirstLine = true,
            trimBlankLines = true,
            twoColumnOnWide = true,
            hideNotificationPanel = false,
            bluelightFilter = 25,
            screenDimmer = 15,
            readingRuler = true,
            readingRulerStyle = ReadingRulerStyle.SPOTLIGHT,
            readingRulerHeightPx = 80,
            readingRulerOpacity = 0.45f,
            leftEdgeBrightness = false,
            rightEdgeFontSize = true,
            tapZones = listOf(
                TapZoneChoice.PREV_CHAPTER, TapZoneChoice.TOGGLE_CHROME, TapZoneChoice.NEXT_CHAPTER,
                TapZoneChoice.PREV_PAGE, TapZoneChoice.OPTIONS, TapZoneChoice.NEXT_PAGE,
                TapZoneChoice.BOOKMARKS, TapZoneChoice.TOC, TapZoneChoice.NONE
            ),
            uiTheme = UiThemeConfig(
                presetId = MATERIAL_UI_PRESETS[2].id,
                style = UiStyleMode.TONAL,
                colors = MATERIAL_UI_PRESETS[2].colors
            ),
            developerBenchmarkMode = true
        )

        val decoded = AppReaderPrefs.fromJson(original.toJson())
        assertEquals(original.paginationMode, decoded.paginationMode)
        assertEquals(original.themePresetId, decoded.themePresetId)
        assertEquals("#112233", decoded.customBgHex)
        assertEquals("#EEDDCC", decoded.customTextHex)
        assertEquals("literata", decoded.fontId)
        assertEquals(22, decoded.fontSizePx)
        assertEquals(1.25f, decoded.fontScale, 0.01f)
        assertEquals(500, decoded.fontWeight)
        assertTrue(decoded.fontItalic)
        assertTrue(decoded.fontUnderline)
        assertTrue(decoded.textShadow)
        assertTrue(decoded.indentFirstLine)
        assertTrue(decoded.trimBlankLines)
        assertEquals(ReadingRulerStyle.SPOTLIGHT, decoded.readingRulerStyle)
        assertEquals(TapZoneChoice.PREV_CHAPTER, decoded.tapZones[0])
        assertEquals(TapZoneChoice.OPTIONS, decoded.tapZones[4])
        assertEquals(UiStyleMode.TONAL, decoded.uiTheme.style)
        assertTrue(decoded.developerBenchmarkMode)

        val engine = decoded.toEngineSettings()
        assertEquals("#112233", engine.customBgHex)
        assertEquals(30, engine.marginLeftPx)
        assertEquals(28, engine.marginRightPx)
        assertTrue(engine.indentFirstLine)
    }

    @Test
    fun resetToEpubOriginalRestoresNeutralTypography() {
        val custom = AppReaderPrefs(
            fontId = "roboto",
            fontSizePx = 26,
            fontWeight = 700,
            fontItalic = true,
            indentFirstLine = true,
            overridePublisherColors = true,
            textAlign = "justify"
        )
        val reset = custom.resetTypographyToEpubOriginal()
        assertEquals("epub-default", reset.fontId)
        assertEquals(18, reset.fontSizePx)
        assertEquals(400, reset.fontWeight)
        assertFalse(reset.fontItalic)
        assertFalse(reset.indentFirstLine)
        assertFalse(reset.overridePublisherColors)
        assertEquals("epub-default", reset.textAlign)
        assertTrue(reset.usePublisherStyles)
    }

    @Test
    fun defaultTapZonesResolveColumnsCleanly() {
        assertEquals(TapZoneChoice.PREV_PAGE, resolveEffectiveTapZoneChoice(TapZoneChoice.DEFAULT, 0))
        assertEquals(TapZoneChoice.TOGGLE_CHROME, resolveEffectiveTapZoneChoice(TapZoneChoice.DEFAULT, 4))
        assertEquals(TapZoneChoice.NEXT_PAGE, resolveEffectiveTapZoneChoice(TapZoneChoice.DEFAULT, 8))

        val grid = buildEngineTapZoneGrid(
            listOf(
                TapZoneChoice.DEFAULT, TapZoneChoice.DEFAULT, TapZoneChoice.DEFAULT,
                TapZoneChoice.DEFAULT, TapZoneChoice.DEFAULT, TapZoneChoice.DEFAULT,
                TapZoneChoice.BOOKMARKS, TapZoneChoice.DEFAULT, TapZoneChoice.NONE
            )
        )
        assertEquals(NineZoneAction.PREV_PAGE, grid.actionAt(0, 0))
        assertEquals(NineZoneAction.TOGGLE_MENU, grid.actionAt(1, 1))
        assertEquals(NineZoneAction.BOOKMARK, grid.actionAt(0, 2))
        assertEquals(NineZoneAction.NONE, grid.actionAt(2, 2))
    }

    @Test
    fun readingCalendarAndAnnualSummaryAggregateDailyLogs() {
        val books = listOf(
            LocalBookRecord(
                id = "b1",
                title = "Book One",
                author = "Author",
                filePath = "/tmp/b1.epub",
                dailySeconds = mapOf("2026-12-03" to 600L, "2026-12-10" to 1200L)
            ),
            LocalBookRecord(
                id = "b2",
                title = "Book Two",
                author = "Author",
                filePath = "/tmp/b2.epub",
                dailySeconds = mapOf("2026-12-03" to 300L, "2026-07-15" to 900L)
            )
        )

        val dec = buildReadingCalendarMonth(books, 2026, 12)
        assertEquals(2100L, dec.totalMonthSeconds)
        assertEquals(2, dec.activeDaysCount)
        val day3 = dec.cells.firstOrNull { it.dateKey == "2026-12-03" }
        assertNotNull(day3)
        assertEquals(900L, day3!!.seconds)
        assertEquals(2, day3.booksCount)

        val year = buildAnnualReadingSummary(books, 2026)
        assertEquals(3000L, year.totalYearSeconds)
        assertEquals(3, year.activeDaysCount)
        assertEquals("2026-12-10", year.bestDayKey)
        assertEquals(1200L, year.bestDaySeconds)
        assertEquals(900L, year.months[6].seconds)
        assertEquals(2100L, year.months[11].seconds)
    }

    @Test
    fun libraryRepositoryPersistsAndRestoresBackupJson() {
        val tempDir = Files.createTempDirectory("bf-repo-test").toFile()
        try {
            val epubFile = File(tempDir, "sample.epub").apply { writeText("dummy") }
            val repo = LibraryRepository(tempDir)
            val book = LocalBookRecord(
                id = "b1",
                title = "Test Novel",
                author = "A. Writer",
                filePath = epubFile.absolutePath,
                chapterCount = 10,
                lastChapterIndex = 2,
                overallPercent = 25,
                isFavorite = true,
                rating = 5,
                readingSeconds = 1800L,
                dailySeconds = mapOf("2026-12-11" to 1800L)
            )
            val bookmark = BookmarkRecord(
                id = "bm1",
                bookId = "b1",
                chapterIndex = 2,
                chapterTitle = "Chapter 3",
                pageIndex = 4,
                snippet = "Important scene",
                createdAtMs = 123456L
            )
            val prefs = AppReaderPrefs(themePresetId = "obsidian-slate", developerBenchmarkMode = true)
            repo.saveBooks(listOf(book))
            repo.saveBookmarks(listOf(bookmark))
            repo.savePrefs(prefs)

            val loadedBooks = repo.loadBooks()
            assertEquals(1, loadedBooks.size)
            assertEquals("Test Novel", loadedBooks[0].title)
            assertTrue(loadedBooks[0].isFavorite)
            assertEquals(1, repo.loadBookmarks().size)
            assertEquals("obsidian-slate", repo.loadPrefs().themePresetId)

            val backupJson = repo.exportBackupJson(loadedBooks, listOf(bookmark), prefs)
            val resetBook = book.copy(lastChapterIndex = 0, overallPercent = 0, isFavorite = false, rating = 0, readingSeconds = 0L)
            val (mergedBooks, mergedBookmarks, mergedPrefs) = repo.importBackupJson(
                backupJson,
                listOf(resetBook),
                emptyList()
            )
            assertEquals(2, mergedBooks[0].lastChapterIndex)
            assertEquals(25, mergedBooks[0].overallPercent)
            assertTrue(mergedBooks[0].isFavorite)
            assertEquals(1, mergedBookmarks.size)
            assertEquals("obsidian-slate", mergedPrefs?.themePresetId)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun colorAndFormattingHelpersWorkAccurately() {
        assertTrue(isLightHexColor("#FAFAFA"))
        assertFalse(isLightHexColor("#07080B"))
        assertEquals("#AABBCC", normalizeHex("#abc", "#000000"))
        assertEquals("#808080", mixHex("#000000", "#FFFFFF", 0.5f))
        assertEquals(50, computeOverallPercent(1, 4, 0, 1))
        assertEquals("1h 5m", formatDurationShort(3900L))
        assertEquals("<1m", formatDurationShort(15L))
    }
}
