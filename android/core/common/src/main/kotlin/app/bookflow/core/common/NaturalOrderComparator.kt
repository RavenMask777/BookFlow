package app.bookflow.core.common

/**
 * Clean-room natural-order string comparator so numbered titles, volumes, and chapters sort
 * in human order ("Chapter 2" before "Chapter 10", "Vol 1.2" before "Vol 1.10").
 *
 * Numeric runs are compared by magnitude without overflowing Long, handling arbitrarily long
 * digit sequences and breaking ties deterministically on leading-zero count and raw code units.
 */
object NaturalOrderComparator : Comparator<String> {

    override fun compare(a: String, b: String): Int {
        var ia = 0
        var ib = 0
        val lenA = a.length
        val lenB = b.length

        while (ia < lenA && ib < lenB) {
            val ca = a[ia]
            val cb = b[ib]
            val da = isAsciiDigit(ca)
            val db = isAsciiDigit(cb)

            if (da && db) {
                val endA = findDigitRunEnd(a, ia)
                val endB = findDigitRunEnd(b, ib)

                val cmp = compareDigitRuns(a, ia, endA, b, ib, endB)
                if (cmp != 0) return cmp

                ia = endA
                ib = endB
            } else {
                val la = ca.lowercaseChar()
                val lb = cb.lowercaseChar()
                if (la != lb) {
                    return la.compareTo(lb)
                }
                ia++
                ib++
            }
        }

        val lengthCmp = (lenA - ia).compareTo(lenB - ib)
        if (lengthCmp != 0) return lengthCmp
        return a.compareTo(b)
    }

    /**
     * Convenience helper returning a natural comparator derived from a string selector.
     */
    fun <T> comparing(selector: (T) -> String): Comparator<T> =
        Comparator { left, right -> compare(selector(left), selector(right)) }

    private fun isAsciiDigit(c: Char): Boolean = c in '0'..'9'

    private fun findDigitRunEnd(text: String, start: Int): Int {
        var idx = start
        while (idx < text.length && isAsciiDigit(text[idx])) idx++
        return idx
    }

    private fun compareDigitRuns(
        a: String,
        startA: Int,
        endA: Int,
        b: String,
        startB: Int,
        endB: Int
    ): Int {
        var sigA = startA
        while (sigA < endA && a[sigA] == '0') sigA++
        var sigB = startB
        while (sigB < endB && b[sigB] == '0') sigB++

        val sigLenA = endA - sigA
        val sigLenB = endB - sigB
        if (sigLenA != sigLenB) {
            return sigLenA.compareTo(sigLenB)
        }

        for (offset in 0 until sigLenA) {
            val da = a[sigA + offset]
            val db = b[sigB + offset]
            if (da != db) {
                return da.compareTo(db)
            }
        }

        // Numerically equal (e.g. "003" vs "3"): shorter leading-zero run sorts first.
        val rawLenA = endA - startA
        val rawLenB = endB - startB
        return rawLenA.compareTo(rawLenB)
    }
}
