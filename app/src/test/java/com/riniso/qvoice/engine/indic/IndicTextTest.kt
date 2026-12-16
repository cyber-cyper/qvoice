package com.riniso.qvoice.engine.indic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.util.Random

/**
 * The reference files come from the Tamil research (branch
 * research/tamil-32B3A4W, tools/indic): outputs of the publisher's own
 * numbers.py for 0..9,999 (as a SHA-256) and for 30,954 sampled larger values,
 * and the expected text for 71 sentences with numbers.
 */
class IndicTextTest {

    private val config = IndicTinyConfig.parse(File("../tools/packs/indic-tiny-ta/indic-tiny.json").readText())

    private fun resource(name: String): String =
        javaClass.getResourceAsStream("/indic/$name")!!.bufferedReader(Charsets.UTF_8).readText()

    private fun sha256(lines: Sequence<String>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        for (line in lines) digest.update((line + "\n").toByteArray(Charsets.UTF_8))
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
    }

    @Test
    fun tamilNumberWordsMatchThePublishersForZeroToNineThousandNineHundredNinetyNine() {
        assertEquals(resource("cardinal-32B2C3.sha256").trim(), sha256((0..9999).asSequence().map(TamilNumbers::cardinal)))
    }

    @Test
    fun tamilNumberWordsMatchThePublishersForSampledLargeValues() {
        val values = resource("cardinal-32B2C3B-values.txt").lines().filter { it.isNotBlank() }.map { it.trim().toInt() }
        assertEquals(30_954, values.size)
        assertEquals(resource("cardinal-32B2C3B.sha256").trim(), sha256(values.asSequence().map(TamilNumbers::cardinal)))
    }

    @Test
    fun sentencesWithNumbersReadAsTheResearchReferenceSays() {
        for (file in listOf("frontend-32B2C3-reference.tsv", "frontend-32B2C3B-reference.tsv")) {
            for (row in resource(file).lines().filter { it.isNotBlank() }) {
                val (input, expected) = row.split('\t')
                assertEquals("$file: $input", expected, IndicText.prepare(input, config, TamilNumbers))
            }
        }
    }

    @Test
    fun textTheModelCantSayIsSkippedNotRefused() {
        // English, emoji, a URL, a newline, symbols: what TalkBack or an app may send (review A-T1).
        assertEquals("வணக்கம் நண்பா!", IndicText.prepare("வணக்கம் Hello 😀\n நண்பா!  #@", config, TamilNumbers))
        // A web address leaves only its number; its ":" "." "?" don't become pauses.
        assertEquals("பார் ஒன்று", IndicText.prepare("பார் https://x.com/a?b=1", config, TamilNumbers))
    }

    @Test
    fun numbersTheGrammarDoesntTakeAreReadDigitByDigit() {
        assertEquals("ஒன்று புள்ளி இரண்டு. மூன்று", IndicText.prepare("1.2.3", config, TamilNumbers))
        // Longer than 999,999,999: a phone number, read digit by digit.
        assertEquals("ஒன்பது எட்டு ஏழு ஆறு ஐந்து நான்கு மூன்று இரண்டு ஒன்று பூஜ்ஜியம்", IndicText.prepare("9876543210", config, TamilNumbers))
    }

    @Test
    fun withoutNumberWordsDigitsAreDropped() {
        assertEquals("வணக்கம்", IndicText.prepare("வணக்கம் 42", config, null))
    }

    @Test
    fun anyTextGivesOnlyCharactersTheModelHasAndNeverThrows() {
        val random = Random(7)
        val pool = "அஆகஙசா்ி ௧௨0123456789₹%.,!?-–… abcXYZ😀\n\t‍\u0000/\\\"'"
        repeat(2000) {
            val text = String(CharArray(random.nextInt(300)) { pool[random.nextInt(pool.length)] })
            val prepared = IndicText.prepare(text, config, TamilNumbers)
            assertTrue(prepared.all { it in config.alphabet })
            assertFalse(prepared.contains("  "))
            for (piece in IndicText.pieces(prepared, 240)) assertTrue(piece.length <= 240)
        }
    }

    @Test
    fun piecesSplitAtSpacesWithinTheLimit() {
        val text = (1..80).joinToString(" ") { "தமிழ்" }
        val pieces = IndicText.pieces(text, 50)
        assertTrue(pieces.all { it.length <= 50 && it.isNotBlank() })
        assertEquals(text, pieces.joinToString(" "))
    }

    @Test
    fun theTamilPackConfigIsWhatTheResearchVerified() {
        assertEquals(66, config.symbols.length)
        assertEquals(2L, config.idOf(' '))
        assertEquals(67L, config.idOf('…'))
        assertEquals(7L, config.languageId)
        assertEquals(listOf(14L, 15L), config.speakers.map { it.modelSpeaker })
    }
}
