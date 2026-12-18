package com.riniso.qvoice.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PronunciationsTest {

    private val nguyen = Pronunciation("Nguyen", "Win")
    private val r = { s: Int, e: Int -> TextChunker.SourceRange(s, e) }

    @Test
    fun wholeWordsOnlyAndAnyCase() {
        val list = listOf(Pronunciation("Ravi", "Raavi"))
        assertEquals("Raavi met Ravindra; Raavi.", RewrittenText.apply("ravi met Ravindra; RAVI.", list, "en").text)
    }

    @Test
    fun matchCaseKeepsOtherCasesAlone() {
        val list = listOf(Pronunciation("US", "you ess", matchCase = true))
        assertEquals("you ess and us", RewrittenText.apply("US and us", list, "en").text)
    }

    @Test
    fun longestEntryWinsAndMultiWordEntriesWork() {
        val list = listOf(Pronunciation("Dr", "Doctor"), Pronunciation("Dr. Rao", "Doctor Raao"))
        assertEquals("Doctor Raao and Doctor Mehta", RewrittenText.apply("Dr. Rao and Dr Mehta", list, "en").text)
    }

    @Test
    fun languageEntriesApplyOnlyToThatLanguage() {
        val list = listOf(Pronunciation("Bank", "பேங்க்", language = "ta"))
        assertEquals("Bank", RewrittenText.apply("Bank", list, "en-US").text)
        assertEquals("பேங்க்", RewrittenText.apply("Bank", list, "ta-IN").text)
    }

    @Test
    fun tamilWordsMatchWholeDespiteVowelSigns() {
        // "கல்" must not match inside "கல்வி": the virama and vowel signs are part of the word.
        val list = listOf(Pronunciation("கல்", "கல்லு"))
        assertEquals("கல்லு கல்வி", RewrittenText.apply("கல் கல்வி", list, "ta").text)
    }

    @Test
    fun withoutCorrectionsTheTextAndRangesAreUntouched() {
        val w = RewrittenText.apply("Hello there.", emptyList(), "en")
        assertFalse(w.changed)
        assertEquals("Hello there.", w.text)
        assertEquals(r(0, 5), w.toSource(r(0, 5)))
    }

    @Test
    fun rangesPointBackAtTheClientsText() {
        // "Ask Nguyen now. Then go." → "Ask Win now. Then go."
        val src = "Ask Nguyen now. Then go."
        val w = RewrittenText.apply(src, listOf(nguyen), "en")
        assertEquals("Ask Win now. Then go.", w.text)
        // First sentence in the rewritten text [0, 12) → [0, 15) of the source.
        assertEquals(r(0, 15), w.toSource(r(0, 12)))
        // Second sentence [13, 21) → [16, 24).
        assertEquals(r(16, 24), w.toSource(r(13, 21)))
        assertEquals(src.substring(16, 24), "Then go.")
        // Just the replaced word maps to the whole original word.
        assertEquals(r(4, 10), w.toSource(r(4, 7)))
        // Part of a replacement maps to all of it.
        assertEquals(r(4, 10), w.toSource(r(5, 6)))
    }

    @Test
    fun aReplacementLongerThanTheWordMapsCorrectly() {
        val w = RewrittenText.apply("I am at NIT today.", listOf(Pronunciation("NIT", "en eye tee")), "en")
        assertEquals("I am at en eye tee today.", w.text)
        val today = w.text.indexOf("today")
        assertEquals(r(12, 17), w.toSource(r(today, today + 5)))
    }

    @Test
    fun blankEntriesAreIgnored() {
        assertTrue(!RewrittenText.apply("x", listOf(Pronunciation(" ", "y")), null).changed)
    }
}
