/* GPL-3.0-or-later. Private case-sensitive, standalone abbreviation dictionary.
 * Literal letter readings, not unrestricted transliteration or acronym expansion.
 */
package com.riniso.qvoice.research.indic

internal object TamilAbbreviationFrontend {
    val readings = mapOf(
        "IAS" to "ஐ ஏ எஸ்",
        "IPS" to "ஐ பி எஸ்",
        "UPSC" to "யு பி எஸ் சி",
        "GST" to "ஜி எஸ் டி",
        "RBI" to "ஆர் பி ஐ",
        "UGC" to "யு ஜி சி",
        "CEO" to "சி ஈ ஓ",
        "AI" to "ஏ ஐ",
        "IT" to "ஐ டி",
        "CCTV" to "சி சி டி வி",
        "PDF" to "பி டி எஃப்",
        "OTP" to "ஓ டி பி"
    )
    private val token=Regex("([A-Z]{2,5})([.!?,;:]?)")
    fun expand(word:String):String {
        val match=token.matchEntire(word) ?: return word
        val (key,punct)=match.destructured
        return readings[key]?.let { it+punct } ?: word
    }
}
internal object TamilAbbreviationFixture {
    const val TEXT="IAS அதிகாரி அறிக்கை படித்தார். GST தகவல் PDF வடிவில் உள்ளது. RBI அறிவிப்பு வந்தது."
    const val EXPECTED="ஐ ஏ எஸ் அதிகாரி அறிக்கை படித்தார். ஜி எஸ் டி தகவல் பி டி எஃப் வடிவில் உள்ளது. ஆர் பி ஐ அறிவிப்பு வந்தது."
    val rejected=listOf("ias","Ias","I.A.S.","IAS2","IAS-IPS","IAS/IPS","(IAS)","IAS..","IAS:IPS","தமிழ்IAS","IASதமிழ்","IAS_","XYZ","NASA","English","hello","PDFs","GST%","GST5","₹5GST","IAS​","ＩＡＳ","IΑS","IAS😀")
}
