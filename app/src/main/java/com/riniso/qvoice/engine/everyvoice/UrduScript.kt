package com.riniso.qvoice.engine.everyvoice

import java.io.BufferedReader
import java.text.Normalizer

/**
 * Urdu in its own script → the Devanagari the Urdu voice learned (D-075).
 * Urdu script leaves out short vowels, so this looks words up
 * (assets/everyvoice/urdu.txt, written by tools/urdu/make_urdu.py) and only
 * guesses what isn't there, in this order: a known word, a known word with
 * an ending, two known words run together, and letter rules. Every word gets
 * an answer. Text already in Devanagari passes unchanged.
 *
 * Three little words are written alike and said differently; their
 * neighbours decide: میں (मैं "I", में "in"), اس (उस, इस) and ان (उन, इन).
 */
class UrduScript(source: BufferedReader) {
    /** null: the rules write this word correctly; it is listed because endings and pairs need to know it exists. */
    private val words = HashMap<String, String?>(50_000)
    private val rules = HashMap<String, String>(12_000)
    private val endings = HashMap<String, String>()
    private var first: Set<String> = emptySet()
    private var last: Set<String> = emptySet()

    init {
        var inRules = false
        source.forEachLine { line ->
            val tab = line.indexOf('\t')
            when {
                line.isEmpty() || line[0] == '#' -> Unit
                line == "R" -> inRules = true
                inRules -> rules[line.substring(0, tab)] = line.substring(tab + 1)
                line.startsWith("E ") -> line.drop(2).split(' ').forEach { val (a, b) = it.split('='); endings[a] = b.replace('|', ' ') }
                line.startsWith("F ") -> first = line.drop(2).split(' ').toSet()
                line.startsWith("L ") -> last = line.drop(2).split(' ').toSet()
                tab > 0 -> words[line.substring(0, tab)] = line.substring(tab + 1)
                else -> words[line] = null
            }
        }
    }

    private fun known(w: String): String? = words[w] ?: if (w in words) byRules(w) else null

    fun convert(text: String): String {
        val t = normal(text)
        val found = word.findAll(t).toList()
        if (found.isEmpty()) return text
        val out = StringBuilder(t.length * 2)
        var at = 0
        for ((i, m) in found.withIndex()) {
            val gap = t.substring(at, m.range.first)
            // The neighbour only counts when nothing but a space is between.
            val before = found.getOrNull(i - 1)?.value?.takeIf { gap.isBlank() }
            val after = found.getOrNull(i + 1)?.takeIf { t.substring(m.range.last + 1, it.range.first).isBlank() }?.value
            out.append(gap).append(inContext(m.value, before, after) ?: word(m.value).first)
            at = m.range.last + 1
        }
        return out.append(t, at, t.length).toString()
    }

    private fun inContext(w: String, before: String?, after: String?): String? = when (w) {
        "میں" -> if (before == null || before in beforeI || after == "نے") "मैं" else "में"
        "اس" -> if (after in postpositions) "उस" else "इस"
        "ان" -> if (after in postpositions) "उन" else "इन"
        else -> null
    }

    /** One word, and which step wrote it (for the tests). */
    internal fun word(w: String): Pair<String, String> {
        known(w)?.let { return it to "table" }
        // لڑکی → لڑکیاں, لڑکیوں
        if (w.endsWith("یاں")) girl(w)?.let { return it + "ियाँ" to "ending" }
        for (n in 1..minOf(4, w.length - 2)) {
            val ending = endings[w.takeLast(n)] ?: continue
            val stem = known(w.dropLast(n)) ?: continue
            return add(stem, ending) to "ending"
        }
        if (w.endsWith("یوں")) girl(w)?.let { return it + "ियों" to "ending" }
        for (i in 2 until w.length) {
            val a = w.substring(0, i)
            val b = w.substring(i)
            if (b in last && (a.length > 2 || a in first) && a in words) return "${known(a)} ${known(b)}" to "split"
        }
        for (i in 1 until w.length - 2) {
            val a = w.substring(0, i)
            val b = w.substring(i)
            if (a in first && b in words && b[0] !in "ھںئؤ") return "${known(a)} ${known(b)}" to "split"
        }
        return byRules(w) to "rules"
    }

    private fun girl(w: String): String? = known(w.dropLast(2))?.takeIf { it.endsWith("ी") }?.dropLast(1)

    private fun add(stem: String, ending: String): String {
        val sign = signs[ending[0]]
        return when {
            stem.endsWith("ी") && ending[0] == 'ए' -> stem.dropLast(1) + "ि" + ending
            stem.endsWith("ी") && ending[0] in "ओआ" -> stem.dropLast(1) + "िय" + sign + ending.drop(1)
            sign != null && isConsonant(stem.last()) -> stem + sign + ending.drop(1)
            else -> stem + ending
        }
    }

    /** For each letter the longest known surroundings decide; how the letter before ended is part of them. */
    private fun byRules(w: String): String {
        val letters = letter.findAll(w).map { it.value }.toList()
        var out = ""
        var before = "^"
        for (i in letters.indices) {
            var fragment = ""
            for (k in SHAPES.indices.reversed()) {
                val (l, r, s) = SHAPES[k]
                val key = buildString {
                    append('A' + k)
                    for (j in i - l until i) append(letters.getOrElse(j) { "#" })
                    append('<').append(letters[i]).append('>')
                    for (j in i + 1..i + r) append(letters.getOrElse(j) { "#" })
                    if (s == 1) append(before)
                }
                fragment = rules[key] ?: continue
                break
            }
            out = join(out, fragment)
            before = endOf(fragment)
        }
        return nfc(out.removeSuffix("$VIRAMA"))
    }

    private fun join(a: String, b: String): String = when {
        b.isEmpty() || a.isEmpty() || a.last() != VIRAMA -> a + b
        b[0] == 'अ' -> a.dropLast(1) + b.drop(1)
        b[0] in signs -> a.dropLast(1) + signs[b[0]] + b.drop(1)
        else -> a + b
    }

    companion object {
        const val ASSET = "everyvoice/urdu.txt"

        private const val VIRAMA = '्'

        /** Letters before, letters after, whether the end of the previous letter counts: make_urdu.py's SHAPES. */
        private val SHAPES = listOf(
            Triple(0, 0, 0), Triple(0, 0, 1), Triple(0, 1, 0), Triple(0, 1, 1), Triple(1, 1, 1), Triple(0, 2, 1), Triple(1, 2, 1),
            Triple(2, 1, 1), Triple(2, 2, 1), Triple(1, 3, 1), Triple(2, 3, 1), Triple(3, 2, 1), Triple(3, 3, 1), Triple(4, 4, 1),
        )
        private val signs = "आइईउऊऋएऐओऔऑऍ".toList().zip("ािीुूृेैोौॉॅ".toList()).toMap()

        private val word = Regex("[\u0621-\u063A\u0641-\u064A\u0674-\u06D3]+")
        private val letter = Regex(".ھ?")
        private val marks = Regex("[\u064B-\u065B\u0670\u0640\u200B-\u200F]")
        private val wrongAspirate = Regex("([^کگچجٹڈتدپبڑ])ھ")

        /** Words after which میں is "I": they begin a clause. After anything else it is "in". */
        private val beforeI = "اور کہ لیکن مگر تو جب اگر کیونکہ پھر آج کل اب ابھی شاید کیا ہاں نہیں جی کاش اگرچہ چونکہ بلکہ جبکہ ورنہ یا".split(' ').toSet()
        private val postpositions = "نے کا کی کے کو سے پر میں تک".split(' ').toSet()

        /** One spelling for letters keyboards write in several ways; vowel marks and joiners are dropped. */
        internal fun normal(text: String): String {
            var t = Normalizer.normalize(text, Normalizer.Form.NFKC)
            for ((a, b) in listOf('ك' to 'ک', 'ي' to 'ی', 'ى' to 'ی', 'ه' to 'ہ', 'ۃ' to 'ت', 'ە' to 'ہ')) t = t.replace(a, b)
            return marks.replace(wrongAspirate.replace(t, "$1ہ").replace("ئئ", "ئی"), "")
        }

        private fun nfc(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC)

        private fun isConsonant(c: Char) = c in 'क'..'ह' || c in '\u0958'..'\u095F' || c == '़'

        private fun endOf(fragment: String): String = when (val c = fragment.lastOrNull()) {
            null -> "_"
            VIRAMA -> "C"
            'ि', 'इ' -> "i"
            'ु', 'उ' -> "u"
            else -> if (isConsonant(c) || c == 'अ') "a" else "V"
        }
    }
}
