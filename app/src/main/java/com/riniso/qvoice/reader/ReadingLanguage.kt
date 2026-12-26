package com.riniso.qvoice.reader

/** A language a text may be in ("es"), and how sure that is, 0 to 1. */
data class LanguageGuess(val language: String, val confidence: Float)

/**
 * What is known about the language of the reader's text beyond its letters
 * (D-077): the user's choice for this text, and what Android's language
 * detection made of its Latin paragraphs, likeliest first.
 */
data class ReadingLanguage(val chosen: String? = null, val detected: List<LanguageGuess> = emptyList()) {

    /**
     * The detected language to read in, of the [voices]' languages. Only the
     * languages with a voice compete, so a close second (Malay before
     * Indonesian, Norwegian before Danish) is good enough when its voice is
     * the one installed; a faint suspicion isn't, and null leaves it to the
     * phone's language.
     */
    fun detectedAmong(voices: Collection<String>): String? {
        val best = detected.firstOrNull() ?: return null
        if (best.language in voices && best.confidence >= LIKELY) return best.language
        return detected.firstOrNull { it.language in voices && it.confidence >= POSSIBLE }?.language
    }

    /**
     * A language the text is in that the library [offered] has a voice for
     * and the phone's [voices] don't: worth telling the user. Only when the
     * detection is confident, and never once the user chose a language.
     * [offered] is asked last: it may have to read the catalogue.
     */
    fun missing(voices: Collection<String>, offered: () -> Collection<String>): String? =
        detected.firstOrNull()?.takeIf { chosen == null && it.confidence >= CONFIDENT }?.language
            ?.takeIf { it !in voices && it in offered() }

    companion object {
        private const val LIKELY = 0.5f
        private const val POSSIBLE = 0.3f
        private const val CONFIDENT = 0.8f
    }
}
