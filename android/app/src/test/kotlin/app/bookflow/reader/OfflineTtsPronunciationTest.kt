package app.bookflow.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineTtsPronunciationTest {

    @Test
    fun bookScopedRuleOverridesGlobalRuleAndRespectsBookHash() {
        val rules = listOf(
            SpeakAsRule(
                id = "g1",
                matchText = "Lior",
                speakAs = "Lee-or",
                scope = SpeakAsRuleScope.GLOBAL
            ),
            SpeakAsRule(
                id = "b1",
                matchText = "Lior",
                speakAs = "Lie-or",
                scope = SpeakAsRuleScope.BOOK,
                bookSha256 = "AABBCC"
            ),
            SpeakAsRule(
                id = "b2",
                matchText = "Ryn",
                speakAs = "Reen",
                scope = SpeakAsRuleScope.BOOK,
                bookSha256 = "DDEEFF"
            )
        )

        val matchBook = TtsPronunciationEngine.apply("Lior met Ryn.", rules, bookSha256 = "aabbcc")
        assertEquals("Lie-or met Ryn.", matchBook.spokenText)

        val otherBook = TtsPronunciationEngine.apply("Lior met Ryn.", rules, bookSha256 = "112233")
        assertEquals("Lee-or met Ryn.", otherBook.spokenText)
    }

    @Test
    fun mapsSpokenWordOffsetsBackToDisplayTextAcrossExpansionsAndContractions() {
        val rules = listOf(
            SpeakAsRule(id = "r1", matchText = "Dr.", speakAs = "Doctor", wholeWord = false),
            SpeakAsRule(id = "r2", matchText = "Saint Petersburg", speakAs = "SPB", wholeWord = true)
        )
        val display = "Dr. Vance left Saint Petersburg today."
        val transform = TtsPronunciationEngine.apply(display, rules)
        assertEquals("Doctor Vance left SPB today.", transform.spokenText)

        // Word inside expanded "Doctor" maps back to "Dr."
        val (drS, drE) = transform.mapSpokenRangeToDisplay(0, 6)
        assertEquals("Dr.", display.substring(drS, drE))

        // Word after expansion ("Vance") stays exact despite +3 char shift.
        val vanceStart = transform.spokenText.indexOf("Vance")
        val (vS, vE) = transform.mapSpokenRangeToDisplay(vanceStart, vanceStart + 5)
        assertEquals("Vance", display.substring(vS, vE))

        // Shortened "SPB" maps back to "Saint Petersburg".
        val spbStart = transform.spokenText.indexOf("SPB")
        val (spbS, spbE) = transform.mapSpokenRangeToDisplay(spbStart, spbStart + 3)
        assertEquals("Saint Petersburg", display.substring(spbS, spbE))

        // Trailing word ("today") stays exact after expansion + contraction.
        val todayStart = transform.spokenText.indexOf("today")
        val (tS, tE) = transform.mapSpokenRangeToDisplay(todayStart, todayStart + 5)
        assertEquals("today", display.substring(tS, tE))
    }

    @Test
    fun wholeWordLongestMatchSinglePassAndNoOpFastPath() {
        val rules = listOf(
            SpeakAsRule(id = "r1", matchText = "Arch", speakAs = "Ark", wholeWord = true),
            SpeakAsRule(id = "r2", matchText = "Arch Mage", speakAs = "Ark Mayj", wholeWord = true),
            SpeakAsRule(id = "r3", matchText = "Ark", speakAs = "Boat", wholeWord = true),
            SpeakAsRule(id = "r4", matchText = "Hero", speakAs = "Heh-roh", enabled = false)
        )
        val text = "The Arch Mage passed the archway and the Arch with Hero."
        val res = TtsPronunciationEngine.apply(text, rules)
        assertEquals("The Ark Mayj passed the archway and the Ark with Hero.", res.spokenText)

        val untouched = TtsPronunciationEngine.apply("Plain sentence.", rules)
        assertEquals("Plain sentence.", untouched.spokenText)
        assertTrue(untouched.segments.isEmpty())
    }

    @Test
    fun extractChapterForSpeechPreservesDisplayTextAndAttachesSpokenMeta() {
        val xhtml = "<html xmlns=\"http://www.w3.org/1999/xhtml\"><body><p>Dr. Kaelen spoke.</p></body></html>"
        val res = OfflineTtsQueue.extractChapterForSpeech(
            xhtml = xhtml,
            pronunciationRules = listOf(
                SpeakAsRule(id = "r1", matchText = "Dr.", speakAs = "Doctor", wholeWord = false),
                SpeakAsRule(id = "r2", matchText = "Kaelen", speakAs = "Kay-len", wholeWord = true)
            )
        )
        assertEquals(listOf("Dr. Kaelen spoke."), res.paragraphs)
        val meta = res.utteranceMeta.single()
        assertEquals("Doctor Kay-len spoke.", meta.spokenText)
        assertTrue(meta.pronunciationSegments.isNotEmpty())
    }
}
