/* GPL-3.0-or-later. Actual adapter against simulated native engine scope. */
package com.riniso.qvoice.integrationcheck
import android.content.Context
import com.riniso.qvoice.indicprobe.AndroidTamilEngine
fun main() {
    val model=PrivateTamilModel(Context())
    val text="வணக்கம்!"
    fun pcm():FloatArray {
        var result=FloatArray(0)
        model.generate(text,0,1f,"ta",true){ result=it; false }
        check(result.isNotEmpty());return result
    }
    val baseline=pcm();check(model.sessionOpens==1 && AndroidTamilEngine.active==0)
    model.withDocumentSession {
        check(AndroidTamilEngine.active==1)
        repeat(3){check(pcm().contentEquals(baseline))}
        check(model.sessionOpens==2)
        check(runCatching { model.release() }.isFailure)
        check(runCatching { model.withDocumentSession {} }.isFailure)
    }
    check(AndroidTamilEngine.active==0 && model.sessionOpens==2)
    println("PASS actual adapter: one scoped open, exact simulated PCM parity, nested scope/release rejected")
    try {model.withDocumentSession { pcm();error("consumer failure") };error("Missing failure")}catch(e:IllegalStateException){check(e.message=="consumer failure")}
    check(AndroidTamilEngine.active==0 && model.sessionOpens==3)
    check(pcm().contentEquals(baseline) && model.sessionOpens==4)
    println("PASS actual adapter: callback failure releases native scope and later request recovers")
    try {model.withDocumentSession {Thread.currentThread().interrupt();pcm()};error("Missing interrupt")}catch(_:InterruptedException){check(Thread.interrupted())}
    check(AndroidTamilEngine.active==0 && model.sessionOpens==5)
    model.release();check(runCatching{pcm()}.isFailure && model.sessionOpens==5)
    println("PASS actual adapter: interruption and released model rejection")
}
