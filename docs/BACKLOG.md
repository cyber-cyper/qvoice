# QVoice backlog

The current list. Why each step comes in this order: `ROADMAP.md` (owner
approved, 15 Dec 2026). What each finished slice did: `../CHANGELOG.md`.
ChatGPT's per-slice backlog (25A–32B3A4W) is in commit `8027f6b`.

## Now

- **R1, owner: the 1.1.0 phone check: passed** (15 Dec 2026). Commit
  `f85ea6c` built, tested and installed on the M31 from GitHub with the new
  block; the owner reports the checks fine. GitHub's build (unit tests,
  release build with R8, lint) green.
- **R2, owner: 1.1.0 uploaded to Play** (18 Dec 2026): App bundle,
  versionCode 3 (1.1.0), API 26+, target SDK 36, from commit `f85ea6c`;
  privacy page updated at zinijo.com.
- **R6, owner: the blind listening test** with the "QVoice listening test"
  icon (`TESTING.md`, "Slice 36"). Its result decides R7.

## Next (Claude, one slice at a time)

1. **R4** Tamil as a real QVoice voice family (`INDIC_TINY`), debug builds
   only: **done (slice 34, branch `r4-tamil-engine`), passed on the M31
   16 Dec 2026.**
2. **R5** A Tamil text frontend that never fails on text (review A-T1):
   **built (slice 35, same branch)**, dates, times, units, loanwords,
   capitals, codes; installed and speaking on the M31; word-level feedback
   comes with the listening test.
3. **R6, owner** Blind A/B of QVoice Tamil vs Google's Tamil voice. It
   decides whether Tamil ships. **The tool is built (slice 36, debug-only
   "QVoice listening test" icon); waiting for the owner's listeners**
   (`TESTING.md`, "Slice 36").
4. **R7** Public Tamil: the pack in QVoice's GitHub release, a catalogue
   entry, attribution, a Play upload.
5. **R8** English words inside Indian-language text. **Built (slice 55,
   D-071), all eleven languages; waiting for the owner's phone check.**
6. **R9** The user's pronunciation dictionary, for every voice and app:
   **built (slices 37–38, branch `r9-pronunciation`): the engine applies
   corrections, and the Pronunciation screen adds, previews and deletes them;
   waiting for the owner's phone check** (`TESTING.md`, "Slice 38"). Later:
   import/export of the list, if users ask.
7. **R10** Replaced by L1–L5 (`ROADMAP.md`, "Languages first", owner 23 Dec 2026).
8. **R11** "Save as audio" in the reader: **built (slice 39, branch
   `r11-save-audio`, on top of R9); waiting for the owner's phone check**
   (`TESTING.md`, "Slice 39"). Later, if asked: an export that carries on
   with the app in the background (needs a foreground-service type that Play
   reviews), and "Save as audio" from the share sheet without opening the
   reader.
9. **L1** Indic Tiny for 10 more Indian languages. **Built (slice 40,
   branch `l1-indic-languages`): the ten packs, their install script, and
   numbers read with the publisher's own reader (D-068); waiting for the
   owner's phone check** (`TESTING.md`, "Slice 40"). Indian English (the
   collection's twelfth model) needs an English text frontend: later. Still
   to add per language with native help: clock words, parts of the day,
   letter names for capitals, common loanwords. SYSPIN's terms were
   read before L2: CC BY 4.0, open to organisations (see L2).
10. **L2** Public Indian voices labelled Preview (owner's gate: option A,
    one native listener per language, 5 sentences). Shared vocoder.
    Licences clear: SYSPIN (the Marathi male and Kannada female voices) is
    CC BY 4.0 and open to any individual or organisation (IISc's SYSPIN
    page, checked 23 Dec 2026), like Rasa. Hosting: QVoice's own release `voices-1` (owner's choice,
    D-069). **Slice 43: the owner built the ten archives and published
    `voices-1` (23 Dec 2026)**; all 11 files checked against the pins.
    **Slice 44 built:** the app accepts that release, the per-language switch
    (`VoiceRelease`) and the Preview line. **Slice 45 built:** catalogue
    version 4 lists the ten voices (debug builds), measured from the
    published archives, and the Licence dialog shows each voice's credit.
    **Owner's check, 24 Dec 2026 (build 75824e1, main profile):** Marathi
    downloaded from `voices-1`, installed, and both speakers played the
    greeting. Still to report: the Licence dialog's credit line.
    **Slice 52: all released (owner, 24 Dec 2026)**, Tamil included, no
    listener checks first; the Preview line stays. **Slice 53 built:**
    Tamil packs like the others (`-Languages ta`), into its own release
    `voices-2`, published by the owner 24 Dec 2026. **Slice 54: Tamil is
    in the library** (catalogue version 6); waiting for the owner's phone
    check. **Slice 55: English words**
    are said by the Indian voices (R8). **Slices 56–57: Indian English**
    is in the library (catalogue version 7), from `voices-3`; waiting for
    the owner's phone check.
    Later: one shared copy of the 54 MB vocoder, which saves 54 MB for
    every Indian language after the first, but needs all twelve packed and
    uploaded again.
11. **L3** Piper voices for languages nothing else covers. **Built (slice 41):
    Kazakh (issai, six voices; Raya fast) and Catalan (Pau); waiting for the
    owner's phone check.** **Slice 46 built: Icelandic (Salka, Steinn),
    licence confirmed at CLARIN-IS; waiting for the owner's phone check.**
    Urdu has no voice we may ship: Piper's Fasih is fine-tuned from Hindi
    Rohan, itself from lessac (research-only recordings); Indic Tiny and
    Supertonic don't cover Urdu. Watch for a new Urdu source. Found on the way: the Kokoro archive changed upstream on
    26 Oct 2026, breaking Kokoro downloads in 1.0.0 and 1.1.0; fixed here and
    as 1.1.1 for main. **Slice 59:**
    code review of everything since 1.1.0, fixes in, and 1.1.1 merged into
    this branch. **Slice 62:** the
    shrunk build speaks on an emulator (workflow "Device check").
    1.1.1 is on Play and in
    main (24 Dec 2026). **Next:** the owner listens to Tamil and Hindi, then the merge to main and the
    signed 1.2.0 bundle. **Slice 58 built:** all
    downloads come from QVoice's own releases (D-073); `voices-4` published
    24 Dec 2026, all downloads checked.
12. **L4** Library language search for 45+ languages. **Built (slice 42):
    the language picker (Suggested = the phone's languages, native names,
    search, pack counts); waiting for the owner's phone check.**
13. **L5** eSpeak NG Basic voices for everything else (owner's choice,
    23 Dec 2026). **Slice 47 built:** QVoice's own eSpeak NG library
    (D-070), with a debug check line on About; waiting for the owner's build
    and that line. **Slice 48 built:** the Basic voices, opt-in per
    language (owner's choice, 23 Dec 2026), for every language no other
    voice of the build covers; waiting for the owner's phone check
    (`TESTING.md`, "Slice 48"). **Slice 49 built:** the library's line
    about Basic voices, and Help. L5 is complete in code. Later, with
    native listeners: drop a Basic voice that turns out unintelligible
    (Thai and Amharic were weak in the sandbox round trip).
    **Slice 66 built (26 Dec 2026, for 1.3.0):** text in another writing goes to a
    voice that reads it, or to the library (D-076).
    **L9, slice 68 built (26 Dec 2026, for 1.5.0; `voices-6` published 28 Dec):**
    Piper voices with a clean licence chain: fast ones for 19 languages, natural ones for
    Persian, Norwegian, Sinhala, Basque, Welsh and Tatar (D-078).
    **Slice 69 built (28 Dec 2026, also for 1.5.0, same `voices-6`):** Xhosa, Sesotho and
    Setswana with Piper's spelling tables (D-079).
    **Slice 70 built (28 Dec 2026, for 1.6.0; `voices-7` waits to be published):** a fast
    Arabic voice, with its short vowels added first (D-080; the owner agreed to the
    comparison of vowel models). **Next candidates, in this order:** (1) Piper's Google
    voices for Tamil, Telugu, Kannada, Malayalam, Gujarati, Marathi, Bengali and Nepali
    (clean chain, CC BY-SA 4.0; Bengali also CMU's licence): faster than Indic Tiny and
    streaming, so better on cheap phones; to compare by ear and by recogniser first, with
    QVoice's own reading of numbers and English words; (2) Khmer ("Bopha", CC BY-SA 4.0,
    from LJ Speech): needs kh-phonemizer; (3) words in capitals (SABC, WHO) said letter by
    letter in the languages of `LocalText`.
    Watch Piper's list for Turkish, Danish, Indonesian, Croatian, Serbian and Thai. Not used:
    voices for non-commercial use, Meta's MMS above all (decided 28 Dec 2026, after D-080 in
    `ARCHITECTURE.md`); Filipino (from lessac).
    **L8, slice 67 built (26 Dec 2026, for 1.4.0): the language of texts in Latin
    letters** (D-077): Android's language detection, a language choice in the reader's
    voice dialog, and a line when no installed voice speaks the text's language.
    Later, only if users ask: the same on Home's "Try it"; Hindi typed in Latin letters.
    **L6, slice 65 built (25 Dec 2026, for 1.3.0; owner's phone check passed 26 Dec):** natural
    voices for 20 more languages from OpenBibleTTS and Afrikaans from Mimic 3
    (D-074, D-075). Later, only if users report it: native listeners' corrections
    to number words (`LocalNumbers`) and to Urdu words (`tools/urdu/words_by_hand.txt`);
    ZONOS3-Mini (Thai, Malay, Filipino, Hebrew, Norwegian, Georgian) once it fits a phone.
14. **Slice 50 built:** a download that Android's download service itself
    fails (seen in a second, dual-app profile) says so instead of "check
    your connection", and every failure logs its reason. Later, only if
    users report it: a fallback downloader of QVoice's own for profiles
    where DownloadManager can't work.
15. **1.2.0 release prep** (after the owner's phone checks of slices
    38–49): the Play listing and release notes (Indian voices in Preview,
    Kazakh, Catalan, Icelandic, Basic voices for about 75 languages,
    pronunciation, Save as audio), then merge the stack into main and the
    signed bundle (`store/RELEASE.md`).

## Later

- Listening to a voice before downloading it (needs samples we may
  redistribute).
- Per-app voices (Marmalade-style).
- Hindi on Indic Tiny, compared with today's Kokoro and Supertonic Hindi.
- PDF/EPUB: no, that's QRead's job (the reader stays a small entry point).

## Sister apps

- **LifeCue stays on RinisoSpeech 1.1.0.** The 1.1.2 candidate
  (`integration/26C-PILOT.md`) has its watchdog since slice 61 (review
  A-C3); it needs a phone test in one app before the others take it.
- **QTune: Tamil Wisdom** picks up QVoice Tamil by itself after R7
  (Automatic).

## Not planned, on purpose

- **A bottom navigation bar.** Material 3 keeps it for three to five
  destinations of equal importance shown on every screen; QVoice has two
  tasks (read, choose voices), and the reader's own controls already use
  the bottom edge. Home with its top-bar actions stays; revisit with a
  document library (then a bar on phones, a rail on tablets).
- **Google's in-app review card.** It needs Play's proprietary library and
  suits prompts the app shows by itself; "Rate QVoice" in About links to
  the Play page, as Google advises for a button.
- **Dynamic (wallpaper) colours by default.** The indigo is the brand and
  matches the icon and the store graphics; a "match wallpaper" option can
  come later if users ask.
- **A "What's new" pop-up or an onboarding carousel.** The setup card is
  the whole first-run guide; Play's release notes say what's new.
- **Voice cloning, multi-speaker narration, a local HTTP API, importing
  arbitrary models, Android Auto:** complexity without a matching gain for
  QVoice's users (roadmap).
- **More one-off reading rules** (dates, units, amounts) before real
  sentences show they're needed.

## Open with the owner

- **Tamil listeners for R6:** the owner, plus whoever he finds.
- **Store listing translations:** only in languages QVoice has a fast voice
  for (earlier decision); Tamil after R7.

## Parked (reachable later, not forgotten)

- **Stop can't interrupt a sentence.** sherpa-onnx offers no cancel inside a
  generate call, so a Stop (or a voice switch) waits for the chunk being
  generated — up to ~4 s for a 150-character sentence with the built-in voice
  on the M31, ~2 s with Piper. ONNX Runtime has a terminate flag
  (RunOptions) that sherpa-onnx doesn't expose; revisit if upstream adds it.
- **The pause after a very short first sentence** ("Hello!" then a longer
  clause) remains with voices near real time (~0.5 s expected with the
  built-in voice on the M31). Holding playback until the second chunk is
  ready would remove it at the cost of later first audio — wrong for screen
  readers, maybe right for read-aloud (slice 9).
- If DownloadManager stalls big downloads under Android 16's job quotas,
  switch to a user-initiated data transfer job with our own HTTP code.
- Kokoro Japanese needs a Japanese G2P that sherpa-onnx doesn't have
  (espeak-ng can't read kanji); Supertonic covers Japanese meanwhile.
- Separate `:tts` process for crash isolation between UI and engine — only if
  field reports show native crashes; costs multi-process settings handling.
- **Keeping up at high rates.** The automatic default voice is chosen for
  keeping up at normal speed; at rate R a voice needs to generate R/1.5
  times faster than real time (D-041). Make the choice rate-aware if fast
  listeners report pauses.
- **Speed per thread count.** Measured speeds are kept per voice, not per
  CPU-thread setting; after a thread change the smoothing takes a few
  utterances to settle. Fine while the setting is rarely touched.
- The Compose compiler plugin's code generation isn't run in the authoring
  sandbox (it needs the real Compose runtime from Google Maven); type and
  composable checks are (verify.sh step 4).
- NNAPI / XNNPACK execution providers: the sherpa-onnx build contains NNAPI
  code, but TTS models have dynamic shapes, which NNAPI handles poorly, and a
  driver crash would take the engine down. Try only if CPU speed proves
  insufficient on common phones.

### Added in slice 33

- **The online catalogue** (D-060): frozen until about 15 packs.
- **A sherpa-onnx-native Indic Tiny** (review A-T5). Combining the encoder,
  durations and 4 decoder steps into one Matcha-style graph would drop the
  second ONNX Runtime. Try it only if keeping the Java layer in step with sherpa-onnx
  upgrades becomes a problem.
- **Kuyil 5M** (Zhagaram Labs), a tiny and very fast Tamil model, CC BY 4.0
  weights. But its training data (IIT Madras IndicTTS) says "all rights
  reserved", so it's usable only with IIT Madras's written permission.

## Done

- **Slices 1–24** (1.0.0 on Play is slice 20; 21–24 ship in 1.1.0):
  `../CHANGELOG.md`.
- **Slices 25A–32A** (ChatGPT): see the 1.1.0 entry in the CHANGELOG.
- **Private Tamil research 32B1–32B3A4W** (ChatGPT): `research/README.md`.
- **Slice 33:** the review, a tidier voice library, version 1.1.0
  (versionCode 3), docs rewritten.
