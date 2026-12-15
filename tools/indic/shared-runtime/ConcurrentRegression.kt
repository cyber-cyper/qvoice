/* GPL-3.0-or-later. Private matched-runtime regression, not a production scheduler. */
package com.riniso.qvoice.indicprobe

import android.content.Context
import android.os.Debug
import com.riniso.qvoice.research.indic.*
import java.security.MessageDigest
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

object ConcurrentRegression {
    private fun hash(bytes: ByteArray)=MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString(""){ "%02x".format(it.toInt() and 255) }

    fun run(ctx: Context): JSONObject {
        val matrix=JSONArray()
        for(sid in 0..7) matrix.put(EnglishSmoke.run(ctx,sid))
        val pairs=JSONArray()
        for(voice in listOf("female","male")) {
            val barrier=CyclicBarrier(2)
            val pool=Executors.newFixedThreadPool(2) { task -> Thread(task,"qvoice-regression").apply { isDaemon=true } }
            val before=Debug.getPss()
            val started=System.nanoTime()
            try {
                val english=pool.submit(Callable {
                    EnglishSmoke.run(ctx,0) { barrier.await(30,TimeUnit.SECONDS) }
                })
                val tamil=pool.submit(Callable {
                    AndroidTamilEngine.withEngine(ctx,{ check(!Thread.currentThread().isInterrupted) }) { engine ->
                        val text=TamilNumberFrontend.normalize(SustainedBenchmark.prompts.first().raw)
                        barrier.await(30,TimeUnit.SECONDS)
                        val start=System.nanoTime()
                        val r=ResearchSynthesis.synthesize(text,voice,engine,SustainedBenchmark.SEED) { check(!Thread.currentThread().isInterrupted) }
                        val end=System.nanoTime()
                        JSONObject().put("voice",voice).put("start_ns",start).put("end_ns",end)
                            .put("samples",r.pcm.size).put("peak",r.pcm.maxOf{abs(it)}.toDouble())
                            .put("clipped_samples",r.pcm.count{abs(it)>=1f}).put("sha256",hash(ResearchSynthesis.wav(r.pcm)))
                            .put("rtf",(end-start)/1e9/(r.pcm.size/24000.0))
                    }
                })
                // A single shared deadline. Interruption is cooperative; native calls may not stop immediately.
                val deadline=started+TimeUnit.SECONDS.toNanos(90)
                val e=english.get(maxOf(1L,deadline-System.nanoTime()),TimeUnit.NANOSECONDS)
                val t=tamil.get(maxOf(1L,deadline-System.nanoTime()),TimeUnit.NANOSECONDS)
                val overlap=minOf(e.getLong("end_ns"),t.getLong("end_ns"))-maxOf(e.getLong("start_ns"),t.getLong("start_ns"))
                check(overlap>0) { "No measured synthesis interval overlap" }
                pairs.put(JSONObject().put("voice",voice).put("english",e).put("tamil",t)
                    .put("overlap_ns",overlap).put("pss_before_kib",before).put("pss_after_kib",Debug.getPss()))
            } finally {
                pool.shutdownNow()
                check(pool.awaitTermination(10,TimeUnit.SECONDS)) { "Native worker did not finish; abort private instrumentation" }
            }
        }
        return JSONObject().put("english_speakers",matrix).put("pairs",pairs)
            .put("note","Overlapping wall-clock synthesis intervals, not proof of simultaneous CPU execution; PSS snapshots not peak. Native cancellation is not guaranteed.")
    }
}
