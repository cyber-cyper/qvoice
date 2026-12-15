package com.riniso.qvoice.ui

import com.riniso.qvoice.service.ExposedVoice
import com.riniso.qvoice.service.SampleTexts
import com.riniso.qvoice.service.exposeVoices
import com.riniso.qvoice.voices.InstalledVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Exact installed speaker/language choice, never a downloadable catalogue entry. */
internal data class PreviewChoice(
    val packId: String, val version: Int, val name: String, val label: String,
    val languageTag: String, val sample: String,
) {
    companion object {
        fun of(voice: ExposedVoice): PreviewChoice? {
            if ((!voice.voice.ready && !voice.voice.bundled) || voice.language !in SampleTexts.languages) return null
            return PreviewChoice(voice.voice.id, voice.voice.manifest.version, voice.name,
                voice.speaker?.displayName ?: voice.voice.manifest.displayName,
                voice.languageTag, SampleTexts.forLanguage(voice.language))
        }

        fun list(voice: InstalledVoice): List<PreviewChoice> = exposeVoices(listOf(voice)).mapNotNull(::of)
            .distinctBy { it.name }
    }
}

/** Main-thread owner. Port callbacks must be posted, never delivered inline by connect(). */
internal class InstalledPreview(
    private val connect: (Events) -> Port,
    private val eligible: (PreviewChoice) -> Boolean,
    private val schedule: (Long, () -> Unit) -> (() -> Unit),
) {
    interface Events {
        fun ready(ok: Boolean)
        fun started(idFromEngine: String)
        fun ended(idFromEngine: String, ok: Boolean)
        fun interrupted()
    }
    interface Port {
        fun speak(choice: PreviewChoice, id: String): Boolean
        fun close()
    }
    enum class Phase { IDLE, CONNECTING, WAITING, PLAYING, FAILED }
    data class State(val choice: PreviewChoice? = null, val phase: Phase = Phase.IDLE)
    private val mutable = MutableStateFlow(State())
    val state = mutable.asStateFlow()
    private var generation = 0L
    private var port: Port? = null
    private var timerGeneration = 0L
    private var cancelTimer: (() -> Unit)? = null

    fun start(choice: PreviewChoice) {
        stop()
        if (!runCatching { eligible(choice) }.getOrDefault(false)) {
            mutable.value = State(choice, Phase.FAILED)
            return
        }
        val token = generation
        val id = "qv-preview-$token"
        mutable.value = State(choice, Phase.CONNECTING)
        try {
            port = connect(object : Events {
                override fun ready(ok: Boolean) {
                    if (token != generation || mutable.value.phase != Phase.CONNECTING) return
                    if (!ok || !runCatching { eligible(choice) }.getOrDefault(false)) {
                        finish(token, false); return
                    }
                    mutable.value = State(choice, Phase.WAITING)
                    arm(token, 90_000)
                    if (!runCatching { port?.speak(choice, id) == true }.getOrDefault(false)) finish(token, false)
                }
                override fun started(idFromEngine: String) {
                    if (token == generation && idFromEngine == id && mutable.value.phase == Phase.WAITING) {
                        mutable.value = State(choice, Phase.PLAYING)
                    }
                }
                override fun ended(idFromEngine: String, ok: Boolean) {
                    if (idFromEngine == id && mutable.value.phase in listOf(Phase.WAITING, Phase.PLAYING)) finish(token, ok)
                }
                override fun interrupted() { if (token == generation) stop() }
            })
            arm(token, 15_000)
        } catch (_: Exception) { finish(token, false) }
    }

    private fun arm(token: Long, millis: Long) {
        cancelTimer?.invoke()
        val timer = ++timerGeneration
        cancelTimer = schedule(millis) { if (timer == timerGeneration) finish(token, false) }
    }

    private fun finish(token: Long, ok: Boolean) {
        if (token != generation) return
        val choice = mutable.value.choice
        stop()
        if (!ok) mutable.value = State(choice, Phase.FAILED)
    }

    fun stop() {
        timerGeneration++
        generation++ // revoke before closing; late callbacks cannot affect a new attempt
        cancelTimer?.invoke()
        cancelTimer = null
        val old = port
        port = null
        mutable.value = State()
        runCatching { old?.close() }
    }
}
