package com.riniso.qvoice.service

import com.riniso.qvoice.catalog.BasicCatalogue
import com.riniso.qvoice.catalog.CatalogJson
import com.riniso.qvoice.voices.BundledVoices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TextLanguageTest {

    /** Every language the library offers, natural or Basic. */
    private val offered: Set<String> = run {
        val catalog = CatalogJson.parse(File("src/main/assets/catalog.json").readText()).entries
        val built = BundledVoices.DEFAULT.map { it.manifest }
        (catalog + BasicCatalogue.entries(catalog, built)).flatMap { e -> e.manifest.languages.mapNotNull { TtsLocales.parseTag(it)?.first } }.toSet()
    }

    /** Without a script a language's voice would be thought to read anything, and never be picked for its own text. */
    @Test
    fun everyOfferedLanguageHasAScriptAndReadsItsOwnSample() {
        assertTrue(offered.size > 120)
        for (language in offered) {
            assertTrue(language, ScriptDetector.scriptOfLanguage(language) != null)
            val sample = SampleTexts.forLanguage(language)
            // Languages without a sample of their own get the English one.
            if (sample == SampleTexts.forLanguage("en")) continue
            assertTrue("$language: $sample", ScriptDetector.canRead(language, sample))
            if (ScriptDetector.scriptOfLanguage(language) != ScriptDetector.Script.LATIN) {
                assertTrue("$language: $sample", language in TextLanguage.guess(sample).possible)
            }
        }
    }

    @Test
    fun languagesOfArabicLetters() {
        assertEquals("ur", TextLanguage.guess("السلام علیکم، آپ کیسے ہیں؟ اس کتاب کی قیمت 500 روپے ہے۔").sure)
        assertEquals("ckb", TextLanguage.guess("سڵاو، چۆنی؟ خۆشحاڵم بە ناسینت.").sure)
        assertEquals("ar", TextLanguage.guess("مرحبا، كيف حالك اليوم؟").possible.first())
        assertEquals("fa", TextLanguage.guess("سلام! از آشنایی با شما خوشحالم.").possible.first())
        // One word can be Persian or Urdu: no certainty, but not Arabic first.
        val book = TextLanguage.guess("کتاب")
        assertNull(book.sure)
        assertEquals(listOf("fa", "ur"), book.possible.take(2))
    }

    @Test
    fun languagesOfDevanagari() {
        assertEquals("hi", TextLanguage.guess("कल doctor के साथ meeting है। SBI का OTP किसी को मत बताइए।").sure)
        assertEquals("mr", TextLanguage.guess("माझे नाव अमित आहे आणि मी पुण्यात राहतो.").sure)
        assertEquals("ne", TextLanguage.guess("तपाईंलाई कस्तो छ? मेरो नाम सीता हो।").sure)
        assertNull(TextLanguage.guess("नमस्ते").sure)
        assertEquals("hi", TextLanguage.guess("नमस्ते").possible.first())
    }

    @Test
    fun languagesOfCyrillicAndTheRest() {
        assertEquals("ru", TextLanguage.guess("Мы встретимся завтра, это объявление.").sure)
        assertEquals("uk", TextLanguage.guess("Доброго ранку, як ваші справи? Її звати Олена.").sure)
        assertEquals("kk", TextLanguage.guess("Сәлеметсіз бе! Қалыңыз қалай?").sure)
        assertEquals("bg", TextLanguage.guess("Добър ден, как сте?").sure)
        assertEquals("sr", TextLanguage.guess("Здраво, драго ми је.").sure)
        assertEquals("as", TextLanguage.guess("আপোনাৰ নাম কি?").sure)
        assertEquals("ja", TextLanguage.guess("東京都知事選挙は日曜日").sure)
        assertEquals(listOf("ta"), TextLanguage.guess("வணக்கம்").possible)
    }

    /** Latin letters say too little; numbers say nothing. */
    @Test
    fun noGuessForLatinOrNumbers() {
        for (text in listOf("Habari, karibu!", "500 - 45%", "", "OK 👍")) assertEquals(text, TextLanguage.Guess(null, emptyList()), TextLanguage.guess(text))
    }

    /** What Home and the reader open the library at. */
    @Test
    fun theLibrarysLanguageForAText() {
        assertEquals("ur", TextLanguage.toGet("آپ کیسے ہیں؟", offered))
        assertEquals("ta", TextLanguage.toGet("வணக்கம்", offered))
        assertEquals("am", TextLanguage.toGet("ሰላም! እንኳን ደህና መጡ።", offered))
        assertNull(TextLanguage.toGet("བཀྲ་ཤིས་བདེ་ལེགས།", offered)) // Tibetan: no voice for it
    }
}
