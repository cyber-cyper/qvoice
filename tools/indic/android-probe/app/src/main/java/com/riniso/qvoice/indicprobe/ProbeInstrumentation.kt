/* GPL-3.0-or-later. Isolated research instrumentation, not a TTS service. */
package com.riniso.qvoice.indicprobe

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import android.os.Debug
import android.os.SystemClock
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import com.riniso.qvoice.research.indic.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.security.MessageDigest
import org.json.JSONObject
import org.json.JSONArray
import kotlin.math.*

class ProbeInstrumentation : Instrumentation() {
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }
    override fun onStart() {
        val report=JSONObject()
        val output=Bundle()
        try {
            runProbe(report)
            report.put("status", "completed")
            output.putString("stream", "\nQVOICE_INDIC_PROBE_COMPLETED\n${asciiJson(report.toString())}\n")
            finish(Activity.RESULT_OK,output)
        } catch (e: Throwable) {
            report.put("status","failed").put("error",e.toString())
            output.putString("stream","\nQVOICE_INDIC_PROBE_FAILED\n${asciiJson(report.toString())}\n")
            finish(Activity.RESULT_CANCELED,output)
        }
    }
    private fun runProbe(report: JSONObject) {
        val ctx=targetContext
        val hashes=JSONObject(ctx.assets.open("hashes.json").bufferedReader().use { it.readText() })
        val root=File(ctx.cacheDir,"pinned-research").apply { mkdirs() }
        val cacheStart=SystemClock.elapsedRealtimeNanos()
        var reused=0; var staged=0; var bytes=0L
        for (name in hashes.keys()) {
            val entry=VerifiedAssetCache.ensure(root,name,hashes.getString(name)) { ctx.assets.open(name) }
            if(entry.reused) reused++ else staged++
            bytes+=entry.bytes
        }
        report.put("asset_cache",JSONObject().put("reused",reused).put("staged",staged).put("bytes",bytes).put("prepare_ms",ms(cacheStart)))
        // Second pass on the three graphs: must read verified cache, never reopen assets.
        val warmStart=SystemClock.elapsedRealtimeNanos()
        for(name in listOf("text_encoder.onnx","flow_decoder.onnx","vocoder.onnx")) {
            check(VerifiedAssetCache.ensure(root,name,hashes.getString(name)) { error("Warm cache unexpectedly missed: $name") }.reused)
        }
        report.getJSONObject("asset_cache").put("warm_graph_hits",3).put("warm_verify_ms",ms(warmStart))
        val capture=JSONObject(File(root,"report.json").readText())
        check(capture.getString("manifest_sha256")=="0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73")
        report.put("model_manifest",capture.getString("manifest_sha256")).put("ort_dependency","1.23.2").put("threads",2).put("abis",android.os.Build.SUPPORTED_ABIS.joinToString()).put("pss_before_kib",Debug.getPss())
        // Verify the restricted Kotlin frontend before any neural inference.
        var checked=0; var checkedTokens=0
        for (line in File(root,"frontend-32B2C1-reference.tsv").readLines(Charsets.UTF_8)) {
            val fields=line.split('\t'); check(fields.size==3)
            val chunks=TamilTokenFrontend.encodeNormalized(fields[0]); val texts=fields[1].split('|')
            val ids=fields[2].split('|').map { row -> row.split(',').map(String::toLong).toLongArray() }
            check(chunks.size==texts.size && chunks.size==ids.size)
            for (j in chunks.indices) {
                check(chunks[j].text==texts[j] && chunks[j].tokens.contentEquals(ids[j])) { "frontend parity mismatch" }
                checkedTokens+=ids[j].size
            }
            checked++
        }
        check(checked==22)
        report.put("frontend_cases",checked).put("frontend_tokens",checkedTokens)
        var numericCases=0
        for(line in File(root,"frontend-32B2C3-reference.tsv").readLines(Charsets.UTF_8)) {
            val fields=line.split('\t'); check(fields.size==2)
            check(TamilNumberFrontend.normalize(fields[0])==fields[1]) { "number normalization mismatch at case $numericCases" }
            numericCases++
        }
        check(numericCases==28)
        report.put("normalization_cases",numericCases)
        var extendedCases=0
        for(line in File(root,"frontend-32B2C3B-reference.tsv").readLines(Charsets.UTF_8)) {
            val fields=line.split('\t'); check(fields.size==2)
            check(TamilNumberFrontend.normalize(fields[0])==fields[1]) { "extended normalization mismatch at case $extendedCases" }
            extendedCases++
        }
        check(extendedCases==43)
        report.put("extended_normalization_cases",extendedCases)
        val frontend=JSONObject(File(root,"frontend-32B1C-reference.json").readText())
        val normalizedNumbers=TamilNumberFrontend.normalize(frontend.getJSONObject("numbers").getString("text")); check(normalizedNumbers==frontend.getJSONObject("numbers").getString("normalized"))
        val frontendTokens=TamilTokenFrontend.encodeNormalized(normalizedNumbers).single().tokens
        val env=OrtEnvironment.getEnvironment()
        val results=JSONObject(); report.put("voices",results)
        val load=SystemClock.elapsedRealtimeNanos()
        OrtSession.SessionOptions().use { opts ->
            opts.setIntraOpNumThreads(2); opts.setInterOpNumThreads(1)
            env.createSession(File(root,"text_encoder.onnx").path,opts).use { encoder ->
                env.createSession(File(root,"flow_decoder.onnx").path,opts).use { decoder ->
                    env.createSession(File(root,"vocoder.onnx").path,opts).use { vocoder ->
                        report.put("load_ms",ms(load)).put("pss_loaded_kib",Debug.getPss())
                        val cases=capture.getJSONArray("cases")
                        require(cases.length()==2)
                        for (i in 0 until cases.length()) {
                            val c=cases.getJSONObject(i); val voice=c.getString("voice")
                            require(voice=="female" || voice=="male")
                            val stats=JSONObject(); results.put(voice,stats)
                            val errors=JSONObject(); stats.put("errors",errors)
                            val toks=c.getJSONArray("tokens"); val n=toks.length(); require(n in 1..2048)
                            val referenceTokens=LongArray(n){ toks.getLong(it) }; val tokens=frontendTokens.copyOf(); check(tokens.contentEquals(referenceTokens)) { "Kotlin token mismatch against captured input" }; require(tokens.all{ it in 0..67 && it!=1L })
                            val frames=c.getInt("frames"); val padded=c.getInt("padded"); require(frames in 2..padded && padded<=5626 && padded%2==0)
                            fun ref(name:String,count:Int):FloatArray {
                                require(count in 1..4300000)
                                val f=File(root,"$voice-$name.f32"); require(f.length()==4L*count)
                                val b=ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
                                return FloatArray(count){ b.float.also{ require(it.isFinite()) } }
                            }
                            fun compare(name:String,actual:FloatArray) {
                                val expected=ref(name,actual.size); var max=0.0; var sum=0.0; var power=0.0
                                for(j in actual.indices){ require(actual[j].isFinite()); val e=actual[j].toDouble()-expected[j]; max=max(max,abs(e)); sum+=e*e; power+=expected[j].toDouble()*expected[j] }
                                errors.put(name,JSONObject().put("count",actual.size).put("max_abs",max).put("rmse",sqrt(sum/actual.size)).put("relative_l2",if(power>0) sqrt(sum/power) else JSONObject.NULL))
                            }
                            fun longs(a:LongArray,vararg shape:Long)=OnnxTensor.createTensor(env,LongBuffer.wrap(a),shape)
                            fun floats(a:FloatArray,vararg shape:Long)=OnnxTensor.createTensor(env,FloatBuffer.wrap(a),shape)
                            fun run(s:OrtSession,inputs:Map<String,()->OnnxTensor>,outputs:Map<String,LongArray>):Map<String,FloatArray> {
                                val tensors=linkedMapOf<String,OnnxTensor>()
                                try {
                                    check(s.inputNames==inputs.keys && s.outputNames==outputs.keys) { "graph contract mismatch" }
                                    for ((key,make) in inputs) tensors[key]=make()
                                    return s.run(tensors).use { r -> outputs.mapValues { (key,shape) ->
                                        val value=r.get(key).get() as OnnxTensor
                                        check((value.info as TensorInfo).shape.contentEquals(shape)) { "output shape mismatch: $key" }
                                        val b=value.floatBuffer; val a=FloatArray(b.remaining()); b.get(a); require(a.all { it.isFinite() }); a
                                    } }
                                } finally { tensors.values.forEach{ it.close() } }
                            }
                            val start=SystemClock.elapsedRealtimeNanos()
                            val enc=run(encoder,mapOf("tokens" to {longs(tokens,1,n.toLong())},"token_lengths" to {longs(longArrayOf(n.toLong()),1)},"language" to {longs(longArrayOf(7),1)},"speaker" to {longs(longArrayOf(if(voice=="female") 14L else 15L),1)},"style" to {longs(longArrayOf(0),1)}),mapOf("mu_x" to longArrayOf(1,100,n.toLong()),"logw" to longArrayOf(1,1,n.toLong()),"cond" to longArrayOf(1,112)))
                            val encMs=ms(start); for((key,value) in enc) compare(key,value)
                            val alignStart=SystemClock.elapsedRealtimeNanos()
                            val a=FrameAlignment.expand(enc.getValue("logw"),enc.getValue("mu_x"),100,if(voice=="female") .9596f else .9784f)
                            val alignMs=ms(alignStart)
                            stats.put("frames",a.frames).put("padded",a.paddedFrames).put("reference_frames",frames)
                            check(a.frames==frames && a.paddedFrames==padded) { "frame count drift; inspect encoder outputs before replay" }
                            compare("durations",a.durations); compare("mask",a.mask); compare("mu_y",a.features)
                            val f=padded.toLong(); var x=ref("z",100*padded); var flowMs=0.0
                            repeat(4) { step ->
                                val t=SystemClock.elapsedRealtimeNanos()
                                val velocity=run(decoder,mapOf("x" to {floats(x,1,100,f)},"mask" to {floats(a.mask,1,1,f)},"mu" to {floats(a.features,1,100,f)},"t" to {floats(floatArrayOf(step*.25f),1)},"cond" to {floats(enc.getValue("cond"),1,112)}),mapOf("v" to longArrayOf(1,100,f))).getValue("v")
                                x=FlowMath.step(x,velocity); flowMs+=ms(t)
                                compare("velocity$step",velocity); compare("state$step",x)
                            }
                            val melStart=SystemClock.elapsedRealtimeNanos(); val mel=FlowMath.mel(x,frames,padded); val melMs=ms(melStart); compare("mel",mel)
                            val vocStart=SystemClock.elapsedRealtimeNanos(); val spectra=run(vocoder,mapOf("mel" to {floats(mel,1,100,frames.toLong())}),mapOf("real" to longArrayOf(1,513,frames.toLong()),"imag" to longArrayOf(1,513,frames.toLong())))
                            val vocMs=ms(vocStart); compare("real",spectra.getValue("real")); compare("imag",spectra.getValue("imag"))
                            val pcmStart=SystemClock.elapsedRealtimeNanos(); val window=DoubleArray(1024){.5-.5*cos(2*PI*it/1024)}
                            val pcm=SpectralReconstruction.reconstruct(spectra.getValue("real"),spectra.getValue("imag"),frames,window,256,512,512)
                            val pcmMs=ms(pcmStart); compare("pcm",pcm)
                            val total=encMs+alignMs+flowMs+melMs+vocMs+pcmMs
                            stats.put("encoder_ms",encMs).put("alignment_ms",alignMs).put("flow_ms",flowMs).put("mel_ms",melMs).put("vocoder_ms",vocMs).put("pcm_ms",pcmMs).put("compute_ms",total).put("audio_seconds",pcm.size/24000.0).put("rtf",total/1000/(pcm.size/24000.0)).put("pss_after_kib",Debug.getPss())
                        }
                        // Independent new normalized input; no captured noise or reference tensors used.
                        val fresh = JSONObject(); report.put("fresh_synthesis",fresh)
                        val engine = AndroidTamilEngine(env,encoder,decoder,vocoder)
                        val rawText = "விலை ₹12,345.50. தள்ளுபடி 5.25%."
                        val freshText = TamilNumberFrontend.normalize(rawText)
                        for (voice in listOf("female","male")) {
                            val file=File(ctx.filesDir,"fresh-$voice.wav")
                            if(file.exists()) check(file.delete())
                            val start=SystemClock.elapsedRealtimeNanos()
                            val result=ResearchSynthesis.synthesize(freshText,voice,engine,2026L)
                            val elapsed=ms(start)
                            val bytes=ResearchSynthesis.wav(result.pcm)
                            file.writeBytes(bytes)
                            val sha=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){ "%02x".format(it.toInt() and 255) }
                            fresh.put(voice,JSONObject().put("file",file.name).put("sha256",sha).put("bytes",bytes.size).put("text",rawText).put("normalized",freshText).put("seed",result.seed).put("chunks",result.chunks).put("tokens",result.tokens).put("samples",result.pcm.size).put("seconds",result.pcm.size/24000.0).put("compute_ms",elapsed).put("rtf",elapsed/1000/(result.pcm.size/24000.0)).put("pss_after_kib",Debug.getPss()))
                        }
                        // All benchmark trials reuse the already-open sessions. No extra audio files retained.
                        val benchmark=JSONObject(); report.put("sustained_benchmark",benchmark)
                        val rows=JSONArray(); benchmark.put("trials",rows).put("rounds",SustainedBenchmark.ROUNDS).put("seed",SustainedBenchmark.SEED)
                        benchmark.put("pss_before_kib",Debug.getPss())
                        benchmark.put("cancel_after_encoder_checkpoints",SustainedBenchmark.cancelAfterEncoder(engine))
                        val started=SystemClock.elapsedRealtimeNanos()
                        SustainedBenchmark.run(engine,{SystemClock.elapsedRealtimeNanos()},{Debug.getPss().toLong()},{ t ->
                            rows.put(JSONObject().put("round",t.round).put("prompt",t.prompt).put("voice",t.voice)
                                .put("chunks",t.chunks).put("tokens",t.tokens).put("samples",t.samples)
                                .put("audio_seconds",t.samples/24000.0).put("compute_ms",t.computeMs).put("rtf",t.rtf)
                                .put("pss_before_kib",t.beforeKib).put("pss_after_kib",t.afterKib)
                                .put("peak",t.peak.toDouble()).put("clipped_samples",t.clippedSamples)
                                .put("sha256",t.hash).put("matches_first",t.matchesFirst))
                        })
                        benchmark.put("wall_ms",ms(started)).put("pss_after_kib",Debug.getPss()).put("completed_trials",rows.length())
                        check(rows.length()==18)
                    }
                }
            }
        }
        report.getJSONObject("sustained_benchmark").put("pss_after_sessions_closed_kib",Debug.getPss())
        // Read the persisted WAVs back after inference and session cleanup. A report
        // must not claim completion if local storage no longer matches the encoded bytes.
        val persisted=JSONObject(); report.put("persisted_wavs",persisted)
        var previewBufferChecks=0
        for (voice in listOf("female","male")) {
            val info=report.getJSONObject("fresh_synthesis").getJSONObject(voice)
            val f=File(ctx.filesDir,"fresh-$voice.wav")
            check(f.length()==info.getInt("bytes").toLong()) { "Persisted WAV length mismatch: $voice" }
            val bytes=f.readBytes()
            val sha=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){ "%02x".format(it.toInt() and 255) }
            persisted.put(voice,JSONObject().put("bytes",bytes.size).put("sha256",sha))
            check(sha==info.getString("sha256")) { "Persisted WAV hash mismatch: $voice" }
            // Exercise exactly the byte reader used by the in-memory playback source.
            val view=PreviewBytes(bytes); val block=ByteArray(4099)
            val digest=MessageDigest.getInstance("SHA-256"); var pos=0L
            while(pos<view.size) {
                val count=view.readAt(pos,block,3,4096); check(count>0)
                digest.update(block,3,count); pos+=count
            }
            check(view.readAt(pos,block,0,block.size)==-1)
            check(digest.digest().joinToString(""){ "%02x".format(it.toInt() and 255) }==sha)
            previewBufferChecks++
        }
        report.put("preview_buffer_checks",previewBufferChecks)
        // Metrics are diagnostic, not an automatic quality or numerical acceptance verdict.
        report.put("note","Kotlin tokens from bounded normalized raw reference text, checked against capture; captured initial noise; fresh execution of three graphs; fresh_synthesis uses raw Tamil with bounded grouped integer/decimal/currency/percent normalization and independent JVM Gaussian noise; not full upstream normalization; PSS snapshots not peak memory; timing excludes file comparison and model load")
    }
    private fun asciiJson(json:String):String = buildString {
        for(ch in json) if(ch.code>127) append("\\u").append(ch.code.toString(16).padStart(4,'0')) else append(ch)
    }
    private fun ms(start:Long)=(SystemClock.elapsedRealtimeNanos()-start)/1e6
}
