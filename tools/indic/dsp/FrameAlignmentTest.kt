package com.riniso.qvoice.research.indic
import java.io.File
import kotlin.math.abs
fun main(args: Array<String>) {
    var tests = 0
    fun test(name: String, f: () -> Unit) { f(); tests++; println("PASS $name") }
    fun reject(f: () -> Unit) { try { f() } catch (_: IllegalArgumentException) { return }; error("expected rejection") }
    fun run(logs: FloatArray, scale: Float = 1f, cap: Int = 5626) = FrameAlignment.expand(logs, FloatArray(logs.size){it.toFloat()+1}, 1, scale, cap)
    test("fractional boundaries and right padding") {
        val r = run(floatArrayOf(0f,0f,0f), 1.25f)
        check(r.frames == 3 && r.paddedFrames == 4)
        check(r.tokenForFrame.contentEquals(intArrayOf(0,0,1,-1)))
        check(r.features.contentEquals(floatArrayOf(1f,1f,2f,0f)))
    }
    test("minimum frame and padded mask") { val r=run(floatArrayOf(0f),0.5f); check(r.frames==1 && r.mask.contentEquals(floatArrayOf(1f,0f))) }
    test("underflow durations") { val r=run(floatArrayOf(-1000f)); check(r.mask.all{it==0f}) }
    test("nonfinite durations") { reject{run(floatArrayOf(Float.NaN))} }
    test("exp overflow") { reject{run(floatArrayOf(1000f))} }
    test("frame cap") { reject{run(floatArrayOf(4f),cap=10)} }
    test("padding cap") { reject{run(FloatArray(3),cap=3)} }
    test("invalid scale") { reject{run(floatArrayOf(0f),0f)} }
    test("shape mismatch") { reject{FrameAlignment.expand(floatArrayOf(0f),FloatArray(2),1,1f)} }
    test("nonfinite features") { reject{FrameAlignment.expand(floatArrayOf(0f),floatArrayOf(Float.NaN),1,1f)} }
    test("empty tokens") { reject{run(FloatArray(0))} }
    test("token cap") { reject{run(FloatArray(2049))} }
    var cases=0; var compared=0
    File(args[0]).readLines().chunked(6).forEach { block ->
        val p=block[0].split(' '); val channels=p[1].toInt()
        fun values(i:Int)=block[i].split(' ').map{it.toFloat()}.toFloatArray()
        val r=FrameAlignment.expand(values(1),values(2),channels,p[2].toFloat())
        check(r.frames==p[3].toInt() && r.paddedFrames==p[4].toInt())
        check(r.durations.contentEquals(values(3)))
        check(r.mask.contentEquals(values(4)))
        val expected=values(5); check(r.features.size==expected.size)
        check(r.features.indices.all{abs(r.features[it]-expected[it])<1e-7})
        compared+=expected.size; cases++
    }
    test("reviewed Python parity ($cases cases, $compared expanded values)") { check(cases==120) }
    println("$tests tests passed")
}
