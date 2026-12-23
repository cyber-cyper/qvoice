package com.riniso.qvoice.engine.indic

import java.text.DateFormatSymbols
import java.text.Normalizer
import java.util.Locale

/**
 * Spells numbers in a language's own words (D-068). On the phone that's
 * [AndroidIcuSpeller]: the Unicode CLDR spell-out rules in Android's ICU,
 * the standard data every Android app gets, maintained by native speakers in
 * CLDR. Tests use ICU4J, the same rules on the JVM.
 */
interface NumberSpeller {
    /** [value] in words in [language] (ISO 639-1), or null when there are no rules for it here. */
    fun spell(language: String, value: Long): String?

    /** A decimal ("3.5") in words, with the language's own word for the point. */
    fun spell(language: String, value: Double): String?
}

/**
 * [IndicText.Rules] for the Indian languages other than Tamil (L1, D-068):
 * - numbers (including years and the decimal point word) from [NumberSpeller];
 * - month names from the platform's CLDR calendar data;
 * - the rupee, paise and percent words from [IndianWords].
 * Not yet: clock words, the parts of the day, spelling capitals, loanwords
 * and units. Those steps are then left out (a time is two numbers, "SBI"
 * and other English is skipped) until a native speaker supplies the words
 * (roadmap L1 notes; English inside a sentence is R8).
 *
 * Made only when the speller's words are in the model's own characters, so
 * a phone whose ICU lacks a language (older Android versions lack some)
 * falls back to leaving numbers out rather than spelling them in English.
 */
class SpelledRules private constructor(
    private val language: String,
    private val speller: NumberSpeller,
    words: IndianWords.Words?,
    override val months: List<String>,
    override val point: String,
) : IndicText.Rules {

    // NFC, as the text they're put into: "পয়সা" typed with the one-character
    // য় must match a model that learned য + nukta.
    override val rupees: String = clean(words?.rupees.orEmpty())
    override val paise: String = clean(words?.paise.orEmpty())
    override val percent: String = clean(words?.percent.orEmpty())
    override val hour: String? = null
    override val minute: String? = null
    override fun dayPart(hour12: Int, pm: Boolean): String? = null
    override val letters: Map<Char, String> = emptyMap()
    override val loanwords: Map<String, String> = emptyMap()
    override val units: Map<String, String> = emptyMap()
    override val minus: String = ""

    // 0–9 and the other small numbers come up constantly (digit by digit,
    // dates, decimals): spelled once each.
    private val small = HashMap<Int, String>()

    override fun cardinal(n: Int): String {
        if (n in 0 until SMALL) synchronized(small) { small[n]?.let { return it } }
        val words = clean(speller.spell(language, n.toLong()).orEmpty())
        if (n in 0 until SMALL) synchronized(small) { small[n] = words }
        return words
    }

    companion object {
        private const val SMALL = 1000

        /**
         * NFC like the rest of the text (IndicText.prepare normalises before
         * the rules add words), and words rather than CLDR's hyphenated
         * compounds.
         */
        private fun clean(s: String) = Normalizer.normalize(s, Normalizer.Form.NFC)
            .replace('-', ' ').replace('\u00AD', ' ').replace(Regex("\\s+"), " ").trim()

        /**
         * True when [words] reads in the model's characters: no ASCII digits
         * or Latin letters (ICU's fallback when it lacks the language), and
         * nearly every letter and vowel sign one the model has. "Nearly":
         * a nukta the model lacks is dropped when spoken ("हज़ार" → "हजार",
         * IndicText.prepare), which shouldn't cost a language its numbers.
         */
        internal fun speakable(words: String?, alphabet: Set<Char>): Boolean {
            if (words.isNullOrBlank()) return false
            if (words.any { it in '0'..'9' || it in 'A'..'Z' || it in 'a'..'z' }) return false
            val letters = words.filter { it.isLetter() || isMark(it) }
            if (letters.isEmpty()) return false
            return letters.count { it in alphabet } >= letters.length * 0.9
        }

        private fun isMark(c: Char): Boolean = Character.getType(c).let {
            it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt()
        }

        fun create(language: String, speller: NumberSpeller, alphabet: Set<Char>): SpelledRules? {
            // 25 and 1947 between them use the units, the tens, "hundred" and
            // "thousand": enough to tell real rules from a fallback.
            val probes = listOf(speller.spell(language, 25L), speller.spell(language, 1947L)).map { it?.let(::clean) }
            if (!probes.all { speakable(it, alphabet) }) return null
            val months = runCatching { DateFormatSymbols.getInstance(Locale.forLanguageTag(language)).months.take(12) }.getOrDefault(emptyList())
                .takeIf { m -> m.size == 12 && m.all { speakable(it, alphabet) } } ?: emptyList()
            return SpelledRules(language, speller, IndianWords.forLanguage(language), months, pointWord(language, speller, alphabet))
        }

        /**
         * The word between the two halves of "1.5" ("एक दशमलव पाँच" → "दशमलव"),
         * so a decimal reads "three point one four" the way the rest of
         * QVoice reads it. Empty when it can't be found that way.
         */
        internal fun pointWord(language: String, speller: NumberSpeller, alphabet: Set<Char>): String {
            val one = speller.spell(language, 1L)?.let(::clean) ?: return ""
            val five = speller.spell(language, 5L)?.let(::clean) ?: return ""
            val both = speller.spell(language, 1.5)?.let(::clean) ?: return ""
            if (!both.startsWith(one) || !both.endsWith(five) || both.length <= one.length + five.length) return ""
            val point = both.substring(one.length, both.length - five.length).trim()
            return point.takeIf { speakable(it, alphabet) }.orEmpty()
        }
    }
}

/**
 * The few words per language that CLDR's spell-out rules don't give: the
 * rupee, paise and percent words used after an amount ("₹500", "25%").
 * Everyday forms; to be confirmed by a native speaker of each language in
 * its Preview check (D-068), where a correction is a one-line change here.
 */
object IndianWords {
    data class Words(val rupees: String, val paise: String, val percent: String)

    private val table = mapOf(
        "hi" to Words("रुपये", "पैसे", "प्रतिशत"),
        "mr" to Words("रुपये", "पैसे", "टक्के"),
        "gu" to Words("રૂપિયા", "પૈસા", "ટકા"),
        "pa" to Words("ਰੁਪਏ", "ਪੈਸੇ", "ਪ੍ਰਤੀਸ਼ਤ"),
        "bn" to Words("টাকা", "পয়সা", "শতাংশ"),
        "as" to Words("টকা", "পইচা", "শতাংশ"),
        "or" to Words("ଟଙ୍କା", "ପଇସା", "ପ୍ରତିଶତ"),
        "te" to Words("రూపాయలు", "పైసలు", "శాతం"),
        "kn" to Words("ರೂಪಾಯಿ", "ಪೈಸೆ", "ಶೇಕಡಾ"),
        "ml" to Words("രൂപ", "പൈസ", "ശതമാനം"),
    )

    fun forLanguage(language: String): Words? = table[language]

    val languages: Set<String> get() = table.keys
}
