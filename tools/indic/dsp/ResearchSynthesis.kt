/* GPL-3.0-or-later. Bounded research pipeline; not a production TTS engine. */
package com.riniso.qvoice.research.indic

import java.util.Random
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

object ResearchSynthesis {
    const val SAMPLE_RATE = 24000
    const val MAX_SAMPLES = 30 * SAMPLE_RATE
    const val PAUSE = 3600
    data class Encoder(val mu: FloatArray, val logw: FloatArray, val cond: FloatArray)
    data class Spectrum(val real: FloatArray, val imag: FloatArray)
    interface Neural {
        fun encode(tokens: LongArray, speaker: Long): Encoder
        fun velocity(x: FloatArray, alignment: FrameAlignment.Result, cond: FloatArray, t: Float): FloatArray
        fun spectrum(mel: FloatArray, frames: Int): Spectrum
    }
    data class Result(val pcm: FloatArray, val chunks: Int, val tokens: Int, val seed: Long)
    const val MIN_SPEED = 0.75f
    const val MAX_SPEED = 1.5f
    fun requireSpeed(speed: Float) { require(speed.isFinite() && speed in MIN_SPEED..MAX_SPEED) { "Unsupported private speed" } }
    /** New noise from JVM Random, deliberately not NumPy RNG parity. No input text stored. */
    fun synthesize(text: String, voice: String, neural: Neural, seed: Long = 0L,
                   checkpoint: () -> Unit = {}): Result = synthesizeAtSpeed(text, voice, neural, seed, 1f, checkpoint)

    /** Adjust neural duration, not PCM sample rate. Fixed intersentence pause. */
    fun synthesizeAtSpeed(text: String, voice: String, neural: Neural, seed: Long, speed: Float,
                          checkpoint: () -> Unit = {}): Result {
        requireSpeed(speed)
        require(voice == "female" || voice == "male")
        require(text.length <= 400) { "Research input limit: 400 characters" }
        val chunks = TamilTokenFrontend.encodeNormalized(text)
        val random = Random(seed)
        val speaker = if (voice == "female") 14L else 15L
        val baseScale = if (voice == "female") .9596f else .9784f
        val scale = baseScale / speed
        val window = DoubleArray(1024) { .5-.5*cos(2*PI*it/1024) }
        val parts = mutableListOf<FloatArray>()
        var samples = 0
        for (chunk in chunks) {
            checkpoint()
            val enc = neural.encode(chunk.tokens, speaker)
            checkpoint()
            require(enc.logw.size == chunk.tokens.size && enc.cond.size == 112 && enc.cond.all { it.isFinite() })
            // Limit individual neural allocations to about 12.8 seconds of audio.
            val a = FrameAlignment.expand(enc.logw, enc.mu, 100, scale, 1200)
            require(a.frames >= 2) { "Too few acoustic frames" }
            val chunkSamples = (a.frames - 1) * 256
            val nextSize = samples + chunkSamples + if (parts.isEmpty()) 0 else PAUSE
            require(nextSize <= MAX_SAMPLES) { "Research audio limit: 30 seconds" }
            var x = FloatArray(100*a.paddedFrames) { random.nextGaussian().toFloat() * .667f }
            repeat(4) { step ->
                checkpoint()
                x = FlowMath.step(x, neural.velocity(x, a, enc.cond, step*.25f))
            }
            checkpoint()
            val spec = neural.spectrum(FlowMath.mel(x,a.frames,a.paddedFrames),a.frames)
            checkpoint()
            val pcm = SpectralReconstruction.reconstruct(spec.real,spec.imag,a.frames,window,256,512,512,checkpoint)
            check(pcm.size == chunkSamples)
            for (i in pcm.indices) {
                if (i % 4096 == 0) checkpoint()
                pcm[i] = pcm[i].coerceIn(-1f,1f)
            }
            parts.add(pcm); samples = nextSize
        }
        checkpoint()
        val audio = FloatArray(samples)
        var offset = 0
        parts.forEachIndexed { i, part ->
            if(i>0) offset += PAUSE
            part.copyInto(audio,offset); offset += part.size
        }
        check(offset == samples && audio.any { abs(it) > 1e-5f }) { "Silent output" }
        return Result(audio,chunks.size,chunks.sumOf { it.tokens.size },seed)
    }
    /** Standard RIFF PCM16 LE mono. Same round-to-nearest-even conversion as desktop. */
    fun wav(pcm: FloatArray, checkpoint: () -> Unit = {}): ByteArray {
        checkpoint()
        require(pcm.size in 1..MAX_SAMPLES && pcm.all { it.isFinite() })
        val bytes=pcm.size*2
        val b=ByteBuffer.allocate(44+bytes).order(ByteOrder.LITTLE_ENDIAN)
        fun tag(s:String) { b.put(s.toByteArray(Charsets.US_ASCII)) }
        tag("RIFF"); b.putInt(36+bytes); tag("WAVE"); tag("fmt "); b.putInt(16)
        b.putShort(1); b.putShort(1); b.putInt(SAMPLE_RATE); b.putInt(SAMPLE_RATE*2)
        b.putShort(2); b.putShort(16); tag("data"); b.putInt(bytes)
        pcm.forEachIndexed { i, sample ->
            if (i % 4096 == 0) checkpoint()
            b.putShort(Math.rint(sample.coerceIn(-1f,1f).toDouble()*32767).toInt().toShort())
        }
        checkpoint()
        return b.array()
    }
}
