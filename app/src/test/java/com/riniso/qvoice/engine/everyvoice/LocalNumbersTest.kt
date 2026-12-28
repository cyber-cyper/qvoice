package com.riniso.qvoice.engine.everyvoice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.Normalizer

class LocalNumbersTest {

    private fun say(n: Int, language: String) = LocalNumbers.cardinal(n, language)

    /** 0–99 against Google's UniNum for fifteen of the languages it covers (its Xhosa splits words; see PiperRulesTest). */
    @Test
    fun belowAHundredAsUniNumWritesThem() {
        // Shona writes "ne" and the digit as one word ("gumi nembiri"); UniNum splits it.
        val rows = javaClass.getResourceAsStream("/everyvoice/uninum.tsv")!!.bufferedReader().readLines().filter { !it.startsWith("#") }
        assertEquals(1500, rows.size)
        for (row in rows) {
            val (language, n, expected) = row.split('\t')
            val here = when {
                language == "sn" -> expected.replace(" ne ", " ne")
                // UniNum's 70 to 79 repeat its 52 ("asanu ndi ziwiri"): the seven agrees with "makumi" here.
                language == "ny" && n.length == 2 && n[0] == '7' -> expected.replaceFirst("asanu ndi ziwiri", "asanu ndi awiri")
                // The training text's spelling of eight.
                language == "ig" -> expected.replace("asato", "asatọ")
                // UniNum's zero means "only".
                language == "tn" && n == "0" -> "lefela"
                // UniNum's 93 has "sadii"; its other nine rows ending in three have "sadi".
                language == "om" && n == "93" -> expected.replace("sadii", "sadi")
                else -> expected
            }
            assertEquals("$language $n", here, say(n.toInt(), language))
        }
    }

    /** What the voices' own training text says for numbers it writes out (Genesis 5, Numbers 1, Ezra 2…). */
    @Test
    fun largerNumbersAsTheTrainingTextWritesThem() {
        for ((language, n, expected) in listOf(
            Triple("ha", 127, "ɗari da ashirin da bakwai"), Triple("ha", 25_000, "dubu ashirin da biyar"), Triple("ha", 800_000, "dubu ɗari takwas"),
            Triple("yo", 930, "ẹ̀ẹ́dẹ́gbẹ̀rún ó lé ọgbọ̀n"), Triple("yo", 912, "ẹ̀ẹ́dẹ́gbẹ̀rún ó lé méjìlá"), Triple("yo", 905, "ẹ̀ẹ́dẹ́gbẹ̀rún ó lé márùn-ún"),
            Triple("yo", 600, "ẹgbẹ̀ta"), Triple("yo", 430, "irinwó ó lé ọgbọ̀n"), Triple("yo", 207, "igba ó lé méje"),
            Triple("sn", 930, "mazana mapfumbamwe namakumi matatu"), Triple("sn", 180, "zana namakumi masere"),
            Triple("sn", 46_500, "zviuru makumi mana nezvitanhatu namazana mashanu"), Triple("sn", 59_300, "zviuru makumi mashanu nezvipfumbamwe namazana matatu"),
            Triple("sn", 25_000, "zviuru makumi maviri nezvishanu"),
            Triple("ckb", 895, "هەشت سەد و نەوەد و پێنج"), Triple("ckb", 127, "سەد و بیست و حەوت"), Triple("ckb", 2172, "دوو هەزار و سەد و حەفتا و دوو"),
            Triple("ckb", 1254, "هەزار و دوو سەد و پەنجا و چوار"), Triple("ckb", 603_550, "شەش سەد و سێ هەزار و پێنج سەد و پەنجا"),
            Triple("hne", 180, "एक सौ अस्सी"), Triple("hne", 800_000, "आठ लाख"),
            Triple("ee", 930, "alafa asiekɛ kple blaetɔ̃"), Triple("ee", 912, "alafa asiekɛ kple wuieve"), Triple("ee", 905, "alafa asiekɛ kple atɔ̃"),
            Triple("ee", 962, "alafa asiekɛ blaade-vɔ-eve"), Triple("ee", 127, "alafa ɖeka blaeve-vɔ-adre"), Triple("ee", 2172, "akpe eve alafa ɖeka blaadre-vɔ-eve"),
            Triple("ee", 74_600, "akpe blaadre-vɔ-ene alafa ade"), Triple("ee", 800_000, "akpe alafa enyi"),
            Triple("ln", 930, "nkama libwa na tuku misato"), Triple("ln", 912, "nkama libwa na zomi na mibale"), Triple("ln", 46_500, "nkoto tuku minei na motoba na nkama mitano"),
            Triple("ln", 1254, "nkoto moko na nkama mibale na tuku mitano na minei"), Triple("ln", 603_550, "nkoto nkama motoba na misato na nkama mitano na tuku mitano"),
            Triple("lg", 180, "kikumi mu kinaana"), Triple("lg", 430, "ebikumi bina mu amakumi asatu"), Triple("lg", 25_000, "emitwalo ebiri mu enkumi ttaano"),
            Triple("lg", 45_650, "emitwalo ena mu enkumi ttaano mu lukaaga mu amakumi ataano"), Triple("lg", 777, "lusanvu mu nsanvu mu musanvu"),
            Triple("ki", 962, "magana kenda na mĩrongo ĩtandatũ na ĩĩrĩ"), Triple("ki", 895, "magana manana na mĩrongo kenda na ĩtano"),
            Triple("ki", 127, "igana rĩmwe na mĩrongo ĩĩrĩ na mũgwanja"), Triple("ki", 403, "magana mana na ĩtatũ"),
            Triple("luo", 930, "mia ochiko gi piero adek"), Triple("luo", 912, "mia ochiko gi apar gariyo"), Triple("luo", 905, "mia ochiko gabich"),
            Triple("luo", 46_500, "alufu piero ang'wen gauchiel gi mia abich"), Triple("luo", 45_650, "alufu piero ang'wen gabich mia auchiel gi piero abich"),
            Triple("luo", 2812, "alufu ariyo mia aboro gi apar gariyo"), Triple("luo", 1254, "alufu achiel mia ariyo gi piero abich gang'wen"),
            Triple("ig", 1254, "otu puku na narị abụọ na iri ise na anọ"), Triple("ig", 2812, "puku abụọ na narị asatọ na iri na abụọ"),
            Triple("ig", 45_650, "iri puku anọ na puku ise na narị isii na iri ise"), Triple("ig", 22_273, "iri puku abụọ na puku abụọ na narị abụọ na iri asaa na atọ"),
            Triple("ne", 127, "एक सय सत्ताइस"), Triple("ne", 600, "छ सय"), Triple("ne", 175, "एक सय पचहत्तर"),
            Triple("ht", 912, "nèf san douz"), Triple("ht", 1254, "mil de san senkant kat".replace("senkant kat", "senkannkat")), Triple("ht", 2812, "de mil ui san douz"), Triple("ht", 600, "sis san"),
            Triple("tw", 127, "ɔha aduonu nson"), Triple("tw", 912, "aha nkron ne du mmienu"), Triple("tw", 430, "ahanan ne aduasa"), Triple("tw", 46_500, "mpem aduanan nsia ne ahanum"),
            Triple("om", 127, "dhibba tokkoo fi digdamii torba"), Triple("om", 175, "dhibba tokkoo fi torbaatamii shan"), Triple("om", 180, "dhibba tokkoo fi saddeettama"), Triple("om", 25_000, "kuma digdamii shan"),
            Triple("ur", 930, "नौ सौ तीस"), Triple("ur", 46_500, "छियालीस हज़ार पाँच सौ"), Triple("ur", 800_000, "आठ लाख"),
            Triple("nd", 930, "amakhulu ayisificamunwemunye lamatshumi amathathu"), Triple("nd", 912, "amakhulu ayisificamunwemunye letshumi lambili"),
            Triple("nd", 895, "amakhulu ayisificaminwembili lamatshumi ayisificamunwemunye lanhlanu"), Triple("nd", 127, "ikhulu lamatshumi amabili lesikhombisa"),
            Triple("nd", 46_500, "izinkulungwane ezingamatshumi amane lesithupha, lamakhulu amahlanu"),
            Triple("nd", 2812, "izinkulungwane ezimbili, lamakhulu ayisificaminwembili letshumi lambili"),
        )) assertEquals("$language $n", Normalizer.normalize(expected, Normalizer.Form.NFC), say(n, language)?.let { Normalizer.normalize(it, Normalizer.Form.NFC) })
    }

    @Test
    fun swahiliFollowsUnicodesRules() {
        assertEquals("mia moja na ishirini na saba", say(127, "sw"))
        assertEquals("elfu moja, mia tisa na arobaini na saba", say(1947, "sw"))
        assertEquals("milioni mbili, elfu mia tano", say(2_500_000, "sw"))
    }

    @Test
    fun everyLanguageSaysEveryNumberWithoutLeftovers() {
        assertEquals(LocalNumbers.languages, LocalWords.languages)
        val numbers = (0..2100) + listOf(9_999, 10_000, 10_001, 12_345, 100_000, 101_101, 999_999, 1_000_000, 1_000_001, 12_000_000, 123_456_789, 999_999_999)
        for (language in LocalNumbers.languages) {
            val spoken = numbers.map { n ->
                say(n, language)!!.also { w ->
                    assertTrue("$language $n: '$w'", w.isNotBlank() && w == w.trim() && "  " !in w && "null" !in w && w.none(Char::isDigit))
                }
            }
            assertEquals("$language: two numbers sound the same", spoken.size, spoken.toSet().size)
        }
        assertNull(say(5, "xx"))
        assertNull(say(-1, "sw"))
        assertNull(say(1_000_000_000, "sw"))
    }
}
