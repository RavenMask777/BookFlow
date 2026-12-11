package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.DEFAULT_TAP_ZONES
import app.bookflow.reader.data.READER_THEME_PRESETS
import app.bookflow.reader.data.ReadingRulerStyle
import app.bookflow.reader.data.StatusBarTapAction
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import java.util.Locale

enum class SettingsTabId(val label: String) {
    VISUAL("Visual"),
    THEME("Themes"),
    STATUS("Status"),
    FOCUS("Focus"),
    CONTROL("Control")
}

@Composable
fun ReaderSettingsSheet(
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    palette: ResolvedUiPalette,
    isBenchmarkRunning: Boolean,
    initialTab: SettingsTabId = SettingsTabId.VISUAL,
    onUpdatePrefs: (next: AppReaderPrefs, preserveAnchor: Boolean, debounceMs: Long) -> Unit,
    onOpenFontLicenses: () -> Unit,
    onRunBenchmark: () -> Unit,
    onCopyBenchmarkJson: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showFontList by remember { mutableStateOf(false) }
    var editingTapZoneIndex by remember { mutableIntStateOf(-1) }
    var showDeveloperSection by remember { mutableStateOf(prefs.developerBenchmarkMode) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Upper live preview scrim (~27% height) so prose remains readable while tapping outside closes sheet
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // 100% Opaque Bottom Sheet (~73% height, blocks pointer bleed-through completely)
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 16.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.73f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Sheet Handle + Header
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(palette.border)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Reader Options",
                        color = palette.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { onUpdatePrefs(prefs.resetTypographyToEpubOriginal(), true, 0L) },
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(palette.pillRadius),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BfResetIcon(tint = palette.primary, size = 13.dp)
                                Text("EPUB Default", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            onClick = onDismiss,
                            color = palette.surfaceCard,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                            }
                        }
                    }
                }

                // 5-Tab Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SettingsTabId.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            color = if (selected) palette.primary else palette.surfaceCard,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, if (selected) palette.primary else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = tab.label,
                                color = if (selected) palette.onPrimary else palette.textMuted,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = palette.border)

                // Tab Content Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (activeTab) {
                        SettingsTabId.VISUAL -> {
                            VisualSettingsTab(
                                prefs = prefs,
                                fontManifest = fontManifest,
                                palette = palette,
                                showFontList = showFontList,
                                onToggleFontList = { showFontList = !showFontList },
                                onOpenFontLicenses = onOpenFontLicenses,
                                onUpdatePrefs = onUpdatePrefs
                            )
                        }

                        SettingsTabId.THEME -> {
                            ThemeSettingsTab(
                                prefs = prefs,
                                palette = palette,
                                onUpdatePrefs = onUpdatePrefs
                            )
                        }

                        SettingsTabId.STATUS -> {
                            StatusSettingsTab(
                                prefs = prefs,
                                palette = palette,
                                onUpdatePrefs = onUpdatePrefs
                            )
                        }

                        SettingsTabId.FOCUS -> {
                            FocusSettingsTab(
                                prefs = prefs,
                                palette = palette,
                                isBenchmarkRunning = isBenchmarkRunning,
                                showDeveloperSection = showDeveloperSection,
                                onToggleDeveloperSection = { showDeveloperSection = !showDeveloperSection },
                                onUpdatePrefs = onUpdatePrefs,
                                onRunBenchmark = onRunBenchmark,
                                onCopyBenchmarkJson = onCopyBenchmarkJson
                            )
                        }

                        SettingsTabId.CONTROL -> {
                            ControlSettingsTab(
                                prefs = prefs,
                                palette = palette,
                                editingZoneIndex = editingTapZoneIndex,
                                onSelectZoneCell = { editingTapZoneIndex = it },
                                onUpdatePrefs = onUpdatePrefs
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun VisualSettingsTab(
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    palette: ResolvedUiPalette,
    showFontList: Boolean,
    onToggleFontList: () -> Unit,
    onOpenFontLicenses: () -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    // Reading Mode & Engine
    SectionLabelText("Reading Mode & Pagination", palette)
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val isPaged = prefs.paginationMode != PaginationMode.VERTICAL_SCROLL
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = {
                        onUpdatePrefs(prefs.copy(paginationMode = PaginationMode.VERTICAL_SCROLL), true, 0L)
                    },
                    color = if (!isPaged) palette.primarySoft else palette.surfaceInput,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = BorderStroke(1.dp, if (!isPaged) palette.primaryBorder else palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BfReadingModeIcon(tint = if (!isPaged) palette.primary else palette.textMuted, isPaged = false, size = 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Vertical Scroll", color = if (!isPaged) palette.primary else palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    onClick = {
                        val nextMode = if (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) {
                            PaginationMode.PROTO_A_NATIVE_SCROLL
                        } else prefs.paginationMode
                        onUpdatePrefs(prefs.copy(paginationMode = nextMode), true, 0L)
                    },
                    color = if (isPaged) palette.primarySoft else palette.surfaceInput,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = BorderStroke(1.dp, if (isPaged) palette.primaryBorder else palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BfReadingModeIcon(tint = if (isPaged) palette.primary else palette.textMuted, isPaged = true, size = 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Horizontal Paged", color = if (isPaged) palette.primary else palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isPaged) {
                Text("Page Transition", color = palette.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PageTransitionMode.entries.forEach { tr ->
                        val selected = prefs.transitionMode == tr
                        Surface(
                            onClick = { onUpdatePrefs(prefs.copy(transitionMode = tr), true, 0L) },
                            color = if (selected) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                tr.label,
                                color = if (selected) palette.primary else palette.text,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Font Size + Family + Weight
    SectionLabelText("Typography", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            StepperSliderRow(
                label = "Font Size",
                valueText = "${prefs.fontSizePx} px",
                value = prefs.fontSizePx.toFloat(),
                valueRange = 12f..34f,
                onStepMinus = {
                    val next = (prefs.fontSizePx - 1).coerceIn(12, 34)
                    onUpdatePrefs(prefs.copy(fontSizePx = next), true, 0L)
                },
                onStepPlus = {
                    val next = (prefs.fontSizePx + 1).coerceIn(12, 34)
                    onUpdatePrefs(prefs.copy(fontSizePx = next), true, 0L)
                },
                onSliderChange = {
                    onUpdatePrefs(prefs.copy(fontSizePx = it.toInt()), true, 70L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)

            // Font Family Selector Row
            val activeFontLabel = if (prefs.fontId.equals("epub-default", ignoreCase = true)) {
                "EPUB Default"
            } else {
                fontManifest.firstOrNull { it.id.equals(prefs.fontId, ignoreCase = true) }?.familyName ?: prefs.fontId
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleFontList)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Font Family", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("11 bundled offline OFL fonts + EPUB Default", color = palette.textMuted, fontSize = 11.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(activeFontLabel, color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    BfChevronRightIcon(tint = palette.textMuted, size = 15.dp)
                }
            }

            if (showFontList) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceInput)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf("epub-default" to "EPUB Default (Publisher Font)") +
                        fontManifest.map { it.id to "${it.familyName} (${it.category})" }
                    options.forEach { (id, label) ->
                        val selected = prefs.fontId.equals(id, ignoreCase = true)
                        Surface(
                            onClick = { onUpdatePrefs(prefs.copy(fontId = id), true, 0L) },
                            color = if (selected) palette.primarySoft else palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, color = if (selected) palette.primary else palette.text, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                if (selected) BfCheckIcon(tint = palette.primary, size = 15.dp)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenFontLicenses,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("View OFL-1.1 Font Licenses", color = palette.textMuted, fontSize = 11.sp)
                    }
                }
            }

            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Font Weight",
                valueText = when (prefs.fontWeight) {
                    300 -> "300 Light"
                    400 -> "400 Reg"
                    500 -> "500 Med"
                    600 -> "600 Semi"
                    700 -> "700 Bold"
                    else -> "${prefs.fontWeight}"
                },
                value = prefs.fontWeight.toFloat(),
                valueRange = 300f..800f,
                onStepMinus = {
                    val next = ((prefs.fontWeight - 100) / 100 * 100).coerceIn(300, 800)
                    onUpdatePrefs(prefs.copy(fontWeight = next), true, 0L)
                },
                onStepPlus = {
                    val next = ((prefs.fontWeight + 100) / 100 * 100).coerceIn(300, 800)
                    onUpdatePrefs(prefs.copy(fontWeight = next), true, 0L)
                },
                onSliderChange = {
                    val snapped = ((it.toInt() + 50) / 100 * 100).coerceIn(300, 800)
                    onUpdatePrefs(prefs.copy(fontWeight = snapped), true, 70L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Font Scale",
                valueText = "${(prefs.fontScale * 100).toInt()}%",
                value = prefs.fontScale,
                valueRange = 0.7f..1.8f,
                onStepMinus = {
                    onUpdatePrefs(prefs.copy(fontScale = (prefs.fontScale - 0.05f).coerceIn(0.7f, 1.8f)), true, 0L)
                },
                onStepPlus = {
                    onUpdatePrefs(prefs.copy(fontScale = (prefs.fontScale + 0.05f).coerceIn(0.7f, 1.8f)), true, 0L)
                },
                onSliderChange = {
                    onUpdatePrefs(prefs.copy(fontScale = it), true, 70L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Bold Text",
                checked = prefs.fontWeight >= 600,
                onCheckedChange = { onUpdatePrefs(prefs.copy(fontWeight = if (it) 700 else 400), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Italic Style",
                checked = prefs.fontItalic,
                onCheckedChange = { onUpdatePrefs(prefs.copy(fontItalic = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Underline Text",
                checked = prefs.fontUnderline,
                onCheckedChange = { onUpdatePrefs(prefs.copy(fontUnderline = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Text Shadow",
                checked = prefs.textShadow,
                onCheckedChange = { onUpdatePrefs(prefs.copy(textShadow = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Auto Hyphenation",
                checked = prefs.hyphenation,
                onCheckedChange = { onUpdatePrefs(prefs.copy(hyphenation = it), true, 0L) },
                palette = palette
            )
        }
    }

    // Text Alignment
    SectionLabelText("Alignment", palette)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            "epub-default" to "Original",
            "left" to "Left",
            "center" to "Center",
            "right" to "Right",
            "justify" to "Justify"
        ).forEach { (id, label) ->
            val selected = prefs.textAlign == id
            Surface(
                onClick = { onUpdatePrefs(prefs.copy(textAlign = id), true, 0L) },
                color = if (selected) palette.primarySoft else palette.surfaceCard,
                shape = RoundedCornerShape(palette.buttonRadius),
                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    label,
                    color = if (selected) palette.primary else palette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }

    // Spacing & Margins
    SectionLabelText("Spacing & Page Margins", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            StepperSliderRow(
                label = "Line Spacing",
                valueText = String.format(Locale.US, "%.2f", prefs.lineHeight),
                value = prefs.lineHeight,
                valueRange = 1.1f..2.6f,
                onStepMinus = { onUpdatePrefs(prefs.copy(lineHeight = (prefs.lineHeight - 0.05f).coerceIn(1.1f, 2.6f)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(lineHeight = (prefs.lineHeight + 0.05f).coerceIn(1.1f, 2.6f)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(lineHeight = it), true, 70L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Paragraph Gap",
                valueText = String.format(Locale.US, "%.2f em", prefs.paragraphSpacingEm),
                value = prefs.paragraphSpacingEm,
                valueRange = 0f..2.2f,
                onStepMinus = { onUpdatePrefs(prefs.copy(paragraphSpacingEm = (prefs.paragraphSpacingEm - 0.1f).coerceIn(0f, 2.2f)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(paragraphSpacingEm = (prefs.paragraphSpacingEm + 0.1f).coerceIn(0f, 2.2f)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(paragraphSpacingEm = it), true, 70L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Letter Spacing",
                valueText = String.format(Locale.US, "%.2f em", prefs.letterSpacingEm),
                value = prefs.letterSpacingEm,
                valueRange = -0.04f..0.24f,
                onStepMinus = { onUpdatePrefs(prefs.copy(letterSpacingEm = (prefs.letterSpacingEm - 0.01f).coerceIn(-0.04f, 0.24f)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(letterSpacingEm = (prefs.letterSpacingEm + 0.01f).coerceIn(-0.04f, 0.24f)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(letterSpacingEm = it), true, 70L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Left Margin",
                valueText = "${prefs.marginLeftPx} px",
                value = prefs.marginLeftPx.toFloat(),
                valueRange = 4f..72f,
                onStepMinus = { onUpdatePrefs(prefs.copy(marginLeftPx = (prefs.marginLeftPx - 2).coerceIn(4, 72)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(marginLeftPx = (prefs.marginLeftPx + 2).coerceIn(4, 72)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(marginLeftPx = it.toInt()), true, 70L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Right Margin",
                valueText = "${prefs.marginRightPx} px",
                value = prefs.marginRightPx.toFloat(),
                valueRange = 4f..72f,
                onStepMinus = { onUpdatePrefs(prefs.copy(marginRightPx = (prefs.marginRightPx - 2).coerceIn(4, 72)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(marginRightPx = (prefs.marginRightPx + 2).coerceIn(4, 72)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(marginRightPx = it.toInt()), true, 70L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Top Margin",
                valueText = "${prefs.marginTopPx} px",
                value = prefs.marginTopPx.toFloat(),
                valueRange = 4f..72f,
                onStepMinus = { onUpdatePrefs(prefs.copy(marginTopPx = (prefs.marginTopPx - 2).coerceIn(4, 72)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(marginTopPx = (prefs.marginTopPx + 2).coerceIn(4, 72)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(marginTopPx = it.toInt()), true, 70L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Bottom Margin",
                valueText = "${prefs.marginBottomPx} px",
                value = prefs.marginBottomPx.toFloat(),
                valueRange = 4f..72f,
                onStepMinus = { onUpdatePrefs(prefs.copy(marginBottomPx = (prefs.marginBottomPx - 2).coerceIn(4, 72)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(marginBottomPx = (prefs.marginBottomPx + 2).coerceIn(4, 72)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(marginBottomPx = it.toInt()), true, 70L) },
                palette = palette
            )
        }
    }
}

@Composable
private fun ThemeSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    SectionLabelText("Reading Theme Presets (7)", palette)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        READER_THEME_PRESETS.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { theme ->
                    val selected = prefs.themePresetId == theme.id && prefs.customBgHex == null
                    Surface(
                        onClick = {
                            onUpdatePrefs(
                                prefs.copy(
                                    themePresetId = theme.id,
                                    customBgHex = null,
                                    customTextHex = null,
                                    customLinkHex = null,
                                    customFooterHex = null,
                                    overridePublisherColors = true
                                ),
                                false,
                                0L
                            )
                        },
                        color = Color(parseHexColorInt(theme.bgColor)),
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) palette.primary else Color(parseHexColorInt(theme.borderColor))
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    theme.name,
                                    color = Color(parseHexColorInt(theme.textColor)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (theme.isDark) "Night" else "Paper",
                                    color = Color(parseHexColorInt(theme.footerColor)),
                                    fontSize = 10.sp
                                )
                            }
                            if (selected) {
                                BfCheckIcon(tint = palette.primary, size = 16.dp)
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    SectionLabelText("Publisher & Custom Colors", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Override Book Colors",
                subtitle = "Force selected reading palette on chapter backgrounds & text",
                checked = prefs.overridePublisherColors,
                onCheckedChange = { onUpdatePrefs(prefs.copy(overridePublisherColors = it), false, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Use Publisher Styles",
                subtitle = "Keep embedded EPUB CSS when using EPUB Default font",
                checked = prefs.usePublisherStyles,
                onCheckedChange = { onUpdatePrefs(prefs.copy(usePublisherStyles = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            ColorHexSlotRow(
                label = "Page Background",
                hexValue = prefs.effectiveBgHex(),
                palette = palette,
                onApplyHex = { newHex ->
                    onUpdatePrefs(prefs.copy(customBgHex = normalizeHex(newHex, prefs.effectiveBgHex()), overridePublisherColors = true), false, 0L)
                }
            )
            HorizontalDivider(color = palette.border)
            ColorHexSlotRow(
                label = "Prose Text Color",
                hexValue = prefs.effectiveTextHex(),
                palette = palette,
                onApplyHex = { newHex ->
                    onUpdatePrefs(prefs.copy(customTextHex = normalizeHex(newHex, prefs.effectiveTextHex()), overridePublisherColors = true), false, 0L)
                }
            )
            HorizontalDivider(color = palette.border)
            ColorHexSlotRow(
                label = "Link / Accent Color",
                hexValue = prefs.effectiveLinkHex(),
                palette = palette,
                onApplyHex = { newHex ->
                    onUpdatePrefs(prefs.copy(customLinkHex = normalizeHex(newHex, prefs.effectiveLinkHex()), overridePublisherColors = true), false, 0L)
                }
            )
        }
    }
}

@Composable
private fun StatusSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    val sb = prefs.statusBar
    val readerBg = Color(parseHexColorInt(prefs.effectiveBgHex()))
    val footerFg = Color(parseHexColorInt(prefs.effectiveFooterHex()))

    // Live Mini Status Bar Preview
    SectionLabelText("Live Status Bar Preview", palette)
    Surface(
        color = readerBg,
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = buildString {
                if (sb.showChapterName) append("Chapter 1 · ")
                if (sb.showChapterPages) append("Page 2/8")
                if (sb.showProgress) append(" · 14%")
                if (sb.showBatteryTime) append(" · 11:42 PM")
                if (isEmpty()) append("Status Bar Hidden")
            },
            color = footerFg,
            fontSize = sb.fontSizeSp.sp,
            textAlign = when (sb.align) {
                "left" -> TextAlign.Start
                "right" -> TextAlign.End
                else -> TextAlign.Center
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sb.marginDp.dp, vertical = 10.dp)
        )
    }

    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Show Mini Status Bar",
                subtitle = "Dedicated bar above or below prose (never overlaps text)",
                checked = sb.visible,
                onCheckedChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(visible = it)), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Hide Phone Notification Panel",
                subtitle = "Immersive fullscreen status & navigation bars while reading",
                checked = prefs.hideNotificationPanel,
                onCheckedChange = { onUpdatePrefs(prefs.copy(hideNotificationPanel = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Chapter Name",
                checked = sb.showChapterName,
                onCheckedChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(showChapterName = it)), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Chapter Pages (Page X/Y)",
                checked = sb.showChapterPages,
                onCheckedChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(showChapterPages = it)), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Overall Book Progress (%)",
                checked = sb.showProgress,
                onCheckedChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(showProgress = it)), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Clock & Time",
                checked = sb.showBatteryTime,
                onCheckedChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(showBatteryTime = it)), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "12-Hour Clock",
                checked = sb.use12Hour,
                onCheckedChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(use12Hour = it)), true, 0L) },
                palette = palette
            )
        }
    }

    SectionLabelText("Position & Alignment", palette)
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Bottom Edge", true to "Top Edge").forEach { (isTop, label) ->
                    val selected = sb.positionTop == isTop
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(positionTop = isTop)), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, color = if (selected) palette.primary else palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("left" to "Left", "center" to "Center", "right" to "Right").forEach { (id, label) ->
                    val selected = sb.align == id
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(align = id)), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, color = if (selected) palette.primary else palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
            StepperSliderRow(
                label = "Status Font Size",
                valueText = "${sb.fontSizeSp} sp",
                value = sb.fontSizeSp.toFloat(),
                valueRange = 9f..16f,
                onStepMinus = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(fontSizeSp = (sb.fontSizeSp - 1).coerceIn(9, 16))), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(fontSizeSp = (sb.fontSizeSp + 1).coerceIn(9, 16))), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(fontSizeSp = it.toInt())), true, 0L) },
                palette = palette
            )
            StepperSliderRow(
                label = "Status Side Margin",
                valueText = "${sb.marginDp} dp",
                value = sb.marginDp.toFloat(),
                valueRange = 4f..36f,
                onStepMinus = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(marginDp = (sb.marginDp - 2).coerceIn(4, 36))), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(marginDp = (sb.marginDp + 2).coerceIn(4, 36))), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(marginDp = it.toInt())), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            Text("Tap Left Corner Action", color = palette.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusBarTapAction.entries.forEach { act ->
                    val selected = sb.tapLeftAction == act
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(tapLeftAction = act)), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(act.label, color = if (selected) palette.primary else palette.text, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                    }
                }
            }
            Text("Tap Right Corner Action", color = palette.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusBarTapAction.entries.forEach { act ->
                    val selected = sb.tapRightAction == act
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(tapRightAction = act)), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(act.label, color = if (selected) palette.primary else palette.text, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    isBenchmarkRunning: Boolean,
    showDeveloperSection: Boolean,
    onToggleDeveloperSection: () -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit,
    onRunBenchmark: () -> Unit,
    onCopyBenchmarkJson: () -> Unit
) {
    SectionLabelText("Reading Ruler & Line Focus", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Reading Ruler Overlay",
                subtitle = "Draggable reading band or underline focus guide",
                checked = prefs.readingRuler,
                onCheckedChange = { onUpdatePrefs(prefs.copy(readingRuler = it), true, 0L) },
                palette = palette
            )
            if (prefs.readingRuler) {
                HorizontalDivider(color = palette.border)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReadingRulerStyle.entries.forEach { st ->
                        val selected = prefs.readingRulerStyle == st
                        Surface(
                            onClick = { onUpdatePrefs(prefs.copy(readingRulerStyle = st), true, 0L) },
                            color = if (selected) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(st.label, color = if (selected) palette.primary else palette.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                        }
                    }
                }
                StepperSliderRow(
                    label = "Ruler Height",
                    valueText = "${prefs.readingRulerHeightPx} px",
                    value = prefs.readingRulerHeightPx.toFloat(),
                    valueRange = 28f..130f,
                    onStepMinus = { onUpdatePrefs(prefs.copy(readingRulerHeightPx = (prefs.readingRulerHeightPx - 6).coerceIn(28, 130)), true, 0L) },
                    onStepPlus = { onUpdatePrefs(prefs.copy(readingRulerHeightPx = (prefs.readingRulerHeightPx + 6).coerceIn(28, 130)), true, 0L) },
                    onSliderChange = { onUpdatePrefs(prefs.copy(readingRulerHeightPx = it.toInt()), true, 0L) },
                    palette = palette
                )
                StepperSliderRow(
                    label = "Ruler Opacity",
                    valueText = "${(prefs.readingRulerOpacity * 100).toInt()}%",
                    value = prefs.readingRulerOpacity,
                    valueRange = 0.08f..0.8f,
                    onStepMinus = { onUpdatePrefs(prefs.copy(readingRulerOpacity = (prefs.readingRulerOpacity - 0.05f).coerceIn(0.08f, 0.8f)), true, 0L) },
                    onStepPlus = { onUpdatePrefs(prefs.copy(readingRulerOpacity = (prefs.readingRulerOpacity + 0.05f).coerceIn(0.08f, 0.8f)), true, 0L) },
                    onSliderChange = { onUpdatePrefs(prefs.copy(readingRulerOpacity = it), true, 0L) },
                    palette = palette
                )
            }
        }
    }

    SectionLabelText("Eye Care & Layout Polish", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            StepperSliderRow(
                label = "Bluelight Warm Filter",
                valueText = "${prefs.bluelightFilter}%",
                value = prefs.bluelightFilter.toFloat(),
                valueRange = 0f..60f,
                onStepMinus = { onUpdatePrefs(prefs.copy(bluelightFilter = (prefs.bluelightFilter - 5).coerceIn(0, 60)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(bluelightFilter = (prefs.bluelightFilter + 5).coerceIn(0, 60)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(bluelightFilter = it.toInt()), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Screen Extra Dimmer",
                valueText = "${prefs.screenDimmer}%",
                value = prefs.screenDimmer.toFloat(),
                valueRange = 0f..70f,
                onStepMinus = { onUpdatePrefs(prefs.copy(screenDimmer = (prefs.screenDimmer - 5).coerceIn(0, 70)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(screenDimmer = (prefs.screenDimmer + 5).coerceIn(0, 70)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(screenDimmer = it.toInt()), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Indent First Line",
                checked = prefs.indentFirstLine,
                onCheckedChange = { onUpdatePrefs(prefs.copy(indentFirstLine = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Trim Extra Blank Lines",
                checked = prefs.trimBlankLines,
                onCheckedChange = { onUpdatePrefs(prefs.copy(trimBlankLines = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Two-Column on Wide Tablets",
                subtitle = "Single-column always enforced in portrait phones",
                checked = prefs.twoColumnOnWide,
                onCheckedChange = { onUpdatePrefs(prefs.copy(twoColumnOnWide = it), true, 0L) },
                palette = palette
            )
        }
    }

    SectionLabelText("Edge Swipes", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Left Edge Brightness Swipe",
                checked = prefs.leftEdgeBrightness,
                onCheckedChange = { onUpdatePrefs(prefs.copy(leftEdgeBrightness = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Right Edge Font Size Swipe",
                checked = prefs.rightEdgeFontSize,
                onCheckedChange = { onUpdatePrefs(prefs.copy(rightEdgeFontSize = it), true, 0L) },
                palette = palette
            )
        }
    }

    // Collapsible Developer Tools (cleanly separated from consumer reading options)
    OpaqueSectionCard(palette = palette) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleDeveloperSection)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Developer Engine & Benchmark Tools", color = palette.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                BfChevronRightIcon(tint = palette.textMuted, size = 15.dp)
            }
            if (showDeveloperSection) {
                HorizontalDivider(color = palette.border)
                SwitchSettingRow(
                    title = "Show Telemetry HUD",
                    checked = prefs.developerBenchmarkMode,
                    onCheckedChange = { onUpdatePrefs(prefs.copy(developerBenchmarkMode = it), true, 0L) },
                    palette = palette
                )
                HorizontalDivider(color = palette.border)
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pagination Engine Prototype", color = palette.textMuted, fontSize = 11.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaginationMode.entries.forEach { mode ->
                            val selected = prefs.paginationMode == mode
                            Surface(
                                onClick = { onUpdatePrefs(prefs.copy(paginationMode = mode), true, 0L) },
                                color = if (selected) palette.primarySoft else palette.surfaceInput,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                            ) {
                                Text(mode.label, color = if (selected) palette.primary else palette.text, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRunBenchmark,
                            enabled = !isBenchmarkRunning,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isBenchmarkRunning) "Running..." else "Run 25-Turn Bench", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = onCopyBenchmarkJson,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copy Bench JSON", color = palette.text, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    editingZoneIndex: Int,
    onSelectZoneCell: (Int) -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        SectionLabelText("9-Grid Screen Tap Events", palette)
        Surface(
            onClick = {
                onSelectZoneCell(-1)
                onUpdatePrefs(prefs.copy(tapZones = DEFAULT_TAP_ZONES), true, 0L)
            },
            color = palette.surfaceCard,
            shape = RoundedCornerShape(palette.pillRadius),
            border = BorderStroke(1.dp, palette.border)
        ) {
            Text(
                "Reset Default",
                color = palette.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }

    Text(
        "Tap any zone below to assign an action (Default maps Left=Prev, Center=Menu, Right=Next).",
        color = palette.textMuted,
        fontSize = 11.sp,
        lineHeight = 16.sp
    )

    OpaqueSectionCard(palette = palette) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val rawChoice = prefs.tapZones.getOrElse(idx) { TapZoneChoice.DEFAULT }
                        val resolved = resolveEffectiveTapZoneChoice(rawChoice, idx)
                        val isEditing = editingZoneIndex == idx
                        val isCustom = rawChoice != TapZoneChoice.DEFAULT

                        Surface(
                            onClick = { onSelectZoneCell(if (isEditing) -1 else idx) },
                            color = when {
                                isEditing -> palette.primary
                                isCustom -> palette.primarySoft
                                else -> palette.surfaceInput
                            },
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, if (isEditing || isCustom) palette.primaryBorder else palette.border),
                            modifier = Modifier.weight(1f).height(64.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (rawChoice == TapZoneChoice.DEFAULT) resolved.shortLabel else rawChoice.shortLabel,
                                    color = if (isEditing) palette.onPrimary else palette.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isCustom) "Custom" else "Auto",
                                    color = if (isEditing) palette.onPrimary.copy(alpha = 0.8f) else palette.textMuted,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingZoneIndex in 0..8) {
        SectionLabelText("Assign Action to Zone #${editingZoneIndex + 1}", palette)
        OpaqueSectionCard(palette = palette) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TapZoneChoice.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { choice ->
                            val current = prefs.tapZones.getOrElse(editingZoneIndex) { TapZoneChoice.DEFAULT } == choice
                            Surface(
                                onClick = {
                                    val updated = prefs.tapZones.toMutableList()
                                    while (updated.size < 9) updated.add(TapZoneChoice.DEFAULT)
                                    updated[editingZoneIndex] = choice
                                    onUpdatePrefs(prefs.copy(tapZones = updated), true, 0L)
                                    onSelectZoneCell(-1)
                                },
                                color = if (current) palette.primarySoft else palette.surfaceInput,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (current) palette.primaryBorder else palette.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    choice.label,
                                    color = if (current) palette.primary else palette.text,
                                    fontSize = 11.sp,
                                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
