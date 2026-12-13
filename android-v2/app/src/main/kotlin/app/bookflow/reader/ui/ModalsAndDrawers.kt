package app.bookflow.reader.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.HighlightStyle
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.MATERIAL_UI_PRESETS
import app.bookflow.reader.data.UiColors
import app.bookflow.reader.data.UiStyleMode
import app.bookflow.reader.data.UiThemeConfig
import app.bookflow.reader.data.buildAnnualReadingSummary
import app.bookflow.reader.data.buildReadingCalendarMonth
import app.bookflow.reader.data.formatDurationShort
import app.bookflow.reader.data.hexToHsv
import app.bookflow.reader.data.hsvToHex
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.parseHexColorInt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import app.bookflow.reader.style.BundledFontCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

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
                            Text("Export EPUB Copy (Glossary)", color = palette.primary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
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
    annotations: List<app.bookflow.reader.data.AnnotationRecord>,
    imagePaths: List<String>,
    readImageBytes: suspend (String) -> ByteArray?,
    palette: ResolvedUiPalette,
    initialTab: Int = 0,
    onSelectTocHref: (String) -> Unit,
    onSelectSpineIndex: (Int) -> Unit,
    onSelectBookmark: (BookmarkRecord) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onSelectAnnotation: (app.bookflow.reader.data.AnnotationRecord) -> Unit,
    onEditAnnotation: (app.bookflow.reader.data.AnnotationRecord) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onOpenImageGallery: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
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
                .fillMaxWidth(0.88f)
                .align(Alignment.CenterEnd)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.End)
                    )
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .only(WindowInsetsSides.Bottom)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(bookTitle, color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${spine.size} ch · ${bookmarks.size} marks · ${annotations.size} notes · ${imagePaths.size} imgs",
                            color = palette.textMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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

                // 4-Tab Bar: Contents | Bookmarks | Notes | Images
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        0 to "Contents",
                        1 to "Marks (${bookmarks.size})",
                        2 to "Notes (${annotations.size})",
                        3 to "Images"
                    ).forEach { (tabIdx, label) ->
                        val selected = activeTab == tabIdx
                        Surface(
                            onClick = { activeTab = tabIdx },
                            color = if (selected) palette.primarySoft else palette.surfaceCard,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                label,
                                color = if (selected) palette.primary else palette.textMuted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp)
                            )
                        }
                    }
                    if (activeTab == 0) {
                        Surface(
                            onClick = { reverseOrder = !reverseOrder },
                            color = if (reverseOrder) palette.primarySoft else palette.surfaceCard,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, if (reverseOrder) palette.primaryBorder else palette.border)
                        ) {
                            Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                BfSwapVertIcon(tint = if (reverseOrder) palette.primary else palette.textMuted, size = 14.dp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = palette.border)

                when (activeTab) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.padding(
                                                start = (10 + entry.level * 12).dp,
                                                end = 10.dp,
                                                top = 8.dp,
                                                bottom = 8.dp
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
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (bookmarks.isEmpty()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No bookmarks in this book yet.\nTap the bookmark icon in the top bar while reading.",
                                    color = palette.textMuted,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    "${bm.chapterTitle} · Page ${bm.pageIndex + 1}",
                                                    color = palette.primary,
                                                    fontSize = 11.5.sp,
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
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onDeleteBookmark(bm.id) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BfTrashIcon(tint = Color(0xFFF87171), size = 14.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (annotations.isEmpty()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No highlights or notes yet.\nLong-press any text while reading to highlight or add a note.",
                                    color = palette.textMuted,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                items(annotations, key = { it.id }) { ann ->
                                    Surface(
                                        onClick = {
                                            onSelectAnnotation(ann)
                                            onDismiss()
                                        },
                                        color = palette.surfaceCard,
                                        shape = RoundedCornerShape(palette.buttonRadius),
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(parseHexColorInt(ann.colorHex)))
                                                    )
                                                    Text(
                                                        "${ann.chapterTitle} · ${ann.style.label}",
                                                        color = palette.primary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .clickable { onEditAnnotation(ann) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        BfNoteIcon(tint = palette.textMuted, size = 13.dp)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .clickable { onDeleteAnnotation(ann.id) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        BfTrashIcon(tint = Color(0xFFF87171), size = 13.dp)
                                                    }
                                                }
                                            }
                                            Text(
                                                "\"${ann.quoteExact}\"",
                                                color = palette.text,
                                                fontSize = 11.5.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (ann.note.isNotBlank()) {
                                                Surface(
                                                    color = palette.surfaceInput,
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        ann.note,
                                                        color = palette.textMuted,
                                                        fontSize = 11.sp,
                                                        modifier = Modifier.padding(7.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (imagePaths.isEmpty()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No embedded images found in this EPUB.",
                                    color = palette.textMuted,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${imagePaths.size} illustrations & assets",
                                        color = palette.textMuted,
                                        fontSize = 11.sp
                                    )
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            onOpenImageGallery(-1)
                                        },
                                        color = palette.primarySoft,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.primaryBorder)
                                    ) {
                                        Text(
                                            "Open Gallery",
                                            color = palette.primary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                LazyColumn(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    contentPadding = PaddingValues(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(imagePaths.indices.toList().chunked(2)) { pairIndices ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pairIndices.forEach { idx ->
                                                val imgPath = imagePaths[idx]
                                                Surface(
                                                    onClick = {
                                                        onDismiss()
                                                        onOpenImageGallery(idx)
                                                    },
                                                    color = palette.surfaceCard,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, palette.border),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        EpubLazyThumbnail(
                                                            path = imgPath,
                                                            readImageBytes = readImageBytes,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(108.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(palette.surfaceInput)
                                                        )
                                                        Text(
                                                            imgPath.substringAfterLast('/'),
                                                            color = palette.textMuted,
                                                            fontSize = 10.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (pairIndices.size == 1) Spacer(modifier = Modifier.weight(1f))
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
private fun EpubLazyThumbnail(
    path: String,
    readImageBytes: suspend (String) -> ByteArray?,
    modifier: Modifier = Modifier
) {
    val isSvg = remember(path) { path.substringAfterLast('.', "").equals("svg", ignoreCase = true) }
    val bmpState = produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, path) {
        if (isSvg) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val bytes = readImageBytes(path) ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 480) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    val bmp = bmpState.value
    when {
        isSvg -> Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("SVG", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        bmp != null -> Image(
            bitmap = bmp,
            contentDescription = path,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        else -> Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Loading", color = Color.Gray, fontSize = 10.sp)
        }
    }
}

@Composable
fun HsvColorPickerDialog(
    title: String,
    initialHex: String,
    palette: ResolvedUiPalette,
    onApplyHex: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHsv = remember(initialHex) { hexToHsv(initialHex) }
    var hue by remember(initialHex) { mutableFloatStateOf(initialHsv.first) }
    var sat by remember(initialHex) { mutableFloatStateOf(initialHsv.second) }
    var value by remember(initialHex) { mutableFloatStateOf(initialHsv.third) }
    var hexDraft by remember(initialHex) { mutableStateOf(normalizeHex(initialHex, "#38BDF8")) }

    val currentHex = hsvToHex(hue, sat, value)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(parseHexColorInt(currentHex)))
                        )
                        Text(currentHex, color = palette.primary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                // 2D Saturation / Value Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                sat = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                value = (1f - pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                                hexDraft = hsvToHex(hue, sat, value)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                value = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                hexDraft = hsvToHex(hue, sat, value)
                            }
                        }
                ) {
                    val pureHueColor = Color(parseHexColorInt(hsvToHex(hue, 1f, 1f)))
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.White, pureHueColor)
                        )
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black)
                        )
                    )
                    val cx = sat * size.width
                    val cy = (1f - value) * size.height
                    drawCircle(
                        color = Color.White,
                        radius = 8.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                // Hue Spectrum Bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                                hexDraft = hsvToHex(hue, sat, value)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                                hexDraft = hsvToHex(hue, sat, value)
                            }
                        }
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFF0000),
                                Color(0xFFFFFF00),
                                Color(0xFF00FF00),
                                Color(0xFF00FFFF),
                                Color(0xFF0000FF),
                                Color(0xFFFF00FF),
                                Color(0xFFFF0000)
                            )
                        )
                    )
                    val hx = (hue / 360f) * size.width
                    drawRect(
                        color = Color.White,
                        topLeft = Offset((hx - 2.dp.toPx()).coerceAtLeast(0f), 0f),
                        size = Size(4.dp.toPx(), size.height)
                    )
                }

                // Hex input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Hex Code", color = palette.textMuted, fontSize = 12.sp)
                    Surface(
                        color = palette.surfaceInput,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        BasicTextField(
                            value = hexDraft,
                            onValueChange = { raw ->
                                hexDraft = raw.take(7)
                                val parsed = normalizeHex(raw, "")
                                if (parsed.isNotEmpty()) {
                                    val hsv = app.bookflow.reader.data.hexToHsv(parsed)
                                    hue = hsv.first
                                    sat = hsv.second
                                    value = hsv.third
                                }
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.width(100.dp).padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = palette.textMuted)
                    }
                    Button(
                        onClick = { onApplyHex(currentHex) },
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Color", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun NoteEditorDialog(
    initialQuote: String,
    initialNote: String,
    initialColorHex: String,
    initialStyle: app.bookflow.reader.data.HighlightStyle,
    isExisting: Boolean,
    palette: ResolvedUiPalette,
    onSave: (colorHex: String, style: app.bookflow.reader.data.HighlightStyle, note: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var noteText by remember(initialNote) { mutableStateOf(initialNote) }
    var colorHex by remember(initialColorHex) { mutableStateOf(initialColorHex) }
    var style by remember(initialStyle) { mutableStateOf(initialStyle) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (isExisting) "Edit Highlight & Note" else "Add Note & Highlight", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Surface(
                    color = palette.surfaceCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(parseHexColorInt(colorHex)).copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "\"$initialQuote\"",
                        color = palette.text,
                        fontSize = 12.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("#FACC15", "#38BDF8", "#34D399", "#FB7185", "#C084FC", "#FB923C").forEach { sw ->
                        val sel = colorHex.equals(sw, ignoreCase = true)
                        Surface(
                            onClick = { colorHex = sw },
                            color = Color(parseHexColorInt(sw)),
                            shape = CircleShape,
                            border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) palette.text else palette.border),
                            modifier = Modifier.size(24.dp)
                        ) {}
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    app.bookflow.reader.data.HighlightStyle.entries.forEach { st ->
                        val sel = style == st
                        Surface(
                            onClick = { style = st },
                            color = if (sel) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (sel) palette.primaryBorder else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(st.label, color = if (sel) palette.primary else palette.textMuted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                        }
                    }
                }

                Surface(
                    color = palette.surfaceInput,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp, max = 140.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        if (noteText.isEmpty()) {
                            Text("Write your thoughts or study note (optional)...", color = palette.textMuted, fontSize = 12.sp)
                        }
                        BasicTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            textStyle = TextStyle(color = palette.text, fontSize = 12.5.sp),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.5f))
                        ) {
                            Text("Delete", color = Color(0xFFF87171), fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = palette.textMuted, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onSave(colorHex, style, noteText.trim()) },
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun GlossaryDrawer(
    bookId: String?,
    prefillOriginal: String = "",
    rules: List<app.bookflow.reader.data.GlossaryRuleRecord>,
    palette: ResolvedUiPalette,
    onAddRule: (original: String, replacement: String, caseSensitive: Boolean, wholeWord: Boolean, global: Boolean) -> Unit,
    onEditRule: (ruleId: String, original: String, replacement: String, caseSensitive: Boolean, wholeWord: Boolean, global: Boolean) -> Unit,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onExportModifiedEpub: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var editingRuleId by remember { mutableStateOf<String?>(null) }
    var origDraft by remember(prefillOriginal) { mutableStateOf(prefillOriginal) }
    var replDraft by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var wholeWord by remember { mutableStateOf(true) }
    var isGlobal by remember { mutableStateOf(bookId == null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 670.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Term & Name Replacement", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Non-destructive live glossary across chapters & search", color = palette.textMuted, fontSize = 10.5.sp)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OpaqueSectionCard(palette = palette) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = palette.surfaceInput,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                                        if (origDraft.isEmpty()) Text("Original term...", color = palette.textMuted, fontSize = 11.5.sp)
                                        BasicTextField(
                                            value = origDraft,
                                            onValueChange = { origDraft = it },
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
                                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                                        if (replDraft.isEmpty()) Text("Replace with...", color = palette.textMuted, fontSize = 11.5.sp)
                                        BasicTextField(
                                            value = replDraft,
                                            onValueChange = { replDraft = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                                            cursorBrush = SolidColor(palette.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        onClick = { wholeWord = !wholeWord },
                                        color = if (wholeWord) palette.primarySoft else palette.surfaceInput,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, if (wholeWord) palette.primaryBorder else palette.border)
                                    ) {
                                        Text(
                                            if (wholeWord) "Whole Word" else "Substring",
                                            color = if (wholeWord) palette.primary else palette.textMuted,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { caseSensitive = !caseSensitive },
                                        color = if (caseSensitive) palette.primarySoft else palette.surfaceInput,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, if (caseSensitive) palette.primaryBorder else palette.border)
                                    ) {
                                        Text(
                                            "Match Case",
                                            color = if (caseSensitive) palette.primary else palette.textMuted,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                    if (bookId != null) {
                                        Surface(
                                            onClick = { isGlobal = !isGlobal },
                                            color = if (isGlobal) palette.primarySoft else palette.surfaceInput,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, if (isGlobal) palette.primaryBorder else palette.border)
                                        ) {
                                            Text(
                                                if (isGlobal) "All Books" else "This Book",
                                                color = if (isGlobal) palette.primary else palette.textMuted,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (editingRuleId != null) {
                                        OutlinedButton(
                                            onClick = {
                                                editingRuleId = null
                                                origDraft = ""
                                                replDraft = ""
                                                caseSensitive = false
                                                wholeWord = true
                                                isGlobal = bookId == null
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.border),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text("Cancel", color = palette.textMuted, fontSize = 10.5.sp)
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (origDraft.isNotBlank() && replDraft.isNotBlank()) {
                                                val activeEditId = editingRuleId
                                                if (activeEditId != null) {
                                                    onEditRule(
                                                        activeEditId,
                                                        origDraft.trim(),
                                                        replDraft.trim(),
                                                        caseSensitive,
                                                        wholeWord,
                                                        isGlobal
                                                    )
                                                    editingRuleId = null
                                                } else {
                                                    onAddRule(
                                                        origDraft.trim(),
                                                        replDraft.trim(),
                                                        caseSensitive,
                                                        wholeWord,
                                                        isGlobal
                                                    )
                                                }
                                                origDraft = ""
                                                replDraft = ""
                                            }
                                        },
                                        enabled = origDraft.isNotBlank() && replDraft.isNotBlank(),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            if (editingRuleId != null) "Save" else "+ Add",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val scoped = remember(rules, bookId) {
                        rules.filter { it.bookId == null || it.bookId == bookId }
                    }
                    if (scoped.isEmpty()) {
                        Text(
                            "No glossary rules yet. Add character/place name replacements above.",
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(scoped, key = { it.id }) { rule ->
                                val isBeingEdited = editingRuleId == rule.id
                                Surface(
                                    color = if (isBeingEdited) palette.primarySoft else palette.surfaceCard,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isBeingEdited) palette.primaryBorder else palette.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${rule.originalTerm}  ->  ${rule.replacementTerm}",
                                                color = if (rule.enabled) palette.text else palette.textMuted,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                (if (rule.bookId == null) "Global" else "This Book") +
                                                    (if (rule.wholeWord) " · Whole Word" else " · Substring") +
                                                    (if (rule.caseSensitive) " · Case-Sensitive" else ""),
                                                color = palette.textMuted,
                                                fontSize = 10.sp
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            AppToggleSwitch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id) }, palette = palette)
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        editingRuleId = rule.id
                                                        origDraft = rule.originalTerm
                                                        replDraft = rule.replacementTerm
                                                        caseSensitive = rule.caseSensitive
                                                        wholeWord = rule.wholeWord
                                                        isGlobal = rule.bookId == null
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BfNoteIcon(tint = palette.textMuted, size = 14.dp)
                                            }
                                            Box(
                                                modifier = Modifier.size(28.dp).clip(CircleShape).clickable {
                                                    if (editingRuleId == rule.id) editingRuleId = null
                                                    onDeleteRule(rule.id)
                                                },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BfTrashIcon(tint = Color(0xFFF87171), size = 14.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (onExportModifiedEpub != null && bookId != null) {
                        HorizontalDivider(color = palette.border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Creates a modified EPUB copy. Original stays untouched.",
                                color = palette.textMuted,
                                fontSize = 10.sp,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Button(
                                onClick = onExportModifiedEpub,
                                enabled = scoped.any { it.enabled },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                BfUploadIcon(tint = palette.onPrimary, size = 14.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export EPUB Copy", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatImageByteCount(bytes: Int): String {
    if (bytes <= 0) return "0 B"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    return String.format(Locale.US, "%.2f MB", kb / 1024.0)
}

@Composable
fun ImageGalleryModal(
    bookTitle: String,
    imagePaths: List<String>,
    initialIndex: Int,
    palette: ResolvedUiPalette,
    readImageBytes: suspend (String) -> ByteArray?,
    onSaveImage: (fileName: String, bytes: ByteArray) -> Unit,
    onShareImage: (fileName: String, bytes: ByteArray) -> Unit,
    onExportAllImages: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val pageSize = 16
    val totalPages = ((imagePaths.size - 1).coerceAtLeast(0) / pageSize) + 1
    var selectedIndex by remember(initialIndex, imagePaths.size) {
        mutableStateOf(if (initialIndex in imagePaths.indices) initialIndex else null)
    }
    var page by remember(initialIndex) {
        mutableIntStateOf(if (initialIndex in imagePaths.indices) initialIndex / pageSize else 0)
    }
    val clampedPage = page.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val visibleStart = clampedPage * pageSize
    val visiblePaths = remember(imagePaths, clampedPage) {
        imagePaths.drop(visibleStart).take(pageSize)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 700.dp)
        ) {
            val activeIdx = selectedIndex
            if (activeIdx == null) {
                // Paginated 16/page Grid View (v1.6.0 parity)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("EPUB Illustration Gallery", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "$bookTitle · ${imagePaths.size} extracted visual assets",
                                color = palette.textMuted,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (imagePaths.isNotEmpty()) {
                                Button(
                                    onClick = onExportAllImages,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    BfImportIcon(tint = palette.onPrimary, size = 14.dp)
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Export All", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                                Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                    BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border)

                    if (imagePaths.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                            Text("No embedded images found in this EPUB.", color = palette.textMuted, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(visiblePaths.indices.toList().chunked(2)) { pairOffsets ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pairOffsets.forEach { offset ->
                                        val globalIdx = visibleStart + offset
                                        val path = visiblePaths[offset]
                                        val fileName = path.substringAfterLast('/')
                                        Surface(
                                            onClick = { selectedIndex = globalIdx },
                                            color = palette.surfaceCard,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, palette.border),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                EpubLazyThumbnail(
                                                    path = path,
                                                    readImageBytes = readImageBytes,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(118.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(palette.surfaceInput)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        fileName,
                                                        color = palette.text,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                scope.launch {
                                                                    val bytes = withContext(Dispatchers.IO) { readImageBytes(path) }
                                                                    if (bytes != null && bytes.isNotEmpty()) {
                                                                        onSaveImage(fileName, bytes)
                                                                    }
                                                                }
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        BfImportIcon(tint = palette.primary, size = 13.dp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (pairOffsets.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        if (totalPages > 1) {
                            HorizontalDivider(color = palette.border)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { if (clampedPage > 0) page = clampedPage - 1 },
                                    enabled = clampedPage > 0,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    BfChevronLeftIcon(tint = palette.text, size = 14.dp)
                                    Text("Prev", color = palette.text, fontSize = 11.sp)
                                }
                                Text(
                                    "Page ${clampedPage + 1} / $totalPages",
                                    color = palette.textMuted,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                                OutlinedButton(
                                    onClick = { if (clampedPage + 1 < totalPages) page = clampedPage + 1 },
                                    enabled = clampedPage + 1 < totalPages,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("Next", color = palette.text, fontSize = 11.sp)
                                    BfChevronRightIcon(tint = palette.text, size = 14.dp)
                                }
                            }
                        }
                    }
                }
            } else {
                // Fullscreen Lightbox View with Metadata, Share & Lossless Save
                val path = imagePaths[activeIdx]
                val fileName = path.substringAfterLast('/')
                val isSvg = remember(path) { path.substringAfterLast('.', "").equals("svg", ignoreCase = true) }
                val assetState = produceState<Triple<ByteArray?, androidx.compose.ui.graphics.ImageBitmap?, Pair<Int, Int>>?>(
                    initialValue = null,
                    path
                ) {
                    value = withContext(Dispatchers.IO) {
                        val bytes = readImageBytes(path) ?: return@withContext Triple(null, null, 0 to 0)
                        if (isSvg || bytes.isEmpty()) {
                            return@withContext Triple(bytes, null, 0 to 0)
                        }
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        val origW = bounds.outWidth.coerceAtLeast(0)
                        val origH = bounds.outHeight.coerceAtLeast(0)
                        var sample = 1
                        val maxDim = maxOf(origW, origH)
                        while (maxDim / sample > 2048) {
                            sample *= 2
                        }
                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                        val bmp = runCatching {
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
                        }.getOrNull()
                        Triple(bytes, bmp, origW to origH)
                    }
                }
                val bytes = assetState.value?.first
                val bmp = assetState.value?.second
                val dims = assetState.value?.third ?: (0 to 0)

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    page = activeIdx / pageSize
                                    selectedIndex = null
                                },
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    BfGridIcon(tint = palette.text, size = 14.dp)
                                    Text("Grid", color = palette.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Text(
                                "Image ${activeIdx + 1} of ${imagePaths.size}",
                                color = palette.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                            Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border)

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surfaceInput),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                assetState.value == null -> Text("Loading image...", color = palette.textMuted, fontSize = 12.sp)
                                isSvg -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("SVG Vector Graphic", color = palette.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Tap Save or Share to export lossless SVG", color = palette.textMuted, fontSize = 11.sp)
                                }
                                bmp != null -> Image(
                                    bitmap = bmp,
                                    contentDescription = path,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(6.dp)
                                )
                                else -> Text("Unable to decode image", color = palette.textMuted, fontSize = 12.sp)
                            }
                        }

                        // Image metadata (dimensions, file size, archive path)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(fileName, color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val dimStr = when {
                                isSvg -> "Vector SVG"
                                dims.first > 0 && dims.second > 0 -> "${dims.first} × ${dims.second} px"
                                else -> "Image"
                            }
                            val sizeStr = formatImageByteCount(bytes?.size ?: 0)
                            Text(
                                "$dimStr · $sizeStr · $path",
                                color = palette.textMuted,
                                fontSize = 10.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (activeIdx > 0) selectedIndex = activeIdx - 1 },
                                enabled = activeIdx > 0,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                BfChevronLeftIcon(tint = palette.text, size = 15.dp)
                            }
                            OutlinedButton(
                                onClick = { if (bytes != null && bytes.isNotEmpty()) onShareImage(fileName, bytes) },
                                enabled = bytes != null && bytes.isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                BfShareIcon(tint = palette.text, size = 14.dp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Share", color = palette.text, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                            }
                            Button(
                                onClick = { if (bytes != null && bytes.isNotEmpty()) onSaveImage(fileName, bytes) },
                                enabled = bytes != null && bytes.isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                BfImportIcon(tint = palette.onPrimary, size = 14.dp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Save", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { if (activeIdx + 1 < imagePaths.size) selectedIndex = activeIdx + 1 },
                                enabled = activeIdx + 1 < imagePaths.size,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                BfChevronRightIcon(tint = palette.text, size = 15.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuoteShareModal(
    quote: String,
    bookTitle: String,
    author: String,
    chapterTitle: String,
    bgHex: String,
    textHex: String,
    accentHex: String,
    palette: ResolvedUiPalette,
    onSaveQuoteCard: () -> Unit,
    onShareText: () -> Unit,
    onDismiss: () -> Unit
) {
    val cardBg = Color(parseHexColorInt(bgHex))
    val cardFg = Color(parseHexColorInt(textHex))
    val cardAcc = Color(parseHexColorInt(accentHex))

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Share Reading Quote", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                        }
                    }
                }

                // Styled Quote Card Preview
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, cardAcc.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.width(32.dp).height(3.dp).background(cardAcc))
                        Text(
                            text = "\"$quote\"",
                            color = cardFg,
                            fontSize = 15.sp,
                            lineHeight = 23.sp
                        )
                        HorizontalDivider(color = cardAcc.copy(alpha = 0.3f))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(bookTitle, color = cardAcc, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$author · $chapterTitle", color = cardFg.copy(alpha = 0.72f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSaveQuoteCard,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        BfImageIcon(tint = palette.text, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Card PNG", color = palette.text, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onShareText,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        BfShareIcon(tint = palette.onPrimary, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Text", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun FootnotePopupModal(
    label: String,
    bodyText: String,
    palette: ResolvedUiPalette,
    onJumpToSource: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.text,
        textContentColor = palette.text,
        title = { Text("Footnote · $label", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                text = bodyText.ifBlank { "No inline preview available for this reference." },
                fontSize = 13.sp,
                lineHeight = 20.sp,
                modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.textMuted)
            }
        },
        confirmButton = {
            TextButton(onClick = onJumpToSource) {
                Text("Jump to Note", color = palette.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun DictionaryLookupDialog(
    term: String,
    chapterOccurrences: Int,
    preferredAppLabel: String,
    palette: ResolvedUiPalette,
    onSearchInBook: () -> Unit,
    onAddGlossary: () -> Unit,
    onLaunchExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val cleaned = term.trim()
    val wordCount = cleaned.split(Regex("\\s+")).count { it.isNotBlank() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.90f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BfDictionaryIcon(tint = palette.primary, size = 18.dp)
                        Text("Offline Term Lookup", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 14.dp)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)
                Text("\"$cleaned\"", color = palette.primary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "$wordCount ${if (wordCount == 1) "word" else "words"} · ${cleaned.length} chars · $chapterOccurrences match${if (chapterOccurrences == 1) "" else "es"} in current chapter",
                    color = palette.textMuted,
                    fontSize = 12.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSearchInBook,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BfSearchIcon(tint = palette.onPrimary, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Find All Occurrences in Book", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onAddGlossary,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Replace Term via Glossary", color = palette.text, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onLaunchExternal,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send to $preferredAppLabel", color = palette.primary, fontSize = 12.sp)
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

