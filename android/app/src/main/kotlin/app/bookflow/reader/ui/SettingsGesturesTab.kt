package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.DEFAULT_TAP_ZONES
import app.bookflow.reader.data.StatusBarTapAction
import app.bookflow.reader.data.TapZoneChoice
import app.bookflow.reader.data.TapZoneScreenKey
import app.bookflow.reader.data.resolveEffectiveTapZoneChoice
import app.bookflow.reader.data.swapTapZonesLeftRightGrid

@Composable
internal fun GesturesSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    editingZoneIndex: Int,
    onSelectZoneCell: (Int) -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    val sb = prefs.statusBar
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

    SectionLabelText("Hardware Keys, Pinch & Haptics", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Volume-Key Page Turn",
                subtitle = "Use device volume buttons to turn pages while reading",
                checked = prefs.volumeKeyPageTurn,
                onCheckedChange = { onUpdatePrefs(prefs.copy(volumeKeyPageTurn = it), true, 0L) },
                palette = palette
            )
            if (prefs.volumeKeyPageTurn) {
                HorizontalDivider(color = palette.border)
                SwitchSettingRow(
                    title = "Invert Volume Keys",
                    subtitle = "Volume Up goes forward, Volume Down goes back",
                    checked = prefs.invertVolumeKeys,
                    onCheckedChange = { onUpdatePrefs(prefs.copy(invertVolumeKeys = it), true, 0L) },
                    palette = palette
                )
            }
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Pinch-to-Zoom Font Size",
                subtitle = "Two-finger pinch adjusts text size with live readout",
                checked = prefs.pinchToZoomFontSize,
                onCheckedChange = { onUpdatePrefs(prefs.copy(pinchToZoomFontSize = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            SwitchSettingRow(
                title = "Haptics on Page Turn",
                subtitle = "Subtle tactile tick when turning pages or dragging to commit",
                checked = prefs.hapticsOnPageTurn,
                onCheckedChange = { onUpdatePrefs(prefs.copy(hapticsOnPageTurn = it), true, 0L) },
                palette = palette
            )
        }
    }

    // Moved from Status -> Gestures: Immersive Mode & Corner Tap Actions
    SectionLabelText("Immersive & Corner Actions", palette)
    OpaqueSectionCard(palette = palette) {
        Column {
            SwitchSettingRow(
                title = "Hide Phone Notification Panel",
                subtitle = "Immersive fullscreen status & navigation bars while reading",
                checked = prefs.hideNotificationPanel,
                onCheckedChange = { onUpdatePrefs(prefs.copy(hideNotificationPanel = it), true, 0L) },
                palette = palette
            )
            HorizontalDivider(color = palette.border)
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Status Bar Left Corner (Bottom)", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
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
                Text("Status Bar Right Corner (Bottom)", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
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
                Text(
                    "Applies to the bottom mini status bar when visible. Top-left and top-right screen corners use the 9-Grid Tap Events below.",
                    color = palette.textMuted,
                    fontSize = 10.sp
                )
            }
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
                            border = BorderStroke(1.dp, if (isSelected) palette.primaryBorder else palette.border),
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
                    onUpdatePrefs(prefs.withTapZonesForScreen(editingScreen, DEFAULT_TAP_ZONES), true, 0L)
                },
                color = palette.surfaceCard,
                shape = RoundedCornerShape(palette.pillRadius),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Text(
                    "Reset",
                    color = palette.primary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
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

    TapZoneGridCard(
        activeZones = activeZones,
        editingZoneIndex = editingZoneIndex,
        palette = palette,
        onSelectZoneCell = onSelectZoneCell
    )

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

@Composable
private fun TapZoneGridCard(
    activeZones: List<TapZoneChoice>,
    editingZoneIndex: Int,
    palette: ResolvedUiPalette,
    onSelectZoneCell: (Int) -> Unit
) {
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until 3) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
}
