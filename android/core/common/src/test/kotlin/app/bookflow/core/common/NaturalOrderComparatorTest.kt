package app.bookflow.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NaturalOrderComparatorTest {

    @Test
    fun sortsChaptersNumericallyInsteadOfLexicographically() {
        val input = listOf(
            "Chapter 10",
            "Chapter 2",
            "Chapter 1",
            "Chapter 20",
            "Chapter 3",
            "chapter 11"
        )
        val expected = listOf(
            "Chapter 1",
            "Chapter 2",
            "Chapter 3",
            "Chapter 10",
            "chapter 11",
            "Chapter 20"
        )
        assertEquals(expected, input.sortedWith(NaturalOrderComparator))
    }

    @Test
    fun handlesLeadingZerosAndDecimalSections() {
        val input = listOf("1.10", "1.2", "1.02", "003", "3", "01", "Vol 2 Ch 10", "Vol 2 Ch 2")
        val sorted = input.sortedWith(NaturalOrderComparator)
        assertEquals(
            listOf("01", "1.2", "1.02", "1.10", "3", "003", "Vol 2 Ch 2", "Vol 2 Ch 10"),
            sorted
        )
    }

    @Test
    fun handlesVeryLargeDigitRunsWithoutOverflow() {
        val hugeA = "Book 999999999999999999999999999999"
        val hugeB = "Book 1000000000000000000000000000000"
        assertTrue(NaturalOrderComparator.compare(hugeA, hugeB) < 0)
        assertTrue(NaturalOrderComparator.compare(hugeB, hugeA) > 0)
        assertEquals(0, NaturalOrderComparator.compare(hugeA, hugeA))
    }

    @Test
    fun comparesEmptyStringsAndCaseTiesDeterministically() {
        assertEquals(0, NaturalOrderComparator.compare("", ""))
        assertTrue(NaturalOrderComparator.compare("", "a") < 0)
        assertTrue(NaturalOrderComparator.compare("Alpha", "alpha") < 0)
    }

    @Test
    fun comparingHelperSortsObjectsBySelector() {
        data class Item(val label: String)
        val items = listOf(Item("Part 12"), Item("Part 2"), Item("Part 1"))
        val sorted = items.sortedWith(NaturalOrderComparator.comparing { it.label })
        assertEquals(listOf("Part 1", "Part 2", "Part 12"), sorted.map { it.label })
    }
}
