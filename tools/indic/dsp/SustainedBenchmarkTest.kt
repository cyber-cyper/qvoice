package com.riniso.qvoice.research.indic
object SustainedBenchmarkTest {
    private class Fake:ResearchSynthesis.Neural {
        var enc=0; var flow=0; var spec=0
        override fun encode(tokens:LongArray,speaker:Long):ResearchSynthesis.Encoder { enc++; return ResearchSynthesis.Encoder(FloatArray(100*tokens.size),FloatArray(tokens.size){0f},FloatArray(112)) }
        override fun velocity(x:FloatArray,alignment:FrameAlignment.Result,cond:FloatArray,t:Float):FloatArray { flow++; return FloatArray(x.size) }
        override fun spectrum(mel:FloatArray,frames:Int):ResearchSynthesis.Spectrum { spec++; return ResearchSynthesis.Spectrum(FloatArray(513*frames){if(it<frames) 128f else 0f},FloatArray(513*frames)) }
    }
    @JvmStatic fun main(args:Array<String>) {
        var count=0
        fun test(name:String, body:()->Unit) { body(); count++; println("PASS $name") }
        val fake=Fake(); val rows=mutableListOf<SustainedBenchmark.Trial>(); var clock=0L
        test("cancellation after encoder before flow") { check(SustainedBenchmark.cancelAfterEncoder(fake)==2 && fake.enc==1 && fake.flow==0 && fake.spec==0) }
        SustainedBenchmark.run(fake,{clock+=100_000_000;clock},{123L},rows::add)
        test("18 bounded trials and recovery") { check(rows.size==18 && rows.all{it.samples in 1..720000} && fake.spec>0) }
        test("complete balanced workload") { check(rows.groupBy{it.prompt to it.voice}.values.all{it.size==3} && rows.map{it.prompt}.toSet().size==3) }
        test("alternate speaker order") { check(rows.filter{it.round==1}.first().voice=="female" && rows.filter{it.round==2}.first().voice=="male") }
        test("timing and RTF") { check(rows.all{it.computeMs==100.0 && kotlin.math.abs(it.rtf-.1/(it.samples/24000.0))<1e-10}) }
        test("repeat checksum and valid audio") { check(rows.all{it.matchesFirst && it.hash.length==64 && it.peak>0 && it.clippedSamples==0}) }
        test("memory samples") { check(rows.all{it.beforeKib==123L && it.afterKib==123L}) }
        test("stop before any next trial") { val f=Fake(); check(runCatching{SustainedBenchmark.run(f,{0L},{0L},{error("unexpected output")}){throw java.util.concurrent.CancellationException()}}.exceptionOrNull() is java.util.concurrent.CancellationException); check(f.enc==0) }
        test("invalid timing rejected") { var n=0; check(runCatching{SustainedBenchmark.run(Fake(),{if(n++==0) 100L else 0L},{0L},{error("unexpected output")})}.isFailure) }
        println("$count sustained benchmark tests passed")
    }
}
