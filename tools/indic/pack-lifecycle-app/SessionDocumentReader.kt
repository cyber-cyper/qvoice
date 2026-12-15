/* GPL-3.0-or-later. Private document streaming with a single scoped native session. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.research.indic.TamilDocumentPlan
import com.riniso.qvoice.research.indic.ResearchSynthesis
import com.riniso.qvoice.engine.SpeechAudioChunk
internal class PrivateDocumentReader(private val router: PrivateVoiceRouter) {
    data class Result(val planned: Int, val delivered: Int, val samples: Long, val completed: Boolean, val sessionOpens: Int)
    fun read(selection: PrivateVoiceRouter.Selection, raw: String, speed: Float = 1f,
             onSegment: (Int, SpeechAudioChunk) -> Boolean): Result {
        PrivatePackCatalogue.resolve(selection.packId, selection.revision, selection.locale, selection.voiceId)
        ResearchSynthesis.requireSpeed(speed)
        val plan = TamilDocumentPlan.plan(raw)
        if (Thread.currentThread().isInterrupted) throw InterruptedException("Document interrupted")
        return router.withVoice(selection, speed) { model, voice ->
            check(model is DocumentSessionModel) { "Document session capability unavailable" }
            val before = model.sessionOpens
            var delivered = 0; var samples = 0L; var completed = true
            model.withDocumentSession {
                for ((index, segment) in plan.segments.withIndex()) {
                    if (Thread.currentThread().isInterrupted) throw InterruptedException("Document interrupted")
                    var callbacks = 0; var keepGoing = true
                    model.generateWithRanges(segment, voice.speaker, speed, "ta") { chunk ->
                        check(++callbacks == 1 && chunk.sourceRange == null && chunk.samples.isNotEmpty() && chunk.samples.size <= ResearchSynthesis.MAX_SAMPLES)
                        if (Thread.currentThread().isInterrupted) throw InterruptedException("Document interrupted")
                        samples += chunk.samples.size; delivered++
                        keepGoing = onSegment(index, chunk)
                        false
                    }
                    check(callbacks == 1)
                    if (!keepGoing) { completed = false; break }
                }
            }
            val opens = model.sessionOpens - before
            check(opens == 1) { "Document reloaded native sessions" }
            Result(plan.segments.size, delivered, samples, completed, opens)
        }
    }
}
