package app.bookflow.reader.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BUILT_IN_CORPUS
import app.bookflow.reader.data.CorpusDescriptor
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.ShelfFilter
import app.bookflow.reader.data.formatDurationShort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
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
    onRequestRemoveBook: (LocalBookRecord) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenAppTheme: () -> Unit,
    onOpenFontLicenses: () -> Unit,
    onToggleDeveloperHud: (Boolean) -> Unit,
    onChangeShelfFilter: (ShelfFilter) -> Unit = {},
    onChangeShelfViewMode: (Boolean) -> Unit = {},
    onRunLegacyMigration: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var filter by remember(prefs.shelfFilter) { mutableStateOf(prefs.shelfFilter) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var isGridView by remember(prefs.shelfIsGridView) { mutableStateOf(prefs.shelfIsGridView) }
    var showDrawer by remember { mutableStateOf(false) }

    val availableCategories = remember(books) {
        books.mapNotNull { it.category.trim().takeIf { cat -> cat.isNotEmpty() } }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    val mostRecentBook = remember(books) {
        books.sortedWith(
            compareByDescending<LocalBookRecord> { it.lastReadAtMs }
                .thenByDescending { it.addedAtMs }
        ).firstOrNull()
    }

    val filteredBooks = remember(books, query, filter, selectedCategory) {
        val q = query.trim().lowercase()
        val activeCat = selectedCategory?.lowercase()
        books.filter { book ->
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
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (prefs.applyBgToLibrary) {
            ReaderBackgroundTextureLayer(
                prefs = prefs,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header matching v1.6.0 (fills cleanly behind status bar / cutout)
            Surface(
                color = if (prefs.applyBgToLibrary) palette.surface.copy(alpha = 0.92f) else palette.surface,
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
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BfMenuIcon(tint = palette.text, size = 19.dp)
                                }
                            }
                            Surface(
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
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
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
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

            // Search + Filter + Grid/List Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = palette.surfaceInput,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BfSearchIcon(tint = palette.textMuted, size = 17.dp)
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search books, authors, descriptions...",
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
                                    .clickable { query = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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

                if (availableCategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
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
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                            Text(
                                text = "Your BookFlow Library is Empty",
                                color = palette.text,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Import any .EPUB file from your device or load the built-in test books to try typography, themes, and navigation.",
                                color = palette.textMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onImportEpubClick,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary
                                ),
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
            } else if (filteredBooks.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "No matching books",
                            color = palette.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Try clearing the search query or switching shelf filters.",
                            color = palette.textMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        BookGridCard(
                            book = book,
                            palette = palette,
                            onClick = { onOpenBook(book) },
                            onToggleFavorite = { onToggleFavorite(book) },
                            onOpenInfo = { onOpenBookInfo(book) },
                            onRemove = { onRequestRemoveBook(book) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        BookListRow(
                            book = book,
                            palette = palette,
                            onClick = { onOpenBook(book) },
                            onToggleFavorite = { onToggleFavorite(book) },
                            onOpenInfo = { onOpenBookInfo(book) },
                            onRemove = { onRequestRemoveBook(book) }
                        )
                    }
                }
            }
        }

        // Continue Reading FAB
        if (mostRecentBook != null && !showDrawer) {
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

        // Slide-Out Navigation Drawer (100% opaque surface + scrim)
        if (showDrawer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showDrawer = false }
            ) {
                Surface(
                    color = palette.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(304.dp)
                        .align(Alignment.CenterStart)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {},
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(
                                WindowInsets.statusBars
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Top + WindowInsetsSides.Start)
                            )
                            .windowInsetsPadding(
                                WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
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
                                    border = BorderStroke(1.dp, palette.border)
                                ) {
                                    Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                        AppLogoMark(modifier = Modifier.size(24.dp), tint = palette.primary)
                                    }
                                }
                                Column {
                                    Text("BookFlow", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text("v2.0 Native Reader", color = palette.textMuted, fontSize = 11.sp)
                                }
                            }
                            Surface(
                                onClick = { showDrawer = false },
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    BfCloseIcon(tint = palette.textMuted, size = 16.dp)
                                }
                            }
                        }

                        HorizontalDivider(color = palette.border)

                        SectionLabelText("Quick Access", palette)
                        DrawerActionItem(
                            title = mostRecentBook?.let { "Recent: ${it.title}" } ?: "No Recent Book",
                            subtitle = mostRecentBook?.let { "${it.overallPercent}% complete" } ?: "Import an EPUB to begin",
                            palette = palette,
                            enabled = mostRecentBook != null,
                            onClick = {
                                showDrawer = false
                                mostRecentBook?.let(onOpenBook)
                            }
                        )
                        DrawerActionItem(
                            title = "Open Random Book",
                            subtitle = if (books.isEmpty()) "Library empty" else "Pick from ${books.size} books",
                            palette = palette,
                            enabled = books.isNotEmpty(),
                            onClick = {
                                showDrawer = false
                                if (books.isNotEmpty()) {
                                    onOpenBook(books.random())
                                }
                            }
                        )

                        SectionLabelText("Appearance", palette)
                        Surface(
                            onClick = {
                                showDrawer = false
                                onOpenAppTheme()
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BfPaletteIcon(tint = palette.primary, size = 18.dp)
                                    Column {
                                        Text("App Theme & UI Colors", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${prefs.uiTheme.style.label} · ${prefs.uiTheme.presetId}", color = palette.textMuted, fontSize = 11.sp)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(palette.primary))
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(palette.background))
                                }
                            }
                        }

                        SectionLabelText("Built-in Test Books", palette)
                        BUILT_IN_CORPUS.forEach { corpus ->
                            DrawerActionItem(
                                title = corpus.label,
                                subtitle = corpus.subtitle,
                                palette = palette,
                                enabled = true,
                                onClick = {
                                    showDrawer = false
                                    onOpenCorpus(corpus)
                                }
                            )
                        }

                        SectionLabelText("Library Data & Fonts", palette)
                        DrawerActionItem(
                            title = "Export Reading Backup (.json)",
                            subtitle = "Save progress, ratings & bookmarks",
                            palette = palette,
                            enabled = true,
                            onClick = {
                                showDrawer = false
                                onExportBackupClick()
                            }
                        )
                        DrawerActionItem(
                            title = "Restore Backup (.json)",
                            subtitle = "Merge saved progress & settings",
                            palette = palette,
                            enabled = true,
                            onClick = {
                                showDrawer = false
                                onImportBackupClick()
                            }
                        )
                        DrawerActionItem(
                            title = "Migrate v1.6.0 Library & Settings",
                            subtitle = "Re-check legacy IndexedDB without altering v1.6 data",
                            palette = palette,
                            enabled = true,
                            onClick = {
                                showDrawer = false
                                onRunLegacyMigration()
                            }
                        )
                        DrawerActionItem(
                            title = "Offline Bundled Fonts (11 OFL-1.1)",
                            subtitle = "View typography licenses & sizes",
                            palette = palette,
                            enabled = true,
                            onClick = {
                                showDrawer = false
                                onOpenFontLicenses()
                            }
                        )

                        SectionLabelText("Advanced", palette)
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
private fun DrawerActionItem(
    title: String,
    subtitle: String,
    palette: ResolvedUiPalette,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = palette.surfaceCard,
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = title,
                color = if (enabled) palette.text else palette.textMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = palette.textMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BookGridCard(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenInfo: () -> Unit,
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        color = palette.surfaceCard,
        shape = RoundedCornerShape(palette.cardRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.68f)
            ) {
                BookCoverArt(book = book, palette = palette, modifier = Modifier.fillMaxSize())

                // Favorite heart top-left
                Surface(
                    onClick = onToggleFavorite,
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        BfHeartIcon(
                            tint = if (book.isFavorite) Color(0xFFF43F5E) else Color.White,
                            filled = book.isFavorite,
                            size = 15.dp
                        )
                    }
                }

                // Overflow top-right
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Surface(
                        onClick = { menuExpanded = true },
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = CircleShape,
                        modifier = Modifier.size(30.dp)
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
                        onToggleFavorite = onToggleFavorite,
                        onRemove = onRemove
                    )
                }

                if (book.overallPercent > 0) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "${book.overallPercent}%",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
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
                Text(
                    text = book.title,
                    color = palette.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
                Text(
                    text = book.author,
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val badgeText = listOfNotNull(
                    book.category.trim().takeIf { it.isNotEmpty() },
                    book.series.trim().takeIf { it.isNotEmpty() }
                ).joinToString(" · ")
                if (badgeText.isNotEmpty()) {
                    Text(
                        text = badgeText,
                        color = palette.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BookListRow(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenInfo: () -> Unit,
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        color = palette.surfaceCard,
        shape = RoundedCornerShape(palette.cardRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                BookCoverArt(book = book, palette = palette, modifier = Modifier.fillMaxSize())
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = book.title,
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.author,
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${book.chapterCount} ch · ${book.overallPercent}%",
                        color = palette.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (book.readingSeconds > 0L) {
                        Text(
                            text = formatDurationShort(book.readingSeconds),
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                    val rowMeta = listOfNotNull(
                        book.category.trim().takeIf { it.isNotEmpty() },
                        book.series.trim().takeIf { it.isNotEmpty() }
                    ).joinToString(" · ")
                    if (rowMeta.isNotEmpty()) {
                        Text(
                            text = rowMeta,
                            color = palette.textMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { (book.overallPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                    color = palette.primary,
                    trackColor = palette.border
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    BfHeartIcon(
                        tint = if (book.isFavorite) Color(0xFFF43F5E) else palette.textMuted,
                        filled = book.isFavorite,
                        size = 17.dp
                    )
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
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
                        onToggleFavorite = onToggleFavorite,
                        onRemove = onRemove
                    )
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
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(palette.surface)
    ) {
        DropdownMenuItem(
            text = { Text("Book Info & Stats", color = palette.text, fontSize = 13.sp) },
            onClick = {
                onDismiss()
                onOpenInfo()
            }
        )
        DropdownMenuItem(
            text = {
                Text(
                    if (book.isFavorite) "Remove from Favorites" else "Add to Favorites",
                    color = palette.text,
                    fontSize = 13.sp
                )
            },
            onClick = {
                onDismiss()
                onToggleFavorite()
            }
        )
        DropdownMenuItem(
            text = { Text("Remove from Library", color = Color(0xFFF87171), fontSize = 13.sp) },
            onClick = {
                onDismiss()
                onRemove()
            }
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
        value = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(path)
                    if (!file.isFile) return@runCatching null
                    val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
                    BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                }.getOrNull()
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
            modifier = modifier
                .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (book.isBuiltInCorpus) "TEST CORPUS" else "EPUB",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = book.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = book.author,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
