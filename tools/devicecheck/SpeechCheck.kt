package com.riniso.qvoice.devicecheck

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.util.Log
import com.riniso.speech.FallbackReason
import com.riniso.speech.RinisoSpeech
import com.riniso.speech.SpeechRouting
import java.util.Locale

/**
 * Speaks one request with RinisoSpeech, the sister apps' client, the way
 * LifeCue does: one instance for the whole process. Extras: id, text and,
 * optionally, start_timeout (ms, like an alarm). What happens goes to the log
 * under QVCHECK, with the longest time the main thread was blocked, because a
 * client that hangs together with the engine is no better than silence.
 */
class SpeechCheck : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        request(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        request(intent)
    }

    private fun request(intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val client = speech ?: RinisoSpeech(applicationContext, stallTimeoutMs = 4_000L).also {
            speech = it
            beat()
            engines()
        }
        longestGap = 0
        client.speak(
            RinisoSpeech.Request(
                id, intent.getStringExtra("text").orEmpty(), Locale.US,
                startTimeoutMs = intent.getIntExtra("start_timeout", 0).takeIf { it > 0 }?.toLong(),
                callback = object : RinisoSpeech.Callback {
                    override fun onStart(id: String, engine: SpeechRouting.Engine) = log("$id started $engine")
                    override fun onFallback(id: String, reason: FallbackReason) = log("$id fallback $reason")
                    override fun onDone(id: String, engine: SpeechRouting.Engine) = end(id, "done $engine")
                    override fun onError(id: String) = end(id, "error")
                },
            ),
        )
    }

    /** A moment later, so a gap that ends with this very message is counted. */
    private fun end(id: String, what: String) {
        main.postDelayed({ log("$id $what, main thread blocked ${longestGap} ms at most") }, 300)
    }

    private fun engines() {
        var probe: TextToSpeech? = null
        probe = TextToSpeech(applicationContext) { status ->
            log("engines ${probe?.engines?.map { it.name }}, default ${probe?.defaultEngine}, status $status, " +
                "en-US ${probe?.isLanguageAvailable(Locale.US)}")
            probe?.shutdown()
        }
    }

    private companion object {
        val main = Handler(Looper.getMainLooper())
        var speech: RinisoSpeech? = null
        var longestGap = 0L
        var last = 0L

        fun log(what: String) {
            Log.i("QVCHECK", what)
        }

        fun beat() {
            val now = SystemClock.elapsedRealtime()
            if (last > 0) longestGap = maxOf(longestGap, now - last - 100)
            last = now
            main.postDelayed(::beat, 100)
        }
    }
}
