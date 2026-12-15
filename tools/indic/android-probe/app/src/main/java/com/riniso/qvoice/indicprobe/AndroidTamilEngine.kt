/* GPL-3.0-or-later. Private research engine, no production integration. */
package com.riniso.qvoice.indicprobe

import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import com.riniso.qvoice.research.indic.*
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock

class AndroidTamilEngine(private val env: OrtEnvironment, private val encoder: OrtSession,
                         private val decoder: OrtSession, private val vocoder: OrtSession): ResearchSynthesis.Neural {
    private fun longs(a:LongArray,vararg shape:Long)=OnnxTensor.createTensor(env,LongBuffer.wrap(a),shape)
    private fun floats(a:FloatArray,vararg shape:Long)=OnnxTensor.createTensor(env,FloatBuffer.wrap(a),shape)
    private fun run(s:OrtSession,inputs:Map<String,()->OnnxTensor>,outputs:Map<String,LongArray>):Map<String,FloatArray> {
        val tensors=linkedMapOf<String,OnnxTensor>()
        try {
            check(s.inputNames==inputs.keys && s.outputNames==outputs.keys) { "Graph contract mismatch" }
            for ((key,make) in inputs) tensors[key]=make()
            return s.run(tensors).use { r -> outputs.mapValues { (key,shape) ->
                val value=r.get(key).get() as OnnxTensor
                check((value.info as TensorInfo).shape.contentEquals(shape)) { "Output shape mismatch: $key" }
                val b=value.floatBuffer; check(b.remaining().toLong()==shape.fold(1L){a,v->a*v})
                FloatArray(b.remaining()).also { b.get(it); require(it.all(Float::isFinite)) }
            } }
        } finally { tensors.values.forEach { it.close() } }
    }
    override fun encode(tokens:LongArray,speaker:Long):ResearchSynthesis.Encoder {
        val n=tokens.size.toLong(); require(n in 1..501 && speaker in 14..15)
        val enc=run(encoder,mapOf("tokens" to {longs(tokens,1,n)},"token_lengths" to {longs(longArrayOf(n),1)},"language" to {longs(longArrayOf(7),1)},"speaker" to {longs(longArrayOf(speaker),1)},"style" to {longs(longArrayOf(0),1)}),mapOf("mu_x" to longArrayOf(1,100,n),"logw" to longArrayOf(1,1,n),"cond" to longArrayOf(1,112)))
        return ResearchSynthesis.Encoder(enc.getValue("mu_x"),enc.getValue("logw"),enc.getValue("cond"))
    }
    override fun velocity(x:FloatArray,alignment:FrameAlignment.Result,cond:FloatArray,t:Float):FloatArray {
        val f=alignment.paddedFrames.toLong()
        return run(decoder,mapOf("x" to {floats(x,1,100,f)},"mask" to {floats(alignment.mask,1,1,f)},"mu" to {floats(alignment.features,1,100,f)},"t" to {floats(floatArrayOf(t),1)},"cond" to {floats(cond,1,112)}),mapOf("v" to longArrayOf(1,100,f))).getValue("v")
    }
    override fun spectrum(mel:FloatArray,frames:Int):ResearchSynthesis.Spectrum {
        val f=frames.toLong()
        val a=run(vocoder,mapOf("mel" to {floats(mel,1,100,f)}),mapOf("real" to longArrayOf(1,513,f),"imag" to longArrayOf(1,513,f)))
        return ResearchSynthesis.Spectrum(a.getValue("real"),a.getValue("imag"))
    }
    companion object {
        private val pinned=mapOf("text_encoder.onnx" to "913df02b6f584c6725ee74c955d7c55544ae5aab62bf66e3f8eb422612f41b67", "flow_decoder.onnx" to "0cd773b1069dae3a79b9925026a9529a2bb2c4277f219ff76d469a7fcab1eabe", "vocoder.onnx" to "44d36238a761750447038895ab194e2378f6f4ba2c2d089a4766fa52810ef353")
        private val engineLock = ReentrantLock(true)
        fun <T> withEngine(ctx:Context, checkpoint:()->Unit, block:(AndroidTamilEngine)->T):T {
            checkpoint()
            while (!engineLock.tryLock(50, TimeUnit.MILLISECONDS)) checkpoint()
            try {
                checkpoint()
                val root=File(ctx.cacheDir,"pinned-research")
                for ((name,hash) in pinned) {
                    VerifiedAssetCache.ensure(root,name,hash,checkpoint) { ctx.assets.open(name) }
                }
            val env=OrtEnvironment.getEnvironment()
            OrtSession.SessionOptions().use { opts ->
                opts.setIntraOpNumThreads(2); opts.setInterOpNumThreads(1); checkpoint()
                env.createSession(File(root,"text_encoder.onnx").path,opts).use { enc ->
                    checkpoint(); env.createSession(File(root,"flow_decoder.onnx").path,opts).use { dec ->
                        checkpoint(); env.createSession(File(root,"vocoder.onnx").path,opts).use { voc ->
                            checkpoint(); return block(AndroidTamilEngine(env,enc,dec,voc))
                        }
                    }
                }
            }
            } finally { engineLock.unlock() }
        }
    }
}
