/* GPL-3.0-or-later. Private real-model duration tests, not public TTS. */
package com.riniso.qvoice.integrationcheck

import android.os.SystemClock
import com.riniso.qvoice.research.indic.ResearchSynthesis
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.sqrt
import org.json.JSONObject
import org.json.JSONArray

internal object SpeedChecks {
    private const val TEXT = "விலை ₹12,345.50. தள்ளுபடி 5.25%."
    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it.toInt() and 255) }
    fun run(access: PrivateModelAccess, baseline: JSONObject): JSONObject {
        val c = PrivateInferenceCoordinator(access)
        val router = PrivateVoiceRouter(c)
        val catalogue = PrivatePackCatalogue
        val rows = JSONArray()
        val rejected = JSONArray()
        val trials = baseline.getJSONArray("trials")
        var stats: PrivateInferenceCoordinator.Stats? = null
        try {
            for (v in catalogue.voices()) {
                val selection = PrivateVoiceRouter.Selection(catalogue.packId,catalogue.revision,catalogue.language,v.id)
                val normal = (0 until trials.length()).map { trials.getJSONObject(it) }.single { it.getInt("sid") == v.speaker && it.getInt("round") == 2 }.getInt("samples")
                for (speed in listOf(.75f,1.5f)) {
                    var pcm = FloatArray(0); var callbacks=0
                    val start=SystemClock.elapsedRealtimeNanos()
                    val resolved=router.generate(selection,TEXT,speed) { chunk ->
                        check(chunk.sourceRange==null); callbacks++; pcm=chunk.samples; false
                    }
                    val ms=(SystemClock.elapsedRealtimeNanos()-start)/1e6
                    check(resolved==v && callbacks==1 && pcm.size in 2400..720000 && pcm.all { it.isFinite() && abs(it)<=1f })
                    val ratio=pcm.size.toDouble()/normal
                    check(if(speed<1f) ratio in 1.20..1.40 else ratio in 0.60..0.80)
                    val peak=pcm.maxOf { abs(it) }; val rms=sqrt(pcm.sumOf { it.toDouble()*it }/pcm.size)
                    check(rms>0.00001 && peak>0f)
                    rows.put(JSONObject().put("sid",v.speaker).put("voice_id",v.id).put("speed",speed.toDouble()).put("samples",pcm.size)
                        .put("baseline_samples",normal).put("rate",ResearchSynthesis.SAMPLE_RATE).put("callbacks",callbacks)
                        .put("sha256",sha(ResearchSynthesis.wav(pcm))).put("peak",peak.toDouble()).put("rms",rms).put("elapsed_ms",ms))
                }
            }
            val v=catalogue.voices().first()
            val selection=PrivateVoiceRouter.Selection(catalogue.packId,catalogue.revision,catalogue.language,v.id)
            for ((label,speed) in listOf("zero" to 0f,"below" to .74f,"above" to 1.51f,"nan" to Float.NaN,"infinity" to Float.POSITIVE_INFINITY)) {
                var blocked=false
                try { router.generate(selection,TEXT,speed) { error("Unexpected callback") } } catch (_:IllegalArgumentException) { blocked=true }
                check(blocked); rejected.put(label)
            }
        } finally { stats=c.close() }
        check(stats==PrivateInferenceCoordinator.Stats(0,4,0,4,true))
        return JSONObject().put("trials",rows).put("rejections",rejected).put("closed",true).put("tamil_requests",4)
    }
}
