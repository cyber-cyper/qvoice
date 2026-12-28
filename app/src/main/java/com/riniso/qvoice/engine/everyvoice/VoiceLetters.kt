package com.riniso.qvoice.engine.everyvoice

/**
 * What [LocalText] must know about a voice to write text it can say: which
 * letters and marks it reads. An EveryVoice model's own alphabet
 * ([EveryVoiceConfig]), or the letters of a spelling table
 * ([com.riniso.qvoice.engine.piper.PiperRulesConfig]).
 */
interface VoiceLetters {
    /** ISO 639 code. */
    val language: String

    /** How this voice's texts write the apostrophe in "ng'ombe"; null: they have none. */
    val apostrophe: Char?

    /** The length of the longest symbol [text] has at [at]; 0: the voice has none. */
    fun symbolAt(text: CharSequence, at: Int): Int

    operator fun contains(symbol: String): Boolean
}
