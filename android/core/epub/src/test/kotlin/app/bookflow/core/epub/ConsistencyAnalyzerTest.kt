package app.bookflow.core.epub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsistencyAnalyzerTest {

    @Test
    fun rejectsOrdinaryLowercaseWordsAndStopwords_CON1() {
        val chapters = listOf(
            Triple(
                0,
                "Chapter 1",
                """
                Wild wind blew across the valley. Later the wild wind returned.

                Among the stones, she stood along the wall. Along the road, among the trees.

                Miss Elena smiled. He would miss her deeply and never miss a letter.
                """.trimIndent()
            )
        )
        val clusters = EpubEditingMoatEngine.findProperNameClusters(chapters)
        val terms = clusters.flatMap { listOf(it.canonicalTerm) + it.variants.map { v -> v.term } }.toSet()
        assertFalse("Wild/Wind should not be flagged", "Wild" in terms || "Wind" in terms)
        assertFalse("Among/Along should not be flagged", "Among" in terms || "Along" in terms)
        assertFalse("Miss should not be flagged", "Miss" in terms)
    }

    @Test
    fun skipsEnglishMorphologicalDerivations_CON2() {
        assertTrue(ConsistencyAnalyzer.areMorphologicalVariants("cultivating", "cultivation"))
        assertTrue(ConsistencyAnalyzer.areMorphologicalVariants("cultivator", "cultivation"))
        assertTrue(ConsistencyAnalyzer.areMorphologicalVariants("derivative", "derivation"))
        assertTrue(ConsistencyAnalyzer.areMorphologicalVariants("knights", "knight"))
        assertFalse(ConsistencyAnalyzer.areMorphologicalVariants("kaelen", "kaelin"))

        val chapters = listOf(
            Triple(
                0,
                "Chapter 1",
                """
                In the Hall of Cultivating, disciples studied Cultivating daily.

                The Elder of Cultivation wrote scrolls on Cultivation and Cultivator paths.
                """.trimIndent()
            )
        )
        val clusters = EpubEditingMoatEngine.findProperNameClusters(chapters)
        assertTrue(clusters.isEmpty())
    }

    @Test
    fun treatsMandarinPinyinNamesAsDistinct_CON3() {
        assertTrue(ConsistencyAnalyzer.isLikelyPinyinName("ling"))
        assertTrue(ConsistencyAnalyzer.isLikelyPinyinName("long"))
        assertTrue(ConsistencyAnalyzer.isLikelyPinyinName("zhang"))
        assertTrue(ConsistencyAnalyzer.isLikelyPinyinName("zheng"))
        assertTrue(ConsistencyAnalyzer.isLikelyPinyinName("qingyun"))
        assertTrue(ConsistencyAnalyzer.isLikelyPinyinName("qingyue"))
        assertTrue(ConsistencyAnalyzer.isLikelyPinyinName("xiaofan"))
        assertTrue(ConsistencyAnalyzer.isLikelyPinyinName("xiaotian"))
        assertFalse(ConsistencyAnalyzer.isLikelyPinyinName("kaelen"))

        val chapters = listOf(
            Triple(
                0,
                "Chapter 1",
                """
                He bowed to Qingyun and thanked Qingyun at dawn. Later Qingyun waited.

                At dusk he spoke with Qingyue before Qingyue left.

                In the courtyard, Zhang greeted Zheng. Both Zhang and Zheng nodded.
                """.trimIndent()
            )
        )
        val clusters = EpubEditingMoatEngine.findProperNameClusters(chapters)
        assertTrue("Valid pinyin pairs must never be flagged as Likely", clusters.none { it.confidence == ConsistencyConfidence.LIKELY })
        assertTrue("Equal-ish pinyin pairs should be excluded", clusters.isEmpty())
    }

    @Test
    fun demotesCoOccurringAndFrequentPairsToPossible_CON4_CON5() {
        val chapters = listOf(
            Triple(
                0,
                "Chapter 1",
                """
                He saw Daren enter the inn. Later he spoke with Daren.

                He called Daren again, and Daren answered. He thanked Daren.

                Outside, Darin waited near Daren by the gate.
                """.trimIndent()
            )
        )
        val clusters = EpubEditingMoatEngine.findProperNameClusters(chapters)
        val daren = clusters.firstOrNull { it.canonicalTerm == "Daren" }
        assertEquals("Daren", daren?.canonicalTerm)
        val darin = daren?.variants?.firstOrNull { it.term == "Darin" }
        assertEquals(ConsistencyConfidence.POSSIBLE, darin?.confidence)
        assertEquals(1, darin?.coOccurrenceParagraphs)
    }

    @Test
    fun classifiesClearTypoInSeparateParagraphAsLikelyWithSampleSentences_CON5_CON6() {
        val chapters = listOf(
            Triple(
                0,
                "Chapter 1",
                """
                The scout followed Kaelen across the ridge.

                By noon, Kaelen stopped beside the river.

                That evening Kaelen lit a lantern.
                """.trimIndent()
            ),
            Triple(
                1,
                "Chapter 2",
                "Dawn broke as Kaelin stepped through the archway."
            )
        )
        val clusters = EpubEditingMoatEngine.findProperNameClusters(chapters)
        val kaelen = clusters.firstOrNull { it.canonicalTerm == "Kaelen" }
        assertEquals(ConsistencyConfidence.LIKELY, kaelen?.confidence)
        assertTrue(kaelen?.canonicalSampleSentence.orEmpty().contains("Kaelen"))
        val kaelin = kaelen?.variants?.firstOrNull { it.term == "Kaelin" }
        assertEquals(ConsistencyConfidence.LIKELY, kaelin?.confidence)
        assertTrue(kaelin?.sampleSentence.orEmpty().contains("Kaelin"))
    }

    @Test
    fun normalizesPairKeysAndHonorsDismissedPairs_CON7() {
        val keyA = EpubEditingMoatEngine.normalizeConsistencyPairKey("Kaelen", "Kaelin")
        val keyB = EpubEditingMoatEngine.normalizeConsistencyPairKey("kaelin", "kaelen")
        assertEquals(keyA, keyB)

        val chapters = listOf(
            Triple(0, "Ch 1", "He saw Kaelen leave.\n\nThen Kaelen waited.\n\nAnd Kaelen returned."),
            Triple(1, "Ch 2", "He met Kaelin at dusk.")
        )
        val dismissed = EpubEditingMoatEngine.findProperNameClusters(
            chapters = chapters,
            dismissedPairs = setOf(keyA)
        )
        assertTrue(dismissed.none { it.canonicalTerm == "Kaelen" })
    }
}
