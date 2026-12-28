package com.riniso.qvoice.engine.piper

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.riniso.qvoice.engine.EngineLoadException
import com.riniso.qvoice.engine.OrtGraphs
import com.riniso.qvoice.engine.SpeechAudioChunk
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.engine.TextChunker
import com.riniso.qvoice.engine.everyvoice.EveryVoiceModel
import com.riniso.qvoice.engine.everyvoice.LocalText
import com.riniso.qvoice.engine.indic.IndicText
import com.riniso.qvoice.voices.InstalledVoice
import java.io.File

/**
 * A Piper voice whose language eSpeak NG can't read (D-079): Xhosa, Sesotho,
 * Setswana. The model is an ordinary Piper one, but sherpa-onnx only runs
 * those through eSpeak NG, so this runs it with ONNX Runtime's Java API as
 * [EveryVoiceModel] does its own. [LocalText] writes out numbers and dates,
 * [PiperRules] turns the words into sounds.
 */
class PiperRulesModel private constructor(
    private val graphs: OrtGraphs,
    private val session: OrtSession,
    private val config: PiperRulesConfig,
    override val sampleRate: Int,
    override val numSpeakers: Int,
    override val threads: Int,
) : SpeechModel {

    private val text = LocalText(config)
    private val pause = FloatArray(sampleRate * config.sentencePauseMs / 1000)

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
                // As for EveryVoice: the pause carries no range, the marker belongs with the sound (D-058).
                if (!first && !onChunk(SpeechAudioChunk(pause.copyOf(), null))) return
                first = false
                if (!onChunk(SpeechAudioChunk(pcm, chunk.range))) return
            }
        }
    }

    private fun say(piece: String, sid: Int, speed: Float): FloatArray {
        val ids = if (piece.any { it.isLetter() }) config.ids(piece) else LongArray(0)
        if (ids.isEmpty()) return FloatArray(0)
        val speaker = config.speaker(sid)
        val scales = floatArrayOf(config.noise, config.length / speed.coerceIn(0.5f, 2f), config.noiseW)
        val pcm = graphs.run(
            session,
            buildMap {
                put("input") { graphs.longs(ids, 1, ids.size.toLong()) }
                put("input_lengths") { graphs.longs(longArrayOf(ids.size.toLong()), 1) }
                put("scales") { graphs.floats(scales, 3) }
                // Piper leaves this input out of a model with one speaker.
                if ("sid" in session.inputNames) put("sid") { graphs.longs(longArrayOf(speaker.model), 1) }
            },
            listOf("output"),
        ).getValue("output")
        for (i in pcm.indices) pcm[i] = EveryVoiceModel.limit(pcm[i] * speaker.gain)
        return pcm
    }

    override fun release() {
        runCatching { session.close() }
    }

    companion object {
        private const val MAX_PIECE_CHARS = 240

        /** Loads [voice] with [threads] CPU threads; any failure becomes an [EngineLoadException]. */
        fun load(voice: InstalledVoice, threads: Int): PiperRulesModel {
            val m = voice.manifest
            fun file(name: String?, role: String): String {
                val f = File(voice.dir, name ?: throw EngineLoadException("${voice.id}: manifest lacks $role"))
                if (!f.isFile) throw EngineLoadException("${voice.id}: missing $role file ${f.name}")
                return f.path
            }
            val config = try {
                PiperRulesConfig.parse(File(file(m.files.extra[PiperRulesConfig.FILE_ROLE], "config")).readText())
            } catch (e: EngineLoadException) {
                throw e
            } catch (e: Exception) {
                throw EngineLoadException("${voice.id}: bad piper-rules.json: ${e.message}", e)
            }
            val path = file(m.files.model, "model")
            try {
                val env = OrtEnvironment.getEnvironment()
                OrtSession.SessionOptions().use { opts ->
                    opts.setIntraOpNumThreads(threads.coerceAtLeast(1))
                    opts.setInterOpNumThreads(1)
                    return PiperRulesModel(OrtGraphs(env), env.createSession(path, opts), config, m.sampleRate, m.speakers.size.coerceAtLeast(1), threads)
                }
            } catch (t: Throwable) {
                throw EngineLoadException("${voice.id}: ONNX Runtime could not load the model: ${t.message ?: t.javaClass.simpleName}", t)
            }
        }
    }
}
