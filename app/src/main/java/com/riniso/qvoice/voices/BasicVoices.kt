package com.riniso.qvoice.voices

/**
 * The Basic voices (roadmap L5, D-070): eSpeak NG's own synthesizer, one
 * robotic but intelligible voice per language, from the eSpeak NG data
 * QVoice already ships. Nothing to download.
 *
 * Opt-in per language (owner's choice, 23 Dec 2026): a Basic voice is a
 * library entry the user adds, like a download that takes no time. Only
 * added languages are offered to Android and apps, so no app that asks
 * "does QVoice speak Tamil?" (RinisoSpeech's Automatic mode, TalkBack) is
 * switched to a robotic voice behind the user's back; and the library
 * offers one only for a language no other voice of this build covers
 * (catalog/BasicCatalogue.kt).
 *
 * An added Basic voice is an ordinary voice folder (D-004): its manifest
 * and one small file, [MODEL_FILE], naming eSpeak NG's voice. Delete works
 * like any voice's, and a language that later gets a better voice keeps
 * the Basic one it has.
 */
object BasicVoices {

    /** The file in a Basic voice's folder that names its eSpeak NG voice ("inc/ur"). */
    const val MODEL_FILE = "espeak-voice.txt"

    const val ID_PREFIX = "espeak-basic-"

    /** eSpeak NG speaks at 22,050 Hz. */
    const val SAMPLE_RATE = 22_050

    /**
     * A language eSpeak NG has a voice for.
     *
     * @property tag the BCP-47 language QVoice offers it as ("ur", "yue").
     * @property identifier eSpeak NG's voice, its file under espeak-ng-data/lang.
     * @property name the language's English name, for the voice's name.
     */
    data class BasicLanguage(val tag: String, val identifier: String, val name: String) {
        val voiceId: String get() = ID_PREFIX + tag
    }

    /**
     * Every language of eSpeak NG 1.52's own voice list (espeak_ListVoices,
     * from the data QVoice ships), one voice each: the language's main voice,
     * not its regional variants (English is the British "gmw/en", Mandarin
     * "sit/cmn" as zh). Left out: the fictional languages eSpeak NG also
     * has (Klingon, Quenya, Sindarin, Pyash, Lang Belta) and its romanised
     * variants (Persian Pinglish, Pinyin, Jyutping). Names follow eSpeak NG's
     * except where it uses an older or longer one (Oriya: Odia; Myanmar
     * (Burmese): Burmese). Generated from the library's list in the sandbox
     * (slice 48); BasicVoicesTest checks every voice file is in the data.
     */
    val LANGUAGES: List<BasicLanguage> = listOf(
        BasicLanguage("af", "gmw/af", "Afrikaans"),
        BasicLanguage("am", "sem/am", "Amharic"),
        BasicLanguage("an", "roa/an", "Aragonese"),
        BasicLanguage("ar", "sem/ar", "Arabic"),
        BasicLanguage("as", "inc/as", "Assamese"),
        BasicLanguage("az", "trk/az", "Azerbaijani"),
        BasicLanguage("ba", "trk/ba", "Bashkir"),
        BasicLanguage("be", "zle/be", "Belarusian"),
        BasicLanguage("bg", "zls/bg", "Bulgarian"),
        BasicLanguage("bn", "inc/bn", "Bengali"),
        BasicLanguage("bpy", "inc/bpy", "Bishnupriya Manipuri"),
        BasicLanguage("bs", "zls/bs", "Bosnian"),
        BasicLanguage("ca", "roa/ca", "Catalan"),
        BasicLanguage("chr", "iro/chr", "Cherokee"),
        BasicLanguage("cs", "zlw/cs", "Czech"),
        BasicLanguage("cv", "trk/cv", "Chuvash"),
        BasicLanguage("cy", "cel/cy", "Welsh"),
        BasicLanguage("da", "gmq/da", "Danish"),
        BasicLanguage("de", "gmw/de", "German"),
        BasicLanguage("el", "grk/el", "Greek"),
        BasicLanguage("en", "gmw/en", "English"),
        BasicLanguage("eo", "art/eo", "Esperanto"),
        BasicLanguage("es", "roa/es", "Spanish"),
        BasicLanguage("et", "urj/et", "Estonian"),
        BasicLanguage("eu", "eu", "Basque"),
        BasicLanguage("fa", "ira/fa", "Persian"),
        BasicLanguage("fi", "urj/fi", "Finnish"),
        BasicLanguage("fr", "roa/fr", "French"),
        BasicLanguage("ga", "cel/ga", "Irish"),
        BasicLanguage("gd", "cel/gd", "Scottish Gaelic"),
        BasicLanguage("gn", "sai/gn", "Guarani"),
        BasicLanguage("grc", "grk/grc", "Ancient Greek"),
        BasicLanguage("gu", "inc/gu", "Gujarati"),
        BasicLanguage("hak", "sit/hak", "Hakka"),
        BasicLanguage("haw", "map/haw", "Hawaiian"),
        BasicLanguage("he", "sem/he", "Hebrew"),
        BasicLanguage("hi", "inc/hi", "Hindi"),
        BasicLanguage("hr", "zls/hr", "Croatian"),
        BasicLanguage("ht", "roa/ht", "Haitian Creole"),
        BasicLanguage("hu", "urj/hu", "Hungarian"),
        BasicLanguage("hy", "ine/hy", "Armenian"),
        BasicLanguage("hyw", "ine/hyw", "Western Armenian"),
        BasicLanguage("ia", "art/ia", "Interlingua"),
        BasicLanguage("id", "poz/id", "Indonesian"),
        BasicLanguage("io", "art/io", "Ido"),
        BasicLanguage("is", "gmq/is", "Icelandic"),
        BasicLanguage("it", "roa/it", "Italian"),
        BasicLanguage("ja", "jpx/ja", "Japanese"),
        BasicLanguage("jbo", "art/jbo", "Lojban"),
        BasicLanguage("ka", "ccs/ka", "Georgian"),
        BasicLanguage("kk", "trk/kk", "Kazakh"),
        BasicLanguage("kl", "esx/kl", "Greenlandic"),
        BasicLanguage("kn", "dra/kn", "Kannada"),
        BasicLanguage("ko", "ko", "Korean"),
        BasicLanguage("kok", "inc/kok", "Konkani"),
        BasicLanguage("ku", "ira/ku", "Kurdish"),
        BasicLanguage("ky", "trk/ky", "Kyrgyz"),
        BasicLanguage("la", "itc/la", "Latin"),
        BasicLanguage("lb", "gmw/lb", "Luxembourgish"),
        BasicLanguage("lfn", "art/lfn", "Lingua Franca Nova"),
        BasicLanguage("lt", "bat/lt", "Lithuanian"),
        BasicLanguage("ltg", "bat/ltg", "Latgalian"),
        BasicLanguage("lv", "bat/lv", "Latvian"),
        BasicLanguage("mi", "poz/mi", "Māori"),
        BasicLanguage("mk", "zls/mk", "Macedonian"),
        BasicLanguage("ml", "dra/ml", "Malayalam"),
        BasicLanguage("mr", "inc/mr", "Marathi"),
        BasicLanguage("ms", "poz/ms", "Malay"),
        BasicLanguage("mt", "sem/mt", "Maltese"),
        BasicLanguage("mto", "miz/mto", "Totontepec Mixe"),
        BasicLanguage("my", "sit/my", "Burmese"),
        BasicLanguage("nb", "gmq/nb", "Norwegian"),
        BasicLanguage("nci", "azc/nci", "Classical Nahuatl"),
        BasicLanguage("ne", "inc/ne", "Nepali"),
        BasicLanguage("nl", "gmw/nl", "Dutch"),
        BasicLanguage("nog", "trk/nog", "Nogai"),
        BasicLanguage("om", "cus/om", "Oromo"),
        BasicLanguage("or", "inc/or", "Odia"),
        BasicLanguage("pa", "inc/pa", "Punjabi"),
        BasicLanguage("pap", "roa/pap", "Papiamento"),
        BasicLanguage("pl", "zlw/pl", "Polish"),
        BasicLanguage("pt", "roa/pt", "Portuguese"),
        BasicLanguage("qu", "qu", "Quechua"),
        BasicLanguage("quc", "myn/quc", "K'iche'"),
        BasicLanguage("ro", "roa/ro", "Romanian"),
        BasicLanguage("ru", "zle/ru", "Russian"),
        BasicLanguage("sd", "inc/sd", "Sindhi"),
        BasicLanguage("shn", "tai/shn", "Shan"),
        BasicLanguage("si", "inc/si", "Sinhala"),
        BasicLanguage("sk", "zlw/sk", "Slovak"),
        BasicLanguage("sl", "zls/sl", "Slovenian"),
        BasicLanguage("smj", "urj/smj", "Lule Saami"),
        BasicLanguage("sq", "ine/sq", "Albanian"),
        BasicLanguage("sr", "zls/sr", "Serbian"),
        BasicLanguage("sv", "gmq/sv", "Swedish"),
        BasicLanguage("sw", "bnt/sw", "Swahili"),
        BasicLanguage("ta", "dra/ta", "Tamil"),
        BasicLanguage("te", "dra/te", "Telugu"),
        BasicLanguage("th", "tai/th", "Thai"),
        BasicLanguage("tk", "trk/tk", "Turkmen"),
        BasicLanguage("tn", "bnt/tn", "Setswana"),
        BasicLanguage("tr", "trk/tr", "Turkish"),
        BasicLanguage("tt", "trk/tt", "Tatar"),
        BasicLanguage("ug", "trk/ug", "Uyghur"),
        BasicLanguage("uk", "zle/uk", "Ukrainian"),
        BasicLanguage("ur", "inc/ur", "Urdu"),
        BasicLanguage("uz", "trk/uz", "Uzbek"),
        BasicLanguage("vi", "aav/vi", "Vietnamese"),
        BasicLanguage("yue", "sit/yue", "Cantonese"),
        BasicLanguage("zh", "sit/cmn", "Chinese"),
    )

    fun find(voiceId: String): BasicLanguage? = LANGUAGES.firstOrNull { it.voiceId == voiceId }

    /**
     * The manifest an added Basic voice gets. Version 1 for every language:
     * the voice changes only with the eSpeak NG data, which comes with the app.
     * LOW quality, so every other voice of a language outranks it as the
     * default; eSpeak NG data is the shared copy, which the engine makes
     * sure is unpacked before it speaks (VoiceStore.prepare).
     */
    fun manifest(language: BasicLanguage): VoiceManifest = VoiceManifest(
        schema = VoiceManifest.CURRENT_SCHEMA,
        id = language.voiceId,
        family = VoiceFamily.ESPEAK,
        displayName = "${language.name} (Basic)",
        version = 1,
        sampleRate = SAMPLE_RATE,
        languages = listOf(language.tag),
        quality = VoiceQuality.LOW,
        files = VoiceFiles(model = MODEL_FILE),
        espeakData = EspeakData.SHARED,
        speakers = listOf(Speaker(sid = 0, key = language.tag, displayName = "Basic", gender = Gender.MALE)),
        defaultSpeakerKey = language.tag,
        license = LicenseInfo(
            name = "GPL-3.0-or-later",
            holder = "eSpeak NG: Jonathan Duddington, Reece H. Dunn and contributors",
            url = "https://github.com/espeak-ng/espeak-ng",
        ),
    )
}
