package com.riniso.qvoice.research.indic

fun main() {
    var count=0
    fun test(block:()->Unit) { block(); count++ }
    fun bad(block:()->Unit) { var rejected=false; try {block()} catch(e:IllegalArgumentException){rejected=true}; check(rejected) }
    test { check(FlowMath.step(floatArrayOf(0f,2f),floatArrayOf(4f,-4f)).contentEquals(floatArrayOf(1f,1f))) }
    test { var x=floatArrayOf(0f); repeat(4){x=FlowMath.step(x,floatArrayOf(2f))}; check(x[0]==2f) }
    test { bad { FlowMath.step(floatArrayOf(),floatArrayOf()) } }
    test { bad { FlowMath.step(floatArrayOf(1f),floatArrayOf()) } }
    test { bad { FlowMath.step(floatArrayOf(Float.NaN),floatArrayOf(0f)) } }
    test { bad { FlowMath.step(floatArrayOf(Float.MAX_VALUE),floatArrayOf(Float.MAX_VALUE),1f) } }
    test { bad { FlowMath.step(floatArrayOf(1f),floatArrayOf(1f),0f) } }
    test { val x=FloatArray(400){ (it%4).toFloat() }; val m=FlowMath.mel(x,3,4); check(m.size==300); for(i in m.indices) check(m[i]==(i%3)*2.3162229296031733f-2.4862446149917647f) }
    test { bad { FlowMath.mel(FloatArray(300),3,3) } }
    test { bad { FlowMath.mel(FloatArray(400){Float.NaN},3,4) } }
    println("FlowMath: $count/10 tests passed")
}
