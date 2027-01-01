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
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    var showSortSheet by remember { mutableStateOf(false) }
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
            // Seamless Header
            Surface(
                color = if (prefs.applyBgToLibrary) palette.background.copy(alpha = 0.90f) else palette.background,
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
                            .height(56.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { showDrawer = true }
                                    .semantics { contentDescription = "Open navigation drawer" },
                                contentAlignment = Alignment.Center
                            ) {
                                BfMenuIcon(tint = palette.text, size = 20.dp)
                            }
                            AppLogoMark(modifier = Modifier.size(23.dp), tint = palette.primary)
                            Text(
                                text = "BookFlow",
                                color = palette.text,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { onOpenCalendar() }
                                    .semantics { contentDescription = "Reading calendar and stats" },
                                contentAlignment = Alignment.Center
                            ) {
                                BfCalendarIcon(tint = palette.textMuted, size = 19.dp)
                            }
                            Surface(
                                onClick = onImportEpubClick,
                                enabled = !isImporting,
                                color = palette.primary,
                                contentColor = palette.onPrimary,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(38.dp)
                                    .semantics { contentDescription = if (isImporting) "Importing EPUB" else "Import EPUB" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BfPlusIcon(tint = palette.onPrimary, size = 19.dp)
                                }
                            }
                        }
                    }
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
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(22.dp),
                        shadowElevation = palette.controlElevation,
                        border = palette.controlBorder,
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
                                        text = "Search books, authors, series",
                                        color = palette.textMuted,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = palette.text, fontSize = 14.sp),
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

                // Clean pill filter row + Sort + single Grid/List view toggle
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
                                shape = CircleShape,
                                shadowElevation = if (selected) palette.controlElevation else 0.5.dp,
                                border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.primary else palette.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (books.isNotEmpty()) {
                            val hasActiveSheetFilter = selectedCategory != null || groupBySeries || sortOrder != ShelfSortOrder.RECENT
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (hasActiveSheetFilter) palette.primarySoft else Color.Transparent)
                                    .semantics { contentDescription = "Sort and filter options" }
                                    .clickable { showSortSheet = true },
                                contentAlignment = Alignment.Center
                            ) {
                                BfSortIcon(
                                    tint = if (hasActiveSheetFilter) palette.primary else palette.textMuted,
                                    size = 18.dp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .semantics {
                                    contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view"
                                }
                                .clickable {
                                    val next = !isGridView
                                    isGridView = next
                                    onChangeShelfViewMode(next)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isGridView) {
                                BfListIcon(tint = palette.textMuted, size = 18.dp)
                            } else {
                                BfGridIcon(tint = palette.textMuted, size = 17.dp)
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
                val screenWidthDp = LocalConfiguration.current.screenWidthDp
                val gridColumns = if (screenWidthDp < 600) {
                    GridCells.Fixed(3)
                } else {
                    GridCells.Adaptive(minSize = 128.dp)
                }
                LazyVerticalGrid(
                    columns = gridColumns,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 92.dp),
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

            // Solid system navigation bar backdrop so 3-button/gesture nav never overlaps book titles
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            if (navBarBottom > 0.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(navBarBottom)
                        .background(if (prefs.applyBgToLibrary) palette.background.copy(alpha = 0.94f) else palette.background)
                )
            }
        }

        // Resume Reading FAB
        if (mostRecentBook != null && !showDrawer && !selectionMode) {
            Surface(
                onClick = { onOpenBook(mostRecentBook) },
                color = palette.primary,
                contentColor = palette.onPrimary,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                    )
                    .padding(end = 16.dp, bottom = 16.dp)
                    .height(50.dp)
                    .semantics { contentDescription = "Resume ${mostRecentBook.title}" }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLogoMark(modifier = Modifier.size(18.dp), tint = palette.onPrimary)
                    Text(
                        text = "Resume",
                        color = palette.onPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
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

        if (showSortSheet) {
            BookshelfSortSheet(
                palette = palette,
                sortOrder = sortOrder,
                hasAnySeries = hasAnySeries,
                groupBySeries = groupBySeries,
                categories = availableCategories,
                selectedCategory = selectedCategory,
                totalStorageLabel = formatStorageBytes(totalStorageBytes),
                onSelectSort = {
                    sortOrder = it
                    onChangeShelfSort(it)
                },
                onToggleGroupBySeries = { next ->
                    groupBySeries = next
                    onChangeShelfGroupBySeries(next)
                },
                onSelectCategory = { selectedCategory = it },
                onEnterSelection = {
                    showSortSheet = false
                    selectionMode = true
                },
                onDismiss = { showSortSheet = false }
            )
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
                    shape = CircleShape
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
                Button(
                    onClick = onLoadAllCorpus,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceInput, contentColor = palette.text),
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

    val cardCorner = palette.cardRadius.coerceAtMost(10.dp)
    val cardShape = RoundedCornerShape(cardCorner)
    val pct = book.overallPercent.coerceIn(0, 100)
    Surface(
        color = if (isSelected) palette.primarySoft else palette.surfaceCard,
        shape = cardShape,
        shadowElevation = palette.cardElevation,
        border = if (isSelected) BorderStroke(2.dp, palette.primary) else palette.cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(topStart = cardCorner, topEnd = cardCorner))
            ) {
                BookCoverArt(book = book, palette = palette, modifier = Modifier.fillMaxSize())

                if (selectionMode) {
                    Surface(
                        color = if (isSelected) palette.primary else Color.Black.copy(alpha = 0.62f),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, if (isSelected) palette.primary else Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) BfCheckIcon(tint = palette.onPrimary, size = 13.dp)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = book.title,
                    color = palette.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (book.isFavorite) {
                            BfHeartIcon(tint = palette.favoriteText, filled = true, size = 11.dp)
                        }
                        Text(
                            text = book.author,
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!selectionMode) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .semantics { contentDescription = "More options for ${book.title}" }
                                    .clickable { menuExpanded = true },
                                contentAlignment = Alignment.Center
                            ) {
                                BfMoreIcon(tint = palette.textMuted, size = 14.dp)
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
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = palette.primary,
                        trackColor = palette.surfaceInput
                    )
                    Text(
                        text = "$pct%",
                        color = if (pct > 0) palette.primary else palette.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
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

    val rowShape = RoundedCornerShape(palette.cardRadius)
    Surface(
        color = if (isSelected) palette.primarySoft else palette.surfaceCard,
        shape = rowShape,
        shadowElevation = palette.cardElevation,
        border = if (isSelected) BorderStroke(2.dp, palette.primary) else palette.cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(10.dp),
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
                    Text("${book.chapterCount} ch · ${book.overallPercent}%", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    if (book.readingSeconds > 0L) {
                        Text(formatDurationShort(book.readingSeconds), color = palette.textMuted, fontSize = 12.sp)
                    }
                }
                if (book.overallPercent > 0) {
                    LinearProgressIndicator(
                        progress = { (book.overallPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                        color = palette.primary,
                        trackColor = palette.surfaceInput
                    )
                }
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
                        BfHeartIcon(tint = if (book.isFavorite) palette.favoriteText else palette.textMuted, filled = book.isFavorite, size = 17.dp)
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
        val itemPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
        DropdownMenuItem(
            text = { Text("Book info", color = palette.text, fontSize = 14.sp) },
            contentPadding = itemPadding,
            onClick = { onDismiss(); onOpenInfo() }
        )
        DropdownMenuItem(
            text = { Text("Check name consistency", color = palette.text, fontSize = 14.sp) },
            contentPadding = itemPadding,
            onClick = { onDismiss(); onOpenTools(0) }
        )
        DropdownMenuItem(
            text = { Text("Check EPUB health", color = palette.text, fontSize = 14.sp) },
            contentPadding = itemPadding,
            onClick = { onDismiss(); onOpenTools(2) }
        )
        DropdownMenuItem(
            text = { Text(if (book.isFavorite) "Remove favorite" else "Favorite", color = palette.text, fontSize = 14.sp) },
            contentPadding = itemPadding,
            onClick = { onDismiss(); onToggleFavorite() }
        )
        DropdownMenuItem(
            text = { Text("Remove", color = palette.dangerText, fontSize = 14.sp) },
            contentPadding = itemPadding,
            onClick = { onDismiss(); onRemove() }
        )
    }
}

@Composable
private fun BookshelfSortSheet(
    palette: ResolvedUiPalette,
    sortOrder: ShelfSortOrder,
    hasAnySeries: Boolean,
    groupBySeries: Boolean,
    categories: List<String>,
    selectedCategory: String?,
    totalStorageLabel: String,
    onSelectSort: (ShelfSortOrder) -> Unit,
    onToggleGroupBySeries: (Boolean) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onEnterSelection: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(topStart = palette.cardRadius + 4.dp, topEnd = palette.cardRadius + 4.dp),
                shadowElevation = if (palette.isAmoledFloat) 10.dp else 6.dp,
                border = palette.cardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Sort and filter", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Library size: $totalStorageLabel", color = palette.textMuted, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            BfCloseIcon(tint = palette.textMuted, size = 18.dp)
                        }
                    }

                    SectionLabelText("Sort by", palette)
                    OpaqueSectionCard(palette = palette) {
                        ShelfSortOrder.entries.forEachIndexed { idx, order ->
                            val selected = sortOrder == order
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSort(order) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = order.label,
                                    color = if (selected) palette.primary else palette.text,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (selected) {
                                    BfCheckIcon(tint = palette.primary, size = 16.dp)
                                }
                            }
                            if (idx < ShelfSortOrder.entries.lastIndex) {
                                HorizontalDivider(color = palette.border)
                            }
                        }
                    }

                    if (hasAnySeries) {
                        OpaqueSectionCard(palette = palette) {
                            SwitchSettingRow(
                                title = "Group by series",
                                subtitle = "Show books under collapsible series headers",
                                checked = groupBySeries,
                                onCheckedChange = onToggleGroupBySeries,
                                palette = palette
                            )
                        }
                    }

                    if (categories.isNotEmpty()) {
                        SectionLabelText("Category", palette)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val allSelected = selectedCategory == null
                            Surface(
                                onClick = { onSelectCategory(null) },
                                color = if (allSelected) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(palette.pillRadius),
                                border = if (allSelected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder
                            ) {
                                Text(
                                    text = "All",
                                    color = if (allSelected) palette.primary else palette.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (allSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                            categories.forEach { cat ->
                                val selected = selectedCategory?.equals(cat, ignoreCase = true) == true
                                Surface(
                                    onClick = { onSelectCategory(if (selected) null else cat) },
                                    color = if (selected) palette.primarySoft else palette.surfaceCard,
                                    shape = RoundedCornerShape(palette.pillRadius),
                                    border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder
                                ) {
                                    Text(
                                        text = cat,
                                        color = if (selected) palette.primary else palette.text,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onEnterSelection,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primarySoft, contentColor = palette.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Select multiple books", color = palette.primary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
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

    val loadedCover = coverBitmap
    if (loadedCover != null) {
        Image(bitmap = loadedCover, contentDescription = book.title, contentScale = ContentScale.Crop, modifier = modifier)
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
                        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(book.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 4, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
                    Text(book.author, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
