package app.bookflow.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Offline Android image optimizer used during FB2 -> EPUB 3.3 conversion.
 * Downscales images exceeding [MAX_DIMENSION_PX] and re-encodes large raster assets to WebP,
 * keeping the original bytes when decoding fails or WebP is not smaller.
 */
internal object OfflineImageWebpEncoder {
    private const val MAX_DIMENSION_PX = 1600
    private const val MIN_BYTES_TO_REENCODE = 128 * 1024
    private const val WEBP_QUALITY = 82

    fun reencodeIfBeneficial(rawBytes: ByteArray, mediaType: String): Pair<ByteArray, String>? {
        val mt = mediaType.lowercase()
        if (mt == "image/svg+xml" || mt == "image/gif") return null
        if (rawBytes.size < MIN_BYTES_TO_REENCODE && mt == "image/webp") return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val maxSide = max(bounds.outWidth, bounds.outHeight)
        val needsResize = maxSide > MAX_DIMENSION_PX
        if (!needsResize && rawBytes.size < MIN_BYTES_TO_REENCODE) return null

        var sample = 1
        while (maxSide / (sample * 2) >= MAX_DIMENSION_PX) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null
        val target = if (max(decoded.width, decoded.height) > MAX_DIMENSION_PX) {
            val scale = MAX_DIMENSION_PX.toFloat() / max(decoded.width, decoded.height).toFloat()
            val w = (decoded.width * scale).roundToInt().coerceAtLeast(1)
            val h = (decoded.height * scale).roundToInt().coerceAtLeast(1)
            try {
                Bitmap.createScaledBitmap(decoded, w, h, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } catch (t: Throwable) {
                decoded.recycle()
                throw t
            }
        } else {
            decoded
        }

        return try {
            val out = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            if (!target.compress(format, WEBP_QUALITY, out)) return null
            val webpBytes = out.toByteArray()
            if (webpBytes.isNotEmpty() && (needsResize || webpBytes.size < rawBytes.size)) {
                webpBytes to "image/webp"
            } else {
                null
            }
        } finally {
            target.recycle()
        }
    }
}
