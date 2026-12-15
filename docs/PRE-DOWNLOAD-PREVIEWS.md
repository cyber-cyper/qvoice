# Pre-download voice previews — Slice 31C2

## Status

There are **zero approved audio samples**. No sample is bundled, streamed, downloaded, generated or played by this checkpoint. The app shows a plain availability message for not-installed, available packs, while installed-speaker previews from 31C1 are unchanged. The sample manifest in `tools/catalog/preview-manifest.json` is a release-tool input only, not a runtime asset. No production catalogue activation. No new permissions or dependencies.

## Candidate sources (reviewed 2026-12-11)

| QVoice pack | Candidate upstream source | Open evidence requirement |
|---|---|---|
| Kokoro v1.0 | https://huggingface.co/hexgrad/Kokoro-82M/tree/main/samples and https://huggingface.co/hexgrad/Kokoro-82M/blob/main/VOICES.md | Exact v1.0 archive, speaker/language, audio redistribution and attribution |
| Supertonic 3 INT8 | https://huggingface.co/Supertone/supertonic-3/tree/main/audio_samples and https://huggingface.co/Supertone/supertonic-3/blob/main/LICENSE | Exact fixed-style INT8 build, not a custom reference voice, licence conditions and recording rights |
| Piper LJSpeech medium | https://huggingface.co/rhasspy/piper-voices/tree/v1.0.0/en/en_US/ljspeech/medium/samples and https://huggingface.co/rhasspy/piper-voices/blob/v1.0.0/en/en_US/ljspeech/medium/MODEL_CARD | Exact archive/model/speaker, recording rights and attribution |
| Piper Kristin, Norman, John, Cori medium | https://huggingface.co/rhasspy/piper-voices | Locate and independently verify each exact voice's sample and model card; not individually verified in this checkpoint |

Public demo availability and model licence metadata are not proof of recording rights or exact generation identity. No audio bytes were acquired. Prefer creating original short neutral sample sentences using the exact checksum-verified model archive and supported engine, with reviewed output rights. Retain exact archive digest, engine revision/build, generation command/parameters, language, speaker key, transcript, sample file digest, provenance evidence, rights/attribution evidence and reviewer. Do not include third-party personal recordings or reference clips unless separately approved. A reviewer must listen to each sample, check identity/accuracy/no clipping, check all rights and document acceptance. If evidence is lacking, leave the sample absent. Do not create a substitute sample with a different model.

## Reproducible offline release gate

From repository root:

```sh
python tools/catalog/check_previews.py tools/catalog/preview-manifest.json tools/catalog
cd tools/catalog
python -m unittest -v test_check_previews
```

The validator reads an explicit local catalogue, sample manifest and directory. It accepts only schema 1 with `samples` list (max 256) and exact metadata fields. For each sample: `pack_id`, `pack_version` (integer), `archive_sha256`, `speaker_key`, `language`, `audio_file` (safe lower-case basename ending `.wav`), `audio_sha256`, `transcript`, `engine_revision`, `provenance`, `rights_evidence`, `reviewer`. All text fields must be nonempty and bounded. The exact catalogue pack ID, version and archive SHA-256, speaker key and permitted language must match; each pack/speaker/language and audio filename is unique. Rejects malformed JSON, duplicate fields, traversal, symlinks at file path, oversized files, missing evidence fields, audio hash mismatch, noncanonical WAV. Canonical 44-byte-header RIFF PCM mono 16-bit, 16/22.05/24/32/44.1/48 kHz, 1–20 s, maximum 2 MiB per file; no extra chunks or trailing bytes, all-zero samples rejected. Strict length and header consistency checks. Use local release workspace; do not give untrusted users access to modify it concurrently. The tool neither checks the archive bytes itself nor establishes authenticity of claimed evidence, actual voice identity, language correctness, speech quality, true silence or redistribution rights. Test audio is synthetic PCM fixture, not speech and not distributed. Passing validation is necessary but insufficient for shipment. There is no aggregate APK audio budget check yet; review size and set budget before bundling. No Android playback implementation, runtime sample verification, streaming, automatic download, or user text transmission added. Future runtime integration must revalidate asset bindings/bytes, require explicit playback, handle cancellation, audio focus, lifecycle and coexistence with installed previews, and must not label the sample as measured performance. Keep empty manifest until independent approvals.

## Next

32A: assess Indian-language model coverage and model cards for exact archives, start with Hindi voices already present in Kokoro and Supertonic and candidates for missing Indian languages. Verify archive integrity, licences, native-engine support, language mapping and phone speed/quality before changing catalogue. Preserve 31C2 curated sample backlog and all remote activation gates. Prefer moving ahead with language expansion rather than blocking on sample acquisition.
