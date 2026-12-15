package com.riniso.speech
import android.content.Context
import android.os.Clock
import android.speech.tts.TextToSpeech as Tts
import java.util.Locale

private class Result: RinisoSpeech.Callback {
    val fallback=mutableListOf<FallbackReason>(); var errors=0; var done=0; var starts=0
    override fun onFallback(id:String,reason:FallbackReason){fallback+=reason}
    override fun onError(id:String){errors++}
    override fun onDone(id:String,engine:SpeechRouting.Engine){done++}
    override fun onStart(id:String,engine:SpeechRouting.Engine){starts++}
}
private fun request(id:String, cb:Result=Result(), system:Boolean=false)=RinisoSpeech.Request(id,id,Locale.US,voice=if(system) VoiceRef(SpeechRouting.Engine.SYSTEM,"system") else null,callback=cb)
private fun qv()=Tts.instances.last{it.requested!=null}
private fun sys()=Tts.instances.last{it.requested==null}
private fun countSys()=Tts.instances.count{it.requested==null}
private fun countQv()=Tts.instances.count{it.requested!=null}
private fun finish(t:Tts){t.finishInit();Clock.advance(0)}
private fun done(t:Tts){t.listener!!.onDone(t.sent.last().second);Clock.advance(0)}
private fun error(t:Tts){t.listener!!.onError(t.sent.last().second,Tts.ERROR);Clock.advance(0)}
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
        val s=RinisoSpeech(Context());val a=Result();val b=Result();s.speak(request("a",a));val q=qv();Clock.advance(4000);s.speak(request("b",b));check(a.fallback.size==1&&b.fallback.isEmpty());check(countSys()==1&&countQv()==1);finish(sys());check(sys().sent.map{it.first}==listOf("a"));done(sys());check(b.fallback.size==1);check(sys().sent.map{it.first}==listOf("a","b"));finish(q);done(sys());s.speak(request("c"));check(q.sent.map{it.first}==listOf("c"))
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
        val s=RinisoSpeech(Context());s.speak(request("a"));val q=qv();finish(q);q.finishInit(Tts.ERROR);Clock.advance(0);check(q.closed==0);s.speak(request("b"));check(q.sent.size==1);done(q);check(q.sent.size==2)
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
    test("mixed engine ordering reserves position before QVoice initialises") {
        val s=RinisoSpeech(Context());s.speak(request("a"));s.speak(request("b",system=true));s.speak(request("c"));check(countSys()==0);finish(qv());check(qv().sent.map{it.first}==listOf("a"));done(qv());finish(sys());check(sys().sent.map{it.first}==listOf("b"));done(sys());check(qv().sent.map{it.first}==listOf("a","c"))
    }
    test("system first prevents QVoice overtaking") {
        val s=RinisoSpeech(Context());s.speak(request("a",system=true));s.speak(request("b"));check(countQv()==0);finish(sys());done(sys());finish(qv());check(qv().sent.single().first=="b")
    }
    test("runtime fallback retains original queue position and ignores old callbacks") {
        val s=RinisoSpeech(Context());val cb=Result();s.speak(request("a",cb));s.speak(request("b"));finish(qv());val old=qv().sent.last().second;error(qv());finish(sys());qv().listener!!.onDone(old);Clock.advance(0);check(cb.done==0&&qv().sent.size==1);done(sys());check(cb.done==1&&cb.fallback.size==1&&qv().sent.last().first=="b")
    }
    test("configure exception falls back without stranding later requests") {
        val s=RinisoSpeech(Context());val cb=Result();s.speak(request("a",cb));s.speak(request("b",system=true));qv().throwConfigure=true;finish(qv());finish(sys());check(cb.fallback.size==1);done(sys());check(sys().sent.last().first=="b")
    }
    test("system submission exception reports error then advances") {
        val s=RinisoSpeech(Context());val cb=Result();s.speak(request("a",cb,true));s.speak(request("b"));sys().throwSpeak=true;finish(sys());check(cb.errors==1);finish(qv());check(qv().sent.single().first=="b")
    }
    test("timeout stops QVoice before fallback and ignores stale start") {
        val s=RinisoSpeech(Context());val cb=Result();s.speak(RinisoSpeech.Request("a","a",Locale.US,startTimeoutMs=100,callback=cb));finish(qv());val key=qv().sent.single().second;Clock.advance(100);check(qv().stops==1&&cb.fallback.size==1);qv().listener!!.onStart(key);Clock.advance(0);check(cb.starts==0);finish(sys());done(sys());check(cb.done==1)
    }
    test("duplicate start and done callbacks are ignored") {
        val s=RinisoSpeech(Context());val cb=Result();s.speak(request("a",cb));finish(qv());val key=qv().sent.single().second;repeat(2){qv().listener!!.onStart(key)};repeat(2){qv().listener!!.onDone(key)};Clock.advance(0);check(cb.done==1&&cb.starts==1)
    }
    test("fallback callback flush prevents old fallback dispatch") {
        val s=RinisoSpeech(Context());s.speak(RinisoSpeech.Request("a","a",Locale.US,callback=object:RinisoSpeech.Callback{override fun onFallback(id:String,reason:FallbackReason){s.speak(RinisoSpeech.Request("new","new",Locale.US,flush=true))}}));finish(qv());error(qv());check(countSys()==0&&qv().sent.last().first=="new")
    }
    test("throwing terminal callback cannot strand next request") {
        val s=RinisoSpeech(Context());s.speak(RinisoSpeech.Request("a","a",Locale.US,callback=object:RinisoSpeech.Callback{override fun onDone(id:String,engine:SpeechRouting.Engine){kotlin.error("client")}}));s.speak(request("b"));finish(qv());done(qv());check(qv().sent.last().first=="b")
    }
    test("unexpected platform stop fails once and advances") {
        val s=RinisoSpeech(Context());val cb=Result();s.speak(request("a",cb));s.speak(request("b"));finish(qv());val key=qv().sent.last().second;qv().listener!!.onStop(key,true);Clock.advance(0);check(cb.errors==1&&qv().sent.last().first=="b")
    }
    test("file fallback keeps prior file until successful publication") {
        val dir=java.nio.file.Files.createTempDirectory("rs-test").toFile();try{val target=java.io.File(dir,"out.wav");target.writeText("old");val s=RinisoSpeech(Context());val cb=Result();s.speak(RinisoSpeech.Request("a","a",Locale.US,file=target,callback=cb));s.speak(request("b"));finish(qv());check(target.readText()=="old");val stale=qv().files.single();error(qv());check(!stale.exists());finish(sys());check(target.readText()=="old");done(sys());check(target.readText()=="render:a"&&cb.done==1&&qv().sent.last().first=="b")}finally{dir.deleteRecursively()}
    }
    test("failed file render keeps prior target and removes staging") {
        val dir=java.nio.file.Files.createTempDirectory("rs-test").toFile();try{val target=java.io.File(dir,"out.wav");target.writeText("old");val s=RinisoSpeech(Context());val cb=Result();s.speak(RinisoSpeech.Request("a","a",Locale.US,file=target,voice=VoiceRef(SpeechRouting.Engine.SYSTEM,"system"),callback=cb));finish(sys());error(sys());check(cb.errors==1&&target.readText()=="old"&&dir.list()!!.size==1)}finally{dir.deleteRecursively()}
    }
    test("cancelled file render ignores late completion") {
        val dir=java.nio.file.Files.createTempDirectory("rs-test").toFile();try{val target=java.io.File(dir,"out.wav");val s=RinisoSpeech(Context());val cb=Result();s.speak(RinisoSpeech.Request("a","a",Locale.US,file=target,callback=cb));finish(qv());s.stop();done(qv());check(!target.exists()&&cb.done==0&&dir.list()!!.isEmpty())}finally{dir.deleteRecursively()}
    }
    test("empty file completion is error without overwriting target") {
        val dir=java.nio.file.Files.createTempDirectory("rs-test").toFile();try{val target=java.io.File(dir,"out.wav");target.writeText("old");val s=RinisoSpeech(Context());val cb=Result();s.speak(RinisoSpeech.Request("a","a",Locale.US,file=target,callback=cb));finish(qv());qv().files.single().writeText("");done(qv());check(cb.errors==1&&target.readText()=="old")}finally{dir.deleteRecursively()}
    }
    println("29/29 lifecycle and queue tests passed")
}
