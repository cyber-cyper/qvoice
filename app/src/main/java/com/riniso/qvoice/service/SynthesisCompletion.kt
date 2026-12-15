package com.riniso.qvoice.service

import android.speech.tts.SynthesisCallback
import android.speech.tts.TextToSpeech

/** Request-local callback protocol. Only the framework synthesis thread uses this object. */
internal class SynthesisCompletion(
    private val callback: SynthesisCallback,
    private val clientStopped: () -> Boolean,
    private val reportFailure: (Throwable) -> Unit,
) {
    private var failure: Int? = null
    private var frameworkStopped = false
    private var ran = false

    fun fail(code: Int) {
        if (failure == null) failure = code
    }

    /** A STOPPED return is not an output failure. Older clients may return ERROR on stop. */
    fun accept(status: Int): Boolean = when (status) {
        TextToSpeech.SUCCESS -> true
        TextToSpeech.STOPPED -> { frameworkStopped = true; false }
        else -> { fail(TextToSpeech.ERROR_OUTPUT); false }
    }

    private fun report(t: Throwable) {
        // Diagnostics must never prevent finalization.
        runCatching { reportFailure(t) }
    }

    fun run(block: () -> Unit) {
        check(!ran) { "One callback lifecycle per request" }
        ran = true
        try {
            if (!clientStopped()) block()
        } catch (t: Throwable) {
            fail(TextToSpeech.ERROR_SYNTHESIS)
            report(t)
        } finally {
            // Android owns the stop notification. Do not replace it with an error.
            // error() records failure, done() finalizes it; done is not a second success.
            val finished = try { callback.hasFinished() } catch (t: Throwable) {
                report(t)
                false
            }
            if (!finished) {
                try {
                    val code = failure
                    if (code != null && !frameworkStopped && !clientStopped()) callback.error(code)
                } catch (t: Throwable) {
                    report(t)
                } finally {
                    // Even a failed error callback must not prevent this attempt.
                    // Never retry done or send error after it: it may already have committed.
                    try { callback.done() } catch (t: Throwable) { report(t) }
                }
            }
        }
    }
}
