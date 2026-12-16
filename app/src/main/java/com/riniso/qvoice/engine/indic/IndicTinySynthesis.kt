package com.riniso.qvoice.engine.indic

import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * The Indic Tiny pipeline for one chunk of prepared text, without Android or
 * ONNX Runtime types, so all of it is unit-tested (IndicTinySynthesisTest).
 * Ported from ChatGPT's research (branch research/tamil-32B3A4W:
 * tools/indic/dsp/ResearchSynthesis.kt, FrameAlignment.kt, FlowMath.kt,
 * SpectralReconstruction.kt), whose output matched the publisher's own
 * inference code on the Galaxy M31 (research 32B2A–32B3A4C). The model's
 * numbers that were constants there come from [IndicTinyConfig] here.
 *
 * Steps (the publisher's onnx_infer.py, reviewed in research 32B1C):
 * 1. the text encoder gives per-character features, log-durations and a
 *    speaker/language conditioning vector;
 * 2. durations: ceil(exp(logw)) × the speaker's length scale ÷ speed, each
 *    character's features repeated for its frames (padded to even);
 * 3. flow matching: Gaussian noise × noise scale, then [IndicTinyConfig.flowSteps]
 *    Euler steps of the decoder's velocity;
 * 4. de-normalised mel → the Vocos vocoder's complex spectrum → inverse STFT
 *    (periodic Hann window, centre trim of n_fft/2 on both sides).
 */
object IndicTinySynthesis {

    data class Encoded(val mu: FloatArray, val logw: FloatArray, val cond: FloatArray)
    data class Spectrum(val real: FloatArray, val imag: FloatArray)

    /** The three ONNX graphs. IndicTinyModel implements it with ONNX Runtime. */
    interface Neural {
        fun encode(tokens: LongArray, speaker: Long): Encoded
        fun velocity(x: FloatArray, alignment: Alignment, cond: FloatArray, t: Float): FloatArray
        fun spectrum(mel: FloatArray, frames: Int): Spectrum
    }

    /** Most frames one chunk may have (~42 s at 24 kHz): a guard against a runaway duration, not a limit real text reaches. */
    const val MAX_FRAMES = 4000

    /** Ids for [text]: blank (0) before, between and after the characters; characters the model lacks are skipped. */
    fun tokens(text: String, config: IndicTinyConfig): LongArray {
        val ids = text.mapNotNull(config::idOf)
        val out = LongArray(ids.size * 2 + 1)
        ids.forEachIndexed { i, id -> out[2 * i + 1] = id }
        return out
    }

    /**
     * PCM for one chunk, in [-1, 1], at the pack's sample rate. Empty when the
     * text has nothing the model can say. [checkpoint] is called between the
     * steps (each a few hundred ms) so a stop needn't wait for the whole chunk.
     */
    fun synthesize(
        text: String,
        sid: Int,
        speed: Float,
        config: IndicTinyConfig,
        neural: Neural,
        random: Random,
        checkpoint: () -> Unit = {},
    ): FloatArray {
        // Nothing to say without a letter (punctuation alone would be noise).
        if (text.none { it.isLetter() && config.idOf(it) != null }) return FloatArray(0)
        val tokens = tokens(text, config)
        val speaker = config.speaker(sid)
        // Speed comes from Prosody (0.5-1.5× in the model; Sonic does the rest).
        val scale = speaker.lengthScale / speed.coerceIn(0.5f, 2f)
        checkpoint()
        val enc = neural.encode(tokens, speaker.modelSpeaker)
        require(enc.logw.size == tokens.size && enc.cond.size == config.condDim && enc.mu.size == config.melChannels * tokens.size) {
            "encoder output sizes"
        }
        val a = align(enc.logw, enc.mu, config.melChannels, scale)
        if (a.frames < 2) return FloatArray(0)
        var x = FloatArray(config.melChannels * a.paddedFrames) { random.nextGaussian().toFloat() * config.noiseScale }
        val dt = 1f / config.flowSteps
        for (step in 0 until config.flowSteps) {
            checkpoint()
            val v = neural.velocity(x, a, enc.cond, step * dt)
            require(v.size == x.size) { "decoder output size" }
            for (i in x.indices) x[i] += dt * v[i]
        }
        checkpoint()
        val mel = FloatArray(config.melChannels * a.frames) { i ->
            x[(i / a.frames) * a.paddedFrames + i % a.frames] * config.melStd + config.melMean
        }
        val spec = neural.spectrum(mel, a.frames)
        checkpoint()
        val window = DoubleArray(config.nFft) { 0.5 - 0.5 * cos(2 * PI * it / config.nFft) }
        val pcm = istft(spec.real, spec.imag, a.frames, window, config.hop, config.nFft / 2, config.nFft / 2)
        for (i in pcm.indices) {
            val s = pcm[i]
            pcm[i] = if (s.isFinite()) s.coerceIn(-1f, 1f) else 0f
        }
        return pcm
    }

    /** Frames per character and the features repeated over them. Channel-major tensors. */
    data class Alignment(val frames: Int, val paddedFrames: Int, val mask: FloatArray, val features: FloatArray)

    fun align(logDurations: FloatArray, features: FloatArray, channels: Int, lengthScale: Float): Alignment {
        val tokens = logDurations.size
        require(tokens >= 1 && features.size == channels * tokens) { "alignment input sizes" }
        var sum = 0.0
        val cumulative = FloatArray(tokens)
        for (i in 0 until tokens) {
            val l = logDurations[i]
            // The publisher's order: ceil, then the scale (no rounding after it).
            val d = if (l.isFinite()) ceil(exp(l.toDouble()).toFloat().toDouble()).toFloat() * lengthScale else 0f
            sum += d.toDouble()
            require(sum <= MAX_FRAMES) { "duration limit exceeded" }
            cumulative[i] = sum.toFloat()
        }
        val frames = sum.toFloat().coerceAtLeast(1f).toInt()
        val padded = (frames + 1) and -2
        val mask = FloatArray(padded)
        val expanded = FloatArray(channels * padded)
        var token = 0
        for (frame in 0 until frames) {
            while (token < tokens && cumulative[token] <= frame.toFloat()) token++
            if (token == tokens) break
            mask[frame] = 1f
            for (c in 0 until channels) expanded[c * padded + frame] = features[c * tokens + token]
        }
        return Alignment(frames, padded, mask, expanded)
    }

    /**
     * Inverse STFT by weighted overlap-add, from a one-sided spectrum laid out
     * bin-major ([bins][frames]). The same window for analysis and synthesis
     * (Vocos's), so samples are divided by the summed squared window.
     */
    fun istft(real: FloatArray, imag: FloatArray, frames: Int, window: DoubleArray, hop: Int, trimLeft: Int, trimRight: Int): FloatArray {
        val n = window.size
        require(n >= 2 && (n and (n - 1)) == 0 && hop in 1..n) { "STFT settings" }
        val bins = n / 2 + 1
        require(real.size == bins * frames && imag.size == bins * frames) { "spectrum size" }
        val full = (frames - 1) * hop + n
        require(trimLeft >= 0 && trimRight >= 0 && trimLeft + trimRight < full) { "trim" }
        val audio = DoubleArray(full)
        val weights = DoubleArray(full)
        val re = DoubleArray(n)
        val im = DoubleArray(n)
        for (frame in 0 until frames) {
            for (k in 0 until bins) {
                re[k] = real[k * frames + frame].toDouble()
                im[k] = if (k == 0 || k == n / 2) 0.0 else imag[k * frames + frame].toDouble()
            }
            for (k in 1 until n / 2) {
                re[n - k] = re[k]
                im[n - k] = -im[k]
            }
            inverseFft(re, im)
            val start = frame * hop
            for (i in 0 until n) {
                val w = window[i]
                audio[start + i] += re[i] / n * w
                weights[start + i] += w * w
            }
        }
        return FloatArray(full - trimLeft - trimRight) { i ->
            val j = i + trimLeft
            if (weights[j] > 1e-12) (audio[j] / weights[j]).toFloat() else 0f
        }
    }

    /** In-place radix-2 FFT with the inverse's sign (scaling left to the caller). */
    private fun inverseFft(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val a = re[i]; re[i] = re[j]; re[j] = a
                val b = im[i]; im[i] = im[j]; im[j] = b
            }
        }
        var len = 2
        while (len <= n) {
            val angle = 2 * PI / len
            val c = cos(angle)
            val s = sin(angle)
            for (base in 0 until n step len) {
                var wr = 1.0
                var wi = 0.0
                for (k in 0 until len / 2) {
                    val a = base + k
                    val b = a + len / 2
                    val tr = wr * re[b] - wi * im[b]
                    val ti = wr * im[b] + wi * re[b]
                    re[b] = re[a] - tr; im[b] = im[a] - ti
                    re[a] += tr; im[a] += ti
                    val next = wr * c - wi * s
                    wi = wr * s + wi * c
                    wr = next
                }
            }
            len *= 2
        }
    }

    /** True when [pcm] has audible content (a guard used by tests and logs). */
    fun audible(pcm: FloatArray): Boolean = pcm.any { abs(it) > 1e-5f }
}
