package com.riniso.qvoice.engine.piper

import com.riniso.qvoice.engine.everyvoice.EveryVoiceConfig.SpeakerConfig
import com.riniso.qvoice.engine.everyvoice.VoiceLetters
import org.json.JSONObject

/**
 * A rule-table pack's `piper-rules.json` (D-079), which QVoice writes when it
 * builds the pack (tools/piper/make_rule_packs.py): the voice's sound
 * numbers and settings from its own file, and Piper's table for its
 * language. The table travels with the voice because the voice learned that
 * spelling of the sounds and no other.
 */
class PiperRulesConfig(
    override val language: String,
    override val apostrophe: Char?,
    /** One sound or mark → its number in the model. */
    private val symbols: Map<Char, Long>,
    val rules: PiperRules,
    /** The letters the table reads, and the marks the voice pauses at. */
    private val letters: Set<Char>,
    private val speakers: List<SpeakerConfig>,
    val noise: Float,
    val length: Float,
    val noiseW: Float,
    val sentencePauseMs: Int,
) : VoiceLetters {

    override fun symbolAt(text: CharSequence, at: Int): Int = if (text[at] in letters) 1 else 0

    override operator fun contains(symbol: String): Boolean = symbol.length == 1 && symbol[0] in letters

    fun speaker(sid: Int): SpeakerConfig = speakers.getOrElse(sid) { speakers[0] }

    /**
     * What the model reads for [text]: its sounds' numbers with a blank after
     * each, between a start and an end, as Piper trains. Empty: nothing to say.
     */
    fun ids(text: String): LongArray {
        val sounds = rules.phonemize(text).mapNotNull { symbols[it] }
        if (sounds.isEmpty()) return LongArray(0)
        val out = LongArray(2 * sounds.size + 3)
        out[0] = symbols.getValue(START)
        out[1] = symbols.getValue(BLANK)
        sounds.forEachIndexed { i, id ->
            out[2 * i + 2] = id
            out[2 * i + 3] = symbols.getValue(BLANK)
        }
        out[out.lastIndex] = symbols.getValue(END)
        return out
    }

    companion object {
        const val FILE_ROLE = "config"
        private const val BLANK = '_'
        private const val START = '^'
        private const val END = '$'

        fun parse(json: String): PiperRulesConfig {
            val o = JSONObject(json)
            require(o.getInt("schema") == 1) { "unsupported piper-rules.json schema" }
            val symbols = o.getJSONObject("symbols").let { s ->
                s.keys().asSequence().associate { k -> k.single() to s.getLong(k) }
            }
            val graphemes = o.getJSONObject("graphemes").let { g -> g.keys().asSequence().associateWith { g.getString(it) } }
            val rules = o.getJSONArray("rules").let { a ->
                List(a.length()) { i ->
                    a.getJSONObject(i).let { r ->
                        PiperRules.Rule(r.getString("grapheme"), r.optString("left").ifEmpty { null }, r.optString("right").ifEmpty { null }, r.getString("ipa"))
                    }
                }
            }
            val speakers = o.getJSONArray("speakers").let { a ->
                List(a.length()) { i -> a.getJSONObject(i).let { SpeakerConfig(it.getLong("model"), it.optDouble("gain", 1.0).toFloat()) } }
            }
            require(symbols.values.all { it in 0..100_000 } && listOf(BLANK, START, END, ' ').all { it in symbols }) { "bad symbols" }
            require(graphemes.isNotEmpty() && graphemes.keys.none { it.isEmpty() }) { "bad letters" }
            require(speakers.isNotEmpty() && speakers.all { it.model in 0..4095 && it.gain in 0.1f..10f }) { "bad speakers" }
            val config = PiperRulesConfig(
                language = o.getString("language"),
                apostrophe = o.optString("apostrophe").singleOrNull(),
                symbols = symbols,
                rules = PiperRules(graphemes, rules),
                letters = graphemes.keys.filter { it.length == 1 }.map { it[0] }.toSet() + PiperRules.MARKS.filter { it in symbols }.toSet() +
                    // Kept, not made a space: "i-ofisi" is one word to PiperRules.
                    setOf(' ', '-'),
                speakers = speakers,
                noise = o.getDouble("noise_scale").toFloat(),
                length = o.getDouble("length_scale").toFloat(),
                noiseW = o.getDouble("noise_w").toFloat(),
                sentencePauseMs = o.optInt("sentence_pause_ms", 150),
            )
            require(config.noise in 0f..2f && config.noiseW in 0f..2f && config.length in 0.25f..4f) { "bad voice settings" }
            require(config.sentencePauseMs in 0..2000) { "bad pause" }
            return config
        }
    }
}
