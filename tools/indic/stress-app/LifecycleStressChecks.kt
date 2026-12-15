/* GPL-3.0-or-later. Private real-model test. No public routing. */
package com.riniso.qvoice.integrationcheck

import android.content.Context
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.research.indic.ResearchSynthesis
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject

internal object LifecycleStressChecks {
    private const val TEXT = "விலை ₹12,345.50. தள்ளுபடி 5.25%."
    private const val FEMALE = "ce42fc58f3deb4914c773ade08901a57370fdadcfb6806a2cab4ae4fd0c8acc7"
    private fun await(latch: CountDownLatch) { check(latch.await(60, TimeUnit.SECONDS)) { "Stress latch timeout" } }
    private fun join(t: Thread, millis: Long = 60000) { t.join(millis); check(!t.isAlive) { "Stress worker timeout: ${t.name}" } }
    private fun waiting(t: Thread) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (t.state != Thread.State.WAITING) {
            check(t.isAlive && System.nanoTime() < deadline) { "Worker did not queue: ${t.name}" }
            Thread.sleep(5)
        }
    }
    fun run(context: Context, base: PrivateModelAccess,
            englishCheck: (PrivateInferenceCoordinator, String) -> JSONObject): JSONObject {
        val encoderReached = CountDownLatch(1)
        val resumeEncoder = CountDownLatch(1)
        val first = AtomicBoolean(true)
        val activeCallbacks = AtomicInteger()
        val queuedEntered = AtomicBoolean(false)
        val activeResult = AtomicReference<Throwable?>()
        val queuedResult = AtomicReference<Throwable?>()
        val survivorResult = AtomicReference<Throwable?>()
        val survivorAudio = AtomicReference<JSONObject?>()
        val coordinator = PrivateInferenceCoordinator(object : PrivateModelAccess {
            override fun <T> english(block: (SpeechModel) -> T): T = base.english(block)
            override fun releaseEnglish() = base.releaseEnglish()
            override fun newTamil(): SpeechModel = PrivateTamilModel(context) {
                if (first.compareAndSet(true, false)) {
                    encoderReached.countDown()
                    // Observe a completed real encoder, then restore interruption for the
                    // existing synthesis checkpoint. No attempt to stop native code in flight.
                    try { await(resumeEncoder) } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                    }
                }
            }
        })
        val active = Thread({
            try {
                coordinator.withModel("ta") { model ->
                    model.generate(TEXT, 0, 1f, "ta") { activeCallbacks.incrementAndGet(); true }
                }
                activeResult.set(AssertionError("Active Tamil was not interrupted"))
            } catch (t: Throwable) { activeResult.set(t) }
        }, "qvoice-active-tamil")
        val queued = Thread({
            try {
                coordinator.withModel("en") { queuedEntered.set(true) }
                queuedResult.set(AssertionError("Cancelled queued request entered"))
            } catch (t: Throwable) { queuedResult.set(t) }
        }, "qvoice-cancel-queued")
        val survivor = Thread({
            try { survivorAudio.set(englishCheck(coordinator, "stress-queued-english")) }
            catch (t: Throwable) { survivorResult.set(t) }
        }, "qvoice-surviving-english")
        val workers = listOf(active, queued, survivor)
        workers.forEach { it.isDaemon = true }
        var recovery: JSONObject? = null
        var recoveryEnglish: JSONObject? = null
        var stats: PrivateInferenceCoordinator.Stats? = null
        try {
            active.start(); await(encoderReached)
            check(!coordinator.releaseIdle()) { "Released while real model in use" }
            queued.start(); waiting(queued)
            survivor.start(); waiting(survivor)
            check(!queuedEntered.get() && survivorAudio.get() == null)
            queued.interrupt(); join(queued, 10000)
            check(queuedResult.get() is InterruptedException && !queuedEntered.get())
            val cancelledAt = System.nanoTime()
            active.interrupt(); join(active)
            check(activeResult.get() is InterruptedException && activeCallbacks.get() == 0)
            val cancelMs = (System.nanoTime() - cancelledAt) / 1e6
            join(survivor); check(survivorResult.get() == null)
            checkNotNull(survivorAudio.get())
            var callbacks = 0
            val start = System.nanoTime()
            val pcm = coordinator.withModel("ta") { model ->
                var samples = FloatArray(0)
                model.generate(TEXT, 0, 1f, "ta") { callbacks++; samples = it; true }
                samples
            }
            val hash = MessageDigest.getInstance("SHA-256").digest(ResearchSynthesis.wav(pcm))
                .joinToString("") { "%02x".format(it.toInt() and 255) }
            check(callbacks == 1 && pcm.size == 171024 && hash == FEMALE)
            recovery = JSONObject().put("samples", pcm.size).put("callbacks", callbacks).put("sha256",hash)
                .put("elapsed_ms",(System.nanoTime()-start)/1e6).put("cancel_join_ms",cancelMs)
            recoveryEnglish = englishCheck(coordinator, "stress-final-english")
            check(coordinator.releaseIdle())
            stats = coordinator.close()
            check(stats == PrivateInferenceCoordinator.Stats(2,2,1,2,true))
        } finally {
            // Never block on close while a timed-out native worker still holds the coordinator.
            resumeEncoder.countDown()
            for (t in workers) if (t.isAlive) t.interrupt()
            for (t in workers) if (t.isAlive) t.join(2000)
            if (workers.none { it.isAlive } && stats == null) coordinator.close()
        }
        val finalStats = checkNotNull(stats)
        return JSONObject().put("encoder_completed",true).put("busy_release_rejected",true)
            .put("queued_cancelled",true).put("queued_entered",queuedEntered.get())
            .put("active_cancelled",true).put("cancelled_audio_callbacks",activeCallbacks.get())
            .put("survivor_queued",true).put("survivor_english",checkNotNull(survivorAudio.get()))
            .put("tamil_recovery",checkNotNull(recovery)).put("final_english",checkNotNull(recoveryEnglish))
            .put("english",finalStats.english).put("tamil",finalStats.tamil).put("failures",finalStats.failures)
            .put("releases",finalStats.releases).put("closed",finalStats.closed)
    }
}
