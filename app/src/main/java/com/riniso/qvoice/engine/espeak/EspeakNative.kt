package com.riniso.qvoice.engine.espeak

/**
 * JNI binding to QVoice's own build of eSpeak NG's synthesizer,
 * libqvoice-espeak.so (app/src/main/cpp, roadmap L5, D-070).
 *
 * eSpeak NG keeps global state and is not thread-safe: every call goes
 * through [Espeak], which serializes them. Only [nativeCancel] may be called
 * from another thread, to stop a running [nativeSynth].
 */
internal object EspeakNative {

    /** Loads the library; throws [UnsatisfiedLinkError] when it isn't in the APK for this ABI. */
    fun load() = System.loadLibrary("qvoice-espeak")

    /**
     * Reads the eSpeak NG data in `<dataParent>/espeak-ng-data`. Returns the
     * sample rate (22,050), or a negative eSpeak error. Call once per process.
     */
    @JvmStatic external fun nativeInit(dataParent: String): Int

    @JvmStatic external fun nativeVersion(): String

    /** One line per voice, as parsed by [EspeakVoices.parse]. */
    @JvmStatic external fun nativeVoices(): Array<String>

    /** By eSpeak NG's voice identifier ("gmq/is") or language ("is"). */
    @JvmStatic external fun nativeSetVoice(name: String): Boolean

    /** An `espeak_PARAMETER` (1 rate in words per minute, 3 pitch 0-100) and its value. */
    @JvmStatic external fun nativeSetParameter(parameter: Int, value: Int): Boolean

    /**
     * Speaks [utf8] with the current voice: 16-bit mono samples, an empty
     * array if [nativeCancel] stopped it, null on an eSpeak or memory error.
     */
    @JvmStatic external fun nativeSynth(utf8: ByteArray): ShortArray?

    @JvmStatic external fun nativeCancel()

    /** [utf8]'s pronunciation in the current voice, in IPA ("mˈiːɾɪŋ"); null on a memory error. */
    @JvmStatic external fun nativePhonemes(utf8: ByteArray): String?
}
