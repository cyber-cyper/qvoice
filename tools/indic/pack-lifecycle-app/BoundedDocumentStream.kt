/* GPL-3.0-or-later. Private read-ahead; no Android audio output. */
package com.riniso.qvoice.integrationcheck

/** One run, one producer, one caller-thread sink. One queued frame plus producer
 * and consumer in-flight frames. Sink must not reenter the inference coordinator.
 * Cancellation interrupts cooperative inference; joins before returning. It cannot
 * preempt a native call or a blocking user sink. */
internal class BoundedDocumentStream {
    data class Result(val frames:Int,val samples:Long,val peakQueued:Int,val cancelled:Boolean,
                      val document:TransitionDocumentReader.Result?)
    private val lock=java.lang.Object()
    private var used=false
    private var stopped=false
    private var done=false
    private var pending:TransitionDocumentReader.Frame?=null
    private var worker:Thread?=null
    private var failure:Throwable?=null
    private var document:TransitionDocumentReader.Result?=null
    private var peak=0

    fun cancel()=synchronized(lock) {
        stopped=true;pending=null;worker?.interrupt();lock.notifyAll()
    }

    private fun offer(frame:TransitionDocumentReader.Frame):Boolean=synchronized(lock) {
        require(frame.pcm.size in 1..723600)
        while(pending!=null && !stopped) lock.wait()
        if(stopped) return@synchronized false
        pending=frame;peak=1;lock.notifyAll();true
    }

    private fun take():TransitionDocumentReader.Frame?=synchronized(lock) {
        while(pending==null && !done && !stopped) lock.wait()
        if(stopped || failure!=null) return@synchronized null
        val frame=pending;pending=null;lock.notifyAll();frame
    }

    fun run(produce:((TransitionDocumentReader.Frame)->Boolean)->TransitionDocumentReader.Result,
            consume:(TransitionDocumentReader.Frame)->Boolean):Result {
        val producer=synchronized(lock) {
            check(!used);used=true
            if(stopped) return Result(0,0,0,true,null)
            Thread({
                try {
                    val result=produce(::offer)
                    synchronized(lock){document=result}
                } catch(t:Throwable) {
                    synchronized(lock){if(!(stopped && t is InterruptedException)) failure=t}
                } finally {
                    synchronized(lock){done=true;lock.notifyAll()}
                }
            },"qvoice-private-document").also {worker=it;it.start()}
        }
        var frames=0;var samples=0L;var drained=false
        try {
            while(true) {
                val frame=take()
                if(frame==null){drained=true;break}
                check(frame.index==frames)
                frames++;samples+=frame.pcm.size
                if(!consume(frame))break
            }
        } catch(e:InterruptedException) {
            Thread.currentThread().interrupt();throw e
        } finally {
            if(!drained)cancel()
            var interrupted=false
            while(true)try{producer.join();break}catch(_:InterruptedException){interrupted=true;cancel()}
            synchronized(lock){worker=null;pending=null}
            if(interrupted)Thread.currentThread().interrupt()
        }
        return synchronized(lock){
            failure?.let{throw it}
            if(!stopped){check(document?.document?.completed==true && document?.document?.delivered==frames && document?.renderedSamples==samples)}
            Result(frames,samples,peak,stopped,document)
        }
    }
}
