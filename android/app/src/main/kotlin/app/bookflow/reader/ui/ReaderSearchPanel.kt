package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.book.BookSearchEngine
import app.bookflow.reader.data.InBookSearchMatch

@Composable
internal fun ReaderSearchPanel(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    lastSearchedQuery: String,
    searchMatches: List<InBookSearchMatch>,
    isSearching: Boolean,
    caseSensitive: Boolean,
    wholeWord: Boolean,
    currentChapterOnly: Boolean,
    searchTruncated: Boolean,
    recentSearches: List<String>,
    activeMatchIndex: Int,
    palette: ResolvedUiPalette,
    onRunSearch: (query: String, caseSensitive: Boolean, wholeWord: Boolean, currentChapterOnly: Boolean) -> Unit,
    onClearSearch: () -> Unit,
    onClearRecentSearches: () -> Unit,
    onJumpToMatch: (matchIndex: Int, chapterIndex: Int, fragmentId: String?) -> Unit,
    onClosePanel: () -> Unit
) {
    var expandedChapters by remember(lastSearchedQuery, currentChapterOnly) {
        mutableStateOf<Set<Int>>(emptySet())
    }

    val totalHits = remember(searchMatches) {
        searchMatches.sumOf { it.matchCount.coerceAtLeast(1) }
    }

    fun submitSearch(
        q: String = searchQuery,
        cs: Boolean = caseSensitive,
        ww: Boolean = wholeWord,
        chOnly: Boolean = currentChapterOnly
    ) {
        val trimmed = q.trim()
        if (trimmed.isNotEmpty()) {
            onRunSearch(trimmed, cs, ww, chOnly)
        }
    }

    HorizontalDivider(color = palette.border)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Input row + Find + Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = palette.surfaceInput,
                shape = RoundedCornerShape(palette.buttonRadius),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BfSearchIcon(tint = palette.textMuted, size = 15.dp)
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (currentChapterOnly) "Search in this chapter..." else "Search phrase in book...",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                            cursorBrush = SolidColor(palette.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clickable {
                                    onSearchQueryChange("")
                                    onClearSearch()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BfCloseIcon(tint = palette.textMuted, size = 13.dp)
                        }
                    }
                }
            }
            Surface(
                onClick = { submitSearch() },
                color = palette.primary,
                shape = RoundedCornerShape(palette.buttonRadius)
            ) {
                Text(
                    text = if (isSearching) "..." else "Find",
                    color = palette.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
            Surface(
                onClick = onClosePanel,
                color = palette.surfaceCard,
                shape = RoundedCornerShape(palette.buttonRadius),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BfCloseIcon(tint = palette.textMuted, size = 14.dp)
                }
            }
        }

        // Scope + Match options row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchOptionChip(
                label = "Whole Book",
                selected = !currentChapterOnly,
                palette = palette,
                onClick = {
                    if (currentChapterOnly) {
                        val effective = searchQuery.trim().ifEmpty { lastSearchedQuery }
                        if (effective.isNotEmpty()) {
                            onRunSearch(effective, caseSensitive, wholeWord, false)
                        } else {
                            onRunSearch("", caseSensitive, wholeWord, false)
                        }
                    }
                }
            )
            SearchOptionChip(
                label = "This Chapter",
                selected = currentChapterOnly,
                palette = palette,
                onClick = {
                    if (!currentChapterOnly) {
                        val effective = searchQuery.trim().ifEmpty { lastSearchedQuery }
                        if (effective.isNotEmpty()) {
                            onRunSearch(effective, caseSensitive, wholeWord, true)
                        } else {
                            onRunSearch("", caseSensitive, wholeWord, true)
                        }
                    }
                }
            )
            SearchOptionChip(
                label = "Aa",
                selected = caseSensitive,
                palette = palette,
                onClick = {
                    val next = !caseSensitive
                    val effective = searchQuery.trim().ifEmpty { lastSearchedQuery }
                    onRunSearch(effective, next, wholeWord, currentChapterOnly)
                }
            )
            SearchOptionChip(
                label = "Word",
                selected = wholeWord,
                palette = palette,
                onClick = {
                    val next = !wholeWord
                    val effective = searchQuery.trim().ifEmpty { lastSearchedQuery }
                    onRunSearch(effective, caseSensitive, next, currentChapterOnly)
                }
            )
        }

        // Recent searches (when query box is empty and user hasn't scrolled results)
        if (searchQuery.isBlank() && recentSearches.isNotEmpty() && !isSearching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent:",
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                recentSearches.forEach { term ->
                    Surface(
                        onClick = {
                            onSearchQueryChange(term)
                            onRunSearch(term, caseSensitive, wholeWord, currentChapterOnly)
                        },
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text(
                            text = term,
                            color = palette.text,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "Clear",
                    color = palette.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onClearRecentSearches() }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }

        // Summary + Prev/Next match stepping
        if (lastSearchedQuery.isNotBlank() && !isSearching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = BookSearchEngine.formatSearchScopeSummary(
                        query = lastSearchedQuery,
                        totalHits = totalHits,
                        chapterCount = searchMatches.size,
                        currentChapterOnly = currentChapterOnly,
                        truncated = searchTruncated
                    ),
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (searchMatches.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val displayIdx = if (activeMatchIndex in searchMatches.indices) activeMatchIndex + 1 else 0
                        Text(
                            text = "$displayIdx/${searchMatches.size}",
                            color = palette.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        SearchStepButton(
                            label = "‹",
                            palette = palette,
                            onClick = {
                                val nextIdx = if (activeMatchIndex in searchMatches.indices) {
                                    (activeMatchIndex - 1 + searchMatches.size) % searchMatches.size
                                } else {
                                    searchMatches.lastIndex
                                }
                                val target = searchMatches[nextIdx]
                                onJumpToMatch(nextIdx, target.chapterIndex, target.fragmentId)
                            }
                        )
                        SearchStepButton(
                            label = "›",
                            palette = palette,
                            onClick = {
                                val nextIdx = if (activeMatchIndex in searchMatches.indices) {
                                    (activeMatchIndex + 1) % searchMatches.size
                                } else {
                                    0
                                }
                                val target = searchMatches[nextIdx]
                                onJumpToMatch(nextIdx, target.chapterIndex, target.fragmentId)
                            }
                        )
                    }
                }
            }
        }

        // Results list
        if (searchMatches.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(
                    items = searchMatches,
                    key = { idx, hit -> "${hit.chapterIndex}:${hit.fragmentId.orEmpty()}:$idx" }
                ) { idx, hit ->
                    val isActive = idx == activeMatchIndex
                    val extraOccurrences = if (hit.occurrences.size > 1) hit.occurrences else emptyList()
                    val isExpanded = currentChapterOnly || hit.chapterIndex in expandedChapters
                    val highlightedPrimary = remember(
                        hit.snippet,
                        lastSearchedQuery,
                        caseSensitive,
                        wholeWord,
                        palette.primary,
                        palette.primarySoft
                    ) {
                        buildHighlightedSearchSnippet(
                            snippet = hit.snippet,
                            query = lastSearchedQuery,
                            caseSensitive = caseSensitive,
                            wholeWord = wholeWord,
                            palette = palette
                        )
                    }

                    Surface(
                        color = if (isActive) palette.primarySoft else palette.surfaceCard,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isActive) palette.primaryBorder else palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .clickable {
                                    onJumpToMatch(idx, hit.chapterIndex, hit.fragmentId)
                                }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = hit.chapterTitle,
                                    color = palette.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${hit.matchCount}×",
                                        color = palette.primary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (extraOccurrences.size > 1 && !currentChapterOnly) {
                                        Surface(
                                            onClick = {
                                                expandedChapters = if (hit.chapterIndex in expandedChapters) {
                                                    expandedChapters - hit.chapterIndex
                                                } else {
                                                    expandedChapters + hit.chapterIndex
                                                }
                                            },
                                            color = palette.surfaceInput,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, palette.border)
                                        ) {
                                            Text(
                                                text = if (isExpanded) "Hide" else "+${extraOccurrences.size - 1} more",
                                                color = palette.textMuted,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (isExpanded && extraOccurrences.size > 1) {
                                extraOccurrences.forEachIndexed { occIdx, occ ->
                                    val highlightedOcc = remember(
                                        occ.snippet,
                                        lastSearchedQuery,
                                        caseSensitive,
                                        wholeWord,
                                        palette.primary,
                                        palette.primarySoft
                                    ) {
                                        buildHighlightedSearchSnippet(
                                            snippet = occ.snippet,
                                            query = lastSearchedQuery,
                                            caseSensitive = caseSensitive,
                                            wholeWord = wholeWord,
                                            palette = palette
                                        )
                                    }
                                    if (occIdx > 0) {
                                        HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
                                    }
                                    Text(
                                        text = highlightedOcc,
                                        color = palette.textMuted,
                                        fontSize = 11.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onJumpToMatch(idx, hit.chapterIndex, occ.fragmentId)
                                            }
                                            .padding(vertical = 3.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = highlightedPrimary,
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchOptionChip(
    label: String,
    selected: Boolean,
    palette: ResolvedUiPalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) palette.primarySoft else palette.surfaceCard,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
    ) {
        Text(
            text = label,
            color = if (selected) palette.primary else palette.textMuted,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SearchStepButton(
    label: String,
    palette: ResolvedUiPalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = palette.surfaceCard,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun buildHighlightedSearchSnippet(
    snippet: String,
    query: String,
    caseSensitive: Boolean,
    wholeWord: Boolean,
    palette: ResolvedUiPalette
): AnnotatedString {
    val ranges = BookSearchEngine.findSnippetHighlightRanges(
        snippet = snippet,
        query = query,
        caseSensitive = caseSensitive,
        wholeWord = wholeWord
    )
    if (ranges.isEmpty()) return AnnotatedString(snippet)
    return buildAnnotatedString {
        append(snippet)
        val style = SpanStyle(
            color = palette.primary,
            background = palette.primarySoft,
            fontWeight = FontWeight.Bold
        )
        for (r in ranges) {
            val start = r.first.coerceIn(0, snippet.length)
            val end = (r.last + 1).coerceIn(start, snippet.length)
            if (end > start) {
                addStyle(style, start, end)
            }
        }
    }
}
