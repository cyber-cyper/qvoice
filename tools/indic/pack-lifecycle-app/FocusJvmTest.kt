/* GPL-3.0-or-later. Deterministic focus policy tests; no Android OS focus here. */
package com.riniso.qvoice.integrationcheck
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private class FakeFocus(var ok:Boolean=true):FocusBackend {
    var requests=0;var releases=0;var callback:(()->Unit)?=null
    var duringRequest:(()->Unit)?=null
    override fun request(onLoss:()->Unit):Boolean {requests++;callback=onLoss;duringRequest?.invoke();return ok}
    override fun abandon(){releases++}
}
fun main(){
    val good=FakeFocus();var stops=0
    PlaybackFocus(good,{stops++}).use{f->check(f.acquire());check(!f.cancelled());f.close();f.close()}
    check(good.requests==1 && good.releases==1 && stops==0);good.callback!!();check(stops==0);println("PASS granted focus abandoned exactly once; stale callback ignored")
    val denied=FakeFocus(false);PlaybackFocus(denied,{error("unexpected stop")}).use{check(!it.acquire())};check(denied.releases==0);println("PASS denied focus no abandonment or playback")
    val lost=FakeFocus();stops=0;PlaybackFocus(lost,{stops++}).use{f->check(f.acquire());lost.callback!!();lost.callback!!();f.stop();check(f.cancelled() && f.stopReason()==PlaybackFocus.Stop.FOCUS_LOSS && stops==1)};check(lost.releases==1);println("PASS loss cancels once; no resume or reason overwrite")
    val user=FakeFocus();stops=0;PlaybackFocus(user,{stops++}).use{f->check(f.acquire());f.stop();user.callback!!();check(f.cancelled() && f.stopReason()==PlaybackFocus.Stop.USER && stops==1)};check(user.releases==1);println("PASS explicit stop wins over later loss")
    val early=FakeFocus();early.duringRequest={early.callback!!()};stops=0;PlaybackFocus(early,{stops++}).use{check(!it.acquire() && it.cancelled())};check(early.releases==1 && stops==1);println("PASS loss during grant prevents playback")
    val closeRace=FakeFocus();val entered=CountDownLatch(1);val go=CountDownLatch(1);val result=AtomicInteger(-1)
    closeRace.duringRequest={entered.countDown();check(go.await(5,TimeUnit.SECONDS))}
    val f=PlaybackFocus(closeRace,{error("unexpected stop")});val t=Thread{result.set(if(f.acquire())1 else 0)};t.start();check(entered.await(5,TimeUnit.SECONDS));f.close();go.countDown();t.join(5000);check(!t.isAlive && result.get()==0 && closeRace.releases==1);println("PASS close racing grant abandons exactly once")
    val failure=FakeFocus();runCatching{PlaybackFocus(failure,{}).use{check(it.acquire());error("sink failure")}}.also{check(it.isFailure)};check(failure.releases==1);println("PASS sink failure abandons focus")
    val cancelled=FakeFocus();val stream=BoundedDocumentStream();PlaybackFocus(cancelled,stream::cancel).use{gate->check(gate.acquire());cancelled.callback!!();val r=stream.run({error("producer must not start")},{error("consumer must not start")});check(r.cancelled && r.frames==0)};println("PASS focus loss before stream prevents producer and consumer")
}
