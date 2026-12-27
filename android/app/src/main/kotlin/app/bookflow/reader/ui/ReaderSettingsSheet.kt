package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.core.epub.EpubArchiveSession
import app.bookflow.core.epub.EpubBookFontInventory
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.DetectedEpubCss
import kotlinx.coroutines.delay

enum class SettingsTabId(val label: String, val accessibleName: String = label) {
    VISUAL("Visual"),
    THEME("Themes"),
    STATUS("Status"),
    FOCUS("Focus"),
    GESTURES("Gestures"),
    MISC("Misc", "Miscellaneous")
}

enum class ColorSlotTarget(val label: String) {
    READER_BG("Page Background"),
    READER_TEXT("Prose Text Color"),
    READER_LINK("Link / Accent Color"),
    READER_FOOTER("Status / Footer Color"),
    HIGHLIGHT_DEFAULT("Default Highlight Color")
}

data class ReaderTtsUiState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val currentParagraphIndex: Int = 0,
    val totalParagraphs: Int = 0,
    val previewText: String = "",
    val voiceLabel: String = "Offline Voice",
    val rate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val sleepTimerMinutes: Int = 0,
    val activeLineTopRatio: Float? = null,
    val activeLineBottomRatio: Float? = null
)

data class ReaderTtsActions(
    val onStartOrToggle: () -> Unit = {},
    val onTogglePauseResume: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onPrevParagraph: () -> Unit = {},
    val onNextParagraph: () -> Unit = {},
    val onSetRate: (Float) -> Unit = {},
    val onSetPitch: (Float) -> Unit = {},
    val onSetSleepTimerMinutes: (Int) -> Unit = {}
)

data class BookProfileUiState(
    val isCustomActive: Boolean = false,
    val bookKey: String = "",
    val onToggleCustom: (Boolean) -> Unit = {},
    val onResetToGlobal: () -> Unit = {}
)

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
    miscActions: ReaderSettingsMiscActions = ReaderSettingsMiscActions(),
    ttsState: ReaderTtsUiState = ReaderTtsUiState(),
    ttsActions: ReaderTtsActions = ReaderTtsActions(),
    bookProfileState: BookProfileUiState = BookProfileUiState(),
    onUpdatePrefs: (next: AppReaderPrefs, preserveAnchor: Boolean, debounceMs: Long) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onImportCustomFontClick: () -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onPickCustomTextureClick: () -> Unit,
    onOpenColorPicker: (ColorSlotTarget) -> Unit,
    onOpenFontLicenses: () -> Unit,
    onRunBenchmark: () -> Unit,
    onRunAllInOneBenchmark: () -> Unit = {},
    onCopyBenchmarkJson: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showFontList by remember { mutableStateOf(false) }
    var editingTapZoneIndex by remember { mutableIntStateOf(-1) }
    var showDeveloperSection by remember { mutableStateOf(prefs.developerBenchmarkMode) }
    val bodyScrollState = rememberScrollState()

    LaunchedEffect(activeTab, editingTapZoneIndex) {
        if (activeTab == SettingsTabId.GESTURES && editingTapZoneIndex in 0..8) {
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
                .widthIn(max = 600.dp)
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
                SettingsSheetHeader(
                    palette = palette,
                    onResetToEpub = {
                        onUpdatePrefs(prefs.resetTypographyToEpubOriginal(detectedEpubCss), true, 0L)
                    },
                    onDismiss = onDismiss
                )

                // 6-Tab Bar: Visual | Themes | Status | Focus | Gestures | Misc
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsTabId.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            color = if (selected) palette.primary else palette.surfaceCard,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, if (selected) palette.primary else palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = "${tab.accessibleName} tab" }
                        ) {
                            Text(
                                text = tab.label,
                                color = if (selected) palette.onPrimary else palette.textMuted,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = palette.border)

                // Sticky Live Status Bar Preview pinned above the scrollable panel when Status tab is active
                if (activeTab == SettingsTabId.STATUS) {
                    Surface(color = palette.surface, modifier = Modifier.fillMaxWidth()) {
                        StatusBarLivePreviewCard(
                            prefs = prefs,
                            palette = palette,
                            batteryPercent = batteryPercent
                        )
                    }
                    HorizontalDivider(color = palette.border)
                }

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
                        SettingsTabId.VISUAL -> VisualSettingsTab(
                            prefs = prefs,
                            fontManifest = fontManifest,
                            detectedEpubCss = detectedEpubCss,
                            bookKey = bookKey,
                            bookFontInventory = bookFontInventory,
                            customFontsCss = customFontsCss,
                            archive = archive,
                            palette = palette,
                            showFontList = showFontList,
                            bookProfileState = bookProfileState,
                            onToggleFontList = { showFontList = !showFontList },
                            onImportCustomFontClick = onImportCustomFontClick,
                            onDeleteCustomFont = onDeleteCustomFont,
                            onOpenFontLicenses = onOpenFontLicenses,
                            onUpdatePrefs = onUpdatePrefs
                        )

                        SettingsTabId.THEME -> ThemeSettingsTab(
                            prefs = prefs,
                            palette = palette,
                            onPickCustomTextureClick = onPickCustomTextureClick,
                            onOpenColorPicker = onOpenColorPicker,
                            onUpdatePrefs = onUpdatePrefs
                        )

                        SettingsTabId.STATUS -> StatusSettingsTab(
                            prefs = prefs,
                            palette = palette,
                            onUpdatePrefs = onUpdatePrefs
                        )

                        SettingsTabId.FOCUS -> FocusSettingsTab(
                            prefs = prefs,
                            palette = palette,
                            autoScrollEnabled = autoScrollEnabled,
                            ttsState = ttsState,
                            ttsActions = ttsActions,
                            onToggleAutoScroll = onToggleAutoScroll,
                            onOpenColorPicker = onOpenColorPicker,
                            onUpdatePrefs = onUpdatePrefs
                        )

                        SettingsTabId.GESTURES -> GesturesSettingsTab(
                            prefs = prefs,
                            palette = palette,
                            editingZoneIndex = editingTapZoneIndex,
                            onSelectZoneCell = { editingTapZoneIndex = it },
                            onUpdatePrefs = onUpdatePrefs
                        )

                        SettingsTabId.MISC -> MiscSettingsTab(
                            prefs = prefs,
                            palette = palette,
                            isBenchmarkRunning = isBenchmarkRunning,
                            showDeveloperSection = showDeveloperSection,
                            miscActions = miscActions,
                            onToggleDeveloperSection = { showDeveloperSection = !showDeveloperSection },
                            onImportCustomFontClick = onImportCustomFontClick,
                            onRunBenchmark = onRunBenchmark,
                            onRunAllInOneBenchmark = onRunAllInOneBenchmark,
                            onCopyBenchmarkJson = onCopyBenchmarkJson,
                            onUpdatePrefs = onUpdatePrefs,
                            onDismissSheet = onDismiss
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSheetHeader(
    palette: ResolvedUiPalette,
    onResetToEpub: () -> Unit,
    onDismiss: () -> Unit
) {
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
                onClick = onResetToEpub,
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
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.semantics { contentDescription = "Close reader options" }
            ) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    BfCloseIcon(tint = palette.textMuted, size = 14.dp)
                }
            }
        }
    }
}
