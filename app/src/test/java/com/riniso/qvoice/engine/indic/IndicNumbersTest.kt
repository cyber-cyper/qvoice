package com.riniso.qvoice.engine.indic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * [IndicNumbers] against the Indic Tiny publisher's own number reader
 * (numbers-reference.tsv, from tools/packs/make_indic_numbers.py): every
 * cardinal 0..99,999 and every four-digit token 1000..9999 must hash the
 * same, and 300 larger values per language must match word for word.
 */
class IndicNumbersTest {

    private val reference: List<List<String>> =
        javaClass.getResourceAsStream("/indic/numbers-reference.tsv")!!.bufferedReader(Charsets.UTF_8)
            .readLines().filter { it.isNotEmpty() && !it.startsWith("#") }.map { it.split('\t') }

    private fun sha256(lines: Sequence<String>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        for (line in lines) digest.update((line + "\n").toByteArray(Charsets.UTF_8))
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
    }

    private val languages = listOf("hi", "mr", "bn", "as", "pa", "gu", "or", "te", "kn", "ml")

    @Test
    fun everyCardinalUpToNinetyNineThousandMatchesThePublisher() {
        for (lang in languages) {
            val expected = reference.single { it[0] == "cardinal-sha" && it[1] == lang }[2]
            val actual = sha256((0L until 100_000L).asSequence().map { "$it\t${IndicNumbers.cardinal(it, lang)}" })
            assertEquals("$lang cardinals 0..99999", expected, actual)
        }
    }

    @Test
    fun fourDigitNumbersReadAsThePublisherReadsThem() {
        for (lang in languages) {
            val expected = reference.single { it[0] == "token4-sha" && it[1] == lang }[2]
            val actual = sha256((1000L until 10_000L).asSequence().map { "$it\t${IndicNumbers.integer(it, 4, lang)}" })
            assertEquals("$lang four-digit tokens", expected, actual)
        }
    }

    @Test
    fun largerSampledValuesMatchWordForWord() {
        val rows = reference.filter { it[0] == "cardinal" }
        assertEquals(languages.size * 300, rows.size)
        for ((_, lang, n, words) in rows) assertEquals("$lang $n", words, IndicNumbers.cardinal(n.toLong(), lang))
    }

    @Test
    fun theCardsExamplesAndYearStyle() {
        // From the publisher's model cards.
        assertEquals("পঁচিশ", IndicNumbers.cardinal(25, "as"))
        assertEquals("দুই হাজাৰ চৌবিশ", IndicNumbers.cardinal(2024, "as"))
        assertEquals("ಎರಡು ಸಾವಿರದ ಇಪ್ಪತ್ನಾಲ್ಕು", IndicNumbers.cardinal(2024, "kn"))
        assertEquals("ఇరవై ఐదు", IndicNumbers.cardinal(25, "te"))
        assertEquals("उन्नीस सौ सैंतालीस", IndicNumbers.integer(1947, 4, "hi"))
        assertEquals("एक हज़ार नौ सौ सैंतालीस", IndicNumbers.integer(1947, 5, "hi"))
        assertTrue(IndicNumbers.supports("ml") && !IndicNumbers.supports("ta") && !IndicNumbers.supports("en"))
    }
}
