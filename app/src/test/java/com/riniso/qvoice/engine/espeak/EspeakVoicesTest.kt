package com.riniso.qvoice.engine.espeak

import org.junit.Assert.assertEquals
import org.junit.Test

/** The voice list as libqvoice-espeak.so returns it (lines captured from the real library, slice 47). */
class EspeakVoicesTest {

    private val real = arrayOf(
        "inc/ur\tUrdu\t1\t5:ur",
        "gmw/en-GB-scotland\tEnglish (Scotland)\t1\t5:en-gb-scotland 4:en",
        "sit/cmn\tChinese (Mandarin, latin as English)\t1\t5:cmn 5:zh-cmn 5:zh",
        "gmq/is\tIcelandic\t1\t5:is",
    )

    @Test
    fun readsEveryFieldInESpeakNgsOrder() {
        val voices = EspeakVoices.parse(real)
        assertEquals(4, voices.size)
        assertEquals(EspeakVoice("inc/ur", "Urdu", listOf("ur"), listOf(5), 1), voices[0])
        // The voice's own tag stays first even though plain "en" has a lower priority.
        assertEquals("en-gb-scotland", voices[1].language)
        assertEquals(listOf(5, 4), voices[1].priorities)
        assertEquals(listOf("cmn", "zh-cmn", "zh"), voices[2].languages)
        assertEquals("Icelandic", voices[3].name)
    }

    @Test
    fun skipsLinesThatDoNotFit() {
        val voices = EspeakVoices.parse(arrayOf(
            "", "no tabs here", "\tNameless\t1\t5:xx", "a/b\tNo languages\t1\t", "a/c\tBad pairs\t1\tx:yy :zz 5:",
            "gmq/is\tIcelandic\tnot-a-number\t5:is",
        ))
        assertEquals(listOf("gmq/is"), voices.map { it.identifier })
        assertEquals(0, voices.single().gender)
    }
}
