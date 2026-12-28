package com.riniso.qvoice.engine.everyvoice

import com.riniso.qvoice.engine.indic.IndicNumbers

/**
 * Whole numbers in words for the EveryVoice languages (D-074) and those of
 * [com.riniso.qvoice.engine.piper.PiperRules] (D-079), 0 to 999,999,999.
 *
 * Sources: 0–99 and the powers of ten from Google's UniNum (Apache-2.0) where
 * it has the language, Swahili's and Ewe's rules from Unicode CLDR, and for
 * how hundreds and thousands join, each voice's own training text, which
 * writes many known numbers out (Genesis 5, Numbers 1, Ezra 2: "nkoto tuku
 * minei na motoba na nkama mitano" is Lingala's 46,500). LocalNumbersTest
 * holds both. A language that changes a number with the noun it counts gets
 * its plain counting form: the text around it isn't analysed.
 */
internal object LocalNumbers {

    const val MAX_DIGITS = 9

    val languages: Set<String> get() = speakers.keys

    /** [n] in words; null when [language] has no rules or [n] is out of range. */
    fun cardinal(n: Int, language: String): String? =
        if (n !in 0..999_999_999) null else speakers[language]?.invoke(n)

    private val speakers: Map<String, (Int) -> String> = mapOf(
        "sw" to ::swahili, "ha" to ::hausa, "yo" to ::yoruba, "sn" to ::shona, "ny" to ::chichewa,
        "ckb" to ::kurdish, "hil" to ::hiligaynon, "hne" to ::chhattisgarhi, "ee" to ::ewe, "ln" to ::lingala,
        "lg" to ::luganda, "ki" to ::kikuyu, "luo" to ::dholuo, "nd" to ::ndebele,
        "ig" to ::igbo, "ne" to ::nepali, "ht" to ::haitian, "tw" to ::twi, "om" to ::oromo, "ur" to ::urdu,
        "xh" to ::xhosa, "st" to ::sesotho, "tn" to ::setswana,
    )

    private fun words(s: String): List<String> = s.split('|')

    /** [head], and what is left of the number after [joiner], if anything. */
    private inline fun join(head: String, rest: Int, joiner: String, say: (Int) -> String): String =
        if (rest == 0) head else head + joiner + say(rest)

    // ---- Swahili (CLDR) ----

    private val swUnits = words("sifuri|moja|mbili|tatu|nne|tano|sita|saba|nane|tisa")
    private val swTens = words("|kumi|ishirini|thelathini|arobaini|hamsini|sitini|sabini|themanini|tisini")

    private fun swahili(n: Int): String = when {
        n < 10 -> swUnits[n]
        n < 100 -> join(swTens[n / 10], n % 10, " na ", ::swahili)
        n < 1000 -> join("mia ${swahili(n / 100)}", n % 100, " na ", ::swahili)
        n < 1_000_000 -> join("elfu ${swahili(n / 1000)}", n % 1000, ", ", ::swahili)
        else -> join("milioni ${swahili(n / 1_000_000)}", n % 1_000_000, ", ", ::swahili)
    }

    // ---- Hausa: "ɗari da arba'in da bakwai", "dubu ɗari takwas" ----

    private val haUnits = words("sifili|ɗaya|biyu|uku|huɗu|biyar|shida|bakwai|takwas|tara")
    private val haTens = words("|goma|ashirin|talatin|arba'in|hamsin|sittin|saba'in|tamanin|casa'in")

    private fun hausa(n: Int): String {
        fun scale(word: String, k: Int) = if (k == 1) word else "$word ${hausa(k)}"
        return when {
            n < 10 -> haUnits[n]
            n < 100 -> join(haTens[n / 10], n % 10, " da ", ::hausa)
            n < 1000 -> join(scale("ɗari", n / 100), n % 100, " da ", ::hausa)
            n < 1_000_000 -> join(scale("dubu", n / 1000), n % 1000, " da ", ::hausa)
            else -> join(scale("miliyan", n / 1_000_000), n % 1_000_000, " da ", ::hausa)
        }
    }

    // ---- Yoruba: twenties below a hundred (table), "ó lé" (and more) above ----

    private val yoHundreds = words("|ọgọ́rùn-ún|igba|ọ̀ọ́dúnrún|irinwó|ẹ̀ẹ́dẹ́gbẹ̀ta|ẹgbẹ̀ta|ẹ̀ẹ́dẹ́gbẹ̀rin|ẹgbẹ̀rin|ẹ̀ẹ́dẹ́gbẹ̀rún")
    private val yoCounted = words("|kan|méjì|mẹ́ta|mẹ́rin|márùn-ún|mẹ́fà|méje|mẹ́jọ|mẹ́sàn-án|mẹ́wàá")

    /** The form after a noun or "ó lé": èjìlá → méjìlá; round tens don't change. */
    private fun yoAfter(n: Int): String = when {
        n <= 10 -> yoCounted[n]
        n % 10 == 0 -> LocalNumberTables.yoruba[n]
        else -> LocalNumberTables.yoruba[n].let { w ->
            // ẹ̀, ọ̀, è, à → m + the same vowel with a high tone.
            val vowel = if (w[1] == '\u0300') w.substring(0, 1) + "\u0301" else when (w[0]) {
                'è' -> "é"
                'à' -> "á"
                else -> w.substring(0, 1)
            }
            "m" + vowel + w.substring(if (w[1] == '\u0300') 2 else 1)
        }
    }

    private fun yoruba(n: Int): String = when {
        n < 100 -> LocalNumberTables.yoruba[n]
        n < 1000 -> join(yoHundreds[n / 100], n % 100, " ó lé ", ::yoAfter)
        n < 1_000_000 -> yoScale("ẹgbẹ̀rún", n / 1000, n % 1000)
        else -> yoScale("mílíọ̀nù", n / 1_000_000, n % 1_000_000)
    }

    private fun yoScale(word: String, k: Int, rest: Int): String {
        val head = when {
            k == 1 -> if (rest == 0 && word.startsWith("ẹ")) word else "$word kan"
            k < 100 && (k % 10 != 0 || k == 10) -> "$word ${yoAfter(k)}"
            else -> "${yoruba(k)} $word"
        }
        return if (rest in 1..99) "$head ó lé ${yoAfter(rest)}" else join(head, rest, " àti ", ::yoruba)
    }

    // ---- Shona: "zviuru makumi mana nezvitanhatu namazana mashanu" ----

    private val snUnits = words("hapana|potsi|piri|tatu|ina|shanu|tanhatu|nomwe|sere|pfumbamwe")
    private val snAfter = words("|imwe|mbiri|nhatu|ina|shanu|nhanhatu|nomwe|sere|pfumbamwe")
    private val snMa = words("|rimwe|maviri|matatu|mana|mashanu|matanhatu|manomwe|masere|mapfumbamwe")
    private val snZvi = words("|chimwe|zviviri|zvitatu|zvina|zvishanu|zvitanhatu|zvinomwe|zvisere|zvipfumbamwe")

    /** "na" and the next word grown together, as Shona writes it. */
    private fun snAnd(next: String): String = if (next.startsWith("ma")) " na$next" else " ne$next"

    /** Below a hundred, with [unit]'s form for the last digit. */
    private fun snBelow100(n: Int, unit: List<String>): String {
        if (n < 10) return unit[n]
        val ten = if (n < 20) "gumi" else "makumi ${snMa[n / 10]}"
        return if (n % 10 == 0) ten else ten + snAnd(unit[n % 10])
    }

    private fun snBelow1000(n: Int, unit: List<String>): String {
        if (n < 100) return snBelow100(n, unit)
        val hundred = if (n < 200) "zana" else "mazana ${snMa[n / 100]}"
        return if (n % 100 == 0) hundred else hundred + snAnd(snBelow100(n % 100, unit))
    }

    private fun shona(n: Int): String {
        if (n < 10) return snUnits[n]
        val parts = ArrayList<String>(3)
        val millions = n / 1_000_000
        val thousands = n / 1000 % 1000
        if (millions == 1) parts += "miriyoni" else if (millions > 1) parts += "mamiriyoni ${snBelow1000(millions, snMa)}"
        if (thousands == 1) parts += "chiuru" else if (thousands > 1) parts += "zviuru ${snBelow1000(thousands, snZvi)}"
        if (n % 1000 > 0) parts += snBelow1000(n % 1000, snAfter)
        return parts.reduce { a, b -> a + snAnd(b) }
    }

    // ---- Chichewa. Pauses after thousands and millions: "zikwi zisanu ndi ziwiri" is 7,000 and would be 5,002 too.
    // UniNum has 70 as "makumi asanu ndi ziwiri", its own 52; the word agrees with "makumi", so "awiri". ----

    private val nyUnits = words("ziro|imodzi|ziwiri|zitatu|zinayi|zisanu|zisanu ndi imodzi|zisanu ndi ziwiri|zisanu ndi zitatu|zisanu ndi zinayi")
    private val nyMa = words("|limodzi|awiri|atatu|anayi|asanu|asanu ndi limodzi|asanu ndi awiri|asanu ndi atatu|asanu ndi anayi")

    private fun chichewa(n: Int): String = when {
        n < 10 -> nyUnits[n]
        n < 20 -> join("khumi", n % 10, " ndi ", ::chichewa)
        n < 100 -> join("makumi ${nyMa[n / 10]}", n % 10, " ndi ", ::chichewa)
        n < 1000 -> join(if (n < 200) "zana" else "mazana ${nyMa[n / 100]}", n % 100, " ndi ", ::chichewa)
        n < 1_000_000 -> join(if (n < 2000) "chikwi" else "zikwi ${chichewa(n / 1000)}", n % 1000, ", ndi ", ::chichewa)
        else -> (n / 1_000_000).let { m ->
            join(if (m == 1) "miliyoni imodzi" else "mamiliyoni ${if (m < 10) nyMa[m] else chichewa(m)}", n % 1_000_000, ", ndi ", ::chichewa)
        }
    }

    // ---- Central Kurdish (Sorani): everything joined by "و" ----

    private val ckbUnits = words("سفر|یەک|دوو|سێ|چوار|پێنج|شەش|حەوت|هەشت|نۆ|دە|یانزە|دوانزە|سیانزە|چواردە|پانزە|شانزە|حەڤدە|هەژدە|نۆزدە")
    private val ckbTens = words("||بیست|سی|چل|پەنجا|شەست|حەفتا|هەشتا|نەوەد")

    private fun kurdish(n: Int): String {
        fun scale(word: String, k: Int) = if (k == 1) word else "${kurdish(k)} $word"
        return when {
            n < 20 -> ckbUnits[n]
            n < 100 -> join(ckbTens[n / 10], n % 10, " و ", ::kurdish)
            n < 1000 -> join(scale("سەد", n / 100), n % 100, " و ", ::kurdish)
            n < 1_000_000 -> join(scale("هەزار", n / 1000), n % 1000, " و ", ::kurdish)
            else -> join("${kurdish(n / 1_000_000)} ملیۆن", n % 1_000_000, " و ", ::kurdish)
        }
    }

    // ---- Hiligaynon: Spanish words from eleven on (table), "ka gatos", "ka libo" ----

    private fun hiligaynon(n: Int): String = when {
        n < 100 -> LocalNumberTables.hiligaynon[n]
        n < 1000 -> join("${hiligaynon(n / 100)} ka gatos", n % 100, " kag ", ::hiligaynon)
        n < 1_000_000 -> join("${hiligaynon(n / 1000)} ka libo", n % 1000, " kag ", ::hiligaynon)
        else -> join("${hiligaynon(n / 1_000_000)} ka milyon", n % 1_000_000, " kag ", ::hiligaynon)
    }

    // ---- Chhattisgarhi: a word for each number below a hundred (table), lakh and crore ----

    private fun chhattisgarhi(n: Int): String = when {
        n < 100 -> LocalNumberTables.chhattisgarhi[n]
        n < 1000 -> join("${chhattisgarhi(n / 100)} सौ", n % 100, " ", ::chhattisgarhi)
        n < 100_000 -> join("${chhattisgarhi(n / 1000)} हजार", n % 1000, " ", ::chhattisgarhi)
        n < 10_000_000 -> join("${chhattisgarhi(n / 100_000)} लाख", n % 100_000, " ", ::chhattisgarhi)
        else -> join("${chhattisgarhi(n / 10_000_000)} करोड़", n % 10_000_000, " ", ::chhattisgarhi)
    }

    // ---- Ewe (CLDR, spelled as in the training text: "blaeve-vɔ-adre") ----

    private val eeUnits = words("ɖekeo|ɖekɛ|eve|etɔ̃|ene|atɔ̃|ade|adre|enyi|asiekɛ")

    private fun ewe(n: Int): String {
        fun plain(k: Int) = k <= 20 || k % 10 == 0
        return when {
            n == 1 -> "ɖeka"
            n < 10 -> eeUnits[n]
            n == 10 -> "ewo"
            n < 20 -> "wui${eeUnits[n % 10]}"
            n < 100 -> join("bla${eeUnits[n / 10]}", n % 10, "-vɔ-") { eeUnits[it] }
            n < 1000 -> join("alafa ${ewe(n / 100)}", n % 100, if (plain(n % 100)) " kple " else " ", ::ewe)
            n < 1_000_000 -> join("akpe ${ewe(n / 1000)}", n % 1000, if (n % 1000 < 100) " kple " else " ", ::ewe)
            else -> join("miliɔn ${ewe(n / 1_000_000)}", n % 1_000_000, if (n % 1_000_000 < 1000) " kpakple " else " kple ", ::ewe)
        }
    }

    // ---- Lingala: everything joined by "na" ----

    private val lnUnits = words("zelo|moko|mibale|misato|minei|mitano|motoba|sambo|mwambe|libwa")

    private fun lingala(n: Int): String = when {
        n < 10 -> lnUnits[n]
        n < 100 -> join(if (n < 20) "zomi" else "tuku ${lnUnits[n / 10]}", n % 10, " na ", ::lingala)
        n < 1000 -> join("nkama ${lnUnits[n / 100]}", n % 100, " na ", ::lingala)
        n < 1_000_000 -> join("nkoto ${lingala(n / 1000)}", n % 1000, " na ", ::lingala)
        else -> join("milio ${lingala(n / 1_000_000)}", n % 1_000_000, " na ", ::lingala)
    }

    // ---- Luganda: counts ten-thousands (omutwalo); joined by "mu" ----

    private val lgUnits = words("zeero|emu|bbiri|ssatu|nnya|ttaano|mukaaga|musanvu|munaana|mwenda")
    private val lgTens = words("|kkumi|amakumi abiri|amakumi asatu|amakumi ana|amakumi ataano|nkaaga|nsanvu|kinaana|kyenda")
    private val lgHundreds = words("|kikumi|ebikumi bibiri|ebikumi bisatu|ebikumi bina|ebikumi bitaano|lukaaga|lusanvu|lunaana|lwenda")
    private val lgThousands = words("|lukumi|enkumi bbiri|enkumi ssatu|enkumi nnya|enkumi ttaano|kakaaga|kasanvu|kanaana|kenda")
    private val lgTenThousands = words("|omutwalo gumu|emitwalo ebiri|emitwalo esatu|emitwalo ena|emitwalo etaano|emitwalo mukaaga|emitwalo musanvu|emitwalo munaana|emitwalo mwenda")
    private val lgMillions = words("|akakadde kamu|obukadde bubiri|obukadde busatu|obukadde buna|obukadde butaano|obukadde mukaaga|obukadde musanvu|obukadde munaana|obukadde mwenda")

    private fun luganda(n: Int): String = when {
        n < 10 -> lgUnits[n]
        n == 11 -> "kkumi n'emu"
        n < 20 -> join("kkumi", n % 10, " na ", ::luganda)
        n < 100 -> join(lgTens[n / 10], n % 10, " mu ", ::luganda)
        n < 1000 -> join(lgHundreds[n / 100], n % 100, " mu ", ::luganda)
        n < 10_000 -> join(lgThousands[n / 1000], n % 1000, " mu ", ::luganda)
        n < 1_000_000 -> (n / 10_000).let { k -> join(if (k < 10) lgTenThousands[k] else "emitwalo ${luganda(k)}", n % 10_000, " mu ", ::luganda) }
        else -> (n / 1_000_000).let { k -> join(if (k < 10) lgMillions[k] else "obukadde ${luganda(k)}", n % 1_000_000, " mu ", ::luganda) }
    }

    // ---- Kikuyu: "magana kenda na mĩrongo ĩtandatũ na ĩĩrĩ" ----

    private val kiUnits = words("ziro|ĩmwe|igĩrĩ|ithatũ|inya|ithano|ithathatũ|mũgwanja|inyanya|kenda")
    private val kiAfter = words("|ĩmwe|ĩĩrĩ|ĩtatũ|ĩna|ĩtano|ĩtandatũ|mũgwanja|ĩnana|kenda")
    private val kiHundreds = words("|igana rĩmwe|magana meerĩ|magana matatũ|magana mana|magana matano|magana matandatũ|magana mũgwanja|magana manana|magana kenda")

    private fun kiRest(n: Int): String = if (n < 10) kiAfter[n] else kikuyu(n)

    private fun kikuyu(n: Int): String = when {
        n < 10 -> kiUnits[n]
        n < 100 -> join(if (n < 20) "ikũmi" else "mĩrongo ${kiAfter[n / 10]}", n % 10, " na ", ::kiRest)
        n < 1000 -> join(kiHundreds[n / 100], n % 100, " na ", ::kiRest)
        n < 1_000_000 -> join("ngiri ${kikuyu(n / 1000)}", n % 1000, " na ", ::kiRest)
        else -> join("milioni ${kikuyu(n / 1_000_000)}", n % 1_000_000, " na ", ::kiRest)
    }

    // ---- Dholuo: a last digit leans on the word before it ("piero ariyo gabiriyo", 27) ----

    private val luoUnits = words("ziro|achiel|ariyo|adek|ang'wen|abich|auchiel|abiriyo|aboro|ochiko")

    private fun luoRest(n: Int): String = when {
        n < 10 -> " g${luoUnits[n]}"
        // "mia ariyo gi piero abich gang'wen" already has its "gi".
        n < 100 || n % 100 == 0 -> " gi ${dholuo(n)}"
        else -> " ${dholuo(n)}"
    }

    private fun dholuo(n: Int): String = when {
        n < 10 -> luoUnits[n]
        n < 100 -> join(if (n < 20) "apar" else "piero ${luoUnits[n / 10]}", n % 10, "", ::luoRest)
        n < 1000 -> join("mia ${luoUnits[n / 100]}", n % 100, "", ::luoRest)
        n < 1_000_000 -> join("alufu ${dholuo(n / 1000)}", n % 1000, "", ::luoRest)
        else -> join("milion ${dholuo(n / 1_000_000)}", n % 1_000_000, "") { if (it < 1000) luoRest(it) else " ${dholuo(it)}" }
    }

    // ---- Igbo: tens of thousands apart, "iri puku anọ na puku isii na narị ise" (46,500) ----

    // UniNum's "asato" and "nnari" as the training text writes them.
    private val igUnits = words("adigi|otu|abụọ|atọ|anọ|ise|isii|asaa|asatọ|itoolu")

    private fun igScale(word: String, k: Int): String = if (k == 1) "otu $word" else "$word ${igUnits[k]}"

    private fun igbo(n: Int): String {
        if (n == 0) return igUnits[0]
        val parts = ArrayList<String>(6)
        val m = n / 1_000_000
        if (m > 0) parts += if (m < 10) igScale("nde", m) else "${igbo(m)} nde"
        val hundredThousands = n / 100_000 % 10
        if (hundredThousands > 0) parts += if (hundredThousands == 1) "narị puku" else "narị puku ${igUnits[hundredThousands]}"
        val tenThousands = n / 10_000 % 10
        if (tenThousands > 0) parts += if (tenThousands == 1) "iri puku" else "iri puku ${igUnits[tenThousands]}"
        if (n / 1000 % 10 > 0) parts += igScale("puku", n / 1000 % 10)
        if (n / 100 % 10 > 0) parts += igScale("narị", n / 100 % 10)
        if (n / 10 % 10 > 0) parts += if (n / 10 % 10 == 1) "iri" else "iri ${igUnits[n / 10 % 10]}"
        if (n % 10 > 0) parts += igUnits[n % 10]
        return parts.joinToString(" na ")
    }

    // ---- Nepali: a word for each number below a hundred (table), lakh and crore ----

    private fun nepali(n: Int): String = when {
        n < 100 -> LocalNumberTables.nepali[n]
        n < 1000 -> join("${nepali(n / 100)} सय", n % 100, " ", ::nepali)
        n < 100_000 -> join("${nepali(n / 1000)} हजार", n % 1000, " ", ::nepali)
        n < 10_000_000 -> join("${nepali(n / 100_000)} लाख", n % 100_000, " ", ::nepali)
        else -> join("${nepali(n / 10_000_000)} करोड", n % 10_000_000, " ", ::nepali)
    }

    // ---- Haitian Creole: French twenties (table), "de mil ui san douz" ----

    /** The form before "san", "mil", "milyon". */
    private fun htBefore(k: Int): String = when (k) {
        8 -> "ui"
        10 -> "di"
        else -> haitian(k)
    }

    private fun haitian(n: Int): String = when {
        n < 100 -> LocalNumberTables.haitian[n]
        n < 1000 -> join(if (n < 200) "san" else "${htBefore(n / 100)} san", n % 100, " ", ::haitian)
        n < 1_000_000 -> join(if (n < 2000) "mil" else "${htBefore(n / 1000)} mil", n % 1000, " ", ::haitian)
        else -> join(if (n < 2_000_000) "yon milyon" else "${htBefore(n / 1_000_000)} milyon", n % 1_000_000, " ", ::haitian)
    }

    // ---- Asante Twi: "mpem aduanan nsia ne ahanum" ----

    private val twUnits = words("ohunu|baako|mmienu|mmiɛnsa|ɛnan|enum|nsia|nson|nwɔtwe|nkron")
    private val twAfter = words("|baako|mmienu|mmiɛnsa|nnan|nnum|nsia|nson|nwɔtwe|nkron")
    private val twTens = words("|edu|aduonu|aduasa|aduanan|aduonum|aduosia|aduɔson|aduɔwɔtwe|aduɔkron")
    private val twHundreds = words("|ɔha|ahanu|ahasa|ahanan|ahanum|ahansia|ahanson|ahanwɔtwe|aha nkron")

    private fun twi(n: Int): String {
        /** "ne" (and) before a last single word, nothing between longer runs. */
        fun and(rest: Int) = if (rest <= 19 || rest % 10 == 0) " ne " else " "
        return when {
            n < 10 -> twUnits[n]
            n == 10 -> twTens[1]
            n < 20 -> "du ${twAfter[n % 10]}"
            n < 100 -> join(twTens[n / 10], n % 10, " ") { twAfter[it] }
            n < 1000 -> join(twHundreds[n / 100], n % 100, and(n % 100), ::twi)
            n < 1_000_000 -> join(if (n < 2000) "apem" else "mpem ${twThousands(n / 1000)}", n % 1000, and(n % 1000), ::twi)
            else -> join("ɔpepem ${twThousands(n / 1_000_000)}", n % 1_000_000, " ne ", ::twi)
        }
    }

    /** Ten after "mpem" is "du", as UniNum has it. */
    private fun twThousands(k: Int): String = if (k == 10) "du" else twi(k)

    // ---- Oromo: the word before "fi" (and) grows a long vowel: "dhibba tokkoo fi digdamii torba" ----

    private val omUnits = words("duwwaa|tokko|lama|sadi|afur|shan|ja'a|torba|saddeet|sagal")
    private val omTens = words("|kudhan|digdama|soddoma|afurtama|shantama|jaatama|torbaatama|saddeettama|sagaltama")

    private fun omAnd(head: String, rest: Int): String {
        if (rest == 0) return head
        val long = if (head.last() in "aeiou") head + head.last() else head + "ii"
        return "$long fi ${oromo(rest)}"
    }

    private fun oromo(n: Int): String = when {
        n < 10 -> omUnits[n]
        n == 10 -> omTens[1]
        n < 20 -> "kudha ${omUnits[n % 10]}"
        n < 100 -> if (n % 10 == 0) omTens[n / 10] else "${omTens[n / 10].dropLast(1)}ii ${omUnits[n % 10]}"
        n < 1000 -> omAnd("dhibba ${omUnits[n / 100]}", n % 100)
        n < 1_000_000 -> omAnd("kuma ${oromo(n / 1000)}", n % 1000)
        else -> omAnd("miliyoona ${oromo(n / 1_000_000)}", n % 1_000_000)
    }

    // ---- Urdu: this voice reads Devanagari, and the numbers are Hindi's ----

    private fun urdu(n: Int): String = IndicNumbers.cardinal(n.toLong(), "hi")

    // ---- Xhosa: "na-" (and) grows into the next word. UniNum writes "ishumi elina nye"; school books one word, as here ----

    private val xhUnits = words("unothi|inye|zimbini|zintathu|zine|zintlanu|zintandathu|isixhenxe|isibhozo|ithoba")
    private val xhAfter = words("|nanye|nambini|nantathu|nane|nantlanu|nesithandathu|nesixhenxe|nesibhozo|nethoba")
    private val xhMa = words("||amabini|amathathu|amane|amahlanu|amathandathu|asixhenxe|asibhozo|alithoba")
    private val xhZi = words("||ezibini|ezintathu|ezine|ezintlanu|ezintandathu|ezisixhenxe|ezisibhozo|ezilithoba")

    private fun xhAnd(word: String): String = if (word.startsWith("i")) "ne${word.substring(1)}" else "n$word"

    private fun xhBelow1000(n: Int): String {
        if (n < 10) return xhUnits[n]
        val tens = n % 100 / 10
        val ten = if (tens == 0) "" else if (tens == 1) "ishumi" else "amashumi ${xhMa[tens]}"
        // "ishumi elinanye" (11), "amashumi amabini ananye" (21)
        val below100 = when {
            n % 10 == 0 -> ten
            tens == 0 -> ""
            else -> "$ten ${if (tens == 1) "eli" else "a"}${xhAfter[n % 10]}"
        }
        if (n < 100) return below100
        val hundred = if (n < 200) "ikhulu" else "amakhulu ${xhMa[n / 100]}"
        return when {
            n % 100 == 0 -> hundred
            tens == 0 -> "$hundred ${xhAfter[n % 10]}"
            else -> "$hundred ${xhAnd(below100)}"
        }
    }

    /** "amawaka amabini", "amawaka alishumi", "amawaka angamashumi amabini". */
    private fun xhScale(one: String, many: String, small: List<String>, prefix: String, k: Int): String = when {
        k == 1 -> one
        k < 10 -> "$many ${small[k]}"
        else -> xhBelow1000(k).let { w -> if (w.startsWith("i")) "$many ${prefix}l$w" else "$many ${prefix}ng$w" }
    }

    private fun xhosa(n: Int): String {
        if (n < 1000) return xhBelow1000(n)
        val parts = ArrayList<String>(3)
        if (n >= 1_000_000) parts += xhScale("isigidi", "izigidi", xhZi, "ezi", n / 1_000_000)
        if (n / 1000 % 1000 > 0) parts += xhScale("iwaka", "amawaka", xhMa, "a", n / 1000 % 1000)
        if (n % 1000 > 0) parts += if (n % 1000 < 10) xhAfter[n % 10] else xhBelow1000(n % 1000)
        return parts.reduce { a, b -> "$a, ${if (b.startsWith("n")) b else xhAnd(b)}" }
    }

    // ---- Sesotho, in South Africa's spelling: 0-99 as UniNum has them ----

    private val stUnits = words("noto|nngwe|pedi|tharo|nne|hlano|tshelela|supa|robedi|robong")
    private val stAfter = words("|mong|mmedi|meraro|mene|mehlano|tsheletseng|supileng|robedi|robong")
    private val stMa = words("||mabedi|mararo|mane|mahlano|tsheletseng|supileng|robedi|robong")

    private fun sesotho(n: Int): String = when {
        n < 10 -> stUnits[n]
        n < 20 -> if (n == 10) "leshome" else "leshome le ${stAfter[n % 10]}"
        n < 100 -> "mashome ${stMa[n / 10]}" + if (n % 10 == 0) "" else " a ${stAfter[n % 10]}"
        n < 1000 -> join(if (n < 200) "lekgolo" else "makgolo a ${stMa[n / 100]}", n % 100, " le ", ::sesotho)
        n < 1_000_000 -> join(if (n < 2000) "sekete" else "dikete tse ${sesotho(n / 1000)}", n % 1000, if (n % 1000 < 100) " le " else ", ", ::sesotho)
        else -> join(if (n < 2_000_000) "milione" else "dimilione tse ${sesotho(n / 1_000_000)}", n % 1_000_000, ", ", ::sesotho)
    }

    // ---- Setswana: 1-99 as UniNum has them; its zero, "fela", means "only" ----

    private val tnUnits = words("lefela|nngwe|pedi|tharo|nne|tlhano|thataro|supa|robedi|robongwe")
    private val tnMa = words("||mabedi|mararo|mane|matlhano|mathataro|supa|robedi|robongwe")

    private fun setswana(n: Int): String = when {
        n < 10 -> tnUnits[n]
        n < 100 -> join(if (n < 20) "some" else "masome a ${tnMa[n / 10]}", n % 10, " ", ::setswana)
        n < 1000 -> join(if (n < 200) "lekgolo" else "makgolo a ${tnMa[n / 100]}", n % 100, " le ", ::setswana)
        n < 1_000_000 -> join(if (n < 2000) "sekete" else "dikete tse ${setswana(n / 1000)}", n % 1000, if (n % 1000 < 100) " le " else ", ", ::setswana)
        else -> join(if (n < 2_000_000) "milione" else "dimilione tse ${setswana(n / 1_000_000)}", n % 1_000_000, ", ", ::setswana)
    }

    // ---- Northern Ndebele: "la-" (and) grows into the next word ----

    private val ndUnits = words("iqanda|kunye|kubili|kuthathu|kune|kuhlanu|isithupha|isikhombisa|isificaminwembili|isificamunwemunye")
    private val ndAfter = words("|lanye|lambili|lantathu|lane|lanhlanu|lesithupha|lesikhombisa|lesificaminwembili|lesificamunwemunye")
    private val ndMa = words("||amabili|amathathu|amane|amahlanu|ayisithupha|ayisikhombisa|ayisificaminwembili|ayisificamunwemunye")
    private val ndZi = words("||ezimbili|ezintathu|ezine|ezinhlanu|eziyisithupha|eziyisikhombisa|eziyisificaminwembili|eziyisificamunwemunye")

    /** Below a thousand, each word after the first joined with "la-". */
    private fun ndParts(n: Int): List<String> = listOfNotNull(
        (n / 100).let { if (it == 0) null else if (it == 1) "ikhulu" else "amakhulu ${ndMa[it]}" },
        (n % 100 / 10).let { if (it == 0) null else if (it == 1) "itshumi" else "amatshumi ${ndMa[it]}" },
        (n % 10).let { if (it == 0) null else ndAfter[it] },
    )

    private fun ndAnd(word: String): String = when {
        word.startsWith("la") || word.startsWith("le") -> word
        word.startsWith("i") -> "le${word.substring(1)}"
        else -> "l$word"
    }

    private fun ndBelow1000(n: Int): String =
        if (n < 10) ndUnits[n] else ndParts(n).reduce { a, b -> "$a ${ndAnd(b)}" }

    private fun ndScale(one: String, many: String, k: Int): String = when {
        k == 1 -> one
        k < 10 -> "$many ${ndZi[k]}"
        // ezili + tshumi / khulu, ezinga + matshumi / makhulu
        else -> ndBelow1000(k).let { w -> if (w.startsWith("i")) "$many ezil$w" else "$many ezing$w" }
    }

    private fun ndebele(n: Int): String {
        if (n < 1000) return ndBelow1000(n)
        val parts = ArrayList<String>(3)
        if (n >= 1_000_000) parts += ndScale("isigidi", "izigidi", n / 1_000_000)
        if (n / 1000 % 1000 > 0) parts += ndScale("inkulungwane", "izinkulungwane", n / 1000 % 1000)
        if (n % 1000 > 0) parts += if (n % 1000 < 10) ndAfter[n % 10] else ndBelow1000(n % 1000)
        return parts.reduce { a, b -> "$a, ${ndAnd(b)}" }
    }
}
