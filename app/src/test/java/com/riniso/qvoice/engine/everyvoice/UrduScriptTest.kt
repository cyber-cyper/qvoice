package com.riniso.qvoice.engine.everyvoice

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrduScriptTest {

    private val urdu = File("src/main/assets/${UrduScript.ASSET}").bufferedReader().use(::UrduScript)

    /** The app and tools/urdu/make_urdu.py must read the file alike: 1,300 words, by table, endings, pairs and rules. */
    @Test
    fun writesWordsAsTheToolDoes() {
        val rows = javaClass.getResourceAsStream("/everyvoice/urdu_words.tsv")!!.bufferedReader().readLines().filter { !it.startsWith("#") }
        assertTrue(rows.size > 1000)
        for (row in rows) {
            val (word, how, expected) = row.split('\t')
            assertEquals(word, expected to how, urdu.word(word))
        }
    }

    @Test
    fun everydaySentences() {
        for ((text, expected) in listOf(
            "السلام علیکم، آپ کیسے ہیں؟" to "अस्सलाम अलैकुम، आप कैसे हैं؟",
            "آج موسم بہت خوبصورت ہے۔" to "आज मौसम बहुत ख़ूबसूरत है۔",
            "براہ کرم اپنا موبائل فون بند کر دیں۔" to "बराह करम अपना मोबाइल फ़ोन बंद कर दें۔",
            "بچے پارک میں کرکٹ کھیل رہے ہیں۔" to "बच्चे पार्क में क्रिकेट खेल रहे हैं۔",
            "اس کتاب کی قیمت پانچ سو روپے ہے۔" to "इस किताब की क़ीमत पाँच सौ रुपये है۔",
            "عورت نے دروازہ کھولا" to "औरत ने दरवाज़ा खोला",
            "خدا حافظ" to "ख़ुदा हाफ़िज़",
        )) assertEquals(expected, urdu.convert(text))
    }

    @Test
    fun neighboursDecideWordsWrittenAlike() {
        assertEquals("मैं ठीक हूँ", urdu.convert("میں ٹھیک ہوں"))
        assertEquals("घर में", urdu.convert("گھر میں"))
        assertEquals("और मैं", urdu.convert("اور میں"))
        assertEquals("मैं ने कहा कि मैं", urdu.convert("میں نے کہا کہ میں"))
        assertEquals("उस ने", urdu.convert("اس نے"))
        assertEquals("इस लिए", urdu.convert("اس لیے"))
        assertEquals("उन का", urdu.convert("ان کا"))
        assertEquals("इन दिनों", urdu.convert("ان دنوں"))
        // A comma begins a new clause.
        assertEquals("जी، मैं", urdu.convert("جی، میں"))
    }

    @Test
    fun keyboardsThatWriteArabicLettersAndVowelMarks() {
        assertEquals(urdu.convert("کیا یہ ہے"), urdu.convert("كيا يه هے"))
        assertEquals(urdu.convert("محمد"), urdu.convert("مُحَمَّد"))
    }

    @Test
    fun everythingElseIsLeftAlone() {
        assertEquals("नमस्ते hello 25", urdu.convert("नमस्ते hello 25"))
        assertEquals("", urdu.convert(""))
        for (c in 0x600..0x6FF) urdu.convert("${c.toChar()} ب${c.toChar()} ${c.toChar()}ب") // must not throw
    }
}
