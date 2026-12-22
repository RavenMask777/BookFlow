package app.bookflow.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DiagnosticReportsTest {

    private fun sampleHeader() = DiagnosticReportHeader(
        appVersion = "2.0.17",
        versionCode = 20017,
        deviceModel = "Redmi Note 10T 5G",
        apiLevel = 33,
        webViewPackageVersion = "131.0.6778.135",
        refreshRateHz = 90f,
        thermalStatus = "NONE",
        freeMemoryMb = 1420L,
        generatedAtIso = "2026-12-19T12:00:00Z"
    )

    @Test
    fun breadcrumbsKeepNewestThirtyInChronologicalOrder() {
        val ring = DiagnosticBreadcrumbs(capacity = 30)
        for (i in 1..35) {
            ring.record("step", "action-$i", nowMs = i.toLong())
        }
        val snap = ring.snapshot()
        assertEquals(30, snap.size)
        assertEquals("action-6", snap.first().detail)
        assertEquals("action-35", snap.last().detail)
        assertEquals(6L, snap.first().timestampMs)
        assertEquals(35L, snap.last().timestampMs)
    }

    @Test
    fun harnessAndCrashWritersProduceEscapedJsonAndMarkdown() {
        val header = sampleHeader()
        val scenarios = listOf(
            ScenarioMetric(
                id = "theme_toggle",
                label = "Theme \"toggle\"",
                iterations = 2,
                p50Ms = 1.25,
                p90Ms = 1.50,
                p99Ms = 1.75,
                extra = mapOf("cacheHit" to "true"),
                passed = true,
                note = "line1\nline2"
            )
        )
        val checks = listOf(
            SelfCheckResult("backup_recovery", "Backup recovery", true, "recovered from .bak", 4.2)
        )

        val hJson = DiagnosticReportWriter.formatHarnessJson(header, scenarios, checks)
        val hMd = DiagnosticReportWriter.formatHarnessMarkdown(header, scenarios, checks)
        assertTrue(hJson.contains("\"schemaVersion\": 1"))
        assertTrue(hJson.contains("\"Theme \\\"toggle\\\"\""))
        assertTrue(hJson.contains("\"line1\\nline2\""))
        assertTrue(hJson.contains("\"backup_recovery\""))
        assertTrue(hMd.contains("# BookFlow Diagnostics Report"))
        assertTrue(hMd.contains("PASS"))
        assertTrue(hMd.contains("zero network permissions"))

        val crash = CrashReportPayload(
            reportId = "crash-100",
            kind = "uncaught_exception",
            summary = "IllegalStateException: \"boom\"",
            stackTrace = "java.lang.IllegalStateException: boom\n\tat Foo.bar(Foo.kt:1)",
            header = header,
            breadcrumbs = listOf(BreadcrumbEntry(42L, "chapter_open", "ch=3"))
        )
        val cJson = DiagnosticReportWriter.formatCrashReportJson(crash)
        val cMd = DiagnosticReportWriter.formatCrashReportMarkdown(crash)
        assertTrue(cJson.contains("\"reportType\": \"crash\""))
        assertTrue(cJson.contains("\"chapter_open\""))
        assertTrue(cJson.contains("\\\"boom\\\""))
        assertTrue(cMd.contains("# BookFlow Crash Report (uncaught_exception)"))
        assertTrue(cMd.contains("Recent Actions"))
    }

    @Test
    fun writeRetainedReportFilesPrunesToLimitAndReadNeverDeletes() {
        val dir = Files.createTempDirectory("bf-diag-test").toFile()
        try {
            for (i in 1..7) {
                DiagnosticReportWriter.writeRetainedReportFiles(
                    dir = dir,
                    prefix = DiagnosticReportWriter.CRASH_PREFIX,
                    baseName = "crash-000$i",
                    jsonContent = "{\"n\":$i}",
                    markdownContent = "# report $i",
                    maxRetained = 5
                )
            }
            val listedFirst = DiagnosticReportWriter.listRetainedReports(dir, DiagnosticReportWriter.CRASH_PREFIX)
            assertEquals(5, listedFirst.size)
            assertEquals("crash-0007.json", listedFirst.first().jsonFile.name)
            assertEquals("crash-0003.json", listedFirst.last().jsonFile.name)
            assertFalse(File(dir, "crash-0001.json").exists())
            assertFalse(File(dir, "crash-0002.json").exists())

            // Reading again must leave all 5 pairs untouched
            listedFirst.forEach { pair ->
                assertTrue(pair.jsonFile.readText().isNotBlank())
                assertTrue(pair.markdownFile!!.readText().isNotBlank())
            }
            val listedSecond = DiagnosticReportWriter.listRetainedReports(dir, DiagnosticReportWriter.CRASH_PREFIX)
            assertEquals(5, listedSecond.size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun lowMemoryExitsStaySeparateFromCrashReports() {
        val dir = Files.createTempDirectory("bf-lowmem-test").toFile()
        try {
            DiagnosticReportWriter.writeRetainedReportFiles(
                dir = dir,
                prefix = DiagnosticReportWriter.CRASH_PREFIX,
                baseName = "${DiagnosticReportWriter.CRASH_PREFIX}exit-100",
                jsonContent = "{\"kind\":\"exit_anr\"}",
                markdownContent = "# anr"
            )
            DiagnosticReportWriter.writeRetainedReportFiles(
                dir = dir,
                prefix = DiagnosticReportWriter.LOW_MEM_PREFIX,
                baseName = "${DiagnosticReportWriter.LOW_MEM_PREFIX}exit-200",
                jsonContent = "{\"kind\":\"exit_low_memory\"}",
                markdownContent = "# lowmem"
            )

            val crashes = DiagnosticReportWriter.listRetainedReports(dir, DiagnosticReportWriter.CRASH_PREFIX)
            val lowMem = DiagnosticReportWriter.listRetainedReports(dir, DiagnosticReportWriter.LOW_MEM_PREFIX)
            assertEquals(1, crashes.size)
            assertEquals(1, lowMem.size)
            assertTrue(crashes.first().jsonFile.name.startsWith("crash-"))
            assertTrue(lowMem.first().jsonFile.name.startsWith("lowmem-"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun replayableActionLogPreservesSequenceNumbersAndRelativeDeltas() {
        val log = DiagnosticBreadcrumbs(capacity = 3)
        log.record("app_start", "v2.0.25", nowMs = 1000L)
        log.record("chapter_open", "ch=0", nowMs = 1250L)
        log.record("style_apply", "mode=paged", nowMs = 1750L)
        log.record("export_done", "ch=2", nowMs = 2000L)

        val snap = log.snapshot()
        assertEquals(3, snap.size)
        assertEquals(2L, snap[0].seq)
        assertEquals(3L, snap[1].seq)
        assertEquals(4L, snap[2].seq)

        val json = DiagnosticReportWriter.formatReplayableActionLogJson(snap)
        assertTrue(json.contains("\"seq\": 2, \"deltaMs\": 0"))
        assertTrue(json.contains("\"seq\": 3, \"deltaMs\": 500"))
        assertTrue(json.contains("\"seq\": 4, \"deltaMs\": 750"))

        val md = log.replayMarkdown()
        assertTrue(md.contains("#2 `+0ms` **chapter_open**: ch=0"))
        assertTrue(md.contains("#4 `+750ms` **export_done**: ch=2"))

        log.clear()
        assertTrue(log.snapshot().isEmpty())
    }
}
