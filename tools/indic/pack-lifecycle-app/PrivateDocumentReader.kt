/* GPL-3.0-or-later. Private document orchestration, not a public TTS route. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.research.indic.TamilDocumentPlan
import com.riniso.qvoice.research.indic.ResearchSynthesis
import com.riniso.qvoice.engine.SpeechAudioChunk

internal class PrivateDocumentReader(private val router: PrivateVoiceRouter) {
    data class Result(val planned: Int, val delivered: Int, val samples: Long, val completed: Boolean)
    /** Preflight the entire document. Emit one bounded PCM segment at a time; no full audio allocation.
     * Each segment uses the existing coordinator and native session lifecycle independently. */
    fun read(selection: PrivateVoiceRouter.Selection, raw: String, speed: Float = 1f,
             onSegment: (Int, SpeechAudioChunk) -> Boolean): Result {
        PrivatePackCatalogue.resolve(selection.packId, selection.revision, selection.locale, selection.voiceId)
        ResearchSynthesis.requireSpeed(speed)
        val plan = TamilDocumentPlan.plan(raw)
        var delivered = 0; var samples = 0L
        for ((index, segment) in plan.segments.withIndex()) {
            check(!Thread.currentThread().isInterrupted) { "Document interrupted" }
            var callbacks = 0; var keepGoing = true
            router.generate(selection, segment, speed) { chunk ->
                check(++callbacks == 1 && chunk.sourceRange == null && chunk.samples.isNotEmpty() && chunk.samples.size <= ResearchSynthesis.MAX_SAMPLES)
                samples += chunk.samples.size; delivered++
                keepGoing = onSegment(index, chunk)
                false // Existing private adapter emits exactly one chunk per request.
            }
            check(callbacks == 1)
            if (!keepGoing) return Result(plan.segments.size, delivered, samples, false)
        }
        return Result(plan.segments.size, delivered, samples, true)
    }
}
