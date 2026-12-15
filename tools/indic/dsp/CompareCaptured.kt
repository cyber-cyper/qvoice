/* GPL-3.0-or-later. Research-only comparison of trusted local captures. */
package com.riniso.qvoice.research.indic
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

fun main(args: Array<String>) {
    require(args.size==5) { "directory voice tokens frames padded" }
    val root=File(args[0]); val voice=args[1]; require(voice in setOf("female","male"))
    val tokens=args[2].toInt(); val frames=args[3].toInt(); val padded=args[4].toInt()
    require(tokens in 1..2048 && frames in 2..padded && padded in 2..5626 && padded%2==0)
    fun load(name:String,count:Int):FloatArray {
        require(count in 1..4300000)
        val f=File(root,"$voice-$name.f32"); require(f.length()==count*4L)
        val b=ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(count){ b.float.also { require(it.isFinite()) } }
    }
    fun compare(name:String, actual:FloatArray, expected:FloatArray,tolerance:Float=1e-5f) {
        require(actual.size==expected.size)
        var max=0f
        for(i in actual.indices){ require(actual[i].isFinite()); max=max(max,abs(actual[i]-expected[i])); check(abs(actual[i]-expected[i])<=tolerance+1e-6f*abs(expected[i])){"$name differs at $i"} }
        println("$voice $name: ${actual.size} values, max absolute error=$max")
    }
    val aligned=FrameAlignment.expand(load("logw",tokens),load("mu_x",100*tokens),100,if(voice=="female") .9596f else .9784f)
    check(aligned.frames==frames && aligned.paddedFrames==padded)
    compare("durations",aligned.durations,load("durations",tokens))
    compare("mask",aligned.mask,load("mask",padded),0f)
    compare("mu_y",aligned.features,load("mu_y",100*padded))
    var x=load("z",100*padded)
    repeat(4){ i -> x=FlowMath.step(x,load("velocity$i",100*padded)); compare("state$i",x,load("state$i",100*padded)) }
    compare("mel",FlowMath.mel(x,frames,padded),load("mel",100*frames))
    val window=DoubleArray(1024){ .5-.5*cos(2*PI*it/1024) }
    val pcm=SpectralReconstruction.reconstruct(load("real",513*frames),load("imag",513*frames),frames,window,256,512,512)
    compare("pcm",pcm,load("pcm",(frames-1)*256))
    println("$voice: mathematical parity passed (recorded velocities and spectra; no neural graph executed by Kotlin)")
}
