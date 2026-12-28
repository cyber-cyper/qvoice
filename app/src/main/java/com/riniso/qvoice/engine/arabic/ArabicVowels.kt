package com.riniso.qvoice.engine.arabic

import java.text.Normalizer

/**
 * Adds the short vowels Arabic is written without, which eSpeak NG needs to
 * know a word's sounds (D-080). [model] chooses them; this decides what it is
 * asked and what is kept:
 * - marks somebody wrote stay, the model fills in the rest;
 * - the doubling mark (shadda) goes before the vowel: eSpeak NG drops a vowel
 *   written before it, which is how Unicode's normal form writes it;
 * - before a pause the last word loses its ending, as Arabic is read aloud:
 *   "al-madrasa", not "al-madrasati". "-an" stays ("shukran");
 * - [WORDS] are everyday words the model gets wrong when they stand alone.
 *
 * The reference is tools/piper/arabic_vowels.py; ArabicVowelsTest compares
 * the two.
 */
class ArabicVowels(private val model: Model) {

    /** libtashkeel: one answer (an index into [ANSWERS]) for each letter, from the letters and the marks already written. */
    fun interface Model {
        fun answers(letters: LongArray, marks: LongArray): IntArray
    }

    /** One character with its marks; [ours] when the model chose the marks, so they may change before a pause. */
    private class Letter(val char: Char, val id: Int, var marks: String, var ours: Boolean = false)

    fun add(text: String): String {
        if (text.none(::isArabic)) return text
        val letters = read(plain(text))
        val known = letters.filter { it.id >= 0 }
        val answers = model.answers(
            LongArray(known.size) { known[it].id.toLong() },
            LongArray(known.size) { MARK_SETS.indexOf(known[it].marks).coerceAtLeast(1).toLong() },
        )
        check(answers.size == known.size) { "${answers.size} answers for ${known.size} letters" }
        val written = letters.map { it.marks }
        known.forEachIndexed { i, letter -> decide(letter, ANSWERS.getOrElse(answers[i]) { "" }) }
        return compose(letters, written)
    }

    private fun decide(letter: Letter, answer: String) {
        if (!isArabic(letter.char)) return
        if (letter.marks == "$SHADDA") {
            letter.marks += answer.filter { it != SHADDA && it != SUKUN }
            letter.ours = true
        } else if (letter.marks.isEmpty()) {
            letter.marks = answer
            letter.ours = true
        }
    }

    private fun compose(letters: List<Letter>, written: List<String>): String {
        val out = StringBuilder()
        var i = 0
        while (i < letters.size) {
            if (!isArabic(letters[i].char)) {
                out.append(letters[i].char).append(letters[i].marks)
                i++
                continue
            }
            val start = i
            while (i < letters.size && isArabic(letters[i].char)) i++
            val word = letters.subList(start, i)
            val fixed = WORDS[String(CharArray(word.size) { word[it].char })]
            if (fixed != null && written.subList(start, i).all { it.isEmpty() }) {
                out.append(fixed)
                continue
            }
            // Quotes and brackets may stand between the word and the pause.
            var next = i
            while (next < letters.size && letters[next].char in CLOSERS) next++
            val pause = next == letters.size || letters[next].char in PAUSES
            word.forEachIndexed { at, letter ->
                // One letter alone: its vowel is all there is.
                if (pause && at == word.lastIndex && at > 0 && letter.ours) {
                    // madrasatun: madrasah
                    if (letter.char == TA_MARBUTA) out.append(HA)
                    else out.append(letter.char).append(letter.marks.filter { it !in ENDINGS })
                } else {
                    out.append(letter.char).append(letter.marks)
                }
            }
        }
        return out.toString()
    }

    private fun read(text: String): List<Letter> {
        val out = ArrayList<Letter>(text.length)
        val marks = StringBuilder()
        fun close() {
            if (out.isNotEmpty()) out.last().marks = (if (SHADDA in marks) "$SHADDA" else "") + (marks.firstOrNull { it != SHADDA } ?: "")
            marks.setLength(0)
        }
        for (c in text) {
            if (c in MARKS) {
                marks.append(c)
                continue
            }
            close()
            out += Letter(c, if (c in '0'..'9' || c in '٠'..'٩') DIGIT else LETTERS.indexOf(c), "")
        }
        close()
        return out
    }

    companion object {
        private const val SHADDA = '\u0651'
        private const val SUKUN = '\u0652'
        private const val TA_MARBUTA = '\u0629'
        private const val HA = '\u0647'
        private const val MARKS = "\u064b\u064c\u064d\u064e\u064f\u0650\u0651\u0652"

        /** What falls away before a pause; tanwin fath, the first of [MARKS], doesn't. */
        private const val ENDINGS = "\u064c\u064d\u064e\u064f\u0650"
        private const val CLOSERS = " \"\u00bb\u201d\u2019)]'"
        private const val PAUSES = ".!?\u060c\u061b\u061f\u2026:;,\n"
        private const val DIGIT = 2

        /** The model's letters by number; 0 pads, and digits count as "#". */
        private const val LETTERS = "\u0000 #!\"()-./:[]\u00ab\u00bb\u060c\u061b\u061f\u0621\u0622\u0623\u0624\u0625\u0626\u0627\u0628\u0629\u062a\u062b" +
            "\u062c\u062d\u062e\u062f\u0630\u0631\u0632\u0633\u0634\u0635\u0636\u0637\u0638\u0639\u063a\u0641\u0642\u0643\u0644\u0645\u0646\u0647\u0648\u0649\u064a"

        /** The marks a letter can have, by the model's number for them; its answers use the same ones but the last. */
        private val MARK_SETS = listOf(
            "\u0000", "", "\u064b", "\u064c", "\u064d", "\u064e", "\u064f", "\u0650",
            "\u0651\u064b", "\u0651\u064c", "\u0651\u064d", "\u0651\u064e", "\u0651\u064f", "\u0651\u0650", "\u0652", "\u0651",
        )
        private val ANSWERS = listOf("") + MARK_SETS.subList(1, 15)

        /** The number of answers the model chooses from. */
        val ANSWER_COUNT = ANSWERS.size

        /** Thank you, hello, how many, Dubai. Only words with a single reading belong here. */
        private val WORDS = mapOf(
            "\u0634\u0643\u0631\u0627" to "\u0634\u064f\u0643\u0652\u0631\u064b\u0627",
            "\u0645\u0631\u062d\u0628\u0627" to "\u0645\u064e\u0631\u0652\u062d\u064e\u0628\u064b\u0627",
            "\u0643\u0645" to "\u0643\u064e\u0645\u0652",
            "\u062f\u0628\u064a" to "\u062f\u064f\u0628\u064e\u064a\u0651",
        )

        private val JOINED = Regex("[\ufb50-\ufdff\ufe70-\ufefc]")
        private val HAMZA_APART = Regex("[\u0627\u0648\u064a][\u0653-\u0655]")
        private val TANWIN_ON_ALIF = Regex("([\u0627\u0649])\u064b")

        private fun isArabic(c: Char) = c in '\u0621'..'\u064a' || c in '\u066e'..'\u06d3'

        /** One way of writing each letter: no ligatures, no stretching line, "kitaaban" with its mark on the b. */
        private fun plain(text: String): String {
            var s = JOINED.replace(text) { Normalizer.normalize(it.value, Normalizer.Form.NFKC) }
            s = HAMZA_APART.replace(s) { Normalizer.normalize(it.value, Normalizer.Form.NFC) }
            s = s.replace('\u0671', '\u0627').replace("\u0640", "")
            return TANWIN_ON_ALIF.replace(s, "\u064b$1")
        }
    }
}
