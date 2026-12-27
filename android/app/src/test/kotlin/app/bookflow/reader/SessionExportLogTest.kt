package app.bookflow.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionExportLogTest {

    @Test
    fun recordsNewestFirstAndAssignsMonotonicIds() {
        val log = SessionExportLog(maxEntries = 10)
        val first = log.record(
            kind = ExportLogKind.BACKUP,
            status = ExportLogStatus.DONE,
            label = "Full backup",
            detail = "12 books",
            timestampMs = 100L
        )
        val second = log.record(
            kind = ExportLogKind.MODIFIED_EPUB,
            status = ExportLogStatus.DONE,
            label = "Dune.epub",
            detail = "3 chapters",
            validationValid = true,
            validationSummary = "EPUB check OK",
            timestampMs = 200L
        )

        val entries = log.entries()
        assertEquals(2, entries.size)
        assertEquals(second.id, entries[0].id)
        assertEquals(first.id, entries[1].id)
        assertTrue(second.id > first.id)
        assertEquals("EPUB check OK", entries[0].validationSummary)
        assertEquals(true, entries[0].validationValid)
    }

    @Test
    fun enforcesMaxEntriesCap() {
        val log = SessionExportLog(maxEntries = 3)
        repeat(5) { idx ->
            log.record(
                kind = ExportLogKind.NOTES,
                status = ExportLogStatus.DONE,
                label = "Notes $idx",
                timestampMs = idx.toLong()
            )
        }
        val entries = log.entries()
        assertEquals(3, entries.size)
        assertEquals("Notes 4", entries[0].label)
        assertEquals("Notes 2", entries[2].label)
    }

    @Test
    fun tracksLatestFailureAndRetryCandidates() {
        val log = SessionExportLog()
        log.record(ExportLogKind.GLOSSARY, ExportLogStatus.DONE, "Glossary A", timestampMs = 1L)
        val failed = log.record(ExportLogKind.MODIFIED_EPUB, ExportLogStatus.FAILED, "Book X", detail = "No space", timestampMs = 2L)
        val cancelled = log.record(ExportLogKind.IMAGES_ZIP, ExportLogStatus.CANCELLED, "Images", detail = "Picker dismissed", timestampMs = 3L)

        assertEquals(failed.id, log.latestFailed()?.id)
        assertEquals(cancelled.id, log.latest()?.id)
        assertEquals(listOf(cancelled.id, failed.id), log.retryCandidates().map { it.id })
    }

    @Test
    fun defaultsBlankLabelToKindLabelAndNormalizesBlankValidationSummary() {
        val log = SessionExportLog()
        val entry = log.record(
            kind = ExportLogKind.BACKUP,
            status = ExportLogStatus.CANCELLED,
            label = "   ",
            detail = "  dismissed  ",
            validationSummary = "   ",
            timestampMs = 50L
        )
        assertEquals(ExportLogKind.BACKUP.label, entry.label)
        assertEquals("dismissed", entry.detail)
        assertNull(entry.validationSummary)
    }

    @Test
    fun clearRemovesAllEntries() {
        val log = SessionExportLog()
        log.record(ExportLogKind.NOTES, ExportLogStatus.FAILED, "Notes", timestampMs = 1L)
        assertNotNull(log.latest())
        log.clear()
        assertTrue(log.entries().isEmpty())
        assertNull(log.latest())
        assertNull(log.latestFailed())
    }
}
