package com.riniso.qvoice.engine.piper

import java.text.Normalizer
import java.util.Locale
import java.util.regex.Pattern

/**
 * Spelling to sounds for languages written as they are spoken and unknown to
 * eSpeak NG (D-079): a table of letters and letter groups, longest first, and
 * a few rules that look at the neighbours ("n" before "k" is "ŋ").
 *
 * The same steps as `phonemize_rules.py` in OHF-Voice/piper1-gpl
 * (GPL-3.0-or-later), which wrote the sounds these voices learned from, so
 * they must not drift apart: PiperRulesTest compares the two on whole texts.
 * Left out are the parts its tables for Xhosa, Sesotho and Setswana don't
 * use: written tones and word lists.
 */
class PiperRules(graphemes: Map<String, String>, rules: List<Rule>) {

    /** [ipa] for [grapheme] where the word before it ends like [left] and the word after it starts like [right] (regular expressions; null: anything). */
    data class Rule(val grapheme: String, val left: String?, val right: String?, val ipa: String)

    private class Compiled(val ipa: String, val left: Pattern?, val right: Pattern?)

    private val table = graphemes.entries.associate { (letters, ipa) -> nfd(letters.lowercase(Locale.ROOT)) to sounds(ipa) }
    private val contextual: Map<String, List<Compiled>> = rules.groupBy({ nfd(it.grapheme.lowercase(Locale.ROOT)) }) { r ->
        Compiled(sounds(r.ipa), r.left?.let { Pattern.compile("(?:${nfd(it)})\\z") }, r.right?.let { Pattern.compile(nfd(it)) })
    }
    private val longest = (table.keys + contextual.keys).maxOf { it.length }

    /** The sounds of [text], word by word, with the marks a word carries after it. */
    fun phonemize(text: String): String {
        val out = ArrayList<String>()
        for (token in text.split(whitespace)) {
            val marks = token.filter { it in MARKS }
            val ipa = parts.split(nfd(token)).joinToString("") { word(it) }
            when {
                ipa.isNotEmpty() -> out += ipa + marks
                marks.isNotEmpty() && out.isNotEmpty() -> out[out.lastIndex] = out.last() + marks
            }
        }
        return out.joinToString(" ")
    }

    private fun word(raw: String): String {
        val word = nfd(raw.filter { it.isLetter() || isMark(it) || it in APOSTROPHES }.map { if (it in APOSTROPHES) '\'' else it }.joinToString("").lowercase(Locale.ROOT))
        val out = StringBuilder()
        var i = 0
        while (i < word.length) {
            var n = minOf(longest, word.length - i)
            var ipa: String? = null
            while (n > 0) {
                ipa = ipaOf(word, i, n)
                if (ipa != null) break
                n--
            }
            // Accents the language doesn't write and stray apostrophes are silent.
            if (ipa != null) out.append(ipa)
            i += maxOf(n, 1)
        }
        return out.toString()
    }

    private fun ipaOf(word: String, start: Int, length: Int): String? {
        val end = start + length
        val grapheme = word.substring(start, end)
        for (r in contextual[grapheme].orEmpty()) {
            if (r.left != null && !r.left.matcher(word.substring(0, start)).find()) continue
            if (r.right != null && !r.right.matcher(word.substring(end)).lookingAt()) continue
            return r.ipa
        }
        return table[grapheme]
    }

    companion object {
        const val MARKS = ".,!?:;"
        private const val APOSTROPHES = "'’ʼ‘"
        private val whitespace = Regex("\\s+")
        private val parts = Regex("[-‐‑–—]+")

        private fun nfd(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD)

        /** Tie bars aren't in Piper's alphabet: "t͡s" is two sounds, as eSpeak NG writes it. */
        private fun sounds(ipa: String): String = nfd(ipa).filterNot { it == '\u0361' || it == '\u035C' || it == ' ' }

        private fun isMark(c: Char): Boolean = Character.getType(c) == Character.NON_SPACING_MARK.toInt()
    }
}
