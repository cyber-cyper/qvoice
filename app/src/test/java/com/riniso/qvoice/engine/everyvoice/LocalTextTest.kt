package com.riniso.qvoice.engine.everyvoice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalTextTest {

    private fun config(language: String, letters: String, clusters: List<String> = emptyList(), apostrophe: Char? = null): EveryVoiceConfig {
        val symbols = (listOf(" ") + clusters + letters.map { it.toString() } + listOfNotNull(apostrophe?.toString())).distinct()
        val json = org.json.JSONObject().put("schema", 1).put("language", language).put("apostrophe", apostrophe?.toString() ?: "")
            .put("symbols", org.json.JSONObject().also { o -> symbols.forEachIndexed { i, s -> o.put(s, i + 1) } })
            .put("speakers", org.json.JSONArray(listOf(org.json.JSONObject().put("model", 2).put("gain", 1.5), org.json.JSONObject().put("model", 0)))).put("mel_channels", 80).put("n_fft", 1024).put("hop", 256)
        return EveryVoiceConfig.parse(json.toString())
    }

    private val abc = ('a'..'z').joinToString("") + ('A'..'Z').joinToString("")
    private val swahili = LocalText(config("sw", abc.filterNot { it in "qxQX" } + ".,?!", apostrophe = 'ʼ'))
    private val hausa = LocalText(config("ha", abc.filterNot { it in "vqpVQP" } + "ɓɗƙ.,?!", apostrophe = '’'))
    private val shona = LocalText(config("sn", abc.filterNot { it in "lqxLQX" } + ".,"))
    private val kurdish = LocalText(config("ckb", "ئابپتجچحخدرڕزژسشعغفڤقکگلڵمنوۆهەیێ.،؟"))

    @Test
    fun numbersMoneyPercentAndTimes() {
        assertEquals("Nina miaka ishirini na tano.", swahili.prepare("Nina miaka 25."))
        assertEquals("Bei ni dola mia moja na hamsini.", swahili.prepare("Bei ni \$150."))
        assertEquals("asilimia tisini", swahili.prepare("90%"))
        assertEquals("tatu nukta tano", swahili.prepare("3.5"))
        assertEquals("saa kumi thelathini", swahili.prepare("saa 10:30"))
        assertEquals("elfu mbili, mia tano", swahili.prepare("2,500"))
        // Codes, leading zeros and long runs: one digit at a time.
        assertEquals("OTP nne nane mbili", LocalText(config("sw", abc)).prepare("OTP 482").replace(Regex("^.* (?=nne)"), "OTP "))
        assertEquals("sifuri saba", swahili.prepare("07"))
        assertEquals(10, swahili.prepare("9876543210").split(' ').size)
        // No sure word for the point: a pause between the number and its decimals.
        assertEquals("tatu, shanu", shona.prepare("3.5"))
    }

    @Test
    fun digitsOfOtherScripts() {
        assertEquals("بیست و پێنج", kurdish.prepare("٢٥"))
        assertEquals("بیست و پێنج", kurdish.prepare("۲۵"))
        assertEquals("لە سەدا دە", kurdish.prepare("10%"))
    }

    @Test
    fun apostrophesBecomeTheLanguagesOwn() {
        for (mark in listOf("'", "’", "ʼ", "‘")) assertEquals("ngʼombe", swahili.prepare("ng${mark}ombe"))
        assertEquals("sa’a arba’in", hausa.prepare("sa'a 40"))
        // A quotation mark at a word's edge isn't one.
        assertEquals("habari", swahili.prepare("'habari'"))
    }

    @Test
    fun lettersTheLanguageLacksAreSaidWithTheNearest() {
        assertEquals("fideo", hausa.prepare("video"))
        assertEquals("firgin", hausa.prepare("Virgin"))
        assertEquals("cafe", swahili.prepare("café"))
        assertEquals("rora", shona.prepare("lola"))
        assertEquals("taksi", swahili.prepare("taxi"))
    }

    @Test
    fun initialsAreSpelledAndWordsInCapitalsAreNot() {
        assertEquals("es bi ai", swahili.prepare("SBI"))
        assertEquals("yu en", swahili.prepare("U.N."))
        assertEquals("HABARI", swahili.prepare("HABARI"))
    }

    @Test
    fun nothingIsRefusedAndNoiseIsDropped() {
        assertEquals("", swahili.prepare("😀 … !!"))
        assertEquals("", swahili.prepare(""))
        assertEquals("Habari, rafiki, yangu!", swahili.prepare("Habari (rafiki) yangu!!"))
        assertEquals("a, b", swahili.prepare("a\nb"))
        val all = (0x20..0x2FFF).filter { Character.isDefined(it) }.joinToString(" ") { String(Character.toChars(it)) }
        for (t in listOf(swahili, hausa, shona, kurdish)) t.prepare(all) // must not throw
    }

    @Test
    fun theLongestSymbolWins() {
        val c = config("yo", "abeẹ", listOf("ẹ\u0301"))
        assertEquals(listOf<Long>(2, 3), c.ids("ẹ\u0301a").toList())
        assertEquals(listOf<Long>(6, 1, 3), c.ids("ẹ a").toList())
        assertEquals(EveryVoiceConfig.SpeakerConfig(2, 1.5f), c.speaker(0))
        assertEquals(EveryVoiceConfig.SpeakerConfig(0, 1f), c.speaker(1))
        assertEquals(c.speaker(0), c.speaker(9))
    }

    @Test
    fun loudPeaksAreRoundedOffNotClipped() {
        assertTrue(EveryVoiceModel.limit(0.5f) == 0.5f && EveryVoiceModel.limit(-0.8f) == -0.8f)
        val peaks = listOf(0.8f, 0.9f, 1.0f, 1.3f, 2f).map { EveryVoiceModel.limit(it) }
        assertTrue(peaks == peaks.sorted() && peaks.toSet().size == peaks.size && peaks.all { it <= 1f })
        assertTrue(EveryVoiceModel.limit(-1.3f) == -EveryVoiceModel.limit(1.3f))
        assertTrue(EveryVoiceModel.limit(Float.NaN) == 0f)
    }
}
