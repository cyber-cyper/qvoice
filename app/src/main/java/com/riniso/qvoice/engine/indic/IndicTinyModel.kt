package com.riniso.qvoice.engine.indic

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.riniso.qvoice.engine.EngineLoadException
import com.riniso.qvoice.engine.SpeechAudioChunk
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.engine.TextChunker
import com.riniso.qvoice.voices.InstalledVoice
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.Random

/**
 * An Indic Tiny voice (D-063): three ONNX graphs run with ONNX Runtime's Java
 * API (D-062), the pipeline in [IndicTinySynthesis], text through
 * [IndicText] (or [EnglishText] for Indian English). Loaded and released by EngineHost like every other model, so
 * the engine lock, the memory budget and the thread setting apply unchanged.
 *
 * Differences from the research adapter it comes from, on purpose:
 * - the three sessions are created once, at load, not per request (the
 *   research opened all three for every request, ~3 s before the first sound);
 * - audio is handed over chunk by chunk (a sentence or clause, from
 *   [TextChunker]), each with its source range for rangeStart (D-058), instead
 *   of once for the whole text;
 * - text it can't say is skipped, never refused ([IndicText]).
 */
class IndicTinyModel private constructor(
    private val env: OrtEnvironment,
    private val encoder: OrtSession,
    private val decoder: OrtSession,
    private val vocoder: OrtSession,
    private val config: IndicTinyConfig,
    /** The pack's own language rules, fixed at load (D-068); null: numbers are left out. */
    private val rules: IndicText.Rules?,
    /** Says the English words in the text (D-071); null: they are skipped. */
    private val english: EnglishWords?,
    /** The Indian English voice: its text goes through [EnglishText] (D-072). */
    private val latin: Boolean,
    override val sampleRate: Int,
    override val numSpeakers: Int,
    override val threads: Int,
) : SpeechModel, IndicTinySynthesis.Neural {

    private val pause = FloatArray(sampleRate * config.sentencePauseMs / 1000)

    override fun generate(text: String, sid: Int, speed: Float, language: String?, opening: Boolean, onChunk: (FloatArray) -> Boolean) {
        generateWithRanges(text, sid, speed, language, opening) { onChunk(it.samples) }
    }

    override fun generateWithRanges(text: String, sid: Int, speed: Float, language: String?, opening: Boolean,
                                    onChunk: (SpeechAudioChunk) -> Boolean) {
        // [rules] is the pack's language, not the request's: a Hindi pack asked
        // for "hi" or for nothing reads Hindi either way.
        // A fresh but fixed seed per request: the same text sounds the same
        // every time (the flow starts from noise).
        val random = Random(SEED)
        val chunks = if (opening) TextChunker.splitWithRanges(text, TextChunker.STREAMING_MAX_CHARS)
        else TextChunker.groupWithRanges(text, TextChunker.STREAMING_MAX_CHARS)
        var first = true
        for (chunk in chunks) {
            val prepared = if (latin) EnglishText.prepare(chunk.text, config.alphabet) else IndicText.prepare(chunk.text, config, rules, english)
            for (piece in IndicText.pieces(prepared, MAX_PIECE_CHARS)) {
                val pcm = IndicTinySynthesis.synthesize(piece, sid, speed, config, this, random)
                if (pcm.isEmpty()) continue
                // The model has no pause between sentences of its own; the
                // publisher's code adds 0.15 s. No range on it: the marker for
                // this chunk belongs with its first sound (D-058).
                if (!first && !onChunk(SpeechAudioChunk(pause.copyOf(), null))) return
                first = false
                if (!onChunk(SpeechAudioChunk(pcm, chunk.range))) return
            }
        }
    }

    // ---- IndicTinySynthesis.Neural, on the three sessions ----

    override fun encode(tokens: LongArray, speaker: Long): IndicTinySynthesis.Encoded {
        val n = tokens.size.toLong()
        val out = run(
            encoder,
            mapOf(
                "tokens" to { longs(tokens, 1, n) },
                "token_lengths" to { longs(longArrayOf(n), 1) },
                "language" to { longs(longArrayOf(config.languageId), 1) },
                "speaker" to { longs(longArrayOf(speaker), 1) },
                "style" to { longs(longArrayOf(config.style), 1) },
            ),
            listOf("mu_x", "logw", "cond"),
        )
        return IndicTinySynthesis.Encoded(out.getValue("mu_x"), out.getValue("logw"), out.getValue("cond"))
    }

    override fun velocity(x: FloatArray, alignment: IndicTinySynthesis.Alignment, cond: FloatArray, t: Float): FloatArray {
        val f = alignment.paddedFrames.toLong()
        val c = config.melChannels.toLong()
        return run(
            decoder,
            mapOf(
                "x" to { floats(x, 1, c, f) },
                "mask" to { floats(alignment.mask, 1, 1, f) },
                "mu" to { floats(alignment.features, 1, c, f) },
                "t" to { floats(floatArrayOf(t), 1) },
                "cond" to { floats(cond, 1, config.condDim.toLong()) },
            ),
            listOf("v"),
        ).getValue("v")
    }

    override fun spectrum(mel: FloatArray, frames: Int): IndicTinySynthesis.Spectrum {
        val out = run(vocoder, mapOf("mel" to { floats(mel, 1, config.melChannels.toLong(), frames.toLong()) }), listOf("real", "imag"))
        return IndicTinySynthesis.Spectrum(out.getValue("real"), out.getValue("imag"))
    }

    private fun longs(a: LongArray, vararg shape: Long) = OnnxTensor.createTensor(env, LongBuffer.wrap(a), shape)
    private fun floats(a: FloatArray, vararg shape: Long) = OnnxTensor.createTensor(env, FloatBuffer.wrap(a), shape)

    /** Runs [session], closing every tensor it made; the outputs are copied into plain arrays. */
    private fun run(session: OrtSession, inputs: Map<String, () -> OnnxTensor>, outputs: List<String>): Map<String, FloatArray> {
        val tensors = LinkedHashMap<String, OnnxTensor>()
        try {
            for ((name, make) in inputs) tensors[name] = make()
            session.run(tensors).use { result ->
                return outputs.associateWith { name ->
                    val value = result.get(name).orElseThrow { IllegalStateException("graph has no output $name") } as OnnxTensor
                    val buffer = value.floatBuffer
                    FloatArray(buffer.remaining()).also { buffer.get(it) }
                }
            }
        } finally {
            tensors.values.forEach { it.close() }
        }
    }

    override fun release() {
        runCatching { encoder.close() }
        runCatching { decoder.close() }
        runCatching { vocoder.close() }
        // The environment is process-wide and shared; never closed.
    }

    companion object {
        private const val SEED = 2026L

        /** The research's limit per encoder call (501 ids). */
        private const val MAX_PIECE_CHARS = 240

        /** Manifest roles (files.extra) of this family; the decoder is files.model, the vocoder files.vocoder. */
        const val ROLE_TEXT_ENCODER = "text_encoder"

        /**
         * Loads [voice] with [threads] CPU threads. Any failure (a missing
         * file, an ONNX Runtime that can't start on this phone) becomes an
         * [EngineLoadException], which the service reports as a failed
         * request instead of crashing.
         */
        fun load(voice: InstalledVoice, threads: Int, pronouncer: EnglishPronouncer? = null): IndicTinyModel {
            val m = voice.manifest
            val dir = voice.dir
            fun file(name: String?, role: String): String {
                val f = File(dir, name ?: throw EngineLoadException("${voice.id}: manifest lacks $role"))
                if (!f.isFile) throw EngineLoadException("${voice.id}: missing $role file ${f.name}")
                return f.path
            }
            val config = try {
                IndicTinyConfig.parse(File(file(m.files.extra[IndicTinyConfig.FILE_ROLE], "config")).readText())
            } catch (e: EngineLoadException) {
                throw e
            } catch (e: Exception) {
                throw EngineLoadException("${voice.id}: bad indic-tiny.json: ${e.message}", e)
            }
            val opened = ArrayList<OrtSession>()
            try {
                val env = OrtEnvironment.getEnvironment()
                OrtSession.SessionOptions().use { opts ->
                    opts.setIntraOpNumThreads(threads.coerceAtLeast(1))
                    opts.setInterOpNumThreads(1)
                    for (path in listOf(file(m.files.extra[ROLE_TEXT_ENCODER], "text encoder"), file(m.files.model, "flow decoder"), file(m.files.vocoder, "vocoder"))) {
                        opened += env.createSession(path, opts)
                    }
                    val rules = IndicText.rulesFor(m.languages.firstOrNull(), config.alphabet)
                    val english = EnglishWords.create(m.languages.firstOrNull(), pronouncer)
                    return IndicTinyModel(env, opened[0], opened[1], opened[2], config, rules, english, m.languages.firstOrNull()?.startsWith("en") == true, m.sampleRate, m.speakers.size.coerceAtLeast(1), threads)
                }
            } catch (t: Throwable) {
                opened.forEach { runCatching { it.close() } }
                if (t is EngineLoadException) throw t
                // UnsatisfiedLinkError lands here too (no ONNX Runtime JNI for this ABI).
                throw EngineLoadException("${voice.id}: ONNX Runtime could not load the model: ${t.message ?: t.javaClass.simpleName}", t)
            }
        }
    }
}
