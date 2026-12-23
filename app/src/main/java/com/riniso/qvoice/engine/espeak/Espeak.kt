package com.riniso.qvoice.engine.espeak

import com.riniso.qvoice.engine.indic.EnglishPronouncer
import java.io.File
import java.util.Locale

/**
 * QVoice's eSpeak NG synthesizer (roadmap L5, D-070): the native library,
 * started once per process on first use, with every call serialized because
 * eSpeak NG keeps global state.
 *
 * [prepareData] makes sure the eSpeak NG data is on disk (BundledVoices
 * unpacks the APK's copy, the one the Piper and Kokoro voices already share)
 * and returns the folder that contains `espeak-ng-data`.
 */
class Espeak(private val prepareData: () -> File) {

    /** What the started library reports. */
    data class Ready(val version: String, val sampleRate: Int, val voices: List<EspeakVoice>)

    class UnavailableException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private val lock = Any()
    @Volatile private var ready: Ready? = null
    // A library that isn't in the APK stays missing; a data problem (storage
    // full while unpacking) may clear up, so only the former is remembered.
    private var missingLibrary: Throwable? = null

    /** Starts eSpeak NG if needed. Blocks (unpacks data, loads the library); call off the main thread. */
    fun ready(): Ready = synchronized(lock) {
        ready?.let { return it }
        missingLibrary?.let { throw UnavailableException("libqvoice-espeak.so is not in this build", it) }
        try {
            EspeakNative.load()
        } catch (e: UnsatisfiedLinkError) {
            missingLibrary = e
            throw UnavailableException("libqvoice-espeak.so is not in this build", e)
        }
        val parent = prepareData()
        val rate = EspeakNative.nativeInit(parent.absolutePath)
        if (rate <= 0) throw UnavailableException("eSpeak NG could not read its data in ${parent.path} (error $rate)")
        Ready(EspeakNative.nativeVersion(), rate, EspeakVoices.parse(EspeakNative.nativeVoices())).also { ready = it }
    }

    /**
     * Speaks [text] with eSpeak NG's [voice] (an identifier such as "gmq/is")
     * at [wordsPerMinute]: 16-bit mono samples at [Ready.sampleRate], empty if
     * [cancel] stopped it. Voice and rate are set on every call: eSpeak NG
     * keeps them globally, and another Basic voice may have spoken since.
     */
    fun synthesize(voice: String, text: String, wordsPerMinute: Int = NORMAL_RATE): ShortArray = synchronized(lock) {
        ready()
        if (!EspeakNative.nativeSetVoice(voice)) throw UnavailableException("eSpeak NG has no voice '$voice'")
        EspeakNative.nativeSetParameter(PARAMETER_RATE, wordsPerMinute.coerceIn(MIN_RATE, MAX_RATE))
        EspeakNative.nativeSynth(text.toByteArray(Charsets.UTF_8))
            ?: throw UnavailableException("eSpeak NG could not speak this text")
    }

    /**
     * How [word] sounds, in IPA, for an Indian voice that meets English
     * (D-071). Null when eSpeak NG can't start or has nothing: never an
     * exception, the voice then just skips the word.
     */
    fun ipa(word: String, accent: EnglishPronouncer.Accent): String? = synchronized(lock) {
        try {
            ready()
            if (!EspeakNative.nativeSetVoice(accent.voice)) null
            else EspeakNative.nativePhonemes(word.toByteArray(Charsets.UTF_8))?.trim()?.ifEmpty { null }
        } catch (e: UnavailableException) {
            null
        } catch (e: java.io.IOException) {
            // The data couldn't be unpacked (storage full).
            null
        }
    }

    companion object {
        /** espeak_PARAMETER espeakRATE, in words per minute; eSpeak NG's own limits and default. */
        const val PARAMETER_RATE = 1
        const val NORMAL_RATE = 175
        const val MIN_RATE = 80
        const val MAX_RATE = 450
    }

    /** Stops a running [synthesize] early; safe from any thread. */
    fun cancel() {
        if (ready != null) EspeakNative.nativeCancel()
    }

    /**
     * One line for the debug build's About screen (slice 47): proves on a
     * phone that the library loads, reads its data and speaks.
     */
    fun selfCheck(): String = try {
        val r = ready()
        val samples = synthesize("gmw/en", "QVoice basic voice check.")
        "eSpeak NG ${r.version} · ${r.voices.size} voices · test ${String.format(Locale.ROOT, "%.1f", samples.size / r.sampleRate.toDouble())} s"
    } catch (e: Exception) {
        "eSpeak NG not working: ${e.message}"
    }
}
