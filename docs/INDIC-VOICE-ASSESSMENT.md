## Slice 32B1 — reference probe checkpoint (2026-12-11)

Owner verified cumulative 31C2–32A: Windows Gradle test/assemble BUILD SUCCESSFUL in 23s (44 tasks, 23 executed, 21 up-to-date); binary assets present; Galaxy M31 SM-M315F APK installation Success (158828078 bytes). User requested continuation. 32B1 Windows build and install pending. Manual speech acceptance remains pending. Pinned Indic Tiny Tamil candidate revision 17681b67fe591d4594a9d2da2efe116ce49575fd, publisher runtime 0.4.4. Publisher describes acoustic CC BY 4.0, MIT Vocos, mixed frontend notices; upstream code and exact component licence review still required. Model card and licence discussion reviewed, but specific pinned files inaccessible via web and container DNS failed for huggingface.co; ONNX Runtime absent. No actual downloaded model or graph signatures, no speech generated. No third-party code or weights included.

Added isolated `tools/indic/acquire_tamil.py` (explicit pinned download on owner PC, no upstream execution), `tamil_probe.py` (bounded local manifest and file verification, explicit reviewed-manifest and source/notice attestation, CPU graph signatures, two-speaker reference inference and WAV/report generation), `test_tamil_probe.py` and `docs/TAMIL-REFERENCE-PROBE.md` (Windows workflow and constraints). The reference probe is unverified against real upstream APIs/files; fail closed on mismatch. 15/15 Python synthetic fixture tests passed, not native synthesis tests. Static checker: 129 Kotlin files, 0 warnings, 2 expected omitted assets. No new Android tests (524 annotations), prior Kotlin tests not rerun. App engine and catalogue unchanged; debug suffix slice32B1, versionName 1.0.1, versionCode 2, no app dependency/permission/native/API changes. No Git/Play operations. Desktop dependency setup explicitly separate from Gradle. No production activation or language support claim.

Next: actual pinned snapshot acquisition and independent source/notice review, offline execution in a disposable environment, obtain inventory, graph signatures and sample reports; fix probe if necessary (32B1A). Only proceed to 32B2 Android feasibility after real male/female synthesis evidence and licence review; no need to pretend reference inference passed. 32B3+ conditional regional rollout; research Rasa-trained Piper alternatives if Tiny adapter is impractical. Keep original catalogue, privacy, model rights and production remote activation gates. Manual speech acceptance and sister-app pilot remain open. Preserve versionCode 2 until explicit Play upload. Deliver cumulative source and self-contained handover at every checkpoint.

## Earlier documentation (superseded where inconsistent)

# Indian-language voice assessment — Slice 32A

Review date: 2026-12-11. This is an engineering shortlist, not a release approval, legal opinion, device benchmark, or claim that a candidate works in QVoice. Sources are mutable; pin exact commits/releases and retain licence texts before acquiring any candidate. No model bytes were downloaded or synthesized in this checkpoint.

## Actual QVoice baseline

The shipped catalogue `app/src/main/assets/catalog.json` (schema 1, version 2) contains seven downloadable packs. Only Hindi among the 12 priority Indian languages is advertised: Kokoro has four Hindi speakers (`hf_alpha`, `hf_beta`, `hm_omega`, `hm_psi`); Supertonic 3 has ten speakers inheriting the multilingual pack languages, including Hindi. These are existing metadata, not fresh speech measurements. Existing built-in Kitten Nano is English. Existing Piper packs are English. None of the other target Indic languages has an active downloadable entry in this catalogue. Older catalogue notes are historical; fresh candidate assessment below supersedes categorical statements that no possible Tamil model exists.

`tools/get-binaries.ps1` pins sherpa-onnx 1.13.8. `SherpaConfigFactory.kt` adapts KITTEN, KOKORO, VITS, MATCHA, SUPERTONIC, POCKET. The current MATCHA config expects one acoustic graph plus a vocoder and existing token/lexicon frontend; the current POCKET config expects seven specific file roles. A new ONNX export is not automatically compatible merely because it uses the same model architecture. No new family, native runtime, ABI, download source, catalogue entry, permission, dependency or production online configuration was added.

## Candidate assessment

| Candidate | Evidence and limitations | Decision |
|---|---|---|
| Existing Kokoro and Supertonic 3 Hindi | Actual bundled manifests; historical Hindi tests in CATALOGUE.md. Archive bytes and new native synthesis not tested here. | First comparison controls. Verify both on M31. |
| Piper Pratham / Priyamvada (Hindi) | Individual cards list CC BY-NC-SA 4.0 for dataset; top-level repo MIT is insufficient to settle derived-model rights. | Hold from distribution; no commercial clearance inferred. |
| Piper Rohan (Hindi) | Latest card references IIT Madras Hindi Mono Male dataset terms and Piper >=1.5. Upstream retraining may differ from sherpa archive. | Candidate only after full exact archive and rights review. |
| Piper Arjun (Malayalam) | Latest card points to Kaggle corpus for licence; Piper >=1.5; exact release relation unresolved. | Hold pending source dataset and archive verification. |
| Piper Google (Bengali) | Latest card lists 16 speakers, bn-BD and bn-IN, OpenSLR 37 CC BY-SA 4.0 and CMU conditions; Piper >=1.5. | Candidate with attribution/share-alike review and real speaker IDs, regional accent and runtime checks. No MIT-only label. |
| Indic Tiny TTS Tamil | Card reports 22.5M total parameters, ~90 MB per format, two speakers, 24 kHz; three separate ONNX graphs (text encoder, flow decoder, vocoder) with custom frontend; CC BY 4.0 acoustic weights, MIT vocoder, mixed frontend notices incl. CC BY-SA tables. | Highest-priority new-runtime prototype. Pin source, review all terms; compare graph I/O to current MATCHA; don't relabel model or force into current adapter. |
| Indic Tiny TTS collection | Public collection lists Hindi, Tamil, Bengali, Telugu, Malayalam, Gujarati, Punjabi, Kannada, Marathi, Assamese, Odia, Indian English. | Shared-runtime opportunity after Tamil pilot; review each model and all component terms. Urdu not listed. |
| Tamil Pocket TTS Geetha | Card declares MIT and ONNX export, but narration corpus terms/consent unresolved, no compatibility test of seven roles. | Secondary Tamil candidate only; no distribution until rights and compatibility established. |
| AI4Bharat Indic-TTS, IndicF5, Indic Parler-TTS | Research model families with broader coverage. Indic-TTS checkpoint architecture, IndicF5 reference-audio path and Parler generation differ from current config; Parler card lists Apache 2.0 and gated access, collection reports 0.9B parameters. | Alternative R&D tracks; not immediate drop-in mobile releases. |
| Meta MMS-TTS Tamil and related models | Model card CC BY-NC 4.0; VITS exports do not remove original restrictions. | Exclude from general-purpose commercial-compatible release pending separate explicit rights. |
| AI4Bharat Rasa | Dataset card CC BY 4.0 and gated access; 44 speaker-language pairs across 22 languages, including all 12 targets. | Possible future fixed-speaker training source (not ready-to-use TTS). Review dataset conditions and speaker rights. |

Piper cards above refer to current upstream `main`; do not assume that they describe the exact older sherpa release archives. Every candidate remains unapproved; no archive length, hashes, real-time factor, speaker list or file layout is invented for QVoice. Reported model sizes/benchmarks are publisher statements, not measured by this project.

## Priority by language

| Language / tag | Current catalogue | Next candidate |
|---|---|---|
| Hindi hi-IN | Existing two packs | Benchmark both first; Rohan and Tiny Hindi later |
| Tamil ta-IN | None | Tiny Tamil prototype; Pocket alternative |
| Malayalam ml-IN | None | Tiny Malayalam; Arjun conditional |
| Telugu te-IN | None | Tiny Telugu |
| Kannada kn-IN | None | Tiny Kannada |
| Bengali bn-IN | None | Tiny Bengali; Piper Bengali (bn-IN/bn-BD) conditional |
| Marathi mr-IN | None | Tiny Marathi |
| Gujarati gu-IN | None | Tiny Gujarati |
| Punjabi pa-IN | None | Tiny Punjabi (Gurmukhi; do not claim Shahmukhi) |
| Odia or-IN | None | Tiny Odia |
| Assamese as-IN | None | Tiny Assamese |
| Urdu ur-IN | None | Separate research: Rasa training or broader model adaptation; no Tiny Urdu found in collection |

## Actual source changes

`SampleTexts.kt`: nine additional native-script samples (te, kn, bn, mr, gu, pa, or, as, ur). Existing hi, ta, ml unchanged. All 12 priority languages now have preview text; sample coverage does not advertise voices. `IndicSampleTextsTest.kt` checks unique samples, native script, ISO3 aliases, region variants, unknown fallback. Existing `TtsLocales` already maps all 12; no unnecessary API changes. No script-to-language inference added: Hindi/Marathi share Devanagari, Assamese/Bengali share script, Punjabi here means Gurmukhi, Urdu uses Arabic script. A writing-system check is not proof of language correctness. Native-speaker wording review remains open.

## Concrete next checkpoints

32B1: Tamil Tiny reference-runtime prototype, kept outside production app. Obtain a pinned reviewed model snapshot and exact component licences, hashes, graph shapes/types, sizes, frontend mapping, vocoder and speaker conventions. Execute local CPU inference with original known text and two speakers, validate PCM/finite samples, compare deterministic or statistically equivalent reference/ONNX output (stochastic flow needs appropriate controls). Record reproducible evidence. No arbitrary remote-code execution; review source before running. Investigate whether existing MATCHA graph contract supports it, otherwise plan a small dedicated adapter using reviewed runtime and no automatic downloads.

32B2: only after reference prototype, Android integration feasibility: memory, CPU, cancellation, thermal, long reading, offline behaviour, minSdk and ABI; pinned native dependency implications and 16KB page support. Use isolated debug/pilot before any production catalogue entry.

32B3+: If Tamil passes, reuse frontend/runtime for other Tiny languages, prioritizing Malayalam/Telugu/Kannada/Bengali/Marathi. Compare existing Hindi packs and consider Rohan/Arjun/Bengali Piper only when licence and artifact gates pass. Urdu separate. If Tiny fails, evaluate alternate architecture rather than hiding failure. 33A+ international/translation; 34 retained for native Tamil training or further quality work if needed. Pre-download playback and remote catalogue activation remain deferred.

## Proposed model acceptance protocol (not measured results)

1. Record upstream immutable revision, each graph/assets SHA-256, archive root, installed/compressed sizes and full component licences/attribution. No candidate can enter active catalogue on research alone. Preserve origin/redirect restrictions, avoid adding a new host before review. Review model/speaker/data permissions and notices independently. Do not ship non-commercial models as commercially cleared.
2. Load model offline with exact runtime (sherpa 1.13.8 or separately reviewed adapter); compare graph signatures and text/token mapping. Validate exact speaker identity, sample rate, output length, amplitude/finite PCM and cancellation. Test all ABI targets and malformed/missing asset failure. Test no network with airplane mode.
3. Native-speaker review: greetings (the app's SampleTexts), 20+ unseen natural sentences per language, names, dates, numbers, amounts, abbreviations, punctuation, mixed-script text, negation, long paragraphs and difficult graphemes. Two independent fluent listeners where feasible; reject serious omissions, incorrect numbers, wrong language, unintended speaker, garbling and clipping. Record intelligibility/naturalness on 1–5 scale and critical errors separately. Target >=4/5 median intelligibility; not a guarantee or an ASR-only criterion. Verify normalization especially code-mixing, currency and dates, no silent conversion to English. Supplement with CER/WER only if reliable recognizer and exact normalized references are available.
4. Galaxy M31: compare cold/warm time-to-first-audio, actual synthesis wall time / duration (RTF; <=1 keeps pace, <=0.67 target for sustained comfortable reading), peak process memory/PSS, archive/install size and cancellation latency. Repeat 5 warm trials and at least 3 cold starts; record medians and worst observed, thread count, native/runtime version, sample lengths and thermal state. 15 min continuous reading without crashes/OOM or progressive slowdown is a proposed test. Mark slow voices honestly, do not fabricate speed hints. Device metrics depend on hardware.
5. Catalogue publication only after rights, integrity, quality, runtime tests, correct manifest/license notices, strict schema and installer compatibility, download/delete/restart, low storage, reader and sister-app regressions. Keep IDs immutable, bump catalogue version for actual content changes, preserve versionCode 2 until owner confirms upload.

## Sources reviewed 2026-12-11

- Sherpa supported models https://k2-fsa.github.io/sherpa/onnx/tts/all/ ; packaging recipe https://github.com/k2-fsa/sherpa-onnx/blob/master/scripts/piper/generate.py
- Piper individual cards https://huggingface.co/rhasspy/piper-voices/blob/main/hi/hi_IN/pratham/medium/MODEL_CARD ; https://huggingface.co/rhasspy/piper-voices/blob/main/hi/hi_IN/priyamvada/medium/MODEL_CARD ; https://huggingface.co/rhasspy/piper-voices/blob/main/hi/hi_IN/rohan/medium/MODEL_CARD ; https://huggingface.co/rhasspy/piper-voices/blob/main/ml/ml_IN/arjun/medium/MODEL_CARD ; https://huggingface.co/rhasspy/piper-voices/blob/main/bn/bn_BD/google/medium/MODEL_CARD
- Indic Tiny Tamil https://huggingface.co/sulabhkatiyar/indic-tiny-tts-tamil ; collection https://huggingface.co/collections/sulabhkatiyar/indic-tiny-tts-models ; detailed notices linked in model card.
- Pocket Tamil https://huggingface.co/prasadvittaldev/pocket-tts-tamil-female-audiobook
- AI4Bharat Rasa https://huggingface.co/datasets/ai4bharat/Rasa ; Indic-TTS https://github.com/AI4Bharat/Indic-TTS ; IndicF5 https://huggingface.co/ai4bharat/IndicF5 ; Indic Parler https://huggingface.co/ai4bharat/indic-parler-tts
- Meta MMS Tamil https://huggingface.co/facebook/mms-tts-tam ; family https://huggingface.co/facebook/mms-tts

No candidate artifacts, sample recordings or dataset files were acquired. No claim of licence clearance is made.
