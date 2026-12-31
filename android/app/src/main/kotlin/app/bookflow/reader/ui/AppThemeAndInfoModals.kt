package app.bookflow.reader.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
            shadowElevation = if (palette.isAmoledFloat) 10.dp else 6.dp,
            border = palette.cardBorder,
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
                        shadowElevation = palette.controlElevation,
                        border = palette.cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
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
                                            shadowElevation = palette.controlElevation,
                                            border = palette.controlBorder
                                        ) {
                                            Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                                AppLogoMark(modifier = Modifier.size(19.dp), tint = palette.primary)
                                            }
                                        }
                                        Column {
                                            Text("BookFlow UI Preview", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Text("${config.style.label} · ${if (palette.isLight) "Light" else "Dark"}", color = palette.textMuted, fontSize = 12.sp)
                                        }
                                    }
                                    Surface(
                                        color = palette.primary,
                                        shape = RoundedCornerShape(palette.buttonRadius),
                                        shadowElevation = palette.controlElevation
                                    ) {
                                        Text(
                                            "Action",
                                            color = palette.onPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Surface(
                                    color = palette.surfaceCard,
                                    shape = RoundedCornerShape(palette.buttonRadius),
                                    shadowElevation = palette.cardElevation,
                                    border = palette.cardBorder,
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
                    }

                    // 4 UI Styles (balanced 2x2 grid)
                    SectionLabelText("UI style", palette)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiStyleMode.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { style ->
                                    val selected = config.style == style
                                    Surface(
                                        onClick = { onUpdateConfig(config.copy(style = style)) },
                                        color = if (selected) palette.primarySoft else palette.surfaceCard,
                                        shape = RoundedCornerShape(palette.buttonRadius),
                                        shadowElevation = if (selected) palette.cardElevation else palette.controlElevation,
                                        border = if (selected) BorderStroke(1.dp, palette.primaryBorder) else palette.cardBorder,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                style.label,
                                                color = if (selected) palette.primary else palette.text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                style.description,
                                                color = palette.textMuted,
                                                fontSize = 12.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OpaqueSectionCard(palette = palette) {
                            SwitchSettingRow(
                                title = "Use wallpaper colors",
                                subtitle = "Follow Android Dynamic Color for app chrome",
                                checked = config.useDynamicColor,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig(config.copy(useDynamicColor = enabled))
                                },
                                palette = palette
                            )
                        }
                    }

                    // Color palettes (balanced 2-column grid)
                    SectionLabelText("Color palettes", palette)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MATERIAL_UI_PRESETS.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { preset ->
                                    val selected = !config.useDynamicColor && config.presetId == preset.id
                                    Surface(
                                        onClick = {
                                            onUpdateConfig(
                                                config.copy(
                                                    presetId = preset.id,
                                                    colors = preset.colors,
                                                    useDynamicColor = false
                                                )
                                            )
                                        },
                                        color = if (selected) palette.primarySoft else palette.surfaceCard,
                                        shape = RoundedCornerShape(palette.buttonRadius),
                                        shadowElevation = if (selected) palette.cardElevation else palette.controlElevation,
                                        border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                                Text(preset.name, color = if (selected) palette.primary else palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(preset.subtitle, color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                val dotRing = if (palette.isLight) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.30f)
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(parseHexColorInt(preset.colors.primary))).border(0.75.dp, dotRing, CircleShape))
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(parseHexColorInt(preset.colors.background))).border(0.75.dp, dotRing, CircleShape))
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(parseHexColorInt(preset.colors.surfaceCard))).border(0.75.dp, dotRing, CircleShape))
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
                shape = RoundedCornerShape(6.dp)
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
            shadowElevation = if (palette.isAmoledFloat) 10.dp else 6.dp,
            border = palette.cardBorder,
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
                        shape = RoundedCornerShape(8.dp),
                        border = palette.controlBorder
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
                                fontSize = 12.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = onToggleFavorite,
                                    color = if (book.isFavorite) palette.favoriteContainer else palette.surfaceCard,
                                    shape = RoundedCornerShape(palette.pillRadius),
                                    border = if (book.isFavorite) BorderStroke(1.dp, palette.favoriteText) else palette.controlBorder
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        BfHeartIcon(
                                            tint = if (book.isFavorite) palette.favoriteText else palette.textMuted,
                                            filled = book.isFavorite,
                                            size = 13.dp
                                        )
                                        Text(
                                            "Favorite",
                                            color = if (book.isFavorite) palette.favoriteText else palette.textMuted,
                                            fontSize = 12.sp,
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
                            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                for (star in 1..5) {
                                    val active = star <= book.rating
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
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
                                    Text("Saved", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = palette.surfaceInput,
                                    shape = RoundedCornerShape(8.dp),
                                    border = palette.controlBorder,
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp), contentAlignment = Alignment.CenterStart) {
                                        if (categoryDraft.isEmpty()) Text("Category (e.g. Fantasy)", color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                    border = palette.controlBorder,
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp), contentAlignment = Alignment.CenterStart) {
                                        if (seriesDraft.isEmpty()) Text("Series / Volume", color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                border = palette.controlBorder,
                                modifier = Modifier.fillMaxWidth().height(38.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp), contentAlignment = Alignment.CenterStart) {
                                    if (tagsDraft.isEmpty()) Text("Tags (comma-separated, e.g. isekai, litrpg)", color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Save Metadata", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                        Button(
                            onClick = onExportModifiedEpub,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primarySoft,
                                contentColor = palette.primary
                            ),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            BfUploadIcon(tint = palette.primary, size = 15.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export EPUB Copy (Edits)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRemoveBook,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.dangerContainer,
                                contentColor = palette.dangerText
                            ),
                            border = BorderStroke(1.dp, palette.dangerText.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            BfTrashIcon(tint = palette.dangerText, size = 15.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remove", fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
internal fun StatBadgeCard(
    label: String,
    value: String,
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        color = palette.surfaceCard,
        shape = RoundedCornerShape(palette.buttonRadius),
        shadowElevation = palette.controlElevation,
        border = palette.cardBorder,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, color = palette.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(label, color = palette.textMuted, fontSize = 12.sp)
        }
    }
}

