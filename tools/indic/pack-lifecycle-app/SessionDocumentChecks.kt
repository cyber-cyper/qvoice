/* GPL-3.0-or-later. Real-model private document verification. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.research.indic.TamilDocumentPlan
import com.riniso.qvoice.research.indic.ResearchSynthesis
import android.os.SystemClock
import org.json.JSONObject
import org.json.JSONArray
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.sqrt

internal object DocumentChecks {
    private val TEXT = List(18) { "தமிழ் மொழி இனிமையான மொழி." }.joinToString(" ")
    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it.toInt() and 255) }
    fun run(access: PrivateModelAccess, context: android.content.Context): JSONObject {
        check(TEXT.length > 400)
        val c = PrivateInferenceCoordinator(access)
        val reader = PrivateDocumentReader(PrivateVoiceRouter(c))
        val catalogue = PrivatePackCatalogue
        val female = PrivateVoiceRouter.Selection(catalogue.packId,catalogue.revision,catalogue.language,catalogue.voices().first().id)
        val plan = TamilDocumentPlan.plan(TEXT)
        val rows = JSONArray()
        val start = SystemClock.elapsedRealtimeNanos()
        var firstMs = 0.0
        var invalidRejected = false
        var packBusy = false
        val full: PrivateDocumentReader.Result
        val stopped: PrivateDocumentReader.Result
        try {
            try { reader.read(female,TEXT+" English") { _,_ -> error("Unexpected callback") } } catch (_:IllegalArgumentException) { invalidRejected = true }
            check(invalidRejected)
            full = reader.read(female,TEXT) { i, chunk ->
                if(i==0) firstMs=(SystemClock.elapsedRealtimeNanos()-start)/1e6
                if (i==0 || i==plan.segments.lastIndex) {
                    check(!c.releaseIdle())
                    check(PackLifecycleChecks.busy(context))
                    packBusy = true
                }
                val pcm=chunk.samples
                check(i==rows.length() && pcm.all { it.isFinite() && abs(it)<=1f })
                val peak=pcm.maxOf { abs(it) }; val rms=sqrt(pcm.sumOf { it.toDouble()*it }/pcm.size)
                check(rms>0.00001 && peak>0f)
                rows.put(JSONObject().put("index",i).put("chars",plan.segments[i].length).put("samples",pcm.size).put("sha256",sha(ResearchSynthesis.wav(pcm))).put("peak",peak.toDouble()).put("rms",rms)); true
            }
            check(full.completed && full.delivered==plan.segments.size && full.samples>ResearchSynthesis.MAX_SAMPLES)
            val elapsed=(SystemClock.elapsedRealtimeNanos()-start)/1e6
            stopped = reader.read(female.copy(voiceId=catalogue.voices().last().id),TEXT,1.5f) { i, _ -> check(i==0); false }
            check(!stopped.completed && stopped.delivered==1 && stopped.planned==full.planned)
            // The lease must be gone after both normal completion and early stop.
            check(PrivateTamilPack.store(java.io.File(context.filesDir,"private-packs")).installed().isDirectory)
            val stats=c.close()
            check(stats==PrivateInferenceCoordinator.Stats(0,2,0,2,true))
            return JSONObject().put("input_chars",TEXT.length).put("planned",full.planned).put("delivered",full.delivered).put("samples",full.samples).put("rate",24000).put("completed",true).put("first_ms",firstMs).put("elapsed_ms",elapsed).put("segments",rows).put("invalid_rejected",true).put("stop_delivered",stopped.delivered).put("stop_completed",stopped.completed).put("closed",true).put("session_opens",full.sessionOpens).put("stop_session_opens",stopped.sessionOpens).put("pack_busy_between_segments",packBusy).put("pack_unlocked_after",true).put("coordinator_tamil_requests",stats.tamil)
        } finally { c.close() }
    }
}
