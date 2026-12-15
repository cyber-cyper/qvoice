/* GPL-3.0-or-later. Real-model transition fixture. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.research.indic.TamilDocumentPlan
import com.riniso.qvoice.research.indic.ResearchSynthesis
import org.json.JSONObject
import org.json.JSONArray
import java.security.MessageDigest

internal object TransitionChecks {
    private val TEXT=List(15){"தமிழ்"}.joinToString(" ")+". தமிழ் மொழி இனிமையான மொழி."
    private fun sha(pcm:FloatArray)=MessageDigest.getInstance("SHA-256").digest(ResearchSynthesis.wav(pcm)).joinToString(""){"%02x".format(it.toInt() and 255)}
    fun run(access:PrivateModelAccess):JSONObject {
        val plan=TamilDocumentPlan.plan(TEXT)
        check(plan.segments.size==3)
        val c=PrivateInferenceCoordinator(access)
        val cat=PrivatePackCatalogue
        val selection=PrivateVoiceRouter.Selection(cat.packId,cat.revision,cat.language,cat.voices().first().id)
        val reader=TransitionDocumentReader(PrivateDocumentReader(PrivateVoiceRouter(c)))
        val rows=JSONArray()
        try {
            val full=reader.read(selection,TEXT) { frame ->
                val i=frame.index; val pause=frame.pauseBeforeSamples
                check(i==rows.length() && pause==listOf(0,1440,3600)[i])
                check(frame.pcm.take(pause).all{it==0f})
                val speech=frame.pcm.copyOfRange(pause,frame.pcm.size)
                check(speech.size==frame.speechSamples && speech.any{kotlin.math.abs(it)>1e-5f})
                rows.put(JSONObject().put("index",i).put("speech_samples",speech.size).put("pause_samples",pause).put("rendered_samples",frame.pcm.size).put("speech_sha256",sha(speech)).put("rendered_sha256",sha(frame.pcm)))
                true
            }
            check(full.document.completed && full.document.delivered==3 && full.document.sessionOpens==1 && full.pauseSamples==5040L)
            val stop=reader.read(selection,TEXT) { frame -> check(frame.index==0 && frame.pauseBeforeSamples==0);false }
            check(!stop.document.completed && stop.document.delivered==1 && stop.pauseSamples==0L && stop.document.sessionOpens==1)
            check(c.close()==PrivateInferenceCoordinator.Stats(0,2,0,2,true))
            return JSONObject().put("rate",24000).put("segments",rows).put("speech_samples",full.document.samples).put("pause_samples",full.pauseSamples).put("rendered_samples",full.renderedSamples).put("session_opens",full.document.sessionOpens).put("stop_delivered",stop.document.delivered).put("stop_pause_samples",stop.pauseSamples).put("closed",true)
        } finally { c.close() }
    }
}
