/* GPL-3.0-or-later. Private listening corpus, not pronunciation approval. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import org.json.JSONObject
import org.json.JSONArray
import com.riniso.qvoice.research.indic.TamilDocumentPlan

internal object ReviewChecks {
    const val TEXT="தமிழ் மொழி இனிமையான மொழி. இன்று பள்ளியில் மாணவர்கள் புத்தகம் படித்தனர். விலை ₹12,345.50. தள்ளுபடி 5.25%. மேலும் 2026 ஆம் ஆண்டு புதிய திட்டம் தொடங்கியது. மக்கள் ஒன்றாக இணைந்து செயல்பட்டனர்."
    fun speedFile(sid:Int,speed:Float)= "review-${if(sid==0) "female" else "male"}-${if(speed==.75f) "075" else "150"}.wav"
    fun run(access:PrivateModelAccess, directory:File):JSONObject {
        val cat=PrivatePackCatalogue;val c=PrivateInferenceCoordinator(access)
        val reader=TransitionDocumentReader(PrivateDocumentReader(PrivateVoiceRouter(c)))
        val plan=TamilDocumentPlan.plan(TEXT);check(plan.segments.size>1)
        val rows=JSONArray()
        try {
            for(v in cat.voices()) {
                val name="review-${if(v.speaker==0) "female" else "male"}-document.wav"
                val selection=PrivateVoiceRouter.Selection(cat.packId,cat.revision,cat.language,v.id)
                ReviewWaveWriter(File(directory,name)).use { writer ->
                    val segments=JSONArray()
                    val result=reader.read(selection,TEXT){f->
                        check(f.index==segments.length());writer.append(f.pcm)
                        segments.put(JSONObject().put("index",f.index).put("samples",f.pcm.size).put("pause_samples",f.pauseBeforeSamples));true
                    }
                    check(result.document.completed && result.document.sessionOpens==1 && result.document.delivered==plan.segments.size && result.renderedSamples==writer.samples.toLong())
                    val wav=writer.finish()
                    rows.put(JSONObject().put("file",name).put("sid",v.speaker).put("voice_id",v.id).put("speed",1.0).put("rate",24000).put("samples",wav.samples).put("bytes",wav.bytes).put("sha256",wav.sha256).put("segments",segments).put("session_opens",1))
                }
            }
            check(c.close()==PrivateInferenceCoordinator.Stats(0,2,0,2,true))
            return JSONObject().put("text",TEXT).put("normalized",plan.normalized).put("documents",rows).put("closed",true)
        } finally {c.close()}
    }
}
