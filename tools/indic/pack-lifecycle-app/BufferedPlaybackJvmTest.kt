/* GPL-3.0-or-later. Deterministic prefill tests; no audio hardware. */
package com.riniso.qvoice.integrationcheck

private class BufferFake(val capacity:Int=24000):PcmOutput {
    val data=mutableListOf<Short>();var played=0L;var startAt=-1;var closes=0
    var failStart=false
    override fun start(){check(startAt==-1);if(failStart)error("start failed");startAt=data.size}
    override fun write(data:ShortArray,offset:Int,count:Int):Int {
        val n=minOf(count,137,(capacity-(this.data.size-played)).toInt());check(n>=0)
        for(i in offset until offset+n)this.data.add(data[i]);return n
    }
    override fun head()=played
    override fun underruns()=0
    override fun close(){closes++}
    fun tick(){if(startAt>=0)played=minOf(data.size.toLong(),played+240)}
}
fun main(){
    val pcm=FloatArray(35000){((it%201)-100)/100f};val expected=pcm.map{PlaybackDrain.pcm16(it)}
    val out=BufferFake();var time=0L
    PlaybackDrain(out,{time},{time+=10;out.tick()},prefillSamples=12000).use {p->
        check(p.write(pcm));check(out.startAt==12000 && p.startWritten==12000L && out.data==expected)
        check(p.drain() && p.played()==35000L)
    };check(out.closes==1);println("PASS exact prefill under partial writes and bounded output backpressure")
    val split=BufferFake();time=0
    PlaybackDrain(split,{time},{time+=10;split.tick()},prefillSamples=12000).use {p->
        check(p.write(pcm.copyOfRange(0,5000)) && split.startAt==-1)
        check(p.write(pcm.copyOfRange(5000,15000)) && split.startAt==12000)
        check(split.data==expected.take(15000) && p.drain())
    };println("PASS prefill across multiple frames without reorder")
    val short=BufferFake();time=0
    PlaybackDrain(short,{time},{time+=10;short.tick()},prefillSamples=12000).use {p->
        check(p.write(pcm.copyOf(5000)) && short.startAt==-1)
        check(p.drain() && short.startAt==5000 && p.startWritten==5000L)
    };println("PASS short-stream drain starts only available samples in fake output")
    val cut=BufferFake();PlaybackDrain(cut,prefillSamples=12000).use {p->
        check(!p.write(pcm,2400) && cut.startAt==-1 && p.written==2400L)
    };check(cut.closes==1);println("PASS stop before prefill does not start playback")
    val cancel=BufferFake();PlaybackDrain(cancel,cancelled={cancel.data.size>=5000},prefillSamples=12000).use {p->
        check(!p.write(pcm) && cancel.startAt==-1 && !p.drain())
    };println("PASS cancellation during prefill prevents start")
    val stalled=BufferFake(1000);time=0
    check(runCatching{PlaybackDrain(stalled,{time},{time+=100},prefillSamples=12000).use{it.write(pcm)}}.isFailure)
    check(time==5000L && stalled.startAt==-1 && stalled.closes==1);println("PASS insufficient prefill capacity fails within deadline")
    val legacy=BufferFake();PlaybackDrain(legacy).use {p->check(!p.write(pcm,2400) && legacy.startAt==137)}
    println("PASS legacy stop path preserves first accepted write behavior")
    val fail=BufferFake().also{it.failStart=true}
    check(runCatching{PlaybackDrain(fail,prefillSamples=12000).use{it.write(pcm)}}.isFailure && fail.closes==1)
    println("PASS start failure releases output")
}
