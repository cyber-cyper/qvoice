package com.riniso.qvoice.research.indic
object FinanceJvmTest {
    @JvmStatic fun main(args:Array<String>) {
        val f=TamilFinanceFixture
        val actual=TamilNumberFrontend.normalize(f.TEXT)
        check(actual==f.EXPECTED){actual}
        val plan=TamilDocumentPlan.plan(f.TEXT)
        check(plan.normalized==f.EXPECTED && plan.segments.size==2){plan.toString()}
        println("PASS finance corpus and document parity")
        val cases=mapOf("₹1.25 lakh" to "₹125000", "₹0.0001 lakh" to "₹10", "₹2.5 crore" to "₹25000000", "₹99.9999 crore" to "₹999999000", "₹0 crore" to "₹0", "₹9999.9999 lakh" to "₹999999990")
        for((raw,reference) in cases) for(p in listOf("",".","!","?")) {
            val expected=TamilNumberFrontend.normalize(reference+p)
            check(TamilNumberFrontend.normalize(raw+p)==expected){raw}
            check(TamilDocumentPlan.plan(raw+p).normalized==expected){raw}
        }
        println("PASS 24 scaled INR cases across both paths")
        check(TamilNumberFrontend.normalize("-₹0.50")=="மைனஸ் ஐம்பது பைசா")
        check(TamilNumberFrontend.normalize("-₹1.5 crore")=="மைனஸ் "+TamilNumberFrontend.normalize("₹15000000"))
        check(TamilNumberFrontend.normalize("₹0.50–₹1.25")=="ஐம்பது பைசா முதல் ஒன்று ரூபாய் இருபத்து ஐந்து பைசா வரை")
        println("PASS signed INR and paise range")
        for(raw in f.rejected){
            check(runCatching{TamilNumberFrontend.normalize(raw)}.isFailure){"Short accepted $raw"}
            check(runCatching{TamilDocumentPlan.plan(raw)}.isFailure){"Document accepted $raw"}
        }
        println("PASS ${f.rejected.size} invalid finance fixtures in both paths")
    }
}
