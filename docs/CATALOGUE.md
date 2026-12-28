## Slice 32A — current checkpoint (2026-12-11)

Owner requested continuation without a new 31C2 build log. Last verified cumulative checkpoint 31C1 (including 31B4B2): binary assets present, Windows Gradle test/assemble passed in 45 seconds, 44 tasks (23 executed, 21 up-to-date), Galaxy M31 non-streaming installation Success, APK 158827570 bytes. 31C2 and 32A cumulative Windows build/installation pending; manual playback and sister-app pilot still pending.

32A performs current Indian-language model and licence assessment against the actual catalogue v2 (7 packs) and pinned sherpa-onnx 1.13.8. Existing Hindi Kokoro and Supertonic packs remain the only advertised priority Indic language. New lead: Indic Tiny TTS Tamil (publisher reports 22.5M parameters, about 90 MB per format, two speakers, three ONNX graphs and custom frontend, CC BY 4.0 acoustic / MIT vocoder / mixed frontend terms). Its split graph contract is not a tested drop-in for QVoice's current MATCHA adapter. Collection covers 11 Indian languages plus Indian English, not Urdu. Piper Pratham/Priyamvada dataset noncommercial terms, Rohan/Arjun/Bengali conditional review, MMS noncommercial, Pocket Tamil rights and runtime unresolved. Rasa is a possible training dataset, not a deployable model. Full sources, priority matrix and proposed benchmark/acceptance protocol in `docs/INDIC-VOICE-ASSESSMENT.md`. No model downloaded, tested or added, no licence clearance, no runtime adaptation claimed. Do not infer compatibility from ONNX or top-level repository licence.

Actual source change: nine native-script sample strings (Telugu, Kannada, Bengali, Marathi, Gujarati, Punjabi Gurmukhi, Odia, Assamese, Urdu) join existing Hindi, Tamil, Malayalam. All 12 now have language-specific preview text. These strings do not register voices or provide language support by themselves. Existing TtsLocales already supports these tags and ISO3 aliases. Five new tests for unique samples, script checks, Android aliases, regional tags and unknown fallback; 45/45 focused Kotlin JVM tests passed (40 prior preview/locale/selector + 5 new) using actual sources and existing JUnit stand-in. `bash tools/sandbox/verify-32A.sh`. 524 app @Test annotations (not full Gradle result). Static checker 129 Kotlin files, zero warnings, two known omitted assets. No full Android build, native synthesis, pronunciation, model rights or performance verified locally. Prior 31C2 Python tests historical; not rerun. Native-speaker sample wording review remains open. No catalogue, native asset, production online, dependency, permission, shared API or storage changes. VersionName 1.0.1, versionCode 2 unchanged, debug suffix slice32A. No Git/Play actions.

Next: 32B1 isolated Tamil Tiny model reference prototype with pinned snapshot, exact graph I/O, component licences, hashes, two-speaker actual CPU inference and frontend analysis; no production catalogue addition. 32B2 Android runtime feasibility and benchmarks if reference passes. 32B3+ expand shared runtime to other Indic languages; compare existing Hindi on M31, consider conditional Piper candidates. Urdu separate. Retain 34 Tamil training/quality research if needed. 33A+ international/translation, 35+ advanced features/release. Prior remote activation gates and approved pre-download sample playback remain deferred. Keep versionCode 2 until explicit Play upload confirmation. Deliver cumulative source and self-contained handover every checkpoint. Manual checks: build/install cumulatively; confirm existing catalogue v2/seven packs, Hindi preview and normal English playback/downloads remain functional, unavailable preview label; no new language advertised. Preserve prior manual acceptance backlog.

## Earlier documentation (superseded where inconsistent)

# The voice catalogue

## Slice 31B2 — current checkpoint (2026-12-10)

Owner verified 31B1: binary assets in place; `test assembleDebug --continue` BUILD SUCCESSFUL in 30s (44 tasks, 18 executed, 26 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB push/install Success (158752350-byte APK). This covers 31B1 Gradle-only parser equality regression as part of the successful suite; exact count not printed. Manual feature acceptance and real sister-app integration remain pending.

31B2 implements inactive catalogue publisher authentication. `CatalogueTrustRing` takes only locally pinned reviewed SPKI DER RSA public keys (3072/4096 bits, exponent 65537, max eight unique pins); SHA-256 fingerprint is signer ID. `AuthenticatedCatalogue.verify` checks bounds and strict three-line LF ASCII detached sidecar `QVOICE-CATALOGUE-SIG-V1`, signer fingerprint, canonical standard Base64 signature. Standard JCA SHA256withRSA (PKCS#1 v1.5) verifies domain header + signer ID + exact payload bytes before strict schema parsing. No algorithm negotiation or unsigned fallback. Invalid keys, sidecars, signatures, provider failures and schemas reject. Snapshots input arrays; defensive copies of authenticated raw bytes and sidecar for future cache, plus payload SHA-256. The authenticated candidate is not eligible for publication until later policy checks. Parsed objects are internal and must not be mutated; future cache stores signed bytes, not mutable parsed structures. Production trust ring is intentionally empty, no test key pinned, no network caller, endpoint, cache, UI, download changes or production activation. Bundled catalogue remains the active source. No native engine, permissions, dependencies, ads/analytics, shared API, GPL or data format changes. VersionName 1.0.1, versionCode 2, debug suffix slice31B2. No Git/Play actions.

Verification: 35/35 focused JVM tests passed (19 prior schema, 16 new signature/authentication tests). Real JCA crypto on host JVM, ephemeral test keys generated in memory, actual strict parser/domain objects and repository JUnit stand-in. Cases: correct signatures and seven packs, payload/signature tamper, unknown/forged signer, cross-protocol, malformed sidecar, size bounds, authenticate-before-parse, schema invalid after valid signature, two-pin rotation/removal, empty production trust, invalid/weak/duplicate pins, defensive copies, 4096-bit support. Reproduce `bash tools/sandbox/verify-31B2.sh`. Expected 427 app @Test annotations (411+16; Gradle reports authoritative). Static checker 116 Kotlin files, zero warnings, two known omitted binary assets. No full Android Gradle/physical-device provider testing or independent signer interoperability verified here. 31B1 Gradle equality test not part of focused harness. No production private or public keys generated or stored; test keys exist in process memory only.

Decisions/limitations: choose JCA SHA256withRSA for API 26 compatibility, no new crypto dependencies. Format and exact bytes documented in `docs/REMOTE-CATALOGUE.md`. Require owner-reviewed public pins via app updates; rotation overlap via local multiple pins, removal via updated app, no remotely mutable trust or emergency revocation. Old valid signatures remain acceptable until anti-rollback/freshness gates. Compromised still-pinned key remains trusted. Signature does not prove model safety/licensing. Canonical SPKI encoding and provider behavior require Android interoperability tests; independent signing workflow and parser fuzz/review pending. No production endpoint/key chosen. Manual check: existing offline Voices and reader continue working, no online UI expected. Keep Windows binary assets and run get-binaries.ps1. Existing manual acceptance backlog and RinisoSpeech 1.1.2 pilot remain outstanding.

Next 31B3 split if useful: monotonic catalogue and per-pack identity/version/hash/licence policy, atomic authenticated cache and recovery, then bounded HTTPS retrieval with redirects, reverify on load and immutable in-flight download ownership. Keep remote activation disabled until 31B4 explicit refresh/fallback, owner-approved endpoint/public key, Android provider and end-to-end verification. Do not ship private keys. Then 31C previews, 32A+ Indian voices, 33A+ international, 34 Tamil feasibility, 35+ advanced speech/release. Retain versionCode 2 until explicit Play upload confirmation, complete cumulative source and self-contained handover every checkpoint.

## Historical documentation (superseded where inconsistent)

## Slice 31B1 — current checkpoint (2026-12-10)

Owner verified 31A: binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 38s (44 tasks, 23 executed, 21 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB install Success (158735970-byte APK). Cumulative 30A–31A build/test/install passed; manual feature acceptance, speech timing, privacy, accessibility, recovery and RinisoSpeech pilot remain pending. Exact Gradle test count not printed. This supersedes prior offline installation status.

31B1: inactive strict remote catalogue trust-boundary foundation. `StrictCatalogueJson` parses bounded raw UTF-8, rejects duplicate keys, invalid Unicode, non-JSON syntax, trailing data, deep/oversize structures and numeric coercion. `RemoteCatalogueSchema` checks schema 1, exact field sets, bounded values, safe unique IDs, reserved bundled/retired IDs, safe file paths and required native roles, allowed model families (VITS, Kokoro, Supertonic), language/speaker consistency, archive size/hash/origin/root, known licence and acceptance, HTTPS licence links and speed hints. Returns an explicitly unauthenticated candidate, NOT a trusted catalogue. Actual bundled asset, AppGraph, download flow, installed manifests and UI unchanged. No production caller, signing key, endpoint, network refresh, caching, publication or automatic download. No new permission/dependency, ads/analytics, shared API or GPL change. versionName 1.0.1, versionCode 2, debug suffix slice31B1. No Git/Play actions. See `docs/REMOTE-CATALOGUE.md` for schema and activation gates.

Verification: 19/19 focused JVM regression tests passed against actual strict reader/schema and actual domain models/BundledVoices, using local kotlinc and repository JUnit stand-in. Tests accept all seven current downloadable packs, reject invalid types/structure/Unicode/paths/URLs/IDs/roles/licence and related adversarial inputs. Reproduce `bash tools/sandbox/verify-31B1.sh`. Additional Gradle-only equality test compares full candidate to existing CatalogJson parser; not run here (org.json and full Gradle/Android deps unavailable). Expected 411 app @Test annotations (391+20); actual Gradle count authoritative. Static checker 114 Kotlin files, zero warnings, only two expected missing binary assets. No full Android compilation, device or network testing in this environment.

Decisions/limitations: initial remote schema is deliberately narrower than legacy parsing and existing runtime support, so arbitrary new hosts/families/licences/locale variants require review. This custom bounded JSON reader needs independent review/fuzzing before activation. Canonical locale checks may vary by Android version; format characters and some legitimate filenames are intentionally excluded. Metadata and checksum syntax do not prove publisher identity, archive safety, correct licence or actual model support. Signature, redirect policy, cache/version/rollback protection, per-pack identity/licence changes, key management and immutable in-flight ownership are not yet implemented. No production credentials or server selected. All seven current downloadable entries remain unchanged; no new model added. Keep existing binaries in Windows folder and run tools/get-binaries.ps1. Manual acceptance: build/test/install; confirm Voices works normally offline, seven downloadable packs and installed built-in voice visible after clearing filters, search/filters and download/acceptance flow unchanged. No online refresh UI expected.

Next: 31B2 detached signature authentication over exact raw bytes, domain separation, pinned public-key policy and key rotation, with standard JCA algorithm compatible with minSdk 26; test-only keys, no production private key. 31B3 bounded retrieval, redirect policy, atomic authenticated cache, anti-rollback and immutable download ownership; 31B4 opt-in refresh and fallback. Then 31C previews, 32A+ Indian voices, 33A+ international, 34 Tamil feasibility, 35+ advanced speech/release. Keep versionCode 2 until explicit Play upload confirmation and maintain complete cumulative source and self-contained handover each slice. Sister-app candidate 1.1.2 remains isolated until real pilot.

## Historical documentation (superseded where inconsistent)

`app/src/main/assets/catalog.json` lists the voices QVoice offers for
download. It is generated by `tools/catalog/make_catalog.py` from the real
archives: sizes, SHA-256 checksums, top-level folders and installed sizes are
measured, never typed. The script also checks inside every archive that each
file the manifest names exists and that the bundled espeak-ng-data is
byte-identical to the copy QVoice ships (so sharing it cannot change
pronunciation).

A voice is added only after three checks, all recorded below:

1. **Licence** — the model weights *and* the recordings it was trained on
   must allow redistribution and commercial use. Use restrictions
   (OpenRAIL-M) are shown to the user and accepted before download.
2. **Intelligibility** — the real sherpa-onnx 1.13.8 engine speaks a test
   sentence per language (every speaker of a multi-speaker model), and
   Whisper (small) transcribes it back. Character error rate (CER) 0 means a
   perfect round trip. Whisper's Devanagari output is unusable in sherpa-onnx
   (it drops tokens that split a UTF-8 character), so Hindi is checked by
   having Whisper *translate* the audio to English and counting the expected
   words, with Piper Hindi voices trained on real recordings as the control.
3. **Pitch** — median F0 per speaker, to confirm the female/male labels.

Speed was measured relative to the bundled voice of the time, Kitten nano
int8 (sandbox CPU, 2 threads); absolute numbers don't transfer to phones,
ratios do roughly — on a Galaxy M31, int8 Kitten vs Piper was 6x in both
places. Since 0.3.0 the built-in voice is the fp32 build (2.7x faster than
int8 on the same test: RTF 0.106 vs 0.289, first audio 0.18 vs 0.54 s; see
ARCHITECTURE.md D-033). The sandbox is roughly 4x faster than the M31.

## Voices in catalogue version 1

| Voice | Download / installed | Speakers | Languages | Licence |
|---|---|---|---|---|
| Kokoro v1.0 (`kokoro-multi-lang-v1_0`) | 350 MB / 383 MB | 48 | en-US, en-GB, es, fr-FR, hi-IN, it-IT, pt-BR, zh-CN | Apache-2.0 (hexgrad) |
| Supertonic 3 int8 (`sherpa-onnx-supertonic-3-tts-int8-2026-05-11`) | 129 MB / 145 MB | 10 | 31 | OpenRAIL-M (Supertone), accepted in-app |
| LJ (Piper, `vits-piper-en_US-ljspeech-medium`) | 67 MB / 64 MB | 1 F | en-US | MIT (piper-voices); LJ Speech, public domain |
| Kristin (Piper, `vits-piper-en_US-kristin-medium`) | 67 MB / 64 MB | 1 F | en-US | MIT; LibriVox, public domain |
| Norman (Piper, `vits-piper-en_US-norman-medium`) | 67 MB / 64 MB | 1 M | en-US | MIT; LibriVox, public domain |
| John (Piper, `vits-piper-en_US-john-medium`) | 67 MB / 63 MB | 1 M | en-US | MIT; LibriVox, public domain |
| Cori (Piper, `vits-piper-en_GB-cori-medium`) | 67 MB / 64 MB | 1 F | en-GB | MIT; LibriVox, public domain |

All archives come from the sherpa-onnx `tts-models` release on GitHub; since
catalogue version 8 the app downloads unchanged copies from QVoice's
`voices-4`.

### Kokoro v1.0 (fp32)

- **Why fp32, not the int8 export:** int8 sounded audibly worse (average
  spectrum correlation with fp32 only 0.93-0.97, 30-90 % more
  high-frequency noise) and ran 2.5x *slower* on the sandbox CPU.
- **Round trip:** CER 0 for all 20 American, 8 British, 3 Spanish, 1 French,
  2 Italian and 3 Portuguese speakers. Chinese: 0 for six speakers, 0.2 for
  zf_xiaobei (traditional characters in the transcript, intelligible).
  Hindi (translate method): 10-11 of 12 content words for all four
  speakers, the same as the Piper Hindi controls (11/12).
- **Left out:** Japanese (espeak-ng, which sherpa-onnx uses for Kokoro's
  Japanese, can't read kanji: CER 0.38-0.43, garbled) and zf_xiaoni
  (CER 0.67, garbled).
- **Per-language settings** (`languageConfig`): espeak-ng voice (British
  English is "en" — "en-gb" doesn't exist and yields silence), lexicon, and
  for Chinese only the jieba dictionary and the number/date/phone rules.
  Those rules turned "3:45" in English into Chinese numerals; without them
  Chinese drops its digits. Checked both ways.
- **Quality per speaker** from the author's grades (Kokoro-82M VOICES.md):
  A/A- very high (af_heart, af_bella), B-/C+ high, C/C- normal, D and below
  low; Spanish and Portuguese are ungraded (normal). af_heart leads, so it
  is the default English voice.
- **Speed:** RTF 0.39, first audio 0.54 s — faster than the bundled Kitten
  nano int8 (0.60, 0.84 s) on the sandbox CPU.
- **Memory:** ~360 MB per loaded language; see EngineHost's byte budget.

### Supertonic 3 (int8)

- **Round trip, 31 languages x 2 speakers (F1, M1):** CER 0 in en, bg, da,
  de, es, fi, fr, it, nl, pl, pt, ru, sv, tr, vi; <= 0.08 in ko, ja, cs, el,
  hr, id, lt, lv, ro, sk, sl, uk (mostly transcript quirks); ar 0.05-0.11;
  hu 0-0.13; et 0.16 (Whisper-small is weak in Estonian). Hindi (translate
  method): 10-11 of 12 for five speakers.
- Styles 0-4 are female (F0 180-220 Hz), 5-9 male (120-165 Hz).
- 44.1 kHz output. It returns audio only when a whole request is done, so
  QVoice splits text into sentences itself (engine/TextChunker.kt).
- Region tags only where a language is mainly one country's (hi-IN, ko-KR,
  ja-JP, ...). With Kokoro installed too, Hindi defaults to Supertonic
  (high) over Kokoro's C-grade Hindi voices.
- **Licence:** code MIT, model weights OpenRAIL-M with use-based
  restrictions (Attachment A). Users accept it before downloading.

### Piper (Bryce Beattie's voices)

Trained by Bryce Beattie on public-domain recordings (LibriVox, LJ Speech),
published in rhasspy/piper-voices (MIT). Kristin, Norman, Cori and LJ were
trained from scratch; John was fine-tuned from Kristin. Medium quality:
CER 0, RTF 0.05-0.07 (twelve times faster than Kitten nano int8), first
audio under 40 ms — the choice for low-end phones.

## Checked and left out

| Voice | Why |
|---|---|
| Piper voices fine-tuned from "lessac" (e.g. hi_IN-rohan) | Lessac data (Blizzard 2013) is licensed for research only; a fine-tuned model inherits it |
| Piper hi_IN pratham, priyamvada | Training data CC BY-NC-SA (non-commercial) |
| Piper en_US bryce | Fine-tuned from an unreleased voice of unknown provenance |
| Piper ljspeech-high, cori-high | Good, but 5x slower than medium (RTF 0.27-0.29) for a modest gain; candidates for a "high" tier |
| Kitten mini 0.8 | Slower than Kokoro on the sandbox (RTF 0.78, first audio 1.7 s) while sounding worse |
| Kokoro int8 | See above |
| Pocket TTS, ZipVoice | Need reference audio (voice cloning): a later slice with consent checks |
| Matcha | Needs a separate vocoder download; nothing it offers that the above don't |
| Malayalam, Tamil | No clearly licensed voice exists; see BACKLOG.md |

## Catalogue version 8 (slice 58, 24 December 2026)

Kokoro, Supertonic and the ten Piper downloads now come from
https://github.com/cyber-cyper/qvoice/releases/tag/voices-4 (D-073). Only
their addresses changed: same files, sizes and checksums, checked against
GitHub's own digest of each asset.

## Catalogue version 7 (slice 57, 24 December 2026)

Indian English (Indic Tiny, `indic-tiny-en`), 86 MB / 91 MB, two speakers,
from https://github.com/cyber-cyper/qvoice/releases/tag/voices-3; the archive
was downloaded back and matches SHA256SUMS.txt and
`tools/packs/indic-tiny-en/pins.json`. Same licence, architecture and
speedHint as the Indian languages (sandbox RTF 0.077). ASR round trip, nine
sentences per voice, text from `EnglishText`: amounts, dates, times, codes
and phone numbers all right in both voices; "ISRO" misheard in both, and
"Alarm!" lost or misheard as a first word. The publisher's
licence file says speaker consent for voice models isn't documented by the
recordings' source (IISc LIMMITS/SYSPIN, CC BY 4.0). The 23 earlier entries
are unchanged.

## Catalogue version 6 (slice 54, 24 December 2026)

Tamil (Indic Tiny, `indic-tiny-ta`), 86 MB / 91 MB, two speakers, from
https://github.com/cyber-cyper/qvoice/releases/tag/voices-2. Same licence,
credits, architecture and speedHint as the ten of version 4; the archive
was downloaded back and matches SHA256SUMS.txt and
`tools/packs/indic-tiny-ta/pins.json`. Released by the owner's decision,
without the blind test against Google (roadmap R6). The 22 earlier entries
are unchanged.

## Catalogue version 5 (slice 46, 23 December 2026)

Icelandic, the remainder of the L3 licence check. The 20 earlier entries
regenerate byte-identical.

| Voice | Download / installed | Speakers | Language | Licence |
|---|---|---|---|---|
| Salka (Piper, `vits-piper-is_IS-salka-medium`) | 67 MB / 63 MB | 1 F | is-IS | recordings CC BY 4.0 (Reykjavík University and RÚV, Talrómur) |
| Steinn (Piper, `vits-piper-is_IS-steinn-medium`) | 67 MB / 63 MB | 1 M | is-IS | recordings CC BY 4.0 (Talrómur) |

- **Licence:** the archives' MODEL_CARDs say "Trained from scratch" on
  Talrómur (http://hdl.handle.net/20.500.12537/104), "License: See URL".
  That CLARIN-IS record's licence is CC BY 4.0 (its description says
  "public domain"; the licence field is the specific statement), and
  Reykjavík University's own Piper models of the same four voices (/312)
  are CC BY 4.0 as well. Commercial use allowed with credit; the app's
  `licenses/CC-BY-4.0.txt` and the Licence dialog's credit line cover it.
- **Round trip** (sherpa-onnx 1.13.8, 2 threads, Whisper large-v3-turbo,
  8 everyday sentences per voice): sherpa-onnx's Whisper drops letters
  whose UTF-8 bytes split across tokens (Í, æ, Þ, ð at times) and stops
  early, as with Kazakh. Over what it transcribed: Salka 0-0.11 CER
  (her only "errors" are dropped letters and one extra ending), Steinn
  0-0.07 except two sentences (a misheard first word, a cut-off ending).
  Búi and Ugla misread vowels and consonants in most sentences ("fyrum",
  "lissa", "bröld"; "þörum", "kæfti", "syngdi") and speak noticeably
  faster: left out. The greeting sample came back word for word from both
  chosen voices.
- **Pitch** (median F0): Salka 223-266 Hz, Steinn 117-142 Hz. Labels match.
- **Speed:** sandbox RTF 0.06-0.11, the same as Piper LJ medium in the same
  run (0.07-0.09): speedHint 1.8, like the other Piper medium voices.
- **eSpeak NG data:** byte-identical to QVoice's shared copy (make_catalog.py),
  which has Icelandic (`is_dict`).

## Catalogue version 4 (slice 45, 23 December 2026)

The ten Indian voices (Indic Tiny TTS, roadmap L1/L2), from QVoice's own
release https://github.com/cyber-cyper/qvoice/releases/tag/voices-1
(published by the owner on 23 Dec 2026; D-069). The ten earlier entries
regenerate byte-identical.

| Voices | Download / installed | Speakers | Languages | Licence |
|---|---|---|---|---|
| Hindi, Bengali, Marathi, Telugu, Gujarati, Kannada, Odia, Malayalam, Punjabi, Assamese (Indic Tiny), `indic-tiny-<code>` | 86 MB / 91 MB each | 2 (F, M) each | `<code>-IN` | CC BY 4.0 (model: Sulabh Katiyar; recordings: AI4Bharat Rasa, and IISc SYSPIN for the Marathi male and Kannada female voices); vocoder MIT (Vocos) |

- **Files:** all 11 release assets were downloaded back from GitHub, before
  and after publishing. Each archive matches SHA256SUMS.txt; each holds one
  folder `indic-tiny-<code>` with exactly LICENSE.md, the three ONNX files
  (each matching the publisher's SHA-256 in `tools/packs/indic-tiny-<code>/pins.json`)
  and `indic-tiny.json`, which make_catalog.py checks byte-identical to the
  one in `tools/packs/`. Public download: github.com redirects to
  release-assets.githubusercontent.com, as for sherpa-onnx's voices.
- **Manifest:** each pack's own `qvoice-voice.json` (the file the debug
  installer pushes) minus `source`; licence name "CC BY 4.0" so the app
  shows its text, credit line in `holder`. Names now lead with the language,
  "Hindi (Indic Tiny)".
- **Speed** (sandbox, 2 threads, the publisher's ONNX Runtime pipeline, its
  8 Hindi test sentences per voice, against sherpa-onnx Piper LJ medium on
  the same English-length sentences, alternating runs): Indic Tiny RTF
  0.081-0.087, LJ 0.068-0.086, so 1.5-1.8x LJ's hint of 1.8 per pair.
  speedHint 1.6 for all ten (one architecture and one vocoder,
  make_indic_packs.py asserts both). The publisher measures 7x real time on
  one x86 thread; the phone replaces the hint with its own measurement after
  the first sentence.
- **Sound:** not re-checked here; the engine was checked on the M31 for
  Tamil (slice 34) and Hindi, Bengali and Telugu were installed and checked
  by the owner (slice 40). Each language's real check is its native
  listener (Preview gate, D-063).
- **Tamil** isn't in this release or catalogue: it waits for its blind test
  against Google's voice (roadmap R6/R7).

## Catalogue version 3 (slice 41, 23 December 2026)

Three Piper voices that passed the licence check below, and Kokoro's pin
renewed. Measured by make_catalog.py from the real archives; the seven
earlier entries regenerate identically except Kokoro's download size and
checksum.

| Voice | Download / installed | Speakers | Language | Licence |
|---|---|---|---|---|
| Kazakh (Piper, `vits-piper-kk_KZ-issai-high`) | 129 MB / 128 MB | 6 (4 F, 2 M) | kk-KZ | recordings CC BY 4.0 (ISSAI KazakhTTS) |
| Raya, fast (Piper, `vits-piper-kk_KZ-raya-x_low`) | 27 MB / 21 MB | 1 F | kk-KZ | recordings CC BY 4.0 (ISSAI KazakhTTS) |
| Pau (Piper, `vits-piper-ca_ES-upc_pau-x_low`) | 27 MB / 21 MB | 1 M | ca-ES | recordings CC BY-SA 3.0 ES (UPC FestCat) |

- **Licences:** all three trained from scratch (MODEL_CARD), so nothing
  inherited from lessac. KazakhTTS: the IS2AI/Kazakh_TTS repository's
  LICENSE.md is CC BY 4.0 (its text is the app's `licenses/CC-BY-4.0.txt`).
  FestCat: CC BY-SA 3.0 ES per Col·lectivaT's corpus list, and its LREC 2008
  paper says the recordings are free for research and commercial use. The
  CC 3.0 and 4.0 licences accept the licence's URI travelling with a copy;
  `licenses/CC-BY-SA-3.0-ES.txt` is that notice.
- **Round trip** (sherpa-onnx 1.13.8, 2 threads; Whisper large-v3-turbo,
  because Whisper-small can't transcribe Kazakh, its translations were noise
  for every speaker): Catalan, 4 sentences: CER 0 on two; one wrong word
  each on the others ("Tinc", "tren"), the rest is Whisper writing numbers
  as digits. Kazakh, 6 speakers x 2 sentences: sherpa-onnx's Whisper drops
  letters whose UTF-8 bytes split across tokens (ә, ү, ө, initial Қ, as
  with Devanagari) and stops early (it transcribed 60-80 % of each
  sentence). Over what it transcribed, with those letters removed from both
  sides: CER 0-0.12 for all six speakers of the six-voice model, and 0.0-0.1
  for Raya fast. Iseke fast was clearly worse (and Iseke is in the six-voice
  model), so it was left out. A Kazakh listener remains the real check.
- **Pitch** (median F0): issai M2 140 Hz, Iseke 105-114 Hz, F3, Raya and F1
  about 210 Hz, F2 178 Hz; Pau 86-106 Hz; Raya fast 216-235 Hz. Labels match.
- **Speed** (same run, sandbox RTF): Piper LJ medium 0.072, Kazakh six-voice
  0.415 (about Kokoro's league: speedHint 0.31, "needs a recent phone"),
  the two x_low voices 0.048 (speedHint 2.7).
- **Kokoro's archive changed upstream.** GitHub serves
  kokoro-multi-lang-v1_0.tar.bz2 as 349,886,476 bytes, last modified
  26 Oct 2026; the pin from 6 Oct was 349,906,910 bytes, so the installer's
  size check rejected every download since. The new archive is intact
  (bzip2 test, 417 entries), has every file the manifest names, its
  espeak-ng-data is byte-identical to the shared copy, and its installed size
  is unchanged (383.2 MB): repacked, same content.

## Licence check of 23 December 2026 (roadmap L3)

The MODEL_CARD inside each sherpa-onnx archive, for every Piper voice in a
language QVoice lacked (37 voices). Rule as above: weights and recordings
must allow commercial redistribution, and a voice fine-tuned from another
inherits that voice's terms.

| Result | Voices |
|---|---|
| **Pass** | kk_KZ iseke (x_low), issai (high, 6 speakers), raya (x_low): trained from scratch, IS2AI Kazakh TTS, CC BY 4.0 · ca_ES upc_pau (x_low): from scratch, UPC Festcat, CC BY-SA 3.0 ES |
| **Pass** (confirmed in slice 46) | is_IS bui, salka, steinn, ugla: from scratch on Talrómur 1, which CLARIN-IS lists as CC BY 4.0 (handle 20.500.12537/104); Reykjavík University's Piper models for these four voices are CC BY 4.0 too (/312) |
| **Fails** (checked in slice 46) | ur_PK fasih: its card (inside the archive) says "Base model: Hindi (hi_IN) medium (Rohan) checkpoint", and Rohan is fine-tuned from lessac; ur_PK aegis_female is fine-tuned from Fasih |
| **Fine-tuned from lessac** (research-only Blizzard 2013 data) | ca_ES upc_ona; cy_GB bu_tts, gwryw_gogleddol; es_AR daniela; fa_IR amir, and ganji, ganji_adabi (from amir); fa_IR reza_ibrahim; ka_GE natia; ml_IN arjun, meera; ne_NP chitwan, google; nl_BE nathalie; no_NO talesyntese; pt_PT tugao; sq_AL edon; sw_CD lanfrica |
| **Fine-tuned through Amy** (Amy ← Ryan ← lessac; Ryan's data CC BY-NC-SA) | eu_ES antton, maider |
| **Non-commercial** | ku_TR berfin_renas (CC BY-NC 4.0); lb_LU marylux, sr_RS serbski_institut (CC BY-NC-SA, and lessac); pt_PT miro, dii (CC BY-NC-SA 4.0) |
| **Unclear base** | es_MX ald (from es_ES davefx), es_MX claude (Spanish is covered by Supertonic and Kokoro anyway), fa_IR gyro (dataset "https://github.com/gyroing", licence "See URL", "finetuned from Persian TTS Male vits dataset": no licence to check. Corrected in slice 46: Persian is **not** covered by Supertonic, so it has no QVoice voice yet) |

Meta's MMS voices (1,100+ languages) are CC BY-NC 4.0: left out. The Indian
languages come from Indic Tiny instead (roadmap L1, D-063, D-068).

## Search of 25 December 2026: more languages (roadmap L6)

QVoice 1.2.0 speaks 110 languages: 45 with natural voices, 65 only with Basic
(eSpeak NG) ones. Checked for the gaps:

| Source | Result |
|---|---|
| **OpenBibleTTS** (McGill/Mila, June 2026, arXiv 2606.09553; models `multilingual-tts/EveryVoice-OpenBible-*`) | **Usable.** Weights CC BY-SA 4.0 (each model's README), trained from scratch on Open.Bible recordings, CC BY-SA 4.0. Biblica asks for a credit line and that changes are stated. The authors' own vocoder is not needed (below) |
| **Mimic 3** (Mycroft, 2022; in sherpa-onnx as `vits-mimic3-*`, runs in the engine as it is) | **Afrikaans** (`af_ZA google-nwu`, 9 speakers, recordings openslr.org/32, CC BY-SA 4.0): Whisper CER 0.10-0.16 for the best speakers. **Nepali**: not intelligible to Whisper (0.65-0.9, all 18 speakers), out. **Persian** (haaniye): intelligible, but its source is given as "TBD", out. **Setswana**: not judged yet |
| **ZONOS3-Mini** (Zyphra, Nov 2026, Apache-2.0) | Has Thai, Malay, Filipino, Urdu, Hebrew, Norwegian, Georgian. About 1.1 GB, and its decoder runs at about real time on a 4-core server: too heavy for phones now. Watch it |
| **Kitten TTS 2 Mini** (Apache-2.0, 83 MB, 16 languages) | Only Swahili is new. Not needed |
| MOSS-TTS, VoxCPM2 | Billions of parameters: no |

**The OpenBible trial** (branch `trial-openbible`, `tools/openbible/trial.py`,
run 51740368577): each FastSpeech2 model (18.3 M parameters) written as ONNX
gives the same spectrogram as the original (difference below 1e-5). With the
universal 22 kHz Vocos (`vocos-22khz-univ.onnx`, BSC-LT, 54 MB, one copy for all
languages) instead of each model's own HiFi-GAN it is about ten times faster
(RTF 0.02-0.05 against 0.2-0.36 on GitHub's machine) and as intelligible. Int8
models are 39 MB each and score the same. Load them with everyvoice **0.4.1**:
0.5.0 rejects or reorders their alphabets.

Letters the recogniser (Omnilingual ASR 300M) got wrong, best speaker,
everyday sentences / Bible verses:

- clear: Swahili 0/0 %, Hausa 0/3, Ndebele 0/2, Lingala 0/1, Chichewa 5/2,
  Central Kurdish 5/6, Hiligaynon 6/8, Urdu 4/8, Dholuo 10/4, Luganda 11/3,
  Ewe 10/6, Chhattisgarhi 14/9, Yoruba 15/3, Shona 18/11, Kikuyu 20/7
- need a listener: Nepali 15/23, Igbo 23/9, Haitian Creole 28/22 (Whisper
  15/19), Twi 37/13, Oromo 56/23. The recogniser is weak in some of these on
  real recordings too, and the everyday sentences were not checked by a speaker.

**What was built from it (slice 65, `voices-5`, D-074, D-075):** all 20 languages and
Afrikaans. `tools/openbible/voices.py` says which model revision and which speakers;
`make_packs.py` builds and checks each pack (workflow "Open voices"). Haitian Creole's
high error is the recogniser's: it hears the words and writes them in French ("Sepandan,
se pou chak moun" -> "cepandant c'est pour chaque moun"). **Urdu's model reads
Devanagari**, so the app rewrites Urdu script first (`UrduScript.kt`).

Whose recordings (each checked on bible.com, open.bible or eBible.org, 25 December 2026;
all CC BY-SA 4.0): Biblica and Davar Partners International: Yoruba, Lingala, Ndebele,
Ewe, Central Kurdish, Hiligaynon, Nepali, and with Hosanna Igbo. Biblica: Shona, Luganda.
Biblica's Bible, audio partner not named on the pages found: Swahili, Hausa, Chichewa,
Kikuyu, Dholuo, Chhattisgarhi, Twi, Oromo. **Not** Biblica: Urdu (Indian Revised Version;
Davar and Bridge Connectivity Solutions) and Haitian Creole (Bib Sen An, Ron Smith).
Biblica asks derived works to say what was changed, to carry the sentence "The original
work by Biblica, Inc. is available for free at www.biblica.com and open.bible." and to
leave its trademark out of the name: the credit line and each pack's README.txt do.

Afrikaans: speakers 2, 6 and 3 of nine, the clearest (median error 0.12, 0.18, 0.18).

## Search of 26 December 2026: Piper's clean voices (roadmap L9, D-078)

Source: `rhasspy/piper-voices` at `6992629d6fdf`, chosen by Piper's own list of voices
whose whole training chain allows commercial use; Persian: `alifthi/persian-TTS` at
`6187d7638c4f` (CC BY 4.0, from Piper's LibriTTS-R base). Each finished pack read 12
sentences of the Universal Declaration of Human Rights in sherpa-onnx 1.13.8 with the app's
eSpeak data; Omnilingual ASR 300M wrote down what it heard. Letters it got wrong, mean
(run 51945624799, Persian 51946526701):

- up to 3 %: Polish (Gosia 1, Darkman 1), Spanish 1/1, Czech 1, Ukrainian 1, Bulgarian 2,
  Italian 2, Russian Natasha 2, Dutch Pim 2, German Thorsten 2, French Siwis 3, Finnish 3,
  Romanian 3, Hungarian Anna 3, Flemish 3, Basque Antton 3
- 4 to 7 %: Basque Maider 4, French Gilles 5, Hungarian Imre 5, Russian Dmitri 5, Norwegian 5,
  Swedish 5, Slovak 5, Vietnamese 5, Estonian 5/5/6/7, German Kerstin 6, Brazilian Portuguese 6
- 9 to 12 %: Tatar 9, Sinhala 10/10, Persian 11/11, Welsh 11/11, Greek 12. Part of it is spelling (Greek
  has five ways to write "i").

Left out: Norwegian NVCC (20-42), European Portuguese Tugão (19-23), the weaker of two similar
voices, and Persian's four men with five minutes of recordings each. Uzbek was on Piper's list
but no longer in the repository. Whose recordings: `tools/piper/voices.py` and the notes of
release `voices-6`.

**With Piper's spelling tables (slice 69, D-079)**, same revision, same 12 sentences, run
52297845816; letters wrong, mean of each speaker offered: Xhosa 1/1/1, Sesotho 10/14,
Setswana 13/16. The recogniser runs words together in Sesotho and Setswana, which are written
with many short words; that is a good part of their errors. All seven are women; volume set
to about -21 dB. In the same run speech took 0.05 of its own length to make, like other Piper
medium voices.

## Arabic, 28 December 2026 (roadmap L9, D-080)

Voice: `ar_JO-clartts-medium` at the same revision, CC BY 4.0 (ClArTTS, one man's audiobook
in classical Arabic), fine-tuned from rdh. In the 12 sentences the recogniser got 4 % of the
letters wrong (run 52319866884). In 90 sentences of the CATT test set: 22 % without vowels,
8 % with libtashkeel as Piper uses it, 7 % as QVoice does.

Which model adds the vowels, by the sounds eSpeak NG then makes (share of sounds that are
wrong against the vowels written by people; test sets from github.com/abjadai/catt):

| Model | Size | CATT set | WikiNews |
|---|---|---|---|
| none | | 25.1 % | 23.1 % |
| **libtashkeel** (MIT) | 4.8 MB | 4.1 % | **1.4 %** |
| rawi-v3 int8 (text2tashkeel 6.1.0a3, Apache-2.0) | 2.5 MB | **3.2 %** | 2.1 % |
| CATT encoder-only (Apache-2.0; its published output) | larger | 3.5 % | 6.6 % |

Any of them may have learned from texts of these sets, so the numbers only compare roughly.
What decided: on some forty short everyday phrases libtashkeel made the fewest mistakes, and
Piper uses it with this voice. All need the doubling mark written before the vowel, or eSpeak
NG loses the vowel.

Still without a natural voice: Thai, Malay, Filipino, Burmese, Khmer,
Amharic, Cantonese, Hebrew, Serbian, Uzbek, Azerbaijani, Pashto, Somali, Zulu,
Javanese, among others.

## Updating the catalogue

1. Download the archives into one folder (QVoice's releases `voices-1` to
   `voices-4`). A new voice first needs a new release of our own: copy
   `.github/workflows/voice-archives.yml` with its files and the next number.
2. Edit `VOICES` in `tools/catalog/make_catalog.py`; bump `CATALOG_VERSION`
   (and a voice's manifest `version` when its files change — installed
   copies then offer an update).
3. `python tools/catalog/make_catalog.py --archives <folder>`
4. `gradle test` (CatalogJsonTest checks consistency, defaults and licences).
5. In the authoring sandbox, `QVOICE_ARCHIVES=<folder> bash tools/sandbox/verify.sh`
   also installs every real archive with the app's installer and compares
   the result with the archive.

If upstream replaces an archive, its checksum changes and downloads fail
with "The downloaded file was damaged or has changed" until the catalogue is
regenerated. Mirroring the archives in QVoice's own GitHub releases (see
BACKLOG.md) removes that dependency.
