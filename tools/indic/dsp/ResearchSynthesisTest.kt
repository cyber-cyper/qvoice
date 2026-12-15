package com.riniso.qvoice.research.indic
import java.nio.ByteBuffer
import java.nio.ByteOrder

object ResearchSynthesisTest {
    private class Fake(private val bad: Boolean=false,private val silent:Boolean=false,private val huge:Boolean=false):ResearchSynthesis.Neural {
        val speakers=mutableListOf<Long>(); val times=mutableListOf<Float>(); val first=mutableListOf<Float>()
        override fun encode(tokens:LongArray,speaker:Long):ResearchSynthesis.Encoder {
            speakers.add(speaker)
            return ResearchSynthesis.Encoder(FloatArray(100*tokens.size),FloatArray(tokens.size){if(huge) 9f else 1f},FloatArray(112))
        }
        override fun velocity(x:FloatArray,alignment:FrameAlignment.Result,cond:FloatArray,t:Float):FloatArray {
            times.add(t); if(t==0f) first.add(x[0]); return FloatArray(x.size){if(bad) Float.NaN else 0f}
        }
        override fun spectrum(mel:FloatArray,frames:Int):ResearchSynthesis.Spectrum {
            return ResearchSynthesis.Spectrum(FloatArray(513*frames){if(it<frames && !silent) 1024f else 0f},FloatArray(513*frames))
        }
    }
    @JvmStatic fun main(args:Array<String>) {
        var count=0
        fun test(name:String, body:()->Unit) { body(); count++; println("PASS $name") }
        fun rejects(body:()->Unit) { check(runCatching(body).isFailure) }
        val text="வணக்கம்! தமிழ் ஒரு மொழி."
        val fake=Fake(); val r=ResearchSynthesis.synthesize(text,"female",fake,2026)
        test("two chunks and correct speaker") { check(r.chunks==2 && fake.speakers==listOf(14L,14L) && r.tokens==TamilTokenFrontend.encodeNormalized(text).sumOf{it.tokens.size}) }
        test("four calls per chunk") { check(fake.times==listOf(0f,.25f,.5f,.75f,0f,.25f,.5f,.75f)) }
        test("fresh deterministic noise") { val f=Fake(); ResearchSynthesis.synthesize(text,"female",f,2026); check(fake.first==f.first && fake.first[0]!=fake.first[1]); val g=Fake(); ResearchSynthesis.synthesize(text,"male",g,2027); check(g.first!=fake.first && g.speakers==listOf(15L,15L)) }
        test("exact intersentence pause and clipping") { val a=ResearchSynthesis.synthesize("வணக்கம்!","female",Fake(),2026); val b=ResearchSynthesis.synthesize("தமிழ் ஒரு மொழி.","female",Fake(),2026); check(r.pcm.size==a.pcm.size+b.pcm.size+3600); check(r.pcm.sliceArray(a.pcm.size until a.pcm.size+3600).all{it==0f}); check(r.pcm.all{it in -1f..1f}) }
        test("wav header and signed samples") { val b=ResearchSynthesis.wav(floatArrayOf(-2f,-.5f,0f,.5f,2f)); val v=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN); check(b.size==54 && String(b.sliceArray(0..3))=="RIFF" && v.getInt(4)==46 && v.getInt(24)==24000 && v.getShort(22).toInt()==1 && v.getShort(34).toInt()==16 && v.getInt(40)==10); check((0..4).map{v.getShort(44+it*2).toInt()}==listOf(-32767,-16384,0,16384,32767)) }
        test("unsupported input no graph calls") { val f=Fake(); rejects{ResearchSynthesis.synthesize("10 தமிழ்","male",f)}; check(f.speakers.isEmpty()) }
        test("unknown speaker rejected") { rejects{ResearchSynthesis.synthesize(text,"other",Fake())} }
        test("nonfinite velocity rejected") { rejects{ResearchSynthesis.synthesize(text,"male",Fake(bad=true))} }
        test("silent output rejected") { rejects{ResearchSynthesis.synthesize(text,"male",Fake(silent=true))} }
        test("frame allocation bound") { rejects{ResearchSynthesis.synthesize(text,"male",Fake(huge=true))} }
        test("cooperative cancellation") { val f=Fake(); var calls=0; rejects{ResearchSynthesis.synthesize(text,"male",f){if(++calls==4) throw java.util.concurrent.CancellationException()}}; check(f.times.size==1) }
        test("nonfinite and oversized WAV rejected") { rejects{ResearchSynthesis.wav(floatArrayOf(Float.NaN))}; rejects{ResearchSynthesis.wav(FloatArray(720001))} }
        test("input length bound") { rejects{ResearchSynthesis.synthesize("தமிழ் ".repeat(80).trim(),"male",Fake())} }
        test("speed one preserves exact baseline") {
            val normal=ResearchSynthesis.synthesize(text,"female",Fake(),2026)
            val explicit=ResearchSynthesis.synthesizeAtSpeed(text,"female",Fake(),2026,1f)
            check(normal.pcm.contentEquals(explicit.pcm))
        }
        test("neural duration changes in both voices, fixed pause") {
            for (voice in listOf("female","male")) {
                val sizes=listOf(.75f,1f,1.5f).map { speed ->
                    val speedFake=Fake(); val audio=ResearchSynthesis.synthesizeAtSpeed(text,voice,speedFake,2026,speed)
                    check(audio.chunks==2 && speedFake.times.size==8)
                    val left=ResearchSynthesis.synthesizeAtSpeed("வணக்கம்!",voice,Fake(),2026,speed).pcm.size
                    val right=ResearchSynthesis.synthesizeAtSpeed("தமிழ் ஒரு மொழி.",voice,Fake(),2026,speed).pcm.size
                    check(audio.pcm.size==left+right+ResearchSynthesis.PAUSE)
                    check(audio.pcm.sliceArray(left until left+ResearchSynthesis.PAUSE).all { it==0f })
                    audio.pcm.size
                }
                check(sizes[0]>sizes[1] && sizes[1]>sizes[2])
            }
        }
        test("invalid speed rejected before graph call") {
            for (speed in listOf(0f,.74f,1.51f,Float.NaN,Float.POSITIVE_INFINITY)) {
                val f=Fake(); rejects { ResearchSynthesis.synthesizeAtSpeed(text,"female",f,2026,speed) }; check(f.speakers.isEmpty())
            }
        }
        println("$count research synthesis tests passed")
    }
}
