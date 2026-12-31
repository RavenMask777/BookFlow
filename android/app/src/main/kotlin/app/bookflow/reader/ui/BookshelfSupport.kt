package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bookflow.core.common.NaturalOrderComparator
import app.bookflow.reader.BuildConfig
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.MATERIAL_UI_PRESETS
import app.bookflow.reader.data.ShelfFilter
import app.bookflow.reader.data.ShelfSortOrder
import java.util.Locale

internal data class SeriesBookGroup(
    val title: String,
    val isStandalone: Boolean,
    val books: List<LocalBookRecord>
)

internal fun formatStorageBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        safe >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
        safe >= 1024L -> String.format(Locale.US, "%.0f KB", safe / 1024.0)
        else -> "$safe B"
    }
}

internal fun sortShelfBooks(
    books: List<LocalBookRecord>,
    sortOrder: ShelfSortOrder
): List<LocalBookRecord> = when (sortOrder) {
    ShelfSortOrder.RECENT -> books.sortedWith(
        compareByDescending<LocalBookRecord> { it.lastReadAtMs }
            .thenByDescending { it.addedAtMs }
            .thenBy(NaturalOrderComparator) { it.title }
    )
    ShelfSortOrder.TITLE -> books.sortedWith(
        compareBy<LocalBookRecord, String>(NaturalOrderComparator) { it.title }
            .thenBy(NaturalOrderComparator) { it.author }
    )
    ShelfSortOrder.AUTHOR -> books.sortedWith(
        compareBy<LocalBookRecord, String>(NaturalOrderComparator) { it.author }
            .thenBy(NaturalOrderComparator) { it.title }
    )
    ShelfSortOrder.PROGRESS -> books.sortedWith(
        compareByDescending<LocalBookRecord> { it.overallPercent }
            .thenByDescending { it.lastReadAtMs }
            .thenBy(NaturalOrderComparator) { it.title }
    )
    ShelfSortOrder.SERIES -> books.sortedWith(
        compareBy<LocalBookRecord> { it.series.trim().isEmpty() }
            .thenBy(NaturalOrderComparator) { it.series.trim() }
            .thenBy(NaturalOrderComparator) { it.title }
    )
}

internal fun buildSeriesGroups(books: List<LocalBookRecord>): List<SeriesBookGroup> {
    val withSeries = linkedMapOf<String, MutableList<LocalBookRecord>>()
    val standalone = mutableListOf<LocalBookRecord>()
    books.forEach { book ->
        val name = book.series.trim()
        if (name.isEmpty()) {
            standalone.add(book)
        } else {
            val key = name.lowercase(Locale.ROOT)
            withSeries.getOrPut(key) { mutableListOf() }.add(book)
        }
    }
    val groups = withSeries.values
        .map { list ->
            SeriesBookGroup(
                title = list.first().series.trim(),
                isStandalone = false,
                books = list
            )
        }
        .sortedWith(NaturalOrderComparator.comparing { it.title })
        .toMutableList()
    if (standalone.isNotEmpty()) {
        groups.add(SeriesBookGroup(title = "Standalone Books", isStandalone = true, books = standalone))
    }
    return groups
}

@Composable
internal fun SeriesSectionHeader(
    group: SeriesBookGroup,
    palette: ResolvedUiPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = group.title.uppercase(Locale.ROOT),
            color = if (group.isStandalone) palette.textMuted else palette.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${group.books.size} ${if (group.books.size == 1) "book" else "books"}",
            color = palette.textMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
internal fun BookshelfBatchBar(
    selectedCount: Int,
    totalCount: Int,
    palette: ResolvedUiPalette,
    onSelectAllToggle: () -> Unit,
    onExportSelected: () -> Unit,
    onRemoveSelected: () -> Unit,
    onExitSelection: () -> Unit
) {
    val allSelected = totalCount > 0 && selectedCount >= totalCount
    Surface(
        color = palette.primarySoft,
        shape = RoundedCornerShape(palette.buttonRadius),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onExitSelection,
                    color = palette.surfaceCard,
                    shape = CircleShape,
                    modifier = Modifier.semantics { contentDescription = "Exit selection mode" }
                ) {
                    Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        BfCloseIcon(tint = palette.text, size = 14.dp)
                    }
                }
                Text(
                    text = "$selectedCount selected",
                    color = palette.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onSelectAllToggle,
                    color = palette.surfaceCard,
                    shape = RoundedCornerShape(palette.buttonRadius)
                ) {
                    Text(
                        text = if (allSelected) "None" else "All",
                        color = palette.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    onClick = { if (selectedCount > 0) onExportSelected() },
                    color = if (selectedCount > 0) palette.primary else palette.surfaceCard,
                    shape = RoundedCornerShape(palette.buttonRadius)
                ) {
                    Text(
                        text = "Export",
                        color = if (selectedCount > 0) palette.onPrimary else palette.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    onClick = { if (selectedCount > 0) onRemoveSelected() },
                    color = if (selectedCount > 0) palette.dangerContainer else palette.surfaceCard,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = if (selectedCount > 0) BorderStroke(1.dp, palette.dangerText.copy(alpha = 0.45f)) else palette.controlBorder
                ) {
                    Text(
                        text = "Remove",
                        color = if (selectedCount > 0) palette.dangerText else palette.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BookshelfDrawer(
    books: List<LocalBookRecord>,
    prefs: AppReaderPrefs,
    activeFilter: ShelfFilter,
    activeSort: ShelfSortOrder,
    palette: ResolvedUiPalette,
    onSelectFilter: (ShelfFilter) -> Unit,
    onSelectSort: (ShelfSortOrder) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenAppTheme: () -> Unit,
    onOpenFonts: () -> Unit,
    onOpenLibrarySettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onImportEpubClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onOpenAbout: () -> Unit,
    onDismiss: () -> Unit
) {
    val totalBytes = remember(books) { books.sumOf { it.fileSizeBytes } }
    val counts = remember(books) {
        mapOf(
            ShelfFilter.ALL to books.size,
            ShelfFilter.READING to books.count { it.overallPercent in 1..99 },
            ShelfFilter.FAVORITES to books.count { it.isFavorite },
            ShelfFilter.FINISHED to books.count { it.overallPercent >= 100 }
        )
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
            shadowElevation = if (palette.isAmoledFloat) 10.dp else 6.dp,
            border = palette.cardBorder,
            modifier = Modifier
                .fillMaxHeight()
                .width(304.dp)
                .align(Alignment.CenterStart)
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
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Start)
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                DrawerHeader(palette = palette, onDismiss = onDismiss)
                HorizontalDivider(color = palette.border)

                // Shelves
                SectionLabelText("Shelves", palette)
                OpaqueSectionCard(palette = palette) {
                    Column {
                        ShelfFilter.entries.forEachIndexed { idx, shelf ->
                            val selected = activeFilter == shelf
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (selected) palette.primarySoft else Color.Transparent)
                                    .clickable {
                                        onSelectFilter(shelf)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = shelf.label,
                                    color = if (selected) palette.primary else palette.text,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = "${counts[shelf] ?: 0}",
                                    color = if (selected) palette.primary else palette.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (idx < ShelfFilter.entries.lastIndex) HorizontalDivider(color = palette.border)
                        }
                    }
                }

                // Sort
                SectionLabelText("Sort Order", palette)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ShelfSortOrder.entries.take(3).forEach { order ->
                        DrawerSortChip(order, activeSort == order, palette, Modifier.weight(1f)) {
                            onSelectSort(order)
                            onDismiss()
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ShelfSortOrder.entries.drop(3).forEach { order ->
                        DrawerSortChip(order, activeSort == order, palette, Modifier.weight(1f)) {
                            onSelectSort(order)
                            onDismiss()
                        }
                    }
                }

                // Stats & Storage
                SectionLabelText("Library & Tools", palette)
                DrawerNavCard(
                    title = "Stats & Calendar",
                    subtitle = "Daily reading history & annual summary",
                    palette = palette,
                    icon = { BfCalendarIcon(tint = palette.primary, size = 18.dp) },
                    onClick = { onDismiss(); onOpenCalendar() }
                )
                DrawerNavCard(
                    title = "Storage",
                    subtitle = "${books.size} books · ${formatStorageBytes(totalBytes)} on device",
                    palette = palette,
                    icon = { BfSettingsIcon(tint = palette.primary, size = 18.dp) },
                    onClick = { onDismiss(); onOpenLibrarySettings() }
                )
                val presetLabel = MATERIAL_UI_PRESETS.firstOrNull { it.id == prefs.uiTheme.presetId }?.name ?: "Custom"
                DrawerNavCard(
                    title = "Theme",
                    subtitle = "${prefs.uiTheme.style.label} · $presetLabel",
                    palette = palette,
                    icon = { BfPaletteIcon(tint = palette.primary, size = 18.dp) },
                    trailing = {
                        val dotRing = if (palette.isLight) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.30f)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(11.dp).clip(CircleShape).background(palette.primary).border(0.75.dp, dotRing, CircleShape))
                            Box(Modifier.size(11.dp).clip(CircleShape).background(palette.background).border(0.75.dp, dotRing, CircleShape))
                        }
                    },
                    onClick = { onDismiss(); onOpenAppTheme() }
                )
                DrawerNavCard(
                    title = "Fonts",
                    subtitle = "${prefs.customFonts.size} custom · import & manage",
                    palette = palette,
                    icon = {
                        Text(
                            "Aa",
                            color = palette.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(20.dp), textAlign = TextAlign.Center
                        )
                    },
                    onClick = { onDismiss(); onOpenFonts() }
                )

                // Import
                SectionLabelText("Import", palette)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onDismiss(); onImportEpubClick() },
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("EPUB", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onDismiss(); onImportBackupClick() },
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceCard, contentColor = palette.text),
                        border = palette.controlBorder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Backup", color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }

                HorizontalDivider(color = palette.border)
                DrawerNavCard(
                    title = "Help",
                    subtitle = "Gestures, editing & offline guide",
                    palette = palette,
                    icon = { BfInfoIcon(tint = palette.primary, size = 18.dp) },
                    onClick = { onDismiss(); onOpenHelp() }
                )
                DrawerNavCard(
                    title = "About",
                    subtitle = "BookFlow v${BuildConfig.VERSION_NAME} · Licenses, info & reports",
                    palette = palette,
                    icon = { BfInfoIcon(tint = palette.textMuted, size = 18.dp) },
                    onClick = { onDismiss(); onOpenAbout() }
                )
            }
        }
    }
}

@Composable
private fun DrawerHeader(palette: ResolvedUiPalette, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = palette.surfaceCard,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = palette.controlElevation,
                border = palette.controlBorder
            ) {
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    AppLogoMark(modifier = Modifier.size(24.dp), tint = palette.primary)
                }
            }
            Column {
                Text("BookFlow", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("v${BuildConfig.VERSION_NAME} Native Reader", color = palette.textMuted, fontSize = 12.sp)
            }
        }
        Surface(
            onClick = onDismiss,
            color = palette.surfaceCard,
            shape = RoundedCornerShape(8.dp),
            shadowElevation = palette.controlElevation,
            border = palette.controlBorder,
            modifier = Modifier.semantics { contentDescription = "Close navigation drawer" }
        ) {
            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                BfCloseIcon(tint = palette.textMuted, size = 16.dp)
            }
        }
    }
}

@Composable
private fun DrawerSortChip(
    order: ShelfSortOrder,
    selected: Boolean,
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) palette.primarySoft else palette.surfaceCard,
        shape = RoundedCornerShape(palette.buttonRadius),
        shadowElevation = palette.controlElevation,
        border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
        modifier = modifier
    ) {
        Text(
            text = order.label,
            color = if (selected) palette.primary else palette.text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun DrawerNavCard(
    title: String,
    subtitle: String,
    palette: ResolvedUiPalette,
    icon: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = palette.surfaceCard,
        shape = RoundedCornerShape(palette.buttonRadius),
        shadowElevation = palette.cardElevation,
        border = palette.cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                icon()
                Column {
                    Text(title, color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            trailing?.invoke()
        }
    }
}

@Composable
internal fun BatchRemoveConfirmDialog(
    count: Int,
    palette: ResolvedUiPalette,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            shadowElevation = if (palette.isAmoledFloat) 10.dp else 6.dp,
            border = palette.cardBorder
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Remove $count ${if (count == 1) "book" else "books"}?",
                    color = palette.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Selected EPUB copies, bookmarks, highlights, and paragraph edits will be removed from this device.",
                    color = palette.textMuted,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceCard, contentColor = palette.text),
                        border = palette.controlBorder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = palette.text)
                    }
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Remove", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickHelpDialog(
    palette: ResolvedUiPalette,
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
                    Text("Quick Guide", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        onClick = onDismiss,
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(8.dp),
                        border = palette.controlBorder,
                        modifier = Modifier.semantics { contentDescription = "Close quick guide" }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HelpEntry("Reading Controls", "Tap center to toggle menus, left/right to turn pages, or customize the 3×3 grid under Reader Options → Gestures.", palette)
                    HelpEntry("Edge Swipes", "Slide vertically along the left edge for brightness and the right edge for font size.", palette)
                    HelpEntry("Typography & Condense", "Map individual book font roles under Visual → Font Family, and adjust Condense (75%–125%) for denser or airier lines across any typeface.", palette)
                    HelpEntry("Highlights, Glossary & Edits", "Select prose to highlight, add notes, save glossary replacements, or edit paragraphs non-destructively and export a clean EPUB.", palette)
                    HelpEntry("Library Management", "Use the Select button or long-press any book to batch export a reading backup or remove multiple books at once.", palette)
                    HelpEntry("Strict Offline Privacy", "BookFlow declares zero network permissions. Books, edits, and crash reports stay solely on your device.", palette)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun HelpEntry(title: String, body: String, palette: ResolvedUiPalette) {
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = palette.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}
