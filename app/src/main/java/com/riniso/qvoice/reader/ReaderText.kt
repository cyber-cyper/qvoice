package com.riniso.qvoice.reader

import com.riniso.qvoice.engine.TextChunker
import com.riniso.qvoice.service.ScriptDetector
import com.riniso.qvoice.service.TextLanguage
import com.riniso.qvoice.service.TtsLocales
import java.util.Locale

/**
 * Turns shared or selected text into the paragraphs the reader speaks, one
 * utterance each, highlighting the one being read.
 */
object ReaderText {

    /**
     * Longer texts are cut to this (about 1¾ hours of speech at normal
     * speed): far past what anyone shares to listen to, and a whole book
     * pasted in would otherwise stall the screen.
     */
    const val MAX_CHARS = 100_000

    /**
     * Paragraphs longer than this are divided at sentence ends, so the
     * highlight stays useful and no utterance nears TextToSpeech's limit of
     * 4,000 characters.
     */
    const val MAX_PARAGRAPH = 1_000

    /** With a screen reader on, pieces this long at most (~20 s of speech): TalkBack waits while one plays. */
    const val SCREEN_READER_PARAGRAPH = 300

    data class Prepared(val paragraphs: List<String>, val truncated: Boolean)

    // A blank line (possibly holding spaces) separates paragraphs; a single
    // line break doesn't: shared text is often hard-wrapped mid-sentence.
    private val BLANK_LINE = Regex("\\n[ \\t\\u00A0]*\\n\\s*")
    private val WHITESPACE = Regex("\\s+")

    fun prepare(raw: CharSequence, maxParagraph: Int = MAX_PARAGRAPH): Prepared {
        var end = minOf(raw.length, MAX_CHARS)
        if (end < raw.length && end > 0 && Character.isHighSurrogate(raw[end - 1])) end-- // never half a character
        val text = raw.subSequence(0, end).toString()
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .filter { it == '\n' || it == '\t' || !Character.isISOControl(it) }
        val paragraphs = text.split(BLANK_LINE)
            .map { it.replace(WHITESPACE, " ").trim() }
            // "***" or "- - -" between sections: nothing to say.
            .filter { paragraph -> paragraph.any { it.isLetterOrDigit() } }
            .flatMap { if (it.length <= maxParagraph) listOf(it) else TextChunker.group(it, maxParagraph) }
        return Prepared(paragraphs, truncated = end < raw.length)
    }

    /**
     * Where [paragraph]'s sentences are, as character ranges in reading
     * order: never empty, gaps between sentences (their spaces) left out.
     * TextChunker's rules decide (". ! ? …" and their equivalents in other
     * scripts, but not after "Dr.", "U.S." or "3."), so the reader speaks
     * and highlights the same sentences the engine would have made of the
     * paragraph. Offsets refer to this paragraph even when whitespace was
     * collapsed for speech, rather than searching for a normalised substring.
     */
    fun sentenceRanges(paragraph: String): List<IntRange> {
        val ranges = TextChunker.sentencesWithRanges(paragraph).map { it.range.start until it.range.endExclusive }
        return ranges.ifEmpty { listOf(paragraph.indices) }
    }

    /**
     * The start of [paragraph] for a one-line preview (Home's Read aloud
     * card): whole words, at most [maxChars] characters, "…" when cut.
     */
    fun snippet(paragraph: String, maxChars: Int = SNIPPET_CHARS): String {
        val text = paragraph.trim()
        if (text.length <= maxChars) return text
        var end = text.lastIndexOf(' ', maxChars).takeIf { it > maxChars / 2 } ?: maxChars
        if (Character.isHighSurrogate(text[end - 1])) end-- // never half a character
        return text.substring(0, end).trimEnd() + "…"
    }

    const val SNIPPET_CHARS = 80
}

/**
 * Which language to ask the engine for, paragraph by paragraph. A request
 * carries one language, and text shared from anywhere can be in any script: a
 * Hindi paragraph asked for in English would be skipped or read as noise.
 */
object ReaderLanguage {

    /**
     * @param phone the phone's locale; used whenever its language has a voice
     *   and can read [paragraph] (the region then picks the accent), unless
     *   the paragraph is clearly in another installed language of the same
     *   script (Urdu text on an Arabic phone, TextLanguage).
     * @param voiceLanguages the languages (ISO 639-1) installed voices speak.
     * @param language the user's choice for this text, which goes before
     *   everything for the paragraphs that language can read, and the language
     *   detected for its Latin paragraphs (letters say nothing there).
     * @return the phone's locale; else an installed language written in the
     *   paragraph's script (English first for Latin text: every install has
     *   it); null if no voice can read the paragraph.
     */
    fun pick(
        paragraph: String,
        phone: Locale,
        voiceLanguages: Collection<String>,
        language: ReadingLanguage = ReadingLanguage(),
    ): Locale? {
        // "in" and "iw" on Android are voices' "id" and "he".
        val phoneLanguage = TtsLocales.toIso2Language(phone.language) ?: phone.language
        fun localeOf(code: String) = if (code == phoneLanguage) phone else Locale.forLanguageTag(code)
        language.chosen?.takeIf { it in voiceLanguages && ScriptDetector.canRead(it, paragraph) }?.let { return localeOf(it) }
        if (ScriptDetector.dominantScript(paragraph) == ScriptDetector.Script.LATIN) {
            language.detectedAmong(voiceLanguages)?.let { return localeOf(it) }
        }
        val guess = TextLanguage.guess(paragraph)
        guess.sure?.takeIf { it != phoneLanguage && it in voiceLanguages }?.let { return Locale.forLanguageTag(it) }
        if (phoneLanguage in voiceLanguages && ScriptDetector.canRead(phoneLanguage, paragraph)) return phone
        guess.possible.firstOrNull { it in voiceLanguages }?.let { return Locale.forLanguageTag(it) }
        val script = ScriptDetector.dominantScript(paragraph)
        val candidates = (listOf("en") + voiceLanguages.sorted()).distinct().filter { it in voiceLanguages }
        // Written in exactly that script first: Han-only text is Chinese far
        // more often than Japanese, which (rightly) "can read" Han too.
        val fallback = candidates.firstOrNull { script != null && ScriptDetector.scriptOfLanguage(it) == script }
            ?: candidates.firstOrNull { candidate ->
                // A language of unknown script "can read" anything; trust that only for script-less text.
                (script == null || ScriptDetector.scriptOfLanguage(candidate) != null) &&
                    ScriptDetector.canRead(candidate, paragraph)
            }
            ?: return null
        return Locale.forLanguageTag(fallback)
    }

    /** The [voiceLanguages] that can read [paragraph]: what the reader's language choice offers. */
    fun choices(paragraph: String, voiceLanguages: Collection<String>): List<String> =
        voiceLanguages.filter { ScriptDetector.canRead(it, paragraph) }

    /**
     * What to detect the language of a text by: the start of its paragraphs
     * in Latin letters, taken together, because a title or a line of a list
     * alone says too little. Null when there is nothing to detect: no Latin
     * paragraphs, or only a word or two.
     */
    fun sample(paragraphs: List<String>): String? {
        val sample = StringBuilder()
        for (paragraph in paragraphs) {
            if (ScriptDetector.dominantScript(paragraph) != ScriptDetector.Script.LATIN) continue
            if (sample.isNotEmpty()) sample.append('\n')
            sample.append(paragraph.take(SAMPLE_CHARS - sample.length))
            if (sample.length >= SAMPLE_CHARS) break
        }
        return sample.toString().takeIf { it.count(Char::isLetter) >= MIN_LETTERS && ' ' in it.trim() }
    }

    private const val SAMPLE_CHARS = 1_000
    private const val MIN_LETTERS = 10
}
