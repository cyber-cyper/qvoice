/* GPL-3.0-or-later. Caller-thread PCM16 output with bounded nonblocking writes. */
package com.riniso.qvoice.integrationcheck

internal interface PcmOutput : AutoCloseable {
    fun start()
    fun write(data:ShortArray, offset:Int, count:Int):Int
    fun head():Long
    fun underruns():Int
    override fun close()
}
internal class PlaybackDrain(private val output:PcmOutput,
    private val now:()->Long={System.nanoTime()/1_000_000},
    private val wait:()->Unit={Thread.sleep(10)},
    private val cancelled:()->Boolean={false},
    private val prefillSamples:Int=1):AutoCloseable {
    init { require(prefillSamples in 1..24000) }
    companion object {
        const val RATE=24000
        const val BLOCK=2048
        fun pcm16(sample:Float):Short {
            require(sample.isFinite() && sample in -1f..1f)
            return Math.rint(sample.toDouble()*32767).toInt().toShort()
        }
    }
    private val scratch=ShortArray(BLOCK)
    var written=0L;private set
    private var lastHead=0L
    private var started=false
    var startWritten=0L;private set
    var startMs=-1L;private set
    private fun startIfReady(force:Boolean=false) {
        if(!started && written>0 && (force || written>=prefillSamples)) {
            output.start();started=true;startWritten=written;startMs=now()
        }
    }
    private var closed=false
    private fun head():Long {
        val h=output.head()
        check(h in lastHead..written){"Invalid playback head $h / $written"}
        lastHead=h;return h
    }
    private fun stopRequested()=cancelled() || Thread.currentThread().isInterrupted
    fun write(pcm:FloatArray, limit:Long=Long.MAX_VALUE):Boolean {
        check(!closed);require(pcm.size in 1..723600 && limit>=written)
        var offset=0
        while(offset<pcm.size && written<limit) {
            if(stopRequested())return false
            val count=minOf(BLOCK,pcm.size-offset,(limit-written).coerceAtMost(BLOCK.toLong()).toInt())
            for(i in 0 until count)scratch[i]=pcm16(pcm[offset+i])
            var pos=0;var progress=now()
            while(pos<count) {
                if(stopRequested())return false
                val requested=if(started || prefillSamples==1) count-pos else minOf(count-pos,(prefillSamples-written).toInt())
                val n=output.write(scratch,pos,requested)
                check(n in 0..requested){"Audio output write failed: $n"}
                if(n>0){pos+=n;written+=n;progress=now();if(!stopRequested())startIfReady()}
                else {check(now()-progress<5000){"Audio write stalled"};wait()}
            }
            offset+=count
        }
        return offset==pcm.size && written<limit && !stopRequested()
    }
    fun drain():Boolean {
        check(!closed && written>0)
        if(stopRequested())return false
        startIfReady(force=true)
        val remaining=written-head()
        val deadline=now()+remaining*1000/RATE+5000
        while(true){
            if(stopRequested())return false
            if(head()==written)return true
            check(now()<deadline){"Audio playback drain timed out"};wait()
        }
    }
    fun played():Long {check(!closed);return head()}
    fun underruns():Int {check(!closed);return output.underruns().also{check(it>=0)}}
    override fun close(){if(!closed){closed=true;output.close()}}
}
