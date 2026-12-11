package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.SpineItem
import app.bookflow.core.model.TocEntry
import app.bookflow.reader.data.BookmarkRecord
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
import app.bookflow.reader.style.BundledFontCatalog
import java.time.LocalDate

@Composable
fun AppThemeModal(
    config: UiThemeConfig,
    palette: ResolvedUiPalette,
    onUpdateConfig: (UiThemeConfig) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                        BfPaletteIcon(tint = palette.primary, size = 19.dp)
                        Text("App Theme & UI Colors", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { onUpdateConfig(UiThemeConfig()) }) {
                            Text("Reset", color = palette.textMuted, fontSize = 12.sp)
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Done", color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Live Preview Card
                    Surface(
                        color = palette.background,
                        shape = RoundedCornerShape(palette.cardRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = palette.surfaceCard,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                            AppLogoMark(modifier = Modifier.size(19.dp), tint = palette.primary)
                                        }
                                    }
                                    Column {
                                        Text("BookFlow UI Preview", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${config.style.label} · ${if (config.isLight) "Light" else "Dark"}", color = palette.textMuted, fontSize = 11.sp)
                                    }
                                }
                                Surface(
                                    color = palette.primary,
                                    shape = RoundedCornerShape(palette.buttonRadius)
                                ) {
                                    Text(
                                        "Action",
                                        color = palette.onPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Surface(
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Sample Library Card", color = palette.text, fontSize = 12.sp)
                                    Text("72%", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 3 UI Styles
                    SectionLabelText("UI Style & Corner Geometry", palette)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UiStyleMode.entries.forEach { style ->
                            val selected = config.style == style
                            Surface(
                                onClick = { onUpdateConfig(config.copy(style = style)) },
                                color = if (selected) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        style.label,
                                        color = if (selected) palette.primary else palette.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        style.description,
                                        color = palette.textMuted,
                                        fontSize = 10.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    // 8 Material UI Palettes
                    SectionLabelText("Material Palettes (8)", palette)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MATERIAL_UI_PRESETS.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { preset ->
                                    val selected = config.presetId == preset.id
                                    Surface(
                                        onClick = {
                                            onUpdateConfig(
                                                config.copy(
                                                    presetId = preset.id,
                                                    colors = preset.colors
                                                )
                                            )
                                        },
                                        color = if (selected) palette.primarySoft else palette.surfaceCard,
                                        shape = RoundedCornerShape(palette.buttonRadius),
                                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                                Text(preset.name, color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(preset.subtitle, color = palette.textMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(parseHexColorInt(preset.colors.primary))))
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(parseHexColorInt(preset.colors.background))))
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(parseHexColorInt(preset.colors.surfaceCard))))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Custom Hex Slots
                    SectionLabelText("Custom Color Tokens", palette)
                    val colorSlots: List<Triple<String, String, (UiColors, String) -> UiColors>> = listOf(
                        Triple("Accent Primary", config.colors.primary) { c, v -> c.copy(primary = v) },
                        Triple("On Primary Text", config.colors.onPrimary) { c, v -> c.copy(onPrimary = v) },
                        Triple("App Background", config.colors.background) { c, v -> c.copy(background = v) },
                        Triple("Header / Sheet Surface", config.colors.surface) { c, v -> c.copy(surface = v) },
                        Triple("Card Surface", config.colors.surfaceCard) { c, v -> c.copy(surfaceCard = v) },
                        Triple("Body Text", config.colors.text) { c, v -> c.copy(text = v) },
                        Triple("Muted Text", config.colors.textMuted) { c, v -> c.copy(textMuted = v) },
                        Triple("Hairline Border", config.colors.border) { c, v -> c.copy(border = v) }
                    )
                    OpaqueSectionCard(palette = palette) {
                        Column {
                            colorSlots.forEachIndexed { idx, (label, hexVal, updater) ->
                                ColorHexSlotRow(
                                    label = label,
                                    hexValue = hexVal,
                                    palette = palette,
                                    onApplyHex = { newHex ->
                                        onUpdateConfig(
                                            config.copy(
                                                presetId = "custom",
                                                colors = updater(config.colors, newHex)
                                            )
                                        )
                                    }
                                )
                                if (idx < colorSlots.lastIndex) {
                                    HorizontalDivider(color = palette.border)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColorHexSlotRow(
    label: String,
    hexValue: String,
    palette: ResolvedUiPalette,
    onApplyHex: (String) -> Unit
) {
    var draft by remember(hexValue) { mutableStateOf(hexValue) }
    val quickSwatches = listOf("#38BDF8", "#818CF8", "#34D399", "#F59E0B", "#FB7185", "#0B0C10", "#181C26", "#FAFAFA", "#F4EFE6")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color(parseHexColorInt(hexValue)),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.size(20.dp)
                ) {}
                Text(label, color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Surface(
                color = palette.surfaceInput,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, palette.border)
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = { raw ->
                        draft = raw.take(7)
                        val normalized = normalizeHex(raw, "")
                        if (normalized.isNotEmpty()) {
                            onApplyHex(normalized)
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.text,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    modifier = Modifier.width(84.dp).padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickSwatches.forEach { sw ->
                Surface(
                    onClick = { onApplyHex(sw) },
                    color = Color(parseHexColorInt(sw)),
                    shape = CircleShape,
                    border = BorderStroke(
                        width = if (sw.equals(hexValue, ignoreCase = true)) 2.dp else 1.dp,
                        color = if (sw.equals(hexValue, ignoreCase = true)) palette.primary else palette.border
                    ),
                    modifier = Modifier.size(18.dp)
                ) {}
            }
        }
    }
}

@Composable
fun BookInfoModal(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    onOpenBook: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetRating: (Int) -> Unit,
    onRemoveBook: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Book Details & Stats", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        onClick = onDismiss,
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 16.dp)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(92.dp)
                                .aspectRatio(0.68f)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            BookCoverArt(book = book, palette = palette, modifier = Modifier.fillMaxSize())
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(book.title, color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Text(book.author, color = palette.textMuted, fontSize = 13.sp)
                            Text(
                                text = "${book.chapterCount} chapters · ${book.language.uppercase()} · ${(book.fileSizeBytes / 1024L).coerceAtLeast(1L)} KB",
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = onToggleFavorite,
                                    color = if (book.isFavorite) Color(0xFFF43F5E).copy(alpha = 0.16f) else palette.surfaceCard,
                                    shape = RoundedCornerShape(palette.pillRadius),
                                    border = BorderStroke(1.dp, if (book.isFavorite) Color(0xFFF43F5E) else palette.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        BfHeartIcon(
                                            tint = if (book.isFavorite) Color(0xFFF43F5E) else palette.textMuted,
                                            filled = book.isFavorite,
                                            size = 13.dp
                                        )
                                        Text(
                                            if (book.isFavorite) "Favorite" else "Favorite",
                                            color = if (book.isFavorite) Color(0xFFF43F5E) else palette.textMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Rating Stars
                    OpaqueSectionCard(palette = palette) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Personal Rating", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (star in 1..5) {
                                    val active = star <= book.rating
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clickable { onSetRating(if (book.rating == star) 0 else star) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BfStarIcon(
                                            tint = if (active) Color(0xFFF59E0B) else palette.textMuted,
                                            filled = active,
                                            size = 19.dp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Stats row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadgeCard("Progress", "${book.overallPercent}%", palette, Modifier.weight(1f))
                        StatBadgeCard("Time Read", formatDurationShort(book.readingSeconds), palette, Modifier.weight(1f))
                        StatBadgeCard("Chapter", "${book.lastChapterIndex + 1}/${book.chapterCount}", palette, Modifier.weight(1f))
                    }

                    if (book.description.isNotBlank()) {
                        OpaqueSectionCard(palette = palette) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SectionLabelText("Synopsis", palette)
                                Text(
                                    text = book.description,
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRemoveBook,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            BfTrashIcon(tint = Color(0xFFF87171), size = 15.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remove", color = Color(0xFFF87171), fontSize = 13.sp)
                        }
                        Button(
                            onClick = onOpenBook,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            ),
                            modifier = Modifier.weight(1.4f).height(44.dp)
                        ) {
                            Text(if (book.overallPercent > 0) "Continue Reading" else "Start Reading", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadgeCard(
    label: String,
    value: String,
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        color = palette.surfaceCard,
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, color = palette.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(label, color = palette.textMuted, fontSize = 10.sp)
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                        Text("Reading Calendar", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        onClick = onDismiss,
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 16.dp)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(false to "Month View", true to "By Year").forEach { (isYr, title) ->
                            val selected = showYearTab == isYr
                            Surface(
                                onClick = { showYearTab = isYr },
                                color = if (selected) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    title,
                                    color = if (selected) palette.primary else palette.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (!showYearTab) {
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
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    BfChevronLeftIcon(tint = palette.text, size = 16.dp)
                                }
                            }
                            Text(monthData.monthLabel, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    BfChevronRightIcon(tint = palette.text, size = 16.dp)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dow ->
                                Text(
                                    dow,
                                    color = palette.textMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            monthData.cells.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    for (idx in 0 until 7) {
                                        val cell = week.getOrNull(idx)
                                        if (cell == null || cell.dayOfMonth == 0) {
                                            Box(modifier = Modifier.weight(1f).height(44.dp))
                                        } else {
                                            val hasReading = cell.seconds > 0L
                                            val isToday = cell.dateKey == today.toString()
                                            Surface(
                                                color = if (hasReading) palette.primarySoft else palette.surfaceCard,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(
                                                    width = if (isToday) 1.5.dp else 1.dp,
                                                    color = when {
                                                        isToday -> palette.primary
                                                        hasReading -> palette.primaryBorder
                                                        else -> palette.border
                                                    }
                                                ),
                                                modifier = Modifier.weight(1f).height(44.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize().padding(3.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        cell.dayOfMonth.toString(),
                                                        color = if (hasReading || isToday) palette.text else palette.textMuted,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                    if (hasReading) {
                                                        Text(
                                                            "${(cell.seconds / 60L).coerceAtLeast(1L)}m",
                                                            color = palette.primary,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatBadgeCard("Month Total", formatDurationShort(monthData.totalMonthSeconds), palette, Modifier.weight(1f))
                            StatBadgeCard("Active Days", "${monthData.activeDaysCount}", palette, Modifier.weight(1f))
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

@Composable
fun TocAndBookmarksDrawer(
    bookTitle: String,
    toc: List<TocEntry>,
    spine: List<SpineItem>,
    currentChapterIndex: Int,
    bookmarks: List<BookmarkRecord>,
    palette: ResolvedUiPalette,
    initialTab: Int = 0,
    onSelectTocHref: (String) -> Unit,
    onSelectSpineIndex: (Int) -> Unit,
    onSelectBookmark: (BookmarkRecord) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var reverseOrder by remember { mutableStateOf(false) }

    val displaySpine = remember(spine, reverseOrder) {
        if (reverseOrder) spine.reversed() else spine
    }
    val displayToc = remember(toc, reverseOrder) {
        if (reverseOrder) toc.reversed() else toc
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(topStart = palette.cardRadius, bottomStart = palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.86f)
                .align(Alignment.CenterEnd)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(bookTitle, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${spine.size} chapters · ${bookmarks.size} bookmarks", color = palette.textMuted, fontSize = 11.sp)
                    }
                    Surface(
                        onClick = onDismiss,
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 16.dp)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { activeTab = 0 },
                        color = if (activeTab == 0) palette.primarySoft else palette.surfaceCard,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (activeTab == 0) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Contents",
                            color = if (activeTab == 0) palette.primary else palette.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    Surface(
                        onClick = { activeTab = 1 },
                        color = if (activeTab == 1) palette.primarySoft else palette.surfaceCard,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (activeTab == 1) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Bookmarks (${bookmarks.size})",
                            color = if (activeTab == 1) palette.primary else palette.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    if (activeTab == 0) {
                        Surface(
                            onClick = { reverseOrder = !reverseOrder },
                            color = if (reverseOrder) palette.primarySoft else palette.surfaceCard,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, if (reverseOrder) palette.primaryBorder else palette.border)
                        ) {
                            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                BfSwapVertIcon(tint = if (reverseOrder) palette.primary else palette.textMuted, size = 16.dp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = palette.border)

                if (activeTab == 0) {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (displayToc.isNotEmpty()) {
                            items(displayToc) { entry ->
                                val pathOnly = entry.href.substringBefore('#')
                                val isCurrent = spine.getOrNull(currentChapterIndex)?.href.equals(pathOnly, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        onSelectTocHref(entry.href)
                                        onDismiss()
                                    },
                                    color = if (isCurrent) palette.primarySoft else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = entry.title,
                                        color = if (isCurrent) palette.primary else palette.text,
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.padding(
                                            start = (12 + entry.level * 12).dp,
                                            end = 12.dp,
                                            top = 10.dp,
                                            bottom = 10.dp
                                        )
                                    )
                                }
                            }
                        } else {
                            items(displaySpine) { item ->
                                val isCurrent = item.index == currentChapterIndex
                                Surface(
                                    onClick = {
                                        onSelectSpineIndex(item.index)
                                        onDismiss()
                                    },
                                    color = if (isCurrent) palette.primarySoft else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.title,
                                        color = if (isCurrent) palette.primary else palette.text,
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (bookmarks.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No bookmarks in this book yet.\nTap the bookmark icon in the top bar while reading.",
                                color = palette.textMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(bookmarks, key = { it.id }) { bm ->
                                Surface(
                                    onClick = {
                                        onSelectBookmark(bm)
                                        onDismiss()
                                    },
                                    color = palette.surfaceCard,
                                    shape = RoundedCornerShape(palette.buttonRadius),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                "${bm.chapterTitle} · Page ${bm.pageIndex + 1}",
                                                color = palette.primary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (bm.snippet.isNotBlank()) {
                                                Text(
                                                    bm.snippet,
                                                    color = palette.textMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeleteBookmark(bm.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BfTrashIcon(tint = Color(0xFFF87171), size = 15.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FontLicensesDialog(
    fontManifest: List<BundledFontFamily>,
    palette: ResolvedUiPalette,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var selectedFamily by remember { mutableStateOf<BundledFontFamily?>(null) }

    if (selectedFamily != null) {
        val fam = selectedFamily!!
        val text = remember(fam.id) { BundledFontCatalog.readLicenseText(ctx, fam) }
        AlertDialog(
            onDismissRequest = { selectedFamily = null },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            textContentColor = palette.textMuted,
            title = { Text("${fam.familyName} (${fam.licenseId})") },
            text = {
                Text(
                    text = text,
                    fontSize = 11.sp,
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = { selectedFamily = null }) {
                    Text("Back", color = palette.primary)
                }
            }
        )
        return
    }

    val totalKb = fontManifest.sumOf { fam -> fam.woff2Files.sumOf { it.bytes } } / 1024
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.text,
        textContentColor = palette.textMuted,
        title = { Text("Bundled Offline Fonts (${fontManifest.size} OFL-1.1 · $totalKb KB)") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(fontManifest) { fam ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedFamily = fam }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fam.familyName, color = palette.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${fam.category} · ${fam.sourcePackage}", color = palette.textMuted, fontSize = 11.sp)
                        }
                        Text("OFL-1.1", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = palette.border)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.primary)
            }
        }
    )
}

@Composable
fun RemoveBookConfirmDialog(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.text,
        textContentColor = palette.textMuted,
        title = { Text("Remove from Library?") },
        text = {
            Text(
                "Remove \"${book.title}\" from your library?${if (book.isBuiltInCorpus) " You can reload built-in test books anytime from the drawer." else " The imported EPUB copy in app storage will also be removed."}",
                fontSize = 13.sp
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White)
            ) {
                Text("Remove")
            }
        }
    )
}

@Composable
fun ErrorDetailDialog(
    title: String,
    details: String,
    palette: ResolvedUiPalette,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.text,
        textContentColor = palette.textMuted,
        title = { Text(title) },
        text = {
            Text(
                text = details,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.primary)
            }
        }
    )
}
