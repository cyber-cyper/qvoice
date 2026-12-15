/* GPL-3.0-or-later. Private explicit calendar/clock grammar; no locale guessing. */
package com.riniso.qvoice.research.indic
internal object TamilCalendarFrontend {
    private val date = Regex("([0-9]{4})-([0-9]{2})-([0-9]{2})([.!?]?)")
    private val clock = Regex("([0-9]{2}):([0-9]{2})([.!?]?)")
    private val months = "ஜனவரி பிப்ரவரி மார்ச் ஏப்ரல் மே ஜூன் ஜூலை ஆகஸ்ட் செப்டம்பர் அக்டோபர் நவம்பர் டிசம்பர்".split(' ')
    private fun leap(y: Int) = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
    /** Return null for the original quantity grammar. Invalid calendar tokens fail closed. */
    fun expand(word: String, previous: String, next: String): String? {
        date.matchEntire(word)?.let { m ->
            val (yy, mm, dd, punct) = m.destructured
            val y = yy.toInt(); val month = mm.toInt(); val day = dd.toInt()
            require(y in 1900..2099 && month in 1..12) { "Date outside supported Gregorian range" }
            val days = when (month) { 2 -> if (leap(y)) 29 else 28; 4, 6, 9, 11 -> 30; else -> 31 }
            require(day in 1..days) { "Invalid Gregorian date" }
            return "${TamilNumberFrontend.cardinal(day)} ${months[month-1]} ${TamilNumberFrontend.cardinal(y)}$punct"
        }
        clock.matchEntire(word)?.let { m ->
            require(previous == "நேரம்") { "Prefix 24-hour clock with நேரம்" }
            require(!next.startsWith("மணி") && !next.startsWith("நிமிடம்")) { "Duplicate clock unit" }
            val (hh, mm, punct) = m.destructured
            val h=hh.toInt();val min=mm.toInt()
            require(h in 0..23 && min in 0..59) { "Invalid 24-hour clock" }
            return "${TamilNumberFrontend.cardinal(h)} மணி ${TamilNumberFrontend.cardinal(min)} நிமிடம்$punct"
        }
        return null
    }
}

internal object TamilCalendarFixture {
    const val TEXT="தேதி 2026-12-14. நேரம் 09:05. பின்னர் நேரம் 18:30."
    const val EXPECTED="தேதி பதினான்கு டிசம்பர் இரண்டாயிரத்து இருபத்து ஆறு. நேரம் ஒன்பது மணி ஐந்து நிமிடம். பின்னர் நேரம் பதினெட்டு மணி முப்பது நிமிடம்."
    val rejected=listOf("1900-02-29", "2026-02-29", "2026-04-31", "2026-13-01", "2026-00-01", "2026-01-00", "1899-12-31", "2100-01-01", "2026-2-01", "14/12/2026", "10:30", "நேரம் 24:00", "நேரம் 09:60", "நேரம் 9:05", "நேரம் 09:05 மணி", "நேரம் 09:05 PM", "2026-12-14 09:05", "5 2026-12-14", "2026-12-14 5", "௨௦௨௬-12-14", "நேரம் ௦௯:௦௫", "2026-12-14T09:05", "நேரம் 09:05:00")
}
