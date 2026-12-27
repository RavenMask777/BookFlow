package app.bookflow.reader

/**
 * Export operation categories tracked in the in-memory session export log (R3-3).
 */
enum class ExportLogKind(val label: String) {
    MODIFIED_EPUB("Modified EPUB"),
    BACKUP("Library Backup"),
    IMAGES_ZIP("Images ZIP"),
    GLOSSARY("Glossary"),
    NOTES("Notes")
}

/**
 * Outcome status of an export attempt.
 */
enum class ExportLogStatus(val label: String) {
    DONE("Done"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

/**
 * Single in-session record of an export attempt (zero persistence, zero network).
 */
data class ExportLogEntry(
    val id: Long,
    val kind: ExportLogKind,
    val status: ExportLogStatus,
    val label: String,
    val detail: String = "",
    val validationValid: Boolean? = null,
    val validationSummary: String? = null,
    val timestampMs: Long
)

/**
 * Bounded, pure-Kotlin in-memory export history for the current app session (R3-3).
 *
 * Tracks completed, failed, and cancelled export attempts so users and future UI sheets
 * can inspect recent outcomes and surface retryable failures without touching disk or network.
 */
class SessionExportLog(private val maxEntries: Int = DEFAULT_MAX_ENTRIES) {

    init {
        require(maxEntries > 0) { "maxEntries must be positive" }
    }

    private val items = ArrayDeque<ExportLogEntry>()
    private var nextId: Long = 1L

    @Synchronized
    fun record(
        kind: ExportLogKind,
        status: ExportLogStatus,
        label: String,
        detail: String = "",
        validationValid: Boolean? = null,
        validationSummary: String? = null,
        timestampMs: Long = System.currentTimeMillis()
    ): ExportLogEntry {
        val entry = ExportLogEntry(
            id = nextId++,
            kind = kind,
            status = status,
            label = label.trim().ifEmpty { kind.label },
            detail = detail.trim(),
            validationValid = validationValid,
            validationSummary = validationSummary?.trim()?.takeIf { it.isNotEmpty() },
            timestampMs = timestampMs
        )
        items.addFirst(entry)
        while (items.size > maxEntries) {
            items.removeLast()
        }
        return entry
    }

    @Synchronized
    fun entries(): List<ExportLogEntry> = items.toList()

    @Synchronized
    fun latest(): ExportLogEntry? = items.firstOrNull()

    @Synchronized
    fun latestFailed(): ExportLogEntry? = items.firstOrNull { it.status == ExportLogStatus.FAILED }

    @Synchronized
    fun retryCandidates(): List<ExportLogEntry> = items.filter {
        it.status == ExportLogStatus.FAILED || it.status == ExportLogStatus.CANCELLED
    }

    @Synchronized
    fun clear() {
        items.clear()
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES: Int = 25
    }
}
