package com.riniso.qvoice.research.indic
object MeasurementJvmTest {
    @JvmStatic fun main(args:Array<String>) {
        val f=TamilMeasurementFixture
        check(TamilNumberFrontend.normalize(f.TEXT)==f.EXPECTED)
        val plan=TamilDocumentPlan.plan(f.TEXT)
        check(plan.normalized==f.EXPECTED && plan.segments.size==2 && plan.segments.joinToString(" ")==f.EXPECTED)
        check(TamilDocumentPlan.plan(f.TEXT.replace(". ",".\n")).normalized==f.EXPECTED)
        println("PASS measurement corpus exact expansion, two segments and document newline parity")
        // Independent expected spellings and explicit number examples, not derived from unit map.
        val pairs=listOf("km" to "கிலோமீட்டர்","m" to "மீட்டர்","cm" to "சென்டிமீட்டர்","mm" to "மில்லிமீட்டர்","kg" to "கிலோகிராம்","g" to "கிராம்","mg" to "மில்லிகிராம்","t" to "டன்","L" to "லிட்டர்","mL" to "மில்லிலிட்டர்","m²" to "சதுர மீட்டர்","ft²" to "சதுர அடி","ha" to "ஹெக்டேர்","acre" to "ஏக்கர்","°C" to "டிகிரி செல்சியஸ்","°F" to "டிகிரி ஃபாரன்ஹீட்")
        check(pairs.toMap()==TamilMeasurementFrontend.units)
        val values=listOf("0" to "பூஜ்ஜியம்","1" to "ஒன்று","12.50" to "பன்னிரண்டு புள்ளி ஐந்து பூஜ்ஜியம்","1,00,000" to "ஒரு லட்சம்","௫.௨" to "ஐந்து புள்ளி இரண்டு","1,000" to "ஆயிரம்")
        var n=0
        for((symbol,spoken) in pairs) for((raw,value) in values) for(punct in listOf("",".","!","?")) {
            val input="$raw $symbol$punct";val expected="$value $spoken$punct"
            check(TamilNumberFrontend.normalize(input)==expected){input}
            check(TamilDocumentPlan.plan(input).normalized==expected){input}
            n++
        }
        println("PASS $n unit/quantity/punctuation combinations in both paths")
        for(t in f.rejected){
            check(runCatching{TamilNumberFrontend.normalize(t)}.isFailure){"Short accepted $t"}
            check(runCatching{TamilDocumentPlan.plan(t)}.isFailure){"Document accepted $t"}
        }
        println("PASS ${f.rejected.size} invalid measurement fixtures rejected in both paths")
        check(TamilNumberFrontend.normalize("-5 °C")=="மைனஸ் ஐந்து டிகிரி செல்சியஸ்")
        check(TamilNumberFrontend.normalize("-0.5 °F?")=="மைனஸ் பூஜ்ஜியம் புள்ளி ஐந்து டிகிரி ஃபாரன்ஹீட்?")
        check(TamilNumberFrontend.normalize("-௫ °C")=="மைனஸ் ஐந்து டிகிரி செல்சியஸ்")
        println("PASS signed temperature-only grammar and decimal negative temperature")
    }
}
