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
 *    English word is skipped for now (reading it with an English voice inside
 *    the same sentence is roadmap R8);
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
 */
object IndicText {

    /** What a language needs beyond its characters. Only Tamil so far: other packs read digits digit by digit and skip English. */
    interface Rules {
        fun cardinal(n: Int): String
        val rupees: String
        val paise: String
        val percent: String
        val point: String
        /** January..December. */
        val months: List<String>
        val hour: String
        val minute: String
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

    fun rulesFor(language: String?): Rules? = when (language?.substringBefore('-')?.lowercase()) {
        "ta" -> TamilRules
        else -> null
    }

    private const val D = "[0-9௦-௯]"
    private val isoDate = Regex("(?<![0-9௦-௯])([0-9]{4})-([0-9]{1,2})-([0-9]{1,2})(?![0-9௦-௯])")
    private val dayFirstDate = Regex("(?<![0-9௦-௯])([0-9]{1,2})([/.-])([0-9]{1,2})\\2([0-9]{4})(?![0-9௦-௯])")
    private val clock = Regex(
        "(?<![0-9௦-௯:.])([0-9]{1,2})(?::([0-9]{2})|\\.([0-9]{2})(?=\\s*(?:மணி|[AaPp]\\.?[Mm]\\b)))(?![0-9௦-௯:])" +
            "(?:\\s*([AaPp])\\.?[Mm]\\.?(?![A-Za-z]))?",
    )
    private val codeAfterWord = Regex("(?i)\\b(OTP|PIN|CVV|code|குறியீடு)(\\s*(?:is|:|-)?\\s*)([0-9௦-௯]{3,12})(?![0-9௦-௯])")
    private val rupeeWords = Regex("\\b(?:Rs\\.?|INR|₹)\\s*(?=[0-9௦-௯])")
    private val latin = Regex("(?:[A-Za-z]\\.){2,}|[A-Za-z][A-Za-z']*")
    private val numeric = Regex("(₹?)($D+(?:,$D{2,3})*)(?:\\.($D{1,4}))?(%?)")
    private val digitRun = Regex("$D+")
    private val spaces = Regex("\\s+")
    private val spaceBeforeMark = Regex(" ([.!?,;:])")

    fun prepare(raw: CharSequence, config: IndicTinyConfig, rules: Rules?): String {
        var text = Normalizer.normalize(raw, Normalizer.Form.NFC)
        if (rules != null) {
            text = dates(text, rules)
            text = times(text, rules)
            // "OTP 482913" is a code: one digit at a time (the number step reads each).
            text = codeAfterWord.replace(text) { m -> m.groupValues[1] + m.groupValues[2] + m.groupValues[3].toCharArray().joinToString(" ") }
            text = rupeeWords.replace(text, "₹")
            text = units(text, rules)
            text = english(text, rules)
            text = numbers(text, rules)
        }
        val sb = StringBuilder(text.length)
        for (c in text) sb.append(if (c in config.alphabet) c else ' ')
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
            " ${rules.cardinal(day)} ${rules.months[month - 1]} ${rules.cardinal(year)} "
        } else null

    private fun dates(text: String, rules: Rules): String {
        val iso = isoDate.replace(text) { m ->
            val (y, mo, d) = m.destructured
            date(d.toInt(), mo.toInt(), y.toInt(), rules) ?: m.value
        }
        return dayFirstDate.replace(iso) { m ->
            val (d, _, mo, y) = m.destructured
            date(d.toInt(), mo.toInt(), y.toInt(), rules) ?: m.value
        }
    }

    private fun times(text: String, rules: Rules): String = clock.replace(text) { m ->
        val h = m.groupValues[1].toInt()
        val min = (m.groupValues[2].ifEmpty { m.groupValues[3] }).toInt()
        val ampm = m.groupValues[4].lowercase()
        val twelve = ampm.isNotEmpty()
        if (min > 59 || h > 23 || (twelve && h !in 1..12)) return@replace m.value
        val rest = text.substring(m.range.last + 1).trimStart()
        val part = if (twelve) rules.dayPart(h, ampm == "p") else null
        val spoken = if (rest.startsWith(rules.hour)) {
            // "10:30 மணிக்கு": the hour word follows already → "பத்து முப்பது மணிக்கு".
            if (min == 0) rules.cardinal(h) else "${rules.cardinal(h)} ${rules.cardinal(min)}"
        } else if (min == 0) {
            "${rules.cardinal(h)} ${rules.hour}"
        } else {
            "${rules.cardinal(h)} ${rules.hour} ${rules.cardinal(min)} ${rules.minute}"
        }
        " ${listOfNotNull(part, spoken).joinToString(" ")} "
    }

    // The longest symbols first, so "mm" isn't read as "m" + "m".
    private val unitCache = HashMap<Rules, Regex>()

    private fun units(text: String, rules: Rules): String {
        val pattern = synchronized(unitCache) {
            unitCache.getOrPut(rules) {
                val symbols = rules.units.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
                Regex("(?<![0-9௦-௯A-Za-z])(-?)($D+(?:,$D{2,3})*(?:\\.$D{1,4})?)\\s*($symbols)(?![A-Za-z²0-9])")
            }
        }
        return pattern.replace(text) { m ->
            val (sign, number, symbol) = m.destructured
            val word = rules.units.getValue(symbol)
            // Below zero only for temperatures; "-5 kg" keeps its dash (a pause).
            val minus = if (sign.isNotEmpty() && symbol.startsWith("°")) rules.minus + " " else sign
            " $minus$number $word "
        }
    }

    private fun english(text: String, rules: Rules): String = latin.replace(text) { m ->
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
            word.contains('.') -> " " + spell(letters.uppercase(), rules) + after
            // Capitals: "SBI", "OTP", "4G", grade "A". Longer runs are words in capitals, not initials.
            letters.length in 1..6 && letters.all { it in 'A'..'Z' } -> " " + spell(letters, rules) + after
            // Any other English word: skipped until roadmap R8 reads it with an English voice.
            else -> " "
        }
    }

    private fun spell(capitals: String, rules: Rules): String =
        capitals.mapNotNull { rules.letters[it] }.joinToString(" ")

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
                append(rules.cardinal(value))
                if (frac.isNotEmpty()) append(" ").append(rules.point).append(" ").append(frac.map { rules.cardinal(it - '0') }.joinToString(" "))
                if (percent.isNotEmpty()) append(" ").append(rules.percent)
            }
            " $spoken "
        }
        // Anything with digits the pattern didn't take: digit by digit.
        val rest = digitRun.replace(words) { d -> " " + ascii(d.value).map { rules.cardinal(it - '0') }.joinToString(" ") + " " }
        // " ." left by a replacement back to "." (the model pauses on the mark, not the space).
        return spaceBeforeMark.replace(spaces.replace(rest, " "), "$1")
    }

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
