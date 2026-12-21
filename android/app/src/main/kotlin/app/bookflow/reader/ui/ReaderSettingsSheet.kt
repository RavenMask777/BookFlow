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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.core.model.PageTransitionMode
import app.bookflow.core.model.PaginationMode
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BackgroundTexturePreset
import app.bookflow.reader.data.CustomThemePreset
import app.bookflow.reader.data.DEFAULT_TAP_ZONES
import app.bookflow.reader.data.DetectedEpubCss
import app.bookflow.reader.data.FontRoleAction
import app.bookflow.reader.data.FontRoleMappingRecord
import app.bookflow.reader.data.HighlightStyle
import app.bookflow.reader.data.PreferredLookupApp
import app.bookflow.reader.data.READER_THEME_PRESETS
import app.bookflow.reader.data.ReadingRulerStyle
import app.bookflow.reader.data.StatusBarTapAction
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.TapZoneScreenKey
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import app.bookflow.reader.data.resolveFontFamilyCssForId
import app.bookflow.reader.data.snapScale5Pct
import app.bookflow.reader.data.snapStep
import app.bookflow.reader.data.swapTapZonesLeftRightGrid
import app.bookflow.reader.readSystemBrightnessFraction
import app.bookflow.reader.style.ReaderStyleEngine
import app.bookflow.reader.webview.FontPreviewSample
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

enum class SettingsTabId(val label: String) {
    VISUAL("Visual"),
    THEME("Themes"),
    STATUS("Status"),
    FOCUS("Focus"),
    CONTROL("Control")
}

enum class ColorSlotTarget(val label: String) {
    READER_BG("Page Background"),
    READER_TEXT("Prose Text Color"),
    READER_LINK("Link / Accent Color"),
    READER_FOOTER("Status / Footer Color"),
    HIGHLIGHT_DEFAULT("Default Highlight Color")
}

@Composable
fun ReaderSettingsSheet(
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    palette: ResolvedUiPalette,
    isBenchmarkRunning: Boolean,
    autoScrollEnabled: Boolean,
    batteryPercent: Int,
    initialTab: SettingsTabId = SettingsTabId.VISUAL,
    detectedEpubCss: DetectedEpubCss? = null,
    bookKey: String = "",
    bookFontInventory: EpubBookFontInventory? = null,
    customFontsCss: String = "",
    archive: EpubArchiveSession? = null,
    onUpdatePrefs: (next: AppReaderPrefs, preserveAnchor: Boolean, debounceMs: Long) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onImportCustomFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onPickCustomTextureClick: () -> Unit,
    onOpenColorPicker: (ColorSlotTarget) -> Unit,
    onOpenFontLicenses: () -> Unit,
    onRunBenchmark: () -> Unit,
    onCopyBenchmarkJson: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showFontList by remember { mutableStateOf(false) }
    var editingTapZoneIndex by remember { mutableIntStateOf(-1) }
    var showDeveloperSection by remember { mutableStateOf(prefs.developerBenchmarkMode) }
    val bodyScrollState = rememberScrollState()

    LaunchedEffect(activeTab, editingTapZoneIndex) {
        if (activeTab == SettingsTabId.CONTROL && editingTapZoneIndex in 0..8) {
            delay(50L)
            bodyScrollState.animateScrollTo(bodyScrollState.maxValue)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Upper live preview scrim (~25% height) so prose stays visible while tapping outside closes sheet
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // 100% Opaque Compact Bottom Sheet (~75% height)
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 16.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                    )
            ) {
                // Sheet Handle + Header
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(palette.border)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Reader Options",
                        color = palette.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { onUpdatePrefs(prefs.resetTypographyToEpubOriginal(detectedEpubCss), true, 0L) },
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(palette.pillRadius),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BfResetIcon(tint = palette.primary, size = 12.dp)
                                Text("EPUB Default", color = palette.primary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            onClick = onDismiss,
                            color = palette.surfaceCard,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                BfCloseIcon(tint = palette.textMuted, size = 14.dp)
                            }
                        }
                    }
                }

                // 5-Tab Bar matching v1.6.0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = palette.border)

                // Tab Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(bodyScrollState)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        SettingsTabId.VISUAL -> {
                            VisualSettingsTab(
                                prefs = prefs,
                                fontManifest = fontManifest,
                                detectedEpubCss = detectedEpubCss,
                                bookKey = bookKey,
                                bookFontInventory = bookFontInventory,
                                customFontsCss = customFontsCss,
                                archive = archive,
                                palette = palette,
                                showFontList = showFontList,
                                onToggleFontList = { showFontList = !showFontList },
                                onImportCustomFontClick = onImportCustomFontClick,
                                onDeleteCustomFont = onDeleteCustomFont,
                                onOpenFontLicenses = onOpenFontLicenses,
                                onUpdatePrefs = onUpdatePrefs
                            )
                        }

                        SettingsTabId.THEME -> {
                            ThemeSettingsTab(
                                prefs = prefs,
                                palette = palette,
                                onPickCustomTextureClick = onPickCustomTextureClick,
                                onOpenColorPicker = onOpenColorPicker,
                                onUpdatePrefs = onUpdatePrefs
                            )
                        }

                        SettingsTabId.STATUS -> {
                            StatusSettingsTab(
                                prefs = prefs,
                                palette = palette,
                                batteryPercent = batteryPercent,
                                onUpdatePrefs = onUpdatePrefs
                            )
                        }

                        SettingsTabId.FOCUS -> {
                            FocusSettingsTab(
                                prefs = prefs,
                                palette = palette,
                                isBenchmarkRunning = isBenchmarkRunning,
                                autoScrollEnabled = autoScrollEnabled,
                                showDeveloperSection = showDeveloperSection,
                                onToggleAutoScroll = onToggleAutoScroll,
                                onToggleDeveloperSection = { showDeveloperSection = !showDeveloperSection },
                                onOpenColorPicker = onOpenColorPicker,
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
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun VisualSettingsTab(
    prefs: AppReaderPrefs,
    fontManifest: List<BundledFontFamily>,
    detectedEpubCss: DetectedEpubCss?,
    bookKey: String,
    bookFontInventory: EpubBookFontInventory?,
    customFontsCss: String,
    archive: EpubArchiveSession?,
    palette: ResolvedUiPalette,
    showFontList: Boolean,
    onToggleFontList: () -> Unit,
    onImportCustomFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onOpenFontLicenses: () -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    // 1. Reading Mode & 6 Page Animations + Speed
    SectionLabelText("Reading Mode & Transitions", palette)
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val isPaged = prefs.paginationMode != PaginationMode.VERTICAL_SCROLL
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { onUpdatePrefs(prefs.copy(paginationMode = PaginationMode.VERTICAL_SCROLL), true, 0L) },
                    color = if (!isPaged) palette.primarySoft else palette.surfaceInput,
                    shape = RoundedCornerShape(palette.buttonRadius),
                    border = BorderStroke(1.dp, if (!isPaged) palette.primaryBorder else palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BfReadingModeIcon(tint = if (!isPaged) palette.primary else palette.textMuted, isPaged = false, size = 15.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Vertical Scroll", color = if (!isPaged) palette.primary else palette.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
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
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BfReadingModeIcon(tint = if (isPaged) palette.primary else palette.textMuted, isPaged = true, size = 15.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Horizontal Paged", color = if (isPaged) palette.primary else palette.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isPaged) {
                Text("Page Animation", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                PageTransitionMode.entries.chunked(3).forEach { rowModes ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        rowModes.forEach { tr ->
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

    // 2. Typography + v1.6.0 Scroll Wheel + Custom Fonts
    SectionLabelText("Typography", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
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
                        fontSize = 10.5.sp
                    )
                    Surface(
                        color = if (prefs.followEpubCss) palette.primarySoft else palette.surfaceCard,
                        shape = RoundedCornerShape(palette.pillRadius),
                        border = BorderStroke(1.dp, if (prefs.followEpubCss) palette.primaryBorder else palette.border)
                    ) {
                        Text(
                            text = if (prefs.followEpubCss) "Synced" else "Custom",
                            color = if (prefs.followEpubCss) palette.primary else palette.textMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                HorizontalDivider(color = palette.border)
            }

            // v1.6.0 Font Size Scroll Wheel
            FontSizeWheelPickerRow(
                fontSizePx = prefs.fontSizePx,
                palette = palette,
                onSelectFontSize = { next ->
                    onUpdatePrefs(prefs.copy(fontSizePx = next.coerceIn(10, 36), followEpubCss = false), true, 40L)
                }
            )
            HorizontalDivider(color = palette.border)

            // Font Family + Custom Font Importer
            val activeFontLabel = when {
                prefs.fontId.equals("epub-default", ignoreCase = true) -> "EPUB Default"
                else -> prefs.customFonts.firstOrNull { it.id == prefs.fontId }?.name
                    ?: fontManifest.firstOrNull { it.id.equals(prefs.fontId, ignoreCase = true) }?.familyName
                    ?: prefs.fontId
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleFontList)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Font Family", color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "${fontManifest.size} offline OFL + ${prefs.customFonts.size} custom fonts",
                        color = palette.textMuted,
                        fontSize = 10.5.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(activeFontLabel, color = palette.primary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    BfChevronRightIcon(tint = palette.textMuted, size = 14.dp)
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
                    val previewStylePayload = remember(
                        prefs.fontId,
                        prefs.fontSizePx,
                        prefs.fontScale,
                        prefs.fontWeight,
                        prefs.fontItalic,
                        prefs.fontUnderline,
                        prefs.textShadow,
                        prefs.fontSmoothing,
                        prefs.letterSpacingEm,
                        prefs.condensePercent,
                        prefs.lineHeight,
                        prefs.themePresetId,
                        prefs.customBgHex,
                        prefs.customTextHex,
                        prefs.customLinkHex,
                        prefs.customFonts,
                        customFontsCss
                    ) {
                        ReaderStyleEngine.buildApplyStylePayload(
                            settings = prefs.toEngineSettings(customFontsCss = customFontsCss),
                            styleVersion = 0
                        )
                    }
                    // Live font preview rendered by WebView using the same style payload (fixes dead Compose preview)
                    Surface(
                        color = Color(parseHexColorInt(prefs.effectiveBgHex())),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FontPreviewWebView(
                            stylePayload = previewStylePayload,
                            samples = remember {
                                listOf(FontPreviewSample("AaBbCc 123 · The quick brown fox jumps over the lazy dog."))
                            },
                            publisherFontFaceCss = bookFontInventory?.publisherFontFaceCss.orEmpty(),
                            publisherBodyFontFamilyCss = bookFontInventory?.bodyFontFamilyCss.orEmpty(),
                            archive = archive,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        )
                    }

                    // G-3 / U-1: Book Font Roles appear ABOVE the eleven-font catalogue so roles lead the panel.
                    val roles = bookFontInventory?.roles.orEmpty()
                    if (roles.isNotEmpty() && bookKey.isNotBlank()) {
                        val readingRoles = roles.filterNot { it.isDecorative }
                        val decorativeRoles = roles.filter { it.isDecorative }
                        val orderedRoles = readingRoles + decorativeRoles
                        var expandedRoleKey by remember(bookKey) { mutableStateOf<String?>(null) }
                        val pendingRoleMappings = remember(bookKey) { mutableStateMapOf<String, FontRoleMappingRecord>() }
                        val savedMappings = prefs.fontRoleMappingsForBook(bookKey)
                        val mappingsByKey = savedMappings.associateBy { it.familyKey }
                        LaunchedEffect(savedMappings) {
                            val staleKeys = pendingRoleMappings.keys.filter { key ->
                                val pending = pendingRoleMappings[key]
                                val saved = mappingsByKey[key]
                                (pending?.action == FontRoleAction.KEEP && saved == null) || pending == saved
                            }
                            staleKeys.forEach { pendingRoleMappings.remove(it) }
                        }
                        val hasCustomMappings = savedMappings.isNotEmpty() ||
                            pendingRoleMappings.values.any { it.action != FontRoleAction.KEEP }
                        val bodyFontCss = resolveFontFamilyCssForId(prefs.fontId, prefs.customFonts, fontManifest)
                            ?: bookFontInventory?.bodyFontFamilyCss?.takeIf { it.isNotBlank() }
                            ?: readingRoles.firstOrNull { it.isBodyRole }?.rawFontFamily
                            ?: readingRoles.firstOrNull()?.rawFontFamily.orEmpty()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Book Font Roles (${orderedRoles.size})",
                                    color = palette.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Map each stylesheet font independently without flattening the rest of the book.",
                                    color = palette.textMuted,
                                    fontSize = 9.5.sp
                                )
                            }
                            if (hasCustomMappings) {
                                Surface(
                                    onClick = {
                                        expandedRoleKey = null
                                        pendingRoleMappings.clear()
                                        onUpdatePrefs(prefs.clearFontRoleMappingsForBook(bookKey), true, 0L)
                                    },
                                    color = palette.surfaceCard,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, palette.border)
                                ) {
                                    Text(
                                        "Reset",
                                        color = palette.textMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        orderedRoles.forEach { role ->
                            val isDecorative = role.isDecorative
                            val current = if (isDecorative) null else (pendingRoleMappings[role.familyKey] ?: mappingsByKey[role.familyKey])
                            val action = if (isDecorative) FontRoleAction.KEEP else (current?.action ?: FontRoleAction.KEEP)
                            val repFontId = current?.replacementFontId
                            val repLabel = if (action == FontRoleAction.REPLACE && !repFontId.isNullOrBlank()) {
                                prefs.customFonts.firstOrNull { it.id == repFontId }?.name
                                    ?: fontManifest.firstOrNull { it.id.equals(repFontId, ignoreCase = true) }?.familyName
                                    ?: repFontId
                            } else {
                                "Change…"
                            }
                            // U-3: Compute preview family directly from the pending action so every tap updates immediately.
                            val effectiveRoleFontCss = if (isDecorative) {
                                role.rawFontFamily
                            } else {
                                when (action) {
                                    FontRoleAction.KEEP -> role.rawFontFamily
                                    FontRoleAction.BODY -> bodyFontCss.ifBlank { role.rawFontFamily }
                                    FontRoleAction.REPLACE -> {
                                        repFontId?.let { resolveFontFamilyCssForId(it, prefs.customFonts, fontManifest) }
                                            ?: role.rawFontFamily
                                    }
                                }
                            }
                            val selectorSummary = role.selectors.take(3).joinToString(", ") +
                                if (role.selectors.size > 3) " +${role.selectors.size - 3}" else ""

                            Surface(
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (action != FontRoleAction.KEEP) palette.primaryBorder else palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                            Text(
                                                "${role.roleLabel} · ${role.familyName}",
                                                color = palette.text,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                selectorSummary,
                                                color = palette.textMuted,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        color = Color(parseHexColorInt(prefs.effectiveBgHex())),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        FontPreviewWebView(
                                            stylePayload = previewStylePayload,
                                            samples = remember(role.sampleText, action, repFontId, effectiveRoleFontCss) {
                                                listOf(FontPreviewSample(role.sampleText, effectiveRoleFontCss))
                                            },
                                            publisherFontFaceCss = bookFontInventory?.publisherFontFaceCss.orEmpty(),
                                            publisherBodyFontFamilyCss = bookFontInventory?.bodyFontFamilyCss.orEmpty(),
                                            archive = archive,
                                            paddingHorizontalPx = 8,
                                            paddingVerticalPx = 6,
                                            maxLines = 2,
                                            fontSizeOverridePx = 13f,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                        )
                                    }

                                    if (isDecorative) {
                                        // U-4: Decorative glyph families stay mapped to the book and are excluded from body mapping.
                                        Text(
                                            "Decorative glyphs — kept from the book.",
                                            color = palette.textMuted,
                                            fontSize = 9.5.sp,
                                            fontStyle = FontStyle.Italic
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            val chipOptions = listOf(
                                                FontRoleAction.KEEP to "Book's font",
                                                FontRoleAction.BODY to "Use body font",
                                                FontRoleAction.REPLACE to repLabel
                                            )
                                            chipOptions.forEach { (chipAction, chipText) ->
                                                val isSelected = action == chipAction
                                                Surface(
                                                    onClick = {
                                                        if (chipAction == FontRoleAction.REPLACE) {
                                                            expandedRoleKey = if (expandedRoleKey == role.familyKey) null else role.familyKey
                                                        } else {
                                                            expandedRoleKey = null
                                                            val nextRecord = FontRoleMappingRecord(role.familyKey, chipAction)
                                                            pendingRoleMappings[role.familyKey] = nextRecord
                                                            onUpdatePrefs(
                                                                prefs.withFontRoleMapping(bookKey, nextRecord),
                                                                true,
                                                                0L
                                                            )
                                                        }
                                                    },
                                                    color = if (isSelected) palette.primarySoft else palette.surfaceInput,
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(1.dp, if (isSelected) palette.primaryBorder else palette.border),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = chipText,
                                                        color = if (isSelected) palette.primary else palette.textMuted,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (expandedRoleKey == role.familyKey) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(palette.surfaceInput, RoundedCornerShape(6.dp))
                                                    .padding(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                val choices = prefs.customFonts.map { it.id to "${it.name} (Custom)" } +
                                                    fontManifest.map { it.id to "${it.familyName} (${it.category})" }
                                                choices.forEach { (choiceId, choiceLabel) ->
                                                    val chosen = action == FontRoleAction.REPLACE && repFontId == choiceId
                                                    Surface(
                                                        onClick = {
                                                            expandedRoleKey = null
                                                            val nextRecord = FontRoleMappingRecord(role.familyKey, FontRoleAction.REPLACE, choiceId)
                                                            pendingRoleMappings[role.familyKey] = nextRecord
                                                            onUpdatePrefs(
                                                                prefs.withFontRoleMapping(bookKey, nextRecord),
                                                                true,
                                                                0L
                                                            )
                                                        },
                                                        color = if (chosen) palette.primarySoft else palette.surfaceCard,
                                                        shape = RoundedCornerShape(6.dp),
                                                        border = BorderStroke(1.dp, if (chosen) palette.primaryBorder else palette.border),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                choiceLabel,
                                                                color = if (chosen) palette.primary else palette.text,
                                                                fontSize = 10.5.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (chosen) BfCheckIcon(tint = palette.primary, size = 12.dp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 4.dp))
                    }

                    // Custom user-imported fonts
                    if (prefs.customFonts.isNotEmpty()) {
                        Text("Imported Custom Fonts", color = palette.primary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        prefs.customFonts.forEach { cf ->
                            val selected = prefs.fontId == cf.id
                            Surface(
                                onClick = { onUpdatePrefs(prefs.copy(fontId = cf.id, followEpubCss = false), true, 0L) },
                                color = if (selected) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${cf.name} (Custom)",
                                        color = if (selected) palette.primary else palette.text,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (selected) BfCheckIcon(tint = palette.primary, size = 14.dp)
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeleteCustomFont(cf.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BfTrashIcon(tint = Color(0xFFF87171), size = 13.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val options = listOf("epub-default" to "EPUB Default (Publisher Font)") +
                        fontManifest.map { it.id to "${it.familyName} (${it.category})" }
                    options.forEach { (id, label) ->
                        val selected = prefs.fontId.equals(id, ignoreCase = true)
                        Surface(
                            onClick = {
                                onUpdatePrefs(
                                    prefs.copy(
                                        fontId = id,
                                        followEpubCss = false
                                    ),
                                    true,
                                    0L
                                )
                            },
                            color = if (selected) palette.primarySoft else palette.surfaceCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, color = if (selected) palette.primary else palette.text, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                if (selected) BfCheckIcon(tint = palette.primary, size = 14.dp)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onImportCustomFontClick,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            BfUploadIcon(tint = palette.onPrimary, size = 14.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Import Font", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onOpenFontLicenses,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("OFL Licenses", color = palette.textMuted, fontSize = 11.sp)
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.border)
            // Font Weight + Quick 400/500 toggles
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Font Weight", color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(400 to "400 Reg", 500 to "500 Med").forEach { (w, lbl) ->
                            val sel = prefs.fontWeight == w
                            Surface(
                                onClick = { onUpdatePrefs(prefs.copy(fontWeight = w, followEpubCss = false), true, 0L) },
                                color = if (sel) palette.primarySoft else palette.surfaceInput,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (sel) palette.primaryBorder else palette.border)
                            ) {
                                Text(lbl, color = if (sel) palette.primary else palette.textMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                            }
                        }
                        Text("${prefs.fontWeight}", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
                    }
                }
                BfCompactSlider(
                    value = prefs.fontWeight.toFloat(),
                    valueRange = 300f..800f,
                    onValueChange = {
                        val snapped = ((it.toInt() + 50) / 100 * 100).coerceIn(300, 800)
                        onUpdatePrefs(prefs.copy(fontWeight = snapped, followEpubCss = false), true, 60L)
                    },
                    palette = palette
                )
            }

            HorizontalDivider(color = palette.border)
            val snappedScale = snapScale5Pct(prefs.fontScale)
            val effectiveFontPx = (prefs.fontSizePx * snappedScale * 10f).roundToInt() / 10f
            val scaleReadout = if (kotlin.math.abs(snappedScale - 1.0f) < 0.01f) {
                "${(snappedScale * 100).roundToInt()}%"
            } else {
                "${(snappedScale * 100).roundToInt()}% (${effectiveFontPx}px)"
            }
            StepperSliderRow(
                label = "Font Scale",
                valueText = scaleReadout,
                value = snappedScale,
                valueRange = 0.7f..1.8f,
                onStepMinus = { onUpdatePrefs(prefs.copy(fontScale = snapScale5Pct(prefs.fontScale - 0.05f), followEpubCss = false), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(fontScale = snapScale5Pct(prefs.fontScale + 0.05f), followEpubCss = false), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(fontScale = snapScale5Pct(it), followEpubCss = false), true, 60L) },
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
                title = "Bold Text",
                checked = prefs.fontWeight >= 600,
                onCheckedChange = { onUpdatePrefs(prefs.copy(fontWeight = if (it) 700 else 400, followEpubCss = false), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Italic Style",
                checked = prefs.fontItalic,
                onCheckedChange = { onUpdatePrefs(prefs.copy(fontItalic = it, followEpubCss = false), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Underline Text",
                checked = prefs.fontUnderline,
                onCheckedChange = { onUpdatePrefs(prefs.copy(fontUnderline = it, followEpubCss = false), true, 0L) },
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
                title = "Auto Hyphenation",
                checked = prefs.hyphenation,
                onCheckedChange = { onUpdatePrefs(prefs.copy(hyphenation = it, followEpubCss = false), true, 0L) },
                palette = palette
            )
        }
    }

    // 3. Text Alignment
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
                onClick = { onUpdatePrefs(prefs.copy(textAlign = id, followEpubCss = false), true, 0L) },
                color = if (selected) palette.primarySoft else palette.surfaceCard,
                shape = RoundedCornerShape(palette.buttonRadius),
                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    label,
                    color = if (selected) palette.primary else palette.textMuted,
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 7.dp)
                )
            }
        }
    }

    // 4. Spacing
    SectionLabelText("Spacing & Page Margins", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            StepperSliderRow(
                label = "Line Spacing",
                valueText = String.format(Locale.US, "%.2f", prefs.lineHeight),
                value = prefs.lineHeight,
                valueRange = 1.1f..2.6f,
                onStepMinus = { onUpdatePrefs(prefs.copy(lineHeight = snapStep(prefs.lineHeight - 0.05f, 0.05f, 1.1f, 2.6f), followEpubCss = false), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(lineHeight = snapStep(prefs.lineHeight + 0.05f, 0.05f, 1.1f, 2.6f), followEpubCss = false), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(lineHeight = snapStep(it, 0.05f, 1.1f, 2.6f), followEpubCss = false), true, 60L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Paragraph Gap",
                valueText = String.format(Locale.US, "%.2f em", prefs.paragraphSpacingEm),
                value = prefs.paragraphSpacingEm,
                valueRange = 0f..2.2f,
                onStepMinus = { onUpdatePrefs(prefs.copy(paragraphSpacingEm = snapStep(prefs.paragraphSpacingEm - 0.1f, 0.05f, 0f, 2.2f), followEpubCss = false), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(paragraphSpacingEm = snapStep(prefs.paragraphSpacingEm + 0.1f, 0.05f, 0f, 2.2f), followEpubCss = false), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(paragraphSpacingEm = snapStep(it, 0.05f, 0f, 2.2f), followEpubCss = false), true, 60L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Letter Spacing",
                valueText = String.format(Locale.US, "%.2f em", prefs.letterSpacingEm),
                value = prefs.letterSpacingEm,
                valueRange = -0.04f..0.24f,
                onStepMinus = { onUpdatePrefs(prefs.copy(letterSpacingEm = snapStep(prefs.letterSpacingEm - 0.01f, 0.01f, -0.04f, 0.24f), followEpubCss = false), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(letterSpacingEm = snapStep(prefs.letterSpacingEm + 0.01f, 0.01f, -0.04f, 0.24f), followEpubCss = false), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(letterSpacingEm = snapStep(it, 0.01f, -0.04f, 0.24f), followEpubCss = false), true, 60L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Condense",
                valueText = "${prefs.condensePercent}%",
                value = prefs.condensePercent.toFloat(),
                valueRange = 75f..125f,
                onStepMinus = {
                    val next = app.bookflow.core.model.normalizeCondensePercent(prefs.condensePercent - 5)
                    onUpdatePrefs(prefs.copy(condensePercent = next), true, 0L)
                },
                onStepPlus = {
                    val next = app.bookflow.core.model.normalizeCondensePercent(prefs.condensePercent + 5)
                    onUpdatePrefs(prefs.copy(condensePercent = next), true, 0L)
                },
                onSliderChange = {
                    val next = app.bookflow.core.model.normalizeCondensePercent(it.toInt())
                    onUpdatePrefs(prefs.copy(condensePercent = next), true, 60L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)

            // Compact 2x2 Margin Grid matching v1.6.0
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactMarginCell(
                        label = "Left Margin",
                        valuePx = prefs.marginLeftPx,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onMinus = { onUpdatePrefs(prefs.copy(marginLeftPx = (prefs.marginLeftPx - 2).coerceIn(0, 96)), true, 0L) },
                        onPlus = { onUpdatePrefs(prefs.copy(marginLeftPx = (prefs.marginLeftPx + 2).coerceIn(0, 96)), true, 0L) }
                    )
                    CompactMarginCell(
                        label = "Right Margin",
                        valuePx = prefs.marginRightPx,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onMinus = { onUpdatePrefs(prefs.copy(marginRightPx = (prefs.marginRightPx - 2).coerceIn(0, 96)), true, 0L) },
                        onPlus = { onUpdatePrefs(prefs.copy(marginRightPx = (prefs.marginRightPx + 2).coerceIn(0, 96)), true, 0L) }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactMarginCell(
                        label = "Top Margin",
                        valuePx = prefs.marginTopPx,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onMinus = { onUpdatePrefs(prefs.copy(marginTopPx = (prefs.marginTopPx - 2).coerceIn(0, 96)), true, 0L) },
                        onPlus = { onUpdatePrefs(prefs.copy(marginTopPx = (prefs.marginTopPx + 2).coerceIn(0, 96)), true, 0L) }
                    )
                    CompactMarginCell(
                        label = "Bottom Margin",
                        valuePx = prefs.marginBottomPx,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onMinus = { onUpdatePrefs(prefs.copy(marginBottomPx = (prefs.marginBottomPx - 2).coerceIn(0, 96)), true, 0L) },
                        onPlus = { onUpdatePrefs(prefs.copy(marginBottomPx = (prefs.marginBottomPx + 2).coerceIn(0, 96)), true, 0L) }
                    )
                }
            }
        }
    }

    OutlinedButton(
        onClick = {
            onUpdatePrefs(
                prefs.resetTypographyToEpubOriginal(detectedEpubCss).copy(
                    paginationMode = PaginationMode.VERTICAL_SCROLL,
                    transitionMode = PageTransitionMode.CURL,
                    animationSpeedMs = 320
                ),
                true,
                0L
            )
        },
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        BfResetIcon(tint = palette.textMuted, size = 14.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset Visual Settings", color = palette.textMuted, fontSize = 11.5.sp)
    }
}

@Composable
private fun FontSizeWheelPickerRow(
    fontSizePx: Int,
    palette: ResolvedUiPalette,
    onSelectFontSize: (Int) -> Unit
) {
    val sizes = remember { (10..36).toList() }
    val listState = rememberLazyListState()

    LaunchedEffect(fontSizePx) {
        val idx = (fontSizePx - 10).coerceIn(0, sizes.lastIndex)
        listState.animateScrollToItem((idx - 2).coerceAtLeast(0))
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Font Size", color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallStepButton("-", palette = palette) { onSelectFontSize(fontSizePx - 1) }
                Text(
                    "$fontSizePx px",
                    color = palette.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(52.dp)
                )
                SmallStepButton("+", palette = palette) { onSelectFontSize(fontSizePx + 1) }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            color = palette.surfaceInput,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(sizes, key = { it }) { sz ->
                    val selected = sz == fontSizePx
                    Surface(
                        onClick = { onSelectFontSize(sz) },
                        color = if (selected) palette.primary else Color.Transparent,
                        shape = RoundedCornerShape(7.dp),
                        border = if (selected) BorderStroke(1.dp, palette.primaryBorder) else null
                    ) {
                        Text(
                            text = "$sz",
                            color = if (selected) palette.onPrimary else palette.textMuted,
                            fontSize = if (selected) 13.sp else 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(34.dp).padding(vertical = 5.dp)
                        )
                    }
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
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, color = palette.textMuted, fontSize = 10.sp, maxLines = 1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SmallStepButton("-", palette = palette, onClick = onMinus)
                Text("$valuePx px", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                SmallStepButton("+", palette = palette, onClick = onPlus)
            }
        }
    }
}

@Composable
private fun ThemeSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    onPickCustomTextureClick: () -> Unit,
    onOpenColorPicker: (ColorSlotTarget) -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    var showSavePresetPrompt by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    SectionLabelText("Reading Theme Presets (7)", palette)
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(theme.name, color = Color(parseHexColorInt(theme.textColor)), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(if (theme.isDark) "Night" else "Paper", color = Color(parseHexColorInt(theme.footerColor)), fontSize = 9.5.sp)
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
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
                    border = BorderStroke(1.dp, palette.border),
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
                    Text("Save", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.primary else palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(ct.name, color = Color(parseHexColorInt(ct.textColor)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onUpdatePrefs(prefs.copy(customThemes = prefs.customThemes.filterNot { it.id == ct.id }), false, 0L)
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

    // Background Texture & Image Rendering Studio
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
                                onUpdatePrefs(prefs.copy(backgroundTexture = tex), false, 0L)
                            }
                        },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                    ) {
                        Text(
                            tex.label,
                            color = if (selected) palette.primary else palette.text,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (prefs.backgroundTexture != BackgroundTexturePreset.NONE) {
                if (prefs.backgroundTexture == BackgroundTexturePreset.CUSTOM) {
                    OutlinedButton(
                        onClick = onPickCustomTextureClick,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BfImageIcon(tint = palette.primary, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Background Image", color = palette.primary, fontSize = 11.sp)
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
            SwitchSettingRow(
                title = "Invert Book Images in Dark Mode",
                subtitle = "Useful for black-on-white diagrams in night themes",
                checked = prefs.invertImageInDarkMode,
                onCheckedChange = { onUpdatePrefs(prefs.copy(invertImageInDarkMode = it), false, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Transparent Image Background",
                subtitle = "Blend white paper illustrations seamlessly on paper themes",
                checked = prefs.transparentImageBackground,
                onCheckedChange = { onUpdatePrefs(prefs.copy(transparentImageBackground = it), false, 0L) },
                palette = palette
            )
        }
    }

    OutlinedButton(
        onClick = {
            onUpdatePrefs(
                prefs.copy(
                    themePresetId = "starry-night",
                    customBgHex = null,
                    customTextHex = null,
                    customLinkHex = null,
                    customFooterHex = null,
                    backgroundTexture = BackgroundTexturePreset.NONE,
                    backgroundTextureOpacity = 0.40f,
                    overridePublisherColors = true,
                    invertImageInDarkMode = false,
                    transparentImageBackground = false
                ),
                false,
                0L
            )
        },
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        BfResetIcon(tint = palette.textMuted, size = 14.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset Theme Settings", color = palette.textMuted, fontSize = 11.5.sp)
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
                border = BorderStroke(1.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(parseHexColorInt(hexValue)))
                    )
                    Text(hexValue, color = palette.text, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text("Pick", color = palette.primary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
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

@Composable
private fun StatusSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    batteryPercent: Int,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    val sb = prefs.statusBar
    val readerBg = Color(parseHexColorInt(prefs.effectiveBgHex()))
    val footerFg = Color(parseHexColorInt(prefs.effectiveFooterHex()))

    SectionLabelText("Live Status Bar Preview", palette)
    val previewClock = if (sb.use12Hour) "08:40 pm" else "20:40"
    val previewColor = footerFg.copy(alpha = 0.90f)
    val previewTabular = remember { TextStyle(fontFeatureSettings = "tnum") }
    val showLeft = sb.showBatteryTime
    val showCenter = sb.showChapterName || sb.showChapterPages || sb.showTotalPages
    val showRight = sb.showProgress

    @Composable
    fun PreviewLeft() {
        if (showLeft) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, footerFg.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${batteryPercent.coerceIn(0, 100)}%",
                        color = previewColor,
                        fontSize = (sb.fontSizeSp - 2).coerceAtLeast(8).sp,
                        style = previewTabular,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                    )
                }
                Text(
                    text = previewClock,
                    color = previewColor,
                    fontSize = sb.fontSizeSp.sp,
                    fontWeight = FontWeight.Medium,
                    style = previewTabular,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    @Composable
    fun PreviewCenter(centerAligned: Boolean, modifier: Modifier = Modifier) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                4.dp,
                if (centerAligned) Alignment.CenterHorizontally else Alignment.Start
            )
        ) {
            if (sb.showChapterName) {
                Text(
                    text = "Chapter 1",
                    color = previewColor,
                    fontSize = sb.fontSizeSp.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (sb.showChapterPages) {
                Text(
                    text = "(2/8)",
                    color = previewColor,
                    fontSize = sb.fontSizeSp.sp,
                    style = previewTabular,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (sb.showTotalPages) {
                Text(
                    text = "[18/240]",
                    color = previewColor,
                    fontSize = sb.fontSizeSp.sp,
                    style = previewTabular,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    @Composable
    fun PreviewRight() {
        if (showRight) {
            Text(
                text = "14.0%",
                color = previewColor,
                fontSize = sb.fontSizeSp.sp,
                fontWeight = FontWeight.Medium,
                style = previewTabular,
                maxLines = 1,
                softWrap = false
            )
        }
    }

    Surface(
        color = readerBg,
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!showLeft && !showCenter && !showRight) {
            Text(
                text = "Status Bar Hidden",
                color = previewColor,
                fontSize = sb.fontSizeSp.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sb.marginDp.dp, vertical = 9.dp)
            )
        } else {
            when (sb.align) {
                "left" -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sb.marginDp.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.Start)
                ) {
                    PreviewLeft()
                    if (showCenter) PreviewCenter(centerAligned = false, modifier = Modifier.weight(1f, fill = false))
                    PreviewRight()
                }
                "right" -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sb.marginDp.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    PreviewLeft()
                    if (showCenter) PreviewCenter(centerAligned = false, modifier = Modifier.weight(1f, fill = false))
                    PreviewRight()
                }
                else -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sb.marginDp.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PreviewLeft()
                    if (showCenter) {
                        PreviewCenter(
                            centerAligned = true,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    PreviewRight()
                }
            }
        }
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
                title = "Chapter Pages (X/Y)",
                checked = sb.showChapterPages,
                onCheckedChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(showChapterPages = it)), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Book Total Pages [X/Total]",
                checked = sb.showTotalPages,
                onCheckedChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(showTotalPages = it)), true, 0L) },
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
                title = "Battery % & Clock",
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
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(false to "Bottom Edge", true to "Top Edge").forEach { (isTop, label) ->
                    val selected = sb.positionTop == isTop
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(positionTop = isTop)), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, color = if (selected) palette.primary else palette.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("left" to "Left", "center" to "Center", "right" to "Right").forEach { (id, label) ->
                    val selected = sb.align == id
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(align = id)), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, color = if (selected) palette.primary else palette.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 7.dp))
                    }
                }
            }
            StepperSliderRow(
                label = "Status Font Size",
                valueText = "${sb.fontSizeSp} sp",
                value = sb.fontSizeSp.toFloat(),
                valueRange = 8f..18f,
                onStepMinus = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(fontSizeSp = (sb.fontSizeSp - 1).coerceIn(8, 18))), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(fontSizeSp = (sb.fontSizeSp + 1).coerceIn(8, 18))), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(fontSizeSp = it.roundToInt().coerceIn(8, 18))), true, 0L) },
                palette = palette
            )
            StepperSliderRow(
                label = "Status Side Margin",
                valueText = "${sb.marginDp} dp",
                value = sb.marginDp.toFloat(),
                valueRange = 0f..48f,
                onStepMinus = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(marginDp = (sb.marginDp - 2).coerceIn(0, 48))), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(marginDp = (sb.marginDp + 2).coerceIn(0, 48))), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(marginDp = it.roundToInt().coerceIn(0, 48))), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            Text("Tap Left Corner Action", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                StatusBarTapAction.entries.forEach { act ->
                    val selected = sb.tapLeftAction == act
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(tapLeftAction = act)), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(act.label, color = if (selected) palette.primary else palette.text, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }
            Text("Tap Right Corner Action", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                StatusBarTapAction.entries.forEach { act ->
                    val selected = sb.tapRightAction == act
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(statusBar = sb.copy(tapRightAction = act)), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(act.label, color = if (selected) palette.primary else palette.text, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }
        }
    }

    OutlinedButton(
        onClick = {
            onUpdatePrefs(
                prefs.copy(
                    statusBar = app.bookflow.reader.data.StatusBarConfig(),
                    hideNotificationPanel = true
                ),
                true,
                0L
            )
        },
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        BfResetIcon(tint = palette.textMuted, size = 14.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset Status Bar Settings", color = palette.textMuted, fontSize = 11.5.sp)
    }
}

@Composable
private fun FocusSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    isBenchmarkRunning: Boolean,
    autoScrollEnabled: Boolean,
    showDeveloperSection: Boolean,
    onToggleAutoScroll: (Boolean) -> Unit,
    onToggleDeveloperSection: () -> Unit,
    onOpenColorPicker: (ColorSlotTarget) -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit,
    onRunBenchmark: () -> Unit,
    onCopyBenchmarkJson: () -> Unit
) {
    // 1. Smart Reading Aids & Auto-Scroll
    SectionLabelText("Smart Reading & Auto-Scroll", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Bionic Reading",
                subtitle = "Emphasize leading letters of words for faster scanning",
                checked = prefs.bionicReading,
                onCheckedChange = { onUpdatePrefs(prefs.copy(bionicReading = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Highlight First Word",
                subtitle = "Tint the opening word of each paragraph",
                checked = prefs.highlightFirstWord,
                onCheckedChange = { onUpdatePrefs(prefs.copy(highlightFirstWord = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Auto-Scroll Reader",
                subtitle = "Smooth continuous scrolling in Vertical Scroll mode",
                checked = autoScrollEnabled,
                onCheckedChange = onToggleAutoScroll,
                palette = palette
            )
            if (autoScrollEnabled) {
                HorizontalDivider(color = palette.border)
                StepperSliderRow(
                    label = "Auto-Scroll Speed",
                    valueText = "${prefs.autoScrollSpeed} / 10",
                    value = prefs.autoScrollSpeed.toFloat(),
                    valueRange = 1f..10f,
                    onStepMinus = { onUpdatePrefs(prefs.copy(autoScrollSpeed = (prefs.autoScrollSpeed - 1).coerceIn(1, 10)), true, 0L) },
                    onStepPlus = { onUpdatePrefs(prefs.copy(autoScrollSpeed = (prefs.autoScrollSpeed + 1).coerceIn(1, 10)), true, 0L) },
                    onSliderChange = { onUpdatePrefs(prefs.copy(autoScrollSpeed = it.roundToInt().coerceIn(1, 10)), true, 0L) },
                    palette = palette
                )
            }
        }
    }

    // 2. Highlights & Dictionary Lookup
    SectionLabelText("Highlights & Lookup", palette)
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Default Highlight Style", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                HighlightStyle.entries.forEach { hs ->
                    val selected = prefs.defaultHighlightStyle == hs
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(defaultHighlightStyle = hs), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(hs.label, color = if (selected) palette.primary else palette.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Default Highlight Color", color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("#FACC15", "#38BDF8", "#34D399", "#FB7185", "#C084FC").forEach { sw ->
                        val sel = prefs.defaultHighlightColorHex.equals(sw, ignoreCase = true)
                        Surface(
                            onClick = { onUpdatePrefs(prefs.copy(defaultHighlightColorHex = sw), true, 0L) },
                            color = Color(parseHexColorInt(sw)),
                            shape = CircleShape,
                            border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) palette.text else palette.border),
                            modifier = Modifier.size(20.dp)
                        ) {}
                    }
                    Surface(
                        onClick = { onOpenColorPicker(ColorSlotTarget.HIGHLIGHT_DEFAULT) },
                        color = palette.surfaceInput,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Text("Pick", color = palette.primary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                    }
                }
            }

            HorizontalDivider(color = palette.border)
            Text("Preferred Dictionary / Lookup", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PreferredLookupApp.entries.forEach { app ->
                    val selected = prefs.preferredLookupApp == app
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(preferredLookupApp = app), true, 0L) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                    ) {
                        Text(app.label, color = if (selected) palette.primary else palette.text, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                }
            }
        }
    }

    // 3. Brightness, Reading Ruler & Eye Care
    val context = LocalContext.current
    val isAutoBrightness = prefs.brightnessFraction < 0f
    val sliderBrightness = remember(prefs.brightnessFraction, isAutoBrightness) {
        if (isAutoBrightness) readSystemBrightnessFraction(context)
        else prefs.brightnessFraction.coerceIn(0.02f, 1.0f)
    }

    SectionLabelText("Brightness, Ruler & Eye Care", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Auto Brightness",
                subtitle = if (isAutoBrightness) {
                    "Following Android system & notification panel brightness"
                } else {
                    "Manual brightness active — enable to obey system auto-brightness"
                },
                checked = isAutoBrightness,
                onCheckedChange = { useAuto ->
                    val nextFraction = if (useAuto) -1f else readSystemBrightnessFraction(context)
                    onUpdatePrefs(prefs.copy(brightnessFraction = nextFraction), true, 0L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Screen Brightness",
                valueText = if (isAutoBrightness) "Auto" else "${(sliderBrightness * 100f).roundToInt()}%",
                value = sliderBrightness,
                valueRange = 0.02f..1.0f,
                onStepMinus = {
                    val base = if (isAutoBrightness) readSystemBrightnessFraction(context) else prefs.brightnessFraction
                    onUpdatePrefs(prefs.copy(brightnessFraction = (base - 0.05f).coerceIn(0.02f, 1.0f)), true, 0L)
                },
                onStepPlus = {
                    val base = if (isAutoBrightness) readSystemBrightnessFraction(context) else prefs.brightnessFraction
                    onUpdatePrefs(prefs.copy(brightnessFraction = (base + 0.05f).coerceIn(0.02f, 1.0f)), true, 0L)
                },
                onSliderChange = {
                    onUpdatePrefs(prefs.copy(brightnessFraction = it.coerceIn(0.02f, 1.0f)), true, 0L)
                },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                            Text(st.label, color = if (selected) palette.primary else palette.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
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
                    onSliderChange = { onUpdatePrefs(prefs.copy(readingRulerHeightPx = it.roundToInt().coerceIn(28, 130)), true, 0L) },
                    palette = palette
                )
                StepperSliderRow(
                    label = "Ruler Opacity",
                    valueText = "${(prefs.readingRulerOpacity * 100).roundToInt()}%",
                    value = prefs.readingRulerOpacity,
                    valueRange = 0.08f..0.8f,
                    onStepMinus = { onUpdatePrefs(prefs.copy(readingRulerOpacity = (prefs.readingRulerOpacity - 0.05f).coerceIn(0.08f, 0.8f)), true, 0L) },
                    onStepPlus = { onUpdatePrefs(prefs.copy(readingRulerOpacity = (prefs.readingRulerOpacity + 0.05f).coerceIn(0.08f, 0.8f)), true, 0L) },
                    onSliderChange = { onUpdatePrefs(prefs.copy(readingRulerOpacity = it.coerceIn(0.08f, 0.8f)), true, 0L) },
                    palette = palette
                )
            }
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Bluelight Warm Filter",
                valueText = "${prefs.bluelightFilter}%",
                value = prefs.bluelightFilter.toFloat(),
                valueRange = 0f..60f,
                onStepMinus = { onUpdatePrefs(prefs.copy(bluelightFilter = (prefs.bluelightFilter - 5).coerceIn(0, 60)), true, 0L) },
                onStepPlus = { onUpdatePrefs(prefs.copy(bluelightFilter = (prefs.bluelightFilter + 5).coerceIn(0, 60)), true, 0L) },
                onSliderChange = { onUpdatePrefs(prefs.copy(bluelightFilter = it.roundToInt().coerceIn(0, 60)), true, 0L) },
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
                onSliderChange = { onUpdatePrefs(prefs.copy(screenDimmer = it.roundToInt().coerceIn(0, 70)), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            // D-5: Numeric first-line indent chips (0 = off, 1 / 2 / 3 em). Migrated true -> 1.5 em is preserved.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeIndentText = when {
                    prefs.indentFirstLineEm <= 0.001f -> "Off"
                    prefs.indentFirstLineEm % 1f == 0f -> "${prefs.indentFirstLineEm.toInt()} em"
                    else -> "${String.format(java.util.Locale.US, "%.1f", prefs.indentFirstLineEm)} em"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "First-Line Indent",
                        color = palette.text,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        activeIndentText,
                        color = palette.primary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0f to "0", 1f to "1 em", 2f to "2 em", 3f to "3 em").forEach { (emVal, label) ->
                        val selected = kotlin.math.abs(prefs.indentFirstLineEm - emVal) < 0.01f
                        Surface(
                            onClick = { onUpdatePrefs(prefs.copy(indentFirstLineEm = emVal), true, 0L) },
                            color = if (selected) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) palette.primary else palette.textMuted,
                                fontSize = 11.sp,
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
                title = "Two-Column on Wide Tablets",
                subtitle = "Single-column enforced on portrait phones",
                checked = prefs.twoColumnOnWide,
                onCheckedChange = { onUpdatePrefs(prefs.copy(twoColumnOnWide = it), true, 0L) },
                palette = palette
            )
        }
    }

    OutlinedButton(
        onClick = {
            onToggleAutoScroll(false)
            onUpdatePrefs(
                prefs.copy(
                    bionicReading = false,
                    highlightFirstWord = false,
                    brightnessFraction = -1f,
                    readingRuler = false,
                    bluelightFilter = 0,
                    screenDimmer = 0,
                    indentFirstLineEm = 0f,
                    trimBlankLines = false,
                    twoColumnOnWide = false
                ),
                true,
                0L
            )
        },
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        BfResetIcon(tint = palette.textMuted, size = 14.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset Focus & Eye Care", color = palette.textMuted, fontSize = 11.5.sp)
    }

    // Collapsible Developer Tools
    OpaqueSectionCard(palette = palette) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleDeveloperSection)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Developer Engine & Benchmark Tools", color = palette.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                BfChevronRightIcon(tint = palette.textMuted, size = 14.dp)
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
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pagination Engine Mode", color = palette.textMuted, fontSize = 10.5.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PaginationMode.entries.forEach { mode ->
                            val selected = prefs.paginationMode == mode
                            Surface(
                                onClick = { onUpdatePrefs(prefs.copy(paginationMode = mode), true, 0L) },
                                color = if (selected) palette.primarySoft else palette.surfaceInput,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                            ) {
                                Text(mode.label, color = if (selected) palette.primary else palette.text, fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Text(
                        text = if (prefs.paginationMode == PaginationMode.VERTICAL_SCROLL) {
                            "Page Transition Mode (Vertical Scroll reports VERTICAL_SCROLL)"
                        } else {
                            "Page Transition Mode (${prefs.animationSpeedMs} ms)"
                        },
                        color = palette.textMuted,
                        fontSize = 10.5.sp
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PageTransitionMode.entries.forEach { tr ->
                            val selected = prefs.transitionMode == tr
                            Surface(
                                onClick = { onUpdatePrefs(prefs.copy(transitionMode = tr), true, 0L) },
                                color = if (selected) palette.primarySoft else palette.surfaceInput,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                            ) {
                                Text(tr.label, color = if (selected) palette.primary else palette.text, fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onRunBenchmark,
                            enabled = !isBenchmarkRunning,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isBenchmarkRunning) "Running..." else "Run 25-Turn Bench", fontSize = 10.5.sp)
                        }
                        OutlinedButton(
                            onClick = onCopyBenchmarkJson,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copy Bench JSON", color = palette.text, fontSize = 10.5.sp)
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
    val activeReadingScreen = remember(prefs.paginationMode) {
        TapZoneScreenKey.fromPaginationMode(prefs.paginationMode)
    }
    var selectedScreen by remember(prefs.paginationMode) {
        mutableStateOf(activeReadingScreen)
    }
    val editingScreen = if (prefs.tapZoneCustomPerMode) selectedScreen else TapZoneScreenKey.GLOBAL
    val activeZones = prefs.tapZonesForScreen(editingScreen)
    val hasMenuZone = (0 until 9).any { idx ->
        resolveEffectiveTapZoneChoice(
            activeZones.getOrElse(idx) { TapZoneChoice.DEFAULT },
            idx
        ) == TapZoneChoice.TOGGLE_CHROME
    }

    SectionLabelText("Edge Swipes", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Left Edge Brightness Swipe",
                subtitle = "Slide vertically along left 15% edge to adjust brightness",
                checked = prefs.leftEdgeBrightness,
                onCheckedChange = { onUpdatePrefs(prefs.copy(leftEdgeBrightness = it), true, 0L) },
                palette = palette
            )
            if (prefs.brightnessFraction >= 0f) {
                HorizontalDivider(color = palette.border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Manual Brightness: ${(prefs.brightnessFraction * 100f).roundToInt()}%",
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                    Surface(
                        onClick = { onUpdatePrefs(prefs.copy(brightnessFraction = -1f), true, 0L) },
                        color = palette.primarySoft,
                        shape = RoundedCornerShape(palette.pillRadius),
                        border = BorderStroke(1.dp, palette.primaryBorder)
                    ) {
                        Text(
                            text = "Use Auto",
                            color = palette.primary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Right Edge Font Size Swipe",
                subtitle = "Slide vertically along right 15% edge to adjust font size",
                checked = prefs.rightEdgeFontSize,
                onCheckedChange = { onUpdatePrefs(prefs.copy(rightEdgeFontSize = it), true, 0L) },
                palette = palette
            )
        }
    }

    SectionLabelText("Screen Tap Granularity", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Per-Screen Custom Controls",
                subtitle = if (prefs.tapZoneCustomPerMode) {
                    "Separate 9-grid tap maps for Horizontal Paged & Vertical Scroll"
                } else {
                    "Same as Global — all reading screens share one tap layout"
                },
                checked = prefs.tapZoneCustomPerMode,
                onCheckedChange = { enabled ->
                    onSelectZoneCell(-1)
                    onUpdatePrefs(prefs.withTapZoneCustomPerMode(enabled), true, 0L)
                },
                palette = palette
            )
            if (prefs.tapZoneCustomPerMode) {
                HorizontalDivider(color = palette.border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(TapZoneScreenKey.PAGED, TapZoneScreenKey.VERTICAL).forEach { scr ->
                        val isSelected = selectedScreen == scr
                        val isCurrentMode = activeReadingScreen == scr
                        Surface(
                            onClick = {
                                selectedScreen = scr
                                onSelectZoneCell(-1)
                            },
                            color = if (isSelected) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) palette.primaryBorder else palette.border
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = scr.label,
                                    color = if (isSelected) palette.primary else palette.text,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isCurrentMode) "Active Mode" else "Custom Profile",
                                    color = if (isSelected) palette.primary.copy(alpha = 0.85f) else palette.textMuted,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        SectionLabelText(
            if (prefs.tapZoneCustomPerMode) "9-Grid Tap Events (${selectedScreen.label})"
            else "9-Grid Tap Events (Global)",
            palette
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                onClick = {
                    val swapped = swapTapZonesLeftRightGrid(activeZones)
                    onSelectZoneCell(-1)
                    onUpdatePrefs(prefs.withTapZonesForScreen(editingScreen, swapped), true, 0L)
                },
                color = palette.surfaceCard,
                shape = RoundedCornerShape(palette.pillRadius),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BfSwapHorizIcon(tint = palette.text, size = 12.dp)
                    Text("Swap L/R", color = palette.text, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                }
            }
            Surface(
                onClick = {
                    onSelectZoneCell(-1)
                    onUpdatePrefs(
                        prefs.withTapZonesForScreen(editingScreen, DEFAULT_TAP_ZONES),
                        true,
                        0L
                    )
                },
                color = palette.surfaceCard,
                shape = RoundedCornerShape(palette.pillRadius),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Text(
                    "Reset",
                    color = palette.primary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }

    Text(
        "Tap any zone to customize (Default: Top-Left = Contents, Top-Right = Bookmark, Left = Prev, Center = Menu, Right = Next).",
        color = palette.textMuted,
        fontSize = 10.5.sp
    )

    if (!hasMenuZone) {
        Surface(
            color = Color(0x26F59E0B),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Color(0x88F59E0B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Conflict warning: No zone is assigned to Menu on this screen. Assign Menu or use the Back button to open controls.",
                color = Color(0xFFF59E0B),
                fontSize = 10.5.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }

    OpaqueSectionCard(palette = palette) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val rawChoice = activeZones.getOrElse(idx) { TapZoneChoice.DEFAULT }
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
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (rawChoice == TapZoneChoice.DEFAULT) resolved.shortLabel else rawChoice.shortLabel,
                                    color = if (isEditing) palette.onPrimary else palette.text,
                                    fontSize = 11.5.sp,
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
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                TapZoneChoice.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        pair.forEach { choice ->
                            val current = activeZones.getOrElse(editingZoneIndex) { TapZoneChoice.DEFAULT } == choice
                            Surface(
                                onClick = {
                                    val updated = activeZones.toMutableList()
                                    while (updated.size < 9) updated.add(TapZoneChoice.DEFAULT)
                                    updated[editingZoneIndex] = choice
                                    onUpdatePrefs(prefs.withTapZonesForScreen(editingScreen, updated), true, 0L)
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
                                    fontSize = 10.5.sp,
                                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
