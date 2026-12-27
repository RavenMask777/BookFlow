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
import androidx.compose.runtime.mutableIntStateOf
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

private data class SearchNavTarget(
    val matchIdx: Int,
    val occIdx: Int,
    val chapterIndex: Int,
    val fragmentId: String?,
    val structuralPath: String,
    val quoteExact: String
)

@Composable
internal fun ReaderSearchPanel(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    lastSearchedQuery: String,
    searchMatches: List<InBookSearchMatch>,
    isSearching: Boolean,
    searchProgressText: String = "",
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
    onJumpToMatch: (matchIndex: Int, chapterIndex: Int, fragmentId: String?, structuralPath: String, quoteExact: String) -> Unit,
    onClosePanel: () -> Unit
) {
    var expandedChapters by remember(lastSearchedQuery, currentChapterOnly) {
        mutableStateOf<Set<Int>>(emptySet())
    }
    var activeNavIdx by remember(lastSearchedQuery, currentChapterOnly, searchMatches) {
        mutableIntStateOf(if (searchMatches.isNotEmpty()) 0 else -1)
    }

    val totalHits = remember(searchMatches) {
        searchMatches.sumOf { it.matchCount.coerceAtLeast(1) }
    }

    // V219-1: Flatten all surfaced occurrences so < / > step cleanly in BOTH This Chapter & Whole Book.
    val navTargets = remember(searchMatches) {
        buildList {
            searchMatches.forEachIndexed { matchIdx, hit ->
                if (hit.occurrences.isNotEmpty()) {
                    hit.occurrences.forEachIndexed { occIdx, occ ->
                        add(
                            SearchNavTarget(
                                matchIdx = matchIdx,
                                occIdx = occIdx,
                                chapterIndex = hit.chapterIndex,
                                fragmentId = occ.fragmentId,
                                structuralPath = occ.structuralPath,
                                quoteExact = occ.quoteExact
                            )
                        )
                    }
                } else {
                    add(
                        SearchNavTarget(
                            matchIdx = matchIdx,
                            occIdx = 0,
                            chapterIndex = hit.chapterIndex,
                            fragmentId = hit.fragmentId,
                            structuralPath = hit.firstStructuralPath,
                            quoteExact = hit.firstQuoteExact
                        )
                    )
                }
            }
        }
    }

    fun effectiveQueryForRun(raw: String): String {
        val preserveWs = raw.isNotEmpty() &&
            (raw.isBlank() || raw.first().isWhitespace() || raw.last().isWhitespace())
        return if (preserveWs) raw else raw.trim()
    }

    fun submitSearch(
        q: String = searchQuery,
        cs: Boolean = caseSensitive,
        ww: Boolean = wholeWord,
        chOnly: Boolean = currentChapterOnly
    ) {
        val eff = effectiveQueryForRun(q)
        if (eff.isNotEmpty()) {
            onRunSearch(eff, cs, ww, chOnly)
        }
    }

    fun jumpToNavIndex(targetIdx: Int) {
        val target = navTargets.getOrNull(targetIdx) ?: return
        activeNavIdx = targetIdx
        onJumpToMatch(
            target.matchIdx,
            target.chapterIndex,
            target.fragmentId,
            target.structuralPath,
            target.quoteExact
        )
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
                            onValueChange = { next ->
                                val wasNonEmpty = searchQuery.isNotEmpty()
                                onSearchQueryChange(next)
                                // V219-6: Clear stale matches when user backspaces query to empty.
                                if (wasNonEmpty && next.isEmpty()) {
                                    onClearSearch()
                                }
                            },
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
                        val effective = effectiveQueryForRun(searchQuery.ifEmpty { lastSearchedQuery })
                        onRunSearch(effective, caseSensitive, wholeWord, false)
                    }
                }
            )
            SearchOptionChip(
                label = "This Chapter",
                selected = currentChapterOnly,
                palette = palette,
                onClick = {
                    if (!currentChapterOnly) {
                        val effective = effectiveQueryForRun(searchQuery.ifEmpty { lastSearchedQuery })
                        onRunSearch(effective, caseSensitive, wholeWord, true)
                    }
                }
            )
            SearchOptionChip(
                label = "Aa",
                selected = caseSensitive,
                palette = palette,
                onClick = {
                    val effective = effectiveQueryForRun(searchQuery.ifEmpty { lastSearchedQuery })
                    onRunSearch(effective, !caseSensitive, wholeWord, currentChapterOnly)
                }
            )
            SearchOptionChip(
                label = "Word",
                selected = wholeWord,
                palette = palette,
                onClick = {
                    val effective = effectiveQueryForRun(searchQuery.ifEmpty { lastSearchedQuery })
                    onRunSearch(effective, caseSensitive, !wholeWord, currentChapterOnly)
                }
            )
        }

        // V219-8: Live scan progress during long whole-book searches
        if (isSearching && searchProgressText.isNotBlank()) {
            Text(
                text = searchProgressText,
                color = palette.textMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        // Recent searches (only when box is empty and no stale matches remain)
        if (searchQuery.isEmpty() && searchMatches.isEmpty() && recentSearches.isNotEmpty() && !isSearching) {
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
        if (lastSearchedQuery.isNotEmpty() && !isSearching) {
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
                        truncated = searchTruncated,
                        preserveWhitespace = lastSearchedQuery.isNotEmpty() &&
                            (lastSearchedQuery.isBlank() || lastSearchedQuery.first().isWhitespace() || lastSearchedQuery.last().isWhitespace())
                    ),
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (navTargets.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val displayIdx = if (activeNavIdx in navTargets.indices) activeNavIdx + 1 else 0
                        Text(
                            text = "$displayIdx/${navTargets.size}",
                            color = palette.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        SearchStepButton(
                            label = "‹",
                            palette = palette,
                            onClick = {
                                val nextIdx = if (activeNavIdx in navTargets.indices) {
                                    (activeNavIdx - 1 + navTargets.size) % navTargets.size
                                } else {
                                    navTargets.lastIndex
                                }
                                jumpToNavIndex(nextIdx)
                            }
                        )
                        SearchStepButton(
                            label = "›",
                            palette = palette,
                            onClick = {
                                val nextIdx = if (activeNavIdx in navTargets.indices) {
                                    (activeNavIdx + 1) % navTargets.size
                                } else {
                                    0
                                }
                                jumpToNavIndex(nextIdx)
                            }
                        )
                    }
                }
            }
        }

        // Results list
        if (searchMatches.isNotEmpty()) {
            val activeNavTarget = navTargets.getOrNull(activeNavIdx)
            val preserveWs = lastSearchedQuery.isNotEmpty() && lastSearchedQuery.isBlank()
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
                    val isActive = idx == (activeNavTarget?.matchIdx ?: activeMatchIndex)
                    val extraOccurrences = if (hit.occurrences.size > 1) hit.occurrences else emptyList()
                    val isExpanded = currentChapterOnly || hit.chapterIndex in expandedChapters
                    val highlightedPrimary = remember(
                        hit.snippet,
                        hit.matchStartInSnippet,
                        hit.matchEndInSnippet,
                        lastSearchedQuery,
                        caseSensitive,
                        wholeWord,
                        preserveWs,
                        palette.primary,
                        palette.primarySoft
                    ) {
                        buildHighlightedSearchSnippet(
                            snippet = hit.snippet,
                            query = lastSearchedQuery,
                            caseSensitive = caseSensitive,
                            wholeWord = wholeWord,
                            guaranteedStart = hit.matchStartInSnippet,
                            guaranteedEnd = hit.matchEndInSnippet,
                            preserveWhitespace = preserveWs,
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
                                    val firstNav = navTargets.indexOfFirst { it.matchIdx == idx }
                                    if (firstNav >= 0) activeNavIdx = firstNav
                                    onJumpToMatch(
                                        idx,
                                        hit.chapterIndex,
                                        hit.fragmentId,
                                        hit.firstStructuralPath,
                                        hit.firstQuoteExact
                                    )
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
                                    val isOccActive = activeNavTarget?.matchIdx == idx && activeNavTarget.occIdx == occIdx
                                    val highlightedOcc = buildHighlightedSearchSnippet(
                                        snippet = occ.snippet,
                                        query = lastSearchedQuery,
                                        caseSensitive = caseSensitive,
                                        wholeWord = wholeWord,
                                        guaranteedStart = occ.matchStart,
                                        guaranteedEnd = occ.matchEnd,
                                        preserveWhitespace = preserveWs,
                                        palette = palette
                                    )
                                    if (occIdx > 0) {
                                        HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
                                    }
                                    Text(
                                        text = highlightedOcc,
                                        color = if (isOccActive) palette.text else palette.textMuted,
                                        fontSize = 11.sp,
                                        fontWeight = if (isOccActive) FontWeight.Medium else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val targetNav = navTargets.indexOfFirst { it.matchIdx == idx && it.occIdx == occIdx }
                                                if (targetNav >= 0) activeNavIdx = targetNav
                                                onJumpToMatch(
                                                    idx,
                                                    hit.chapterIndex,
                                                    occ.fragmentId,
                                                    occ.structuralPath,
                                                    occ.quoteExact
                                                )
                                            }
                                            .padding(vertical = 3.dp)
                                    )
                                }
                                // V219-7: Clearly indicate when occurrence list is capped below total chapter hits.
                                if (hit.occurrences.size < hit.matchCount) {
                                    Text(
                                        text = "Showing ${hit.occurrences.size} of ${hit.matchCount} matches",
                                        color = palette.textMuted,
                                        fontSize = 9.5.sp,
                                        modifier = Modifier.padding(top = 2.dp)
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
                                if (hit.occurrences.size < hit.matchCount && hit.occurrences.size <= 1) {
                                    Text(
                                        text = "Showing ${hit.occurrences.size} of ${hit.matchCount} matches",
                                        color = palette.textMuted,
                                        fontSize = 9.5.sp
                                    )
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
    guaranteedStart: Int,
    guaranteedEnd: Int,
    preserveWhitespace: Boolean,
    palette: ResolvedUiPalette
): AnnotatedString {
    val guaranteed = if (guaranteedStart in 0 until snippet.length && guaranteedEnd in (guaranteedStart + 1)..snippet.length) {
        guaranteedStart until guaranteedEnd
    } else {
        null
    }
    val ranges = BookSearchEngine.findSnippetHighlightRanges(
        snippet = snippet,
        query = query,
        caseSensitive = caseSensitive,
        wholeWord = wholeWord,
        guaranteedRange = guaranteed,
        preserveWhitespace = preserveWhitespace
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
