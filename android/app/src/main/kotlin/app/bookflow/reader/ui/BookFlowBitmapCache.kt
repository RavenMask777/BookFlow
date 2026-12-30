package app.bookflow.reader.ui

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.InputStream

/**
 * Bounded, memory-pressure-aware LRU cache and downsampling decoder for cover art,
 * custom reader textures, and EPUB gallery thumbnails/illustrations.
 */
object BookFlowBitmapCache {
    private data class CachedEntry(
        val image: ImageBitmap,
        val rawBitmap: Bitmap? = null,
        val originalWidth: Int,
        val originalHeight: Int,
        val approxKb: Int
    )

    private val maxCacheKb: Int = run {
        val heapEighthKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt()
        heapEighthKb.coerceIn(4 * 1024, 24 * 1024)
    }

    private val lock = Any()
    private val cache = object : LruCache<String, CachedEntry>(maxCacheKb) {
        override fun sizeOf(key: String, value: CachedEntry): Int = value.approxKb
    }

    fun decodeSampledFile(
        path: String,
        maxDimensionPx: Int,
        preferRgb565: Boolean = false
    ): ImageBitmap? {
        val file = File(path)
        if (!file.isFile) return null
        val key = "file:$path@${file.lastModified()}:${file.length()}@$maxDimensionPx@$preferRgb565"
        synchronized(lock) {
            cache.get(key)?.let { return it.image }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        val opts = buildDecodeOptions(origW, origH, bounds.outMimeType, maxDimensionPx, preferRgb565)
        val rawDecoded = runCatching {
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull() ?: return null
        val decoded = rawDecoded.asImageBitmap()

        val entry = CachedEntry(
            image = decoded,
            rawBitmap = rawDecoded,
            originalWidth = origW,
            originalHeight = origH,
            approxKb = estimateBitmapKb(decoded, opts.inPreferredConfig)
        )
        synchronized(lock) {
            cache.put(key, entry)
        }
        return decoded
    }

    /**
     * Returns an already-cached decoded file Bitmap without triggering disk I/O.
     * Used during software page-turn captures to composite custom reader textures.
     */
    fun getCachedFileBitmap(
        path: String,
        maxDimensionPx: Int,
        preferRgb565: Boolean = false
    ): Bitmap? {
        val file = File(path)
        if (!file.isFile) return null
        val key = "file:$path@${file.lastModified()}:${file.length()}@$maxDimensionPx@$preferRgb565"
        synchronized(lock) {
            val bmp = cache.get(key)?.rawBitmap ?: return null
            return bmp.takeIf { !it.isRecycled }
        }
    }

    fun getCachedBytesBitmap(cacheKey: String): Pair<ImageBitmap, Pair<Int, Int>>? {
        synchronized(lock) {
            val hit = cache.get(cacheKey) ?: return null
            return hit.image to (hit.originalWidth to hit.originalHeight)
        }
    }

    fun decodeSampledBytes(
        cacheKey: String,
        bytes: ByteArray,
        maxDimensionPx: Int,
        preferRgb565: Boolean = false
    ): Pair<ImageBitmap?, Pair<Int, Int>> {
        if (bytes.isEmpty()) return null to (0 to 0)
        synchronized(lock) {
            cache.get(cacheKey)?.let { return it.image to (it.originalWidth to it.originalHeight) }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val origW = bounds.outWidth.coerceAtLeast(0)
        val origH = bounds.outHeight.coerceAtLeast(0)
        if (origW <= 0 || origH <= 0) return null to (origW to origH)

        val opts = buildDecodeOptions(origW, origH, bounds.outMimeType, maxDimensionPx, preferRgb565)
        val decoded = runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
        }.getOrNull() ?: return null to (origW to origH)

        val entry = CachedEntry(
            image = decoded,
            originalWidth = origW,
            originalHeight = origH,
            approxKb = estimateBitmapKb(decoded, opts.inPreferredConfig)
        )
        synchronized(lock) {
            cache.put(cacheKey, entry)
        }
        return decoded to (origW to origH)
    }

    /**
     * Decodes a sampled bitmap directly from streams without materializing the full image into a ByteArray.
     * Each invocation of [openStream] must return a fresh stream positioned at byte 0 (closed automatically).
     */
    fun decodeSampledStream(
        cacheKey: String,
        openStream: () -> InputStream?,
        maxDimensionPx: Int,
        preferRgb565: Boolean = false
    ): Pair<ImageBitmap?, Pair<Int, Int>>? {
        synchronized(lock) {
            cache.get(cacheKey)?.let { return it.image to (it.originalWidth to it.originalHeight) }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val firstStream = openStream() ?: return null
        runCatching {
            firstStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        }
        val origW = bounds.outWidth.coerceAtLeast(0)
        val origH = bounds.outHeight.coerceAtLeast(0)
        if (origW <= 0 || origH <= 0) return null to (origW to origH)

        val opts = buildDecodeOptions(origW, origH, bounds.outMimeType, maxDimensionPx, preferRgb565)
        val secondStream = openStream() ?: return null
        val decoded = runCatching {
            secondStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
            }
        }.getOrNull() ?: return null to (origW to origH)

        val entry = CachedEntry(
            image = decoded,
            originalWidth = origW,
            originalHeight = origH,
            approxKb = estimateBitmapKb(decoded, opts.inPreferredConfig)
        )
        synchronized(lock) {
            cache.put(cacheKey, entry)
        }
        return decoded to (origW to origH)
    }

    fun getOrCreateProceduralBitmap(
        cacheKey: String,
        width: Int,
        height: Int,
        generator: (Bitmap) -> Unit
    ): ImageBitmap {
        synchronized(lock) {
            cache.get(cacheKey)?.let { return it.image }
        }
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(64), height.coerceAtLeast(64), Bitmap.Config.ARGB_8888)
        generator(bmp)
        val img = bmp.asImageBitmap()
        val entry = CachedEntry(
            image = img,
            originalWidth = img.width,
            originalHeight = img.height,
            approxKb = estimateBitmapKb(img, Bitmap.Config.ARGB_8888)
        )
        synchronized(lock) {
            cache.put(cacheKey, entry)
        }
        return img
    }

    fun trimMemory(level: Int) {
        synchronized(lock) {
            @Suppress("DEPRECATION")
            when {
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> cache.evictAll()
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> cache.trimToSize(maxCacheKb / 4)
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> cache.trimToSize(maxCacheKb / 2)
            }
        }
    }

    fun clear() {
        synchronized(lock) {
            cache.evictAll()
        }
    }

    private fun buildDecodeOptions(
        origW: Int,
        origH: Int,
        mimeType: String?,
        maxDimensionPx: Int,
        preferRgb565: Boolean
    ): BitmapFactory.Options {
        var sample = 1
        val maxDim = maxOf(origW, origH)
        val target = maxDimensionPx.coerceAtLeast(64)
        while ((maxDim / sample) > target) {
            sample *= 2
        }
        return BitmapFactory.Options().apply {
            inSampleSize = sample
            if (preferRgb565 && mimeType.equals("image/jpeg", ignoreCase = true)) {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
        }
    }

    private fun estimateBitmapKb(image: ImageBitmap, config: Bitmap.Config): Int {
        val bytesPerPixel = if (config == Bitmap.Config.RGB_565) 2L else 4L
        return ((image.width.toLong() * image.height.toLong() * bytesPerPixel) / 1024L)
            .toInt()
            .coerceAtLeast(1)
    }
}
