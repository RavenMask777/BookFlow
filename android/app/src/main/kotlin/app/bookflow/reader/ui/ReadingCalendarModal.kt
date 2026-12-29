package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bookflow.core.common.DiagnosticReportWriter
import app.bookflow.core.common.RetainedReportPair
import app.bookflow.reader.BuildConfig
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.CalendarDayCell
import app.bookflow.reader.data.CustomFontRecord
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.MATERIAL_UI_PRESETS
import app.bookflow.reader.data.UiColors
import app.bookflow.reader.data.UiStyleMode
import app.bookflow.reader.data.UiThemeConfig
import app.bookflow.reader.data.buildAnnualReadingSummary
import app.bookflow.reader.data.buildReadingCalendarMonth
import app.bookflow.reader.data.formatDurationShort
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.parseHexColorInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs


private data class CalendarGridSlot(
    val isCurrentMonth: Boolean,
    val displayDay: Int,
    val cell: CalendarDayCell?
)

@Composable
private fun CompactCoverThumbnail(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier
) {
    val coverBitmap by produceState<ImageBitmap?>(initialValue = null, book.coverPath) {
        val path = book.coverPath
        value = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                BookFlowBitmapCache.decodeSampledFile(
                    path = path,
                    maxDimensionPx = 240,
                    preferRgb565 = true
                )
            }
        }
    }

    val loadedCover = coverBitmap
    if (loadedCover != null) {
        Image(
            bitmap = loadedCover,
            contentDescription = book.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val coverGradients = listOf(
            Color(0xFF1E3A5F) to Color(0xFF0F172A),
            Color(0xFF4C1D95) to Color(0xFF1E1B4B),
            Color(0xFF0F766E) to Color(0xFF042F2E),
            Color(0xFF7C2D12) to Color(0xFF27130C),
            Color(0xFF334155) to Color(0xFF0F172A)
        )
        val pair = coverGradients[abs(book.id.hashCode()) % coverGradients.size]
        Box(
            modifier = modifier.background(Brush.linearGradient(listOf(pair.first, pair.second))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = book.title.trim().take(2).uppercase().ifBlank { "BF" },
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ReadingCalendarModal(
    books: List<LocalBookRecord>,
    palette: ResolvedUiPalette,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    var viewYear by remember { mutableIntStateOf(today.year) }
    var viewMonth by remember { mutableIntStateOf(today.monthValue) }
    var showYearTab by remember { mutableStateOf(false) }

    val monthData = remember(books, viewYear, viewMonth) {
        buildReadingCalendarMonth(books, viewYear, viewMonth)
    }
    val annualData = remember(books, viewYear) {
        buildAnnualReadingSummary(books, viewYear)
    }

    var selectedDateKey by remember(viewYear, viewMonth, books) {
        val defaultKey = monthData.cells
            .lastOrNull { it.dateKey == today.toString() && it.seconds > 0L }?.dateKey
            ?: monthData.cells.lastOrNull { it.seconds > 0L }?.dateKey
            ?: monthData.cells.firstOrNull { it.dateKey == today.toString() }?.dateKey
            ?: monthData.cells.firstOrNull { it.dateKey != null }?.dateKey
        mutableStateOf(defaultKey)
    }

    val gridSlots = remember(monthData, viewYear, viewMonth) {
        val ym = YearMonth.of(viewYear, viewMonth)
        val prevYm = ym.minusMonths(1)
        val prevDays = prevYm.lengthOfMonth()
        val firstDow = ym.atDay(1).dayOfWeek
        val leadingBlanks = if (firstDow == DayOfWeek.SUNDAY) 0 else firstDow.value
        val slots = mutableListOf<CalendarGridSlot>()
        for (i in 0 until leadingBlanks) {
            val prevDay = prevDays - leadingBlanks + 1 + i
            slots.add(CalendarGridSlot(isCurrentMonth = false, displayDay = prevDay, cell = null))
        }
        monthData.cells.filter { it.dayOfMonth > 0 }.forEach { cell ->
            slots.add(CalendarGridSlot(isCurrentMonth = true, displayDay = cell.dayOfMonth, cell = cell))
        }
        val trailingCount = (7 - (slots.size % 7)) % 7
        for (d in 1..trailingCount) {
            slots.add(CalendarGridSlot(isCurrentMonth = false, displayDay = d, cell = null))
        }
        slots
    }

    val selectedCell = remember(monthData, selectedDateKey) {
        monthData.cells.firstOrNull { it.dateKey != null && it.dateKey == selectedDateKey }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 700.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: Reading Stats + Calendar | By Year pill toggle + Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BfCalendarIcon(tint = palette.primary, size = 18.dp)
                        Text("Reading Stats", color = palette.text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(palette.pillRadius),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(false to "Calendar", true to "By Year").forEach { (isYr, title) ->
                                    val selected = showYearTab == isYr
                                    Surface(
                                        onClick = { showYearTab = isYr },
                                        color = if (selected) palette.primary else Color.Transparent,
                                        shape = RoundedCornerShape(palette.pillRadius)
                                    ) {
                                        Text(
                                            text = title,
                                            color = if (selected) palette.onPrimary else palette.textMuted,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            onClick = onDismiss,
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                            }
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!showYearTab) {
                        // Month selector + summary subtitle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                onClick = {
                                    if (viewMonth == 1) {
                                        viewMonth = 12
                                        viewYear -= 1
                                    } else {
                                        viewMonth -= 1
                                    }
                                },
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                    BfChevronLeftIcon(tint = palette.text, size = 16.dp)
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = monthData.monthLabel,
                                    color = palette.text,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val daysLabel = if (monthData.activeDaysCount == 1) "1 day" else "${monthData.activeDaysCount} days"
                                val booksLabel = if (monthData.distinctBooksCount == 1) "1 book" else "${monthData.distinctBooksCount} books"
                                Text(
                                    text = "$daysLabel · ${formatDurationShort(monthData.totalMonthSeconds)} read · $booksLabel",
                                    color = palette.textMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                            Surface(
                                onClick = {
                                    if (viewMonth == 12) {
                                        viewMonth = 1
                                        viewYear += 1
                                    } else {
                                        viewMonth += 1
                                    }
                                },
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                    BfChevronRightIcon(tint = palette.text, size = 16.dp)
                                }
                            }
                        }

                        // Weekday headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dow ->
                                Text(
                                    dow,
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Calendar Grid with Novel Cover Thumbnails
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            gridSlots.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    week.forEach { slot ->
                                        val cell = slot.cell
                                        val isCurrent = slot.isCurrentMonth && cell != null
                                        val hasReading = cell != null && cell.seconds > 0L
                                        val isSelected = isCurrent && cell?.dateKey != null && cell.dateKey == selectedDateKey
                                        val isToday = isCurrent && cell?.dateKey == today.toString()

                                        Surface(
                                            onClick = {
                                                if (isCurrent && cell?.dateKey != null) {
                                                    selectedDateKey = cell.dateKey
                                                }
                                            },
                                            enabled = isCurrent,
                                            color = if (isCurrent) palette.surfaceCard else palette.surfaceCard.copy(alpha = 0.42f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.6.dp else 1.dp,
                                                color = when {
                                                    isSelected -> palette.primary
                                                    isToday -> palette.primaryBorder
                                                    isCurrent -> palette.border
                                                    else -> palette.border.copy(alpha = 0.4f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.9f)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(4.dp),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = slot.displayDay.toString(),
                                                        color = when {
                                                            !isCurrent -> palette.textMuted.copy(alpha = 0.45f)
                                                            isSelected || hasReading || isToday -> palette.text
                                                            else -> palette.textMuted
                                                        },
                                                        fontSize = 10.sp,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                    if (cell != null && cell.booksCount > 1) {
                                                        Surface(
                                                            color = palette.primarySoft,
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "+${cell.booksCount - 1}",
                                                                color = palette.primary,
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                val topBook = cell?.topBook
                                                if (hasReading && topBook != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .weight(1f)
                                                            .padding(top = 2.dp)
                                                            .clip(RoundedCornerShape(5.dp))
                                                    ) {
                                                        CompactCoverThumbnail(
                                                            book = topBook,
                                                            palette = palette,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Selected Day Novel Breakdown Card
                        if (selectedCell != null && selectedCell.dateKey != null) {
                            OpaqueSectionCard(palette = palette) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedCell.dateKey,
                                            color = palette.text,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${formatDurationShort(selectedCell.seconds)} total",
                                            color = palette.textMuted,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (selectedCell.bookEntries.isEmpty()) {
                                        Text(
                                            text = "No reading recorded on this day.",
                                            color = palette.textMuted,
                                            fontSize = 12.sp
                                        )
                                    } else {
                                        selectedCell.bookEntries.forEach { entry ->
                                            Surface(
                                                color = palette.background.copy(alpha = 0.55f),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, palette.border),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(34.dp)
                                                            .height(48.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                    ) {
                                                        CompactCoverThumbnail(
                                                            book = entry.book,
                                                            palette = palette,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = entry.book.title,
                                                            color = palette.text,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = entry.book.author,
                                                            color = palette.textMuted,
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = formatDurationShort(entry.seconds),
                                                        color = palette.primary,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                onClick = { viewYear -= 1 },
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    BfChevronLeftIcon(tint = palette.text, size = 16.dp)
                                }
                            }
                            Text(viewYear.toString(), color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Surface(
                                onClick = { viewYear += 1 },
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    BfChevronRightIcon(tint = palette.text, size = 16.dp)
                                }
                            }
                        }

                        val maxSec = (annualData.months.maxOfOrNull { it.seconds } ?: 1L).coerceAtLeast(60L)
                        OpaqueSectionCard(palette = palette) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                annualData.months.forEach { m ->
                                    val fraction = (m.seconds.toFloat() / maxSec.toFloat()).coerceIn(0.06f, 1f)
                                    Column(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.72f)
                                                .weight(1f),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(if (m.seconds > 0L) fraction else 0.05f)
                                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                    .background(if (m.seconds > 0L) palette.primary else palette.border)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            m.shortLabel.take(1),
                                            color = palette.textMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatBadgeCard("Year Total", formatDurationShort(annualData.totalYearSeconds), palette, Modifier.weight(1f))
                            StatBadgeCard("Best Day", annualData.bestDayKey ?: "--", palette, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

