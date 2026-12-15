/* GPL-3.0-or-later. Simulated bounded output, no hardware. */
package com.riniso.qvoice.integrationcheck
private class LongFake:PcmOutput {
    var written=0L;var played=0L;var started=false;var closed=0;var peak=0L
    override fun start(){check(written==12000L);started=true}
    override fun write(data:ShortArray,offset:Int,count:Int):Int {val n=minOf(count,(24000-written+played).toInt(),311);written+=n;peak=maxOf(peak,written-played);return n}
    override fun head()=played
    override fun underruns()=0
    override fun close(){closed++}
    fun tick(){if(started)played=minOf(written,played+240)}
}
fun main(){
    val out=LongFake();var ms=0L;val pcm=FloatArray(149280){0.1f}
    PlaybackDrain(out,{ms},{ms+=10;out.tick()},prefillSamples=12000).use {s->
        repeat(6){check(s.write(pcm))};check(s.startMs==0L && s.drain() && s.played()==895680L && out.peak<=24000)
    };check(out.closed==1);println("PASS long simulated playback bounded output and complete drain")
    val stop=LongFake();ms=0
    PlaybackDrain(stop,{ms},{ms+=10;stop.tick()},prefillSamples=12000).use {s->
        check(s.write(pcm));check(!s.write(pcm,155280) && s.written==155280L && s.played()>0);s.close()
    };check(stop.closed==1);println("PASS mid-document stop releases output exactly once")
}
