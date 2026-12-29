package app.bookflow.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import app.bookflow.core.epub.EpubImageRef
import app.bookflow.core.model.ImageRenderMode
import app.bookflow.core.model.computeWhiteDimCurveLut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private fun formatImageByteCount(bytes: Int): String {
    if (bytes <= 0) return "0 B"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    return String.format(Locale.US, "%.2f MB", kb / 1024.0)
}

private fun computeColorfulRatio(pixels: IntArray, width: Int, height: Int): Float {
    val stepX = max(1, width / 64)
    val stepY = max(1, height / 64)
    var total = 0
    var colorful = 0
    var y = 0
    while (y < height) {
        var x = 0
        while (x < width) {
            val c = pixels[y * width + x]
            if (AndroidColor.alpha(c) >= 20) {
                val r = AndroidColor.red(c)
                val g = AndroidColor.green(c)
                val b = AndroidColor.blue(c)
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val chroma = maxC - minC
                val sat = if (maxC == 0) 0f else chroma.toFloat() / maxC.toFloat()
                val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                total++
                if (chroma >= 24 && sat >= 0.16f && luma > 25f && luma < 245f) colorful++
            }
            x += stepX
        }
        y += stepY
    }
    return if (total == 0) 0f else colorful.toFloat() / total.toFloat()
}

private fun isTextLikeLightBgPixels(pixels: IntArray, width: Int, height: Int): Boolean {
    if (width < 4 || height < 4) return false
    val stepX = max(1, width / 64)
    val stepY = max(1, height / 64)
    val padX = max(2, (width * 0.04f).toInt())
    val padY = max(2, (height * 0.04f).toInt())
    var bN = 0
    var bW = 0
    var midC = 0
    var tot = 0
    var y = 0
    while (y < height) {
        var x = 0
        while (x < width) {
            val c = pixels[y * width + x]
            if (AndroidColor.alpha(c) >= 20) {
                val r = AndroidColor.red(c)
                val g = AndroidColor.green(c)
                val b = AndroidColor.blue(c)
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val chroma = maxC - minC
                val sat = if (maxC == 0) 0f else chroma.toFloat() / maxC.toFloat()
                val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                tot++
                if (sat > 0.22f && luma > 45f && luma < 225f) midC++
                if (x < padX || x >= width - padX || y < padY || y >= height - padY) {
                    bN++
                    if (luma >= 218f && (sat <= 0.16f || chroma <= 16)) bW++
                }
            }
            x += stepX
        }
        y += stepY
    }
    return bN > 0 && tot > 0 && (bW.toFloat() / bN) >= 0.78f && (midC.toFloat() / tot) < 0.35f
}

private fun readSoftwarePixels(source: ImageBitmap): Triple<IntArray, Int, Int> {
    val raw = source.asAndroidBitmap()
    val w = raw.width
    val h = raw.height
    val pixels = IntArray(w * h)
    val readable = if (raw.config == Bitmap.Config.HARDWARE) {
        raw.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        raw
    }
    readable.getPixels(pixels, 0, w, 0, 0, w, h)
    if (readable !== raw) readable.recycle()
    return Triple(pixels, w, h)
}

private fun applyWhiteDimPixels(pixels: IntArray, dimPercent: Int): IntArray {
    val lut = computeWhiteDimCurveLut(dimPercent)
    val out = IntArray(pixels.size)
    for (i in pixels.indices) {
        val c = pixels[i]
        val a = AndroidColor.alpha(c)
        out[i] = AndroidColor.argb(
            a,
            lut[AndroidColor.red(c)],
            lut[AndroidColor.green(c)],
            lut[AndroidColor.blue(c)]
        )
    }
    return out
}

private fun transformGalleryBitmap(
    source: ImageBitmap,
    mode: ImageRenderMode,
    dimPercent: Int,
    isDarkTheme: Boolean
): ImageBitmap {
    if (mode == ImageRenderMode.ORIGINAL) return source
    val (pixels, w, h) = readSoftwarePixels(source)
    if (w < 2 || h < 2) return source
    val outPixels = when (mode) {
        ImageRenderMode.ORIGINAL -> return source
        ImageRenderMode.DIM_WHITE -> {
            if (dimPercent <= 0) return source
            applyWhiteDimPixels(pixels, dimPercent)
        }
        ImageRenderMode.MONO_INK -> {
            val isColor = computeColorfulRatio(pixels, w, h) >= 0.08f
            if (isColor) {
                if (isDarkTheme && dimPercent > 0) applyWhiteDimPixels(pixels, dimPercent) else return source
            } else if (!isDarkTheme) {
                return source
            } else {
                IntArray(pixels.size) { i ->
                    val c = pixels[i]
                    val a = AndroidColor.alpha(c)
                    val ir = (((255f - AndroidColor.red(c)) - 127.5f) * 1.08f + 127.5f) * 0.90f
                    val ig = (((255f - AndroidColor.green(c)) - 127.5f) * 1.08f + 127.5f) * 0.90f
                    val ib = (((255f - AndroidColor.blue(c)) - 127.5f) * 1.08f + 127.5f) * 0.90f
                    AndroidColor.argb(
                        a,
                        ir.roundToInt().coerceIn(0, 255),
                        ig.roundToInt().coerceIn(0, 255),
                        ib.roundToInt().coerceIn(0, 255)
                    )
                }
            }
        }
        ImageRenderMode.KNOCKOUT_EDGES -> {
            val isColor = computeColorfulRatio(pixels, w, h) >= 0.08f
            if (!isColor && isTextLikeLightBgPixels(pixels, w, h)) {
                IntArray(pixels.size) { p ->
                    val c = pixels[p]
                    val a = AndroidColor.alpha(c)
                    if (a < 20) {
                        0
                    } else {
                        var r = AndroidColor.red(c)
                        var g = AndroidColor.green(c)
                        var b = AndroidColor.blue(c)
                        val maxC = max(r, max(g, b))
                        val minC = min(r, min(g, b))
                        val chroma = maxC - minC
                        val distW = 255 - minC
                        val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                        val newA = when {
                            distW <= 32 && chroma <= 24 -> 0
                            distW < 92 && chroma < 36 -> (a * ((distW - 32) / 60f).coerceIn(0f, 1f)).roundToInt()
                            else -> a
                        }
                        if (newA == 0) {
                            0
                        } else {
                            if (isDarkTheme) {
                                if (chroma < 28) {
                                    val inkT = ((225f - luma) / 215f).coerceIn(0f, 1f)
                                    val bright = (145f + inkT * 90f).roundToInt()
                                    r = bright
                                    g = (bright + 1).coerceAtMost(255)
                                    b = (bright + 3).coerceAtMost(238)
                                } else if (luma < 85f) {
                                    r = (r * 1.24f + 16f).roundToInt().coerceAtMost(255)
                                    g = (g * 1.24f).roundToInt().coerceAtMost(255)
                                    b = (b * 1.24f).roundToInt().coerceAtMost(255)
                                }
                            }
                            AndroidColor.argb(newA, r, g, b)
                        }
                    }
                }
            } else {
            val total = w * h
            val visited = BooleanArray(total)
            val stack = IntArray(total)
            var sp = 0
            fun isBg(p: Int): Boolean {
                val c = pixels[p]
                if (AndroidColor.alpha(c) < 20) return true
                val r = AndroidColor.red(c)
                val g = AndroidColor.green(c)
                val b = AndroidColor.blue(c)
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                return 255 - minC <= 32 && maxC - minC <= 24
            }
            fun push(p: Int) {
                if (!visited[p] && isBg(p)) {
                    visited[p] = true
                    stack[sp++] = p
                }
            }
            for (x in 0 until w) {
                push(x)
                push((h - 1) * w + x)
            }
            for (y in 1 until h - 1) {
                push(y * w)
                push(y * w + w - 1)
            }
            val out = pixels.copyOf()
            while (sp > 0) {
                val p = stack[--sp]
                out[p] = 0
                val x = p % w
                if (x > 0) push(p - 1)
                if (x + 1 < w) push(p + 1)
                if (p >= w) push(p - w)
                if (p + w < total) push(p + w)
            }
            for (p in 0 until total) {
                val c = out[p]
                val a = AndroidColor.alpha(c)
                if (a == 0) continue
                var r = AndroidColor.red(c)
                var g = AndroidColor.green(c)
                var b = AndroidColor.blue(c)
                val chroma = max(r, max(g, b)) - min(r, min(g, b))
                val distW = 255 - min(r, min(g, b))
                var newA = a
                if (distW < 70 && chroma < 32) {
                    val x = p % w
                    val touchesBg =
                        (x > 0 && visited[p - 1]) ||
                            (x + 1 < w && visited[p + 1]) ||
                            (p >= w && visited[p - w]) ||
                            (p + w < total && visited[p + w])
                    if (touchesBg) {
                        newA = (a * (distW / 70f).coerceIn(0.15f, 1f)).roundToInt()
                    }
                }
                if (isDarkTheme && !isColor && chroma < 28) {
                    val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                    val bright = (135f + ((235f - luma) / 215f).coerceIn(0f, 1f) * 106f).roundToInt()
                    r = bright
                    g = (bright + 2).coerceAtMost(255)
                    b = (bright + 6).coerceAtMost(255)
                }
                out[p] = AndroidColor.argb(newA, r, g, b)
            }
            out
            }
        }
    }
    return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
fun ImageGalleryModal(
    bookTitle: String,
    imagePaths: List<String>,
    imageRefs: List<EpubImageRef> = emptyList(),
    initialIndex: Int,
    palette: ResolvedUiPalette,
    defaultImageRenderMode: ImageRenderMode = ImageRenderMode.ORIGINAL,
    defaultWhiteDimPercent: Int = 35,
    isDarkTheme: Boolean = false,
    readImageBytes: suspend (String) -> ByteArray?,
    openImageStream: ((String) -> InputStream?)? = null,
    onGoToChapter: ((Int) -> Unit)? = null,
    onSaveImage: (fileName: String, bytes: ByteArray) -> Unit,
    onShareImage: (fileName: String, bytes: ByteArray) -> Unit,
    onExportAllImages: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var perImageModeOverrides by remember { mutableStateOf<Map<String, ImageRenderMode>>(emptyMap()) }
    val hasOrderedScan = imageRefs.isNotEmpty()
    val effectiveRefs = remember(imageRefs, imagePaths) {
        if (imageRefs.isNotEmpty()) {
            imageRefs
        } else {
            imagePaths.map { EpubImageRef(path = it, spineIndex = null, chapterTitle = null, indexInChapter = 0) }
        }
    }
    val pageSize = 16
    val totalPages = ((effectiveRefs.size - 1).coerceAtLeast(0) / pageSize) + 1
    var selectedIndex by remember(initialIndex, effectiveRefs.size) {
        mutableStateOf(if (initialIndex in effectiveRefs.indices) initialIndex else null)
    }
    var page by remember(initialIndex) {
        mutableIntStateOf(if (initialIndex in effectiveRefs.indices) initialIndex / pageSize else 0)
    }
    val clampedPage = page.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val visibleStart = clampedPage * pageSize
    val visibleRefs = remember(effectiveRefs, clampedPage) {
        effectiveRefs.drop(visibleStart).take(pageSize)
    }
    val firstUnrefOffset = remember(visibleRefs, hasOrderedScan) {
        if (!hasOrderedScan) -1 else visibleRefs.indexOfFirst { it.spineIndex == null }
    }
    val visibleRefPairs = remember(visibleRefs, firstUnrefOffset) {
        if (firstUnrefOffset >= 0) {
            (0 until firstUnrefOffset).toList().chunked(2)
        } else {
            visibleRefs.indices.toList().chunked(2)
        }
    }
    val visibleUnrefPairs = remember(visibleRefs, firstUnrefOffset) {
        if (firstUnrefOffset >= 0) {
            (firstUnrefOffset until visibleRefs.size).toList().chunked(2)
        } else {
            emptyList()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(palette.cardRadius),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 700.dp)
        ) {
            val activeIdx = selectedIndex
            if (activeIdx == null) {
                // Paginated 16/page Grid View (v1.6.0 parity)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("EPUB Illustration Gallery", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "$bookTitle · ${effectiveRefs.size} extracted visual assets",
                                color = palette.textMuted,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (effectiveRefs.isNotEmpty()) {
                                Button(
                                    onClick = onExportAllImages,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    BfImportIcon(tint = palette.onPrimary, size = 14.dp)
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Export All", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                                Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                    BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border)

                    if (effectiveRefs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                            Text("No embedded images found in this EPUB.", color = palette.textMuted, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = visibleRefPairs,
                                key = { pair -> "ref:${visibleStart + pair.first()}:${visibleRefs[pair.first()].path}" }
                            ) { pairOffsets ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pairOffsets.forEach { offset ->
                                        val globalIdx = visibleStart + offset
                                        val ref = visibleRefs[offset]
                                        val path = ref.path
                                        val fileName = path.substringAfterLast('/')
                                        val chapterIdx = ref.spineIndex
                                        val caption = if (chapterIdx != null) {
                                            "${ref.chapterTitle ?: "Section ${chapterIdx + 1}"} · Illustration ${ref.indexInChapter}"
                                        } else {
                                            fileName
                                        }
                                        Surface(
                                            onClick = { selectedIndex = globalIdx },
                                            color = palette.surfaceCard,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, palette.border),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                EpubLazyThumbnail(
                                                    path = path,
                                                    cacheScope = bookTitle,
                                                    readImageBytes = readImageBytes,
                                                    openImageStream = openImageStream,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(118.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(palette.surfaceInput)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        caption,
                                                        color = palette.text,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                scope.launch {
                                                                    val bytes = withContext(Dispatchers.IO) { readImageBytes(path) }
                                                                    if (bytes != null && bytes.isNotEmpty()) {
                                                                        onSaveImage(fileName, bytes)
                                                                    }
                                                                }
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        BfImportIcon(tint = palette.primary, size = 13.dp)
                                                    }
                                                }
                                                if (chapterIdx != null && onGoToChapter != null) {
                                                    Text(
                                                        "Go to chapter",
                                                        color = palette.primary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable {
                                                            onDismiss()
                                                            onGoToChapter(chapterIdx)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pairOffsets.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            if (visibleUnrefPairs.isNotEmpty()) {
                                item(key = "not-in-text-header-$clampedPage") {
                                    Text(
                                        "Not in the text",
                                        color = palette.textMuted,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp)
                                    )
                                }
                                items(
                                    items = visibleUnrefPairs,
                                    key = { pair -> "unref:${visibleStart + pair.first()}:${visibleRefs[pair.first()].path}" }
                                ) { pairOffsets ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pairOffsets.forEach { offset ->
                                            val globalIdx = visibleStart + offset
                                            val ref = visibleRefs[offset]
                                            val path = ref.path
                                            val fileName = path.substringAfterLast('/')
                                            Surface(
                                                onClick = { selectedIndex = globalIdx },
                                                color = palette.surfaceCard,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, palette.border),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    EpubLazyThumbnail(
                                                        path = path,
                                                        cacheScope = bookTitle,
                                                        readImageBytes = readImageBytes,
                                                        openImageStream = openImageStream,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(118.dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(palette.surfaceInput)
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            fileName,
                                                            color = palette.textMuted,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .clip(CircleShape)
                                                                .clickable {
                                                                    scope.launch {
                                                                        val bytes = withContext(Dispatchers.IO) { readImageBytes(path) }
                                                                        if (bytes != null && bytes.isNotEmpty()) {
                                                                            onSaveImage(fileName, bytes)
                                                                        }
                                                                    }
                                                                },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            BfImportIcon(tint = palette.primary, size = 13.dp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (pairOffsets.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (totalPages > 1) {
                            HorizontalDivider(color = palette.border)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { if (clampedPage > 0) page = clampedPage - 1 },
                                    enabled = clampedPage > 0,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    BfChevronLeftIcon(tint = palette.text, size = 14.dp)
                                    Text("Prev", color = palette.text, fontSize = 11.sp)
                                }
                                Text(
                                    "Page ${clampedPage + 1} / $totalPages",
                                    color = palette.textMuted,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                                OutlinedButton(
                                    onClick = { if (clampedPage + 1 < totalPages) page = clampedPage + 1 },
                                    enabled = clampedPage + 1 < totalPages,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("Next", color = palette.text, fontSize = 11.sp)
                                    BfChevronRightIcon(tint = palette.text, size = 14.dp)
                                }
                            }
                        }
                    }
                }
            } else {
                // Fullscreen Lightbox View with Metadata, Share & Lossless Save
                val ref = effectiveRefs[activeIdx]
                val path = ref.path
                val fileName = path.substringAfterLast('/')
                val isSvg = remember(path) { path.substringAfterLast('.', "").equals("svg", ignoreCase = true) }
                val assetState = produceState<Triple<ByteArray?, ImageBitmap?, Pair<Int, Int>>?>(
                    initialValue = null,
                    bookTitle,
                    path
                ) {
                    value = withContext(Dispatchers.IO) {
                        val bytes = readImageBytes(path) ?: return@withContext Triple(null, null, 0 to 0)
                        if (isSvg || bytes.isEmpty()) {
                            return@withContext Triple(bytes, null, 0 to 0)
                        }
                        val cacheKey = "full:$bookTitle:$path"
                        val (bmp, dims) = BookFlowBitmapCache.decodeSampledBytes(
                            cacheKey = cacheKey,
                            bytes = bytes,
                            maxDimensionPx = 2048,
                            preferRgb565 = false
                        )
                        Triple(bytes, bmp, dims)
                    }
                }
                val bytes = assetState.value?.first
                val bmp = assetState.value?.second
                val dims = assetState.value?.third ?: (0 to 0)

                val activeMode = perImageModeOverrides[path] ?: defaultImageRenderMode
                val renderedBmpState = produceState<ImageBitmap?>(
                    initialValue = bmp,
                    bmp,
                    isSvg,
                    activeMode,
                    defaultWhiteDimPercent,
                    isDarkTheme
                ) {
                    value = if (bmp == null || isSvg || activeMode == ImageRenderMode.ORIGINAL) {
                        bmp
                    } else {
                        withContext(Dispatchers.IO) {
                            transformGalleryBitmap(bmp, activeMode, defaultWhiteDimPercent, isDarkTheme)
                        }
                    }
                }
                val renderedBmp = renderedBmpState.value ?: bmp

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    page = activeIdx / pageSize
                                    selectedIndex = null
                                },
                                color = palette.surfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    BfGridIcon(tint = palette.text, size = 14.dp)
                                    Text("Grid", color = palette.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Text(
                                "Image ${activeIdx + 1} of ${effectiveRefs.size}",
                                color = palette.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(onClick = onDismiss, color = palette.surfaceCard, shape = RoundedCornerShape(8.dp)) {
                            Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                BfCloseIcon(tint = palette.textMuted, size = 15.dp)
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border)

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surfaceInput)
                                .clickable(enabled = !isSvg && bmp != null) {
                                    val modes = ImageRenderMode.entries
                                    val next = modes[(modes.indexOf(activeMode) + 1) % modes.size]
                                    perImageModeOverrides = perImageModeOverrides + (path to next)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                assetState.value == null -> Text("Loading image...", color = palette.textMuted, fontSize = 12.sp)
                                isSvg -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("SVG Vector Graphic", color = palette.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Tap Save or Share to export lossless SVG", color = palette.textMuted, fontSize = 11.sp)
                                }
                                renderedBmp != null -> Image(
                                    bitmap = renderedBmp,
                                    contentDescription = path,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(6.dp)
                                )
                                else -> Text("Unable to decode image", color = palette.textMuted, fontSize = 12.sp)
                            }
                        }

                        if (!isSvg && bmp != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ImageRenderMode.entries.forEach { mode ->
                                    val selected = activeMode == mode
                                    Surface(
                                        onClick = { perImageModeOverrides = perImageModeOverrides + (path to mode) },
                                        color = if (selected) palette.primarySoft else palette.surfaceCard,
                                        shape = RoundedCornerShape(palette.buttonRadius),
                                        border = BorderStroke(1.dp, if (selected) palette.primaryBorder else palette.border)
                                    ) {
                                        Text(
                                            text = mode.label,
                                            color = if (selected) palette.primary else palette.textMuted,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Image metadata (chapter location, dimensions, file size, archive path)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val chapterIdx = ref.spineIndex
                            val locationLabel = when {
                                chapterIdx != null -> "${ref.chapterTitle ?: "Section ${chapterIdx + 1}"} · Illustration ${ref.indexInChapter}"
                                hasOrderedScan -> "Not in the text"
                                else -> null
                            }
                            if (locationLabel != null) {
                                Text(
                                    locationLabel,
                                    color = if (chapterIdx != null) palette.primary else palette.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(fileName, color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val dimStr = when {
                                isSvg -> "Vector SVG"
                                dims.first > 0 && dims.second > 0 -> "${dims.first} × ${dims.second} px"
                                else -> "Image"
                            }
                            val sizeStr = formatImageByteCount(bytes?.size ?: 0)
                            Text(
                                "$dimStr · $sizeStr · $path",
                                color = palette.textMuted,
                                fontSize = 10.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (chapterIdx != null && onGoToChapter != null) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onGoToChapter(chapterIdx)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.primaryBorder),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text("Go to chapter", color = palette.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (activeIdx > 0) selectedIndex = activeIdx - 1 },
                                enabled = activeIdx > 0,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                BfChevronLeftIcon(tint = palette.text, size = 15.dp)
                            }
                            OutlinedButton(
                                onClick = { if (bytes != null && bytes.isNotEmpty()) onShareImage(fileName, bytes) },
                                enabled = bytes != null && bytes.isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                BfShareIcon(tint = palette.text, size = 14.dp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Share", color = palette.text, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                            }
                            Button(
                                onClick = { if (bytes != null && bytes.isNotEmpty()) onSaveImage(fileName, bytes) },
                                enabled = bytes != null && bytes.isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                BfImportIcon(tint = palette.onPrimary, size = 14.dp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Save", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { if (activeIdx + 1 < effectiveRefs.size) selectedIndex = activeIdx + 1 },
                                enabled = activeIdx + 1 < effectiveRefs.size,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                BfChevronRightIcon(tint = palette.text, size = 15.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
