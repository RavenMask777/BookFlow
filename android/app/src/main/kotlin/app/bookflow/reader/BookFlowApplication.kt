package app.bookflow.reader

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PowerManager
import android.view.Display
import android.webkit.WebView
import androidx.core.content.FileProvider
import app.bookflow.core.common.CrashReportPayload
import app.bookflow.core.common.DiagnosticBreadcrumbs
import app.bookflow.core.common.DiagnosticReportHeader
import app.bookflow.core.common.DiagnosticReportWriter
import app.bookflow.core.common.RetainedReportPair
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Installs crash capture before any activity runs (8.7), captures API 30+ process exit
 * records (ANR, native crash, low-memory kill), and keeps a bounded breadcrumb ring buffer.
 * Reports are stored under `cacheDir/shared_assets/diagnostics/` and never deleted on read.
 */
class BookFlowApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        installUncaughtHandlerIfNeeded()
        recordBreadcrumb("app_start", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        captureHistoricalProcessExits()
    }

    private fun installUncaughtHandlerIfNeeded() {
        if (handlerInstalled) return
        handlerInstalled = true
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val now = System.currentTimeMillis()
                val reportId = "${DiagnosticReportWriter.CRASH_PREFIX}$now"
                val header = buildReportHeader(this, refreshRateHz = readCurrentRefreshRateHz(this), nowMs = now)
                val payload = CrashReportPayload(
                    reportId = reportId,
                    kind = "uncaught_exception",
                    summary = "${throwable.javaClass.simpleName}: ${throwable.message.orEmpty().take(160)}".trimEnd(':', ' '),
                    stackTrace = throwable.stackTraceToString().take(16_000),
                    header = header,
                    breadcrumbs = breadcrumbs.snapshot()
                )
                val dir = diagnosticsDir(this)
                DiagnosticReportWriter.writeRetainedReportFiles(
                    dir = dir,
                    prefix = DiagnosticReportWriter.CRASH_PREFIX,
                    baseName = reportId,
                    jsonContent = DiagnosticReportWriter.formatCrashReportJson(payload),
                    markdownContent = DiagnosticReportWriter.formatCrashReportMarkdown(payload)
                )
                // Keep legacy summary file for startup notice without deleting it on read.
                runCatching {
                    File(filesDir, "last_crash.txt").writeText(throwable.stackTraceToString().take(4000))
                }
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun captureHistoricalProcessExits() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        runCatching {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
            val markerFile = File(filesDir, "last_exit_info_ts.txt")
            val lastSeenTs = if (markerFile.isFile) {
                markerFile.readText().trim().toLongOrNull() ?: 0L
            } else {
                0L
            }
            val exits = am.getHistoricalProcessExitReasons(packageName, 0, 5)
            var newestTs = lastSeenTs
            val dir = diagnosticsDir(this)
            for (exit in exits.sortedBy { it.timestamp }) {
                if (exit.timestamp <= lastSeenTs) continue
                newestTs = maxOf(newestTs, exit.timestamp)
                val (kind, reportPrefix) = when (exit.reason) {
                    ApplicationExitInfo.REASON_ANR -> "exit_anr" to DiagnosticReportWriter.CRASH_PREFIX
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> "exit_native_crash" to DiagnosticReportWriter.CRASH_PREFIX
                    ApplicationExitInfo.REASON_LOW_MEMORY -> "exit_low_memory" to DiagnosticReportWriter.LOW_MEM_PREFIX
                    ApplicationExitInfo.REASON_CRASH -> "exit_crash" to DiagnosticReportWriter.CRASH_PREFIX
                    else -> continue
                }
                val reportId = "${reportPrefix}exit-${exit.timestamp}"
                val header = buildReportHeader(this, refreshRateHz = readCurrentRefreshRateHz(this), nowMs = exit.timestamp)
                val traceDetail = buildString {
                    append("reason=").append(exit.reason)
                    append(" status=").append(exit.status)
                    append(" pssKb=").append(exit.pss)
                    append(" rssKb=").append(exit.rss)
                    if (!exit.description.isNullOrBlank()) {
                        append("\n").append(exit.description)
                    }
                    runCatching {
                        exit.traceInputStream?.bufferedReader()?.use { r ->
                            val text = r.readText().take(12_000)
                            if (text.isNotBlank()) {
                                append("\n").append(text)
                            }
                        }
                    }
                }
                val payload = CrashReportPayload(
                    reportId = reportId,
                    kind = kind,
                    summary = exit.description?.take(160)?.takeIf { it.isNotBlank() } ?: kind,
                    stackTrace = traceDetail,
                    header = header,
                    breadcrumbs = emptyList()
                )
                DiagnosticReportWriter.writeRetainedReportFiles(
                    dir = dir,
                    prefix = reportPrefix,
                    baseName = reportId,
                    jsonContent = DiagnosticReportWriter.formatCrashReportJson(payload),
                    markdownContent = DiagnosticReportWriter.formatCrashReportMarkdown(payload)
                )
            }
            if (newestTs > lastSeenTs) {
                markerFile.writeText(newestTs.toString())
            }
        }
    }

    companion object {
        @Volatile
        private var handlerInstalled = false

        @Volatile
        private var appContext: Context? = null

        val breadcrumbs = DiagnosticBreadcrumbs(capacity = 60)

        fun recordBreadcrumb(category: String, detail: String = "") {
            breadcrumbs.record(category, detail)
        }

        fun diagnosticsDir(context: Context): File =
            File(context.cacheDir, "shared_assets/diagnostics").apply { mkdirs() }

        fun listCrashReports(context: Context): List<RetainedReportPair> =
            DiagnosticReportWriter.listRetainedReports(diagnosticsDir(context), DiagnosticReportWriter.CRASH_PREFIX)

        fun listLowMemoryExits(context: Context): List<RetainedReportPair> =
            DiagnosticReportWriter.listRetainedReports(diagnosticsDir(context), DiagnosticReportWriter.LOW_MEM_PREFIX)

        fun listHarnessReports(context: Context): List<RetainedReportPair> =
            DiagnosticReportWriter.listRetainedReports(diagnosticsDir(context), DiagnosticReportWriter.HARNESS_PREFIX)

        fun readCurrentRefreshRateHz(context: Context): Float = runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            display?.refreshRate?.takeIf { it.isFinite() && it > 0f } ?: 0f
        }.getOrDefault(0f)

        fun buildReportHeader(
            context: Context,
            refreshRateHz: Float = readCurrentRefreshRateHz(context),
            nowMs: Long = System.currentTimeMillis()
        ): DiagnosticReportHeader {
            val webViewPkg = runCatching {
                val pkg = WebView.getCurrentWebViewPackage()
                if (pkg != null) "${pkg.packageName} ${pkg.versionName.orEmpty()}".trim() else "unknown"
            }.getOrDefault("unknown")

            val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    when (pm?.currentThermalStatus) {
                        PowerManager.THERMAL_STATUS_NONE -> "NONE"
                        PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
                        PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
                        PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
                        PowerManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
                        PowerManager.THERMAL_STATUS_EMERGENCY -> "EMERGENCY"
                        PowerManager.THERMAL_STATUS_SHUTDOWN -> "SHUTDOWN"
                        else -> "UNKNOWN"
                    }
                }.getOrDefault("UNKNOWN")
            } else {
                "UNSUPPORTED"
            }

            val freeRamMb = runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val mi = ActivityManager.MemoryInfo()
                if (am != null) {
                    am.getMemoryInfo(mi)
                    mi.availMem / (1024L * 1024L)
                } else {
                    (Runtime.getRuntime().maxMemory() - Runtime.getRuntime().totalMemory() + Runtime.getRuntime().freeMemory()) / (1024L * 1024L)
                }
            }.getOrDefault(0L)

            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return DiagnosticReportHeader(
                appVersion = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                apiLevel = Build.VERSION.SDK_INT,
                webViewPackageVersion = webViewPkg,
                refreshRateHz = refreshRateHz,
                thermalStatus = thermal,
                freeMemoryMb = freeRamMb,
                generatedAtIso = isoFormat.format(Date(nowMs))
            )
        }

        fun shareDiagnosticFile(context: Context, file: File, subject: String) {
            if (!file.isFile) return
            val mime = if (file.name.endsWith(".json", ignoreCase = true)) "application/json" else "text/markdown"
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, subject))
        }
    }
}
