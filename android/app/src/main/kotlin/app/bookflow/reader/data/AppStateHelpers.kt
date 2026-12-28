package app.bookflow.reader.data

import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.epub.ParagraphReplacementSpec
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.NineZoneAction
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.ReaderSettings
import app.bookflow.core.model.ReaderThemeMode
import app.bookflow.core.model.TapZoneGrid
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt


data class DayBookReadingEntry(
    val book: LocalBookRecord,
    val seconds: Long
)

data class CalendarDayCell(
    val dayOfMonth: Int, // 0 for empty leading cells
    val dateKey: String?,
    val seconds: Long,
    val booksCount: Int,
    val topBook: LocalBookRecord? = null,
    val bookEntries: List<DayBookReadingEntry> = emptyList()
)

data class ReadingCalendarMonthData(
    val year: Int,
    val month: Int, // 1..12
    val monthLabel: String,
    val cells: List<CalendarDayCell>,
    val totalMonthSeconds: Long,
    val activeDaysCount: Int,
    val distinctBooksCount: Int = 0
)

data class MonthlyBarData(
    val month: Int, // 1..12
    val shortLabel: String,
    val seconds: Long
)

data class AnnualReadingSummary(
    val year: Int,
    val months: List<MonthlyBarData>,
    val totalYearSeconds: Long,
    val activeDaysCount: Int,
    val bestDayKey: String?,
    val bestDaySeconds: Long
)

fun aggregateDailySeconds(books: List<LocalBookRecord>): Map<String, Pair<Long, Int>> {
    val totals = mutableMapOf<String, Long>()
    val counts = mutableMapOf<String, Int>()
    for (book in books) {
        for ((dateKey, sec) in book.dailySeconds) {
            if (sec > 0L) {
                totals[dateKey] = (totals[dateKey] ?: 0L) + sec
                counts[dateKey] = (counts[dateKey] ?: 0) + 1
            }
        }
    }
    return totals.keys.associateWith { key -> (totals[key] ?: 0L) to (counts[key] ?: 0) }
}

fun buildReadingCalendarMonth(
    books: List<LocalBookRecord>,
    year: Int,
    month: Int
): ReadingCalendarMonthData {
    val ym = YearMonth.of(year, month.coerceIn(1, 12))
    val monthPrefix = String.format(Locale.US, "%04d-%02d-", year, ym.monthValue)
    val perDayEntries = mutableMapOf<String, MutableList<DayBookReadingEntry>>()
    val distinctMonthBooks = HashSet<String>()

    for (book in books) {
        for ((dateKey, sec) in book.dailySeconds) {
            if (sec > 0L && dateKey.startsWith(monthPrefix)) {
                perDayEntries.getOrPut(dateKey) { mutableListOf() }
                    .add(DayBookReadingEntry(book = book, seconds = sec))
                distinctMonthBooks.add(book.id)
            }
        }
    }

    val firstDayOfWeek = ym.atDay(1).dayOfWeek // MON=1 .. SUN=7
    val leadingBlanks = if (firstDayOfWeek == DayOfWeek.SUNDAY) 0 else firstDayOfWeek.value
    val cells = mutableListOf<CalendarDayCell>()
    repeat(leadingBlanks) {
        cells.add(CalendarDayCell(0, null, 0L, 0))
    }
    var monthTotal = 0L
    var activeDays = 0
    for (d in 1..ym.lengthOfMonth()) {
        val date = ym.atDay(d)
        val key = date.toString()
        val entries = perDayEntries[key]
            ?.sortedWith(compareByDescending<DayBookReadingEntry> { it.seconds }.thenBy { it.book.title })
            ?: emptyList()
        val sec = entries.sumOf { it.seconds }
        if (sec > 0L) {
            monthTotal += sec
            activeDays += 1
        }
        cells.add(
            CalendarDayCell(
                dayOfMonth = d,
                dateKey = key,
                seconds = sec,
                booksCount = entries.size,
                topBook = entries.firstOrNull()?.book,
                bookEntries = entries
            )
        )
    }
    val label = "${ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} $year"
    return ReadingCalendarMonthData(
        year = year,
        month = ym.monthValue,
        monthLabel = label,
        cells = cells,
        totalMonthSeconds = monthTotal,
        activeDaysCount = activeDays,
        distinctBooksCount = distinctMonthBooks.size
    )
}

fun buildAnnualReadingSummary(
    books: List<LocalBookRecord>,
    year: Int
): AnnualReadingSummary {
    val daily = aggregateDailySeconds(books)
    val prefix = String.format(Locale.US, "%04d-", year)
    val monthSums = LongArray(13)
    var total = 0L
    var activeDays = 0
    var bestKey: String? = null
    var bestSec = 0L
    for ((dateKey, pair) in daily) {
        if (!dateKey.startsWith(prefix)) continue
        val sec = pair.first
        if (sec <= 0L) continue
        val parsed = runCatching { LocalDate.parse(dateKey) }.getOrNull() ?: continue
        monthSums[parsed.monthValue] += sec
        total += sec
        activeDays += 1
        if (sec > bestSec) {
            bestSec = sec
            bestKey = dateKey
        }
    }
    val months = (1..12).map { m ->
        val shortName = YearMonth.of(year, m).month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        MonthlyBarData(m, shortName, monthSums[m])
    }
    return AnnualReadingSummary(
        year = year,
        months = months,
        totalYearSeconds = total,
        activeDaysCount = activeDays,
        bestDayKey = bestKey,
        bestDaySeconds = bestSec
    )
}

fun computeOverallPercent(
    chapterIndex: Int,
    chapterCount: Int,
    pageIndex: Int,
    totalPagesInChapter: Int
): Int = computeOverallPercentExact(chapterIndex, chapterCount, pageIndex, totalPagesInChapter)
    .roundToInt()
    .coerceIn(0, 100)

fun computeOverallPercentExact(
    chapterIndex: Int,
    chapterCount: Int,
    pageIndex: Int,
    totalPagesInChapter: Int
): Float {
    val safeChapters = chapterCount.coerceAtLeast(1)
    val safePages = totalPagesInChapter.coerceAtLeast(1)
    val chFraction = (pageIndex.coerceIn(0, safePages - 1) + 1).toDouble() / safePages
    val overall = ((chapterIndex.coerceIn(0, safeChapters - 1) + chFraction) / safeChapters) * 100.0
    return overall.toFloat().coerceIn(0f, 100f)
}

/**
 * Current-chapter reading progress percentage (0..100) for the optional chapter progress readout (R6-11).
 */
fun computeChapterPercentExact(
    pageIndex: Int,
    totalPagesInChapter: Int
): Float {
    val safePages = totalPagesInChapter.coerceAtLeast(1)
    val fraction = (pageIndex.coerceIn(0, safePages - 1) + 1).toDouble() / safePages
    return (fraction * 100.0).toFloat().coerceIn(0f, 100f)
}

/**
 * Normalizes distinct chapter indices into sorted 0f..1f slider positions for scrubber tick marks (R6-12).
 * Returns an empty list when [chapterCount] <= 1.
 */
fun computeScrubberMarkerFractions(
    chapterIndices: Iterable<Int>,
    chapterCount: Int,
    maxMarkers: Int = 80
): List<Float> {
    if (chapterCount <= 1 || maxMarkers <= 0) return emptyList()
    val denom = (chapterCount - 1).toFloat()
    val uniqueSorted = chapterIndices
        .asSequence()
        .filter { it in 0 until chapterCount }
        .distinct()
        .sorted()
        .toList()
    val capped = if (uniqueSorted.size <= maxMarkers) {
        uniqueSorted
    } else {
        // Evenly downsample so very long webnovels stay crisp and cheap to draw
        val step = (uniqueSorted.size - 1).toFloat() / (maxMarkers - 1).coerceAtLeast(1)
        List(maxMarkers) { i -> uniqueSorted[(i * step).roundToInt().coerceIn(0, uniqueSorted.lastIndex)] }.distinct()
    }
    return capped.map { (it / denom).coerceIn(0f, 1f) }
}

fun parseHexColorInt(hex: String, fallback: Int = 0xFF10141E.toInt()): Int {
    val clean = hex.trim().removePrefix("#")
    val expanded = when (clean.length) {
        3 -> clean.map { "$it$it" }.joinToString("")
        6 -> clean
        8 -> clean.drop(2)
        else -> return fallback
    }
    val rgb = expanded.toIntOrNull(16) ?: return fallback
    return (0xFF shl 24) or rgb
}

fun normalizeHex(raw: String, fallback: String): String {
    val clean = raw.trim().removePrefix("#")
    if (clean.length == 3 && clean.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
        val full = clean.map { "$it$it" }.joinToString("").uppercase(Locale.US)
        return "#$full"
    }
    if (clean.length == 6 && clean.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
        return "#${clean.uppercase(Locale.US)}"
    }
    return fallback
}

fun isLightHexColor(hex: String): Boolean {
    val argb = parseHexColorInt(hex)
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
    return lum > 0.54
}

fun pickContrastTextHex(bgHex: String): String =
    if (isLightHexColor(bgHex)) "#0B0F17" else "#FFFFFF"

fun mixHex(hexA: String, hexB: String, weightB: Float): String {
    val a = parseHexColorInt(hexA)
    val b = parseHexColorInt(hexB)
    val t = weightB.coerceIn(0f, 1f)
    val ar = (a shr 16) and 0xFF
    val ag = (a shr 8) and 0xFF
    val ab = a and 0xFF
    val br = (b shr 16) and 0xFF
    val bg = (b shr 8) and 0xFF
    val bb = b and 0xFF
    val r = (ar * (1f - t) + br * t).roundToInt().coerceIn(0, 255)
    val g = (ag * (1f - t) + bg * t).roundToInt().coerceIn(0, 255)
    val bl = (ab * (1f - t) + bb * t).roundToInt().coerceIn(0, 255)
    return String.format(Locale.US, "#%02X%02X%02X", r, g, bl)
}

fun formatDurationShort(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val hours = mins / 60L
    val remMins = mins % 60L
    return when {
        hours > 0L -> "${hours}h ${remMins}m"
        mins > 0L -> "${mins}m"
        safe > 0L -> "<1m"
        else -> "0m"
    }
}

fun snapScale5Pct(value: Float): Float =
    ((value * 20f).roundToInt() / 20f).coerceIn(0.7f, 1.8f)

fun snapStep(value: Float, step: Float, min: Float, max: Float): Float {
    if (step <= 0f) return value.coerceIn(min, max)
    val snapped = ((value / step).roundToInt()) * step
    return snapped.coerceIn(min, max)
}

fun isValidFontBinary(bytes: ByteArray): Boolean {
    if (bytes.size < 12) return false
    val b0 = bytes[0].toInt() and 0xFF
    val b1 = bytes[1].toInt() and 0xFF
    val b2 = bytes[2].toInt() and 0xFF
    val b3 = bytes[3].toInt() and 0xFF
    // TTF: 00 01 00 00
    if (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00) return true
    val tag = String(bytes, 0, 4, Charsets.US_ASCII)
    return tag == "OTTO" || tag == "wOFF" || tag == "wOF2" || tag == "ttcf" || tag == "true"
}

fun inferFontMimeType(fileName: String, bytes: ByteArray): String {
    if (bytes.size >= 4) {
        val tag = String(bytes, 0, 4, Charsets.US_ASCII)
        when (tag) {
            "wOF2" -> return "font/woff2"
            "wOFF" -> return "font/woff"
            "OTTO" -> return "font/otf"
        }
    }
    return when (fileName.substringAfterLast('.', "").lowercase(Locale.US)) {
        "woff2" -> "font/woff2"
        "woff" -> "font/woff"
        "otf" -> "font/otf"
        else -> "font/ttf"
    }
}

data class CustomFontFaceMetadata(
    val fontWeightCss: String,
    val fontStyleCss: String
)

private fun readU16BE(bytes: ByteArray, offset: Int): Int {
    if (offset < 0 || offset + 1 >= bytes.size) return 0
    return ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
}

private fun readU32BE(bytes: ByteArray, offset: Int): Long {
    if (offset < 0 || offset + 3 >= bytes.size) return 0L
    return ((bytes[offset].toLong() and 0xFF) shl 24) or
        ((bytes[offset + 1].toLong() and 0xFF) shl 16) or
        ((bytes[offset + 2].toLong() and 0xFF) shl 8) or
        (bytes[offset + 3].toLong() and 0xFF)
}

private const val FONT_STYLE_PREFIX =
    "(?:^|[^a-z]|thin|hairline|extralight|ultralight|extra[-_\\s]?light|ultra[-_\\s]?light|light|regular|book|medium|semibold|demibold|semi[-_\\s]?bold|demi[-_\\s]?bold|extrabold|ultrabold|extra[-_\\s]?bold|ultra[-_\\s]?bold|bold|black|heavy)"
private const val FONT_WEIGHT_SUFFIX = "(?:\$|[^a-z]|italic|ital|oblique)"
private val FONT_ITALIC_REGEX = Regex("""${FONT_STYLE_PREFIX}(italic|ital|oblique)(?:$|[^a-z])""")
private val FONT_WEIGHT_PATTERNS: List<Pair<Regex, String>> = listOf(
    Regex("""(?:^|[^a-z])(variable(?:font)?|vf|wght)$FONT_WEIGHT_SUFFIX|\[wght\]""") to "100 900",
    Regex("""(?:^|[^a-z])(extralight|ultralight|extra[-_\s]?light|ultra[-_\s]?light)$FONT_WEIGHT_SUFFIX""") to "200",
    Regex("""(?:^|[^a-z])(semibold|demibold|semi[-_\s]?bold|demi[-_\s]?bold)$FONT_WEIGHT_SUFFIX""") to "600",
    Regex("""(?:^|[^a-z])(extrabold|ultrabold|extra[-_\s]?bold|ultra[-_\s]?bold)$FONT_WEIGHT_SUFFIX""") to "800",
    Regex("""(?:^|[^a-z])(thin|hairline)$FONT_WEIGHT_SUFFIX""") to "100",
    Regex("""(?:^|[^a-z])light$FONT_WEIGHT_SUFFIX""") to "300",
    Regex("""(?:^|[^a-z])medium$FONT_WEIGHT_SUFFIX""") to "500",
    Regex("""(?:^|[^a-z])(black|heavy)$FONT_WEIGHT_SUFFIX""") to "900",
    Regex("""(?:^|[^a-z])bold$FONT_WEIGHT_SUFFIX""") to "700"
)

fun inspectCustomFontFaceMetadata(fileName: String, bytes: ByteArray): CustomFontFaceMetadata {
    val lower = fileName.lowercase(Locale.US)
    val inferredItalic = FONT_ITALIC_REGEX.containsMatchIn(lower)
    val inferredWeight = FONT_WEIGHT_PATTERNS.firstOrNull { (regex, _) ->
        regex.containsMatchIn(lower)
    }?.second ?: "400"

    if (bytes.size >= 12) {
        val tag = String(bytes, 0, 4, Charsets.US_ASCII)
        val isSfnt = (bytes[0].toInt() == 0 && bytes[1].toInt() == 1 && bytes[2].toInt() == 0 && bytes[3].toInt() == 0) ||
            tag == "OTTO" || tag == "true"
        if (isSfnt) {
            val numTables = readU16BE(bytes, 4).coerceAtMost(64)
            var hasFvar = false
            var os2Offset = -1
            for (i in 0 until numTables) {
                val entryOff = 12 + i * 16
                if (entryOff + 16 > bytes.size) break
                val tblTag = String(bytes, entryOff, 4, Charsets.US_ASCII)
                if (tblTag == "fvar") hasFvar = true
                if (tblTag == "OS/2") {
                    val off = readU32BE(bytes, entryOff + 8).toInt()
                    if (off >= 0 && off + 64 <= bytes.size) os2Offset = off
                }
            }
            var weightCss = if (hasFvar) "100 900" else inferredWeight
            var styleCss = if (inferredItalic) "italic" else "normal"
            if (os2Offset >= 0) {
                val weightClass = readU16BE(bytes, os2Offset + 4)
                if (!hasFvar && weightClass in 100..900) {
                    weightCss = weightClass.toString()
                }
                val fsSelection = readU16BE(bytes, os2Offset + 62)
                if ((fsSelection and 0x0001) != 0 || (fsSelection and 0x0200) != 0) {
                    styleCss = "italic"
                }
            }
            return CustomFontFaceMetadata(weightCss, styleCss)
        }
        if (tag == "wOFF" && bytes.size >= 44) {
            val numTables = readU16BE(bytes, 12).coerceAtMost(64)
            var hasFvar = false
            for (i in 0 until numTables) {
                val entryOff = 44 + i * 20
                if (entryOff + 20 > bytes.size) break
                val tblTag = String(bytes, entryOff, 4, Charsets.US_ASCII)
                if (tblTag == "fvar") {
                    hasFvar = true
                    break
                }
            }
            return CustomFontFaceMetadata(
                fontWeightCss = if (hasFvar) "100 900" else inferredWeight,
                fontStyleCss = if (inferredItalic) "italic" else "normal"
            )
        }
    }

    return CustomFontFaceMetadata(
        fontWeightCss = inferredWeight,
        fontStyleCss = if (inferredItalic) "italic" else "normal"
    )
}

fun buildCustomFontsCss(fonts: List<CustomFontRecord>): String {
    if (fonts.isEmpty()) return ""
    val sb = StringBuilder()
    for (font in fonts) {
        val file = java.io.File(font.localPath)
        if (!file.isFile) continue
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: continue
        if (!isValidFontBinary(bytes)) continue
        val mime = font.mimeType.ifBlank { inferFontMimeType(font.fileName, bytes) }
        val fmt = when (mime) {
            "font/woff2" -> "woff2"
            "font/woff" -> "woff"
            "font/otf" -> "opentype"
            else -> "truetype"
        }
        val meta = inspectCustomFontFaceMetadata(font.fileName, bytes)
        val b64 = java.util.Base64.getEncoder().encodeToString(bytes)
        val safeName = font.name.replace("'", "").replace("\"", "").ifBlank { "CustomFont" }
        sb.append("@font-face{font-family:'")
            .append(safeName)
            .append("';src:url('data:")
            .append(mime)
            .append(";base64,")
            .append(b64)
            .append("') format('")
            .append(fmt)
            .append("');font-weight:")
            .append(meta.fontWeightCss)
            .append(";font-style:")
            .append(meta.fontStyleCss)
            .append(";font-display:block;}\n")
    }
    return sb.toString()
}

fun computeBookLevelPages(
    chapterIndex: Int,
    chapterCount: Int,
    currentPage: Int,
    totalPagesInChapter: Int
): Pair<Int, Int> {
    val safeChCount = chapterCount.coerceAtLeast(1)
    val safeChIdx = chapterIndex.coerceIn(0, safeChCount - 1)
    val safePagesInCh = totalPagesInChapter.coerceAtLeast(1)
    val safeCurPage = currentPage.coerceIn(0, safePagesInCh - 1)
    // Scale chapter page density smoothly across the book for consistent reader footer feedback
    val estPagesPerChapter = safePagesInCh.coerceAtLeast(1)
    val totalBookPages = (safeChCount * estPagesPerChapter).coerceAtLeast(safePagesInCh)
    val currentBookPage = (safeChIdx * estPagesPerChapter + safeCurPage + 1).coerceIn(1, totalBookPages)
    return currentBookPage to totalBookPages
}

fun hsvToHex(hue: Float, sat: Float, value: Float): String {
    val h = ((hue % 360f) + 360f) % 360f
    val s = sat.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
    return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
}

fun hexToHsv(hex: String): Triple<Float, Float, Float> {
    val argb = parseHexColorInt(hex)
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val maxC = maxOf(r, g, b)
    val minC = minOf(r, g, b)
    val delta = maxC - minC
    val hue = when {
        delta == 0f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    val normHue = if (hue < 0f) hue + 360f else hue
    val sat = if (maxC == 0f) 0f else delta / maxC
    return Triple(normHue, sat, maxC)
}

data class AnchoredBubblePlacement(
    val offsetX: Int,
    val offsetY: Int,
    val arrowAtBottom: Boolean,
    val arrowCenterXInBubblePx: Float,
    val showArrow: Boolean
)

fun computeAnchoredBubblePlacement(
    anchorLeftRatio: Float?,
    anchorTopRatio: Float?,
    anchorRightRatio: Float?,
    anchorBottomRatio: Float?,
    containerWidthPx: Float,
    containerHeightPx: Float,
    bubbleWidthPx: Float,
    bubbleHeightPx: Float,
    edgePadPx: Float,
    anchorGapPx: Float,
    cornerRadiusPx: Float,
    arrowHalfWidthPx: Float
): AnchoredBubblePlacement {
    val maxLeft = (containerWidthPx - bubbleWidthPx - edgePadPx).coerceAtLeast(edgePadPx)
    val maxTop = (containerHeightPx - bubbleHeightPx - edgePadPx).coerceAtLeast(edgePadPx)
    if (
        anchorLeftRatio == null ||
        anchorTopRatio == null ||
        anchorRightRatio == null ||
        anchorBottomRatio == null ||
        containerWidthPx <= 0f ||
        containerHeightPx <= 0f
    ) {
        return AnchoredBubblePlacement(
            offsetX = ((containerWidthPx - bubbleWidthPx) * 0.5f).coerceIn(edgePadPx, maxLeft).roundToInt(),
            offsetY = ((containerHeightPx - bubbleHeightPx) * 0.5f).coerceIn(edgePadPx, maxTop).roundToInt(),
            arrowAtBottom = true,
            arrowCenterXInBubblePx = bubbleWidthPx * 0.5f,
            showArrow = false
        )
    }

    val safeLeftR = anchorLeftRatio.coerceIn(0f, 1f)
    val safeRightR = anchorRightRatio.coerceIn(safeLeftR, 1f)
    val safeTopR = anchorTopRatio.coerceIn(0f, 1f)
    val safeBottomR = anchorBottomRatio.coerceIn(safeTopR, 1f)

    val linkLeft = safeLeftR * containerWidthPx
    val linkRight = safeRightR * containerWidthPx
    val linkTop = safeTopR * containerHeightPx
    val linkBottom = safeBottomR * containerHeightPx
    val linkCenterX = (linkLeft + linkRight) * 0.5f

    val x = (linkCenterX - bubbleWidthPx * 0.5f).coerceIn(edgePadPx, maxLeft)
    val spaceAbove = linkTop - edgePadPx - anchorGapPx
    val spaceBelow = containerHeightPx - linkBottom - edgePadPx - anchorGapPx
    val placeAbove = spaceAbove >= bubbleHeightPx || spaceAbove >= spaceBelow
    val y = if (placeAbove) {
        (linkTop - anchorGapPx - bubbleHeightPx).coerceIn(edgePadPx, maxTop)
    } else {
        (linkBottom + anchorGapPx).coerceIn(edgePadPx, maxTop)
    }

    val minArrowX = (cornerRadiusPx + arrowHalfWidthPx).coerceAtMost(bubbleWidthPx * 0.5f)
    val maxArrowX = (bubbleWidthPx - minArrowX).coerceAtLeast(minArrowX)
    val arrowX = (linkCenterX - x).coerceIn(minArrowX, maxArrowX)

    return AnchoredBubblePlacement(
        offsetX = x.roundToInt(),
        offsetY = y.roundToInt(),
        arrowAtBottom = placeAbove,
        arrowCenterXInBubblePx = arrowX,
        showArrow = true
    )
}
