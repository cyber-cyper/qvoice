/* GPL-3.0-or-later. Real-model streaming to a deterministic test sink, not a speaker. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.research.indic.ResearchSynthesis
import org.json.JSONObject
import org.json.JSONArray
import java.security.MessageDigest
internal object StreamChecks {
    private val TEXT=List(15){"தமிழ்"}.joinToString(" ")+". தமிழ் மொழி இனிமையான மொழி."
    private fun sha(pcm:FloatArray)=MessageDigest.getInstance("SHA-256").digest(ResearchSynthesis.wav(pcm)).joinToString(""){"%02x".format(it.toInt() and 255)}
    fun run(access:PrivateModelAccess):JSONObject {
        val cat=PrivatePackCatalogue
        val selection=PrivateVoiceRouter.Selection(cat.packId,cat.revision,cat.language,cat.voices().first().id)
        val c=PrivateInferenceCoordinator(access)
        val reader=TransitionDocumentReader(PrivateDocumentReader(PrivateVoiceRouter(c)))
        val caller=Thread.currentThread();val rows=JSONArray()
        try {
            val full=BoundedDocumentStream().run({sink->check(Thread.currentThread()!==caller);reader.read(selection,TEXT,onFrame=sink)}){f->
                check(Thread.currentThread()===caller && f.index==rows.length())
                rows.put(JSONObject().put("index",f.index).put("samples",f.pcm.size).put("sha256",sha(f.pcm)))
                true
            }
            check(full.frames==3 && full.peakQueued==1 && !full.cancelled && full.document?.document?.sessionOpens==1)
            val stop=BoundedDocumentStream().run({sink->reader.read(selection,TEXT,onFrame=sink)}){f->check(f.index==0);false}
            check(stop.cancelled && stop.frames==1 && stop.samples==113664L)
            check(c.releaseIdle()) // join and coordinator release before returning
            val stats=c.close();check(stats.tamil==2 && stats.releases==2 && stats.closed)
            return JSONObject().put("rate",24000).put("segments",rows).put("frames",full.frames).put("samples",full.samples).put("peak_queued",full.peakQueued).put("session_opens",1).put("stop_frames",stop.frames).put("stop_samples",stop.samples).put("stop_cancelled",stop.cancelled).put("released_after_stop",true).put("caller_thread_sink",true).put("closed",true)
        }finally{c.close()}
    }
}
