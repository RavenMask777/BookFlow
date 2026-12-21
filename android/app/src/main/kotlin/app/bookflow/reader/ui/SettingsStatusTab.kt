package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.StatusBarConfig
import app.bookflow.reader.data.parseHexColorInt
import kotlin.math.roundToInt

/**
 * Sticky live preview card pinned above the scroll container in the Status tab.
 */
@Composable
internal fun StatusBarLivePreviewCard(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    batteryPercent: Int
) {
    val sb = prefs.statusBar
    val readerBg = Color(parseHexColorInt(prefs.effectiveBgHex()))
    val footerFg = Color(parseHexColorInt(prefs.effectiveFooterHex()))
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SectionLabelText("Live Status Bar Preview", palette)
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
                    else -> CenteredStatusBarLayout(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = sb.marginDp.dp, vertical = 9.dp),
                        left = { PreviewLeft() },
                        center = { if (showCenter) PreviewCenter(centerAligned = true) },
                        right = { PreviewRight() }
                    )
                }
            }
        }
    }
}

@Composable
internal fun StatusSettingsTab(
    prefs: AppReaderPrefs,
    palette: ResolvedUiPalette,
    onUpdatePrefs: (AppReaderPrefs, Boolean, Long) -> Unit
) {
    val sb = prefs.statusBar

    SectionLabelText("Status Bar Contents", palette)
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

    SectionLabelText("Position & Sizing", palette)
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
            Text(
                text = "Immersive fullscreen and corner tap actions live under Gestures.",
                color = palette.textMuted,
                fontSize = 10.sp
            )
        }
    }

    OutlinedButton(
        onClick = {
            onUpdatePrefs(
                prefs.copy(
                    statusBar = StatusBarConfig(
                        tapLeftAction = sb.tapLeftAction,
                        tapRightAction = sb.tapRightAction
                    )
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
