package com.riniso.qvoice.engine.arabic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app's code against tools/piper/arabic_vowels.py, with the model's real answers written down there (D-080). */
class ArabicVowelsTest {

    @Test
    fun asksAndWritesWhatTheReferenceDoes() {
        val rows = javaClass.getResourceAsStream("/piper/arabic.tsv")!!.bufferedReader().readLines().filter { !it.startsWith("#") }
        assertEquals(13, rows.size)
        for (row in rows) {
            val (text, letters, marks, answers, spoken) = row.split('\t')
            fun numbers(s: String) = s.split(' ').filter { it.isNotEmpty() }.map { it.toInt() }
            val vowels = ArabicVowels { l, m ->
                assertEquals(numbers(letters), l.map { it.toInt() })
                assertEquals(numbers(marks), m.map { it.toInt() })
                numbers(answers).toIntArray()
            }
            assertEquals(unescape(spoken), vowels.add(unescape(text)))
        }
    }

    /** Python's unicode_escape. */
    private fun unescape(s: String) = Regex("""\\u([0-9a-f]{4})|\\x([0-9a-f]{2})|\\n""").replace(s) {
        val hex = it.groupValues[1] + it.groupValues[2]
        if (hex.isEmpty()) "\n" else hex.toInt(16).toChar().toString()
    }

    /** Every letter gets an "a". */
    private val always = ArabicVowels { l, _ -> IntArray(l.size) { 5 } }

    @Test
    fun writtenMarksStayAndShaddaGoesFirst() {
        // muhammadun in Unicode's order (vowel, then shadda), fully marked: only the order changes.
        assertEquals("\u0645\u064f\u062d\u064e\u0645\u0651\u064e\u062f\u064c", always.add("\u0645\u064f\u062d\u064e\u0645\u064e\u0651\u062f\u064c"))
        // A shadda alone gets the model's vowel.
        assertEquals("\u0645\u0651\u064e\u0628\u064e \u0628\u064e\u0628\u064e", always.add("\u0645\u0651\u0628 \u0628\u0628"))
    }

    @Test
    fun otherTextIsLeftAlone() {
        val never = ArabicVowels { _, _ -> throw AssertionError("asked for nothing") }
        for (s in listOf("", "Hello, 25!", "123", "नमस्ते")) assertEquals(s, never.add(s))
        val mixed = always.add("WhatsApp \u0628\u0628 25")
        assertTrue(mixed, mixed.startsWith("WhatsApp ") && mixed.endsWith(" 25"))
        // An answer the model can't give must not end the speech.
        assertEquals("\u0628\u0628", ArabicVowels { l, _ -> IntArray(l.size) { 99 } }.add("\u0628\u0628"))
    }
}
