/* GPL-3.0-or-later. Private explicit measurement grammar, no unit inference. */
package com.riniso.qvoice.research.indic

internal object TamilMeasurementFrontend {
    val units = mapOf(
        "km" to "கிலோமீட்டர்", "m" to "மீட்டர்", "cm" to "சென்டிமீட்டர்", "mm" to "மில்லிமீட்டர்",
        "kg" to "கிலோகிராம்", "g" to "கிராம்", "mg" to "மில்லிகிராம்", "t" to "டன்",
        "L" to "லிட்டர்", "mL" to "மில்லிலிட்டர்", "m²" to "சதுர மீட்டர்", "ft²" to "சதுர அடி",
        "ha" to "ஹெக்டேர்", "acre" to "ஏக்கர்", "°C" to "டிகிரி செல்சியஸ்", "°F" to "டிகிரி ஃபாரன்ஹீட்"
    )
    private val quantity = Regex("-?[0-9௦-௯,]{1,13}(?:\\.[0-9௦-௯]{1,4})?")
    private val unitToken = Regex("(${units.keys.joinToString("|"){ Regex.escape(it) }})([.!?]?)")
    /** Preserve the numeric token for the existing adjacency gate. Only exact separated symbols merge. */
    fun join(words: List<String>): List<String> {
        val result=mutableListOf<String>(); var i=0
        while(i<words.size) {
            val word=words[i]
            if(quantity.matches(word) && i+1<words.size && unitToken.matches(words[i+1])) {
                result.add("$word ${words[i+1]}"); i+=2
            } else { result.add(word); i++ }
        }
        return result
    }
    fun expand(word:String, next:String):String? {
        val space=word.indexOf(' ')
        if(space<0)return null
        val body=word.substring(0,space)
        val match=unitToken.matchEntire(word.substring(space+1)) ?: return null
        val (symbol,punct)=match.destructured
        require(quantity.matches(body)) { "Invalid measurement" }
        val negative=body.startsWith('-')
        require(!negative || symbol in setOf("°C","°F")) { "Negative quantities only for temperature" }
        val magnitude=body.removePrefix("-")
        require(!negative || magnitude.any { it in '1'..'9' || it in '௧'..'௯' }) { "Negative zero temperature is unsupported" }
        val spokenUnit=units.getValue(symbol)
        require(!next.startsWith(spokenUnit.substringBefore(' '))) { "Duplicate measurement unit" }
        // Reuse exactly the existing grouping, numeral-script, leading-zero, decimal and range gates.
        val spoken=TamilNumberFrontend.normalize(magnitude)
        return (if(negative) "மைனஸ் " else "")+spoken+" "+spokenUnit+punct
    }
}
internal object TamilMeasurementFixture {
    const val TEXT="தூரம் 12.5 km. எடை 3 kg. வெப்பநிலை -5 °C."
    const val EXPECTED="தூரம் பன்னிரண்டு புள்ளி ஐந்து கிலோமீட்டர். எடை மூன்று கிலோகிராம். வெப்பநிலை மைனஸ் ஐந்து டிகிரி செல்சியஸ்."
    val rejected=listOf("5kg","5 km/h","5 KG","5 ml","5 kg,","5 kg kg","5 kg கிலோகிராம்","5 kg 6 kg","5 6 kg","-5 kg","+5 °C","-0 °C","-0.00 °F","5–10 kg","5-10 kg","₹5 kg","5% kg","5. kg","01 kg","1,00 kg","1௨ kg","5.12345 kg","1000000000 kg","5 m2","5 lb","2026-12-14 kg","நேரம் 09:05 kg","5 ° C","kg 5","5 kg 😀")
}
