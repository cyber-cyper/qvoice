/* GPL-3.0-or-later. Focus-gated private playback on actual AudioTrack. */
package com.riniso.qvoice.integrationcheck
import android.content.Context
import com.riniso.qvoice.research.indic.ResearchSynthesis
import org.json.JSONObject
import org.json.JSONArray
import java.security.MessageDigest
internal object FocusPlaybackChecks {
    private val TEXT=List(15){"தமிழ்"}.joinToString(" ")+". தமிழ் மொழி இனிமையான மொழி."
    fun run(access:PrivateModelAccess,context:Context):JSONObject {
        val cat=PrivatePackCatalogue
        val selection=PrivateVoiceRouter.Selection(cat.packId,cat.revision,cat.language,cat.voices().first().id)
        val c=PrivateInferenceCoordinator(access)
        val reader=TransitionDocumentReader(PrivateDocumentReader(PrivateVoiceRouter(c)))
        val rows=JSONArray()
        try {
            val fullStream=BoundedDocumentStream()
            val full=PlaybackFocus(AndroidSpeechFocus(context),fullStream::cancel).use { focus ->
              check(focus.acquire()){"Audio focus denied or lost before playback; no audio started"}
              val output=AndroidPcmOutput.open(buffered=true)
              PlaybackDrain(output,cancelled=focus::cancelled,prefillSamples=12000).use { sink ->
                val timeline=JSONArray()
                val epoch=System.nanoTime()
                fun sample(phase:String):Int {val head=sink.played();val underruns=sink.underruns();timeline.put(JSONObject().put("phase",phase).put("ms",(System.nanoTime()-epoch)/1_000_000).put("written",sink.written).put("played",head).put("underruns",underruns));return underruns}
                sample("initial")
                val r=fullStream.run({emit->reader.read(selection,TEXT,onFrame=emit)}) consume@{f->
                    sample("before-${f.index}")
                    if(!sink.write(f.pcm)){sink.close();return@consume false}
                    sample("after-${f.index}")
                    val hash=MessageDigest.getInstance("SHA-256").digest(ResearchSynthesis.wav(f.pcm)).joinToString(""){"%02x".format(it.toInt() and 255)}
                    rows.put(JSONObject().put("index",f.index).put("samples",f.pcm.size).put("sha256",hash));true
                }
                check(!r.cancelled && r.frames==3 && r.document?.document?.sessionOpens==1 && sink.written==r.samples)
                sample("before-drain")
                check(sink.drain() && !focus.cancelled());val played=sink.played();check(played==sink.written)
                val finalUnderruns=sample("after-drain")
                JSONObject().put("rate",24000).put("segments",rows).put("written",sink.written).put("played",played).put("underruns",finalUnderruns).put("drained",true)
                    .put("buffering",JSONObject().put("requested_prefill",12000).put("start_written",sink.startWritten).put("capacity_frames",output.bufferFrames).put("timeline",timeline))
              }
            }
            val stopStream=BoundedDocumentStream()
            val stop=PlaybackFocus(AndroidSpeechFocus(context),stopStream::cancel).use { focus ->
              check(focus.acquire()){"Audio focus denied or lost before stop test"}
              PlaybackDrain(AndroidPcmOutput.open(),cancelled=focus::cancelled).use { sink ->
                var played=0L
                val r=stopStream.run({emit->reader.read(selection,TEXT,onFrame=emit)}){f->
                    check(f.index==0 && !sink.write(f.pcm,2400))
                    played=sink.played();sink.close() // discard queued audio before waiting for native worker
                    focus.stop();check(focus.stopReason()==PlaybackFocus.Stop.USER)
                    false
                }
                check(r.cancelled && r.frames==1 && sink.written==2400L)
                JSONObject().put("written",sink.written).put("played",played).put("cancelled",true).put("frames",r.frames)
              }
            }
            check(c.releaseIdle());val stats=c.close();check(stats.closed && stats.tamil==2 && stats.releases==2)
            return full.put("stop",stop).put("released_after_stop",true).put("closed",true).put("focus",JSONObject().put("granted",2).put("abandoned",2).put("stop_reason","USER").put("policy","stop_on_loss_no_resume"))
        }finally{c.close()}
    }
}
