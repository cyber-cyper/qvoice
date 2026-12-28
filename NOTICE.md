# NOTICE

QVoice — Copyright (C) 2026 Riniso.
Licensed under the GNU General Public License, version 3 or (at your option)
any later version. See [LICENSE](LICENSE).

The in-app **About → Open-source components** screen shows the same list,
with each full licence text (bundled under `app/src/main/assets/licenses/`).

## Components shipped in the app

| Component | What it does | Licence | Where |
|---|---|---|---|
| sherpa-onnx 1.13.8 (Xiaomi Corporation and the k2-fsa contributors) | Speech runtime (Kotlin API + JNI) | Apache-2.0 | `app/libs/sherpa-onnx-1.13.8.aar` |
| eSpeak NG (Jonathan Duddington, Reece H. Dunn and contributors) | Turns text into phonemes; compiled into `libsherpa-onnx-jni.so` | **GPL-3.0-or-later** | inside the AAR |
| eSpeak NG data | Pronunciation dictionaries and rules | **GPL-3.0-or-later** | `assets/bundled/espeak-ng-data.zip` |
| eSpeak NG synthesizer (same commit as above), with ucd-tools (Reece H. Dunn) | Speaks the Basic voices; QVoice's own build, `libqvoice-espeak.so` | **GPL-3.0-or-later** | source vendored unchanged in `app/src/main/cpp/espeak-ng/` (README there), JNI glue `app/src/main/cpp/qvoice_espeak.c` |
| piper-phonemize (Michael Hansen) | Phoneme-to-token glue; compiled into the JNI library | MIT | inside the AAR |
| ONNX Runtime (Microsoft Corporation) | Neural network inference | MIT | `libonnxruntime.so` inside the AAR; its Java API (`app/libs/onnxruntime-java-1.28.2.jar`) and `libonnxruntime4j_jni.so` from the 1.28.2 Android build at https://github.com/csukuangfj/onnxruntime-libs/releases/tag/v1.28.2 |
| Indian number words (Sulabh Katiyar's Indic Tiny TTS text normaliser; tables from AI4Bharat indic_numtowords 1.1.0) | How Tamil and the other Indian voices read numbers; ported to Kotlin | MIT | `engine/indic/TamilRules.kt`, `IndicNumbers.kt`, `IndicNumberTables.kt`; notice in `assets/licenses/MIT-indic-numbers.txt` |
| UniNum (Google LLC), https://github.com/google/UniNum at b3d9064 | Number names 0–99 for Yoruba, Hiligaynon, Chhattisgarhi, Nepali and Haitian Creole; the other EveryVoice languages', the Sesotho and the Setswana number rules were checked against it | Apache-2.0 | `engine/everyvoice/LocalNumberTables.kt` |
| piper1-gpl (OHF-Voice), https://github.com/OHF-Voice/piper1-gpl at 5c537beb | Its spelling rules, `phonemize_rules.py`, ported to Kotlin; reference texts for the tests made with it | **GPL-3.0-or-later** | `engine/piper/PiperRules.kt` |
| Word list for Urdu script, from wordfreq 3.1.1's word frequencies (Robyn Speer, https://github.com/rspeer/wordfreq; built on Wikipedia, OPUS OpenSubtitles 2018, SUBTLEX by Marc Brysbaert et al., Google Books Ngrams http://books.google.com/ngrams, the Leeds Internet Corpus, ParaCrawl and others), with spellings chosen from proposals by indic-trans (Irshad Ahmad Bhat) and corrected by hand | Lets the Urdu voice read Urdu script | **CC BY-SA 4.0** (this file) | `assets/everyvoice/urdu.txt`, made by `tools/urdu/make_urdu.py` |
| KittenTTS nano 0.8, fp32 (KittenML) | The built-in English voice | Apache-2.0 | `assets/bundled/kitten-nano-en/` (with its LICENSE) |
| Sonic (Bill Cox) | Time-stretch and pitch for fast speech; vendored with small changes noted at the top of the file | Apache-2.0 | `engine/sonic/Sonic.java` |
| AndroidX, Jetpack Compose, Kotlin (Google LLC, JetBrains s.r.o.) | App framework | Apache-2.0 | Gradle dependencies |
| Apache Commons Compress, IO, Lang, Codec (The Apache Software Foundation) | Unpacks downloaded voices (bzip2, tar) | Apache-2.0 | Gradle dependencies |

## Corresponding source for the GPL parts (GPL-3.0 §6)

The QVoice APK/AAB contains object code built from GPL-3.0 sources. Their
complete corresponding source is:

- **QVoice itself** — this repository, at the tag of the release
  (URL: `qvoice.sourceUrl` in `gradle.properties`, shown in the app).
- **sherpa-onnx** (build scripts that produce the JNI library):
  https://github.com/k2-fsa/sherpa-onnx at tag `v1.13.8`.
  AAR from https://github.com/k2-fsa/sherpa-onnx/releases/tag/v1.13.8,
  sha256 `633c24321e06b1fe79feafa03ea16cbc0f8a286641e2da3559bac91bdb13bd96`.
- **eSpeak NG** as built by sherpa-onnx 1.13.8
  (`cmake/espeak-ng-for-piper.cmake`):
  https://github.com/csukuangfj/espeak-ng/archive/ed530aa113046142eb5115cf2fc9157854d0ffe1.zip
  (SHA256 `e4e262cbe34f7fe21f91f1ba3397f2728e1f30eafbae7853f2b753a9ed13f0dd`).
- **piper-phonemize** as built by sherpa-onnx 1.13.8
  (`cmake/piper-phonemize.cmake`):
  https://github.com/csukuangfj/piper-phonemize/archive/f3ff95afc03640bc1399e113e83361192a2fafb4.zip
  (SHA256 `d9cca4e2bdc7d6dd8dffb96a4668283dbd3f77a9c194a3e530c1e8eba9406a5d`).

GPL-3.0 requires that this source stay available for as long as the binary is
distributed, so the three archives are mirrored, checked against the hashes
above, into this repository's release **gpl-sources-1.13.8**:
https://github.com/cyber-cyper/qvoice/releases/tag/gpl-sources-1.13.8
(made by `.github/workflows/gpl-sources.yml`, run from the Actions tab; a new
sherpa-onnx version gets a new release the same way).

## The built-in voice

The built-in voice (id `kitten-nano-en`) is `kitten-nano-en-v0_8-fp32`, the
sherpa-onnx packaging of KittenML's kitten-tts-nano-0.8-fp32
(https://github.com/KittenML/KittenTTS), Apache-2.0, downloaded from
https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kitten-nano-en-v0_8-fp32.tar.bz2
(sha256 `16092117bfe591ddcd58d078e1454603b8e1caea46f85653b2c2efae76bd883e`).
Versions 0.1-0.2 shipped the int8 packaging of the same model
(`kitten-nano-en-v0_8-int8`, sha256
`6fa5be852612ce761094ba74ee6123b4fc4acfefa79bf64dc63acae4a83af2fd`).
The model, voices.bin, tokens.txt and the upstream LICENSE file are shipped
unmodified; the espeak-ng-data folder from the same bundle is shipped once as
the shared data set.

## Voices users can download

These are not in the APK: the voice library downloads them when a user
asks, from QVoice's own releases on GitHub: `voices-4` (unchanged copies of
sherpa-onnx's `tts-models` archives), for the Indian voices `voices-1`,
`voices-2` and `voices-3` (each archive carries the publisher's LICENSE.md),
and `voices-5` for the EveryVoice languages (each archive carries a README.txt
with sources, changes and licences) and Afrikaans. The library shows each one's credit line and
licence (texts in `app/src/main/assets/licenses/`). Details and validation:
docs/CATALOGUE.md.

| Voice | Rights holder | Licence |
|---|---|---|
| Kokoro v1.0 (Kokoro-82M) | hexgrad | Apache-2.0 |
| Supertonic 3 | Supertone Inc. | Model: OpenRAIL-M (use restrictions in its Attachment A; users accept before downloading). Code: MIT |
| Piper voices LJ, Kristin, Norman, John, Cori | Bryce Beattie (training); published in rhasspy/piper-voices | MIT. Recordings: LJ Speech and LibriVox, public domain |
| Piper Kazakh (issai, 6 speakers) and Raya (fast) | rhasspy/piper-voices; recordings: ISSAI, Nazarbayev University (KazakhTTS) | Recordings CC BY 4.0 |
| Piper Pau (Catalan) | rhasspy/piper-voices; recordings: UPC TALP Research Center (FestCat) | Recordings CC BY-SA 3.0 ES |
| Piper Salka and Steinn (Icelandic) | rhasspy/piper-voices; recordings: Reykjavík University and RÚV (Talrómur) | Recordings CC BY 4.0 |
| Piper voices in QVoice's release voices-6 (Spanish, French, German, Italian, Portuguese, Russian, Ukrainian, Polish, Dutch, Czech, Slovak, Hungarian, Romanian, Bulgarian, Greek, Finnish, Estonian, Swedish, Vietnamese, Norwegian, Sinhala, Basque, Welsh, Tatar; a description and a fixed volume added by QVoice) | rhasspy/piper-voices; recordings: per voice in `tools/piper/voices.py`; many fine-tuned from Hi-Fi TTS (NVIDIA, OpenSLR 109) | Recordings CC0, CC BY 3.0, CC BY 4.0, CC BY-SA 4.0 (Sinhala) and Apache-2.0 (Ukrainian); Hi-Fi TTS CC BY 4.0 |
| Persian (same changes) | Ali Fathi (alifthi/persian-TTS); recordings: ManaTTS, GPTInformal, FLEURS; base: LibriTTS-R | CC BY 4.0 |
| Indic Tiny TTS: Hindi, Bengali, Marathi, Telugu, Gujarati, Kannada, Odia, Malayalam, Punjabi, Assamese, Tamil, Indian English (unchanged) | Sulabh Katiyar (models); recordings: AI4Bharat Rasa, and IISc SPIRE Lab's SYSPIN corpus for the Marathi male, Kannada female and both Indian English voices; vocoder: Vocos (charactr) | Models and recordings CC BY 4.0; vocoder MIT |
| Piper Arabic, in voices-7 (a description and a fixed volume added by QVoice), with libtashkeel, unchanged, for the vowels | rhasspy/piper-voices; recordings: ClArTTS (MBZUAI, https://www.clartts.com/); vowels: libtashkeel, Copyright (c) 2023 Musharraf, https://github.com/mush42/libtashkeel | Recordings CC BY 4.0; libtashkeel MIT (text in the archive) |
| Piper Xhosa, Sesotho and Setswana, in voices-6 (models unchanged; `piper-rules.json` made by QVoice) | rhasspy/piper-voices; recordings: Google and North-West University (OpenSLR 32); fine-tuned from Hi-Fi TTS (NVIDIA, OpenSLR 109). Spelling tables: piper1-gpl, with material from orthography2ipa (TigreGotico), Epitran (David Mortensen) and Unicode CLDR | Voices and recordings CC BY-SA 4.0; Hi-Fi TTS CC BY 4.0; tables GPL-3.0-or-later, their sources Apache-2.0, MIT and Unicode License v3 (texts in each archive) |
| EveryVoice: Urdu, Swahili, Hausa, Yoruba, Igbo, Oromo, Nepali, Lingala, Shona, Chichewa, Chhattisgarhi, Twi, Haitian Creole, Luganda, Central Kurdish, Hiligaynon, Kikuyu, Ewe, Dholuo, Northern Ndebele (converted and made smaller by QVoice) | OpenBibleTTS (models, https://huggingface.co/multilingual-tts); recordings: Biblica, Inc., Davar Partners International, Hosanna, Bridge Connectivity Solutions Pvt. Ltd. (Urdu) and Ron Smith (Haitian Creole), per language in `docs/CATALOGUE.md`; vocoder: Vocos 22 kHz, Language Technologies Unit, Barcelona Supercomputing Center | Models and recordings CC BY-SA 4.0; vocoder Apache-2.0. The original work by Biblica, Inc. is available for free at www.biblica.com and open.bible. |
| Afrikaans (Mimic 3, google-nwu; unchanged) | Mycroft AI; recordings: Google and North-West University (OpenSLR 32) | CC BY-SA 4.0 |

Kokoro, Afrikaans and the Piper voices phonemize with eSpeak NG and reuse QVoice's
shared eSpeak NG data (GPL-3.0-or-later; each archive's copy was checked
byte-identical to it and is not installed again). Supertonic, EveryVoice and the
Piper voices for Xhosa, Sesotho and Setswana don't use eSpeak NG.

## Design sources

QVoice's code was written for this project. Its design draws on reading
these projects, whose licences allow it (QVoice being GPL-3.0 is compatible
with all three):

- **HayaiTTS** (GPL-3.0, Ahmed Mohamed) — sherpa-onnx configuration per model
  family; clamping speaker ids before they reach native code.
- **Marmalade TTS** (MIT, marmalade-tts contributors) — TTS engine
  registration requirements, framework locale-code handling, hot-path
  caching, the Kitten speaker order and names.
- **NekoSpeak** (MIT, NekoSpeak Team) — the case for streaming synthesis
  and an engine lock that prevents release during generation.
- **AudioLab** (MIT, Arthur Breton) — model-manager ideas for later slices.
