package app.bookflow.core.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingNotesExporterTest {

    private val sampleAnnotations = listOf(
        ExportableAnnotation(
            chapterIndex = 2,
            chapterTitle = "Chapter 3: The Gate",
            pageIndex = 4,
            quoteExact = "First line.\nSecond line.",
            note = "Foreshadowing for finale",
            styleLabel = "Fill",
            colorHex = "#FACC15",
            createdAtMs = 200L
        ),
        ExportableAnnotation(
            chapterIndex = 0,
            chapterTitle = "Chapter 1: Ashes",
            pageIndex = 1,
            quoteExact = "He said <\"run\"> & fled.",
            note = "",
            styleLabel = "Underline",
            colorHex = "#60A5FA",
            createdAtMs = 100L
        )
    )

    private val sampleBookmarks = listOf(
        ExportableBookmark(
            chapterIndex = 1,
            chapterTitle = "Chapter 2: Harbor",
            pageIndex = 7,
            snippet = "Arrival at dusk",
            createdAtMs = 150L
        )
    )

    @Test
    fun markdownExportSortsByChapterAndPrefixesMultilineBlockquotes() {
        val md = ReadingNotesExporter.export(
            bookTitle = "Ashen Crown",
            bookAuthor = "A. Author",
            annotations = sampleAnnotations,
            bookmarks = sampleBookmarks,
            format = NotesExportFormat.MARKDOWN,
            exportedAtMs = 0L
        )

        val ch1Pos = md.indexOf("### Chapter 1: Ashes")
        val ch3Pos = md.indexOf("### Chapter 3: The Gate")
        assertTrue(ch1Pos in 0 until ch3Pos)
        assertTrue(md.contains("> First line.\n> Second line."))
        assertTrue(md.contains("**Note:** Foreshadowing for finale"))
        assertTrue(md.contains("- **Chapter 2: Harbor · Page 8** — Arrival at dusk"))
    }

    @Test
    fun plainTextExportIncludesGroupedChaptersAndBookmarks() {
        val txt = ReadingNotesExporter.export(
            bookTitle = "Ashen Crown",
            bookAuthor = "A. Author",
            annotations = sampleAnnotations,
            bookmarks = sampleBookmarks,
            format = NotesExportFormat.TEXT,
            exportedAtMs = 0L
        )

        assertTrue(txt.contains("[Chapter 1: Ashes]"))
        assertTrue(txt.contains("(Underline, Page 2)"))
        assertTrue(txt.contains("Note: Foreshadowing for finale"))
        assertTrue(txt.contains("- Chapter 2: Harbor (Page 8): Arrival at dusk"))
    }

    @Test
    fun htmlExportEscapesSpecialCharactersAndRejectsUnsafeColors() {
        val unsafe = listOf(
            sampleAnnotations[1].copy(
                colorHex = "red;background:url(evil)",
                note = "<script>alert(1)</script>"
            )
        )
        val html = ReadingNotesExporter.export(
            bookTitle = "A & B <Vol. 1>",
            bookAuthor = "Jane 'J' Doe",
            annotations = unsafe,
            bookmarks = emptyList(),
            format = NotesExportFormat.HTML,
            exportedAtMs = 0L
        )

        assertTrue(html.contains("A &amp; B &lt;Vol. 1&gt;"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertFalse(html.contains("<script>"))
        assertTrue(html.contains("border-left-color:#8b5cf6"))
        assertTrue(html.contains("&lt;&quot;run&quot;&gt; &amp; fled."))
    }

    @Test
    fun emptyExportOutputsClearPlaceholder() {
        val md = ReadingNotesExporter.export("Empty", "", emptyList(), emptyList(), NotesExportFormat.MARKDOWN)
        assertTrue(md.contains("No highlights, notes, or bookmarks exported."))
    }

    @Test
    fun matchesAnnotationFilterChecksQueryModeAndColor() {
        assertTrue(
            ReadingNotesExporter.matchesAnnotationFilter(
                quoteExact = "The storm approached quickly",
                note = "Great pacing",
                chapterTitle = "Ch 4",
                styleWireId = "fill",
                colorHex = "#FACC15",
                query = "pacing",
                mode = AnnotationFilterMode.WITH_NOTES,
                selectedColorHex = "#facc15"
            )
        )
        assertFalse(
            ReadingNotesExporter.matchesAnnotationFilter(
                quoteExact = "Quiet morning",
                note = "",
                chapterTitle = "Ch 5",
                styleWireId = "underline",
                colorHex = "#60A5FA",
                query = "",
                mode = AnnotationFilterMode.WITH_NOTES,
                selectedColorHex = null
            )
        )
        assertTrue(
            ReadingNotesExporter.matchesAnnotationFilter(
                quoteExact = "Quiet morning",
                note = "",
                chapterTitle = "Ch 5",
                styleWireId = "wavy",
                colorHex = "#60A5FA",
                query = "ch 5",
                mode = AnnotationFilterMode.WAVY,
                selectedColorHex = null
            )
        )
        assertFalse(
            ReadingNotesExporter.matchesAnnotationFilter(
                quoteExact = "Quiet morning",
                note = "",
                chapterTitle = "Ch 5",
                styleWireId = "fill",
                colorHex = "#60A5FA",
                query = "",
                mode = AnnotationFilterMode.STRIKE,
                selectedColorHex = null
            )
        )
    }

    @Test
    fun matchesTocQueryIsCaseInsensitiveAndBuildFileNameSanitizesUnsafeChars() {
        assertTrue(ReadingNotesExporter.matchesTocQuery("Chapter 12: Dawnbreaker", "dawn"))
        assertFalse(ReadingNotesExporter.matchesTocQuery("Chapter 12: Dawnbreaker", "dusk"))
        assertTrue(ReadingNotesExporter.matchesTocQuery("Any Title", "   "))

        val fileName = ReadingNotesExporter.buildExportFileName("My/Book: \"Vol 1\" 物語", NotesExportFormat.MARKDOWN)
        assertFalse(fileName.contains('/'))
        assertFalse(fileName.contains(':'))
        assertFalse(fileName.contains('"'))
        assertTrue(fileName.contains("物語"))
        assertEquals(true, fileName.endsWith("_notes.md"))
    }
}
