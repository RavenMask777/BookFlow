package app.bookflow.reader.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bookflow.core.book.AnnotationFilterMode
import app.bookflow.core.book.GlossaryConflictStrategy
import app.bookflow.core.book.GlossaryFilterMode
import app.bookflow.core.book.GlossaryPackFormat
import app.bookflow.core.book.GlossaryTransferEngine
import app.bookflow.core.book.NotesExportFormat
import app.bookflow.core.book.ReadingNotesExporter
import app.bookflow.core.epub.EpubImageRef
import app.bookflow.core.model.PageListEntry
import app.bookflow.core.model.SpineItem
import app.bookflow.core.model.TocEntry
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.BookmarkRecord
import app.bookflow.reader.data.GlossaryRuleRecord
import app.bookflow.reader.data.ParagraphEditRecord
import app.bookflow.reader.data.parseHexColorInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream

enum class BookmarkSortMode(val label: String) {
    POSITION("Position"),
    DATE("Date")
}

internal fun sortBookmarksForDrawer(
    bookmarks: List<BookmarkRecord>,
    mode: BookmarkSortMode
): List<BookmarkRecord> = when (mode) {
    BookmarkSortMode.POSITION -> bookmarks.sortedWith(
        compareBy<BookmarkRecord> { it.chapterIndex }
            .thenBy { it.pageIndex }
            .thenBy { it.createdAtMs }
            .thenBy { it.id }
    )
    BookmarkSortMode.DATE -> bookmarks.sortedWith(
        compareByDescending<BookmarkRecord> { it.createdAtMs }
            .thenBy { it.chapterIndex }
            .thenBy { it.pageIndex }
            .thenBy { it.id }
    )
}

@Composable
fun TocAndBookmarksDrawer(
    bookTitle: String,
    toc: List<TocEntry>,
    spine: List<SpineItem>,
    currentChapterIndex: Int,
    bookmarks: List<BookmarkRecord>,
    annotations: List<AnnotationRecord>,
    imagePaths: List<String>,
    imageRefs: List<EpubImageRef> = emptyList(),
    readImageBytes: suspend (String) -> ByteArray?,
    openImageStream: ((String) -> InputStream?)? = null,
    palette: ResolvedUiPalette,
    initialTab: Int = 0,
    onSelectTocHref: (String) -> Unit,
    onSelectSpineIndex: (Int) -> Unit,
    onSelectBookmark: (BookmarkRecord) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onSelectAnnotation: (AnnotationRecord) -> Unit,
    onEditAnnotation: (AnnotationRecord) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onOpenImageGallery: (Int) -> Unit,
    onGoToChapter: ((Int) -> Unit)? = null,
    onCopyNotes: ((annotations: List<AnnotationRecord>, bookmarks: List<BookmarkRecord>) -> Unit)? = null,
    onExportNotes: ((annotations: List<AnnotationRecord>, bookmarks: List<BookmarkRecord>, format: NotesExportFormat) -> Unit)? = null,
    pageList: List<PageListEntry> = emptyList(),
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var reverseOrder by remember { mutableStateOf(false) }
    var showTocFilter by remember { mutableStateOf(false) }
    var showPrintPages by remember { mutableStateOf(false) }
    var tocQuery by remember { mutableStateOf("") }
    var notesQuery by remember { mutableStateOf("") }
    var notesFilterMode by remember { mutableStateOf(AnnotationFilterMode.ALL) }
    var notesColorFilter by remember { mutableStateOf<String?>(null) }
    var bookmarkSortMode by remember { mutableStateOf(BookmarkSortMode.POSITION) }

    val sortedBookmarks = remember(bookmarks, bookmarkSortMode) {
        sortBookmarksForDrawer(bookmarks, bookmarkSortMode)
    }

    val displaySpine = remember(spine, reverseOrder) {
        if (reverseOrder) spine.reversed() else spine
    }
    val displayToc = remember(toc, reverseOrder) {
        if (reverseOrder) toc.reversed() else toc
    }
    val filteredToc = remember(displayToc, tocQuery) {
        if (tocQuery.isBlank()) displayToc
        else displayToc.filter { ReadingNotesExporter.matchesTocQuery(it.title, tocQuery) }
    }
    val filteredSpine = remember(displaySpine, tocQuery) {
        if (tocQuery.isBlank()) displaySpine
        else displaySpine.filter { ReadingNotesExporter.matchesTocQuery(it.title, tocQuery) }
    }
    val availableNoteColors = remember(annotations) {
        annotations.map { it.colorHex.trim().uppercase() }.filter { it.isNotEmpty() }.distinct()
    }
    val filteredAnnotations = remember(annotations, notesQuery, notesFilterMode, notesColorFilter) {
        annotations.filter { ann ->
            ReadingNotesExporter.matchesAnnotationFilter(
                quoteExact = ann.quoteExact,
                note = ann.note,
                chapterTitle = ann.chapterTitle,
                styleWireId = ann.style.wireId,
                colorHex = ann.colorHex,
                query = notesQuery,
                mode = notesFilterMode,
                selectedColorHex = notesColorFilter
            )
        }
    }
    val activeChapterHref = remember(spine, currentChapterIndex) {
        spine.getOrNull(currentChapterIndex)?.href?.substringBefore('#')?.trim().orEmpty()
    }
    val activeTocIndex = remember(filteredToc, activeChapterHref) {
        if (activeChapterHref.isBlank()) {
            -1
        } else {
            val exact = filteredToc.indexOfFirst {
                it.href.substringBefore('#').equals(activeChapterHref, ignoreCase = true)
            }
            if (exact >= 0) {
                exact
            } else {
                val activeFile = activeChapterHref.substringAfterLast('/')
                filteredToc.indexOfFirst {
                    it.href.substringBefore('#').substringAfterLast('/').equals(activeFile, ignoreCase = true)
                }
            }
        }
    }
    val activeSpineDisplayIndex = remember(filteredSpine, currentChapterIndex) {
        filteredSpine.indexOfFirst { it.index == currentChapterIndex }
    }
    val tocListState = rememberLazyListState()

    LaunchedEffect(activeTab, activeTocIndex, activeSpineDisplayIndex, reverseOrder, tocQuery) {
        if (activeTab == 0 && tocQuery.isBlank()) {
            val targetIdx = if (filteredToc.isNotEmpty()) activeTocIndex else activeSpineDisplayIndex
            if (targetIdx >= 0) {
                tocListState.scrollToItem((targetIdx - 2).coerceAtLeast(0))
            }
        }
    }

    val scope = rememberCoroutineScope()
    val slideFraction = remember { Animatable(-1f) }
    var panelWidthPx by remember { mutableIntStateOf(0) }
    var dismissing by remember { mutableStateOf(false) }

    fun dismissWithSlide() {
        if (dismissing) return
        dismissing = true
        scope.launch {
            slideFraction.animateTo(
                targetValue = -1f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        slideFraction.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }

    val scrimAlpha = 0.55f * (1f + slideFraction.value).coerceIn(0f, 1f)
    val chapterProgressLabel = if (spine.isNotEmpty()) {
        "Chapter ${(currentChapterIndex + 1).coerceIn(1, spine.size)} of ${spine.size}"
    } else {
        "No chapters"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::dismissWithSlide
            )
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(topEnd = palette.cardRadius, bottomEnd = palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.86f)
                .widthIn(max = 420.dp)
                .align(Alignment.CenterStart)
                .onSizeChanged { panelWidthPx = it.width }
                .graphicsLayer {
                    translationX = panelWidthPx * slideFraction.value
                }
                .pointerInput(panelWidthPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            if (dismissing) return@detectHorizontalDragGestures
                            val width = panelWidthPx.toFloat().coerceAtLeast(1f)
                            val next = (slideFraction.value + (dragAmount / width)).coerceIn(-1f, 0f)
                            if (next != slideFraction.value) {
                                change.consume()
                                scope.launch { slideFraction.snapTo(next) }
                            }
                        },
                        onDragEnd = {
                            if (dismissing) return@detectHorizontalDragGestures
                            if (slideFraction.value <= -0.25f) {
                                dismissWithSlide()
                            } else {
                                scope.launch {
                                    slideFraction.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            if (dismissing) return@detectHorizontalDragGestures
                            scope.launch {
                                slideFraction.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.displayCutout
                            .union(WindowInsets.statusBars)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Start)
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
                        Text(
                            bookTitle,
                            color = palette.text,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            chapterProgressLabel,
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeTab == 0) {
                            Surface(
                                onClick = {
                                    showTocFilter = !showTocFilter
                                    if (!showTocFilter) tocQuery = ""
                                },
                                color = if (showTocFilter || tocQuery.isNotBlank()) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (showTocFilter || tocQuery.isNotBlank()) palette.primaryBorder else palette.border
                                )
                            ) {
                                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                    BfSearchIcon(
                                        tint = if (showTocFilter || tocQuery.isNotBlank()) palette.primary else palette.textMuted,
                                        size = 15.dp
                                    )
                                }
                            }
                            Surface(
                                onClick = { reverseOrder = !reverseOrder },
                                color = if (reverseOrder) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (reverseOrder) palette.primaryBorder else palette.border)
                            ) {
                                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                    BfSwapVertIcon(
                                        tint = if (reverseOrder) palette.primary else palette.textMuted,
                                        size = 15.dp
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = ::dismissWithSlide,
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                            }
                        }
                    }
                }

                // 4-Tab Bar: Contents | Marks | Notes | Images (equal width)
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
                        3 to "Images (${imagePaths.size})"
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
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = palette.border)

                when (activeTab) {
                    0 -> {
                        if (showTocFilter || tocQuery.isNotBlank()) {
                            val totalChapters = if (displayToc.isNotEmpty()) displayToc.size else displaySpine.size
                            val matchChapters = if (displayToc.isNotEmpty()) filteredToc.size else filteredSpine.size
                            TocFilterBar(
                                query = tocQuery,
                                matchCount = matchChapters,
                                totalCount = totalChapters,
                                onQueryChange = { tocQuery = it },
                                palette = palette
                            )
                            HorizontalDivider(color = palette.border)
                        }
                        val emptyFilter = tocQuery.isNotBlank() &&
                            ((displayToc.isNotEmpty() && filteredToc.isEmpty()) ||
                                (displayToc.isEmpty() && filteredSpine.isEmpty()))
                        if (emptyFilter) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "No chapters match \"$tocQuery\".",
                                        color = palette.textMuted,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    OutlinedButton(
                                        onClick = { tocQuery = "" },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.border),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Clear Filter", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = tocListState,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (pageList.isNotEmpty()) {
                                    item(key = "print-pages-header") {
                                        Surface(
                                            onClick = { showPrintPages = !showPrintPages },
                                            color = palette.surfaceInput,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.border),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Print Pages (${pageList.size})",
                                                    color = palette.text,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (showPrintPages) "Hide" else "Show",
                                                    color = palette.primary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                    if (showPrintPages) {
                                        itemsIndexed(
                                            items = pageList,
                                            key = { idx, pg -> "pg-${pg.label}-${pg.href}-$idx" }
                                        ) { _, pg ->
                                            Surface(
                                                onClick = {
                                                    onSelectTocHref(pg.href)
                                                    onDismiss()
                                                },
                                                color = Color.Transparent,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "p. ${pg.label}",
                                                        color = palette.text,
                                                        fontSize = 12.sp
                                                    )
                                                    Text(
                                                        text = "Jump",
                                                        color = palette.textMuted,
                                                        fontSize = 10.5.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (displayToc.isNotEmpty()) {
                                    itemsIndexed(
                                        items = filteredToc,
                                        key = { idx, entry -> "${entry.href}#$idx" }
                                    ) { idx, entry ->
                                        val isCurrent = idx == activeTocIndex
                                        Surface(
                                            onClick = {
                                                onSelectTocHref(entry.href)
                                                onDismiss()
                                            },
                                            color = if (isCurrent) palette.primarySoft else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = (10 + entry.level * 12).dp,
                                                        end = 10.dp,
                                                        top = 6.dp,
                                                        bottom = 6.dp
                                                    ),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = entry.title,
                                                    color = if (isCurrent) palette.primary else palette.text,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    items(filteredSpine, key = { it.index }) { item ->
                                        val isCurrent = item.index == currentChapterIndex
                                        Surface(
                                            onClick = {
                                                onSelectSpineIndex(item.index)
                                                onDismiss()
                                            },
                                            color = if (isCurrent) palette.primarySoft else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = item.title,
                                                    color = if (isCurrent) palette.primary else palette.text,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Sort",
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BookmarkSortMode.entries.forEach { mode ->
                                        val selected = bookmarkSortMode == mode
                                        Surface(
                                            onClick = { bookmarkSortMode = mode },
                                            color = if (selected) palette.primarySoft else palette.surfaceCard,
                                            shape = RoundedCornerShape(palette.buttonRadius),
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) palette.primary else palette.border
                                            )
                                        ) {
                                            Text(
                                                text = mode.label,
                                                color = if (selected) palette.primary else palette.textMuted,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = palette.border)
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                items(sortedBookmarks, key = { it.id }) { bm ->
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
                        if (annotations.isNotEmpty() || (bookmarks.isNotEmpty() && (onCopyNotes != null || onExportNotes != null))) {
                            AnnotationsToolbarSection(
                                query = notesQuery,
                                filterMode = notesFilterMode,
                                availableColors = availableNoteColors,
                                selectedColorHex = notesColorFilter,
                                filteredCount = filteredAnnotations.size,
                                totalCount = annotations.size,
                                bookmarkCount = bookmarks.size,
                                onQueryChange = { notesQuery = it },
                                onFilterModeChange = { notesFilterMode = it },
                                onSelectColorHex = { notesColorFilter = it },
                                onCopyNotes = if (onCopyNotes != null) {
                                    { includeBm ->
                                        onCopyNotes(filteredAnnotations, if (includeBm) bookmarks else emptyList())
                                    }
                                } else null,
                                onExportNotes = if (onExportNotes != null) {
                                    { format, includeBm ->
                                        onExportNotes(filteredAnnotations, if (includeBm) bookmarks else emptyList(), format)
                                    }
                                } else null,
                                palette = palette
                            )
                            HorizontalDivider(color = palette.border)
                        }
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
                        } else if (filteredAnnotations.isEmpty()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        if (notesQuery.isNotBlank()) "No highlights match \"$notesQuery\"."
                                        else "No highlights match this filter.",
                                        color = palette.textMuted,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            notesQuery = ""
                                            notesFilterMode = AnnotationFilterMode.ALL
                                            notesColorFilter = null
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, palette.border),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Clear Filter", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                items(filteredAnnotations, key = { it.id }) { ann ->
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
                        val hasOrderedScan = imageRefs.isNotEmpty()
                        val effectiveRefs = remember(imageRefs, imagePaths) {
                            if (imageRefs.isNotEmpty()) {
                                imageRefs
                            } else {
                                imagePaths.map { path ->
                                    EpubImageRef(path = path, spineIndex = null, chapterTitle = null, indexInChapter = 0)
                                }
                            }
                        }
                        if (effectiveRefs.isEmpty()) {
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
                            val firstUnreferencedIndex = remember(effectiveRefs, hasOrderedScan) {
                                if (!hasOrderedScan) -1 else effectiveRefs.indexOfFirst { it.spineIndex == null }
                            }
                            val referencedPairs = remember(effectiveRefs, firstUnreferencedIndex) {
                                if (firstUnreferencedIndex >= 0) {
                                    (0 until firstUnreferencedIndex).toList().chunked(2)
                                } else {
                                    effectiveRefs.indices.toList().chunked(2)
                                }
                            }
                            val unreferencedPairs = remember(effectiveRefs, firstUnreferencedIndex) {
                                if (firstUnreferencedIndex >= 0) {
                                    (firstUnreferencedIndex until effectiveRefs.size).toList().chunked(2)
                                } else {
                                    emptyList()
                                }
                            }
                            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${effectiveRefs.size} illustrations & assets",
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
                                    items(
                                        items = referencedPairs,
                                        key = { pair -> "ref:${pair.first()}:${effectiveRefs[pair.first()].path}" }
                                    ) { pairIndices ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pairIndices.forEach { idx ->
                                                val ref = effectiveRefs[idx]
                                                val chapterIdx = ref.spineIndex
                                                val caption = if (chapterIdx != null) {
                                                    "${ref.chapterTitle ?: "Section ${chapterIdx + 1}"} · Illustration ${ref.indexInChapter}"
                                                } else {
                                                    ref.path.substringAfterLast('/')
                                                }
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
                                                            path = ref.path,
                                                            cacheScope = bookTitle,
                                                            readImageBytes = readImageBytes,
                                                            openImageStream = openImageStream,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(108.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(palette.surfaceInput)
                                                        )
                                                        Text(
                                                            caption,
                                                            color = if (chapterIdx != null) palette.text else palette.textMuted,
                                                            fontSize = 10.sp,
                                                            fontWeight = if (chapterIdx != null) FontWeight.Medium else FontWeight.Normal,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (chapterIdx != null && onGoToChapter != null) {
                                                            Text(
                                                                "Go to chapter",
                                                                color = palette.primary,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                modifier = Modifier.clickable {
                                                                    onDismiss()
                                                                    onGoToChapter(chapterIdx)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (pairIndices.size == 1) Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                    if (unreferencedPairs.isNotEmpty()) {
                                        item(key = "not-in-text-header") {
                                            Text(
                                                "Not in the text",
                                                color = palette.textMuted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp)
                                            )
                                        }
                                        items(
                                            items = unreferencedPairs,
                                            key = { pair -> "unref:${pair.first()}:${effectiveRefs[pair.first()].path}" }
                                        ) { pairIndices ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                pairIndices.forEach { idx ->
                                                    val ref = effectiveRefs[idx]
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
                                                                path = ref.path,
                                                                cacheScope = bookTitle,
                                                                readImageBytes = readImageBytes,
                                                                openImageStream = openImageStream,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(108.dp)
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .background(palette.surfaceInput)
                                                            )
                                                            Text(
                                                                ref.path.substringAfterLast('/'),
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
}

@Composable
internal fun EpubLazyThumbnail(
    path: String,
    cacheScope: String,
    readImageBytes: suspend (String) -> ByteArray?,
    openImageStream: ((String) -> InputStream?)? = null,
    modifier: Modifier = Modifier
) {
    val isSvg = remember(path) { path.substringAfterLast('.', "").equals("svg", ignoreCase = true) }
    val bmpState = produceState<ImageBitmap?>(initialValue = null, cacheScope, path) {
        if (isSvg) {
            value = null
            return@produceState
        }
        val cacheKey = "thumb:$cacheScope:$path"
        val cached = BookFlowBitmapCache.getCachedBytesBitmap(cacheKey)?.first
        if (cached != null) {
            value = cached
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            if (openImageStream != null) {
                val streamed = BookFlowBitmapCache.decodeSampledStream(
                    cacheKey = cacheKey,
                    openStream = { openImageStream(path) },
                    maxDimensionPx = 480,
                    preferRgb565 = true
                )
                if (streamed != null && streamed.first != null) {
                    return@withContext streamed.first
                }
            }
            val bytes = readImageBytes(path) ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null
            BookFlowBitmapCache.decodeSampledBytes(
                cacheKey = cacheKey,
                bytes = bytes,
                maxDimensionPx = 480,
                preferRgb565 = true
            ).first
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
fun GlossaryDrawer(
    bookId: String?,
    prefillOriginal: String = "",
    rules: List<GlossaryRuleRecord>,
    paragraphEdits: List<ParagraphEditRecord> = emptyList(),
    palette: ResolvedUiPalette,
    onAddRule: (original: String, replacement: String, caseSensitive: Boolean, wholeWord: Boolean, global: Boolean) -> Unit,
    onEditRule: (ruleId: String, original: String, replacement: String, caseSensitive: Boolean, wholeWord: Boolean, global: Boolean) -> Unit,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onSetAllRulesEnabled: (enabled: Boolean) -> Unit = {},
    onClearDisabledRules: () -> Unit = {},
    onExportGlossary: ((rules: List<GlossaryRuleRecord>, format: GlossaryPackFormat) -> Unit)? = null,
    onImportGlossary: ((strategy: GlossaryConflictStrategy) -> Unit)? = null,
    onToggleParagraphEdit: (String) -> Unit = {},
    onEditParagraphRecord: (ParagraphEditRecord) -> Unit = {},
    onDeleteParagraphEdit: (String) -> Unit = {},
    onExportModifiedEpub: (() -> Unit)? = null,
    onOpenBookTools: ((Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var editingRuleId by remember { mutableStateOf<String?>(null) }
    var origDraft by remember(prefillOriginal) { mutableStateOf(prefillOriginal) }
    var replDraft by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var wholeWord by remember { mutableStateOf(true) }
    var isGlobal by remember { mutableStateOf(bookId == null) }
    var filterQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(GlossaryFilterMode.ALL) }

    val scoped = remember(rules, bookId) {
        rules.filter { it.bookId == null || it.bookId == bookId }
    }
    val activeRuleCount = remember(scoped) { scoped.count { it.enabled } }
    val disabledRuleCount = scoped.size - activeRuleCount
    val filteredRules = remember(scoped, filterQuery, filterMode) {
        scoped.filter { rule ->
            GlossaryTransferEngine.matchesFilter(
                originalTerm = rule.originalTerm,
                replacementTerm = rule.replacementTerm,
                isGlobal = rule.bookId == null,
                enabled = rule.enabled,
                query = filterQuery,
                mode = filterMode
            )
        }
    }
    val bookParaEdits = remember(paragraphEdits, bookId) {
        if (bookId == null) emptyList() else paragraphEdits.filter { it.bookId == bookId }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Term & Paragraph Edits", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Non-destructive edits across chapters, search & EPUB export", color = palette.textMuted, fontSize = 10.5.sp)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                        }
                    }
                }
                if (bookId != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to "Terms (${scoped.size})",
                            1 to "Paragraphs (${bookParaEdits.size})"
                        ).forEach { (idx, label) ->
                            val selected = activeTab == idx
                            Surface(
                                onClick = { activeTab = idx },
                                color = if (selected) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.primary else palette.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }
                    if (onOpenBookTools != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "Consistency", 1 to "Find & Replace", 2 to "Health").forEach { (tabIdx, label) ->
                                Surface(
                                    onClick = {
                                        onDismiss()
                                        onOpenBookTools(tabIdx)
                                    },
                                    color = palette.surfaceInput,
                                    shape = RoundedCornerShape(7.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = label,
                                        color = palette.primary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (activeTab == 0 || bookId == null) {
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

                        GlossaryToolbarSection(
                            hasBookScope = bookId != null,
                            query = filterQuery,
                            filterMode = filterMode,
                            totalCount = scoped.size,
                            activeCount = activeRuleCount,
                            disabledCount = disabledRuleCount,
                            exportCount = filteredRules.size,
                            onQueryChange = { filterQuery = it },
                            onFilterModeChange = { filterMode = it },
                            onEnableAll = { onSetAllRulesEnabled(true) },
                            onDisableAll = { onSetAllRulesEnabled(false) },
                            onClearDisabled = onClearDisabledRules,
                            onExportGlossary = if (onExportGlossary != null) {
                                { format -> onExportGlossary(filteredRules, format) }
                            } else null,
                            onImportGlossary = onImportGlossary,
                            palette = palette
                        )

                        if (scoped.isEmpty()) {
                            Text(
                                "No glossary rules yet. Add character/place name replacements above or import a JSON/CSV/TSV pack.",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
                            )
                        } else if (filteredRules.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    if (filterQuery.isNotBlank()) "No rules match \"$filterQuery\"."
                                    else "No rules match this filter.",
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = {
                                        filterQuery = ""
                                        filterMode = GlossaryFilterMode.ALL
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Clear Filter", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredRules, key = { it.id }) { rule ->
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
                    } else {
                        if (bookParaEdits.isEmpty()) {
                            Text(
                                "No modified paragraphs yet.\nSelect any text in a chapter and tap \"Edit Para\" to rewrite or paste retranslated text.",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 12.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(bookParaEdits, key = { it.id }) { edit ->
                                    Surface(
                                        color = palette.surfaceCard,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${edit.chapterTitle} (#${edit.chapterIndex + 1})",
                                                    color = palette.primary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    AppToggleSwitch(
                                                        checked = edit.enabled,
                                                        onCheckedChange = { onToggleParagraphEdit(edit.id) },
                                                        palette = palette
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .clickable { onEditParagraphRecord(edit) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        BfNoteIcon(tint = palette.textMuted, size = 14.dp)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .clickable { onDeleteParagraphEdit(edit.id) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        BfTrashIcon(tint = Color(0xFFF87171), size = 14.dp)
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "Original: ${edit.originalText}",
                                                color = palette.textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = edit.editedText,
                                                color = if (edit.enabled) palette.text else palette.textMuted,
                                                fontSize = 12.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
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
                                enabled = scoped.any { it.enabled } || bookParaEdits.any { it.enabled },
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
