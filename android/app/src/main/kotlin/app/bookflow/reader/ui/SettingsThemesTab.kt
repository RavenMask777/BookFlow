package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.model.ImageRenderMode
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BackgroundTexturePreset
import app.bookflow.reader.data.CustomThemePreset
import app.bookflow.reader.data.READER_THEME_PRESETS
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.parseHexColorInt
import kotlin.math.roundToInt

@Composable
internal fun ThemeSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    onPickCustomTextureClick: () -> Unit,
    onOpenColorPicker: (ColorSlotTarget) -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    ThemePresetsSection(prefs = prefs, palette = palette, onUpdatePrefs = onUpdatePrefs)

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
                title = "Use the book's styles",
                subtitle = "Keep embedded EPUB CSS stylesheets alongside font & color overrides",
                checked = prefs.usePublisherStyles,
                onCheckedChange = { onUpdatePrefs(prefs.copy(usePublisherStyles = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            ThemeColorSlotButton(
                label = "Page Background",
                hexValue = prefs.effectiveBgHex(),
                palette = palette,
                onOpenPicker = { onOpenColorPicker(ColorSlotTarget.READER_BG) },
                onQuickHex = { hex -> onUpdatePrefs(prefs.copy(customBgHex = hex, overridePublisherColors = true), false, 0L) }
            )
            HorizontalDivider(color = palette.border)
            ThemeColorSlotButton(
                label = "Prose Text Color",
                hexValue = prefs.effectiveTextHex(),
                palette = palette,
                onOpenPicker = { onOpenColorPicker(ColorSlotTarget.READER_TEXT) },
                onQuickHex = { hex -> onUpdatePrefs(prefs.copy(customTextHex = hex, overridePublisherColors = true), false, 0L) }
            )
            HorizontalDivider(color = palette.border)
            ThemeColorSlotButton(
                label = "Link / Accent Color",
                hexValue = prefs.effectiveLinkHex(),
                palette = palette,
                onOpenPicker = { onOpenColorPicker(ColorSlotTarget.READER_LINK) },
                onQuickHex = { hex -> onUpdatePrefs(prefs.copy(customLinkHex = hex, overridePublisherColors = true), false, 0L) }
            )
            HorizontalDivider(color = palette.border)
            ThemeColorSlotButton(
                label = "Footer / Status Color",
                hexValue = prefs.effectiveFooterHex(),
                palette = palette,
                onOpenPicker = { onOpenColorPicker(ColorSlotTarget.READER_FOOTER) },
                onQuickHex = { hex -> onUpdatePrefs(prefs.copy(customFooterHex = hex), false, 0L) }
            )
        }
    }

    // Moved from Focus -> Themes: Eye Care & Screen Tone
    SectionLabelText("Eye Care & Screen Tone", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            StepperSliderRow(
                label = "Bluelight Warm Filter",
                valueText = "${prefs.bluelightFilter}%",
                value = prefs.bluelightFilter.toFloat(),
                valueRange = 0f..60f,
                onStepMinus = { onUpdatePrefs(prefs.copy(bluelightFilter = (prefs.bluelightFilter - 5).coerceIn(0, 60)), false, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(bluelightFilter = (prefs.bluelightFilter + 5).coerceIn(0, 60)), false, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(bluelightFilter = it.roundToInt().coerceIn(0, 60)), false, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Screen Extra Dimmer",
                valueText = "${prefs.screenDimmer}%",
                value = prefs.screenDimmer.toFloat(),
                valueRange = 0f..70f,
                onStepMinus = { onUpdatePrefs(prefs.copy(screenDimmer = (prefs.screenDimmer - 5).coerceIn(0, 70)), false, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(screenDimmer = (prefs.screenDimmer + 5).coerceIn(0, 70)), false, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(screenDimmer = it.roundToInt().coerceIn(0, 70)), false, 0L) },
                palette = palette
            )
        }
    }

    ThemeTextureSection(
        prefs = prefs,
        palette = palette,
        onPickCustomTextureClick = onPickCustomTextureClick,
        onUpdatePrefs = onUpdatePrefs
    )

    Button(
        onClick = {
            onUpdatePrefs(
                prefs.copy(
                    themePresetId = "starry-night",
                    customBgHex = null,
                    customTextHex = null,
                    customLinkHex = null,
                    customFooterHex = null,
                    bluelightFilter = 0,
                    screenDimmer = 0,
                    backgroundTexture = BackgroundTexturePreset.NONE,
                    backgroundTextureOpacity = 0.40f,
                    overridePublisherColors = true,
                    invertImageInDarkMode = false,
                    transparentImageBackground = false,
                    imageRenderMode = ImageRenderMode.ORIGINAL,
                    imageWhiteDimPercent = 35
                ),
                false,
                0L
            )
        },
        shape = RoundedCornerShape(palette.buttonRadius),
        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceCard, contentColor = palette.text),
        border = palette.controlBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        BfResetIcon(tint = palette.textMuted, size = 14.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset Theme Settings", color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ThemePresetsSection(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    var showSavePresetPrompt by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    SectionLabelText("Reading Theme Presets (${READER_THEME_PRESETS.size})", palette)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        READER_THEME_PRESETS.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    backgroundTextureOpacity = if (!theme.isDark) {
                                        prefs.resolveTextureOpacityForTheme(isTargetDark = false)
                                    } else {
                                        prefs.backgroundTextureOpacity
                                    },
                                    overridePublisherColors = true
                                ),
                                false,
                                0L
                            )
                        },
                        color = Color(parseHexColorInt(theme.bgColor)),
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = if (selected) BorderStroke(2.dp, palette.primary) else palette.controlBorder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(theme.name, color = Color(parseHexColorInt(theme.textColor)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(if (theme.isDark) "Night" else "Paper", color = Color(parseHexColorInt(theme.footerColor)), fontSize = 12.sp)
                            }
                            if (selected) {
                                BfCheckIcon(tint = palette.primary, size = 14.dp)
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }

    // Saved Custom Themes
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        SectionLabelText("Custom Themes (${prefs.customThemes.size})", palette)
        Surface(
            onClick = { showSavePresetPrompt = !showSavePresetPrompt },
            color = palette.primarySoft,
            shape = RoundedCornerShape(palette.pillRadius),
            border = BorderStroke(1.dp, palette.primaryBorder)
        ) {
            Text(
                "+ Save Current",
                color = palette.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }

    if (showSavePresetPrompt) {
        OpaqueSectionCard(palette = palette) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = palette.surfaceInput,
                    shape = RoundedCornerShape(8.dp),
                    border = palette.controlBorder,
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                        if (newPresetName.isEmpty()) {
                            Text("Preset name...", color = palette.textMuted, fontSize = 12.sp)
                        }
                        BasicTextField(
                            value = newPresetName,
                            onValueChange = { newPresetName = it.take(28) },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Button(
                    onClick = {
                        val id = "custom-${System.currentTimeMillis()}"
                        val preset = CustomThemePreset(
                            id = id,
                            name = newPresetName.trim().ifBlank { "My Theme ${prefs.customThemes.size + 1}" },
                            bgColor = prefs.effectiveBgHex(),
                            textColor = prefs.effectiveTextHex(),
                            accentColor = prefs.effectiveLinkHex(),
                            footerColor = prefs.effectiveFooterHex()
                        )
                        onUpdatePrefs(
                            prefs.copy(
                                themePresetId = id,
                                customThemes = listOf(preset) + prefs.customThemes,
                                customBgHex = null,
                                customTextHex = null,
                                customLinkHex = null,
                                customFooterHex = null
                            ),
                            false,
                            0L
                        )
                        newPresetName = ""
                        showSavePresetPrompt = false
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                ) {
                    Text("Save", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (prefs.customThemes.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            prefs.customThemes.forEach { ct ->
                val selected = prefs.themePresetId == ct.id && prefs.customBgHex == null
                Surface(
                    onClick = {
                        onUpdatePrefs(
                            prefs.copy(
                                themePresetId = ct.id,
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
                    color = Color(parseHexColorInt(ct.bgColor)),
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = if (selected) BorderStroke(2.dp, palette.primary) else palette.controlBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(ct.name, color = Color(parseHexColorInt(ct.textColor)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onUpdatePrefs(prefs.copy(customThemes = prefs.customThemes.filterNot { it.id == ct.id }), false, 0L)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BfTrashIcon(tint = palette.dangerText, size = 16.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeTextureSection(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    onPickCustomTextureClick: () -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    SectionLabelText("Background Texture & Image Style", palette)
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BackgroundTexturePreset.entries.forEach { tex ->
                    val selected = prefs.backgroundTexture == tex
                    Surface(
                        onClick = {
                            if (tex == BackgroundTexturePreset.CUSTOM && prefs.customTextureImagePath.isNullOrBlank()) {
                                onPickCustomTextureClick()
                            } else {
                                val nextOpacity = if (!prefs.isDarkReaderTheme() && tex != BackgroundTexturePreset.NONE) {
                                    prefs.resolveTextureOpacityForTheme(isTargetDark = false)
                                } else {
                                    prefs.backgroundTextureOpacity
                                }
                                onUpdatePrefs(
                                    prefs.copy(
                                        backgroundTexture = tex,
                                        backgroundTextureOpacity = nextOpacity
                                    ),
                                    false,
                                    0L
                                )
                            }
                        },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = if (selected) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder
                    ) {
                        Text(
                            tex.label,
                            color = if (selected) palette.primary else palette.text,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (prefs.backgroundTexture != BackgroundTexturePreset.NONE) {
                if (prefs.backgroundTexture == BackgroundTexturePreset.CUSTOM) {
                    Button(
                        onClick = onPickCustomTextureClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primarySoft, contentColor = palette.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BfImageIcon(tint = palette.primary, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Background Image", color = palette.primary, fontSize = 12.sp)
                    }
                }
                StepperSliderRow(
                    label = "Texture Opacity",
                    valueText = "${(prefs.backgroundTextureOpacity * 100).roundToInt()}%",
                    value = prefs.backgroundTextureOpacity,
                    valueRange = 0.05f..0.85f,
                    onStepMinus = { onUpdatePrefs(prefs.copy(backgroundTextureOpacity = (prefs.backgroundTextureOpacity - 0.05f).coerceIn(0.05f, 0.85f)), false, 0L) },
                    onStepPlus = { onUpdatePrefs(prefs.copy(backgroundTextureOpacity = (prefs.backgroundTextureOpacity + 0.05f).coerceIn(0.05f, 0.85f)), false, 0L) },
                    onSliderChange = { onUpdatePrefs(prefs.copy(backgroundTextureOpacity = it.coerceIn(0.05f, 0.85f)), false, 0L) },
                    palette = palette
                )
                StepperSliderRow(
                    label = "Background Blur",
                    valueText = "${prefs.backgroundTextureBlurDp} dp",
                    value = prefs.backgroundTextureBlurDp.toFloat(),
                    valueRange = 0f..20f,
                    onStepMinus = { onUpdatePrefs(prefs.copy(backgroundTextureBlurDp = (prefs.backgroundTextureBlurDp - 2).coerceIn(0, 20)), false, 0L) },
                    onStepPlus = { onUpdatePrefs(prefs.copy(backgroundTextureBlurDp = (prefs.backgroundTextureBlurDp + 2).coerceIn(0, 20)), false, 0L) },
                    onSliderChange = { onUpdatePrefs(prefs.copy(backgroundTextureBlurDp = it.roundToInt().coerceIn(0, 20)), false, 0L) },
                    palette = palette
                )
            }

            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Apply Background to Library",
                subtitle = "Mirror active reading texture behind Bookshelf",
                checked = prefs.applyBgToLibrary,
                onCheckedChange = { onUpdatePrefs(prefs.copy(applyBgToLibrary = it), false, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Book Images (OLED & Night Safe)",
                        color = palette.text,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        when (prefs.imageRenderMode) {
                            ImageRenderMode.ORIGINAL -> "Show embedded artwork untouched."
                            ImageRenderMode.DIM_WHITE -> "Recommended: lowers bright white glare while preserving colors and shadows."
                            ImageRenderMode.KNOCKOUT_EDGES -> "Removes white edges on art and clears enclosed white inside B&W text cards; protects eyes and colored details."
                            ImageRenderMode.MONO_INK -> "True-black screen blend for B&W diagrams on dark themes; protects color illustrations with gentle dimming."
                        },
                        color = palette.textMuted,
                        fontSize = 12.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ImageRenderMode.entries.forEach { mode ->
                        val active = prefs.imageRenderMode == mode
                        Surface(
                            onClick = {
                                onUpdatePrefs(
                                    prefs.copy(
                                        imageRenderMode = mode,
                                        invertImageInDarkMode = mode == ImageRenderMode.MONO_INK,
                                        transparentImageBackground = mode == ImageRenderMode.KNOCKOUT_EDGES
                                    ),
                                    false,
                                    0L
                                )
                            },
                            color = if (active) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = if (active) BorderStroke(1.25.dp, palette.primaryBorder) else palette.controlBorder
                        ) {
                            Text(
                                text = if (mode == ImageRenderMode.DIM_WHITE) "${mode.label} ★" else mode.label,
                                color = if (active) palette.primary else palette.text,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                if (prefs.imageRenderMode != ImageRenderMode.ORIGINAL) {
                    StepperSliderRow(
                        label = when (prefs.imageRenderMode) {
                            ImageRenderMode.DIM_WHITE -> "White Dimmer Strength"
                            ImageRenderMode.KNOCKOUT_EDGES -> "Non-White / Photo Fallback Dimmer"
                            ImageRenderMode.MONO_INK -> "Color Illustration Dimmer"
                            ImageRenderMode.ORIGINAL -> "White Dimmer Strength"
                        },
                        valueText = "${prefs.imageWhiteDimPercent.coerceIn(0, 60)}%",
                        value = prefs.imageWhiteDimPercent.coerceIn(0, 60).toFloat(),
                        valueRange = 0f..60f,
                        onStepMinus = {
                            onUpdatePrefs(
                                prefs.copy(imageWhiteDimPercent = (prefs.imageWhiteDimPercent - 5).coerceIn(0, 60)),
                                false,
                                0L
                            )
                        },
                        onStepPlus = {
                            onUpdatePrefs(
                                prefs.copy(imageWhiteDimPercent = (prefs.imageWhiteDimPercent + 5).coerceIn(0, 60)),
                                false,
                                0L
                            )
                        },
                        onSliderChange = {
                            onUpdatePrefs(
                                prefs.copy(imageWhiteDimPercent = it.roundToInt().coerceIn(0, 60)),
                                false,
                                0L
                            )
                        },
                        palette = palette
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeColorSlotButton(
    label: String,
    hexValue: String,
    palette: ResolvedUiPalette,
    onOpenPicker: () -> Unit,
    onQuickHex: (String) -> Unit
) {
    val quickSwatches = listOf("#07080B", "#161922", "#F3EAD7", "#FAFAFA", "#D6DAE2", "#3B2F23", "#38BDF8", "#B45309")
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Surface(
                onClick = onOpenPicker,
                color = palette.surfaceInput,
                shape = RoundedCornerShape(8.dp),
                border = palette.controlBorder
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(parseHexColorInt(hexValue)))
                            .border(0.75.dp, palette.border, CircleShape)
                    )
                    Text(hexValue, color = palette.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    Text("Pick", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickSwatches.forEach { sw ->
                Surface(
                    onClick = { onQuickHex(normalizeHex(sw, hexValue)) },
                    color = Color(parseHexColorInt(sw)),
                    shape = CircleShape,
                    border = BorderStroke(
                        if (sw.equals(hexValue, ignoreCase = true)) 2.dp else 1.dp,
                        if (sw.equals(hexValue, ignoreCase = true)) palette.primary else palette.border
                    ),
                    modifier = Modifier.size(18.dp)
                ) {}
            }
        }
    }
}
