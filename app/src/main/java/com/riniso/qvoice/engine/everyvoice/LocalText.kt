package com.riniso.qvoice.engine.everyvoice

import com.riniso.qvoice.engine.indic.EnglishWords
import java.text.DateFormatSymbols
import java.text.Normalizer
import java.util.Locale

/**
 * Turns text a TTS client sends into text an EveryVoice model can say
 * (D-074), or a Piper voice with a spelling table (D-079). Like [com.riniso.qvoice.engine.indic.IndicText] it **never refuses
 * text**: these models know the letters of one language, a few marks, and
 * nothing else — not even digits, which their training text had but nobody
 * read out. In this order:
 * 1. digits of any script become 0–9; dates and clock times become words;
 * 2. numbers, amounts of money and percentages become words
 *    ([LocalNumbers]); long runs, leading zeros and codes after "OTP" or
 *    "PIN" are read digit by digit;
 * 3. initials ("SBI") become letter names; Urdu script becomes the
 *    Devanagari its voice learned ([UrduScript]);
 * 4. letters the language doesn't write are said with the nearest one it
 *    does ("v" is "f" for the Hausa voice), accents it lacks are dropped,
 *    brackets become a pause;
 * 5. everything else becomes a space.
 */
class LocalText(
    private val config: VoiceLetters,
    /** Writes English words in the voice's script; null: Latin letters are said as they are, or skipped. */
    private val english: EnglishWords? = null,
    /** For the Urdu voice. */
    private val urdu: UrduScript? = null,
) {
    private val language = config.language
    private val words = LocalWords.of(language)
    private val numbers = language in LocalNumbers.languages

    /** Month names from the phone's calendar data, when it has them in this language. */
    private val months: List<String> by lazy {
        runCatching { DateFormatSymbols.getInstance(Locale.forLanguageTag(language)).months.take(12).map { urdu?.convert(it) ?: it } }.getOrDefault(emptyList())
            // A phone without the language answers "M01" or in English.
            .takeIf { m -> m.size == 12 && m.none { w -> w.isBlank() || w.any(Char::isDigit) } && m != englishMonths && m.all(::speakable) }
            ?: emptyList()
    }

    private fun speakable(word: String): Boolean = nfc(word).filter { it.isLetter() }.all { it.toString() in config || it.lowercase() in config }

    fun prepare(raw: CharSequence): String {
        var text = nfc(raw)
        if (numbers) text = numbersIn(text)
        text = initials.replace(text) { m -> spell(m.value.filter { it != '.' }) ?: m.value }
        if (english != null) text = latinWord.replace(text) { m -> " ${english.say(m.value).orEmpty()} " }
        if (urdu != null) text = urdu.convert(text)
        return clean(if (syllables) inKnownSyllables(text) else text)
    }

    /**
     * The Devanagari voices learned letters with their vowel signs as one
     * symbol each, and only the ones their text had: "का" and "पा", but no
     * "टॉ" or "पं". Such a syllable is written with the nearest ones there
     * are (टॉप → टाप, पंजाब → पन्जाब) instead of losing its vowel.
     */
    private val syllables = "का" in config

    private fun inKnownSyllables(text: String): String {
        val out = StringBuilder(text.length + 8)
        var last = 0
        var i = 0
        while (i < text.length) {
            val n = config.symbolAt(text, i)
            val c = text[i]
            if (n > 0) {
                last = out.length
                out.append(text, i, i + n)
                i += n
                continue
            }
            i++
            if (c !in '\u0900'..'\u097F') {
                last = out.length
                out.append(c)
            } else if (isMark(c)) {
                val base = out.substring(last)
                val written = nearSigns(c, text.getOrNull(i)).firstOrNull { readable(base + it) } ?: continue
                out.setLength(last)
                out.append(base).append(written)
                // A nasal letter written out ("न्") is a syllable of its own.
                if (written.length > 1) last = out.length - written.length
            } else {
                last = out.length
                out.append(nearLetters[c]?.firstOrNull { readable(it) } ?: continue)
            }
        }
        return out.toString()
    }

    private fun readable(s: String): Boolean {
        var i = 0
        while (i < s.length) i += config.symbolAt(s, i).also { if (it == 0) return false }
        return true
    }

    private fun nearSigns(sign: Char, next: Char?): List<String> = when (sign) {
        'ं', 'ँ' -> listOf("ं", "ँ", if (next != null && next in "पफबभम") "म्" else "न्").let { if (next == null || !next.isLetter()) it.take(2) else it }
        else -> nearSigns[sign] ?: listOf(sign.toString())
    }

    // ---- numbers ----

    private fun cardinal(n: Int): String = LocalNumbers.cardinal(n, language).orEmpty()

    private fun digits(s: String): String = s.map { cardinal(it - '0') }.joinToString(" ")

    private fun numbersIn(raw: String): String {
        var text = raw.map { c -> Character.digit(c, 10).let { if (c > '\u007F' && it >= 0) '0' + it else c } }.joinToString("")
            .replace('\u066B', '.').replace('\u066C', ',').replace('\u066A', '%')
        if (words.currency(RAND) != null) text = southAfrican(text)
        text = isoDate.replace(text) { m -> date(m.groupValues[3], m.groupValues[2], m.groupValues[1]) ?: m.value }
        text = dayFirstDate.replace(text) { m -> date(m.groupValues[1], m.groupValues[3], m.groupValues[4]) ?: m.value }
        text = clock.replace(text) { m ->
            val h = m.groupValues[1].toInt()
            val min = m.groupValues[2].toInt()
            // "10:30" as "ten thirty", without the colon, which would make a pause.
            if (h > 24 || min > 59) m.value else " ${cardinal(h)}${if (min == 0) "" else " " + cardinal(min)} "
        }
        text = code.replace(text) { m -> "${m.groupValues[1]}${m.groupValues[2]}${digits(m.groupValues[3])}" }
        return number.replace(text) { m ->
            val (before, body, fraction, after) = m.destructured
            val currency = (before + after).firstNotNullOfOrNull { words.currency(it) }
            " ${spoken(body, fraction, after.trim() == "%", currency)} "
        }
    }

    /** "R1 500,50" → "¤1500.50": rand before the number, a space between thousands and a comma before cents. */
    private fun southAfrican(text: String): String =
        rand.replace(text) { m -> RAND + m.value.drop(1).filterNot { it == ' ' || it == '\u00A0' } }.replace(decimalComma, "$1.$2")

    private fun date(day: String, month: String, year: String): String? {
        val d = day.toInt()
        val m = month.toInt()
        if (d !in 1..31 || m !in 1..12) return null
        return " ${cardinal(d)} ${months.getOrNull(m - 1) ?: cardinal(m)} ${cardinal(year.toInt())} "
    }

    private fun spoken(body: String, fraction: String, percent: Boolean, currency: String?): String {
        val whole = body.replace(",", "")
        val value = whole.toIntOrNull()?.takeIf { whole.length <= LocalNumbers.MAX_DIGITS }
        val number = when {
            value == null || (whole.length > 1 && whole[0] == '0' && fraction.isEmpty()) -> digits(whole)
            fraction.isEmpty() -> cardinal(value)
            // Without a word for the point: a short pause between the two.
            else -> cardinal(value) + (words.point?.let { " $it " } ?: ", ") + digits(fraction)
        }
        return when {
            percent -> words.percent(number)
            currency != null -> if (words.currencyFirst) "$currency $number" else "$number $currency"
            else -> number
        }
    }

    // ---- letters ----

    /** Letter names; null when the word is no set of initials, or the voice has no names for them. */
    private fun spell(capitals: String): String? =
        if (!EnglishWords.isInitials(capitals)) null
        else english?.spell(capitals, emptyMap())?.let { " $it " }
            ?: words.letters?.let { names -> " " + capitals.map { names[it - 'A'] }.joinToString(" ") + " " }

    private fun clean(text: String): String {
        val out = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val c = text[i]
            val n = config.symbolAt(text, i)
            when {
                // Between letters an apostrophe is a letter here ("ng'ombe"), whatever the keyboard wrote.
                c in apostrophes && config.apostrophe != null && out.lastOrNull()?.isLetter() == true && text.getOrNull(i + 1)?.isLetter() == true ->
                    out.append(config.apostrophe)
                n > 0 -> {
                    out.append(text, i, i + n)
                    i += n - 1
                }
                c.isLetter() -> out.append(nearest(c))
                // Vowel signs and joiners shape the letter before them: without them it is still one word.
                isMark(c) || c == '\u200C' || c == '\u200D' || c == '\u00AD' -> Unit
                c in "([{)]}" || c == '\n' -> out.append(if ("," in config || "،" !in config) ", " else "، ")
                else -> out.append(pauses[c]?.firstOrNull { it.toString() in config } ?: ' ')
            }
            i++
        }
        // Marks left without a word would only add noise; doubled ones, a longer pause.
        return repeated.replace(spaces.replace(out, " "), "$1").split(' ').filter { it.isNotEmpty() }.fold(StringBuilder()) { sb, w ->
            if (w.any { it.isLetter() }) sb.apply { if (isNotEmpty()) append(' ') }.append(w)
            else if (sb.isNotEmpty() && sb.last().let { it.isLetter() || isMark(it) }) sb.append(w.first())
            else sb
        }.toString()
    }

    /** The nearest letter the model has: the other case, without its accents, or a neighbouring sound. */
    private fun nearest(c: Char): String {
        for (s in listOf(c.lowercase(), c.uppercase())) if (s in config) return s
        val plain = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).filterNot(::isMark).lowercase()
        if (plain.isEmpty()) return ""
        if (plain != c.lowercase()) return plain.map { if (it.toString() in config) it.toString() else nearest(it) }.joinToString("")
        for (other in neighbours[plain[0]].orEmpty()) if (other.all { it.toString() in config }) return other
        return ""
    }

    companion object {
        private val englishMonths = DateFormatSymbols.getInstance(Locale.ENGLISH).months.take(12)
        private val isoDate = Regex("(?<!\\d)(\\d{4})-(\\d{1,2})-(\\d{1,2})(?!\\d)")
        private val dayFirstDate = Regex("(?<!\\d)(\\d{1,2})([/.-])(\\d{1,2})\\2(\\d{4})(?!\\d)")
        private val clock = Regex("(?<![\\d:.])(\\d{1,2}):(\\d{2})(?![\\d:])")
        private val code = Regex("(?i)\\b(OTP|PIN|CVV|code)(\\s*(?:is|:|-)?\\s*)(\\d{3,12})(?!\\d)")
        private val number = Regex("([$€£₹₦₵¥¤]?)\\s*(\\d+(?:,\\d{2,3})*)(?:\\.(\\d{1,4}))?(\\s?%|\\s?[$€£₹₦₵¥])?")
        private const val RAND = '¤'
        private val rand = Regex("(?<![\\p{L}\\p{M}\\d])R[ \u00A0]?\\d{1,3}(?:[ \u00A0]\\d{3})*(?=\\D|$)|(?<![\\p{L}\\p{M}\\d])R\\d+")
        private val decimalComma = Regex("(?<![\\d,.])(\\d+),(\\d{1,2})(?![\\d,])")
        private val initials = Regex("(?<![\\p{L}\\p{M}])(?:(?:[A-Z]\\.){2,}|[A-Z]{2,6})(?![\\p{L}\\p{M}])")
        private val latinWord = Regex("[A-Za-z][A-Za-z']*")
        private val spaces = Regex("\\s+")
        private val repeated = Regex("([.,!?،؟।])\\1+")
        private val apostrophes = setOf('\'', '’', 'ʼ', '‘', '`', '´')
        /** Marks a voice may lack → what makes the same pause, best first. No voice lacks all of a row. */
        private val pauses = mapOf(
            ';' to ",،", ':' to ",،", '–' to ",،", '—' to ",،", '…' to ".।", '?' to "؟.।", '!' to ".।؟",
            '،' to ",", '؛' to ";,،", '؟' to "?.।", '۔' to ".।", '।' to ".", '॥' to "।.", ',' to "،", '.' to "।", '·' to ",،", '•' to ",،",
        )

        private val nearSigns = mapOf(
            'ॉ' to listOf("ॉ", "ा", "ो"), 'ॅ' to listOf("ॅ", "े"), 'ै' to listOf("ै", "े"), 'ौ' to listOf("ौ", "ो"), 'े' to listOf("े", "ै"), 'ो' to listOf("ो", "ौ"),
            'ि' to listOf("ि", "ी"), 'ी' to listOf("ी", "ि"), 'ु' to listOf("ु", "ू"), 'ू' to listOf("ू", "ु"), 'ृ' to listOf("ृ", "्रि", "ि"),
        )
        private val nearLetters = mapOf(
            'ऑ' to listOf("आ", "ओ"), 'ऍ' to listOf("ए"), 'ऋ' to listOf("रि"), 'ऐ' to listOf("ए"), 'औ' to listOf("ओ"), 'ऊ' to listOf("उ"), 'ई' to listOf("इ"),
            'ण' to listOf("न"), 'ष' to listOf("श", "स"), 'श' to listOf("स"), 'ङ' to listOf("न"), 'ञ' to listOf("न"), 'ळ' to listOf("ल"), '॥' to listOf("।"),
        )

        /** For letters a language doesn't write: the closest sounds, best first. */
        private val neighbours = mapOf(
            'c' to listOf("k"), 'q' to listOf("k"), 'x' to listOf("ks", "s"), 'v' to listOf("f", "b"), 'z' to listOf("s"),
            'l' to listOf("r"), 'r' to listOf("l"), 'p' to listOf("f", "b"), 'f' to listOf("p"), 'j' to listOf("y"), 'h' to listOf(""),
            'ɗ' to listOf("d"), 'ɓ' to listOf("b"), 'ƙ' to listOf("k"), 'ŋ' to listOf("ng"), 'ɔ' to listOf("o"), 'ɛ' to listOf("e"),
            'ß' to listOf("ss"), 'ø' to listOf("o"), 'æ' to listOf("e"), 'ł' to listOf("l"), 'đ' to listOf("d"), 'ı' to listOf("i"),
        )

        private fun nfc(s: CharSequence): String = Normalizer.normalize(s, Normalizer.Form.NFC)
        private fun isMark(c: Char): Boolean = Character.getType(c).let {
            it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt()
        }
    }
}

/**
 * The few words around a number, per language. Everyday forms, not checked
 * by native speakers (these voices carry the Preview line, which asks for
 * corrections); a word that isn't sure is left out rather than guessed: a
 * decimal point without one is a pause.
 */
internal class LocalWords private constructor(
    /** Between a number and its decimals. */
    val point: String?,
    /** "%s" is the number. */
    private val percentPattern: String,
    private val currencies: Map<Char, String>,
    val currencyFirst: Boolean = false,
    /** A–Z as said in initials. */
    val letters: List<String>? = latinLetters,
) {
    fun percent(number: String): String = percentPattern.replace("%s", number)
    fun currency(symbol: Char): String? = currencies[symbol]

    companion object {
        // English letter names, as Africa and the Philippines say initials, in the spelling Latin-script Bantu languages share.
        private val latinLetters = "ei bi si di i ef ji eich ai jei kei el em en o pi kiu ar es ti yu vi dabliu eks wai zed".split(' ')
        private val frenchLetters = "a be se de e ef je ash i ji ka el em en o pe ki er es te i ve dubleve iks igrek zed".split(' ')
        private val kurdishLetters = "ئەی بی سی دی ئی ئێف جی ئێچ ئای جەی کەی ئێڵ ئێم ئێن ئۆ پی کیو ئاڕ ئێس تی یو ڤی دەبڵیو ئێکس وای زێد".split(' ')

        private fun money(dollar: String, euro: String = "yuro", pound: String = "paun", rupee: String = "rupi", naira: String = "naira", cedi: String = "sidi", yen: String = "yen") =
            mapOf('$' to dollar, '€' to euro, '£' to pound, '₹' to rupee, '₦' to naira, '₵' to cedi, '¥' to yen)

        private val table = mapOf(
            "sw" to LocalWords("nukta", "asilimia %s", money("dola", pound = "pauni", rupee = "rupia"), currencyFirst = true),
            "ha" to LocalWords("ɗigo", "kashi %s cikin ɗari", money("dala", pound = "fam"), currencyFirst = true),
            "yo" to LocalWords(null, "ìdá %s nínú ọgọ́rùn-ún", money("dọ́là", naira = "náírà"), currencyFirst = true),
            "sn" to LocalWords(null, "%s kubva muzana", money("madhora"), currencyFirst = true),
            "ny" to LocalWords(null, "%s peresenti", money("madola"), currencyFirst = true),
            "ckb" to LocalWords(null, "لە سەدا %s", money("دۆلار", "یۆرۆ", "پاوەند", "ڕوپیە", "نایرا", "سیدی", "یەن"), letters = kurdishLetters),
            "hil" to LocalWords("punto", "%s porsiento", money("dolyar", "euro", "pound", "rupee")),
            "hne" to LocalWords("दशमलव", "%s प्रतिशत", money("डॉलर", "यूरो", "पाउंड", "रुपिया", "नायरा", "सेडी", "येन"), letters = null),
            "ee" to LocalWords("kple kakɛ", "%s le alafa ɖeka me", money("dɔla", cedi = "sidi"), currencyFirst = true),
            "ln" to LocalWords(null, "%s na kati ya nkama moko", money("dolare", euro = "ero"), letters = frenchLetters),
            "lg" to LocalWords(null, "ebitundu %s ku kikumi", money("doola"), currencyFirst = true),
            "ki" to LocalWords(null, "%s harĩ igana rĩmwe", money("ndora"), currencyFirst = true),
            "luo" to LocalWords(null, "%s kuom mia achiel", money("dola"), currencyFirst = true),
            "nd" to LocalWords(null, "%s ekhulwini", money("amadola"), currencyFirst = true),
            "ig" to LocalWords(null, "pasent %s", money("dọla"), currencyFirst = true),
            "ne" to LocalWords("दशमलव", "%s प्रतिशत", money("डलर", "युरो", "पाउन्ड", "रुपैयाँ", "नाइरा", "सेडी", "येन"), letters = null),
            "ht" to LocalWords("vigil", "%s pou san", money("dola", euro = "ero"), letters = frenchLetters),
            "tw" to LocalWords(null, "ɔha mu %s", money("dɔla"), currencyFirst = true),
            "om" to LocalWords(null, "dhibbeentaa %s", money("doolaara", euro = "yuuroo"), currencyFirst = true),
            "xh" to LocalWords(null, "%s ekhulwini", money("iidola", "iiyuro", "iiponti", "iirupi", "iinaira", "iisidi", "iiyen") + ('¤' to "iirandi"), currencyFirst = true),
            "st" to LocalWords(null, "diperesente tse %s", money("didolara", "diyuro", "diponto", "dirupi", "dinaira", "disidi", "diyene") + ('¤' to "diranta"), currencyFirst = true),
            "tn" to LocalWords(null, "diperesente di le %s", money("didolara", "diyuro", "diponto", "dirupi", "dinaira", "disidi", "diyene") + ('¤' to "diranta"), currencyFirst = true),
            "ur" to LocalWords("इशारिया", "%s फ़ीसद", money("डॉलर", "यूरो", "पाउंड", "रुपये", "नायरा", "सेडी", "येन"), letters = null),
        )
        private val none = LocalWords(null, "%s", emptyMap(), letters = null)

        val languages: Set<String> get() = table.keys
        fun of(language: String): LocalWords = table[language] ?: none
    }
}
