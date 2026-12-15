package com.riniso.qvoice.research.indic
import java.io.File
import java.security.MessageDigest

object TamilNumberFrontendTest {
    @JvmStatic fun main(args:Array<String>) {
        val base=File(args[0]); val digest=MessageDigest.getInstance("SHA-256")
        for(i in 0..9999) digest.update((TamilNumberFrontend.cardinal(i)+"\n").toByteArray(Charsets.UTF_8))
        check(digest.digest().joinToString(""){ "%02x".format(it.toInt() and 255) }==File(base,"cardinal-32B2C3.sha256").readText().trim())
        val rows=File(base,"frontend-32B2C3-reference.tsv").readLines()
        for(row in rows) { val f=row.split('\t'); check(TamilNumberFrontend.normalize(f[0])==f[1]) { "Mismatch: ${f[0]}" } }
        check(TamilNumberFrontend.normalize("  விலை   ₹500.  ")=="விலை ஐநூறு ரூபாய்.")
        val rejected=listOf("", "1000000000", "012", "௦௧", "1௨", "-5", "5.12345", "1,00", "10:30", "11/12", "5-10", "₹ 500", "₹500%", "5kg", "5ஆம்", "₹500 ரூபாய்", "10% சதவீதம்", "12 34", "5\nதமிழ்", "Tamil 5", "😀", "₹", "١٢", "9".repeat(401), "9999 தமிழ் ".repeat(20).trim(), "₹12.5", "₹12.345", "₹0.001", "1,23,45", "1,,000", "01,000", "1,000,00", "1.2.3", "1.௨", "௧,000", "10.30 மணி", "காலை 10.30", "1.2 3.4", "₹12.50%", "5..", ".5", "1,000000000", "₹12.50 ரூபாய்", "₹0.50 பைசா")
        for(t in rejected) check(runCatching { TamilNumberFrontend.normalize(t) }.isFailure) { "Accepted invalid: $t" }
        val extended=File(base,"cardinal-32B2C3B-values.txt").readLines().map { it.toInt() }
        val extendedDigest=MessageDigest.getInstance("SHA-256")
        for(i in extended) extendedDigest.update((TamilNumberFrontend.cardinal(i)+"\n").toByteArray(Charsets.UTF_8))
        check(extendedDigest.digest().joinToString(""){ "%02x".format(it.toInt() and 255) }==File(base,"cardinal-32B2C3B.sha256").readText().trim())
        val more=File(base,"frontend-32B2C3B-reference.tsv").readLines()
        for(row in more) { val f=row.split('\t'); val actual=TamilNumberFrontend.normalize(f[0]); check(actual==f[1]) { "Mismatch: ${f[0]} expected=${f[1]} actual=$actual" } }
        println("${extended.size} sampled cardinal values and ${more.size} extended reference contexts matched")
        println("10000 cardinal outputs matched reference digest; ${rows.size} contextual reference cases, 1 whitespace check, ${rejected.size} rejections passed")
    }
}
