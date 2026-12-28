package com.riniso.qvoice.engine.piper

import com.riniso.qvoice.engine.everyvoice.LocalNumbers
import com.riniso.qvoice.engine.everyvoice.LocalText
import com.riniso.qvoice.service.SampleTexts
import java.io.File
import java.text.Normalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The real packs' piper-rules.json (tools/packs/, the same bytes as in the release) against the app's code (D-079). */
class PiperRulesTest {

    private val packs = listOf("xh", "st", "tn").associateWith { PiperRulesConfig.parse(json(it)) }

    private fun json(code: String) = File("../tools/packs/piper-${code}_ZA-google/piper-rules.json").readText()

    private fun say(code: String, text: String) = LocalText(packs.getValue(code)).prepare(text)

    /** The voices learned from what Piper's own code writes; one different sound is one wrong sound. */
    @Test
    fun soundsAreTheOnesPiperTrainedWith() {
        val rows = javaClass.getResourceAsStream("/piper/rules.tsv")!!.bufferedReader().readLines().filter { !it.startsWith("#") }
        assertEquals(17, rows.size)
        for (row in rows) {
            val (code, text, expected) = row.split('\t')
            val config = packs.getValue(code)
            assertEquals(Normalizer.normalize(expected, Normalizer.Form.NFD), config.rules.phonemize(text))
            // The app's own text step before it changes none of these sounds.
            val prepared = say(code, text)
            assertEquals("$code: $prepared", letters(expected), letters(config.rules.phonemize(prepared)))
        }
    }

    private fun letters(ipa: String) = ipa.filter { it !in PiperRules.MARKS }

    @Test
    fun theModelGetsABlankAfterEverySound() {
        val c = packs.getValue("st")
        // ^ _ b _ a _ $ with Piper's numbers
        assertEquals(listOf<Long>(1, 0, 15, 0, 14, 0, 2), c.ids("ba").toList())
        assertEquals(0, c.ids("  ").size)
        assertEquals(0, c.ids("漢字").size)
    }

    @Test
    fun numbersMoneyAndSamplesAreSaidWhole() {
        val numbers = (0..100) + listOf(101, 110, 199, 200, 345, 912, 1000, 1001, 1998, 2026, 7000, 12_345, 46_500, 100_000, 603_550, 1_000_000, 7_654_321, 912_345_678)
        for ((code, config) in packs) {
            assertEquals(code, config.language)
            for (n in numbers) {
                val word = LocalNumbers.cardinal(n, code)!!
                assertTrue("$code $n: $word", word.isNotBlank() && word.all { it.isLetter() || it in " ," } && "  " !in word)
                assertEquals("$code $n", word, say(code, "$n"))
            }
            for (s in listOf("$5", "€2", "R50", "₹100", "15%", "3.5", "10:30", "2026-12-25", "SABC")) {
                val said = say(code, s)
                assertTrue("$code $s: $said", said.isNotBlank() && said.none { it.isDigit() })
            }
            val sample = SampleTexts.forLanguage(code)
            assertEquals("$code has its own sample", letters(config.rules.phonemize(sample)), letters(config.rules.phonemize(say(code, sample))))
        }
    }

    @Test
    fun largerNumbers() {
        assertEquals("ishumi elinanye", say("xh", "11"))
        assertEquals("amashumi amabini ananye", say("xh", "21"))
        assertEquals("ikhulu namashumi amathathu anesixhenxe", say("xh", "137"))
        assertEquals("iwaka, namakhulu alithoba namashumi alithoba anesithandathu", say("xh", "1996"))
        assertEquals("amawaka amabini, neshumi", say("xh", "2010"))
        assertEquals("amawaka alishumi", say("xh", "10,000"))
        assertEquals("amawaka angamashumi amabini anantlanu", say("xh", "25,000"))
        assertEquals("lekgolo le mashome mararo a supileng", say("st", "137"))
        assertEquals("dikete tse pedi le leshome", say("st", "2010"))
        assertEquals("sekete, makgolo a robongwe le masome a robongwe thataro", say("tn", "1996"))
        assertEquals("dikete tse some", say("tn", "10,000"))
    }

    /** South Africa writes R1 500,50. */
    @Test
    fun rands() {
        assertEquals("iirandi amashumi amahlanu", say("xh", "R50"))
        assertEquals("diranta sekete, makgolo a mahlano", say("st", "R1 500"))
        assertEquals("diranta some pedi, tlhano nne", say("tn", "R12,54"))
        assertEquals("diranta some pedi, tlhano nne", say("tn", "R 12.54"))
        assertEquals("not money", "tirisô", say("tn", "tiRisô"))
    }

    @Test
    fun spellingsPeopleUse() {
        val xh = packs.getValue("xh").rules
        assertEquals(xh.phonemize("ng'ombe"), xh.phonemize("NG’OMBE"))
        assertEquals("accents it doesn't write are silent", xh.phonemize("cafe"), xh.phonemize("café"))
        val tn = packs.getValue("tn").rules
        assertEquals("one letter or letter and mark", tn.phonemize("tšhaba"), tn.phonemize("ts\u030Chaba"))
    }

    @Test
    fun aDamagedFileIsRefused() {
        for ((what, broken) in listOf(
            "schema" to json("st").replace("\"schema\": 1", "\"schema\": 2"),
            "no start symbol" to json("st").replace("\"^\": 1,", ""),
            "gain" to json("st").replace("\"gain\": 1.02", "\"gain\": 1000"),
            "noise" to json("st").replace("\"noise_scale\": 0.5", "\"noise_scale\": 50"),
        )) try {
            PiperRulesConfig.parse(broken)
            fail(what)
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.startsWith("bad") || e.message!!.startsWith("unsupported"))
        }
    }
}
