package com.riniso.qvoice.research.indic
object PronunciationJvmTest {
    @JvmStatic fun main(args:Array<String>) {
        val f=TamilPronunciationFixture
        check(TamilNumberFrontend.normalize(f.TEXT)==f.EXPECTED)
        val plan=TamilDocumentPlan.plan(f.TEXT)
        check(plan.normalized==f.EXPECTED && plan.segments.size==1) { "Unexpected plan ${plan.segments}" }
        check(TamilPronunciationFrontend.size==20 && TamilPronunciationFrontend.REVISION==1)
        println("PASS pronunciation corpus and versioned dictionary")
        for((key,spoken) in TamilAbbreviationFrontend.readings.toList()+TamilPronunciationFrontend.loanwords) for(punct in listOf("",".","!","?",",",";",":")) {
            check(TamilNumberFrontend.normalize(key+punct)==spoken+punct)
            check(TamilDocumentPlan.plan(key+punct).normalized==spoken+punct)
            check(TamilNumberFrontend.normalize(spoken+punct)==spoken+punct)
        }
        println("PASS 140 pronunciation and punctuation combinations, idempotence and legacy parity")
        for(raw in f.rejected) {
            check(runCatching{TamilNumberFrontend.normalize(raw)}.isFailure){"Short accepted $raw"}
            check(runCatching{TamilDocumentPlan.plan(raw)}.isFailure){"Document accepted $raw"}
        }
        println("PASS 20 invalid pronunciation fixtures in both paths")
        val input=mutableListOf("Example" to "தமிழ்")
        val dictionary=TamilPronunciationDictionary(input)
        input[0]="Example" to "மொழி"
        check(dictionary.expand("Example!")=="தமிழ்!" && dictionary.expand("example")=="example")
        val invalid=listOf(emptyList(),listOf("Example" to "தமிழ்","Example" to "மொழி"),listOf("kg" to "தமிழ்"),listOf("Bad2" to "தமிழ்"),listOf("Bad" to "123"),listOf("Bad" to "தமிழ்."),listOf("Bad" to " தமிழ்"),listOf("Bad" to "தமிழ்  மொழி"),listOf("Bad" to "்"),listOf("Bad" to "தமிழ்".repeat(30)), List(129){"Word" to "தமிழ்"})
        for(e in invalid)check(runCatching{TamilPronunciationDictionary(e)}.isFailure){"Invalid dictionary accepted $e"}
        println("PASS dictionary bounds, duplicate/reserved keys, token validity and defensive copy")
        check(TamilNumberFrontend.normalize("Budget ₹1.25 lakh")=="பட்ஜெட் "+TamilNumberFrontend.normalize("₹1.25 lakh"))
        check(TamilNumberFrontend.normalize("Report 12.5 km")=="ரிப்போர்ட் "+TamilNumberFrontend.normalize("12.5 km"))
        println("PASS pronunciation and numeric grammar coexistence")
    }
}
