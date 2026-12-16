# Research kept outside the app

## The private Tamil research, 32B1 to 32B3A4W (11–15 Dec 2026, ChatGPT)

**Where it is:** branch `research/tamil-32B3A4W` (commit `8027f6b`):
- `tools/indic/`: 53 PowerShell runners, 93 Python scripts, the private
  instrumentation app sources;
- `docs/TAMIL-*.md`: 56 checkpoint notes.

None of it was ever part of the app build. It was removed from `main` in
slice 33 so the app's source tree stays readable. Nothing was lost: the
branch has it all exactly as handed over.

### What it established (device-verified on the Galaxy M31, up to V1)

- **The model:** Indic Tiny TTS Tamil (Hugging Face
  `sulabhkatiyar/indic-tiny-tts-tamil`, revision `17681b67…75fd`).
  - Matcha-style text encoder and flow decoder, with a Vocos vocoder.
  - Three ONNX graphs, 91,006,423 bytes in all.
  - Two speakers (female 0, male 1), 24 kHz.
  - Acoustic weights CC BY 4.0 (trained on AI4Bharat Rasa, CC BY 4.0);
    Vocos MIT.
- **Where it runs:** inside the QVoice app process, beside sherpa-onnx,
  through ONNX Runtime 1.28.2's Java/JNI layer.
  - That layer has to match sherpa-onnx 1.13.8's own ORT core exactly
    (`VERS_1.28.2`); see `TAMIL-SHARED-RUNTIME-32B3A2C.md`.
  - Tested on arm64 only; in slice 34 the release's core was found
    byte-identical to sherpa-onnx's on all three ABIs (D-062).
- **Speed:** 1.85× faster than real time (58.6 s of speech in 31.7 s);
  first sound 3.2–3.5 s when cold.
- **Lifecycle:** cancellation at a safe point after the encoder; the pack
  installed outside the APK, with hash checks, corruption repair and
  removal.
- **Listening:** 16 reviewed recordings, in
  `QVoice-V1-Verified-Tamil-Listening.zip` (the owner has it). No listener
  scores yet.

### What carries into the app (roadmap R4)

| File on the branch | Becomes |
|---|---|
| `tools/indic/android-probe/.../AndroidTamilEngine.kt` | the ONNX sessions of an `INDIC_TINY` voice family in `engine/` |
| `tools/indic/dsp/ResearchSynthesis.kt`, `FlowMath.kt`, `FrameAlignment.kt`, `SpectralReconstruction.kt` | that family's synthesis: durations, 4 Euler steps, Vocos iSTFT |
| `tools/indic/dsp/TamilTokenFrontend.kt`, `TamilNumberFrontend.kt` and their reference fixtures | the starting point of the Tamil text frontend, rewritten so it never throws (review A-T1) |
| `tools/indic/pack-lifecycle-app/SessionTamilModel.kt` | the `SpeechModel` adapter, without the private-test hooks |
| `tools/indic/pack-lifecycle-app/PrivateTamilPack.kt`, `PrivatePackCatalogue.kt` | not needed: the pack becomes an ordinary voice folder with a `qvoice-voice.json` manifest (D-004), installed like every other voice |
| `tools/indic/matched_runtime.py` | how the ORT 1.28.2 Java layer was packaged next to sherpa-onnx's core, to be repeated in the Gradle build |

What doesn't carry over (review A-T2):
- the private AudioTrack player, its buffering and audio focus;
- the long-playback and underrun work;
- the WAV writer;
- the document reader;
- the ADB transfer and recovery scripts.

In a system TTS voice, Android plays the audio, and QVoice's reader and
`ReadAhead` already handle long text.

## Other research notes

- `INDIC-VOICE-ASSESSMENT.md`: the candidate models for 12 Indian
  languages, with their licences (slice 32A). It's the starting list for
  R10 (Malayalam, Telugu).
- The independent review of all this: `../REVIEW-2026-12.md`.
