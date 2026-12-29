package app.bookflow.reader

import app.bookflow.core.book.BookPipeline
import app.bookflow.core.book.TermRule
import app.bookflow.core.model.computeWhiteDimCurveLut
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Shared D.1 JS/Kotlin parity tests reading fixtures under `schemas/parity/`.
 * Ensures image exposure curves and glossary term replacement stay identical
 * between `android/reader/runtime-js` and Kotlin `:core:model` / `:core:book`.
 */
class ParityFixturesTest {

    private fun loadFixture(fileName: String): JSONObject {
        val candidates = listOf(
            File("schemas/parity/$fileName"),
            File("../schemas/parity/$fileName"),
            File("../../schemas/parity/$fileName")
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Could not locate schemas/parity/$fileName from cwd=${File(".").absolutePath}")
        return JSONObject(file.readText(Charsets.UTF_8))
    }

    @Test
    fun whiteDimCurveFixtureMatchesKotlinLut() {
        val fixture = loadFixture("white-dim-curve.json")
        val steps = fixture.getInt("steps")
        val maxDelta = fixture.getInt("maxLutDelta")
        val cases = fixture.getJSONArray("cases")

        for (idx in 0 until cases.length()) {
            val tc = cases.getJSONObject(idx)
            val dimPercent = tc.getInt("dimPercent")
            val expectedCeiling = tc.getDouble("expectedCeiling")
            val expectedLut255 = tc.getInt("expectedLut255")

            val lut = computeWhiteDimCurveLut(dimPercent)
            assertEquals("dimPercent=$dimPercent size", 256, lut.size)
            assertEquals("dimPercent=$dimPercent lut[0]", 0, lut[0])
            assertEquals("dimPercent=$dimPercent lut[255]", expectedLut255, lut[255])

            // Verify every sampled step matches the shared JS curve formula within maxLutDelta LSB.
            val dim = dimPercent.coerceIn(0, 60) / 100.0
            val ceiling = 1.0 - dim * 0.6
            val knee = min(0.78, ceiling - 0.08)
            assertEquals("dimPercent=$dimPercent ceiling", expectedCeiling, ceiling, 1e-6)
            for (s in 0..steps) {
                val x = s.toDouble() / steps.toDouble()
                val jsY = if (x <= knee || dim <= 0.0) {
                    x
                } else {
                    knee + ((x - knee) / (1.0 - knee)) * (ceiling - knee)
                }
                val lutIdx = (x * 255.0).roundToInt().coerceIn(0, 255)
                val expectedAtStep = (jsY * 255.0).roundToInt().coerceIn(0, 255)
                assertTrue(
                    "dimPercent=$dimPercent step=$s lut=${lut[lutIdx]} expected=$expectedAtStep",
                    abs(lut[lutIdx] - expectedAtStep) <= maxDelta
                )
            }
            for (i in 1 until lut.size) {
                assertTrue("dimPercent=$dimPercent monotonic at $i", lut[i] >= lut[i - 1])
            }
        }
    }

    @Test
    fun glossaryFixtureMatchesBookPipeline() {
        val fixture = loadFixture("glossary-and-edits.json")
        val cases = fixture.getJSONArray("glossaryCases")

        for (idx in 0 until cases.length()) {
            val tc = cases.getJSONObject(idx)
            val name = tc.getString("name")
            val input = tc.getString("input")
            val expected = tc.getString("expected")
            val rawRules = tc.getJSONArray("rules")
            val rules = (0 until rawRules.length()).map { rIdx ->
                val r = rawRules.getJSONObject(rIdx)
                TermRule(
                    original = r.getString("original"),
                    replacement = r.getString("replacement"),
                    wholeWord = r.getBoolean("wholeWord"),
                    caseSensitive = r.getBoolean("caseSensitive"),
                    enabled = r.getBoolean("enabled")
                )
            }

            val xhtml = "<html xmlns=\"http://www.w3.org/1999/xhtml\"><body><p>$input</p></body></html>"
            val doc = BookPipeline.run(
                originalMarkup = xhtml,
                chapterHref = "OEBPS/parity.xhtml",
                termRules = rules
            )
            val actual = doc.blocks.single().effectiveText
            assertEquals("glossary case: $name", expected, actual)
        }
    }
}
