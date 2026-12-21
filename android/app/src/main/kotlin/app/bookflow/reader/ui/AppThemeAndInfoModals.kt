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
    onUpdateMetadata: (category: String, series: String, tags: List<String>) -> Unit = { _, _, _ -> },
    onExportModifiedEpub: (() -> Unit)? = null,
    onRemoveBook: () -> Unit,
    onDismiss: () -> Unit
) {
    var categoryDraft by remember(book.id, book.category) { mutableStateOf(book.category) }
    var seriesDraft by remember(book.id, book.series) { mutableStateOf(book.series) }
    var tagsDraft by remember(book.id, book.tags) { mutableStateOf(book.tags.joinToString(", ")) }
    var metadataSavedFlash by remember(book.id) { mutableStateOf(false) }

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
                                            "Favorite",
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

                    // Library Organization (Category / Series / Tags)
                    OpaqueSectionCard(palette = palette) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionLabelText("Library Organization", palette)
                                if (metadataSavedFlash) {
                                    Text("Saved", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = palette.surfaceInput,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp), contentAlignment = Alignment.CenterStart) {
                                        if (categoryDraft.isEmpty()) Text("Category (e.g. Fantasy)", color = palette.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        BasicTextField(
                                            value = categoryDraft,
                                            onValueChange = { categoryDraft = it; metadataSavedFlash = false },
                                            singleLine = true,
                                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                                            cursorBrush = SolidColor(palette.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Surface(
                                    color = palette.surfaceInput,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp), contentAlignment = Alignment.CenterStart) {
                                        if (seriesDraft.isEmpty()) Text("Series / Volume", color = palette.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        BasicTextField(
                                            value = seriesDraft,
                                            onValueChange = { seriesDraft = it; metadataSavedFlash = false },
                                            singleLine = true,
                                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                                            cursorBrush = SolidColor(palette.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = palette.surfaceInput,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth().height(38.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp), contentAlignment = Alignment.CenterStart) {
                                    if (tagsDraft.isEmpty()) Text("Tags (comma-separated, e.g. isekai, litrpg)", color = palette.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    BasicTextField(
                                        value = tagsDraft,
                                        onValueChange = { tagsDraft = it; metadataSavedFlash = false },
                                        singleLine = true,
                                        textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                                        cursorBrush = SolidColor(palette.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = {
                                        val parsedTags = tagsDraft.split(',')
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                            .distinct()
                                        onUpdateMetadata(categoryDraft.trim(), seriesDraft.trim(), parsedTags)
                                        metadataSavedFlash = true
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primarySoft,
                                        contentColor = palette.primary
                                    ),
                                    border = BorderStroke(1.dp, palette.primaryBorder),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Save Metadata", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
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

                    if (onExportModifiedEpub != null) {
                        OutlinedButton(
                            onClick = onExportModifiedEpub,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, palette.primaryBorder),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            BfUploadIcon(tint = palette.primary, size = 15.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export EPUB Copy (Edits)", color = palette.primary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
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

    if (coverBitmap != null) {
        Image(
            bitmap = coverBitmap!!,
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

@Composable
fun LibrarySettingsModal(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    isDebugBuild: Boolean = false,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onRunLegacyMigration: () -> Unit,
    onToggleDeveloperHud: (Boolean) -> Unit,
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
                .heightIn(max = 620.dp)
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
                        BfSettingsIcon(tint = palette.primary, size = 18.dp)
                        Text("Settings", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionLabelText("Library Backup & Migration", palette)
                    OpaqueSectionCard(palette = palette) {
                        Column {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onExportBackupClick()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text("Export Reading Backup (.json)", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text("Save reading progress, ratings, bookmarks & glossary rules", color = palette.textMuted, fontSize = 11.sp)
                            }
                            HorizontalDivider(color = palette.border)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onImportBackupClick()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text("Restore Backup (.json)", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text("Merge saved progress, annotations & settings", color = palette.textMuted, fontSize = 11.sp)
                            }
                            HorizontalDivider(color = palette.border)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onRunLegacyMigration()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text("Migrate v1.6.0 Library & Settings", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text("Re-check legacy IndexedDB without altering v1.6 data", color = palette.textMuted, fontSize = 11.sp)
                            }
                        }
                    }

                    if (isDebugBuild) {
                        SectionLabelText("Diagnostics (Debug)", palette)
                        OpaqueSectionCard(palette = palette) {
                            SwitchSettingRow(
                                title = "Developer Benchmark HUD",
                                subtitle = "Show frame & page-turn telemetry",
                                checked = prefs.developerBenchmarkMode,
                                onCheckedChange = onToggleDeveloperHud,
                                palette = palette
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomFontsModal(
    customFonts: List<CustomFontRecord>,
    bundledFontCount: Int,
    palette: ResolvedUiPalette,
    onImportFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onOpenFontLicenses: () -> Unit,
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
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Fonts", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${customFonts.size} imported · $bundledFontCount bundled offline fonts",
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onImportFontClick,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BfUploadIcon(tint = palette.onPrimary, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Font (.ttf, .otf, .woff, .woff2)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    SectionLabelText("Imported Fonts (${customFonts.size})", palette)
                    if (customFonts.isEmpty()) {
                        OpaqueSectionCard(palette = palette) {
                            Text(
                                "No custom fonts imported yet. Import a .ttf, .otf, .woff, or .woff2 file (up to 30 MB).",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        OpaqueSectionCard(palette = palette) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                customFonts.forEachIndexed { idx, cf ->
                                    if (idx > 0) HorizontalDivider(color = palette.border)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                cf.name,
                                                color = palette.text,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                cf.fileName,
                                                color = palette.textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeleteCustomFont(cf.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BfTrashIcon(tint = Color(0xFFF87171), size = 15.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenFontLicenses()
                        },
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Inspect $bundledFontCount Bundled OFL Fonts", color = palette.text, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutBookFlowModal(
    fontCount: Int,
    palette: ResolvedUiPalette,
    onOpenFontLicenses: () -> Unit,
    isDebugBuild: Boolean = false,
    crashReports: List<RetainedReportPair> = emptyList(),
    lowMemoryExitCount: Int = 0,
    latestHarnessReport: RetainedReportPair? = null,
    isDiagnosticsRunning: Boolean = false,
    diagnosticsSummary: String? = null,
    onRunDiagnostics: (() -> Unit)? = null,
    onShareDiagnosticFile: ((java.io.File, String) -> Unit)? = null,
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
                .heightIn(max = 560.dp)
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
                        BfInfoIcon(tint = palette.primary, size = 18.dp)
                        Text("About BookFlow", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OpaqueSectionCard(palette = palette) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    AppLogoMark(modifier = Modifier.size(32.dp), tint = palette.primary)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("BookFlow", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("Version ${BuildConfig.VERSION_NAME} · Native Android Reader", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "Strictly offline-first EPUB reader with zero network permissions.",
                                    color = palette.textMuted,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    SectionLabelText("Typography & Open Licenses", palette)
                    OpaqueSectionCard(palette = palette) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    onOpenFontLicenses()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Offline Bundled Fonts ($fontCount OFL-1.1)",
                                color = palette.text,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Inspect bundled fonts, weights & licenses",
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    SectionLabelText("Diagnostics & Crash Reports", palette)
                    OpaqueSectionCard(palette = palette) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isDebugBuild && onRunDiagnostics != null) {
                                Button(
                                    onClick = onRunDiagnostics,
                                    enabled = !isDiagnosticsRunning,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (isDiagnosticsRunning) "Running Self-Checks..." else "Run Self-Checks (Debug)",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            if (!diagnosticsSummary.isNullOrBlank()) {
                                Text(
                                    text = diagnosticsSummary,
                                    color = palette.text,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                            if (latestHarnessReport != null && onShareDiagnosticFile != null) {
                                val target = latestHarnessReport.markdownFile ?: latestHarnessReport.jsonFile
                                OutlinedButton(
                                    onClick = { onShareDiagnosticFile(target, "BookFlow Diagnostics Report") },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Share Latest Diagnostics Report", color = palette.text, fontSize = 11.5.sp)
                                }
                            }
                            if (crashReports.isEmpty()) {
                                Text(
                                    text = "No crash reports recorded.",
                                    color = palette.textMuted,
                                    fontSize = 11.sp
                                )
                            } else {
                                crashReports.forEachIndexed { idx, pair ->
                                    val shareTarget = pair.markdownFile ?: pair.jsonFile
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = pair.jsonFile.name.removeSuffix(".json"),
                                            color = palette.text,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (onShareDiagnosticFile != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    onShareDiagnosticFile(
                                                        shareTarget,
                                                        "BookFlow Crash Report #${idx + 1}"
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, palette.border)
                                            ) {
                                                Text("Share", color = palette.primary, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                            if (lowMemoryExitCount > 0) {
                                Text(
                                    text = "Last session ended: reclaimed by the system (low memory) · $lowMemoryExitCount recorded",
                                    color = palette.textMuted,
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp
                                )
                            }
                            Text(
                                text = DiagnosticReportWriter.PRIVACY_NOTICE,
                                color = palette.textMuted,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
