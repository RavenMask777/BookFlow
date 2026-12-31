package app.bookflow.core.epub

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

class UnsafeArchivePathException(message: String) : SecurityException(message)
class ZipBombException(message: String) : SecurityException(message)

object ArchivePathGuard {
    const val MAX_PATH_LENGTH = 512
    const val MAX_ARCHIVE_ENTRIES = 20_000
    const val MAX_ENTRY_BYTES = 32 * 1024 * 1024 // 32 MiB per resource cap
    const val MAX_COMPRESSION_RATIO = 100.0
    const val RATIO_CHECK_MIN_UNCOMPRESSED_BYTES = 1024 * 1024L

    /**
     * Normalizes an archive path or relative href against an optional base directory.
     * Rejects NUL bytes, path traversal above archive root, overlong paths, and control chars.
     */
    fun normalize(rawPath: String, baseDir: String = ""): String {
        if (rawPath.indexOf('\u0000') >= 0) {
            throw UnsafeArchivePathException("NUL byte in archive path")
        }
        val decoded = decodePercentSafe(rawPath)
        if (decoded.indexOf('\u0000') >= 0) {
            throw UnsafeArchivePathException("Encoded NUL byte in archive path")
        }
        if (decoded.length > MAX_PATH_LENGTH) {
            throw UnsafeArchivePathException("Archive path exceeds $MAX_PATH_LENGTH characters")
        }
        val withoutFragment = decoded.substringBefore('#').substringBefore('?')
        val slashUnified = withoutFragment.replace('\\', '/').trim()
        if (slashUnified.startsWith("/") || isWindowsDrivePath(slashUnified)) {
            throw UnsafeArchivePathException("Absolute path rejected: $rawPath")
        }

        val combined = if (baseDir.isBlank()) {
            slashUnified
        } else {
            val cleanBase = baseDir.replace('\\', '/').trim().trim('/')
            if (cleanBase.isEmpty()) slashUnified else "$cleanBase/$slashUnified"
        }

        val stack = ArrayDeque<String>()
        for (segment in combined.split('/')) {
            if (segment.isEmpty() || segment == ".") continue
            if (segment == "..") {
                if (stack.isEmpty()) {
                    throw UnsafeArchivePathException("Path traversal escapes archive root: $rawPath")
                }
                stack.removeLast()
                continue
            }
            if (segment.any { it.code < 0x20 }) {
                throw UnsafeArchivePathException("Control character in path segment")
            }
            stack.addLast(segment)
        }
        return stack.joinToString("/")
    }

    private fun isWindowsDrivePath(path: String): Boolean {
        if (path.length < 3) return false
        val c = path[0]
        return ((c in 'a'..'z') || (c in 'A'..'Z')) && path[1] == ':' && path[2] == '/'
    }

    private fun decodePercentSafe(input: String): String {
        if (input.indexOf('%') < 0) return input
        return try {
            // Preserve '+' literally inside EPUB filenames (spaces are %20, not '+')
            URLDecoder.decode(input.replace("+", "%2B"), StandardCharsets.UTF_8.name())
        } catch (_: IllegalArgumentException) {
            input
        }
    }

    fun copyBoundedStream(
        input: InputStream,
        output: java.io.OutputStream,
        declaredCompressedSize: Long = -1L,
        maxBytes: Int = MAX_ENTRY_BYTES
    ): Long {
        val buf = ByteArray(16 * 1024)
        var totalRead = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            totalRead += read
            if (totalRead > maxBytes) {
                throw ZipBombException("Resource exceeded $maxBytes byte decompression cap")
            }
            if (
                declaredCompressedSize > 0L &&
                totalRead >= RATIO_CHECK_MIN_UNCOMPRESSED_BYTES &&
                (totalRead.toDouble() / declaredCompressedSize.toDouble()) > MAX_COMPRESSION_RATIO
            ) {
                throw ZipBombException("Suspicious compression ratio (> $MAX_COMPRESSION_RATIO:1)")
            }
            output.write(buf, 0, read)
        }
        return totalRead
    }

    fun readBoundedStream(
        input: InputStream,
        declaredCompressedSize: Long = -1L,
        maxBytes: Int = MAX_ENTRY_BYTES,
        expectedSizeHint: Long = -1L
    ): ByteArray {
        val initialCapacity = when {
            expectedSizeHint in 1L..maxBytes.toLong() -> expectedSizeHint.toInt().coerceAtMost(2 * 1024 * 1024)
            declaredCompressedSize in 1L..maxBytes.toLong() -> (declaredCompressedSize.toInt() * 2).coerceIn(4096, 1024 * 1024)
            else -> 4096
        }
        val out = ByteArrayOutputStream(initialCapacity)
        copyBoundedStream(
            input = input,
            output = out,
            declaredCompressedSize = declaredCompressedSize,
            maxBytes = maxBytes
        )
        return out.toByteArray()
    }
}
