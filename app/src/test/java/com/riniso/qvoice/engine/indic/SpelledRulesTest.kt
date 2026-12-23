package com.riniso.qvoice.engine.indic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import org.json.JSONObject

/**
 * How [SpelledRules] plugs number words into [IndicText] (D-068), with a
 * small fixed Hindi speller so this runs anywhere. The real CLDR words are
 * checked in [IcuNumberWordsTest].
 */
class SpelledRulesTest {

    /** The script blocks of the Indian packs: a stand-in for each model's alphabet. */
    companion object {
        val blocks = mapOf(
            "hi" to ('\u0900'..'\u097F'), "mr" to ('\u0900'..'\u097F'),
            "bn" to ('\u0980'..'\u09FF'), "as" to ('\u0980'..'\u09FF'),
            "pa" to ('\u0A00'..'\u0A7F'), "gu" to ('\u0A80'..'\u0AFF'), "or" to ('\u0B00'..'\u0B7F'),
            "te" to ('\u0C00'..'\u0C7F'), "kn" to ('\u0C80'..'\u0CFF'), "ml" to ('\u0D00'..'\u0D7F'),
        )

        fun alphabet(language: String): Set<Char> = blocks.getValue(language).toSet() + " !\"'(),-.:;?।॥–‘’“”…".toSet()

        /** A pack config for [language]: Tamil's settings with that script as its characters. */
        fun config(language: String): IndicTinyConfig {
            val json = JSONObject(File("../tools/packs/indic-tiny-ta/indic-tiny.json").readText())
            json.put("symbols", alphabet(language).joinToString(""))
            return IndicTinyConfig.parse(json.toString())
        }
    }

    private val hindi = mapOf(
        0L to "शून्य", 1L to "एक", 2L to "दो", 3L to "तीन", 4L to "चार", 5L to "पाँच", 6L to "छह", 7L to "सात",
        8L to "आठ", 9L to "नौ", 10L to "दस", 14L to "चौदह", 25L to "पच्चीस", 30L to "तीस", 500L to "पाँच सौ",
        1947L to "एक हजार नौ सौ सैंतालीस", 2026L to "दो हजार छब्बीस",
    )

    private open class FakeSpeller(val words: Map<Long, String>, val decimals: Map<Double, String>) : NumberSpeller {
        override fun spell(language: String, value: Long) = words[value]
        override fun spell(language: String, value: Double) = decimals[value]
    }

    private val speller = FakeSpeller(hindi, mapOf(1.5 to "एक दशमलव पाँच"))
    private val config = config("hi")
    private val rules = IndicText.rulesFor("hi-IN", speller, config.alphabet)!!
    private fun hi(text: String) = IndicText.prepare(text, config, rules)

    @Test
    fun tamilKeepsItsOwnRulesAndOtherLanguagesGetSpelledOnes() {
        assertSame(TamilRules, IndicText.rulesFor("ta-IN", speller, config.alphabet))
        assertTrue(rules is SpelledRules)
        assertNull(IndicText.rulesFor(null, speller, config.alphabet))
        assertNull(IndicText.rulesFor("hi", null, config.alphabet))
    }

    @Test
    fun noRulesWhenThePhoneCantSpellTheLanguageInItsScript() {
        // ICU without the language falls back to English words or digits.
        val english = FakeSpeller(mapOf(25L to "twenty-five", 1947L to "one thousand nine hundred forty-seven"), emptyMap())
        assertNull(SpelledRules.create("hi", english, config.alphabet))
        val digits = FakeSpeller(mapOf(25L to "25", 1947L to "1,947"), emptyMap())
        assertNull(SpelledRules.create("hi", digits, config.alphabet))
        assertNull(SpelledRules.create("hi", FakeSpeller(emptyMap(), emptyMap()), config.alphabet))
        // Hindi words for a Bengali model: not its characters.
        assertNull(SpelledRules.create("bn", speller, config("bn").alphabet))
    }

    @Test
    fun numbersInAnyIndianDigitsBecomeWords() {
        assertEquals("मेरे पास पच्चीस किताबें हैं।", hi("मेरे पास 25 किताबें हैं।"))
        assertEquals("मेरे पास पच्चीस किताबें हैं।", hi("मेरे पास २५ किताबें हैं।"))
        assertEquals("सन एक हजार नौ सौ सैंतालीस", hi("सन 1947"))
    }

    @Test
    fun rupeesDecimalsAndPercentUseTheLanguagesWords() {
        assertEquals("पाँच सौ रुपये", hi("₹500"))
        assertEquals("पाँच सौ रुपये", hi("Rs. 500"))
        assertEquals("तीन दशमलव पाँच प्रतिशत", hi("3.5%"))
        assertEquals("दशमलव", SpelledRules.pointWord("hi", speller, config.alphabet))
    }

    @Test
    fun datesUseThePlatformsMonthNamesAndTimesReadAsNumbers() {
        val december = java.text.DateFormatSymbols.getInstance(java.util.Locale.forLanguageTag("hi")).months[11]
        assertEquals("चौदह $december दो हजार छब्बीस", hi("14/12/2026"))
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
    fun spelledWordsAreSmallNumbersCachedAndHyphensBecomeSpaces() {
        var calls = 0
        val counting = object : FakeSpeller(hindi + mapOf(21L to "इक्कीस-वाँ"), emptyMap()) {
            override fun spell(language: String, value: Long): String? { calls++; return super.spell(language, value) }
        }
        val r = SpelledRules.create("hi", counting, config.alphabet)!!
        val before = calls
        repeat(3) { r.cardinal(7) }
        assertEquals(before + 1, calls)
        assertEquals("इक्कीस वाँ", r.cardinal(21))
    }

    @Test
    fun everyIndianWordIsInItsOwnScript() {
        for (language in IndianWords.languages) {
            val w = IndianWords.forLanguage(language)!!
            for (word in listOf(w.rupees, w.paise, w.percent)) {
                assertTrue("$language: $word", SpelledRules.speakable(word, alphabet(language)))
                assertTrue("$language: $word", word.all { it in blocks.getValue(language) })
            }
        }
    }
}
