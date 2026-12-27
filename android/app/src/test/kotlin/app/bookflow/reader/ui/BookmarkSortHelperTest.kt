package app.bookflow.reader.ui

import app.bookflow.reader.data.BookmarkRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class BookmarkSortHelperTest {

    private fun bookmark(id: String, chapter: Int, page: Int, createdAtMs: Long) = BookmarkRecord(
        id = id,
        bookId = "book-1",
        chapterIndex = chapter,
        chapterTitle = "Chapter ${chapter + 1}",
        pageIndex = page,
        snippet = "Snippet $id",
        createdAtMs = createdAtMs
    )

    @Test
    fun positionSortOrdersByChapterThenPageThenCreationTime() {
        val input = listOf(
            bookmark(id = "c", chapter = 2, page = 1, createdAtMs = 300L),
            bookmark(id = "a2", chapter = 0, page = 4, createdAtMs = 500L),
            bookmark(id = "a1", chapter = 0, page = 2, createdAtMs = 400L),
            bookmark(id = "b", chapter = 1, page = 0, createdAtMs = 100L)
        )

        val sorted = sortBookmarksForDrawer(input, BookmarkSortMode.POSITION)
        assertEquals(listOf("a1", "a2", "b", "c"), sorted.map { it.id })
    }

    @Test
    fun dateSortOrdersNewestFirstWithDeterministicPositionTieBreak() {
        val input = listOf(
            bookmark(id = "old", chapter = 5, page = 2, createdAtMs = 100L),
            bookmark(id = "tie-late-ch", chapter = 3, page = 0, createdAtMs = 500L),
            bookmark(id = "tie-early-ch", chapter = 1, page = 2, createdAtMs = 500L),
            bookmark(id = "newest", chapter = 0, page = 0, createdAtMs = 900L)
        )

        val sorted = sortBookmarksForDrawer(input, BookmarkSortMode.DATE)
        assertEquals(listOf("newest", "tie-early-ch", "tie-late-ch", "old"), sorted.map { it.id })
    }
}
