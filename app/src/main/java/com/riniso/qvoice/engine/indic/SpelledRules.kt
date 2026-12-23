package com.riniso.qvoice.engine.indic

import java.text.DateFormatSymbols
import java.text.Normalizer
import java.util.Locale

/**
 * [IndicText.Rules] for the Indian languages other than Tamil (L1, D-068):
 * - whole numbers and years from the pack publisher's own number reader
 *   ([IndicNumbers]), the way the model's training text says them;
 * - the decimal point word from Unicode CLDR, the rupee, paise and percent
 *   words from the publisher where it has them ([IndianWords]);
 * - month names from the platform's CLDR calendar data.
 * Not yet: clock words, the parts of the day, spelling capitals, loanwords
 * and units. Those steps are then left out (a time reads as two numbers,
 * "SBI" and other English is skipped) until native speakers supply the
 * words in the Preview checks; English inside a sentence is roadmap R8.
 */
class SpelledRules private constructor(
    private val language: String,
    words: IndianWords.Words,
    override val months: List<String>,
) : IndicText.Rules {

    override fun cardinal(n: Int): String = IndicNumbers.cardinal(n.toLong(), language)

    override fun integer(n: Int, digits: Int): String = IndicNumbers.integer(n.toLong(), digits, language)

    // NFC, as the text they're put into: a word typed with a one-character
    // "য়" must match a model that learned য + nukta.
    override val point: String = nfc(words.point)
    override val rupees: String = nfc(words.rupees)
    override val paise: String = nfc(words.paise)
    override val percent: String = nfc(words.percent)
    override val percentFirst: Boolean = words.percentFirst
    override val hour: String? = null
    override val minute: String? = null
    override fun dayPart(hour12: Int, pm: Boolean): String? = null
    override val letters: Map<Char, String> = emptyMap()
    override val loanwords: Map<String, String> = emptyMap()
    override val units: Map<String, String> = emptyMap()
    override val minus: String = ""

    companion object {
        private fun nfc(s: String) = Normalizer.normalize(s, Normalizer.Form.NFC)

        /**
         * True when [words] reads in the model's characters: no ASCII digits
         * or Latin letters (a platform falling back to English), and nearly
         * every letter and vowel sign one the model has. "Nearly": a nukta
         * the model lacks is dropped when spoken (IndicText.prepare).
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

        /** Null for a language without number words here (numbers are then left out, as before L1). */
        fun create(language: String, alphabet: Set<Char>): SpelledRules? {
            if (!IndicNumbers.supports(language)) return null
            val words = IndianWords.forLanguage(language) ?: return null
            // Month names come from the phone's calendar data; used only when
            // they're in the language's script (an older phone may lack them).
            val months = runCatching { DateFormatSymbols.getInstance(Locale.forLanguageTag(language)).months.take(12) }
                .getOrDefault(emptyList()).map(::nfc)
                .takeIf { m -> m.size == 12 && m.all { speakable(it, alphabet) } } ?: emptyList()
            return SpelledRules(language, words, months)
        }
    }
}

/**
 * The words the publisher's number tables don't hold. The decimal point
 * word is Unicode CLDR's (common/rbnf: the x.x rule of each language's
 * cardinal rule set). Rupee, paise and percent: the publisher's where it
 * reads them (Hindi, Bengali; Assamese and Odia in its v4 conventions;
 * Kannada says "ಶೇಕಡ" before the number), else everyday forms, to be
 * confirmed by a native speaker in each language's Preview check.
 */
object IndianWords {
    data class Words(
        val point: String,
        val rupees: String,
        val paise: String,
        val percent: String,
        val percentFirst: Boolean = false,
    )

    private val table = mapOf(
        "hi" to Words("दशमलव", "रुपये", "पैसे", "प्रतिशत"),
        "mr" to Words("दशांश", "रुपये", "पैसे", "टक्के"),
        "gu" to Words("દશાંશ", "રૂપિયા", "પૈસા", "ટકા"),
        "pa" to Words("ਦਸ਼ਮਲਵ", "ਰੁਪਏ", "ਪੈਸੇ", "ਪ੍ਰਤੀਸ਼ਤ"),
        "bn" to Words("দশমিক", "টাকা", "পয়সা", "শতাংশ"),
        "as" to Words("দশমিক", "টকা", "পইচা", "শতাংশ"),
        "or" to Words("ଦଶମିକ", "ଟଙ୍କା", "ପଇସା", "ପ୍ରତିଶତ"),
        "te" to Words("దశాంశం", "రూపాయలు", "పైసలు", "శాతం"),
        "kn" to Words("ದಶಮಾಂಶ", "ರೂಪಾಯಿ", "ಪೈಸೆ", "ಶೇಕಡ", percentFirst = true),
        "ml" to Words("ദശാംശം", "രൂപ", "പൈസ", "ശതമാനം"),
    )

    fun forLanguage(language: String): Words? = table[language]

    val languages: Set<String> get() = table.keys
}
