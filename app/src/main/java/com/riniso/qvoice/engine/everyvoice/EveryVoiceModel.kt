package com.riniso.qvoice.engine.everyvoice

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.riniso.qvoice.engine.EngineLoadException
import com.riniso.qvoice.engine.OrtGraphs
import com.riniso.qvoice.engine.SpeechAudioChunk
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.engine.TextChunker
import com.riniso.qvoice.engine.indic.EnglishPronouncer
import com.riniso.qvoice.engine.indic.EnglishWords
import com.riniso.qvoice.engine.indic.IndicText
import com.riniso.qvoice.engine.indic.IndicTinySynthesis
import com.riniso.qvoice.voices.InstalledVoice
import java.io.File
import java.io.InputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.tanh

/**
 * An EveryVoice voice (D-074): a FastSpeech2 model (letters → spectrogram)
 * and the Vocos vocoder, two ONNX graphs run with ONNX Runtime's Java API
 * like Indic Tiny's three, and the same inverse STFT. Text goes through
 * [LocalText]. Unlike Indic Tiny there is no noise in it: the same text
 * always sounds the same.
 */
class EveryVoiceModel private constructor(
    private val graphs: OrtGraphs,
    private val acoustic: OrtSession,
    private val vocoder: OrtSession,
    private val config: EveryVoiceConfig,
    private val text: LocalText,
    override val sampleRate: Int,
    override val numSpeakers: Int,
    override val threads: Int,
) : SpeechModel {

    private val pause = FloatArray(sampleRate * config.sentencePauseMs / 1000)
    private val window = DoubleArray(config.nFft) { 0.5 - 0.5 * cos(2 * PI * it / config.nFft) }

    override fun generate(text: String, sid: Int, speed: Float, language: String?, opening: Boolean, onChunk: (FloatArray) -> Boolean) {
        generateWithRanges(text, sid, speed, language, opening) { onChunk(it.samples) }
    }

    override fun generateWithRanges(text: String, sid: Int, speed: Float, language: String?, opening: Boolean,
                                    onChunk: (SpeechAudioChunk) -> Boolean) {
        val chunks = if (opening) TextChunker.splitWithRanges(text, TextChunker.STREAMING_MAX_CHARS)
        else TextChunker.groupWithRanges(text, TextChunker.STREAMING_MAX_CHARS)
        var first = true
        for (chunk in chunks) {
            for (piece in IndicText.pieces(this.text.prepare(chunk.text), MAX_PIECE_CHARS)) {
                val pcm = say(piece, sid, speed)
                if (pcm.isEmpty()) continue
                // As for Indic Tiny: the pause carries no range, the marker belongs with the sound (D-058).
                if (!first && !onChunk(SpeechAudioChunk(pause.copyOf(), null))) return
                first = false
                if (!onChunk(SpeechAudioChunk(pcm, chunk.range))) return
            }
        }
    }

    private fun say(piece: String, sid: Int, speed: Float): FloatArray {
        val ids = if (piece.any { it.isLetter() }) config.ids(piece) else LongArray(0)
        if (ids.isEmpty()) return FloatArray(0)
        // Speed comes from Prosody (0.5-1.5× in the model; Sonic does the rest).
        val speaker = config.speaker(sid)
        val length = 1f / speed.coerceIn(0.5f, 2f)
        val mel = graphs.run(
            acoustic,
            mapOf(
                "ids" to { graphs.longs(ids, 1, ids.size.toLong()) },
                "speaker" to { graphs.longs(longArrayOf(speaker.model), 1) },
                "length" to { graphs.floats(floatArrayOf(length), 1) },
            ),
            listOf("mel"),
        ).getValue("mel")
        val frames = mel.size / config.melChannels
        if (frames < 2) return FloatArray(0)
        val out = graphs.run(vocoder, mapOf("mel" to { graphs.floats(mel, 1, config.melChannels.toLong(), frames.toLong()) }), listOf("real", "imag"))
        val pcm = IndicTinySynthesis.istft(out.getValue("real"), out.getValue("imag"), frames, window, config.hop, config.nFft / 2, config.nFft / 2)
        for (i in pcm.indices) pcm[i] = limit(pcm[i] * speaker.gain)
        return pcm
    }

    override fun release() {
        runCatching { acoustic.close() }
        runCatching { vocoder.close() }
    }

    companion object {
        private const val MAX_PIECE_CHARS = 240

        /** Loud sounds in these models reach 1.3: rounded off above this level instead of clipped flat. */
        private const val KNEE = 0.8f

        internal fun limit(s: Float): Float {
            if (!s.isFinite()) return 0f
            val a = abs(s)
            if (a <= KNEE) return s
            val y = KNEE + (1f - KNEE) * tanh((a - KNEE) / (1f - KNEE))
            return if (s < 0) -y else y
        }

        /** Loads [voice] with [threads] CPU threads; any failure becomes an [EngineLoadException]. */
        fun load(voice: InstalledVoice, threads: Int, pronouncer: EnglishPronouncer? = null, asset: (String) -> InputStream): EveryVoiceModel {
            val m = voice.manifest
            fun file(name: String?, role: String): String {
                val f = File(voice.dir, name ?: throw EngineLoadException("${voice.id}: manifest lacks $role"))
                if (!f.isFile) throw EngineLoadException("${voice.id}: missing $role file ${f.name}")
                return f.path
            }
            val config = try {
                EveryVoiceConfig.parse(File(file(m.files.extra[EveryVoiceConfig.FILE_ROLE], "config")).readText())
            } catch (e: EngineLoadException) {
                throw e
            } catch (e: Exception) {
                throw EngineLoadException("${voice.id}: bad everyvoice.json: ${e.message}", e)
            }
            val opened = ArrayList<OrtSession>()
            try {
                val env = OrtEnvironment.getEnvironment()
                OrtSession.SessionOptions().use { opts ->
                    opts.setIntraOpNumThreads(threads.coerceAtLeast(1))
                    opts.setInterOpNumThreads(1)
                    for (path in listOf(file(m.files.model, "acoustic model"), file(m.files.vocoder, "vocoder"))) opened += env.createSession(path, opts)
                    // These three voices read Hindi's script, so Hindi's spelling of English words fits them.
                    val english = if (config.language in listOf("hne", "ne", "ur")) EnglishWords.create("hi", pronouncer) else null
                    val urdu = if (config.language == "ur") asset(UrduScript.ASSET).bufferedReader().use(::UrduScript) else null
                    return EveryVoiceModel(OrtGraphs(env), opened[0], opened[1], config, LocalText(config, english, urdu), m.sampleRate,
                        m.speakers.size.coerceAtLeast(1), threads)
                }
            } catch (t: Throwable) {
                opened.forEach { runCatching { it.close() } }
                if (t is EngineLoadException) throw t
                throw EngineLoadException("${voice.id}: ONNX Runtime could not load the model: ${t.message ?: t.javaClass.simpleName}", t)
            }
        }
    }
}
