/* GPL-3.0-or-later. Private bounded document planning; not a production reader. */
package com.riniso.qvoice.research.indic

object TamilDocumentPlan {
    const val MAX_SEGMENT = 80
    const val MAX_SEGMENTS = 120
    data class Plan(val normalized: String, val segments: List<String>)
    fun plan(raw: String): Plan {
        val text = TamilNumberFrontend.expandDocument(raw)
        val segments = mutableListOf<String>()
        var pending = ""
        fun flush() {
            if (pending.isEmpty()) return
            require(segments.size < MAX_SEGMENTS) { "Too many document segments" }
            // Reject unsupported content in the entire document before any inference.
            check(TamilNumberFrontend.normalize(pending) == pending)
            segments.add(pending); pending = ""
        }
        // Prefer complete sentences; split oversized sentences at whole words only.
        for (sentence in text.split(Regex("(?<=[?!.]) "))) {
            if (sentence.length <= MAX_SEGMENT) {
                if (pending.length + 1 + sentence.length > MAX_SEGMENT) flush()
                pending = if (pending.isEmpty()) sentence else "$pending $sentence"
            } else {
                flush()
                for (word in sentence.split(' ')) {
                    require(word.length <= MAX_SEGMENT) { "Oversized unsplittable Tamil word" }
                    if (pending.length + 1 + word.length > MAX_SEGMENT) flush()
                    pending = if (pending.isEmpty()) word else "$pending $word"
                }
                flush()
            }
        }
        flush()
        check(segments.isNotEmpty() && segments.joinToString(" ") == text)
        return Plan(text, segments.toList())
    }
}
