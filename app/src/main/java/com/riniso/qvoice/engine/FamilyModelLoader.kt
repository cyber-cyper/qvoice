package com.riniso.qvoice.engine

import com.riniso.qvoice.engine.espeak.Espeak
import com.riniso.qvoice.engine.espeak.EspeakModel
import com.riniso.qvoice.engine.everyvoice.EveryVoiceModel
import com.riniso.qvoice.engine.indic.IndicTinyModel
import com.riniso.qvoice.engine.piper.PiperRulesModel
import com.riniso.qvoice.voices.InstalledVoice
import com.riniso.qvoice.voices.VoiceFamily
import java.io.InputStream

/**
 * Picks the runtime for a voice's family: Indic Tiny, EveryVoice and Piper's
 * rule-table voices run on ONNX Runtime's Java API (D-062, D-063, D-074, D-079), the Basic voices on QVoice's own eSpeak
 * NG (D-070; it also tells an Indic Tiny voice how English words sound,
 * D-071), every other family on sherpa-onnx. One loader for
 * [EngineHost], so all kinds share its lock, memory budget and thread setting.
 */
class FamilyModelLoader(
    private val sherpa: EngineHost.ModelLoader,
    private val espeak: Espeak,
    private val threads: () -> Int,
    /** Opens a file of the app's own assets. */
    private val asset: (String) -> InputStream,
) : EngineHost.ModelLoader {

    // The thread count is the only setting either runtime reads at load; a
    // change reloads models of both kinds (EngineHost compares signatures).
    override val signature: String get() = sherpa.signature

    override fun load(voice: InstalledVoice, variant: String?): SpeechModel =
        when (voice.manifest.family) {
            VoiceFamily.INDIC_TINY -> IndicTinyModel.load(voice, threads(), espeak::ipa)
            VoiceFamily.EVERYVOICE -> EveryVoiceModel.load(voice, threads(), espeak::ipa, asset)
            VoiceFamily.PIPER_RULES -> PiperRulesModel.load(voice, threads())
            VoiceFamily.ESPEAK -> EspeakModel.load(voice, espeak)
            else -> sherpa.load(voice, variant)
        }
}
