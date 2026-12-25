package com.riniso.qvoice.engine.everyvoice

import com.riniso.qvoice.service.SampleTexts
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The real packs' everyvoice.json (tools/packs/, the same bytes as in release voices-5) against the app's text code. */
class EveryVoicePacksTest {

    private val packs = File("../tools/packs").listFiles { f -> f.name.startsWith("everyvoice-") }!!.sortedBy { it.name }
        .associate { it.name.removePrefix("everyvoice-") to EveryVoiceConfig.parse(File(it, "everyvoice.json").readText()) }
    private val urdu = File("src/main/assets/${UrduScript.ASSET}").bufferedReader().use(::UrduScript)

    private fun text(code: String) = LocalText(packs.getValue(code), urdu = urdu.takeIf { code == "ur" })

    /** Letters of [said] the voice has no symbol for: they would be silent. */
    private fun silent(code: String, said: String): String {
        val config = packs.getValue(code)
        val out = StringBuilder()
        var i = 0
        while (i < said.length) i += maxOf(1, config.symbolAt(said, i).also { if (it == 0) out.append(said[i]) })
        return out.toString()
    }

    @Test
    fun everyLanguageHasItsPackWordsAndNumbers() {
        assertEquals(20, packs.size)
        for ((code, config) in packs) {
            assertEquals(code, config.language)
            assertTrue(code, code in LocalNumbers.languages && code in LocalWords.languages)
        }
    }

    /** Without a pause mark a voice runs sentences together (the first packs did). */
    @Test
    fun everyVoiceHasAPauseForEverySentenceEnd() {
        for (code in packs.keys) for (mark in listOf(".", "?", "!", "،", "؟", "۔", "।", ",")) {
            val said = text(code).prepare("${SampleTexts.forLanguage(code).trimEnd('.', '!', '?', '।', '۔')}$mark")
            assertTrue("$code $mark: $said", said.isNotEmpty() && !said.last().isLetterOrDigit() && silent(code, said.takeLast(1)).isEmpty())
        }
    }

    @Test
    fun numbersMoneyAndSamplesNeedNoLetterTheVoiceLacks() {
        val numbers = (0..100) + listOf(101, 110, 199, 200, 345, 678, 912, 1000, 1001, 1998, 2026, 7000, 12_345, 46_500, 100_000, 603_550, 1_000_000, 7_654_321, 912_345_678)
        for (code in packs.keys) {
            val t = text(code)
            for (n in numbers) {
                val word = LocalNumbers.cardinal(n, code)!!
                val said = t.prepare("$n")
                assertTrue("$code $n: $said", said.isNotBlank() && silent(code, said).isEmpty())
                // The number words themselves, before anything is replaced by its neighbour.
                if (code !in listOf("ur", "ne", "hne")) assertEquals("$code $n $word", "", silent(code, word.replace("'", "")))
            }
            for (s in listOf("$5", "€2", "£3", "₹100", "₦500", "₵7", "¥9", "15%", "3.5", "10:30", "2026-12-25")) {
                val said = t.prepare(s)
                assertTrue("$code $s: $said", said.isNotBlank() && silent(code, said).isEmpty())
            }
            assertEquals(code, "", silent(code, t.prepare(SampleTexts.forLanguage(code))))
        }
    }

    @Test
    fun urduAsTheVoiceGetsIt() {
        val t = text("ur")
        assertEquals("इस किताब की क़ीमत पाँच सौ रुपये है।", t.prepare("اس کتاب کی قیمت 500 روپے ہے۔"))
        assertEquals("मैं कल सुबह नौ तीस बजे आऊँ गा", t.prepare("میں کل صبح 9:30 بجے آؤں گا"))
    }

    /** Rare syllables are written with known ones, never cut. */
    @Test
    fun rareSyllables() {
        val t = text("ur")
        for (w in listOf("टॉप", "पंजाब", "लैंड", "ऑफ़िस", "समझौता", "घूमने", "पढ़ो", "क्रिकेट", "डॉक्टर", "थ्री")) {
            val said = t.prepare(w)
            assertEquals("$w $said", "", silent("ur", said))
            assertTrue("$w $said", said.length >= w.length - 1)
        }
    }
}
