/* GPL-3.0-or-later. Private debug instrumentation only, never a release feature. */
package com.riniso.qvoice.integrationcheck

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import android.os.Process
import android.os.Looper
import android.os.SystemClock
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import com.riniso.qvoice.QVoiceApp
import com.riniso.qvoice.AppGraph
import com.riniso.qvoice.voices.BundledVoices
import com.riniso.qvoice.voices.InstalledVoice
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.sqrt
import org.json.JSONObject
import org.json.JSONArray

class RuntimeInstrumentation : Instrumentation() {
    private var order = ""
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        order = arguments?.getString("order").orEmpty()
        start()
    }
    // Instrumentation.onStart can run while ActivityThread is still binding the
    // Application. A synchronous post to the main queue runs after that bind,
    // including Application.onCreate. Do not call onCreate ourselves or build a
    // second graph. Capture exceptions inside the main runnable so they are
    // reported on the instrumentation thread rather than escaping the looper.
    private fun applicationGraph(): AppGraph {
        check(Looper.myLooper() != Looper.getMainLooper()) { "Instrumentation must run off main" }
        var outcome: Result<AppGraph>? = null
        runOnMainSync {
            outcome = runCatching {
                check(Looper.myLooper() == Looper.getMainLooper())
                (targetContext.applicationContext as QVoiceApp).graph
            }
        }
        return checkNotNull(outcome) { "Main-thread startup barrier did not execute" }.getOrThrow()
    }
    private fun identity() {
        val bytes = "IDENTITY_HEX_PLACEHOLDER".chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val env = OrtEnvironment.getEnvironment()
        val values = floatArrayOf(-1f, 0f, 0.5f, 3f)
        OrtSession.SessionOptions().use { opts ->
            opts.setIntraOpNumThreads(2); opts.setInterOpNumThreads(1)
            env.createSession(bytes, opts).use { session ->
                check(session.inputNames == setOf("x") && session.outputNames == setOf("y"))
                OnnxTensor.createTensor(env, FloatBuffer.wrap(values), longArrayOf(4)).use { tensor ->
                    session.run(mapOf("x" to tensor)).use { result ->
                        val out = result.get("y").get() as OnnxTensor
                        check((out.info as TensorInfo).shape.contentEquals(longArrayOf(4)))
                        val buffer = out.floatBuffer
                        check(buffer.remaining() == 4 && FloatArray(4).also { buffer.get(it) }.contentEquals(values))
                    }
                }
            }
        }
    }
    private fun english(coordinator: PrivateInferenceCoordinator, sid: Int, phase: String): JSONObject {
        val hash = MessageDigest.getInstance("SHA-256")
        var samples = 0; var peak = 0f; var energy = 0.0; var chunks = 0
        val start = SystemClock.elapsedRealtimeNanos()
        return coordinator.withModel("en") { model ->
            check(model.sampleRate == 24000 && model.numSpeakers == 8)
            model.generate("Hello. This is QVoice.", sid, 1f, "en") { pcm ->
                check(pcm.size <= 720000 - samples)
                val b = ByteBuffer.allocate(pcm.size * 4).order(ByteOrder.LITTLE_ENDIAN)
                for (v in pcm) { check(v.isFinite()); peak = maxOf(peak, abs(v)); energy += v.toDouble()*v; b.putFloat(v) }
                hash.update(b.array()); samples += pcm.size; chunks++; true
            }
            check(samples in 2400..720000 && peak > 0.0001f && peak <= 1f && energy > 0.0)
            JSONObject().put("phase",phase).put("sid",sid).put("rate",model.sampleRate).put("speakers",model.numSpeakers)
                .put("samples",samples).put("chunks",chunks).put("peak",peak.toDouble()).put("rms",sqrt(energy/samples))
                .put("sha256",hash.digest().joinToString(""){ "%02x".format(it.toInt() and 255) })
                .put("elapsed_ms",(SystemClock.elapsedRealtimeNanos()-start)/1e6)
        }
    }
    override fun onStart() {
        val report=JSONObject().put("package",targetContext.packageName).put("order",order).put("process_id",Process.myPid())
        val result=Bundle()
        try {
            check(targetContext.packageName == "com.riniso.qvoice.debug.integration")
            check(order in setOf("english-first","java-first"))
            report.put("phase","application-startup")
            val graphStart = SystemClock.elapsedRealtimeNanos()
            val graph = applicationGraph()
            report.put("graph_ready_on_main",true).put("graph_wait_ms",(SystemClock.elapsedRealtimeNanos()-graphStart)/1e6)
            report.put("phase","voice-preparation")
            graph.settings.engineThreads=2
            val voice=graph.voiceStore.prepare(checkNotNull(graph.voiceStore.find(BundledVoices.KITTEN_NANO_EN.id)))
            check(voice.ready && voice.bundled)
            val exposed=graph.exposedVoices
            val tamil=exposed.any { it.language == "ta" }
            check(!tamil && exposed.size == 8 && exposed.all { it.voice.id == voice.id })
            report.put("voice_count",exposed.size).put("tamil_exposed",tamil)
            val access = object : PrivateModelAccess {
                override fun <T> english(block: (com.riniso.qvoice.engine.SpeechModel) -> T): T =
                    graph.engineHost.withModel(voice, null, block)
                override fun newTamil() = PrivateTamilModel(targetContext)
                override fun releaseEnglish() = graph.engineHost.releaseIdle()
            }
            val coordinator = PrivateInferenceCoordinator(access)
            val rows=JSONArray()
            report.put("english",rows)
            try {
                if (order=="java-first") {
                    report.put("phase","identity-first"); identity()
                    report.put("phase","tamil-adapter-first")
                    report.put("tamil_adapter",TamilAdapterChecks.run(targetContext, coordinator))
                }
                report.put("phase","english-initial")
                rows.put(english(coordinator,0,"initial"))
                if (order=="english-first") {
                    report.put("phase","identity-after-english"); identity()
                    report.put("phase","tamil-adapter-after-english")
                    report.put("tamil_adapter",TamilAdapterChecks.run(targetContext, coordinator))
                }
                for (sid in 0..7) {
                    report.put("phase","english-matrix-$sid")
                    rows.put(english(coordinator,sid,"matrix"))
                }
                report.put("phase","identity-final"); identity()
                report.put("phase","engine-release"); check(coordinator.releaseIdle())
                report.put("phase","english-reloaded"); rows.put(english(coordinator,0,"reloaded"))
                report.put("identity_runs",2).put("english",rows)
            } finally {
                val stats = coordinator.close()
                report.put("release_idle",stats.closed)
                report.put("coordinator",JSONObject().put("english",stats.english).put("tamil",stats.tamil)
                    .put("failures",stats.failures).put("english_releases_before_tamil",stats.releases).put("closed",stats.closed))
            }
            check(report.getBoolean("release_idle"))
            var rejected = false
            try { coordinator.withModel("en") { throw AssertionError("Closed coordinator entered") } }
            catch (_: IllegalStateException) { rejected = true }
            check(rejected)
            report.put("coordinator_closed_rejected",rejected)
            report.put("phase","real-model-lifecycle-stress")
            report.put("lifecycle_stress", LifecycleStressChecks.run(targetContext, access) { c, phase -> english(c, 0, phase) })
            check(graph.exposedVoices.size == 8 && graph.exposedVoices.none { it.language == "ta" })
            report.put("catalogue_unchanged",true)
            report.put("phase","finished").put("status","completed")
            result.putString("stream","\nQVOICE_INTEGRATION_COMPLETED\n$report\n")
            finish(Activity.RESULT_OK,result)
        } catch (t:Throwable) {
            report.put("status","failed").put("error",t.toString()).put("stack_trace",t.stackTraceToString().take(12000))
            result.putString("stream","\nQVOICE_INTEGRATION_FAILED\n$report\n")
            finish(Activity.RESULT_CANCELED,result)
        }
    }
}
