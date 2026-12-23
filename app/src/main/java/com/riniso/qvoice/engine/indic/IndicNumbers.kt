package com.riniso.qvoice.engine.indic

/**
 * Number words for the Indian languages of the Indic Tiny packs other than
 * Tamil (D-068): a port of the publisher's textnorm/numbers.py (MIT), so a
 * pack says a number the way its training text wrote it. The word tables
 * are generated from that code ([IndicNumberTables]); this file is the few
 * rules that combine them, and IndicNumbersTest checks the result against
 * the publisher's own output for every number up to 99,999 and 3,000
 * larger ones.
 *
 * Indian grouping: crore, lakh, thousand, hundred, then 0–99, each word in
 * its final form or, when more follows, the form that joins (Dravidian
 * oblique: Telugu "వేలు" / "వేల"). Up to 999,999,999, as the publisher.
 */
internal object IndicNumbers {

    const val MAX_DIGITS = 9

    private class Language(table: IndicNumberTables.Table) {
        val units: List<String> = table.units.split('|')
        /** Index 0 is digit 1. */
        val hundreds: List<Pair<String, String>> = pairs(table.hundreds)
        val thousand: Pair<String, String>? = table.thousand?.let { pairs(it).single() }
        val lakh: Pair<String, String> = pairs(table.lakh).single()
        val crore: Pair<String, String> = pairs(table.crore).single()
        /** "One" before lakh and crore in the Dravidian languages (Telugu "ఒక"). */
        val attributiveOne: String? = table.attributiveOne
        /** Telugu's singular scale words ("వెయ్యి", "ఒక లక్ష"), thousand, lakh, crore. */
        val singular: List<Pair<String, String>>? = table.singular?.let(::pairs)
        val fused: Fused? = table.fused?.let(::Fused)
        /** Hindi, Bengali, Marathi read 1100–1999 as "nineteen hundred …" (" सौ", "শো", "शे"). */
        val hundredYear: String? = table.hundredYear

        init {
            require(units.size == 100 && hundreds.size == 9 && (singular == null || singular.size == 3))
        }
    }

    /** Malayalam's thousands fuse with the multiplier (നാല് → നാലായിരം). */
    private class Fused(spec: String) {
        private val parts = spec.split('|')
        val strip: String = parts[0]
        val suffix: Pair<String, String> = parts[1] to parts[2]
        val special: Map<Int, Pair<String, String>> =
            parts.drop(3).chunked(3).associate { (k, f, n) -> k.toInt() to (f to n) }
    }

    private fun pairs(s: String): List<Pair<String, String>> = s.split('|').chunked(2).map { (a, b) -> a to b }

    private val languages: Map<String, Language> = IndicNumberTables.tables.mapValues { Language(it.value) }

    fun supports(language: String): Boolean = language in languages

    private fun of(language: String) = languages[language] ?: throw IllegalArgumentException("no number words for $language")

    /** One digit's word (0–9), for reading digit by digit. */
    fun digit(d: Int, language: String): String = of(language).units[d]

    /** [n] in words, 0 ≤ n < 10⁹. */
    fun cardinal(n: Long, language: String): String {
        require(n in 0 until 1_000_000_000L) { "out of range: $n" }
        val lang = of(language)
        if (n < 100) return lang.units[n.toInt()]
        val crore = (n / 10_000_000).toInt()
        val lakh = (n / 100_000 % 100).toInt()
        val thousand = (n / 1000 % 100).toInt()
        val hundred = (n / 100 % 10).toInt()
        val rest = (n % 100).toInt()
        val words = ArrayList<String>(5)
        // "Final" when nothing non-zero follows: the word's own form, not the joining one.
        if (crore > 0) words += scale(lang, crore, Scale.CRORE, final = lakh == 0 && thousand == 0 && hundred == 0 && rest == 0)
        if (lakh > 0) words += scale(lang, lakh, Scale.LAKH, final = thousand == 0 && hundred == 0 && rest == 0)
        if (thousand > 0) words += scale(lang, thousand, Scale.THOUSAND, final = hundred == 0 && rest == 0)
        if (hundred > 0) lang.hundreds[hundred - 1].let { words += if (rest == 0) it.first else it.second }
        if (rest > 0) words += lang.units[rest]
        return words.joinToString(" ")
    }

    /**
     * A number written with [digits] digits and nothing else: a four-digit one
     * from 1100 to 1999 reads as "nineteen hundred …" in Hindi, Bengali and
     * Marathi (years, and quantities said the same way), as the publisher.
     */
    fun integer(n: Long, digits: Int, language: String): String {
        val lang = of(language)
        val style = lang.hundredYear
        if (digits == 4 && style != null && n in 1100..1999) {
            val high = (n / 100).toInt()
            val low = (n % 100).toInt()
            val words = lang.units[high] + style
            return if (low == 0) words else "$words ${lang.units[low]}"
        }
        return cardinal(n, language)
    }

    private enum class Scale { THOUSAND, LAKH, CRORE }

    private fun scale(lang: Language, value: Int, scale: Scale, final: Boolean): String {
        fun Pair<String, String>.pick() = if (final) first else second
        val fused = lang.fused
        if (scale == Scale.THOUSAND && fused != null) {
            fused.special[value]?.let { return it.pick() }
            val words = lang.units[value]
            check(words.endsWith(fused.strip)) { "unexpected unit word $words" }
            return words.dropLast(fused.strip.length) + fused.suffix.pick()
        }
        val singular = lang.singular
        if (singular != null && value == 1) return singular[scale.ordinal].pick()
        val multiplier = if (value == 1) lang.attributiveOne ?: lang.units[1] else lang.units[value]
        val word = when (scale) {
            Scale.THOUSAND -> lang.thousand ?: error("no thousand word")
            Scale.LAKH -> lang.lakh
            Scale.CRORE -> lang.crore
        }
        return "$multiplier ${word.pick()}"
    }
}
