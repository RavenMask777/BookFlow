package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.normalizeCondensePercent
import app.bookflow.core.model.normalizePanelScalePercent
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.snapScale5Pct
import app.bookflow.reader.data.snapStep
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun VisualSettingsTab(
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    detectedEpubCss: DetectedEpubCss?,
    bookKey: String,
    bookFontInventory: EpubBookFontInventory?,
    customFontsCss: String,
    archive: EpubArchiveSession?,
    palette: ResolvedUiPalette,
    showFontList: Boolean,
    bookProfileState: BookProfileUiState = BookProfileUiState(),
    onToggleFontList: () -> Unit,
    onImportCustomFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onOpenFontLicenses: () -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    ReadingModeCard(prefs = prefs, palette = palette, onUpdatePrefs = onUpdatePrefs)

    if (bookProfileState.bookKey.isNotBlank()) {
        SectionLabelText("Per-Book Profile", palette)
        OpaqueSectionCard(palette = palette) {
            Column {
                SwitchSettingRow(
                    title = "Custom Typography for This Book",
                    subtitle = if (bookProfileState.isCustomActive) {
                        "Changes here save only to this book's profile"
                    } else {
                        "Using global defaults — enable to override for this book"
                    },
                    checked = bookProfileState.isCustomActive,
                    onCheckedChange = bookProfileState.onToggleCustom,
                    palette = palette
                )
                if (bookProfileState.isCustomActive) {
                    HorizontalDivider(color = palette.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profile saved locally by book SHA-256",
                            color = palette.textMuted,
                            fontSize = 12.sp
                        )
                        Surface(
                            onClick = bookProfileState.onResetToGlobal,
                            color = palette.surfaceInput,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = palette.controlBorder
                        ) {
                            Text(
                                text = "Use Global",
                                color = palette.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    SectionLabelText("Typography", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            EpubCssSummaryBanner(detectedEpubCss = detectedEpubCss, followEpubCss = prefs.followEpubCss, palette = palette)
            FontSizeWheelPickerRow(
                fontSizePx = prefs.fontSizePx,
                palette = palette,
                onSelectFontSize = { next ->
                    onUpdatePrefs(prefs.copy(fontSizePx = next.coerceIn(10, 36)), true, 40L)
                }
            )
            HorizontalDivider(color = palette.border)

            val mappedRoleCount = if (bookKey.isNotBlank()) prefs.fontRoleMappingsForBook(bookKey).size else 0
            val activeFontLabel = when {
                mappedRoleCount > 0 -> "$mappedRoleCount changed"
                prefs.fontId.equals("epub-default", ignoreCase = true) -> "Original"
                else -> prefs.customFonts.firstOrNull { it.id == prefs.fontId }?.name
                    ?: fontManifest.firstOrNull { it.id.equals(prefs.fontId, ignoreCase = true) }?.familyName
                    ?: "Changed"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleFontList)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Fonts in this book", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Keep the original, or pick your own",
                        color = palette.textMuted,
                        fontSize = 12.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(activeFontLabel, color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    BfChevronRightIcon(tint = palette.textMuted, size = 14.dp)
                }
            }

            if (showFontList) {
                FontFamilyPickerPanel(
                    prefs = prefs,
                    fontManifest = fontManifest,
                    bookKey = bookKey,
                    bookFontInventory = bookFontInventory,
                    customFontsCss = customFontsCss,
                    archive = archive,
                    palette = palette,
                    onImportCustomFontClick = onImportCustomFontClick,
                    onDeleteCustomFont = onDeleteCustomFont,
                    onOpenFontLicenses = onOpenFontLicenses,
                    onUpdatePrefs = onUpdatePrefs
                )
            }

            HorizontalDivider(color = palette.border)
            // Single canonical Font Weight control (removes duplicate Bold Text switch)
            FontWeightControlRow(
                prefs = prefs,
                detectedEpubCss = detectedEpubCss,
                palette = palette,
                onUpdatePrefs = onUpdatePrefs
            )

            HorizontalDivider(color = palette.border)
            val snappedScale = snapScale5Pct(prefs.fontScale)
            val effectiveFontPx = (prefs.fontSizePx * snappedScale * 10f).roundToInt() / 10f
            val scaleReadout = if (abs(snappedScale - 1.0f) < 0.01f) {
                "${(snappedScale * 100).roundToInt()}%"
            } else {
                "${(snappedScale * 100).roundToInt()}% (${effectiveFontPx}px)"
            }
            StepperSliderRow(
                label = "Font Scale",
                valueText = scaleReadout,
                value = snappedScale,
                valueRange = 0.7f..1.8f,
                onStepMinus = { onUpdatePrefs(prefs.copy(fontScale = snapScale5Pct(prefs.fontScale - 0.05f)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(fontScale = snapScale5Pct(prefs.fontScale + 0.05f)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(fontScale = snapScale5Pct(it)), true, 60L) },
                palette = palette
            )
            SwitchSettingRow(
                title = "Scale Margins with Font Scale",
                subtitle = "Keep margins proportional when adjusting Font Scale",
                checked = prefs.scaleMarginsWithFont,
                onCheckedChange = { onUpdatePrefs(prefs.copy(scaleMarginsWithFont = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Italic Style",
                checked = prefs.fontItalic,
                onCheckedChange = { next ->
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(fontItalic = next) }, true, 0L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Underline Text",
                checked = prefs.fontUnderline,
                onCheckedChange = { next ->
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(fontUnderline = next) }, true, 0L)
                },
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
                title = "Smooth (Anti-Alias)",
                checked = prefs.fontSmoothing,
                onCheckedChange = { onUpdatePrefs(prefs.copy(fontSmoothing = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Font Ligatures",
                subtitle = "Enable typographic ligatures (fi, fl, ffi) independently of smoothing",
                checked = prefs.fontLigatures,
                onCheckedChange = { onUpdatePrefs(prefs.copy(fontLigatures = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Auto Hyphenation",
                checked = prefs.hyphenation,
                onCheckedChange = { onUpdatePrefs(prefs.copy(hyphenation = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Hanging Punctuation",
                subtitle = "Hang opening quotes optically when first-line indent is off",
                checked = prefs.hangingPunctuation,
                onCheckedChange = { onUpdatePrefs(prefs.copy(hangingPunctuation = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Drop Caps", color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = when (prefs.dropCapMode.lowercase()) {
                            "clamp" -> "Clamp"
                            "off" -> "Off"
                            else -> "Original"
                        },
                        color = palette.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "Clamp sizes opening letters cleanly with even spacing; Off displays plain text.",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("original" to "Original", "clamp" to "Clamp", "off" to "Off").forEach { (modeId, label) ->
                        val selected = prefs.dropCapMode.equals(modeId, ignoreCase = true)
                        Surface(
                            onClick = { onUpdatePrefs(prefs.copy(dropCapMode = modeId), true, 0L) },
                            color = if (selected) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(8.dp),
                            border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) palette.primary else palette.text,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    AlignmentAndSpacingSection(
        prefs = prefs,
        detectedEpubCss = detectedEpubCss,
        palette = palette,
        onUpdatePrefs = onUpdatePrefs
    )

    Button(
        onClick = {
            onUpdatePrefs(
                prefs.resetTypographyToEpubOriginal(detectedEpubCss).copy(
                    paginationMode = PaginationMode.VERTICAL_SCROLL,
                    transitionMode = PageTransitionMode.CURL,
                    animationSpeedMs = 320,
                    indentFirstLineEm = 0f,
                    trimBlankLines = false,
                    twoColumnOnWide = true,
                    fontLigatures = true,
                    wordSpacingEm = 0f,
                    hangingPunctuation = false,
                    dropCapMode = "original"
                ),
                true,
                0L
            )
        },
        shape = RoundedCornerShape(palette.buttonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.surfaceCard,
            contentColor = palette.text
        ),
        border = palette.controlBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        BfResetIcon(tint = palette.textMuted, size = 14.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset Visual Settings", fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ReadingModeCard(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    SectionLabelText("Reading Mode & Transitions", palette)
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val isPaged = prefs.paginationMode != PaginationMode.VERTICAL_SCROLL
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { onUpdatePrefs(prefs.copy(paginationMode = PaginationMode.VERTICAL_SCROLL), true, 0L) },
                    color = if (!isPaged) palette.primarySoft else palette.surfaceInput,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = if (!isPaged) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BfReadingModeIcon(tint = if (!isPaged) palette.primary else palette.textMuted, isPaged = false, size = 15.dp)
                        Spacer(modifier = Modifier.width(5.dp))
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
                    border = if (isPaged) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BfReadingModeIcon(tint = if (isPaged) palette.primary else palette.textMuted, isPaged = true, size = 15.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Horizontal Paged", color = if (isPaged) palette.primary else palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isPaged) {
                Text("Page Animation", color = palette.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                PageTransitionMode.entries.chunked(3).forEach { rowModes ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        rowModes.forEach { tr ->
                            val selected = prefs.transitionMode == tr
                            Surface(
                                onClick = { onUpdatePrefs(prefs.copy(transitionMode = tr), true, 0L) },
                                color = if (selected) palette.primarySoft else palette.surfaceInput,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    tr.label,
                                    color = if (selected) palette.primary else palette.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                StepperSliderRow(
                    label = "Animation Duration",
                    valueText = "${prefs.animationSpeedMs} ms",
                    value = prefs.animationSpeedMs.toFloat(),
                    valueRange = 150f..1200f,
                    onStepMinus = { onUpdatePrefs(prefs.copy(animationSpeedMs = (prefs.animationSpeedMs - 50).coerceIn(150, 1200)), true, 0L) },
                    onStepPlus = { onUpdatePrefs(prefs.copy(animationSpeedMs = (prefs.animationSpeedMs + 50).coerceIn(150, 1200)), true, 0L) },
                    onSliderChange = { onUpdatePrefs(prefs.copy(animationSpeedMs = it.roundToInt().coerceIn(150, 1200)), true, 0L) },
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun EpubCssSummaryBanner(
    detectedEpubCss: DetectedEpubCss?,
    followEpubCss: Boolean,
    palette: ResolvedUiPalette
) {
    if (detectedEpubCss != null && detectedEpubCss.hasProse) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surfaceInput)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(
                    Locale.US,
                    "EPUB CSS: %dpx · W%d · Line %.2f",
                    detectedEpubCss.fontSizePx,
                    detectedEpubCss.fontWeight,
                    detectedEpubCss.lineHeight
                ),
                color = palette.textMuted,
                fontSize = 12.sp
            )
            Surface(
                color = if (followEpubCss) palette.primarySoft else palette.surfaceCard,
                shape = RoundedCornerShape(palette.pillRadius),
                border = if (followEpubCss) BorderStroke(1.dp, palette.primaryBorder) else palette.controlBorder
            ) {
                Text(
                    text = if (followEpubCss) "Synced" else "Custom",
                    color = if (followEpubCss) palette.primary else palette.textMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        HorizontalDivider(color = palette.border)
    }
}

private fun AppReaderPrefs.applyTypographyOverride(
    detected: DetectedEpubCss?,
    transform: (AppReaderPrefs) -> AppReaderPrefs
): AppReaderPrefs {
    val base = if (followEpubCss && detected != null && detected.hasProse) {
        copy(
            fontWeight = detected.fontWeight,
            fontItalic = detected.fontItalic,
            fontUnderline = detected.fontUnderline,
            lineHeight = snapStep(detected.lineHeight, 0.05f, 1.1f, 2.6f),
            paragraphSpacingEm = snapStep(detected.paragraphSpacingEm, 0.05f, 0f, 2.2f),
            letterSpacingEm = snapStep(detected.letterSpacingEm, 0.01f, -0.04f, 0.24f)
        )
    } else {
        this
    }
    return transform(base).copy(followEpubCss = false)
}

@Composable
private fun FontWeightControlRow(
    prefs: AppReaderPrefs,
    detectedEpubCss: DetectedEpubCss?,
    palette: ResolvedUiPalette,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepperSliderRow(
            label = "Font Weight",
            valueText = "${prefs.fontWeight}",
            value = prefs.fontWeight.toFloat(),
            valueRange = 300f..800f,
            onStepMinus = {
                val next = (prefs.fontWeight - 100).coerceIn(300, 800)
                onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(fontWeight = next) }, true, 0L)
            },
            onStepPlus = {
                val next = (prefs.fontWeight + 100).coerceIn(300, 800)
                onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(fontWeight = next) }, true, 0L)
            },
            onSliderChange = {
                val snapped = ((it.toInt() + 50) / 100 * 100).coerceIn(300, 800)
                onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(fontWeight = snapped) }, true, 60L)
            },
            palette = palette
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(400 to "400 Reg", 500 to "500 Med", 700 to "700 Bold").forEach { (w, lbl) ->
                val sel = prefs.fontWeight == w
                Surface(
                    onClick = {
                        onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(fontWeight = w) }, true, 0L)
                    },
                    color = if (sel) palette.primarySoft else palette.surfaceInput,
                    shape = RoundedCornerShape(6.dp),
                    border = if (sel) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        lbl,
                        color = if (sel) palette.primary else palette.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlignmentAndSpacingSection(
    prefs: AppReaderPrefs,
    detectedEpubCss: DetectedEpubCss?,
    palette: ResolvedUiPalette,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    SectionLabelText("Alignment", palette)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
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
                border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    label,
                    color = if (selected) palette.primary else palette.text,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 7.dp)
                )
            }
        }
    }

    SectionLabelText("Spacing, Layout & Margins", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            StepperSliderRow(
                label = "Line Spacing",
                valueText = String.format(Locale.US, "%.2f", prefs.lineHeight),
                value = prefs.lineHeight,
                valueRange = 1.1f..2.6f,
                onStepMinus = {
                    val next = snapStep(prefs.lineHeight - 0.05f, 0.05f, 1.1f, 2.6f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(lineHeight = next) }, true, 0L)
                },
                onStepPlus = {
                    val next = snapStep(prefs.lineHeight + 0.05f, 0.05f, 1.1f, 2.6f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(lineHeight = next) }, true, 0L)
                },
                onSliderChange = {
                    val next = snapStep(it, 0.05f, 1.1f, 2.6f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { p -> p.copy(lineHeight = next) }, true, 60L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Paragraph Gap",
                valueText = String.format(Locale.US, "%.2f em", prefs.paragraphSpacingEm),
                value = prefs.paragraphSpacingEm,
                valueRange = 0f..2.2f,
                onStepMinus = {
                    val next = snapStep(prefs.paragraphSpacingEm - 0.1f, 0.05f, 0f, 2.2f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(paragraphSpacingEm = next) }, true, 0L)
                },
                onStepPlus = {
                    val next = snapStep(prefs.paragraphSpacingEm + 0.1f, 0.05f, 0f, 2.2f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(paragraphSpacingEm = next) }, true, 0L)
                },
                onSliderChange = {
                    val next = snapStep(it, 0.05f, 0f, 2.2f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { p -> p.copy(paragraphSpacingEm = next) }, true, 60L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Letter Spacing",
                valueText = String.format(Locale.US, "%.2f em", prefs.letterSpacingEm),
                value = prefs.letterSpacingEm,
                valueRange = -0.04f..0.24f,
                onStepMinus = {
                    val next = snapStep(prefs.letterSpacingEm - 0.01f, 0.01f, -0.04f, 0.24f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(letterSpacingEm = next) }, true, 0L)
                },
                onStepPlus = {
                    val next = snapStep(prefs.letterSpacingEm + 0.01f, 0.01f, -0.04f, 0.24f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(letterSpacingEm = next) }, true, 0L)
                },
                onSliderChange = {
                    val next = snapStep(it, 0.01f, -0.04f, 0.24f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { p -> p.copy(letterSpacingEm = next) }, true, 60L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Word Spacing",
                valueText = String.format(Locale.US, "%.2f em", prefs.wordSpacingEm),
                value = prefs.wordSpacingEm,
                valueRange = -0.05f..0.40f,
                onStepMinus = {
                    val next = snapStep(prefs.wordSpacingEm - 0.02f, 0.02f, -0.05f, 0.40f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(wordSpacingEm = next) }, true, 0L)
                },
                onStepPlus = {
                    val next = snapStep(prefs.wordSpacingEm + 0.02f, 0.02f, -0.05f, 0.40f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { it.copy(wordSpacingEm = next) }, true, 0L)
                },
                onSliderChange = {
                    val next = snapStep(it, 0.02f, -0.05f, 0.40f)
                    onUpdatePrefs(prefs.applyTypographyOverride(detectedEpubCss) { p -> p.copy(wordSpacingEm = next) }, true, 60L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Condense",
                valueText = "${prefs.condensePercent}%",
                value = prefs.condensePercent.toFloat(),
                valueRange = 75f..125f,
                onStepMinus = { onUpdatePrefs(prefs.copy(condensePercent = normalizeCondensePercent(prefs.condensePercent - 5)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(condensePercent = normalizeCondensePercent(prefs.condensePercent + 5)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(condensePercent = normalizeCondensePercent(it.toInt())), true, 60L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Panel & Box Scale",
                valueText = "${prefs.panelScalePercent}%",
                value = prefs.panelScalePercent.toFloat(),
                valueRange = 60f..140f,
                onStepMinus = { onUpdatePrefs(prefs.copy(panelScalePercent = normalizePanelScalePercent(prefs.panelScalePercent - 5)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(panelScalePercent = normalizePanelScalePercent(prefs.panelScalePercent + 5)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(panelScalePercent = normalizePanelScalePercent(it.toInt())), true, 60L) },
                palette = palette
            )
            Text(
                text = "Scales system panels, stat boxes, and framed cards separately from body text.",
                color = palette.textMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            )
            HorizontalDivider(color = palette.border)
            // Moved from Focus -> Visual: First-Line Indent & Trim Extra Blank Lines & Wide Two-Column
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeIndentText = when {
                    prefs.indentFirstLineEm <= 0.001f -> "Off"
                    prefs.indentFirstLineEm % 1f == 0f -> "${prefs.indentFirstLineEm.toInt()} em"
                    else -> "${String.format(Locale.US, "%.1f", prefs.indentFirstLineEm)} em"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("First-Line Indent", color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Text(activeIndentText, color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0f to "0", 1f to "1 em", 2f to "2 em", 3f to "3 em").forEach { (emVal, label) ->
                        val selected = abs(prefs.indentFirstLineEm - emVal) < 0.01f
                        Surface(
                            onClick = { onUpdatePrefs(prefs.copy(indentFirstLineEm = emVal), true, 0L) },
                            color = if (selected) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(8.dp),
                            border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) palette.primary else palette.text,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Trim Extra Blank Lines",
                checked = prefs.trimBlankLines,
                onCheckedChange = { onUpdatePrefs(prefs.copy(trimBlankLines = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Two-Column on Wide Screens",
                subtitle = "Auto spread on tablets & foldables (≥ 660px); single column on phones",
                checked = prefs.twoColumnOnWide,
                onCheckedChange = { onUpdatePrefs(prefs.copy(twoColumnOnWide = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactMarginCell(
                        label = "Left Margin", valuePx = prefs.marginLeftPx, palette = palette,
                        modifier = Modifier.weight(1f),
                        onMinus = { onUpdatePrefs(prefs.copy(marginLeftPx = (prefs.marginLeftPx - 2).coerceIn(0, 96)), true, 0L) },
                        onPlus = { onUpdatePrefs(prefs.copy(marginLeftPx = (prefs.marginLeftPx + 2).coerceIn(0, 96)), true, 0L) }
                    )
                    CompactMarginCell(
                        label = "Right Margin", valuePx = prefs.marginRightPx, palette = palette,
                        modifier = Modifier.weight(1f),
                        onMinus = { onUpdatePrefs(prefs.copy(marginRightPx = (prefs.marginRightPx - 2).coerceIn(0, 96)), true, 0L) },
                        onPlus = { onUpdatePrefs(prefs.copy(marginRightPx = (prefs.marginRightPx + 2).coerceIn(0, 96)), true, 0L) }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactMarginCell(
                        label = "Top Margin", valuePx = prefs.marginTopPx, palette = palette,
                        modifier = Modifier.weight(1f),
                        onMinus = { onUpdatePrefs(prefs.copy(marginTopPx = (prefs.marginTopPx - 2).coerceIn(0, 96)), true, 0L) },
                        onPlus = { onUpdatePrefs(prefs.copy(marginTopPx = (prefs.marginTopPx + 2).coerceIn(0, 96)), true, 0L) }
                    )
                    CompactMarginCell(
                        label = "Bottom Margin", valuePx = prefs.marginBottomPx, palette = palette,
                        modifier = Modifier.weight(1f),
                        onMinus = { onUpdatePrefs(prefs.copy(marginBottomPx = (prefs.marginBottomPx - 2).coerceIn(0, 96)), true, 0L) },
                        onPlus = { onUpdatePrefs(prefs.copy(marginBottomPx = (prefs.marginBottomPx + 2).coerceIn(0, 96)), true, 0L) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMarginCell(
    label: String,
    valuePx: Int,
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        color = palette.surfaceInput,
        shape = RoundedCornerShape(10.dp),
        border = palette.controlBorder,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(label, color = palette.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SmallStepButton("-", palette = palette, containerColor = palette.surfaceCard, onClick = onMinus)
                Text("$valuePx px", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                SmallStepButton("+", palette = palette, containerColor = palette.surfaceCard, onClick = onPlus)
            }
        }
    }
}
