package app.bookflow.reader.ui

import android.content.Context
import android.os.Build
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
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure WCAG 2.1 relative luminance for an sRGB ARGB color int.
 */
internal fun relativeLuminanceArgb(argb: Int): Double {
    fun channel(c: Int): Double {
        val v = (c and 0xFF) / 255.0
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    val r = channel(argb shr 16)
    val g = channel(argb shr 8)
    val b = channel(argb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

/**
 * Pure WCAG 2.1 contrast ratio between two opaque ARGB color ints (1.0 .. 21.0).
 */
internal fun contrastRatioArgb(fgArgb: Int, bgArgb: Int): Double {
    val l1 = relativeLuminanceArgb(fgArgb)
    val l2 = relativeLuminanceArgb(bgArgb)
    val bright = maxOf(l1, l2)
    val dark = minOf(l1, l2)
    return (bright + 0.05) / (dark + 0.05)
}

/**
 * Opaque sRGB interpolation returning an alpha=0xFF ARGB color so elevated Compose
 * surfaces never let their hardware drop shadow bleed through a translucent fill.
 */
internal fun blendOpaqueArgb(baseArgb: Int, overlayArgb: Int, fraction: Float): Int {
    val t = fraction.coerceIn(0f, 1f)
    val inv = 1f - t
    val r = (((baseArgb shr 16) and 0xFF) * inv + ((overlayArgb shr 16) and 0xFF) * t).roundToInt().coerceIn(0, 255)
    val g = (((baseArgb shr 8) and 0xFF) * inv + ((overlayArgb shr 8) and 0xFF) * t).roundToInt().coerceIn(0, 255)
    val b = ((baseArgb and 0xFF) * inv + (overlayArgb and 0xFF) * t).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

/**
 * Lifts accent luminance toward white (dark UI) or charcoal (light UI) until WCAG
 * contrast against [surfaceArgb] reaches [minContrast], preserving preset hue.
 */
internal fun ensureReadableAccentArgb(
    accentArgb: Int,
    surfaceArgb: Int,
    isLight: Boolean,
    minContrast: Double = if (isLight) 5.0 else 6.5
): Int {
    if (contrastRatioArgb(accentArgb, surfaceArgb) >= minContrast) return accentArgb or (0xFF shl 24)
    val target = if (isLight) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
    for (step in 1..20) {
        val candidate = blendOpaqueArgb(accentArgb, target, step * 0.05f)
        if (contrastRatioArgb(candidate, surfaceArgb) >= minContrast) return candidate
    }
    return target
}

internal fun ensureReadableOnPrimaryArgb(candidateOnPrimaryArgb: Int, primaryArgb: Int): Int {
    if (contrastRatioArgb(candidateOnPrimaryArgb, primaryArgb) >= 5.0) return candidateOnPrimaryArgb or (0xFF shl 24)
    val darkInk = 0xFF0E0E12.toInt()
    val whiteInk = 0xFFFFFFFF.toInt()
    return if (contrastRatioArgb(darkInk, primaryArgb) >= contrastRatioArgb(whiteInk, primaryArgb)) {
        darkInk
    } else {
        whiteInk
    }
}

private fun Color.toOpaqueArgbInt(): Int {
    val r = (red * 255f).roundToInt().coerceIn(0, 255)
    val g = (green * 255f).roundToInt().coerceIn(0, 255)
    val b = (blue * 255f).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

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
    val pillRadius: Dp,
    val cardElevation: Dp = 2.dp,
    val controlElevation: Dp = 1.dp,
    val cardBorder: BorderStroke? = null,
    val controlBorder: BorderStroke? = null,
    val isAmoledFloat: Boolean = false
)

val ResolvedUiPalette.dangerText: Color
    get() = if (isLight) Color(0xFFB91C1C) else Color(0xFFFCA5A5)

val ResolvedUiPalette.dangerContainer: Color
    get() = Color(blendOpaqueArgb(surfaceCard.toOpaqueArgbInt(), 0xFFDC2626.toInt(), if (isLight) 0.11f else 0.22f))

val ResolvedUiPalette.favoriteText: Color
    get() = if (isLight) Color(0xFFBE123C) else Color(0xFFFB7185)

val ResolvedUiPalette.favoriteContainer: Color
    get() = Color(blendOpaqueArgb(surfaceCard.toOpaqueArgbInt(), 0xFFF43F5E.toInt(), if (isLight) 0.12f else 0.22f))

fun resolveUiPalette(config: UiThemeConfig, context: Context? = null): ResolvedUiPalette {
    val c = config.colors
    val isAmoledFloat = config.style == UiStyleMode.AMOLED_FLOAT
    val isLight = if (isAmoledFloat) false else config.isLight
    val dynamicScheme = if (
        config.useDynamicColor && context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        if (isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
    } else null

    val rawPrimary = dynamicScheme?.primary ?: Color(parseHexColorInt(c.primary))
    val rawOnPrimary = dynamicScheme?.onPrimary ?: Color(parseHexColorInt(c.onPrimary))
    val baseBackground = dynamicScheme?.background ?: Color(parseHexColorInt(c.background))
    val baseSurface = dynamicScheme?.surfaceContainer ?: Color(parseHexColorInt(c.surface))
    val baseSurfaceCard = dynamicScheme?.surfaceContainerHigh ?: Color(parseHexColorInt(c.surfaceCard))
    val baseText = dynamicScheme?.onSurface ?: Color(parseHexColorInt(c.text))
    val baseTextMuted = dynamicScheme?.onSurfaceVariant ?: Color(parseHexColorInt(c.textMuted))
    val rawBaseBorder = dynamicScheme?.outlineVariant ?: Color(parseHexColorInt(c.border))
    // Keep interactive wells/buttons clearly distinct from cards (soft tint on light, lifted on dark).
    val inputHex = if (isLight) mixHex(c.surfaceCard, c.border, 0.36f)
    else mixHex(c.surfaceCard, "#FFFFFF", 0.11f)
    val baseSurfaceInput = dynamicScheme?.surfaceContainerHighest ?: Color(parseHexColorInt(inputHex))

    val background: Color
    val surface: Color
    val surfaceCard: Color
    val surfaceInput: Color
    val text: Color
    val textMuted: Color
    val border: Color

    if (isAmoledFloat) {
        // Pitch-black OLED ground with distinctly stepped floating panels and crisp borders.
        background = Color(0xFF000000)
        surface = Color(0xFF101016)
        surfaceCard = Color(0xFF1D1D28)
        surfaceInput = Color(0xFF313144)
        text = Color(0xFFF8F9FD)
        textMuted = Color(0xFFC5C7D8)
        border = Color(0xFF56566E)
    } else {
        background = baseBackground
        surface = baseSurface
        surfaceCard = baseSurfaceCard
        surfaceInput = baseSurfaceInput
        text = baseText
        textMuted = baseTextMuted
        // Brighten dark preset hairline borders while preserving their hue so panels/toggles stay distinct.
        border = if (isLight) rawBaseBorder else Color(blendOpaqueArgb(rawBaseBorder.toOpaqueArgbInt(), 0xFFFFFFFF.toInt(), 0.22f))
    }

    val surfaceCardArgb = surfaceCard.toOpaqueArgbInt()
    val effectivePrimaryArgb = ensureReadableAccentArgb(
        accentArgb = rawPrimary.toOpaqueArgbInt(),
        surfaceArgb = surfaceCardArgb,
        isLight = isLight
    )
    val effectiveOnPrimaryArgb = ensureReadableOnPrimaryArgb(
        candidateOnPrimaryArgb = rawOnPrimary.toOpaqueArgbInt(),
        primaryArgb = effectivePrimaryArgb
    )
    val primary = Color(effectivePrimaryArgb)
    val onPrimary = Color(effectiveOnPrimaryArgb)
    // Strictly opaque composite colors eliminate Android elevation shadow bleed inside selected surfaces.
    val primarySoft = Color(blendOpaqueArgb(surfaceCardArgb, effectivePrimaryArgb, if (isLight) 0.13f else 0.19f))
    val primaryBorder = Color(blendOpaqueArgb(surfaceCardArgb, effectivePrimaryArgb, if (isLight) 0.58f else 0.70f))

    val cardRadius = when (config.style) {
        UiStyleMode.MATERIAL_YOU, UiStyleMode.AMOLED_FLOAT -> 16.dp
        UiStyleMode.TONAL -> 12.dp
        UiStyleMode.CRISP -> 8.dp
    }
    val buttonRadius = when (config.style) {
        UiStyleMode.MATERIAL_YOU, UiStyleMode.AMOLED_FLOAT -> 12.dp
        UiStyleMode.TONAL -> 10.dp
        UiStyleMode.CRISP -> 6.dp
    }
    val pillRadius = when (config.style) {
        UiStyleMode.MATERIAL_YOU, UiStyleMode.AMOLED_FLOAT -> 999.dp
        UiStyleMode.TONAL -> 10.dp
        UiStyleMode.CRISP -> 6.dp
    }
    val cardElevation = when (config.style) {
        UiStyleMode.MATERIAL_YOU -> 3.dp
        UiStyleMode.TONAL -> 2.dp
        UiStyleMode.CRISP -> 1.dp
        UiStyleMode.AMOLED_FLOAT -> 6.dp
    }
    val controlElevation = when (config.style) {
        UiStyleMode.MATERIAL_YOU -> 1.5.dp
        UiStyleMode.TONAL -> 1.dp
        UiStyleMode.CRISP -> 0.5.dp
        UiStyleMode.AMOLED_FLOAT -> 2.dp
    }
    val borderArgb = border.toOpaqueArgbInt()
    val cardEdgeColor = if (isLight) {
        Color(blendOpaqueArgb(surfaceCardArgb, borderArgb, 0.85f))
    } else {
        Color(blendOpaqueArgb(surfaceCardArgb, borderArgb, if (isAmoledFloat) 0.90f else 0.82f))
    }
    val controlEdgeColor = if (isLight) {
        Color(blendOpaqueArgb(surfaceCardArgb, borderArgb, 0.95f))
    } else {
        Color(blendOpaqueArgb(surfaceCardArgb, borderArgb, 1.0f))
    }
    val cardBorder: BorderStroke = when (config.style) {
        UiStyleMode.MATERIAL_YOU -> BorderStroke(if (isLight) 0.75.dp else 1.dp, cardEdgeColor)
        UiStyleMode.TONAL -> BorderStroke(if (isLight) 0.75.dp else 1.dp, cardEdgeColor)
        UiStyleMode.CRISP -> BorderStroke(1.dp, border)
        UiStyleMode.AMOLED_FLOAT -> BorderStroke(1.dp, Color(0xFF4B4B63))
    }
    val controlBorder: BorderStroke = when (config.style) {
        UiStyleMode.MATERIAL_YOU, UiStyleMode.TONAL -> BorderStroke(if (isLight) 0.75.dp else 1.dp, controlEdgeColor)
        UiStyleMode.CRISP -> BorderStroke(1.dp, border)
        UiStyleMode.AMOLED_FLOAT -> BorderStroke(1.dp, Color(0xFF5D5D78))
    }
    return ResolvedUiPalette(
        primary = primary,
        onPrimary = onPrimary,
        primarySoft = primarySoft,
        primaryBorder = primaryBorder,
        background = background,
        surface = surface,
        surfaceCard = surfaceCard,
        surfaceInput = surfaceInput,
        text = text,
        textMuted = textMuted,
        border = border,
        isLight = isLight,
        style = config.style,
        cardRadius = cardRadius,
        buttonRadius = buttonRadius,
        pillRadius = pillRadius,
        cardElevation = cardElevation,
        controlElevation = controlElevation,
        cardBorder = cardBorder,
        controlBorder = controlBorder,
        isAmoledFloat = isAmoledFloat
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
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.onPrimary,
            checkedTrackColor = palette.primary,
            checkedBorderColor = palette.primary,
            uncheckedThumbColor = if (palette.isLight) Color(0xFF554E45) else Color(0xFFDCE0EE),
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
        shadowElevation = palette.cardElevation,
        border = palette.cardBorder
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun SectionLabelText(text: String, palette: ResolvedUiPalette) {
    Text(
        text = text,
        color = palette.textMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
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
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = palette.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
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
    modifier: Modifier = Modifier,
    markerFractions: List<Float> = emptyList(),
    markerColor: Color = palette.primary.copy(alpha = 0.72f),
    secondaryMarkerFractions: List<Float> = emptyList(),
    secondaryMarkerColor: Color = palette.textMuted.copy(alpha = 0.65f)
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
        val trackHeight = 4.dp.toPx()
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
        // Optional secondary (e.g. edits/notes) & primary (e.g. bookmarks) chapter tick marks
        val tickStroke = 1.6.dp.toPx()
        val secondaryHalfH = 4.2.dp.toPx()
        for (mf in secondaryMarkerFractions) {
            val mx = pad + mf.coerceIn(0f, 1f) * trackWidth
            drawLine(
                color = secondaryMarkerColor,
                start = Offset(mx, centerY - secondaryHalfH),
                end = Offset(mx, centerY + secondaryHalfH),
                strokeWidth = tickStroke
            )
        }
        val primaryHalfH = 5.4.dp.toPx()
        for (mf in markerFractions) {
            val mx = pad + mf.coerceIn(0f, 1f) * trackWidth
            drawLine(
                color = markerColor,
                start = Offset(mx, centerY - primaryHalfH),
                end = Offset(mx, centerY + primaryHalfH),
                strokeWidth = tickStroke
            )
        }
        // Clean circular thumb with crisp halo matching card surface
        drawCircle(
            color = palette.surfaceCard,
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
                fontSize = 14.sp,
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
                    fontSize = 12.sp,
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
    containerColor: Color = palette.surfaceInput,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(palette.buttonRadius),
        shadowElevation = palette.controlElevation,
        border = palette.controlBorder
    ) {
        Box(
            modifier = Modifier.width(32.dp).height(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                color = palette.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ReaderBackgroundTextureLayer(
    prefs: AppReaderPrefs,
    isDarkSurface: Boolean = prefs.isDarkReaderTheme(),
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
                    BookFlowBitmapCache.decodeSampledFile(
                        path = customPath,
                        maxDimensionPx = 1280,
                        preferRgb565 = false
                    )
                }
            }
        }
        val customBmp = bmp
        if (customBmp != null) {
            Image(
                bitmap = customBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = blurMod.fillMaxSize().alpha(opacity)
            )
        }
        return
    }

    val textureBmp by produceState<ImageBitmap?>(initialValue = null, preset, isDarkSurface, blurDp) {
        value = withContext(Dispatchers.Default) {
            val cacheKey = "preset_tex_v3:${preset.wireId}:${if (isDarkSurface) "dark" else "light"}:b$blurDp"
            PresetTextureCache.getOrCreate(cacheKey, 540, 960, blurDp) { bitmap ->
                renderPresetTextureBitmap(bitmap, preset, isDarkSurface)
            }
        }
    }

    val activeTextureBmp = textureBmp
    if (activeTextureBmp != null) {
        val effectiveAlpha = readerBackgroundTextureEffectiveAlpha(prefs, isDarkSurface)
        Image(
            bitmap = activeTextureBmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxSize()
                .alpha(effectiveAlpha)
        )
    }
}

fun readerBackgroundTextureEffectiveAlpha(
    prefs: AppReaderPrefs,
    isDarkSurface: Boolean = prefs.isDarkReaderTheme()
): Float {
    val opacity = prefs.backgroundTextureOpacity.coerceIn(0.05f, 0.85f)
    return if (prefs.backgroundTexture == BackgroundTexturePreset.CUSTOM) {
        opacity
    } else if (isDarkSurface) {
        (opacity * 1.15f).coerceIn(0.08f, 0.96f)
    } else {
        opacity
    }
}

/**
 * Looks up the already-cached raw Bitmap for the active reader background texture
 * without triggering I/O or allocation. Used during software page-turn captures.
 */
fun resolveCachedReaderBackgroundTexture(
    prefs: AppReaderPrefs,
    isDarkSurface: Boolean = prefs.isDarkReaderTheme()
): Pair<Bitmap, Float>? {
    val preset = prefs.backgroundTexture
    if (preset == BackgroundTexturePreset.NONE) return null
    val effectiveAlpha = readerBackgroundTextureEffectiveAlpha(prefs, isDarkSurface)
    if (preset == BackgroundTexturePreset.CUSTOM) {
        val customPath = prefs.customTextureImagePath?.takeIf { it.isNotBlank() } ?: return null
        val bmp = BookFlowBitmapCache.getCachedFileBitmap(
            path = customPath,
            maxDimensionPx = 1280,
            preferRgb565 = false
        ) ?: return null
        return bmp to effectiveAlpha
    }
    val blurDp = prefs.backgroundTextureBlurDp.coerceIn(0, 20)
    val cacheKey = "preset_tex_v3:${preset.wireId}:${if (isDarkSurface) "dark" else "light"}:b$blurDp"
    val raw = PresetTextureCache.getCachedRawBitmap(cacheKey) ?: return null
    return raw to effectiveAlpha
}

private object PresetTextureCache {
    private data class CachedTexture(
        val rawBitmap: Bitmap,
        val imageBitmap: ImageBitmap
    )

    private val lock = Any()
    private val cache = object : LruCache<String, CachedTexture>(2) {
        override fun sizeOf(key: String, value: CachedTexture): Int = 1
    }

    fun getCachedRawBitmap(cacheKey: String): Bitmap? {
        synchronized(lock) {
            return cache.get(cacheKey)?.rawBitmap?.takeIf { !it.isRecycled }
        }
    }

    fun getOrCreate(
        cacheKey: String,
        width: Int,
        height: Int,
        blurDp: Int,
        generator: (Bitmap) -> Unit
    ): ImageBitmap {
        synchronized(lock) {
            cache.get(cacheKey)?.let { return it.imageBitmap }
        }
        val safeW = width.coerceAtLeast(64)
        val safeH = height.coerceAtLeast(64)
        val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.RGB_565)
        generator(bmp)
        val radiusPx = (blurDp * 1.2f).roundToInt().coerceIn(0, 24)
        if (radiusPx > 0) {
            applyBoxBlur(bmp, radiusPx)
        }
        val img = bmp.asImageBitmap()
        synchronized(lock) {
            cache.put(cacheKey, CachedTexture(rawBitmap = bmp, imageBitmap = img))
        }
        return img
    }

    private fun applyBoxBlur(bitmap: Bitmap, radius: Int) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val div = radius * 2 + 1
        repeat(2) {
            for (y in 0 until h) {
                val rowOffset = y * w
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (dx in -radius..radius) {
                    val px = pixels[rowOffset + dx.coerceIn(0, w - 1)]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOffset + x] =
                        (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outPx = pixels[rowOffset + (x - radius).coerceIn(0, w - 1)]
                    val inPx = pixels[rowOffset + (x + radius + 1).coerceIn(0, w - 1)]
                    rSum += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                    gSum += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                    bSum += (inPx and 0xFF) - (outPx and 0xFF)
                }
            }
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (dy in -radius..radius) {
                    val px = temp[dy.coerceIn(0, h - 1) * w + x]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] =
                        (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outPx = temp[(y - radius).coerceIn(0, h - 1) * w + x]
                    val inPx = temp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                    rSum += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                    gSum += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                    bSum += (inPx and 0xFF) - (outPx and 0xFF)
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}

private fun renderPresetTextureBitmap(
    bitmap: android.graphics.Bitmap,
    preset: BackgroundTexturePreset,
    isDark: Boolean
) {
    val w = bitmap.width.toFloat()
    val h = bitmap.height.toFloat()
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val rng = java.util.Random(preset.ordinal * 9973L + if (isDark) 31L else 17L)

    when (preset) {
        BackgroundTexturePreset.STARRY -> {
            // Deep twilight gradient sky wash (works distinctly over dark themes and light paper themes)
            paint.shader = android.graphics.LinearGradient(
                0f, 0f, w, h,
                if (isDark) intArrayOf(0xFF0A1228.toInt(), 0xFF172554.toInt(), 0xFF090D1A.toInt())
                else intArrayOf(0xFF94A3B8.toInt(), 0xFFCBD5E1.toInt(), 0xFF64748B.toInt()),
                floatArrayOf(0f, 0.52f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)

            // Soft diagonal cosmic nebula ribbons
            val nebulaCenters = listOf(
                Triple(w * 0.28f, h * 0.26f, w * 0.55f),
                Triple(w * 0.72f, h * 0.58f, w * 0.62f),
                Triple(w * 0.35f, h * 0.82f, w * 0.45f)
            )
            nebulaCenters.forEachIndexed { idx, (cx, cy, rad) ->
                val col = when {
                    isDark && idx == 0 -> 0x6638BDF8
                    isDark && idx == 1 -> 0x55818CF8
                    isDark -> 0x44A855F7
                    idx == 0 -> 0x441E3A8A
                    idx == 1 -> 0x3D4338CA
                    else -> 0x380369A1
                }
                paint.shader = android.graphics.RadialGradient(
                    cx, cy, rad,
                    intArrayOf(col, 0x00000000),
                    null,
                    android.graphics.Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, rad, paint)
            }
            paint.shader = null

            // Subtle celestial constellation lines & star chart arcs
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeWidth = 1.4f
            paint.color = if (isDark) 0x447DD3FC else 0x441E293B
            canvas.drawCircle(w * 0.76f, h * 0.18f, w * 0.24f, paint)
            canvas.drawCircle(w * 0.76f, h * 0.18f, w * 0.36f, paint)

            val starAnchors = ArrayList<Pair<Float, Float>>(12)
            paint.style = android.graphics.Paint.Style.FILL
            for (i in 0 until 150) {
                val sx = rng.nextFloat() * w
                val sy = rng.nextFloat() * h
                if (i < 12) starAnchors.add(sx to sy)
                val r = when {
                    i % 13 == 0 -> 3.0f
                    i % 4 == 0 -> 1.8f
                    else -> 1.0f
                }
                if (i % 13 == 0) {
                    paint.color = if (isDark) 0x55BAE6FD else 0x551E3A8A
                    canvas.drawCircle(sx, sy, r * 3.2f, paint)
                }
                paint.color = if (isDark) {
                    if (i % 9 == 0) 0xFFE0F2FE.toInt() else 0xCCFFFFFF.toInt()
                } else {
                    if (i % 9 == 0) 0xFFB45309.toInt() else 0xCC0F172A.toInt()
                }
                canvas.drawCircle(sx, sy, r, paint)
            }

            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            paint.color = if (isDark) 0x4D93C5FD else 0x4D1E293B
            for (i in 0 until starAnchors.size - 1 step 2) {
                val a = starAnchors[i]
                val b = starAnchors[i + 1]
                canvas.drawLine(a.first, a.second, b.first, b.second, paint)
            }
        }

        BackgroundTexturePreset.PAPER -> {
            // Warm tactile archival book leaf with edge vignette, laid ribs & fine fibers
            paint.shader = android.graphics.RadialGradient(
                w * 0.5f, h * 0.48f, h * 0.68f,
                if (isDark) intArrayOf(0xFF332920.toInt(), 0xFF1F1812.toInt(), 0xFF0E0B08.toInt())
                else intArrayOf(0xFFFAF2E4.toInt(), 0xFFE8D8BE.toInt(), 0xFFD2BC98.toInt()),
                floatArrayOf(0f, 0.68f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            // Laid paper watermark lines (horizontal + spaced chain lines)
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            val hStep = 14f
            var y = 0f
            var row = 0
            while (y < h) {
                paint.color = if (isDark) {
                    if (row % 2 == 0) 0x33D6B98C else 0x1AD6B98C
                } else {
                    if (row % 2 == 0) 0x337C5832 else 0x1A7C5832
                }
                canvas.drawLine(0f, y, w, y, paint)
                y += hStep
                row++
            }
            paint.color = if (isDark) 0x22C4A272 else 0x247C5832
            var x = 36f
            while (x < w) {
                canvas.drawLine(x, 0f, x, h, paint)
                x += 72f
            }

            // Organic cellulose micro-fibers
            paint.strokeWidth = 1.1f
            for (i in 0 until 2400) {
                val fx = rng.nextFloat() * w
                val fy = rng.nextFloat() * h
                val len = 2f + rng.nextFloat() * 5f
                val angle = rng.nextFloat() * Math.PI.toFloat() * 2f
                val dx = kotlin.math.cos(angle) * len
                val dy = kotlin.math.sin(angle) * len
                paint.color = if (isDark) {
                    if (i % 3 == 0) 0x2EEAD8BC else 0x26090705
                } else {
                    if (i % 3 == 0) 0x366B4423 else 0x26FFFFFF
                }
                canvas.drawLine(fx, fy, fx + dx, fy + dy, paint)
            }
        }

        BackgroundTexturePreset.LINEN -> {
            // Woven cloth texture with soft radial falloff & crisp alternating warp/weft threads
            paint.shader = android.graphics.RadialGradient(
                w * 0.5f, h * 0.5f, h * 0.72f,
                if (isDark) intArrayOf(0xFF2B3442.toInt(), 0xFF19202B.toInt())
                else intArrayOf(0xFFEAE3D7.toInt(), 0xFFC7BCA9.toInt()),
                null,
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            paint.style = android.graphics.Paint.Style.STROKE
            val step = 6f
            var pos = 0f
            var idx = 0
            while (pos < w) {
                paint.strokeWidth = if (idx % 2 == 0) 1.5f else 1.0f
                paint.color = if (isDark) {
                    if (idx % 2 == 0) 0x3A94A3B8 else 0x26090D14
                } else {
                    if (idx % 2 == 0) 0x4057493A else 0x2BFFFFFF
                }
                canvas.drawLine(pos, 0f, pos, h, paint)
                pos += step
                idx++
            }
            pos = 0f
            idx = 0
            while (pos < h) {
                paint.strokeWidth = if (idx % 2 == 0) 1.5f else 1.0f
                paint.color = if (isDark) {
                    if (idx % 2 == 0) 0x33CBD5E1 else 0x24090D14
                } else {
                    if (idx % 2 == 0) 0x3B57493A else 0x26FFFFFF
                }
                canvas.drawLine(0f, pos, w, pos, paint)
                pos += step
                idx++
            }
        }

        BackgroundTexturePreset.PARCHMENT_GRAIN -> {
            // Aged vellum marbling + warm deckle border glow + organic blotches
            paint.shader = android.graphics.RadialGradient(
                w * 0.5f, h * 0.45f, h * 0.65f,
                if (isDark) intArrayOf(0xFF3E2D1C.toInt(), 0xFF23180E.toInt(), 0xFF120C06.toInt())
                else intArrayOf(0xFFF6E7C8.toInt(), 0xFFDFC18E.toInt(), 0xFFB88B52.toInt()),
                floatArrayOf(0f, 0.65f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)

            // Soft layered vellum wash clouds
            for (i in 0 until 28) {
                val cx = rng.nextFloat() * w
                val cy = rng.nextFloat() * h
                val rad = 70f + rng.nextFloat() * 140f
                val blotch = if (isDark) {
                    if (i % 2 == 0) 0x33C89B62 else 0x2E140B04
                } else {
                    if (i % 2 == 0) 0x3B8C5A2B else 0x33F9EED7
                }
                paint.shader = android.graphics.RadialGradient(
                    cx, cy, rad,
                    intArrayOf(blotch, 0x00000000),
                    null,
                    android.graphics.Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, rad, paint)
            }
            paint.shader = null
            paint.style = android.graphics.Paint.Style.FILL
            for (i in 0 until 1200) {
                val fx = rng.nextFloat() * w
                val fy = rng.nextFloat() * h
                val r = 0.8f + rng.nextFloat() * 1.8f
                paint.color = if (isDark) 0x33E3C396 else 0x3D6E4720
                canvas.drawCircle(fx, fy, r, paint)
            }
        }

        BackgroundTexturePreset.SLATE_MIST -> {
            // Atmospheric layered ridge & aurora mist waves
            paint.shader = android.graphics.LinearGradient(
                0f, 0f, 0f, h,
                if (isDark) intArrayOf(0xFF0F172A.toInt(), 0xFF1E293B.toInt(), 0xFF0B1324.toInt())
                else intArrayOf(0xFFE2E8F0.toInt(), 0xFFCBD5E1.toInt(), 0xFF94A3B8.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            val path = android.graphics.Path()
            for (layer in 0 until 5) {
                path.reset()
                val baseY = h * (0.22f + layer * 0.16f)
                path.moveTo(0f, h)
                path.lineTo(0f, baseY)
                val stepX = w / 6f
                for (k in 0..6) {
                    val px = k * stepX
                    val py = baseY + kotlin.math.sin((k + layer * 1.4f).toDouble()).toFloat() * (28f + layer * 8f)
                    path.lineTo(px, py)
                }
                path.lineTo(w, h)
                path.close()
                paint.style = android.graphics.Paint.Style.FILL
                paint.color = if (isDark) {
                    when (layer) {
                        0 -> 0x3838BDF8
                        1 -> 0x306366F1
                        2 -> 0x36475569
                        3 -> 0x3D1E293B
                        else -> 0x4D0F172A
                    }
                } else {
                    when (layer) {
                        0 -> 0x2E3B82F6
                        1 -> 0x3364748B
                        2 -> 0x3B475569
                        3 -> 0x45334155
                        else -> 0x4D1E293B
                    }
                }
                canvas.drawPath(path, paint)
            }
        }

        BackgroundTexturePreset.NONE,
        BackgroundTexturePreset.CUSTOM -> Unit
    }
}

