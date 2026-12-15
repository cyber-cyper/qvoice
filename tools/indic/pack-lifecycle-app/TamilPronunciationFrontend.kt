/* GPL-3.0-or-later. Private, immutable Tamil pronunciation dictionary.
 * Compiled-in candidate readings only; no file import, user storage or language guessing.
 */
package com.riniso.qvoice.research.indic

internal class TamilPronunciationDictionary(entries: List<Pair<String,String>>) {
    private val readings: Map<String,String>
    private val token=Regex("([A-Za-z]{2,24})([.!?,;:]?)")
    init {
        require(entries.size in 1..128) { "Dictionary size outside limit" }
        val checked=linkedMapOf<String,String>()
        val reserved=setOf("km","m","cm","mm","kg","g","mg","t","L","mL","ha","acre","lakh","crore","INR","AM","PM")
        for ((key,value) in entries) {
            require(key.matches(Regex("[A-Za-z]{2,24}")) && key !in reserved) { "Invalid or reserved dictionary key" }
            require(!checked.containsKey(key)) { "Duplicate dictionary key" }
            require(value.length in 1..64 && value.matches(Regex("[\\u0B83-\\u0BCD]+(?: [\\u0B83-\\u0BCD]+)*"))) { "Use canonical Tamil words only" }
            TamilTokenFrontend.encodeNormalized(value)
            require(value.split(' ').all { word -> word.any { it.isLetter() } }) { "Every reading word must contain a letter" }
            checked[key]=value
        }
        readings=checked.toMap()
    }
    val size:Int get()=readings.size
    fun expand(word:String):String {
        val match=token.matchEntire(word) ?: return word
        val (key,punct)=match.destructured
        return readings[key]?.let { it+punct } ?: word
    }
}
internal object TamilPronunciationFrontend {
    const val REVISION=1
    // Preserve the twelve verified abbreviation spellings exactly.
    val loanwords=listOf(
        "Budget" to "பட்ஜெட்", "Bank" to "பேங்க்", "Report" to "ரிப்போர்ட்",
        "Meeting" to "மீட்டிங்", "School" to "ஸ்கூல்", "College" to "காலேஜ்",
        "Internet" to "இன்டர்நெட்", "Mobile" to "மொபைல்"
    )
    private val dictionary=TamilPronunciationDictionary(TamilAbbreviationFrontend.readings.toList()+loanwords)
    val size:Int get()=dictionary.size
    fun expand(word:String)=dictionary.expand(word)
}
internal object TamilPronunciationFixture {
    const val TEXT="Budget அறிக்கை வந்தது. Bank Meeting நடந்தது. Mobile தகவல் வந்தது."
    const val EXPECTED="பட்ஜெட் அறிக்கை வந்தது. பேங்க் மீட்டிங் நடந்தது. மொபைல் தகவல் வந்தது."
    val rejected=listOf("budget","BUDGET","Banking","Meeting2","Bank-Report","Bank/Report","(Bank)","Bank..","தமிழ்Bank","Bankதமிழ்","Bank_","Bank😀","Bank\u200b","Ｂａｎｋ","Banκ","Bank%","₹5Bank","Bank5","Report:Meeting","Unlisted")
}
