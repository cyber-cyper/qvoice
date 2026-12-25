package com.riniso.qvoice.service

import com.riniso.qvoice.service.ScriptDetector.Script

/**
 * Which language a text that isn't in Latin letters is probably in (D-076).
 *
 * [ScriptDetector] says which writing system a text uses. That settles the
 * language for Tamil or Thai, but Arabic letters write Arabic, Persian, Urdu
 * and Kurdish, and with voices for several of them installed the wrong one
 * would read. Most of these languages have letters the others don't (ٹ is
 * Urdu, ێ Kurdish), and the Devanagari ones have very common little words
 * (है, आहे, छ). Counting those is enough here: it only ranks the languages
 * of one script, and a wrong guess still picks a voice that knows the letters.
 *
 * Latin text gets no guess: letters say too little about it.
 */
object TextLanguage {

    /**
     * @property sure the language whose own letters or words the text has;
     *   null when nothing in it tells the script's languages apart.
     * @property possible every language to consider, likeliest first
     *   ([sure], if any, leads). Empty for Latin and for texts without letters.
     */
    data class Guess(val sure: String?, val possible: List<String>)

    private val NONE = Guess(null, emptyList())

    fun guess(text: CharSequence): Guess {
        val script = ScriptDetector.dominantScript(text) ?: return NONE
        // Any kana makes it Japanese, however many Chinese characters there are.
        if (script == Script.HAN && text.any { it in '\u3041'..'\u30FF' }) return Guess("ja", listOf("ja"))
        val languages = LANGUAGES[script] ?: return NONE
        val sure = if (script == Script.DEVANAGARI) {
            mostly(words(text), WORDS)
        } else {
            // Later rounds hold letters that languages of the earlier ones use too.
            LETTERS[script].orEmpty().firstNotNullOfOrNull { round -> mostly(text.toList(), round) }
        }
        if (sure != null) return Guess(sure, listOf(sure) + (languages - sure))
        // Persian's letters are also Urdu's and Kurdish's: they rule out Arabic, no more.
        if (script == Script.ARABIC && text.any { it in PERSIAN }) return Guess(null, listOf("fa") + (languages - "fa" - "ar") + "ar")
        return Guess(null, languages)
    }

    /** The language most of whose marks are in the text; the first one listed if two are level. */
    private fun <T> mostly(parts: List<T>, marks: Map<String, Set<T>>): String? =
        marks.mapValues { (_, own) -> parts.count { it in own } }.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key

    private fun words(text: CharSequence): List<String> = WORD.findAll(text).map { it.value }.toList()

    // The danda "।" isn't a letter or a mark, so it ends a word.
    private val WORD = Regex("[\\p{L}\\p{M}]+")

    /** Languages by script, most speakers first; only for scripts, not a list of what QVoice has voices for. */
    private val LANGUAGES: Map<Script, List<String>> = mapOf(
        Script.ARABIC to listOf("ar", "ur", "fa", "ckb", "ps", "sd", "ug"),
        Script.DEVANAGARI to listOf("hi", "mr", "ne", "hne", "kok"),
        Script.BENGALI to listOf("bn", "as", "bpy"),
        Script.CYRILLIC to listOf("ru", "uk", "kk", "bg", "sr", "be", "tt", "ky", "mk", "ba", "cv", "nog"),
        Script.GURMUKHI to listOf("pa"),
        Script.GUJARATI to listOf("gu"),
        Script.ORIYA to listOf("or"),
        Script.TAMIL to listOf("ta"),
        Script.TELUGU to listOf("te"),
        Script.KANNADA to listOf("kn"),
        Script.MALAYALAM to listOf("ml"),
        Script.SINHALA to listOf("si"),
        Script.GREEK to listOf("el", "grc"),
        Script.ARMENIAN to listOf("hy", "hyw"),
        Script.GEORGIAN to listOf("ka"),
        Script.HEBREW to listOf("he", "yi"),
        Script.THAI to listOf("th"),
        Script.LAO to listOf("lo"),
        Script.KHMER to listOf("km"),
        Script.MYANMAR to listOf("my", "shn"),
        Script.TIBETAN to listOf("bo"),
        Script.HAN to listOf("zh", "yue", "ja"),
        Script.JAPANESE_KANA to listOf("ja"),
        Script.HANGUL to listOf("ko"),
        Script.ETHIOPIC to listOf("am"),
        Script.CHEROKEE to listOf("chr"),
    )

    private val PERSIAN = "پچژگکی".toSet()

    /** Letters that point to one language of a script, in rounds: the next round counts only if this one finds nothing. */
    private val LETTERS: Map<Script, List<Map<String, Set<Char>>>> = mapOf(
        Script.ARABIC to listOf(
            linkedMapOf(
                // Not ھ, though Urdu needs it: some keyboards type it in Arabic.
                "ur" to "ٹڈڑںےۓہۂ".toSet(),
                // ە is a letter of every second Kurdish word.
                "ckb" to "ێۆڕڵڤە".toSet(),
                "ps" to "ښږځڅېۍټډړڼ".toSet(),
                "sd" to "ڄڃڇڊڍڏڙٺٽٿڀڦڪڻڳڱ".toSet(),
                "ug" to "ڭۇۈۋېە".toSet(),
            ),
        ),
        Script.BENGALI to listOf(mapOf("as" to "ৰৱ".toSet())),
        Script.CYRILLIC to listOf(
            linkedMapOf(
                "uk" to "іїєґ".toSet(),
                "kk" to "әғқңөұүһі".toSet(),
                "sr" to "ђћјљњџ".toSet(),
                "mk" to "ѓќѕј".toSet(),
                "be" to "ўі".toSet(),
                "tt" to "әөүҗңһ".toSet(),
                "ky" to "ңөү".toSet(),
                "ba" to "ҙҫҡғәөүһң".toSet(),
                "cv" to "ӑӗҫӳ".toSet(),
            ),
            mapOf("ru" to "ыэё".toSet()),
            // Russian has ъ too, but hardly a sentence without one of ы, э, ё.
            mapOf("bg" to "ъ".toSet()),
        ),
    )

    /** Everyday words of the Devanagari languages, none of them a word of the languages above it. */
    private val WORDS: Map<String, Set<String>> = linkedMapOf(
        "hi" to "है हैं था थी थे हूँ हूं का की के में से और को ने यह वह नहीं क्या पर".split(' ').toSet(),
        "mr" to "आहे आहेत आणि नाही नाहीत मी झाले झाला झाली करा काय आपण तुम्ही माझे तुमचे येथे".split(' ').toSet(),
        "ne" to "छ छन् छैन र पनि गर्न गर्नुहोस् तपाईं तपाईंको मेरो भएको हुन्छ थियो लागि यो छु".split(' ').toSet(),
        "hne" to "हवय हवंय अउ नइ बर करथे तोर".split(' ').toSet(),
    )

    /**
     * The first language of [guess] that [offered] has: what to look for in
     * the voice library when no installed voice reads the text.
     */
    fun toGet(text: CharSequence, offered: Set<String>): String? = guess(text).possible.firstOrNull { it in offered }
}
