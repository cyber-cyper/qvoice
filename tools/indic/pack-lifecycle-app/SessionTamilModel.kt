/* GPL-3.0-or-later. Private debug adapter only; no catalogue or service registration. */
package com.riniso.qvoice.integrationcheck

import android.content.Context
import com.riniso.qvoice.indicprobe.AndroidTamilEngine
import com.riniso.qvoice.research.indic.ResearchSynthesis
import com.riniso.qvoice.research.indic.TamilNumberFrontend

/** One bounded request, one final audio callback. No fabricated source ranges.
 * Single requests use their own session; document scope reuses a verified session.
 * Callback false has no further audio to suppress; this is not streaming cancellation.
 */
internal class PrivateTamilModel(private val context: Context, private val afterEncoder: () -> Unit = {}) : DocumentSessionModel {
    override val sampleRate = ResearchSynthesis.SAMPLE_RATE
    override val numSpeakers = 2
    override val threads = 2
    private var released = false
    private var activeEngine: AndroidTamilEngine? = null
    override var sessionOpens: Int = 0
        private set
    private fun checkpoint() { if (Thread.currentThread().isInterrupted) throw InterruptedException("Tamil synthesis interrupted") }
    private fun <T> open(block: (AndroidTamilEngine) -> T): T =
        AndroidTamilEngine.withEngine(context, ::checkpoint) { engine ->
            sessionOpens++
            block(engine)
        }
    @Synchronized override fun <T> withDocumentSession(block: () -> T): T {
        check(!released && activeEngine == null) { "Invalid document session state" }
        checkpoint()
        return open { engine ->
            activeEngine = engine
            try { block() } finally { activeEngine = null }
        }
    }
    @Synchronized override fun generate(text: String, sid: Int, speed: Float, language: String?,
                                       opening: Boolean, onChunk: (FloatArray) -> Boolean) {
        check(!released) { "Private Tamil adapter released" }
        require(sid in 0..1 && language == "ta") { "Private Tamil adapter: Tamil, speaker 0 or 1" }
        ResearchSynthesis.requireSpeed(speed)
        val normalized = TamilNumberFrontend.normalize(text)
        val checkpoint: () -> Unit = ::checkpoint
        checkpoint()
        fun synthesize(engine: AndroidTamilEngine): ResearchSynthesis.Result {
            val observed = object : ResearchSynthesis.Neural by engine {
                override fun encode(tokens: LongArray, speaker: Long): ResearchSynthesis.Encoder {
                    val result = engine.encode(tokens, speaker)
                    afterEncoder()
                    return result
                }
            }
            return ResearchSynthesis.synthesizeAtSpeed(normalized, if (sid == 0) "female" else "male", observed, 2026L, speed, checkpoint)
        }
        val audio = activeEngine?.let { synthesize(it) } ?: open { synthesize(it) }
        checkpoint()
        onChunk(audio.pcm)
    }
    @Synchronized override fun release() { check(activeEngine == null) { "Document session active" }; released = true }
}
