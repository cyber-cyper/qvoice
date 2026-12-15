package com.riniso.qvoice.research.indic
object AbbreviationJvmTest {
    @JvmStatic fun main(args:Array<String>) {
        val f=TamilAbbreviationFixture
        check(TamilNumberFrontend.normalize(f.TEXT)==f.EXPECTED)
        val plan=TamilDocumentPlan.plan(f.TEXT)
        check(plan.normalized==f.EXPECTED && plan.segments.size==2)
        println("PASS abbreviation corpus and document parity")
        for((key,spoken) in TamilAbbreviationFrontend.readings) for(punct in listOf("",".","!","?",",",";",":")) {
            val raw=key+punct
            val expected=spoken+punct
            check(TamilNumberFrontend.normalize(raw)==expected)
            check(TamilDocumentPlan.plan(raw).normalized==expected)
            check(TamilNumberFrontend.normalize(expected)==expected)
        }
        println("PASS 84 abbreviation/punctuation combinations in both paths and idempotence")
        check(TamilNumberFrontend.normalize("GST 5%")=="ஜி எஸ் டி ஐந்து சதவீதம்")
        check(TamilNumberFrontend.normalize("IAS ₹1.25 lakh")=="ஐ ஏ எஸ் "+TamilNumberFrontend.normalize("₹1.25 lakh"))
        check(TamilNumberFrontend.normalize("PDF 12.5 km")=="பி டி எஃப் "+TamilNumberFrontend.normalize("12.5 km"))
        check(TamilNumberFrontend.normalize("IAS நேரம் 09:05")=="ஐ ஏ எஸ் "+TamilNumberFrontend.normalize("நேரம் 09:05"))
        println("PASS abbreviation and existing numeric grammar coexistence")
        for(raw in f.rejected){
            check(runCatching{TamilNumberFrontend.normalize(raw)}.isFailure){"Short accepted $raw"}
            check(runCatching{TamilDocumentPlan.plan(raw)}.isFailure){"Document accepted $raw"}
        }
        println("PASS ${f.rejected.size} invalid abbreviation fixtures in both paths")
    }
}
