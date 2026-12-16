package com.riniso.qvoice.engine.indic

/**
 * Tamil for [IndicText]. Number words as the publisher's numbers.py says them
 * (MIT; ported from research 32B2C3 and checked against its output); month
 * names, "மணி … நிமிடம்" and the letter names of the research's verified
 * checkpoints (32B3A4Q, 32B3A4V1). The parts of the day and the loanwords are
 * common usage, to be heard by native speakers in the listening test (R6):
 * a correction there is a one-line change here.
 */
object TamilRules : IndicText.Rules {
    private val base = "பூஜ்ஜியம் ஒன்று இரண்டு மூன்று நான்கு ஐந்து ஆறு ஏழு எட்டு ஒன்பது பத்து பதினொன்று பன்னிரண்டு பதின்மூன்று பதினான்கு பதினைந்து பதினாறு பதினேழு பதினெட்டு பத்தொன்பது".split(' ')
    private val tens = "இருபது முப்பது நாற்பது ஐம்பது அறுபது எழுபது எண்பது தொண்ணூறு".split(' ')
    private val tensLink = "இருபத்து முப்பத்து நாற்பத்து ஐம்பத்து அறுபத்து எழுபத்து எண்பத்து தொண்ணூற்று".split(' ')
    private val hundreds = "நூறு இருநூறு முந்நூறு நானூறு ஐநூறு அறுநூறு எழுநூறு எண்ணூறு தொள்ளாயிரம்".split(' ')
    private val hundredsLink = "நூற்று இருநூற்று முந்நூற்று நானூற்று ஐநூற்று அறுநூற்று எழுநூற்று எண்ணூற்று தொள்ளாயிரத்து".split(' ')

    override val rupees = "ரூபாய்"
    override val paise = "பைசா"
    override val percent = "சதவீதம்"
    override val point = "புள்ளி"
    override val months = "ஜனவரி பிப்ரவரி மார்ச் ஏப்ரல் மே ஜூன் ஜூலை ஆகஸ்ட் செப்டம்பர் அக்டோபர் நவம்பர் டிசம்பர்".split(' ')
    override val hour = "மணி"
    override val minute = "நிமிடம்"

    override fun dayPart(hour12: Int, pm: Boolean): String = when {
        !pm && hour12 == 12 -> "நள்ளிரவு"
        !pm && hour12 <= 3 -> "இரவு"
        !pm && hour12 <= 5 -> "அதிகாலை"
        !pm -> "காலை"
        hour12 == 12 || hour12 <= 3 -> "மதியம்"
        hour12 <= 6 -> "மாலை"
        else -> "இரவு"
    }

    override val letters: Map<Char, String> = mapOf(
        'A' to "ஏ", 'B' to "பி", 'C' to "சி", 'D' to "டி", 'E' to "ஈ", 'F' to "எஃப்", 'G' to "ஜி",
        'H' to "எச்", 'I' to "ஐ", 'J' to "ஜே", 'K' to "கே", 'L' to "எல்", 'M' to "எம்", 'N' to "என்",
        'O' to "ஓ", 'P' to "பி", 'Q' to "க்யூ", 'R' to "ஆர்", 'S' to "எஸ்", 'T' to "டி", 'U' to "யு",
        'V' to "வி", 'W' to "டபிள்யூ", 'X' to "எக்ஸ்", 'Y' to "ஒய்", 'Z' to "இசட்",
    )

    /**
     * English words Tamil speakers say as Tamil, in their usual Tamil
     * spelling. The first eight are the research's (32B3A4W); the rest are
     * everyday words of reminders, messages and news. Brand names included
     * because they appear in exactly such text.
     */
    override val loanwords: Map<String, String> = mapOf(
        "budget" to "பட்ஜெட்", "bank" to "பேங்க்", "report" to "ரிப்போர்ட்", "meeting" to "மீட்டிங்",
        "school" to "ஸ்கூல்", "college" to "காலேஜ்", "internet" to "இன்டர்நெட்", "mobile" to "மொபைல்",
        "office" to "ஆபீஸ்", "phone" to "போன்", "email" to "ஈமெயில்", "mail" to "மெயில்", "online" to "ஆன்லைன்",
        "offline" to "ஆஃப்லைன்", "bus" to "பஸ்", "train" to "ட்ரெயின்", "ticket" to "டிக்கெட்",
        "doctor" to "டாக்டர்", "hospital" to "ஹாஸ்பிடல்", "police" to "போலீஸ்", "computer" to "கம்ப்யூட்டர்",
        "laptop" to "லேப்டாப்", "app" to "ஆப்", "video" to "வீடியோ", "photo" to "போட்டோ", "ok" to "ஓகே",
        "okay" to "ஓகே", "sir" to "சார்", "madam" to "மேடம்", "message" to "மெசேஜ்", "password" to "பாஸ்வேர்ட்",
        "link" to "லிங்க்", "class" to "கிளாஸ்", "teacher" to "டீச்சர்", "exam" to "எக்ஸாம்", "result" to "ரிசல்ட்",
        "bill" to "பில்", "shop" to "ஷாப்", "market" to "மார்க்கெட்", "company" to "கம்பெனி", "manager" to "மேனேஜர்",
        "project" to "ப்ராஜெக்ட்", "team" to "டீம்", "time" to "டைம்", "thanks" to "தேங்க்ஸ்", "hello" to "ஹலோ",
        "hi" to "ஹாய்", "please" to "ப்ளீஸ்", "sorry" to "சாரி", "birthday" to "பர்த்டே", "party" to "பார்ட்டி",
        "cake" to "கேக்", "coffee" to "காபி", "tea" to "டீ", "hotel" to "ஹோட்டல்", "room" to "ரூம்", "car" to "கார்",
        "bike" to "பைக்", "auto" to "ஆட்டோ", "petrol" to "பெட்ரோல்", "medicine" to "மெடிசின்", "tablet" to "டேப்லெட்",
        "gym" to "ஜிம்", "walking" to "வாக்கிங்", "alarm" to "அலாரம்", "reminder" to "ரிமைண்டர்", "call" to "கால்",
        "wifi" to "வைஃபை", "charge" to "சார்ஜ்", "charger" to "சார்ஜர்", "battery" to "பேட்டரி", "cinema" to "சினிமா",
        "movie" to "மூவி", "match" to "மேட்ச்", "cricket" to "கிரிக்கெட்", "news" to "நியூஸ்", "court" to "கோர்ட்",
        "government" to "கவர்ன்மென்ட்", "google" to "கூகுள்", "whatsapp" to "வாட்ஸ்அப்", "youtube" to "யூடியூப்",
        "facebook" to "ஃபேஸ்புக்", "instagram" to "இன்ஸ்டாகிராம்", "amazon" to "அமேசான்", "aadhaar" to "ஆதார்",
        "aadhar" to "ஆதார்",
    )

    /** The research's 16 units (32B3A4R), written as people write them, both cases where both are common. */
    override val units: Map<String, String> = mapOf(
        "km" to "கிலோமீட்டர்", "m" to "மீட்டர்", "cm" to "சென்டிமீட்டர்", "mm" to "மில்லிமீட்டர்",
        "kg" to "கிலோகிராம்", "g" to "கிராம்", "mg" to "மில்லிகிராம்", "t" to "டன்",
        "L" to "லிட்டர்", "l" to "லிட்டர்", "mL" to "மில்லிலிட்டர்", "ml" to "மில்லிலிட்டர்",
        "m²" to "சதுர மீட்டர்", "ft²" to "சதுர அடி", "ha" to "ஹெக்டேர்", "acre" to "ஏக்கர்", "acres" to "ஏக்கர்",
        "°C" to "டிகிரி செல்சியஸ்", "°F" to "டிகிரி ஃபாரன்ஹீட்",
    )
    override val minus = "மைனஸ்"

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
