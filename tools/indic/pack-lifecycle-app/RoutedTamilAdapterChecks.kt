/* GPL-3.0-or-later. Private instrumentation checks; not a release feature. */
package com.riniso.qvoice.integrationcheck

import android.content.Context
import android.os.SystemClock
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.research.indic.ResearchSynthesis
import java.io.File
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.sqrt
import org.json.JSONObject
import org.json.JSONArray

internal object TamilAdapterChecks {
    private const val TEXT = "விலை ₹12,345.50. தள்ளுபடி 5.25%."
    private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun rejection(block: () -> Unit) {
        try { block() } catch (_: IllegalArgumentException) { return }
        error("Invalid request accepted")
    }
    fun run(context: Context, coordinator: PrivateInferenceCoordinator): JSONObject {
        val rows = JSONArray()
        val hashes = mutableMapOf<Int,String>()
        var rejected = 0
        val router = PrivateVoiceRouter(coordinator)
        val catalogue = PrivatePackCatalogue
        val selection = PrivateVoiceRouter.Selection(catalogue.packId, catalogue.revision, catalogue.language, "ta-in-research-female")
        val routeRejections = JSONArray()
        fun rejectRoute(label: String, request: PrivateVoiceRouter.Selection, speed: Float = 1f) {
            rejection { router.generate(request, TEXT, speed) { error("Unexpected callback") } }
            routeRejections.put(label)
        }
        rejectRoute("pack", selection.copy(packId = "unknown"))
        rejectRoute("older_revision", selection.copy(revision = 0))
        rejectRoute("newer_revision", selection.copy(revision = catalogue.revision + 1))
        rejectRoute("locale", selection.copy(locale = "ml-IN"))
        rejectRoute("voice", selection.copy(voiceId = "unknown"))
        rejectRoute("speed", selection, 1.2f)
        val model: SpeechModel = PrivateTamilModel(context)
        try {
            check(model.sampleRate == 24000 && model.numSpeakers == 2 && model.threads == 2)
            rejection { model.generate(TEXT, 2, 1f, "ta") { error("Unexpected callback") } }; rejected++
            rejection { model.generate(TEXT, 0, 1.2f, "ta") { error("Unexpected callback") } }; rejected++
            rejection { model.generate(TEXT, 0, 1f, "en") { error("Unexpected callback") } }; rejected++
            rejection { model.generate("English", 0, 1f, "ta") { error("Unexpected callback") } }; rejected++
            for (round in 1..2) for (sid in 0..1) {
                var callbacks = 0
                val start = SystemClock.elapsedRealtimeNanos()
                var pcm = FloatArray(0)
                // Exercise the actual SpeechModel range contract; no fake provenance.
                val voiceId = if (sid == 0) "ta-in-research-female" else "ta-in-research-male"
                val resolved = router.generate(selection.copy(voiceId = voiceId), TEXT) { chunk ->
                    check(chunk.sourceRange == null)
                    callbacks++; pcm = chunk.samples; false
                }
                check(resolved.id == voiceId && resolved.speaker == sid)
                val ms = (SystemClock.elapsedRealtimeNanos()-start)/1e6
                check(callbacks == 1 && pcm.size in 2400..720000 && pcm.all { it.isFinite() && abs(it)<=1f })
                val peak = pcm.maxOf { abs(it) }; val rms = sqrt(pcm.sumOf { it.toDouble()*it }/pcm.size)
                check(rms > 0.00001 && peak > 0f)
                val wav = ResearchSynthesis.wav(pcm)
                val digest = sha(wav)
                if (round == 1) hashes[sid] = digest else check(hashes[sid] == digest)
                val name = if (sid == 0) "fresh-female.wav" else "fresh-male.wav"
                val file = File(context.filesDir,name)
                file.writeBytes(wav); check(file.length() == wav.size.toLong() && sha(file.readBytes()) == digest)
                rows.put(JSONObject().put("round",round).put("sid",sid).put("voice_id",resolved.id).put("file",name).put("bytes",wav.size)
                    .put("sha256",digest).put("samples",pcm.size).put("rate",model.sampleRate).put("callbacks",callbacks)
                    .put("peak",peak.toDouble()).put("rms",rms).put("elapsed_ms",ms))
            }
        } finally { model.release() }
        var closed = false
        try { model.generate(TEXT, 0, 1f, "ta") { throw AssertionError("Released callback") } }
        catch (_: IllegalStateException) { closed = true }
        check(closed)
        return JSONObject().put("trials",rows).put("rejected_requests",rejected).put("released_rejected",closed)
            .put("routing_rejections",routeRejections).put("same_process_repeat",true).put("source_ranges_absent",true)
    }
}
