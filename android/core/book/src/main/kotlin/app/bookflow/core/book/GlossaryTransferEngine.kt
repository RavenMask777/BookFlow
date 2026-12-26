package app.bookflow.core.book

import java.util.Locale

enum class GlossaryPackFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    JSON("JSON Pack (.json)", "json", "application/json"),
    CSV("CSV (.csv)", "csv", "text/csv"),
    TSV("TSV (.tsv)", "tsv", "text/tab-separated-values")
}

enum class GlossaryFilterMode(val label: String) {
    ALL("All"),
    THIS_BOOK("This Book"),
    GLOBAL("Global"),
    ACTIVE("Active"),
    DISABLED("Off")
}

enum class GlossaryConflictStrategy(val label: String) {
    SKIP_EXISTING("Skip duplicates"),
    OVERWRITE_EXISTING("Update existing")
}

data class GlossaryTransferEntry(
    val originalTerm: String,
    val replacementTerm: String,
    val caseSensitive: Boolean = false,
    val wholeWord: Boolean = true,
    val enabled: Boolean = true,
    val isGlobal: Boolean = false
)

data class GlossaryParseResult(
    val entries: List<GlossaryTransferEntry>,
    val skippedInvalid: Int,
    val detectedFormat: GlossaryPackFormat,
    val truncated: Boolean = false
)

data class GlossaryMergeResult<T>(
    val merged: List<T>,
    val added: Int,
    val updated: Int,
    val skipped: Int
)

/**
 * Pure Kotlin, zero-network glossary pack codec, filter, and content-aware merge engine.
 * Avoids Android `org.json` so all logic stays directly testable via JVM JUnit tests.
 */
object GlossaryTransferEngine {
    const val FORMAT_ID = "bookflow-glossary"
    const val FORMAT_VERSION = 1
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_IMPORT_ENTRIES = 5_000
    const val MAX_TERM_LENGTH = 200
    private const val MAX_JSON_DEPTH = 32
    private const val GLOBAL_SCOPE_KEY = "__global__"

    private val UNSAFE_FILE_CHARS_REGEX = Regex("""[\\/:*?"<>|\u0000-\u001F\u007F]+""")

    private val ORIGINAL_HEADERS = setOf("original", "originalterm", "original_term", "from", "source", "term")
    private val REPLACEMENT_HEADERS = setOf("replacement", "replacementterm", "replacement_term", "to", "target", "replace")
    private val WHOLE_WORD_HEADERS = setOf("wholeword", "whole_word", "wordboundary", "word_boundary")
    private val CASE_HEADERS = setOf("casesensitive", "case_sensitive", "matchcase", "match_case")
    private val ENABLED_HEADERS = setOf("enabled", "active")
    private val SCOPE_HEADERS = setOf("scope", "bookid", "book_id", "global", "isglobal", "is_global")

    fun normalizeRuleKey(
        originalTerm: String,
        caseSensitive: Boolean,
        wholeWord: Boolean,
        bookId: String?
    ): String {
        val cleanTerm = originalTerm.trim()
        val termKey = if (caseSensitive) cleanTerm else cleanTerm.lowercase(Locale.ROOT)
        val scopeKey = bookId?.trim()?.takeIf { it.isNotEmpty() && it != GLOBAL_SCOPE_KEY } ?: GLOBAL_SCOPE_KEY
        val flags = (if (caseSensitive) "c" else "i") + (if (wholeWord) "w" else "s")
        return "$scopeKey\u0000$flags\u0000$termKey"
    }

    fun buildExportFileName(bookTitle: String?, format: GlossaryPackFormat): String {
        val stem = bookTitle
            ?.trim()
            ?.replace(UNSAFE_FILE_CHARS_REGEX, "_")
            ?.trim('_')
            ?.take(36)
            ?.ifBlank { "bookflow" }
            ?: "bookflow"
        return "${stem}_glossary.${format.extension}"
    }

    fun detectFormat(fileName: String?, content: String): GlossaryPackFormat {
        val ext = fileName?.trim()?.lowercase(Locale.ROOT)?.substringAfterLast('.', "") ?: ""
        when (ext) {
            "json" -> return GlossaryPackFormat.JSON
            "tsv", "tab" -> return GlossaryPackFormat.TSV
            "csv" -> return GlossaryPackFormat.CSV
        }
        val stripped = stripBom(content).trimStart()
        if (stripped.startsWith("{") || stripped.startsWith("[")) {
            return GlossaryPackFormat.JSON
        }
        val firstLine = stripped.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        return if (firstLine.contains('\t')) GlossaryPackFormat.TSV else GlossaryPackFormat.CSV
    }

    fun export(
        entries: List<GlossaryTransferEntry>,
        format: GlossaryPackFormat,
        bookTitle: String? = null,
        exportedAtMs: Long = 0L
    ): String = when (format) {
        GlossaryPackFormat.JSON -> exportJson(entries, bookTitle, exportedAtMs)
        GlossaryPackFormat.CSV, GlossaryPackFormat.TSV -> exportDelimited(entries, format)
    }

    fun exportJson(
        entries: List<GlossaryTransferEntry>,
        bookTitle: String? = null,
        exportedAtMs: Long = 0L
    ): String {
        val sb = StringBuilder(entries.size * 120 + 128)
        sb.append("{\n")
        sb.append("  \"format\": \"").append(FORMAT_ID).append("\",\n")
        sb.append("  \"version\": ").append(FORMAT_VERSION).append(",\n")
        sb.append("  \"exportedAtMs\": ").append(exportedAtMs).append(",\n")
        if (!bookTitle.isNullOrBlank()) {
            sb.append("  \"bookTitle\": \"").append(escapeJsonString(bookTitle.trim())).append("\",\n")
        }
        sb.append("  \"rules\": [")
        if (entries.isNotEmpty()) {
            sb.append('\n')
            entries.forEachIndexed { idx, entry ->
                sb.append("    {\n")
                sb.append("      \"originalTerm\": \"").append(escapeJsonString(entry.originalTerm.trim())).append("\",\n")
                sb.append("      \"replacementTerm\": \"").append(escapeJsonString(entry.replacementTerm.trim())).append("\",\n")
                sb.append("      \"caseSensitive\": ").append(entry.caseSensitive).append(",\n")
                sb.append("      \"wholeWord\": ").append(entry.wholeWord).append(",\n")
                sb.append("      \"enabled\": ").append(entry.enabled).append(",\n")
                sb.append("      \"scope\": \"").append(if (entry.isGlobal) "global" else "book").append("\"\n")
                sb.append("    }")
                if (idx < entries.lastIndex) sb.append(',')
                sb.append('\n')
            }
            sb.append("  ")
        }
        sb.append("]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun exportDelimited(
        entries: List<GlossaryTransferEntry>,
        format: GlossaryPackFormat
    ): String {
        require(format == GlossaryPackFormat.CSV || format == GlossaryPackFormat.TSV) {
            "Expected CSV or TSV format"
        }
        val delimiter = if (format == GlossaryPackFormat.TSV) '\t' else ','
        val sb = StringBuilder(entries.size * 64 + 64)
        sb.append("original").append(delimiter)
            .append("replacement").append(delimiter)
            .append("wholeWord").append(delimiter)
            .append("caseSensitive").append(delimiter)
            .append("enabled").append(delimiter)
            .append("scope").append('\n')
        for (entry in entries) {
            sb.append(escapeDelimitedField(entry.originalTerm.trim(), delimiter)).append(delimiter)
                .append(escapeDelimitedField(entry.replacementTerm.trim(), delimiter)).append(delimiter)
                .append(entry.wholeWord).append(delimiter)
                .append(entry.caseSensitive).append(delimiter)
                .append(entry.enabled).append(delimiter)
                .append(if (entry.isGlobal) "global" else "book")
                .append('\n')
        }
        return sb.toString()
    }

    fun parse(rawContent: String, fileName: String? = null): GlossaryParseResult {
        val cleaned = stripBom(rawContent)
        require(cleaned.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
            "Glossary file exceeds ${MAX_IMPORT_BYTES / (1024 * 1024)} MB limit"
        }
        val format = detectFormat(fileName, cleaned)
        if (cleaned.isBlank()) {
            return GlossaryParseResult(emptyList(), skippedInvalid = 0, detectedFormat = format)
        }
        return when (format) {
            GlossaryPackFormat.JSON -> parseJson(cleaned)
            GlossaryPackFormat.CSV -> parseDelimited(cleaned, ',', GlossaryPackFormat.CSV)
            GlossaryPackFormat.TSV -> parseDelimited(cleaned, '\t', GlossaryPackFormat.TSV)
        }
    }

    fun matchesFilter(
        originalTerm: String,
        replacementTerm: String,
        isGlobal: Boolean,
        enabled: Boolean,
        query: String,
        mode: GlossaryFilterMode
    ): Boolean {
        val matchesMode = when (mode) {
            GlossaryFilterMode.ALL -> true
            GlossaryFilterMode.THIS_BOOK -> !isGlobal
            GlossaryFilterMode.GLOBAL -> isGlobal
            GlossaryFilterMode.ACTIVE -> enabled
            GlossaryFilterMode.DISABLED -> !enabled
        }
        if (!matchesMode) return false
        val q = query.trim()
        if (q.isEmpty()) return true
        return originalTerm.contains(q, ignoreCase = true) || replacementTerm.contains(q, ignoreCase = true)
    }

    fun formatImportSummary(added: Int, updated: Int, skipped: Int, invalid: Int, truncated: Boolean): String {
        val parts = mutableListOf<String>()
        if (added > 0) parts.add("$added added")
        if (updated > 0) parts.add("$updated updated")
        if (skipped > 0) parts.add("$skipped skipped")
        if (invalid > 0) parts.add("$invalid invalid")
        if (parts.isEmpty()) return "No glossary rules imported"
        val base = "Glossary: ${parts.joinToString(", ")}"
        return if (truncated) "$base (capped at $MAX_IMPORT_ENTRIES)" else base
    }

    fun <T> mergeRules(
        existing: List<T>,
        incoming: List<GlossaryTransferEntry>,
        targetBookId: String?,
        strategy: GlossaryConflictStrategy,
        keyOf: (T) -> String,
        createNew: (entry: GlossaryTransferEntry, resolvedBookId: String?, index: Int) -> T,
        updateExisting: (current: T, entry: GlossaryTransferEntry, resolvedBookId: String?) -> T
    ): GlossaryMergeResult<T> {
        if (incoming.isEmpty()) {
            return GlossaryMergeResult(existing, added = 0, updated = 0, skipped = 0)
        }
        val list = existing.toMutableList()
        val indexByKey = HashMap<String, Int>(list.size + incoming.size)
        list.forEachIndexed { idx, item -> indexByKey[keyOf(item)] = idx }

        var added = 0
        var updated = 0
        var skipped = 0
        val newItems = ArrayList<T>()

        incoming.forEachIndexed { idx, entry ->
            val orig = entry.originalTerm.trim()
            val repl = entry.replacementTerm.trim()
            if (orig.isEmpty() || repl.isEmpty()) {
                skipped++
                return@forEachIndexed
            }
            val resolvedBookId = if (entry.isGlobal || targetBookId.isNullOrBlank()) null else targetBookId
            val key = normalizeRuleKey(orig, entry.caseSensitive, entry.wholeWord, resolvedBookId)
            val existingIdx = indexByKey[key]
            if (existingIdx != null) {
                if (strategy == GlossaryConflictStrategy.OVERWRITE_EXISTING) {
                    if (existingIdx >= 0) {
                        list[existingIdx] = updateExisting(list[existingIdx], entry, resolvedBookId)
                    } else {
                        val newIdx = -(existingIdx + 1)
                        newItems[newIdx] = updateExisting(newItems[newIdx], entry, resolvedBookId)
                    }
                    updated++
                } else {
                    skipped++
                }
            } else {
                val created = createNew(entry, resolvedBookId, idx)
                newItems.add(created)
                indexByKey[key] = -newItems.size
                added++
            }
        }

        return GlossaryMergeResult(
            merged = newItems + list,
            added = added,
            updated = updated,
            skipped = skipped
        )
    }

    private fun parseJson(content: String): GlossaryParseResult {
        val parsed = MiniJsonParser(content).parseRoot()
        val rulesList: List<Any?> = when (parsed) {
            is List<*> -> parsed
            is Map<*, *> -> {
                val rulesNode = parsed["rules"] ?: parsed["glossary"] ?: parsed["entries"]
                rulesNode as? List<*> ?: throw IllegalArgumentException(
                    "JSON file does not contain a 'rules' or 'glossary' array"
                )
            }
            else -> throw IllegalArgumentException("Expected a JSON object or array of glossary rules")
        }

        val out = ArrayList<GlossaryTransferEntry>(minOf(rulesList.size, MAX_IMPORT_ENTRIES))
        var skippedInvalid = 0
        var truncated = false

        for (item in rulesList) {
            if (out.size >= MAX_IMPORT_ENTRIES) {
                truncated = true
                break
            }
            val obj = item as? Map<*, *>
            if (obj == null) {
                skippedInvalid++
                continue
            }
            val original = readStringField(obj, "originalTerm", "original", "from", "source")?.trim().orEmpty()
            val replacement = readStringField(obj, "replacementTerm", "replacement", "to", "target")?.trim().orEmpty()
            if (original.isEmpty() || replacement.isEmpty() ||
                original.length > MAX_TERM_LENGTH || replacement.length > MAX_TERM_LENGTH
            ) {
                skippedInvalid++
                continue
            }
            val caseSensitive = readBooleanField(obj, "caseSensitive", "case_sensitive", defaultValue = false)
            val wholeWord = readBooleanField(obj, "wholeWord", "whole_word", defaultValue = true)
            val enabled = readBooleanField(obj, "enabled", "active", defaultValue = true)
            val isGlobal = readIsGlobalField(obj)
            out.add(
                GlossaryTransferEntry(
                    originalTerm = original,
                    replacementTerm = replacement,
                    caseSensitive = caseSensitive,
                    wholeWord = wholeWord,
                    enabled = enabled,
                    isGlobal = isGlobal
                )
            )
        }
        return GlossaryParseResult(out, skippedInvalid, GlossaryPackFormat.JSON, truncated)
    }

    private fun parseDelimited(
        content: String,
        delimiter: Char,
        format: GlossaryPackFormat
    ): GlossaryParseResult {
        val rows = parseRfc4180Rows(content, delimiter)
        if (rows.isEmpty()) {
            return GlossaryParseResult(emptyList(), skippedInvalid = 0, detectedFormat = format)
        }

        var startRow = 0
        var origIdx = 0
        var replIdx = 1
        var wholeIdx = 2
        var caseIdx = 3
        var enabledIdx = 4
        var scopeIdx = 5

        val firstRowNormalized = rows[0].map { it.trim().lowercase(Locale.ROOT) }
        val looksLikeHeader = firstRowNormalized.any { it in ORIGINAL_HEADERS } &&
            firstRowNormalized.any { it in REPLACEMENT_HEADERS }
        if (looksLikeHeader) {
            startRow = 1
            origIdx = firstRowNormalized.indexOfFirst { it in ORIGINAL_HEADERS }
            replIdx = firstRowNormalized.indexOfFirst { it in REPLACEMENT_HEADERS }
            wholeIdx = firstRowNormalized.indexOfFirst { it in WHOLE_WORD_HEADERS }
            caseIdx = firstRowNormalized.indexOfFirst { it in CASE_HEADERS }
            enabledIdx = firstRowNormalized.indexOfFirst { it in ENABLED_HEADERS }
            scopeIdx = firstRowNormalized.indexOfFirst { it in SCOPE_HEADERS }
        }

        val out = ArrayList<GlossaryTransferEntry>(minOf(rows.size, MAX_IMPORT_ENTRIES))
        var skippedInvalid = 0
        var truncated = false

        for (i in startRow until rows.size) {
            val row = rows[i]
            if (row.all { it.isBlank() }) continue
            if (row.size == 1 && row[0].trimStart().startsWith("#")) continue
            if (out.size >= MAX_IMPORT_ENTRIES) {
                truncated = true
                break
            }
            val original = row.getOrNull(origIdx)?.trim().orEmpty()
            val replacement = row.getOrNull(replIdx)?.trim().orEmpty()
            if (original.isEmpty() || replacement.isEmpty() ||
                original.length > MAX_TERM_LENGTH || replacement.length > MAX_TERM_LENGTH
            ) {
                skippedInvalid++
                continue
            }
            val wholeWord = parseOptionalBool(row.getOrNull(wholeIdx), defaultValue = true)
            val caseSensitive = parseOptionalBool(row.getOrNull(caseIdx), defaultValue = false)
            val enabled = parseOptionalBool(row.getOrNull(enabledIdx), defaultValue = true)
            val rawScope = row.getOrNull(scopeIdx)?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val isGlobal = rawScope == "global" || rawScope == "all" || rawScope == "true" ||
                rawScope == "1" || rawScope == GLOBAL_SCOPE_KEY
            out.add(
                GlossaryTransferEntry(
                    originalTerm = original,
                    replacementTerm = replacement,
                    caseSensitive = caseSensitive,
                    wholeWord = wholeWord,
                    enabled = enabled,
                    isGlobal = isGlobal
                )
            )
        }
        return GlossaryParseResult(out, skippedInvalid, format, truncated)
    }

    private fun parseRfc4180Rows(input: String, delimiter: Char): List<List<String>> {
        val rows = ArrayList<List<String>>()
        val currentRow = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = input.length

        while (i < len) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && input[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    }
                    inQuotes = false
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> if (field.isEmpty()) inQuotes = true else field.append(ch)
                    delimiter -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < len && input[i + 1] == '\n') i++
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    private fun escapeDelimitedField(value: String, delimiter: Char): String {
        val needsQuote = value.contains(delimiter) || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuote) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun readStringField(obj: Map<*, *>, vararg keys: String): String? {
        for (key in keys) {
            val v = obj[key]
            if (v is String) return v
        }
        return null
    }

    private fun readBooleanField(obj: Map<*, *>, vararg keys: String, defaultValue: Boolean): Boolean {
        for (key in keys) {
            val v = obj[key] ?: continue
            if (v is Boolean) return v
            if (v is String) return parseOptionalBool(v, defaultValue)
            if (v is Number) return v.toInt() != 0
        }
        return defaultValue
    }

    private fun readIsGlobalField(obj: Map<*, *>): Boolean {
        val scopeRaw = obj["scope"]
        if (scopeRaw is String) {
            val norm = scopeRaw.trim().lowercase(Locale.ROOT)
            if (norm == "global" || norm == "all" || norm == GLOBAL_SCOPE_KEY) return true
            if (norm == "book" || norm == "local" || norm == "this_book") return false
        }
        val globalBool = obj["isGlobal"] ?: obj["global"]
        if (globalBool is Boolean) return globalBool
        if (obj.containsKey("bookId")) {
            val rawBook = obj["bookId"]
            return rawBook == null || rawBook.toString().let {
                it.isBlank() || it == "null" || it == GLOBAL_SCOPE_KEY
            }
        }
        return false
    }

    private fun parseOptionalBool(raw: String?, defaultValue: Boolean): Boolean {
        val clean = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when (clean) {
            "true", "1", "yes", "y", "on" -> true
            "false", "0", "no", "n", "off" -> false
            else -> defaultValue
        }
    }

    private fun stripBom(text: String): String =
        if (text.isNotEmpty() && text[0] == '\uFEFF') text.substring(1) else text

    private fun escapeJsonString(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseRoot(): Any? {
            val value = parseValue(0)
            skipWhitespace()
            if (pos < src.length) {
                throw IllegalArgumentException("Unexpected trailing token '${src[pos]}' at index $pos")
            }
            return value
        }

        fun parseValue(depth: Int = 0): Any? {
            if (depth > MAX_JSON_DEPTH) {
                throw IllegalArgumentException("JSON nesting exceeds maximum depth")
            }
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON input")
            return when (src[pos]) {
                '{' -> parseObject(depth + 1)
                '[' -> parseArray(depth + 1)
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected token '${src[pos]}' at index $pos")
            }
        }

        private fun parseObject(depth: Int): Map<String, Any?> {
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (pos >= src.length || src[pos] != '"') {
                    throw IllegalArgumentException("Expected object key string at index $pos")
                }
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue(depth)
                map[key] = value
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated JSON object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun parseArray(depth: Int): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue(depth))
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated JSON array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    if (pos >= src.length) throw IllegalArgumentException("Unterminated JSON escape")
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                            val hex = src.substring(pos, pos + 4)
                            pos += 4
                            val code = hex.toIntOrNull(16)
                                ?: throw IllegalArgumentException("Invalid unicode hex '\\u$hex'")
                            sb.append(code.toChar())
                        }
                        else -> throw IllegalArgumentException("Invalid JSON escape '\\$esc'")
                    }
                } else {
                    sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            if (src.startsWith(literal, pos)) {
                pos += literal.length
                return value
            }
            throw IllegalArgumentException("Expected '$literal' at index $pos")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid JSON number '$token'")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid JSON number '$token'")
            }
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) {
                throw IllegalArgumentException("Expected '$ch' at index $pos")
            }
            pos++
        }

        private fun skipWhitespace() {
            while (pos < src.length && (src[pos] == ' ' || src[pos] == '\n' || src[pos] == '\r' || src[pos] == '\t')) {
                pos++
            }
        }
    }
}
