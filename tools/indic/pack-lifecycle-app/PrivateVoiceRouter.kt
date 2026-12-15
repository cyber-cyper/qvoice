/* GPL-3.0-or-later. Private routing only; not a public voice registry. */
package com.riniso.qvoice.integrationcheck

import com.riniso.qvoice.engine.SpeechAudioChunk

internal class PrivateVoiceRouter(private val coordinator: PrivateInferenceCoordinator) {
    data class Selection(val packId: String, val revision: Int, val locale: String, val voiceId: String)

    /** Validate the complete identity before acquiring a model. No default speaker or English fallback. */
    fun generate(selection: Selection, text: String, speed: Float = 1f,
                 onChunk: (SpeechAudioChunk) -> Boolean): PrivatePackCatalogue.Voice {
        val voice = PrivatePackCatalogue.resolve(selection.packId, selection.revision, selection.locale, selection.voiceId)
        require(speed == 1f) { "Unsupported private speed" }
        coordinator.withModel("ta") { model ->
            check(model.sampleRate == PrivatePackCatalogue.sampleRate && model.numSpeakers == PrivatePackCatalogue.voices().size)
            model.generateWithRanges(text, voice.speaker, speed, "ta", onChunk = onChunk)
        }
        return voice
    }
}
