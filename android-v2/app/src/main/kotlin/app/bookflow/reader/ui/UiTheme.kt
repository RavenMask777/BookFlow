package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.reader.data.UiStyleMode
import app.bookflow.reader.data.UiThemeConfig
import app.bookflow.reader.data.mixHex
import app.bookflow.reader.data.parseHexColorInt

data class ResolvedUiPalette(
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val primaryBorder: Color,
    val background: Color,
    val surface: Color,
    val surfaceCard: Color,
    val surfaceInput: Color,
    val text: Color,
    val textMuted: Color,
    val border: Color,
    val isLight: Boolean,
    val style: UiStyleMode,
    val cardRadius: Dp,
    val buttonRadius: Dp,
    val pillRadius: Dp
)

fun resolveUiPalette(config: UiThemeConfig): ResolvedUiPalette {
    val c = config.colors
    val isLight = config.isLight
    val primary = Color(parseHexColorInt(c.primary))
    val onPrimary = Color(parseHexColorInt(c.onPrimary))
    val background = Color(parseHexColorInt(c.background))
    val surface = Color(parseHexColorInt(c.surface))
    val surfaceCard = Color(parseHexColorInt(c.surfaceCard))
    val inputHex = if (isLight) mixHex(c.surfaceCard, c.background, 0.45f)
    else mixHex(c.surface, c.background, 0.45f)

    val cardRadius = when (config.style) {
        UiStyleMode.MATERIAL_YOU -> 18.dp
        UiStyleMode.TONAL -> 14.dp
        UiStyleMode.CRISP -> 9.dp
    }
    val buttonRadius = when (config.style) {
        UiStyleMode.MATERIAL_YOU -> 14.dp
        UiStyleMode.TONAL -> 11.dp
        UiStyleMode.CRISP -> 7.dp
    }
    val pillRadius = when (config.style) {
        UiStyleMode.MATERIAL_YOU -> 999.dp
        UiStyleMode.TONAL -> 12.dp
        UiStyleMode.CRISP -> 6.dp
    }
    return ResolvedUiPalette(
        primary = primary,
        onPrimary = onPrimary,
        primarySoft = primary.copy(alpha = if (isLight) 0.14f else 0.17f),
        primaryBorder = primary.copy(alpha = if (isLight) 0.48f else 0.65f),
        background = background,
        surface = surface,
        surfaceCard = surfaceCard,
        surfaceInput = Color(parseHexColorInt(inputHex)),
        text = Color(parseHexColorInt(c.text)),
        textMuted = Color(parseHexColorInt(c.textMuted)),
        border = Color(parseHexColorInt(c.border)),
        isLight = isLight,
        style = config.style,
        cardRadius = cardRadius,
        buttonRadius = buttonRadius,
        pillRadius = pillRadius
    )
}

@Composable
fun AppToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: ResolvedUiPalette
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.scale(0.84f),
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.onPrimary,
            checkedTrackColor = palette.primary,
            uncheckedThumbColor = palette.textMuted,
            uncheckedTrackColor = palette.surfaceInput,
            uncheckedBorderColor = palette.border
        )
    )
}

@Composable
fun OpaqueSectionCard(
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.surfaceCard,
        shape = RoundedCornerShape(palette.cardRadius),
        border = BorderStroke(1.dp, palette.border)
    ) {
        content()
    }
}

@Composable
fun SectionLabelText(text: String, palette: ResolvedUiPalette) {
    Text(
        text = text.uppercase(),
        color = palette.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp
    )
}

@Composable
fun SwitchSettingRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: ResolvedUiPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                color = palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AppToggleSwitch(checked = checked, onCheckedChange = onCheckedChange, palette = palette)
    }
}

@Composable
fun StepperSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onStepMinus: () -> Unit,
    onStepPlus: () -> Unit,
    onSliderChange: (Float) -> Unit,
    palette: ResolvedUiPalette
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallStepButton("-", palette = palette, onClick = onStepMinus)
                Text(
                    text = valueText,
                    color = palette.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(56.dp),
                    maxLines = 1
                )
                SmallStepButton("+", palette = palette, onClick = onStepPlus)
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onSliderChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth().height(34.dp),
            colors = SliderDefaults.colors(
                thumbColor = palette.primary,
                activeTrackColor = palette.primary,
                inactiveTrackColor = palette.border
            )
        )
    }
}

@Composable
fun SmallStepButton(
    symbol: String,
    palette: ResolvedUiPalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = palette.surfaceInput,
        shape = RoundedCornerShape(palette.buttonRadius),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Box(
            modifier = Modifier.width(32.dp).height(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                color = palette.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
