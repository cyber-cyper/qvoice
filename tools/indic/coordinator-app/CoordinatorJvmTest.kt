/* GPL-3.0-or-later. Standalone JVM checks with fake model access. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.engine.SpeechModel
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

private class Fake : SpeechModel {
    override val sampleRate=24000
    override val numSpeakers=2
    var released=false
    override fun generate(text:String,sid:Int,speed:Float,language:String?,opening:Boolean,onChunk:(FloatArray)->Boolean) { check(!released); onChunk(floatArrayOf(.1f)) }
    override fun release(){ check(!released); released=true }
}
private class Access : PrivateModelAccess {
    var allowRelease=true
    val models=mutableListOf<Fake>()
    override fun <T> english(block:(SpeechModel)->T):T=block(Fake())
    override fun newTamil():SpeechModel=Fake().also { models.add(it) }
    override fun releaseEnglish()=allowRelease
}
private fun await(latch:CountDownLatch)=check(latch.await(5,TimeUnit.SECONDS))
private fun join(t:Thread){t.join(5000);check(!t.isAlive)}
private inline fun <reified E:Throwable> rejects(block:()->Unit){try{block()}catch(e:Throwable){check(e is E);return};error("Expected rejection")}
fun main(){
    var tests=0
    fun test(name:String,block:()->Unit){block();tests++;println("PASS $name")}
    test("routing and close"){
        val a=Access();val c=PrivateInferenceCoordinator(a)
        check(c.withModel("en"){it.sampleRate}==24000);c.withModel("ta"){check(!(it as Fake).released)}
        check(a.models.single().released);check(c.close()==PrivateInferenceCoordinator.Stats(1,1,0,1,true));check(c.close().closed)
        rejects<IllegalStateException>{c.withModel("en"){throw AssertionError()}}
    }
    test("invalid and reentrant routes"){
        val c=PrivateInferenceCoordinator(Access());rejects<IllegalArgumentException>{c.withModel("xx"){throw AssertionError()}}
        c.withModel("en"){rejects<IllegalStateException>{c.withModel("ta"){throw AssertionError()}};check(!c.releaseIdle())}
        check(c.close().english==1)
    }
    test("failure releases Tamil and unlocks"){
        val a=Access();val c=PrivateInferenceCoordinator(a);rejects<IllegalArgumentException>{c.withModel("ta"){throw IllegalArgumentException()}}
        check(a.models.single().released);check(c.withModel("en"){true});check(c.close().failures==1)
    }
    test("busy English prevents Tamil creation"){
        val a=Access();val c=PrivateInferenceCoordinator(a);a.allowRelease=false
        rejects<IllegalStateException>{c.withModel("ta"){throw AssertionError()}};check(a.models.isEmpty());a.allowRelease=true;check(c.close().failures==1)
    }
    test("concurrent requests serialized"){
        val c=PrivateInferenceCoordinator(Access());val entered=CountDownLatch(1);val release=CountDownLatch(1);val waiting=CountDownLatch(1);val done=CountDownLatch(1);val active=AtomicInteger();val err=AtomicReference<Throwable?>()
        val a=Thread{try{c.withModel("en"){check(active.incrementAndGet()==1);entered.countDown();await(release);active.decrementAndGet()}}catch(t:Throwable){err.set(t)}}
        val b=Thread{try{waiting.countDown();c.withModel("ta"){check(active.incrementAndGet()==1);active.decrementAndGet();done.countDown()}}catch(t:Throwable){err.set(t)}}
        a.start();try{await(entered);b.start();await(waiting);check(!c.releaseIdle());check(!done.await(100,TimeUnit.MILLISECONDS))}finally{release.countDown()};join(a);join(b);check(err.get()==null);check(done.count==0L);check(c.close().tamil==1)
    }
    test("interrupt queued request without entering model"){
        val c=PrivateInferenceCoordinator(Access());val entered=CountDownLatch(1);val release=CountDownLatch(1);val waiting=CountDownLatch(1);val outcome=AtomicReference<Throwable?>()
        val a=Thread{c.withModel("en"){entered.countDown();await(release)}}
        val b=Thread{waiting.countDown();try{c.withModel("ta"){throw AssertionError("Interrupted request entered")}}catch(t:Throwable){outcome.set(t)}}
        a.start();try{await(entered);b.start();await(waiting);b.interrupt();join(b);check(outcome.get() is InterruptedException)}finally{release.countDown()};join(a);check(c.withModel("ta"){true});check(c.close().tamil==1)
    }
    println("$tests coordinator tests passed")
}
