package app.bookflow.reader.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.BackgroundTexturePreset
import app.bookflow.reader.data.UiStyleMode
import app.bookflow.reader.data.UiThemeConfig
import app.bookflow.reader.data.mixHex
import app.bookflow.reader.data.parseHexColorInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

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
        UiStyleMode.MATERIAL_YOU -> 16.dp
        UiStyleMode.TONAL -> 13.dp
        UiStyleMode.CRISP -> 8.dp
    }
    val buttonRadius = when (config.style) {
        UiStyleMode.MATERIAL_YOU -> 12.dp
        UiStyleMode.TONAL -> 10.dp
        UiStyleMode.CRISP -> 6.dp
    }
    val pillRadius = when (config.style) {
        UiStyleMode.MATERIAL_YOU -> 999.dp
        UiStyleMode.TONAL -> 11.dp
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
        modifier = Modifier.scale(0.80f),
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
        fontSize = 10.5.sp,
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
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                color = palette.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.textMuted,
                    fontSize = 10.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
            }
        }
        AppToggleSwitch(checked = checked, onCheckedChange = onCheckedChange, palette = palette)
    }
}

/**
 * Slim v1.6.0 slider replacing the bloated Material 3 thick capsule slider.
 */
@Composable
fun BfCompactSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    palette: ResolvedUiPalette,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val latestRange by rememberUpdatedState(valueRange)
    val latestCallback by rememberUpdatedState(onValueChange)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val usable = (size.width - 16f).coerceAtLeast(1f)
                    val pct = ((offset.x - 8f) / usable).coerceIn(0f, 1f)
                    val s = (latestRange.endInclusive - latestRange.start).coerceAtLeast(0.0001f)
                    latestCallback(latestRange.start + pct * s)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val usable = (size.width - 16f).coerceAtLeast(1f)
                    val pct = ((change.position.x - 8f) / usable).coerceIn(0f, 1f)
                    val s = (latestRange.endInclusive - latestRange.start).coerceAtLeast(0.0001f)
                    latestCallback(latestRange.start + pct * s)
                }
            }
    ) {
        val thumbRadius = 7.dp.toPx()
        val trackHeight = 3.5.dp.toPx()
        val pad = thumbRadius
        val trackWidth = (size.width - pad * 2f).coerceAtLeast(1f)
        val centerY = size.height * 0.5f
        val thumbX = pad + fraction * trackWidth

        // Inactive track
        drawRoundRect(
            color = palette.border,
            topLeft = Offset(pad, centerY - trackHeight * 0.5f),
            size = Size(trackWidth, trackHeight),
            cornerRadius = CornerRadius(trackHeight * 0.5f, trackHeight * 0.5f)
        )
        // Active track
        drawRoundRect(
            color = palette.primary,
            topLeft = Offset(pad, centerY - trackHeight * 0.5f),
            size = Size((thumbX - pad).coerceAtLeast(0f), trackHeight),
            cornerRadius = CornerRadius(trackHeight * 0.5f, trackHeight * 0.5f)
        )
        // Clean circular thumb with crisp halo
        drawCircle(
            color = palette.surface,
            radius = thumbRadius + 1.5.dp.toPx(),
            center = Offset(thumbX, centerY)
        )
        drawCircle(
            color = palette.primary,
            radius = thumbRadius,
            center = Offset(thumbX, centerY)
        )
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
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = palette.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallStepButton("-", palette = palette, onClick = onStepMinus)
                Text(
                    text = valueText,
                    color = palette.primary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(56.dp),
                    maxLines = 1
                )
                SmallStepButton("+", palette = palette, onClick = onStepPlus)
            }
        }
        BfCompactSlider(
            value = value,
            valueRange = valueRange,
            onValueChange = onSliderChange,
            palette = palette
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
            modifier = Modifier.width(28.dp).height(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                color = palette.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ReaderBackgroundTextureLayer(
    prefs: AppReaderPrefs,
    modifier: Modifier = Modifier
) {
    val preset = prefs.backgroundTexture
    if (preset == BackgroundTexturePreset.NONE) return
    val opacity = prefs.backgroundTextureOpacity.coerceIn(0.05f, 0.85f)
    val blurDp = prefs.backgroundTextureBlurDp.coerceIn(0, 20)
    val blurMod = if (blurDp > 0) modifier.blur(blurDp.dp) else modifier

    if (preset == BackgroundTexturePreset.CUSTOM) {
        val customPath = prefs.customTextureImagePath
        val bmp by produceState<ImageBitmap?>(initialValue = null, customPath) {
            value = if (customPath.isNullOrBlank()) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val file = File(customPath)
                        if (!file.isFile) return@runCatching null
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                    }.getOrNull()
                }
            }
        }
        if (bmp != null) {
            Image(
                bitmap = bmp!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = blurMod.alpha(opacity)
            )
        }
        return
    }

    val isDark = prefs.isDarkReaderTheme()
    val tint = if (isDark) Color.White else Color(0xFF4A3728)

    Canvas(modifier = blurMod.fillMaxSize()) {
        when (preset) {
            BackgroundTexturePreset.STARRY -> {
                for (i in 0 until 72) {
                    val rx = ((i * 193 + 37) % 1000) / 1000f
                    val ry = ((i * 317 + 71) % 1000) / 1000f
                    val radius = if (i % 7 == 0) 2.2.dp.toPx() else if (i % 3 == 0) 1.4.dp.toPx() else 0.9.dp.toPx()
                    val starAlpha = opacity * (0.28f + (i % 5) * 0.14f)
                    drawCircle(
                        color = Color(0xFFE2E8F0).copy(alpha = starAlpha.coerceIn(0.04f, 0.9f)),
                        radius = radius,
                        center = Offset(rx * size.width, ry * size.height)
                    )
                }
            }
            BackgroundTexturePreset.PAPER -> {
                val step = 18.dp.toPx()
                var y = 0f
                var row = 0
                while (y < size.height) {
                    val lineAlpha = opacity * if (row % 2 == 0) 0.16f else 0.08f
                    drawLine(
                        color = tint.copy(alpha = lineAlpha.coerceIn(0.02f, 0.45f)),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                    row++
                }
                for (i in 0 until 90) {
                    val rx = ((i * 257 + 19) % 1000) / 1000f
                    val ry = ((i * 421 + 53) % 1000) / 1000f
                    drawCircle(
                        color = tint.copy(alpha = (opacity * 0.18f).coerceIn(0.02f, 0.35f)),
                        radius = 1.dp.toPx(),
                        center = Offset(rx * size.width, ry * size.height)
                    )
                }
            }
            BackgroundTexturePreset.LINEN -> {
                val gap = 14.dp.toPx()
                val weaveAlpha = (opacity * 0.22f).coerceIn(0.03f, 0.45f)
                var x = 0f
                while (x < size.width) {
                    drawLine(tint.copy(alpha = weaveAlpha), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += gap
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(tint.copy(alpha = weaveAlpha * 0.8f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += gap
                }
            }
            BackgroundTexturePreset.PARCHMENT_GRAIN -> {
                val warm = if (isDark) Color(0xFFD6B98C) else Color(0xFF8C6239)
                for (i in 0 until 85) {
                    val rx = ((i * 149 + 41) % 1000) / 1000f
                    val ry = ((i * 283 + 89) % 1000) / 1000f
                    val radius = (2f + (i % 6) * 2.5f).dp.toPx()
                    drawCircle(
                        color = warm.copy(alpha = (opacity * 0.14f).coerceIn(0.02f, 0.35f)),
                        radius = radius,
                        center = Offset(rx * size.width, ry * size.height)
                    )
                }
            }
            BackgroundTexturePreset.SLATE_MIST -> {
                val mist = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                val bandCount = 6
                val bandH = size.height / bandCount
                for (i in 0 until bandCount) {
                    drawRect(
                        color = mist.copy(alpha = (opacity * (0.06f + (i % 3) * 0.04f)).coerceIn(0.02f, 0.3f)),
                        topLeft = Offset(0f, i * bandH),
                        size = Size(size.width, bandH * 0.65f)
                    )
                }
            }
            BackgroundTexturePreset.NONE,
            BackgroundTexturePreset.CUSTOM -> Unit
        }
    }
}
