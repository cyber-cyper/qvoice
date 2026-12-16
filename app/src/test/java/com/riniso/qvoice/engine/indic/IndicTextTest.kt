package com.riniso.qvoice.engine.indic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.util.Random

/**
 * Reference files from the Tamil research (branch research/tamil-32B3A4W,
 * tools/indic): the publisher's numbers.py output for 0..9,999 (as a SHA-256)
 * and for 30,954 sampled larger values, and the expected text for 71
 * sentences with numbers. The calendar, measurement, abbreviation and
 * loanword sentences are the research's device-verified fixtures (32B3A4Q,
 * R, V1, W). thirukkural-lines.txt: the 1,330 couplets of the Thirukkural
 * (public domain), from github.com/tk120404/thirukkural.
 */
class IndicTextTest {

    private val config = IndicTinyConfig.parse(File("../tools/packs/indic-tiny-ta/indic-tiny.json").readText())
    private fun ta(text: String) = IndicText.prepare(text, config, TamilRules)

    private fun resource(name: String): String =
        javaClass.getResourceAsStream("/indic/$name")!!.bufferedReader(Charsets.UTF_8).readText()

    private fun sha256(lines: Sequence<String>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        for (line in lines) digest.update((line + "\n").toByteArray(Charsets.UTF_8))
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
    }

    // ---- Numbers (the publisher's numbers.py) ----

    @Test
    fun tamilNumberWordsMatchThePublishersForZeroToNineThousandNineHundredNinetyNine() {
        assertEquals(resource("cardinal-32B2C3.sha256").trim(), sha256((0..9999).asSequence().map(TamilRules::cardinal)))
    }

    @Test
    fun tamilNumberWordsMatchThePublishersForSampledLargeValues() {
        val values = resource("cardinal-32B2C3B-values.txt").lines().filter { it.isNotBlank() }.map { it.trim().toInt() }
        assertEquals(30_954, values.size)
        assertEquals(resource("cardinal-32B2C3B.sha256").trim(), sha256(values.asSequence().map(TamilRules::cardinal)))
    }

    @Test
    fun sentencesWithNumbersReadAsTheResearchReferenceSays() {
        for (file in listOf("frontend-32B2C3-reference.tsv", "frontend-32B2C3B-reference.tsv")) {
            for (row in resource(file).lines().filter { it.isNotBlank() }) {
                val (input, expected) = row.split('\t')
                assertEquals("$file: $input", expected, ta(input))
            }
        }
    }

    @Test
    fun numbersTheGrammarDoesntTakeAreReadDigitByDigit() {
        assertEquals("ஒன்று புள்ளி இரண்டு. மூன்று", ta("1.2.3"))
        // Longer than 999,999,999: a phone number, read digit by digit.
        assertEquals("ஒன்பது எட்டு ஏழு ஆறு ஐந்து நான்கு மூன்று இரண்டு ஒன்று பூஜ்ஜியம்", ta("9876543210"))
        assertEquals("விலை நூறு ரூபாய்", ta("விலை Rs. 100"))
        // Codes and leading zeros: digit by digit; a plain large number stays a number.
        assertEquals("உன் ஓ டி பி நான்கு எட்டு இரண்டு ஒன்பது ஒன்று மூன்று.", ta("உன் OTP 482913."))
        assertEquals("பி ஐ என்: ஒன்று இரண்டு மூன்று நான்கு", ta("PIN: 1234"))
        assertEquals("பூஜ்ஜியம் நான்கு நான்கு", ta("044"))
        assertEquals("ஒரு லட்சத்து இருபத்து மூன்றாயிரத்து நானூற்று ஐம்பத்து ஆறு", ta("123456"))
        assertEquals("விலை இருநூறு ரூபாய்", ta("விலை INR 200"))
    }

    // ---- Dates, times, units: the research's verified fixtures ----

    @Test
    fun theResearchCalendarSentenceReadsTheSame() {
        assertEquals(
            "தேதி பதினான்கு டிசம்பர் இரண்டாயிரத்து இருபத்து ஆறு. நேரம் ஒன்பது மணி ஐந்து நிமிடம். பின்னர் நேரம் பதினெட்டு மணி முப்பது நிமிடம்.",
            ta("தேதி 2026-12-14. நேரம் 09:05. பின்னர் நேரம் 18:30."),
        )
    }

    @Test
    fun dayFirstDatesAndInvalidDatesThatFallBackToNumbers() {
        assertEquals("ஐந்து ஜனவரி இரண்டாயிரத்து இருபத்து ஏழு அன்று", ta("05/01/2027 அன்று"))
        assertEquals("இருபத்து ஒன்பது பிப்ரவரி இரண்டாயிரத்து இருபத்து எட்டு", ta("29-02-2028"))
        // 29 February 2026 doesn't exist: read as numbers, never refused.
        assertTrue(ta("29/02/2026").startsWith("இருபத்து ஒன்பது"))
    }

    @Test
    fun clockTimesWithTheHourWordAmPmAndInvalidTimes() {
        assertEquals("நாளை பத்து முப்பது மணிக்கு வா", ta("நாளை 10:30 மணிக்கு வா"))
        assertEquals("நாளை பத்து முப்பது மணிக்கு வா", ta("நாளை 10.30 மணிக்கு வா"))
        assertEquals("மாலை ஐந்து மணி முப்பது நிமிடம் கூட்டம்", ta("5:30 PM கூட்டம்"))
        assertEquals("காலை ஏழு மணி அலாரம்", ta("7:00 am அலாரம்"))
        assertEquals("இரவு ஒன்பது மணி", ta("9:00 p.m."))
        // A price with a point stays a price; 25:00 isn't a time.
        assertEquals("பத்து ரூபாய் ஐம்பது பைசா", ta("₹10.50"))
        assertFalse(ta("25:00").contains("மணி"))
    }

    @Test
    fun theResearchMeasurementSentenceReadsTheSame() {
        assertEquals(
            "தூரம் பன்னிரண்டு புள்ளி ஐந்து கிலோமீட்டர். எடை மூன்று கிலோகிராம். வெப்பநிலை மைனஸ் ஐந்து டிகிரி செல்சியஸ்.",
            ta("தூரம் 12.5 km. எடை 3 kg. வெப்பநிலை -5 °C."),
        )
        assertEquals("ஐந்து கிலோகிராம் அரிசி", ta("5kg அரிசி"))
        // A unit letter inside an English word isn't a unit.
        assertEquals("ஐந்து மீட்டிங்", ta("5 meetings"))
    }

    // ---- English inside Tamil ----

    @Test
    fun theResearchAbbreviationAndLoanwordSentencesReadTheSame() {
        assertEquals(
            "ஐ ஏ எஸ் அதிகாரி அறிக்கை படித்தார். ஜி எஸ் டி தகவல் பி டி எஃப் வடிவில் உள்ளது. ஆர் பி ஐ அறிவிப்பு வந்தது.",
            ta("IAS அதிகாரி அறிக்கை படித்தார். GST தகவல் PDF வடிவில் உள்ளது. RBI அறிவிப்பு வந்தது."),
        )
        assertEquals(
            "பட்ஜெட் அறிக்கை வந்தது. பேங்க் மீட்டிங் நடந்தது. மொபைல் தகவல் வந்தது.",
            ta("Budget அறிக்கை வந்தது. Bank Meeting நடந்தது. Mobile தகவல் வந்தது."),
        )
    }

    @Test
    fun loanwordsInAnyCaseCapitalsSpelledOtherEnglishSkipped() {
        assertEquals("பேங்க் பட்ஜெட் மீட்டிங்", ta("BANK budget Meetings"))
        assertEquals("எஸ் பி ஐ-யில் ஓ டி பி வந்தது", ta("SBI-யில் OTP வந்தது"))
        assertEquals("யு பி எஸ் சி தேர்வு", ta("U.P.S.C. தேர்வு"))
        assertEquals("நான்கு ஜி நெட்வொர்க்", ta("4G நெட்வொர்க்"))
        // Not on the list and not capitals: skipped (roadmap R8 reads it in English).
        assertEquals("நாளை வருவேன்", ta("நாளை definitely வருவேன்"))
        assertEquals("வணக்கம் ஹலோ நண்பா!", ta("வணக்கம் Hello 😀\n நண்பா!  #@"))
    }

    @Test
    fun everyLoanwordAndLetterNameUsesOnlyTheModelsCharacters() {
        for ((english, tamil) in TamilRules.loanwords + TamilRules.letters.mapKeys { it.key.toString() } + TamilRules.units) {
            assertTrue("$english → $tamil", tamil.all { it == ' ' || it in config.alphabet })
        }
        for (w in TamilRules.months + listOf(TamilRules.hour, TamilRules.minute, TamilRules.minus, TamilRules.rupees, TamilRules.paise, TamilRules.percent, TamilRules.point)) {
            assertTrue(w, w.all { it == ' ' || it in config.alphabet })
        }
    }

    // ---- Never refusing, never losing Tamil ----

    @Test
    fun textTheModelCantSayIsSkippedNotRefused() {
        // A web address leaves only its number and at most one short pause.
        assertEquals("பார்: ஒன்று", ta("பார் https://x.com/a?b=1"))
        assertEquals("வணக்கம்", IndicText.prepare("வணக்கம் 42", config, null))
    }

    /** The Tamil letters of [s], in order. */
    private fun tamilLetters(s: String) = s.filter { it in '஀'..'௿' && it in config.alphabet }

    @Test
    fun theWholeThirukkuralKeepsEveryTamilCharacter() {
        val lines = resource("thirukkural-lines.txt").lines().filter { it.isNotBlank() }
        assertEquals(2660, lines.size)
        for (line in lines) {
            val prepared = ta(line)
            assertEquals(line, tamilLetters(line), tamilLetters(prepared))
            assertTrue(line, prepared.isNotEmpty())
        }
    }

    @Test
    fun everydaySentencesKeepTheirTamilAndSpeakTheirNumbers() {
        val sentences = listOf(
            "நாளை காலை 10 மணிக்கு டாக்டரை பார்க்க வேண்டும்.",
            "அம்மாவுக்கு 3 மணிக்கு போன் செய்.",
            "மின் கட்டணம் ₹1,250 செலுத்த கடைசி நாள் 20/12/2026.",
            "இன்று மழை பெய்யும் வாய்ப்பு 80% உள்ளது.",
            "சென்னை – மதுரை ரயில் 6:45 AM புறப்படும்.",
            "மருந்து: காலை 1, இரவு 1 மாத்திரை.",
            "பள்ளி கட்டணம் ₹12,500.50 கட்ட வேண்டும்!",
            "வெப்பநிலை 38 °C வரை உயரும்.",
            "“கற்க கசடற” என்றார் வள்ளுவர்.",
            "உன் OTP 482913. யாரிடமும் பகிர வேண்டாம்.",
            "ஞாயிறு 7.30 மணிக்கு கோவிலுக்கு போகலாம்.",
            "தண்ணீர் 2 L குடி; 30 நிமிடம் நட.",
            "WhatsApp-ல் message அனுப்பு.",
            "இந்த ஆண்டு 1,23,456 பேர் தேர்வு எழுதினர்.",
            "நாள்: 2027-01-01, நேரம்: 00:00.",
        )
        for (s in sentences) {
            val prepared = ta(s)
            // Words added for numbers, units and loanwords are extra; every
            // original Tamil letter must still be there, in order.
            val original = tamilLetters(s)
            var i = 0
            for (c in tamilLetters(prepared)) if (i < original.length && c == original[i]) i++
            assertEquals("$s → $prepared", original.length, i)
            assertTrue(s, prepared.isNotEmpty())
        }
    }

    @Test
    fun anyTextGivesOnlyCharactersTheModelHasAndNeverThrows() {
        val random = Random(7)
        val pool = "அஆகஙசா்ி ௧௨0123456789₹%.,:/-!?-–… abcXYZkmgL°C😀\n\t‍\u0000/\\\"'"
        repeat(3000) {
            val text = String(CharArray(random.nextInt(300)) { pool[random.nextInt(pool.length)] })
            val prepared = ta(text)
            assertTrue(prepared.all { it in config.alphabet })
            assertFalse(prepared.contains("  "))
            for (piece in IndicText.pieces(prepared, 240)) assertTrue(piece.length <= 240)
        }
    }

    @Test
    fun piecesSplitAtSpacesWithinTheLimit() {
        val text = (1..80).joinToString(" ") { "தமிழ்" }
        val pieces = IndicText.pieces(text, 50)
        assertTrue(pieces.all { it.length <= 50 && it.isNotBlank() })
        assertEquals(text, pieces.joinToString(" "))
    }

    @Test
    fun theTamilPackConfigIsWhatTheResearchVerified() {
        assertEquals(66, config.symbols.length)
        assertEquals(2L, config.idOf(' '))
        assertEquals(67L, config.idOf('…'))
        assertEquals(7L, config.languageId)
        assertEquals(listOf(14L, 15L), config.speakers.map { it.modelSpeaker })
    }
}
