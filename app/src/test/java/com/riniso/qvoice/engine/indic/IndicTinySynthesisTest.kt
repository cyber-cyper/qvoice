package com.riniso.qvoice.engine.indic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.ln

class IndicTinySynthesisTest {

    private val config = IndicTinyConfig.parse(File("../tools/packs/indic-tiny-ta/indic-tiny.json").readText())

    @Test
    fun tokensPutABlankBeforeBetweenAndAfterEveryCharacter() {
        // ' ' is id 2, 'அ' id 15 (index 13), unknown characters skipped.
        assertEquals(listOf(0L, 15L, 0L, 2L, 0L, 15L, 0L), IndicTinySynthesis.tokens("அ xஅ", config).toList())
    }

    @Test
    fun durationsAreCeiledThenScaledAndFeaturesRepeated() {
        // ceil(exp(ln 1.5)) = 2 frames and ceil(exp(ln 2.5)) = 3, scale 1: 5 frames, padded to 6.
        val a = IndicTinySynthesis.align(floatArrayOf(ln(1.5f), ln(2.5f)), floatArrayOf(10f, 20f), 1, 1f)
        assertEquals(5, a.frames)
        assertEquals(6, a.paddedFrames)
        assertEquals(listOf(10f, 10f, 20f, 20f, 20f, 0f), a.features.toList())
        assertEquals(listOf(1f, 1f, 1f, 1f, 1f, 0f), a.mask.toList())
    }

    @Test
    fun inverseStftReconstructsWhatTheForwardStftAnalysed() {
        val n = 64
        val hop = 16
        val window = DoubleArray(n) { 0.5 - 0.5 * cos(2 * PI * it / n) }
        val signal = DoubleArray(1024) { sin(2 * PI * 440 * it / 24000.0) * 0.5 + sin(2 * PI * 1234 * it / 24000.0) * 0.2 }
        // Centre-padded analysis, as Vocos does (n/2 on each side).
        val padded = DoubleArray(signal.size + n) { i -> signal.getOrElse(i - n / 2) { 0.0 } }
        val frames = (padded.size - n) / hop + 1
        val bins = n / 2 + 1
        val re = FloatArray(bins * frames)
        val im = FloatArray(bins * frames)
        for (f in 0 until frames) for (k in 0 until bins) {
            var sr = 0.0
            var si = 0.0
            for (t in 0 until n) {
                val x = padded[f * hop + t] * window[t]
                sr += x * cos(2 * PI * k * t / n)
                si -= x * sin(2 * PI * k * t / n)
            }
            re[k * frames + f] = sr.toFloat()
            im[k * frames + f] = si.toFloat()
        }
        val out = IndicTinySynthesis.istft(re, im, frames, window, hop, n / 2, n / 2)
        assertEquals((frames - 1) * hop, out.size)
        // Away from the very ends (where the window sum is thin), sample for sample.
        for (i in n until out.size - n) assertEquals("sample $i", signal[i], out[i].toDouble(), 1e-4)
    }

    /** A stand-in for the three graphs with the real tensor sizes. */
    private class FakeNeural(private val config: IndicTinyConfig) : IndicTinySynthesis.Neural {
        var velocityCalls = 0
        override fun encode(tokens: LongArray, speaker: Long) = IndicTinySynthesis.Encoded(
            mu = FloatArray(config.melChannels * tokens.size) { 0.1f },
            logw = FloatArray(tokens.size) { ln(2.5f) }, // 3 frames each
            cond = FloatArray(config.condDim),
        )
        override fun velocity(x: FloatArray, alignment: IndicTinySynthesis.Alignment, cond: FloatArray, t: Float): FloatArray {
            velocityCalls++
            return FloatArray(x.size) { -x[it] }
        }
        override fun spectrum(mel: FloatArray, frames: Int): IndicTinySynthesis.Spectrum {
            val bins = config.nFft / 2 + 1
            return IndicTinySynthesis.Spectrum(FloatArray(bins * frames) { 1f }, FloatArray(bins * frames))
        }
    }

    @Test
    fun oneChunkGivesHopSamplesPerFrameAfterTheConfiguredFlowSteps() {
        val neural = FakeNeural(config)
        val pcm = IndicTinySynthesis.synthesize("வணக்கம்", 0, 1f, config, neural, Random(1))
        // 7 characters → 15 tokens × ceil(3) frames × 0.9596 (female) = 43.18 → 43 frames.
        assertEquals(42 * config.hop, pcm.size)
        assertEquals(config.flowSteps, neural.velocityCalls)
        assertTrue(pcm.all { it in -1f..1f })
    }

    @Test
    fun fasterSpeechHasFewerFrames() {
        val normal = IndicTinySynthesis.synthesize("வணக்கம்", 1, 1f, config, FakeNeural(config), Random(1)).size
        val fast = IndicTinySynthesis.synthesize("வணக்கம்", 1, 1.5f, config, FakeNeural(config), Random(1)).size
        assertTrue("$fast < $normal", fast < normal)
    }

    @Test
    fun textWithNothingToSayGivesNoAudioAndNoModelCall() {
        val neural = FakeNeural(config)
        assertEquals(0, IndicTinySynthesis.synthesize("Hello 😀", 0, 1f, config, neural, Random(1)).size)
        assertEquals(0, neural.velocityCalls)
    }

    @Test
    fun audibleIgnoresNearSilence() {
        assertTrue(IndicTinySynthesis.audible(floatArrayOf(0f, 0.01f)))
        assertTrue(!IndicTinySynthesis.audible(floatArrayOf(0f, 1e-6f)) && abs(0f) == 0f)
    }
}
