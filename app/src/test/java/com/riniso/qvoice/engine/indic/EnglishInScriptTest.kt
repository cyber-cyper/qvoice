package com.riniso.qvoice.engine.indic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.text.Normalizer

/**
 * English in the Indian voices (D-071), on IPA recorded from QVoice's own
 * eSpeak NG build (english-ipa.tsv: word, American, British).
 */
class EnglishInScriptTest {

    private val recorded: Map<String, List<String>> =
        javaClass.getResourceAsStream("/indic/english-ipa.tsv")!!.bufferedReader(Charsets.UTF_8).readLines()
            .filter { it.isNotBlank() }.associate { l -> l.split('\t').let { it[0] to it.drop(1) } }

    private val pronouncer = EnglishPronouncer { word, accent ->
        recorded[word]?.get(if (accent == EnglishPronouncer.Accent.AMERICAN) 0 else 1)
    }

    private fun config(language: String) =
        IndicTinyConfig.parse(File("../tools/packs/indic-tiny-$language/indic-tiny.json").readText())

    private fun nfc(s: String) = Normalizer.normalize(s, Normalizer.Form.NFC)

    private fun say(text: String, language: String): String {
        val config = config(language)
        return IndicText.prepare(text, config, IndicText.rulesFor(language, config.alphabet), EnglishWords.create(language, pronouncer))
    }

    @Test
    fun everydayWordsAreWrittenTheWayIndianNewspapersWriteThem() {
        val expected = mapOf(
            "hi" to "डॉक्टर बैंक कंप्यूटर स्टेशन कॉलेज पेमेंट मार्केट फ़ायर रेडियो इंडिया",
            "mr" to "डॉक्टर बँक कंप्यूटर स्टेशन कॉलेज पेमेंट मार्केट फायर रेडियो इंडिया",
            "gu" to "ડૉક્ટર બૅંક કંપ્યૂટર સ્ટેશન કૉલેજ પેમેંટ માર્કેટ ફાયર રેડિયો ઇંડિયા",
            "pa" to "ਡਾਕਟਰ ਬੈਂਕ ਕੰਪਿਊਟਰ ਸਟੇਸ਼ਨ ਕਾਲੇਜ ਪੇਮੇਂਟ ਮਾਰਕੇਟ ਫ਼ਾਈਅਰ ਰੇਡਿਓ ਇੰਡਿਆ",
            "bn" to "ডক্টার ব্যাংক কম্পিউটার স্টেশন কলেজ পেমেন্ট মার্কেট ফায়ার রেডিও ইন্ডিয়া",
            "as" to "ডক্টাৰ ব্যাংক কম্পিউটাৰ স্টেশন কলেজ পেমেন্ট মাৰ্কেট ফায়াৰ ৰেডিও ইন্ডিয়া",
            "or" to "ଡକ୍ଟର୍ ବ୍ୟାଂକ୍ କମ୍ପ୍ୟୂଟର୍ ସ୍ଟେଶନ୍ କଲେଜ୍ ପେମେଣ୍ଟ୍ ମାର୍କେଟ୍ ଫାୟର୍ ରେଡିଓ ଇଣ୍ଡିୟା",
            "te" to "డాక్టర్ బ్యాంక్ కంప్యూటర్ స్టేషన్ కాలెజ్ పేమెంట్ మార్కెట్ ఫాయర్ రేడియో ఇండియా",
            "kn" to "ಡಾಕ್ಟರ್ ಬ್ಯಾಂಕ್ ಕಂಪ್ಯೂಟರ್ ಸ್ಟೇಶನ್ ಕಾಲೆಜ್ ಪೇಮೆಂಟ್ ಮಾರ್ಕೆಟ್ ಫಾಯರ್ ರೇಡಿಯೋ ಇಂಡಿಯಾ",
            "ml" to "ഡോക്ടർ ബാങ്ക് കമ്പ്യൂറ്റർ സ്റ്റേഷൻ കോലെജ് പേമെണ്ട് മാർക്കെറ്റ് ഫായർ റേഡിയോ ഇണ്ടിയാ",
        )
        for ((language, words) in expected) {
            assertEquals(language, nfc(words), say("Doctor bank computer station college payment market fire radio India", language))
        }
    }

    @Test
    fun everyRecordedWordIsSaidInFullInEveryLanguageWithTheVoicesOwnCharacters() {
        assertTrue(recorded.size > 200)
        assertEquals(setOf("hi", "mr", "gu", "pa", "bn", "as", "or", "te", "kn", "ml", "ta"), EnglishInScript.languages)
        for (language in EnglishInScript.languages) {
            val alphabet = config(language).alphabet
            for ((word, ipa) in recorded) {
                val written = EnglishInScript.write(word, ipa[1], ipa[0], language)
                assertTrue("$language: $word", !written.isNullOrBlank())
                val missing = written!!.filter { it != ' ' && it !in alphabet }
                assertEquals("$language: $word → $written", "", missing)
            }
        }
    }

    @Test
    fun englishInsideASentenceIsSaidByTheSameVoice() {
        assertEquals("मेरा मोबाइल नंबर अप्डेट करें", say("मेरा mobile number update करें", "hi"))
        // Joined to a case ending, the word stays joined.
        assertEquals("மீட்டிங்-கில்", say("meeting-கில்", "ta"))
        // No list needed: capitals by letter, spoken acronyms and headlines as words.
        assertEquals("एसबीआइ", say("SBI", "hi"))
        assertEquals("ओटीपी", say("OTP", "hi"))
        assertEquals("यूपीएससी", say("U.P.S.C.", "hi"))
        assertEquals("इस्रो नैसा", say("ISRO NASA", "hi"))
        assertEquals("क्यू वॉयस", say("QVoice", "hi"))
        assertEquals("डोंट", say("don’t", "hi"))
    }

    @Test
    fun tamilKeepsItsOwnListAndLetterNames() {
        // From TamilRules, unchanged by the pronouncer.
        assertEquals(say("SBI bank", "ta"), config("ta").let { IndicText.prepare("SBI bank", it, TamilRules) })
        assertEquals("மீட்டிங்", say("meeting", "ta"))
    }

    @Test
    fun withoutAPronouncerOrAnAnswerTheWordIsSkippedAsBefore() {
        val hi = config("hi")
        val rules = IndicText.rulesFor("hi", hi.alphabet)
        assertEquals("मेरा है", IndicText.prepare("मेरा mobile है", hi, rules))
        assertEquals("मेरा है", IndicText.prepare("मेरा mobile है", hi, rules, EnglishWords("hi") { _, _ -> null }))
        assertNull(EnglishWords.create("hi", null))
        assertNull(EnglishWords.create("fr", pronouncer))
        // Pure symbols: nothing to say, no crash.
        assertNull(EnglishInScript.write("x", "ˈˌ", "ˈ", "hi"))
    }

    @Test
    fun initialsAndWordsInCapitals() {
        for (s in listOf("SBI", "OTP", "IIT", "HDFC", "UPSC", "TV", "A", "PNR", "GST")) assertTrue(s, EnglishWords.isInitials(s))
        for (s in listOf("PIN", "SIM", "NASA", "ISRO", "NEWS", "THE", "INDIA")) assertFalse(s, EnglishWords.isInitials(s))
    }

    /** Slice 59: found in the review before 1.2.0. */
    @Test
    fun amountsTimesPhonesAndUnitsAsPeopleWriteThem() {
        assertEquals("पाँच सौ करोड़ रुपये", say("₹500 करोड़", "hi"))
        assertEquals("एक दशमलव पाँच लाख रुपये की", say("₹1.5 लाख की", "hi"))
        assertEquals("एक दशमलव पाँच लाख करोड़ रुपये", say("₹1.5 लाख करोड़", "hi"))
        assertEquals("ஐநூறு கோடி ரூபாய்", say("₹500 கோடி", "ta"))
        // Not a scale word: "लाखों" is a longer word, the amount stays an amount.
        assertEquals("पाँच सौ रुपये लाखों", say("₹500 लाखों", "hi"))
        assertEquals("दस तीस पीएम", say("10:30 PM", "hi"))
        assertEquals(say("9876543210", "hi"), say("98765 43210", "hi"))
        assertEquals("पाँच किलोमीटर", say("5 km", "hi"))
    }

    @Test
    fun aFailedAnswerIsAskedForAgain() {
        var broken = true
        val words = EnglishWords("hi") { w, a -> if (broken) null else pronouncer.ipa(w, a) }
        assertNull(words.say("bank"))
        broken = false
        assertEquals("बैंक", words.say("bank"))
    }

    @Test
    fun aRepeatedWordIsAskedForOnce() {
        var asked = 0
        val words = EnglishWords("hi") { w, a -> asked++; pronouncer.ipa(w, a) }
        words.say("bank"); words.say("Bank"); words.say("BANK")
        assertEquals(2, asked)
    }
}
