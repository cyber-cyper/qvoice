package com.riniso.qvoice.research.indic
import java.io.File
import kotlin.math.*
fun main(args: Array<String>) {
    var passed = 0
    fun test(name: String, block: () -> Unit) { block(); passed++; println("PASS $name") }
    fun rejects(block: () -> Unit) { try { block() } catch (_: IllegalArgumentException) { return }; error("expected rejection") }
    fun run(r: FloatArray = floatArrayOf(8f,0f,0f,0f,0f), i: FloatArray = FloatArray(5),
            w: DoubleArray = DoubleArray(8){1.0}, frames: Int = 1, hop: Int = 4,
            left: Int = 0, right: Int = 0) = SpectralReconstruction.reconstruct(r,i,frames,w,hop,left,right)
    test("DC scale") { check(run().all { abs(it-1f)<1e-6 }) }
    test("Nyquist alternating") { check(run(r=floatArrayOf(0f,0f,0f,0f,8f)).withIndex().all { abs(it.value-(if(it.index%2==0) 1f else -1f))<1e-6 }) }
    test("imaginary sign") { val a=run(r=FloatArray(5),i=floatArrayOf(0f,-4f,0f,0f,0f)); check(a.withIndex().all { abs(it.value-sin(2*PI*it.index/8))<1e-6 }) }
    test("trim") { check(run(left=2,right=3).size==3) }
    test("invalid length") { rejects { run(r=FloatArray(4)) } }
    test("nonfinite input") { rejects { run(i=floatArrayOf(0f,Float.NaN,0f,0f,0f)) } }
    test("invalid window") { rejects { run(w=DoubleArray(7){1.0}) } }
    test("uncovered output") { rejects { run(w=DoubleArray(8)) } }
    test("invalid trim") { rejects { run(left=Int.MAX_VALUE,right=Int.MAX_VALUE) } }
    test("invalid hop") { rejects { run(hop=9) } }
    test("oversized frame count") { rejects { run(frames=Int.MAX_VALUE) } }
    for (name in listOf("tiny","wide","overlap")) test("NumPy parity $name") {
        val lines=File(args[0],"$name.txt").readLines(); val p=lines[0].split(' ').map{it.toInt()}
        val w=lines[1].split(' ').map{it.toDouble()}.toDoubleArray()
        fun floats(line:Int)=lines[line].split(' ').map{it.toFloat()}.toFloatArray()
        val a=SpectralReconstruction.reconstruct(floats(2),floats(3),p[2],w,p[1],p[3],p[4])
        val b=floats(4); check(a.size==b.size)
        val max=a.indices.maxOf{abs(a[it]-b[it])}; println("  samples=${a.size} max_error=$max"); check(max<2e-6)
    }
    println("$passed tests passed")
}
