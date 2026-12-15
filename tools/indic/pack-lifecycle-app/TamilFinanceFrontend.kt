/* GPL-3.0-or-later. Explicit bounded INR grammar; no currency or range inference. */
package com.riniso.qvoice.research.indic

internal object TamilFinanceFrontend {
    private val amount="(?:0|[1-9][0-9]{0,8})(?:\\.[0-9]{2})?"
    private val scaled=Regex("(-?₹)((?:0|[1-9][0-9]{0,3})(?:\\.[0-9]{1,4})?) (lakh|crore)([.!?]?)")
    private val coefficient=Regex("-?₹(?:0|[1-9][0-9]{0,3})(?:\\.[0-9]{1,4})?")
    private val scale=Regex("(?:lakh|crore)[.!?]?")
    private val signed=Regex("-₹($amount)([.!?]?)")
    private val range=Regex("₹($amount)–₹($amount)([.!?]?)")
    fun join(words:List<String>):List<String> {
        // Do not let a detached separator bypass the adjacency gate.
        for (i in 1 until words.lastIndex) {
            if(words[i] in setOf("–", "-", "—") && words[i-1].any { it=='₹' } && words[i+1].any { it=='₹' }) {
                throw IllegalArgumentException("Use compact en-dash INR range")
            }
        }
        val out=mutableListOf<String>();var i=0
        while(i<words.size){
            if(i+1<words.size && coefficient.matches(words[i]) && scale.matches(words[i+1])){
                out.add(words[i]+" "+words[i+1]);i+=2
            }else{out.add(words[i]);i++}
        }
        return out
    }
    private fun paise(value:String):Long {
        val parts=value.split('.')
        return parts[0].toLong()*100+(parts.getOrNull(1)?.padEnd(2,'0')?.toLong()?:0)
    }
    private fun speak(paise:Long):String {
        require(paise in 0..99_999_999_999L){"INR amount outside supported range"}
        val whole=paise/100;val fraction=paise%100
        val raw="₹$whole"+if(fraction==0L) "" else "."+fraction.toString().padStart(2,'0')
        return TamilNumberFrontend.normalize(raw)
    }
    fun expand(word:String,next:String):String? {
        val result=scaled.matchEntire(word)?.let { m ->
            val (sign,value,unit,punct)=m.destructured
            // Fixed-point integer arithmetic: no floating rounding or currency conversion.
            val parts=value.split('.')
            val fixed=parts[0].toLong()*10000+(parts.getOrNull(1)?.padEnd(4,'0')?.toLong()?:0)
            val rupees=fixed*(if(unit=="lakh") 10L else 1000L)
            require(rupees<=999_999_999L){"Scaled INR amount too large"}
            require(sign=="₹" || rupees>0){"Negative zero"}
            (if(sign=="-₹") "மைனஸ் " else "")+speak(rupees*100)+punct
        } ?: signed.matchEntire(word)?.let { m ->
            val (value,punct)=m.destructured;val n=paise(value);require(n>0){"Negative zero"}
            "மைனஸ் "+speak(n)+punct
        } ?: range.matchEntire(word)?.let { m ->
            val (first,last,punct)=m.destructured;val a=paise(first);val b=paise(last)
            require(a<b){"Ascending distinct INR endpoints required"}
            speak(a)+" முதல் "+speak(b)+" வரை"+punct
        } ?: return null
        require(!next.startsWith("ரூபாய்") && !next.startsWith("பைசா") && !next.startsWith("லட்சம்") && !next.startsWith("கோடி")){"Duplicate financial unit"}
        return result
    }
}
internal object TamilFinanceFixture {
    const val TEXT="மதிப்பு ₹1.25 lakh. இழப்பு -₹500. வரம்பு ₹5–₹10."
    const val EXPECTED="மதிப்பு ஒரு லட்சத்து இருபத்து ஐந்தாயிரம் ரூபாய். இழப்பு மைனஸ் ஐநூறு ரூபாய். வரம்பு ஐந்து ரூபாய் முதல் பத்து ரூபாய் வரை."
    val rejected=listOf("₹1.2lakh","₹1 million","1 lakh","₹01 lakh","₹1,000 lakh","₹1.12345 lakh","₹100 crore","-₹0","-₹0.00","-₹0 lakh","-₹5.5","+₹5","₹10–₹5","₹5–₹5","₹5-₹10","₹5–10","5–10","₹5 – ₹10","₹5–₹10 ரூபாய்","₹1 lakh ரூபாய்","₹1 lakh லட்சம்","₹1 lakh 5","5 ₹1 lakh","₹1 lakh kg","₹1௨ lakh","₹1 lakh%","₹1 crore கோடி","₹5–₹10%","₹5–₹10 kg","₹1000000000–₹1000000001")
}
