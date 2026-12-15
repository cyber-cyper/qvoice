/* GPL-3.0-or-later. Private debug adapter only; no catalogue or service registration. */
package com.riniso.qvoice.integrationcheck

import android.content.Context
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.indicprobe.AndroidTamilEngine
import com.riniso.qvoice.research.indic.ResearchSynthesis
import com.riniso.qvoice.research.indic.TamilNumberFrontend

/** One bounded request, one final audio callback. No fabricated source ranges.
 * Uses the verified per-request session lifecycle rather than caching native sessions.
 * Callback false has no further audio to suppress; this is not streaming cancellation.
 */
internal class PrivateTamilModel(private val context: Context, private val afterEncoder: () -> Unit = {}) : SpeechModel {
    override val sampleRate = ResearchSynthesis.SAMPLE_RATE
    override val numSpeakers = 2
    override val threads = 2
    private var released = false
    @Synchronized override fun generate(text: String, sid: Int, speed: Float, language: String?,
                                       opening: Boolean, onChunk: (FloatArray) -> Boolean) {
        check(!released) { "Private Tamil adapter released" }
        require(sid in 0..1 && speed == 1f && language == "ta") { "Private Tamil adapter: Tamil, speed 1 only, speaker 0 or 1" }
        val normalized = TamilNumberFrontend.normalize(text)
        val checkpoint: () -> Unit = { if (Thread.currentThread().isInterrupted) throw InterruptedException("Tamil synthesis interrupted") }
        val audio = AndroidTamilEngine.withEngine(context, checkpoint) { engine ->
            val observed = object : ResearchSynthesis.Neural by engine {
                override fun encode(tokens: LongArray, speaker: Long): ResearchSynthesis.Encoder {
                    val result = engine.encode(tokens, speaker)
                    afterEncoder()
                    return result
                }
            }
            ResearchSynthesis.synthesize(normalized, if (sid == 0) "female" else "male", observed, 2026L, checkpoint)
        }
        checkpoint()
        onChunk(audio.pcm)
    }
    @Synchronized override fun release() { released = true }
}
