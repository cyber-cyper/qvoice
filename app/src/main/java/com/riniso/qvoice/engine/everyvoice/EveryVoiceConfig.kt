package com.riniso.qvoice.engine.everyvoice

import org.json.JSONObject

/**
 * What an EveryVoice pack's `everyvoice.json` says about its model (D-074).
 * QVoice writes this file itself when it builds a pack
 * (tools/openbible/make_packs.py), from the publisher's checkpoint: the
 * phone reads neither the checkpoint's own settings nor its alphabet rules.
 * How a language says numbers is in the app ([LocalNumbers]), not here, so a
 * mistake there can be corrected without a new download.
 */
class EveryVoiceConfig(
    /** ISO 639 code, as in the manifest's language tag. */
    val language: String,
    /**
     * Letters and marks the model learned → id. Some are several characters
     * ("ẹ́", "क्ष"), so a text is read longest match first. Punctuation the
     * training toolkit treats alike shares an id.
     */
    private val symbols: Map<String, Long>,
    /** The character this language's training text writes in "ng'ombe". */
    val apostrophe: Char?,
    /** In the order of QVoice's speaker ids. */
    private val speakers: List<SpeakerConfig>,
    val melChannels: Int,
    val nFft: Int,
    val hop: Int,
    val sentencePauseMs: Int,
) {
    private val longest = symbols.keys.maxOf { it.length }

    /** The model's own speaker number, and the volume that makes the voices about equally loud. */
    data class SpeakerConfig(val model: Long, val gain: Float)

    fun speaker(sid: Int): SpeakerConfig = speakers.getOrElse(sid) { speakers[0] }

    /** The length of the longest symbol [text] has at [at]; 0: the model has none. */
    fun symbolAt(text: CharSequence, at: Int): Int {
        for (n in minOf(longest, text.length - at) downTo 1) if (text.subSequence(at, at + n).toString() in symbols) return n
        return 0
    }

    operator fun contains(symbol: String): Boolean = symbol in symbols

    /** [text] (from [LocalText.prepare]) as the model's ids. */
    fun ids(text: String): LongArray {
        val out = ArrayList<Long>(text.length)
        var i = 0
        while (i < text.length) {
            val n = symbolAt(text, i)
            if (n > 0) out += symbols.getValue(text.substring(i, i + n))
            i += maxOf(n, 1)
        }
        return out.toLongArray()
    }

    companion object {
        const val FILE_ROLE = "config"

        fun parse(json: String): EveryVoiceConfig {
            val o = JSONObject(json)
            require(o.getInt("schema") == 1) { "unsupported everyvoice.json schema" }
            val symbols = o.getJSONObject("symbols").let { s -> s.keys().asSequence().associateWith { s.getLong(it) } }
            val speakers = o.getJSONArray("speakers").let { a ->
                List(a.length()) { i -> a.getJSONObject(i).let { SpeakerConfig(it.getLong("model"), it.optDouble("gain", 1.0).toFloat()) } }
            }
            val apostrophe = o.optString("apostrophe")
            val config = EveryVoiceConfig(
                language = o.getString("language"),
                symbols = symbols,
                apostrophe = apostrophe.singleOrNull(),
                speakers = speakers,
                melChannels = o.getInt("mel_channels"),
                nFft = o.getInt("n_fft"),
                hop = o.getInt("hop"),
                sentencePauseMs = o.optInt("sentence_pause_ms", 150),
            )
            require(" " in symbols && symbols.keys.none { it.isEmpty() } && symbols.values.all { it in 1..100_000 }) { "bad symbols" }
            require(speakers.isNotEmpty() && speakers.all { it.model in 0..4095 && it.gain in 0.1f..10f }) { "bad speakers" }
            require(config.melChannels in 1..512) { "bad tensor sizes" }
            require(config.nFft in 16..4096 && (config.nFft and (config.nFft - 1)) == 0 && config.hop in 1..config.nFft) { "bad STFT settings" }
            require(config.sentencePauseMs in 0..2000) { "bad pause" }
            return config
        }
    }
}
