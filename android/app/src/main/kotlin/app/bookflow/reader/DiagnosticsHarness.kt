package app.bookflow.reader

import android.content.Context
import app.bookflow.core.common.DiagnosticReportWriter
import app.bookflow.core.common.PerfRecorder
import app.bookflow.core.common.RetainedReportPair
import app.bookflow.core.common.ScenarioMetric
import app.bookflow.core.common.SelfCheckResult
import app.bookflow.core.epub.EpubStreamingParser
import app.bookflow.core.epub.EpubTermExportEngine
import app.bookflow.core.epub.XhtmlPreparedDocument
import app.bookflow.core.model.scaleMarginPx
import app.bookflow.reader.data.AppReaderPrefs
import app.bookflow.reader.data.LibraryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import org.xml.sax.InputSource
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.ceil

data class DiagnosticsRunResult(
    val reportPair: RetainedReportPair,
    val selfChecks: List<SelfCheckResult>,
    val scenarios: List<ScenarioMetric>,
    val abortedReason: String?
)

/**
 * Self-check half (8.2) and guarded benchmark runner (8.1 / 8.3 / 8.4) of the diagnostics harness.
 * Always read-only on the user's library (writes exclusively to temp dirs under `cacheDir`).
 */
object DiagnosticsHarness {
    private const val SCENARIO_TIMEOUT_MS = 12_000L

    fun runSelfChecks(
        cacheDir: File,
        activeBookFile: File?,
        expectedSpineCount: Int?,
        livePageCountCheck: (() -> Pair<Int, Int>?)? = null
    ): List<SelfCheckResult> {
        val results = mutableListOf<SelfCheckResult>()
        results += runTimedCheck("backup_recovery", "Backup recovery") {
            checkBackupRecovery(cacheDir)
        }
        results += runTimedCheck("sanitized_output", "Sanitised Stage A output") {
            checkSanitizedStageA()
        }
        results += runTimedCheck("anchor_round_trip", "Margin/anchor math round-trip") {
            checkMarginAndAnchorInvariants()
        }
        if (activeBookFile != null && activeBookFile.isFile) {
            results += runTimedCheck("export_validity", "Export validity (cache copy)") {
                checkExportValidity(cacheDir, activeBookFile, expectedSpineCount)
            }
        }
        if (livePageCountCheck != null) {
            results += runTimedCheck("page_count_stability", "Page-count stability") {
                val pair = livePageCountCheck()
                    ?: return@runTimedCheck true to "skipped (reader not measured yet)"
                if (pair.first == pair.second && pair.first > 0) {
                    true to "stable at ${pair.first} pages"
                } else {
                    false to "drift detected: first=${pair.first}, second=${pair.second}"
                }
            }
        }
        return results
    }

    private fun runTimedCheck(
        id: String,
        title: String,
        block: () -> Pair<Boolean, String>
    ): SelfCheckResult {
        val t0 = System.nanoTime()
        val (passed, detail) = try {
            block()
        } catch (t: Throwable) {
            false to "${t.javaClass.simpleName}: ${t.message.orEmpty().take(120)}"
        }
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0
        return SelfCheckResult(id = id, title = title, passed = passed, detail = detail, durationMs = elapsedMs)
    }

    private fun checkBackupRecovery(cacheDir: File): Pair<Boolean, String> {
        val tempRoot = File(cacheDir, "diag_backup_${System.nanoTime()}").apply { mkdirs() }
        return try {
            val repo = LibraryRepository(tempRoot)
            val saved = AppReaderPrefs(fontSizePx = 21, fontScale = 1.15f, scaleMarginsWithFont = true)
            repo.savePrefs(saved)
            repo.savePrefs(saved.copy(fontSizePx = 22))
            val prefsFile = File(tempRoot, "reader_prefs_v2.json")
            if (!prefsFile.isFile) return false to "reader_prefs_v2.json was not written"
            prefsFile.writeText("{corrupt-json")
            val recovered = repo.loadPrefs()
            val preservedCorrupt = tempRoot.listFiles()?.any { it.name.startsWith("reader_prefs_v2.json.corrupt-") } == true
            val ok = preservedCorrupt && recovered.fontSizePx == 21
            ok to "recovered=${recovered.fontSizePx}px corruptPreserved=$preservedCorrupt"
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    private fun checkSanitizedStageA(): Pair<Boolean, String> {
        val hostile = "<html><head/><body onload=\"bad()\"><script>evil()</script>" +
            "<pre><code>&lt;script&gt;sample()&lt;/script&gt;</code></pre><p>Safe prose.</p></body></html>"
        val stageA = XhtmlPreparedDocument.sanitizeStageA(rawXhtml = hostile, language = "en")
        if (stageA.contains("<script", ignoreCase = true)) return false to "unsafe <script> survived"
        if (stageA.contains("onload=", ignoreCase = true)) return false to "inline onload survived"
        if (!stageA.contains("&lt;script&gt;sample()&lt;/script&gt;")) {
            return false to "<pre> code sample was altered"
        }
        if (stageA.contains("data-bf-session") || stageA.contains("nonce=")) {
            return false to "Stage A leaked session or nonce"
        }
        val dbf = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        }
        dbf.newDocumentBuilder().parse(InputSource(StringReader(stageA)))
        return true to "XML well-formed, script stripped, <pre> sample intact"
    }

    private fun checkMarginAndAnchorInvariants(): Pair<Boolean, String> {
        val atOne = scaleMarginPx(24, 1.0f, true)
        val scaled = scaleMarginPx(24, 1.25f, true)
        val disabled = scaleMarginPx(24, 1.25f, false)
        val ok = atOne == 24 && scaled == 30 && disabled == 24
        return ok to "100%=${atOne}px 125%=${scaled}px off=${disabled}px"
    }

    private fun checkExportValidity(
        cacheDir: File,
        sourceEpub: File,
        expectedSpineCount: Int?
    ): Pair<Boolean, String> {
        val tempDir = File(cacheDir, "diag_export_${System.nanoTime()}").apply { mkdirs() }
        return try {
            val copyIn = File(tempDir, "input.epub")
            sourceEpub.copyTo(copyIn, overwrite = true)
            val copyOut = File(tempDir, "output.epub")
            FileOutputStream(copyOut).use { out ->
                EpubTermExportEngine.exportModifiedEpub(
                    sourceEpub = copyIn,
                    outputStream = out,
                    rules = emptyList(),
                    paragraphEdits = emptyList()
                )
            }
            ZipFile(copyOut).use { zip ->
                val entries = zip.entries().toList()
                val first = entries.firstOrNull() ?: return false to "exported zip is empty"
                if (first.name != "mimetype") return false to "first entry was '${first.name}', expected mimetype"
                if (first.method != ZipEntry.STORED) return false to "mimetype was compressed, expected STORED"
                val mime = zip.getInputStream(first).use { it.readBytes().toString(Charsets.US_ASCII) }
                if (mime != "application/epub+zip") return false to "unexpected mimetype '$mime'"
            }
            val reparsed = EpubStreamingParser.openSession(copyOut, "diag-export-check")
            try {
                val spineCount = reparsed.manifest.spine.size
                if (expectedSpineCount != null && spineCount != expectedSpineCount) {
                    return false to "spine count mismatch: expected=$expectedSpineCount got=$spineCount"
                }
                true to "mimetype STORED first, spine=$spineCount, ${copyOut.length()} B"
            } finally {
                reparsed.close()
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    suspend fun runGuardedSuite(
        context: Context,
        perfRecorder: PerfRecorder,
        activeBookFile: File?,
        expectedSpineCount: Int?,
        abortFlag: AtomicBoolean,
        runPageTurnBatch: suspend (iterations: Int) -> List<Double>,
        runThemeToggleCheck: suspend () -> Boolean?,
        livePageCountCheck: (() -> Pair<Int, Int>?)? = null
    ): DiagnosticsRunResult {
        val scenarios = mutableListOf<ScenarioMetric>()
        var abortedReason: String? = null

        val selfChecks = runSelfChecks(
            cacheDir = context.cacheDir,
            activeBookFile = activeBookFile,
            expectedSpineCount = expectedSpineCount,
            livePageCountCheck = livePageCountCheck
        )

        try {
            if (abortFlag.get()) {
                abortedReason = "Aborted by user touch"
            } else {
                // Warm-up pass (discarded per 8.4)
                withTimeoutOrNull(SCENARIO_TIMEOUT_MS) { runPageTurnBatch(2) }
                val samples = withTimeoutOrNull(SCENARIO_TIMEOUT_MS) {
                    if (abortFlag.get()) null else runPageTurnBatch(20)
                }
                if (abortFlag.get()) {
                    abortedReason = "Aborted by user touch"
                } else if (samples == null || samples.isEmpty()) {
                    abortedReason = "Page-turn scenario timed out"
                } else {
                    val sorted = samples.sorted()
                    scenarios += ScenarioMetric(
                        id = "page_turn_x20",
                        label = "Page turns (20x)",
                        iterations = sorted.size,
                        p50Ms = percentile(sorted, 0.50),
                        p90Ms = percentile(sorted, 0.90),
                        p99Ms = percentile(sorted, 0.99),
                        passed = true
                    )
                }
            }

            if (abortedReason == null) {
                val snap = perfRecorder.snapshot()
                val lastPrepareMs = snap.lastChapterPrepareMs
                if (lastPrepareMs != null) {
                    scenarios += ScenarioMetric(
                        id = "chapter_prepare",
                        label = "Last chapter prepare",
                        iterations = 1,
                        p50Ms = lastPrepareMs,
                        p90Ms = lastPrepareMs,
                        p99Ms = lastPrepareMs,
                        extra = mapOf(
                            "sanitizeMs" to (snap.lastChapterSanitizeMs?.toString() ?: "n/a"),
                            "injectMs" to (snap.lastChapterInjectMs?.toString() ?: "n/a"),
                            "cacheHit" to (snap.lastChapterCacheHit?.toString() ?: "n/a")
                        ),
                        passed = true,
                        note = if (snap.lastChapterCacheHit == true) "Stage A hit" else "Stage A miss"
                    )
                }

                val themeCacheHit = withTimeoutOrNull(SCENARIO_TIMEOUT_MS) { runThemeToggleCheck() }
                if (themeCacheHit != null) {
                    scenarios += ScenarioMetric(
                        id = "theme_toggle_j2",
                        label = "Theme toggle (J-2 cache check)",
                        iterations = 1,
                        p50Ms = 0.0,
                        p90Ms = 0.0,
                        p99Ms = 0.0,
                        extra = mapOf("layoutCacheHit" to themeCacheHit.toString()),
                        passed = themeCacheHit,
                        note = if (themeCacheHit) "zero re-measure" else "re-measured unexpectedly"
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            abortedReason = "${t.javaClass.simpleName}: ${t.message.orEmpty().take(120)}"
        }

        val header = BookFlowApplication.buildReportHeader(
            context = context,
            refreshRateHz = perfRecorder.snapshot().activeRefreshRateHz
        )
        val reportId = "${DiagnosticReportWriter.HARNESS_PREFIX}${System.currentTimeMillis()}"
        val json = DiagnosticReportWriter.formatHarnessJson(header, scenarios, selfChecks, abortedReason)
        val md = DiagnosticReportWriter.formatHarnessMarkdown(header, scenarios, selfChecks, abortedReason)
        val pair = DiagnosticReportWriter.writeRetainedReportFiles(
            dir = BookFlowApplication.diagnosticsDir(context),
            prefix = DiagnosticReportWriter.HARNESS_PREFIX,
            baseName = reportId,
            jsonContent = json,
            markdownContent = md
        )
        return DiagnosticsRunResult(
            reportPair = pair,
            selfChecks = selfChecks,
            scenarios = scenarios,
            abortedReason = abortedReason
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val idx = (ceil(sorted.size * p).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[idx]
    }
}
