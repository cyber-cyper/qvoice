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

# 32B3A1 — read-only native compatibility inventory

Production app stays unchanged. Main Gradle file uses local sherpa-onnx 1.13.8 AAR with pinned SHA-256 and retains ARM64, ARMv7, x86_64; excludes unused C/C++ API libraries. Research APK uses Maven ONNX Runtime Android 1.23.2 and ARM64 only. Same library name is a plausible collision; actual Android binaries not available in this container. No claim that runtime versions match, nor that one can replace the other.

Run `Run-Tamil-32B3A1.ps1` from the execution bundle; no phone, no network, no Gradle or build needed. Existing Python venv used. Finds original pinned sherpa AAR and exact ORT Gradle cache coordinate (explicit overrides supported). Optional existing local production and probe APKs are inspected if found; these are local files, not proof of installed APK identity. Upload only QVoice-Native-Inventory-32B3A1-*.json and error output if any. Do not upload AARs, APKs or model weights. SHA-256, native member paths, ELF class/machine, SONAME, DT_NEEDED, PT_LOAD alignment and selected dynamic exports including OrtGetApiBase and ONNX Java JNI symbols recorded. Archive reads are bounded; no native code loaded. ELF alignment is not full Android 16 KB page-size compatibility (ZIP alignment and runtime tests separate). ORT AAR hash is recorded, not independently authenticated; the sherpa AAR hash is enforced. A different binary with the same ABI/path blocks direct merge. Same hash or absence of filename collisions still requires JNI/API compatibility testing. Do not use pickFirst, replace libraries, remove ABIs or add dependencies to production pending review.

Next 32B3A2 choose candidate runtime based on actual binary evidence: single compatible runtime preferred if both engines can be verified; otherwise investigate independently packaged runtime or native rebuild. Different Android processes in one APK alone do not resolve duplicate packaging paths. Test all supported ABIs and run existing English and Tamil inference; verify 16 KB ELF and APK packaging alignment. No release or remote activation until listening/redistribution/compatibility and existing catalogue security gates pass. Keep versionName 1.0.1, versionCode 2, debug suffix slice32B1; last production device build 32A.

Owner verified 32B2C4C (console only): build 16s, installation success, 46 reused/0 staged, 3 graph hits, 184.019ms warm verify, model load 604.574ms. 22 tokenizer, 71 normalization, 18 sustained trials, 2 preview buffer checks, 2 cancellation checkpoints. Total audio 110.324s, compute 46.738416389s (2.36046x), wall 48.873879004s, RTF .401898-.452897, max trial PSS 205931 KiB, post-session PSS 198341 KiB. No reported clipping; all repeat hashes match. Device persisted and host collection hashes match earlier verified recordings; new WAV archive was not attached, no new independent inspection. Actual audible MediaPlayer playback/manual export and pronunciation still pending.

Local verification: 10 new Python tests (53 total passed), smoke test real Linux libc/libm ELF parsing and GCC-built synthetic shared library with three selected exports; these are not Android binaries. Static checker 129 production Kotlin files, 0 warnings, 2 known omitted binaries. Windows PowerShell launcher and real Android AAR/APK inventory unverified here. No production or research Kotlin changes, no additional permissions/dependencies.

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

## Slice 32B1A — research-only review export

See docs/TAMIL-REVIEW-32B1A.md. Owner acquisition verified; exact source review pending. No Android source changes.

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

# Changelog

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

Version numbers: one versionCode per Play upload, on the owner's go-ahead,
with the versionName's last number (D-037). versionCode 1 (1.0.0) was the
first upload, to closed testing on 6 October 2026, built from slice 20.
Debug builds show the slice after the version ("1.0.1-slice24").


## Slice 27 — current checkpoint (supersedes earlier status)

Owner log: Slice 26C binary assets verified, `test assembleDebug --continue` BUILD SUCCESSFUL in 17s (44 tasks, 16 executed, 28 up-to-date). `installDebug` failed in 4m14s with `ShellCommandUnresponsiveException`; no precise device cause established. Last confirmed installed checkpoint remains 26B. No app compilation or test failure was reported. Exact test count was not printed. No sister-app pilot or manual playback confirmed.

A-03 implemented: forward validated `com.riniso.qvoice.extra.LANGUAGE` from INSTALL_TTS_DATA to MainActivity; also validate direct VOICES screen intents. Strict Locale.Builder parsing, ASCII and 64-character bound, reject absent/invalid/undefined/private-only values; reduce to primary language using TtsLocales. Wrong-type/unreadable extras are handled defensively. MainActivity consumes a screen+language request on cold/warm launch, retains current filter across saved-state recreation, and resets on ordinary library navigation. VoicesScreen displays a language banner, a Show all voices button and a no-match state; filters both installed and available sections using the displayed manifest's languages. Region variants and multilingual packs are included; no default changes, automatic download, synthesis, network request, permissions, dependencies, or public integration API changes. The language filter is not persisted as a preference. New languages are not added by this feature. Existing pack actions remain user-driven. Debug suffix slice27; app 1.0.1/versionCode 2 retained; RinisoSpeech 1.1.2 candidate unchanged. No Git or Play changes.

Verification: 16/16 focused JVM tests (10 new filter tests and 6 existing TtsLocales tests) passed with actual locale and filter helpers and the repository JUnit stand-in. Static checker: 101 Kotlin files, 0 warnings, 2 expected omitted bundled assets. Full Android Gradle/Compose compilation, intent/lifecycle navigation, screen rendering and device installation pending. Expected app tests 335 (previous estimate 325 + 10; actual Gradle report authoritative). The initial focused compile invocation omitted ScriptDetector and SampleTexts; corrected harness includes them and succeeds. Android Locale/ICU behavior may differ from the host JDK. The filter intentionally does not distinguish script or regional accents, does not validate model quality or installed speaker availability, and matches the displayed manifest (languages only in a not-yet-installed update are not surfaced). Only the filter is saveable, not an unconsumed launch event; scroll is reset when entering or changing filter. Real navigation, TalkBack, large text and rotation require device checks. No pilot distribution or release upload.

Next: Slice 28A (A-04), preserve original UTF-16 source ranges through text chunking/normalisation, with tests for whitespace, punctuation, surrogate pairs, combining marks and read-ahead. Slice 28B adds actual output-frame callbacks after range provenance is tested; do not fabricate word timings. Keep candidate 1.1.2 isolated pending real sister-app pilot. Preserve versionCode 2 until upload confirmed, offline-first GPL/privacy, no ads/analytics. Provide complete cumulative project + handover every checkpoint.

## Slice 26C — current checkpoint (supersedes previous pending statuses)

Owner log for Slice 26B: all binary assets in place; `test assembleDebug --continue` BUILD SUCCESSFUL in 22s (44 tasks: 16 executed, 28 up-to-date); `adb devices -l` shows device online; `installDebug` BUILD SUCCESSFUL in 11s (39 tasks: 1 executed, 38 up-to-date), installed on SM-M315F Android 12. Cumulative installation resolves the prior 26A broken-pipe issue. No exact full test count printed. Manual playback and actual sister-app tests not confirmed.

Slice 26C (A-13/A-17): one FIFO of logical requests, including file renders, with ownership assigned before routing/initialisation. Only one request dispatched at a time; fallback to system engine retains queue position, with unique utterance IDs, removable start timer and stale callback rejection. Duplicate starts and terminal callbacks ignored; unexpected platform stop resolves current request as error; explicit helper stop/flush/shutdown cancels silently as before. Reentrant callbacks may cancel/flush or enqueue safely; client callback exceptions do not strand queue. Configuration/dispatch exceptions and rejected status codes are handled; engine stop exception/rejection invalidates engine; timeout fallback is not attempted when stopping that attempt fails. Warm-up may initialise but does not change engine language while a request owns the queue. File renders stage in destination directory and atomically replace destination on success only (API 26+ and filesystem support); failure/cancellation cleans staging best effort and does not deliberately delete existing destination. Public signatures, VoiceRef format, engine package, licence and app versionName 1.0.1/versionCode 2 unchanged; debug suffix 26C. Candidate RinisoSpeech 1.1.2; no changes to deployed sister apps. No Git or Play changes.

Verification: 29/29 standalone JVM tests passed (15 previous lifecycle scenarios, adapted where FIFO changes dispatch timing; 14 new ordering/fallback/file cases). Actual canonical code and fake Android TTS API/clock; filesystem tests use real local temp files but fake render content, not real WAV/Android. Static checker: 99 app Kotlin files, 0 warnings, 2 known omitted bundled assets. QVoice app Gradle does not compile integration helper; expected app tests remain 325 (estimate, actual report authoritative). Full 26C Windows app build and installation pending; compile candidate in LifeCue and test real engine ordering, fallback, stop, alarm latency and WAV in a file-rendering sister app before distribution. Serial dispatch can introduce inter-utterance gaps or head-of-line blocking (including file renders); no post-start completion watchdog yet, so a nonresponding engine can stall queue until explicit stop/flush. QVoice fallback after partial speech can repeat text. No guarantee of physical audio stop when Android/provider fails; stop failure closes engine best effort. Queue is in memory and main-thread only; timers depend on Handler scheduling. File outputs require API 26+ and atomic move support; older devices or unsupported moves fail safely; does not validate WAV contents beyond nonempty file; abrupt process death or late native writers can leave temporary files. Caller must supply writable existing parent directory. Actual Android/Binder and filesystem semantics and compatibility remain unverified. No cross-process arbitration.

Next: Slice 27 (A-03) language-directed voice library. Inspect exported EngineActivities/MainActivity/VoicesScreen/VM navigation, accept only valid bounded BCP-47 locale input; show a clearable language filter, handle cold/warm start and absent/invalid extra; preserve install-data intent and privacy. In parallel with roadmap, pilot candidate 1.1.2 in LifeCue on a separate checkpoint before copying to all sister apps. Preserve app versionCode 2 until upload confirmed; retain no ads/analytics, existing GPL and offline-first contracts. Deliver cumulative source and handover every slice. Do not upload or push.

## Slice 26B — shared speech initialisation

Owner log for 26A: binaries verified; `test assembleDebug --continue` BUILD SUCCESSFUL in 40s (44 tasks, 16 executed, 28 up-to-date). `installDebug` failed in 2m 5s with `cmd: Failure calling service package: Broken pipe (32)` on SM-M315F Android 12. No source compile/test failure in the log. Installation not verified; last confirmed phone installation was 25G. Exact app test count not printed.

26B (A-12/A-16) implements a per-engine init epoch, owned removable deadlines, ignoring stale/duplicate callbacks, bounded default-system init (15 s), QVoice soft deadline (existing configurable default 4 s), and hard deadline (max of 30 s and soft deadline). During the soft-expired interval all new waiters fall back immediately; a valid late init before the hard deadline can still become ready. Failed starts close the instance and retry on demand after 60 s (no background timer). Constructor or listener setup failures resolve waiters; shutdown invalidates epochs and releases queued closures, and stop/shutdown reset starting counts. Old dispatch waiters cannot decrement a new generation's count. Reentrant stop during init fallback prevents the obsolete request being dispatched; a failing waiter is logged without blocking remaining waiters. The progress listener and audio attributes are installed after successful engine init. Explicit Java ArrayDeque import removes local Kotlin/JDK deque-resolution ambiguity. Public API, voice IDs, engine package, permissions, app versionName 1.0.1 and versionCode 2 unchanged; debug suffix 26B. RinisoSpeech version 1.1.1 is a candidate, canonical file in integration/code only; do not copy to sister apps until 26C and real client verification. No Git or Play changes.

Verification: 15/15 new lifecycle tests passed with actual shared Kotlin source, fake Android APIs and simulated clock; no Android SDK or real Binder verification. QVoice static checker: 99 app Kotlin files, 0 warnings, 2 known omitted bundled assets. No new app Gradle tests (expected count remains 325; actual report authoritative). The normal QVoice app Gradle build does NOT compile the integration helper. Deadlines are Handler-based and cannot guarantee a wall-clock bound during sleep/main-thread stalls or blocking Binder calls. Init waiting callbacks remain main-thread only; stopped speech waiters are dropped by generation when the engine resolves. Cross-engine speech ordering, dispatch exceptions, audio/file fallback, and post-start progress failures remain 26C. Device installation, 26A callbacks and actual sister-app integration remain unverified.

Run the standalone harness and test an actual Android client before distributing the candidate. Next: Slice 26C, shared ordering and fallback.

## Slice 26A — TTS callback reliability (1.0.1-slice26A) — 2026-12-06

Owner confirmed cumulative Slice 25F–25G: Gradle test assembleDebug --continue BUILD SUCCESSFUL in 15s (44 tasks: 22 executed, 22 up-to-date); installDebug BUILD SUCCESSFUL in 13s (39 tasks: 1 executed, 38 up-to-date), installed on SM-M315F Android 12. Exact full test count not printed. This supersedes earlier pending notes. 26A implemented; 26/26 focused JVM tests passed (15 new callback tests, 11 existing ReadAhead tests). Full Windows Gradle and device acceptance for 26A pending; expected 325 app tests (prior estimate 310 + 15).

A-02: SynthesisCompletion owns the single terminal path on the synthesis thread, including exceptions during request parsing, voice lookup, preparation, model generation and output. Preserve ERROR_NOT_INSTALLED_YET on voice refusal; other synthesis exceptions use ERROR_SYNTHESIS; rejected start/audio or unusable PCM buffer uses ERROR_OUTPUT. Preserve the first failure. If callback is unfinished, attempt error before done, including failures before start; never send a second error or done after a done attempt. Explicit onStop and STOPPED status suppress error reporting; Android owns stop notification. Already-finished callbacks are not finalized again. Error/query/done exceptions are logged and do not trigger a repeated terminal call. Stop checks after voice wait/selection/preparation and before individual PCM writes reduce unnecessary work. A model already loading or generating a native sentence is still not instantly interruptible; framework stop-versus-terminal races remain Android-controlled, and old framework ERROR on stop may race the onStop flag. Blank input retains existing voice-resolution rules and starts/done without audio for a valid voice. Nonblank input producing no audio retains existing behavior (no new policy for punctuation-only input). Metrics are best effort, still collected before final callback. No changes to voice selection, shared speech helper, native model locking, range timing, data format, permissions, dependencies, or sister-app API. No Git/Play changes. Tests compile the real completion helper, PCM and ReadAhead with a minimal Android API stand-in and bundled JUnit stand-in; they do not compile the modified Android service or verify actual framework client callbacks. Full Android build, playback/file synthesis, stop/queue-flush, accessibility and sister-app device tests remain pending. Android reference: https://developer.android.com/reference/android/speech/tts/SynthesisCallback and https://developer.android.com/reference/android/speech/tts/TextToSpeechService. Next 26B: shared RinisoSpeech init ownership/epochs, preserving public contracts; coordinate before promoting shared code to sister apps.

## Slice 25G — Damaged voice and archive protection

25F and 25G are implemented; neither has owner Windows verification yet. Last verified cumulative source is 25E (owner Gradle test/assemble and installDebug passed). 25G focused Linux JVM run: 63/63 selected tests passed (47 prior, 5 existing integration fixtures, 11 new integrity cases); 2 new archive integration tests are included but not run here. Static checker: 97 Kotlin files, 0 warnings, 2 expected missing bundled binary assets. Full Gradle and phone checks pending; expected app test count 310 (297 + 13).

A-14/15: new VoiceIntegrity preflight checks required family-specific roles, nonempty readable regular files, nonempty dictionary directories, language-specific references and bundled eSpeak core files. New archives get a small length receipt before manifest publication; legacy installs without a receipt remain usable after structural validation. Store scan omits damaged packs; prepare rechecks the current manifest and files before use, and refreshes the snapshot on damage. Catalogue-listed damaged packs can be downloaded again; no automatic deletion. Shared eSpeak readiness now checks five core files, not just marker, and preparation repairs shared data from the bundled ZIP. Tar extraction rejects duplicate/conflicting output paths, unexpected nonregular types, invalid directory/special-file payloads, and absolute drive paths; skipped content has a separate 64 MiB cap and cancellation checks while draining. Existing link skipping and output cap retained. New install validation failure happens before replacement, preserving the prior voice. No new permissions, dependencies, manifest schema or sister-app API change; versionCode 2 unchanged. Optional length receipt is not cryptographic: same-length corruption, nonempty truncated legacy files, deleted receipts, dictionary contents, arbitrary ONNX validity and concurrent mutation after check are not guaranteed. Damaged older packs absent from the catalogue are hidden without dedicated repair/deletion UI. Shared data checks are structural, not full tree checks. Native model access concurrency and actual power-loss durability remain unverified. Archive changes not compiled/run here (Commons Compress unavailable); focused harness uses stand-ins for JSON, Android and archive installer. No Git/Play changes. Next 26A: terminal TTS callback audit and regression tests; review onSynthesizeText/error/stop/blank and ensure exactly correct callback completion paths, preserving existing Android/sister contracts.

## Slice 25F — recoverable voice replacement (1.0.1-slice25F) — 2026-12-06

- 25D and 25E cumulative Windows Gradle test/assemble and installDebug passed in owner log (33s/11s, Galaxy M31 Android 12; exact test count not printed). This supersedes earlier pending notes. 25F implemented; 47/47 selected JVM tests passed, including 15 new regression tests. Full cumulative Windows build/tests/install and manual device checks for 25F pending.
- A-09: reserved hidden sibling .qvoice-rollback-<id> keeps the prior directory outside disposable staging. If the old rename fails, abort without deleting; if publication fails, restore immediately or retain backup for the next recovery. Startup clearStaging resolves backups before wiping ordinary staging; shared eSpeak preparation and later swaps also resolve prior backups. If both current and backup exist, current was published and backup retirement is by rename into disposable staging before recursive removal. Failed retirement after successful publication leaves the intact backup and does not fail install. Explicit deletion and obsolete built-in cleanup resolve backups first so old voices cannot resurrect; removal no longer falls back to in-place deletion on failed rename. Existing failure state reused with a more general install/removal message; dismiss it before retrying deletion. No manifest/preferences schema change, no new permissions or dependencies. Two-directory swap is not single atomic transaction; missing-target interval exists, and active native model access is not newly locked. Tests simulate intermediate process-interruption states and rename failures; no filesystem fsync or actual power-cut validation, so no guarantee against power-loss durability, corrupt storage, damaged files or external mutations. If recovery itself repeatedly fails, a voice may remain hidden until recovery succeeds; backups consume space until retired. Legacy trash folders cannot be distinguished from deliberate deletions and are not recovered. Next 25G checks damaged installed files/extraction. No Git or Play changes.

## Slice 25E — installation worker lifecycle (1.0.1-slice25E) — 2026-12-06

- 25C is the last owner-verified Windows build/tests/install. Owner authorized continuation without providing 25D build output; 25D remains unverified on Windows. 25E implemented on top of 25D; 32/32 selected JVM checks passed (six new selected tests). Seven new app unit tests total; the real ArchiveInstaller cancellation test is not run locally. Full cumulative Windows build/test/install and Android lifecycle/manual checks pending.
- A-11: irreversible job-start tokens replace the global stopped flag; one serial executor per service instance; scheduler dequeue/completion/retry gated by current token; stop and destruction invalidate it. Busy matching download is RETRY_LATER, not acknowledged as obsolete. Stopped workers preserve the tracked archive/reservation, including during provider lookup or installer failure. Extraction checks cancellation per buffer, and ArchiveInstaller checks after verification, shared preparation/lock acquisition, extraction and before final swap. Once the swap begins it is a commit boundary: finish local publication, never acknowledge stopped parameters. Stop callbacks rely on the single fixed job ID and Android main-thread lifecycle ordering. Scheduler IPC is held under the short session monitor, so slow Binder calls could delay lifecycle callbacks; cooperative cancellation cannot interrupt blocking I/O. Distinct service instances may overlap during teardown, but VoiceLibrary defers same-ID work while owned. Real JobScheduler semantics, actual archive cancellation test, Android compilation, quota/stop/restart and phone checks remain unverified. Crash-safe rollback of swapIntoPlace is still Slice 25F; do not claim this slice protects against power loss or failed rename. Accepted scheduler work disappearing remains a separate concern. No new permissions, schema, sister contracts, release version or Git/Play changes.

## Slice 25D — installation scheduling recovery (1.0.1-slice25D) — 2026-12-06

- 25C owner Windows Gradle test/assemble passed in 33s (44 tasks), and APK installation passed in 11s on SM-M315F / Android 12. Manual privacy, restore, download interruption and concurrency checks remain pending. 25D implemented; 26/26 selected JVM tests passed, including six new scheduling recovery cases. Full 25D Windows build and device verification pending. Next 25E after verification.
- A-10: schedule callback returns Boolean; missing JobScheduler, rejected enqueue or Exception returns false. Reserve only after acceptance under the existing ownership lock. Keep completed archive and ID on failure; explicit cancellable WaitingToInstall state. Per-attempt monotonic retry delays 5, 10, 20, 40, then 60 seconds capped; later successful refresh retries, not every poll. Cancel/removal clears retry bookkeeping; replacement starts immediately. No new background timer; a rejection while app is closed needs a later startup, library poll or relevant completion broadcast. Backoff/reservation in memory, reset on process restart. Accepted work disappearing or overlapping stop/start worker remains 25E/later; actual scheduler acceptance, UI and device behaviour not verified. No permissions, persistent-format, external integration, release version or Git/Play changes.

## Slice 25C — download ownership (1.0.1-slice25C) — 2026-12-06

- Owner verified 25B Windows tests, assembly and installation.
- Apply successful refresh results only to their tracked attempt and in observation order; do not replace unrelated progress. Serialize publication, start and cancellation. Duplicate download requests do not restart an active attempt.
- Scope cancellation and queued installation work to DownloadManager ID; use unique archive names and recheck ownership before installation; ignore old ID-less work (startup/poll reconciles). Block changes to an active install. Nine regression tests including a real two-thread query/cancel race; scheduling rejection, worker lifecycle and rollback are separate future slices.
- VersionCode 2, versionName 1.0.1; debug suffix only. No external contract or permission change.

## Slice 25B — download lookup reliability (1.0.1-slice25B) — 2026-12-06

- Owner confirmed 25A1 Windows `test assembleDebug --continue` and `installDebug` both succeeded; manual reader checks remain pending.
- Distinguish unsuccessful DownloadManager queries (exception, missing service, null cursor) from successful empty responses. Retain tracked IDs, previous progress and scheduling state on lookup failure.
- Cold-start tracked downloads remain cancellable while status is unknown; next successful poll reconciles them. Installer status/file lookup exceptions return RETRY_LATER and leave the archive intact; active job requests rescheduling without completing its work item.
- Six additional regression tests; no permission, persisted-format, integration or release-version change. Concurrent ownership and scheduler rejection remain next checkpoints.

## Slice 25A1 — reader memory atomic replacement (1.0.1-slice25A1) — 2026-12-06

- Owner's Windows build of 25A installed successfully; 250/252 app unit tests passed. Two inherited ReaderMemory tests failed when updating existing place files.
- Use same-directory Files.move with ATOMIC_MOVE (minSdk 26). No non-atomic fallback or deletion of the old target; failed replacement aborts the corresponding place publication.
- Added successful replacement and failed destination-move regression tests; no change to persisted format, reader privacy or integration contract. VersionCode remains 2.

## Slice 25A — reader intent privacy (1.0.1-slice25A) — 2026-12-06

- Public clipboard shortcut now opens an explicit confirmation, never reads on launch or focus. Legacy CONTINUE_READING only opens; Home continues via its own button callback.
- Confirmation requires current notice, window focus and unlocked keyguard; recreation, new intent, dismissal and backgrounding clear the offer. Sensitive clips still require a second explicit tap.
- ReaderLaunchPolicy: five focused tests. SHARE/PROCESS_TEXT and notification routing retained. No engine or integration API changes; no permissions added.
- Debug suffix only; versionCode 2 retained. Android build and device acceptance pending.

## RinisoSpeech 1.1.0 and the language roadmap — 2026-11-26 (no app change)

- From LifeCue's review: voices tied to their engine (`VoiceRef`, stored as
  `qvoice:`/`system:` in the existing field), voice lists across languages
  and engines, ranges passed on, fallback reasons, detection of Android
  silently binding another engine (and a retry after a minute), the API 33
  package lookup, UTM-tagged Play links, `ScriptLanguage.guess` and
  `canSpeak` for cues in any language, and the library-by-language extra.
  13 unit tests.
- `integration/07-ROADMAP.md`: QVoice phases Q1–Q6 (helpers for the apps,
  an online catalogue, fast Piper voices for Hindi, Malayalam, Telugu and
  Nepali, then about 35 more languages, listing translations, a Tamil voice
  of our own) and the apps' phases A1–A6.

## Integration handover for the Riniso apps — 2026-11-25 (no app change)

- `integration/`: everything LifeCue, QTune: Quote Ringtones and QTune:
  Tamil Wisdom need to use QVoice's voices: QVoice's engine contract, the
  integration guide, a brief per app, the prompt for each app's chat, the
  handover template they fill in, a test and release checklist, and
  **RinisoSpeech** (`com.riniso.speech`, Apache-2.0), the shared helper:
  QVoice for every language it has a voice for, the phone's engine for the
  rest (Tamil), automatic fallback, voice by gender or name, fast start and
  a start timeout for alarms, rendering to files, no overlapping speech
  across the two engines. Compiles against API 35 with warnings as errors;
  8 unit tests.

## 1.0.1 — slice 24: sentence by sentence — 2026-10-06 (versionCode 2)

- **The reader follows the voice sentence by sentence:** the sentence being
  read is marked inside its highlighted paragraph, and the list keeps it in
  view (one line of context above it), also in paragraphs taller than the
  screen at a large text size.
- **Previous and next go by sentence** (on screen, in the notification, on
  the lock screen and on headset buttons): going back to the sentence just
  missed is one tap. Tapping a paragraph still starts it from the top; the
  notification still counts paragraphs ("Paragraph 3 of 12").
- **A new speed or voice restarts the sentence, not the whole paragraph.**
- **Continue listening picks up at the sentence**, not at the paragraph's
  start. The memory is now two small parts, the text (written once) and the
  place (a few bytes per sentence), instead of rewriting the whole text at
  every step; texts remembered by earlier test builds are still read.
- The sleep timer still ends at a paragraph's end, and TalkBack still gets
  a turn between sentences (better than before: between every sentence
  rather than every 300 characters).
- No new pauses: the engine is told when a sentence is queued while another
  plays, so its fast-start cut (which splits a long opening sentence at a
  comma to make the first sound come sooner) is used only when someone is
  actually waiting.
- Tests: 247 (was 235), 11 new guards proven by mutation.

## 1.0.1 — slice 23: text size in the reader — 2026-10-06 (versionCode 2)

- **Text size** in the reader's ⋮ menu: Normal, Large, Larger, Largest
  (100% to 175%), on top of the phone's own font size, remembered (and in
  the device backup, like the reading speed). The line spacing grows with
  it.
- **Read something else** moved into the same menu: it forgets the text, so
  it shouldn't sit one stray tap away in the top bar. ("Back to the
  previous text" still undoes it.)
- Tests: 235 (was 233), 1 new guard proven by mutation.

## 1.0.1 — slice 22: "Preparing the voice…" — 2026-10-06 (versionCode 2)

- **versionCode 2, versionName 1.0.1**: the next Play upload (the first,
  1.0.0, is in closed testing). The GitHub workflows run on Ubuntu 24.04
  rather than "latest", which moves to Ubuntu 26 on 19 October 2026: the
  build changes only when we change it.

- **When the voice takes a moment**, it now shows. In the reader, a ring
  turns around the play button and "Preparing the voice…" replaces the
  position until the first sound: after Play, a jump, a speed or voice
  change, and between paragraphs on a slow phone. In Try it, the same line
  appears under Speak. Waits shorter than 0.4 s (the usual gap between
  paragraphs computed ahead) show nothing, so nothing flickers. TalkBack
  hears it on the play button. (Android's core app quality guidelines ask
  for audio within a second of Play, or a visible sign that it's coming;
  a large voice on a mid-range phone can take several seconds.)
- Tests: 233 (was 231), 4 new guards proven by mutation.

## 1.0.1 — slice 21: Help, and a battery warning — 2026-10-06 (versionCode 2)

- **Help**, from Home's top bar (?), from the setup card ("Need help?")
  and from About: answers to what people ask most, one open at a time,
  each with the button that does what it says. Making QVoice the phone's
  voice (with the menu path on Pixel and Samsung phones), having any text
  read aloud, an app that still uses another voice, reading that stops
  with the screen off, the best voice for TalkBack, a language QVoice
  doesn't read, privacy, the clipboard notice, freeing storage; Send
  feedback at the end. Works offline; TalkBack can jump from question to
  question.
- **A battery warning on Home**, only when Android restricts QVoice in the
  background ("Restricted" battery setting, or the restricted standby
  bucket Android puts apps in), the usual reason reading stops with the
  screen off and apps that use QVoice go quiet; it opens QVoice's app
  settings and disappears once lifted.
- Tests: 231 (was 229), 2 new guards proven by mutation.

## 1.0.0 — slice 20: test builds next to the Play version — 2026-10-06 (versionCode 1)

- **Test builds are now a separate app, "QVoice debug"**
  (com.riniso.qvoice.debug), so they install next to the version from
  Google Play instead of clashing with it (different signing keys can't
  update each other, and swapping meant uninstalling, which deletes the
  downloaded voices each time). In Android's text-to-speech settings it is
  "QVoice Text-to-Speech (debug)". Release builds are unchanged:
  com.riniso.qvoice, "QVoice".
- One-time step on the test phone: uninstall the old test build (it was
  com.riniso.qvoice too, and would block the version from Play).
- Debug builds have their own copy of the launcher shortcuts (static
  shortcuts must name the package); the project checker fails if the two
  copies drift apart. "Rate QVoice" always opens QVoice's Play page, also
  from a test build.
- Fixed: three deprecation warnings in the unit tests' compile
  (`Locale("en", "IN")`, deprecated since Java 19); the project checker now
  catches those constructors, which the authoring sandbox's compile can't
  see.
- The release guide tests the Play-signed build on your own phone through
  Play's internal testing (available in minutes) before the closed test.
- **The source is public** at https://github.com/cyber-cyper/qvoice, and
  every push is built there with the real Android tools. The first run was
  green throughout: unit tests, the debug APK, the R8-shrunk release build
  and lint, which is now a gate (errors fail the build).
- **The GPL components' sources** (eSpeak NG, piper-phonemize, sherpa-onnx
  1.13.8) get mirrored into the repository's release `gpl-sources-1.13.8`
  by a workflow that checks them against the hashes sherpa-onnx pins, as
  GPL-3.0 asks for as long as the app is distributed (NOTICE.md). One
  click from the owner starts it (Actions → GPL sources → Run workflow).

## 1.0.0 — slice 19: read copied text — 2026-10-05 (versionCode 1)

- **"Read copied text"**: copy text anywhere, long-press the QVoice icon and
  tap **Read copied text** (or drag it to the home screen, where it is
  called "Clipboard"). The reader opens and reads it at once. Android shows
  its usual "QVoice pasted from your clipboard" notice; the clipboard is
  read only then, and when you tap Paste.
- **Copied passwords stay private:** a clip the copying app marked as
  sensitive (password managers and one-time codes do) isn't read out; the
  reader says why and offers **Read it anyway**.
- Nothing on the clipboard: the reader says so instead of opening empty.
- The Paste button no longer opens a copied file's content on the main
  thread (it only takes text, or the text of copied web content).
- Tests: 229 (was 226), the "never read a sensitive clip" rule proven by
  mutation.

## 1.0.0 — slice 18: continue listening — 2026-10-05 (versionCode 1)

- **The reader remembers the last text and your place in it**, so after
  QVoice was closed, swiped away, killed in the background or the phone
  restarted, it is still there, at the paragraph where you stopped. Home's
  Read aloud card says **Continue listening** and starts reading from there
  with one tap (**Start listening** for a text not begun, **Listen again**
  for a finished one).
- Kept only on this phone, in QVoice's private storage, never in a backup;
  only the latest text. A new text replaces it; **Read something else**
  deletes it, and the paste field then offers **Back to the previous text**
  until something new is read, in case of a mistaken tap.
- **The reader opens at its place**, not at the top of the text (it used to
  start at the top unless it was reading).
- **A share QVoice can't read no longer wipes the reader:** a web address
  alone or a file that isn't text now shows its explanation above the text
  being read (with Dismiss), and the reading goes on.
- The privacy policy and About's privacy note say what is remembered and
  how to delete it.
- Tests: 226 (was 210), 8 new guards proven by mutation.

## 1.0.0 — slice 17: contact, privacy policy, feedback — 2026-10-05 (versionCode 1)

- **About** gained **Send feedback** (a new email to support@zinijo.com in
  your mail app, with the app and Android versions, the phone model and the
  preferred engine filled in below your message, never any text QVoice has
  read; you see all of it before sending), **Rate QVoice** (QVoice's page
  in the Play Store app) and **Read the privacy policy** (Play asks for the
  policy inside the app as well as on the listing).
- **The privacy policy page** is final: `store/privacy.html` (was
  `store/privacy-policy.html`), for https://zinijo.com/qvoice/privacy.html,
  next to QTune's. Published by Riniso, effective 5 October 2026, with what
  Play asks a policy to contain: developer and contact, data handled,
  retention and deletion, security, children, changes.
- **The source address is set:** https://github.com/cyber-cyper/qvoice
  (`qvoice.sourceUrl`), so release builds are no longer refused and About
  shows it. The GitHub build's release check uses it instead of a
  placeholder.
- The listing, the release guide and the README use the real addresses;
  the release guide gained the privacy page upload, the app signing choice
  and the advertising ID answer. `docs/PRIVACY.md` now holds the facts
  behind the policy and the Data safety answers rather than a second copy
  of the policy.
- Tests: 210 (was 205); the feedback details' engine naming proven by
  mutation.

## 1.0.0 — slice 16: the reader takes text files — 2026-10-05 (versionCode 1)

- **Share a text file to QVoice** (a .txt from Files, a mail attachment, a
  notes app's export) and the reader reads it. Until now only shared text
  was read, and a shared file opened an empty reader. The file's own text
  is read, not the line some apps send along with it (often just the file
  name); UTF-8 and the UTF-16 Windows Notepad saves as "Unicode" are both
  understood, and a file longer than the reader takes is cut with the usual
  note.
- A file that isn't text (a PDF or a picture sent as text) or can't be
  opened brings up the paste field with a short explanation instead of
  reading noise.
- **Home's Read aloud card shows what the reader holds:** its opening words,
  where it is ("Reading · paragraph 3 of 12", "Paused …", "Finished") and
  **Back to the reader**. With nothing loaded it stays as it was.
- The privacy policy now names shared text files too; like all shared text
  they are only held in memory, never stored.
- Tests: 205 (was 199), 4 new guards proven by mutation.

## 1.0.0 — slice 15: shortcuts, big screens, the release guide — 2026-10-05 (versionCode 1)

- **Launcher shortcuts:** long-press the QVoice icon for **Read aloud**
  (the reader, with what it is reading or the paste field) and **Voices**
  (the voice library). Their icons are the app's indigo on its light tint.
- **Tablets, foldables and landscape:** content now stops at a readable
  width (640 dp, about 70 characters a line) and stays centred, instead of
  stretching cards and the reader's lines across the whole screen. Phones in
  portrait look exactly as before.
- **Fixed in landscape:** with three-button navigation on the side, the
  edge of the content could sit under the navigation bar (the side margins
  ignored it); every screen now keeps clear of side system bars.
- **`store/RELEASE.md`:** the first Play upload step by step: publishing the
  source (or letting me do it), the upload key and signed bundle in Android
  Studio, Play Console in order, the 12-tester closed test, production.
- **`docs/TESTING.md`** opens with the exact PowerShell commands for
  testing any new zip; the README uses the same.
- Tests: 199 (was 196), 2 new guards proven by mutation. The Compose stubs
  gained `BoxWithConstraints`, `calculateStartPadding`/`EndPadding` and
  `LocalLayoutDirection`, checked against the published API files.

## 1.0.0 — slice 14: headings for TalkBack, a release check on GitHub — 2026-09-30 (versionCode 1)

- **Headings for screen readers.** Every section title (Home's cards,
  "Language", "Voices", the voice library's sections and packs, About's
  sections) is now marked as a heading, so TalkBack users can jump from
  section to section (TalkBack's reading controls → Headings) instead of
  swiping through every item. Nothing changes on screen.
- **The GitHub build also makes a release build**, unsigned and never
  distributed: R8 shrinking, resource shrinking and lint's release checks
  run on every push, so a missing keep rule or a release-only lint error
  shows up there rather than when you generate the signed bundle for Play.
- Tests: 196 (unchanged). The Compose stubs gained `heading()`, checked
  against the published API file like the others.

## 1.0.0 — slice 13: the voice, right in the reader — 2026-09-30 (versionCode 1)

- **Voice button in the reader** (the speaking head at the top): it lists
  every installed voice for the language being read (all its accents: an
  English paragraph on an Indian phone can use any English voice), laid out
  as on Home, with each voice's speed on this phone and the one reading now
  selected. Pick another and the paragraph starts over in it, so you hear
  the difference at once.
- The choice is that language's default voice, the same setting as Home's
  "Make default", and the dialog says so: one voice per language for every
  app, rather than a second, reader-only setting to keep track of.
- When no installed voice reads the paragraph (a script no voice knows), the
  button explains that and offers the voice library.
- Fixed on the way: after a default voice changed, the reader kept using
  the previous one until the language changed. Android's TextToSpeech asks
  the engine for a language's default voice once, when the language is set,
  and then names that voice in every request; the reader now sets the
  language again after a change.
- Home's voice list and the reader share their pieces (initial, gender,
  speed label), and "Make default" lives in one place (QVoiceSettings).
- Tests: 196 (was 193), 4 new guards proven by mutation.

## 1.0.0 — slice 12: sleep timer — 2026-09-30 (versionCode 1)

- **Sleep timer in the reader:** the moon at the top offers 15, 30, 45 or 60
  minutes. When the time is up, the reader finishes the paragraph it is
  reading and pauses there (never mid-sentence), so Play later goes on with
  the next one. While it runs, the moon shows the time reading stops
  ("23:45", or "11:45 PM" as your phone shows times) and so does the
  notification ("Paragraph 3 of 12 · stops at 23:45"); the menu turns it off.
  After it stops, the paused session clears itself 10 minutes later, as any
  pause does: nothing is left on the lock screen by morning.
- The time runs whether reading or paused, like an alarm; a timer that ran
  out while paused doesn't stop the next Play.
- In the timer's last two minutes paragraphs are no longer queued ahead
  (otherwise the next one would start before the reader could stop), so
  there may be a short pause between paragraphs then.
- Tests: 193 (was 190), 6 new guards proven by mutation.

## 1.0.0 — slice 11: repository and build kit — 2026-09-30 (versionCode 1)

No change to the app itself; this prepares the public repository.

- **One script for every binary file:** `tools/get-binaries.ps1` puts the
  sherpa-onnx AAR, the built-in voice and the eSpeak NG data in place and
  checks each one's SHA-256, downloading only what is missing or wrong. It
  replaces `tools/get-bundled-voice.ps1` (which only handled the voice; the
  old copy in your folder can be deleted). The eSpeak NG data had no script
  at all until now: it is the `espeak-ng-data` folder of the voice's own
  sherpa-onnx archive, zipped, and the script checks the zip's content
  rather than its bytes, because zip tools compress differently (verified:
  the zip sent with slice 1 is that folder exactly).
- **Ready for git:** `.gitignore` keeps the ~110 MB of binary files, Python
  caches, `local.properties` and keystores out; `.gitattributes` keeps shell
  scripts in LF.
- **A GitHub build** (`.github/workflows/build.yml`): every push and pull
  request is built with the real Android tools (unit tests, the Compose
  compiler, a debug APK to download, lint reported but not yet enforced),
  with the binary files fetched by the same script and cached.
- README: "Binary files" rewritten around the script, and "Publishing the
  source": the steps to create the repository and push.
- Checked in the sandbox: the script on project copies with PowerShell 7.4
  (everything missing, everything present, a truncated eSpeak NG zip, the
  old voice zip, a damaged old zip and a wrong download checksum refused
  with nothing changed, extra files removed); the zip it makes read by
  `java.util.zip` like the app does, same 355 files; the workflow with
  actionlint and every action input against the action's own definition.

## 1.0.0 — slice 10: listening with the screen off — 2026-09-30 (versionCode 1)

- **Reading goes on with the screen off or in another app.** Lock the phone,
  go back to the app the text came from, or switch to anything else: the
  reader keeps reading. The screen no longer stays on while it reads; your
  usual screen timeout applies.
- **A media notification and lock screen controls:** previous paragraph,
  play/pause, next paragraph and Stop, in the notification, in Quick
  Settings' player and on the lock screen. It shows "Read aloud" and where
  the reader is ("Paragraph 3 of 12", or why it paused), never any of the
  text: a lock screen is public, and the text may be a private message.
  Tapping it opens the reader.
- **Headset and Bluetooth buttons** play, pause and skip (a double press on a
  one-button headset skips to the next paragraph on most phones), like in
  any audio app.
- **Closing the reader while it reads** leaves the reading going (the
  notification stops it); closing it while paused ends the listening
  session. A pause keeps the controls for 10 minutes, so Play on the lock
  screen or the headset picks up where you left off; after that the session
  ends by itself (the text stays in the reader). Swiping QVoice away in
  Recents does the same: reading goes on, a pause ends.
- **One reader.** The reader now opens in its own task, so the notification
  and Home always bring back the same reader, and leaving it for the app the
  text came from no longer leaves it stacked on top of that app (it has its
  own card in Recents instead).
- The phone stays awake while the reader reads, so slow voices and high
  speeds (where the voice computes more slowly than the audio plays) don't
  stall with the screen off; released at every pause.
- New permissions, all without a prompt: foreground service (media
  playback) and wake lock. Play Console needs a foreground-service
  declaration at release; the text for it is in store/LISTING.md.
- Tests: 190 (was 186), 6 new guards proven by mutation. The notification
  and media session are a mirror of the reader state (NowPlaying, unit
  tested); the service itself is compile-checked against the Android API.

## 1.0.0 — slice 9: read aloud — 2026-09-30 (versionCode 1)

- **"Read aloud" in every app.** Select text anywhere (a browser, a chat, an
  e-mail) and choose **Read aloud** in the selection menu, or share text to
  QVoice: a reader opens and reads it. Home has a card that opens the reader
  with a paste field, for text copied earlier.
- **The reader** shows the text in paragraphs, highlights the one being read
  and keeps it in view; tap any paragraph to read from there. At the bottom:
  play/pause, previous/next paragraph, the position ("3 of 12") and the
  speed (0.75× to 3×, remembered). Long paragraphs are divided at sentence
  ends; a whole book shared at once is cut at 100,000 characters (with a
  note). A shared web address alone (Chrome shares pages that way) gets a
  friendly hint instead of a read-out URL.
- **Each paragraph in its own language.** A Hindi paragraph in an English
  text is read by an installed Hindi voice; text no installed voice can read
  stops the reader with the reason, a link to Voices and a Skip button.
- **Behaves like an audio app:** pauses for phone calls and other apps'
  sound (and resumes after a call), pauses when headphones are unplugged, and
  follows the media volume.
- **TalkBack-friendly:** with a screen reader on, the reader speaks short
  pieces one at a time, because Android's TTS service makes every other
  app — TalkBack included — wait while one utterance plays.
- For now reading needs the reader on screen (the screen stays on while it
  reads); listening with the screen off, with a media notification and lock
  screen controls, is the next slice (done in slice 10).
- The privacy policy says what happens to shared text (read on the phone,
  never stored) and that the clipboard is read only on Paste.
- Tests: 186 (was 165), 6 new guards proven by mutation. TextChunker gained
  `group()` (whole sentences, no fast-start cut) for the reader.

## 1.0.0 — slice 8: fast speech and pitch — 2026-09-30 (versionCode 1)

- **Speech rates up to 6×, and clearer when fast.** Until now the rate went
  to the voice model alone, capped at 3×. Past about 1.5× neural voices blur
  syllables, and they stop getting faster: asked for 3×, the Piper voices
  gave 2× and the built-in voice 2.6×. Now the model speaks up to 1.5× and a
  pitch-preserving time-stretch (Sonic, an algorithm made for fast TTS
  listening) does the rest, so the rate you ask for is the rate you get.
  Measured with Whisper as the listener on ten standard test sentences, the
  built-in voice at 2.5× went from 29% of words misheard to 14%, and at 3×
  from 54% to 30% (docs/ARCHITECTURE.md, D-041). Screen-reader users who
  listen at 2-4× gain the most.
- **Pitch works.** Pitch requests (Android's and TalkBack's pitch settings,
  apps that change pitch) used to be ignored; they now move the voice's pitch
  without changing its speed.
- **Try it** has a pitch slider, the speed slider goes to 3×, and TalkBack
  reads both as "Speed 1.25x" rather than a percentage.
- The model still does the first 1.5× itself, so fast speech stays cheap to
  make: by its measured speed, the built-in voice should keep up at 2× on
  the Galaxy M31.
- The per-utterance log line adds "speed 3.00x (model 1.50x, stretch
  2.00x), pitch 1.00x" when either isn't normal.
- Sonic (Apache-2.0, Bill Cox) is credited on the About screen and in
  NOTICE.md; the vendored copy notes its two changes (overshooting samples
  are clipped instead of wrapping into clicks; a debug print removed).
- Tests: 165 (was 154), 4 new guards proven by mutation.

## 1.0.0 — slice 7: storage diet — 2026-09-30 (versionCode 1)

- **The built-in voice is read straight from the APK.** Until now QVoice
  unpacked its built-in voice (60 MB) into its own storage on first run — a
  second copy of bytes the APK already holds. sherpa-onnx now reads the
  model, speaker table and tokens from the APK through Android's
  AssetManager, the way sherpa-onnx's own Android engine does. **About 55 MB
  less storage on every phone**, and a shorter wait before the very first
  word after install: only eSpeak NG's pronunciation data (19 MB) is still
  copied, because espeak-ng opens its files by path.
- Updating cleans up: the copy earlier versions made is deleted at the first
  start (the log says how much was freed).
- The model files are stored uncompressed in the APK, so each load copies
  them straight out of the memory-mapped APK instead of first inflating
  57 MB; start-up logs that this is so. The APK grows by 5 MB (the zip it
  replaces was 55 MB); the Play download size stays the same.
- **Nets for a crash sherpa-onnx can't catch.** Reading from the APK,
  sherpa-onnx ends the process if a file is missing and has no error
  handling for a damaged model. So QVoice checks every file exists before
  the native load (a missing one fails that one request, cleanly), the build
  refuses to run with a missing or truncated voice file, and a unit test
  checks the files match what the code asks for.
- The build also refuses to run while the old voice zips are still in
  `assets/` (they would add 55 MB to the APK, unused).
  `tools/get-bundled-voice.ps1` now puts the four plain files in place —
  from the old zip when it's there (no download), otherwise from GitHub —
  checks each file's SHA-256, and deletes the old zips.
- Built-in voices are listed first, then downloads (as before in practice:
  "Kitten" sorted first by name).
- **Small UI fixes** found by the new screen check (below): with the keyboard
  open, Home no longer leaves an extra navigation-bar-high gap above it (and
  the activity now asks for `adjustResize`, which keyboard insets need on
  some phones); opening the voice library from Android's TTS settings no
  longer draws Home for a frame first.
- **The screens are now compiled before packaging too**, against stubs of
  the real Compose API made from its published signature files (sandbox
  only; `tools/sandbox/compose-stubs`). Slices 4-6 passed it unchanged.
- Tests: 154 (was 147), 8 new guards proven by mutation; the install tests
  no longer leave temporary folders behind on the build machine.

## 1.0.0 — slice 6: premium look and first-run setup — 2026-09-29 (versionCode 1)

- **First-run setup card.** Until QVoice is the phone's preferred engine,
  Home opens with a card in the logo's colours: "Make QVoice your phone's
  voice", what it does, the one step ("tap Preferred engine and choose QVoice
  Text-to-Speech") and the button. That card is the whole first-run guide —
  no carousel to swipe through. Once QVoice is the engine it becomes a small
  confirmation with a link to the settings.
- **Voice list redesigned.** Each voice: its initial in a colour for female /
  male, the name with a Default badge, gender · language · pack, and its
  speed on this phone ("Fast on this phone"). The card itself is the
  selection; "Make default" appears only on the selected voice, so the list
  stays calm. Speeds refresh after each utterance.
- Store listing: how to take the phone screenshots.

## 1.0.0 — slice 5: speed on this phone — 2026-09-29 (versionCode 1)

The 0.3.0 log showed Kokoro at a quarter of real time on the Galaxy M31
(pausing after every sentence) while Piper ran at 2.8× and the built-in
voice at 1.5×. QVoice now knows each voice's speed on the phone it runs on.

- **Measured speed per voice.** Every utterance of 1.5 s or more updates that
  voice's speed on this phone (smoothed, stored on the phone only). If the
  built-in voice hasn't spoken yet, opening the voice library measures it
  silently once (about 4 s of work in the background).
- **Voice library shows it:** "Fast on this phone · 2.8× real time", "Keeps up
  on this phone", or "Slow on this phone … pauses between sentences" —
  measured once a voice has spoken here, "Expected to …" before download
  (the built-in voice's speed × the catalogue's relative speed, measured on
  the M31).
- **Asks before a slow download:** "Slow on this phone — Kokoro is expected to
  run at about 0.3× real time… Download anyway?" (asked before the licence
  question; never for updates).
- **The automatic default voice keeps up.** For each language QVoice now
  prefers a voice that keeps up on this phone over a higher-quality one that
  doesn't; a slow voice still speaks when it is the only one, and a voice
  you chose with "Make default" always wins. On the M31, installing Kokoro
  no longer makes every app stutter.
- Catalogue version 2: each voice carries its relative speed (Piper 1.8,
  Kokoro 0.17, Supertonic 0.45 — the last estimated; it will be replaced by
  the phone's own measurement once used).

## 1.0.0 — slice 4: release basics and the new logo — 2026-09-29 (versionCode 1)

- **New logo** (the owner's artwork) as a proper adaptive launcher icon: the
  glowing Q, speaker and waves lifted off their background onto a matching
  navy gradient, sized for every launcher mask (circle, squircle, rounded
  square), plus a monochrome layer for Android 13+ themed icons. The logo
  also appears in the app bar and on the About screen.
- **Brand colours in the app**, from the logo (indigo, violet, cyan, deep
  navy), light and dark, on every Android version (the wallpaper-based
  colours of Android 12+ are no longer used). Every text colour meets WCAG
  AA contrast.
- **Version 1.0.0, versionCode 1** for the first Play upload; it stays 1
  until the owner says otherwise. Debug builds carry the slice ("1.0.0-slice06").
- **Names:** the launcher keeps the short "QVoice"; Android's text-to-speech
  settings now list the engine as "QVoice Text-to-Speech". The Play listing
  title is "QVoice Text To Speech Offline".
- **Play Store kit** (`store/`): 512 px icon, 1024 × 500 feature graphic,
  the listing text (short and full description, release notes, category,
  content rating, target audience, Data safety answers) and a publishable
  privacy policy page. All graphics are generated from the logo by
  `tools/brand/make_brand_assets.py`.
- Checked: all native libraries are 16 KB page aligned (Play's requirement
  for apps targeting Android 15+); edge-to-edge and predictive back were
  already in place.
- Static checker: strings used by the manifest and XML resources count as
  used, and a missing one is an error.

## 0.3.0-slice03 — 2026-09-29 (versionCode 5)

Smooth speech on real phones. The 0.2.2 log from the Galaxy M31 showed the
built-in voice generating at ~0.8x real time (a 5-second silence after
"Hello!" in the sample, and Stop waiting for the sentence in progress) while
Kristin ran at ~5x real time but still paused before long sentences.

- **Built-in voice: the full-precision build of Kitten nano** (same 8
  voices). The int8 build's compressed layers run slowly on processors
  without int8 dot-product instructions, the M31's included; the fp32 build
  is 2.7x faster in the same test. APK +31 MB. The voice's id is now
  `kitten-nano-en` (names like `kitten-nano-en#rosie`); names saved with the
  old id (`kitten-nano-en-v0_8-int8#…`) still work, and the old copy on the
  phone is deleted at start-up. **One-time step:** run
  `tools/get-bundled-voice.ps1` to fetch the new voice file (see TESTING.md).
- **Generation runs ahead of playback.** The model now generates on its own
  thread while the framework plays; before, Android's half-second playback
  buffer paced generation, so every sentence that took longer than that to
  generate left a gap. Expected on the M31: no gaps with Kristin, one short
  pause after "Hello!" with the built-in voice.
- **Faster first sound, faster Stop.** Every voice family is now fed in
  chunks: the first two sentences one at a time, a long opening sentence cut
  at its first comma, and no single chunk over 150 characters (220 for
  Supertonic). A Stop takes effect after the chunk being generated.
- **Real speed in the log and on screen.** Each utterance logs how long the
  model was ready after, the first audio, and "generated X ms of audio in Y
  ms (Z× real time, N threads)" — generating time only; 0.2.2's "total"
  included playback and made Piper look five times slower than it is — plus,
  after a Stop, how long it took. "Try it" shows the same speed after
  speaking.
- **CPU threads** (under Try it): Automatic, or 1-4 (6 and 8 on phones with
  that many cores). Automatic now never uses more threads than the phone
  has fast cores (2 on the common 2 fast + 6 slow design; the M31 keeps 4).
  A change applies from the next Speak (the voice reloads once). Stored per
  phone, not backed up.
- The log starts with one line naming the processor layout and the
  automatic thread count.
- Static checker rule 11: the engine may call a model's generate() only
  inside ReadAhead. 136 unit tests (25 new).

## 0.2.2-slice02 — 2026-09-29 (versionCode 4)

- **Crash on the first "Speak" (found on the Galaxy M31 with 0.2.1).**
  sherpa-onnx's native code finds the audio callback's method by its JNI
  signature, `invoke([F)Ljava/lang/Integer;`. QVoice passed a Kotlin lambda;
  Kotlin 2 compiles lambdas with invokedynamic and D8 turns them into classes
  that only have the erased `invoke(Object)`, so the lookup failed, a
  NoSuchMethodError was left pending and ART aborted the app. The callback is
  now a real class (`SherpaChunkCallback`) with exactly that method; a unit
  test checks the signature, R8 keeps it, and tools/check_project.py rejects
  a lambda passed to sherpa-onnx's generate calls.
- Confirmed on the phone with 0.2.1: the app opens (the crash-on-open fix
  works) and the bundled voice's model loads.
- The install log line now says how long the install took
  ("Install <voice>: INSTALLED in N ms"), so a pasted log answers it.

## 0.2.1-slice02 — 2026-09-29 (versionCode 3)

Fixes from the first builds on a phone (Samsung Galaxy M31, Android 12).

- **Crash on open (slice 1 and 2).** Android's TextToSpeechService.onCreate()
  calls onLoadLanguage() for the default language before returning, and
  QVoice's engine only set up its object graph after super.onCreate(). The
  app's own screen binds the engine as it opens, so the app died at once.
  The graph is now lazy and the engine prepares its state before calling
  super.onCreate(). tools/check_project.py rejects `lateinit` in the engine
  class so this can't come back.
- **Build failure (slice 2): "Invalid unicode escape sequence".** Four new
  strings had unescaped apostrophes (the editing script swallowed the
  backslashes). Fixed, and tools/check_project.py now checks strings the way
  the Android resource compiler does (apostrophes, \u escapes, leading @/?).
- **Android Studio sync failure.** Without a wrapper file Studio created one
  with Gradle 9.3.0, which AGP 9.2.1 rejects. The project now includes
  gradle/wrapper/gradle-wrapper.properties pinned to 9.4.1 (command-line
  builds with the standalone Gradle are unaffected).
- Start-up steps in the background each catch their own failure, so one bad
  step can't kill the app; the engine no longer waits for the voice scan on
  the main thread while it is being created.
- A failed install now always drops its download (before, an Error — not an
  Exception — would have made every refresh retry it).
- The four Apache Commons jars each carry META-INF/versions/9/module-info.class;
  excluded from packaging so the APK merge doesn't fail on the duplicates.
- No more Locale-constructor deprecation warnings (one suppressed helper).

## 0.2.0-slice02 — 2026-09-28 (versionCode 2)

Download more voices: a voice library with seven validated voice packs,
including Hindi and 30 other languages.

- **Voice library screen** ("Get more voices" on Home; also opened by
  "Install voice data" in Android's TTS settings): voices on the phone and
  voices to download, with languages, number of voices, download and
  installed size and licence; progress while downloading and installing;
  Update, Delete, Cancel, Try again.
- **Catalogue** (`assets/catalog.json`, generated from the real archives by
  `tools/catalog/make_catalog.py`): Kokoro v1.0 (48 voices; English US/UK,
  Hindi, Spanish, French, Italian, Portuguese, Chinese), Supertonic 3 (10
  voices, 31 languages), and five fast Piper English voices (LJ, Kristin,
  Norman, John, Cori). Every voice checked for licence, intelligibility
  (speech-recognition round trip per language and speaker) and pitch; see
  docs/CATALOGUE.md for results and for what was left out and why.
- Downloads through Android's DownloadManager (resumes, notification
  progress); over 50 MB asks before using mobile data; checks free space
  first.
- Installs verify size and SHA-256 before unpacking, never create links from
  an archive, and swap the folder in atomically: a failed update keeps the
  old voice. Runs as a background job, so leaving the app doesn't stop it.
- Supertonic's licence (OpenRAIL-M) is shown and accepted before download.
- **Multi-language voices**: per-speaker languages, per-language loading for
  Kokoro (fixes: British English needs espeak voice "en"; Chinese number
  rules only for Chinese — they read English digits in Chinese), language
  per request for Supertonic with sentence chunking so speech starts fast.
- Engine memory budget (a sixth of RAM, 256-768 MB): big models are
  unloaded before another loads, instead of piling up (two Kokoro languages
  would be ~740 MB).
- Home: voices grouped by language (chips), "Make default" per language and
  region.
- Sample sentences for all 32 catalogue languages.
- Permissions: INTERNET and ACCESS_NETWORK_STATE (voice downloads only).
- New dependency: Apache Commons Compress 1.27.1 (bzip2/tar).
- Tests: 109 unit tests (53 in slice 1), all real catalogue archives
  installed with the app's installer in the sandbox.

## 0.1.0-slice01 — 2026-09-28 (versionCode 1)

First slice: QVoice works as a system text-to-speech engine, offline, with a
built-in English voice.

- System TTS engine (`QVoiceTtsService`): language negotiation with the
  framework's ISO-639-2 codes, one framework voice per speaker with stable
  names (`<voiceId>#<speaker>`), default voice per language, streaming one
  sentence at a time, immediate stop, refusal (not gibberish) when asked to
  read a script no installed voice can read.
- Built-in voice: KittenTTS nano 0.8 int8, 8 speakers (Rosie, Bruno, Kiki,
  Hugo, Bella, Jasper, Luna, Leo), copied out of the APK on first use.
- Shared eSpeak NG data set for all voices.
- Engine model cache that never releases a model mid-synthesis; releases
  memory when idle or when Android asks.
- Android settings integration: CHECK_TTS_DATA, GET_SAMPLE_TEXT,
  INSTALL_TTS_DATA, settings cog.
- Home screen: engine status, "Try it" with speed and timing, voice list with
  samples and "Make default". About screen with GPL notice, source link and
  every component's licence.
- No permissions. Settings backed up; voices not.
- Release builds blocked until `qvoice.sourceUrl` is set (GPL-3.0).
- Tooling: `tools/check_project.py`; 53 unit tests.
- The three binary files (sherpa-onnx AAR, two bundled-voice zips) are
  delivered outside the source zip; the build names any that are missing.


## 32B3A4G (private research)
F2 owner gate passed. Added private pack removal, repair, recovery and native-session exclusion, with G-specific verification. Production unchanged.


## 32B3A4G1 (private research)
G first process passed; WAV cleanup blocked gate. Added paired exec-out and verified cleanup fallback. Production unchanged.


## Slice 32B3A4K (private research only)

# 32B3A4K — Private Tamil document segmentation

## Latest verified baseline
Owner J run at 20261213-230026: build 8 seconds; processes 5977 and 6249 complete. J comparison regenerated exactly from both runtime reports. All four transfer checkpoints match the staged archive SHA-256/size. Four baseline WAVs independently checked (SHA-256, mono PCM16, 24 kHz, sample counts 171024/180496). All 8 speed trials repeat across process orders (female 227088/114960 samples, male 239632/121104 at 0.75/1.5). I stable-ID behavior verified in J, not standalone I APK. 58.5867 s regular Tamil speech / 32.1628 s processing. The 18-file J report archive includes earlier build attempts and is preserved as supplied, along with owner console. Last device-verified checkpoint J.

## K implementation
- New private TamilDocumentPlan: 4000 UTF-16 code-unit raw limit, 8000 expanded limit, 80 normalized code-unit segment limit, 120 segment cap. CR/LF/tab folded to spaces; NFC and existing numerical grammar applied across entire document before segmentation. Prefer sentence boundaries; group short sentences within 80 units, split oversized sentences at whole words. All segments preflight through existing strict normalizer/tokenizer; reject unsupported text/oversized words, never silently drop content. Expanded number phrases may span segment boundaries; no raw numeric token is split. Short-request normalizer limits and original waveform gates unchanged.
- PrivateDocumentReader resolves stable ID and speed, then generates each bounded segment via existing router and coordinator. It emits one PCM segment at a time, no full audio concatenation or invented source range. Callback false stops before the next segment. Resources are released on errors via existing coordinator; a segment can still exceed the neural acoustic limit and fail explicitly. Lock/session reacquired per segment; no uninterrupted document-level lease, no cached model, no concurrent playback/read-ahead, no guaranteed natural prosody or pause at segment boundaries. Pack removal between segments may make later synthesis fail. This is not production streaming.
- Device fixture: 467 code units, six 77-unit segments, female at normal speed, total output must exceed 30s; male at 1.5x stops after one segment. Reject invalid final content before model acquisition. Host checks ordered segment counts, lengths, finite non-silent metrics, per-segment SHA-256 repeatability, duration, resource counters, prior J gates. Document and speed audio hashes reported only; existing four baseline WAVs exported. No public activation or new permission.

## Local checks
See verification/32B3A4K/ for executed test logs, source delta and limitations. Python 241 tests passed, including 7 added host/staging tests. Static check 129 app Kotlin files, 0 warnings and 2 known omitted English binary assets. Original app directory unchanged. Windows/Android K not executed locally; native models not supplied here.

## Execute
Use execution/QVoice-32B3A4K-RunBundle.zip. Extract then run Run-Tamil-32B3A4K.ps1 with same existing local assets and tools. Keep private app data, at least 750 MB free, disconnect PC/phone networking and type RUN. Only private package com.riniso.qvoice.debug.integration is installed; private test pack deliberately removed/corrupted/repaired. Never distribute. Final marker PRIVATE_TAMIL_DOCUMENT_PASSED_NOT_RELEASE_APPROVAL. Upload all nine K reports plus console or partial reports on failure. VersionName 1.0.1 and versionCode 2 unchanged.

## Next
After K passes: optimize native session reuse and document-level pack lease; establish natural boundary pauses and first-audio latency, cancellation/read-ahead, speed and document listening artifacts. Then signed external catalogue/download lifecycle, private UI, Android system TTS, other Indian languages. Native-speaker listening, model redistribution clearance, numerical review, wider ABI and release/R8 verification, cross-process Android locking and power-loss durability outstanding. No public release approval.

## Executed Kotlin verification
Eight document JVM test groups passed using fake model access and the actual router/coordinator/plan; DocumentChecks compiled with Android clock/JSON stubs. Numerical normalizer suite passed: 30,954 sampled cardinal values, 43 extended reference contexts, 10,000 reference-digest outputs, 28 contextual reference cases, 1 whitespace check and 44 rejections. No actual Android K execution.


## Slice 32B3A4L (private research only)

# 32B3A4L — private document-scoped native session reuse

Status: implemented and locally tested; Android build/device pending. Last actual device-verified checkpoint is J (including I). The owner deferred K device testing; do not mark K passed. L retains K document fixture/validation and earlier routing, speed, pack lifecycle, cancellation, English and baseline waveform gates. K historical source and launcher retained for isolation. L validates the K functional behavior through the new session architecture; it does not run the historical K implementation on device.

## Changes
- Private router provides scoped validated model access. Document preflight precedes acquiring the coordinator/model. Each bounded segment is generated under a single document-scoped adapter and one native `AndroidTamilEngine.withEngine` invocation. The existing installed-pack lock stays held from verification to closure of all three ONNX sessions. Single requests retain their prior per-request scope and default waveform settings.
- Native scope clears the active engine in finally; underlying engine uses nested `use` and pack/engine locks. Document callback false stops further generation. Interruption is cooperative, checked before acquisition, between segments and inside existing inference checkpoints. Callback exceptions propagate; no English fallback. No cache across documents. Callback must return promptly and must not reenter the coordinator or synchronously wait for other requests needing the same lock.
- Device gate: 467-character fixture, six 77-character segments, >720000 samples, ordered valid non-silent output, cross-process hashes match, 1 native scope open for full document, 1 for early-stop document, 2 coordinator acquisitions instead of 7; pack removal/repair specifically busy on first and last segment callbacks; installed pack accessible after completion and stop. Prior short WAVs exported only. Timings reported, no asserted speed improvement.
- L changes only private tools/docs. No canonical app changes, no additional permissions, no public routing or release approval. versionCode 2; canonical versionName 1.0.1; staged suffix -private32B3A4L. Private package com.riniso.qvoice.debug.integration. Do not distribute. Models/AARs/English binary assets remain local and are not bundled in these source packages.

## Executed local tests
- Python unittest discovery: 249 passed (8 new). Synthetic staging traverses all prior stages, then replaces only the private staged router, document reader/checks and adapter with L variants. Launcher checks and strict session/lock report gates passed.
- Kotlin/JVM: 13 printed PASS groups (10 document groups and 3 actual adapter groups, using simulated model/native engine, Android Context/Clock/JSON stubs). Verifies ordered segments, one session open, no fallback, bounded preflight, early stop, simulated PCM parity, nested scope/release rejection, callback failure/interruption and cleanup. The Android DocumentChecks compiled against stubs, not executed. Real ONNX sessions, Android file locking and performance are not tested in L here.
- Static checker: 129 production Kotlin files, zero warnings and two known omitted bundled English assets; not a clean static-check pass. Archive and source delta evidence included.

## Windows verification / continuation
Extract the L RunBundle in a fresh folder and run Run-Tamil-32B3A4L.ps1 with Windows PowerShell 5.1. Existing local snapshot, verified runtime and bundled English assets required. Keep private app data. Disconnect networking and type RUN. Both process orders, all earlier checks and new document gates required. Upload nine QVoice-Integration-*32B3A4L* outputs and console; if a failure occurs upload available evidence. Success disposition PRIVATE_TAMIL_SESSION_REUSE_PASSED_NOT_RELEASE_APPROVAL. If L fails, isolate the issue using retained K bundle and compare reports rather than advancing blindly.

## Remaining roadmap
After L device pass: M natural sentence/segment boundaries, pause policy and timing measurement, followed by bounded playback queue/read-ahead, cancellation/backpressure, source provenance and QRead integration. Still needed: perceptual listening (both voices, speeds, document transitions), numerical review flag, redistribution/licensing, signed external catalogues/anti-rollback, download manager, public voice selection, system TTS, broader ABI/release R8 testing, Malayalam/Telugu and additional languages. Long document holds exclusive coordinator/pack lock; no fairness across segments, playback queue, persistent cache or power-loss guarantee. No unverified Android build or throughput claims.


# 32B3A4L1 — bounded ADB reconnect recovery (host only)

Current checkpoint: L1. Last complete two-order device gate: J (including I). L has two independently validated English-first device reports (155514 and 184516 on 2026-12-14); both generated six segments, 895680 samples at 24000 Hz, identical segment hashes, one full-document session acquisition and one early-stop acquisition, and passed pack exclusion/release. Latest 37.32 seconds audio in 16.062118 seconds, first callback 3.146858 seconds. Both transfer reports show all four identities matched and cleanup passed. No Java-first report or exported WAV ZIP is in the owner L archive. Latest console confirms ADB device not found during export; no completed L comparison. Do not mark K/L/L1 fully verified.

## Host recovery
L1 keeps the exact L Android staging and private APK suffix `-private32B3A4L`; versionCode 2, canonical versionName 1.0.1, package com.riniso.qvoice.debug.integration, no INTERNET/public Tamil activation. No Android Kotlin or canonical app files changed. `pack_session_reconnect.py` delegates staging, APK audit and comparison to L; only export uses `DeviceReadyRunner`. It checks `adb -s SERIAL get-state` before every export command; polls up to 90 seconds per readiness check, with a 240-second overall recovery budget for the ADB operations, and caps individual command timeouts. Only the fixed read-only direct pair is retried once on empty output or subprocess error; mutating commands are not replayed by the readiness wrapper. Existing staged fallback, independent WAV format/byte count/SHA-256 checks, cleanup/absence checks and report validation remain. No ADB restart, TCP, device switch, deletion of unrelated files, or synthesis replay during export. If the device never returns or file integrity/cleanup fails, the run remains blocked. Unacknowledged mkdir can still leave a uniquely named staging directory; do not delete arbitrary paths. No cross-run resume is implemented; the normal L1 launcher reruns both orders from fresh staging. Previous L reports are retained as partial evidence, not used to manufacture a pass.

## Local verification
257 Python tests passed (8 new), including simulated offline/unauthorized recovery, empty direct read recovery, deadline, serial isolation, non-replay of mutations, pair verification and launcher checks. Both owner English-first reports independently pass L's full single-order validator; document segment hashes match across these two runs. Python tests use fake ADB, not real USB. Static checker: 129 Kotlin files, two known omitted English binary assets, zero warnings. No new JVM changes or tests needed for host-only patch; historical L JVM evidence retained. Windows and Android execution of L1 pending.

## Run
Download/extract `QVoice-32B3A4L1-RunBundle.zip`, run `Run-Tamil-32B3A4L1.ps1` using Windows PowerShell 5.1. Retain existing local model snapshot, AARs, English assets and private app data. Use a reliable data USB cable connected directly to the PC; unlock phone, authorize USB debugging, disconnect networking and type RUN. If a reconnect message appears, reconnect/unlock the same phone without stopping the script. The Android suffix and source extraction prefix intentionally remain L; output report names are L1. Both process orders, both verified WAV ZIPs, and comparison `PRIVATE_TAMIL_SESSION_REUSE_PASSED_NOT_RELEASE_APPROVAL` required. Upload the nine L1 reports and console; if failed upload available evidence. No production data changes or release approval. If repeated disconnect persists, troubleshoot physical USB/driver/power management before adding M.

## Next
M natural segment transitions and pause policy only after full L/L1 gate; then playback/read-ahead, QRead integration, listening acceptance and remaining roadmap. Licensing, numerical review, release/R8, wider ABI, external signed catalogue, public Tamil, Malayalam/Telugu remain pending.


# 32B3A4L2 — verified private APK installation (host only)

Current checkpoint L2, last complete two-order device gate J (including I). K/L functional document/session reuse verified only in two English-first L reports; Java-first and WAV comparison outstanding. Owner L1 log 2026-12-14 18:57:09: build successful 11s, target RZ8R81PTYHV detected, installation failed at `adb install --no-streaming -r` with `file_sync_client.cpp:477 protocol fault: failed to read stat response: No error`. No new runtime, pack transfer, or export was reached. Root cause of USB instability unconfirmed. No L1 device pass.

## Changes
L2 adds `tools/indic/private_apk_install.py` and a dedicated launcher. The existing APK contents/native alignment audit, aapt package/version/permission checks and operator RUN confirmation precede installation. The helper independently checks the audit disposition, private package and exact local SHA-256. It polls only the specified serial, reads the exact installed package and its base APK hash, and skips reinstall when already identical. If different/absent it tries `adb install --streaming -r` first; if an explicitly recognized transport failure or timeout occurs it reconciles the installed hash before one non-streaming fallback. If already committed, no replay; explicit package-manager rejection, wrong hash after successful install, unreadable installed hash/path, or exhausted recovery block continuation. No uninstall, clear data, wireless debugging, server restart, production package operation, or unbounded retries. Installation has a 600s overall recovery budget, up to 90s per readiness check, up to 180s per install attempt. Readiness polling is 2s; read-only probes have bounded retries. Installed APK validation requires shell access to the single base.apk in /data/app; if the device denies access the gate fails closed. This is not a repair of USB hardware/driver faults. L1 bounded WAV reconnect recovery retained; pack transfer/instrumentation still fail closed on error. No cross-run resume. APK suffix and source extraction prefix remain L. Canonical app versionName 1.0.1/versionCode 2; no production changes, no INTERNET, no public Tamil, no release approval.

## Local tests
270 Python unittest tests passed (13 additional), with fake ADB for exact installed reuse, streaming, ambiguous commit, fallback, timeout, rejection, digest mismatch, invalid audit, missing sentinel, unsafe path, unauthorized/offline reconnection and exhaustion. Static checker reports 129 Kotlin files, two known omitted English binary assets and zero warnings. Android/Kotlin staging is unchanged; no new Android/JVM execution or actual Windows/USB test was performed. Prior L evidence preserved. PowerShell script checked by existing test harness, not executed here.

## Run
Download QVoice-32B3A4L2-RunBundle.zip and extract in a fresh directory. Run Run-Tamil-32B3A4L2.ps1 using Windows PowerShell 5.1. Keep the existing local snapshot, AARs, bundled assets and private app data. Prefer reliable short data cable/direct USB port, keep phone unlocked and authorized, disconnect networking, type RUN. If the same phone drops, reconnect it without closing the console. Expected VERIFIED_PRIVATE_APK_INSTALLED then verified pack transfer and both process/WAV gates; final PRIVATE_TAMIL_SESSION_REUSE_PASSED_NOT_RELEASE_APPROVAL. Upload ten QVoice-Integration-*32B3A4L2* reports including new Install JSON and console; if failed upload available files. If transport failures persist, diagnose cable/port, Samsung USB driver and Windows USB power management; do not bypass integrity checks. M natural transitions only after full L gate. Listening, licensing, numerical review, wider ABI and release/R8, external catalogue, public Tamil, Malayalam/Telugu pending.


# 32B3A4V — Controlled Tamil abbreviation normalization

## Authoritative status
Last fully device-verified checkpoint S. T, U and V device verification deferred at owner request. No new device evidence supplied. S both orders and 28 WAVs remain verified; both short playback runs had one underrun. No claim of T buffering improvement or U extended playback hardware success. Private package com.riniso.qvoice.debug.integration, versionName 1.0.1, versionCode 2, suffix -private32B3A4V; production unchanged, no public activation, no INTERNET or distribution of weights.

## Changes
V is a private text-processing overlay: literal case-sensitive, standalone ASCII uppercase tokens IAS, IPS, UPSC, GST, RBI, UGC, CEO, AI, IT, CCTV, PDF, OTP. Only exact dictionary entries with optional single punctuation mark (period, exclamation, question, comma, semicolon, colon) expand to fixed Tamil letter readings. No arbitrary Latin transliteration, English model switching, dotted or attached acronym support, or automatic full-form expansion. Unknown words remain unsupported and fail existing tokenizer validation before inference. Numeric handling stays in the established branch, after numeric join; normalized Tamil is idempotent. The two new review WAVs use a two-segment corpus containing IAS, GST, PDF and RBI. All U short and long playback, mid-document stop and previous numeric and pack lifecycle checks retained. 16 recordings per initialization order; strict report metadata, waveform parity, hash, format and pause accounting. Dictionary readings are proposed spellings requiring native-speaker listening approval, not established linguistic accuracy.

## Verification
382 Python tests passed (371+11); 75 Kotlin/JVM PASS groups (71+4), including 84 abbreviation/punctuation combinations in both text paths, idempotence, coexistence with prior numeric rules and 24 rejected inputs. Synthetic staging and export exercised; no actual Android build or phone execution in this turn. Static checker 129 Kotlin files, two known omitted English assets, zero warnings. Canonical app files unchanged. Historical notes below superseded by this status.

## Run and continuation
Use QVoice-32B3A4V-RunBundle.zip and Run-Tamil-32B3A4V.ps1 in Windows PowerShell 5.1. Existing local snapshot and AARs retained. Keep phone unlocked, networking off, media volume low; consent RUN. Retain private app data and never distribute. Expected PRIVATE_TAMIL_ABBREVIATION_PASSED_NOT_RELEASE_APPROVAL. Upload all 14 QVoice-Integration-*32B3A4V* reports and console; 32 WAVs across both orders. V includes T and U, and both remain pending until device gate. Inspect timeline, underruns, cancellation, exact parity, and pronunciation before more playback changes. Next recommended: native-speaker review and controlled mixed-language lexicon expansion or pronunciation dictionary planning, preferably complete V cumulative device gate before further runtime changes. Interactive controls, pitch, external signed packs, public/QRead, system TTS, Malayalam/Telugu remain pending. Redistribution clearance, broader ABI, release/R8 and two omitted English binary assets outstanding.


# 32B3A4V1 — Repair generated Kotlin syntax

## Authoritative status
Last fully Android-device-verified checkpoint S. T and U deferred. V Android build failed at RuntimeInstrumentation.kt:175:55 before APK installation; user supplied console. V1 is a repair, not a new feature. Android build and device verification pending. VersionCode 2 unchanged; private suffix -private32B3A4V1, package com.riniso.qvoice.debug.integration; canonical production files unchanged. No public activation or release authorization.

## Root cause and fix
pack_abbreviation_integration.py used double-escaped newline sequences in the injected instrumentation statements. Replace those with actual newlines in generated Kotlin; also repair guide formatting. No change to abbreviation dictionary, model weights, inference, audio, numeric grammar, or validation gates. New V1 launcher uses a fresh source-32B3A4V-fix1-* extraction directory (retains existing stage prefix guards), distinct V1 source archive and report filenames, and the existing raw-byte V validator. Original V launcher is historical; use V1. Expected final success marker remains PRIVATE_TAMIL_ABBREVIATION_PASSED_NOT_RELEASE_APPROVAL.

## Verification
383 Python regression tests passed. Full synthetic stage checks exact ordered lines; listening guide checks actual line breaks. Optional local developer gate tools/indic/verify_staged_kotlin.sh uses JDK 17+ and Kotlin CLI distribution to parse actual generated debug files using Kotlin compiler PSI. 44 staged Kotlin files parsed with zero errors; negative control reproduces the original line 175 syntax error. Syntax-only, not Android type checking or Gradle compilation. Static checker still reports two omitted English assets, 129 Kotlin files, zero warnings. See verification logs. V1 cumulative Kotlin harness rerun passed all 75 PASS groups; results recorded in verification/32B3A4V1/kotlin.log and kotlin.exit. 

## Run and continuation
Use QVoice-32B3A4V1-RunBundle.zip and Run-Tamil-32B3A4V1.ps1. Fresh rebuild required. Same local snapshot and AARs. Phone unlocked, networking off, comfortable media volume; consent RUN. Retain private app data, never distribute. Upload all fourteen QVoice-Integration-*32B3A4V1* files and console. V1 retains all T/U/V gates, 32 WAV recordings across both orders. Before W, independently verify both raw runtime reports, exact archive identities, WAVs, comparison, underrun timeline and mid-document cancellation. Actual acoustic quality, device focus-loss behavior, redistribution clearance, broader ABI, release/R8 and the two known omitted English binary assets remain outstanding. No need to change production source or versionCode.


# 32B3A4W — Validated private Tamil pronunciation dictionary

## Status and V1 evidence
V1 now fully device verified on Galaxy M31 (RZ8R81PTYHV), build 50s, raw ADB exit 0/0, both orders validated and comparison reproduced. The owner archive named QVoice-Integration-Stage-32B3A4V-20261215-214936.zip contains 15 files: the original V staging report and all 14 successful V1 reports. All 32 WAVs verified for SHA256, format, byte count, sample count and pause prefixes; 16 byte-identical pairs. Installed APK hash matches audit; pack transfer identity and cleanup checked. Both short and extended playback accounted for all submitted samples (189872, 913680). Effective buffer capacity 24000 frames, prefill 12000. All observed underrun snapshots remain zero until final drain, then one per playback. This suggests end-of-stream buffer exhaustion/accounting, not proven acoustic gaplessness. Extended startup 3463/3235 ms, close 3/5 ms, cleanup 45/99 ms. Two interrupted Java-first WAV transfers recovered via staged pull, as owner console states. Keep current buffering unchanged; no claim of zero underruns overall.

## W scope
Adds private TamilPronunciationDictionary with a defensive map copy, duplicate and reserved key rejection, bounds 1..128 entries, ASCII alphabetic keys 2..24 chars, canonical Tamil words up to 64 chars validated by the actual tokenizer. Revision 1 compiled-in table: 12 previously verified abbreviation readings unchanged plus eight candidate loanwords (Budget, Bank, Report, Meeting, School, College, Internet, Mobile). Only exact case-sensitive standalone matches, one optional punctuation mark; no dynamic imports, user editing, arbitrary transliteration, or automatic voice switching. Unsupported inputs continue to fail closed. Only staged private debug sources changed; canonical app unchanged. New private corpus includes four candidate words and generates two WAVs; all eight checked textually. Existing V1 corpus and all earlier gates retained. New marker PRIVATE_TAMIL_PRONUNCIATION_DICTIONARY_PASSED_NOT_RELEASE_APPROVAL. VersionCode 2 unchanged; private suffix -private32B3A4W.

## Local verification
395 Python tests, 80 Kotlin/JVM PASS groups, 46 synthetic staged debug Kotlin files parsed with zero errors; negative syntax control detects malformed literal newline. 140 dictionary/punctuation combinations tested in both paths with idempotence, including legacy entries; 20 invalid expression fixtures, dictionary validation and defensive-copy tests. JVM uses simulated native and Android audio dependencies; syntax parsing is not full Android compilation. Static checker still has two known omitted English assets, 129 files, zero warnings. W Android verification pending. Candidate spellings and actual synthesized pronunciations require native-speaker review.

## Execution and next step
Use QVoice-32B3A4W-RunBundle.zip and Run-Tamil-32B3A4W.ps1. Same pinned local snapshot and AARs, same private package com.riniso.qvoice.debug.integration, offline, never distribute. Keep phone unlocked, comfortable media volume, consent RUN, retain data. Upload all fourteen QVoice-Integration-*32B3A4W* files and console. Expected 18 WAVs per order, 36 total. Verify both reports, compare, waveform parity, all WAVs before continuing. Suggested next checkpoint: controlled user pronunciation overrides design (validation, explicit preview, versioned persistence and regression isolation), or practical mixed-language segmentation design; no public activation without listening and rights approval. Also investigate final-drain accounting separately, do not change current buffering based on final count alone. Outstanding: acoustic acceptance, OS-induced focus loss, model redistribution clearance, broader ABI testing, release/R8 and omitted English binary assets. Production versionCode remains 2.
