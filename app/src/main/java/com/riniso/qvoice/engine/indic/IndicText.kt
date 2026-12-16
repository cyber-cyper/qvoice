package com.riniso.qvoice.engine.indic

import java.text.Normalizer

/**
 * Turns text a TTS client sends into text an Indic Tiny model can say.
 *
 * **It never refuses text** (review A-T1, D-063). A system voice gets whatever
 * TalkBack, a reader or a sister app sends: a digit, an English word, a
 * newline, an emoji. The research frontend threw on all of them, which a
 * client hears as silence. Here:
 * - numbers are read as words in the pack's language ([numbers]): plain
 *   numbers up to 999,999,999 (with Western or Indian commas, and Tamil
 *   digits), decimals, "₹500" and "25%"; longer runs digit by digit;
 * - anything else the model has no character for becomes a space (a short
 *   pause at most). English words are dropped for now: reading them with an
 *   English voice in the same sentence is roadmap R8, and a small list of
 *   common loanwords R5.
 *
 * Kept from the research: NFC normalisation, and the number words, which
 * follow the publisher's MIT-licensed numbers.py exactly (checked against its
 * output for 0..9,999 and sampled larger values, research 32B2C3/32B2C3B).
 */
object IndicText {

    /** A language's number words. Only Tamil so far; other packs read numbers digit by digit until theirs is added. */
    interface Numbers {
        fun cardinal(n: Int): String
        val rupees: String
        val paise: String
        val percent: String
        val point: String
    }

    fun numbersFor(language: String?): Numbers? = when (language?.substringBefore('-')) {
        "ta" -> TamilNumbers
        else -> null
    }

    /** One standalone number as the research grammar knew it: ₹, digits with optional grouping, decimals, %, closing mark. */
    // Greedy digit run first, then comma groups: "2026", "10,000", "1,23,456".
    private val numeric = Regex("(₹?)([0-9௦-௯]+(?:,[0-9௦-௯]{2,3})*)(?:\\.([0-9௦-௯]{1,4}))?(%?)")
    private val digitRun = Regex("[0-9௦-௯]+")
    private val spaces = Regex("\\s+")

    fun prepare(raw: CharSequence, config: IndicTinyConfig, numbers: Numbers?): String {
        val text = Normalizer.normalize(raw, Normalizer.Form.NFC)
        val spoken = if (numbers == null) text else speakNumbers(text, numbers)
        val sb = StringBuilder(spoken.length)
        for (c in spoken) sb.append(if (c in config.alphabet) c else ' ')
        // Punctuation left alone once the words around it were dropped (the
        // ":" and "." of a web address) would only add pauses: a "word" needs
        // a letter.
        return spaces.split(sb.trim()).filter { w -> w.any { it.isLetter() } }.joinToString(" ")
    }

    private fun speakNumbers(text: String, numbers: Numbers): String =
        numeric.replace(text) { m ->
            val (rupee, body, fraction, percent) = m.destructured
            val integer = ascii(body).replace(",", "")
            val value = integer.toIntOrNull()
            if (value == null || integer.length > 9) {
                // Too long for words (a phone number, an id): digit by digit.
                return@replace " " + integer.map { numbers.cardinal(it - '0') }.joinToString(" ") + " "
            }
            val frac = ascii(fraction)
            val words = when {
                rupee.isNotEmpty() -> {
                    val paise = if (frac.isEmpty()) 0 else frac.padEnd(2, '0').take(2).toInt()
                    listOfNotNull(
                        (numbers.cardinal(value) + " " + numbers.rupees).takeIf { value > 0 || paise == 0 },
                        (numbers.cardinal(paise) + " " + numbers.paise).takeIf { paise > 0 },
                    ).joinToString(" ")
                }
                else -> buildString {
                    append(numbers.cardinal(value))
                    if (frac.isNotEmpty()) append(" ").append(numbers.point).append(" ").append(frac.map { numbers.cardinal(it - '0') }.joinToString(" "))
                    if (percent.isNotEmpty()) append(" ").append(numbers.percent)
                }
            }
            " $words "
        }.let { out ->
            // Anything with digits the pattern didn't take (e.g. "1.2.3"): digit by digit.
            digitRun.replace(out) { d -> " " + ascii(d.value).map { numbers.cardinal(it - '0') }.joinToString(" ") + " " }
        }.let { spaces.replace(it, " ") }.let { fixPunctuation(it) }

    /** " ." left by a replaced number back to "." (the model pauses on the mark, not the space). */
    private fun fixPunctuation(s: String): String = s.replace(Regex(" ([.!?,;:])"), "$1")

    private fun ascii(s: String): String = s.map { if (it in '௦'..'௯') '0' + (it - '௦') else it }.joinToString("")

    /**
     * Splits [text] (already prepared) into pieces of at most [maxChars] at
     * spaces, so one piece never exceeds what the encoder takes (the
     * research's 250 characters). A word longer than that is cut.
     */
    fun pieces(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text).filter { it.isNotBlank() }
        val out = ArrayList<String>()
        var rest = text
        while (rest.length > maxChars) {
            var cut = rest.lastIndexOf(' ', maxChars)
            if (cut <= 0) cut = maxChars
            out += rest.substring(0, cut).trim()
            rest = rest.substring(cut).trim()
        }
        if (rest.isNotBlank()) out += rest
        return out.filter { it.isNotBlank() }
    }
}

/** Tamil number words, as the publisher's numbers.py says them (MIT); ported from research 32B2C3. */
object TamilNumbers : IndicText.Numbers {
    private val base = "பூஜ்ஜியம் ஒன்று இரண்டு மூன்று நான்கு ஐந்து ஆறு ஏழு எட்டு ஒன்பது பத்து பதினொன்று பன்னிரண்டு பதின்மூன்று பதினான்கு பதினைந்து பதினாறு பதினேழு பதினெட்டு பத்தொன்பது".split(' ')
    private val tens = "இருபது முப்பது நாற்பது ஐம்பது அறுபது எழுபது எண்பது தொண்ணூறு".split(' ')
    private val tensLink = "இருபத்து முப்பத்து நாற்பத்து ஐம்பத்து அறுபத்து எழுபத்து எண்பத்து தொண்ணூற்று".split(' ')
    private val hundreds = "நூறு இருநூறு முந்நூறு நானூறு ஐநூறு அறுநூறு எழுநூறு எண்ணூறு தொள்ளாயிரம்".split(' ')
    private val hundredsLink = "நூற்று இருநூற்று முந்நூற்று நானூற்று ஐநூற்று அறுநூற்று எழுநூற்று எண்ணூற்று தொள்ளாயிரத்து".split(' ')

    override val rupees = "ரூபாய்"
    override val paise = "பைசா"
    override val percent = "சதவீதம்"
    override val point = "புள்ளி"

    override fun cardinal(n: Int): String {
        require(n in 0..999_999_999)
        return when {
            n >= 10_000_000 -> scale(n, 10_000_000, "கோடி", "கோடியே")
            n >= 100_000 -> scale(n, 100_000, "லட்சம்", "லட்சத்து")
            n < 20 -> base[n]
            n < 100 -> if (n % 10 == 0) tens[n / 10 - 2] else tensLink[n / 10 - 2] + " " + base[n % 10]
            n < 1000 -> if (n % 100 == 0) hundreds[n / 100 - 1] else hundredsLink[n / 100 - 1] + " " + cardinal(n % 100)
            else -> {
                val q = n / 1000
                val r = n % 1000
                val stem = when (q) {
                    1 -> "ஆயிர"
                    5 -> "ஐயாயிர"
                    else -> cardinal(q).removeSuffix("ு") + "ாயிர"
                }
                if (r == 0) stem + "ம்" else stem + "த்து " + cardinal(r)
            }
        }
    }

    private fun scale(n: Int, divisor: Int, final: String, linked: String): String {
        val q = n / divisor
        val r = n % divisor
        val prefix = if (q == 1) "ஒரு" else cardinal(q)
        return if (r == 0) "$prefix $final" else "$prefix $linked ${cardinal(r)}"
    }
}
