package com.riniso.speech
import android.content.Context
import android.os.Clock
import android.speech.tts.TextToSpeech as Tts
import java.util.Locale

private class Result: RinisoSpeech.Callback {
    val fallback=mutableListOf<FallbackReason>(); var errors=0
    override fun onFallback(id:String,reason:FallbackReason){fallback+=reason}
    override fun onError(id:String){errors++}
}
private fun request(id:String, cb:Result=Result(), system:Boolean=false)=RinisoSpeech.Request(id,id,Locale.US,voice=if(system) VoiceRef(SpeechRouting.Engine.SYSTEM,"system") else null,callback=cb)
private fun qv()=Tts.instances.last{it.requested!=null}
private fun sys()=Tts.instances.last{it.requested==null}
private fun countSys()=Tts.instances.count{it.requested==null}
private fun countQv()=Tts.instances.count{it.requested!=null}
private fun finish(t:Tts){t.finishInit();Clock.advance(0)}
private fun test(name:String, block:()->Unit){Clock.reset();Tts.reset();block();println("PASS $name")}
fun main(){
    test("stale init after shutdown does not mark replacement ready"){
        val s=RinisoSpeech(Context());s.speak(request("old"));val old=qv();s.shutdown();s.speak(request("new"));val current=qv();old.finishInit();Clock.advance(0);check(current.sent.isEmpty());finish(current);check(current.sent.map{it.first}==listOf("new"));check(old.closed==1)
    }
    test("obsolete init error after restart does not close replacement"){
        val s=RinisoSpeech(Context());s.speak(request("old"));val old=qv();s.shutdown();s.speak(request("new"));val current=qv();old.finishInit(Tts.ERROR);Clock.advance(0);check(current.closed==0);finish(current);check(current.sent.size==1)
    }
    test("shutdown removes old timers; replacement gets its own full window"){
        val s=RinisoSpeech(Context());s.speak(request("old"));Clock.advance(3000);s.shutdown();val cb=Result();s.speak(request("new",cb));Clock.advance(1000);check(cb.fallback.isEmpty());Clock.advance(3000);check(cb.fallback==listOf(FallbackReason.QVOICE_SLOW_TO_START))
    }
    test("soft deadline releases new waiters immediately and late success remains usable"){
        val s=RinisoSpeech(Context());val a=Result();val b=Result();s.speak(request("a",a));val q=qv();Clock.advance(4000);s.speak(request("b",b));check(a.fallback.size==1&&b.fallback.size==1);check(countSys()==1&&countQv()==1);finish(sys());check(sys().sent.map{it.first}==listOf("a","b"));finish(q);sys().sent.toList().forEach{sys().listener!!.onDone(it.second)};Clock.advance(0);s.speak(request("c"));check(q.sent.map{it.first}==listOf("c"))
    }
    test("hard QVoice timeout closes stalled engine and ignores late success"){
        val s=RinisoSpeech(Context());s.speak(request("a"));val q=qv();Clock.advance(30000);check(q.closed==1);q.finishInit();Clock.advance(0);check(q.sent.isEmpty());val cb=Result();s.speak(request("b",cb));check(cb.fallback==listOf(FallbackReason.QVOICE_SLOW_TO_START));check(countQv()==1)
    }
    test("system timeout resolves all waiting requests once"){
        val s=RinisoSpeech(Context());val a=Result();val b=Result();s.speak(request("a",a,true));s.speak(request("b",b,true));val engine=sys();Clock.advance(15000);check(a.errors==1&&b.errors==1&&engine.closed==1);finish(engine);check(a.errors==1&&b.errors==1)
    }
    test("system cooldown and replacement ignore late init"){
        val s=RinisoSpeech(Context());s.speak(request("a",system=true));val old=sys();Clock.advance(15000);val cb=Result();s.speak(request("b",cb,true));check(cb.errors==1&&countSys()==1);Clock.advance(60000);s.speak(request("c",system=true));val newer=sys();old.finishInit();Clock.advance(0);check(newer.sent.isEmpty());finish(newer);check(newer.sent.map{it.first}==listOf("c"))
    }
    test("constructor failure notifies caller and cooldown does not construct again"){
        val s=RinisoSpeech(Context());Tts.throwConstruct=true;val a=Result();val b=Result();s.speak(request("a",a,true));s.speak(request("b",b,true));check(a.errors==1&&b.errors==1&&countSys()==0)
    }
    test("listener setup failure closes engine and reports error"){
        val s=RinisoSpeech(Context());val a=Result();s.speak(request("a",a,true));Tts.rejectListener=true;finish(sys());check(a.errors==1&&sys().closed==1&&sys().sent.isEmpty())
    }
    test("duplicate init callbacks do not fail already ready engine"){
        val s=RinisoSpeech(Context());s.speak(request("a"));val q=qv();finish(q);q.finishInit(Tts.ERROR);Clock.advance(0);check(q.closed==0);s.speak(request("b"));check(q.sent.size==2)
    }
    test("wrong engine identity falls back"){
        val s=RinisoSpeech(Context());val cb=Result();s.speak(request("a",cb));val q=qv();q.voices=setOf(android.speech.tts.Voice("not-qvoice"));finish(q);check(q.closed==1&&cb.fallback==listOf(FallbackReason.QVOICE_REPLACED_BY_ANDROID));finish(sys());check(sys().sent.size==1)
    }
    test("stop clears starting ownership; obsolete system waiter cannot block new QVoice"){
        val s=RinisoSpeech(Context());s.speak(request("old",system=true));val old=sys();s.stop();s.speak(request("new"));finish(qv());check(qv().sent.map{it.first}==listOf("new"));finish(old);check(old.sent.isEmpty())
    }
    test("shutdown inside first waiter suppresses other old waiters"){
        val s=RinisoSpeech(Context());var oldResult=0;s.voices(null){s.shutdown()};s.voices(null){oldResult++};val engine=sys();finish(engine);check(countQv()==1);finish(qv());check(oldResult==0)
    }
    test("fallback callback may stop the request without dispatching it"){
        val s=RinisoSpeech(Context());s.speak(RinisoSpeech.Request("a","a",Locale.US,callback=object:RinisoSpeech.Callback{override fun onFallback(id:String,reason:FallbackReason){s.stop()}}));Clock.advance(4000);check(countSys()==0)
    }
    test("throwing waiter does not prevent others receiving timeout"){
        val s=RinisoSpeech(Context());s.speak(RinisoSpeech.Request("a","a",Locale.US,voice=VoiceRef(SpeechRouting.Engine.SYSTEM,"system"),callback=object:RinisoSpeech.Callback{override fun onError(id:String){throw IllegalStateException("client")}}));val b=Result();s.speak(request("b",b,true));Clock.advance(15000);check(b.errors==1)
    }
    println("15/15 lifecycle tests passed")
}
