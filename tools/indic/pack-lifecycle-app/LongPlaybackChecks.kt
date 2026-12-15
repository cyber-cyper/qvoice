/* GPL-3.0-or-later. Private long-playback stress, no public player. */
package com.riniso.qvoice.integrationcheck
import android.content.Context
import com.riniso.qvoice.research.indic.ResearchSynthesis
import org.json.JSONObject
import org.json.JSONArray
import java.security.MessageDigest

internal object LongPlaybackChecks {
    private val TEXT=List(18){"தமிழ் மொழி இனிமையான மொழி."}.joinToString(" ")
    private fun sha(pcm:FloatArray)=MessageDigest.getInstance("SHA-256").digest(ResearchSynthesis.wav(pcm)).joinToString(""){"%02x".format(it.toInt() and 255)}
    fun run(access:PrivateModelAccess,context:Context):JSONObject {
        val cat=PrivatePackCatalogue
        val selection=PrivateVoiceRouter.Selection(cat.packId,cat.revision,cat.language,cat.voices().first().id)
        val c=PrivateInferenceCoordinator(access)
        val reader=TransitionDocumentReader(PrivateDocumentReader(PrivateVoiceRouter(c)))
        try {
            val stream=BoundedDocumentStream()
            val full=PlaybackFocus(AndroidSpeechFocus(context),stream::cancel).use { focus ->
                check(focus.acquire())
                val output=AndroidPcmOutput.open(buffered=true)
                val epoch=System.nanoTime()
                fun ms()=(System.nanoTime()-epoch)/1_000_000
                PlaybackDrain(output,now=::ms,cancelled=focus::cancelled,prefillSamples=12000).use { sink ->
                    val rows=JSONArray();val timeline=JSONArray()
                    fun snapshot(phase:String):Int {val head=sink.played();val u=sink.underruns();timeline.put(JSONObject().put("phase",phase).put("ms",ms()).put("written",sink.written).put("played",head).put("pending",sink.written-head).put("underruns",u));return u}
                    snapshot("initial")
                    val r=stream.run({emit->reader.read(selection,TEXT,onFrame=emit)}) consume@{f->
                        snapshot("before-${f.index}")
                        if(!sink.write(f.pcm)){sink.close();return@consume false}
                        snapshot("after-${f.index}")
                        rows.put(JSONObject().put("index",f.index).put("speech_samples",f.speechSamples).put("pause_samples",f.pauseBeforeSamples).put("samples",f.pcm.size).put("speech_sha256",sha(f.pcm.copyOfRange(f.pauseBeforeSamples,f.pcm.size))).put("rendered_sha256",sha(f.pcm)))
                        true
                    }
                    check(!r.cancelled && r.frames==6 && r.peakQueued==1 && r.document?.document?.sessionOpens==1 && r.samples==sink.written)
                    snapshot("before-drain");check(sink.drain() && !focus.cancelled());val finalUnderruns=snapshot("after-drain")
                    JSONObject().put("rate",24000).put("frames",r.frames).put("segments",rows).put("written",sink.written).put("played",sink.played()).put("underruns",finalUnderruns).put("start_ms",sink.startMs).put("start_written",sink.startWritten).put("capacity_frames",output.bufferFrames).put("peak_queued",r.peakQueued).put("session_opens",1).put("timeline",timeline)
                }
            }
            val stopStream=BoundedDocumentStream()
            val stop=PlaybackFocus(AndroidSpeechFocus(context),stopStream::cancel).use { focus ->
                check(focus.acquire())
                PlaybackDrain(AndroidPcmOutput.open(buffered=true),cancelled=focus::cancelled,prefillSamples=12000).use {sink ->
                    var stoppedAt=0L;var played=0L;var first=0L;var closeMs=0L
                    val r=stopStream.run({emit->reader.read(selection,TEXT,onFrame=emit)}){f->
                        if(f.index==0){check(sink.write(f.pcm));first=sink.written;true}
                        else {check(f.index==1 && f.pauseBeforeSamples==3600 && !sink.write(f.pcm,first+6000));played=sink.played();check(played>0);stoppedAt=System.nanoTime();sink.close();closeMs=(System.nanoTime()-stoppedAt)/1_000_000;focus.stop();false}
                    }
                    check(r.cancelled && r.frames==2 && sink.written==first+6000 && focus.stopReason()==PlaybackFocus.Stop.USER)
                    JSONObject().put("frames",r.frames).put("first_samples",first).put("written",sink.written).put("played",played).put("cancelled",true).put("close_ms",closeMs).put("cleanup_ms",(System.nanoTime()-stoppedAt)/1_000_000)
                }
            }
            check(c.releaseIdle());val stats=c.close();check(stats.english==0 && stats.tamil==2 && stats.releases==2 && stats.closed && stats.failures in 0..1)
            return full.put("stop",stop).put("closed",true).put("focus_grants",2).put("focus_releases",2).put("cancel_inference_failures",stats.failures)
        }finally{c.close()}
    }
}
