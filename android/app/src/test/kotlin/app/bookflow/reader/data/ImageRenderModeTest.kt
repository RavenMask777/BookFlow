package app.bookflow.reader.data

import app.bookflow.core.model.ImageRenderMode
import app.bookflow.core.model.computeWhiteDimCurveLut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageRenderModeTest {

    @Test
    fun whiteDimLutPreservesShadowsAndDimsHighlightsMonotonically() {
        val off = computeWhiteDimCurveLut(0)
        assertEquals(0, off[0])
        assertEquals(128, off[128])
        assertEquals(255, off[255])

        val d20 = computeWhiteDimCurveLut(20)
        val d40 = computeWhiteDimCurveLut(40)
        val d60 = computeWhiteDimCurveLut(60)

        // Low & midtones remain 1:1
        assertEquals(0, d40[0])
        assertEquals(64, d40[64])
        assertEquals(128, d40[128])

        // Non-decreasing curve with no inversion
        for (i in 1..255) {
            assertTrue("Expected monotonic curve at $i", d40[i] >= d40[i - 1])
        }

        // Pure white ceiling drops consistently with stronger dimPercent
        assertTrue(d60[255] < d40[255])
        assertTrue(d40[255] < d20[255])
        assertTrue(d20[255] < off[255])
    }

    @Test
    fun imageRenderModeRoundTripsAndMigratesLegacyBooleans() {
        assertEquals(ImageRenderMode.DIM_WHITE, ImageRenderMode.fromWire("dim_white"))
        assertEquals(ImageRenderMode.KNOCKOUT_EDGES, ImageRenderMode.fromWire("KNOCKOUT_EDGES"))
        assertEquals(ImageRenderMode.MONO_INK, ImageRenderMode.fromWire("mono_ink"))
        assertEquals(ImageRenderMode.ORIGINAL, ImageRenderMode.fromWire("unknown"))

        assertEquals(
            ImageRenderMode.KNOCKOUT_EDGES,
            ImageRenderMode.fromLegacy(transparentBg = true, invertInDark = false)
        )
        assertEquals(
            ImageRenderMode.MONO_INK,
            ImageRenderMode.fromLegacy(transparentBg = false, invertInDark = true)
        )
        assertEquals(
            ImageRenderMode.ORIGINAL,
            ImageRenderMode.fromLegacy(transparentBg = false, invertInDark = false)
        )
    }

    @Test
    fun appReaderPrefsPersistsImageRenderModeAndClampsWhiteDimPercent() {
        val prefs = AppReaderPrefs(
            imageRenderMode = ImageRenderMode.DIM_WHITE,
            imageWhiteDimPercent = 45
        )
        val engineSettings = prefs.toEngineSettings()
        assertEquals(ImageRenderMode.DIM_WHITE, engineSettings.imageRenderMode)
        assertEquals(45, engineSettings.imageWhiteDimPercent)

        val clamped = AppReaderPrefs(imageWhiteDimPercent = 120).toEngineSettings()
        assertEquals(60, clamped.imageWhiteDimPercent)
        val clampedLow = AppReaderPrefs(imageWhiteDimPercent = -10).toEngineSettings()
        assertEquals(0, clampedLow.imageWhiteDimPercent)
    }
}
