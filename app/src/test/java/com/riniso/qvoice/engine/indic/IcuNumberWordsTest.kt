package com.riniso.qvoice.engine.indic

import com.ibm.icu.text.MessageFormat
import com.ibm.icu.util.ULocale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The real Unicode CLDR spell-out rules (ICU4J, the library Android's ICU
 * is built from) for every Indian pack language (D-068): each must give
 * words in its own script, and agree with the examples the model
 * publisher's cards give. Android ships an older ICU on older phones, so
 * this shows what newer phones say; SpelledRules checks again on the phone.
 */
class IcuNumberWordsTest {

    /** [AndroidIcuSpeller], with ICU4J's classes in place of android.icu's. */
    private object Icu4jSpeller : NumberSpeller {
        private fun run(language: String, value: Number): String? = runCatching {
            MessageFormat("{0,spellout}", ULocale(language)).format(arrayOf<Any>(value))
        }.getOrNull()
        override fun spell(language: String, value: Long) = run(language, value)
        override fun spell(language: String, value: Double) = run(language, value)
    }

    private fun rules(language: String) =
        SpelledRules.create(language, Icu4jSpeller, SpelledRulesTest.alphabet(language))

    @Test
    fun everyIndianPackLanguageHasNumberWordsInItsScript() {
        for (language in SpelledRulesTest.blocks.keys) {
            val found = rules(language)
            assertNotNull("$language: no CLDR spell-out rules in its script", found)
            val r = found!!
            for (n in listOf(0, 7, 25, 100, 1947, 2026, 100000, 9999999)) {
                val words = r.cardinal(n)
                // Printed for the test report: what a phone with this ICU says.
                println("$language $n = $words")
                assertTrue("$language $n = $words", SpelledRules.speakable(words, SpelledRulesTest.alphabet(language)))
            }
            println("$language point = ${r.point}, months = ${r.months}")
        }
    }

    @Test
    fun theyAgreeWithThePublishersExamples() {
        // From the Indic Tiny model cards (sulabhkatiyar/indic-tiny-tts-*).
        assertEquals("পঁচিশ", rules("as")!!.cardinal(25))
        assertEquals("ಇಪ್ಪತ್ತೈದು", rules("kn")!!.cardinal(25))
        assertEquals("ఇరవై ఐదు", rules("te")!!.cardinal(25))
    }
}
