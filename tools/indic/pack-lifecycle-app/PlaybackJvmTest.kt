/* GPL-3.0-or-later. Fake PCM backend tests; no audio hardware. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.research.indic.ResearchSynthesis
import java.nio.ByteBuffer
import java.nio.ByteOrder

private class FakeOutput: PcmOutput {
    val data=mutableListOf<Short>()
    var played=0L;var starts=0;var closes=0;var stalled=false;var result:Int?=null
    override fun start(){starts++}
    override fun write(data:ShortArray,offset:Int,count:Int):Int {
        result?.let{return it};if(stalled)return 0
        val n=minOf(count,137);for(i in offset until offset+n)this.data.add(data[i]);return n
    }
    override fun head()=played
    override fun underruns()=2
    override fun close(){closes++}
}
private fun failure(block:()->Unit){check(runCatching(block).isFailure)}
fun main(){
    val pcm=FloatArray(5000){ ((it%201)-100)/100f }
    val raw=ResearchSynthesis.wav(pcm);val buf=ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);buf.position(44)
    val expected=List(pcm.size){buf.short}
    val out=FakeOutput();var clock=0L
    PlaybackDrain(out,{clock},{clock+=10;out.played=minOf(out.data.size.toLong(),out.played+240)}).use{p->
        check(p.write(pcm));check(p.written==5000L && out.data==expected && out.starts==1)
        check(p.drain() && p.played()==5000L && p.underruns()==2);p.close()
    };check(out.closes==1);println("PASS exact PCM16 partial writes and drain; close once")
    val cut=FakeOutput();PlaybackDrain(cut).use{p->check(!p.write(pcm,2400));check(p.written==2400L && cut.data==expected.take(2400))};check(cut.closes==1);println("PASS bounded early stop")
    val cancelled=FakeOutput();PlaybackDrain(cancelled,cancelled={true}).use{p->check(!p.write(pcm) && p.written==0L)};check(cancelled.closes==1);println("PASS pre-cancelled output")
    val stall=FakeOutput().also{it.stalled=true};clock=0;failure{PlaybackDrain(stall,{clock},{clock+=100}).use{it.write(pcm)}};check(stall.closes==1 && clock==5000L);println("PASS write stall timeout")
    val drain=FakeOutput();clock=0;failure{PlaybackDrain(drain,{clock},{clock+=100}).use{it.write(pcm);it.drain()}};check(drain.closes==1 && clock>=5208);println("PASS drain timeout")
    for(n in listOf(-6,3000)){val bad=FakeOutput().also{it.result=n};failure{PlaybackDrain(bad).use{it.write(pcm)}};check(bad.closes==1)};println("PASS write errors and impossible counts")
    val head=FakeOutput();failure{PlaybackDrain(head).use{p->p.write(pcm);head.played=5001;p.played()}};check(head.closes==1);println("PASS invalid playback head")
    val badPcm=FakeOutput();failure{PlaybackDrain(badPcm).use{it.write(floatArrayOf(Float.NaN))}};check(badPcm.closes==1 && badPcm.data.isEmpty());println("PASS invalid PCM")
    val middle=FakeOutput().also{it.stalled=true};clock=0;PlaybackDrain(middle,{clock},{clock+=100},{clock>=300}).use{p->check(!p.write(pcm) && p.written==0L)};check(middle.closes==1);println("PASS cancellation during backpressure")
}
