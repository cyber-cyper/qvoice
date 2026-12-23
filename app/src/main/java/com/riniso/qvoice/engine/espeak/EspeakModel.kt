package com.riniso.qvoice.engine.espeak

import com.riniso.qvoice.engine.EngineLoadException
import com.riniso.qvoice.engine.SpeechAudioChunk
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.engine.TextChunker
import com.riniso.qvoice.voices.InstalledVoice
import java.io.File
import kotlin.math.roundToInt

/**
 * A Basic voice (D-070): eSpeak NG's synthesizer speaking one of its voices.
 * Loaded and released by EngineHost like every model, so the engine lock and
 * the voice list's rules apply unchanged; "loading" only checks the library
 * starts and names the voice, since eSpeak NG keeps everything in its own
 * process-wide state.
 *
 * Text goes in chunk by chunk (TextChunker, with source ranges for
 * rangeStart, D-058). eSpeak NG reads numbers, abbreviations and
 * punctuation itself, in each language's own rules.
 */
class EspeakModel private constructor(
    private val espeak: Espeak,
    /** eSpeak NG's voice, as in espeak-ng-data/lang ("inc/ur"). */
    val identifier: String,
    override val sampleRate: Int,
) : SpeechModel {

    override val numSpeakers: Int get() = 1

    override fun generate(text: String, sid: Int, speed: Float, language: String?, opening: Boolean, onChunk: (FloatArray) -> Boolean) {
        generateWithRanges(text, sid, speed, language, opening) { onChunk(it.samples) }
    }

    override fun generateWithRanges(text: String, sid: Int, speed: Float, language: String?, opening: Boolean,
                                    onChunk: (SpeechAudioChunk) -> Boolean) {
        val wpm = wordsPerMinute(speed)
        val chunks = if (opening) TextChunker.splitWithRanges(text, TextChunker.STREAMING_MAX_CHARS)
        else TextChunker.groupWithRanges(text, TextChunker.STREAMING_MAX_CHARS)
        for (chunk in chunks) {
            val pcm = espeak.synthesize(identifier, chunk.text, wpm)
            if (pcm.isEmpty()) continue
            if (!onChunk(SpeechAudioChunk(toFloat(pcm), chunk.range))) return
        }
    }

    /** Nothing to free: eSpeak NG's state is process-wide and reused by the next Basic voice. */
    override fun release() = Unit

    companion object {
        /**
         * eSpeak NG's own rate for the model speed Prosody asks for (0.5-1.5x;
         * Sonic stretches the rest): its normal 175 words per minute times the
         * speed, kept within the 80-450 it accepts.
         */
        fun wordsPerMinute(speed: Float): Int =
            (Espeak.NORMAL_RATE * speed).roundToInt().coerceIn(Espeak.MIN_RATE, Espeak.MAX_RATE)

        private fun toFloat(pcm: ShortArray): FloatArray = FloatArray(pcm.size) { pcm[it] / 32768f }

        /**
         * Checks [voice]'s folder names an eSpeak NG voice this library has,
         * and starts the library. Failures become [EngineLoadException], which
         * the service reports as a failed request instead of crashing.
         */
        fun load(voice: InstalledVoice, espeak: Espeak): EspeakModel {
            val file = File(voice.dir, voice.manifest.files.model)
            val identifier = try {
                file.readText().trim()
            } catch (e: Exception) {
                throw EngineLoadException("${voice.id}: missing ${file.name}", e)
            }
            val ready = try {
                espeak.ready()
            } catch (e: Exception) {
                throw EngineLoadException("${voice.id}: eSpeak NG did not start: ${e.message}", e)
            }
            if (ready.voices.none { it.identifier == identifier }) {
                throw EngineLoadException("${voice.id}: eSpeak NG has no voice '$identifier'")
            }
            return EspeakModel(espeak, identifier, ready.sampleRate)
        }
    }
}
