package com.riniso.qvoice.engine.indic

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Sentences through [IndicText] with [SpelledRules] (D-068), on the real
 * packs' characters (tools/packs/indic-tiny-*), and a check that every word
 * QVoice adds is in its language's model.
 */
class SpelledRulesTest {

    companion object {
        val packLanguages = listOf("hi", "mr", "bn", "as", "pa", "gu", "or", "te", "kn", "ml")

        fun config(language: String): IndicTinyConfig =
            IndicTinyConfig.parse(File("../tools/packs/indic-tiny-$language/indic-tiny.json").readText())
    }

    private val hindi = config("hi")
    private val rules = IndicText.rulesFor("hi-IN", hindi.alphabet)!!
    private fun hi(text: String) = IndicText.prepare(text, hindi, rules)

    @Test
    fun tamilKeepsItsOwnRulesAndOtherLanguagesGetTheirs() {
        assertSame(TamilRules, IndicText.rulesFor("ta-IN", hindi.alphabet))
        assertTrue(rules is SpelledRules)
        assertNull(IndicText.rulesFor(null, hindi.alphabet))
        assertNull(IndicText.rulesFor("en-IN", hindi.alphabet))
    }

    @Test
    fun numbersInAnyIndianDigitsBecomeWords() {
        assertEquals("मेरे पास पच्चीस किताबें हैं।", hi("मेरे पास 25 किताबें हैं।"))
        assertEquals("मेरे पास पच्चीस किताबें हैं।", hi("मेरे पास २५ किताबें हैं।"))
        assertEquals("सन उन्नीस सौ सैंतालीस", hi("सन 1947"))
        // With a comma it's a quantity: no "nineteen hundred".
        assertEquals(hi(IndicNumbers.cardinal(1947, "hi") + " लोग"), hi("1,947 लोग"))
    }

    @Test
    fun rupeesDecimalsAndPercentUseTheLanguagesWords() {
        assertEquals("पाँच सौ रुपये", hi("₹500"))
        assertEquals("पाँच सौ रुपये", hi("Rs. 500"))
        assertEquals("तीन दशमलव पाँच प्रतिशत", hi("3.5%"))
        // Kannada puts its percent word first, as the publisher reads it.
        val kn = config("kn")
        assertEquals("ಶೇಕಡ ಇಪ್ಪತ್ತೈದು", IndicText.prepare("25%", kn, IndicText.rulesFor("kn", kn.alphabet)))
    }

    @Test
    fun datesUseThePlatformsMonthNamesAndTimesReadAsNumbers() {
        val december = java.text.DateFormatSymbols.getInstance(java.util.Locale.forLanguageTag("hi")).months[11]
        assertEquals(hi("चौदह $december " + IndicNumbers.cardinal(2026, "hi")), hi("14/12/2026"))
        assertEquals(12, rules.months.size)
        // No clock words for Hindi yet: two numbers, not silence.
        assertEquals("दस तीस", hi("10:30"))
        assertEquals("दस", hi("10:00"))
        assertEquals("दस तीस बजे", hi("10:30 बजे"))
    }

    @Test
    fun englishIsSkippedAndJoinersOrUnknownMarksDontSplitWords() {
        assertEquals("मैंने से पैसे भेजे", hi("मैंने SBI से पैसे भेजे"))
        // A zero-width joiner the model hasn't got: dropped, the word stays whole.
        val small = IndicTinyConfig.parse(JSONObject(File("../tools/packs/indic-tiny-ta/indic-tiny.json").readText())
            .put("symbols", "कषर् ").toString())
        assertEquals("क्षर", IndicText.prepare("क्\u200Dषर", small, null))
    }

    @Test
    fun everyWordQVoiceAddsIsInItsLanguagesModel() {
        for (language in packLanguages) {
            val alphabet = config(language).alphabet
            val r = IndicText.rulesFor(language, alphabet)!!
            val w = IndianWords.forLanguage(language)!!
            for (word in listOf(w.point, w.rupees, w.paise, w.percent)) {
                assertTrue("$language: $word", SpelledRules.speakable(word, alphabet))
            }
            for (n in listOf(0, 7, 25, 99, 100, 1947, 2026, 100_000, 99_999_999)) {
                val words = r.cardinal(n)
                assertTrue("$language $n = $words", words.all { it == ' ' || it in alphabet })
            }
            assertTrue("$language months", r.months.isEmpty() || r.months.size == 12)
        }
    }
}
