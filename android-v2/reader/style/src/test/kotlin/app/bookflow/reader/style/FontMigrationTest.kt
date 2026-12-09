package app.bookflow.reader.style

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FontMigrationTest {

    private val all27LegacyFonts = listOf(
        // A. Sans-serif (12)
        "Helvetica" to "sans",
        "Inter" to "sans",
        "Roboto" to "sans",
        "Noto Sans" to "sans",
        "Open Sans" to "sans",
        "Lato" to "sans",
        "Source Sans 3" to "sans",
        "Nunito Sans" to "sans",
        "Atkinson Hyperlegible" to "sans",
        "IBM Plex Sans" to "sans",
        "Work Sans" to "sans",
        "Manrope" to "sans",
        // B. Serif (10)
        "Literata" to "serif",
        "Source Serif 4" to "serif",
        "Lora" to "serif",
        "Merriweather" to "serif",
        "Noto Serif" to "serif",
        "Libre Baskerville" to "serif",
        "Crimson Pro" to "serif",
        "Charter" to "serif",
        "Bitter" to "serif",
        "EB Garamond" to "serif",
        // C. Rounded (5)
        "Nunito" to "rounded",
        "Quicksand" to "rounded",
        "Rubik" to "rounded",
        "Varela Round" to "rounded",
        "Comfortaa" to "rounded"
    )

    @Test
    fun all27LegacyFontsMapToPresentBundledFontWithCategoryPreservation() {
        assertEquals(27, all27LegacyFonts.size)
        for ((legacyName, expectedCategory) in all27LegacyFonts) {
            val mapped = BundledFontCatalog.mapLegacyFontChoice(legacyName)
            val target = BundledFontCatalog.findByIdOrName(mapped.resolvedFontId)
            assertNotNull("Mapped font missing for $legacyName -> ${mapped.resolvedFontId}", target)
            assertEquals(
                "Category drifted for $legacyName -> ${target!!.id}",
                expectedCategory,
                target.category
            )
            assertEquals("OFL-1.1", target.licenseId)
        }
    }

    @Test
    fun monoAndDyslexiaAliasesResolveToMonoAndDyslexia() {
        val mono = BundledFontCatalog.mapLegacyFontChoice("monospace")
        assertEquals("jetbrains-mono", mono.resolvedFontId)
        assertEquals("mono", mono.fallbackCategory)

        val dyslexia = BundledFontCatalog.mapLegacyFontChoice("OpenDyslexic")
        assertEquals("opendyslexic", dyslexia.resolvedFontId)
        assertEquals("dyslexia", dyslexia.fallbackCategory)
    }

    @Test
    fun epubDefaultAndUnknownNeverBreakOrReturnMissingFont() {
        val epubDefault = BundledFontCatalog.mapLegacyFontChoice("epub-default")
        assertTrue(epubDefault.isEpubDefault)
        assertNotNull(BundledFontCatalog.findByIdOrName(epubDefault.resolvedFontId))

        val unknown = BundledFontCatalog.mapLegacyFontChoice("SomeNonExistentCustomFont")
        assertFalse(unknown.isEpubDefault)
        assertNotNull(BundledFontCatalog.findByIdOrName(unknown.resolvedFontId))
    }

    @Test
    fun bundledCatalogHas11Ofl11FamiliesAndValidFontFaceCss() {
        assertEquals(11, BundledFontCatalog.bundledFamilies.size)
        val css = ReaderStyleEngine.buildFontFaceCss()
        for (fam in BundledFontCatalog.bundledFamilies) {
            assertEquals("OFL-1.1", fam.licenseId)
            assertTrue("Missing license path for ${fam.id}", fam.licenseAssetPath.endsWith(".txt"))
            assertTrue("Missing @font-face for ${fam.familyName}", css.contains("'${fam.familyName}'"))
        }
        assertFalse("CSS must never reference fonts.googleapis.com", css.contains("googleapis.com"))
    }
}
