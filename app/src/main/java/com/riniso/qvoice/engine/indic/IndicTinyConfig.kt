package com.riniso.qvoice.engine.indic

import org.json.JSONObject

/**
 * What an Indic Tiny pack's `indic-tiny.json` says about its model (D-063).
 * QVoice writes this file itself when it builds a pack
 * (tools/packs/indic-tiny-ta/), from the publisher's config.json and its
 * reference inference code (reviewed in research 32B1C): the upstream files
 * aren't read on the phone, so their format can't change under the app.
 *
 * One file per language pack, the code the same for all: Malayalam or Telugu
 * from the same collection (roadmap R10) need a new pack, not new code —
 * except the language's number reader ([IndicText]).
 */
data class IndicTinyConfig(
    /** The model's language id (Tamil 7). */
    val languageId: Long,
    /**
     * The model's characters in id order: the character at index i has id
     * i + 2. Id 0 is the blank interspersed between characters, id 1 unknown.
     */
    val symbols: String,
    val speakers: List<SpeakerConfig>,
    val style: Long,
    val melChannels: Int,
    val condDim: Int,
    val melMean: Float,
    val melStd: Float,
    val nFft: Int,
    val hop: Int,
    val flowSteps: Int,
    val noiseScale: Float,
    val sentencePauseMs: Int,
) {
    /** [sid] is QVoice's speaker id (the manifest's), [modelSpeaker] the model's. */
    data class SpeakerConfig(val sid: Int, val modelSpeaker: Long, val lengthScale: Float)

    fun speaker(sid: Int): SpeakerConfig =
        speakers.firstOrNull { it.sid == sid } ?: speakers.first()

    /** Every character this model can say, for [IndicText.prepare]. */
    val alphabet: Set<Char> = symbols.toSet()

    fun idOf(c: Char): Long? = symbols.indexOf(c).takeIf { it >= 0 }?.let { it + 2L }

    companion object {
        const val FILE_ROLE = "config"

        fun parse(json: String): IndicTinyConfig {
            val o = JSONObject(json)
            require(o.getInt("schema") == 1) { "unsupported indic-tiny.json schema" }
            val speakers = o.getJSONArray("speakers").let { a ->
                (0 until a.length()).map { i ->
                    val s = a.getJSONObject(i)
                    SpeakerConfig(s.getInt("sid"), s.getLong("model_speaker"), s.getDouble("length_scale").toFloat())
                }
            }
            val config = IndicTinyConfig(
                languageId = o.getLong("language_id"),
                symbols = o.getString("symbols"),
                speakers = speakers,
                style = o.optLong("style", 0L),
                melChannels = o.getInt("mel_channels"),
                condDim = o.getInt("cond_dim"),
                melMean = o.getDouble("mel_mean").toFloat(),
                melStd = o.getDouble("mel_std").toFloat(),
                nFft = o.getInt("n_fft"),
                hop = o.getInt("hop"),
                flowSteps = o.getInt("flow_steps"),
                noiseScale = o.getDouble("noise_scale").toFloat(),
                sentencePauseMs = o.optInt("sentence_pause_ms", 150),
            )
            require(config.symbols.isNotEmpty() && config.symbols.toSet().size == config.symbols.length) { "symbols must be unique" }
            require(config.speakers.isNotEmpty() && config.speakers.all { it.lengthScale in 0.1f..4f }) { "bad speakers" }
            require(config.melChannels in 1..512 && config.condDim in 1..4096) { "bad tensor sizes" }
            require(config.nFft in 16..4096 && (config.nFft and (config.nFft - 1)) == 0 && config.hop in 1..config.nFft) { "bad STFT settings" }
            require(config.flowSteps in 1..64 && config.noiseScale in 0f..2f) { "bad flow settings" }
            return config
        }
    }
}
