package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.CorpusDescriptor
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.ShelfFilter
import app.bookflow.reader.data.ShelfSortOrder
import app.bookflow.reader.data.formatDurationShort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Composable
fun BookshelfScreen(
    books: List<LocalBookRecord>,
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    isImporting: Boolean,
    onOpenBook: (LocalBookRecord) -> Unit,
    onOpenCorpus: (CorpusDescriptor) -> Unit,
    onLoadAllCorpus: () -> Unit,
    onImportEpubClick: () -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onToggleFavorite: (LocalBookRecord) -> Unit,
    onOpenBookInfo: (LocalBookRecord) -> Unit,
    onOpenBookTools: (LocalBookRecord, Int) -> Unit = { _, _ -> },
    onRequestRemoveBook: (LocalBookRecord) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenAppTheme: () -> Unit,
    onOpenFonts: () -> Unit = {},
    onOpenLibrarySettings: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenFontLicenses: () -> Unit,
    onToggleDeveloperHud: (Boolean) -> Unit,
    onChangeShelfFilter: (ShelfFilter) -> Unit = {},
    onChangeShelfSort: (ShelfSortOrder) -> Unit = {},
    onChangeShelfGroupBySeries: (Boolean) -> Unit = {},
    onChangeShelfViewMode: (Boolean) -> Unit = {},
    onBatchExportBooks: (Set<String>) -> Unit = {},
    onBatchRemoveBooks: (Set<String>) -> Unit = {},
    onRunLegacyMigration: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var filter by remember(prefs.shelfFilter) { mutableStateOf(prefs.shelfFilter) }
    var sortOrder by remember(prefs.shelfSort) { mutableStateOf(prefs.shelfSort) }
    var groupBySeries by remember(prefs.shelfGroupBySeries) { mutableStateOf(prefs.shelfGroupBySeries) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var isGridView by remember(prefs.shelfIsGridView) { mutableStateOf(prefs.shelfIsGridView) }
    var showDrawer by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchRemoveConfirm by remember { mutableStateOf(false) }

    val totalStorageBytes = remember(books) { books.sumOf { it.fileSizeBytes } }
    val availableCategories = remember(books) {
        books.mapNotNull { it.category.trim().takeIf { cat -> cat.isNotEmpty() } }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }
    val hasAnySeries = remember(books) { books.any { it.series.isNotBlank() } }

    val mostRecentBook = remember(books) {
        books.sortedWith(
            compareByDescending<LocalBookRecord> { it.lastReadAtMs }
                .thenByDescending { it.addedAtMs }
        ).firstOrNull()
    }

    val filteredBooks = remember(books, query, filter, selectedCategory, sortOrder) {
        val q = query.trim().lowercase()
        val activeCat = selectedCategory?.lowercase()
        val filtered = books.filter { book ->
            val pct = book.overallPercent
            val matchesFilter = when (filter) {
                ShelfFilter.ALL -> true
                ShelfFilter.READING -> pct in 1..99
                ShelfFilter.FAVORITES -> book.isFavorite
                ShelfFilter.FINISHED -> pct >= 100
            }
            if (!matchesFilter) return@filter false
            if (activeCat != null && book.category.trim().lowercase() != activeCat) return@filter false
            if (q.isEmpty()) return@filter true
            book.title.lowercase().contains(q) ||
                book.author.lowercase().contains(q) ||
                book.description.lowercase().contains(q) ||
                book.category.lowercase().contains(q) ||
                book.series.lowercase().contains(q) ||
                book.tags.any { it.lowercase().contains(q) }
        }
        sortShelfBooks(filtered, sortOrder)
    }

    val seriesGroups = remember(filteredBooks, groupBySeries) {
        if (groupBySeries) buildSeriesGroups(filteredBooks) else emptyList()
    }

    fun toggleSelection(bookId: String) {
        selectedIds = if (bookId in selectedIds) selectedIds - bookId else selectedIds + bookId
    }

    fun enterSelectionWith(bookId: String) {
        selectionMode = true
        selectedIds = selectedIds + bookId
    }

    fun exitSelection() {
        selectionMode = false
        selectedIds = emptySet()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (prefs.applyBgToLibrary) {
            ReaderBackgroundTextureLayer(
                prefs = prefs,
                isDarkSurface = !palette.isLight,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header
            Surface(
                color = if (prefs.applyBgToLibrary) palette.surface.copy(alpha = 0.88f) else palette.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { showDrawer = true },
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.semantics { contentDescription = "Open navigation drawer" }
                            ) {
                                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                    BfMenuIcon(tint = palette.text, size = 19.dp)
                                }
                            }
                            Surface(
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    AppLogoMark(modifier = Modifier.size(24.dp), tint = palette.primary)
                                }
                            }
                            Text(
                                text = "BookFlow",
                                color = palette.text,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = onOpenCalendar,
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.semantics { contentDescription = "Reading calendar and stats" }
                            ) {
                                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                    BfCalendarIcon(tint = palette.textMuted, size = 18.dp)
                                }
                            }
                            Button(
                                onClick = onImportEpubClick,
                                enabled = !isImporting,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                BfImportIcon(tint = palette.onPrimary, size = 16.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isImporting) "Importing..." else "Import EPUB",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border)
                }
            }

            // Search + Filter + Sort + Grid/List Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectionMode) {
                    BookshelfBatchBar(
                        selectedCount = selectedIds.size,
                        totalCount = filteredBooks.size,
                        palette = palette,
                        onSelectAllToggle = {
                            val visibleIds = filteredBooks.map { it.id }.toSet()
                            selectedIds = if (visibleIds.isNotEmpty() && selectedIds.containsAll(visibleIds)) {
                                emptySet()
                            } else visibleIds
                        },
                        onExportSelected = {
                            val ids = selectedIds
                            exitSelection()
                            onBatchExportBooks(ids)
                        },
                        onRemoveSelected = { showBatchRemoveConfirm = true },
                        onExitSelection = { exitSelection() }
                    )
                } else {
                    Surface(
                        color = palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BfSearchIcon(tint = palette.textMuted, size = 17.dp)
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search books, authors, series...",
                                        color = palette.textMuted,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = palette.text, fontSize = 13.sp),
                                    cursorBrush = SolidColor(palette.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (query.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .semantics { contentDescription = "Clear search" }
                                        .clickable { query = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                                }
                            }
                        }
                    }
                }

                // Shelf filter pills + Grid/List switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShelfFilter.entries.forEach { item ->
                            val selected = filter == item
                            val label = if (item == ShelfFilter.ALL) "${item.label} (${books.size})" else item.label
                            Surface(
                                onClick = {
                                    val next = if (selected && item != ShelfFilter.ALL) ShelfFilter.ALL else item
                                    filter = next
                                    onChangeShelfFilter(next)
                                },
                                color = if (selected) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.pillRadius),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.primary else palette.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(palette.buttonRadius - 2.dp))
                                    .background(if (isGridView) palette.primarySoft else Color.Transparent)
                                    .semantics { contentDescription = "Grid view" }
                                    .clickable {
                                        isGridView = true
                                        onChangeShelfViewMode(true)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BfGridIcon(tint = if (isGridView) palette.primary else palette.textMuted, size = 16.dp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(palette.buttonRadius - 2.dp))
                                    .background(if (!isGridView) palette.primarySoft else Color.Transparent)
                                    .semantics { contentDescription = "List view" }
                                    .clickable {
                                        isGridView = false
                                        onChangeShelfViewMode(false)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BfListIcon(tint = if (!isGridView) palette.primary else palette.textMuted, size = 16.dp)
                            }
                        }
                    }
                }

                // Sort, Series Grouping, Select & Storage Summary row
                if (books.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShelfSortOrder.entries.forEach { order ->
                                val selected = sortOrder == order
                                Surface(
                                    onClick = {
                                        sortOrder = order
                                        onChangeShelfSort(order)
                                    },
                                    color = if (selected) palette.primarySoft else palette.surfaceCard,
                                    shape = RoundedCornerShape(palette.pillRadius),
                                    border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                                ) {
                                    Text(
                                        text = order.label,
                                        color = if (selected) palette.primary else palette.textMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (hasAnySeries) {
                                Surface(
                                    onClick = {
                                        val next = !groupBySeries
                                        groupBySeries = next
                                        onChangeShelfGroupBySeries(next)
                                    },
                                    color = if (groupBySeries) palette.primarySoft else palette.surfaceCard,
                                    shape = RoundedCornerShape(palette.pillRadius),
                                    border = BorderStroke(1.dp, if (groupBySeries) palette.primaryBorder else palette.border)
                                ) {
                                    Text(
                                        text = if (groupBySeries) "Grouped" else "By Series",
                                        color = if (groupBySeries) palette.primary else palette.textMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (groupBySeries) FontWeight.SemiBold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatStorageBytes(totalStorageBytes),
                                color = palette.textMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Surface(
                                onClick = {
                                    if (selectionMode) exitSelection() else selectionMode = true
                                },
                                color = if (selectionMode) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.pillRadius),
                                border = BorderStroke(1.dp, if (selectionMode) palette.primaryBorder else palette.border)
                            ) {
                                Text(
                                    text = if (selectionMode) "Done" else "Select",
                                    color = if (selectionMode) palette.primary else palette.textMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (availableCategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val allCatsSelected = selectedCategory == null
                        Surface(
                            onClick = { selectedCategory = null },
                            color = if (allCatsSelected) palette.primarySoft else palette.surfaceCard,
                            shape = RoundedCornerShape(palette.pillRadius),
                            border = BorderStroke(1.dp, if (allCatsSelected) palette.primaryBorder else palette.border)
                        ) {
                            Text(
                                text = "All Categories",
                                color = if (allCatsSelected) palette.primary else palette.textMuted,
                                fontSize = 11.sp,
                                fontWeight = if (allCatsSelected) FontWeight.SemiBold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        availableCategories.forEach { cat ->
                            val selected = selectedCategory?.equals(cat, ignoreCase = true) == true
                            Surface(
                                onClick = { selectedCategory = if (selected) null else cat },
                                color = if (selected) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.pillRadius),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                            ) {
                                Text(
                                    text = cat,
                                    color = if (selected) palette.primary else palette.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Library Content Area
            if (books.isEmpty()) {
                EmptyLibraryState(
                    palette = palette,
                    onImportEpubClick = onImportEpubClick,
                    onLoadAllCorpus = onLoadAllCorpus,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else if (filteredBooks.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No matching books", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Try clearing the search query or switching shelf filters.", color = palette.textMuted, fontSize = 13.sp)
                    }
                }
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (groupBySeries) {
                        seriesGroups.forEach { group ->
                            item(key = "hdr-${group.title}", span = { GridItemSpan(maxLineSpan) }) {
                                SeriesSectionHeader(group = group, palette = palette)
                            }
                            items(group.books, key = { it.id }) { book ->
                                BookGridCard(
                                    book = book,
                                    palette = palette,
                                    selectionMode = selectionMode,
                                    isSelected = book.id in selectedIds,
                                    onClick = { if (selectionMode) toggleSelection(book.id) else onOpenBook(book) },
                                    onLongClick = { enterSelectionWith(book.id) },
                                    onToggleFavorite = { onToggleFavorite(book) },
                                    onOpenInfo = { onOpenBookInfo(book) },
                                    onOpenTools = { tab -> onOpenBookTools(book, tab) },
                                    onRemove = { onRequestRemoveBook(book) }
                                )
                            }
                        }
                    } else {
                        items(filteredBooks, key = { it.id }) { book ->
                            BookGridCard(
                                book = book,
                                palette = palette,
                                selectionMode = selectionMode,
                                isSelected = book.id in selectedIds,
                                onClick = { if (selectionMode) toggleSelection(book.id) else onOpenBook(book) },
                                onLongClick = { enterSelectionWith(book.id) },
                                onToggleFavorite = { onToggleFavorite(book) },
                                onOpenInfo = { onOpenBookInfo(book) },
                                onOpenTools = { tab -> onOpenBookTools(book, tab) },
                                onRemove = { onRequestRemoveBook(book) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (groupBySeries) {
                        seriesGroups.forEach { group ->
                            item(key = "hdr-${group.title}") {
                                SeriesSectionHeader(group = group, palette = palette)
                            }
                            items(group.books, key = { it.id }) { book ->
                                BookListRow(
                                    book = book,
                                    palette = palette,
                                    selectionMode = selectionMode,
                                    isSelected = book.id in selectedIds,
                                    onClick = { if (selectionMode) toggleSelection(book.id) else onOpenBook(book) },
                                    onLongClick = { enterSelectionWith(book.id) },
                                    onToggleFavorite = { onToggleFavorite(book) },
                                    onOpenInfo = { onOpenBookInfo(book) },
                                    onOpenTools = { tab -> onOpenBookTools(book, tab) },
                                    onRemove = { onRequestRemoveBook(book) }
                                )
                            }
                        }
                    } else {
                        items(filteredBooks, key = { it.id }) { book ->
                            BookListRow(
                                book = book,
                                palette = palette,
                                selectionMode = selectionMode,
                                isSelected = book.id in selectedIds,
                                onClick = { if (selectionMode) toggleSelection(book.id) else onOpenBook(book) },
                                onLongClick = { enterSelectionWith(book.id) },
                                onToggleFavorite = { onToggleFavorite(book) },
                                onOpenInfo = { onOpenBookInfo(book) },
                                onOpenTools = { tab -> onOpenBookTools(book, tab) },
                                onRemove = { onRequestRemoveBook(book) }
                            )
                        }
                    }
                }
            }
        }

        // Continue Reading FAB
        if (mostRecentBook != null && !showDrawer && !selectionMode) {
            Surface(
                onClick = { onOpenBook(mostRecentBook) },
                color = palette.primary,
                contentColor = palette.onPrimary,
                shape = RoundedCornerShape(palette.pillRadius),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                    )
                    .padding(end = 16.dp, bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLogoMark(modifier = Modifier.size(18.dp), tint = palette.onPrimary)
                    Text(
                        text = "Continue · ${mostRecentBook.title}",
                        color = palette.onPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(170.dp)
                    )
                }
            }
        }

        if (showDrawer) {
            BookshelfDrawer(
                books = books,
                prefs = prefs,
                activeFilter = filter,
                activeSort = sortOrder,
                palette = palette,
                onSelectFilter = {
                    filter = it
                    onChangeShelfFilter(it)
                },
                onSelectSort = {
                    sortOrder = it
                    onChangeShelfSort(it)
                },
                onOpenCalendar = onOpenCalendar,
                onOpenAppTheme = onOpenAppTheme,
                onOpenFonts = onOpenFonts,
                onOpenLibrarySettings = onOpenLibrarySettings,
                onOpenHelp = { showHelpDialog = true },
                onImportEpubClick = onImportEpubClick,
                onImportBackupClick = onImportBackupClick,
                onOpenAbout = onOpenAbout,
                onDismiss = { showDrawer = false }
            )
        }

        if (showHelpDialog) {
            QuickHelpDialog(palette = palette, onDismiss = { showHelpDialog = false })
        }

        if (showBatchRemoveConfirm) {
            BatchRemoveConfirmDialog(
                count = selectedIds.size,
                palette = palette,
                onConfirm = {
                    val ids = selectedIds
                    showBatchRemoveConfirm = false
                    exitSelection()
                    onBatchRemoveBooks(ids)
                },
                onDismiss = { showBatchRemoveConfirm = false }
            )
        }
    }
}

@Composable
private fun EmptyLibraryState(
    palette: ResolvedUiPalette,
    onImportEpubClick: () -> Unit,
    onLoadAllCorpus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.padding(20.dp), contentAlignment = Alignment.Center) {
        OpaqueSectionCard(palette = palette) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = palette.primarySoft,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.primaryBorder)
                ) {
                    Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        AppLogoMark(modifier = Modifier.size(38.dp), tint = palette.primary)
                    }
                }
                Text("Your BookFlow Library is Empty", color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(
                    "Import any .EPUB file from your device or load the built-in test books to try typography, themes, and navigation.",
                    color = palette.textMuted, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onImportEpubClick,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    BfImportIcon(tint = palette.onPrimary, size = 17.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import .EPUB File", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onLoadAllCorpus,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Load Built-in Test Books (3)", color = palette.text, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookGridCard(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenTools: (Int) -> Unit = {},
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = if (isSelected) palette.primarySoft else palette.surfaceCard,
        shape = RoundedCornerShape(palette.cardRadius),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) palette.primary else palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardRadius))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.68f)) {
                BookCoverArt(book = book, palette = palette, modifier = Modifier.fillMaxSize())

                if (selectionMode) {
                    Surface(
                        color = if (isSelected) palette.primary else Color.Black.copy(alpha = 0.62f),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, if (isSelected) palette.primary else Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) BfCheckIcon(tint = palette.onPrimary, size = 14.dp)
                        }
                    }
                } else {
                    Surface(
                        onClick = onToggleFavorite,
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(30.dp)
                            .semantics { contentDescription = if (book.isFavorite) "Remove from favorites" else "Add to favorites" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BfHeartIcon(tint = if (book.isFavorite) Color(0xFFF43F5E) else Color.White, filled = book.isFavorite, size = 15.dp)
                        }
                    }
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                        Surface(
                            onClick = { menuExpanded = true },
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = CircleShape,
                            modifier = Modifier.size(30.dp).semantics { contentDescription = "More options for ${book.title}" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BfMoreIcon(tint = Color.White, size = 15.dp)
                            }
                        }
                        BookOverflowMenu(
                            expanded = menuExpanded,
                            book = book,
                            palette = palette,
                            onDismiss = { menuExpanded = false },
                            onOpenInfo = onOpenInfo,
                            onOpenTools = onOpenTools,
                            onToggleFavorite = onToggleFavorite,
                            onRemove = onRemove
                        )
                    }
                }

                if (book.overallPercent > 0) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                    ) {
                        Text(
                            text = "${book.overallPercent}%",
                            color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (book.overallPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = palette.primary,
                trackColor = palette.border
            )

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(book.title, color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp)
                Text(book.author, color = palette.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val badgeText = listOfNotNull(
                    book.category.trim().takeIf { it.isNotEmpty() },
                    book.series.trim().takeIf { it.isNotEmpty() }
                ).joinToString(" · ")
                if (badgeText.isNotEmpty()) {
                    Text(badgeText, color = palette.primary, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookListRow(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenTools: (Int) -> Unit = {},
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = if (isSelected) palette.primarySoft else palette.surfaceCard,
        shape = RoundedCornerShape(palette.cardRadius),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) palette.primary else palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.cardRadius))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectionMode) {
                Surface(
                    color = if (isSelected) palette.primary else palette.surfaceInput,
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, if (isSelected) palette.primary else palette.border),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSelected) BfCheckIcon(tint = palette.onPrimary, size = 13.dp)
                    }
                }
            }
            Box(modifier = Modifier.width(56.dp).height(82.dp).clip(RoundedCornerShape(8.dp))) {
                BookCoverArt(book = book, palette = palette, modifier = Modifier.fillMaxSize())
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(book.title, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(book.author, color = palette.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${book.chapterCount} ch · ${book.overallPercent}%", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    if (book.readingSeconds > 0L) {
                        Text(formatDurationShort(book.readingSeconds), color = palette.textMuted, fontSize = 11.sp)
                    }
                    val rowMeta = listOfNotNull(
                        book.category.trim().takeIf { it.isNotEmpty() },
                        book.series.trim().takeIf { it.isNotEmpty() }
                    ).joinToString(" · ")
                    if (rowMeta.isNotEmpty()) {
                        Text(rowMeta, color = palette.textMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                LinearProgressIndicator(
                    progress = { (book.overallPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                    color = palette.primary,
                    trackColor = palette.border
                )
            }
            if (!selectionMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = if (book.isFavorite) "Remove from favorites" else "Add to favorites" }
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center
                    ) {
                        BfHeartIcon(tint = if (book.isFavorite) Color(0xFFF43F5E) else palette.textMuted, filled = book.isFavorite, size = 17.dp)
                    }
                    Box {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = "More options for ${book.title}" }
                                .clickable { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            BfMoreIcon(tint = palette.textMuted, size = 17.dp)
                        }
                        BookOverflowMenu(
                            expanded = menuExpanded,
                            book = book,
                            palette = palette,
                            onDismiss = { menuExpanded = false },
                            onOpenInfo = onOpenInfo,
                            onOpenTools = onOpenTools,
                            onToggleFavorite = onToggleFavorite,
                            onRemove = onRemove
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookOverflowMenu(
    expanded: Boolean,
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    onDismiss: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenTools: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, modifier = Modifier.background(palette.surface)) {
        DropdownMenuItem(
            text = { Text("Book Info & Stats", color = palette.text, fontSize = 13.sp) },
            onClick = { onDismiss(); onOpenInfo() }
        )
        DropdownMenuItem(
            text = { Text("Check Name Consistency", color = palette.text, fontSize = 13.sp) },
            onClick = { onDismiss(); onOpenTools(0) }
        )
        DropdownMenuItem(
            text = { Text("Check EPUB Health", color = palette.text, fontSize = 13.sp) },
            onClick = { onDismiss(); onOpenTools(2) }
        )
        DropdownMenuItem(
            text = { Text(if (book.isFavorite) "Remove from Favorites" else "Add to Favorites", color = palette.text, fontSize = 13.sp) },
            onClick = { onDismiss(); onToggleFavorite() }
        )
        DropdownMenuItem(
            text = { Text("Remove from Library", color = Color(0xFFF87171), fontSize = 13.sp) },
            onClick = { onDismiss(); onRemove() }
        )
    }
}

@Composable
fun BookCoverArt(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier
) {
    val coverBitmap by produceState<ImageBitmap?>(initialValue = null, book.coverPath) {
        val path = book.coverPath
        value = if (path.isNullOrBlank()) null else {
            withContext(Dispatchers.IO) {
                BookFlowBitmapCache.decodeSampledFile(path = path, maxDimensionPx = 480, preferRgb565 = true)
            }
        }
    }

    if (coverBitmap != null) {
        Image(bitmap = coverBitmap!!, contentDescription = book.title, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        val coverGradients = listOf(
            Color(0xFF1E3A5F) to Color(0xFF0F172A),
            Color(0xFF4C1D95) to Color(0xFF1E1B4B),
            Color(0xFF0F766E) to Color(0xFF042F2E),
            Color(0xFF7C2D12) to Color(0xFF27130C),
            Color(0xFF334155) to Color(0xFF0F172A)
        )
        val pair = coverGradients[abs(book.id.hashCode()) % coverGradients.size]
        Box(modifier = modifier.background(Brush.linearGradient(listOf(pair.first, pair.second))).padding(12.dp)) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Surface(color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = if (book.isBuiltInCorpus) "TEST CORPUS" else "EPUB",
                        color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(book.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 4, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
                    Text(book.author, color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
