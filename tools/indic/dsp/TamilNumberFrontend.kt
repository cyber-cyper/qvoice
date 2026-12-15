/* GPL-3.0-or-later. Bounded Tamil numeric normalization for research.
 * Number forms follow the reviewed Indic Tiny TTS MIT-licensed numbers.py;
 * see docs/TAMIL-NORMALIZATION-32B2C3.md for attribution and scope. */
package com.riniso.qvoice.research.indic

import java.text.Normalizer

object TamilNumberFrontend {
    private val base = "பூஜ்ஜியம் ஒன்று இரண்டு மூன்று நான்கு ஐந்து ஆறு ஏழு எட்டு ஒன்பது பத்து பதினொன்று பன்னிரண்டு பதின்மூன்று பதினான்கு பதினைந்து பதினாறு பதினேழு பதினெட்டு பத்தொன்பது".split(' ')
    private val tens = "இருபது முப்பது நாற்பது ஐம்பது அறுபது எழுபது எண்பது தொண்ணூறு".split(' ')
    private val tensLink = "இருபத்து முப்பத்து நாற்பத்து ஐம்பத்து அறுபத்து எழுபத்து எண்பத்து தொண்ணூற்று".split(' ')
    private val hundreds = "நூறு இருநூறு முந்நூறு நானூறு ஐநூறு அறுநூறு எழுநூறு எண்ணூறு தொள்ளாயிரம்".split(' ')
    private val hundredsLink = "நூற்று இருநூற்று முந்நூற்று நானூற்று ஐநூற்று அறுநூற்று எழுநூற்று எண்ணூற்று தொள்ளாயிரத்து".split(' ')
    fun cardinal(n: Int): String {
        require(n in 0..999_999_999)
        return when {
            n >= 10_000_000 -> scale(n,10_000_000,"கோடி","கோடியே")
            n >= 100_000 -> scale(n,100_000,"லட்சம்","லட்சத்து")
            n < 20 -> base[n]
            n < 100 -> if(n%10==0) tens[n/10-2] else tensLink[n/10-2]+" "+base[n%10]
            n < 1000 -> if(n%100==0) hundreds[n/100-1] else hundredsLink[n/100-1]+" "+cardinal(n%100)
            else -> {
                val q=n/1000; val r=n%1000
                val stem=when(q){1->"ஆயிர";5->"ஐயாயிர";else->cardinal(q).removeSuffix("ு")+"ாயிர"}
                if(r==0) stem+"ம்" else stem+"த்து "+cardinal(r)
            }
        }
    }
    private fun scale(n:Int, divisor:Int, final:String, linked:String):String {
        val q=n/divisor; val r=n%divisor
        val prefix=if(q==1) "ஒரு" else cardinal(q)
        return if(r==0) "$prefix $final" else "$prefix $linked ${cardinal(r)}"
    }
    private val numeric = Regex("(₹?)([0-9௦-௯,]{1,13})(?:\\.([0-9௦-௯]{1,4}))?(%?)([.!?]?)")
    private val western = Regex("[0-9]{1,3}(?:,[0-9]{3})+")
    private val indian = Regex("[0-9]{1,2}(?:,[0-9]{2})+,[0-9]{3}")
    private fun ascii(s:String)=s.map { if(it in '௦'..'௯') '0'+(it-'௦') else it }.joinToString("")
    /** Standalone bounded numeric grammar; decimals are quantities, not dates or times. */
    fun normalize(raw: String): String {
        require(raw.length in 1..400) { "Research input limit: 400 characters" }
        val expanded = expand(raw)
        require(expanded.length<=400) { "Expanded text exceeds 400 characters" }
        TamilTokenFrontend.encodeNormalized(expanded)
        return expanded
    }
    /** Document-only normalization. Numeric context is checked across all prospective boundaries. */
    internal fun expandDocument(raw: String): String {
        require(raw.length in 1..4000) { "Document input limit: 4000 characters" }
        val expanded = expand(raw.replace(Regex("[\\r\\n\\t]+"), " "))
        require(expanded.length <= 8000) { "Expanded document exceeds 8000 characters" }
        return expanded
    }
    private fun expand(raw: String): String {
        require(raw.none { it.isISOControl() }) { "Use single-line Tamil text" }
        val text=Normalizer.normalize(raw, Normalizer.Form.NFC).trim(' ').replace(Regex(" +")," ")
        require(text.isNotEmpty()) { "Enter Tamil text" }
        val words=text.split(' ')
        val expanded=words.mapIndexed { i,w ->
            if(w.none { it.isDigit() || it=='₹' || it=='%' }) w
            else {
                val m=numeric.matchEntire(w) ?: throw IllegalArgumentException("Use standalone numbers up to 999999999, valid commas, decimals, ₹12.50 or 5%; write dates and times in Tamil words")
                val (rupee,body,fraction,percent,punct)=m.destructured
                require(rupee.isEmpty() || percent.isEmpty()) { "Ambiguous currency and percent" }
                val digits=(body+fraction).filter { it!=',' }
                require(digits.all { it in '0'..'9' } || digits.all { it in '௦'..'௯' }) { "Mixed numeral scripts" }
                val grouped=ascii(body)
                require(',' !in grouped || western.matches(grouped) || indian.matches(grouped)) { "Invalid comma grouping" }
                val integer=grouped.replace(",","")
                require(integer.length in 1..9 && (integer.length==1 || integer[0]!='0')) { "Write leading-zero or oversized numbers in Tamil words" }
                val frac=ascii(fraction)
                require(rupee.isEmpty() || frac.isEmpty() || frac.length==2) { "Use exactly two currency decimal digits" }
                // Reject whitespace-separated numeric lists/identifiers and duplicate currency/percentage units.
                require(i==0 || words[i-1].none { it.isDigit() || it=='₹' || it=='%' }) { "Separate numbers with Tamil words" }
                val next=words.getOrNull(i+1).orEmpty()
                require(!(rupee.isNotEmpty() && (next.startsWith("ரூபாய்") || next.startsWith("பைசா"))) && !(percent.isNotEmpty() && next.startsWith("சதவீதம்"))) { "Duplicate numeric unit" }
                val previous=words.getOrNull(i-1).orEmpty()
                require(frac.isEmpty() || rupee.isNotEmpty() || percent.isNotEmpty() ||
                    (!next.startsWith("மணி") && !next.startsWith("நிமிடம்") && previous !in setOf("காலை","மாலை","இரவு","மதியம்","நள்ளிரவு"))) { "Write clock times in Tamil words" }
                val value=integer.toInt()
                val spoken=if(rupee.isNotEmpty()) {
                    val paise=frac.toIntOrNull() ?: 0
                    val whole=if(value>0 || paise==0) cardinal(value)+" ரூபாய்" else ""
                    listOf(whole,if(paise>0) cardinal(paise)+" பைசா" else "").filter { it.isNotEmpty() }.joinToString(" ")
                } else cardinal(value)+(if(frac.isNotEmpty()) " புள்ளி "+frac.map { cardinal(it-'0') }.joinToString(" ") else "")+(if(percent.isNotEmpty()) " சதவீதம்" else "")
                spoken+punct
            }
        }.joinToString(" ")
        return expanded
    }
}
