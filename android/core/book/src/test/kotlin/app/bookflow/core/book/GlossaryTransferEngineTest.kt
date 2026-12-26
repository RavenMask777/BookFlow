package app.bookflow.core.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlossaryTransferEngineTest {

    private data class FakeRule(
        val id: String,
        val bookId: String?,
        val original: String,
        val replacement: String,
        val caseSensitive: Boolean = false,
        val wholeWord: Boolean = true,
        val enabled: Boolean = true
    )

    @Test
    fun jsonRoundTripPreservesUnicodeEscapesAndFlags() {
        val entries = listOf(
            GlossaryTransferEntry(
                originalTerm = "Kael \"The Ash\"",
                replacementTerm = "Caelen\nLord",
                caseSensitive = true,
                wholeWord = false,
                enabled = false,
                isGlobal = true
            ),
            GlossaryTransferEntry(
                originalTerm = "青龍",
                replacementTerm = "Azure Dragon",
                caseSensitive = false,
                wholeWord = true,
                enabled = true,
                isGlobal = false
            )
        )
        val json = GlossaryTransferEngine.exportJson(entries, bookTitle = " Chronicles: Book 1 ", exportedAtMs = 42L)
        val parsed = GlossaryTransferEngine.parse(json, "test.json")

        assertEquals(GlossaryPackFormat.JSON, parsed.detectedFormat)
        assertEquals(0, parsed.skippedInvalid)
        assertFalse(parsed.truncated)
        assertEquals(entries, parsed.entries)
    }

    @Test
    fun parseJsonSupportsBookFlowFullBackupGlossaryArrayAndAliases() {
        val backupLike = """
            {
              "version": 3,
              "glossary": [
                {"id": "g1", "bookId": null, "originalTerm": "Aerion", "replacementTerm": "Arion", "enabled": true},
                {"from": "Mireia", "to": "Mireya", "scope": "book", "wholeWord": false, "caseSensitive": true},
                {"originalTerm": "", "replacementTerm": "Invalid"}
              ]
            }
        """.trimIndent()
        val parsed = GlossaryTransferEngine.parse("\uFEFF$backupLike")

        assertEquals(GlossaryPackFormat.JSON, parsed.detectedFormat)
        assertEquals(2, parsed.entries.size)
        assertEquals(1, parsed.skippedInvalid)
        assertTrue(parsed.entries[0].isGlobal)
        assertFalse(parsed.entries[1].isGlobal)
        assertFalse(parsed.entries[1].wholeWord)
        assertTrue(parsed.entries[1].caseSensitive)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseJsonRejectsTrailingGarbage() {
        GlossaryTransferEngine.parse("""{"rules": []} trailing""")
    }

    @Test
    fun csvAndTsvRoundTripHandleQuotedDelimitersAndQuotes() {
        val entries = listOf(
            GlossaryTransferEntry(
                originalTerm = "Lord, \"First\"",
                replacementTerm = "Duke, Prime",
                caseSensitive = true,
                wholeWord = true,
                enabled = true,
                isGlobal = false
            ),
            GlossaryTransferEntry(
                originalTerm = "Tab\tTerm",
                replacementTerm = "Clean Term",
                caseSensitive = false,
                wholeWord = false,
                enabled = false,
                isGlobal = true
            )
        )

        val csv = GlossaryTransferEngine.exportDelimited(entries, GlossaryPackFormat.CSV)
        val csvParsed = GlossaryTransferEngine.parse(csv, "pack.csv")
        assertEquals(GlossaryPackFormat.CSV, csvParsed.detectedFormat)
        assertEquals(entries, csvParsed.entries)

        val tsv = GlossaryTransferEngine.exportDelimited(entries, GlossaryPackFormat.TSV)
        val tsvParsed = GlossaryTransferEngine.parse(tsv, "pack.tsv")
        assertEquals(GlossaryPackFormat.TSV, tsvParsed.detectedFormat)
        assertEquals(entries, tsvParsed.entries)
    }

    @Test
    fun parseHeaderlessTwoColumnListAndComments() {
        val raw = """
            # Character fixes
            Kaelin	Caelen

            Syrra	Serra
            OnlyOneColumn
        """.trimIndent()
        val parsed = GlossaryTransferEngine.parse(raw, "terms.tsv")

        assertEquals(2, parsed.entries.size)
        assertEquals(1, parsed.skippedInvalid)
        assertEquals("Kaelin", parsed.entries[0].originalTerm)
        assertEquals("Caelen", parsed.entries[0].replacementTerm)
        assertTrue(parsed.entries[0].wholeWord)
        assertTrue(parsed.entries[0].enabled)
    }

    @Test
    fun mergeRulesHandlesSkipAndOverwriteStrategies() {
        val existing = listOf(
            FakeRule(id = "r1", bookId = "book-1", original = "Kaelin", replacement = "OldTarget"),
            FakeRule(id = "r2", bookId = null, original = "Elder", replacement = "Archon", caseSensitive = true)
        )
        val incoming = listOf(
            GlossaryTransferEntry("kaelin", "NewTarget", caseSensitive = false, wholeWord = true, enabled = true, isGlobal = false),
            GlossaryTransferEntry("elder", "Sage", caseSensitive = true, wholeWord = true, enabled = true, isGlobal = true),
            GlossaryTransferEntry("Kaelin", "DupAgain", caseSensitive = false, wholeWord = true, enabled = false, isGlobal = false)
        )

        val skippedResult = GlossaryTransferEngine.mergeRules(
            existing = existing,
            incoming = incoming,
            targetBookId = "book-1",
            strategy = GlossaryConflictStrategy.SKIP_EXISTING,
            keyOf = { GlossaryTransferEngine.normalizeRuleKey(it.original, it.caseSensitive, it.wholeWord, it.bookId) },
            createNew = { entry, resolvedBookId, idx ->
                FakeRule("new-$idx", resolvedBookId, entry.originalTerm, entry.replacementTerm, entry.caseSensitive, entry.wholeWord, entry.enabled)
            },
            updateExisting = { current, entry, resolvedBookId ->
                current.copy(bookId = resolvedBookId, replacement = entry.replacementTerm, enabled = entry.enabled)
            }
        )
        assertEquals(1, skippedResult.added)
        assertEquals(0, skippedResult.updated)
        assertEquals(2, skippedResult.skipped)
        assertEquals(3, skippedResult.merged.size)
        assertEquals("OldTarget", skippedResult.merged.first { it.id == "r1" }.replacement)

        val overwriteResult = GlossaryTransferEngine.mergeRules(
            existing = existing,
            incoming = incoming,
            targetBookId = "book-1",
            strategy = GlossaryConflictStrategy.OVERWRITE_EXISTING,
            keyOf = { GlossaryTransferEngine.normalizeRuleKey(it.original, it.caseSensitive, it.wholeWord, it.bookId) },
            createNew = { entry, resolvedBookId, idx ->
                FakeRule("new-$idx", resolvedBookId, entry.originalTerm, entry.replacementTerm, entry.caseSensitive, entry.wholeWord, entry.enabled)
            },
            updateExisting = { current, entry, resolvedBookId ->
                current.copy(bookId = resolvedBookId, replacement = entry.replacementTerm, enabled = entry.enabled)
            }
        )
        assertEquals(1, overwriteResult.added)
        assertEquals(2, overwriteResult.updated)
        assertEquals(0, overwriteResult.skipped)
        assertEquals("DupAgain", overwriteResult.merged.first { it.id == "r1" }.replacement)
        assertFalse(overwriteResult.merged.first { it.id == "r1" }.enabled)
    }

    @Test
    fun matchesFilterRespectsScopeStatusAndQuery() {
        assertTrue(GlossaryTransferEngine.matchesFilter("Kaelin", "Caelen", false, true, "cae", GlossaryFilterMode.ALL))
        assertTrue(GlossaryTransferEngine.matchesFilter("Kaelin", "Caelen", false, true, "", GlossaryFilterMode.THIS_BOOK))
        assertFalse(GlossaryTransferEngine.matchesFilter("Kaelin", "Caelen", true, true, "", GlossaryFilterMode.THIS_BOOK))
        assertTrue(GlossaryTransferEngine.matchesFilter("Kaelin", "Caelen", true, true, "", GlossaryFilterMode.GLOBAL))
        assertTrue(GlossaryTransferEngine.matchesFilter("Kaelin", "Caelen", true, false, "", GlossaryFilterMode.DISABLED))
        assertFalse(GlossaryTransferEngine.matchesFilter("Kaelin", "Caelen", true, false, "", GlossaryFilterMode.ACTIVE))
        assertFalse(GlossaryTransferEngine.matchesFilter("Kaelin", "Caelen", false, true, "nomatch", GlossaryFilterMode.ALL))
    }

    @Test
    fun buildExportFileNameSanitizesUnsafeCharsAndKeepsUnicode() {
        val name = GlossaryTransferEngine.buildExportFileName("My/Book: \"Vol 1\" 物語", GlossaryPackFormat.CSV)
        assertFalse(name.contains('/'))
        assertFalse(name.contains(':'))
        assertFalse(name.contains('"'))
        assertTrue(name.contains("物語"))
        assertTrue(name.endsWith("_glossary.csv"))
    }
}
