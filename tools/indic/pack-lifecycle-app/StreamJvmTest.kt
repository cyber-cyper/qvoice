/* GPL-3.0-or-later. Executable bounded-stream tests using deterministic fake frames. */
package com.riniso.qvoice.integrationcheck
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicBoolean
private fun frame(i:Int)=TransitionDocumentReader.Frame(i,3,0,floatArrayOf(i/10f,.1f,-.2f))
private fun result(n:Int,completed:Boolean)=TransitionDocumentReader.Result(PrivateDocumentReader.Result(5,n,n*3L,completed,1),0,n*3L)
private fun await(l:CountDownLatch){check(l.await(5,TimeUnit.SECONDS))}
private fun produce(sink:(TransitionDocumentReader.Frame)->Boolean):TransitionDocumentReader.Result {
    for(i in 0..4)if(!sink(frame(i)))return result(i+1,false)
    return result(5,true)
}
fun main(){
    val caller=Thread.currentThread();val frames=mutableListOf<Int>();val queued=CountDownLatch(1);val third=CountDownLatch(1);val offered=AtomicInteger();val ended=AtomicBoolean()
    val s=BoundedDocumentStream()
    val full=s.run({sink->
        check(Thread.currentThread()!==caller)
        try{for(i in 0..4){if(i==2)third.countDown();check(sink(frame(i)));offered.incrementAndGet();if(i==1)queued.countDown()};result(5,true)}finally{ended.set(true)}
    }){f->check(Thread.currentThread()===caller);frames.add(f.index);if(f.index==0){await(queued);await(third);check(offered.get()==2)};true}
    check(full.frames==5 && full.samples==15L && full.peakQueued==1 && !full.cancelled && ended.get() && frames==listOf(0,1,2,3,4));println("PASS FIFO, caller thread, one-frame backpressure, joined completion")
    val done=AtomicBoolean();val stop=BoundedDocumentStream().run({sink->try{produce(sink)}finally{done.set(true)}}){false}
    check(stop.frames==1 && stop.samples==3L && stop.cancelled && done.get());println("PASS sink stop joins producer and discards queued frames")
    val pre=BoundedDocumentStream();pre.cancel();check(pre.run({error("Unexpected producer")},{error("Unexpected sink")}).cancelled)
    try{pre.run(::produce){true};error("Reused stream")}catch(_:IllegalStateException){};println("PASS pre-cancel and one-shot enforcement")
    val cleaned=AtomicBoolean();try{BoundedDocumentStream().run({sink->try{produce(sink)}finally{cleaned.set(true)}}){error("sink fault")};error("Expected sink error")}catch(e:IllegalStateException){check(e.message=="sink fault")}
    check(cleaned.get());println("PASS sink error joins producer")
    try{BoundedDocumentStream().run({error("producer fault")}){true};error("Expected producer error")}catch(e:IllegalStateException){check(e.message=="producer fault")};println("PASS producer failure propagated")
    val ext=BoundedDocumentStream();val entered=CountDownLatch(1);val released=AtomicBoolean();val cancelThread=Thread{await(entered);ext.cancel()};cancelThread.start()
    val cancelled=ext.run({_->try{entered.countDown();Thread.sleep(60000);error("Not interrupted")}finally{released.set(true)}}){error("No frames")}
    cancelThread.join();check(cancelled.cancelled && cancelled.frames==0 && released.get());println("PASS external cancel interrupts cooperative producer and joins")
    val oversized=TransitionDocumentReader.Frame(0,723601,0,FloatArray(723601));try{BoundedDocumentStream().run({sink->sink(oversized);result(1,true)}){true};error("Accepted oversized frame")}catch(_:IllegalArgumentException){};println("PASS maximum queued frame size enforced")
    val intr=BoundedDocumentStream();val started=CountDownLatch(1);val joined=AtomicBoolean();val t=Thread{await(started);caller.interrupt()};t.start()
    try{intr.run({_->try{started.countDown();Thread.sleep(60000);error("Not interrupted")}finally{joined.set(true)}}){true};error("Expected interrupt")}catch(_:InterruptedException){check(caller.isInterrupted && joined.get());Thread.interrupted()};t.join();println("PASS interrupted caller joins worker and restores interrupt status")
}
