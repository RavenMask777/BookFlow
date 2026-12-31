package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.view.textservice.SpellCheckerSession
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bookflow.core.book.AiSharePromptBuilder
import app.bookflow.core.book.AiSharePromptPreset
import app.bookflow.core.model.BundledFontFamily
import app.bookflow.reader.ChapterSharePreview
import app.bookflow.reader.data.computeAnchoredBubblePlacement
import app.bookflow.reader.webview.SelectionBounds
import app.bookflow.reader.data.AnnotationRecord
import app.bookflow.reader.data.ChapterShareFormat
import app.bookflow.reader.data.ExternalAppTarget
import app.bookflow.reader.data.ExternalShareHelper
import app.bookflow.reader.data.ExternalTargetCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import app.bookflow.reader.data.HighlightStyle
import app.bookflow.reader.data.LocalBookRecord
import app.bookflow.reader.data.hexToHsv
import app.bookflow.reader.data.hsvToHex
import app.bookflow.reader.data.normalizeHex
import app.bookflow.reader.data.parseHexColorInt
import app.bookflow.reader.style.BundledFontCatalog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast

@Composable
fun HsvColorPickerDialog(
    title: String,
    initialHex: String,
    palette: ResolvedUiPalette,
    onApplyHex: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHsv = remember(initialHex) { hexToHsv(initialHex) }
    var hue by remember(initialHex) { mutableFloatStateOf(initialHsv.first) }
    var sat by remember(initialHex) { mutableFloatStateOf(initialHsv.second) }
    var value by remember(initialHex) { mutableFloatStateOf(initialHsv.third) }
    var hexDraft by remember(initialHex) { mutableStateOf(normalizeHex(initialHex, "#38BDF8")) }

    val currentHex = hsvToHex(hue, sat, value)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(parseHexColorInt(currentHex)))
                        )
                        Text(currentHex, color = palette.primary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                // 2D Saturation / Value Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                sat = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                value = (1f - pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                                hexDraft = hsvToHex(hue, sat, value)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                value = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                hexDraft = hsvToHex(hue, sat, value)
                            }
                        }
                ) {
                    val pureHueColor = Color(parseHexColorInt(hsvToHex(hue, 1f, 1f)))
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.White, pureHueColor)
                        )
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black)
                        )
                    )
                    val cx = sat * size.width
                    val cy = (1f - value) * size.height
                    drawCircle(
                        color = Color.White,
                        radius = 8.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                // Hue Spectrum Bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                                hexDraft = hsvToHex(hue, sat, value)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                                hexDraft = hsvToHex(hue, sat, value)
                            }
                        }
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFF0000),
                                Color(0xFFFFFF00),
                                Color(0xFF00FF00),
                                Color(0xFF00FFFF),
                                Color(0xFF0000FF),
                                Color(0xFFFF00FF),
                                Color(0xFFFF0000)
                            )
                        )
                    )
                    val hx = (hue / 360f) * size.width
                    drawRect(
                        color = Color.White,
                        topLeft = Offset((hx - 2.dp.toPx()).coerceAtLeast(0f), 0f),
                        size = Size(4.dp.toPx(), size.height)
                    )
                }

                // Hex input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Hex Code", color = palette.textMuted, fontSize = 12.sp)
                    Surface(
                        color = palette.surfaceInput,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        BasicTextField(
                            value = hexDraft,
                            onValueChange = { raw ->
                                hexDraft = raw.take(7)
                                val parsed = normalizeHex(raw, "")
                                if (parsed.isNotEmpty()) {
                                    val hsv = hexToHsv(parsed)
                                    hue = hsv.first
                                    sat = hsv.second
                                    value = hsv.third
                                }
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.width(100.dp).padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceCard,
                            contentColor = palette.textMuted
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onApplyHex(currentHex) },
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Color", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun NoteEditorDialog(
    initialQuote: String,
    initialNote: String,
    initialColorHex: String,
    initialStyle: HighlightStyle,
    isExisting: Boolean,
    palette: ResolvedUiPalette,
    onSave: (colorHex: String, style: HighlightStyle, note: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var noteText by remember(initialNote) { mutableStateOf(initialNote) }
    var colorHex by remember(initialColorHex) { mutableStateOf(initialColorHex) }
    var style by remember(initialStyle) { mutableStateOf(initialStyle) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (isExisting) "Edit Highlight & Note" else "Add Note & Highlight", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Surface(
                    color = palette.surfaceCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(parseHexColorInt(colorHex)).copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "\"$initialQuote\"",
                        color = palette.text,
                        fontSize = 12.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("#FACC15", "#38BDF8", "#34D399", "#FB7185", "#C084FC", "#FB923C").forEach { sw ->
                        val sel = colorHex.equals(sw, ignoreCase = true)
                        Surface(
                            onClick = { colorHex = sw },
                            color = Color(parseHexColorInt(sw)),
                            shape = CircleShape,
                            border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) palette.text else palette.border),
                            modifier = Modifier.size(24.dp)
                        ) {}
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HighlightStyle.entries.forEach { st ->
                        val sel = style == st
                        Surface(
                            onClick = { style = st },
                            color = if (sel) palette.primarySoft else palette.surfaceInput,
                            shape = RoundedCornerShape(8.dp),
                            border = if (sel) BorderStroke(1.dp, palette.primaryBorder) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(st.label, color = if (sel) palette.primary else palette.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                        }
                    }
                }

                Surface(
                    color = palette.surfaceInput,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp, max = 140.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        if (noteText.isEmpty()) {
                            Text("Write your thoughts or study note (optional)...", color = palette.textMuted, fontSize = 12.sp)
                        }
                        BasicTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            textStyle = TextStyle(color = palette.text, fontSize = 12.5.sp),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onDelete != null) {
                        Button(
                            onClick = onDelete,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.dangerContainer,
                                contentColor = palette.dangerText
                            )
                        ) {
                            Text("Delete", fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceCard,
                            contentColor = palette.textMuted
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onSave(colorHex, style, noteText.trim()) },
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun QuoteShareModal(
    quote: String,
    bookTitle: String,
    author: String,
    chapterTitle: String,
    bgHex: String,
    textHex: String,
    accentHex: String,
    palette: ResolvedUiPalette,
    onSaveQuoteCard: () -> Unit,
    onShareText: () -> Unit,
    onDismiss: () -> Unit
) {
    val cardBg = Color(parseHexColorInt(bgHex))
    val cardFg = Color(parseHexColorInt(textHex))
    val cardAcc = Color(parseHexColorInt(accentHex))

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Share Reading Quote", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                        }
                    }
                }

                // Styled Quote Card Preview
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, cardAcc.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.width(32.dp).height(3.dp).background(cardAcc))
                        Text(
                            text = "\"$quote\"",
                            color = cardFg,
                            fontSize = 15.sp,
                            lineHeight = 23.sp
                        )
                        HorizontalDivider(color = cardAcc.copy(alpha = 0.3f))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(bookTitle, color = cardAcc, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$author · $chapterTitle", color = cardFg.copy(alpha = 0.72f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSaveQuoteCard,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceCard,
                            contentColor = palette.text
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        BfImageIcon(tint = palette.text, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Card PNG", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onShareText,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        BfShareIcon(tint = palette.onPrimary, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Text", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun NotePopupModal(
    annotation: AnnotationRecord,
    palette: ResolvedUiPalette,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val swatchColor = Color(parseHexColorInt(annotation.colorHex))
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier.fillMaxWidth(0.90f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                        )
                        Column {
                            Text(
                                text = "Highlight & Note",
                                color = palette.text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${annotation.chapterTitle} · p.${annotation.pageIndex + 1}",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 14.dp)
                        }
                    }
                }

                Surface(
                    color = palette.surfaceCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, swatchColor.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${annotation.quoteExact}\"",
                        color = palette.text,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (annotation.note.isNotBlank()) {
                    Surface(
                        color = palette.surfaceInput,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        Text(
                            text = annotation.note,
                            color = palette.text,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    Text(
                        text = "No written note yet. Tap Edit Note to add your thoughts.",
                        color = palette.textMuted,
                        fontSize = 12.sp
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDelete,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.dangerContainer,
                            contentColor = palette.dangerText
                        )
                    ) {
                        Text("Delete", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceCard,
                            contentColor = palette.textMuted
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onEdit,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Edit Note", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun AnchoredFootnoteOverlay(
    label: String,
    bodyText: String,
    anchorBounds: SelectionBounds?,
    containerWidthPx: Float,
    containerHeightPx: Float,
    onJumpToSource: () -> Unit,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    val edgePadPx = with(density) { 12.dp.toPx() }
    val anchorGapPx = with(density) { 4.dp.toPx() }
    val cornerRadiusPx = with(density) { 10.dp.toPx() }
    val arrowWidthPx = with(density) { 18.dp.toPx() }
    val arrowHeightPx = with(density) { 10.dp.toPx() }
    val maxCardWidthPx = with(density) { 420.dp.toPx() }
    val targetBubbleWidthPx = (containerWidthPx - edgePadPx * 2f).coerceIn(160f, maxCardWidthPx)

    var measuredWidthPx by remember(label, bodyText, anchorBounds) { mutableIntStateOf(0) }
    var measuredHeightPx by remember(label, bodyText, anchorBounds) { mutableIntStateOf(0) }
    val isMeasured = measuredWidthPx > 0 && measuredHeightPx > 0
    val estW = if (measuredWidthPx > 0) measuredWidthPx.toFloat() else targetBubbleWidthPx
    val estH = if (measuredHeightPx > 0) measuredHeightPx.toFloat() else with(density) { 170.dp.toPx() }

    val placement = computeAnchoredBubblePlacement(
        anchorLeftRatio = anchorBounds?.left,
        anchorTopRatio = anchorBounds?.top,
        anchorRightRatio = anchorBounds?.right,
        anchorBottomRatio = anchorBounds?.bottom,
        containerWidthPx = containerWidthPx,
        containerHeightPx = containerHeightPx,
        bubbleWidthPx = estW,
        bubbleHeightPx = estH,
        edgePadPx = edgePadPx,
        anchorGapPx = anchorGapPx,
        cornerRadiusPx = cornerRadiusPx,
        arrowHalfWidthPx = arrowWidthPx * 0.5f
    )

    val bubbleShape = remember(
        placement.arrowAtBottom,
        placement.arrowCenterXInBubblePx,
        placement.showArrow,
        cornerRadiusPx,
        arrowWidthPx,
        arrowHeightPx
    ) {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val ah = if (placement.showArrow) arrowHeightPx.coerceAtMost(h * 0.25f) else 0f
            val bodyH = (h - ah).coerceAtLeast(1f)
            val r = cornerRadiusPx.coerceAtMost(minOf(w, bodyH) * 0.5f)
            val halfAw = arrowWidthPx * 0.5f
            val ax = placement.arrowCenterXInBubblePx.coerceIn(
                (r + halfAw).coerceAtMost(w * 0.5f),
                (w - r - halfAw).coerceAtLeast(w * 0.5f)
            )
            if (placement.arrowAtBottom || !placement.showArrow) {
                moveTo(r, 0f)
                lineTo(w - r, 0f)
                arcTo(Rect(w - 2f * r, 0f, w, 2f * r), -90f, 90f, false)
                lineTo(w, bodyH - r)
                arcTo(Rect(w - 2f * r, bodyH - 2f * r, w, bodyH), 0f, 90f, false)
                if (placement.showArrow && ah > 0f) {
                    lineTo(ax + halfAw, bodyH)
                    lineTo(ax, h)
                    lineTo(ax - halfAw, bodyH)
                }
                lineTo(r, bodyH)
                arcTo(Rect(0f, bodyH - 2f * r, 2f * r, bodyH), 90f, 90f, false)
                lineTo(0f, r)
                arcTo(Rect(0f, 0f, 2f * r, 2f * r), 180f, 90f, false)
                close()
            } else {
                moveTo(r, ah)
                lineTo(ax - halfAw, ah)
                lineTo(ax, 0f)
                lineTo(ax + halfAw, ah)
                lineTo(w - r, ah)
                arcTo(Rect(w - 2f * r, ah, w, ah + 2f * r), -90f, 90f, false)
                lineTo(w, h - r)
                arcTo(Rect(w - 2f * r, h - 2f * r, w, h), 0f, 90f, false)
                lineTo(r, h)
                arcTo(Rect(0f, h - 2f * r, 2f * r, h), 90f, 90f, false)
                lineTo(0f, ah + r)
                arcTo(Rect(0f, ah, 2f * r, ah + 2f * r), 180f, 90f, false)
                close()
            }
        }
    }

    val noteBg = Color(0xFFF3E288)
    val noteBorder = Color(0xFFCBB85E)
    val noteText = Color(0xFF1A1814)
    val noteAction = Color(0xFF3F51B5)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(onDismiss) {
                detectTapGestures(onTap = { onDismiss() })
            }
    ) {
        Surface(
            color = noteBg,
            shape = bubbleShape,
            border = BorderStroke(1.dp, noteBorder),
            shadowElevation = if (isMeasured) 10.dp else 0.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(placement.offsetX, placement.offsetY) }
                .width(with(density) { targetBubbleWidthPx.toDp() })
                .graphicsLayer { alpha = if (isMeasured) 1f else 0f }
                .onSizeChanged { sz ->
                    if (sz.width > 0) measuredWidthPx = sz.width
                    if (sz.height > 0) measuredHeightPx = sz.height
                }
                .pointerInput(Unit) {
                    detectTapGestures { /* Consume taps inside bubble so scrim doesn't dismiss */ }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = if (placement.showArrow && !placement.arrowAtBottom) 10.dp else 0.dp,
                        bottom = if (placement.showArrow && placement.arrowAtBottom) 10.dp else 0.dp
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label.ifBlank { "Footnote" },
                        color = noteText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "OPEN",
                        color = noteAction,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onJumpToSource)
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = bodyText.ifBlank { "No inline preview available for this reference." },
                        color = noteText,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp
                    )
                }
            }
        }
    }
}

@Composable
fun DictionaryLookupDialog(
    term: String,
    chapterOccurrences: Int,
    preferredAppLabel: String,
    palette: ResolvedUiPalette,
    onSearchInBook: () -> Unit,
    onAddGlossary: () -> Unit,
    onLaunchExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val cleaned = term.trim()
    val wordCount = if (cleaned.isEmpty()) {
        0
    } else {
        var count = 1
        var inSpace = false
        for (i in cleaned.indices) {
            val isSpace = cleaned[i].isWhitespace()
            if (isSpace) {
                inSpace = true
            } else if (inSpace) {
                count++
                inSpace = false
            }
        }
        count
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier.fillMaxWidth(0.90f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BfDictionaryIcon(tint = palette.primary, size = 18.dp)
                        Text("Offline Term Lookup", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 14.dp)
                        }
                    }
                }
                HorizontalDivider(color = palette.border)
                Text("\"$cleaned\"", color = palette.primary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "$wordCount ${if (wordCount == 1) "word" else "words"} · ${cleaned.length} chars · $chapterOccurrences match${if (chapterOccurrences == 1) "" else "es"} in current chapter",
                    color = palette.textMuted,
                    fontSize = 12.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSearchInBook,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BfSearchIcon(tint = palette.onPrimary, size = 15.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Find All Occurrences in Book", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onAddGlossary,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceCard,
                            contentColor = palette.text
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Replace Term via Glossary", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onLaunchExternal,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primarySoft,
                            contentColor = palette.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send to $preferredAppLabel", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun FontLicensesDialog(
    fontManifest: List<BundledFontFamily>,
    palette: ResolvedUiPalette,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var selectedFamily by remember { mutableStateOf<BundledFontFamily?>(null) }

    val activeFam = selectedFamily
    if (activeFam != null) {
        val text = remember(activeFam.id) { BundledFontCatalog.readLicenseText(ctx, activeFam) }
        AlertDialog(
            onDismissRequest = { selectedFamily = null },
            containerColor = palette.surface,
            titleContentColor = palette.text,
            textContentColor = palette.textMuted,
            title = { Text("${activeFam.familyName} (${activeFam.licenseId})") },
            text = {
                Text(
                    text = text,
                    fontSize = 12.sp,
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = { selectedFamily = null }) {
                    Text("Back", color = palette.primary)
                }
            }
        )
        return
    }

    val totalKb = fontManifest.sumOf { fam -> fam.woff2Files.sumOf { it.bytes } } / 1024
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.text,
        textContentColor = palette.textMuted,
        title = { Text("Bundled Offline Fonts (${fontManifest.size} OFL-1.1 · $totalKb KB)") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(fontManifest) { fam ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedFamily = fam }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fam.familyName, color = palette.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${fam.category} · ${fam.sourcePackage}", color = palette.textMuted, fontSize = 12.sp)
                        }
                        Text("OFL-1.1", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = palette.border)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.primary)
            }
        }
    )
}

@Composable
fun RemoveBookConfirmDialog(
    book: LocalBookRecord,
    palette: ResolvedUiPalette,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.text,
        textContentColor = palette.textMuted,
        title = { Text("Remove from Library?") },
        text = {
            Text(
                "Remove \"${book.title}\" from your library?${if (book.isBuiltInCorpus) " You can reload built-in test books anytime from the drawer." else " The imported EPUB copy in app storage will also be removed."}",
                fontSize = 13.sp
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White)
            ) {
                Text("Remove")
            }
        }
    )
}

private fun friendlyErrorSummary(raw: String): String {
    val firstLine = raw.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    val lower = raw.lowercase()
    return when {
        "zipbomb" in lower || "decompression cap" in lower || "compression ratio" in lower ->
            "This book contains a file that is too large to open safely."
        "exceeds" in lower && "mb limit" in lower ->
            firstLine.substringAfter(": ").ifBlank { "The selected file is too large to import." }
        "filenotfound" in lower || "no such file" in lower ->
            "A needed file could not be found. It may have been moved or deleted."
        "permission" in lower || "securityexception" in lower ->
            "BookFlow doesn't have permission to read or write that file."
        "json" in lower && ("backup" in lower || "end of input" in lower || "value" in lower) ->
            "That file doesn't look like a valid BookFlow backup."
        "outofmemory" in lower ->
            "Your device ran low on memory while handling this file."
        else ->
            "Something went wrong while completing that action. You can copy the details below if you want to report it."
    }
}

@Composable
fun ErrorDetailDialog(
    title: String,
    details: String,
    palette: ResolvedUiPalette,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showDetails by remember(details) { mutableStateOf(false) }
    val summary = remember(details) { friendlyErrorSummary(details) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.text,
        textContentColor = palette.textMuted,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = summary,
                    color = palette.text,
                    fontSize = 13.5.sp
                )
                TextButton(
                    onClick = { showDetails = !showDetails },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showDetails) "Hide technical details" else "Show technical details",
                        color = palette.primary,
                        fontSize = 12.sp
                    )
                }
                if (showDetails) {
                    Text(
                        text = details,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("BookFlow Error Details", details))
                Toast.makeText(context, "Error details copied", Toast.LENGTH_SHORT).show()
            }) {
                Text("Copy details", color = palette.textMuted)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.primary)
            }
        }
    )
}

enum class ShareSheetMode {
    SELECTION,
    CHAPTER_TXT,
    CHAPTER_MD,
    CHAPTER_HTML
}

@Composable
fun ShareTextSheetDialog(
    selectedText: String,
    palette: ResolvedUiPalette,
    bookTitle: String? = null,
    chapterTitle: String? = null,
    initialMode: ShareSheetMode = ShareSheetMode.SELECTION,
    initialPromptPresetId: String = "none",
    initialCustomPrompt: String = "",
    initialCopyPromptOnFile: Boolean = true,
    onPromptPrefsChanged: (presetId: String, customPrompt: String, copyPromptOnFile: Boolean) -> Unit = { _, _, _ -> },
    onLoadChapterPreview: (suspend (ChapterShareFormat) -> ChapterSharePreview?)? = null,
    onCopyChapterWithPrompt: ((ChapterShareFormat, AiSharePromptPreset, String) -> Unit)? = null,
    onLaunchTarget: (ExternalAppTarget) -> Unit,
    onLaunchTargetWithText: ((ExternalAppTarget, String) -> Unit)? = null,
    onOpenQuoteCard: () -> Unit,
    onSystemShare: () -> Unit,
    onSystemShareWithText: ((String) -> Unit)? = null,
    onLaunchFileTarget: ((ChapterShareFormat, ExternalAppTarget) -> Unit)? = null,
    onLaunchFileTargetWithPrompt: ((ChapterShareFormat, ExternalAppTarget, String?, Boolean) -> Unit)? = null,
    onSystemShareChapterFile: ((ChapterShareFormat) -> Unit)? = null,
    onSystemShareChapterFileWithPrompt: ((ChapterShareFormat, String?, Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var promptPreset by remember(initialPromptPresetId) {
        mutableStateOf(AiSharePromptPreset.fromId(initialPromptPresetId))
    }
    var customPrompt by remember(initialCustomPrompt) { mutableStateOf(initialCustomPrompt) }
    var copyPromptOnFile by remember(initialCopyPromptOnFile) { mutableStateOf(initialCopyPromptOnFile) }

    val supportsChapterShare = onLaunchFileTarget != null ||
        onLaunchFileTargetWithPrompt != null ||
        onSystemShareChapterFile != null ||
        onSystemShareChapterFileWithPrompt != null

    val activeFormat = when (mode) {
        ShareSheetMode.CHAPTER_MD -> ChapterShareFormat.MARKDOWN
        ShareSheetMode.CHAPTER_HTML -> ChapterShareFormat.HTML
        else -> ChapterShareFormat.TXT
    }

    var targets by remember { mutableStateOf<List<ExternalAppTarget>>(emptyList()) }
    var targetsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        targets = withContext(Dispatchers.IO) { ExternalShareHelper.discoverTargets(ctx) }
        targetsLoaded = true
    }

    val aiTargets = remember(targets) {
        targets.filter { it.category == ExternalTargetCategory.AI_ASSISTANT }
    }
    val browserTargets = remember(targets) {
        targets.filter { it.category == ExternalTargetCategory.BROWSER }
    }
    val otherTargets = remember(targets) {
        targets.filter { it.category == ExternalTargetCategory.OTHER_SHARE_APP }
    }

    var fileTargets by remember(activeFormat) { mutableStateOf<List<ExternalAppTarget>>(emptyList()) }
    var fileTargetsLoaded by remember(activeFormat) { mutableStateOf(false) }
    LaunchedEffect(mode, activeFormat) {
        if (mode == ShareSheetMode.SELECTION) {
            fileTargetsLoaded = true
        } else {
            fileTargetsLoaded = false
            fileTargets = withContext(Dispatchers.IO) {
                ExternalShareHelper.discoverFileShareTargets(ctx, activeFormat.mimeType)
            }
            fileTargetsLoaded = true
        }
    }
    val fileAiTargets = remember(fileTargets) {
        fileTargets.filter { it.category == ExternalTargetCategory.AI_ASSISTANT }
    }
    val fileOtherTargets = remember(fileTargets) {
        fileTargets.filter { it.category != ExternalTargetCategory.AI_ASSISTANT }
    }

    var chapterPreview by remember(activeFormat) { mutableStateOf<ChapterSharePreview?>(null) }
    var isLoadingPreview by remember(activeFormat) { mutableStateOf(false) }
    LaunchedEffect(mode, activeFormat, onLoadChapterPreview) {
        if (mode != ShareSheetMode.SELECTION && onLoadChapterPreview != null) {
            isLoadingPreview = true
            chapterPreview = onLoadChapterPreview(activeFormat)
            isLoadingPreview = false
        }
    }

    val selectionPayload = remember(selectedText, promptPreset, customPrompt, bookTitle, chapterTitle) {
        AiSharePromptBuilder.buildSelectionPayload(
            selectedText = selectedText,
            preset = promptPreset,
            customPrompt = customPrompt,
            bookTitle = bookTitle,
            chapterTitle = chapterTitle
        )
    }
    val chapterPromptText = remember(promptPreset, customPrompt, bookTitle, chapterTitle) {
        AiSharePromptBuilder.buildChapterPromptText(
            preset = promptPreset,
            customPrompt = customPrompt,
            bookTitle = bookTitle,
            chapterTitle = chapterTitle
        ).ifBlank { null }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BfShareIcon(tint = palette.primary, size = 18.dp)
                        Text(
                            if (mode == ShareSheetMode.SELECTION) "Share & Search" else "Share Chapter File",
                            color = palette.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                        }
                    }
                }
                if (supportsChapterShare) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ShareSheetMode.SELECTION to "Text",
                            ShareSheetMode.CHAPTER_TXT to ".txt",
                            ShareSheetMode.CHAPTER_MD to ".md",
                            ShareSheetMode.CHAPTER_HTML to ".html"
                        ).forEach { (tabMode, label) ->
                            val selected = mode == tabMode
                            Surface(
                                onClick = { mode = tabMode },
                                color = if (selected) palette.primarySoft else palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = if (selected) BorderStroke(1.dp, palette.primaryBorder) else null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.primary else palette.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (mode == ShareSheetMode.SELECTION) {
                        Surface(
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "\"${selectedText.trim()}\"",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        AiSharePromptSelector(
                            selectedPreset = promptPreset,
                            customPrompt = customPrompt,
                            isChapterMode = false,
                            copyPromptOnFile = copyPromptOnFile,
                            palette = palette,
                            onSelectPreset = { next ->
                                promptPreset = next
                                onPromptPrefsChanged(next.id, customPrompt, copyPromptOnFile)
                            },
                            onCustomPromptChange = { next ->
                                customPrompt = next
                                onPromptPrefsChanged(promptPreset.id, next, copyPromptOnFile)
                            },
                            onCopyPromptOnFileChange = { next ->
                                copyPromptOnFile = next
                                onPromptPrefsChanged(promptPreset.id, customPrompt, next)
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (onSystemShareWithText != null) {
                                        onSystemShareWithText(selectionPayload)
                                    } else {
                                        onSystemShare()
                                    }
                                },
                                shape = RoundedCornerShape(palette.buttonRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                BfShareIcon(tint = palette.onPrimary, size = 14.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("System Share", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = onOpenQuoteCard,
                                shape = RoundedCornerShape(palette.buttonRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.surfaceCard,
                                    contentColor = palette.text
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                BfImageIcon(tint = palette.text, size = 14.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Quote Card", fontSize = 12.sp)
                            }
                        }

                        if (!targetsLoaded) {
                            Text("Finding installed apps…", color = palette.textMuted, fontSize = 12.sp)
                        }

                        if (aiTargets.isNotEmpty()) {
                            SectionLabelText("Ask AI", palette)
                            OpaqueSectionCard(palette = palette) {
                                Column {
                                    aiTargets.forEachIndexed { idx, target ->
                                        ShareAppTargetRow(
                                            target = target,
                                            subtitle = if (promptPreset != AiSharePromptPreset.NONE) {
                                                "Send with ${promptPreset.label} prompt to ${target.appLabel}"
                                            } else {
                                                "Send selection to ${target.appLabel}"
                                            },
                                            palette = palette,
                                            onClick = {
                                                if (onLaunchTargetWithText != null) {
                                                    onLaunchTargetWithText(target, selectionPayload)
                                                } else {
                                                    onLaunchTarget(target)
                                                }
                                            }
                                        )
                                        if (idx < aiTargets.lastIndex) {
                                            HorizontalDivider(color = palette.border)
                                        }
                                    }
                                }
                            }
                        }

                        if (browserTargets.isNotEmpty()) {
                            SectionLabelText("Search in Browser", palette)
                            OpaqueSectionCard(palette = palette) {
                                Column {
                                    browserTargets.forEachIndexed { idx, target ->
                                        ShareAppTargetRow(
                                            target = target,
                                            subtitle = "Open web search in ${target.appLabel}",
                                            palette = palette,
                                            onClick = { onLaunchTarget(target) }
                                        )
                                        if (idx < browserTargets.lastIndex) {
                                            HorizontalDivider(color = palette.border)
                                        }
                                    }
                                }
                            }
                        }

                        if (otherTargets.isNotEmpty()) {
                            SectionLabelText("Installed Share Apps", palette)
                            OpaqueSectionCard(palette = palette) {
                                Column {
                                    otherTargets.forEachIndexed { idx, target ->
                                        ShareAppTargetRow(
                                            target = target,
                                            subtitle = target.packageName,
                                            palette = palette,
                                            onClick = {
                                                if (onLaunchTargetWithText != null) {
                                                    onLaunchTargetWithText(target, selectionPayload)
                                                } else {
                                                    onLaunchTarget(target)
                                                }
                                            }
                                        )
                                        if (idx < otherTargets.lastIndex) {
                                            HorizontalDivider(color = palette.border)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        ChapterSharePreviewCard(
                            chapterTitle = chapterTitle,
                            format = activeFormat,
                            preview = chapterPreview,
                            isLoading = isLoadingPreview,
                            palette = palette
                        )

                        AiSharePromptSelector(
                            selectedPreset = promptPreset,
                            customPrompt = customPrompt,
                            isChapterMode = true,
                            copyPromptOnFile = copyPromptOnFile,
                            palette = palette,
                            onSelectPreset = { next ->
                                promptPreset = next
                                onPromptPrefsChanged(next.id, customPrompt, copyPromptOnFile)
                            },
                            onCustomPromptChange = { next ->
                                customPrompt = next
                                onPromptPrefsChanged(promptPreset.id, next, copyPromptOnFile)
                            },
                            onCopyPromptOnFileChange = { next ->
                                copyPromptOnFile = next
                                onPromptPrefsChanged(promptPreset.id, customPrompt, next)
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onSystemShareChapterFile != null || onSystemShareChapterFileWithPrompt != null) {
                                Button(
                                    onClick = {
                                        if (onSystemShareChapterFileWithPrompt != null) {
                                            onSystemShareChapterFileWithPrompt(activeFormat, chapterPromptText, copyPromptOnFile)
                                        } else {
                                            onSystemShareChapterFile?.invoke(activeFormat)
                                        }
                                    },
                                    shape = RoundedCornerShape(palette.buttonRadius),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    BfUploadIcon(tint = palette.onPrimary, size = 14.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Share .${activeFormat.extension}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (onCopyChapterWithPrompt != null) {
                                Button(
                                    onClick = { onCopyChapterWithPrompt(activeFormat, promptPreset, customPrompt) },
                                    shape = RoundedCornerShape(palette.buttonRadius),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.surfaceCard,
                                        contentColor = palette.text
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        if (promptPreset != AiSharePromptPreset.NONE) "Copy + Prompt" else "Copy Chapter",
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (!fileTargetsLoaded) {
                            Text("Finding apps that accept .${activeFormat.extension} files…", color = palette.textMuted, fontSize = 12.sp)
                        }

                        if (fileAiTargets.isNotEmpty() && (onLaunchFileTarget != null || onLaunchFileTargetWithPrompt != null)) {
                            SectionLabelText("Send Chapter to AI App", palette)
                            OpaqueSectionCard(palette = palette) {
                                Column {
                                    fileAiTargets.forEachIndexed { idx, target ->
                                        ShareAppTargetRow(
                                            target = target,
                                            subtitle = if (chapterPromptText != null) {
                                                "Attach .${activeFormat.extension} + ${promptPreset.label} prompt"
                                            } else {
                                                "Attach .${activeFormat.extension} chapter file in ${target.appLabel}"
                                            },
                                            palette = palette,
                                            onClick = {
                                                if (onLaunchFileTargetWithPrompt != null) {
                                                    onLaunchFileTargetWithPrompt(activeFormat, target, chapterPromptText, copyPromptOnFile)
                                                } else {
                                                    onLaunchFileTarget?.invoke(activeFormat, target)
                                                }
                                            }
                                        )
                                        if (idx < fileAiTargets.lastIndex) {
                                            HorizontalDivider(color = palette.border)
                                        }
                                    }
                                }
                            }
                        }

                        if (fileOtherTargets.isNotEmpty() && (onLaunchFileTarget != null || onLaunchFileTargetWithPrompt != null)) {
                            SectionLabelText("Other File Share Apps", palette)
                            OpaqueSectionCard(palette = palette) {
                                Column {
                                    fileOtherTargets.forEachIndexed { idx, target ->
                                        ShareAppTargetRow(
                                            target = target,
                                            subtitle = target.packageName,
                                            palette = palette,
                                            onClick = {
                                                if (onLaunchFileTargetWithPrompt != null) {
                                                    onLaunchFileTargetWithPrompt(activeFormat, target, chapterPromptText, copyPromptOnFile)
                                                } else {
                                                    onLaunchFileTarget?.invoke(activeFormat, target)
                                                }
                                            }
                                        )
                                        if (idx < fileOtherTargets.lastIndex) {
                                            HorizontalDivider(color = palette.border)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParagraphEditorDialog(
    bookTitle: String,
    chapterTitle: String,
    originalText: String,
    initialEditedText: String,
    isExisting: Boolean,
    palette: ResolvedUiPalette,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var draftText by remember(originalText, initialEditedText) {
        mutableStateOf(initialEditedText.ifBlank { originalText })
    }
    var spellSuggestions by remember { mutableStateOf<List<OfflineSpellSuggestion>>(emptyList()) }
    var spellChecked by remember { mutableStateOf(false) }
    var activeSpellSession by remember { mutableStateOf<SpellCheckerSession?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeSpellSession?.close() }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 660.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isExisting) "Edit Modified Paragraph" else "Edit Whole Paragraph",
                            color = palette.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$bookTitle · $chapterTitle",
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                            BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                        }
                    }
                }

                // Original paragraph reference box (non-destructive anchor)
                Surface(
                    color = palette.surfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("ORIGINAL PARAGRAPH (UNTOUCHED)", color = palette.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Surface(
                                onClick = {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("BookFlow Original Paragraph", originalText))
                                },
                                color = palette.surfaceInput,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    "Copy Original",
                                    color = palette.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 105.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = originalText,
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("MODIFIED TEXT", color = palette.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clipText = cm.primaryClip?.takeIf { it.itemCount > 0 }
                                    ?.getItemAt(0)?.coerceToText(ctx)?.toString()
                                if (!clipText.isNullOrBlank()) {
                                    draftText = clipText.trim()
                                }
                            },
                            color = palette.primarySoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "Paste",
                                color = palette.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                runCatching { activeSpellSession?.close() }
                                activeSpellSession = runOfflineSpellCheck(ctx, draftText) { found ->
                                    spellSuggestions = found
                                    spellChecked = true
                                }
                            },
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "Spell Check",
                                color = palette.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                draftText = originalText
                                spellSuggestions = emptyList()
                                spellChecked = false
                            },
                            color = palette.surfaceCard,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "Reset",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                SpellCheckSuggestionPanel(
                    suggestions = spellSuggestions,
                    hasChecked = spellChecked,
                    palette = palette,
                    onApplySuggestion = { sug ->
                        if (sug.startIndex >= 0 && sug.endIndex <= draftText.length && sug.endIndex > sug.startIndex) {
                            val currentSlice = draftText.substring(sug.startIndex, sug.endIndex)
                            if (currentSlice == sug.original) {
                                draftText = draftText.replaceRange(sug.startIndex, sug.endIndex, sug.suggestion)
                            } else {
                                draftText = draftText.replaceFirst(sug.original, sug.suggestion)
                            }
                        } else {
                            draftText = draftText.replaceFirst(sug.original, sug.suggestion)
                        }
                        spellSuggestions = spellSuggestions.filterNot { it == sug }
                    }
                )

                Surface(
                    color = palette.surfaceInput,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.primaryBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 250.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        if (draftText.isEmpty()) {
                            Text(
                                "Paste retranslated text or edit paragraph lines here...",
                                color = palette.textMuted,
                                fontSize = 12.5.sp
                            )
                        }
                        BasicTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            textStyle = TextStyle(color = palette.text, fontSize = 13.sp, lineHeight = 19.sp),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onDelete != null) {
                        Button(
                            onClick = onDelete,
                            shape = RoundedCornerShape(palette.buttonRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.dangerContainer,
                                contentColor = palette.dangerText
                            )
                        ) {
                            Text("Revert", fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceCard,
                            contentColor = palette.textMuted
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onSave(draftText.trim()) },
                        enabled = draftText.isNotBlank(),
                        shape = RoundedCornerShape(palette.buttonRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Edit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareAppTargetRow(
    target: ExternalAppTarget,
    subtitle: String,
    palette: ResolvedUiPalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (target.iconBitmap != null) {
            Image(
                bitmap = target.iconBitmap,
                contentDescription = target.appLabel,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
            )
        } else {
            Surface(
                color = palette.primarySoft,
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = target.appLabel.take(1).uppercase(),
                        color = palette.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = target.actionLabel,
                color = palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = palette.textMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BfChevronRightIcon(tint = palette.textMuted, size = 14.dp)
    }
}

