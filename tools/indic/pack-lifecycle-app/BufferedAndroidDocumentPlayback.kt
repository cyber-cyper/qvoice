/* GPL-3.0-or-later. Private instrumentation only; never changes system volume. */
package com.riniso.qvoice.integrationcheck
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.riniso.qvoice.research.indic.ResearchSynthesis
import org.json.JSONObject
import org.json.JSONArray
import java.security.MessageDigest

internal class AndroidPcmOutput private constructor(private val track:AudioTrack):PcmOutput {
    companion object {
        fun open(buffered:Boolean=false):AndroidPcmOutput {
            val rate=PlaybackDrain.RATE
            val min=AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT)
            check(min>0 && min<=192000){"Unsupported AudioTrack buffer"}
            val track=AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(maxOf(min,if(buffered)48000 else 24000)).setTransferMode(AudioTrack.MODE_STREAM).build()
            try {
                check(track.state==AudioTrack.STATE_INITIALIZED && track.sampleRate==rate)
                check(!buffered || track.bufferSizeInFrames in 12000..192000){"Unsupported prefill capacity"}
                check(track.setVolume(0.2f)==AudioTrack.SUCCESS)
                return AndroidPcmOutput(track)
            }catch(t:Throwable){track.release();throw t}
        }
    }
    val bufferFrames:Int get()=track.bufferSizeInFrames
    override fun start(){track.play();check(track.playState==AudioTrack.PLAYSTATE_PLAYING)}
    override fun write(data:ShortArray,offset:Int,count:Int)=track.write(data,offset,count,AudioTrack.WRITE_NON_BLOCKING)
    override fun head()=track.playbackHeadPosition.toLong() and 0xffffffffL
    override fun underruns()=track.underrunCount
    override fun close(){try{if(track.playState==AudioTrack.PLAYSTATE_PLAYING)track.pause();track.flush()}finally{track.release()}}
}
internal object PlaybackChecks {
    private val TEXT=List(15){"தமிழ்"}.joinToString(" ")+". தமிழ் மொழி இனிமையான மொழி."
    fun run(access:PrivateModelAccess):JSONObject {
        val cat=PrivatePackCatalogue
        val selection=PrivateVoiceRouter.Selection(cat.packId,cat.revision,cat.language,cat.voices().first().id)
        val c=PrivateInferenceCoordinator(access)
        val reader=TransitionDocumentReader(PrivateDocumentReader(PrivateVoiceRouter(c)))
        val rows=JSONArray()
        try {
            val full=PlaybackDrain(AndroidPcmOutput.open()).use { sink ->
                val r=BoundedDocumentStream().run({emit->reader.read(selection,TEXT,onFrame=emit)}){f->
                    check(sink.write(f.pcm))
                    val hash=MessageDigest.getInstance("SHA-256").digest(ResearchSynthesis.wav(f.pcm)).joinToString(""){"%02x".format(it.toInt() and 255)}
                    rows.put(JSONObject().put("index",f.index).put("samples",f.pcm.size).put("sha256",hash));true
                }
                check(!r.cancelled && r.frames==3 && r.document?.document?.sessionOpens==1 && sink.written==r.samples)
                check(sink.drain());val played=sink.played();check(played==sink.written)
                JSONObject().put("rate",24000).put("segments",rows).put("written",sink.written).put("played",played).put("underruns",sink.underruns()).put("drained",true)
            }
            val stop=PlaybackDrain(AndroidPcmOutput.open()).use { sink ->
                var played=0L
                val r=BoundedDocumentStream().run({emit->reader.read(selection,TEXT,onFrame=emit)}){f->
                    check(f.index==0 && !sink.write(f.pcm,2400))
                    played=sink.played();sink.close() // discard queued audio before waiting for native worker
                    false
                }
                check(r.cancelled && r.frames==1 && sink.written==2400L)
                JSONObject().put("written",sink.written).put("played",played).put("cancelled",true).put("frames",r.frames)
            }
            check(c.releaseIdle());val stats=c.close();check(stats.closed && stats.tamil==2 && stats.releases==2)
            return full.put("stop",stop).put("released_after_stop",true).put("closed",true)
        }finally{c.close()}
    }
}
