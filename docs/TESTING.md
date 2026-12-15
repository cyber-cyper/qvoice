# 32B3A2C — matched ONNX Runtime candidate (private ARM64 research)

Owner 32B3A2B symbol report verified: original sherpa core exports OrtGetApiBase@VERS_1.28.2 and sherpa JNI imports that version. The standalone ORT 1.23.2 core and Java JNI use VERS_1.23.2. Both crossing directions are blocked. Earlier 32B3A2A English succeeded (64385 samples, 24 kHz, eight speakers, SHA-256 ad659e733e2fb408a333b88dd6277e75b6e9f8731c18cd62235e9eb1ea09baab), Tamil dlopen failed. Reverse candidate was never built. Do not retry either candidate.

Decision: try Java classes and JNI from sherpa upstream runtime supplier's 1.28.2 release, preserving the original pinned sherpa AAR and its core. The release is a third-party build, not an official Microsoft Maven artifact. No downloaded code or weights are shipped here. Publisher checksum is not an independent reproducibility/security review. References checked 2026-12-12:
- https://github.com/k2-fsa/sherpa-onnx/blob/master/build-android-arm64-v8a.sh
- https://github.com/csukuangfj/onnxruntime-libs/releases/tag/v1.28.2
- https://github.com/csukuangfj/onnxruntime-libs/releases/expanded_assets/v1.28.2
- Download https://github.com/csukuangfj/onnxruntime-libs/releases/download/v1.28.2/onnxruntime-android-1.28.2.zip
- Published SHA-256: 01518867f78241138b6aa25925802e843a4fa9085af8d303d49e35bbb52aff4d

Place the release ZIP unextracted in Downloads. Download the RunBundle, extract it into a fresh directory, run Run-Tamil-32B3A2C.ps1 from that directory with Windows PowerShell 5.1. Existing local venv, pinned snapshot, parity archive, English assets, pinned sherpa AAR, SDK and Gradle paths reused. No automatic network fetch. The launcher checks publisher hash and bundle input hashes. The Python gate validates native metadata, exact ARM64 core identity, recorded sherpa JNI hash, exact VERS_1.28.2 import/export, Java JNI DT_NEEDED, required Java classes. Other ABI identity is reported but not required in this ARM64 experiment. No ELF patching. If the gate rejects or is inconclusive do not bypass it. The stage removes only the four redundant ORT cores from a private derived AAR, retaining all other release entries, original sherpa AAR unchanged. Actual generated APK must have exactly the expected three ARM64 library paths/hashes. Existing QVoice and other probes untouched; package com.riniso.qvoice.indicprobe.matched. Offline isolated ordinary-user device testing; explicitly type RUN after disconnecting network. Do not redistribute or upload to Play.

English before, full Tamil probe (22 tokenizer, 28+43 normalization, 2 fixed neural comparisons, both fresh voices, 18 sustained trials, cancellation recovery, persisted WAV and preview buffer checks), English after; report baseline hash comparison and English repeat hash. Completion alone is not compatibility approval: inspect numeric parity (exact frame counts, PCM relative L2 <1e-4 preliminary), hashes, speed, memory, English consistency, any error. Upload QVoice-Shared-Symbols-32B3A2C-*.json, QVoice-Shared-APK-Inventory-32B3A2C-*.json and QVoice-Shared-Runtime-32B3A2C-*.txt if created. If blocked, upload available symbol report and console output; if compilation/API mismatch, collect build output. No production version change: 1.0.1 code 2; last verified production 32A. Actual 1.28.2 archive unavailable locally; local 89/89 Python tests incl 10 matched gate/staging tests with mocked metadata and synthetic archives; static checker 129 Kotlin files, zero warnings and two expected missing assets. No actual Android build or runtime or new Kotlin compilation claimed. Other ABI, reverse initialization, concurrent requests, 16 KB device/ZIP alignment, pronunciation and rights/attribution/security clearance pending. Next 32B3A3 only after evidence, or alternative matched build/isolation if blocked. Keep source + cumulative handover + RunBundle on every development checkpoint.

---

# 32B3A2B — reverse shared-runtime candidate (2026-12-12)

Owner 32B3A2A console: staged real English/Tamil assets, built 24s (36 tasks), APK exact 3 ARM64 libs, installed 195213493-byte APK. 22 tokenizer / 71 normalization cases passed. English smoke: 24000 Hz, 8 speakers, 64385 samples, peak .5045778155, RMS .0810531212, SHA-256 ad659e733e2fb408a333b88dd6277e75b6e9f8731c18cd62235e9eb1ea09baab, load+compute 4578.269266ms. Tamil failed at native initialization: UnsatisfiedLinkError, cannot locate OrtGetApiBase referenced by libonnxruntime4j_jni.so. No combined inference success. Owner pasted console only; raw failure report and APK inventory not separately attached. Earlier inventory shows OrtGetApiBase selected export in original sherpa core; root cause beyond observed linker failure unconfirmed. Reject original core + Java JNI candidate. No modifications to production or original AARs.

New candidate: private separate com.riniso.qvoice.indicprobe.reverse package, ARM64 only; use original pinned ORT 1.23.2 AAR with Java JNI and core unchanged, derived sherpa AAR with exactly four core entries removed (all other bytes verified identical). Keep sherpa JNI unchanged; unused sherpa C/C++ API libraries excluded as before. Mandatory APK exact native paths+hashes: ORT core e40f09d07dc53726b8bfbf48a7907673b8f86718a057655a62790a39874a7302, sherpa JNI 3c6492ea91ea68fd3b72b9495efdde6dd913f6b58c387e3b07389cf335f4d26f, Java JNI 2cc3f16ab527959a81b572adebcfb71a25ea4b8547c9b92d705b423e9c822d39. Both input AAR hashes and English/Tamil content checks retained. No pickFirst, binary rewriting, untrusted download or production replacement.

Before staging, read-only ELF GNU symbol-version inspection on exact pinned ARM64 binaries checks definitions/imports of OrtGetApiBase in both directions. Report records version, needed library, visibility/default marker. If clear version mismatch or missing export for reverse candidate, launcher stops before build/install and asks for symbol report. Inconclusive or matching metadata is not compatibility approval; full test required. Parser is section-based and limited to one selected symbol; not a complete linker simulator or C API version test. Actual Android version records not available locally. If reverse test runs: English before (compare original owner's SHA, diagnostic not hard gate), Tamil numerical and sustained tests, English after and repeat hash. Review both English comparisons and all Tamil reference errors/hashes before approval. No audible verification implied. If reverse blocked/fails, evaluate matched upstream ORT core/JNI versions or separately isolated process with distinct library names and controlled native loading; process alone does not resolve same APK file-path collision. No direct merge.

Local: 79 Python tests (10 added), real GCC host ELF matching/mismatching version test passed, synthetic reverse staging with mocked AAR metadata and English asset checks passed, production static check 129 Kotlin files / 0 warnings / 2 known missing binary assets. No actual Android build or Kotlin SDK compilation in this turn; generated changes use existing APIs. No new production permissions, dependencies, version changes; VersionName 1.0.1, VersionCode 2, last production verified build 32A. No Play/Git actions. Actual listening, broader ABI, reverse initialization order, 16KB, concurrency, redistribution rights, remote catalog and sister app pilot remain gates.

Windows: extract QVoice-32B3A2B-RunBundle.zip; run Run-Tamil-32B3A2B.ps1. Same cached models, Python, Gradle and AAR inputs; no new downloads. First uploads QVoice-Shared-Symbols-32B3A2B-*.json even if blocked. If build permitted, disconnect networking before RUN; upload QVoice-Shared-APK-Inventory-32B3A2B-*.json and QVoice-Shared-Runtime-32B3A2B-*.txt or full failure log. Only reverse research package installed, no uninstall or production changes. Never distribute private APK. Next: choose architecture on actual results, then 32B3A3 compatibility regressions, 32B3B packs, 32B3C system TTS/reader, 32C Malayalam/Telugu etc. Do not advance integration until compatibility evidence supports it.

---

# Slice 32B2C4C — verified resource checkpoint; foreground playback (2026-12-11)
Owner verified 32B2C4B: build 16s, installation success, 46/46 cached files reused (97,381,313 bytes), staged 0, prepare 542ms, all 3 warm graph hits verified in 174ms, model load 583ms. 22 token cases / 1625 IDs and 28+43 normalization cases passed. 18 sustained trials, 110.324s audio, 44.991s compute, 2.452x real-time aggregate, 47.342s wall, RTF 0.3930–0.4283. All repeat hashes match, no reported clipped samples, cancellation/recovery passed. On-device persisted WAV readback and primary ADB transport now passed; previous intermittent transfer cause still unconfirmed. Uploaded archive CRC, embedded report equality, hashes, PCM16 mono 24kHz, sample counts and absence of full-scale clipping independently verified. Listening not performed here. PSS snapshots not peak, limited-duration workload does not rule out leaks.
New code: PreviewBytes bounded in-memory generated WAV view with checked random access, no disk temporary audio, immutable-by-contract input. PreviewPlayback main-thread controller owns one backend, invalidates generation before release, ignores late/duplicate callbacks, handles preparation/start/focus failure, completion and focus loss. AndroidPreviewBackend uses framework MediaPlayer with MediaDataSource, asynchronous prepare, speech/media attributes and transient audio focus on explicit Play, no delayed focus, stop on any focus loss including duck. Releases player/source/focus. Research activity exposes Play audio and Stop playback, disables play while generating/saving, stops on new generation, export, onPause and destruction. No autoplay/background playback, no audio persistence except explicit Save WAV (existing). Generated audio remains last successful result until next generation attempt or activity destruction. No new permissions, dependencies, production modifications or inference changes. Playback tests 12/12 against fake backend and real byte reader; Python tests 43/43; Android syntax compile against API-shaped stubs only; static checker 129 Kotlin files, zero warnings, two known omitted binary assets. Instrumentation adds preview_buffer_checks=2 by reconstructing hash of each persisted WAV via the same bounded reader with 4096-byte reads and EOF check. This is not a MediaPlayer or audible playback test.
Next: extract QVoice-32B2C4C-RunBundle.zip, run Run-Tamil-32B2C4C.ps1. Existing pinned model snapshot and venv reused, private research APK only. Upload report and verified WAV ZIP. Manual acceptance: generate both voices, explicitly Play, verify audible/complete speech, Stop during playback, replay, leave app while playing (must stop, no automatic resume), generate new text, save WAV via document picker. Report pronunciation, pauses, naturalness, any interruption or playback error; do not expose personal text. Test audio focus loss with another media source if practical. Native framework compatibility and actual speaker playback still unverified. No Android build locally. VersionName 1.0.1/versionCode 2/suffix slice32B1, last verified production build 32A. Next 32B3A native-library coexistence evaluation before production voice packs, independent redistribution review and listening acceptance gates, then system TTS and language expansion. No Play/Git actions. Remote catalogue and sister-app pilot pending.

## Earlier history (superseded where inconsistent)

# Slice 32B2C4B — verified WAV recovery; resource lifecycle and cancellation (2026-12-11)
Owner recovered both 32B2C4A recordings using primary adb exec-out, no rebuild or inference. Actual uploaded ZIP passed CRC, exact SHA-256, PCM16 mono 24 kHz and sample-count checks. Embedded report exactly equals second earlier benchmark report. Female 342092 bytes / 171024 samples / 7.126s / SHA 1b743aeb21cd287c72035fce5f20a1172bd7262b83b4e844b3a6e6512a642869; male 361036 bytes / 180496 samples / 7.5206667s / SHA c3f48bef961821cc2269443db6faef32ad71402c428838a187d557c26f99a029. Nonzero, no full-scale clipping. Prior cause of transfer mismatch unconfirmed; recovery path verified, alternative transports and new on-device readback still need device verification. Listening and manual document-picker saving not verified.
New code: VerifiedAssetCache uses SHA-256 revalidation of each existing private asset; cache hit avoids asset rewrite; corrupted entries replaced only after streaming bounded copy and checksum verification to same-directory unique temporary file then atomic rename. Cancel/failure cleanup removes temp files, leaves previous target unchanged on failed replacement. Invalid paths/types rejected; no external files or downloads. App-private root assumption, no claim of power-loss durability or cleanup of orphan temp files after abrupt process death. Android engine serializes interactive sessions with a fair ReentrantLock and cooperative 50ms lock-wait cancellation; keeps nested scoped native session cleanup, does not retain sessions between interactive requests. Instrumentation now uses same verified asset staging helper, reports reuse/copy counts and timings, asserts three graph cache hits on a second pass. Immediate checkpoint after encoder; periodic checks every 16 FFT frames, every 4096 output samples and during WAV conversion. Existing cancellation after encoder remains exactly 2 checkpoints; existing test updated for added boundary. No forced interruption inside ORT native call. Two-thread CPU, model parameters and production code unchanged. Real replay 18/18 exact mathematical matches (recorded neural data), 11/11 new resource tests, 13/13 synthesis tests, 9/9 benchmark tests, 43/43 Python tests; Android source compiled against existing API-shaped stubs only. Static checker 129 production Kotlin files, zero warnings, two known omitted assets. Actual Android build/device cache semantics, timings, full updated instrumentation and interactive cancellation remain unverified.
Next: extract QVoice-32B2C4B-RunBundle.zip, run Run-Tamil-32B2C4B.ps1. Existing model snapshot/venv retained. Private research app only. Full device regression includes 22 frontend, 28+43 normalization cases, fresh synthesis, 18 trials, cancellation recovery, persisted_wavs readback, asset_cache warm_graph_hits=3. Upload report and WAV ZIP; manual cancel during generation and retry if convenient. No model redownload. VersionName 1.0.1, versionCode 2, suffix slice32B1, last production build 32A. Next 32B2C4C playback and listening acceptance; 32B3A native-library compatibility; redistribution rights gate before production voice packs; then system TTS and language expansion. No Play/Git actions. Existing remote catalogue gates and sister-app pilot remain pending.

## Earlier history (superseded where inconsistent)

# Slice 32B2C4A1 — benchmark verified; WAV export recovery (2026-12-11)
Owner supplied two complete 32B2C4A runs. Both built (6s/5s), installed, passed 22 tokenization and 71 normalization cases and 18 consecutive inference trials each, plus cancellation after encoder and subsequent recovery. 36/36 total; 220.648s audio, 91.240271744s compute (~2.42x realtime); RTF range .39613-.46536, zero reported clipping, repeated hashes match. PSS max trial snapshot 210607 KiB; post-session PSS 201500 and 188358 KiB. Modest warmup increase then smaller rise; no proof of leak-free or peak memory. Two-thread runtime retained. See exact owner logs and computed analysis in verification/32B2C4A1.
Both runs failed host WAV collection: hash/length mismatch from adb exec-out; exact cause unknown, no actual new WAV received. Expected report hashes match prior independently verified 32B2C3B WAVs and all numeric benchmark trial hashes. Do NOT treat old recordings as new or bypass integrity. 32B2C4A1 adds verified shell -T binary and base64 fallbacks after exec-out, exact byte counts/hashes on mismatch, explicit rejection of invalid metadata and existing output, no arbitrary app files. Phone instrumentation now reads both persisted WAVs after benchmark and session close, checks lengths and hashes and reports persisted_wavs before completion. Six additional Python tests (43 total all pass); actual Android syntax compilation against API-shaped stubs passes; production static check 129 files, 0 warnings, two known omitted assets. No new production code, no runtime tuning, no new dependency. Actual ADB transport and new device build not tested here.
First extract full QVoice-32B2C4A1-RunBundle.zip and execute Recover-Tamil-32B2C4A1.ps1 (default second completed report 20261211-213340; optional -Report). Read-only extraction from research package via existing Python/ADB; no reinstall/build/inference. Keep phone connected, networking disconnected. Upload recovery log and verified ZIP if produced. If recovery fails, send log; full Run-Tamil-32B2C4A1.ps1 is available in same bundle for fresh instrumented diagnosis, requiring RUN consent. Do not need to repeat benchmark for performance evidence. Full fix unverified on device. No model downloads. Private research only. VersionName 1.0.1, versionCode 2, debug suffix slice32B1, last production build 32A. Next: 32B2C4B/C performance/cancellation/playback, native-speaker listening, 32B3A production native-library compatibility, distribution rights gate; no Play/Git actions. Keep sister-app pilot and remote catalogue gates.

## Earlier history (superseded where inconsistent)

# Slice 32B2C4A — bounded repeated inference benchmark (2026-12-11)

Owner verified 32B2C3B: build 5s, 36 tasks executed, 117,814,160-byte APK installed on Galaxy M31. 22 tokenizer cases, 1625 token IDs, 28 basic and 43 extended number cases passed. Fixed-input frame counts and PCM errors unchanged. Fresh female 171024 samples, 7.126s, 3569.125ms, RTF .500860, PSS 189998 KiB; male 180496 samples, 7.520667s, 3602.642ms, RTF .479032, PSS 189381 KiB. Load 734.673ms. Both actual WAV files independently checked against the supplied standalone report and embedded report: exact hashes, bytes, mono PCM16 24kHz, sample counts, nonzero RMS and zero full-scale clipping. Female peak .39259, RMS .037628; male peak .785363, RMS .071285. Evidence private in verification/32B2C4A. No native-speaker listening, manual export or arbitrary-user-input acceptance yet.

32B2C4A adds research-only SustainedBenchmark.kt. Three fixed prompts (short, numeric, four-sentence reading), female/male, three rounds = 18 bounded trials, alternating speaker order. Same existing neural sessions reused; no extra audio files retained. Per-trial compute time (synthesis including tokenization, excluding normalization, WAV encoding and PSS sampling), RTF, audio samples, token/chunk counts, PSS before/after, amplitude and full-scale count, SHA256 of generated PCM16 WAV and match to first trial for that voice/prompt. Seed 2026; hash consistency diagnostic, not automatically required. Before trials deliberately cancel at the second synthesis checkpoint after encoder and alignment preparation but before flow decoder call; succeeding trials test recovery with same sessions. Wall time of benchmark and PSS after sessions closed included. PSS snapshots not peak memory, not proof of no leak; finite 18-trial test not prolonged thermal/battery benchmark. No runtime tuning applied. Existing fixed-token comparison, 22 tokenizer cases, 71 normalizer cases and two fresh exported WAVs remain. No production source changes. VersionName 1.0.1, versionCode 2, debug suffix slice32B1; last verified production 32A. Research APK 0.1/code1, no added dependencies/permissions. Local fake-neural benchmark tests 9/9 passed; Python 37/37; syntax compilation against API-shaped Android/ORT stubs passed; production static checker 129 files, zero warnings, two expected missing binaries. Actual Gradle build and benchmark on device pending.

Next: extract whole QVoice-32B2C4A-RunBundle.zip and run Run-Tamil-32B2C4A.ps1 inside. Existing venv/model snapshot reused, both source/parity hashes verified, use isolated ordinary-user environment, disconnect networking after build and type RUN. Keep phone connected through the repeated test. Expect sustained_benchmark.completed_trials=18, cancel_after_encoder_checkpoints=2, trial rows, PSS after sessions closed, plus prior verification and WAVs. Upload report and WAV ZIP. Assess results before optimization; 32B2C4B performance/cancellation, 32B2C4C playback/listening; 32B3 production native library coexistence and rights gates remain. Do not distribute private research assets/APK. Preserve sister-app pilot and remote catalogue gates. Two cumulative ZIPs plus run bundle. No Play/Git actions.

## Earlier history (superseded where inconsistent)

# Slice 32B2C3B — extended bounded Tamil numeric grammar (2026-12-11)

Owner verified 32B2C3: build 22s, 36 tasks executed, APK 117,796,721 bytes installed Galaxy M31; 22 frontend cases, 1625 tokens and 28 normalization cases passed. Fixed-token errors unchanged. Fresh raw-input synthesis: female 131856 samples, 5.494 s, 2484.906 ms, RTF .452295, PSS 185098 KiB; male 128272 samples, 5.344667 s, 2318.549 ms, RTF .433806, PSS 187254 KiB. Load 664.462ms. WAV ZIP report matches standalone report exactly, both file hashes, sample counts and PCM16 mono 24kHz format independently verified; no full-scale clipping, nonzero RMS. Tamil JSON diagnostic encoding fixed. No manual UI export, listening acceptance or sustained memory benchmark confirmed. Evidence private in verification/32B2C3B.

Extended TamilNumberFrontend: whole numbers 0..999999999 (99,99,99,999), Tamil or ASCII numeral script without mixing, strictly valid Indian/Western comma grouping, standalone decimal fractions 1..4 digits read digit by digit, percentage suffix, rupee prefix with exactly two fractional digits converted to paise; zero rupees/paise handled per tested reference. Cardinal lakh/crore and expanded fused thousands follow reviewed upstream MIT numbers.py. Prior notices retained. Continue rejecting leading zero integer, malformed grouping, attached units, mixed scripts, duplicate units, negative numbers, dates and colon times. Reject decimal quantity with adjacent common clock words; no general contextual disambiguation. A bare decimal is a quantity; users must spell dates/times and identifiers in Tamil words. No inference or redistribution clearance claimed. Existing 400 raw/expanded characters, 250 chars per sentence, 1200 frames per chunk and 30s output limit retained. Android UI guidance updated. Existing 28 reference contexts still checked, 43 additional reference cases on-device, fresh test prompt `விலை ₹12,345.50. தள்ளுபடி 5.25%.` both voices. 30954 distinct sampled cardinal reference values (includes all 10000 old values), reference digest exact; 71 contextual outputs, 1 whitespace check, 44 rejection checks passed. The 30954 are sampled across range, not exhaustive to 999999999. Python 37/37 passed locally, syntax compile against API-shaped Android/ORT stubs passed (stub unused-parameter warnings). Static checker 129 production Kotlin files, 0 warnings, 2 expected missing assets. No actual Android compile or device inference for this new slice performed locally. Production app untouched; versionName 1.0.1, versionCode 2, debug slice32B1, last verified production 32A. Research APK 0.1/code1, no new deps or permissions.

Next: download QVoice-32B2C3B-RunBundle.zip (source+exact parity archive+hash-verifying launcher). Extract whole bundle, run Run-Tamil-32B2C3B.ps1 therein. Reuse current venv/model, private isolated ordinary-user environment, disconnect networking after build, explicitly RUN. Expected frontend_cases=22/frontend_tokens=1625/normalization_cases=28/extended_normalization_cases=43 and two fresh WAVs. Upload report and WAV ZIP. Manual UI save/play listening remains needed. Then 32B2C4 sustained resource/cancellation/performance research; possible built-in playback and contextual date/time normalization separately, do not claim general raw-text support. Production native library coexistence and redistribution rights gates before 32B3; sister-app pilot and remote catalogue gates unchanged. Two cumulative packages each checkpoint, run bundle to avoid missing parity. No Play/Git actions.

## Earlier history (superseded where inconsistent)

# Slice 32B2C3 — bounded Tamil number normalization (2026-12-11)

Owner verification 32B2C2 recovery: initial successful 17s build cancelled at approval prompt (not failure of inference); subsequent 5s build 36 tasks and install 117,795,879 bytes on Galaxy M31 succeeded. Both input archives verified. 22 tokenizer cases/1625 tokens, reference neural errors unchanged. New prompt fresh JVM noise, 2 chunks/82 tokens both speakers. Female 83,728 samples, 3.488667 s, 1493.693 ms, RTF .428156, PSS 212810 KiB; male 71,440 samples, 2.976667 s, 1296.032 ms, RTF .435397, PSS 177315 KiB. PSS is snapshot not peak; times exclude model loading and reference comparisons. Independently verified actual uploaded WAV ZIP integrity, both SHA256, PCM16 mono 24kHz, sample counts, nonzero RMS, no full-scale clipping. Female peak .328898 RMS .039931; male peak .611347 RMS .055508. Windows ADB/console codepage garbled Tamil report strings; no effect on WAV bytes. No listening, manual typing/export/cancel acceptance confirmed. Evidence preserved privately.

Added TamilNumberFrontend.kt: conservative native-script single-line input, NFC, trims/collapses ASCII spaces, standalone ASCII or Tamil-script decimal integers 0–9999, attached rupee prefix or percent suffix, optional terminal . ! ?. Reject leading zeros, mixed numeral scripts, negative/decimal/grouped/range/clock/date/attached-unit strings, adjacent numeric words, duplicate currency/percent unit, unsupported text. No general contextual or grammatical normalization, mixed Latin, romanised input, larger numbers or speech guarantee. Raw and expanded length <=400, existing tokenizer limits, 250 chars per sentence, existing frame/audio limits retained. Canonical cardinal forms adapted from reviewed MIT code; notices in tools/indic/NUMBER-NOTICES.txt. Reference generator hashes numbers.py and uses exact already-reviewed private source to compare; no model execution. 10000 cardinal outputs match digest across complete domain, 28 contextual examples match exact Python normalizer, 1 whitespace check and 25 invalid input rejection checks passed. All 37 existing Python tests passed. Research UI normalizes before synthesis, existing fixed reference regression now derives tokens from raw input, new 28 on-device normalization checks and new fresh synthesis raw prompt with digits, currency, percent. JSON diagnostic output escapes non-ASCII characters to avoid codepage mojibake; actual Windows correction unverified. Syntax-only compile against previous API-shaped Android stubs passed. Production static checker 129 Kotlin files, zero warnings, two expected missing assets. No new local neural run or full Android build. Production app unchanged: versionName 1.0.1, versionCode 2, debug slice32B1; last verified production 32A. Research APK 0.1/code1, no new permissions/dependencies. Do not distribute private research APK/weights/tensors/archives. Complete redistribution rights and native library coexistence still outstanding.

Next: use QVoice-32B2C3-RunBundle.zip (source + exact pinned parity archive + launcher). Extract whole bundle in new directory, run Run-Tamil-32B2C3.ps1 inside it. Reuses existing snapshot/venv, verifies both ZIPs, builds separate private probe. Disconnect networking after build; isolated ordinary user, explicitly RUN. Expect normalization_cases=28, frontend_cases=22, frontend_tokens=1625, both fresh WAVs using raw prompt containing 10, ₹500, 5%. Upload new report and WAV ZIP. Test manual UI, save local WAV, listen and report errors. Follow-up 32B2C3B broader numeric grammar if needed, then 32B2C4 sustained memory/performance/cancellation and production native compatibility, voice-pack/TTS integration conditional on rights and acceptance. Preserve remote catalogue activation and sister-app pilot gates. Two cumulative ZIPs each checkpoint; no Play/Git actions.

## Earlier history (superseded where inconsistent)

# Slice 32B2C2 — bounded Android normalized Tamil synthesis and WAV export (2026-12-11)

Owner verification 32B2C1: Galaxy M31 research APK built in 14s (36 tasks), installed 117,779,307 bytes; instrumentation completed 22 frontend cases and 1625 tokens. Female compute 1893.93ms, RTF .536424; male 1421.49ms, RTF .412583; load 610.46ms. PSS after female 188872 KiB, male 202970 KiB. All frame counts and numeric errors identical to 32B2B. PCM relative L2 .00004538145/.00005252561. Not peak memory or sustained workload. Nonfatal unstripped native libraries warning. Actual fixed-input path verified; no manual listening evidence.

Added research-only ResearchSynthesis.kt: restricted already-normalized Tamil via existing tokenizer, 400 total UTF-16 chars, 250 per chunk, 16 chunks maximum, max 1200 padded frames per chunk and 30 seconds total PCM. Four fresh neural flow calls/chunk with deterministic JVM Gaussian noise (seed 0 manual, 2026 automatic; not NumPy RNG parity), same speaker IDs/scales, mel, ISTFT, 150ms silent intersentence gaps, clip to [-1,1], reject nonfinite/invalid/silent output. Standard RIFF mono PCM16 at 24kHz, little endian, nearest-even rounding. Cooperative cancellation checked between native calls and DSP phases, not instant native cancellation. Pure test fake backend only, not speech quality. No speed/style controls, long text splitting, raw number/currency or mixed scripts, streaming, native focus/playback or production TTS. No text persistence except fixed automatic prompt in report; manual generated WAV retained in memory only until explicit user export; keyboard/document provider may have own data policies. UI launcher for separate com.riniso.qvoice.indicprobe, no intent text ingestion, manual male/female selection and generate/cancel/save via Android document picker; choose local storage, then open WAV in audio player. No built-in audio player. On leaving screen generation cancels cooperatively, on destruction worker shutdown/unsaved result lost. Sessions closed per manual request, staged pinned model files rehashed before loading. Fixed automatic test retains two WAVs in app-private files (overwrites on next successful per-voice generation); no arbitrary user text sent to host. Model files and fixed tensor traces are private research assets only. APK remains version 0.1/code 1, production QVoice unchanged (1.0.1/code 2/debug slice32B1; last production verified 32A). No new production dependency/permission or internet permission in research APK. No full Android SDK locally: actual Gradle build and device test pending; syntax-only compile against local API-shaped stubs passed.

Existing instrumentation retains 22 tokenizer and fixed reference inference checks, then independently synthesizes new 2-sentence normalized prompt using fresh JVM noise for each speaker. Logs file SHA, bytes, samples, chunks/tokens, timing and PSS; host exporter pulls only fixed filenames through adb exec-out run-as using Python binary subprocess, verifies hashes/length and WAV format, creates new archive. PowerShell 5.1 never redirects raw WAV bytes. 13/13 Kotlin pipeline tests (fake neural callbacks, four steps, speaker routing, independent seed, pauses, WAV bytes, limits, invalid values, cooperative cancel); 37/37 Python tests incl 5 new host exporter checks. Production static checker 129 Kotlin files, zero warnings, 2 expected missing binaries. No actual new neural calls locally. No model weights shipped in source. Preserve private evidence only in handover; do not distribute research APK or private archives. Full redistribution rights remain unverified.

Next: download 32B2C2 source and Run-Tamil-32B2C2.ps1; keep original snapshot/parity ZIP. Build/install same separate research package, disconnect network after build and explicitly RUN. Upload QVoice-Tamil-Android-32B2C2-*.txt and QVoice-Tamil-Android-WAVs-32B2C2-*.zip, including errors. Manual UI: type normalized Tamil (e.g. வணக்கம்! இன்று ஒரு நல்ல நாள்.), select male/female, Generate WAV, Save WAV to local storage, listen in file player. Try cancellation and invalid digits. Upload manual WAVs only if desired and share listening observations. Do not claim successful fresh synthesis before report. Next 32B2C3 bounded Tamil normalizer/number expansion, 32B2C4 sustained benchmark/resource/cancellation, 32B3 production coexistence/voice pack/TTS after rights and verification. Maintain catalogue activation, sister-app pilot and manual acceptance gates. Two cumulative ZIPs every development checkpoint; no Play upload or git push.

## Earlier history (superseded where inconsistent)

# Slice 32B2C1 — Android feasibility verified; restricted Tamil tokenizer (2026-12-11)

Owner supplied QVoice-Tamil-Android-32B2B-20261211-193033.txt and console log. Actual Android ARM64 research build completed in 34 s; APK 117,760,059 bytes installed on Galaxy M31; independent neural inference completed for both speakers with ORT Android 1.23.2 and 2 threads. Female 332 frames, 84,736 PCM samples, 1,814.06 ms computation / 3.53067 s audio, RTF .513801; male 324 frames, 82,688 samples, 1,360.44 ms / 3.44533 s, RTF .394865. Load 583.45 ms. PSS before 29,045 KiB, loaded 155,172 KiB, after female 189,929 KiB, after male 203,986 KiB. These are reported snapshots, not peak memory; one case per voice, not sustained benchmark. Frame counts, durations, masks and conditioning exact. PCM max abs 4.51058e-5 / 9.77367e-5; relative L2 4.53815e-5 / 5.25256e-5. Preliminary research acceptance for these cases: frame equality and PCM relative L2 below 1e-4, compute RTF below 1. Both meet criteria. No independent timing or listening; different voice trials may include warmup. Flow/vocoder dominant. Packaging warning about unstripped libraries did not prevent build or execution; production native coexistence and 16KB alignment remain unverified. Fixed reference noise and tokens only.

Added TamilTokenFrontend.kt: restricted, already-normalized NFC Tamil text, exact pinned config character ordering, blanks around/between symbols, single ASCII spaces, 1–1000 UTF-16 code units, at most 16 sentence chunks, each 1–250 characters, at least one Tamil letter per chunk. No silently skipped characters, rejects unsupported/mixed-script/digit/emoji/ZWJ inputs, non-NFC, newlines, noncanonical whitespace and oversized/punctuation-only chunks. Not full upstream normalization; accepts only representable characters and limited structural conditions, not grammatical validity. Does not perform number expansion, Latin transliteration, long sentence splitting or arbitrary text synthesis. Original normalized numbers prompt is used as input, NOT raw currency prompt. Exact upstream tokenizer mapping from verified config revision; review rights/attribution before production. Fixture generator hashes exact source/config and extracts only reviewed pure _chunks/_ids functions using AST, no upstream package import; 22 normalized inputs (27 chunks, 1,625 IDs), including all original three frontend outputs, checked against Python. Kotlin 22 reference cases and 17 rejection checks passed, 32/32 Python tests passed. Production static checker 129 files, 0 warnings, 2 expected omitted binary assets. Updated research staging to include fixture and Kotlin frontend; instrumentation checks all 22 cases then derives numbers-prompt tokens on device and asserts equality with captured tokens before running same neural parity workflow. Stub-based Kotlin syntax compilation passed; real Android build and new device frontend test pending. No new production permissions/deps or app/catalogue modifications; versionName 1.0.1, versionCode 2, debug suffix slice32B1, last verified production build 32A. Research APK remains private, existing QVoice unaffected. New probe still fixed neural prompt/initial noise, no audible playback/export. No model weights included in source; handover contains private evidence and previous reviewed source, not distribution clearance.

Next: download 32B2C1 source and Run-Tamil-32B2C1.ps1; retain original parity ZIP and snapshot; run same private research build/install, explicit RUN offline, upload new report. Expect frontend_cases=22, frontend_tokens=1625, both voices completed, comparable frame and waveform metrics. No fresh model download or Python installation required. Then 32B2C2 arbitrary bounded normalized Tamil input with independently generated noise, multi-chunk PCM and private WAV export/listening; 32B2C3 full Tamil normalization and resource/cancellation/performance benchmarks (may split into manageable phases); 32B3 production native coexistence, voice pack and TTS integration conditional on rights and device acceptance. Do not claim raw digits/mixed text support until independently tested. Continue sister-app pilot and catalogue production activation gates. Always two cumulative ZIPs, versionCode 2 until explicit Play upload. No Git/Play actions.

## Earlier history (superseded where inconsistent)

# Slice 32B2B — real tensor parity passed; isolated Android ARM64 probe (2026-12-11)

Owner supplied QVoice-Tamil-Parity-20261211-190554.zip and previous Windows log (28 Python tests passed, one symlink skipped). Actual archive CRC passed; SHA256 5b5cd4d2c795bbddd467f671a3000a11a092b5a4280b9e2398f0612b69ac911c. All 38 f32 files (1,585,196 values; 6,340,784 bytes) match declared dimensions and SHA256, all finite. Both captured WAVs match declared SHA256 and original numbers-1 recordings byte-for-byte. Actual unchanged Kotlin comparison runner (tools/indic/dsp/compare_capture.sh) passed 18/18 comparisons, 561,898 recomputed values, maximum absolute error 0 for every comparison, female 332 frames and 84,736 PCM, male 324 frames and 82,688 PCM. Replay uses recorded decoder velocities and vocoder spectra; not independent neural execution, not proof of Android parity or speech quality.

Added private standalone project tools/indic/android-probe (AGP 9.2.1, Android SDK 36, ARM64 only, package com.riniso.qvoice.indicprobe). Pinned official com.microsoft.onnxruntime:onnxruntime-android:1.23.2 test dependency (published Maven Central; version differs from desktop 1.32.0; not selected for production). Independent APK/process intentionally avoids native ORT collisions with QVoice's sherpa-onnx; coexistence inside one production process remains unverified. No launcher, TTS registration, internet permission or production integration. The host staging tool verifies exact reviewed snapshot and pinned parity archive, validates tensor metadata, copies only three graphs and local f32 reference arrays/report into fresh research assets, copies existing Kotlin DSP sources, writes SHA256 inventory. Device checks copied asset bytes before loading. APK contains local weights and traces for private testing only; do not distribute/upload; generated assets/build files excluded from shipped source. Use isolated ordinary-user machine, phone offline after Maven dependencies fetched, acknowledge RUN. No new model download; initial Maven dependency resolution needs network. No upstream Python code executed in this checkpoint.

ProbeInstrumentation runs fresh CPU encoder, four decoder calls and vocoder with fixed recorded token IDs and initial noise, uses Kotlin alignment/mel/ISTFT, reports per-stage max absolute/RMSE/relative L2 errors and timings, RTF, load time, process PSS snapshots (not peak memory). Stops on unexpected shape/frame count/nonfinite values, diagnostic errors reported without automatic accuracy threshold. No general text frontend, RNG parity, audio playback/export, cancellation beyond stopping disposable process, full device benchmark or production integration. Model/session files use private cache; can uninstall only com.riniso.qvoice.indicprobe to reclaim space after evidence; never uninstall/clear QVoice. First ARM64 phone run not tested. Exact ORT Android API dependency not fetched due sandbox DNS; Android SDK/Gradle unavailable. Kotlin source compiled against hand-written API-shaped stubs, which only verifies syntax/type structure, not real dependency compatibility. 32/32 Python tests locally (3 staging gate tests), actual archive gate passed; full staging with real model files unavailable. Static checker 129 production Kotlin files, zero warnings, two known omitted binary assets. No production app changes, last verified Android build 32A, versionName 1.0.1/versionCode 2/debug suffix slice32B1. No Git/Play actions. Private parity archive preserved only in handover verification, not app source.

Next: retain original QVoice-Tamil-Parity-20261211-190554.zip in Downloads, download 32B2B source and Run-Tamil-32B2B.ps1, run on existing Windows/phone. Script builds separate ARM64 APK, asks RUN before install and instrumentation. Upload full PowerShell output and QVoice-Tamil-Android-32B2B-<timestamp>.txt even on failure. Actual probe completion is not numerical acceptance; assess frame equality, per-stage errors, PCM quality and compute RTF, repeat warm/cold and resource use before choosing production architecture. Continue native-speaker listening and full attribution/rights/security review; then port Tamil frontend, handle native library compatibility, cancellation, arbitrary text and model management. Retain catalogue activation and sister-app pilot gates. Keep QVoice versionCode 2 until explicit Play upload. Provide two cumulative ZIPs.

Sources: https://onnxruntime.ai/docs/get-started/with-java.html ; https://mvnrepository.com/artifact/com.microsoft.onnxruntime/onnxruntime-android/1.23.2 ; https://onnxruntime.ai/docs/api/java/ai/onnxruntime/OnnxTensor.html .

## Earlier history (superseded where inconsistent)

# Slice 32B2A — desktop Tamil reference verified; real tensor parity capture (2026-12-11)

Owner supplied QVoice-Tamil-Results-20261211-183954.zip and PowerShell log. Windows Python 28 passed, 1 symlink skipped, pinned manifest 0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73. ORT 1.32.0 / NumPy 2.4.6, CPU provider, two threads. All three graphs loaded. Result ZIP CRC valid, all 12 WAV SHA256 hashes matched report, PCM16 mono 24kHz, durations matched headers, no full-scale samples or silence. Six unique speaker/prompt recordings; each seeded repeated pair byte-identical. Total 44.677333 s audio / 1.3155131 s reported synthesis (aggregate RTF .02944475, 33.96x real time); model loading and frontend preparation .1958674 s. Reported desktop timing only, not independently timed or phone tested. Female RMS .02357–.05146, male .06127–.07851; no loudness modification. No listening or transcription performed; native speaker acceptance and complete rights review pending. Seeded repeatability only on this reference configuration.

Added research-only tools/indic/capture_parity.py and Run-Tamil-32B2A.ps1: use same reviewed local snapshot and existing offline venv, exact manifest, explicit RUN acknowledgement. Capture numbers/currency prompt for both speakers (single chunk) with seed 0, encoder arrays, duration/mask/expanded features, scaled initial noise, actual four decoder velocities/states, denormalized mel, real/imag spectra, preclip PCM and WAV. Compare reconstructed trace to upstream decode and full synthesis within stated tolerance. Little-endian float32 raw arrays and metadata, SHA256, bounded sizes. Actual capture not run here: weights and ORT unavailable. No upstream Python code executed in this checkpoint. Run in isolated ordinary-user environment offline; prior limited review is not a security certification. Script cannot enforce isolation. No reinstall or model download.

Added FlowMath.kt (finite checked Euler step and pinned mel denormalization), FlowMathTest.kt, verify_flow.sh, CompareCaptured.kt, compare_capture.py/sh (hash/dimension checked trace, compare duration, mask, alignment, four states, mel, centered periodic-Hann ISTFT). 10/10 Kotlin unit checks passed; synthetic two-speaker trace replay passed 18 comparisons, maximum absolute PCM error 2.98e-8; non-PCM comparisons zero error. Synthetic capture fixture preserved in verification, metadata/hash tamper check passed. 29/29 existing Python tests locally; static checker 129 app Kotlin files, zero warnings, two known missing binary assets. Capture CLI help tested; real capture code and PowerShell not run locally, no claim of neural parity. Comparison replays recorded velocities and spectra, not full independent model execution. App code, catalogue, dependencies, permissions unchanged; last verified Android 32A, versionName 1.0.1/code 2/debug slice32B1. No Git/Play actions.

Next: download 32B2A source and Run-Tamil-32B2A.ps1, run on same Windows machine offline after RUN acknowledgement, upload QVoice-Tamil-Parity ZIP and console output. Listen to six original recordings and assess clarity, pronunciation, currency and naturalness. Compare actual captured tensors with Kotlin runner (bash tools/indic/dsp/compare_capture.sh extracted_capture_dir); validate captured WAV hashes against prior reference (differences must be investigated). Then native Android runtime feasibility, avoid duplicate ORT/sherpa native library conflicts, port frontend and run full independent inference on device before production catalogue changes. Maintain all release, licence, privacy, manual acceptance and sister-app pilot gates. VersionCode 2 until explicit Play upload. Deliver cumulative source and handover.

## Earlier history (superseded where inconsistent)

# Slice 32B1D-pre — bounded duration and frame-alignment prototype (2026-12-11)

User requested continuation; no Windows 32B1C reference synthesis output or results ZIP supplied. Actual Tamil speech, runtime compatibility, listening, speed, and rights clearance remain pending. Last verified Android build 32A. No need to rebuild Android or download model again. This checkpoint deliberately advances only isolated arithmetic while reference synthesis remains the gate.

Added tools/indic/dsp/FrameAlignment.kt, FrameAlignmentTest.kt, generate_alignment_fixture.py, verify_alignment.sh. Model-specific duration calculation: float32 exp then ceil then multiply length scale; sum in double then float32 and truncate (minimum one frame), pad to multiple of two; cumulative sum in double then float32; first cumulative value strictly greater than frame index, mask invalid/padded frames and zero their features. Channel-major layout; cap 2048 tokens, 100 channels, 5626 padded frames, configurable smaller cap, finite checks, length scale .1–4. These are conservative research bounds, not upstream's full accepted range. Underflow can produce all-zero mask; production should reject unusable speech before vocoding. Differences in exp implementations near integer thresholds remain possible; no bit-for-bit claim for all log durations. No encoder, solver or vocoder integration.

Fixture generator verifies exact SHA256 of reviewed onnx_infer.py, extracts only the two reviewed pure arithmetic functions via AST (no upstream imports or native runtime), invokes them with synthetic bounded data; 120 seeded cases across female/male scales and .5/1.25/2 scales, three channels, 48,282 expanded values; duration, frame counts, mask exact and features within 1e-7. 13/13 Kotlin research checks (12 edge cases and one aggregate parity check), 29/29 existing Python tests passed. Static checker: 129 app Kotlin files, zero warnings, two known missing binary assets. Previous spectral test not rerun. No Android build. No production code or catalogue changes, versionName 1.0.1/versionCode 2/debug suffix slice32B1. No new Android permissions/dependencies or assets. No Git/Play actions.

Next: download this source and Run-Tamil-32B1D-pre.ps1 (or use previous 32B1C source and script if already downloaded; same inference logic), reuse existing Windows venv and snapshot, run tests and isolated offline reference inference after explicit RUN acknowledgement. Prefer disposable VM, no credentials or sensitive files, no network, ordinary user. Upload QVoice-Tamil-Results ZIP and console output, including partial report if failure. No actual synthesis claimed; 32B1D only complete on successful real output. Then compare actual waveform and intermediate tensors, measure Android feasibility before production integration. Keep all other privacy, licensing, catalogue, sister-app pilot and manual acceptance gates. Preserve code 2 until explicit Play upload.

## Earlier history (superseded where inconsistent)

# Slice 32B1C — exact source review and reference synthesis readiness (2026-12-11)

Owner supplied QVoice-Tamil-Review-20261211-154822.zip and duplicate graph report. Checked archive integrity and verified all 84 included files (9,112,539 bytes) against the manifest and inventory; manifest SHA256 0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73, revision 17681b67fe591d4594a9d2da2efe116ce49575fd. Three large graph files omitted from review archive; their reported hashes match the manifest and graph report. This is local consistency, not independent publisher authentication. Private review archive preserved in handover, not app source/assets.

Reviewed config.json, LICENSE.md, ONNX manifest, ONNX runtime 0.4.4, frontend entry points/tokenizer, imports and potentially sensitive call sites across Python sources using AST inspection. Not a comprehensive security audit of the 15k+ lines of normalizer code, native dependencies, model protobuf or corpus rights. The chosen ONNX path uses numpy, onnxruntime, standard library and local textnorm. Direct constructor avoids upstream _resolve downloader; no PyTorch or package install needed. Other unused paths contain HF downloads, torch.load and subprocess (latency utility); do not execute them. Use a disposable VM if practical, ordinary unprivileged user, network disconnected, no sensitive files/credentials, no concurrent snapshot changes. Offline flags alone do not sandbox. No full graph bytes or ONNX Runtime locally. On Windows use already installed dependencies, do not pip install upstream package.

Exact model configuration: Tamil language ID 7; female ta_F ID 14, male ta_M ID 15, read style 0; 24kHz; 100 mel channels; 112 conditioning; character vocabulary with blank ID 0 interspersed, unknown ID 1; max 2048 tokens, 250-char sentence chunks. Duration ceil(exp(logw)) multiplied by speaker length scale (female .9596, male .9784) divided by speed; truncate total (minimum 1), pad to multiple of 2, cumulative fractional duration length regulation. Four Euler iterations, Gaussian noise temperature .667; mel denormalization mean -2.4862446149917647, std 2.3162229296031733. Vocoder 1024 FFT, hop 256, periodic Hann window, center trim 512 each side, squared-window envelope division, float64 NumPy reconstruction then float32, clamp audio [-1,1], 0.15s sentence pauses. Minimum 2 mel frames. These are from exact uploaded config and onnx_infer.py, not guesses. Generic Kotlin DSP prototype not yet tested against real output.

Licence.md declares acoustic CC BY 4.0 with AI4Bharat Rasa credit; Vocos MIT with LibriTTS credit (publisher attribution); runtime MIT with Matcha/Vocos MIT, number tables MIT, transliteration lexicons MIT/BSD-style, CLDR Unicode v3, optional romanised tables CC BY-SA 4.0 (off in this config). Preserve notices and attribution, keep optional romanised data separate or omit from future production distribution after checking dependencies. No final redistribution or legal clearance; verify original dataset terms, speaker consent, notices and derived data independently. No weights or upstream code added to production source.

Executed exact text frontend only on local extracted archive in isolated Python (-I -B), no ONNX imports/session or synthesis. All three fixed prompts normalized and tokenized successfully, no unknown tokens, 5 chunks lengths 17,41,109,97,73; numbers converted to Tamil words. Reference fixture tools/indic/frontend-32B1C-reference.json. Probe now restricts exact reviewed manifest, uses direct local TinyTTSOnnx constructor CPU only, 2 threads default (1/2/4 configurable), validates expected voice/sample rate, records normalized chunks and IDs, clears romanised directory override. Existing report and WAV outputs retained. 29/29 Python tests locally (2 new rejection tests). 129 Kotlin files, zero warnings, two expected omitted assets. Android and catalogue unchanged; versionName 1.0.1, code 2, debug slice32B1. No new Android build required for research; last verified Android 32A. No actual speech generated, runtime compatibility, listening, performance or phone verified. No Play or Git action.

Next: extract 32B1C source, run existing tests and pinned reference probe offline in restricted environment, upload report.json and male/female WAVs (or complete result ZIP) and PowerShell output. Operator --reviewed-source-and-notices acknowledges this limited review, not a security/rights certification. If any error stop and preserve report; never disable checks. After actual speech, compare frontend tokens and waveform parity, benchmark Android before integration. Preserve catalogue activation, privacy, manual acceptance and sister-app pilot gates. Deliver cumulative source and handover. 

## Earlier history (superseded where inconsistent)

# Slice 32B1B — verified graph contract and isolated spectral reconstruction (2026-12-11)

Owner supplied two graph JSON reports (160426 and 160442); parsed contents exactly identical. Windows 27 tests ran, 26 passed and one symlink test skipped. Manifest 0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73 and pinned revision 17681b67fe591d4594a9d2da2efe116ce49575fd match earlier inventory. Graph hashes match reported acquisition hashes. All graphs IR 10/opset 18, PyTorch producer, top-level standard ONNX domain. Encoder inputs int64 tokens [1,T], token_lengths/language/speaker/style [1]; outputs float32 mu_x [1,100,T], logw [1,1,T], cond [1,112]. Decoder x/mu [1,100,F], mask [1,1,F], t [1], cond [1,112], v [1,100,F]; F declared 2*half_frames. Vocoder mel [1,100,F], real/imag [1,513,F]. Top-level node counts 508/475/136 respectively. Counts do not prove runtime compatibility. Vocoder requires separate waveform reconstruction; 513 bins are consistent with a 1024-point real FFT, not proof of exact FFT/window/hop/pad/normalization settings. Exact source and licence review still blocked: owner-generated QVoice-Tamil-Review-20261211-154822.zip (8015619 bytes) is not attached. Do not attest review or execute upstream code before review.

Added tools/indic/dsp/SpectralReconstruction.kt (pure Kotlin research code, not compiled into Android) implementing bounded one-sided inverse FFT, explicit window, hop, left/right trimming, identical analysis/synthesis window squared-weight normalization, bin-major spectra. Rejects invalid dimensions, excessive size, uncovered samples and nonfinite values. Ignores DC/Nyquist imaginary components as real FFT convention. No clipping or resampling; no upstream parameter assumptions. No flow integration, tokenization, native/runtime binding, or model speech. Synthetic NumPy forward FFT fixtures and Kotlin executable tests: 14/14 passed (11 analytic/rejection, 3 round-trip cases, 5592 total comparison samples, max absolute error 5.9604645e-8). `bash tools/indic/dsp/verify.sh` needs Python+NumPy, kotlinc and Java. Not a Gradle test or device benchmark. 27/27 existing Python tests passed locally. Static Android checker 129 Kotlin files, 0 warnings, 2 known omitted assets. No changes to Android application source, catalogue, dependencies, permissions or version (1.0.1/code 2/debug slice32B1). Last Android build verified 32A; 32B1 not supplied. No upstream code, graph execution or model output. No production model distribution, Git or Play action. Existing catalogue activation and manual acceptance gates preserved.

Next: upload already generated QVoice-Tamil-Review-20261211-154822.zip. No new Windows build, Python installation or model download necessary. Review exact pinned code and notices, determine frontend, solver and spectral reconstruction settings, correct reference probe API, then run isolated offline synthesis only after review. Compare waveform parity against actual reference outputs, then Android feasibility and regional expansion. Do not advance production integration without real synthesis and licence assessment. Keep versionCode 2 until explicit Play upload. Provide both cumulative ZIPs at checkpoints.

## Earlier history (superseded where inconsistent)

# Slice 32B1B-pre — static graph metadata collection (2026-12-11)

Owner verified 32B1A on Windows: 20 tests ran, 19 passed, 1 symlink test skipped; review export succeeded for snapshot-20261211-152937, manifest 0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73. Review archive QVoice-Tamil-Review-20261211-154822.zip (8015619 bytes) exists on owner's PC but is not attached. Exact upstream source and notices cannot yet be reviewed. No approval to execute upstream code; do not use the reviewed-source flag. Requested continuation; advance independent static graph metadata collection, not the inference milestone.

Added tools/indic/inspect_static.py and test_inspect_static.py: standard-library bounded protobuf field reader, based on ONNX schema https://github.com/onnx/onnx/blob/main/onnx/onnx.proto. Records IR version, producer, opset imports, declared input/output names, tensor element-type numeric IDs and shapes (unknown dims null, unknown rank null), top-level operator histogram and dense initializer count. Re-verifies pinned local manifest and graph byte digests. Does not import upstream source or ONNX Runtime, invoke nodes, resolve external data, or infer shapes. Not a general ONNX validator/security checker: only a subset of fields, no nested graph traversal or function analysis, may reject unsupported wire types or unusual metadata, uses trusted local filesystem and bounded file reads. Does not establish graph safety, Android compatibility, licensing, or synthesis. No actual graph bytes available locally. Seven new synthetic fixture tests, total 27/27 passed on local Python; static checker 129 Kotlin files, zero warnings, two expected missing binary assets (exit nonzero). No full Android build or Kotlin rerun; app sources and catalogue unchanged. Last Android verification 32A, 32B1 Android build not supplied. VersionName 1.0.1/versionCode 2/debug suffix slice32B1 unchanged. No model assets or third-party source included; no Play/Git actions.

Owner workflow: extract 32B1B-pre source into a separate research directory, reuse existing Python 3.11 venv and snapshot; run `python -m unittest discover -s tools/indic -v`, then `python tools/indic/inspect_static.py SNAPSHOT NEW_REPORT.json`. Upload report and existing QVoice-Tamil-Review-20261211-154822.zip. No download or Gradle needed. Next: static source/notice review of exact archive, review graph report, correct reference API if needed, then explicitly authorised isolated offline inference; 32B2 only after actual two-speaker synthesis and licence assessment. Preserve all previous deferred gates.


## Earlier history (superseded where inconsistent)

## Slice 32B1 — reference probe checkpoint (2026-12-11)

Owner verified cumulative 31C2–32A: Windows Gradle test/assemble BUILD SUCCESSFUL in 23s (44 tasks, 23 executed, 21 up-to-date); binary assets present; Galaxy M31 SM-M315F APK installation Success (158828078 bytes). User requested continuation. 32B1 Windows build and install pending. Manual speech acceptance remains pending. Pinned Indic Tiny Tamil candidate revision 17681b67fe591d4594a9d2da2efe116ce49575fd, publisher runtime 0.4.4. Publisher describes acoustic CC BY 4.0, MIT Vocos, mixed frontend notices; upstream code and exact component licence review still required. Model card and licence discussion reviewed, but specific pinned files inaccessible via web and container DNS failed for huggingface.co; ONNX Runtime absent. No actual downloaded model or graph signatures, no speech generated. No third-party code or weights included.

Added isolated `tools/indic/acquire_tamil.py` (explicit pinned download on owner PC, no upstream execution), `tamil_probe.py` (bounded local manifest and file verification, explicit reviewed-manifest and source/notice attestation, CPU graph signatures, two-speaker reference inference and WAV/report generation), `test_tamil_probe.py` and `docs/TAMIL-REFERENCE-PROBE.md` (Windows workflow and constraints). The reference probe is unverified against real upstream APIs/files; fail closed on mismatch. 15/15 Python synthetic fixture tests passed, not native synthesis tests. Static checker: 129 Kotlin files, 0 warnings, 2 expected omitted assets. No new Android tests (524 annotations), prior Kotlin tests not rerun. App engine and catalogue unchanged; debug suffix slice32B1, versionName 1.0.1, versionCode 2, no app dependency/permission/native/API changes. No Git/Play operations. Desktop dependency setup explicitly separate from Gradle. No production activation or language support claim.

Next: actual pinned snapshot acquisition and independent source/notice review, offline execution in a disposable environment, obtain inventory, graph signatures and sample reports; fix probe if necessary (32B1A). Only proceed to 32B2 Android feasibility after real male/female synthesis evidence and licence review; no need to pretend reference inference passed. 32B3+ conditional regional rollout; research Rasa-trained Piper alternatives if Tiny adapter is impractical. Keep original catalogue, privacy, model rights and production remote activation gates. Manual speech acceptance and sister-app pilot remain open. Preserve versionCode 2 until explicit Play upload. Deliver cumulative source and self-contained handover at every checkpoint.

## Earlier documentation (superseded where inconsistent)

## Slice 32A — current checkpoint (2026-12-11)

Owner requested continuation without a new 31C2 build log. Last verified cumulative checkpoint 31C1 (including 31B4B2): binary assets present, Windows Gradle test/assemble passed in 45 seconds, 44 tasks (23 executed, 21 up-to-date), Galaxy M31 non-streaming installation Success, APK 158827570 bytes. 31C2 and 32A cumulative Windows build/installation pending; manual playback and sister-app pilot still pending.

32A performs current Indian-language model and licence assessment against the actual catalogue v2 (7 packs) and pinned sherpa-onnx 1.13.8. Existing Hindi Kokoro and Supertonic packs remain the only advertised priority Indic language. New lead: Indic Tiny TTS Tamil (publisher reports 22.5M parameters, about 90 MB per format, two speakers, three ONNX graphs and custom frontend, CC BY 4.0 acoustic / MIT vocoder / mixed frontend terms). Its split graph contract is not a tested drop-in for QVoice's current MATCHA adapter. Collection covers 11 Indian languages plus Indian English, not Urdu. Piper Pratham/Priyamvada dataset noncommercial terms, Rohan/Arjun/Bengali conditional review, MMS noncommercial, Pocket Tamil rights and runtime unresolved. Rasa is a possible training dataset, not a deployable model. Full sources, priority matrix and proposed benchmark/acceptance protocol in `docs/INDIC-VOICE-ASSESSMENT.md`. No model downloaded, tested or added, no licence clearance, no runtime adaptation claimed. Do not infer compatibility from ONNX or top-level repository licence.

Actual source change: nine native-script sample strings (Telugu, Kannada, Bengali, Marathi, Gujarati, Punjabi Gurmukhi, Odia, Assamese, Urdu) join existing Hindi, Tamil, Malayalam. All 12 now have language-specific preview text. These strings do not register voices or provide language support by themselves. Existing TtsLocales already supports these tags and ISO3 aliases. Five new tests for unique samples, script checks, Android aliases, regional tags and unknown fallback; 45/45 focused Kotlin JVM tests passed (40 prior preview/locale/selector + 5 new) using actual sources and existing JUnit stand-in. `bash tools/sandbox/verify-32A.sh`. 524 app @Test annotations (not full Gradle result). Static checker 129 Kotlin files, zero warnings, two known omitted assets. No full Android build, native synthesis, pronunciation, model rights or performance verified locally. Prior 31C2 Python tests historical; not rerun. Native-speaker sample wording review remains open. No catalogue, native asset, production online, dependency, permission, shared API or storage changes. VersionName 1.0.1, versionCode 2 unchanged, debug suffix slice32A. No Git/Play actions.

Next: 32B1 isolated Tamil Tiny model reference prototype with pinned snapshot, exact graph I/O, component licences, hashes, two-speaker actual CPU inference and frontend analysis; no production catalogue addition. 32B2 Android runtime feasibility and benchmarks if reference passes. 32B3+ expand shared runtime to other Indic languages; compare existing Hindi on M31, consider conditional Piper candidates. Urdu separate. Retain 34 Tamil training/quality research if needed. 33A+ international/translation, 35+ advanced features/release. Prior remote activation gates and approved pre-download sample playback remain deferred. Keep versionCode 2 until explicit Play upload confirmation. Deliver cumulative source and self-contained handover every checkpoint. Manual checks: build/install cumulatively; confirm existing catalogue v2/seven packs, Hindi preview and normal English playback/downloads remain functional, unavailable preview label; no new language advertised. Preserve prior manual acceptance backlog.

## Earlier documentation (superseded where inconsistent)

## Slice 31C2 — current checkpoint (2026-12-11)

Owner verified cumulative 31B4B2–31C1: binary assets in place, `test assembleDebug --continue` BUILD SUCCESSFUL in 45s (44 tasks, 23 executed, 21 up-to-date), non-streaming APK installation Success on Galaxy M31 SM-M315F (158827570 bytes). Exact Gradle test count not printed. Manual playback, accessibility and RinisoSpeech sister-app pilot remain pending.

31C2 is a conservative pre-download preview preparation checkpoint, not audio playback. Upstream Kokoro/Piper/Supertonic demos found; exact QVoice archive/speaker/version identity and sample redistribution rights not established. No audio acquired or shipped. Available not-installed pack cards state that no verified pre-download sample is available and that supported installed speakers can be previewed offline. Existing 31C1 installed preview code, downloads and catalogue unchanged. `tools/catalog/check_previews.py` checks a local curated sample manifest for exact catalogue pack/version/archive hash, speaker/language, required evidence fields, unique identity, safe WAV name, file SHA-256, strict PCM WAV format and bounded size/duration. Empty `tools/catalog/preview-manifest.json` deliberately records zero approved samples. This tool is offline release preparation, not runtime trust; passing does not establish actual provenance/rights/voice quality. See `docs/PRE-DOWNLOAD-PREVIEWS.md` for source URLs, metadata contract and review gates. No production network, permission, dependency, native model, preference or persistent data change. versionName 1.0.1, versionCode 2, debug suffix slice31C2. No Git/Play actions.

Verification: 19/19 Python release-tool tests passed against actual bundled catalogue metadata and synthetic temporary PCM fixtures; empty manifest check accepted zero samples. `cd tools/catalog; python -m unittest -v test_check_previews`. Static checker 128 Kotlin files, zero warnings, two known omitted binary assets. 519 app @Test annotations unchanged; Python tests are separate, not Gradle tests. Prior 40/40 focused Kotlin tests historical and not rerun here, owner cumulative Windows build/tests passed. Full Android build and new availability label rendering pending. No device, native audio, actual recording rights, quality or sample playback verification. No audio sample playback available before installation.

Manual check: open Voices, check available pack shows truthful unavailable label, no false play action/network request; check installed speakers still preview after explicit tap, download/licence flow remains intact. Review large fonts, TalkBack, offline behavior and previous acceptance backlog. 31C1 speech acceptance still pending despite successful installation.

Next: 32A Indian-language expansion assessment and exact model/licence/native-engine verification, then phased catalogue additions after model hash/quality/benchmark checks. Prioritise Hindi, Tamil, Malayalam, Telugu, Kannada and Bengali where feasible; do not assume all have compatible models. Defer real pre-download playback until approved samples, runtime integrity and playback lifecycle work are ready. Keep remote activation disabled and all security gates retained. Preserve versionCode 2 until owner explicitly confirms Play upload. Deliver cumulative source and self-contained handover at each checkpoint.

## Earlier history (superseded where inconsistent)

# Testing QVoice

## Slice 31C1 — current checkpoint (2026-12-11)

Owner requested continuation without a fresh 31B4B2 log. Last verified cumulative checkpoint 31B4B1: Gradle tests and debug assembly passed (51s), APK installed on Galaxy M31 Android 12. Windows build, tests and install for 31B4B2 and 31C1 are pending. Manual feature acceptance and RinisoSpeech sister-app pilot remain pending.

31C1 adds a searchable installed-speaker/language preview dialog in the voice library, driven by installed manifests rather than downloadable entries. Uses existing language-specific SampleTexts; skips languages without a native sample; built-in voices may prepare shared assets on first use. Only explicit Play sample initiates a dedicated TtsClient; no saved default, Home selection, reader content, download or preference change. Uses normal rate/pitch. Actual client requires exact name, locale, offline voice flag and package-qualified preview feature marker; rejects failed voice/rate/pitch/audio attribute configuration. Package-qualified preview request params ask the service to match exact installed voice name and manifest version, with no normal language fallback on mismatch. Strict preview requests reject out-of-range speaker IDs when model exposes a positive speaker count. Ordinary synthesis retains prior selection/fallback behavior. Preview controller checks installed pack state and identity at start and readiness, refuses while reader is PLAYING, owns one request with generation and utterance ID, rechecks late callbacks, handles init/dispatch failures, 15s connection and 90s playback timers, stop/replacement/close/navigation/background cancellation, audio focus/noisy-route interruptions via existing SystemPlaybackGuard, no automatic resume. No remote catalogue activation, no network request added by preview feature, no new dependencies, permissions, persistent format, voices or production keys. VersionName 1.0.1, versionCode 2, debug suffix slice31C1; RinisoSpeech 1.1.2 candidate unchanged. No Git/Play actions.

Verification: `bash tools/sandbox/verify-31C1.sh` passed 40/40 focused tests (14 new and 26 existing selector/locale tests) with actual Kotlin choice/controller logic, fake ports/timers, JUnit stand-in. Static checker: 128 Kotlin files, 0 warnings, 2 known omitted binary assets. 519 app @Test annotations (not a full Gradle run count). Initial 38/38 run had two named-parameter warnings; fixed and added two cases; final 40/40 passed without compiler warnings. No Android SDK/real native model build, Compose rendering, actual TTS, audio focus or cancellation latency verified here. Previous security tests not rerun; 31B4B2 historical 108/108. Platform can silently bind a substitute engine; exact offline voice name, locale and package-specific feature marker are safeguards, not cryptographic engine identity. Android must deliver engine-prefixed request params to exercise strict service checks. AOSP/Android API references: https://developer.android.com/reference/android/speech/tts/TextToSpeech and https://android.googlesource.com/platform/frameworks/base/+/main/core/java/android/speech/tts/TextToSpeech.java. Verify both debug and release packages. Native synthesis may take time to stop, and timers are cooperative main-thread timers. No global lock across external clients or all reader/Home playback; audio focus is best-effort. Dialog may reset on rotation/background; deliberate no autoplay. Large fonts, TalkBack and lengthy multilingual speaker lists need device checks. Preview can warm the model cache and record existing normal speed metrics. No pre-download sample audio included or promised.

Manual acceptance: install cumulatively; open Voices > Kitten Nano > Preview installed speakers. Check all 8 speakers, distinct actual voices, explicit Play sample, no auto-play opening dialog, Stop during preparation and playback, rapid replacement, completion, close/back/home/background/rotation, headset unplug and audio focus loss, no resume. Verify default voice and Home selection unchanged; check preview while reader playing is refused; try offline; try an installed multilingual pack, language search and native-language samples. Verify unavailable/updating/deleting packs cannot preview; check old download flow and regular Android TTS requests. Test with Android preferred engine other than QVoice, confirm exact QVoice voice; inspect logcat and test engine-prefixed params in debug/release. Large text and TalkBack manual checks. No measured latency/quality guarantee.

Next: 31C2 evaluate pre-download previews with verified, redistribution-licensed curated audio and integrity checks, or clearly disclose absent samples and proceed to 32A+ Indian-language model expansion. Native Tamil feasibility remains important; verify model/licence/size/native runtime and device benchmarks before shipping. Then 33A+ international, 34 Tamil, 35+ pronunciation/export/diagnostics and release. Remote activation deferred with all prior gates retained (durable download ownership, cache-loss recovery, actual filesystem ownership, download redirects, endpoint/key/expiry/withdrawal, TLS/cookie/proxy review). Do not enable remote catalogue by simply replacing the bundled getter. Preserve versionCode 2 until owner confirms Play upload. Deliver cumulative source plus self-contained handover at every checkpoint.

## Earlier checkpoint history (superseded where inconsistent)

## Slice 31B4B2 — current checkpoint (2026-12-11)

Owner verified cumulative 31B4A–31B4B1: all binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 51s (44 tasks, 23 executed, 21 up-to-date); non-streaming ADB install Success on Galaxy M31 Android 12 (158785590-byte APK). Exact Gradle test count not printed. Prior manual acceptance and sister-app pilot remain pending.

31B4B2 completes the status-only catalogue interface. `BundledCatalogueStatus` derives a read-only snapshot from the same immutable `graph.catalog` used by the existing voice library, not the remote coordinator. A new accessible heading/card after search controls shows the actual bundled version and count of downloadable pack entries (independent of search/filter, installation and speaker count), distinguishes unreadable catalogue (`Catalog.EMPTY`) from a valid empty one, states that online refresh is unavailable, and provides expandable offline and download/update guidance. Failure advice no longer recommends reinstalling: reopen, check app updates or contact support; preserve app data. The offline details do not claim an unreadable list can be browsed. No remote refresh button, no fabricated last-refresh time, no new cache read, network request, background task, permissions, dependencies, model changes or persistent format changes. Existing downloads and installed voice rows remain unchanged. VersionName 1.0.1/versionCode 2, debug suffix slice31B4B2. Bundled catalogue version 2, seven downloadable entries. RinisoSpeech 1.1.2 remains a candidate, not propagated. No Git/Play actions.

Verification: `bash tools/sandbox/verify-31B4B2.sh` completed with 108/108 focused JVM tests passed (103 existing catalogue security tests + five new status tests), actual Kotlin logic, JCA RSA, filesystem and simulated HTTPS/concurrency, repository JUnit stand-in. Static checker: 126 Kotlin files, zero warnings, two known omitted assets. 505 app @Test annotations, not a full test run count. Full Android Gradle compilation, Compose layout, TalkBack and actual device checks remain pending. No server contacted. The five new tests cover actual catalogue version/count, unavailable sentinel, valid empty catalogue, multi-speaker pack counting and invalid version. Download tests from 31B4B1 were not rerun in this checkpoint; owner Windows run passed. See verification logs and diff.

Manual checks: build/install cumulatively; open Voices; confirm version 2 and seven downloadable pack entries independent of filters; expand/collapse offline details, rotate screen, check large fonts and TalkBack; with airplane mode enabled browse the catalogue and speak with a ready installed voice; do not expect new model download to succeed without internet; verify existing download/confirmation/retry flow after reconnecting. No hidden network action on opening or expanding status. No live remote integration or refresh exposed.

Decision: defer production online activation and prioritise directly useful local features. The remote security code remains in source but is not production-ready. All prior activation gates remain: durable immutable download attempt metadata and startup recovery; lock ordering and complete live inventory/filesystem ownership; licence acceptance at enqueue; cache loss recovery for remote IDs; approved production endpoint/key; model archive redirect security, platform TLS/cookie/authenticator/proxy review, expiry/withdrawal/key migration, independent parser/model/licence review and end-to-end tests. Do not simply enable fetch or replace the authoritative bundled catalogue. No actual refresh timestamp exists. Card adds some vertical scrolling; manual layout verification remains open.

Next: 31C1 local installed-voice previews (explicit user tap, no automatic playback, no default voice change, clear ownership/cancellation; check actual engine support), then 31C2 evaluate previews before download using curated, licensed, integrity-checked audio samples; avoid claiming a preview exists until audio is available. Then 32A+ Indian-language expansion with verified model/licence/size/quality and real-device benchmarks, 33A+ international languages, 34 Tamil feasibility, 35+ advanced speech and release. Keep versionCode 2 until Play upload confirmed. Deliver cumulative source and self-contained handover each checkpoint.

## Earlier checkpoint history (superseded where inconsistent)

## Slice 31B4B1 — current checkpoint (2026-12-11)

Owner requested continuation without a new build log. 31B3C is the last confirmed Windows build/test/install (39s, 44 tasks, APK 158768734 bytes); 31B4A and 31B4B1 require cumulative Windows verification. Prior 31B4A 103/103 focused security test result is historical, not a fresh run.

Stage 1 live ownership wiring: AppGraph creates a process-owned coordinator on the existing startup worker with the trusted bundled asset, app-private no-backup cache path, shared owner lock, empty key ring and null fetcher. The existing bundled CatalogJson catalogue remains authoritative for the library and speech-speed lookup; no remote catalogue is published and no fetch or cache read/write is triggered by disabled initialize. VoiceLibrary accepts the same lock, captures the install entry during its final attempt claim, and exposes a conservative inventory admission check under that lock: require first scan, no tracked download IDs (including unknown IDs), no install/delete claims, and no reported scan problems. The check does not start a scan or infer active entry metadata. The production UI now passes its confirmed CatalogEntry at enqueue; stale entry changes reject with CATALOGUE_CHANGED and a retry message. Existing download ID cancellation, scheduling and archive checks remain in place. No new dependencies, permissions, model files, production keys, server, automatic network requests or persistent schema changes. VersionName 1.0.1/versionCode 2, debug suffix slice31B4B1. RinisoSpeech 1.1.2 candidate remains isolated.

Verification: 38/38 selected library tests passed (5 new, 33 previous), using the actual VoiceLibrary and simulated DownloadManager/archive dependencies. Reproduce `bash tools/sandbox/verify-31B4B1-download.sh` (Kotlin/JVM, repository JUnit stand-in; simulated archive/Android dependency substitutes, no real archive install); existing security harness `bash tools/sandbox/verify-31B4A.sh`. Static checker: 124 Kotlin files, 0 warnings, 2 known omitted assets. 500 app @Test annotations (495+5); actual Gradle reports authoritative. Full Android compilation, AppGraph lifecycle, Compose resources, manual device behavior remain pending. No actual server contacted. 

Important gates: this is disabled integration, not safe live remote publication. The shared lock covers library claims, not every filesystem or store mutation. Inventory is an in-memory snapshot and scan readiness is not proof of complete disk inventory. Existing persisted IDs lack immutable entry metadata; implement durable pinned attempt records and startup recovery before permitting remote downloads. Resolve lock ordering and publication, cache-loss recovery for tracked remote IDs, licence acceptance at enqueue, model download redirects, platform TLS, expiry/withdrawal, key migration and independent parser/model review before activation. Startup coordinator parse adds a small unmeasured background cost. Do not just replace the bundled source getter with coordinator.catalogue() or enable fetch. Do not claim end-to-end remote integration verified. No Git or Play changes.

Next: 31B4B2 status-only offline catalogue interface with clearly disabled refresh; split durable download ownership and actual publication into explicit activation gates, or defer activation while shipping local previews (31C) and curated bundled language expansion (32A+, 33A+, Tamil feasibility 34). User wants cumulative source and self-contained handover every checkpoint. Preserve versionCode 2 until confirmed Play upload. Manual feature checks and sister-app pilot remain outstanding.

## Earlier checkpoint history (superseded where inconsistent)

## Slice 31B4A — current checkpoint

Owner verified 31B3C: binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 39s (44 tasks, 16 executed, 28 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB installation Success, APK 158768734 bytes. Exact Gradle test count not printed. Manual feature acceptance and sister-app pilot still pending.

31B4A adds inactive `CatalogueRefreshCoordinator`: single-flight ownership, explicit initialize/refresh/cancel/close, distinct status/outcome/failure categories, network fetch outside the owner lock, fresh installed/download snapshots inside the same lock as cache admission and publication, cache reauthentication before publication, defensive reparsing for catalogue readers, bundled fallback if cache blocked, and preservation of last committed catalogue on failed retrieval or failed update. Cancel/close invalidate an in-flight candidate before admission; cancelled workers retain their slot until exit. Observed committed version/hash retained in memory to detect missing, lower or conflicting history within one owner lifetime. No live app wiring, production URL or signing pin; bundled catalogue remains the only active source. No new permissions/dependencies, no versionCode change, no Git/Play actions. VersionName 1.0.1, versionCode 2, debug suffix slice31B4A; RinisoSpeech 1.1.2 candidate unchanged.

Verification: 103/103 focused JVM tests passed (85 previous + 18 new coordinator tests). Reproduce `bash tools/sandbox/verify-31B4A.sh` from QVoice root (Kotlin/JVM 17, JCA RSA, real temporary files, injected retrieval and write failures, real threads/latches, local JUnit stand-in). Initial run 101/101; final run 103/103. 495 app @Test annotations (477+18); actual Gradle report authoritative. Static checker: 124 Kotlin files, zero warnings, two known omitted binary assets. Full Android Gradle and real device lifecycle/network verification pending. No live server contacted.

Ownership contract and limitations: future single-process owner must use one coordinator per cache, same trusted APK baseline and current pin set, app-private noBackupFilesDir, share ownerLock with all installed/download mutations and admission, and keep it held across catalogue read + enqueue. Snapshot provider must be non-reentrant and provide actual stable installed/download state. No main-thread IO; future owner must schedule background calls and avoid UI contention during short lock sections (cache IO/crypto can still take time). `cancel` revokes admission but does not forcibly interrupt blocking HTTPS; no replacement until worker exits. Commit is non-cancellable once its locked section begins (thread interruption checked immediately before acceptance). `close` may wait for commit already underway. No listener/flow, no automatic refresh, no active UI or download manager integration. Fallback does not reset remote history; if cache is blocked, explicit recovery remains required. In-memory observed history does not protect against deletion across process restarts, privileged rollback, app reinstall or power loss. No remote catalogue activation until actual download redirects, live inventory and licensing gates, recovery/expiry/retirement, key migration, platform cookie/authenticator/proxy handling, real Android TLS and independent parser/model review are verified. Existing model downloads are unchanged. Coarse failure categories deliberately omit remote exception text.

Next: 31B4B (may subdivide into B1/B2): integrate lifecycle and status with real owner and download admission; keep production refresh disabled until owner-reviewed endpoint/key and all activation gates; user-controlled refresh and bundled fallback, no automatic network requests. Then 31C previews, 32A+ Indian-language voice expansion, 33A+ international, 34 Tamil feasibility, 35+ advanced speech and release. Preserve versionCode 2 until confirmed Play upload. Deliver cumulative source and self-contained handover each checkpoint.

## Historical documentation (superseded where inconsistent)

## Slice 31B3C — current checkpoint (2026-12-10)

Owner verified 31B3B: binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 24s (44 tasks, 16 executed, 28 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB installation Success, APK 158768734 bytes. Exact Gradle test count not printed; manual acceptance and sister-app pilot still pending.

31B3C implements inactive `CatalogueEndpoints` and `CatalogueRetrieval`: exact locally configured same-origin HTTPS endpoint pair, no explicit ports, userinfo, query, fragment, encoded/dot segments, IP literals or noncanonical hosts; only HTTP 200, no redirects (even same origin), require final URL match. GET only, no explicit user identifiers, text, tokens or request body, disable URL cache and request identity encoding; use default platform TLS and hostname verification without overrides. Reject partial/encoded responses, malformed/duplicate content length and conflicting transfer framing as exposed by platform, empty/truncated bodies and over-limit streamed bodies. Read signature first (1..1024 bytes) and payload second (1..1 MiB); 10s connect and read timeouts, cooperative 30s elapsed budget checks and thread interruption checks around operations. Always close body and disconnect in finally. Authenticate exact bytes with current local pins, then strict schema; return candidate only, do not mutate cache or publish. Empty trust ring rejects before any connection. No production endpoint/key/caller; no app behavior changes. Version 1.0.1, versionCode 2, debug suffix slice31B3C, no dependencies, new permissions, ads, analytics, Git/Play actions. Bundled catalogue remains only active source.

Verification: 85/85 focused JVM tests passed (69 existing security tests + 16 retrieval tests) using simulated HttpsURLConnection, actual JCA RSA, strict schema and real temp filesystem for explicit cache commit boundary. Reproduce `bash tools/sandbox/verify-31B3C.sh`. Static checker 122 Kotlin files, zero warnings, two known omitted bundled asset errors. 477 app @Test annotations (461+16), actual Gradle report authoritative. Initial 84/84 run passed; added cache boundary test, fixed its fixture string escaping after one compile failure, final 85/85 passed. Full Android build and actual TLS/DNS/HTTP provider behavior remain pending. No live server contacted.

Decisions/limitations: no redirect allowlist exceptions, no production endpoint or signing pin. Signature/payload publication mismatch fails safely; no app-level automatic retries. Total deadline is cooperative, not a hard cancellation guarantee: DNS, TLS negotiation, blocking response headers or read/close may overrun it; Android may try multiple addresses. HTTP headers are interpreted by platform, not a custom wire parser. No custom TLS certificate pins, no guarantee against platform-wide cookie/authenticator/proxy settings; review those and live transport before enabling. Host validation constrains locally reviewed names, not DNS resolution to public IP addresses. Existing model archive DownloadManager redirects remain unchanged and must be reviewed before remote publication. Cache history remains untouched by retrieval, including offline/failure; caller must reverify with current pins and capture live installed/download state under publication ownership lock, then explicitly commit and reparse before publishing. Existing local cache corruption/rollback, full-history deletion, key migration, freshness/expiry and emergency model withdrawal limitations remain. No independently measured network timing or Android TLS acceptance. Do not expose retrieval or enable background polling.

Next: 31B4A integrate inactive refresh coordinator with lifecycle/request ownership, fresh snapshots and cache acceptance, then 31B4B user-controlled refresh UX, status and safe offline fallback; activate only after owner-reviewed endpoint/key, real Android TLS tests, model archive redirect review, freshness/retirement and migration decisions, parser/model/licence review and end-to-end acceptance. 31C previews, 32A+ Indian-language voices, 33A+ international, 34 Tamil feasibility, 35+ advanced speech, release. Preserve versionCode 2 until Play upload confirmed; retain cumulative source and self-contained handover each checkpoint.

## Historical documentation (superseded where inconsistent)

## Slice 31B3B — current checkpoint (2026-12-10)

Owner verified 31B3A: all binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 35s (44 tasks, 16 executed, 28 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB install Success (158752350-byte APK). Exact Gradle test count not printed. Prior manual feature acceptance and RinisoSpeech 1.1.2 sister-app pilot remain pending.

31B3B adds inactive `AuthenticatedCatalogueCache`, using two bounded signed-record slots and a 44-byte committed anchor (magic, slot, catalogue version, SHA-256 of exact payload). Reverify current pins, schema, bundled baseline, anchor hash/version on load. Fresh only if anchor and both final records absent. Stage candidate to inactive slot with file sync and atomic same-directory rename, then atomically replace anchor; previous anchor/record stays valid until commit. Reject older/conflicting signed candidates through CatalogueUpdatePolicy; require supplied installed/active snapshots before commit. Interrupted update before anchor swap leaves previous committed record usable; missing/corrupt anchor or active record blocks remote operation rather than choosing older slot. With surviving anchor, `restoreExact` requires exact committed payload and currently trusted signature, rechecks baseline and supplied snapshots, and atomically repairs active slot. No implicit history reset or non-atomic move fallback. No production caller, no endpoint/key, no runtime catalogue changes, no permissions/dependencies, no native changes, no ads/analytics, no Git/Play actions. VersionName 1.0.1, versionCode 2, debug suffix slice31B3B. Bundled catalogue remains only active source.

Verification: 69/69 focused JVM tests passed (19 schema + 16 authentication + 19 policy + 15 new cache tests); real temporary filesystem, JCA RSA and injected IO exceptions just before atomic rename, not actual process kill or power loss. `bash tools/sandbox/verify-31B3B.sh`. Static checker 120 Kotlin files, 0 warnings, only two known missing binary asset errors. Expected cumulative 461 app @Test annotations (446+15); actual Gradle test report authoritative. Full Android Gradle/Android filesystem testing pending. No production keys generated. New tests cover fresh/unchanged, persistence across instances, rollback and same-version conflicts, failure before either rename, retry, orphan first commit, corrupted/deleted active record, exact recovery, deleted/corrupt/oversize anchor, invalid signature, removed key, oversized record, changed baseline and active snapshot admission. See verification log and diff.

Decisions/limitations: anchor is local state, not cryptographically protected from a privileged adversary restoring old anchor+record together; deletion of ALL history, reinstall or backup rollback can reset local history. Future owner must use app-private noBackupFilesDir, single process and serialize live download/installed snapshots and publication under ownership lock; process-wide cache mutex alone is not a cross-process lock. Load does not capture installed/active snapshots; do not publish parsed view directly, reparse authenticated bytes and check live state. First commit interrupted after record rename but before anchor rename, or missing/corrupt anchor with remnants, blocks remote operations until explicitly reviewed recovery/migration; no automatic reset. If active record corrupt and exact signed payload unavailable, remote remains blocked. A changed APK baseline or removed key may block recovery; planned migration/rotation handling needed before activation. No time expiry, emergency withdrawal or privileged tamper resistance. File fd.sync and atomic rename are not directory fsync; full power-loss durability not established, and atomic replacement support must be checked on actual Android/Windows. Crash-left temporary files may accumulate; cleanup policy pending. Bundled fallback does not change remote accepted history. No current device behaviour expected to change. Independent parser/model/licence/signing review still needed.

Next: 31B3C bounded HTTPS network retrieval with exact endpoint allowlist, redirect policy, timeouts, size bounds, authentication and offline failure handling; keep inactive. 31B4 user-controlled refresh, coordination with installed/download ownership, fallback and recovery UX; activation only after owner-reviewed key/endpoint, freshness/retirement/migration decisions, Android provider and filesystem checks, independent review and end-to-end verification. 31C previews, 32A+ Indian voices, 33A+ international, 34 Tamil feasibility, 35+ advanced speech and release. Preserve versionCode 2 until confirmed Play upload. Deliver cumulative source and self-contained handover every checkpoint.

## Historical documentation (superseded where inconsistent)


## Slice 31B3A — current checkpoint (2026-12-10)

Owner verified 31B2: binary assets present; `test assembleDebug --continue` BUILD SUCCESSFUL in 30s (44 tasks, 18 executed, 26 up-to-date); Galaxy M31 Android 12 online; non-streaming ADB push/install Success (158752350-byte APK). Exact Gradle test count not printed. Manual feature acceptance and real sister-app integration remain outstanding.

31B3A adds inactive `CatalogueUpdatePolicy.evaluate`. It compares signed candidate bytes against the trusted APK asset and last committed authenticated payload, rejecting catalogue version rollback, byte conflicts at equal version, pack deletion/renaming, decreasing pack versions and any entry change without a higher pack version (including presentation metadata). Reparse private signed bytes rather than trusting the mutable parsed object view. Permit additive packs, reorderings and versioned model changes, provided family, complete licence metadata/acceptance key, default speaker and existing speaker keys/numeric IDs/gender/effective languages remain compatible; no loss of existing pack languages. For supplied installed manifests, compare same-version manifest and archive provenance, reject downgrades and case aliases, protect identity; unrelated installed voices are not touched. For supplied active download entries, require exact entry equality. A rejected candidate changes no state. Return NEW_VERSION or UNCHANGED only, not a publication grant. No production caller or changes to AppGraph, downloads, bundled asset, reader, permissions, dependencies, GPL, public API, persistent format, ads or analytics. versionName 1.0.1/versionCode 2/debug suffix slice31B3A; RinisoSpeech 1.1.2 candidate unchanged. No Git/Play actions.

Verification: 54/54 focused JVM tests passed (19 prior schema, 16 prior authentication, 19 new policy tests) with real JCA RSA signatures, actual bundled catalogue, actual schema and model classes, repository JUnit stand-in. Tests include signed rollback, exact replay, whitespace conflicts, additions, removals, pack version/hash conflicts, licence, family, speaker and language identity, installed provenance and active snapshots, and mutation of the parsed view. Reproduce `bash tools/sandbox/verify-31B3A.sh`. Expected full app @Test count 446 (427+19, actual Gradle report authoritative). Static checker 118 Kotlin files, zero warnings, two known omitted binary assets. Full Android Gradle and device verification pending. No actual network, persistence or installation state exercised by new tests; fixtures use ephemeral signing keys in memory only.

Decisions and limitations: deliberately additive-only initial policy; no remote pack removal or emergency revocation; future retirement/migration protocol must be designed before activation. Any metadata edit requires a pack revision (could offer redundant update for presentation-only change), any payload-byte edit requires a catalogue revision. No semantic model equivalence or speaker authenticity guaranteed; monotonic numbers do not detect a trusted publisher relabeling old model bytes under a higher version. Existing archive URL per ID stays fixed by schema. No time-based expiry or freeze detection. No durable high-water mark, no protection against cache deletion/reinstall, no synchronized snapshot or atomic publication; caller must capture real installed/active entries under ownership lock and reverify prior/candidate under current local pins. Missing history must not silently become first run. Current parsed authenticated view can be mutable; never use it as authority, always reparse private bytes for publication. A newer APK baseline can conflict with old remote history; explicitly design recovery, not silent reset. Production trust remains empty and online catalogue disabled. No key or endpoint chosen. Manual check: offline Voices/Reader and existing downloads continue as before.

Next 31B3B: authenticated durable cache and recovery; define high-water mark, corruption/deletion behavior, atomic commit/reverification, concurrency and app upgrade/key rotation recovery, with failure injection. Then 31B3C bounded HTTPS and redirect policy, 31B4 user-controlled refresh and offline fallback (including installed and active ownership gating). Keep activation disabled until full pipeline, owner public key/endpoint, retirement/freshness policy, parser review, native model/licence and physical device acceptance. 31C previews, 32A+ Indian voices, 33A+ international, 34 Tamil feasibility, 35+ advanced speech and release. Preserve versionCode 2 until confirmed Play upload; deliver cumulative source and self-contained handover every checkpoint.

## Historical documentation (superseded where inconsistent)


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

## Slice 31A — current checkpoint (2026-12-10)

Owner's 30B Windows log: all binary assets in place; `test assembleDebug --continue` BUILD SUCCESSFUL in 44s (44 tasks, 25 executed, 19 up-to-date). Cumulative 30A and 30B build/tests passed. ADB reported Galaxy M31 offline; PowerShell 5.1 treated `get-state` stderr as terminating NativeCommandError before installation. Last confirmed installed slice remains 29. No source failure, no actual phone checks or exact Gradle test count reported. Retry 30B install only if desired; subsequent cumulative 31A install also covers it. Do not uninstall or clear app data.

31A: display-only local catalogue discovery. Search pack name/id, displayed manifest languages (tags, localized/English/native names and regional display names), speaker names/keys, family, licence and summary. Case-insensitive whitespace-separated terms intersect. 200 UTF-16 unit input cap. Language choices use available displayed manifests, normalize primary languages and include multilingual packs. Installed/not-installed and optional fast filter (existing SpeedEstimate.FAST_AT; measured or predicted, unknown excluded). Sort catalogue order, name, smallest known archive or fastest estimate; unknown values last; stable ties by name/id. Existing installed/available sections remain separate and sort applies within each section. Count, clear filters, empty-state guidance, wrapping chips and scrollable language/sort selection dialogs. External language filter remains authoritative until explicitly cleared; changing external language resets local controls. Local controls saved for recreation, not persisted as preferences. No automatic selection, network traffic, download, licence acceptance or speech. Existing pack actions, polling and consent checks preserved. No native engine, permissions, dependencies, schema, GPL, no-ads or integration changes. versionName 1.0.1, versionCode 2, debug suffix slice31A; RinisoSpeech 1.1.2 candidate unchanged. No Git/Play actions.

Verification: 26/26 focused JVM tests passed, 16 new VoiceDiscovery tests and 10 previous VoiceLibraryLanguage tests using actual pure Kotlin implementation, host Locale and repository JUnit stand-in. Reproduce with `bash tools/sandbox/verify-31A.sh`. Static checker 111 Kotlin files, zero warnings, exactly two known missing binary asset errors. Expected full Gradle count 391 (375 + 16, actual report authoritative). Android/Compose compilation and rendering not tested here. No device benchmark. Search is substring-based, not fuzzy or accent-normalizing; host and Android locale names can vary. Search matches pack metadata, not individual selectable speaker rows. Installed pack metadata is used even if update supports additional languages; size sort uses catalogue download size rather than actual installed footprint; no speed guarantee; live speed changes may move rows or hide packs under fast filter. Filters can hide active downloads; clear filters to see all. Very large catalogues may require indexing/debouncing and virtualized language chooser; current implementation is for local bundled catalogue. Same-language external request while already open does not reset local filters unless filter changes; no new external intent contract. Manual checks remain for all previous features and actual shared-library pilot.

Acceptance: run full Windows Gradle suite and install. Open Voices, search model/speaker, Hindi or English, locale tag; combine language/status/fast filters, test unknown speed and no matches; clear all. Check sorting within installed/available, download/installation progress, update/delete and licence dialogs; rotation, large font, TalkBack, light/dark. Open via language-specific sister-app intent, verify filter and clear path. Check existing clipboard privacy, reader restoration and Quick Settings. No automatic download or voice selection expected.

Next: Slice 31B secure online catalogue design and implementation in bounded steps: define authenticated/pinned trust policy, schema validation, version/rollback rules, atomic cache, bundled fallback, opt-in refresh, offline and failure behavior, licensing and download integrity. No unsigned or unvalidated voice manifests should be accepted. 31C previews/download improvements, 32A+ Indian languages, 33A+ international voices and translations, 34 Tamil feasibility, 35+ advanced features, release gates. Keep versionCode 2 pending upload confirmation, preserve offline-first and no ads/analytics. Deliver complete cumulative source and self-contained handover every checkpoint. Candidate shared helper remains isolated until real sister-app pilot. No release upload or Git push.

## Historical notes (superseded where inconsistent)

## Slice 30B — current checkpoint (2026-12-10)

Owner requested continuation. Last confirmed Windows build/test/install is Slice 29 (29s, 44 tasks, non-streaming ADB Success on Galaxy M31 Android 12). No 30A Windows output or manual acceptance supplied. The cumulative 30B build must verify both 30A and 30B; manual Quick Settings, speech timing, TalkBack, privacy, recovery and sister-app pilot still pending. No release upload confirmation.

A-05 targeted performance correction: AppGraph starts reader restoration once, lazily, in its process-wide main scope. ReaderStartup uses Dispatchers.IO for creation/read/decode of ReaderMemory, returns to the owner thread for ReadAloud.restore, and only then publishes readiness and starts persistence collection. Home stays interactive and shows a restoration status instead of an empty/incorrect reader card; ReaderActivity uses a loading state and waits before dispatching initial intent and enabling its controls. ReadAloud remains main-thread confined; no file-format changes. Failure is logged and unblocks the UI; failed storage construction does not retry on Main. PendingReaderLaunch retains latest pre-ready intent, dismisses a deferred clipboard offer on stop and revokes deferred share autoplay when backgrounded. A still-pending supplied share may load silently after recreation, only when the saved intent matches; normal recreated activities do not autoplay. Finishing/destroyed activity does not dispatch deferred launch. Existing explicit clipboard confirmation, focus/keyguard and sensitive clipboard safeguards remain. In a rapid pre-ready sequence, only latest launch is handled; earlier share may be superseded intentionally. No automatic background clipboard read.

A-19 targeted polling reduction: VoiceLibrary.refresh(onlyIfTracked = true) skips catalogue rebuild when authoritative tracked-download snapshot is empty; explicit startup refresh, store listener, download/cancel actions and download-complete broadcast continue existing publication. While visible, VoicesViewModel still checks active downloads each one-second poll, but samples free space and speed estimates every fifth poll (first immediately). This reduces repeated detail sampling by ~80% by cadence; not a measured battery or latency gain. Existing active download ownership, error recovery and scheduling backoff preserved. Screen close stops poller as before. No permanent background task added. No native synthesis, model cache, CPU policy, APK asset, permissions, dependencies, schema, shared API, ads/analytics or GPL changes. versionName 1.0.1, versionCode 2 unchanged, debug suffix slice30B; RinisoSpeech 1.1.2 still candidate. No Git or Play actions.

Verification: 73/73 focused reader tests (6 new startup/launch regressions plus 67 existing reader, memory and launch-policy tests) and 33/33 selected VoiceLibrary tests (3 new poll regressions plus 30 earlier selected cases) passed; total 106/106, nine new app @Test methods. Host Kotlin/JVM, repository JUnit stand-in, coroutine compatibility helper for the older local jar; download tests use Android/manifest/archive substitutes as documented in prior harness. Actual storage and coroutine thread handoff tested; a deliberately blocked loader lets owner-thread work proceed before readiness. Idle test counts zero catalogue accesses in 60 conditional polls; explicit refresh still publishes; active and cancelled download tests pass. Initial harness invocations omitted NowPlaying and range-aware EngineHost dependencies; fixed compile list, both final runs passed. Static checker: 109 Kotlin files, 0 warnings, only two expected omitted asset errors. Source has 375 @Test annotations; real Gradle count authoritative. Android AppGraph/Activity/Compose/ViewModel integration not compiled here, no device or battery profiling. Reproduce using `bash verification/30B-focused-harness/run.sh /path/to/QVoice` from extracted handover. Large binaries deliberately excluded; use existing Windows folder and tools/get-binaries.ps1.

Limitations: disk read/decode moved off Main, but rebuilding sentence indexes, state writes' encoding, initial preference reads, catalogue lazy first access and some system IPC remain; no claim that all startup I/O or ANRs are eliminated. Slow disk may delay reader availability and fresh share until restore finishes; no arbitrary timeout that could risk overwriting memory. A load failure may leave no restored text for that session. Free space/speed indicators can be stale until next fifth poll (~5 seconds plus execution time); actual download preflight still checks current space/speed. One-second poll loop still runs while library visible and checks tracked preferences. No measured startup speed, memory, CPU or battery improvement on phone. Additional profiling needed before further broad optimisation.

Manual acceptance: save harmless multi-paragraph text and place; stop/pause and let writer finish; force-stop debug app (does not clear data) and reopen Home/Reader; expect restoration and correct place without autoplay. Try empty/damaged memory, quick fresh text share, two shares, rotation/background/back during restore, new clipboard tile and launcher shortcut (no automatic private speech), sensitive clipboard confirmation, normal Home Continue and reading notification. During active voice download verify progress/cancel/retry/installation; while idle reopen library and check list/speed/space. Run 30A accessibility checks. Optional performance comparison: use same saved text/device/build type, run five cold starts each for 30A and 30B using `adb shell am force-stop com.riniso.qvoice.debug` then `adb shell am start -W -n com.riniso.qvoice.debug/com.riniso.qvoice.ui.MainActivity`; record TotalTime and manually note time to reader ready. Force-stop ends any active speech. Compare median and variability; am start does not measure fully restored content. Profile idle library vs active download using Android Studio CPU/energy profiler or local adb dumpsys, without uploading or logging private reader text; document device, duration and conditions. No need to clear storage. Verify new build first; treat measurements as future evidence, not results from this environment.

Next: Slice 31A advanced local voice library (search, language/installed/available/speed filters, accessible empty states, retain external language filter and no automatic downloads). 31B–C secure catalogue and previews; 32A+ Indian languages; 33A+ international voices/translations; 34 Tamil feasibility; 35+ pronunciation, export and diagnostics; release gates. If Windows cumulative build fails, fix 30A/30B before 31A. Preserve versionCode 2 until owner confirms Play upload and continue cumulative source + handover each checkpoint. Keep sister-app candidate isolated pending real pilot. No secret/signing data in package.

## Historical checkpoint notes (superseded where inconsistent)

## Slice 30A — current checkpoint (2026-12-10)

Owner verified Slice 29: binary assets in place, `test assembleDebug --continue` BUILD SUCCESSFUL in 29s (44 tasks: 23 executed, 21 up-to-date); non-streaming ADB installed the 158677254-byte APK on Galaxy M31 (Android 12), Success. Exact Gradle test count not printed. This confirms cumulative app compilation/tests/install, not manual Quick Settings, privacy, speech timing or sister-app behaviour.

Implemented targeted onboarding and accessibility refinements. SetupStatus.kt separates connecting/failed/ready-default/ready-not-default/ready-unknown; blank or null engine preference remains unknown, debug and release package identities remain distinct. Home copy explains optional default-engine setup and limits coverage to apps using Android TTS preference and installed languages. Failed setup links to Help; unknown status offers Settings/Help. Home adds a discoverable quick-access card explaining tile and launcher shortcut consent. Existing Help adds screen-reader safety guidance. Home Speak/Stop, Reader notice actions and voice library update/delete/retry controls wrap with FlowRow; installed status is above buttons; voice default badge stacks below name. CPU thread dialog scrolls, custom Help and radio rows have 48dp minimum height, Help rows expose Button role, voice cards expose selected semantics, and important errors/reader notices use polite live regions (not continuously changing percentages). No automatic default-engine switch or tile addition, no new permission/dependency, no changes to reader consent, synthesis engine, shared candidate or persistent formats. versionName 1.0.1, versionCode 2 unchanged, debug suffix slice30A. No Git/Play actions.

Verification: 11/11 focused pure Kotlin tests passed (8 new SetupStatusTest cases, 3 existing ReadableWidthTest cases), compiled with Kotlin 1.9.0 and repository JUnit stand-in; reproducible via `bash tools/sandbox/verify-30A.sh`. Static checker 107 Kotlin files, 0 warnings, two known missing bundled binary assets. Expected 366 app @Test annotations (358 prior + 8); actual Gradle report authoritative. First harness invocation failed due to missing stdlib in Java classpath, corrected by using Kotlin runner; repeatable script passed. Compose verification-only stubs expanded for new APIs but full stub/API verification, Android Gradle compilation and rendering not run here. No claim of TalkBack compliance, contrast certification or full device coverage.

Manual acceptance: on debug build verify Home when QVoice is/is not system default, return from Settings, and test speech without changing preference. Confirm Quick Settings/launcher shortcut instructions match available actions. Enable large font (including maximum available), large display size, portrait/landscape, light/dark; check Speak/Stop, CPU dialog scroll/select/close, Home voice selection/default badge, Reader confirmation/dismiss/retry and library update/delete/retry remain visible and reachable. Enable TalkBack with a known working engine first; check labels, selected states, Help roles, focus traversal and polite error announcements without repeated chatter. Do not change TalkBack's engine until a compatible fast voice is verified and a working alternative is available. Check Quick Settings tile privacy separately (Slice 29), playback and language links (27–28B), previous fault recovery tests. OEM behaviour, extreme text size, top/bottom bars, actual TalkBack announcements and focus remain unverified; not a comprehensive accessibility certification. Home has one extra card, which adds scrolling; no mandatory onboarding wizard. Existing Home TTS connection lifecycle and actual settings availability remain unchanged; performance audit to follow.

Next: Slice 30B performance audit/optimisation. Prioritise measured or demonstrable main-thread I/O, including reader restoration (A-05), catalogue refresh and unnecessary allocations. Preserve privacy, startup and reader state; separate risky changes into smaller checkpoints if needed. Do not claim measured speed gains without benchmarks. Then 31A voice search and filters, 31B–C catalogue/previews, 32A+ Indian languages, 33A+ international languages, 34 Tamil feasibility, 35+ advanced speech and release checks. Keep versionCode 2 until owner confirms upload; maintain no ads/analytics, GPL and offline-first policy. RinisoSpeech 1.1.2 remains candidate until real sister-app pilot. Deliver cumulative source and complete self-contained handover every checkpoint.

## Slice 29 — current checkpoint (2026-12-10)

Owner's Slice 28B Windows `test assembleDebug --continue` succeeded in 29s (44 tasks: 16 executed, 28 up-to-date); binaries present; ADB non-streaming install returned Success for 158675546-byte APK on Galaxy M31 Android 12. This supersedes previous pending build/install notes. Exact test count not printed. Manual playback range alignment, language links, earlier recovery/privacy checks and separate RinisoSpeech pilot not confirmed.

Quick Settings tile implemented as a momentary navigation action, `reader.ReadClipboardTileService`. Manifest exports only with signature-level `android.permission.BIND_QUICK_SETTINGS_TILE` service binding restriction (not a uses-permission), QS_TILE intent filter, static monochrome QVoice icon and explicit label. No clipboard or speech access in tile. Unlocked tap opens ReaderActivity with existing ACTION_READ_CLIPBOARD, which only offers confirmation. Locked tap uses unlockAndRun, rechecks lock and invalidates obsolete/duplicate callbacks through per-tap ownership; removal and service destruction invalidate outstanding callbacks. ReaderActivity retains focus/keyguard/explicit consent requirements, sensitive-clipboard second confirmation, and no automatic reading on recreation. Existing speech may continue if already playing. API 26–33 uses Intent launch; API 34+ uses immutable one-shot PendingIntent with NEW_TASK, per Android documentation https://developer.android.com/reference/android/service/quicksettings/TileService and https://developer.android.com/develop/ui/views/quicksettings-tiles . Exceptions in tile launch are logged without private content. No automatic tile addition, persistent listener, background clipboard access, new uses-permissions, dependencies or changes to engine/reader code or sister-app contract. Help has manual tile setup instructions; existing help indices preserved. versionName 1.0.1, versionCode 2, debug suffix slice29; shared helper 1.1.2 candidate unchanged. No Git/Play actions.

Verification: standalone harness compiles actual tile service and ReaderLaunchPolicy against simulated Android classes and JUnit stand-in: 15/15 passed (10 new service tests and 5 existing policy tests). These new service tests are outside app Gradle suite; expected app test count remains 358 (estimate, actual Gradle report authoritative). Static checker: 105 Kotlin files, 0 warnings, two expected missing bundled assets. Full Android compile, manifest merge and actual SystemUI integration unverified locally. No lock-screen or API 34+ device claim. OEMs may differ in tile editor, unlock callback timing and background launch policy; if still locked or callback becomes stale, no launch, user may retap after unlock. No automatic add-tile prompt; user must add tile manually. Tile is navigation only, not a live playback toggle. A previously submitted Android launch cannot be recalled by the service; reader still requires consent. User-facing error feedback on launch failure is not added; retry or use launcher shortcut.

Manual acceptance: install debug update preserving app data; edit expanded Quick Settings, add QVoice: Read copied text (choose debug app if both builds installed). Copy harmless text; tap tile; verify no new speech until explicit Read copied text confirmation. Cancel or dismiss; no new speech. Confirm and listen. Repeat from an existing ReaderActivity with remembered text, empty clipboard, sensitive clip (where supported), rotation/background, rapid taps, locked screen and cancelled unlock. Test removal/re-addition, TalkBack label and both API 26–33 and 34+ on device/emulator if available. Verify launcher clipboard shortcut, normal sharing and existing reader playback still work. No new private text should be read from tile without explicit consent. Continue previous manual checks separately.

Next: Slice 30A accessibility and onboarding; inventory existing Compose semantics, focus/navigation, large fonts, contrast, screen reader labels, first-run engine setup and useful help entry points. Prioritise small testable fixes, then 30B performance. Preserve versionCode 2 until upload confirmation and deliver cumulative source ZIP and self-contained handover ZIP for every checkpoint.


## Slice 28B — current checkpoint (2026-12-10)

Owner's cumulative 28A Windows test/assemble passed in 40s (44 tasks: 23 executed, 21 up-to-date). All binary assets in place; ADB initially not running, subsequently started; non-streaming push install of 158675546-byte APK returned Success on Galaxy M31 (Android 12). Thus 26C/27/28A cumulative app build and installation verified; exact test count not printed, manual language-filter/playback and separate shared-helper pilot not confirmed. This status supersedes older pending notes below.

A-04: RangedPcmOutput supplies Android SynthesisCallback.rangeStart before the first nonempty post-Sonic PCM buffer of each valid forward source span. Counts accepted mono PCM16 bytes / 2 in Long, skips unrepresentable frame markers, null/out-of-bounds/overlapping/older ranges, and deduplicates repeated native buffers. Stop checked before marking and between PCM writes; rejected output terminates this request. RuntimeException from optional marker disables further markers for the request while audio continues; logs best effort. Existing completion protocol, reader sentence highlighting, text splitting, native generation and audio processing otherwise unchanged. Initial marker at frame 0 is passed as specified; AOSP playback queue maps it to AudioTrack marker 1. See https://android.googlesource.com/platform/frameworks/base/+/HEAD/core/java/android/speech/tts/SynthesisPlaybackQueueItem.java . Markers must precede audio submission; cancellation or rejection racing the marker can leave an already submitted marker, whose delivery is framework-owned. No word-level timing, actual audible timing, file-synthesis callback delivery or third-party highlighting guaranteed. Client must listen to onRangeStart and track utterance ownership. No new reader UI, no new permissions/dependencies, no changes to RinisoSpeech candidate 1.1.2, no Git/Play actions. versionName 1.0.1, versionCode 2, debug suffix slice28B.

Verification: 59/59 selected JVM tests passed (12 new RangedPcmOutputTest cases; 47 prior range/chunker/read-ahead/prosody cases), using actual PCM, Sonic Java, reader text and queue code plus repository JUnit stand-in. Test harness included. Static checker: 104 Kotlin files, zero warnings, two expected omitted bundled assets. Full Android service compile and device marker timing not tested here. Expected full Gradle count 358 (prior estimate 346 + 12); actual report authoritative. Retain existing binary assets and use non-streaming ADB. Next: Slice 29, privacy-safe Quick Settings reading tile, preserve explicit confirmation for clipboard and locked-screen safety; no automatic clipboard access. Keep versionCode 2 until upload confirmation. Deliver complete cumulative source and handover each checkpoint.

Manual acceptance: use a TTS client with onRangeStart logging and QVoice debug selected; test repeated sentences, long text, Hindi/English where available, normal/fast/slow rates and pitch. Check monotonic frames and UTF-16 ranges, no repeated native-buffer markers, audible alignment, stop/flush with a new utterance, and plain playback/WAV output. QVoice reader still has sentence highlighting, not a new chunk-level UI. Test Slice 27 language link and previous manual privacy/download checks; pilot RinisoSpeech separately. Do not infer device results from JVM tests.

## Slice 28A — current checkpoint (2026-12-10)

Owner authorized continuation. No QVoice Slice 27 Windows log was supplied; the latest pasted log is ProjectTrack and must not count toward QVoice acceptance. Slice 26C passed Windows test/assemble but installation timed out; last confirmed installed QVoice is 26B. Slice 27 and 28A need cumulative Windows verification. No sister-app pilot or manual playback confirmed.

A-04, provenance foundation: TextChunker now returns chunks with original UTF-16 start/end-exclusive ranges, tracked through whitespace collapse, trimming, sentence/early clause splits, hard splits and packed groups. Legacy string APIs delegate to the same implementation. ReaderText.sentenceRanges uses source offsets instead of substring search. SherpaSpeechModel attaches a chunk range to each native audio buffer, SpeechModel offers an optional range-aware method (default null provenance), ReadAhead preserves metadata in its existing FIFO with sample-based backpressure and cancellation, and QVoiceTtsService receives tagged buffers. JNI callback remains a concrete SherpaChunkCallback. No Android rangeStart call yet: Slice 28B must map output frames after pitch/rate stretching and deduplicate repeated model-input spans. Source spans refer to the exact text submitted to the chunker, not raw imported text before ReaderText.prepare; packed spans may include whitespace or line breaks not spoken. No exact word timing; hard splits preserve surrogate pairs but may split extended grapheme clusters/combining sequences as before. Mapping arrays add linear memory overhead; no performance benchmark yet. No new permissions, dependencies, schema, public sister-app contract or native model changes. versionName 1.0.1, versionCode 2, debug suffix slice28A; RinisoSpeech 1.1.2 candidate remains isolated. No Git or Play changes.

Verification: 36/36 focused JVM tests passed (11 new TextRangeTest tests, 14 existing TextChunker tests, 11 existing ReadAhead tests), using actual Kotlin chunking, reader text, and queue code and repository JUnit stand-in. Differential harness compared 500 deterministic inputs with Slice 27: 1500 sentence/split/group comparisons passed. Static checker: 102 Kotlin files, zero warnings, two expected omitted bundled assets. Full Android build, native Sherpa wrapper/Android service compilation and runtime, actual timing, accessibility, and device tests remain pending. Expected app test count 346 (prior estimate 335 + 11; actual Gradle output authoritative). Initial static check failed due to wildcard import in new test; replaced with explicit imports, rerun confirmed expected two asset errors only. The source does not include large binaries; use tools/get-binaries.ps1 and existing build directory.

Next: Slice 28B, actual output-frame reporting (rangeStart) on consumer side; validate post-Sonic sample offsets, repeated buffers, empty output, cancellation and error paths, and do not invent word boundaries. Maintain versionCode 2 until upload confirmation; deliver cumulative source and handover ZIPs. Sister-app pilot remains separate.

Device checks: play repeated text with tabs/newlines and multilingual samples; confirm no new gaps or incorrect stopping, test fast/slow rates and pitch; check reader sentence selection with repeated text. Test Hindi/English filtered library and clear filter from Slice 27. No new external range callbacks should be expected in 28A.

## Testing a new zip (Windows PowerShell)

The same steps for every slice; the slice's own checks are in its section
below. Phone connected by USB with USB debugging on (or use Android Studio:
open the project, then the green ▶ Run button installs it on the phone).

1. Unpack over the project (the download folder and the zip's name change):

   ```powershell
   Expand-Archive -Force "$env:USERPROFILE\Downloads\QVoice-slice24-src.zip" -DestinationPath "C:\Users\Public\QVoice-slice02-fix1-src"
   ```

2. Unit tests, then build and install on the phone:

   ```powershell
   cd C:\Users\Public\QVoice-slice02-fix1-src\QVoice
   "sdk.dir=C:/Users/Public/sdk" | Set-Content local.properties
   & "C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat" test installDebug
   ```

   "BUILD SUCCESSFUL" at the end means the tests passed and the app is on
   the phone. A failure prints the reason above that line: paste it to me.
   If it says binary files are missing, run step 4 first, then this again.

   Unpacking over the folder keeps files a slice deleted. When a slice's
   section below lists deleted files, remove them once (they are never
   needed again).

3. Only if something on the phone misbehaves, the log (paste both outputs):

   ```powershell
   $adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
   & $adb logcat -d -s QVoice:I QVoice.Tts:I
   & $adb logcat -d -b crash
   ```

4. Optional, any time: the binary-file check (prints "in place" three
   times when all is well; downloads only what is missing):

   ```powershell
   powershell -ExecutionPolicy Bypass -File tools\get-binaries.ps1
   ```

## Automated checks

| Check | Command | Where it runs |
|---|---|---|
| Unit tests (247) | `gradle test` | your machine; also run in the authoring sandbox |
| Static project checks | `python tools/check_project.py` | anywhere with Python 3 |
| Kotlin compile of all non-Compose code (incl. both view models and the reading service with its media session and notification), warnings as errors | (sandbox: kotlinc 2.2.10 against android-35, sherpa-onnx 1.13.8, Commons Compress 1.27.1) | authoring sandbox |
| Compose screens compiled against stubs of the real Compose 1.9 / Material 3 1.3.2 API (made from the published API signature files), warnings as errors, then the Compose compiler plugin's checks | `bash tools/sandbox/verify.sh` step 4; stubs in `tools/sandbox/compose-stubs/` | authoring sandbox |
| Every real catalogue archive installed by the app's `ArchiveInstaller`, result compared file by file with the archive | `QVOICE_ARCHIVES=<folder> bash tools/sandbox/verify.sh` | authoring sandbox |
| Catalogue regenerated from the archives (checksums, sizes, required files, espeak data identical to the shared copy) | `python tools/catalog/make_catalog.py --archives <folder>` | anywhere with Python 3 and the archives |
| Voices spoken by the real sherpa-onnx engine and transcribed back (every speaker, every language) | (sandbox: Python sherpa-onnx + Whisper; results in docs/CATALOGUE.md) | authoring sandbox |
| `tools/get-binaries.ps1` on copies of the project: everything missing (both downloads), everything present (nothing downloaded), the voice from the old zip (no download), a truncated eSpeak NG zip (rebuilt), a damaged old zip and a wrong download checksum (both refused, nothing changed), extra files and leftover zips removed; the zip it builds read with java.util.zip as the app does (same 355 files, same content hash) | (sandbox: PowerShell 7.4) | authoring sandbox |
| The eSpeak NG zip sent with slice 1 = the voice archive's `espeak-ng-data` folder (rebuilt byte for byte with Python's zipfile, level 9) | (sandbox) | authoring sandbox |
| GitHub workflow: actionlint, and every action input checked against that action's own `action.yml` at the pinned major version | `actionlint .github/workflows/build.yml` | authoring sandbox |
| Unit tests, the Compose compiler, a debug APK, lint (a gate since slice 20), an unsigned release build (R8, resource shrinking, lint's release checks) — with the real Android tools, on every push | `.github/workflows/build.yml` | GitHub (first run, slice 20: all green) |
| The GPL components' source archives, checked against sherpa-onnx's pinned hashes, published as release assets | `.github/workflows/gpl-sources.yml` (on a `gpl-sources-*` tag) | GitHub |
| Timeline model: per-chunk generation times × the sandbox-to-M31 factor (4.1), with and without read-ahead. Reproduces the 0.2.2 log (Kitten int8: 0.74 s first audio, 5.0 s gap; measured 0.72 s, ~5 s) | (sandbox: Python sherpa-onnx) | authoring sandbox |
| Same-run sandbox speeds of every family, mapped onto the M31 measurements (the source of the catalogue's speed hints, see tools/catalog/make_catalog.py) | (sandbox: Python sherpa-onnx) | authoring sandbox |
| Fast speech: model-alone vs Sonic-alone vs model 1.5× + Sonic at 1.5-4×, word error rate by Whisper on ten Harvard sentences, two voices; Sonic pitch on real voices (F0 before/after) — the numbers behind D-041 | (sandbox: Python sherpa-onnx + the vendored Sonic.java) | authoring sandbox |
| Launcher icon under circle, squircle and rounded-square masks, themed glyph, Play icon, feature graphic — rendered and looked at | `python tools/brand/make_brand_assets.py` (+ preview renders in the sandbox) | authoring sandbox |
| Native libraries 16 KB page aligned (`readelf -l`: LOAD align 0x4000 for all three ABIs) | `readelf -lW <lib>.so` | authoring sandbox |
| Brand colours: every text/background pair ≥ 4.5:1 (WCAG AA) | (sandbox script) | authoring sandbox |

Guards are proven by mutation: each was broken on purpose in a copy and the
named test failed there.

| Guard | Test that catches it |
|---|---|
| Engine lock across load/use/release | `concurrentLoadNeverReleasesTheModelInUse` |
| Install lock vs start-up cleanup (eSpeak NG data copy and downloads) | `startupCleanupWaitsForARunningInstall` (both suites) |
| Byte budget; evict before load; release returns bytes | `byteBudgetMakesRoomBeforeLoading`, `kokoroLanguagesShareTheBudget`, `modelBiggerThanTheBudgetStillLoadsAlone` |
| SHA-256 check (same-size, one-bit change) | `rejectsAnyOtherFile` |
| Required-files check before the swap | `archiveWithoutAFileTheManifestNamesIsNotInstalled` |
| Never create links from an archive | `neverCreatesLinks` |
| Each TextChunker rule (10 mutations) | `TextChunkerTest` |
| sherpa-onnx callback has `Integer invoke(float[])` | `sherpaCallbackHasTheMethodTheNativeCodeLooksUp`; checker rule 10 |
| Generation runs ahead of playback (a synchronous ReadAhead) | `producerRunsAheadOfTheListener` (and 4 others) |
| Logged speed excludes waiting for playback | `synthTimeExcludesWaitingForTheListener` |
| ReadAhead returns only after its thread ended | `listenerStopEndsTheProducerBeforeRunReturns`, `listenerFailureStopsTheProducer` |
| Read-ahead queue is bounded | `queueIsBounded` |
| Opening clause cuts (threshold, both minimum lengths, space after Latin marks, spaced dashes, CJK commas, first break not last — 7 mutations) | `TextChunkerTest` |
| Engine class generates only inside ReadAhead | checker rule 11 |
| A changed thread count reloads the model | `changedLoadSettingsReloadOnNextUse` |
| The retired int8 copy is neither listed nor kept | `retiredBuiltInVoiceIsHiddenThenDeleted` (2 mutations) |
| Names saved with the old built-in id still resolve | `savedChoiceUnderTheOldBuiltInIdStillApplies` |
| Automatic default skips voices too slow for the phone | `automaticDefaultKeepsUpOnThisPhone`, `defaultsOnASlowPhoneKeepUp` |
| Keeping up outranks the region | `keepingUpOutranksRegion` |
| Speed samples: short utterances ignored, smoothing, measured beats predicted | `SpeedBookTest` (3 mutations) |
| "Slow on this phone" is asked first, before the licence | `questionsComeInOrder` |
| Catalogue speed hints validated | `rejectsBadEntries` |
| Every asset checked before sherpa-onnx is given it (it would end the process) | `missingAssetFailsBeforeTheNativeLoad` |
| No folder from inside the APK (eSpeak NG data, dictionary) | `aVoiceInTheApkCantUseItsOwnFolders` |
| The copy earlier versions made of the built-in voice is neither listed nor kept (2 mutations) | `oldCopyOfTheBuiltInVoiceIsHiddenThenDeleted` |
| First use of the built-in voice copies the eSpeak NG data | `storeListsBuiltInVoiceBeforeAndAfterSetup` |
| Built-in voices listed first | `builtInVoicesComeFirst` |
| Memory budget sizes the built-in voice from the APK | `footprintOfABuiltInVoiceComesFromTheApk` |
| The asset files match what the code asks for; nothing unused is packed | `BundledAssetsTest` |
| Rates past 1.5× go to Sonic, not the model | `fasterRatesStretchTheModelsFastestClearSpeed` |
| Sonic's pitch is applied | `pitchMovesThePitchNotTheLength` |
| Each chunk is flushed (no word tail held for the next chunk) | `everyChunkComesOutWhole` |
| Overshooting samples are clipped, not wrapped into clicks (the Sonic.java change) | `overshootIsClippedNotWrapped` |
| Reader: late callbacks of dropped utterances ignored | `callbacksOfDroppedUtterancesAreIgnored` |
| Reader: a call pauses but keeps the audio request, so reading resumes after it | `aCallPausesAndReadingResumesAfterIt` |
| Reader: with a screen reader on, nothing is queued ahead | `aScreenReaderGetsATurnAfterEveryPiece` |
| Reader: a paragraph no voice can read stops reading there, with the reason | `aParagraphNoVoiceCanReadStopsReadingThereAndSaysWhy` |
| Reader: Han-only text goes to Chinese, not Japanese | `aVoiceOfTheTextsScriptOtherwise` |
| Reader: only blank lines separate paragraphs | `blankLinesSeparateParagraphsAndHardWrapsAreJoined` |
| Stop lets go of the engine, ends the session, restarts a finished text (3 mutations) | `stopEndsTheSessionButKeepsTheTextAndThePlace`, `stopAfterTheEndStartsOverAndStopWithNothingIsHarmless` |
| No notification outside a listening session (loaded but not started) | `theNotificationExistsOnlyDuringAListeningSession` |
| A Play that fails at once starts no service | `aPlayThatFailsAtOnceStartsNoService` |
| No "next" on the last paragraph (Android 13+ controls) | `theNotificationSaysWhenReadingIsDoneOrWhyItStopped` |
| Sleep timer: stops between paragraphs when due, queues nothing ahead near the end (2 mutations) | `theSleepTimerStopsBetweenParagraphsOnceItsTimeIsUp` |
| Sleep timer: an expired timer doesn't stop the next Play | `aTimerThatRanOutWhilePausedDoesntStopTheNextStart` |
| Sleep timer: cleared when the text ends and on Stop (2 mutations) | `theTimerEndsWithTheTextOrWhenTurnedOff` |
| Sleep timer: the notification gets its time | `theNotificationExistsOnlyDuringAListeningSession` |
| Voice choice: the speaker picks voices afresh and the paragraph restarts, only while reading (3 mutations) | `anotherVoiceIsHeardAtOnceFromTheParagraphsStart` |
| Voice choice lists only the paragraph's language | `theReadersVoiceChoiceListsEveryVoiceOfTheLanguage` |
| Readable width: phones keep 16 dp margins; side system bars are cleared (2 mutations) | `ReadableWidthTest` |
| Shared files: UTF-16 by its mark, binary refused, the cap held over a slow stream (3 mutations) | `SharedTextTest` |
| Home's preview: whole words, "…" when cut | `aSnippetIsWholeWordsAndSaysWhenItIsCut` |
| Feedback details name QVoice (or "unknown") as the engine | `theEngineIsNamedPlainlyWhenItIsQVoiceOrUnknown` |
| Reader memory: written only when the text or the place changes | `changesThatTouchNeitherTextNorPlaceWriteNothing` |
| Reader memory: a finished text is remembered from its start | `aFinishedTextIsRememberedFromItsStart` |
| Reader memory: an emptied reader deletes it, once | `anEmptiedReaderForgetsTheTextOnce` |
| Reader memory: a damaged file is deleted, not kept | `aDamagedMemoryIsDeletedRatherThanKept` |
| Reader memory: a restored text isn't written back | `aRestoredTextIsNotWrittenBackUnchanged` |
| Reader memory: a file of another version or damaged is refused | `foreignOrDamagedTextIsRefused` |
| Reader memory: a burst of changes costs one write, the latest wins | `aBurstOfChangesCostsOneWriteAndTheLatestWins` |
| A remembered text never replaces one that arrived first | `aRestoreNeverReplacesATextThatCameFirst` |
| A clip marked sensitive isn't even fetched unless asked for | `aSensitiveClipIsRefusedWithoutBeingRead` |
| No deprecated `Locale` constructors (the owner's JDK 21 build warns; the sandbox can't see it) | checker rule 12 (caught the three real ones) |
| Debug shortcuts match the main ones except the package (2 planted drifts) | checker rule 13 |
| Battery warning: the restricted bucket or the user's restriction, nothing else (2 mutations) | `everyOrdinaryBucketIsFine`, `theRestrictedBucketOrTheUsersRestrictionWarns` |
| "Preparing": on after Play, a jump and between paragraphs; off at the first audio (2 mutations) | `theReaderSaysWhenTheVoiceIsStillPreparing` |
| "Preparing": off on pause and on an engine error (2 mutations) | `nothingIsPreparingOnceReadingStops` |
| Text size: any stored value lands on the closest step | `otherValuesGoToTheClosestStep` |
| Sentences: next/previous by sentence; a paragraph tap starts it | `nextAndPreviousMoveBySentenceAndAParagraphTapStartsIt` |
| Sentences: the sleep timer still ends at a paragraph's end, queueing inside it (2 mutations) | `theSleepTimerStillEndsAtAParagraphsEnd` |
| Sentences: only a sentence queued while another plays is marked "ahead" (no fast-start cut) | `onlyASentenceQueuedWhileAnotherPlaysIsMarkedAhead` |
| Sentences: a remembered sentence is clamped to its paragraph | `aRememberedPlaceOutsideTheTextIsClamped` |
| Sentences: the notification has "next" until the last sentence | `theNotificationHasNextUntilTheLastSentence` |
| Memory: a new place writes only the place; a place counts only for its own text (2 mutations) | `aNewTextIsSavedWithItsPlaceAndThenOnlyThePlace`, `aPlaceOfAnotherTextStartsAtTheTop` |
| Memory store: a waiting text survives place-only writes; a place alone after a delete is dropped (2 mutations) | `aBurstOfChangesCostsOneWriteAndKeepsAWaitingText` |
| Memory: a version-1 file is rewritten in two parts at once | `aVersionOneFileIsRewrittenInTwoPartsAtOnce` |

The static checker was also run against copies with planted errors (seven
in slice 1, a bogus member import in slice 2) and reported each.

The Compose files (`ui/HomeScreen.kt`, `ui/VoicesScreen.kt`,
`ui/AboutScreen.kt`, `ui/MainActivity.kt`, `ui/Theme.kt`) are compiled here
only against stubs of the Compose API (since slice 7; the stubs follow the
published signature files, see `tools/sandbox/compose-stubs/README.md`). The
Compose plugin's code generation, lint, R8 and resource merging run only in
your build, so a build error there is still possible; paste it back.

If `assembleRelease` ever fails with "Missing classes detected while running
R8", copy the rules from `app/build/outputs/mapping/release/missing_rules.txt`
into `app/proguard-rules.pro` (the known ones for Commons Compress are there
already) and tell me which classes it named.

## On-device test — slice 1

Takes about 5 minutes. Needs one phone (Android 8+).

0. **One-time setup.** Put the three binary files in place (README.md,
   "Binary files"): download the AAR into `app\libs\`, copy the two voice
   zips (unextracted) into `app\src\main\assets\bundled\`.
1. **Build and install.** From the project folder in PowerShell:
   `& "C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat" installDebug`
   (or Run in Android Studio).
2. **First launch.** Open QVoice. Within a few seconds the top card changes
   from "Starting the voice engine…" to "QVoice is installed". The list shows
   8 voices (Rosie first, marked Default).
3. **Try it.** Tap **Speak**. You should hear Rosie read the sample. The line
   under the buttons shows "Speech started after N ms" — **note N** (first
   run includes copying the voice; tap Speak again and note the second N).
4. **Voices.** Tap ▶ on two or three other voices; each plays its sample in a
   different voice. Tap **Make default** on one; the Default label moves.
5. **Stop.** Paste a long paragraph, tap Speak, then Stop within a second:
   speech stops immediately.
6. **System settings.** Tap **Open text-to-speech settings**, choose QVoice
   as the preferred engine, then tap **Play** there (Settings' own sample).
   Come back: the card now says "QVoice is your phone's voice".
7. **Speed.** In Settings set Speech rate high, tap Play: faster speech.

Please report: the two "started after" numbers from step 3, the phone model,
and anything that didn't match the description.

Optional, if Logcat is handy: filter on `QVoice` — every utterance logs one
line with the calling app, voice, first-audio time, total time, audio length
and model load time.

## On-device test — slice 2 (voice downloads)

About 20 minutes, most of it waiting for downloads. Use Wi-Fi; about 1 GB
free space is needed for everything below.

1. **Build and install** as in slice 1 (same command). Gradle downloads one
   new library (Commons Compress) the first time, so the PC needs internet.
   The slice-1 binary files stay where they are; nothing new to copy.
   The About screen should show version **0.2.2-slice02**.
   *Android Studio instead:* File → Open the project folder. The included
   `gradle/wrapper/gradle-wrapper.properties` makes Studio download Gradle
   9.4.1 once (about 140 MB). To use your existing copy instead: Settings →
   Build, Execution, Deployment → Build Tools → Gradle → Distribution:
   *Local installation* → `C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1`.
   *If you tapped Make default in the slice-1 test, that choice stays in
   force and the "Default" marks below won't move; that's correct.*
2. **Voice library.** Home now ends with a **More voices** card. Tap
   **Get more voices**. "On this phone" shows *Kitten Nano — Built in*;
   "Available to download" shows seven packs with sizes (Kokoro 350 MB,
   Supertonic 3 129 MB, five Piper voices 67 MB).
3. **A small one first: Kristin.** Tap **Download**. The card shows
   "x MB of 67 MB" and the notification shade shows progress. Then
   "Checking the download…", "Installing… N%", "Installed". **Note how long
   the install part took.**
4. **Use it.** Back on Home, Kristin is in the list and marked **Default**
   (a download beats the built-in voice). Tap ▶ on Kristin, then **Speak**
   twice and **note the second "started after N ms"** (Piper should be much
   faster than Kitten).
5. **Supertonic 3.** Download: a licence dialog appears first; read it and
   tap **Accept and download**. After install, Home shows **language chips**.
   Tap **Hindi (India)**: the sample text switches to Hindi; tap Speak and
   note N. Try one more language chip.
6. **Kokoro.** Download (350 MB; install takes a minute or two — **note the
   time**). **English (United States)** now defaults to *Heart*. Speak a
   long paragraph: does it keep up without gaps? Note N. Try *Alpha* in the
   Hindi chip and compare it with Supertonic's Hindi.
7. **Leave during an install.** Start a download of John, press Home while
   it installs, come back a minute later: it should be installed.
8. **Cancel.** Start Norman, tap **Cancel**: the notification disappears and
   the card shows Download again.
9. **Offline.** Start Cori, switch on airplane mode: "Waiting for a
   connection…". Switch it off: the download continues.
10. **Delete.** Delete Kristin (confirm). It disappears from Home; English
    (US) falls back to Heart.
11. **Android settings.** Settings → Text-to-speech → QVoice → Language:
    choose Hindi, tap Play. Also tap "Install voice data" (if your phone
    shows it): QVoice's voice library opens.

Please report: phone model; the install times (steps 3 and 6); the
"started after" numbers for Kristin, Supertonic Hindi and Kokoro; whether
Kokoro kept up on a long paragraph; anything that didn't match.

Logcat (optional): filter on `QVoice` — each install logs
"Install <voice>: INSTALLED/FAILED", each utterance its timings.

**If the app crashes**, with the phone still connected, run in PowerShell:

```powershell
& "C:\Users\Public\sdk\platform-tools\adb.exe" logcat -d -b crash
```

and paste the output: it is the crash's stack trace, nothing else.

Harmless build messages: "Unable to strip the following libraries" (the
native libraries are already stripped; stripping needs the NDK, which isn't
installed) and "Consider enabling configuration cache".

## On-device test — slice 3 (smooth speech)

About 15 minutes. Same phone as before; Kristin should still be installed
(if not, download it once from the Voices screen).

1. **Update the source and fetch the new built-in voice** (PowerShell;
   adjust the folder if yours differs):

   ```powershell
   Expand-Archive -Force -Path "$env:USERPROFILE\Downloads\QVoice-slice03-src.zip" -DestinationPath "C:\Users\Public\QVoice-slice02-fix1-src"
   cd "C:\Users\Public\QVoice-slice02-fix1-src\QVoice"
   powershell -ExecutionPolicy Bypass -File tools\get-binaries.ps1
   ```

   (Since slice 11 the script is `get-binaries.ps1`, which also checks the
   other binary files.) The script downloads 64 MB from GitHub, checks it, and ends with
   "Done: ...kitten-nano-en-v0_8-fp32.zip (about 52 MB)"; it also deletes the old
   int8 zip. *If it says tar isn't found (Windows older than 10 1803):
   extract `kitten-nano-en-v0_8-fp32.tar.bz2` with 7-Zip and zip the four
   files LICENSE, model.fp32.onnx, tokens.txt and voices.bin (no folder) into
   `app\src\main\assets\bundled\kitten-nano-en-v0_8-fp32.zip`.*
2. **Build, install, start with a clean log:**

   ```powershell
   & "C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat" test
   & "C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat" installDebug
   $adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
   & $adb logcat -b all -c
   & $adb shell am start -n com.riniso.qvoice.debug/com.riniso.qvoice.ui.MainActivity
   ```

   About shows **0.3.0-slice03**. The Voices screen shows one Kitten Nano
   (Built in) — the old copy is gone.
3. **Built-in voice.** Select Rosie, tap **Speak** three times (wait for
   each to finish). Expected: speech starts within about half a second, at
   most one short pause after "Hello!", no long silence. Under the buttons:
   "This voice runs N× faster than real time on this phone (4 CPU threads)".
   **Note N** from the third run.
4. **Kristin.** Select Kristin, **Speak** three times; note N. No pauses.
5. **A long text.** Tap the text box, clear it, then type this in from the
   PC (the phone stays connected):

   ```powershell
   $p = "Good morning. Your next appointment is at half past ten, with Doctor Rao. Traffic on the way is light, so leaving at ten should be enough. Remember to bring the reports from last week, and the letter from the insurance company. After that, you have lunch with Priya at one o clock, at the new cafe near the station."
   & $adb shell input text ($p -replace ' ', '%s')
   ```

   Speak it with Kristin, then with Rosie. Listen for pauses between
   sentences.
6. **Stop and switch.** Speak the long text with Rosie; after two
   sentences tap **Stop** (sound stops at once). Speak again, and after two
   sentences tap ▶ on Bruno: Bruno should start within about 2 seconds.
7. **CPU threads.** Tap **CPU threads: Automatic (4)**, choose **2**. Select
   Rosie, Speak twice, note N from the second run (the first one reloads the
   voice). Repeat with **1** and **3**, then set it back to **Automatic**.
8. **Paste the log:**

   ```powershell
   & $adb logcat -d -s QVoice:I QVoice.Tts:I
   & $adb logcat -d -b crash
   ```

Please report: the N values (steps 3, 4 and 7), whether you heard pauses in
steps 3-5, and whether Bruno started quickly in step 6. The log line per
utterance now reads "model ready in …, first audio …, generated X ms of audio
in Y ms (Z× real time, N threads)", and "stopped: ended … ms after the stop
request" after a Stop.

## On-device test — slices 4 to 7 (1.0.0: logo, speed on this phone, new Home, storage diet)

About 5 minutes, same phone. Nothing to download.

1. **Update, build, install.** Two one-time extras this time. The built-in
   voice moves from a zip to plain files: the script does it from the zip you
   already have (no download). And the versionCode went from 5 back to 1, so
   Android refuses a plain install over the old build once ("version
   downgrade"); `-d` allows it for this test build and keeps your voices:

   ```powershell
   Expand-Archive -Force -Path "$env:USERPROFILE\Downloads\QVoice-slice07-src.zip" -DestinationPath "C:\Users\Public\QVoice-slice02-fix1-src"
   cd "C:\Users\Public\QVoice-slice02-fix1-src\QVoice"
   Remove-Item app\src\main\res\drawable\ic_launcher_foreground.xml -ErrorAction SilentlyContinue
   powershell -ExecutionPolicy Bypass -File tools\get-binaries.ps1
   & "C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat" test assembleDebug
   $adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
   & $adb install -r -d app\build\outputs\apk\debug\app-debug.apk
   & $adb logcat -b all -c
   ```

   The `Remove-Item` line deletes the 0.3.0 launcher-icon file that the new
   icon replaced (extracting a zip never deletes files; this one is unused).
   The script ends with "Removed the old kitten-nano-en-v0_8-fp32.zip." and
   "Done: …\kitten-nano-en (57.3 MB in 4 files)". If Android still refuses
   the install, `& $adb uninstall com.riniso.qvoice.debug` (before slice 20:
   `com.riniso.qvoice`) and install again
   (downloaded voices then need downloading again). Later builds install with
   `installDebug` as usual.
2. **Look:** the home-screen icon is the new logo (if the launcher still
   shows the old one, long-press → remove from home screen and add it again
   from the app drawer: launchers cache icons). Open QVoice: the logo sits
   next to the name, colours are indigo/navy. If QVoice isn't your preferred
   engine, Home starts with the dark "Make QVoice your phone's voice" card;
   its button opens the TTS settings, which now list **QVoice
   Text-to-Speech**. Choose it and come back: the card turns into a small
   "QVoice is your phone's voice" confirmation. Voices show an initial in a
   coloured circle; tap one and "Make default" appears on it. About shows
   **1.0.0-slice07**.
3. **Speed on this phone:** open **Voices**. Within a few seconds each voice
   shows a speed line — e.g. Kristin and LJ "Expected to be fast", Kokoro
   "Expected to be slow… about 0.3×". Tap **Download** on Supertonic 3: a
   "Slow on this phone" question appears first — tap **Cancel**.
4. **Automatic default:** back on Home, English (United States) should no
   longer default to a Kokoro voice (unless you chose one with Make default
   earlier). Tap Speak once with Rosie (built in), then once with Kristin: in
   Voices, Kristin now says "Fast on this phone · N× real time" (measured).
5. **Log:**

   ```powershell
   & $adb logcat -d -s QVoice:I QVoice.Tts:I
   & $adb logcat -d -b crash
   ```

   New lines to look for: "Deleted old copies of built-in voices: 57 MB
   freed" (this first start only) and "Built-in voice kitten-nano-en: read
   from the APK (54 MB model, stored uncompressed)". A warning saying
   "stored compressed" instead would mean the build ignored `noCompress`.

Please report anything that didn't match, and the log.

## On-device test — slice 8 (fast speech and pitch)

About 2 minutes, after the build and install steps of the slice being
installed (for slice 8 on its own: the same steps as above with
`QVoice-slice08-src.zip`, and `gradle.bat test installDebug` instead of the
`assembleDebug` + `adb install -r -d` pair if slice 7 is already on the
phone).

1. Home → Try it: Speed **2.5x**, Speak. Fast but clear, same voice pitch.
   Then Speed **1x**, Pitch **1.3x**, Speak: higher voice, normal speed.
2. Optional, if you use TalkBack: set a fast speech rate in TalkBack and
   swipe through a screen.
3. Log (the Speak lines now end with "speed 2.50x (model 1.50x, stretch
   1.67x), pitch 1.00x"):

   ```powershell
   & $adb logcat -d -s QVoice:I QVoice.Tts:I
   & $adb logcat -d -b crash
   ```

## On-device test — slice 9 (read aloud)

About 3 minutes after installing (build and install as for the slice before;
`installDebug` is enough once slice 7 or later is on the phone).

1. **Selection:** in Chrome, long-press a word in an article, drag to select
   a few sentences, then in the menu choose **Read aloud** (on some phones
   it's under ⋮). The reader opens and reads; the highlighted paragraph
   follows. Tap **Pause**, then play: it resumes at that paragraph. Try ⏭,
   ⏮, the speed button (bottom left) and tapping another paragraph.
2. **Share:** share a note or a message as text (for example from Keep or
   WhatsApp: Share → QVoice / Read aloud): the reader reads it. Sharing a web
   page from Chrome's menu shows a hint instead of reading the address.
3. **Home:** the "Read aloud" card → Open the reader → ✎ (top right) → paste
   something → Read aloud.
4. Optional: play music in another app while it reads — the reader pauses.
5. Log:

   ```powershell
   & $adb logcat -d -s QVoice:I QVoice.Tts:I
   & $adb logcat -d -b crash
   ```

   Each paragraph shows as a "Spoke … for com.riniso.qvoice.debug" line
   (`com.riniso.qvoice` in the version from Play).

## On-device test — slice 10 (listening with the screen off)

About 4 minutes after installing. Use a text of several paragraphs (select
most of an article in Chrome → Read aloud).

1. **Screen off:** while it reads, press the power button. It keeps
   reading. Press power again: the lock screen shows a QVoice player ("Read
   aloud", "Paragraph 3 of 12"); pause and play from there.
2. **Another app:** go back to Chrome (back button). It keeps reading. Pull
   down the notification shade: the player's ⏮ ⏯ ⏭ work, and expanding it
   shows ✕ (Stop), which ends reading and removes the player.
3. **Resume later:** play again from the reader, then pause from the
   notification and turn the screen off; after a minute or two press Play on
   the lock screen: it continues at the same paragraph. (After 10 minutes
   paused, the player goes away by itself; no need to wait for that.)
4. Optional, with wired or Bluetooth headphones: the headset's play/pause
   button pauses and resumes.
5. **Back while paused:** open the reader from the notification, pause,
   press back: the notification goes away.
6. Log:

   ```powershell
   & $adb logcat -d -s QVoice:I QVoice.Tts:I
   & $adb logcat -d -b crash
   ```

   Nothing new to look for when all is well; a "Read aloud: couldn't …"
   warning would mean Android refused the notification.

## On-device test — slice 12 (sleep timer)

One minute, no waiting for the timer. In the reader, while it reads: tap the
moon (top right) → **15 minutes**. The moon now shows the time reading will
stop, and the notification says "… · stops at" the same time. Open the moon
again → **Turn off**: both go back to normal. (To see it stop, set it at
bedtime; it finishes the paragraph, then pauses.)

## On-device test — slice 13 (the voice in the reader)

One minute. While the reader reads English: tap the speaking head (top
right). The list shows the English voices with the current one selected;
pick another: the paragraph starts over in that voice. Home's voice list now
shows it as Default too.

## On-device test — slice 14 (headings)

Optional, for TalkBack users only: with TalkBack on, open Home, choose
"Headings" in TalkBack's reading controls (swipe up or down with one finger
to change them), then swipe down: TalkBack jumps from section to section.

## On-device test — slice 15 (shortcuts, landscape)

Two minutes.

1. On the home screen, long-press the QVoice icon: **Read aloud** and
   **Voices** appear. Tap each: the reader (paste field, or what it is
   reading) and the voice library open.
2. Turn the phone to landscape on Home, the reader and the voice library:
   the content is centred with margins at both sides, and nothing sits under
   the navigation bar. Back to portrait: everything as before.

## On-device test — slice 16 (text files)

Two minutes. Make a small text file on the PC and put it on the phone:

```powershell
"A shared file.`r`n`r`nIts second paragraph." | Set-Content -Encoding UTF8 "$env:TEMP\qvoice-test.txt"
$adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
& $adb push "$env:TEMP\qvoice-test.txt" /sdcard/Download/qvoice-test.txt
```

1. On the phone, open **Files** → **Downloads** → long-press
   `qvoice-test.txt` → **Share** → **QVoice** (or "Read aloud"): the reader
   reads "A shared file." then its second paragraph.
2. Press back, open QVoice: Home's Read aloud card shows "“A shared file.
   Its…”"-style opening words, where the reader is, and **Back to the
   reader**, which returns to it.

## On-device test — slice 17 (About: feedback, rating, privacy policy)

Two minutes. Files deleted by this chunk (remove once, from the project
folder): `Remove-Item -ErrorAction SilentlyContinue store\privacy-policy.html`

1. Home → ⓘ (About). Under the logo: **Send feedback** and **Rate QVoice**.
2. **Send feedback**: your mail app opens a new email to
   support@zinijo.com, subject "QVoice feedback (1.0.1-slice24)", the
   cursor above a "Details for QVoice support" block with the app and
   Android versions, the phone and the preferred engine. Discard it (or
   send yourself a test).
3. **Rate QVoice**: the Play Store opens QVoice's page ("not found" until
   the app is on Play: expected).
4. **Read the privacy policy** (under Privacy): the browser opens
   zinijo.com/qvoice/privacy.html ("not found" until you upload
   `store/privacy.html`).
5. **Source code** shows https://github.com/cyber-cyper/qvoice; tapping it
   opens the repository.

## On-device test — slice 18 (continue listening)

Three minutes.

1. Open the reader (Home → Open the reader), paste a text of four or more
   paragraphs (blank lines between them), play, and let it reach the third
   paragraph. Pause.
2. Kill QVoice completely (this also ends the notification):

   ```powershell
   $adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
   & $adb shell am force-stop com.riniso.qvoice.debug
   ```

3. Open QVoice: Home's Read aloud card shows the text's opening words,
   "Paragraph 3 of …" and **Continue listening**. Tap it: the reader opens
   at the third paragraph (highlighted, in view) and reads on from there.
4. Restart the phone and open QVoice: the same.
5. In the reader, tap the pencil (**Read something else**): the paste field
   offers **Back to the previous text**; tap it: the text is back, at its
   place.
6. While it reads, share a web page from Chrome (⋮ → Share → QVoice): the
   reading goes on, with "QVoice reads text, not web pages…" above the
   text; **Dismiss** removes it.

## On-device test — slice 19 (historical; use slice 25A checks instead)

Two minutes.

1. Copy a sentence in any app (Chrome, Messages). Long-press the QVoice
   icon → **Read copied text**: the reader opens and reads it; Android
   shows "QVoice pasted from your clipboard".
2. Copy a password from your password manager (Google Password Manager,
   Samsung Pass…), then **Read copied text** again: the reader says the
   copied text is marked as private and doesn't read it; **Read it anyway**
   reads it.
3. Copy a photo (long-press it in Gallery → Copy, if your phone offers it),
   then **Read copied text**: "There's no text on the clipboard."
4. Drag **Read copied text** from the long-press menu to the home screen: a
   "Clipboard" icon that does the same.

## On-device test — slice 20 (QVoice debug next to the Play version)

One time, before installing this build: remove the old test build (it has
the Play version's package and would block installing QVoice from Play).
Its downloaded voices go with it.

```powershell
$adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
& $adb uninstall com.riniso.qvoice
```

Then install as usual (`gradle test installDebug`).

1. The launcher shows **QVoice debug**; About shows version
   1.0.1-slice22 (or later).
2. Android's text-to-speech settings list **QVoice Text-to-Speech
   (debug)**; choose it as the preferred engine (or keep Google's until
   the Play version is installed).
3. Long-press QVoice debug's icon: Read aloud, Read copied text, Voices;
   each opens QVoice debug's screen (not another app).

## On-device test — slice 21 (Help, battery warning)

Three minutes.

1. Home: a **?** next to ⓘ in the top bar. Tap it: Help, with nine
   questions. Tap one: its answer opens (the one before closes); tap again
   to close. "How do I make apps speak with QVoice?" → **Open
   text-to-speech settings** opens them; "Reading stops when the screen
   turns off" → **Open QVoice's app settings** opens App info.
2. Back from Help returns to Home. About → **Help** opens it too, and back
   returns to About.
3. Battery warning: Settings → Apps → QVoice debug → Battery →
   **Restricted**, then back to QVoice: a "Battery saving can stop QVoice"
   card under the setup card; its button opens the same App info. Set it
   back to **Optimized** (or Unrestricted) and return: the card is gone.
4. Without QVoice as the preferred engine, the setup card shows **Need
   help?** under its button; it opens Help.

## On-device test — slice 22 ("Preparing the voice…")

Two minutes; easiest with a large voice (Kokoro or Supertonic) if one is
installed, otherwise right after opening QVoice (the first sentence loads
the voice).

1. Reader: paste a text and play. Until the first word: a ring around the
   play button and "Preparing the voice…" at the right of the controls;
   both go when it speaks. Between paragraphs with the built-in voice:
   nothing flickers.
2. Change the speed while reading: the ring shows briefly if the voice
   needs a moment.
3. Home → Try it with the same large voice: "Preparing the voice…" under
   Speak until it speaks, then the timing line as before.

## On-device test — slice 23 (text size)

One minute.

1. Reader with a text: ⋮ (top right) → **Text size** → **Largest**: the
   text grows at once, line spacing with it; the tick moves. Back to
   **Normal**.
2. Close the reader and open it again: the size is kept.
3. ⋮ → **Read something else**: the paste field, with **Back to the
   previous text**.

## On-device test — slice 24 (sentence by sentence)

Three minutes. Paste a text with several sentences per paragraph (a news
article works well).

1. Play: the sentence being read has a darker mark inside the highlighted
   paragraph, and moves with the voice. At **Largest** text size, a long
   paragraph keeps the sentence being read in view.
2. **Next** and **Previous** move one sentence (on screen, in the
   notification and on headset buttons). Tapping a paragraph starts it from
   the top.
3. Change the speed while reading: the sentence starts over, not the
   paragraph.
4. Pause in the middle of a paragraph, close QVoice completely
   (`adb shell am force-stop com.riniso.qvoice.debug`), open it, **Continue
   listening**: it goes on from that sentence.
5. Listen across a few sentences: no new pauses inside sentences (a long
   sentence isn't cut at its first comma any more except right after Play).

## Not testable yet

Sister-app integration (the helper, deferred by the owner until QVoice is
final); Tamil and Malayalam voices (left to Google's engine for now, the
owner's decision; see BACKLOG.md).


## On-device test — slice 25A (reader intent privacy)

Use the debug app and harmless sample phrases only. Verify in a quiet place.

1. Copy a harmless sentence. Long-press QVoice debug > Read copied text.
   The confirmation appears, no new speech or clipboard access until the
   button is pressed. Dismiss: no read. Repeat and confirm: sentence is read.
2. With reader paused on a harmless remembered sentence, run the legacy
   CONTINUE_READING action from a different app (or adb command below).
   Reader may open, but speech does not resume. Home > Continue listening
   still resumes in one tap; notification opens without restarting audio.
3. Repeat clipboard shortcut with empty reader and with remembered text.
   Confirm once, verify sensitive test clip is refused, then explicitly tap
   Read it anyway. Use a fake sensitive string, never a real password.
4. Open confirmation, then rotate, leave/background, or lock the phone.
   Return: no automatic clipboard read. Dismiss or open another share; the
   old confirmation is not actionable. Check empty/non-text clipboard.
5. Share text, .txt file and PROCESS_TEXT from another app; verify playback,
   then close/reopen the reader without unintended replay. Check TalkBack
   and large font confirmation/dismiss controls if available.

Optional adb smoke checks on the debug variant (not a full external-app test):

```powershell
$adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
& $adb shell am start -n com.riniso.qvoice.debug/com.riniso.qvoice.ui.ReaderActivity -a com.riniso.qvoice.action.CONTINUE_READING
& $adb shell am start -n com.riniso.qvoice.debug/com.riniso.qvoice.ui.ReaderActivity -a com.riniso.qvoice.action.READ_CLIPBOARD
```

First command must not resume paused text; second only offers confirmation.
Repeat cold and warm. Shell privileges differ from an ordinary app; a separate
unprivileged test app is the stronger integration check. Focused policy tests
are not substitutes for this device check.

## Slice 25A1 — reader memory persistence

Run `test assembleDebug --continue` on Windows before installing. Both previously failing ReaderMemoryTest cases and the two new tests must pass. On the phone, read shared harmless text containing multiple sentences/paragraphs, move to a later sentence, pause, wait for background persistence, stop the app using Settings, reopen via Home and confirm the remembered position. Replace the text and repeat; check that Read something else clears it. Repeat 25A clipboard/privacy checks. Do not infer crash durability under abrupt power loss from these tests.


## Slice 25B — Download lookup failures

Run `test assembleDebug --continue` (expected 260 app tests, from 254 expected in 25A1 plus six). VoiceLibraryTest includes fake-provider faults, cold restart, a real empty result after a fault, completion recovery and install lookup retry. Full Android scheduling behavior is not exercised by these JVM tests.

On the debug app, choose a small licence-approved downloadable voice on Wi-Fi and start it. Observe progress, turn Wi-Fi off and on, leave/reopen the library, and restart the app from Settings if desired. The same download should remain tracked while Android still knows it; cancel should remain available. Finish the download and confirm one successful installation and working speech. Separately cancel another download and verify it disappears. Network interruption alone is not a null-cursor or provider-exception test; these faults require a test double or instrumented environment. Do not clear system DownloadManager data or disable system services on a personal phone. Job retry/backoff, races and schedule rejection require later device/fault injection checks (25C–25E).


## Slice 25C — Download attempt ownership

Owner's 25B test/assemble and installation passed. For 25C run `gradle test assembleDebug --continue`, then `installDebug` only after success. Nine new VoiceLibraryTest cases (expected 269 app unit tests; use actual report).

Device checks (not yet performed): start a voice download, rapidly tap download again if possible; confirm only one Android download. Cancel while downloading, immediately retry; confirm the replacement keeps its progress and completes. Repeat while another voice is downloading. Leave/reopen the voice screen, restart QVoice, and confirm completed tracked downloads are installed and obsolete queued work does not install a replacement. Confirm normal cancellation, installed voice playback and update/delete UI. Do not cancel an active install (UI intentionally does not offer this). Network interruptions and timing exercises do not guarantee a stale provider response; the deterministic tests explicitly inject those interleavings. Test a legacy tracked download across an app update if practical. Actual scheduler rejection and stopped-job recovery are future checkpoints.

## Slice 25D — Installation scheduling recovery

25C owner Windows Gradle test/assemble passed in 33s (44 tasks), and APK installation passed in 11s on SM-M315F / Android 12. Manual privacy, restore, download interruption and concurrency checks remain pending. 25D implemented; 26/26 selected JVM tests passed, including six new scheduling recovery cases. Full 25D Windows build and device verification pending. Next 25E after verification.

Run `gradle test assembleDebug --continue` (expected 275 app tests; use actual report), then `installDebug` only after success. Six new VoiceLibraryTest regressions inject scheduler false/exception, capped backoff, cancel/replacement, restart, missing row and independent voices. Verify normal download/install/playback and cancellation on a phone. Rejection requires a test double or controlled debug instrumentation; do not disable system services. A waiting installation should retain the same archive and show Cancel; successful later refresh should enqueue once. Actual scheduler and Compose UI are not compiled in the focused harness. No claim of unattended retry after rejection while closed.

## Slice 25E — Installation worker lifecycle

25C is the last owner-verified Windows build/tests/install. Owner authorized continuation without providing 25D build output; 25D remains unverified on Windows. 25E implemented on top of 25D; 32/32 selected JVM checks passed (six new selected tests). Seven new app unit tests total; the real ArchiveInstaller cancellation test is not run locally. Full cumulative Windows build/test/install and Android lifecycle/manual checks pending.

Run `gradle test assembleDebug --continue` (expected 282 app tests; actual report authoritative). Seven new tests: three generation cases (including blocked worker on another thread), three VoiceLibrary ownership/cancellation cases, and one actual ArchiveInstaller cancellation after shared preparation. Focused harness uses a controlled cancellation stand-in, not real extraction. Verify a normal download/install/playback and multiple queued downloads on the phone. For controlled lifecycle tests use debug instrumentation to stop/restart the job during extraction, confirm archive retained on interruption, only current work acknowledged, and retry completes. Do not force-stop the app as a substitute for JobScheduler onStopJob. Repeat privacy, restore and interruption checks from earlier slices.

## Slice 25F — Voice replacement rollback

25D and 25E cumulative Windows Gradle test/assemble and installDebug passed in owner log (33s/11s, Galaxy M31 Android 12; exact test count not printed). This supersedes earlier pending notes. 25F implemented; 47/47 selected JVM tests passed, including 15 new regression tests. Full cumulative Windows build/tests/install and manual device checks for 25F pending.

Run `gradle test assembleDebug --continue` (expected 297 app tests; actual report authoritative), then installDebug. Regression tests in VoiceRollbackTest (13 actual filesystem tests, injected rename failure / simulated intermediate states), InstallTest (shared-data recovery before startup cleanup) and VoiceLibraryTest (delete with leftover backup). On device use a test voice and a controlled debug fixture to interrupt the installer between old-to-backup and new-to-target, then relaunch and check that the previous voice remains playable. After the publication boundary the new voice should remain selected; verify deleting an installed voice and relaunching does not resurrect it. Do not manipulate production voice data or clear app data. Full device fault-injection not performed. Repeat prior privacy, download and job lifecycle checks. No power-loss durability claim.

## Slice 25G — Damaged voice and archive protection

25F and 25G are implemented; neither has owner Windows verification yet. Last verified cumulative source is 25E (owner Gradle test/assemble and installDebug passed). 25G focused Linux JVM run: 63/63 selected tests passed (47 prior, 5 existing integration fixtures, 11 new integrity cases); 2 new archive integration tests are included but not run here. Static checker: 97 Kotlin files, 0 warnings, 2 expected missing bundled binary assets. Full Gradle and phone checks pending; expected app test count 310 (297 + 13).

A-14/15: new VoiceIntegrity preflight checks required family-specific roles, nonempty readable regular files, nonempty dictionary directories, language-specific references and bundled eSpeak core files. New archives get a small length receipt before manifest publication; legacy installs without a receipt remain usable after structural validation. Store scan omits damaged packs; prepare rechecks the current manifest and files before use, and refreshes the snapshot on damage. Catalogue-listed damaged packs can be downloaded again; no automatic deletion. Shared eSpeak readiness now checks five core files, not just marker, and preparation repairs shared data from the bundled ZIP. Tar extraction rejects duplicate/conflicting output paths, unexpected nonregular types, invalid directory/special-file payloads, and absolute drive paths; skipped content has a separate 64 MiB cap and cancellation checks while draining. Existing link skipping and output cap retained. New install validation failure happens before replacement, preserving the prior voice. No new permissions, dependencies, manifest schema or sister-app API change; versionCode 2 unchanged. Optional length receipt is not cryptographic: same-length corruption, nonempty truncated legacy files, deleted receipts, dictionary contents, arbitrary ONNX validity and concurrent mutation after check are not guaranteed. Damaged older packs absent from the catalogue are hidden without dedicated repair/deletion UI. Shared data checks are structural, not full tree checks. Native model access concurrency and actual power-loss durability remain unverified. Archive changes not compiled/run here (Commons Compress unavailable); focused harness uses stand-ins for JSON, Android and archive installer. No Git/Play changes. Next 26A: terminal TTS callback audit and regression tests; review onSynthesizeText/error/stop/blank and ensure exactly correct callback completion paths, preserving existing Android/sister contracts.

Device acceptance: install a catalogue voice, play speech, restart, confirm it remains available; on a disposable debug test device only, simulate a missing required file and confirm the voice is not advertised after restart, re-download and confirm playback. Test failed update preserves existing pack; check existing legacy packs and built-in speech. Do not damage user data or alter production app storage.

## Slice 26A — Callback reliability

Owner confirmed cumulative Slice 25F–25G: Gradle test assembleDebug --continue BUILD SUCCESSFUL in 15s (44 tasks: 22 executed, 22 up-to-date); installDebug BUILD SUCCESSFUL in 13s (39 tasks: 1 executed, 38 up-to-date), installed on SM-M315F Android 12. Exact full test count not printed. This supersedes earlier pending notes. 26A implemented; 26/26 focused JVM tests passed (15 new callback tests, 11 existing ReadAhead tests). Full Windows Gradle and device acceptance for 26A pending; expected 325 app tests (prior estimate 310 + 15).

Run `gradle test assembleDebug --continue` and installDebug. SynthesisCompletionTest covers callback ordering with a fake, and ReadAheadTest covers generation lifecycle. On a test phone check a short and long utterance, Stop during a long utterance, immediate new Speak and queue flush, Android system TTS sample and QRead/LifeCue with QVoice selected. Verify synthesizeToFile through a test client, open the resulting WAV and confirm playback; verify client listener does not receive both error and success for a single failed utterance. Test unavailable language and blank text via a test TTS client (framework may short-circuit blank input). Confirm TalkBack in a safe setting with a known working alternate engine available before switching; restore original preference afterwards. No actual device tests claimed.

## Slice 26B — shared speech initialisation

Owner log for 26A: binaries verified; `test assembleDebug --continue` BUILD SUCCESSFUL in 40s (44 tasks, 16 executed, 28 up-to-date). `installDebug` failed in 2m 5s with `cmd: Failure calling service package: Broken pipe (32)` on SM-M315F Android 12. No source compile/test failure in the log. Installation not verified; last confirmed phone installation was 25G. Exact app test count not printed.

26B (A-12/A-16) implements a per-engine init epoch, owned removable deadlines, ignoring stale/duplicate callbacks, bounded default-system init (15 s), QVoice soft deadline (existing configurable default 4 s), and hard deadline (max of 30 s and soft deadline). During the soft-expired interval all new waiters fall back immediately; a valid late init before the hard deadline can still become ready. Failed starts close the instance and retry on demand after 60 s (no background timer). Constructor or listener setup failures resolve waiters; shutdown invalidates epochs and releases queued closures, and stop/shutdown reset starting counts. Old dispatch waiters cannot decrement a new generation's count. Reentrant stop during init fallback prevents the obsolete request being dispatched; a failing waiter is logged without blocking remaining waiters. The progress listener and audio attributes are installed after successful engine init. Explicit Java ArrayDeque import removes local Kotlin/JDK deque-resolution ambiguity. Public API, voice IDs, engine package, permissions, app versionName 1.0.1 and versionCode 2 unchanged; debug suffix 26B. RinisoSpeech version 1.1.1 is a candidate, canonical file in integration/code only; do not copy to sister apps until 26C and real client verification. No Git or Play changes.

Verification: 15/15 new lifecycle tests passed with actual shared Kotlin source, fake Android APIs and simulated clock; no Android SDK or real Binder verification. QVoice static checker: 99 app Kotlin files, 0 warnings, 2 known omitted bundled assets. No new app Gradle tests (expected count remains 325; actual report authoritative). The normal QVoice app Gradle build does NOT compile the integration helper. Deadlines are Handler-based and cannot guarantee a wall-clock bound during sleep/main-thread stalls or blocking Binder calls. Init waiting callbacks remain main-thread only; stopped speech waiters are dropped by generation when the engine resolves. Cross-engine speech ordering, dispatch exceptions, audio/file fallback, and post-start progress failures remain 26C. Device installation, 26A callbacks and actual sister-app integration remain unverified.

Run the standalone harness and test an actual Android client before distributing the candidate. Next: Slice 26C, shared ordering and fallback.


## Slice 26C — current checkpoint (supersedes previous pending statuses)

Owner log for Slice 26B: all binary assets in place; `test assembleDebug --continue` BUILD SUCCESSFUL in 22s (44 tasks: 16 executed, 28 up-to-date); `adb devices -l` shows device online; `installDebug` BUILD SUCCESSFUL in 11s (39 tasks: 1 executed, 38 up-to-date), installed on SM-M315F Android 12. Cumulative installation resolves the prior 26A broken-pipe issue. No exact full test count printed. Manual playback and actual sister-app tests not confirmed.

Slice 26C (A-13/A-17): one FIFO of logical requests, including file renders, with ownership assigned before routing/initialisation. Only one request dispatched at a time; fallback to system engine retains queue position, with unique utterance IDs, removable start timer and stale callback rejection. Duplicate starts and terminal callbacks ignored; unexpected platform stop resolves current request as error; explicit helper stop/flush/shutdown cancels silently as before. Reentrant callbacks may cancel/flush or enqueue safely; client callback exceptions do not strand queue. Configuration/dispatch exceptions and rejected status codes are handled; engine stop exception/rejection invalidates engine; timeout fallback is not attempted when stopping that attempt fails. Warm-up may initialise but does not change engine language while a request owns the queue. File renders stage in destination directory and atomically replace destination on success only (API 26+ and filesystem support); failure/cancellation cleans staging best effort and does not deliberately delete existing destination. Public signatures, VoiceRef format, engine package, licence and app versionName 1.0.1/versionCode 2 unchanged; debug suffix 26C. Candidate RinisoSpeech 1.1.2; no changes to deployed sister apps. No Git or Play changes.

Verification: 29/29 standalone JVM tests passed (15 previous lifecycle scenarios, adapted where FIFO changes dispatch timing; 14 new ordering/fallback/file cases). Actual canonical code and fake Android TTS API/clock; filesystem tests use real local temp files but fake render content, not real WAV/Android. Static checker: 99 app Kotlin files, 0 warnings, 2 known omitted bundled assets. QVoice app Gradle does not compile integration helper; expected app tests remain 325 (estimate, actual report authoritative). Full 26C Windows app build and installation pending; compile candidate in LifeCue and test real engine ordering, fallback, stop, alarm latency and WAV in a file-rendering sister app before distribution. Serial dispatch can introduce inter-utterance gaps or head-of-line blocking (including file renders); no post-start completion watchdog yet, so a nonresponding engine can stall queue until explicit stop/flush. QVoice fallback after partial speech can repeat text. No guarantee of physical audio stop when Android/provider fails; stop failure closes engine best effort. Queue is in memory and main-thread only; timers depend on Handler scheduling. File outputs require API 26+ and atomic move support; older devices or unsupported moves fail safely; does not validate WAV contents beyond nonempty file; abrupt process death or late native writers can leave temporary files. Caller must supply writable existing parent directory. Actual Android/Binder and filesystem semantics and compatibility remain unverified. No cross-process arbitration.

Next: Slice 27 (A-03) language-directed voice library. Inspect exported EngineActivities/MainActivity/VoicesScreen/VM navigation, accept only valid bounded BCP-47 locale input; show a clearable language filter, handle cold/warm start and absent/invalid extra; preserve install-data intent and privacy. In parallel with roadmap, pilot candidate 1.1.2 in LifeCue on a separate checkpoint before copying to all sister apps. Preserve app versionCode 2 until upload confirmed; retain no ads/analytics, existing GPL and offline-first contracts. Deliver cumulative source and handover every slice. Do not upload or push.


## Slice 27 — language-directed voice library

After successful Gradle build and installation, with the debug package (not Play):

```powershell
$adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
& $adb shell am start -a android.speech.tts.engine.INSTALL_TTS_DATA -p com.riniso.qvoice.debug --es com.riniso.qvoice.extra.LANGUAGE hi-IN
```

Expected: Voices for Hindi; Kokoro and Supertonic are in the bundled catalogue.
Check installed and downloadable sections, no automatic download or default change.
While the library is open, repeat with `en-GB` (English variants), then `ta-IN`
(current bundled catalogue has no Tamil; check empty state unless a compatible
pack is installed), `hi--IN` (invalid, all packs), and with no extra (all packs).
Also test the same language twice after clearing it, cold start, rotate and
recreate (retain active or cleared filter), Show all voices, Back then open
from Home/Help, launcher Voices shortcut, Android install-data flow, and a
wrong-type extra (`--ei com.riniso.qvoice.extra.LANGUAGE 123`, no filter).
No clipboard access, playback, download, or preference change should result
from opening the library. Confirm progress and cancellation still work.
The filter uses the current displayed pack manifest, not potential languages
added by an uninstalled update; it is language-level, not accent/script-level.
No new language model added. The regular app build still does not compile the
RinisoSpeech candidate; the separate LifeCue pilot remains pending.
