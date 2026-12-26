package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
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
import app.bookflow.core.book.GlossaryConflictStrategy
import app.bookflow.core.book.GlossaryFilterMode
import app.bookflow.core.book.GlossaryPackFormat

/**
 * Compact search, scope/status filter chips, batch toggle actions, and expandable
 * JSON/CSV/TSV import & export strips for [GlossaryDrawer].
 */
@Composable
internal fun GlossaryToolbarSection(
    hasBookScope: Boolean,
    query: String,
    filterMode: GlossaryFilterMode,
    totalCount: Int,
    activeCount: Int,
    disabledCount: Int,
    exportCount: Int,
    onQueryChange: (String) -> Unit,
    onFilterModeChange: (GlossaryFilterMode) -> Unit,
    onEnableAll: () -> Unit,
    onDisableAll: () -> Unit,
    onClearDisabled: () -> Unit,
    onExportGlossary: ((GlossaryPackFormat) -> Unit)?,
    onImportGlossary: ((GlossaryConflictStrategy) -> Unit)?,
    palette: ResolvedUiPalette
) {
    var openPanel by remember { mutableStateOf<String?>(null) } // "export" | "import" | null
    var confirmClearDisabled by remember(disabledCount) { mutableStateOf(false) }
    var importStrategy by remember { mutableStateOf(GlossaryConflictStrategy.SKIP_EXISTING) }

    val availableModes = remember(hasBookScope) {
        if (hasBookScope) GlossaryFilterMode.entries
        else GlossaryFilterMode.entries.filter { it != GlossaryFilterMode.THIS_BOOK }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text("Search rules...", color = palette.textMuted, fontSize = 11.sp)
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
                text = "$activeCount/$totalCount on",
                color = palette.textMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            availableModes.forEach { mode ->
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
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (totalCount > 0) {
                GlossaryActionChip(
                    label = "Enable All",
                    enabled = disabledCount > 0,
                    palette = palette,
                    onClick = {
                        confirmClearDisabled = false
                        onEnableAll()
                    }
                )
                GlossaryActionChip(
                    label = "Disable All",
                    enabled = activeCount > 0,
                    palette = palette,
                    onClick = {
                        confirmClearDisabled = false
                        onDisableAll()
                    }
                )
                if (confirmClearDisabled && disabledCount > 0) {
                    Surface(
                        onClick = {
                            confirmClearDisabled = false
                            onClearDisabled()
                        },
                        color = Color(0x26F87171),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(0x80F87171))
                    ) {
                        Text(
                            text = "Confirm Clear ($disabledCount)",
                            color = Color(0xFFF87171),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    GlossaryActionChip(
                        label = "Cancel",
                        enabled = true,
                        palette = palette,
                        onClick = { confirmClearDisabled = false }
                    )
                } else {
                    GlossaryActionChip(
                        label = "Clear Off",
                        enabled = disabledCount > 0,
                        palette = palette,
                        danger = disabledCount > 0,
                        onClick = { confirmClearDisabled = true }
                    )
                }
            }
            if (onExportGlossary != null && totalCount > 0) {
                GlossaryActionChip(
                    label = "Export",
                    enabled = exportCount > 0,
                    selected = openPanel == "export",
                    palette = palette,
                    onClick = {
                        confirmClearDisabled = false
                        openPanel = if (openPanel == "export") null else "export"
                    }
                )
            }
            if (onImportGlossary != null) {
                GlossaryActionChip(
                    label = "Import",
                    enabled = true,
                    selected = openPanel == "import",
                    palette = palette,
                    onClick = {
                        confirmClearDisabled = false
                        openPanel = if (openPanel == "import") null else "import"
                    }
                )
            }
        }

        if (openPanel == "export" && onExportGlossary != null && exportCount > 0) {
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
                        text = "Export $exportCount ${if (exportCount == 1) "rule" else "rules"}:",
                        color = palette.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    GlossaryPackFormat.entries.forEach { format ->
                        Surface(
                            onClick = {
                                openPanel = null
                                onExportGlossary(format)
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

        if (openPanel == "import" && onImportGlossary != null) {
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
                    GlossaryConflictStrategy.entries.forEach { strategy ->
                        val selected = strategy == importStrategy
                        Surface(
                            onClick = { importStrategy = strategy },
                            color = if (selected) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                        ) {
                            Text(
                                text = strategy.label,
                                color = if (selected) palette.primary else palette.textMuted,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            openPanel = null
                            onImportGlossary(importStrategy)
                        },
                        color = palette.primary,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Pick File",
                            color = palette.onPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossaryActionChip(
    label: String,
    enabled: Boolean,
    palette: ResolvedUiPalette,
    selected: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> palette.surfaceInput
        selected -> palette.primarySoft
        else -> palette.surfaceCard
    }
    val border = when {
        !enabled -> palette.border
        selected -> palette.primaryBorder
        else -> palette.border
    }
    val fg = when {
        !enabled -> palette.textMuted.copy(alpha = 0.45f)
        danger -> Color(0xFFF87171)
        selected -> palette.primary
        else -> palette.text
    }
    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
