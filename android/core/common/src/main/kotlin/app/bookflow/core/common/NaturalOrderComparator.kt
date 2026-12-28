package app.bookflow.core.common

/**
 * Clean-room natural-order string comparator so numbered titles, volumes, and chapters sort
 * in human order ("Chapter 01" before "Chapter 1.2", "Chapter 2" before "Chapter 10").
 *
 * Uses a two-pass strict weak ordering:
 * 1. Primary pass compares numeric runs strictly by magnitude (ignoring leading zeros and
 *    handling arbitrarily long digit sequences without overflowing Long), non-digits
 *    case-insensitively, and remaining length — so "01" sorts before "1.2" and "1.10".
 * 2. Tie-break pass (only reached when primary passes match identically at every token
 *    boundary) orders shorter leading-zero runs first ("3" before "003", "1.2" before "1.02"),
 *    then raw UTF-16 code units ("Alpha" before "alpha").
 */
object NaturalOrderComparator : Comparator<String> {

    override fun compare(a: String, b: String): Int {
        val primary = comparePrimary(a, b)
        if (primary != 0) return primary

        val zeroTie = compareLeadingZeroLengths(a, b)
        if (zeroTie != 0) return zeroTie

        return a.compareTo(b)
    }

    /**
     * Convenience helper returning a natural comparator derived from a string selector.
     */
    fun <T> comparing(selector: (T) -> String): Comparator<T> =
        Comparator { left, right -> compare(selector(left), selector(right)) }

    private fun comparePrimary(a: String, b: String): Int {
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

                val cmp = compareDigitMagnitude(a, ia, endA, b, ib, endB)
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

        return (lenA - ia).compareTo(lenB - ib)
    }

    private fun compareLeadingZeroLengths(a: String, b: String): Int {
        var ia = 0
        var ib = 0
        val lenA = a.length
        val lenB = b.length

        while (ia < lenA && ib < lenB) {
            if (isAsciiDigit(a[ia]) && isAsciiDigit(b[ib])) {
                val endA = findDigitRunEnd(a, ia)
                val endB = findDigitRunEnd(b, ib)
                val rawLenCmp = (endA - ia).compareTo(endB - ib)
                if (rawLenCmp != 0) return rawLenCmp
                ia = endA
                ib = endB
            } else {
                ia++
                ib++
            }
        }
        return 0
    }

    private fun isAsciiDigit(c: Char): Boolean = c in '0'..'9'

    private fun findDigitRunEnd(text: String, start: Int): Int {
        var idx = start
        while (idx < text.length && isAsciiDigit(text[idx])) idx++
        return idx
    }

    private fun compareDigitMagnitude(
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

        return 0
    }
}
