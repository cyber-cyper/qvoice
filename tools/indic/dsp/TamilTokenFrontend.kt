/* GPL-3.0-or-later. Research-only native-script tokenizer for the reviewed Tamil model.
 * Vocabulary ordering from sulabhkatiyar/indic-tiny-tts-tamil config.json, pinned revision
 * 17681b67fe591d4594a9d2da2efe116ce49575fd (see TAMIL-REVIEW-32B1C.md).
 * This is NOT the upstream inference normalizer. Input must already be normalized.
 */
package com.riniso.qvoice.research.indic

import java.text.Normalizer

object TamilTokenFrontend {
    // IDs 0 and 1 are reserved; code points below correspond to IDs 2..67.
    private const val symbols = " !\"'(),-.:;?ஃஅஆஇஈஉஊஎஏஐஒஓஔகஙசஜஞடணதநனபமயரறலளழவஶஷஸஹாிீுூெேைொோௌ்–‘’“”…"
    data class Chunk(val text: String, val tokens: LongArray)
    /** Strict, bounded subset: one line, NFC, canonical spaces, <=250 chars per sentence.
     * Reject unsupported input instead of silently dropping or guessing its pronunciation.
     */
    fun encodeNormalized(text: String): List<Chunk> {
        require(text.length in 1..1000) { "Text length outside research limit" }
        require(Normalizer.isNormalized(text, Normalizer.Form.NFC)) { "Input must be NFC" }
        require(text == text.trim() && !text.contains("  ")) { "Input must have canonical spaces" }
        require(text.all { symbols.indexOf(it) >= 0 }) { "Unsupported character: normalize first" }
        val chunks = text.split(Regex("(?<=[?!.]) "))
        require(chunks.size in 1..16)
        return chunks.map { chunk ->
            require(chunk.length in 1..250 && chunk.any { it in '\u0B83'..'\u0BB9' && it.isLetter() }) { "Unsupported or oversized sentence" }
            val ids = LongArray(chunk.length * 2 + 1)
            chunk.forEachIndexed { i, ch -> ids[2*i+1] = (symbols.indexOf(ch)+2).toLong() }
            Chunk(chunk, ids)
        }
    }
}
