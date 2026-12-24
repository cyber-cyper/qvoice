package com.riniso.qvoice.engine.indic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Text for the Indian English voice (D-072), against its publisher's own output where the two agree on the reading. */
class EnglishTextTest {
    private val alphabet = IndicTinyConfig.parse(File("../tools/packs/indic-tiny-en/indic-tiny.json").readText()).alphabet
    private fun say(s: String) = EnglishText.prepare(s, alphabet)

    @Test
    fun readsTheSameAsThePublishersCode() {
        for (row in javaClass.getResourceAsStream("/indic/english-reference.tsv")!!.bufferedReader(Charsets.UTF_8).readLines().filter { it.isNotBlank() }) {
            val (input, expected) = row.split('\t')
            assertEquals(input, expected, say(input))
        }
    }

    @Test
    fun readsTheIndianWayWhereThePublisherDoesNot() {
        val expected = mapOf(
            "123456 people" to "one lakh twenty three thousand four hundred fifty six people",
            "123,456 people" to "one hundred twenty three thousand four hundred fifty six people",
            "12,34,56,789" to "twelve crore thirty four lakh fifty six thousand seven hundred eighty nine",
            "Call 044-2345678." to "Call zero four four two three four five six seven eight.",
            "+91 98765 43210" to "plus nine one nine eight seven six five four three two one zero",
            "-5 °C today" to "minus five degrees Celsius today",
            "10-15 people, 24/7" to "ten to fifteen people, twenty four seven",
            "in 2020-21" to "in twenty twenty twenty one",
            "version 1.2.3" to "version one point two point three",
            "₹5 crore" to "five crore rupees",
            "World War II" to "World War two",
            "1 1/2 cups" to "one and a half cups",
            "UPSC exam" to "you P S C exam",
            "7:00" to "seven o'clock",
            "QVoice and QTune" to "cue Voice and cue Tune",
            "4G phone" to "four G phone",
        )
        for ((input, words) in expected) assertEquals(input, words, say(input))
    }

    @Test
    fun wordsAndPunctuationPassUnchanged() {
        val text = "Don't worry, Ravi's train is late: we'll \"wait\"."
        assertEquals(text, say(text))
        assertEquals("I am here. Really?", say("I am here… Really?"))
        assertEquals("Muller and the café", say("Müller & the café 😀"))
        assertEquals("STOP the BUS".lowercase().replace("stop", "Stop").replace("bus", "Bus"), say("STOP the BUS"))
    }

    @Test
    fun neverThrowsAndNeverLeavesDigits() {
        for (s in listOf("", "   ", "😀", "...", "99:99", "32/13/2026", "₹", "Rs.", "$", "1/0", "12345678901234567890", "0", "00", "1,,2", "-", "%", "नमस्ते", "\n\n", "1.", ".5", "3.0.", "5-", "1e9", "°C", "@", "a@b.co")) {
            val out = say(s)
            assertTrue("$s → $out", out.none { it.isDigit() } && out.all { it in alphabet })
        }
        assertEquals("", say("😀 नमस्ते"))
    }
}
