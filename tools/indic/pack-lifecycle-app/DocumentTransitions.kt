/* GPL-3.0-or-later. Private document boundary rendering, no playback side effects. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.research.indic.TamilDocumentPlan
import com.riniso.qvoice.research.indic.ResearchSynthesis

internal object DocumentTransitions {
    const val CONTINUATION = 1440 // 60 ms at 24 kHz; provisional listening-test policy
    fun pauseBefore(plan: TamilDocumentPlan.Plan, index: Int): Int {
        require(index in plan.segments.indices)
        if (index == 0) return 0
        return if (plan.segments[index-1].last() in ".?!") ResearchSynthesis.PAUSE else CONTINUATION
    }
    fun render(pcm: FloatArray, pause: Int): FloatArray {
        require(pause in setOf(0, CONTINUATION, ResearchSynthesis.PAUSE))
        require(pcm.size in 1..ResearchSynthesis.MAX_SAMPLES)
        require(pcm.all { it.isFinite() && it in -1f..1f })
        // Prefix the next segment, never append a dangling pause to the previous one.
        return if (pause == 0) pcm else FloatArray(pcm.size+pause).also { pcm.copyInto(it,pause) }
    }
}
internal class TransitionDocumentReader(private val reader: PrivateDocumentReader) {
    data class Frame(val index:Int, val speechSamples:Int, val pauseBeforeSamples:Int, val pcm:FloatArray)
    data class Result(val document:PrivateDocumentReader.Result,val pauseSamples:Long,val renderedSamples:Long)
    fun read(selection:PrivateVoiceRouter.Selection, raw:String, speed:Float=1f, onFrame:(Frame)->Boolean):Result {
        val plan=TamilDocumentPlan.plan(raw)
        var pauses=0L; var rendered=0L
        val doc=reader.read(selection,raw,speed) { i,chunk ->
            val pause=DocumentTransitions.pauseBefore(plan,i)
            val pcm=DocumentTransitions.render(chunk.samples,pause)
            pauses+=pause; rendered+=pcm.size
            onFrame(Frame(i,chunk.samples.size,pause,pcm))
        }
        check(rendered==doc.samples+pauses)
        return Result(doc,pauses,rendered)
    }
}
