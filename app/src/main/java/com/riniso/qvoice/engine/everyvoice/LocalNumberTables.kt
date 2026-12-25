package com.riniso.qvoice.engine.everyvoice

/**
 * Numbers 0–99 that follow no short rule, from Google's UniNum
 * (github.com/google/UniNum, revision b3d9064, Apache-2.0, files yor.tsv,
 * hil.tsv, hne.tsv, npi.tsv and hat.tsv), unchanged but for Unicode NFC.
 */
internal object LocalNumberTables {
    val yoruba: List<String> = (
        "òdo|ọ̀kan|èjì|ẹ̀ta|ẹ̀rin|àrún|ẹ̀fà|èje|ẹ̀jọ|ẹ̀sán|" +
        "ẹ̀wá|ọ̀kànlá|èjìlá|ẹ̀tàlá|ẹ̀rìnlá|ẹ̀ẹ́dógún|ẹ̀rìndínlógún|ẹ̀tàdínlógún|èjìdínlógún|ọ̀kàndínlógún|" +
        "ogún|ọ̀kànlélógún|èjìlélógún|ẹ̀tàlélógún|ẹ̀rìnlélógún|árùndínlọ́gbọ̀n|ẹ̀rìndínlọ́gbọ̀n|ẹ̀tàdínlọ́gbọ̀n|èjìdínlọ́gbọ̀n|ọ̀kàndínlọ́gbọ̀n|" +
        "ọgbọ̀n|ọ̀kànlélọ́gbọ̀n|èjìlélọ́gbọ̀n|ẹ̀tàlélọ́gbọ̀n|ẹ̀rìnlélọ́gbọ̀n|àrùndínlógójì|ẹ̀rìndínlógójì|ẹ̀tàdínlógójì|èjìdínlógójì|ọ̀kàndínlógójì|" +
        "ogójì|ọ̀kànlélógójì|èjìlélógójì|ẹ̀tàlélógójì|ẹ̀rìnlélógójì|àrùndínlàádọ́ta|ẹ̀rìndínlàádọ́ta|ẹ̀tàdínlàádọ́ta|èjìdínlàádọ́ta|ọ̀kàndínlàádọ́ta|" +
        "àádọ́ta|ọ̀kànlélàádọ́ta|èjìlélàádọ́ta|ẹ̀tàlélàádọ́ta|ẹ̀rìnlélàádọ́ta|àrùndínlọ́gọ́ta|ẹ̀rìndínlọ́gọ́ta|ẹ̀tàdínlọ́gọ́ta|èjìdínlọ́gọ́ta|ọ̀kàndínlọ́gọ́ta|" +
        "ọgọ́ta|ọ̀kànlélọ́gọ́ta|èjìlélọ́gọ́ta|ẹ̀tàlélọ́gọ́ta|ẹ̀rìnlélọ́gọ́ta|àrùndínlàádọ́rìín|ẹ̀rìndínlàádọ́rìín|ẹ̀tàdínlàádọ́rìín|èjìdínlàádọ́rìín|ọ̀kàndínlàádọ́rìín|" +
        "àádọ́rin|ọ̀kànléláàdọ́rin|èjìléláàdọ́rin|ẹ̀tàléláàdọ́rin|ẹ̀rìnléláàdọ́rin|àrùndínlọ́gọ́rin|ẹ̀rìndínlọ́gọ́rin|ẹ̀tàdínlọ́gọ́rin|èjìdínlọ́gọ́rin|ọ̀kàndínlọ́gọ́rin|" +
        "ọgọ́rin|ọ̀kànlélọ́gọ́rin|èjìlélọ́gọ́rin|ẹ̀tàlélọ́gọ́rin|ẹ̀rìnlélọ́gọ́rin|àrùndínlàádọ́rùún|ẹ̀rìndínlàádọ́rùún|ẹ̀tàdínlàádọ́rùún|èjìdínlàádọ́rùún|ọ̀kàndínlàádọ́rùún|" +
        "àádọ́rùún|ọ̀kànlélàádọ́rùún|èjìlélàádọ́rùún|ẹ̀tàlélàádọ́rùún|ẹ̀rìnlélàádọ́rùún|àrùndínlọ́gọ́rùún|ẹ̀rìndínlọ́gọ́rùún|ẹ̀tàdínlọ́gọ́rùún|èjìdínlọ́gọ́rùún|ọ̀kàndínlọ́gọ́rùún"
        ).split('|')

    val hiligaynon: List<String> = (
        "sero|isa|duha|tatlo|apat|lima|anom|pito|walo|syam|" +
        "pulo|onse|dose|trese|katorse|kinse|dese says|dese syete|dese otso|dese nwebe|" +
        "baynte|baynte uno|baynte dos|baynte tres|baynte kwatro|baynte singko|baynte says|baynte syete|baynte otso|baynte nwebe|" +
        "traynta|trantay uno|trantay dos|trantay tres|trantay kwatro|trantay singko|trantay says|trantay syete|trantay otso|trantay nwebe|" +
        "kwarenta|kwarentay uno|kwarentay dos|kwarentay tres|kwarentay kwatro|kwarentay singko|kwarentay says|kwarentay syete|kwarentay otso|kwarentay nwebe|" +
        "singkwenta|singkwentay uno|singkwentay dos|singkwentay tres|singkwentay kwatro|singkwentay singko|singkwentay says|singkwentay syete|singkwentay otso|singkwentay nwebe|" +
        "sisenta|sisentay uno|sisentay dos|sisentay tres|sisentay kwatro|sisentay singko|sisentay says|sisentay syete|sisentay otso|sisentay nwebe|" +
        "sitenta|sitentay uno|sitentay dos|sitentay tres|sitentay kwatro|sitentay singko|sitentay says|sitentay syete|sitentay otso|sitentay nwebe|" +
        "otsenta|otsentay uno|otsentay dos|otsentay tres|otsentay kwatro|otsentay singko|otsentay says|otsentay syete|otsentay otso|otsentay nwebe|" +
        "nobenta|nobentay uno|nobentay dos|nobentay tres|nobentay kwatro|nobentay singko|nobentay says|nobentay syete|nobentay otso|nobentay nwebe"
        ).split('|')

    val chhattisgarhi: List<String> = (
        "शून्य|एक|दू|तीन|चार|पांच|छे|सात|आठ|नउ|" +
        "दस|ग्यारा|बारा|तेरा|चउदा|पंदरा|सोला|सतरा|अठरा|उन्नीस|" +
        "बीस|इक्कीस|बाइस|तेइस|चउबीस|पच्चीस|छब्बीस|सत्तइस|अट्ठइस|ऊंतीस|" +
        "तीस|एकतीस|बत्तीस|तेंतीस|चौतीस|पैंतीस|छत्तीस|सैंतीस|अड़तीस|ऊंचालीस|" +
        "चालीस|इकचालीस|बियालीस|तिरालीस|चौआलीस|पैंतालीस|छियालीस|सैंतालीस|अड़तालीस|उंचास|" +
        "पचास|इनकावन|बावन|तीरपन|चउवन|पचपन|छप्पन|संतावन|अंठावन|उंसठ|" +
        "साठ|इकसठ|बैसठ|तीरसठ|चउसठ|पैंसठ|छियासठ|सड़सठ|अड़सठ|उन्हत्तर|" +
        "सत्तर|इकहत्तर|बहत्तर|तिहत्तर|चउहत्तर|पचहत्तर|छिहत्तर|ससत्तर|अटहत्तर|उन्यासी|" +
        "अस्सी|इक्यासी|ब्यासी|तिरासी|चउरासी|पच्यासी|छियासी|सतियासी|अठियासी|नवासी|" +
        "नब्बे|इन्कान्बे|बियान्बे|तिरान्बे|चउरान्बे|पिचान्बे|छियान्बे|सन्तान्बे|अन्ठान्बे|निनान्बे"
        ).split('|')

    val nepali: List<String> = (
        "शून्य|एक|दुई|तिन|चार|पाँच|छ|सात|आठ|नौ|" +
        "दस|एघार|बाह्र|तेह्र|चौध|पन्ध्र|सोह्र|सत्र|अठार|उन्नाइस|" +
        "बिस|एक्काइस|बाइस|तेइस|चौबिस|पच्चिस|छब्बिस|सत्ताइस|अट्ठाइस|उनन्तिस|" +
        "तिस|एकतिस|बत्तिस|तेत्तिस|चौतिस|पैँतिस|छत्तिस|सैँतिस|अठ्तिस|उनन्चालिस|" +
        "चालिस|एकचालिस|बयालिस|त्रिचालिस|चवालिस|पैँतालिस|छयालिस|सतचालिस|अठचालिस|उनन्चास|" +
        "पचास|एकाउन्न|बाउन्न|त्रिपन्न|चवन्न|पचपन्न|छपन्न|सन्ताउन्न|अन्ठाउन्न|उनन्साट्ठी|" +
        "साठी|एकसट्ठी|बैसट्ठी|त्रिसट्ठी|चौँसट्ठी|पैँसट्ठी|छैसट्ठी|सतसट्ठी|अठसट्ठी|उनन्सत्तरी|" +
        "सत्तरी|एकहत्तर|बहत्तर|त्रिहत्तर|चौहत्तर|पचहत्तर|छयत्तर|सतहत्तर|अठहत्तर|उनासी|" +
        "असी|एकासी|बयासी|त्रियासी|चौरासी|पचासी|छयासी|सतासी|अठासी|उनान्नब्बे|" +
        "नब्बे|एकानब्बे|बयानब्बे|त्रियानब्बे|चौरानब्बे|पञ्चानब्बे|छयानब्बे|सन्तानब्बे|अन्ठानब्बे|उनान्सय"
        ).split('|')

    val haitian: List<String> = (
        "zewo|en|de|twa|kat|senk|sis|sèt|uit|nèf|" +
        "dis|onz|douz|trèz|katòz|kenz|sèz|disèt|dizuit|diznèf|" +
        "ven|venteyen|vennde|venntwa|vennkat|vennsenk|vennsis|vennsèt|ventuit|ventnèf|" +
        "trant|tranteyen|trannde|tranntwa|trannkat|trannsenk|trannsis|trannsèt|trantuit|trantnèf|" +
        "karant|karanteyen|karannde|karanntwa|karannkat|karannsenk|karannsis|karannsèt|karantuit|karantnèf|" +
        "senkant|senkanteyen|senkannde|senkanntwa|senkannkat|senkannsenk|senkannsis|senkannsèt|senkantuit|senkantnèf|" +
        "swasant|swasanteyen|swasannde|swasanntwa|swasannkat|swasannsenk|swasannsis|swasannsèt|swasantuit|swasantnèf|" +
        "swasanndis|swasannonz|swasanndouz|swasanntrèz|swasannkatòz|swasannkenz|swasannsèz|swasanndisèt|swasanndizuit|swasanndiznèf|" +
        "katreven|katrevenen|katrevende|katreventwa|katrevenkat|katrevensenk|katrevensis|katrevensèt|katrevenuit|katrevennèf|" +
        "katrevendis|katrevenonz|katrevendouz|katreventrèz|katrevenkatòz|katrevenkenz|katrevensèz|katrevendisèt|katrevendizuit|katrevendiznèf"
        ).split('|')
}
