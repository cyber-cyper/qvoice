/* GPL-3.0-or-later. Private shared-runtime experiment. */
package com.riniso.qvoice.indicprobe

import android.content.Context
import android.os.SystemClock
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKittenModelConfig
import com.riniso.qvoice.research.indic.VerifiedAssetCache
import java.io.File
import java.security.MessageDigest
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt
import org.json.JSONObject

object EnglishControl {
    // Real class for the sherpa JNI invoke(float[]) signature, not a lambda.
    private class Collector : (FloatArray) -> Int {
        private val digest = MessageDigest.getInstance("SHA-256")
        private val pcm=java.io.ByteArrayOutputStream()
        var samples=0; var peak=0f; var energy=0.0
        override fun invoke(audio: FloatArray): Int {
            check(audio.size<=720000-samples)
            val b=ByteBuffer.allocate(audio.size*4).order(ByteOrder.LITTLE_ENDIAN)
            for (v in audio) { check(v.isFinite()); peak=maxOf(peak,abs(v)); energy+=v.toDouble()*v; b.putFloat(v); val q=Math.rint(v.coerceIn(-1f,1f).toDouble()*32768.0).toInt().coerceIn(-32768,32767); pcm.write(q and 255); pcm.write((q shr 8) and 255) }
            digest.update(b.array()); samples+=audio.size
            return 1
        }
        fun wav(): ByteArray {
            val bytes=pcm.toByteArray(); return ByteBuffer.allocate(44+bytes.size).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII)); putInt(36+bytes.size); put("WAVEfmt ".toByteArray(Charsets.US_ASCII)); putInt(16); putShort(1); putShort(1); putInt(24000); putInt(48000); putShort(2); putShort(16); put("data".toByteArray(Charsets.US_ASCII)); putInt(bytes.size); put(bytes)
            }.array()
        }
        fun hash()=digest.digest().joinToString(""){ "%02x".format(it.toInt() and 255) }
    }
    fun run(ctx: Context, sid: Int, name: String): JSONObject {
        require(sid in 0..7 && (name=="english-$sid.wav" || (sid==0 && name=="english-repeat.wav")))
        val hashes=JSONObject(ctx.assets.open("english/hashes.json").bufferedReader().use{it.readText()})
        val root=File(ctx.cacheDir,"english-shared-runtime")
        for (name in hashes.keys()) {
            val parts=name.split('/')
            require(parts.all(EnglishAssetNames::safeComponent))
            val dir=parts.dropLast(1).fold(root){d,n->File(d,n)}
            VerifiedAssetCache.ensure(dir,parts.last(),hashes.getString(name)){ctx.assets.open("english/${EnglishAssetNames.assetPath(name)}")}
        }
        val config=OfflineTtsConfig(model=OfflineTtsModelConfig(kitten=OfflineTtsKittenModelConfig(
            model=File(root,"model.fp32.onnx").path, voices=File(root,"voices.bin").path,
            tokens=File(root,"tokens.txt").path, dataDir=File(root,"espeak").path),
            numThreads=2,debug=false,provider="cpu"),maxNumSentences=1)
        val start=SystemClock.elapsedRealtimeNanos()
        val tts=OfflineTts(assetManager=null,config=config)
        try {
            val rate=tts.sampleRate(); val speakers=tts.numSpeakers(); check(rate==24000 && speakers==8)
            val c=Collector(); val generateStart=System.nanoTime()
            tts.generateWithCallback("Hello. This is QVoice.",sid,1f,c)
            val generateEnd=System.nanoTime()
            check(c.samples in (rate/10)..(rate*30) && c.peak>0.0001f && c.energy>0.0 && c.peak<=1f)
            val wav=c.wav(); File(ctx.filesDir,name).writeBytes(wav)
            val wavHash=MessageDigest.getInstance("SHA-256").digest(wav).joinToString(""){ "%02x".format(it.toInt() and 255) }
            return JSONObject().put("file",name).put("bytes",wav.size).put("wav_sha256",wavHash).put("sid",sid).put("start_ns",generateStart).put("end_ns",generateEnd).put("sample_rate",rate).put("speakers",speakers).put("samples",c.samples)
                .put("peak",c.peak.toDouble()).put("rms",sqrt(c.energy/c.samples)).put("sha256",c.hash())
                .put("load_and_compute_ms",(SystemClock.elapsedRealtimeNanos()-start)/1e6)
        } finally { tts.release() }
    }
}
