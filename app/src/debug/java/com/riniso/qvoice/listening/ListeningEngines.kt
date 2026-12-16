package com.riniso.qvoice.listening

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * One text-to-speech engine for the listening test, opened through the public
 * API exactly as any app would (so QVoice is heard as apps hear it).
 * Debug builds only (D-065).
 */
class ListeningEngine private constructor(val packageName: String, private val tts: TextToSpeech) {

    private val pending = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) {}
            override fun onDone(utteranceId: String) { pending.remove(utteranceId)?.complete(true) }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) { pending.remove(utteranceId)?.complete(false) }
            override fun onError(utteranceId: String, errorCode: Int) { pending.remove(utteranceId)?.complete(false) }
        })
    }

    /** Installed, offline voices of [language], best first (the engine's default for the language leads). */
    fun voices(language: String): List<Voice> {
        val all = runCatching { tts.voices }.getOrNull().orEmpty()
        val default = runCatching { tts.defaultVoice }.getOrNull()
        return all.filter {
            it.locale.language == language && !it.isNetworkConnectionRequired &&
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features
        }.sortedWith(compareBy({ it.name != default?.name }, { it.name }))
    }

    /** Engines installed on the phone (package names), from Android. */
    fun engines(): List<TextToSpeech.EngineInfo> = runCatching { tts.engines }.getOrNull().orEmpty()

    /** Renders [text] with [voice] into [file] (WAV). False on any failure or after [timeoutMs]. */
    suspend fun record(text: String, voice: Voice, file: File, timeoutMs: Long = 120_000): Boolean {
        file.parentFile?.mkdirs()
        file.delete()
        if (tts.setVoice(voice) != TextToSpeech.SUCCESS) return false
        val id = "lt-${file.name}-${System.nanoTime()}"
        val done = CompletableDeferred<Boolean>()
        pending[id] = done
        if (tts.synthesizeToFile(text, Bundle(), file, id) != TextToSpeech.SUCCESS) {
            pending.remove(id)
            return false
        }
        val ok = withTimeoutOrNull(timeoutMs) { done.await() } ?: false
        if (!ok) {
            pending.remove(id)
            tts.stop()
        }
        return ok && file.length() > 44
    }

    fun close() {
        runCatching { tts.stop() }
        runCatching { tts.shutdown() }
    }

    companion object {
        const val GOOGLE = "com.google.android.tts"
        val TAMIL: Locale = Locale.forLanguageTag("ta-IN")

        /**
         * Opens [engine], or null if it doesn't start within 10 s. Android
         * binds another engine without saying so when the one asked for is
         * missing, so callers check [engines] for the package first.
         */
        suspend fun open(context: Context, engine: String): ListeningEngine? {
            val ready = CompletableDeferred<Boolean>()
            val tts = TextToSpeech(context.applicationContext, { status -> ready.complete(status == TextToSpeech.SUCCESS) }, engine)
            val ok = withTimeoutOrNull(10_000) { ready.await() } ?: false
            if (!ok) {
                tts.shutdown()
                return null
            }
            tts.setLanguage(TAMIL)
            return ListeningEngine(engine, tts)
        }
    }
}

/** Plays a recording at matched loudness ([ListeningTest.gainFor]). One sound at a time. */
class ListeningPlayer {
    private var track: AudioTrack? = null

    suspend fun play(file: File) {
        stop()
        val pcm = withContext(Dispatchers.IO) { ListeningTest.readWav(file.readBytes()) } ?: return
        val gain = ListeningTest.gainFor(pcm.samples)
        val out = ShortArray(pcm.samples.size) { i ->
            (pcm.samples[i] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
            )
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(pcm.sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(maxOf(out.size * 2, 2))
            .build()
        t.write(out, 0, out.size)
        t.play()
        track = t
    }

    fun stop() {
        track?.let {
            runCatching { it.stop() }
            it.release()
        }
        track = null
    }
}
