package com.riniso.qvoice.engine.indic

import java.text.Normalizer

/**
 * Text for the Indian English voice (slice 56, D-072), which reads plain
 * Latin letters: figures, dates, money, abbreviations and initials become
 * words, the way its publisher prepared the text it learned from
 * (textnorm/en.py of Indic Tiny TTS, MIT, © 2026 Sulabh Katiyar; its letter
 * names and number style are followed, EnglishTextTest compares with its
 * output). Different on purpose:
 * - a plain 123456 is "one lakh twenty three thousand…", as India counts;
 *   only 123,456 with Western commas is read the Western way;
 * - "-5" is "minus five", "10-15" is "ten to fifteen", phone numbers and
 *   codes are always read digit by digit.
 * Like [IndicText] it never refuses text: what it can't read is left out.
 */
object EnglishText {

    // ---- Numbers ----

    private val ones = ("zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen " +
        "sixteen seventeen eighteen nineteen").split(' ')
    private val tens = "- - twenty thirty forty fifty sixty seventy eighty ninety".split(' ')

    /** [n] in words, with lakh and crore ([indian]) or million and billion. */
    internal fun cardinal(n: Long, indian: Boolean = true): String {
        if (n < 20) return ones[n.toInt()]
        if (n < 100) return tens[(n / 10).toInt()] + if (n % 10 == 0L) "" else " " + ones[(n % 10).toInt()]
        val scales = if (indian) listOf(10_000_000L to "crore", 100_000L to "lakh", 1_000L to "thousand", 100L to "hundred")
        else listOf(1_000_000_000L to "billion", 1_000_000L to "million", 1_000L to "thousand", 100L to "hundred")
        val (size, name) = scales.first { n >= it.first }
        return cardinal(n / size, indian) + " " + name + if (n % size == 0L) "" else " " + cardinal(n % size, indian)
    }

    /** A plain four-digit number as a year is said: "nineteen forty seven", "two thousand five", "fifteen hundred". */
    internal fun year(n: Int): String = when {
        n !in 1100..2099 || n in 2000..2009 -> cardinal(n.toLong())
        n % 100 == 0 -> cardinal(n / 100L) + " hundred"
        else -> cardinal(n / 100L) + " " + (if (n % 100 < 10) "oh " else "") + cardinal(n % 100L)
    }

    private val irregularOrdinals = mapOf(
        "one" to "first", "two" to "second", "three" to "third", "five" to "fifth", "eight" to "eighth", "nine" to "ninth", "twelve" to "twelfth",
    )

    internal fun ordinal(n: Long): String {
        val words = cardinal(n)
        val last = words.substringAfterLast(' ')
        val end = irregularOrdinals[last] ?: if (last.endsWith("y")) last.dropLast(1) + "ieth" else last + "th"
        return words.dropLast(last.length) + end
    }

    private fun digits(s: String): String = s.map { Character.digit(it, 10) }.filter { it >= 0 }.map { ones[it] }.joinToString(" ")

    /** "1,50,000", "1,500.25", "007", "1947": any written amount. */
    private fun number(written: String, asYear: Boolean = false): String {
        val whole = written.substringBefore('.')
        val fraction = written.substringAfter('.', "")
        val plain = whole.replace(",", "")
        if (plain.length > 12 || (plain.length > 1 && plain[0] == '0' && fraction.isEmpty())) return digits(plain)
        val n = plain.toLong()
        // 1,234,567 is Western grouping; 12,34,567 and no commas are Indian. 1,500 is the same in both.
        val western = whole.count { it == ',' } > 0 && whole.split(',').drop(1).all { it.length == 3 } && n >= 100_000
        val words = if (asYear && fraction.isEmpty() && whole.length == 4) year(n.toInt()) else cardinal(n, indian = !western)
        return if (fraction.isEmpty()) words else words + " point " + digits(fraction)
    }

    private fun plural(written: String, word: String): String =
        number(written) + " " + if (written == "1") word else if (word == "foot") "feet" else if (word == "inch") "inches" else word + "s"

    // ---- Patterns ----

    private const val N = "\\d+(?:,\\d{2,3})*(?:\\.\\d+)?"
    private const val START = "(?<![\\w.,])"

    private val months = "January February March April May June July August September October November December".split(' ')
    private val isoDate = Regex("(?<!\\d)(\\d{4})-(\\d{1,2})-(\\d{1,2})(?!\\d)")
    private val dayFirst = Regex("(?<!\\d)(\\d{1,2})([/.-])(\\d{1,2})\\2(\\d{4})(?!\\d)")
    private val clock = Regex("(?<![\\d:.])(\\d{1,2})(?::(\\d{2})(?::\\d{2})?|\\.(\\d{2})(?=\\s*[AaPp]\\.?[Mm]\\b))?(?![\\d:])(?:\\s*([AaPp])\\.?[Mm]\\b\\.?)?")

    private val email = Regex("(?<![\\w.@])[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+")
    private val url = Regex(
        "(?<![\\w@])(?:(?i:https?://|www\\.)\\S+|(?:[A-Za-z0-9-]+\\.)+(?:com|org|net|in|gov|edu|co|io|info|ai|uk|app|dev)(?![A-Za-z0-9-])(?:/\\S*)?)",
    )
    private val urlParts = mapOf('.' to "dot", '/' to "slash", '@' to "at", '_' to "underscore", '-' to "dash")

    private val phone = Regex("(?<![\\w,.])(\\+?)(\\d{1,3}[ -]?[6-9]\\d{4}[ -]?\\d{5}|[6-9]\\d{4}[ -]\\d{5}|0\\d{2,4}[ -]\\d{6,8}|\\d{10,})(?![\\d,.]*\\d)")
    private val code = Regex("(?i)\\b(OTP|PIN|CVV|code|pincode)(\\s*(?:is|:|-)?\\s*)(\\d{3,12})(?!\\d)")

    private val money = Regex("(?:(₹|\\b(?:Rs\\b\\.?|INR\\b))|(US\\$|\\$|\\bUSD\\b))\\s*($N)(?:\\s*(lakhs?|crores?|thousand|million|billion)\\b)?(?:/-)?")
    private val percent = Regex("($N)\\s*%")
    private val temperature = Regex("(-?)($N)\\s*°\\s*([CF])?(?![A-Za-z])")
    private val unitWords = mapOf(
        "km/h" to "kilometre", "kmph" to "kilometre", "km" to "kilometre", "kms" to "kilometre", "kg" to "kilogram", "kgs" to "kilogram",
        "cm" to "centimetre", "mm" to "millimetre", "ft" to "foot", "ml" to "millilitre", "mg" to "milligram", "gm" to "gram", "g" to "gram",
        "m" to "metre", "min" to "minute", "mins" to "minute", "hr" to "hour", "hrs" to "hour", "sec" to "second", "secs" to "second",
    )
    private val unit = Regex("$START($N)\\s?(${unitWords.keys.sortedByDescending { it.length }.joinToString("|")})(?![A-Za-z/\\d])")
    private val ordinalMark = Regex("$START(\\d{1,9})(st|nd|rd|th)\\b")
    private val decade = Regex("$START(\\d{2})(\\d)0s\\b")
    private val fractions = mapOf("1/2" to "half", "1/4" to "one quarter", "3/4" to "three quarters", "1/3" to "one third", "2/3" to "two thirds")
    private val fraction = Regex("$START(?:(\\d{1,3}) )?(1/2|1/4|3/4|1/3|2/3)(?![\\d/])")
    private val range = Regex("$START(\\d{1,3})\\s?[-–]\\s?(\\d{1,3})(?![\\d.,-]*\\d)")
    private val minus = Regex("(?<![\\w-])[-−](?=\\d)")
    private val anyNumber = Regex(N)
    private val version = Regex("(?<![\\d.])\\d+(?:\\.\\d+){2,}(?![\\d.]*\\d)")

    // The full stop belongs to the abbreviation; without one, only where nothing else is meant.
    private val abbreviations = listOf(
        "Dr\\.?" to "Doctor", "Mr\\.?" to "Mister", "Mrs\\.?" to "Missus", "Ms\\.?" to "Miz", "Prof\\." to "Professor", "Smt\\.?" to "Shrimati",
        "St\\.(?=\\s+[A-Z])" to "Saint", "St\\." to "Street", "Jr\\." to "Junior", "Sr\\." to "Senior", "Lt\\." to "Lieutenant",
        "Col\\." to "Colonel", "Capt\\." to "Captain", "Gen\\." to "General", "Pvt\\.?" to "Private", "Ltd\\.?" to "Limited",
        "Govt\\.?" to "Government", "No\\.(?=\\s*\\d)" to "number", "no\\.(?=\\s*\\d)" to "number", "etc\\.?" to "et cetera",
        "e\\.g\\.?" to "for example", "i\\.e\\.?" to "that is", "(?:vs\\.?|v/s)" to "versus", "approx\\." to "approximately",
        "Ph\\.? ?D\\.?" to "P H D", "B\\.? ?Tech\\.?" to "B Tech", "M\\.? ?Tech\\.?" to "M Tech", "B\\.? ?Sc\\.?" to "B S C", "M\\.? ?Sc\\.?" to "M S C",
    ).map { (pattern, words) -> Regex("(?<![\\w.])$pattern(?!\\w)") to words }

    // ---- Letters ----

    // The publisher's letter study: these four are misheard as plain capitals.
    private val letterNames = mapOf('W' to "doubleyou", 'U' to "you", 'Y' to "why", 'Q' to "cue")
    private val wholeNames = mapOf("HDFC" to "aitch dee eff see")
    private val roman = mapOf("II" to 2, "III" to 3, "IV" to 4, "VI" to 6, "VII" to 7, "VIII" to 8, "IX" to 9, "XI" to 11, "XII" to 12)

    internal fun spell(letters: String): String =
        wholeNames[letters] ?: letters.map { letterNames[it] ?: it.toString() }.joinToString(" ")

    private val dotted = Regex("(?<![A-Za-z.])(?:[A-Za-z]\\.){2,}(?:[A-Z](?![A-Za-z]))?")
    private val romanAfterName = Regex("(?<=[A-Z][a-z]{1,20} )(${roman.keys.sortedByDescending { it.length }.joinToString("|")})\\b")
    private val capitals = Regex("(?<![A-Za-z'’])([A-Z]{2,})('?s)?(?![A-Za-z])")
    private val word = Regex("[A-Za-z]{2,}")
    private val loneI = Regex("(?<![A-Za-z'’])i(?![A-Za-z.])")

    /** "BREAKING NEWS: RAIN IN DELHI" is loud, not initials: read as ordinary words. */
    private fun unshout(text: String): String {
        val words = word.findAll(text).map { it.value }.toList()
        val loud = words.filter { w -> w.all { it in 'A'..'Z' } }
        if (loud.size < 3 || loud.size < 0.8 * words.size || loud.none { it.length >= 4 && !EnglishWords.isInitials(it) }) return text
        return loneI.replace(text.lowercase(), "I")
    }

    fun prepare(raw: CharSequence, alphabet: Set<Char>): String {
        var t = Normalizer.normalize(raw, Normalizer.Form.NFC).replace("…", ". ").replace(" – ", ", ").replace(" — ", ", ").replace(" - ", ", ")
        t = unshout(t)
        t = email.replace(t) { address(it.value) }
        t = url.replace(t) { address(it.value) }
        t = numbers(t)
        t = letters(t)
        t = t.replace("&", " and ").replace("@", " at ").replace("+", " plus ").replace("=", " equals ").replace("₹", " rupees ")
        val sb = StringBuilder(t.length)
        for (c in t) when {
            c == '\uFE0F' -> Unit
            c in alphabet -> sb.append(c)
            // "Müller", "São": the plain letter.
            c.isLetter() -> Normalizer.normalize(c.toString(), Normalizer.Form.NFD).firstOrNull { it in alphabet }.let { sb.append(it ?: ' ') }
            Character.getType(c) == Character.NON_SPACING_MARK.toInt() -> Unit
            else -> sb.append(' ')
        }
        val words = spaces.split(sb.toString().trim()).filter { w -> w.any { it.isLetter() } || w.all { it in ".,!?;:" } }
        val out = spaceBeforeMark.replace(words.joinToString(" "), "$1").trimStart(' ', '.', ',', '!', '?', ';', ':')
        // "…in the U.S.A.", "etc.": the last full stop also ended the sentence.
        return if (raw.trimEnd().endsWith('.') && out.lastOrNull()?.isLetter() == true) "$out." else out
    }

    private val spaces = Regex("\\s+")
    private val spaceBeforeMark = Regex("\\s+([.!?,;:])")

    private fun address(span: String): String {
        val end = span.trimEnd('.', ',', ';', ':', '!', '?', ')', '"', '\'', '’')
        val tail = span.substring(end.length)
        val body = end.replace(Regex("^(?i)https?://"), "").trimEnd('/')
        val out = StringBuilder()
        for (part in body.split(Regex("(?=[./@_-])|(?<=[./@_-])"))) {
            val said = part.singleOrNull()?.let { urlParts[it] } ?: if (part.equals("www", ignoreCase = true)) spell("WWW") else part.replace(Regex("[^A-Za-z0-9]+"), " ")
            out.append(said).append(' ')
        }
        return " " + out.trim() + tail
    }

    private fun numbers(text: String): String {
        var t = text
        t = phone.replace(t) { m -> (if (m.groupValues[1].isEmpty()) "" else "plus ") + digits(m.groupValues[2]) }
        t = code.replace(t) { m -> m.groupValues[1] + m.groupValues[2] + digits(m.groupValues[3]) }
        t = isoDate.replace(t) { m -> val (y, mo, d) = m.destructured; date(d, mo, y) ?: m.value }
        t = dayFirst.replace(t) { m -> val (d, _, mo, y) = m.destructured; date(d, mo, y) ?: m.value }
        t = clock.replace(t) { m -> time(m) ?: m.value }
        t = version.replace(t) { m -> m.value.split('.').joinToString(" point ") { number(it) } }
        t = money.replace(t) { m -> amount(m.groupValues[1].isNotEmpty(), m.groupValues[3], m.groupValues[4]) }
        t = temperature.replace(t) { m ->
            val (sign, n, scale) = m.destructured
            (if (sign.isEmpty()) "" else "minus ") + plural(n, "degree") + when (scale) { "C" -> " Celsius"; "F" -> " Fahrenheit"; else -> "" }
        }
        t = percent.replace(t) { m -> number(m.groupValues[1]) + " percent" }
        t = unit.replace(t) { m ->
            val (n, symbol) = m.destructured
            plural(n, unitWords.getValue(symbol)) + if (symbol == "km/h" || symbol == "kmph") " per hour" else ""
        }
        t = ordinalMark.replace(t) { m -> ordinal(m.groupValues[1].toLong()) }
        t = decade.replace(t) { m ->
            val ten = m.groupValues[2].toInt()
            if (ten < 2) m.value else number(m.groupValues[1]) + " " + tens[ten].dropLast(1) + "ies"
        }
        t = fraction.replace(t) { m ->
            val (whole, part) = m.destructured
            if (whole.isEmpty()) fractions.getValue(part)
            else number(whole) + " and " + fractions.getValue(part).let { if (it == "half") "a half" else it }
        }
        t = range.replace(t) { m ->
            val (a, b) = m.destructured
            if (a.toInt() < b.toInt()) "${number(a)} to ${number(b)}" else "${number(a)} ${number(b)}"
        }
        t = minus.replace(t, " minus ")
        t = t.replace(Regex("#\\s*(?=\\d)"), "number ")
        t = t.replace(Regex("(?<=\\d)[/–-](?=\\d)"), " ")
        for ((pattern, words) in abbreviations) t = pattern.replace(t, words)
        // Letters and digits written together ("4G", "B2B") are said apart.
        return anyNumber.replace(t) { m -> " " + number(m.value, asYear = true) + " " }
    }

    private fun date(d: String, m: String, y: String): String? {
        val month = m.toInt()
        val day = d.toInt()
        return if (month in 1..12 && day in 1..31 && y.toInt() in 1000..2999) "${ordinal(day.toLong())} ${months[month - 1]} ${year(y.toInt())}" else null
    }

    private fun time(m: MatchResult): String? {
        val h = m.groupValues[1].toInt()
        val minutes = m.groupValues[2].ifEmpty { m.groupValues[3] }
        val half = m.groupValues[4].lowercase()
        if (minutes.isEmpty() && half.isEmpty()) return null
        val min = minutes.ifEmpty { "0" }.toInt()
        if (h > 23 || min > 59 || (half.isNotEmpty() && h !in 1..12)) return null
        val said = cardinal(h.toLong()) + when {
            min == 0 -> if (half.isEmpty()) " o'clock" else ""
            min < 10 -> " oh " + ones[min]
            else -> " " + cardinal(min.toLong())
        }
        // "ay em": the publisher found "a m" heard as "um".
        return said + when (half) { "a" -> " ay em"; "p" -> " pee em"; else -> "" }
    }

    private fun amount(rupees: Boolean, written: String, scale: String): String {
        val unit = if (rupees) "rupee" else "dollar"
        if (scale.isNotEmpty()) return number(written) + " " + scale + " " + unit + "s"
        val whole = written.substringBefore('.')
        val small = written.substringAfter('.', "").padEnd(2, '0').take(2).toInt()
        val zero = whole.all { it == '0' || it == ',' }
        val main = if (zero && small > 0) "" else plural(whole, unit)
        val rest = if (small == 0) "" else cardinal(small.toLong()) + if (rupees) " paise" else if (small == 1) " cent" else " cents"
        return listOf(main, rest).filter { it.isNotEmpty() }.joinToString(" ")
    }

    // "QVoice", "QTune": a letter in front of a name is said as the letter.
    private val letterBeforeName = Regex("(?<![A-Za-z'’])([A-Z])(?=[A-Z][a-z]{2})")

    private fun letters(text: String): String {
        var t = letterBeforeName.replace(text) { m -> spell(m.value) + " " }
        t = dotted.replace(t) { m -> spell(m.value.filter { it != '.' }.uppercase()) }
        t = romanAfterName.replace(t) { m -> cardinal(roman.getValue(m.value).toLong()) }
        return capitals.replace(t) { m ->
            val (caps, ending) = m.destructured
            when {
                EnglishWords.isInitials(caps) || (ending.isNotEmpty() && caps.length <= 3) -> spell(caps) + ending
                // Capitals the model learned as words; anything else in capitals is emphasis.
                caps in spokenAcronyms -> m.value
                else -> caps.lowercase().replaceFirstChar { it.uppercase() } + ending
            }
        }
    }

    // From the publisher's list: how its training text writes them.
    private val spokenAcronyms = setOf(
        "AIDS", "AIIMS", "OK", "SARS", "NABARD", "ISRO", "NASA", "UNESCO", "UNICEF", "FIFA", "OPEC", "SEBI", "NEET", "BHIM", "RERA", "POCSO",
        "NITI", "SWAT", "IGNOU", "PIN", "SIM", "PAN", "VAT", "NATO", "COVID", "ASEAN", "SAARC", "BRICS", "FICCI", "SAIL", "GAIL",
    )
}
