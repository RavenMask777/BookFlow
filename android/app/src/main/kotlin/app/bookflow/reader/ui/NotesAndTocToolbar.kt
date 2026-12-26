package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.book.AnnotationFilterMode
import app.bookflow.core.book.NotesExportFormat
import app.bookflow.reader.data.parseHexColorInt

/**
 * Compact inline chapter-title filter bar shown inside the Contents tab when toggled on.
 */
@Composable
internal fun TocFilterBar(
    query: String,
    matchCount: Int,
    totalCount: Int,
    onQueryChange: (String) -> Unit,
    palette: ResolvedUiPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = palette.surfaceInput,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.weight(1f).height(34.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BfSearchIcon(tint = palette.textMuted, size = 13.dp)
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("Filter chapters...", color = palette.textMuted, fontSize = 11.5.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = palette.text, fontSize = 11.5.sp),
                        cursorBrush = SolidColor(palette.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        BfCloseIcon(tint = palette.textMuted, size = 11.dp)
                    }
                }
            }
        }
        Text(
            text = "$matchCount/$totalCount",
            color = palette.textMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Compact search, style/color filter chips, copy, and expandable Markdown/Text/HTML export strip
 * for the Notes (highlights & annotations) tab in [TocAndBookmarksDrawer].
 */
@Composable
internal fun AnnotationsToolbarSection(
    query: String,
    filterMode: AnnotationFilterMode,
    availableColors: List<String>,
    selectedColorHex: String?,
    filteredCount: Int,
    totalCount: Int,
    bookmarkCount: Int,
    onQueryChange: (String) -> Unit,
    onFilterModeChange: (AnnotationFilterMode) -> Unit,
    onSelectColorHex: (String?) -> Unit,
    onCopyNotes: ((includeBookmarks: Boolean) -> Unit)?,
    onExportNotes: ((format: NotesExportFormat, includeBookmarks: Boolean) -> Unit)?,
    palette: ResolvedUiPalette
) {
    var showExportPanel by remember { mutableStateOf(false) }
    var includeBookmarks by remember(bookmarkCount) { mutableStateOf(bookmarkCount > 0) }
    val hasAnythingToExport = filteredCount > 0 || (includeBookmarks && bookmarkCount > 0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = palette.surfaceInput,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.weight(1f).height(34.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BfSearchIcon(tint = palette.textMuted, size = 13.dp)
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text("Search quotes or notes...", color = palette.textMuted, fontSize = 11.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 11.5.sp),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { onQueryChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            BfCloseIcon(tint = palette.textMuted, size = 11.dp)
                        }
                    }
                }
            }
            Text(
                text = "$filteredCount/$totalCount",
                color = palette.textMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnnotationFilterMode.entries.forEach { mode ->
                val selected = mode == filterMode
                Surface(
                    onClick = { onFilterModeChange(mode) },
                    color = if (selected) palette.primarySoft else palette.surfaceCard,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) palette.primary else palette.textMuted,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (availableColors.size >= 2) {
                availableColors.forEach { hex ->
                    val selected = selectedColorHex.equals(hex, ignoreCase = true)
                    Surface(
                        onClick = { onSelectColorHex(if (selected) null else hex) },
                        color = if (selected) palette.primarySoft else palette.surfaceCard,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(Color(parseHexColorInt(hex)))
                            )
                        }
                    }
                }
            }
        }

        if (onCopyNotes != null || onExportNotes != null) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bookmarkCount > 0) {
                    Surface(
                        onClick = { includeBookmarks = !includeBookmarks },
                        color = if (includeBookmarks) palette.primarySoft else palette.surfaceCard,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (includeBookmarks) palette.primaryBorder else palette.border)
                    ) {
                        Text(
                            text = if (includeBookmarks) "+ Marks ($bookmarkCount)" else "Marks Off",
                            color = if (includeBookmarks) palette.primary else palette.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (onCopyNotes != null) {
                    Surface(
                        onClick = { if (hasAnythingToExport) onCopyNotes(includeBookmarks) },
                        enabled = hasAnythingToExport,
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text(
                            text = "Copy MD",
                            color = if (hasAnythingToExport) palette.text else palette.textMuted.copy(alpha = 0.45f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (onExportNotes != null) {
                    Surface(
                        onClick = { if (hasAnythingToExport) showExportPanel = !showExportPanel },
                        enabled = hasAnythingToExport,
                        color = if (showExportPanel && hasAnythingToExport) palette.primarySoft else palette.surfaceCard,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (showExportPanel && hasAnythingToExport) palette.primaryBorder else palette.border
                        )
                    ) {
                        Text(
                            text = "Export Notes",
                            color = when {
                                !hasAnythingToExport -> palette.textMuted.copy(alpha = 0.45f)
                                showExportPanel -> palette.primary
                                else -> palette.text
                            },
                            fontSize = 10.sp,
                            fontWeight = if (showExportPanel) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (showExportPanel && onExportNotes != null && hasAnythingToExport) {
            Surface(
                color = palette.surfaceCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Save as:",
                        color = palette.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    NotesExportFormat.entries.forEach { format ->
                        Surface(
                            onClick = {
                                showExportPanel = false
                                onExportNotes(format, includeBookmarks)
                            },
                            color = palette.primarySoft,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, palette.primaryBorder)
                        ) {
                            Text(
                                text = format.extension.uppercase(),
                                color = palette.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
