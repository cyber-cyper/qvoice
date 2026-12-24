// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Riniso. Part of "RinisoSpeech", the shared speech helper of
// the Riniso apps. Keep this file IDENTICAL in every app (copy, don't edit);
// the canonical copy lives in the QVoice repository under integration/.
package com.riniso.speech

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.ArrayDeque
import java.util.Locale
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean

/**
 * This file's version; the same in every app that carries it.
 * 1.1.0 (26 Nov 2026, from LifeCue's handover): voices tied to their engine
 * (VoiceRef), voice lists across languages and engines, word/sentence ranges
 * passed on, fallback reasons, detection of Android silently binding another
 * engine, the API 33 package lookup, UTM-tagged Play links, ScriptLanguage.
 */
// 1.1.2 candidate (slice 26C): ordered requests and owned fallback; a watchdog
// for engines that stop answering (slice 61); engine calls off the main thread (slice 64).
const val RINISO_SPEECH_VERSION = "1.1.2"

/**
 * QVoice (com.riniso.qvoice): Riniso's offline text-to-speech engine. Its
 * voices are reached through Android's ordinary TextToSpeech API; nothing of
 * QVoice is linked into the app (it stays GPL-3.0 on its own; the apps don't).
 *
 * Manifest, required for [isInstalled] and for TextToSpeech to see engines on
 * Android 11+ (package visibility):
 *
 *     <queries>
 *         <package android:name="com.riniso.qvoice" />
 *         <intent><action android:name="android.intent.action.TTS_SERVICE" /></intent>
 *     </queries>
 */
object QVoice {
    const val PACKAGE = "com.riniso.qvoice"
    const val PLAY_URL = "https://play.google.com/store/apps/details?id=$PACKAGE"
    private const val PLAY_STORE = "com.android.vending"

    /** Installed and enabled (needs the <queries> entry above). */
    fun isInstalled(context: Context): Boolean = try {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getApplicationInfo(PACKAGE, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(PACKAGE, 0)
        }
        info.enabled
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    /**
     * QVoice's Play page with a campaign tag: [source] is the app ("lifecue",
     * "qtune"...), [campaign] where in it ("voice_card"). Play Console counts
     * the installs under Acquisition → Tracked channels (UTM). The tag carries
     * nothing about the user.
     */
    fun playUrl(source: String? = null, campaign: String = "voice_card"): String {
        if (source == null) return PLAY_URL
        val referrer = "utm_source=$source&utm_medium=app&utm_campaign=$campaign"
        return PLAY_URL + "&referrer=" + Uri.encode(referrer)
    }

    /** QVoice's Play page ([playUrl]): in the Play Store app if there is one, else the browser. */
    fun openPlayListing(context: Context, source: String? = null, campaign: String = "voice_card") {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse(playUrl(source, campaign))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (start(context, Intent(view).setPackage(PLAY_STORE))) return
        start(context, view)
    }

    /**
     * Extra for [openVoiceLibrary]: the BCP-47 language the user needs a voice
     * for ("sw", "ml-IN"). QVoice versions that know it open the library on
     * that language's voices; older ones ignore it and show the whole list.
     */
    const val EXTRA_LANGUAGE = "com.riniso.qvoice.extra.LANGUAGE"

    /**
     * QVoice's voice library (Android's standard "install voice data" action,
     * which QVoice answers), to download a voice, for [locale]'s language if
     * given; false if QVoice isn't there.
     */
    fun openVoiceLibrary(context: Context, locale: Locale? = null): Boolean {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        locale?.let { intent.putExtra(EXTRA_LANGUAGE, it.toLanguageTag()) }
        return start(context, intent)
    }

    /** QVoice's home screen (voices, speeds, setting it as the phone's engine). */
    fun openApp(context: Context): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(PACKAGE) ?: return false
        return start(context, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

/**
 * Speech for a Riniso app: QVoice's voices where QVoice has one for the
 * language, the phone's default engine for everything else, without the app
 * having to care which.
 *
 * - Two engines, each started on first use: QVoice (if installed and the
 *   user's [EngineChoice] allows) and the phone's default.
 * - Every request names its language. QVoice is asked first when it has a
 *   voice for it (SpeechRouting.engineFor); if QVoice refuses the text (a
 *   script it can't read, a voice deleted meanwhile), doesn't start within
 *   [initTimeoutMs], or turns out to be another engine (Android binds the
 *   default engine instead, silently), the same request is repeated on the
 *   system engine, once, and [Callback.onFallback] says why. So adding QVoice
 *   can never make an app go silent.
 * - A voice the user chose ([Request.voice], a [VoiceRef]) names its engine,
 *   so a Google voice stays a Google voice even in Automatic.
 * - Optional: a voice gender, "fast start" for alarms (a fast voice, and a
 *   fallback when the first sound takes longer than [Request.startTimeoutMs]).
 * - One request at a time, including file renders; fallback keeps its queue position.
 * - An engine that stops answering can't hold up the queue: after
 *   [stallTimeoutMs], plus the time the text itself could need, the request
 *   goes to the system engine (or ends with onError if that one is stuck).
 * - TextToSpeech's calls wait for the engine's process, without a limit. They
 *   run on a thread per engine; the main thread waits [CALL_WAIT_MS] for an
 *   answer at most, so an engine that hangs can't hang the app with it.
 * - Callbacks arrive on the main thread.
 *
 * One instance per app (in its Application or DI graph) or per service; call
 * [shutdown] when done. Main thread only.
 */
class RinisoSpeech(
    context: Context,
    /** Read at every request, so a settings change applies at once. */
    private val choice: () -> EngineChoice = { EngineChoice.AUTOMATIC },
    /** Applied to both engines: USAGE_ALARM for alarms, USAGE_MEDIA for reading, etc. */
    private val audioAttributes: AudioAttributes? = null,
    /** How long QVoice may take to start before a request goes to the system engine. */
    private val initTimeoutMs: Long = 4_000L,
    /**
     * How long an engine may stay silent beyond what the text explains, before
     * its first sound and after it. A minute, because "no sound yet" can be
     * harmless: a large voice still loading, or another app's text ahead in
     * the same engine. Alarms use the much shorter [Request.startTimeoutMs].
     */
    private val stallTimeoutMs: Long = 60_000L,
) {
    private companion object {
        const val RETRY_AFTER_MS = 60_000L
        const val SYSTEM_INIT_TIMEOUT_MS = 15_000L
        const val QVOICE_HARD_INIT_TIMEOUT_MS = 30_000L

        /**
         * The longest a letter should take at normal speed: about 65 ms of
         * speech, made at a quarter of real time (QVoice's Kokoro on a 2020
         * mid-range phone).
         */
        const val MS_PER_LETTER = 300L

        /**
         * How long the main thread waits for an engine's answer. They normally
         * take a few ms; a cold engine on a slow phone can need longer, and its
         * answer is then handled when it comes.
         */
        const val CALL_WAIT_MS = 500L

        /** How long a list of voices or languages may take before an engine counts as having none. */
        const val QUERY_TIMEOUT_MS = 5_000L
    }

    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    /** What happened to a request. [engine]: who spoke (or tried last). */
    interface Callback {
        fun onStart(id: String, engine: SpeechRouting.Engine) {}

        /**
         * The engine is about to speak characters [start] until [end] of the
         * request's text. Google's engine reports words, QVoice (since 1.1.0)
         * sentences or clauses, others may report nothing: keep onStart-based
         * progress as the baseline and treat ranges as a refinement.
         */
        fun onRange(id: String, start: Int, end: Int, engine: SpeechRouting.Engine) {}

        fun onDone(id: String, engine: SpeechRouting.Engine) {}

        /** Meant for QVoice, spoken by the system engine instead; for an app's own logs. */
        fun onFallback(id: String, reason: FallbackReason) {}

        /** Neither engine could speak it. */
        fun onError(id: String) {}
    }

    /**
     * One thing to say. [locale]: its language (the app knows it, or
     * ScriptLanguage.guess finds it for text users wrote). [file]: synthesise
     * into this WAV file instead of speaking (ringtones, alarms made ahead).
     * [flush]: drop whatever is queued.
     */
    class Request(
        val id: String,
        val text: CharSequence,
        val locale: Locale,
        val gender: VoiceGender = VoiceGender.ANY,
        /** A voice the user chose ([VoiceRef], as stored); null: the engine's choice. */
        val voice: VoiceRef? = null,
        /** Alarms and reminders: prefer a voice that starts at once. */
        val fastStart: Boolean = false,
        /** With QVoice: no first sound within this time -> the system engine says it. Null: wait. */
        val startTimeoutMs: Long? = null,
        val flush: Boolean = false,
        val file: File? = null,
        /** Speech rate and pitch, 1 = normal. */
        val rate: Float = 1f,
        val pitch: Float = 1f,
        val callback: Callback? = null,
    )

    /** A voice for a settings list. Store [ref] (its toString()) and pass it back as [Request.voice]. */
    class VoiceOption(
        val ref: VoiceRef,
        val label: String,
        val locale: Locale,
        val gender: VoiceGender,
        /** Starts at once; false for QVoice's large voices (Kokoro, Supertonic). */
        val fast: Boolean,
    ) {
        val engine: SpeechRouting.Engine get() = ref.engine
    }

    private inner class Engine(val kind: SpeechRouting.Engine) {
        var tts: TextToSpeech? = null
        var ready = false
        var failed = false
        var failure: FallbackReason? = null
        private var failedAt = 0L
        private var epoch = 0L
        private var softExpired = false
        private var softTimer: Runnable? = null
        private var hardTimer: Runnable? = null
        private val waiting = ArrayList<(TextToSpeech?) -> Unit>()

        /** One thread for this connection's calls, so they reach the engine in the order they were made. */
        private var calls: ExecutorService? = null

        /** Runs [call] on the engine's thread without waiting for it. */
        fun tell(call: (TextToSpeech) -> Unit) {
            val engine = tts ?: return
            calls?.execute {
                try { call(engine) } catch (e: Exception) { android.util.Log.w("RinisoSpeech", "Engine call failed", e) }
            }
        }

        /**
         * Runs [call] on the engine's thread and [then] on the main thread:
         * at once when the answer is there within [CALL_WAIT_MS], else when it
         * comes. A connection closed meanwhile gives no answer any more, except
         * with [giveUpMs]: [then] is called by that time, with a failure.
         */
        fun <T : Any> ask(giveUpMs: Long? = null, call: (TextToSpeech) -> T, then: (Result<T>) -> Unit) {
            val engine = tts
            val thread = calls
            if (engine == null || thread == null) return then(Result.failure(IllegalStateException("Engine closed")))
            val connection = epoch
            val task = FutureTask { call(engine) }
            thread.execute(task)
            answerOf(task)?.let { return then(it) }
            var answered = false
            fun once(result: Result<T>) {
                if (answered) return
                answered = true
                then(result)
            }
            // Behind the call on the same thread, so its answer is there by then.
            thread.execute {
                val late = answerOf(task) ?: return@execute
                main.post { if (epoch == connection) once(late) }
            }
            giveUpMs?.let { main.postDelayed({ once(Result.failure(TimeoutException())) }, it) }
        }

        /** Runs [call] behind the calls already made; null when it failed or isn't back within [CALL_WAIT_MS]. */
        fun <T : Any> within(call: (TextToSpeech) -> T): T? {
            val engine = tts ?: return null
            val task = FutureTask { call(engine) }
            calls?.execute(task) ?: return null
            return answerOf(task)?.getOrNull()
        }

        /** The task's result, or null when it takes longer than [CALL_WAIT_MS]. */
        private fun <T : Any> answerOf(task: FutureTask<T>): Result<T>? = try {
            Result.success(task.get(CALL_WAIT_MS, TimeUnit.MILLISECONDS))
        } catch (e: TimeoutException) {
            null
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        } catch (e: ExecutionException) {
            android.util.Log.w("RinisoSpeech", "Engine call failed", e)
            Result.failure(e.cause ?: e)
        }

        /** Runs [action] with the started engine, or null when unavailable. */
        fun use(action: (TextToSpeech?) -> Unit) {
            if (failed && SystemClock.elapsedRealtime() - failedAt >= RETRY_AFTER_MS) shutdown()
            if (failed) return action(null)
            if (ready) return action(tts)
            // The first QVoice deadline releases all current and future waiters,
            // but permits a slow engine to become ready before the hard deadline.
            if (softExpired) return action(null)
            waiting += action
            if (tts == null) start()
        }

        private fun ownsStart(attempt: Long) = epoch == attempt && !ready && !failed

        private fun start() {
            val attempt = ++epoch
            val listener = TextToSpeech.OnInitListener { status ->
                main.post {
                    if (!ownsStart(attempt)) return@post
                    if (tts == null) return@post
                    if (status != TextToSpeech.SUCCESS) return@post fail(attempt, FallbackReason.QVOICE_FAILED_TO_START)
                    ask(call = { engine -> safeVoices(engine) }) { voices ->
                        if (ownsStart(attempt)) started(attempt, voices.getOrDefault(emptyList()))
                    }
                }
            }
            calls = Executors.newSingleThreadExecutor { task -> Thread(task, "RinisoSpeech $kind").apply { isDaemon = true } }
            try {
                tts = if (kind == SpeechRouting.Engine.QVOICE) TextToSpeech(app, listener, QVoice.PACKAGE) else TextToSpeech(app, listener)
            } catch (e: Exception) {
                fail(attempt, FallbackReason.QVOICE_FAILED_TO_START)
                return
            }
            val softMs = initTimeoutMs.coerceAtLeast(0L)
            if (kind == SpeechRouting.Engine.QVOICE) {
                softTimer = Runnable {
                    if (ownsStart(attempt)) {
                        softExpired = true
                        flushWith(attempt, null)
                    }
                }.also { main.postDelayed(it, softMs) }
            }
            val hardMs = if (kind == SpeechRouting.Engine.QVOICE) maxOf(softMs, QVOICE_HARD_INIT_TIMEOUT_MS) else SYSTEM_INIT_TIMEOUT_MS
            hardTimer = Runnable {
                if (ownsStart(attempt)) fail(attempt, if (kind == SpeechRouting.Engine.QVOICE) FallbackReason.QVOICE_SLOW_TO_START else FallbackReason.QVOICE_FAILED_TO_START)
            }.also { main.postDelayed(it, hardMs) }
        }

        private fun started(attempt: Long, voices: List<SpeechRouting.VoiceInfo>) {
            val engine = tts ?: return
            if (kind == SpeechRouting.Engine.QVOICE && !SpeechRouting.isQVoice(voices)) {
                return fail(attempt, FallbackReason.QVOICE_REPLACED_BY_ANDROID)
            }
            try {
                // Neither asks the engine's process anything.
                if (engine.setOnUtteranceProgressListener(progress) != TextToSpeech.SUCCESS) {
                    return fail(attempt, FallbackReason.QVOICE_FAILED_TO_START)
                }
                audioAttributes?.let { engine.setAudioAttributes(it) }
            } catch (e: Exception) {
                return fail(attempt, FallbackReason.QVOICE_FAILED_TO_START)
            }
            ready = true
            cancelTimers()
            flushWith(attempt, engine)
        }

        private fun cancelTimers() {
            softTimer?.let { main.removeCallbacks(it) }
            hardTimer?.let { main.removeCallbacks(it) }
            softTimer = null
            hardTimer = null
        }

        private fun closeEngine() {
            // Behind any call still under way: when a frozen engine wakes up, a
            // late "speak" is followed at once by the shutdown that ends it.
            within { it.shutdown() }
            tts = null
            calls?.shutdown()
            calls = null
        }

        private fun fail(attempt: Long, reason: FallbackReason) {
            if (!ownsStart(attempt)) return
            failed = true
            failure = reason
            failedAt = SystemClock.elapsedRealtime()
            cancelTimers()
            closeEngine()
            flushWith(attempt, null)
        }

        private fun flushWith(attempt: Long, engine: TextToSpeech?) {
            val now = ArrayList(waiting)
            waiting.clear()
            for (action in now) {
                if (attempt != epoch) break // a callback may have shut us down
                try { action(engine) } catch (e: Exception) {
                    android.util.Log.w("RinisoSpeech", "Engine waiter failed", e)
                }
            }
        }

        /**
         * Gives up on a started engine that stopped answering. QVoice then
         * rests for [RETRY_AFTER_MS], so the requests behind this one don't
         * each wait for the watchdog. The system engine has nothing to fall
         * back to: it is only disconnected, and the next request tries afresh.
         */
        fun abandon() {
            shutdown()
            if (kind != SpeechRouting.Engine.QVOICE) return
            failed = true
            failure = FallbackReason.QVOICE_STALLED
            failedAt = SystemClock.elapsedRealtime()
        }

        fun shutdown() {
            ++epoch // invalidate queued init callbacks and any old timer
            cancelTimers()
            waiting.clear()
            ready = false
            failed = false
            failure = null
            softExpired = false
            closeEngine()
        }
    }

    private val qvoice = Engine(SpeechRouting.Engine.QVOICE)
    private val system = Engine(SpeechRouting.Engine.SYSTEM)

    private fun engineOf(kind: SpeechRouting.Engine) = if (kind == SpeechRouting.Engine.QVOICE) qvoice else system

    private class Work(val request: Request) {
        var engine: Engine? = null

        /** The attempt that counts; null once it is over. Also read on the engine's thread. */
        @Volatile var key: String? = null
        var started = false
        var timer: Runnable? = null
        var watchdog: Runnable? = null
        var staging: File? = null
    }
    private val queue = ArrayDeque<Request>()
    private var active: Work? = null
    private var counter = 0L
    private var pumping = false
    private var stopping = false

    fun speak(request: Request) {
        if (request.flush) stop()
        queue.addLast(request)
        pump()
    }

    private fun pump() {
        if (pumping || stopping) return
        pumping = true
        try {
            while (active == null && queue.isNotEmpty()) {
                val work = Work(queue.removeFirst())
                active = work
                try {
                    val wanted = SpeechRouting.engineFor(choice(), QVoice.isInstalled(app), null, work.request.voice?.engine)
                    route(work, engineOf(wanted))
                } catch (e: Exception) {
                    android.util.Log.w("RinisoSpeech", "Request routing failed", e)
                    if (active === work) finish(work, false)
                }
            }
        } finally { pumping = false }
    }

    private inline fun notifyClient(action: () -> Unit) {
        try { action() } catch (e: Exception) {
            android.util.Log.w("RinisoSpeech", "Client callback failed", e)
        }
    }

    private fun route(work: Work, engine: Engine) {
        if (active !== work) return
        work.engine = engine
        engine.use { tts ->
            if (active !== work || work.engine !== engine) return@use
            if (tts == null) return@use failWork(work, engine.failure ?: FallbackReason.QVOICE_SLOW_TO_START)
            try {
                dispatch(work, engine)
            } catch (e: Exception) {
                // The engine wasn't asked yet: no place for the file, for example.
                android.util.Log.w("RinisoSpeech", "Speech dispatch failed", e)
                if (active === work && work.engine === engine) failWork(work, FallbackReason.QVOICE_REFUSED)
            }
        }
    }

    /** Starts the engines a [locale] needs now, so the first word later comes at once (alarms: call when the alarm fires, before building the text). */
    fun warmUp(locale: Locale) {
        // setLanguage makes an engine load that language's voice.
        system.use { if (active == null) system.tell { it.setLanguage(locale) } }
        if (SpeechRouting.engineFor(choice(), QVoice.isInstalled(app), null) == SpeechRouting.Engine.QVOICE) {
            qvoice.use { if (active == null) qvoice.tell { if (hasLanguage(it, locale)) it.setLanguage(locale) } }
        }
    }

    /**
     * The voices a settings screen can offer: the phone engine's and, when
     * QVoice is installed, QVoice's, for [locale]'s language or (null) every
     * language. Installed, offline voices only; QVoice's first. Whatever the
     * user's EngineChoice: the list is where they choose.
     */
    fun voices(locale: Locale?, onResult: (List<VoiceOption>) -> Unit) {
        fun options(kind: SpeechRouting.Engine, engine: TextToSpeech): List<VoiceOption> =
            engine.voices.orEmpty().filter { v ->
                val info = v.toInfo()
                !info.requiresNetwork && !info.notInstalled &&
                    (locale == null || info.language.equals(locale.language, ignoreCase = true))
            }.map { v ->
                val info = v.toInfo()
                VoiceOption(
                    ref = VoiceRef(kind, v.name),
                    label = if (kind == SpeechRouting.Engine.QVOICE) SpeechRouting.labelOf(v.name) else v.name,
                    locale = v.locale,
                    gender = SpeechRouting.genderOf(info),
                    fast = SpeechRouting.isFast(info),
                )
            }.sortedWith(compareBy({ it.locale.toLanguageTag() }, { it.label }))

        query(system, emptyList(), { options(SpeechRouting.Engine.SYSTEM, it) }) { systemList ->
            if (!QVoice.isInstalled(app)) return@query onResult(systemList)
            query(qvoice, emptyList(), { options(SpeechRouting.Engine.QVOICE, it) }) { onResult(it + systemList) }
        }
    }

    /**
     * Which engines have a voice for [locale]'s language, for text users
     * write in any language (a cue in Swahili): when neither has, the app can
     * say so and offer QVoice.openVoiceLibrary(context, locale) (or Android's
     * own "install voice data") instead of failing silently at alarm time.
     */
    fun canSpeak(locale: Locale, onResult: (qvoice: Boolean, system: Boolean) -> Unit) {
        query(system, false, { hasLanguage(it, locale) }) { onSystem ->
            if (!QVoice.isInstalled(app)) return@query onResult(false, onSystem)
            query(qvoice, false, { hasLanguage(it, locale) }) { onResult(it, onSystem) }
        }
    }

    /** Asks [engine] once it has started; [none] when it can't start, fails or doesn't answer. */
    private fun <T : Any> query(engine: Engine, none: T, call: (TextToSpeech) -> T, onResult: (T) -> Unit) {
        engine.use { tts ->
            if (tts == null) onResult(none)
            else engine.ask(QUERY_TIMEOUT_MS, call) { onResult(it.getOrDefault(none)) }
        }
    }

    /** Stops everything being said or queued, on both engines. */
    fun stop() {
        stopping = true
        try {
            queue.clear()
            val old = active
            active = null
            old?.let { clearAttempt(it, deleteStaging = false) }
            stopSafely(qvoice)
            stopSafely(system)
            old?.let { discardStaging(it) }
        } finally { stopping = false }
    }

    fun shutdown() {
        stop()
        main.removeCallbacksAndMessages(null)
        qvoice.shutdown()
        system.shutdown()
    }

    private fun stopSafely(engine: Engine): Boolean {
        if (engine.tts == null || !engine.ready) return true
        if (engine.within { it.stop() } == TextToSpeech.SUCCESS) return true
        engine.shutdown()
        return false
    }

    private fun discardStaging(work: Work) {
        val file = work.staging
        work.staging = null
        try { file?.delete() } catch (e: Exception) {
            android.util.Log.w("RinisoSpeech", "Staging cleanup failed", e)
        }
    }

    private fun clearAttempt(work: Work, deleteStaging: Boolean = true) {
        work.timer?.let { main.removeCallbacks(it) }
        work.timer = null
        work.watchdog?.let { main.removeCallbacks(it) }
        work.watchdog = null
        work.key = null
        work.started = false
        if (deleteStaging) discardStaging(work)
    }

    private enum class Sent { QUEUED, REFUSED, NO_LANGUAGE }

    private fun dispatch(work: Work, engine: Engine) {
        val request = work.request
        val file = request.file
        if (file != null) {
            val parent = file.absoluteFile.parentFile ?: throw IllegalArgumentException("No output directory")
            work.staging = File.createTempFile(".riniso-speech-", ".wav", parent)
        }
        val staging = work.staging
        val key = "rs${++counter}"
        work.key = key
        // The clocks start before the engine is asked anything: it may never answer.
        // Before the first sound only the fixed wait counts for speech; a file
        // may be reported as started only when it is done, so its text counts too.
        watch(work, key, if (file != null) needed(request, 0) else 0L)
        if (engine === qvoice && file == null) {
            request.startTimeoutMs?.let { ms ->
                work.timer = Runnable {
                    if (active === work && work.key == key && !work.started) failWork(work, FallbackReason.QVOICE_NO_SOUND_IN_TIME, stopEngine = true)
                }.also { main.postDelayed(it, ms.coerceAtLeast(0L)) }
            }
        }
        val asked = AtomicBoolean()
        engine.ask(call = { tts -> send(tts, work, key, engine.kind, staging, asked) }) { answer ->
            if (active !== work || work.key != key) return@ask
            when (answer.getOrNull()) {
                Sent.QUEUED -> Unit
                Sent.NO_LANGUAGE -> {
                    clearAttempt(work)
                    route(work, system)
                }
                Sent.REFUSED -> failWork(work, FallbackReason.QVOICE_REFUSED)
                null -> failWork(work, FallbackReason.QVOICE_REFUSED, stopEngine = asked.get())
            }
        }
    }

    /** On the engine's thread, where every call may take as long as the engine likes. [asked]: it got the text. */
    private fun send(tts: TextToSpeech, work: Work, key: String, kind: SpeechRouting.Engine, staging: File?, asked: AtomicBoolean): Sent {
        val request = work.request
        val ownVoice = request.voice?.engine == SpeechRouting.Engine.QVOICE
        if (kind == SpeechRouting.Engine.QVOICE && !ownVoice && !hasLanguage(tts, request.locale)) return Sent.NO_LANGUAGE
        configure(tts, request, kind)
        // An engine that hung until now may be long past its turn: the other one
        // has said the text, and the file it would write is deleted.
        if (work.key != key) return Sent.REFUSED
        asked.set(true)
        val result = if (staging != null) tts.synthesizeToFile(request.text, Bundle(), staging, key)
            else tts.speak(request.text, TextToSpeech.QUEUE_ADD, Bundle(), key)
        return if (result == TextToSpeech.SUCCESS) Sent.QUEUED else Sent.REFUSED
    }

    /** (Re)starts the watchdog of the attempt [key]: [stallTimeoutMs] on top of [expectedMs]. */
    private fun watch(work: Work, key: String, expectedMs: Long) {
        work.watchdog?.let { main.removeCallbacks(it) }
        work.watchdog = Runnable {
            if (active !== work || work.key != key) return@Runnable
            val engine = work.engine
            android.util.Log.w("RinisoSpeech", "${engine?.kind} stopped answering")
            // Its callbacks are no longer ours before anything else can happen.
            work.key = null
            engine?.let { stopSafely(it); it.abandon() }
            failWork(work, FallbackReason.QVOICE_STALLED)
        }.also { main.postDelayed(it, stallTimeoutMs.coerceAtLeast(0L) + expectedMs) }
    }

    /**
     * The time [request]'s text from character [from] on could need, on the
     * slowest voice. A digit or a Chinese, Japanese or Korean character is a
     * word of its own, about four letters long.
     */
    private fun needed(request: Request, from: Int): Long {
        var letters = 0L
        for (i in from.coerceIn(0, request.text.length) until request.text.length) {
            letters += if (request.text[i].isDigit() || request.text[i] >= '\u2E80') 4 else 1
        }
        return (letters * MS_PER_LETTER / request.rate.coerceIn(0.1f, 1f)).toLong()
    }

    private fun failWork(work: Work, reason: FallbackReason, stopEngine: Boolean = false) {
        if (active !== work) return
        val engine = work.engine
        clearAttempt(work, deleteStaging = false)
        // If it can't be stopped, stopSafely disconnects it instead; the system
        // engine still speaks: overlapping is better than a silent alarm.
        if (stopEngine && engine != null) stopSafely(engine)
        discardStaging(work)
        if (engine === qvoice) {
            notifyClient { work.request.callback?.onFallback(work.request.id, reason) }
            if (active === work) route(work, system)
        } else finish(work, false)
    }

    private fun finish(work: Work, success: Boolean) {
        if (active !== work) return
        clearAttempt(work)
        val engine = work.engine
        notifyClient {
            if (success && engine != null) work.request.callback?.onDone(work.request.id, engine.kind)
            else work.request.callback?.onError(work.request.id)
        }
        if (active === work) active = null
        pump()
    }

    private fun publishFile(work: Work): Boolean {
        val target = work.request.file ?: return true
        val staged = work.staging ?: return false
        return try {
            if (!staged.isFile || staged.length() == 0L || Build.VERSION.SDK_INT < 26) return false
            Files.move(staged.toPath(), target.absoluteFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            work.staging = null
            true
        } catch (e: Exception) {
            android.util.Log.w("RinisoSpeech", "Audio publication failed", e)
            false
        }
    }

    /** Voice (chosen, by gender, by speed need) or the engine's default for the language; rate; pitch. */
    private fun configure(tts: TextToSpeech, request: Request, kind: SpeechRouting.Engine) {
        // setLanguage on every request: it also brings back the engine's
        // default voice after a setVoice, and picks up a default the user
        // changed in QVoice meanwhile (TextToSpeech caches the voice name).
        val languageResult = tts.setLanguage(request.locale)
        val voices = safeVoices(tts)
        val name = SpeechRouting.pickVoice(
            voices = voices,
            language = request.locale.language,
            country = request.locale.country,
            gender = request.gender,
            // A chosen voice counts only on its own engine (after a fallback,
            // the system engine uses its default for the language).
            preferredName = request.voice?.takeIf { it.engine == kind }?.name,
            engineDefaultName = try { tts.voice?.name } catch (e: Exception) { null },
            fastStart = request.fastStart && kind == SpeechRouting.Engine.QVOICE,
        )
        val selected = if (name != null) tts.voices?.firstOrNull { it.name == name } else null
        if (selected != null) check(tts.setVoice(selected) == TextToSpeech.SUCCESS) { "Voice rejected" }
        else check(languageResult >= TextToSpeech.LANG_AVAILABLE) { "Language unavailable" }
        check(tts.setSpeechRate(request.rate) == TextToSpeech.SUCCESS) { "Rate rejected" }
        check(tts.setPitch(request.pitch) == TextToSpeech.SUCCESS) { "Pitch rejected" }
    }

    private fun hasLanguage(tts: TextToSpeech, locale: Locale): Boolean =
        tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE

    /** Some engines throw or return null from getVoices(). */
    private fun safeVoices(tts: TextToSpeech): List<SpeechRouting.VoiceInfo> = try {
        tts.voices.orEmpty().map { it.toInfo() }
    } catch (e: Exception) {
        emptyList()
    }

    private fun Voice.toInfo() = SpeechRouting.VoiceInfo(
        name = name,
        language = locale?.language.orEmpty(),
        country = locale?.country.orEmpty(),
        features = features.orEmpty(),
        latency = latency,
        requiresNetwork = isNetworkConnectionRequired,
        notInstalled = TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in features.orEmpty(),
    )

    private fun owned(key: String): Work? = active?.takeIf { it.key == key }

    private val progress = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) {
            main.post {
                val work = owned(utteranceId) ?: return@post
                if (work.started) return@post
                work.started = true
                work.timer?.let { main.removeCallbacks(it) }
                work.timer = null
                watch(work, utteranceId, needed(work.request, 0))
                val engine = work.engine ?: return@post
                notifyClient { work.request.callback?.onStart(work.request.id, engine.kind) }
            }
        }
        override fun onRangeStart(utteranceId: String, start: Int, end: Int, frame: Int) {
            main.post {
                val work = owned(utteranceId) ?: return@post
                // It is alive: from here only the rest of the text counts.
                watch(work, utteranceId, needed(work.request, start))
                val engine = work.engine ?: return@post
                notifyClient { work.request.callback?.onRange(work.request.id, start, end, engine.kind) }
            }
        }
        override fun onDone(utteranceId: String) {
            main.post {
                val work = owned(utteranceId) ?: return@post
                finish(work, publishFile(work))
            }
        }
        override fun onError(utteranceId: String, errorCode: Int) {
            main.post { owned(utteranceId)?.let { failWork(it, FallbackReason.QVOICE_REFUSED) } }
        }
        @Deprecated("Android calls onError(String, Int) on API 21+")
        override fun onError(utteranceId: String) {
            main.post { owned(utteranceId)?.let { failWork(it, FallbackReason.QVOICE_REFUSED) } }
        }
        override fun onStop(utteranceId: String, interrupted: Boolean) {
            main.post { owned(utteranceId)?.let { finish(it, false) } }
        }
    }
}
