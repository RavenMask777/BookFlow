package app.bookflow.core.book

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class NotesExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    MARKDOWN("Markdown (.md)", "md", "text/markdown"),
    TEXT("Plain Text (.txt)", "txt", "text/plain"),
    HTML("HTML (.html)", "html", "text/html")
}

enum class AnnotationFilterMode(val label: String) {
    ALL("All"),
    WITH_NOTES("With Notes"),
    FILL("Fill"),
    UNDERLINE("Underline"),
    WAVY("Wavy"),
    STRIKE("Strike")
}

data class ExportableAnnotation(
    val chapterIndex: Int,
    val chapterTitle: String,
    val pageIndex: Int,
    val quoteExact: String,
    val note: String,
    val styleLabel: String,
    val colorHex: String,
    val createdAtMs: Long = 0L
)

data class ExportableBookmark(
    val chapterIndex: Int,
    val chapterTitle: String,
    val pageIndex: Int,
    val snippet: String,
    val createdAtMs: Long = 0L
)

/**
 * Pure Kotlin, zero-network exporter and filter helper for reading highlights, notes, bookmarks,
 * and long-book TOC filtering.
 */
object ReadingNotesExporter {
    private val UNSAFE_FILE_CHARS_REGEX = Regex("""[\\/:*?"<>|\u0000-\u001F\u007F]+""")
    private val SAFE_HEX_COLOR_REGEX = Regex("""^#[0-9A-Fa-f]{6}$""")

    fun buildExportFileName(bookTitle: String, format: NotesExportFormat): String {
        val stem = bookTitle
            .trim()
            .replace(UNSAFE_FILE_CHARS_REGEX, "_")
            .trim('_')
            .take(36)
            .ifBlank { "bookflow" }
        return "${stem}_notes.${format.extension}"
    }

    fun matchesTocQuery(title: String, query: String): Boolean {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return true
        return title.contains(cleanQuery, ignoreCase = true)
    }

    fun matchesAnnotationFilter(
        quoteExact: String,
        note: String,
        chapterTitle: String,
        styleWireId: String,
        colorHex: String,
        query: String,
        mode: AnnotationFilterMode,
        selectedColorHex: String? = null
    ): Boolean {
        val normStyle = styleWireId.trim().lowercase(Locale.ROOT)
        val matchesMode = when (mode) {
            AnnotationFilterMode.ALL -> true
            AnnotationFilterMode.WITH_NOTES -> note.isNotBlank()
            AnnotationFilterMode.FILL -> normStyle == "fill"
            AnnotationFilterMode.UNDERLINE -> normStyle == "underline"
            AnnotationFilterMode.WAVY -> normStyle == "wavy"
            AnnotationFilterMode.STRIKE -> normStyle == "strike"
        }
        if (!matchesMode) return false
        if (!selectedColorHex.isNullOrBlank()) {
            if (!colorHex.trim().equals(selectedColorHex.trim(), ignoreCase = true)) {
                return false
            }
        }
        val q = query.trim()
        if (q.isEmpty()) return true
        return quoteExact.contains(q, ignoreCase = true) ||
            note.contains(q, ignoreCase = true) ||
            chapterTitle.contains(q, ignoreCase = true)
    }

    fun export(
        bookTitle: String,
        bookAuthor: String,
        annotations: List<ExportableAnnotation>,
        bookmarks: List<ExportableBookmark>,
        format: NotesExportFormat,
        exportedAtMs: Long = 0L
    ): String {
        val sortedAnnotations = annotations.sortedWith(
            compareBy<ExportableAnnotation> { it.chapterIndex }
                .thenBy { it.pageIndex }
                .thenBy { it.createdAtMs }
        )
        val sortedBookmarks = bookmarks.sortedWith(
            compareBy<ExportableBookmark> { it.chapterIndex }
                .thenBy { it.pageIndex }
                .thenBy { it.createdAtMs }
        )
        return when (format) {
            NotesExportFormat.MARKDOWN -> formatMarkdown(bookTitle, bookAuthor, sortedAnnotations, sortedBookmarks, exportedAtMs)
            NotesExportFormat.TEXT -> formatPlainText(bookTitle, bookAuthor, sortedAnnotations, sortedBookmarks, exportedAtMs)
            NotesExportFormat.HTML -> formatHtml(bookTitle, bookAuthor, sortedAnnotations, sortedBookmarks, exportedAtMs)
        }
    }

    fun formatMarkdown(
        bookTitle: String,
        bookAuthor: String,
        annotations: List<ExportableAnnotation>,
        bookmarks: List<ExportableBookmark>,
        exportedAtMs: Long = 0L
    ): String {
        val sb = StringBuilder(annotations.size * 180 + bookmarks.size * 90 + 160)
        sb.append("# ").append(bookTitle.trim().ifBlank { "Untitled Book" }).append('\n')
        val metaParts = buildMetaParts(bookAuthor, annotations.size, bookmarks.size, exportedAtMs)
        if (metaParts.isNotEmpty()) {
            sb.append('\n').append(metaParts.joinToString(" · ")).append('\n')
        }

        if (annotations.isNotEmpty()) {
            sb.append("\n## Highlights & Notes\n")
            val grouped = annotations.groupBy { it.chapterIndex to it.chapterTitle.ifBlank { "Chapter ${it.chapterIndex + 1}" } }
            for ((chapterKey, items) in grouped) {
                sb.append("\n### ").append(chapterKey.second).append('\n')
                for (ann in items) {
                    val pageLabel = "Page ${ann.pageIndex + 1}"
                    val style = ann.styleLabel.ifBlank { "Highlight" }
                    sb.append('\n')
                    val quoteLines = ann.quoteExact.trim().replace("\r\n", "\n").replace('\r', '\n').split('\n')
                    for (line in quoteLines) {
                        sb.append("> ").append(line).append('\n')
                    }
                    sb.append('\n')
                    sb.append("*").append(style).append(" · ").append(pageLabel).append("*\n")
                    if (ann.note.isNotBlank()) {
                        sb.append("\n**Note:** ").append(ann.note.trim()).append('\n')
                    }
                }
            }
        }

        if (bookmarks.isNotEmpty()) {
            sb.append("\n## Bookmarks\n\n")
            for (bm in bookmarks) {
                val chapter = bm.chapterTitle.ifBlank { "Chapter ${bm.chapterIndex + 1}" }
                sb.append("- **").append(chapter).append(" · Page ").append(bm.pageIndex + 1).append("**")
                if (bm.snippet.isNotBlank()) {
                    sb.append(" — ").append(bm.snippet.trim().replace('\n', ' '))
                }
                sb.append('\n')
            }
        }

        if (annotations.isEmpty() && bookmarks.isEmpty()) {
            sb.append("\nNo highlights, notes, or bookmarks exported.\n")
        }
        return sb.toString()
    }

    fun formatPlainText(
        bookTitle: String,
        bookAuthor: String,
        annotations: List<ExportableAnnotation>,
        bookmarks: List<ExportableBookmark>,
        exportedAtMs: Long = 0L
    ): String {
        val sb = StringBuilder(annotations.size * 160 + bookmarks.size * 80 + 160)
        sb.append(bookTitle.trim().ifBlank { "Untitled Book" }).append('\n')
        val metaParts = buildMetaParts(bookAuthor, annotations.size, bookmarks.size, exportedAtMs)
        if (metaParts.isNotEmpty()) {
            sb.append(metaParts.joinToString(" | ")).append('\n')
        }
        sb.append("=".repeat(40)).append('\n')

        if (annotations.isNotEmpty()) {
            sb.append("\nHIGHLIGHTS & NOTES\n")
            val grouped = annotations.groupBy { it.chapterIndex to it.chapterTitle.ifBlank { "Chapter ${it.chapterIndex + 1}" } }
            for ((chapterKey, items) in grouped) {
                sb.append("\n[").append(chapterKey.second).append("]\n")
                for (ann in items) {
                    val style = ann.styleLabel.ifBlank { "Highlight" }
                    sb.append("  \"").append(ann.quoteExact.trim()).append("\"\n")
                    sb.append("  (").append(style).append(", Page ").append(ann.pageIndex + 1).append(")\n")
                    if (ann.note.isNotBlank()) {
                        sb.append("  Note: ").append(ann.note.trim()).append('\n')
                    }
                    sb.append('\n')
                }
            }
        }

        if (bookmarks.isNotEmpty()) {
            sb.append("\nBOOKMARKS\n")
            for (bm in bookmarks) {
                val chapter = bm.chapterTitle.ifBlank { "Chapter ${bm.chapterIndex + 1}" }
                sb.append("- ").append(chapter).append(" (Page ").append(bm.pageIndex + 1).append(')')
                if (bm.snippet.isNotBlank()) {
                    sb.append(": ").append(bm.snippet.trim().replace('\n', ' '))
                }
                sb.append('\n')
            }
        }

        if (annotations.isEmpty() && bookmarks.isEmpty()) {
            sb.append("\nNo highlights, notes, or bookmarks exported.\n")
        }
        return sb.toString()
    }

    fun formatHtml(
        bookTitle: String,
        bookAuthor: String,
        annotations: List<ExportableAnnotation>,
        bookmarks: List<ExportableBookmark>,
        exportedAtMs: Long = 0L
    ): String {
        val safeTitle = escapeHtml(bookTitle.trim().ifBlank { "Untitled Book" })
        val metaParts = buildMetaParts(bookAuthor, annotations.size, bookmarks.size, exportedAtMs)
        val sb = StringBuilder(annotations.size * 260 + bookmarks.size * 120 + 600)
        sb.append("<!doctype html>\n<html lang=\"en\">\n<head>\n")
        sb.append("<meta charset=\"utf-8\">\n")
        sb.append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n")
        sb.append("<title>").append(safeTitle).append(" — Notes</title>\n")
        sb.append("<style>")
        sb.append("body{font-family:system-ui,-apple-system,sans-serif;max-width:760px;margin:24px auto;padding:0 16px;line-height:1.55;color:#1f2937;background:#fff}")
        sb.append("h1{font-size:1.5rem;margin-bottom:.25rem}")
        sb.append(".meta{color:#6b7280;font-size:.9rem;margin-bottom:1.25rem}")
        sb.append("h2{font-size:1.15rem;margin-top:1.75rem;border-bottom:1px solid #e5e7eb;padding-bottom:.25rem}")
        sb.append("h3{font-size:1rem;color:#374151;margin:1.1rem 0 .5rem}")
        sb.append(".item{border-left:4px solid #8b5cf6;padding:.5rem .9rem;margin:.6rem 0;background:#f9fafb;border-radius:0 6px 6px 0}")
        sb.append("blockquote{margin:0;white-space:pre-wrap}")
        sb.append(".caption{font-size:.82rem;color:#6b7280;margin-top:.35rem}")
        sb.append(".note{margin-top:.4rem;font-size:.94rem;color:#111827}")
        sb.append("ul{padding-left:1.25rem}")
        sb.append("li{margin:.4rem 0}")
        sb.append("</style>\n</head>\n<body>\n")
        sb.append("<h1>").append(safeTitle).append("</h1>\n")
        if (metaParts.isNotEmpty()) {
            sb.append("<p class=\"meta\">").append(escapeHtml(metaParts.joinToString(" · "))).append("</p>\n")
        }

        if (annotations.isNotEmpty()) {
            sb.append("<h2>Highlights &amp; Notes</h2>\n")
            val grouped = annotations.groupBy { it.chapterIndex to it.chapterTitle.ifBlank { "Chapter ${it.chapterIndex + 1}" } }
            for ((chapterKey, items) in grouped) {
                sb.append("<h3>").append(escapeHtml(chapterKey.second)).append("</h3>\n")
                for (ann in items) {
                    val accent = sanitizeHexColor(ann.colorHex)
                    sb.append("<div class=\"item\" style=\"border-left-color:").append(accent).append("\">")
                    sb.append("<blockquote>").append(escapeHtml(ann.quoteExact.trim())).append("</blockquote>")
                    sb.append("<div class=\"caption\">")
                        .append(escapeHtml(ann.styleLabel.ifBlank { "Highlight" }))
                        .append(" · Page ").append(ann.pageIndex + 1)
                        .append("</div>")
                    if (ann.note.isNotBlank()) {
                        sb.append("<div class=\"note\"><strong>Note:</strong> ")
                            .append(escapeHtml(ann.note.trim()))
                            .append("</div>")
                    }
                    sb.append("</div>\n")
                }
            }
        }

        if (bookmarks.isNotEmpty()) {
            sb.append("<h2>Bookmarks</h2>\n<ul>\n")
            for (bm in bookmarks) {
                val chapter = bm.chapterTitle.ifBlank { "Chapter ${bm.chapterIndex + 1}" }
                sb.append("<li><strong>").append(escapeHtml(chapter))
                    .append(" · Page ").append(bm.pageIndex + 1).append("</strong>")
                if (bm.snippet.isNotBlank()) {
                    sb.append(" — ").append(escapeHtml(bm.snippet.trim().replace('\n', ' ')))
                }
                sb.append("</li>\n")
            }
            sb.append("</ul>\n")
        }

        if (annotations.isEmpty() && bookmarks.isEmpty()) {
            sb.append("<p>No highlights, notes, or bookmarks exported.</p>\n")
        }
        sb.append("</body>\n</html>\n")
        return sb.toString()
    }

    private fun buildMetaParts(
        bookAuthor: String,
        annotationCount: Int,
        bookmarkCount: Int,
        exportedAtMs: Long
    ): List<String> {
        val parts = mutableListOf<String>()
        if (bookAuthor.isNotBlank()) parts.add("By ${bookAuthor.trim()}")
        if (annotationCount > 0) {
            parts.add("$annotationCount ${if (annotationCount == 1) "highlight" else "highlights"}")
        }
        if (bookmarkCount > 0) {
            parts.add("$bookmarkCount ${if (bookmarkCount == 1) "bookmark" else "bookmarks"}")
        }
        if (exportedAtMs > 0L) {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            parts.add("Exported ${fmt.format(Date(exportedAtMs))}")
        }
        return parts
    }

    private fun sanitizeHexColor(raw: String): String {
        val clean = raw.trim()
        return if (SAFE_HEX_COLOR_REGEX.matches(clean)) clean else "#8b5cf6"
    }

    private fun escapeHtml(text: String): String {
        val sb = StringBuilder(text.length + 8)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
