package com.riniso.qvoice.engine.indic

/** How an English word sounds: eSpeak NG's IPA in one of its accents, or null when it can't say. */
fun interface EnglishPronouncer {
    fun ipa(word: String, accent: Accent): String?

    enum class Accent(val voice: String) {
        /** Received Pronunciation. */
        BRITISH("gmw/en-GB-x-rp"),
        AMERICAN("gmw/en-US"),
    }
}

/**
 * English words for one Indian voice (roadmap R8, D-071): pronounced by
 * [pronouncer], written in the script of [language] by [EnglishInScript].
 * Remembers the last words, since the same ones come back within a text.
 */
class EnglishWords(private val language: String, private val pronouncer: EnglishPronouncer) {

    private val cache = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>) = size > CACHED_WORDS
    }

    /** [word] in the language's script; null when it can't be said (the word is then skipped, as before). */
    @Synchronized
    fun say(word: String): String? {
        // "QVoice", "QTune": the letter's name, then the word.
        if (word.length > 3 && word[0] in 'A'..'Z' && word[1] in 'A'..'Z' && word[2] in 'a'..'z' && word[3] in 'a'..'z') {
            return listOfNotNull(letter(word[0]), say(word.substring(1))).joinToString(" ").ifEmpty { null }
        }
        val key = word.lowercase()
        val known = cache.getOrPut(key) {
            val british = pronouncer.ipa(key, EnglishPronouncer.Accent.BRITISH)
            val american = pronouncer.ipa(key, EnglishPronouncer.Accent.AMERICAN)
            if (british == null || american == null) "" else EnglishInScript.write(key, british, american, language).orEmpty()
        }
        return known.ifEmpty { null }
    }

    /**
     * Letters by name, as one word ("SBI" → "एसबीआइ"). [names]: the
     * language's own letter names where it has them (Tamil), said apart.
     */
    fun spell(capitals: String, names: Map<Char, String>): String =
        if (names.isNotEmpty()) capitals.mapNotNull { names[it] }.joinToString(" ")
        else capitals.mapNotNull { letter(it) }.joinToString("")

    // eSpeak NG reads a lone lower-case "a" as the article; the capital is the letter's name.
    @Synchronized
    private fun letter(c: Char): String? = cache.getOrPut("letter $c") {
        val british = pronouncer.ipa(c.toString(), EnglishPronouncer.Accent.BRITISH)
        val american = pronouncer.ipa(c.toString(), EnglishPronouncer.Accent.AMERICAN)
        if (british == null || american == null) "" else EnglishInScript.write("", british, american, language).orEmpty()
    }.ifEmpty { null }

    companion object {
        private const val CACHED_WORDS = 500

        /** Null when [language] has no script table (its English stays skipped). */
        fun create(language: String?, pronouncer: EnglishPronouncer?): EnglishWords? {
            val code = language?.substringBefore('-')?.lowercase() ?: return null
            return if (pronouncer != null && code in EnglishInScript.languages) EnglishWords(code, pronouncer) else null
        }

        /** Capitals of up to three letters are initials ("SBI", "OTP", "UP"), except these. */
        private val shortWords = (
            "PIN SIM PAN RAM ROM VAT THE AND FOR NEW ARE YOU NOT ALL CAR BUS OUT OFF NOW DAY BIG TOP HOT RED MAN WAR " +
                "SUN SEA GAS TAX BAN BAR BOX JOB KEY MAP MAY OLD ONE TWO SIX TEN HAS HAD WAS CAN GET BUY PAY WIN YES HIS HER OUR " +
                "TO IN IS ON OF NO MY WE SO UP BY AT AS BE DO GO IF"
            ).split(' ').toSet()

        /** Longer ones with a vowel are words ("NASA", "NEWS"), except these. */
        private val longInitials = setOf(
            "UPSC", "ICICI", "IRCTC", "CBSE", "ICSE", "NCERT", "IMEI", "UIDAI", "AIADMK", "EPFO",
            "IMPS", "EMIS", "TNPSC", "ITBP", "USSR", "IAEA", "AICTE", "WWE", "USSD", "IFSC",
        )

        /** Whether [capitals] are initials, read letter by letter, or a word. */
        internal fun isInitials(capitals: String): Boolean = when {
            capitals.length <= 3 -> capitals !in shortWords
            capitals in longInitials -> true
            else -> capitals.none { it in "AEIOUY" }
        }
    }
}
