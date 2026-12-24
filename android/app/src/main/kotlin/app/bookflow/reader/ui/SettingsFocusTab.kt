package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.reader.TtsSleepTimerOption
import app.bookflow.reader.OfflineTtsQueue
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.HighlightStyle
import app.bookflow.reader.data.PreferredLookupApp
import app.bookflow.reader.data.ReadingRulerStyle
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.readSystemBrightnessFraction
import kotlin.math.roundToInt

@Composable
internal fun FocusSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    autoScrollEnabled: Boolean,
    ttsState: ReaderTtsUiState = ReaderTtsUiState(),
    ttsActions: ReaderTtsActions = ReaderTtsActions(),
    onToggleAutoScroll: (Boolean) -> Unit,
    onOpenColorPicker: (ColorSlotTarget) -> Unit,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    // 0. Offline Read Aloud (in-process TextToSpeech, zero network permissions)
    SectionLabelText("Offline Read Aloud (TTS)", palette)
    OpaqueSectionCard(palette = palette) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (ttsState.isActive) {
                            if (ttsState.isPaused) "Read Aloud Paused" else "Reading Aloud"
                        } else {
                            "Offline Text-to-Speech"
                        },
                        color = palette.text,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (ttsState.isActive && ttsState.totalParagraphs > 0) {
                            "Paragraph ${ttsState.currentParagraphIndex + 1}/${ttsState.totalParagraphs} · ${ttsState.voiceLabel}"
                        } else {
                            "Local device voice only · pauses on unplug & focus loss"
                        },
                        color = palette.textMuted,
                        fontSize = 10.5.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (ttsState.isActive) {
                        Surface(
                            onClick = ttsActions.onPrevParagraph,
                            color = palette.surfaceInput,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Text("Prev", color = palette.text, fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                        Surface(
                            onClick = ttsActions.onTogglePauseResume,
                            color = palette.primarySoft,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, palette.primaryBorder)
                        ) {
                            Text(
                                if (ttsState.isPaused) "Resume" else "Pause",
                                color = palette.primary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            onClick = ttsActions.onNextParagraph,
                            color = palette.surfaceInput,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Text("Next", color = palette.text, fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                        Surface(
                            onClick = ttsActions.onStop,
                            color = palette.surfaceInput,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Text("Stop", color = palette.textMuted, fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                    } else {
                        Surface(
                            onClick = ttsActions.onStartOrToggle,
                            color = palette.primary,
                            shape = RoundedCornerShape(palette.buttonRadius)
                        ) {
                            Text(
                                "Start",
                                color = palette.onPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = palette.border)
            StepperSliderRow(
                label = "Speech Rate",
                valueText = OfflineTtsQueue.formatMultiplier(ttsState.rate),
                value = ttsState.rate,
                valueRange = OfflineTtsQueue.MIN_RATE..OfflineTtsQueue.MAX_RATE,
                onStepMinus = { ttsActions.onSetRate(OfflineTtsQueue.clampRate(ttsState.rate - 0.1f)) },
                onStepPlus = { ttsActions.onSetRate(OfflineTtsQueue.clampRate(ttsState.rate + 0.1f)) },
                onSliderChange = { ttsActions.onSetRate(OfflineTtsQueue.clampRate(it)) },
                palette = palette
            )
            StepperSliderRow(
                label = "Speech Pitch",
                valueText = OfflineTtsQueue.formatMultiplier(ttsState.pitch),
                value = ttsState.pitch,
                valueRange = OfflineTtsQueue.MIN_PITCH..OfflineTtsQueue.MAX_PITCH,
                onStepMinus = { ttsActions.onSetPitch(OfflineTtsQueue.clampPitch(ttsState.pitch - 0.05f)) },
                onStepPlus = { ttsActions.onSetPitch(OfflineTtsQueue.clampPitch(ttsState.pitch + 0.05f)) },
                onSliderChange = { ttsActions.onSetPitch(OfflineTtsQueue.clampPitch(it)) },
                palette = palette
            )
            Text("Sleep Timer", color = palette.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TtsSleepTimerOption.entries.forEach { opt ->
                    val selected = ttsState.sleepTimerMinutes == opt.minutes
                    Surface(
                        onClick = { ttsActions.onSetSleepTimerMinutes(opt.minutes) },
                        color = if (selected) palette.primarySoft else palette.surfaceInput,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                    ) {
                        Text(
                            opt.label,
                            color = if (selected) palette.primary else palette.text,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }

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

    // 3. Brightness & Reading Ruler
    val context = LocalContext.current
    val isAutoBrightness = prefs.brightnessFraction < 0f
    val sliderBrightness = remember(prefs.brightnessFraction, isAutoBrightness) {
        if (isAutoBrightness) readSystemBrightnessFraction(context)
        else prefs.brightnessFraction.coerceIn(0.02f, 1.0f)
    }

    SectionLabelText("Brightness & Reading Ruler", palette)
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
                title = "Keep Screen On",
                subtitle = "Prevent the screen from sleeping while reading a book",
                checked = prefs.keepScreenOn,
                onCheckedChange = { onUpdatePrefs(prefs.copy(keepScreenOn = it), true, 0L) },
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
                    readingRuler = false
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
        Text("Reset Focus Settings", color = palette.textMuted, fontSize = 11.5.sp)
    }
}
