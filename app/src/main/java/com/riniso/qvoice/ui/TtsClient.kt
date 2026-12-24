package com.riniso.qvoice.ui

import android.content.Context
import android.os.Bundle
import android.media.AudioAttributes
import com.riniso.qvoice.service.QVoiceTtsService
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.concurrent.atomic.AtomicInteger

/**
 * QVoice's UI talking to QVoice's engine through the public TextToSpeech API,
 * bound by package name — exactly the path a sister app takes. So "Try it"
 * exercises the real service (voice negotiation, streaming, stop), not an
 * in-process shortcut. This class is also the seed of the small helper the
 * sister apps will get.
 *
 * Callbacks arrive on binder threads.
 */
class TtsClient(context: Context, private val events: Events) {

    interface Events {
        fun onReady(success: Boolean)
        fun onStart(utteranceId: String)
        fun onDone(utteranceId: String)
        fun onError(utteranceId: String, errorCode: Int)
        fun onStopped(utteranceId: String)
    }

    private val counter = AtomicInteger()

    @Volatile
    var isReady: Boolean = false
        private set

    // The init listener can fire synchronously from inside this constructor
    // when binding fails, before `tts` is assigned — so it must not touch `tts`.
    private val tts: TextToSpeech = TextToSpeech(
        context.applicationContext,
        { status ->
            isReady = status == TextToSpeech.SUCCESS
            events.onReady(isReady)
        },
        context.packageName,
    )

    init {
        tts.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    events.onStart(utteranceId.orEmpty())
                }

                override fun onDone(utteranceId: String?) {
                    events.onDone(utteranceId.orEmpty())
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    events.onError(utteranceId.orEmpty(), TextToSpeech.ERROR)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    events.onError(utteranceId.orEmpty(), errorCode)
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    events.onStopped(utteranceId.orEmpty())
                }
            },
        )
    }

    /**
     * Speaks [text] with the framework voice named [voiceName] (or the
     * engine's default for the current language when null).
     * @return the utterance id, or null if the request was rejected.
     */
    fun speak(text: String, voiceName: String?, rate: Float, pitch: Float): String? {
        if (!isReady) return null
        if (voiceName != null) {
            val voice = runCatching { tts.voices }.getOrNull()?.firstOrNull { it.name == voiceName }
            if (voice != null) tts.setVoice(voice)
        }
        tts.setSpeechRate(rate)
        tts.setPitch(pitch)
        val id = "qv-${counter.incrementAndGet()}"
        return if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), id) == TextToSpeech.SUCCESS) id else null
    }

    /**
     * Says [text] in [languageTag]'s default QVoice voice (null: the phone's
     * language, else English): the Pronunciation screen's "Listen" (D-066).
     * Goes through the engine like any app, so saved corrections apply.
     */
    fun speakIn(text: String, languageTag: String?): String? {
        if (!isReady) return null
        // Set every time: the language of the last "Listen" would otherwise stay.
        val locale = languageTag?.let(java.util.Locale::forLanguageTag) ?: java.util.Locale.getDefault()
        if (tts.setLanguage(locale) < TextToSpeech.LANG_AVAILABLE && languageTag == null) tts.setLanguage(java.util.Locale.ENGLISH)
        tts.setSpeechRate(1f)
        tts.setPitch(1f)
        val id = "qv-${counter.incrementAndGet()}"
        return if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), id) == TextToSpeech.SUCCESS) id else null
    }

    /** Preview only: never silently use the previous voice after a failed selection. */
    internal fun speakPreview(choice: PreviewChoice, id: String, packageName: String): Boolean {
        if (!isReady) return false
        val voice = tts.voices?.firstOrNull { it.name == choice.name && !it.isNetworkConnectionRequired &&
            it.features.contains(packageName + QVoiceTtsService.PREVIEW_FEATURE_SUFFIX) &&
            it.locale.toLanguageTag().equals(choice.languageTag, ignoreCase = true) }
            ?: return false
        if (tts.setVoice(voice) != TextToSpeech.SUCCESS || tts.voice?.name != choice.name) return false
        if (tts.setSpeechRate(1f) != TextToSpeech.SUCCESS || tts.setPitch(1f) != TextToSpeech.SUCCESS) return false
        if (tts.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()) != TextToSpeech.SUCCESS) return false
        val params = Bundle().apply {
            putString(packageName + QVoiceTtsService.PARAM_PREVIEW_NAME_SUFFIX, choice.name)
            putInt(packageName + QVoiceTtsService.PARAM_PREVIEW_VERSION_SUFFIX, choice.version)
        }
        return tts.speak(choice.sample, TextToSpeech.QUEUE_FLUSH, params, id) == TextToSpeech.SUCCESS
    }

    fun stop() {
        if (isReady) tts.stop()
    }

    /** Package name of the phone's preferred TTS engine, as the user set it in Settings. */
    fun defaultEngine(): String? = runCatching { tts.defaultEngine }.getOrNull()

    fun shutdown() {
        runCatching { tts.stop() }
        runCatching { tts.shutdown() }
    }
}
