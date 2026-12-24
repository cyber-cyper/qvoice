package com.riniso.qvoice.engine.indic

import java.text.Normalizer

/**
 * Writes an English word in an Indian script the way it is said in India
 * ("doctor" → "डॉक्टर"), so an Indian voice can say English inside its own language with its
 * own voice (roadmap R8, D-071; owner's choice, 24 Dec 2026).
 *
 * The pronunciation comes from eSpeak NG as IPA, in two accents, because
 * Indian English sits between them:
 * - the vowels and the "t" of Received Pronunciation: "doctor" with a short
 *   o, "password" and "class" with a long a, "mobile" ending in "-bile"
 *   (American gives "dahkter", "pass-", "mobəl", and "meeding" for meeting);
 * - every written "r" of American ("market", "computer"), which RP drops.
 * [merge] combines the two; a [Script] then spells the sounds. Pure text
 * work: no Android, no native code, tested on recorded IPA.
 */
object EnglishInScript {

    // ---- Sounds ----

    /** Vowels, by quality; how each is written differs per script. */
    enum class V { A, AA, I, II, U, UU, E, EE, AE, O, OO, AI, AU, OI }

    sealed interface Sound
    data class Vowel(val v: V, val rColoured: Boolean = false, val neutral: Boolean = false) : Sound
    data class Consonant(val c: String) : Sound

    // IPA → sound, longest symbols first. NEUTRAL marks the unstressed "uh".
    private val vowels = listOf(
        "aɪ" to V.AI, "aʊ" to V.AU, "eɪ" to V.EE, "oʊ" to V.OO, "əʊ" to V.OO, "ɔɪ" to V.OI, "eə" to V.E,
        "iː" to V.II, "uː" to V.UU, "ɑː" to V.AA, "ɔː" to V.O, "oː" to V.O, "ɜː" to V.A, "ɚ" to V.A,
        "ɪ" to V.I, "ᵻ" to V.I, "i" to V.II, "ʊ" to V.U, "u" to V.UU, "ɛ" to V.E, "e" to V.E, "æ" to V.AE, "a" to V.AE,
        "ʌ" to V.A, "ə" to V.A, "ɐ" to V.A, "ɒ" to V.O, "ɑ" to V.AA, "ɔ" to V.O, "o" to V.OO,
    )
    private val consonants = listOf(
        "tʃ" to "ch", "dʒ" to "j", "p" to "p", "b" to "b", "t" to "t", "ɾ" to "t", "d" to "d", "k" to "k", "ɡ" to "g", "g" to "g",
        "m" to "m", "n" to "n", "ŋ" to "ng", "f" to "f", "v" to "v", "θ" to "th", "ð" to "dh", "s" to "s", "z" to "z",
        "ʃ" to "sh", "ʒ" to "zh", "h" to "h", "l" to "l", "ɫ" to "l", "ɹ" to "r", "r" to "r", "w" to "w", "j" to "y", "x" to "k",
    )
    private val languageSwitch = Regex("\\([a-z-]+\\)")

    /** One word's IPA as sounds; anything unknown (stress, length, glottal stop) is left out. */
    internal fun sounds(ipa: String, centring: Boolean): List<Sound> {
        val s = ipa.replace(languageSwitch, "")
        val out = ArrayList<Sound>()
        var i = 0
        while (i < s.length) {
            // RP "near" nˈiə: one vowel before a dropped r. American has "iə" only as two ("India").
            if (centring && s.startsWith("iə", i)) { out += Vowel(V.II); i += 2; continue }
            val vowel = vowels.firstOrNull { s.startsWith(it.first, i) }
            if (vowel != null) {
                val symbol = vowel.first
                out += Vowel(vowel.second, rColoured = symbol == "ɚ" || symbol == "ɜː", neutral = symbol == "ə" || symbol == "ɐ" || symbol == "ɚ")
                i += symbol.length
                continue
            }
            val consonant = consonants.firstOrNull { s.startsWith(it.first, i) }
            if (consonant != null) {
                i += consonant.first.length
                // Syllabic n̩, l̩: a vowel before it.
                if (s.getOrNull(i) == '\u0329') { out += Vowel(V.A, neutral = true); i++ }
                out += Consonant(consonant.second)
                continue
            }
            i++
        }
        return out
    }

    /**
     * RP's sounds with American's r's put back. Lined up vowel by vowel; when
     * the two have a different number of vowels, RP alone, with the r of its
     * "er" vowel.
     */
    internal fun merge(rp: List<Sound>, american: List<Sound>): List<Sound> {
        val a = split(rp)
        val b = split(american)
        val aligned = a.size == b.size
        val out = ArrayList<Sound>()
        for ((n, part) in a.withIndex()) {
            val r = Consonant("r")
            val written = if (aligned) {
                b[n].second.firstOrNull() == r || (n > 0 && b[n].first?.rColoured == true)
            } else part.first?.rColoured == true
            part.first?.let { out += it }
            if (part.first != null && written && part.second.firstOrNull() != r) out += r
            out += part.second
        }
        return out
    }

    /** (vowel, consonants after it) pairs; the first has no vowel: the consonants before any. */
    private fun split(sounds: List<Sound>): List<Pair<Vowel?, List<Consonant>>> {
        val parts = ArrayList<Pair<Vowel?, MutableList<Consonant>>>()
        parts += null to ArrayList()
        for (s in sounds) when (s) {
            is Vowel -> parts += s to ArrayList()
            is Consonant -> parts.last().second += s
        }
        return parts
    }

    // ---- Scripts ----

    /**
     * How a script writes the sounds.
     *
     * @property vowels quality → (letter at the start of a word or after a
     *   vowel, sign after a consonant).
     * @property halant the mark that takes a consonant's own vowel away.
     * @property finalHalant whether a word-final consonant shows it (the
     *   southern scripts and Odia); in the north the final vowel is silent.
     * @property nasal the dot for "ng" and for n and m before a consonant.
     */
    internal class Script(
        val vowels: Map<V, Pair<String, String>>,
        val consonants: Map<String, String>,
        val halant: String,
        val finalHalant: Boolean,
        val nasal: String,
        /** The consonants before which n is written as the dot (then m is too, before p and b). */
        val nasalDot: Set<String>,
        /** The n written before t and d where the dot isn't. */
        val retroflexN: String? = null,
        /** "radio" → "radiyo": the vowels that take a y after i or e. */
        val glide: Set<V> = setOf(V.A, V.AA, V.O, V.OO, V.U, V.UU),
        /** Whether the nasal alone is already "ng" at the end of a word ("মিটিং"); else a g follows it. */
        val nasalIsNg: Boolean = false,
        val tweak: (String) -> String = { it },
    )

    /** "अ:, आ:ा, …" in the order of [V]. */
    private fun v(vararg pairs: String): Map<V, Pair<String, String>> {
        require(pairs.size == V.entries.size)
        return V.entries.zip(pairs.map { it.substringBefore(':') to it.substringAfter(':') }).toMap()
    }

    private val names = listOf("p", "b", "t", "d", "k", "g", "ch", "j", "m", "n", "f", "v", "w", "th", "dh", "s", "z", "sh", "zh", "h", "l", "r", "y")
    private fun c(letters: String): Map<String, String> {
        val l = letters.split(' ')
        require(l.size == names.size) { letters }
        return names.zip(l).toMap()
    }

    private val dotNorth = setOf("t", "d", "ch", "j", "s", "sh")
    // Telugu and Kannada read the dot before s as m ("balams").
    private val dotSouth = setOf("t", "d", "ch", "j")
    private val glideBeforeA = setOf(V.A, V.AA)

    private val devanagariVowels = v("अ:", "आ:ा", "इ:ि", "ई:ी", "उ:ु", "ऊ:ू", "ए:े", "ए:े", "ऐ:ै", "ऑ:ॉ", "ओ:ो", "आइ:ाइ", "आउ:ाउ", "ऑय:ॉय")

    private val scripts: Map<String, Script> = mapOf(
        "hi" to Script(devanagariVowels, c("प ब ट ड क ग च ज म न फ़ व व थ द स ज़ श ज़ ह ल र य"), "्", false, "ं", dotNorth),
        "mr" to Script(
            devanagariVowels + (V.AE to ("ॲ" to "ॅ")),
            c("प ब ट ड क ग च ज म न फ व व थ द स झ श झ ह ल र य"), "्", false, "ं", dotNorth,
        ) { it.replace("ॅं", "ँ") }, // "बँक": the candra and the dot share one sign.
        "gu" to Script(
            v("અ:", "આ:ા", "ઇ:િ", "ઈ:ી", "ઉ:ુ", "ઊ:ૂ", "એ:ે", "એ:ે", "ઍ:ૅ", "ઑ:ૉ", "ઓ:ો", "આઇ:ાઇ", "આઉ:ાઉ", "ઑય:ૉય"),
            c("પ બ ટ ડ ક ગ ચ જ મ ન ફ વ વ થ દ સ ઝ શ ઝ હ લ ર ય"), "્", false, "ં", dotNorth,
        ),
        // Gurmukhi writes clusters without a halant except before ਰ ("ਸਟੇਸ਼ਨ",
        // "ਟ੍ਰੇਨ"), and the nasal as a tippi after a, i and u.
        "pa" to Script(
            v("ਅ:", "ਆ:ਾ", "ਇ:ਿ", "ਈ:ੀ", "ਉ:ੁ", "ਊ:ੂ", "ਏ:ੇ", "ਏ:ੇ", "ਐ:ੈ", "ਆ:ਾ", "ਓ:ੋ", "ਆਈ:ਾਈ", "ਆਊ:ਾਊ", "ਔਇ:ੌਇ"),
            c("ਪ ਬ ਟ ਡ ਕ ਗ ਚ ਜ ਮ ਨ ਫ਼ ਵ ਵ ਥ ਦ ਸ ਜ਼ ਸ਼ ਜ਼ ਹ ਲ ਰ ਯ"), "੍", false, "ਂ", dotNorth, glide = emptySet(),
        ) { w -> w.replace(Regex("੍(?!ਰ)"), "").replace("ਯੂ", "ਿਊ").let { if (it.startsWith("ਿਊ")) "ਯੂ" + it.drop(2) else it }
            .replace(Regex("(?<![ਾੀੂੇੈੋੌਆਈਊਏਐਓਔ])ਂ"), "ੰ") },
        "bn" to bengali("র", "ওয়"),
        "as" to bengali("ৰ", "ৱ"),
        "or" to Script(
            v("ଅ:", "ଆ:ା", "ଇ:ି", "ଈ:ୀ", "ଉ:ୁ", "ଊ:ୂ", "ଏ:େ", "ଏ:େ", "ଆ:୍ୟା", "ଅ:", "ଓ:ୋ", "ଆଇ:ାଇ", "ଆଉ:ାଉ", "ଅୟ:ୟ"),
            c("ପ ବ ଟ ଡ କ ଗ ଚ ଜ ମ ନ ଫ ଭ ୱ ଥ ଦ ସ ଜ ଶ ଜ ହ ଲ ର ୟ"), "୍", true, "ଂ", emptySet(), retroflexN = "ଣ", glide = glideBeforeA, nasalIsNg = true,
        ) { it.replace("୍ୟ୍ୟ", "୍ୟ") },
        "te" to Script(
            v("అ:", "ఆ:ా", "ఇ:ి", "ఈ:ీ", "ఉ:ు", "ఊ:ూ", "ఎ:ె", "ఏ:ే", "యా:్యా", "ఆ:ా", "ఓ:ో", "ఐ:ై", "ఔ:ౌ", "ఆయ్:ాయ్"),
            c("ప బ ట డ క గ చ జ మ న ఫ వ వ థ ద స జ ష జ హ ల ర య"), "్", true, "ం", dotSouth,
        ),
        "kn" to Script(
            v("ಅ:", "ಆ:ಾ", "ಇ:ಿ", "ಈ:ೀ", "ಉ:ು", "ಊ:ೂ", "ಎ:ೆ", "ಏ:ೇ", "ಆ್ಯ:್ಯಾ", "ಆ:ಾ", "ಓ:ೋ", "ಐ:ೈ", "ಔ:ೌ", "ಆಯ್:ಾಯ್"),
            c("ಪ ಬ ಟ ಡ ಕ ಗ ಚ ಜ ಮ ನ ಫ ವ ವ ಥ ದ ಸ ಜ ಶ ಜ ಹ ಲ ರ ಯ"), "್", true, "ಂ", dotSouth,
        ),
        // Malayalam: the English t is alveolar, "റ്റ", after a vowel or s;
        // word-final n, l, r and m have letters of their own.
        "ml" to Script(
            v("അ:", "ആ:ാ", "ഇ:ി", "ഈ:ീ", "ഉ:ു", "ഊ:ൂ", "എ:െ", "ഏ:േ", "ആ:ാ", "ഓ:ോ", "ഓ:ോ", "ഐ:ൈ", "ഔ:ൗ", "ഓയ്:ോയ്"),
            c("പ ബ ട ഡ ക ഗ ച ജ മ ന ഫ വ വ ത ദ സ സ ഷ ഷ ഹ ല ര യ"), "്", true, "ം", emptySet(), retroflexN = "ണ",
        ) { w ->
            w.replace(Regex("(?<=[ാ-ൌൗ])ട|(?<=സ്)ട|(?<=[ക-ഹ])ട(?!്[രല])"), "റ്റ")
                .replace(Regex("ന്(?![ടഡതദയരവമ])"), "ൻ").replace(Regex("ല്(?![യല])"), "ൽ").replace(Regex("ര്(?![യര])"), "ർ")
                .replace(Regex("മ്$"), "ം").replace("ംക", "ങ്ക").replace("മ്ബ", "മ്പ").replace("ണ്ഡ", "ണ്ട")
                // An English r before a vowel is the hard one, except in a cluster ("ട്രേ").
                .replace(Regex("(?<!്)ര(?!്)"), "റ").replace("ർക", "ർക്ക")
        },
        // Tamil has one letter for p/b, t/d and k/g; doubling after a vowel
        // keeps the voiceless ones voiceless ("ஆப்பிள்").
        "ta" to Script(
            v("அ:", "ஆ:ா", "இ:ி", "ஈ:ீ", "உ:ு", "ஊ:ூ", "எ:ெ", "ஏ:ே", "ஆ:ே", "ஆ:ா", "ஓ:ோ", "ஐ:ை", "அவு:வு", "ஆய்:ாய்"),
            c("ப ப ட ட க க ச ஜ ம ன ஃப வ வ த த ஸ ஸ ஷ ஷ ஹ ல ர ய"), "்", true, "ங்", emptySet(), retroflexN = "ண", nasalIsNg = true,
        ) { w -> if (w.startsWith("ன")) "ந" + w.drop(1) else w },
    )

    private fun bengali(r: String, w: String) = Script(
        v("অ:", "আ:া", "ই:ি", "ঈ:ি", "উ:ু", "ঊ:ু", "এ:ে", "এ:ে", "অ্যা:্যা", "অ:", "ও:ো", "আই:াই", "আউ:াউ", "অয়:য়"),
        c("প ব ট ড ক গ চ জ ম ন ফ ভ $w থ দ স জ শ জ হ ল $r য়"), "্", false, "ং", emptySet(), glide = glideBeforeA, nasalIsNg = true,
    ) { s ->
        // "yes" ইয়েস, "computer" কম্পিউটার, "water" ওয়াটার.
        s.replace("্য়ু", "িউ").replace(Regex("^য়ু"), "ইউ").replace(Regex("^য়"), "ইয়")
            .replace(Regex("ওয়(?![া-ৌ])"), "ওয়া").replace(Regex("(?<![্া-ৌ])ৱ(?![া-ৌ্])"), "ৱা").replace("ঈ", "ই").replace("ঊ", "উ")
    }

    val languages: Set<String> get() = scripts.keys

    /** Languages whose own vowel sounds like "o": an English "uh" needs a written a there. */
    private val writtenA = setOf("bn", "as")

    /**
     * Words said in India unlike in either accent, as RP IPA with every "r"
     * in it. Only common ones; one line each to add.
     */
    private val indian = mapOf(
        "police" to "pʊliːs", "hello" to "hɛləʊ", "today" to "tʊdeɪ", "tomorrow" to "tʊmɒɹəʊ", "government" to "ɡʌvəɹmɛnt",
        "camera" to "kæməɹə", "engineer" to "ɪndʒɪnɪəɹ", "tour" to "tuːɹ", "video" to "viːdɪəʊ", "restaurant" to "ɹɛstɒɹɛnt",
        "delhi" to "dɪlliː", "bengaluru" to "bɛŋɡəluːɹuː", "hyderabad" to "haɪdəɹɑːbɑːd", "kolkata" to "kəʊlkɑːtɐ",
        "kilometre" to "kɪləʊmiːtəɹ", "kilogram" to "kɪləʊɡɹɑːm", "gram" to "ɡɹɑːm",
    )
    /** "ticket", "college", "payment": India says the written e where English mumbles it. */
    private fun asWritten(word: String, ipa: String): String = when {
        word.contains(Regex("ets?$")) -> ipa.replace(Regex("ɪt(s?)$"), "ɛt$1")
        word.contains(Regex("[ae]ge[sr]?$")) -> ipa.replace(Regex("ɪdʒ(ɪz|[əɐɚ])?$"), "ɛdʒ$1")
        word.contains(Regex("ents?$")) -> ipa.replace(Regex("ənt(s?)$"), "ɛnt$1")
        word.contains(Regex("[ae]nces?$")) -> ipa.replace(Regex("əns(ɪz)?$"), "ɛns$1")
        else -> ipa
    }

    /**
     * [word] in the script of [language], from [rp] and [american]: eSpeak
     * NG's IPA for it, possibly as several words ("WhatsApp"). Null when the
     * language has no script here or nothing is left to say.
     */
    fun write(word: String, rp: String, american: String, language: String): String? {
        val script = scripts[language] ?: return null
        val lower = word.lowercase()
        val own = indian[lower]
        val a = (own ?: asWritten(lower, rp.trim())).split(' ')
        val b = (own ?: american.trim()).split(' ')
        val words = a.mapIndexed { i, w ->
            val r = sounds(w, centring = own == null)
            word(if (own != null) r else merge(r, if (a.size == b.size) sounds(b[i], centring = false) else emptyList()), script, language)
        }.filter { it.isNotEmpty() }
        return if (words.isEmpty()) null else Normalizer.normalize(words.joinToString(" "), Normalizer.Form.NFC)
    }

    private val unvoiced = setOf("p", "t", "k", "ch")

    private fun word(sounds: List<Sound>, script: Script, language: String): String {
        val sb = StringBuilder()
        val vowelCount = sounds.count { it is Vowel }
        for ((i, s) in sounds.withIndex()) {
            val before = sounds.getOrNull(i - 1)
            val after = sounds.getOrNull(i + 1)
            when (s) {
                is Vowel -> {
                    val last = after == null
                    var q = s.v
                    // "sofa", "camera" end in a full a; "happy", "party" in a long i.
                    if (last && s.neutral && vowelCount > 1) q = V.AA
                    if (last && q == V.I) q = V.II
                    // "bus" বাস, "computer" কম্পিউটার; but "station" স্টেশন and "table" টেবল stay plain.
                    if (q == V.A && language in writtenA && before != null && !(i == 1 && s.neutral) &&
                        !(s.neutral && (after == Consonant("n") || after == Consonant("l")))) q = V.AA
                    val v = script.vowels
                    val y = script.consonants.getValue("y")
                    val sign = v.getValue(q).second
                    // A y (or v) carries the second vowel: "radio" रेडियो, "player"
                    // प्लेयर, "fire" फ़ायर, "power" पावर, "royal" रॉयल.
                    when {
                        before !is Vowel -> sb.append(if (before is Consonant) sign else v.getValue(q).first)
                        before.v in frontVowels && q in script.glide -> sb.append(y).append(sign)
                        else -> sb.append(if (splitBefore(sounds, i, script)) sign else v.getValue(q).first)
                    }
                    // This vowel's own second half becomes that y or v.
                    if (splitBefore(sounds, i + 1, script)) {
                        val head = v.getValue(if (q == V.OI) V.O else V.AA)
                        sb.setLength(sb.length - (if (before is Consonant || (before is Vowel && splitBefore(sounds, i, script))) sign else v.getValue(q).first).length)
                        sb.append(if (before is Consonant) head.second else head.first)
                        sb.append(script.consonants.getValue(if (q == V.AU) "w" else "y"))
                    }
                }
                is Consonant -> {
                    val next = (after as? Consonant)?.c
                    if (s.c == "ng") {
                        // "bank" बैंक, "meeting" मीटिंग.
                        sb.append(script.nasal)
                        if (!script.nasalIsNg && next != "k" && next != "g") {
                            sb.append(script.consonants.getValue("g"))
                            close(sb, script, after)
                        }
                        continue
                    }
                    if ((s.c == "n" && next in script.nasalDot) || (s.c == "m" && script.nasalDot.isNotEmpty() && next in setOf("p", "b"))) {
                        sb.append(script.nasal)
                        continue
                    }
                    val letter = if (s.c == "n" && script.retroflexN != null && (next == "t" || next == "d")) script.retroflexN
                    else script.consonants.getValue(s.c)
                    // Tamil and Malayalam soften a single k or p between vowels; written
                    // twice it stays hard: "பாக்கெட்", "പോക്കെറ്റ്".
                    val doubled = s.c in unvoiced && before is Vowel && before.v !in setOf(V.AI, V.AU, V.OI) && when (language) {
                        "ta" -> after is Vowel
                        "ml" -> s.c != "t" && (after is Vowel || after == null)
                        else -> false
                    }
                    if (doubled) sb.append(letter).append(script.halant)
                    sb.append(letter)
                    close(sb, script, after)
                }
            }
        }
        return script.tweak(sb.toString())
    }

    private val frontVowels = setOf(V.I, V.II, V.EE)

    /** True when sound [i] is an "a" right after "ai", "au" or "oi" ("fire", "power", "royal"). */
    private fun splitBefore(sounds: List<Sound>, i: Int, script: Script): Boolean {
        val v = (sounds.getOrNull(i) as? Vowel)?.v ?: return false
        val before = (sounds.getOrNull(i - 1) as? Vowel)?.v ?: return false
        return script.glide.isNotEmpty() && before in setOf(V.AI, V.AU, V.OI) && (v == V.A || v == V.AA)
    }

    /** The halant between two consonants, and after a final one where the script shows it. */
    private fun close(sb: StringBuilder, script: Script, after: Sound?) {
        if (after is Consonant || (after == null && script.finalHalant)) sb.append(script.halant)
    }
}
