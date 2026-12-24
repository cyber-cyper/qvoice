package com.riniso.qvoice.engine.indic

import java.text.Normalizer

/**
 * Turns text a TTS client sends into text an Indic Tiny model can say.
 *
 * **It never refuses text** (review A-T1, D-063). A system voice gets whatever
 * TalkBack, a reader or a sister app sends: a digit, an English word, a
 * newline, an emoji. The research frontend threw on all of them, which a
 * client hears as silence. Here, in this order:
 * 1. dates (day-first "14/12/2026", "14-12-2026", "14.12.2026", and ISO
 *    "2026-12-14") become day, month name, year;
 * 2. clock times ("10:30", "5:30 PM", "10.30 மணிக்கு") become words, with the
 *    part of the day for AM/PM; a unit right after a number ("12.5 km",
 *    "-5 °C") becomes its word;
 * 3. English: a word on the language's loanword list is said the local way
 *    ("bank" → "பேங்க்"); capitals of up to six letters are spelled
 *    ("SBI", "U.P.S.C."); "Rs." and "INR" before a number become ₹; any other
 *    English word is written in the language's script as India says it
 *    ("doctor" → "डॉक्टर", [EnglishWords], D-071), so the same voice says
 *    it. Without a pronouncer (eSpeak NG missing) it is skipped;
 * 4. numbers: plain up to 999,999,999 (Western or Indian commas, Tamil
 *    digits), decimals, "₹500", "25%"; digit by digit instead for longer
 *    runs, for a number with a leading zero ("044…"), and for a code right
 *    after OTP, PIN, CVV or "code" ("OTP 482913");
 * 5. anything the model has no character for becomes a space, and
 *    punctuation left without a word is dropped.
 * A date or time that isn't valid (month 13, 25:00) just goes on to the
 * number step: no rule ever throws.
 *
 * Number words follow the publisher's MIT-licensed numbers.py exactly
 * (checked against its output, research 32B2C3/32B2C3B); dates, times and
 * the spelling of capitals follow the research's verified outputs (32B3A4Q,
 * 32B3A4V1). The loanwords are common Tamil spellings, still to be heard by
 * native speakers (roadmap R6).
 *
 * The other Indian languages (L1, D-068) use [SpelledRules]: numbers from
 * the publisher's own number reader ([IndicNumbers]), month names from the
 * platform's CLDR data, a few words per language from [IndianWords].
 * Digits may be written in any Indian script.
 */
object IndicText {

    /**
     * What a language needs beyond its characters: Tamil's hand-checked
     * [TamilRules], or [SpelledRules] for the other Indian languages. An
     * empty word, list or map leaves that step out (a time is then read as
     * two numbers; capitals are skipped).
     */
    interface Rules {
        fun cardinal(n: Int): String
        /**
         * A number written as [digits] digits and nothing else (no commas,
         * no decimals): Hindi, Bengali and Marathi say 1947 "nineteen
         * hundred forty-seven". Otherwise the cardinal.
         */
        fun integer(n: Int, digits: Int): String = cardinal(n)
        /** Kannada says "ಶೇಕಡ" before the number. */
        val percentFirst: Boolean get() = false
        val rupees: String
        val paise: String
        val percent: String
        val point: String
        /** January..December; empty: dates are read as numbers. */
        val months: List<String>
        /** Null: clock times are read as numbers. */
        val hour: String?
        val minute: String?
        /** Words like "morning" for a 12-hour time, or null to say nothing. */
        fun dayPart(hour12: Int, pm: Boolean): String?
        /** A..Z as spoken when spelling. */
        val letters: Map<Char, String>
        /** Lower-case English word → the local way of saying it. */
        val loanwords: Map<String, String>
        /** Unit symbol as written after a number ("km", "°C") → its word. */
        val units: Map<String, String>
        /** Said before a temperature below zero. */
        val minus: String
    }

    /**
     * The rules for a pack in [language]: Tamil's own, or [SpelledRules]
     * ([alphabet]: the model's characters, for the month names). Null for a
     * language without number words: numbers are then left out, as before L1.
     */
    fun rulesFor(language: String?, alphabet: Set<Char> = emptySet()): Rules? {
        val code = language?.substringBefore('-')?.lowercase() ?: return null
        if (code == "ta") return TamilRules
        return SpelledRules.create(code, alphabet)
    }

    /**
     * A digit in any script an Indian pack may meet: ASCII, Devanagari,
     * Bengali-Assamese, Gurmukhi, Gujarati, Odia, Tamil, Telugu, Kannada,
     * Malayalam ("२५" is 25 as much as "25" is).
     */
    private const val DIGITS = "0-9०-९০-৯੦-੯૦-૯୦-୯௦-௯౦-౯೦-೯൦-൯"
    private const val D = "[$DIGITS]"
    private val isoDate = Regex("(?<![$DIGITS])([0-9]{4})-([0-9]{1,2})-([0-9]{1,2})(?![$DIGITS])")
    private val dayFirstDate = Regex("(?<![$DIGITS])([0-9]{1,2})([/.-])([0-9]{1,2})\\2([0-9]{4})(?![$DIGITS])")
    private val clock = Regex(
        "(?<![$DIGITS:.])([0-9]{1,2})(?::([0-9]{2})|\\.([0-9]{2})(?=\\s*(?:மணி|[AaPp]\\.?[Mm]\\b)))(?![$DIGITS:])" +
            "(?:\\s*([AaPp])\\.?[Mm]\\.?(?![A-Za-z]))?",
    )
    private val codeAfterWord = Regex("(?i)\\b(OTP|PIN|CVV|code|குறியீடு)(\\s*(?:is|:|-)?\\s*)($D{3,12})(?![$DIGITS])")
    /** "98765 43210", "+91 98765-43210": an Indian mobile number as people write it. */
    private val phone = Regex("(?<![$DIGITS])([6-9]$D{4})[ -]($D{5})(?![$DIGITS])")

    /**
     * An amount with its scale: "₹500 करोड़", "₹1.5 लाख", "₹2 crore". The
     * rupee word belongs after the scale, and "1.5" is a decimal here, not
     * one rupee fifty paise. Whole words only: with a case ending the word
     * order is another, and the number is read as before.
     */
    private val scaleWords = listOf(
        "हज़ार", "हजार", "लाख", "करोड़", "करोड", "अरब", "कोटी", "अब्ज", "હજાર", "લાખ", "કરોડ", "અબજ", "ਹਜ਼ਾਰ", "ਲੱਖ", "ਕਰੋੜ",
        "হাজার", "লাখ", "লক্ষ", "কোটি", "হাজাৰ", "ହଜାର", "ଲକ୍ଷ", "କୋଟି", "వేలు", "వేల", "లక్ష", "లక్షలు", "లక్షల", "కోటి", "కోట్లు", "కోట్ల",
        "ಸಾವಿರ", "ಲಕ್ಷ", "ಕೋಟಿ", "ആയിരം", "ലക്ഷം", "കോടി", "ஆயிரம்", "லட்சம்", "இலட்சம்", "கோடி",
        "thousand", "lakhs", "lakh", "crores", "crore", "million", "billion",
    ).map { Normalizer.normalize(it, Normalizer.Form.NFC) }.sortedByDescending { it.length }
    // Up to two: "₹1.5 लाख करोड़" is how budgets are written.
    private fun oneScale() = "(?:" + scaleWords.joinToString("|") + ")"
    private val scaledRupees = Regex("₹($D+(?:,$D{2,3})*(?:\\.$D{1,4})?)\\s*(${oneScale()}(?:\\s+${oneScale()})?)(?![\\p{L}\\p{M}])")

    /** Units for a language without its own words: the English word, said by [EnglishWords] ("5 km" → "पाँच किलोमीटर"). */
    private val englishUnits = mapOf(
        "km" to "kilometre", "m" to "metre", "cm" to "centimetre", "mm" to "millimetre", "kg" to "kilogram", "g" to "gram",
        "mg" to "milligram", "L" to "litre", "l" to "litre", "ml" to "millilitre", "mL" to "millilitre",
        "°C" to "degree celsius", "°F" to "degree fahrenheit",
    )

    private val rupeeWords = Regex("\\b(?:Rs\\.?|INR|₹)\\s*(?=$D)")

    /**
     * Zero-width joiners only shape the letter before them; a model without
     * them loses nothing when they're dropped, but a space in their place
     * would split the word in two.
     */
    private val joiners = setOf('\u200C', '\u200D')
    private val latin = Regex("(?:[A-Za-z]\\.){2,}|[A-Za-z][A-Za-zÀ-ɏ'’]*")
    private val numeric = Regex("(₹?)($D+(?:,$D{2,3})*)(?:\\.($D{1,4}))?(%?)")
    private val digitRun = Regex("$D+")
    private val spaces = Regex("\\s+")
    private val spaceBeforeMark = Regex(" ([.!?,;:])")

    fun prepare(raw: CharSequence, config: IndicTinyConfig, rules: Rules?, english: EnglishWords? = null): String {
        var text = Normalizer.normalize(raw, Normalizer.Form.NFC)
        if (rules != null) {
            text = dates(text, rules)
            text = times(text, rules)
            // "OTP 482913" is a code: one digit at a time (the number step reads each).
            text = codeAfterWord.replace(text) { m -> m.groupValues[1] + m.groupValues[2] + m.groupValues[3].toCharArray().joinToString(" ") }
            // One digit at a time, like every number too long to be a quantity.
            text = phone.replace(text, "$1$2")
            text = rupeeWords.replace(text, "₹")
            text = scaledRupees.replace(text) { m -> "${m.groupValues[1]} ${m.groupValues[2]} ${rules.rupees} " }
            text = units(text, rules.units.ifEmpty { if (english != null) englishUnits else emptyMap() }, rules.minus)
            text = english(text, rules, english)
            text = numbers(text, rules)
        }
        val sb = StringBuilder(text.length)
        for (c in text) {
            when {
                c in config.alphabet -> sb.append(c)
                // A joiner, or a mark the model has no id for (a nukta:
                // "ज़" → "ज"): the letter stays one word, said without it.
                c in joiners || Character.getType(c) == Character.NON_SPACING_MARK.toInt() -> Unit
                else -> sb.append(' ')
            }
        }
        // Punctuation left alone once the words around it were dropped (the
        // ":" and "." of a web address) would only add pauses: a "word" needs
        // a letter.
        return spaces.split(sb.trim()).filter { w -> w.any { it.isLetter() } }.joinToString(" ")
    }

    private fun daysIn(month: Int, year: Int): Int = when (month) {
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    private fun date(day: Int, month: Int, year: Int, rules: Rules): String? =
        if (year in 1000..2999 && month in 1..12 && day in 1..daysIn(month, year)) {
            " ${rules.cardinal(day)} ${rules.months[month - 1]} ${rules.integer(year, 4)} "
        } else null

    private fun dates(text: String, rules: Rules): String {
        if (rules.months.size != 12) return text
        val iso = isoDate.replace(text) { m ->
            val (y, mo, d) = m.destructured
            date(d.toInt(), mo.toInt(), y.toInt(), rules) ?: m.value
        }
        return dayFirstDate.replace(iso) { m ->
            val (d, _, mo, y) = m.destructured
            date(d.toInt(), mo.toInt(), y.toInt(), rules) ?: m.value
        }
    }

    private fun times(text: String, rules: Rules): String {
        val hour = rules.hour
        val minute = rules.minute
        if (hour == null || minute == null) {
            // No clock words yet: "10:30" as "ten thirty", without the colon
            // (which would make a pause), and "10:00" as "ten".
            return clock.replace(text) { m ->
                val h = m.groupValues[1].toInt()
                val min = (m.groupValues[2].ifEmpty { m.groupValues[3] }).toInt()
                if (min > 59 || h > 23) m.value
                // AM/PM stays, for the English step to spell: "10:30 PM" isn't 10:30 in the morning.
                else " ${rules.cardinal(h)}${if (min == 0) "" else " " + rules.cardinal(min)} " +
                    m.groupValues[4].uppercase().let { if (it.isEmpty()) "" else it + "M " }
            }
        }
        return times(text, rules, hour, minute)
    }

    private fun times(text: String, rules: Rules, hourWord: String, minuteWord: String): String = clock.replace(text) { m ->
        val h = m.groupValues[1].toInt()
        val min = (m.groupValues[2].ifEmpty { m.groupValues[3] }).toInt()
        val ampm = m.groupValues[4].lowercase()
        val twelve = ampm.isNotEmpty()
        if (min > 59 || h > 23 || (twelve && h !in 1..12)) return@replace m.value
        val rest = text.substring(m.range.last + 1).trimStart()
        val part = if (twelve) rules.dayPart(h, ampm == "p") else null
        val spoken = if (rest.startsWith(hourWord)) {
            // "10:30 மணிக்கு": the hour word follows already → "பத்து முப்பது மணிக்கு".
            if (min == 0) rules.cardinal(h) else "${rules.cardinal(h)} ${rules.cardinal(min)}"
        } else if (min == 0) {
            "${rules.cardinal(h)} $hourWord"
        } else {
            "${rules.cardinal(h)} $hourWord ${rules.cardinal(min)} $minuteWord"
        }
        " ${listOfNotNull(part, spoken).joinToString(" ")} "
    }

    // The longest symbols first, so "mm" isn't read as "m" + "m".
    private val unitCache = HashMap<Map<String, String>, Regex>()

    private fun units(text: String, units: Map<String, String>, minusWord: String): String {
        if (units.isEmpty()) return text
        val pattern = synchronized(unitCache) {
            unitCache.getOrPut(units) {
                val symbols = units.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
                Regex("(?<![${DIGITS}A-Za-z])(-?)($D+(?:,$D{2,3})*(?:\\.$D{1,4})?)\\s*($symbols)(?![A-Za-z²0-9])")
            }
        }
        return pattern.replace(text) { m ->
            val (sign, number, symbol) = m.destructured
            val word = units.getValue(symbol)
            // Below zero only for temperatures; "-5 kg" keeps its dash (a pause).
            val minus = if (sign.isNotEmpty() && symbol.startsWith("°") && minusWord.isNotEmpty()) "$minusWord " else sign
            " $minus$number $word "
        }
    }

    private fun english(text: String, rules: Rules, english: EnglishWords?): String = latin.replace(text) { m ->
        val word = m.value
        // A Tamil case ending joined with a hyphen ("SBI-யில்", "WhatsApp-ல்")
        // stays joined to the word it belongs to.
        val after = if (text.getOrNull(m.range.last + 1) == '-') "" else " "
        val lower = word.lowercase()
        val letters = word.filter { it != '.' }
        val known = rules.loanwords[lower]
            ?: lower.takeIf { it.length > 3 && it.endsWith('s') }?.let { rules.loanwords[it.dropLast(1)] }
        when {
            known != null -> " $known$after"
            // "U.P.S.C.", "e.g.": letters with dots are always spelled.
            word.contains('.') -> " " + spell(letters.uppercase(), rules, english) + after
            // With a pronouncer: "SBI" and grade "A" by letter; "NASA", "NEWS" and all other words as words.
            english != null -> {
                val initials = letters.all { it in 'A'..'Z' } && EnglishWords.isInitials(letters)
                val spoken = if (initials) spell(letters, rules, english) else english.say(word.replace('’', '\'').trimEnd('\''))
                if (spoken.isNullOrEmpty()) " " else " $spoken$after"
            }
            // Capitals: "SBI", "OTP", "4G", grade "A". Longer runs are words in capitals, not initials.
            letters.length in 1..6 && letters.all { it in 'A'..'Z' } -> " " + spell(letters, rules, null) + after
            // No pronouncer (eSpeak NG missing from this build or its data unreadable): skipped.
            else -> " "
        }
    }

    private fun spell(capitals: String, rules: Rules, english: EnglishWords?): String =
        english?.spell(capitals, rules.letters) ?: capitals.mapNotNull { rules.letters[it] }.joinToString(" ")

    private fun numbers(text: String, rules: Rules): String {
        val words = numeric.replace(text) { m ->
            val (rupee, body, fraction, percent) = m.destructured
            val integer = ascii(body).replace(",", "")
            val value = integer.toIntOrNull()
            if (value == null || integer.length > 9 || (integer.length > 1 && integer[0] == '0' && rupee.isEmpty() && fraction.isEmpty() && percent.isEmpty())) {
                // Too long for words (a phone number, an id), or a leading zero
                // ("044", "007": never a quantity): digit by digit.
                return@replace " " + integer.map { rules.cardinal(it - '0') }.joinToString(" ") + " "
            }
            val frac = ascii(fraction)
            val spoken = if (rupee.isNotEmpty()) {
                val paise = if (frac.isEmpty()) 0 else frac.padEnd(2, '0').take(2).toInt()
                listOfNotNull(
                    (rules.cardinal(value) + " " + rules.rupees).takeIf { value > 0 || paise == 0 },
                    (rules.cardinal(paise) + " " + rules.paise).takeIf { paise > 0 },
                ).joinToString(" ")
            } else buildString {
                val sayPercent = percent.isNotEmpty() && rules.percent.isNotEmpty()
                if (sayPercent && rules.percentFirst) append(rules.percent).append(" ")
                // A plain number, as written ("1947"); with commas or a decimal part, the cardinal.
                append(if (frac.isEmpty() && !body.contains(',')) rules.integer(value, integer.length) else rules.cardinal(value))
                if (frac.isNotEmpty()) append(" ").append(rules.point).append(" ").append(frac.map { rules.cardinal(it - '0') }.joinToString(" "))
                if (sayPercent && !rules.percentFirst) append(" ").append(rules.percent)
            }
            " $spoken "
        }
        // Anything with digits the pattern didn't take: digit by digit.
        val rest = digitRun.replace(words) { d -> " " + ascii(d.value).map { rules.cardinal(it - '0') }.joinToString(" ") + " " }
        // " ." left by a replacement back to "." (the model pauses on the mark, not the space).
        return spaceBeforeMark.replace(spaces.replace(rest, " "), "$1")
    }

    /** Any script's digits as ASCII ("२५" → "25"); everything else unchanged. */
    private fun ascii(s: String): String =
        s.map { c -> Character.digit(c, 10).let { if (it >= 0) '0' + it else c } }.joinToString("")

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
