package app.bookflow.reader

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import app.bookflow.core.common.FrameLatencySnapshot
import app.bookflow.core.model.PaginationMode
import app.bookflow.core.model.ReaderSettings
import app.bookflow.reader.data.parseHexColorInt
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FILENAME_SANITIZE_REGEX = Regex("[^a-zA-Z0-9._-]")

internal const val MAX_EPUB_IMPORT_BYTES = 100L * 1024L * 1024L
internal const val MAX_CONVERTIBLE_BOOK_IMPORT_BYTES = 32L * 1024L * 1024L
internal const val MAX_BACKUP_IMPORT_BYTES = 25L * 1024L * 1024L
internal const val MAX_TEXTURE_IMPORT_BYTES = 20L * 1024L * 1024L
internal const val MIN_STORAGE_SAFETY_BUFFER_BYTES = 16L * 1024L * 1024L
internal const val MIN_BACKUP_STORAGE_BUFFER_BYTES = 2L * 1024L * 1024L

internal class InsufficientStorageException(message: String) : IllegalStateException(message)

internal fun hasSufficientFreeSpace(
    usableBytes: Long,
    requiredBytes: Long,
    safetyBufferBytes: Long = MIN_STORAGE_SAFETY_BUFFER_BYTES
): Boolean {
    val safeRequired = requiredBytes.coerceAtLeast(0L)
    val safeBuffer = safetyBufferBytes.coerceAtLeast(0L)
    val needed = if (safeRequired > Long.MAX_VALUE - safeBuffer) Long.MAX_VALUE else safeRequired + safeBuffer
    return usableBytes >= needed
}

internal fun formatStorageMb(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    val mb = safe.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 10.0) {
        "${kotlin.math.ceil(mb).toLong()} MB"
    } else {
        String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}

internal fun requireSufficientFreeSpace(
    targetDir: File,
    requiredBytes: Long,
    actionLabel: String,
    safetyBufferBytes: Long = MIN_STORAGE_SAFETY_BUFFER_BYTES
) {
    val parentDir = targetDir.parentFile
    val probeDir = when {
        targetDir.exists() -> targetDir
        parentDir?.exists() == true -> parentDir
        else -> {
            runCatching { targetDir.mkdirs() }
            targetDir
        }
    }
    if (!probeDir.exists()) return
    val usable = probeDir.usableSpace
    if (!hasSufficientFreeSpace(usable, requiredBytes, safetyBufferBytes)) {
        val needed = requiredBytes.coerceAtLeast(0L) + safetyBufferBytes.coerceAtLeast(0L)
        throw InsufficientStorageException(
            "Not enough storage space to $actionLabel. Need about ${formatStorageMb(needed)}, " +
                "available ${formatStorageMb(usable)}. No files were changed."
        )
    }
}

internal fun queryUriDeclaredSizeBytes(context: Context, uri: Uri): Long =
    runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
    }.getOrDefault(-1L)

internal fun shouldResetOpenPanelsOnOpenBook(isStartupAutoResume: Boolean): Boolean =
    !isStartupAutoResume

internal fun copyStreamBounded(
    input: InputStream,
    output: OutputStream,
    maxBytes: Long,
    label: String
): Long {
    val buf = ByteArray(16 * 1024)
    var total = 0L
    while (true) {
        val read = input.read(buf)
        if (read <= 0) break
        total += read
        if (total > maxBytes) {
            val maxMb = (maxBytes / (1024L * 1024L)).coerceAtLeast(1L)
            error("$label exceeds ${maxMb} MB limit")
        }
        output.write(buf, 0, read)
    }
    return total
}

internal fun readInputStreamBounded(
    input: InputStream,
    maxBytes: Long,
    label: String
): ByteArray {
    val out = ByteArrayOutputStream()
    copyStreamBounded(input, out, maxBytes, label)
    return out.toByteArray()
}

internal fun readDeviceBatteryPercent(context: Context): Int =
    runCatching {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 100
    }.getOrDefault(100)

internal fun isSystemAutoBrightnessEnabled(context: Context): Boolean =
    runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    }.getOrDefault(false)

@Volatile
private var cachedConfigBrightnessMax: Int = -1

private fun readConfigBrightnessMax(context: Context): Int {
    val cached = cachedConfigBrightnessMax
    if (cached > 0) return cached
    val resId = context.resources.getIdentifier(
        "config_screenBrightnessSettingMaximum",
        "integer",
        "android"
    )
    val resolved = if (resId != 0) {
        runCatching { context.resources.getInteger(resId) }.getOrDefault(255)
    } else {
        255
    }.coerceAtLeast(1)
    cachedConfigBrightnessMax = resolved
    return resolved
}

internal fun readSystemBrightnessFraction(context: Context): Float =
    runCatching {
        val raw = Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            128
        )
        val configMax = readConfigBrightnessMax(context)
        val effectiveMax = when {
            configMax > 0 && raw <= configMax -> configMax.toFloat()
            raw > 255 -> 4095f
            else -> 255f
        }.coerceAtLeast(1f)
        (raw.toFloat() / effectiveMax).coerceIn(0.02f, 1.0f)
    }.getOrDefault(0.5f)

internal fun queryUriDisplayName(context: Context, uri: Uri, fallback: String): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { fallback } ?: fallback
}

internal inline fun <T> writeWithCleanupGuard(
    openStream: () -> OutputStream?,
    onDeletePartial: () -> Unit,
    errorMessage: String,
    writer: (OutputStream) -> T
): T {
    var writingStarted = false
    try {
        val stream = openStream() ?: error(errorMessage)
        return stream.use { out ->
            writingStarted = true
            writer(out)
        }
    } catch (err: Throwable) {
        if (writingStarted) {
            runCatching { onDeletePartial() }
        }
        throw err
    }
}

internal inline fun <T> writeSafOutputStream(
    context: Context,
    uri: Uri,
    errorMessage: String,
    writer: (OutputStream) -> T
): T = writeWithCleanupGuard(
    openStream = { context.contentResolver.openOutputStream(uri, "wt") },
    onDeletePartial = { DocumentsContract.deleteDocument(context.contentResolver, uri) },
    errorMessage = errorMessage,
    writer = writer
)

internal fun saveImageBytesToMediaStoreOrPrivate(
    context: Context,
    fileName: String,
    mimeType: String,
    bytes: ByteArray
): String {
    val cleanName = fileName.replace(FILENAME_SANITIZE_REGEX, "_").ifBlank { "bookflow_image.png" }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val cv = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, cleanName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BookFlow")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
        if (uri != null) {
            try {
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("Unable to open MediaStore output stream")
                stream.use { out -> out.write(bytes) }
                cv.clear()
                cv.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, cv, null, null)
                return "Pictures/BookFlow/$cleanName"
            } catch (err: Throwable) {
                runCatching { context.contentResolver.delete(uri, null, null) }
                throw err
            }
        }
    }
    val outDir = File(context.filesDir, "saved_media").apply { mkdirs() }
    val target = File(outDir, cleanName)
    FileOutputStream(target).use { it.write(bytes) }
    return target.absolutePath
}

internal fun renderQuoteCardPngBytes(
    quote: String,
    bookTitle: String,
    author: String,
    chapterTitle: String,
    bgHex: String,
    textHex: String,
    accentHex: String
): ByteArray {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    try {
        val canvas = Canvas(bitmap)
        val bgColor = parseHexColorInt(bgHex, 0xFF10141E.toInt())
        val fgColor = parseHexColorInt(textHex, 0xFFE2E8F0.toInt())
        val accColor = parseHexColorInt(accentHex, 0xFF38BDF8.toInt())

        canvas.drawColor(bgColor)

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(88f, 110f, 180f, 120f, 5f, 5f, accentPaint)

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            textSize = 44f
        }
        val bodyWidth = width - 176
        val displayQuote = "\"${quote.trim().take(520)}\""
        val quoteLayout = StaticLayout.Builder.obtain(displayQuote, 0, displayQuote.length, quotePaint, bodyWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(14f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(88f, 180f)
        quoteLayout.draw(canvas)
        canvas.restore()

        val divY = (height - 230f).coerceAtLeast(220f + quoteLayout.height + 40f)
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accColor and 0x00FFFFFF) or 0x55000000
            strokeWidth = 2f
        }
        canvas.drawLine(88f, divY, (width - 88f), divY, divPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accColor
            textSize = 34f
            isFakeBoldText = true
        }
        canvas.drawText(bookTitle.take(42), 88f, divY + 58f, titlePaint)

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (fgColor and 0x00FFFFFF) or 0xAA000000.toInt()
            textSize = 27f
        }
        canvas.drawText("$author · $chapterTitle".take(54), 88f, divY + 104f, metaPaint)

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        return out.toByteArray()
    } finally {
        bitmap.recycle()
    }
}

internal fun resolveEffectiveBenchmarkTransitionMode(settings: ReaderSettings): String =
    if (settings.paginationMode == PaginationMode.VERTICAL_SCROLL) {
        "VERTICAL_SCROLL"
    } else {
        settings.transitionMode.name
    }

/**
 * Guards paged-mode UI counters against stale 120ms debounced JS scroll callbacks arriving
 * while a native page transition is active or immediately after a native page turn.
 */
internal fun shouldAcceptLocationPageHint(
    mode: PaginationMode,
    hintPageIndex: Int,
    transitionActive: Boolean,
    lastNativeTargetPage: Int?,
    msSinceNativeTurn: Long,
    guardWindowMs: Long = 350L
): Boolean {
    if (mode == PaginationMode.VERTICAL_SCROLL) return true
    if (transitionActive) return false
    if (lastNativeTargetPage != null && msSinceNativeTurn in 0L until guardWindowMs && hintPageIndex != lastNativeTargetPage) {
        return false
    }
    return true
}

internal data class ProcessMemoryBreakdown(
    val totalPssMb: Double = 0.0,
    val graphicsPssMb: Double = 0.0,
    val nativeHeapAllocatedMb: Double = 0.0,
    val javaHeapUsedMb: Double = 0.0
)

internal fun readJavaHeapUsedMb(): Double {
    val rt = Runtime.getRuntime()
    return (rt.totalMemory() - rt.freeMemory()) / (1024.0 * 1024.0)
}

internal fun readProcessTotalPssMb(): Double = runCatching {
    val info = Debug.MemoryInfo()
    Debug.getMemoryInfo(info)
    info.totalPss / 1024.0
}.getOrDefault(0.0)

internal fun readProcessMemoryBreakdown(): ProcessMemoryBreakdown = runCatching {
    val info = Debug.MemoryInfo()
    Debug.getMemoryInfo(info)
    val graphicsKb = info.getMemoryStat("summary.graphics")?.toDoubleOrNull() ?: 0.0
    ProcessMemoryBreakdown(
        totalPssMb = info.totalPss / 1024.0,
        graphicsPssMb = graphicsKb / 1024.0,
        nativeHeapAllocatedMb = Debug.getNativeHeapAllocatedSize() / (1024.0 * 1024.0),
        javaHeapUsedMb = readJavaHeapUsedMb()
    )
}.getOrDefault(
    ProcessMemoryBreakdown(
        nativeHeapAllocatedMb = runCatching { Debug.getNativeHeapAllocatedSize() / (1024.0 * 1024.0) }.getOrDefault(0.0),
        javaHeapUsedMb = readJavaHeapUsedMb()
    )
)

/**
 * Picks benchmark turn directions that sweep across diverse pages instead of bouncing 0 <-> 1.
 * For paged modes, walks forward through up to [forwardRunLength] pages (or until chapter end),
 * then sweeps backward for [backwardRunLength] pages, repeating across distinct chapter content.
 */
internal fun chooseBenchmarkTurnDirection(
    step: Int,
    currentPage: Int,
    totalPages: Int,
    isPaged: Boolean,
    forwardRunLength: Int = 5,
    backwardRunLength: Int = 2
): Boolean {
    if (!isPaged) {
        val cycle = (forwardRunLength + backwardRunLength).coerceAtLeast(2)
        return (step % cycle) < forwardRunLength
    }
    if (totalPages <= 1) return true
    if (currentPage <= 0) return true
    if (currentPage >= totalPages - 1) return false
    val cycle = (forwardRunLength + backwardRunLength).coerceAtLeast(2)
    return (step % cycle) < forwardRunLength
}

internal fun resolveBenchmarkTurnTimingKind(settings: ReaderSettings): String =
    if (settings.paginationMode == PaginationMode.VERTICAL_SCROLL ||
        settings.transitionMode == app.bookflow.core.model.PageTransitionMode.INSTANT
    ) {
        "dispatch_only"
    } else {
        "full_animation"
    }

internal fun buildBenchmarkModeJsonObject(
    snap: FrameLatencySnapshot,
    turnPercentiles: Triple<Double, Double, Double>,
    settings: ReaderSettings,
    webViewVersion: String,
    bookTitle: String,
    label: String? = null,
    memory: ProcessMemoryBreakdown = readProcessMemoryBreakdown(),
    preJavaHeapUsedMb: Double? = null,
    supportedRefreshRatesHz: List<Float> = emptyList(),
    warmupTurnsDiscarded: Int = 0
): JSONObject {
    val obj = JSONObject()
    if (!label.isNullOrBlank()) obj.put("modeLabel", label)
    obj.put("device", "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})")
    obj.put("appVersion", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    obj.put("webView", webViewVersion)
    obj.put("refreshRateHz", snap.activeRefreshRateHz)
    obj.put("refreshRateMinHz", snap.minRefreshRateHz)
    obj.put("refreshRateMedianHz", snap.medianRefreshRateHz)
    obj.put("refreshRateMaxHz", snap.maxRefreshRateHz)
    if (supportedRefreshRatesHz.isNotEmpty()) {
        obj.put("supportedRefreshRatesHz", JSONArray(supportedRefreshRatesHz.map { it.toDouble() }))
    }
    obj.put("paginationMode", settings.paginationMode.wireName)
    obj.put("transitionMode", resolveEffectiveBenchmarkTransitionMode(settings))
    obj.put("turnTimingKind", resolveBenchmarkTurnTimingKind(settings))
    obj.put("warmupTurnsDiscarded", warmupTurnsDiscarded)
    obj.put("animationSpeedMs", settings.animationSpeedMs)
    obj.put("fontId", settings.fontId)
    obj.put("fontSizePx", settings.fontSizePx)
    obj.put("condensePercent", settings.condensePercent)
    obj.put("panelScalePercent", settings.panelScalePercent)
    obj.put("book", bookTitle)
    obj.put("frameSamples", snap.sampleCount)
    obj.put("frameP50Ms", snap.p50FrameMs)
    obj.put("frameP90Ms", snap.p90FrameMs)
    obj.put("frameP99Ms", snap.p99FrameMs)
    obj.put("frameMaxMs", snap.maxFrameMs)
    obj.put("steadyStateFrameSamples", snap.steadyStateSampleCount)
    obj.put("steadyStateFrameP50Ms", snap.steadyStateP50Ms)
    obj.put("steadyStateFrameP99Ms", snap.steadyStateP99Ms)
    obj.put("steadyStateFrameMaxMs", snap.steadyStateMaxMs)
    obj.put("jankOver16Ms", snap.jankFramesOver16Ms)
    obj.put("jankOverActiveBudget", snap.jankFramesOverFrameBudget)
    obj.put(
        "frameBreakdown",
        JSONObject()
            .put("mainThreadP50Ms", snap.frameBreakdown.mainThreadP50Ms)
            .put("mainThreadP99Ms", snap.frameBreakdown.mainThreadP99Ms)
            .put("syncP50Ms", snap.frameBreakdown.syncP50Ms)
            .put("syncP99Ms", snap.frameBreakdown.syncP99Ms)
            .put("commandIssueP50Ms", snap.frameBreakdown.commandIssueP50Ms)
            .put("commandIssueP99Ms", snap.frameBreakdown.commandIssueP99Ms)
            .put("unknownDelayP50Ms", snap.frameBreakdown.unknownDelayP50Ms)
            .put("unknownDelayP99Ms", snap.frameBreakdown.unknownDelayP99Ms)
            .put("firstDrawCount", snap.frameBreakdown.firstDrawCount)
    )
    obj.put("pageTurnP50Ms", turnPercentiles.first)
    obj.put("pageTurnP90Ms", turnPercentiles.second)
    obj.put("pageTurnP99Ms", turnPercentiles.third)
    obj.put("lastMeasureMs", snap.lastMeasureMs ?: JSONObject.NULL)
    obj.put("lastLayoutCacheHit", snap.lastLayoutCacheHit ?: JSONObject.NULL)
    obj.put("lastChapterPrepareMs", snap.lastChapterPrepareMs ?: JSONObject.NULL)
    obj.put(
        "lastChapterPrepareKind",
        when (snap.lastChapterCacheHit) {
            true -> "warm_cache_hit"
            false -> "cold_miss"
            null -> JSONObject.NULL
        }
    )
    obj.put("lastColdChapterPrepareMs", snap.lastColdChapterPrepareMs ?: JSONObject.NULL)
    obj.put("lastWarmChapterPrepareMs", snap.lastWarmChapterPrepareMs ?: JSONObject.NULL)
    obj.put("lastCaptureMs", snap.lastCaptureMs ?: JSONObject.NULL)
    obj.put(
        "captureStats",
        JSONObject()
            .put("count", snap.captureStats.sampleCount)
            .put("p50Ms", snap.captureStats.p50Ms)
            .put("p90Ms", snap.captureStats.p90Ms)
            .put("p99Ms", snap.captureStats.p99Ms)
            .put("maxMs", snap.captureStats.maxMs)
            .put("pixelCopyCount", snap.captureStats.pixelCopyCount)
            .put("softwareFallbackCount", snap.captureStats.softwareFallbackCount)
            .put("lastCapturePath", snap.captureStats.lastCapturePath ?: JSONObject.NULL)
    )
    obj.put("javaHeapUsedMb", memory.javaHeapUsedMb)
    obj.put("javaHeapDeltaMb", preJavaHeapUsedMb?.let { memory.javaHeapUsedMb - it } ?: JSONObject.NULL)
    obj.put("nativeHeapAllocatedMb", memory.nativeHeapAllocatedMb)
    obj.put("graphicsPssMb", memory.graphicsPssMb)
    obj.put("totalPssMb", memory.totalPssMb)
    obj.put("blockedRemoteRequests", snap.blockedRemoteCount)
    return obj
}

internal fun buildBenchmarkReportJson(
    snap: FrameLatencySnapshot,
    turnPercentiles: Triple<Double, Double, Double>,
    settings: ReaderSettings,
    webViewVersion: String,
    bookTitle: String,
    supportedRefreshRatesHz: List<Float> = emptyList()
): String = buildBenchmarkModeJsonObject(
    snap = snap,
    turnPercentiles = turnPercentiles,
    settings = settings,
    webViewVersion = webViewVersion,
    bookTitle = bookTitle,
    supportedRefreshRatesHz = supportedRefreshRatesHz
).toString(2)

internal fun buildAllInOneBenchmarkReportJson(
    bookTitle: String,
    webViewVersion: String,
    modeReports: List<JSONObject>
): String {
    val root = JSONObject()
    root.put("suite", "BookFlow All-in-One 7-Mode Benchmark")
    root.put("appVersion", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    root.put("device", "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})")
    root.put("webView", webViewVersion)
    root.put("book", bookTitle)
    root.put("generatedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
    val arr = JSONArray()
    modeReports.forEach { arr.put(it) }
    root.put("modes", arr)
    return root.toString(2)
}

internal fun saveBenchmarkJsonToDownloadsOrPrivate(
    context: Context,
    fileName: String,
    jsonContent: String
): String {
    val cleanName = fileName.replace(FILENAME_SANITIZE_REGEX, "_").ifBlank { "BookFlow_Benchmark.json" }
    val bytes = jsonContent.toByteArray(Charsets.UTF_8)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val cv = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, cleanName)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)
        if (uri != null) {
            try {
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("Unable to open Downloads output stream")
                stream.use { it.write(bytes) }
                cv.clear()
                cv.put(MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, cv, null, null)
                return "Downloads/$cleanName"
            } catch (err: Throwable) {
                runCatching { context.contentResolver.delete(uri, null, null) }
                throw err
            }
        }
    }
    val outDir = File(context.filesDir, "benchmarks").apply { mkdirs() }
    val target = File(outDir, cleanName)
    FileOutputStream(target).use { it.write(bytes) }
    return target.absolutePath
}
