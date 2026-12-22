package app.bookflow.core.common

import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class BreadcrumbEntry(
    val timestampMs: Long,
    val category: String,
    val detail: String,
    val seq: Long = 0L
)

/**
 * Bounded, lock-protected ring buffer of recent non-sensitive app actions (no book text,
 * no library JSON, no paths outside BookFlow's app directory).
 * Each entry receives a monotonic sequence number so crash reports can be replayed deterministically.
 */
class DiagnosticBreadcrumbs(private val capacity: Int = 60) {
    private val safeCapacity = capacity.coerceAtLeast(1)
    private val lock = Any()
    private val entries = ArrayDeque<BreadcrumbEntry>(safeCapacity)
    private var nextSeq = 1L

    fun record(
        category: String,
        detail: String = "",
        nowMs: Long = System.currentTimeMillis()
    ) {
        val cleanCategory = category.trim().take(48).ifEmpty { "event" }
        val cleanDetail = detail.replace('\n', ' ').replace('\r', ' ').trim().take(120)
        synchronized(lock) {
            if (entries.size >= safeCapacity) {
                entries.removeFirst()
            }
            entries.addLast(BreadcrumbEntry(nowMs, cleanCategory, cleanDetail, seq = nextSeq++))
        }
    }

    fun snapshot(): List<BreadcrumbEntry> = synchronized(lock) {
        entries.toList()
    }

    fun replayMarkdown(maxEntries: Int = safeCapacity): String {
        val snap = snapshot().takeLast(maxEntries.coerceAtLeast(1))
        if (snap.isEmpty()) return "_No recorded actions._\n"
        val baseTs = snap.first().timestampMs
        val sb = StringBuilder(snap.size * 64)
        for (b in snap) {
            val deltaMs = (b.timestampMs - baseTs).coerceAtLeast(0L)
            sb.append("- #").append(b.seq)
                .append(" `+").append(deltaMs).append("ms` **")
                .append(b.category).append("**")
            if (b.detail.isNotEmpty()) sb.append(": ").append(b.detail)
            sb.append('\n')
        }
        return sb.toString()
    }

    fun clear() = synchronized(lock) {
        entries.clear()
        nextSeq = 1L
    }
}

data class DiagnosticReportHeader(
    val schemaVersion: Int = DiagnosticReportWriter.SCHEMA_VERSION,
    val appVersion: String,
    val versionCode: Int,
    val deviceModel: String,
    val apiLevel: Int,
    val webViewPackageVersion: String,
    val refreshRateHz: Float,
    val thermalStatus: String,
    val freeMemoryMb: Long,
    val generatedAtIso: String
)

data class SelfCheckResult(
    val id: String,
    val title: String,
    val passed: Boolean,
    val detail: String,
    val durationMs: Double
)

data class ScenarioMetric(
    val id: String,
    val label: String,
    val iterations: Int,
    val p50Ms: Double,
    val p90Ms: Double,
    val p99Ms: Double,
    val extra: Map<String, String> = emptyMap(),
    val passed: Boolean = true,
    val note: String = ""
)

data class CrashReportPayload(
    val reportId: String,
    val kind: String,
    val summary: String,
    val stackTrace: String,
    val header: DiagnosticReportHeader,
    val breadcrumbs: List<BreadcrumbEntry>
)

data class RetainedReportPair(
    val jsonFile: File,
    val markdownFile: File?
)

/**
 * Single pure-Kotlin report writer shared by both the diagnostics harness (8.1 / 8.2)
 * and crash / process-exit reports (8.7). Produces JSON + short Markdown summaries
 * without pulling in Android or org.json dependencies.
 */
object DiagnosticReportWriter {
    const val SCHEMA_VERSION = 1
    const val DEFAULT_MAX_RETAINED = 5
    const val CRASH_PREFIX = "crash-"
    const val LOW_MEM_PREFIX = "lowmem-"
    const val HARNESS_PREFIX = "diag-"
    const val PRIVACY_NOTICE =
        "Contains no book text, no library JSON, and no paths outside BookFlow's app directory. " +
            "BookFlow has zero network permissions — a report only leaves if you share it."

    fun formatHarnessJson(
        header: DiagnosticReportHeader,
        scenarios: List<ScenarioMetric>,
        selfChecks: List<SelfCheckResult>,
        abortedReason: String? = null
    ): String {
        val sb = StringBuilder(2048)
        sb.append("{\n")
        sb.append("  \"reportType\": \"diagnostics\",\n")
        sb.append("  \"schemaVersion\": ").append(header.schemaVersion).append(",\n")
        sb.append("  \"header\": ")
        appendHeaderJson(sb, header, indent = "  ")
        sb.append(",\n")
        if (abortedReason != null) {
            sb.append("  \"abortedReason\": ").append(quoteJson(abortedReason)).append(",\n")
        } else {
            sb.append("  \"abortedReason\": null,\n")
        }
        sb.append("  \"scenarios\": [\n")
        scenarios.forEachIndexed { idx, s ->
            sb.append("    {\n")
            sb.append("      \"id\": ").append(quoteJson(s.id)).append(",\n")
            sb.append("      \"label\": ").append(quoteJson(s.label)).append(",\n")
            sb.append("      \"iterations\": ").append(s.iterations).append(",\n")
            sb.append("      \"p50Ms\": ").append(formatDouble(s.p50Ms)).append(",\n")
            sb.append("      \"p90Ms\": ").append(formatDouble(s.p90Ms)).append(",\n")
            sb.append("      \"p99Ms\": ").append(formatDouble(s.p99Ms)).append(",\n")
            sb.append("      \"passed\": ").append(s.passed).append(",\n")
            sb.append("      \"note\": ").append(quoteJson(s.note)).append(",\n")
            sb.append("      \"extra\": {")
            if (s.extra.isNotEmpty()) {
                sb.append("\n")
                val entries = s.extra.entries.toList()
                entries.forEachIndexed { eIdx, (k, v) ->
                    sb.append("        ").append(quoteJson(k)).append(": ").append(quoteJson(v))
                    if (eIdx < entries.lastIndex) sb.append(',')
                    sb.append('\n')
                }
                sb.append("      ")
            }
            sb.append("}\n")
            sb.append("    }")
            if (idx < scenarios.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  ],\n")
        sb.append("  \"selfChecks\": [\n")
        selfChecks.forEachIndexed { idx, c ->
            sb.append("    {\n")
            sb.append("      \"id\": ").append(quoteJson(c.id)).append(",\n")
            sb.append("      \"title\": ").append(quoteJson(c.title)).append(",\n")
            sb.append("      \"passed\": ").append(c.passed).append(",\n")
            sb.append("      \"detail\": ").append(quoteJson(c.detail)).append(",\n")
            sb.append("      \"durationMs\": ").append(formatDouble(c.durationMs)).append('\n')
            sb.append("    }")
            if (idx < selfChecks.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  ]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun formatHarnessMarkdown(
        header: DiagnosticReportHeader,
        scenarios: List<ScenarioMetric>,
        selfChecks: List<SelfCheckResult>,
        abortedReason: String? = null
    ): String {
        val sb = StringBuilder(1024)
        sb.append("# BookFlow Diagnostics Report\n\n")
        appendHeaderMarkdown(sb, header)
        if (abortedReason != null) {
            sb.append("\n**Status:** ABORTED — ").append(abortedReason).append('\n')
        }
        if (selfChecks.isNotEmpty()) {
            sb.append("\n## Self-Checks\n")
            sb.append("| Check | Status | Duration | Detail |\n")
            sb.append("| :--- | :--- | ---: | :--- |\n")
            for (c in selfChecks) {
                val status = if (c.passed) "PASS" else "FAIL"
                sb.append("| ").append(c.title)
                    .append(" | ").append(status)
                    .append(" | ").append(formatDouble(c.durationMs)).append(" ms")
                    .append(" | ").append(c.detail.replace("|", "\\|"))
                    .append(" |\n")
            }
        }
        if (scenarios.isNotEmpty()) {
            sb.append("\n## Benchmark Scenarios\n")
            sb.append("| Scenario | Runs | p50 | p90 | p99 | Status | Note |\n")
            sb.append("| :--- | ---: | ---: | ---: | ---: | :--- | :--- |\n")
            for (s in scenarios) {
                val status = if (s.passed) "PASS" else "FAIL"
                sb.append("| ").append(s.label)
                    .append(" | ").append(s.iterations)
                    .append(" | ").append(formatDouble(s.p50Ms)).append(" ms")
                    .append(" | ").append(formatDouble(s.p90Ms)).append(" ms")
                    .append(" | ").append(formatDouble(s.p99Ms)).append(" ms")
                    .append(" | ").append(status)
                    .append(" | ").append(s.note.replace("|", "\\|"))
                    .append(" |\n")
            }
        }
        sb.append("\n> ").append(PRIVACY_NOTICE).append('\n')
        return sb.toString()
    }

    fun formatCrashReportJson(payload: CrashReportPayload): String {
        val sb = StringBuilder(2048)
        sb.append("{\n")
        sb.append("  \"reportType\": \"crash\",\n")
        sb.append("  \"schemaVersion\": ").append(payload.header.schemaVersion).append(",\n")
        sb.append("  \"reportId\": ").append(quoteJson(payload.reportId)).append(",\n")
        sb.append("  \"kind\": ").append(quoteJson(payload.kind)).append(",\n")
        sb.append("  \"summary\": ").append(quoteJson(payload.summary)).append(",\n")
        sb.append("  \"header\": ")
        appendHeaderJson(sb, payload.header, indent = "  ")
        sb.append(",\n")
        sb.append("  \"breadcrumbs\": [\n")
        val baseTs = payload.breadcrumbs.firstOrNull()?.timestampMs ?: 0L
        payload.breadcrumbs.forEachIndexed { idx, b ->
            val deltaMs = (b.timestampMs - baseTs).coerceAtLeast(0L)
            sb.append("    {\"seq\": ").append(b.seq)
                .append(", \"ts\": ").append(b.timestampMs)
                .append(", \"deltaMs\": ").append(deltaMs)
                .append(", \"category\": ").append(quoteJson(b.category))
                .append(", \"detail\": ").append(quoteJson(b.detail))
                .append('}')
            if (idx < payload.breadcrumbs.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  ],\n")
        sb.append("  \"stackTrace\": ").append(quoteJson(payload.stackTrace)).append('\n')
        sb.append("}\n")
        return sb.toString()
    }

    fun formatReplayableActionLogJson(breadcrumbs: List<BreadcrumbEntry>): String {
        val sb = StringBuilder(256 + breadcrumbs.size * 80)
        val baseTs = breadcrumbs.firstOrNull()?.timestampMs ?: 0L
        sb.append("[\n")
        breadcrumbs.forEachIndexed { idx, b ->
            val deltaMs = (b.timestampMs - baseTs).coerceAtLeast(0L)
            sb.append("  {\"seq\": ").append(b.seq)
                .append(", \"deltaMs\": ").append(deltaMs)
                .append(", \"category\": ").append(quoteJson(b.category))
                .append(", \"detail\": ").append(quoteJson(b.detail))
                .append('}')
            if (idx < breadcrumbs.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("]\n")
        return sb.toString()
    }

    fun formatCrashReportMarkdown(payload: CrashReportPayload): String {
        val sb = StringBuilder(1024)
        sb.append("# BookFlow Crash Report (").append(payload.kind).append(")\n\n")
        sb.append("- **Report ID:** `").append(payload.reportId).append("`\n")
        sb.append("- **Summary:** ").append(payload.summary).append('\n')
        appendHeaderMarkdown(sb, payload.header)
        if (payload.breadcrumbs.isNotEmpty()) {
            val baseTs = payload.breadcrumbs.first().timestampMs
            sb.append("\n## Recent Actions\n")
            for (b in payload.breadcrumbs) {
                val deltaMs = (b.timestampMs - baseTs).coerceAtLeast(0L)
                sb.append("- ")
                if (b.seq > 0L) sb.append("#").append(b.seq).append(' ')
                sb.append("`+").append(deltaMs).append("ms` **").append(b.category).append("**")
                if (b.detail.isNotEmpty()) sb.append(": ").append(b.detail)
                sb.append('\n')
            }
        }
        if (payload.stackTrace.isNotBlank()) {
            sb.append("\n## Trace / Detail\n```\n")
            sb.append(payload.stackTrace.trimEnd())
            sb.append("\n```\n")
        }
        sb.append("\n> ").append(PRIVACY_NOTICE).append('\n')
        return sb.toString()
    }

    /**
     * Atomically writes a JSON + Markdown report pair and retains only the newest [maxRetained]
     * pairs matching [prefix]. Existing reports are NEVER deleted on read.
     */
    fun writeRetainedReportFiles(
        dir: File,
        prefix: String,
        baseName: String,
        jsonContent: String,
        markdownContent: String,
        maxRetained: Int = DEFAULT_MAX_RETAINED
    ): RetainedReportPair {
        dir.mkdirs()
        val safeBase = baseName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val jsonFile = File(dir, "$safeBase.json")
        val mdFile = File(dir, "$safeBase.md")
        writeAtomicUtf8(jsonFile, jsonContent)
        writeAtomicUtf8(mdFile, markdownContent)
        pruneOldReports(dir, prefix, maxRetained.coerceAtLeast(1))
        return RetainedReportPair(jsonFile = jsonFile, markdownFile = mdFile)
    }

    /**
     * Lists retained report pairs matching [prefix], newest first. Never deletes files.
     */
    fun listRetainedReports(dir: File, prefix: String): List<RetainedReportPair> {
        if (!dir.isDirectory) return emptyList()
        val files = dir.listFiles { f ->
            f.isFile && f.name.startsWith(prefix) && f.name.endsWith(".json")
        } ?: return emptyList()
        return files
            .sortedWith(compareByDescending<File> { it.name }.thenByDescending { it.lastModified() })
            .map { json ->
                val mdCandidate = File(dir, json.name.removeSuffix(".json") + ".md")
                RetainedReportPair(
                    jsonFile = json,
                    markdownFile = mdCandidate.takeIf { it.isFile }
                )
            }
    }

    private fun pruneOldReports(dir: File, prefix: String, maxRetained: Int) {
        val pairs = listRetainedReports(dir, prefix)
        if (pairs.size <= maxRetained) return
        for (old in pairs.drop(maxRetained)) {
            runCatching { old.jsonFile.delete() }
            old.markdownFile?.let { md -> runCatching { md.delete() } }
        }
    }

    private fun writeAtomicUtf8(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
            runCatching { out.fd.sync() }
        }
        if (target.exists()) {
            target.delete()
        }
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
    }

    private fun appendHeaderJson(sb: StringBuilder, h: DiagnosticReportHeader, indent: String) {
        val inner = "$indent  "
        sb.append("{\n")
        sb.append(inner).append("\"schemaVersion\": ").append(h.schemaVersion).append(",\n")
        sb.append(inner).append("\"appVersion\": ").append(quoteJson(h.appVersion)).append(",\n")
        sb.append(inner).append("\"versionCode\": ").append(h.versionCode).append(",\n")
        sb.append(inner).append("\"deviceModel\": ").append(quoteJson(h.deviceModel)).append(",\n")
        sb.append(inner).append("\"apiLevel\": ").append(h.apiLevel).append(",\n")
        sb.append(inner).append("\"webViewPackageVersion\": ").append(quoteJson(h.webViewPackageVersion)).append(",\n")
        sb.append(inner).append("\"refreshRateHz\": ").append(formatDouble(h.refreshRateHz.toDouble())).append(",\n")
        sb.append(inner).append("\"thermalStatus\": ").append(quoteJson(h.thermalStatus)).append(",\n")
        sb.append(inner).append("\"freeMemoryMb\": ").append(h.freeMemoryMb).append(",\n")
        sb.append(inner).append("\"generatedAtIso\": ").append(quoteJson(h.generatedAtIso)).append('\n')
        sb.append(indent).append('}')
    }

    private fun appendHeaderMarkdown(sb: StringBuilder, h: DiagnosticReportHeader) {
        sb.append("- **Schema:** v").append(h.schemaVersion).append('\n')
        sb.append("- **App Version:** ").append(h.appVersion).append(" (`").append(h.versionCode).append("`)\n")
        sb.append("- **Device:** ").append(h.deviceModel).append(" (API ").append(h.apiLevel).append(")\n")
        sb.append("- **WebView:** ").append(h.webViewPackageVersion).append('\n')
        sb.append("- **Display / Thermal / Free RAM:** ")
            .append(formatDouble(h.refreshRateHz.toDouble())).append(" Hz · ")
            .append(h.thermalStatus).append(" · ")
            .append(h.freeMemoryMb).append(" MB\n")
        sb.append("- **Generated:** ").append(h.generatedAtIso).append('\n')
    }

    internal fun quoteJson(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun formatDouble(value: Double): String {
        if (!value.isFinite()) return "0.0"
        return String.format(Locale.US, "%.2f", value)
    }
}
