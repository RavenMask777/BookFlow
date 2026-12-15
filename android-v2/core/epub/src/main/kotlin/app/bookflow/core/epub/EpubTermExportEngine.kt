package app.bookflow.core.epub

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.Locale
import java.util.regex.Pattern
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

data class TermReplacementSpec(
    val originalTerm: String,
    val replacementTerm: String,
    val caseSensitive: Boolean = false,
    val wholeWord: Boolean = true,
    val enabled: Boolean = true
)

data class EpubTermExportResult(
    val modifiedEntryCount: Int,
    val totalReplacements: Int,
    val outputBytesWritten: Long
)

/**
 * Non-destructive EPUB term replacement & export engine (v1.6.0 parity).
 * Never alters the source EPUB file; streams a new EPUB copy where active glossary
 * rules are applied strictly to visible prose text nodes while keeping XML structure,
 * tags, attributes, scripts, styles, SVGs, CSS, fonts, and images intact.
 */
object EpubTermExportEngine {

    private val SKIP_TAGS = setOf("head", "title", "script", "style", "svg", "noscript", "template")
    private val XML_ENTITY_REGEX = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z][a-zA-Z0-9]*);")

    private val COMMON_ENTITIES = mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to "\u00A0",
        "mdash" to "\u2014",
        "ndash" to "\u2013",
        "rsquo" to "\u2019",
        "lsquo" to "\u2018",
        "rdquo" to "\u201D",
        "ldquo" to "\u201C",
        "hellip" to "\u2026",
        "copy" to "\u00A9",
        "reg" to "\u00AE",
        "trade" to "\u2122",
        "ensp" to "\u2002",
        "emsp" to "\u2003",
        "thinsp" to "\u2009",
        "shy" to "\u00AD",
        "prime" to "\u2032",
        "Prime" to "\u2033"
    )

    private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '_'

    fun compileActiveRules(rules: List<TermReplacementSpec>): List<TermReplacementSpec> =
        rules
            .filter { it.enabled && it.originalTerm.isNotEmpty() && it.originalTerm != it.replacementTerm }
            .withIndex()
            .sortedWith(compareByDescending<IndexedValue<TermReplacementSpec>> { it.value.originalTerm.length }.thenBy { it.index })
            .map { it.value }

    class CompiledTermReplacer internal constructor(
        private val active: List<TermReplacementSpec>,
        private val combinedPattern: Pattern
    ) {
        /**
         * Global, non-overlapping, longest-match-first plain text replacement.
         * Replacement output is never re-scanned by subsequent rules.
         */
        fun replacePlainText(text: String): Pair<String, Int> {
            if (text.isEmpty()) return text to 0
            val matcher = combinedPattern.matcher(text)

            var lastEnd = 0
            var count = 0
            var out: StringBuilder? = null

            while (matcher.find()) {
                var matchedRule: TermReplacementSpec? = null
                for (i in active.indices) {
                    if (matcher.start(i + 1) >= 0) {
                        matchedRule = active[i]
                        break
                    }
                }
                if (matchedRule == null) continue
                val sb = out ?: StringBuilder(text.length + 32).also { out = it }
                sb.append(text, lastEnd, matcher.start())
                sb.append(matchedRule.replacementTerm)
                lastEnd = matcher.end()
                count++
            }

            if (count == 0 || out == null) return text to 0
            out!!.append(text, lastEnd, text.length)
            return out!!.toString() to count
        }

        /**
         * Replaces visible prose text nodes inside XHTML/HTML/NCX documents while preserving:
         * - XML prolog, DOCTYPE, CDATA, comments
         * - Tags and attributes (never modifies id, class, href, alt, src, etc.)
         * - <head>, <title>, <script>, <style>, <svg>, <noscript>, <template> subtrees
         * Chunks with zero rule matches remain byte-for-byte identical.
         */
        fun replaceVisibleProseInXhtml(xhtml: String): Pair<String, Int> {
            if (xhtml.isEmpty()) return xhtml to 0

            val out = StringBuilder(xhtml.length + 64)
            val skipStack = ArrayList<String>()
            var totalReplaced = 0
            var i = 0
            val n = xhtml.length

            while (i < n) {
                val ch = xhtml[i]
                if (ch == '<') {
                    when {
                        xhtml.startsWith("<!--", i) -> {
                            val end = xhtml.indexOf("-->", i + 4)
                            val stop = if (end >= 0) end + 3 else n
                            out.append(xhtml, i, stop)
                            i = stop
                        }
                        xhtml.startsWith("<![CDATA[", i) -> {
                            val end = xhtml.indexOf("]]>", i + 9)
                            val stop = if (end >= 0) end + 3 else n
                            out.append(xhtml, i, stop)
                            i = stop
                        }
                        xhtml.startsWith("<?", i) -> {
                            val end = xhtml.indexOf("?>", i + 2)
                            val stop = if (end >= 0) end + 2 else n
                            out.append(xhtml, i, stop)
                            i = stop
                        }
                        xhtml.startsWith("<!", i) -> {
                            val end = findTagEnd(xhtml, i + 2)
                            out.append(xhtml, i, end)
                            i = end
                        }
                        else -> {
                            val end = findTagEnd(xhtml, i + 1)
                            val rawTag = xhtml.substring(i, end)
                            updateSkipStack(rawTag, skipStack)
                            out.append(rawTag)
                            i = end
                        }
                    }
                } else {
                    val nextTag = xhtml.indexOf('<', i)
                    val stop = if (nextTag >= 0) nextTag else n
                    if (skipStack.isNotEmpty() || isSliceBlank(xhtml, i, stop)) {
                        out.append(xhtml, i, stop)
                    } else {
                        val rawChunk = xhtml.substring(i, stop)
                        val decoded = decodeEntitiesForMatching(rawChunk)
                        val (replaced, count) = replacePlainText(decoded)
                        if (count > 0) {
                            totalReplaced += count
                            out.append(escapeXmlText(replaced))
                        } else {
                            out.append(rawChunk)
                        }
                    }
                    i = stop
                }
            }

            if (totalReplaced == 0) return xhtml to 0
            return out.toString() to totalReplaced
        }
    }

    fun compileTermReplacer(rules: List<TermReplacementSpec>): CompiledTermReplacer? {
        val active = compileActiveRules(rules)
        if (active.isEmpty()) return null
        val patternParts = active.map { rule ->
            val escaped = Pattern.quote(rule.originalTerm)
            val prefix = if (rule.wholeWord && isWordChar(rule.originalTerm.first())) "(?<![\\p{L}\\p{N}_])" else ""
            val suffix = if (rule.wholeWord && isWordChar(rule.originalTerm.last())) "(?![\\p{L}\\p{N}_])" else ""
            val caseFlag = if (rule.caseSensitive) "(?-i:$escaped)" else "(?i:$escaped)"
            "($prefix$caseFlag$suffix)"
        }
        val combined = Pattern.compile(patternParts.joinToString("|"), Pattern.UNICODE_CASE)
        return CompiledTermReplacer(active, combined)
    }

    /**
     * Global, non-overlapping, longest-match-first plain text replacement.
     * Replacement output is never re-scanned by subsequent rules.
     */
    fun splitAndReplacePlainText(text: String, rules: List<TermReplacementSpec>): Pair<String, Int> {
        if (text.isEmpty()) return text to 0
        val compiled = compileTermReplacer(rules) ?: return text to 0
        return compiled.replacePlainText(text)
    }

    private fun isSliceBlank(s: String, start: Int, end: Int): Boolean {
        for (idx in start until end) {
            if (!s[idx].isWhitespace()) return false
        }
        return true
    }

    internal fun decodeEntitiesForMatching(rawChunk: String): String {
        if (!rawChunk.contains('&')) return rawChunk
        return XML_ENTITY_REGEX.replace(rawChunk) { mr ->
            val key = mr.groupValues[1]
            when {
                key.startsWith("#x", ignoreCase = true) -> {
                    val cp = key.substring(2).toIntOrNull(16)
                    if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else mr.value
                }
                key.startsWith("#") -> {
                    val cp = key.substring(1).toIntOrNull(10)
                    if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else mr.value
                }
                else -> COMMON_ENTITIES[key] ?: mr.value
            }
        }
    }

    internal fun escapeXmlText(text: String): String {
        val sb = StringBuilder(text.length + 8)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Replaces visible prose text nodes inside XHTML/HTML/NCX documents while preserving:
     * - XML prolog, DOCTYPE, CDATA, comments
     * - Tags and attributes (never modifies id, class, href, alt, src, etc.)
     * - <head>, <title>, <script>, <style>, <svg>, <noscript>, <template> subtrees
     * Chunks with zero rule matches remain byte-for-byte identical.
     */
    fun replaceVisibleProseInXhtml(xhtml: String, rules: List<TermReplacementSpec>): Pair<String, Int> {
        if (xhtml.isEmpty()) return xhtml to 0
        val compiled = compileTermReplacer(rules) ?: return xhtml to 0
        return compiled.replaceVisibleProseInXhtml(xhtml)
    }

    private fun findTagEnd(s: String, start: Int): Int {
        var quote: Char? = null
        var idx = start
        val len = s.length
        while (idx < len) {
            val c = s[idx]
            if (quote != null) {
                if (c == quote) quote = null
            } else {
                if (c == '"' || c == '\'') {
                    quote = c
                } else if (c == '>') {
                    return idx + 1
                }
            }
            idx++
        }
        return len
    }

    private fun updateSkipStack(rawTag: String, skipStack: ArrayList<String>) {
        if (rawTag.length < 3) return
        val inner = rawTag.substring(1, rawTag.length - 1).trim()
        if (inner.isEmpty()) return
        val isClosing = inner.startsWith('/')
        val body = if (isClosing) inner.substring(1).trim() else inner
        val nameEnd = body.indexOfFirst { it.isWhitespace() || it == '/' }
        val rawName = if (nameEnd >= 0) body.substring(0, nameEnd) else body
        val localName = rawName.substringAfter(':').lowercase(Locale.ROOT)
        if (localName !in SKIP_TAGS) return

        if (isClosing) {
            val lastIdx = skipStack.lastIndexOf(localName)
            if (lastIdx >= 0) {
                for (k in skipStack.lastIndex downTo lastIdx) {
                    skipStack.removeAt(k)
                }
            }
        } else if (!inner.endsWith('/')) {
            skipStack.add(localName)
        }
    }

    private fun isProseArchiveEntry(entryName: String): Boolean {
        val ext = entryName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext == "xhtml" || ext == "html" || ext == "htm" || ext == "ncx"
    }

    /**
     * Scans prose files in [sourceEpub] in read-only mode to estimate how many entries and
     * occurrences active glossary rules will modify during export.
     */
    fun previewReplacementSummary(
        sourceEpub: File,
        rules: List<TermReplacementSpec>
    ): EpubTermExportResult {
        val compiled = compileTermReplacer(rules)
        if (compiled == null || !sourceEpub.isFile) {
            return EpubTermExportResult(modifiedEntryCount = 0, totalReplacements = 0, outputBytesWritten = 0L)
        }
        var modifiedEntries = 0
        var totalReplacements = 0
        ZipFile(sourceEpub).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || !isProseArchiveEntry(entry.name)) continue
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                val text = String(bytes, Charsets.UTF_8)
                val (_, count) = compiled.replaceVisibleProseInXhtml(text)
                if (count > 0) {
                    modifiedEntries++
                    totalReplacements += count
                }
            }
        }
        return EpubTermExportResult(
            modifiedEntryCount = modifiedEntries,
            totalReplacements = totalReplacements,
            outputBytesWritten = 0L
        )
    }

    /**
     * Creates a new modified EPUB ZIP copy streamed to [outputStream].
     * Strictly guarantees:
     * - [sourceEpub] is opened read-only and never modified.
     * - `mimetype` entry is written first as uncompressed ZipEntry.STORED per EPUB OCF spec.
     * - Active glossary rules rewrite only visible prose text nodes in XHTML/HTML/NCX entries.
     * - Fonts, CSS, images, META-INF, OPF, and unmatched entries are copied byte-for-byte.
     */
    fun exportModifiedEpub(
        sourceEpub: File,
        outputStream: OutputStream,
        rules: List<TermReplacementSpec>
    ): EpubTermExportResult {
        require(sourceEpub.isFile) { "Source EPUB file does not exist: ${sourceEpub.absolutePath}" }
        val compiled = compileTermReplacer(rules)
        var modifiedEntries = 0
        var totalReplacements = 0

        val countingOut = CountingOutputStream(outputStream)
        ZipFile(sourceEpub).use { zip ->
            ZipOutputStream(countingOut).use { zos ->
                val allEntries = zip.entries().toList().filterNot { it.isDirectory }
                val mimetypeEntry = allEntries.firstOrNull { it.name.equals("mimetype", ignoreCase = true) }
                if (mimetypeEntry != null) {
                    val mimeBytes = zip.getInputStream(mimetypeEntry).use { it.readBytes() }
                    writeStoredEntry(zos, "mimetype", mimeBytes)
                }

                for (entry in allEntries) {
                    if (entry.name.equals("mimetype", ignoreCase = true)) continue
                    val rawBytes = zip.getInputStream(entry).use { it.readBytes() }
                    val outBytes = if (compiled != null && isProseArchiveEntry(entry.name)) {
                        val originalText = String(rawBytes, Charsets.UTF_8)
                        val (replacedText, count) = compiled.replaceVisibleProseInXhtml(originalText)
                        if (count > 0) {
                            modifiedEntries++
                            totalReplacements += count
                            replacedText.toByteArray(Charsets.UTF_8)
                        } else {
                            rawBytes
                        }
                    } else {
                        rawBytes
                    }

                    val copyEntry = ZipEntry(entry.name).apply {
                        if (entry.time > 0L) time = entry.time
                    }
                    zos.putNextEntry(copyEntry)
                    zos.write(outBytes)
                    zos.closeEntry()
                }
            }
        }

        return EpubTermExportResult(
            modifiedEntryCount = modifiedEntries,
            totalReplacements = totalReplacements,
            outputBytesWritten = countingOut.bytesWritten
        )
    }

    fun exportArchiveImagesAsZip(
        archive: EpubArchiveSession,
        imagePaths: List<String>,
        outputStream: OutputStream
    ): Int {
        var added = 0
        val usedNames = HashSet<String>()
        ZipOutputStream(outputStream).use { zos ->
            for (path in imagePaths) {
                val bytes = archive.readEntryBytes(path) ?: continue
                if (bytes.isEmpty()) continue
                val baseName = path.substringAfterLast('/').ifBlank { "image_${added + 1}.bin" }
                var zipEntryName = baseName
                var suffix = 2
                while (!usedNames.add(zipEntryName.lowercase(Locale.ROOT))) {
                    val stem = baseName.substringBeforeLast('.', baseName)
                    val ext = baseName.substringAfterLast('.', "")
                    zipEntryName = if (ext.isNotEmpty() && ext != baseName) "${stem}_${suffix}.$ext" else "${stem}_$suffix"
                    suffix++
                }
                zos.putNextEntry(ZipEntry(zipEntryName))
                zos.write(bytes)
                zos.closeEntry()
                added++
            }
        }
        return added
    }

    private fun writeStoredEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        val crc = CRC32().apply { update(data) }.value
        val stored = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = data.size.toLong()
            compressedSize = data.size.toLong()
            this.crc = crc
        }
        zos.putNextEntry(stored)
        zos.write(data)
        zos.closeEntry()
    }

    private class CountingOutputStream(private val delegate: OutputStream) : OutputStream() {
        var bytesWritten: Long = 0L
            private set

        override fun write(b: Int) {
            delegate.write(b)
            bytesWritten++
        }

        override fun write(b: ByteArray) {
            delegate.write(b)
            bytesWritten += b.size
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            delegate.write(b, off, len)
            bytesWritten += len
        }

        override fun flush() {
            delegate.flush()
        }

        override fun close() {
            // Do not close outer OutputStream when used inside ZipOutputStream unless caller owns it
            delegate.flush()
        }
    }
}
