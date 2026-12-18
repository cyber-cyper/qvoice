package com.riniso.qvoice.engine

/**
 * The user's pronunciation corrections ("say Nguyen as Win"), applied inside
 * the engine before a request is chunked, so they work for every voice and
 * every app: TalkBack, the reader, the sister apps (roadmap R9, D-066).
 *
 * Matching is by whole word (a correction for "Ravi" never touches
 * "Ravindra"), case-insensitive unless the entry says otherwise, longest
 * entry first. A word boundary is anything but a letter, digit or combining
 * mark, so Tamil and other Indic words (whose vowel signs are marks) match
 * whole too.
 */
data class Pronunciation(
    /** As written in text; may contain spaces ("Dr. Rao"). */
    val word: String,
    /** What to say instead, in the same language's spelling. */
    val sayAs: String,
    /** ISO-639 language it applies to ("ta"), or null for every language. */
    val language: String? = null,
    val matchCase: Boolean = false,
) {
    fun appliesTo(language: String?): Boolean =
        this.language == null || language?.substringBefore('-').equals(this.language, ignoreCase = true)
}

/**
 * [text] after the corrections, and how its offsets map back to the client's
 * text: rangeStart markers (D-058) must point at what the client sent, not at
 * the rewritten words.
 */
class RewrittenText private constructor(
    val text: String,
    // Parallel arrays, one entry per span: rewritten [outStart, outEnd) came from source [srcStart, srcEnd).
    private val outStarts: IntArray,
    private val srcStarts: IntArray,
    private val srcEnds: IntArray,
    private val replaced: BooleanArray,
    private val sourceLength: Int,
) {
    val changed: Boolean get() = replaced.any { it }

    /** The client-text range for a range of [text]; a replaced word maps to the whole word it replaced. */
    fun toSource(range: TextChunker.SourceRange): TextChunker.SourceRange? {
        if (!changed) return range
        val start = point(range.start, atEnd = false)
        val end = point(range.endExclusive, atEnd = true)
        return if (end > start) TextChunker.SourceRange(start, end) else null
    }

    private fun span(offset: Int): Int {
        // Last span starting at or before offset.
        var lo = 0
        var hi = outStarts.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (outStarts[mid] <= offset) lo = mid else hi = mid - 1
        }
        return lo
    }

    private fun point(offset: Int, atEnd: Boolean): Int {
        if (outStarts.isEmpty()) return offset.coerceIn(0, sourceLength)
        val i = span(if (atEnd) (offset - 1).coerceAtLeast(0) else offset)
        val within = (if (atEnd) offset - 1 else offset) - outStarts[i]
        val mapped = when {
            replaced[i] -> if (atEnd) srcEnds[i] else srcStarts[i]
            else -> (srcStarts[i] + within + if (atEnd) 1 else 0).coerceIn(srcStarts[i], srcEnds[i])
        }
        return mapped.coerceIn(0, sourceLength)
    }

    companion object {
        fun identity(text: String) = RewrittenText(text, intArrayOf(0), intArrayOf(0), intArrayOf(text.length), booleanArrayOf(false), text.length)

        fun apply(source: String, entries: List<Pronunciation>, language: String?): RewrittenText {
            val usable = entries.filter { it.word.isNotBlank() && it.appliesTo(language) }
                .sortedByDescending { it.word.length }
            if (usable.isEmpty() || source.isEmpty()) return identity(source)
            val out = StringBuilder(source.length)
            val outStarts = ArrayList<Int>()
            val srcStarts = ArrayList<Int>()
            val srcEnds = ArrayList<Int>()
            val replaced = ArrayList<Boolean>()
            var plainFrom = 0
            fun flushPlain(until: Int) {
                if (until > plainFrom) {
                    outStarts += out.length; srcStarts += plainFrom; srcEnds += until; replaced += false
                    out.append(source, plainFrom, until)
                }
            }
            var i = 0
            while (i < source.length) {
                val hit = if (i == 0 || !isWordChar(source[i - 1])) usable.firstOrNull { matchesAt(source, i, it) } else null
                if (hit == null) {
                    i++
                    continue
                }
                flushPlain(i)
                outStarts += out.length; srcStarts += i; srcEnds += i + hit.word.length; replaced += true
                out.append(hit.sayAs)
                i += hit.word.length
                plainFrom = i
            }
            flushPlain(source.length)
            if (replaced.none { it }) return identity(source)
            return RewrittenText(out.toString(), outStarts.toIntArray(), srcStarts.toIntArray(), srcEnds.toIntArray(), replaced.toBooleanArray(), source.length)
        }

        private fun matchesAt(s: String, i: Int, e: Pronunciation): Boolean {
            val end = i + e.word.length
            if (end > s.length) return false
            if (!s.regionMatches(i, e.word, 0, e.word.length, ignoreCase = !e.matchCase)) return false
            return end == s.length || !isWordChar(s[end])
        }

        private fun isWordChar(c: Char): Boolean = Character.isLetterOrDigit(c) || when (Character.getType(c)) {
            Character.NON_SPACING_MARK.toInt(), Character.COMBINING_SPACING_MARK.toInt(), Character.ENCLOSING_MARK.toInt() -> true
            else -> false
        } || c == '\u200C' || c == '\u200D' // ZWNJ/ZWJ inside Indic words
    }
}
