/* GPL-3.0-or-later. Private routing only; not a public voice registry. */
package com.riniso.qvoice.integrationcheck

import com.riniso.qvoice.engine.SpeechAudioChunk
import com.riniso.qvoice.engine.SpeechModel
import com.riniso.qvoice.research.indic.ResearchSynthesis

internal class PrivateVoiceRouter(private val coordinator: PrivateInferenceCoordinator) {
    data class Selection(val packId: String, val revision: Int, val locale: String, val voiceId: String)

    /** Validate the complete identity before acquiring a model. No default speaker or English fallback. */
    fun generate(selection: Selection, text: String, speed: Float = 1f,
                 onChunk: (SpeechAudioChunk) -> Boolean): PrivatePackCatalogue.Voice {
        return withVoice(selection, speed) { model, voice ->
            model.generateWithRanges(text, voice.speaker, speed, "ta", onChunk = onChunk)
            voice
        }
    }
    internal fun <T> withVoice(selection: Selection, speed: Float,
                               block: (SpeechModel, PrivatePackCatalogue.Voice) -> T): T {
        val voice = PrivatePackCatalogue.resolve(selection.packId, selection.revision, selection.locale, selection.voiceId)
        ResearchSynthesis.requireSpeed(speed)
        return coordinator.withModel("ta") { model ->
            check(model.sampleRate == PrivatePackCatalogue.sampleRate && model.numSpeakers == PrivatePackCatalogue.voices().size)
            block(model, voice)
        }
    }
}
