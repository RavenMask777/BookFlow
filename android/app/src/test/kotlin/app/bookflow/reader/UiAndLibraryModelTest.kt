package app.bookflow.reader

import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.epub.EpubFontRole
import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BackgroundTexturePreset
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.CustomFontRecord
import app.bookflow.reader.data.CustomThemePreset
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.FontRoleAction
import app.bookflow.reader.data.FontRoleMappingRecord
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.HighlightStyle
import app.bookflow.reader.data.InBookSearchMatch
import app.bookflow.reader.data.LibraryRepository
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.MATERIAL_UI_PRESETS
import app.bookflow.reader.data.ParagraphEditRecord
import app.bookflow.reader.data.PreferredLookupApp
import app.bookflow.reader.data.ReadingRulerStyle
import app.bookflow.reader.data.StatusBarConfig
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.UiStyleMode
import app.bookflow.reader.data.UiThemeConfig
import app.bookflow.reader.data.buildAnnualReadingSummary
import app.bookflow.reader.data.buildCustomFontsCss
import app.bookflow.reader.data.buildEngineTapZoneGrid
import app.bookflow.reader.data.buildFontRoleOverridesJson
import app.bookflow.reader.data.buildReadingCalendarMonth
import app.bookflow.reader.style.BundledFontCatalog
import app.bookflow.reader.data.computeAnchoredBubblePlacement
import app.bookflow.reader.data.computeBookLevelPages
import app.bookflow.reader.data.computeOverallPercent
import app.bookflow.reader.data.computeOverallPercentExact
import app.bookflow.reader.data.formatDurationShort
import app.bookflow.reader.data.hexToHsv
import app.bookflow.reader.data.hsvToHex
import app.bookflow.reader.data.inferFontMimeType
import app.bookflow.reader.data.inspectCustomFontFaceMetadata
import app.bookflow.reader.data.isLightHexColor
import app.bookflow.reader.data.isValidFontBinary
import app.bookflow.reader.data.mixHex
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import app.bookflow.reader.data.snapScale5Pct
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
            indentFirstLineEm = 2f,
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
        assertEquals(2f, decoded.indentFirstLineEm, 0.001f)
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
        assertEquals(2f, engine.indentFirstLineEm, 0.001f)

        // D-5 legacy boolean migration: true -> 1.5 em, false -> 0 em
        val legacyTrue = AppReaderPrefs.fromJson(org.json.JSONObject().put("indentFirstLine", true))
        val legacyFalse = AppReaderPrefs.fromJson(org.json.JSONObject().put("indentFirstLine", false))
        assertEquals(1.5f, legacyTrue.indentFirstLineEm, 0.001f)
        assertEquals(0f, legacyFalse.indentFirstLineEm, 0.001f)
    }

    @Test
    fun resetToEpubOriginalRestoresNeutralTypography() {
        val custom = AppReaderPrefs(
            fontId = "roboto",
            fontSizePx = 26,
            fontWeight = 700,
            fontItalic = true,
            indentFirstLineEm = 2f,
            overridePublisherColors = true,
            textAlign = "justify"
        )
        val reset = custom.resetTypographyToEpubOriginal()
        assertEquals("epub-default", reset.fontId)
        assertEquals(18, reset.fontSizePx)
        assertEquals(400, reset.fontWeight)
        assertFalse(reset.fontItalic)
        assertEquals(0f, reset.indentFirstLineEm, 0.001f)
        assertFalse(reset.overridePublisherColors)
        assertEquals("epub-default", reset.textAlign)
        assertTrue(reset.usePublisherStyles)
        assertTrue(reset.followEpubCss)
        assertFalse(reset.textShadow)
        assertTrue(reset.fontSmoothing)
    }

    @Test
    fun epubCssSyncAndEpoch3MigrationPreserveUserTogglesCleanly() {
        val detected = DetectedEpubCss(
            hasProse = true,
            fontSizePx = 15,
            fontWeight = 500,
            fontItalic = false,
            fontUnderline = false,
            textShadow = true,
            lineHeight = 1.6f,
            paragraphSpacingEm = 0.9f,
            letterSpacingEm = 0.02f,
            textAlign = "justify",
            hyphenation = true,
            zoomScale = 0.85f
        )

        val base = AppReaderPrefs()
        val synced = base.withDetectedEpubCss(detected)
        assertEquals(15, synced.fontSizePx)
        assertEquals(500, synced.fontWeight)
        assertEquals(1.6f, synced.lineHeight, 0.01f)
        assertEquals(0.9f, synced.paragraphSpacingEm, 0.01f)
        assertEquals(0.02f, synced.letterSpacingEm, 0.005f)
        assertTrue(synced.hyphenation)
        assertEquals("epub-default", synced.textAlign)
        assertTrue(synced.followEpubCss)

        val engineFollow = synced.toEngineSettings(systemFontScale = 0.85f)
        assertTrue(engineFollow.preservePublisherTypography)
        assertFalse(engineFollow.textShadow)
        assertTrue(engineFollow.fontSmoothing)
        assertEquals(0.85f, engineFollow.systemFontScale, 0.001f)

        val engineCustom = synced.copy(followEpubCss = false).toEngineSettings()
        assertFalse(engineCustom.preservePublisherTypography)

        // Reset with detected EPUB CSS re-syncs immediately
        val resetWithCss = AppReaderPrefs(fontId = "literata", fontSizePx = 26, followEpubCss = false)
            .resetTypographyToEpubOriginal(detected)
        assertEquals("epub-default", resetWithCss.fontId)
        assertEquals(15, resetWithCss.fontSizePx)
        assertTrue(resetWithCss.followEpubCss)
        assertFalse(resetWithCss.textShadow)

        // Epoch 2 legacy JSON clears old default blur textShadow -> false while upgrading to epoch 3
        val legacyEpoch2Json = org.json.JSONObject()
            .put("fontId", "epub-default")
            .put("usePublisherStyles", true)
            .put("textShadow", true)
            .put("fontSmoothing", false)
            .put("prefsStyleEpoch", 2)
        val upgraded = AppReaderPrefs.fromJson(legacyEpoch2Json)
        assertFalse(upgraded.textShadow)
        assertFalse(upgraded.fontSmoothing)
        assertTrue(upgraded.followEpubCss)
        assertEquals(3, upgraded.prefsStyleEpoch)

        // Epoch 1 legacy JSON restores fontSmoothing=true & clears textShadow=false -> epoch 3
        val legacyEpoch1Json = org.json.JSONObject()
            .put("fontId", "epub-default")
            .put("usePublisherStyles", true)
            .put("textShadow", true)
            .put("prefsStyleEpoch", 1)
        val upgradedEpoch1 = AppReaderPrefs.fromJson(legacyEpoch1Json)
        assertFalse(upgradedEpoch1.textShadow)
        assertTrue(upgradedEpoch1.fontSmoothing)
        assertTrue(upgradedEpoch1.followEpubCss)
        assertEquals(3, upgradedEpoch1.prefsStyleEpoch)

        // Epoch 3 explicit toggles (both true and false) stay preserved across roundtrip
        val explicitOn = AppReaderPrefs(textShadow = true, fontSmoothing = false, followEpubCss = false)
        val roundtripOn = AppReaderPrefs.fromJson(explicitOn.toJson())
        assertTrue(roundtripOn.textShadow)
        assertFalse(roundtripOn.fontSmoothing)
        assertFalse(roundtripOn.followEpubCss)

        val explicitOff = AppReaderPrefs(textShadow = false, fontSmoothing = true, followEpubCss = false)
        val roundtripOff = AppReaderPrefs.fromJson(explicitOff.toJson())
        assertFalse(roundtripOff.textShadow)
        assertTrue(roundtripOff.fontSmoothing)
    }

    @Test
    fun defaultTapZonesResolveColumnsCleanly() {
        assertEquals(TapZoneChoice.TOC, resolveEffectiveTapZoneChoice(TapZoneChoice.DEFAULT, 0))
        assertEquals(TapZoneChoice.BOOKMARKS, resolveEffectiveTapZoneChoice(TapZoneChoice.DEFAULT, 2))
        assertEquals(TapZoneChoice.PREV_PAGE, resolveEffectiveTapZoneChoice(TapZoneChoice.DEFAULT, 3))
        assertEquals(TapZoneChoice.TOGGLE_CHROME, resolveEffectiveTapZoneChoice(TapZoneChoice.DEFAULT, 4))
        assertEquals(TapZoneChoice.NEXT_PAGE, resolveEffectiveTapZoneChoice(TapZoneChoice.DEFAULT, 8))

        val grid = buildEngineTapZoneGrid(
            listOf(
                TapZoneChoice.DEFAULT, TapZoneChoice.DEFAULT, TapZoneChoice.DEFAULT,
                TapZoneChoice.DEFAULT, TapZoneChoice.DEFAULT, TapZoneChoice.DEFAULT,
                TapZoneChoice.BOOKMARKS, TapZoneChoice.DEFAULT, TapZoneChoice.NONE
            )
        )
        assertEquals(NineZoneAction.TOC, grid.actionAt(0, 0))
        assertEquals(NineZoneAction.BOOKMARK, grid.actionAt(2, 0))
        assertEquals(NineZoneAction.PREV_PAGE, grid.actionAt(0, 1))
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
        assertEquals(2, dec.distinctBooksCount)
        val day3 = dec.cells.firstOrNull { it.dateKey == "2026-12-03" }
        assertNotNull(day3)
        assertEquals(900L, day3!!.seconds)
        assertEquals(2, day3.booksCount)
        assertEquals("b1", day3.topBook?.id)
        assertEquals(listOf("b1", "b2"), day3.bookEntries.map { it.book.id })
        assertEquals(600L, day3.bookEntries[0].seconds)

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
        assertEquals(0.909f, computeOverallPercentExact(0, 10, 0, 11), 0.01f)
        assertEquals(57.25f, computeOverallPercentExact(240, 420, 4, 11), 0.02f)
        assertEquals("1h 5m", formatDurationShort(3900L))
        assertEquals("<1m", formatDurationShort(15L))
    }

    @Test
    fun v16DefaultsTransitionsAndHelpersMatchParity() {
        val defaults = AppReaderPrefs()
        assertEquals(PaginationMode.VERTICAL_SCROLL, defaults.paginationMode)
        assertEquals(PageTransitionMode.CURL, defaults.transitionMode)
        assertEquals(320, defaults.animationSpeedMs)
        assertEquals(0.40f, defaults.backgroundTextureOpacity, 0.001f)
        assertEquals("ink-amber-dark", defaults.uiTheme.presetId)
        assertFalse(defaults.uiTheme.useDynamicColor)
        assertEquals(-1f, defaults.brightnessFraction, 0.001f)
        assertEquals("epub-default", defaults.fontId)
        assertEquals(18, defaults.fontSizePx)
        assertFalse(defaults.textShadow)
        assertTrue(defaults.fontSmoothing)
        assertTrue(defaults.followEpubCss)
        assertEquals(3, defaults.prefsStyleEpoch)

        // Expanded transition animation duration (150..1200ms) persists cleanly
        val slowPrefs = AppReaderPrefs.fromJson(AppReaderPrefs(animationSpeedMs = 1100).toJson())
        assertEquals(1100, slowPrefs.animationSpeedMs)
        assertEquals(1100, slowPrefs.toEngineSettings().animationSpeedMs)

        // Legacy and wire transition parsing
        assertEquals(PageTransitionMode.CURL, PageTransitionMode.fromRaw("curl"))
        assertEquals(PageTransitionMode.COVER, PageTransitionMode.fromRaw("COVER"))
        assertEquals(PageTransitionMode.SHIFT, PageTransitionMode.fromRaw("shift"))
        assertEquals(PageTransitionMode.FADE, PageTransitionMode.fromRaw("fade"))
        assertEquals(PageTransitionMode.SLIDE, PageTransitionMode.fromRaw("slide"))
        assertEquals(PageTransitionMode.INSTANT, PageTransitionMode.fromRaw("none"))
        assertEquals(PageTransitionMode.INSTANT, PageTransitionMode.fromRaw("instant"))

        // Font scale 5% snapping
        assertEquals(1.0f, snapScale5Pct(1.01f), 0.001f)
        assertEquals(1.25f, snapScale5Pct(1.24f), 0.001f)

        // Book-level [X/Total] page calculation
        val (curBookPage, totalBookPages) = computeBookLevelPages(
            chapterIndex = 2,
            chapterCount = 5,
            currentPage = 3,
            totalPagesInChapter = 10
        )
        assertEquals(24, curBookPage)
        assertEquals(50, totalBookPages)

        // HSV <-> Hex roundtrip
        val hex = hsvToHex(205f, 0.78f, 0.92f)
        val (h, s, v) = hexToHsv(hex)
        assertEquals(205f, h, 3f)
        assertEquals(0.78f, s, 0.03f)
        assertEquals(0.92f, v, 0.03f)

        // Font binary signature validation & MIME detection
        assertTrue(isValidFontBinary(byteArrayOf(0x00, 0x01, 0x00, 0x00, 0, 0, 0, 0, 0, 0, 0, 0)))
        assertTrue(isValidFontBinary("wOF2\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray(Charsets.US_ASCII)))
        assertFalse(isValidFontBinary("<html>not-font".toByteArray(Charsets.US_ASCII)))
        assertEquals(
            "font/woff2",
            inferFontMimeType("MyFont.bin", "wOF2\u0000\u0000\u0000\u0000".toByteArray(Charsets.US_ASCII))
        )
        assertEquals("font/otf", inferFontMimeType("MyFont.otf", ByteArray(4)))
    }

    @Test
    fun libraryRepositoryPersistsAnnotationsGlossaryCustomThemesAndFullBackup() {
        val tempDir = Files.createTempDirectory("bf-full-backup-test").toFile()
        try {
            val epubFile = File(tempDir, "story.epub").apply { writeText("dummy") }
            val repo = LibraryRepository(tempDir)
            val book = LocalBookRecord(
                id = "b1",
                title = "Full Feature Novel",
                author = "Author",
                filePath = epubFile.absolutePath,
                chapterCount = 4
            )
            val ann = AnnotationRecord(
                id = "ann-1",
                bookId = "b1",
                chapterIndex = 1,
                chapterTitle = "Ch 2",
                pageIndex = 2,
                quoteExact = "Memorable quote",
                colorHex = "#38BDF8",
                style = HighlightStyle.WAVY,
                note = "My margin note",
                createdAtMs = 999L
            )
            val rule = GlossaryRuleRecord(
                id = "gl-1",
                bookId = null,
                originalTerm = "OldName",
                replacementTerm = "NewName",
                caseSensitive = true,
                enabled = true
            )
            val prefs = AppReaderPrefs(
                paginationMode = PaginationMode.VERTICAL_SCROLL,
                transitionMode = PageTransitionMode.COVER,
                animationSpeedMs = 280,
                backgroundTexture = BackgroundTexturePreset.LINEN,
                preferredLookupApp = PreferredLookupApp.GOLDEN_DICT,
                customThemes = listOf(
                    CustomThemePreset("ct-1", "Midnight Mint", "#0B1210", "#D6F5E8", "#34D399", "#6EE7B7")
                ),
                statusBar = StatusBarConfig(showTotalPages = true)
            )

            repo.saveBooks(listOf(book))
            repo.saveAnnotations(listOf(ann))
            repo.saveGlossary(listOf(rule))
            repo.savePrefs(prefs)

            val fullJson = repo.exportBackupJson(
                books = listOf(book),
                bookmarks = emptyList(),
                prefs = prefs,
                annotations = listOf(ann),
                glossary = listOf(rule)
            )

            val imported = repo.importFullBackupJson(
                jsonText = fullJson,
                currentBooks = listOf(book),
                currentBookmarks = emptyList(),
                currentAnnotations = emptyList(),
                currentGlossary = emptyList()
            )
            assertEquals(1, imported.annotations.size)
            assertEquals(HighlightStyle.WAVY, imported.annotations[0].style)
            assertEquals("My margin note", imported.annotations[0].note)
            assertEquals(1, imported.glossary.size)
            assertEquals("NewName", imported.glossary[0].replacementTerm)
            assertEquals(PageTransitionMode.COVER, imported.prefs?.transitionMode)
            assertEquals(BackgroundTexturePreset.LINEN, imported.prefs?.backgroundTexture)
            assertEquals(PreferredLookupApp.GOLDEN_DICT, imported.prefs?.preferredLookupApp)
            assertEquals(1, imported.prefs?.customThemes?.size)
            assertTrue(imported.prefs?.statusBar?.showTotalPages == true)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun resolveStartupBookTargetFollowsV16AutoResumeAndCrashGuards() {
        val books = listOf(
            LocalBookRecord(
                id = "unread",
                title = "Unread",
                author = "A",
                filePath = "/tmp/unread.epub",
                addedAtMs = 5000L,
                lastReadAtMs = 0L
            ),
            LocalBookRecord(
                id = "older",
                title = "Older Read",
                author = "A",
                filePath = "/tmp/older.epub",
                addedAtMs = 1000L,
                lastReadAtMs = 2000L
            ),
            LocalBookRecord(
                id = "latest",
                title = "Latest Read",
                author = "A",
                filePath = "/tmp/latest.epub",
                addedAtMs = 1500L,
                lastReadAtMs = 9000L
            )
        )

        // Default startup picks latest read book
        assertEquals(
            "latest",
            app.bookflow.reader.data.resolveStartupBookTarget(books)?.id
        )

        // Explicit launch target overrides recency when readable
        assertEquals(
            "unread",
            app.bookflow.reader.data.resolveStartupBookTarget(books, explicitBookId = "unread")?.id
        )

        // openLibraryOnly skips auto-resume
        assertEquals(
            null,
            app.bookflow.reader.data.resolveStartupBookTarget(books, openLibraryOnly = true)
        )

        // Crash guard skips problematic book and falls back to previous readable book
        assertEquals(
            "older",
            app.bookflow.reader.data.resolveStartupBookTarget(books, skipBookId = "latest")?.id
        )

        // Missing/unreadable file falls back gracefully to readable or null (Bookshelf)
        assertEquals(
            "older",
            app.bookflow.reader.data.resolveStartupBookTarget(
                books,
                isBookReadable = { it.id != "latest" }
            )?.id
        )
        assertEquals(
            null,
            app.bookflow.reader.data.resolveStartupBookTarget(
                books,
                isBookReadable = { false }
            )
        )
    }

    @Test
    fun perScreenTapZonesIsolatePagedAndVerticalModesAndPreserveLegacyGlobal() {
        val legacyGlobal = listOf(
            TapZoneChoice.PREV_CHAPTER, TapZoneChoice.TOGGLE_CHROME, TapZoneChoice.NEXT_CHAPTER,
            TapZoneChoice.PREV_PAGE, TapZoneChoice.TOGGLE_CHROME, TapZoneChoice.NEXT_PAGE,
            TapZoneChoice.BOOKMARKS, TapZoneChoice.OPTIONS, TapZoneChoice.NONE
        )
        // Legacy mode (Same as Global): both modes share global
        val globalPrefs = AppReaderPrefs(tapZones = legacyGlobal, tapZoneCustomPerMode = false)
        assertEquals(TapZoneChoice.PREV_CHAPTER, globalPrefs.tapZonesForMode(PaginationMode.PROTO_A_NATIVE_SCROLL)[0])
        assertEquals(TapZoneChoice.PREV_CHAPTER, globalPrefs.tapZonesForMode(PaginationMode.VERTICAL_SCROLL)[0])

        // Enabling Per-Screen Custom seeds both modes from global without losing user config
        var customPrefs = globalPrefs.withTapZoneCustomPerMode(true)
        assertTrue(customPrefs.tapZoneCustomPerMode)
        assertEquals(TapZoneChoice.PREV_CHAPTER, customPrefs.tapZonesForScreen(app.bookflow.reader.data.TapZoneScreenKey.PAGED)[0])
        assertEquals(TapZoneChoice.PREV_CHAPTER, customPrefs.tapZonesForScreen(app.bookflow.reader.data.TapZoneScreenKey.VERTICAL)[0])

        // Editing Paged MUST NOT modify Vertical
        val pagedCustom = legacyGlobal.toMutableList().apply { set(4, TapZoneChoice.TOC) }
        customPrefs = customPrefs.withTapZonesForScreen(app.bookflow.reader.data.TapZoneScreenKey.PAGED, pagedCustom)
        assertEquals(TapZoneChoice.TOC, customPrefs.tapZonesForMode(PaginationMode.PROTO_A_NATIVE_SCROLL)[4])
        assertEquals(TapZoneChoice.TOGGLE_CHROME, customPrefs.tapZonesForMode(PaginationMode.VERTICAL_SCROLL)[4])

        // Switching to Vertical edits must keep Paged untouched
        val verticalCustom = legacyGlobal.toMutableList().apply { set(0, TapZoneChoice.PREV_PAGE); set(2, TapZoneChoice.NEXT_PAGE) }
        customPrefs = customPrefs.withTapZonesForScreen(app.bookflow.reader.data.TapZoneScreenKey.VERTICAL, verticalCustom)
        assertEquals(TapZoneChoice.TOC, customPrefs.tapZonesForMode(PaginationMode.PROTO_A_JS_SCROLL)[4])
        assertEquals(TapZoneChoice.PREV_CHAPTER, customPrefs.tapZonesForMode(PaginationMode.PROTO_A_JS_SCROLL)[0])
        assertEquals(TapZoneChoice.PREV_PAGE, customPrefs.tapZonesForMode(PaginationMode.VERTICAL_SCROLL)[0])

        // JSON persistence roundtrip
        val decoded = AppReaderPrefs.fromJson(customPrefs.toJson())
        assertTrue(decoded.tapZoneCustomPerMode)
        assertEquals(TapZoneChoice.TOC, decoded.tapZonesForMode(PaginationMode.PROTO_A_NATIVE_SCROLL)[4])
        assertEquals(TapZoneChoice.PREV_PAGE, decoded.tapZonesForMode(PaginationMode.VERTICAL_SCROLL)[0])

        // Retired PROTO_B_CONTROLLED_LAYOUT silently migrates to PROTO_A_NATIVE_SCROLL
        val retiredPrefs = AppReaderPrefs.fromJson(
            org.json.JSONObject().put("paginationMode", "PROTO_B_CONTROLLED_LAYOUT")
        )
        assertEquals(PaginationMode.PROTO_A_NATIVE_SCROLL, retiredPrefs.paginationMode)
        assertEquals(
            PaginationMode.PROTO_A_NATIVE_SCROLL,
            PaginationMode.fromWireName("PROTO_B_CONTROLLED_LAYOUT")
        )
        assertEquals(PaginationMode.VERTICAL_SCROLL, PaginationMode.fromWireName("UNKNOWN_FUTURE_MODE"))

        // Lossless engine grid preserves chapter/TOC/options actions
        val engineGrid = buildEngineTapZoneGrid(decoded.tapZonesForMode(PaginationMode.PROTO_A_NATIVE_SCROLL))
        assertEquals(NineZoneAction.PREV_CHAPTER, engineGrid.actionAt(0, 0))
        assertEquals(NineZoneAction.TOC, engineGrid.actionAt(1, 1))
        assertEquals(NineZoneAction.OPTIONS, engineGrid.actionAt(1, 2))
    }

    @Test
    fun glossaryWholeWordAndShelfMetadataPersistCleanly() {
        val legacyRuleJson = org.json.JSONObject()
            .put("id", "g1")
            .put("bookId", "__global__")
            .put("originalTerm", "hero")
            .put("replacementTerm", "protagonist")
            .put("wholeWord", false)
            .put("caseSensitive", true)
        val parsedRule = GlossaryRuleRecord.fromJson(legacyRuleJson)
        assertEquals(null, parsedRule.bookId)
        assertFalse(parsedRule.wholeWord)
        assertTrue(parsedRule.caseSensitive)

        val book = LocalBookRecord(
            id = "b-meta",
            title = "Chronicles",
            author = "Writer",
            filePath = "/tmp/c.epub",
            category = "Fantasy",
            series = "Chronicle Cycle #1",
            tags = listOf("epic", "magic")
        )
        val decodedBook = LocalBookRecord.fromJson(book.toJson())
        assertEquals("Fantasy", decodedBook.category)
        assertEquals("Chronicle Cycle #1", decodedBook.series)
        assertEquals(listOf("epic", "magic"), decodedBook.tags)

        val shelfPrefs = AppReaderPrefs.fromJson(
            AppReaderPrefs(
                shelfFilter = app.bookflow.reader.data.ShelfFilter.FAVORITES,
                shelfSort = app.bookflow.reader.data.ShelfSortOrder.SERIES,
                shelfGroupBySeries = true,
                shelfIsGridView = false
            ).toJson()
        )
        assertEquals(app.bookflow.reader.data.ShelfFilter.FAVORITES, shelfPrefs.shelfFilter)
        assertEquals(app.bookflow.reader.data.ShelfSortOrder.SERIES, shelfPrefs.shelfSort)
        assertEquals(true, shelfPrefs.shelfGroupBySeries)
        assertFalse(shelfPrefs.shelfIsGridView)
        assertEquals(
            app.bookflow.reader.data.ShelfSortOrder.RECENT,
            app.bookflow.reader.data.ShelfSortOrder.fromWire("unknown-sort")
        )
    }

    @Test
    fun hasWebViewStyleChangeFromIgnoresUiOnlyPrefsAndDetectsStyleProps() {
        val base = AppReaderPrefs()
        val uiOnlyChanged = base.copy(
            bluelightFilter = 35,
            screenDimmer = 20,
            readingRuler = true,
            readingRulerStyle = ReadingRulerStyle.UNDERLINE,
            readingRulerHeightPx = 90,
            readingRulerOpacity = 0.55f,
            transitionMode = PageTransitionMode.COVER,
            animationSpeedMs = 450,
            hideNotificationPanel = false,
            backgroundTextureOpacity = 0.42f,
            backgroundTextureBlurDp = 8,
            statusBar = base.statusBar.copy(showBatteryTime = false, visible = false),
            tapZoneCustomPerMode = true,
            autoScrollSpeed = 5,
            developerBenchmarkMode = true,
            uiTheme = base.uiTheme.copy(style = UiStyleMode.CRISP)
        )
        assertFalse(uiOnlyChanged.hasWebViewStyleChangeFrom(base))
        assertEquals(UiStyleMode.MATERIAL_YOU, UiStyleMode.fromWire("glass"))
        assertEquals(UiStyleMode.AMOLED_FLOAT, UiStyleMode.fromWire(UiStyleMode.AMOLED_FLOAT.wireId))
        assertEquals(UiStyleMode.MATERIAL_YOU, UiStyleMode.fromWire("unknown-style"))

        val webViewDiffCases = listOf(
            base.copy(fontId = "literata"),
            base.copy(fontSizePx = base.fontSizePx + 2),
            base.copy(fontScale = 1.2f),
            base.copy(fontWeight = 700),
            base.copy(fontItalic = true),
            base.copy(fontUnderline = true),
            base.copy(textShadow = !base.textShadow),
            base.copy(fontSmoothing = !base.fontSmoothing),
            base.copy(lineHeight = 2.0f),
            base.copy(paragraphSpacingEm = 1.5f),
            base.copy(letterSpacingEm = 0.1f),
            base.copy(condensePercent = 90),
            base.copy(panelScalePercent = 85),
            base.copy(textAlign = "justify"),
            base.copy(hyphenation = !base.hyphenation),
            base.copy(usePublisherStyles = !base.usePublisherStyles),
            base.copy(followEpubCss = !base.followEpubCss),
            base.copy(overridePublisherColors = !base.overridePublisherColors),
            base.copy(marginLeftPx = base.marginLeftPx + 4),
            base.copy(indentFirstLineEm = 1f),
            base.copy(trimBlankLines = !base.trimBlankLines),
            base.copy(twoColumnOnWide = !base.twoColumnOnWide),
            base.copy(paginationMode = PaginationMode.PROTO_A_NATIVE_SCROLL),
            base.copy(themePresetId = "warm-sepia"),
            base.copy(backgroundTexture = BackgroundTexturePreset.LINEN)
        )
        webViewDiffCases.forEach { mutated ->
            assertTrue("Expected WebView style diff for $mutated", mutated.hasWebViewStyleChangeFrom(base))
        }
        val condensedDecoded = AppReaderPrefs.fromJson(
            org.json.JSONObject().put("condensePercent", 88)
        )
        assertEquals(90, condensedDecoded.condensePercent)
        assertEquals(75, app.bookflow.core.model.normalizeCondensePercent(40))
        assertEquals(125, app.bookflow.core.model.normalizeCondensePercent(160))
        val panelDecoded = AppReaderPrefs.fromJson(
            org.json.JSONObject().put("panelScalePercent", 83)
        )
        assertEquals(85, panelDecoded.panelScalePercent)
        assertEquals(60, app.bookflow.core.model.normalizePanelScalePercent(30))
        assertEquals(140, app.bookflow.core.model.normalizePanelScalePercent(190))
    }

    @Test
    fun libraryRepositoryConcurrentAtomicWritesAndRedundantSkipStressTest() {
        val tempDir = Files.createTempDirectory("bf-repo-stress").toFile()
        try {
            val repo = LibraryRepository(tempDir)
            val epubFile = File(tempDir, "book.epub").apply { writeText("dummy") }
            val initialBook = LocalBookRecord(
                id = "b-stress",
                title = "Stress Book",
                author = "Tester",
                filePath = epubFile.absolutePath,
                chapterCount = 120
            )
            val errors = java.util.concurrent.CopyOnWriteArrayList<Throwable>()
            val threads = (0 until 8).map { tid ->
                Thread {
                    try {
                        for (iter in 0 until 25) {
                            repo.saveBooks(listOf(initialBook.copy(lastChapterIndex = iter, overallPercent = (iter * 4) % 100)))
                            repo.savePrefs(AppReaderPrefs(fontSizePx = 14 + ((tid + iter) % 10)))
                            val booksLoaded = repo.loadBooks()
                            if (booksLoaded.isEmpty()) {
                                errors.add(IllegalStateException("Expected persisted book record"))
                            }
                            repo.loadPrefs()
                        }
                    } catch (t: Throwable) {
                        errors.add(t)
                    }
                }
            }
            threads.forEach { it.start() }
            threads.forEach { it.join(10_000) }
            assertTrue("Unexpected concurrency errors: $errors", errors.isEmpty())

            // Verify redundant identical save skips disk rewrite, while external rewrite + load restores state
            val stablePrefs = AppReaderPrefs(fontSizePx = 21, themePresetId = "warm-sepia")
            repo.savePrefs(stablePrefs)
            val prefsFile = File(tempDir, "reader_prefs_v2.json")
            assertTrue(prefsFile.isFile)
            val snapshotJson = prefsFile.readText()
            // Overwrite externally with different value; duplicate in-memory save is intentionally skipped,
            // then loadPrefs() invalidates memoized hash and re-enables write.
            prefsFile.writeText(AppReaderPrefs(fontSizePx = 15).toJson().toString())
            assertEquals(15, repo.loadPrefs().fontSizePx)
            repo.savePrefs(stablePrefs)
            assertEquals(21, repo.loadPrefs().fontSizePx)
            assertTrue(snapshotJson.contains("warm-sepia"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun benchmarkTransitionReportingBehavesAccurately() {
        val verticalSettings = AppReaderPrefs(
            paginationMode = PaginationMode.VERTICAL_SCROLL,
            transitionMode = PageTransitionMode.CURL
        ).toEngineSettings()
        assertEquals("VERTICAL_SCROLL", resolveEffectiveBenchmarkTransitionMode(verticalSettings))

        val slideSettings = AppReaderPrefs(
            paginationMode = PaginationMode.PROTO_A_NATIVE_SCROLL,
            transitionMode = PageTransitionMode.SLIDE
        ).toEngineSettings()
        assertEquals("SLIDE", resolveEffectiveBenchmarkTransitionMode(slideSettings))
    }

    @Test
    fun paragraphEditRecordsPersistAcrossRepositoryAndEnginePayload() {
        val tempDir = Files.createTempDirectory("bf-para-repo-test").toFile()
        try {
            val epubFile = File(tempDir, "story.epub").apply { writeText("dummy") }
            val repo = LibraryRepository(tempDir)
            val book = LocalBookRecord(
                id = "b-para",
                title = "Novel",
                author = "Author",
                filePath = epubFile.absolutePath,
                chapterCount = 5
            )
            val paraEdit = ParagraphEditRecord(
                id = "pe-1",
                bookId = "b-para",
                chapterIndex = 2,
                chapterHref = "OEBPS/Text/ch3.xhtml",
                chapterTitle = "Chapter 3",
                elementPath = "p[4]",
                originalText = "Awkward raw line.",
                editedText = "Polished line one.\nPolished line two.",
                enabled = true,
                updatedAtMs = 4200L
            )
            repo.saveBooks(listOf(book))
            repo.saveParagraphEdits(listOf(paraEdit))

            val loaded = repo.loadParagraphEdits()
            assertEquals(1, loaded.size)
            assertEquals("OEBPS/Text/ch3.xhtml", loaded[0].chapterHref)
            assertEquals("Polished line one.\nPolished line two.", loaded[0].editedText)

            val runtimeObj = loaded[0].toRuntimeJson()
            assertEquals("p[4]", runtimeObj.getString("elementPath"))
            assertEquals("Awkward raw line.", runtimeObj.getString("originalText"))

            val settings = AppReaderPrefs().toEngineSettings(
                paragraphEditsJson = org.json.JSONArray(listOf(runtimeObj)).toString()
            )
            assertTrue(settings.paragraphEditsJson.contains("Polished line one."))

            val backupJson = repo.exportBackupJson(
                books = listOf(book),
                bookmarks = emptyList(),
                prefs = AppReaderPrefs(),
                paragraphEdits = loaded
            )
            val imported = repo.importFullBackupJson(
                jsonText = backupJson,
                currentBooks = listOf(book),
                currentBookmarks = emptyList(),
                currentAnnotations = emptyList(),
                currentGlossary = emptyList(),
                currentParagraphEdits = emptyList()
            )
            assertEquals(1, imported.paragraphEdits.size)
            assertEquals("Polished line one.\nPolished line two.", imported.paragraphEdits[0].editedText)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun customFontFaceMetadataAndBlockDisplayCssInspectWeightsCleanly() {
        // Minimal SFNT TTF with OS/2 weight=700, fsSelection italic bit=1
        fun buildMinimalSfnt(includeFvar: Boolean, weightClass: Int, fsSelection: Int): ByteArray {
            val tableCount = if (includeFvar) 2 else 1
            val headerSize = 12 + tableCount * 16
            val os2Offset = headerSize
            val bytes = ByteArray(headerSize + 64 + (if (includeFvar) 16 else 0))
            // SFNT version 0x00010000
            bytes[1] = 0x01
            bytes[4] = ((tableCount shr 8) and 0xFF).toByte()
            bytes[5] = (tableCount and 0xFF).toByte()

            // Entry 0: OS/2
            "OS/2".toByteArray(Charsets.US_ASCII).copyInto(bytes, 12)
            bytes[12 + 8] = ((os2Offset shr 24) and 0xFF).toByte()
            bytes[12 + 9] = ((os2Offset shr 16) and 0xFF).toByte()
            bytes[12 + 10] = ((os2Offset shr 8) and 0xFF).toByte()
            bytes[12 + 11] = (os2Offset and 0xFF).toByte()
            bytes[os2Offset + 4] = ((weightClass shr 8) and 0xFF).toByte()
            bytes[os2Offset + 5] = (weightClass and 0xFF).toByte()
            bytes[os2Offset + 62] = ((fsSelection shr 8) and 0xFF).toByte()
            bytes[os2Offset + 63] = (fsSelection and 0xFF).toByte()

            if (includeFvar) {
                val fvarOffset = headerSize + 64
                "fvar".toByteArray(Charsets.US_ASCII).copyInto(bytes, 28)
                bytes[28 + 8] = ((fvarOffset shr 24) and 0xFF).toByte()
                bytes[28 + 9] = ((fvarOffset shr 16) and 0xFF).toByte()
                bytes[28 + 10] = ((fvarOffset shr 8) and 0xFF).toByte()
                bytes[28 + 11] = (fvarOffset and 0xFF).toByte()
            }
            return bytes
        }

        val staticBoldItalic = inspectCustomFontFaceMetadata(
            "MyCustom.ttf",
            buildMinimalSfnt(includeFvar = false, weightClass = 700, fsSelection = 0x0001)
        )
        assertEquals("700", staticBoldItalic.fontWeightCss)
        assertEquals("italic", staticBoldItalic.fontStyleCss)

        val variableNormal = inspectCustomFontFaceMetadata(
            "MyVar.ttf",
            buildMinimalSfnt(includeFvar = true, weightClass = 400, fsSelection = 0x0040)
        )
        assertEquals("100 900", variableNormal.fontWeightCss)
        assertEquals("normal", variableNormal.fontStyleCss)

        val woff2Static = inspectCustomFontFaceMetadata(
            "BookSerif-MediumItalic.woff2",
            "wOF2\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray(Charsets.US_ASCII)
        )
        assertEquals("500", woff2Static.fontWeightCss)
        assertEquals("italic", woff2Static.fontStyleCss)

        val extraBoldItalic = inspectCustomFontFaceMetadata(
            "OpenSans-ExtraBoldItalic.woff2",
            "wOF2\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray(Charsets.US_ASCII)
        )
        assertEquals("800", extraBoldItalic.fontWeightCss)
        assertEquals("italic", extraBoldItalic.fontStyleCss)

        val variableNamed = inspectCustomFontFaceMetadata(
            "Literata-VariableFont_opsz,wght.woff2",
            "wOF2\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray(Charsets.US_ASCII)
        )
        assertEquals("100 900", variableNamed.fontWeightCss)
        assertEquals("normal", variableNamed.fontStyleCss)

        val neutralName = inspectCustomFontFaceMetadata(
            "Capital-Regular.woff2",
            "wOF2\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray(Charsets.US_ASCII)
        )
        assertEquals("400", neutralName.fontWeightCss)
        assertEquals("normal", neutralName.fontStyleCss)

        val tempDir = Files.createTempDirectory("bf-custom-font-css").toFile()
        try {
            val fontFile = File(tempDir, "static-regular.ttf").apply {
                writeBytes(buildMinimalSfnt(includeFvar = false, weightClass = 400, fsSelection = 0x0040))
            }
            val css = buildCustomFontsCss(
                listOf(
                    CustomFontRecord(
                        id = "cf-static",
                        name = "CrispSerif",
                        fileName = "static-regular.ttf",
                        localPath = fontFile.absolutePath,
                        mimeType = "font/ttf"
                    )
                )
            )
            assertTrue(css.contains("font-weight:400;"))
            assertTrue(css.contains("font-style:normal;"))
            assertTrue(css.contains("font-display:block;"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun anchoredFootnoteBubblePlacementAlignsPointerAboveBelowAndNearLeftEdge() {
        // Reference link on far-left edge in lower-middle of screen -> bubble above, pointer near left
        val aboveLeft = computeAnchoredBubblePlacement(
            anchorLeftRatio = 0.04f,
            anchorTopRatio = 0.56f,
            anchorRightRatio = 0.07f,
            anchorBottomRatio = 0.58f,
            containerWidthPx = 1080f,
            containerHeightPx = 1920f,
            bubbleWidthPx = 1000f,
            bubbleHeightPx = 420f,
            edgePadPx = 24f,
            anchorGapPx = 10f,
            cornerRadiusPx = 20f,
            arrowHalfWidthPx = 18f
        )
        assertTrue(aboveLeft.showArrow)
        assertTrue(aboveLeft.arrowAtBottom)
        assertEquals(24, aboveLeft.offsetX)
        assertTrue(aboveLeft.offsetY + 420 <= (0.56f * 1920f).toInt())
        assertTrue(aboveLeft.arrowCenterXInBubblePx in 38f..90f)

        // Reference link near top of viewport -> flips below link with arrow on top edge
        val belowTop = computeAnchoredBubblePlacement(
            anchorLeftRatio = 0.48f,
            anchorTopRatio = 0.05f,
            anchorRightRatio = 0.52f,
            anchorBottomRatio = 0.07f,
            containerWidthPx = 1080f,
            containerHeightPx = 1920f,
            bubbleWidthPx = 1000f,
            bubbleHeightPx = 420f,
            edgePadPx = 24f,
            anchorGapPx = 10f,
            cornerRadiusPx = 20f,
            arrowHalfWidthPx = 18f
        )
        assertTrue(belowTop.showArrow)
        assertFalse(belowTop.arrowAtBottom)
        assertTrue(belowTop.offsetY >= (0.07f * 1920f).toInt())
        assertTrue(belowTop.arrowCenterXInBubblePx in 460f..540f)

        // Missing bounds falls back cleanly without pointer arrow
        val fallback = computeAnchoredBubblePlacement(
            anchorLeftRatio = null,
            anchorTopRatio = null,
            anchorRightRatio = null,
            anchorBottomRatio = null,
            containerWidthPx = 1080f,
            containerHeightPx = 1920f,
            bubbleWidthPx = 1000f,
            bubbleHeightPx = 420f,
            edgePadPx = 24f,
            anchorGapPx = 10f,
            cornerRadiusPx = 20f,
            arrowHalfWidthPx = 18f
        )
        assertFalse(fallback.showArrow)
    }

    @Test
    fun bookFontRoleMappingsRoundTripByFileHashAndBuildRuntimeJson() {
        val hashA = "aabbccddeeff00112233445566778899aabbccddeeff00112233445566778899"
        val prefs = AppReaderPrefs()
            .withFontRoleMapping(hashA, FontRoleMappingRecord("jetbrains mono", FontRoleAction.REPLACE, "literata"))
            .withFontRoleMapping(hashA, FontRoleMappingRecord("patrick hand", FontRoleAction.BODY))

        assertTrue(prefs.hasWebViewStyleChangeFrom(AppReaderPrefs()))
        val restored = AppReaderPrefs.fromJson(prefs.toJson())
        assertEquals(2, restored.fontRoleMappingsForBook(hashA.uppercase()).size)

        // Setting back to KEEP removes the override entry cleanly
        val clearedMono = restored.withFontRoleMapping(hashA, FontRoleMappingRecord("jetbrains mono", FontRoleAction.KEEP))
        assertEquals(1, clearedMono.fontRoleMappingsForBook(hashA).size)

        val inv = EpubBookFontInventory(
            roles = listOf(
                EpubFontRole("open sans", "Open Sans", "'Open Sans', sans-serif", listOf("body"), "Body text", "Body", isBodyRole = true),
                EpubFontRole("jetbrains mono", "JetBrains Mono", "'JetBrains Mono', monospace", listOf(".mono"), "[SYS]", "Monospace"),
                EpubFontRole("patrick hand", "Patrick Hand", "'Patrick Hand', cursive", listOf(".scrawl"), "Note", "Handwritten"),
                EpubFontRole("lotm ornament", "LOTM Ornament", "'LOTM Ornament', serif", listOf(".ornament"), "—◇—", "Decorative", isDecorative = true)
            ),
            publisherFontFaceCss = "",
            bodyFamilyName = "Open Sans",
            bodyFontFamilyCss = "'Open Sans', sans-serif"
        )
        val mappingsWithDeco = restored.fontRoleMappingsForBook(hashA) +
            FontRoleMappingRecord("lotm ornament", FontRoleAction.BODY)
        val json = buildFontRoleOverridesJson(
            inventory = inv,
            mappings = mappingsWithDeco,
            customFonts = emptyList(),
            fontManifest = BundledFontCatalog.bundledFamilies
        )
        assertTrue(json.contains("\"mode\":\"replace\""))
        assertTrue(json.contains("\"mode\":\"body\""))
        assertTrue(json.contains("Literata"))
        assertTrue(json.contains("\"mode\":\"keep\""))
        val arr = org.json.JSONArray(json)
        val decoObj = (0 until arr.length()).map { arr.getJSONObject(it) }.first { it.getString("familyKey") == "lotm ornament" }
        assertEquals("keep", decoObj.getString("mode"))
        assertTrue(decoObj.getBoolean("isDecorative"))
    }

    @Test
    fun previewHtmlUsesExternalSheetsEscapesTextAndSwapsFontDisplay() {
        val payload = app.bookflow.reader.style.ReaderStyleEngine.buildApplyStylePayload(
            settings = AppReaderPrefs(
                fontId = "literata",
                fontSizePx = 18,
                customFonts = emptyList()
            ).toEngineSettings(
                customFontsCss = "@font-face{font-family:'CustomTest';src:url('data:font/ttf;base64,AAAA');font-display:block;}"
            ),
            styleVersion = 0
        )
        val html = app.bookflow.reader.webview.FontPreviewWebViewFactory.buildPreviewHtml(
            stylePayload = payload,
            samples = listOf(
                app.bookflow.reader.webview.FontPreviewSample("<b>Chapter 1</b> & \"Crimson\"")
            ),
            publisherFontFaceCss = "@font-face{font-family:'Fog';src:url('/book-font/OEBPS/Fonts/fog.ttf');font-display:block;}",
            useExternalFontSheets = true
        )
        assertTrue(html.contains("&lt;b&gt;Chapter 1&lt;/b&gt; &amp; &quot;Crimson&quot;"))
        assertFalse(html.contains("<b>Chapter 1</b>"))
        assertTrue(html.contains(app.bookflow.reader.webview.FontPreviewWebViewFactory.BUNDLED_FONTS_CSS_PATH))
        assertTrue(html.contains(app.bookflow.reader.webview.FontPreviewWebViewFactory.PUB_FONTS_CSS_PATH))
        assertTrue(html.contains(app.bookflow.reader.webview.FontPreviewWebViewFactory.CUSTOM_FONTS_CSS_PATH))
        assertFalse(html.contains("base64,AAAA"))
        assertFalse(html.contains("<img"))
        assertFalse(html.contains("<script"))
        assertFalse(html.contains("font-display: block"))

        val inlineHtml = app.bookflow.reader.webview.FontPreviewWebViewFactory.buildPreviewHtml(
            stylePayload = payload,
            samples = listOf(app.bookflow.reader.webview.FontPreviewSample("Sample")),
            publisherFontFaceCss = "@font-face{font-family:'Fog';src:url('/book-font/OEBPS/Fonts/fog.ttf');font-display:block;}",
            useExternalFontSheets = false
        )
        assertTrue(inlineHtml.contains("font-display: swap;"))
        assertFalse(inlineHtml.contains("font-display:block"))
    }

    @Test
    fun statusBarCentersDayTextureCapsAndVerticalAnchorPersists() {
        val leftCfg = StatusBarConfig.fromJson(org.json.JSONObject().put("align", "left").put("positionTop", true))
        val rightCfg = StatusBarConfig.fromJson(org.json.JSONObject().put("align", "right"))
        assertEquals("center", leftCfg.align)
        assertEquals("center", rightCfg.align)
        assertEquals(false, leftCfg.positionTop)

        val defaultDark = AppReaderPrefs(themePresetId = "starry-night", backgroundTexture = BackgroundTexturePreset.STARRY)
        val toggledDayDefault = defaultDark.toggleDayNight()
        assertEquals(0.10f, toggledDayDefault.backgroundTextureOpacity, 0.001f)

        val customHighDark = defaultDark.copy(backgroundTextureOpacity = 0.65f)
        assertEquals(0.20f, customHighDark.toggleDayNight().backgroundTextureOpacity, 0.001f)

        val customLowDark = defaultDark.copy(backgroundTextureOpacity = 0.15f)
        assertEquals(0.15f, customLowDark.toggleDayNight().backgroundTextureOpacity, 0.001f)

        val rec = LocalBookRecord(
            id = "b-anchor",
            title = "Anchor Book",
            author = "Tester",
            filePath = "/tmp/anchor.epub",
            lastChapterIndex = 4,
            lastPageIndex = 2,
            lastAnchorPath = "div[0]/p[14]",
            lastAnchorId = "para-14",
            lastChapterProgress = 0.4321
        )
        val decoded = LocalBookRecord.fromJson(rec.toJson())
        assertEquals("div[0]/p[14]", decoded.lastAnchorPath)
        assertEquals("para-14", decoded.lastAnchorId)
        assertEquals(0.4321, decoded.lastChapterProgress, 0.0001)
    }

    @Test
    fun shouldAcceptLocationPageHintGuardsStalePagedCallbacks() {
        // Vertical scroll always accepts location page hints
        assertTrue(
            shouldAcceptLocationPageHint(
                mode = PaginationMode.VERTICAL_SCROLL,
                hintPageIndex = 1,
                transitionActive = true,
                lastNativeTargetPage = 4,
                msSinceNativeTurn = 20L
            )
        )
        // Active animation blocks delayed scroll callbacks in paged modes
        assertFalse(
            shouldAcceptLocationPageHint(
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                hintPageIndex = 2,
                transitionActive = true,
                lastNativeTargetPage = 3,
                msSinceNativeTurn = 100L
            )
        )
        // Stale mismatched hint within 350ms guard window is rejected
        assertFalse(
            shouldAcceptLocationPageHint(
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                hintPageIndex = 2,
                transitionActive = false,
                lastNativeTargetPage = 3,
                msSinceNativeTurn = 120L
            )
        )
        // Matching target page hint is accepted immediately
        assertTrue(
            shouldAcceptLocationPageHint(
                mode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                hintPageIndex = 3,
                transitionActive = false,
                lastNativeTargetPage = 3,
                msSinceNativeTurn = 120L
            )
        )
        // After guard window expires, JS scroll hints sync normally
        assertTrue(
            shouldAcceptLocationPageHint(
                mode = PaginationMode.PROTO_A_JS_SCROLL,
                hintPageIndex = 4,
                transitionActive = false,
                lastNativeTargetPage = 3,
                msSinceNativeTurn = 400L
            )
        )
    }

    @Test
    fun benchmarkTurnDirectionSweepsDiversePagesAndClassifiesTimingKind() {
        // Multi-page chapter sweeps forward across distinct pages instead of bouncing 0 <-> 1
        var page = 0
        val visited = mutableSetOf(page)
        val totalPages = 12
        for (step in 0 until 10) {
            val forward = chooseBenchmarkTurnDirection(
                step = step,
                currentPage = page,
                totalPages = totalPages,
                isPaged = true
            )
            page = if (forward) (page + 1).coerceAtMost(totalPages - 1) else (page - 1).coerceAtLeast(0)
            visited.add(page)
        }
        assertTrue("Expected benchmark sweep to visit >= 5 distinct pages, visited=$visited", visited.size >= 5)

        // Boundary guards force valid inward turns
        assertTrue(chooseBenchmarkTurnDirection(step = 6, currentPage = 0, totalPages = 8, isPaged = true))
        assertFalse(chooseBenchmarkTurnDirection(step = 1, currentPage = 7, totalPages = 8, isPaged = true))
        assertTrue(chooseBenchmarkTurnDirection(step = 3, currentPage = 0, totalPages = 1, isPaged = true))

        // Vertical scroll uses repeating forward/backward cycle regardless of page index
        assertTrue(chooseBenchmarkTurnDirection(step = 0, currentPage = 0, totalPages = 1, isPaged = false))
        assertTrue(chooseBenchmarkTurnDirection(step = 4, currentPage = 0, totalPages = 1, isPaged = false))
        assertFalse(chooseBenchmarkTurnDirection(step = 5, currentPage = 0, totalPages = 1, isPaged = false))

        // Timing kind distinguishes dispatch-only modes from full animated transitions
        assertEquals(
            "dispatch_only",
            resolveBenchmarkTurnTimingKind(AppReaderPrefs(paginationMode = PaginationMode.VERTICAL_SCROLL).toEngineSettings())
        )
        assertEquals(
            "dispatch_only",
            resolveBenchmarkTurnTimingKind(
                AppReaderPrefs(
                    paginationMode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                    transitionMode = PageTransitionMode.INSTANT
                ).toEngineSettings()
            )
        )
        assertEquals(
            "full_animation",
            resolveBenchmarkTurnTimingKind(
                AppReaderPrefs(
                    paginationMode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                    transitionMode = PageTransitionMode.COVER
                ).toEngineSettings()
            )
        )
        assertEquals(
            "full_animation",
            resolveBenchmarkTurnTimingKind(
                AppReaderPrefs(
                    paginationMode = PaginationMode.PROTO_A_NATIVE_SCROLL,
                    transitionMode = PageTransitionMode.CURL
                ).toEngineSettings()
            )
        )
    }

    @Test
    fun uiPaletteContrastAndOpaqueBlendingPassAcrossAllPresetsAndAmoledFloat() {
        val warmPaperPrimary = app.bookflow.reader.data.parseHexColorInt("#854316")
        val amoledCard = 0xFF1D1D28.toInt()
        // Raw light espresso primary is unreadable on AMOLED dark card (< 2.5:1)
        assertTrue(
            app.bookflow.reader.ui.contrastRatioArgb(warmPaperPrimary, amoledCard) < 2.5
        )
        // Auto-lifted accent meets >= 6.5:1 contrast while staying strictly opaque (alpha=0xFF)
        val lifted = app.bookflow.reader.ui.ensureReadableAccentArgb(
            accentArgb = warmPaperPrimary,
            surfaceArgb = amoledCard,
            isLight = false
        )
        assertEquals(0xFF, (lifted ushr 24) and 0xFF)
        assertTrue(
            "Expected lifted Warm Paper accent >= 6.5:1 on AMOLED card",
            app.bookflow.reader.ui.contrastRatioArgb(lifted, amoledCard) >= 6.5
        )
        val onLifted = app.bookflow.reader.ui.ensureReadableOnPrimaryArgb(0xFFFFFFFF.toInt(), lifted)
        assertTrue(app.bookflow.reader.ui.contrastRatioArgb(onLifted, lifted) >= 5.0)

        // Opaque primarySoft composite never has translucency (alpha must always be 0xFF)
        val soft = app.bookflow.reader.ui.blendOpaqueArgb(amoledCard, lifted, 0.19f)
        assertEquals(0xFF, (soft ushr 24) and 0xFF)

        MATERIAL_UI_PRESETS.forEach { preset ->
            val card = app.bookflow.reader.data.parseHexColorInt(preset.colors.surfaceCard)
            val txt = app.bookflow.reader.data.parseHexColorInt(preset.colors.text)
            val muted = app.bookflow.reader.data.parseHexColorInt(preset.colors.textMuted)
            val accent = app.bookflow.reader.ui.ensureReadableAccentArgb(
                accentArgb = app.bookflow.reader.data.parseHexColorInt(preset.colors.primary),
                surfaceArgb = card,
                isLight = preset.isLight
            )
            val onAccent = app.bookflow.reader.ui.ensureReadableOnPrimaryArgb(
                candidateOnPrimaryArgb = app.bookflow.reader.data.parseHexColorInt(preset.colors.onPrimary),
                primaryArgb = accent
            )
            assertTrue("Text contrast low for ${preset.id}", app.bookflow.reader.ui.contrastRatioArgb(txt, card) >= 11.0)
            assertTrue("Muted contrast low for ${preset.id}", app.bookflow.reader.ui.contrastRatioArgb(muted, card) >= 6.5)
            assertTrue("Accent contrast low for ${preset.id}", app.bookflow.reader.ui.contrastRatioArgb(accent, card) >= 5.0)
            assertTrue("OnPrimary contrast low for ${preset.id}", app.bookflow.reader.ui.contrastRatioArgb(onAccent, accent) >= 5.0)
        }
    }
}
