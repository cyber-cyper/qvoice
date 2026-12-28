# Changelog

Release notes per Play version, newest first. Version numbers: one
versionCode per Play upload, on the owner's go-ahead, with the versionName's
last number (D-037). versionCode 1 (1.0.0) was the first upload, to closed
testing on 6 October 2026, built from slice 20. Debug builds show the slice
after the version ("1.1.0-slice33").

The detailed notes ChatGPT wrote for each of slices 25A–32B3A4W (test counts,
owner build logs, limitations) are in commit `8027f6b` and on the branch
`research/tamil-32B3A4W`, in this file and in `docs/TESTING.md`.

## 1.6.0 (versionCode 9), in progress — slice 70, a fast Arabic voice

Needs release `voices-7` published first (one archive, built by the workflow "Arabic
voice", run 52319866884).

- **A fast Arabic voice** (Piper, a man's voice, 64 MB). Until now Arabic had only
  Supertonic, which cheaper phones can't keep up with. A small model in the same download
  adds the short vowels Arabic is written without (D-080).
- Vowel marks already in a text are respected.

## 1.5.0 (versionCode 8), ready to upload — slices 68 and 69, fast voices for the big languages, natural ones for nine more

`voices-6` published by the owner on 28 Dec 2026 (35 archives: 32 built by the workflow
"Piper voices", run 51946526701, and 3 by "Rule voices", run 52297845816). "Device
check" passed the same day (run 52299395321): Spanish, Persian and Xhosa downloaded,
installed and spoken in the shrunk build.

- **Fast voices for 19 languages** that had only Supertonic (and Kokoro), which
  most cheaper phones can't keep up with: Spanish, French, German, Italian,
  Portuguese (Brazil), Russian, Ukrainian, Polish, Dutch (and Flemish), Czech,
  Slovak, Hungarian, Romanian, Bulgarian, Greek, Finnish, Estonian, Swedish and
  Vietnamese. About 60 MB each and, by our measurements, about four times as fast
  as Supertonic (D-078).
- **Natural voices for 6 more languages** that had only a robotic Basic voice:
  Persian, Norwegian, Sinhala, Basque, Welsh and Tatar.
- **Xhosa and Sesotho, new to QVoice, and a natural voice for Setswana** (slice 69,
  D-079), two or three female voices each, 73 MB a language. They read numbers, rand
  amounts, dates and times in words.
- QVoice speaks 127 languages, 75 of them with natural voices (1.4.0: 125 and 66).
- They are Piper voices, retrained by the Piper project in late 2026 on recordings
  that allow commercial use; the Persian one is by Ali Fathi. All are about equally loud.
- With a language picked in the library, voices the phone keeps up with come first.

## 1.4.0 (versionCode 7) — slice 67, the reader recognises the language of a text

Bundle uploaded to Play Console by the owner on 26 Dec 2026; roll-out not reported
yet. It is the next version after 1.2.0 on Play and contains everything under 1.3.0
below. Built from commit `b07e371` (pull request 10).

- **Texts in Latin letters are read by a voice of their language** (D-077). On a
  phone set to English, the reader read Spanish, Swahili or Indonesian with an
  English voice. It now asks Android's own language detection (Android 10 and
  later; on the phone, nothing downloaded) and uses the installed voice for it.
- **No voice for it yet?** A line above the controls says which language it looks
  like, with a button that opens the library there. Reading goes on meanwhile.
- **"Language of this text"** in the reader's voice dialog, for when the guess is
  wrong or the phone is older: Automatic, or any installed language that can read
  the paragraph. It holds for that text, also after a restart, and is heard at once.
- "Save as audio" uses the same language.
- A phone set to Indonesian or Hebrew gets its own voice first in the reader
  (Android calls these languages "in" and "iw"; the reader didn't know that).

## 1.3.0 (versionCode 6), released as part of 1.4.0 — slices 65 and 66, 21 more languages with natural voices

Slice 65: pull request 8, merged 26 Dec 2026. `voices-5` published by the owner on
25 Dec 2026. "Device check" passed the same day (run 51767838368): Urdu, Swahili
and Afrikaans downloaded, installed and spoken in the shrunk build. The owner
listened to Urdu, Hindi and Tamil on his phone on 26 Dec 2026: all sound right.

- QVoice now speaks 125 languages, 66 of them with natural voices (1.2.0:
  110 and 45).
- **New in the library:** Urdu, Swahili, Hausa, Yoruba, Igbo, Oromo, Nepali,
  Lingala, Shona, Chichewa, Chhattisgarhi, Twi, Haitian Creole, Luganda,
  Central Kurdish, Hiligaynon, Kikuyu, Ewe, Dholuo and Northern Ndebele
  (about 47 MB each) and Afrikaans (80 MB). The first 20 carry the Preview
  line, like the Indian voices.
- They come from OpenBibleTTS (McGill University and Mila, 2026; CC BY-SA 4.0),
  converted for phones: a new voice family, EveryVoice (D-074).
- **Numbers, money, percent, dates and times** are read in each of these
  languages. The number words follow Google's UniNum, the Unicode CLDR and the
  voices' own training text.
- **Urdu script** (D-075): the voice learned Devanagari, so QVoice rewrites
  Urdu first, short vowels included: 33,000 words from a list, the rest by
  rules. Rare words and names can come out with a wrong vowel.
- Nepali, Chhattisgarhi and Urdu say English words with Hindi's spelling of them.
- Sentences end at "؟" and "۔" too, for every voice.
- **Text in another writing is no longer spelled out** (slice 66, D-076; found by
  the owner: Speak on Home read Urdu as "Arabic alef, Arabic lam…"). If an
  installed voice reads the writing, it speaks, also when an app asked for
  English, as apps on phones set to English do for Hindi or Tamil text. If none
  does, Home says which language it looks like and opens the library there; the
  reader's "Voices" button now opens the library at the language too.
- With voices for several languages of one script (Urdu, Arabic and Kurdish;
  Hindi, Marathi and Nepali; Russian and Ukrainian), the reader picks the one the
  text is in, not the first by alphabet. Chinese characters with kana are Japanese.
- Amharic, Cherokee, Tatar, Bashkir and other Basic voices are found for texts in
  their own writing (their scripts weren't known to the reader).
- About lists whose number names and word frequencies these are; the licence
  screen shows CC BY-SA 4.0.

## 1.2.0 (versionCode 5), in progress

Slices 37–62 below, with their versions set: 1.2.0, versionCode 5 (1.1.1,
the Kokoro hotfix, is 4). Bundle uploaded to Play Console by the owner on
24 Dec 2026; roll-out not reported yet.

## After 1.2.0 — slice 64, RinisoSpeech never waits long for an engine (branch `rs-device-check`)

QVoice itself is unchanged; this too is the sister apps' speech client.

- **Fixed:** slice 63 covered an engine that freezes while it speaks. One that
  was *already* frozen when asked still held the app: Android's calls to
  choose a language and voice, hand over a text or list the voices wait for the
  engine without a limit, and they were made on the main thread. Each engine
  now has its own thread for them, in order; the main thread waits half a
  second at most for an answer and otherwise handles it when it comes.
- The alarm's `startTimeoutMs` and the watchdog count from before the engine is
  asked anything, so both also work when it never answers.
- An engine that wakes up after its text was given up doesn't say it a second
  time, and doesn't write a file nobody waits for.
- `voices()` and `canSpeak()` count an engine that hasn't answered within 5 s
  as having no voice.
- 8 more client tests (47). "Device check" now also freezes QVoice before a
  text and before an alarm.
- "Device check" waits for the end of an install. Android once stopped the
  install job after 0.7 s (1 of about 30 installs); QVoice installed the voice
  later by itself, as intended, but the check had already called it a failure.

## After 1.2.0 — slice 63, RinisoSpeech 1.1.2 against the real QVoice (branch `rs-device-check`)

QVoice itself is unchanged; this is the sister apps' speech client.

- "Device check" now speaks with RinisoSpeech too, while QVoice is busy with
  another app's text, crashes, or freezes. Busy and crashed passed at once.
- **Fixed:** with QVoice's process frozen, the watchdog's own "stop" call
  never came back, so the app hung with it and nothing was said. The client
  now waits half a second at most for each stop or shutdown call, then goes on
  to the phone's own engine.

## Unreleased — slice 62, the release-type build speaks on an emulator (branch `l1-indic-languages`)

A new GitHub workflow, "Device check", installs `releaseCheck` on an Android
14 emulator, adds voices through the library screen (downloaded from
QVoice's own releases), and has another app speak with them. The app itself
is unchanged.

- **First full run, 24 Dec 2026, all passed:** Tamil, Hindi and Indian
  English (Indic Tiny), Raya (Piper, from `voices-4`), Urdu (Basic) and the
  built-in voice, in the build R8 shrinks, no crash.
- A speech recogniser wrote down the English and the Hindi correctly;
  its Tamil and Kazakh were cut short, and it can't judge how a voice sounds.
- The same run also types a pronunciation correction and hears it from
  another app, saves a text as audio right after cancelling one (one whole
  file, nothing left of the first), and reads the credit line in an Indian
  voice's licence dialog. All passed, 24 Dec 2026.
- `voices-4` is published (owner, 24 Dec 2026); all 24 downloads of the
  catalogue were fetched from their public addresses and match.

## Unreleased — slice 61, RinisoSpeech 1.1.2 gets a watchdog (branch `l1-indic-languages`)

Nothing in QVoice itself changed; this is the speech client the sister apps
copy (`integration/`).

- An engine that accepts a text and then stops answering no longer holds up
  everything behind it: after a minute (plus the time the text could need)
  the phone's own engine speaks it (`QVOICE_STALLED`).
- An alarm is spoken by the phone's engine even when QVoice can't be stopped;
  before, it ended with an error, silently.
- The facts for app chats know 1.2.0's Indian, Indian English and Basic
  voices. The client's tests (37) now run on every push.

## Unreleased — slice 60, a release build for the phone (branch `l1-indic-languages`)

- New build type `releaseCheck`: what Play gets (R8, no debug code), but
  installable over "QVoice debug" with its voices kept. The Indian and Basic
  voices had never run in a shrunk build on a phone. About shows
  "1.2.0-slice60-release". The app itself is unchanged.

## Unreleased — slice 59, fixes from the review before 1.2.0 (branch `l1-indic-languages`)

All code since 1.1.0 was read again. Fixed:

- **Amounts in Indian-language text:** "₹1.5 लाख" was read "one rupee fifty
  paise lakh"; it and "₹500 கோடி" now say the scale, then the rupees.
- "10:30 PM" lost its PM in the ten languages without clock words; it is
  spelled now. "5 km" and the like say the unit in full. A mobile number
  written "98765 43210" is read digit by digit.
- **Save as audio:** cancelling while the file was being copied left it
  behind; starting again right after a cancel could lose the new export's
  files; Kokoro on an older phone at slow speed could run out of time and
  fail.
- **Pronunciation → Listen** for "All languages" used the language of the
  previous Listen; now the phone's.
- An English word stayed silent until the voice was reloaded if eSpeak NG's
  data couldn't be unpacked the first time (storage full).

Also checked: every text pattern compiles in ICU, the regular-expression
engine Android uses (the unit tests run on Java's).

## Unreleased — slice 58, all voice downloads from QVoice's own releases (branch `l1-indic-languages`)

Catalogue version 8. Kokoro, Supertonic and the Piper voices download from
QVoice's release `voices-4` instead of sherpa-onnx's, so a file changed
there can't break them again (D-073). Same files; installed voices are
untouched and get no update offer.

## Unreleased — slice 57, Indian English in the library (branch `l1-indic-languages`)

Catalogue version 7.

- **Indian English** (Indic Tiny), a female and a male voice, 86 MB, from
  QVoice's release `voices-3` (published 24 Dec 2026; archive and every file
  checked). Once downloaded, it is the automatic English voice on phones set
  to English (India), unless the user has chosen another.
- "QVoice", "QTune" and the like are said "cue Voice" by the Indian English
  voice and by the Indian-language ones; before, "kvoice".

## Unreleased — slice 56, packing the Indian English voice (branch `l1-indic-languages`)

An English voice with an Indian accent, from the same family as the Indian
languages: female and male, about 86 MB. This slice has its text rules and
its packing; it joins the library once the owner has published `voices-3`.

- `EnglishText` reads figures the Indian way ("₹1,50,000", "12 crore"),
  dates day first, initials by letter, phone numbers and codes by digit.
- `Build-IndicTinyArchives.ps1 -Languages en` packs it; notes for the
  release in `tools/packs/RELEASE-voices-3.md`.

## Unreleased — slice 55, English words in the Indian voices (branch `l1-indic-languages`)

Roadmap R8, the way the owner chose on 24 Dec 2026: the same voice, not an
English one.

- All eleven Indian languages now **say English words** inside their text,
  which were skipped before (except Tamil's short list). eSpeak NG gives the
  pronunciation, `EnglishInScript` writes it in the language's script the
  way India says it ("doctor" → "डॉक्टर"), and the voice reads that.
- Capitals: "SBI", "OTP", "UPSC" letter by letter in every language;
  "NASA", "SIM", "NEWS" as words. Tamil keeps its own list and letter names.
- Limit: Hindi or Tamil typed in Latin letters ("namaste") is read by
  English rules, so it is a guess.
- Checked by round trip (voice → Whisper) in Hindi, Tamil, Telugu, Kannada,
  Malayalam and Bengali; Tamil's p sounds like b in "password" and "police",
  as Tamil script has one letter for both.

## Unreleased — slice 54, Tamil in the library (branch `l1-indic-languages`)

Roadmap R7, done: catalogue version 6.

- **Tamil** (Indic Tiny), a female and a male voice, 86 MB, from QVoice's
  release `voices-2` (published 24 Dec 2026; archive and every file checked
  against their checksums). Tamil no longer gets a Basic voice.
- For the sister apps: RinisoSpeech's Automatic mode uses QVoice for Tamil
  on phones where the user has downloaded this voice, and only there.

## Unreleased — slice 53, packing Tamil for QVoice's release `voices-2` (branch `l1-indic-languages`)

Roadmap R7, first part. Nothing changes in the app yet.

- `tools\packs\Build-IndicTinyArchives.ps1 -Languages ta` now packs Tamil
  like the other ten: `pins.json` for Tamil comes from the publisher's
  manifest at the revision the Tamil research used (its three model files
  match the research's pins), and Tamil's own `indic-tiny.json` and
  `qvoice-voice.json` stay as they were.
- `tools/packs/RELEASE-voices-2.md`: the release text and credits. Tamil
  gets its own release so `voices-1` stays exactly as published.
- Next: the catalogue entry, measured from the published archive.

## Unreleased — slice 52, the Indian voices in release builds (branch `l1-indic-languages`)

Owner's decision, 24 Dec 2026: no holding back.

- Release builds now offer the ten Indian voices (Hindi, Bengali, Marathi,
  Telugu, Gujarati, Kannada, Odia, Malayalam, Punjabi, Assamese), as debug
  builds already did; Tamil is released too and joins the library once its
  pack is in QVoice's release (next slice). Their cards keep the Preview
  line asking native speakers to report wrong words.
- So those languages no longer get a Basic voice in release builds either:
  each has its own.
- Help's "QVoice doesn't read my language" names the Indian languages.

## Unreleased — slice 51, no speed line on Basic voices (branch `l1-indic-languages`)

From the owner's check of slices 45–50 (Marathi, Salka and Urdu Basic
installed from the main profile): a Basic voice's card said "Expected to
be fast on this phone about 169.9x real time". eSpeak NG is instant on any
phone, so its card shows no speed line at all.

## Unreleased — slice 50, an honest message when Android's download service fails (branch `l1-indic-languages`)

Found in the owner's slice 45–49 check: every download failed with "Check
your connection", but the connection was fine. QVoice debug was running in
the phone's second profile (user 95, a dual-app copy), where Android's
download service can't find the app that asked and fails each download at
once (a NullPointerException in the service, before any traffic).

- That failure (DownloadManager's ERROR_UNKNOWN) now says so: "Android's
  download service couldn't start this download. If this copy of QVoice is
  a dual app or in Secure Folder, open QVoice from your main profile
  instead…". Network failures keep the old message.
- Every failed download now logs DownloadManager's reason (tag
  QVoice.Library), so the next odd failure can be read from the log.

## Unreleased — slice 49, finding the Basic voices (branch `l1-indic-languages`)

Roadmap L5, last part (D-070).

- Under the full voice list, a line saying how many more languages have a
  Basic voice ("…robotic, but nothing to download. Pick a language above to
  add one."). The "showing N of M" count no longer counts them as hidden
  by a filter.
- Help › "QVoice doesn't read my language" now explains Basic voices.

## Unreleased — slice 48, Basic voices for about 75 more languages (branch `l1-indic-languages`)

Roadmap L5, second part (D-070).

- **Basic voices:** a robotic but understandable voice for every language
  no other QVoice voice speaks: Urdu, Persian, Swahili, Nepali, Sinhala,
  Burmese, Amharic, Thai, Hebrew, Malay, Cantonese, Welsh, Irish, Basque
  and many more, and, in release builds until their own voices pass their
  Preview check, Bengali, Marathi, Telugu and the other Indian languages,
  Tamil included. Nothing to download: pick the language in Voices, tap
  **Add**, and it speaks at once, in every app.
- Opt-in, language by language, so no app is switched to a robotic voice
  the user didn't ask for (QTune: Tamil Wisdom keeps Google's Tamil unless
  you add Basic Tamil). The full voice list leaves Basic voices out until
  you pick a language or search; added ones show under "On this phone" and
  delete like any voice.
- Greetings for the Preview and Android's "Play" button in 44 more
  languages.
- Hebrew, Indonesian and Norwegian requests in Android's old language codes
  ("iw", "in", "no") now find their voices.

## Unreleased — slice 47, eSpeak NG's synthesizer inside QVoice (branch `l1-indic-languages`)

Roadmap L5, first part (D-070; owner's choice, 23 Dec 2026). Groundwork for
"Basic" voices in about 90 more languages; nothing new to hear yet.

- QVoice now builds its own small native library, `libqvoice-espeak.so`,
  from eSpeak NG's source (vendored unchanged; the same version as the
  eSpeak NG data the app already carries). It adds about 0.5 MB per ABI.
- Debug builds show a check line under the version on the About screen:
  whether the library loads, reads its data and speaks on this phone.
- The first build on a machine installs Android's NDK and CMake (Gradle
  does it; about 1 GB, once).

## Unreleased — slice 46, Icelandic (branch `l1-indic-languages`)

Roadmap L3: catalogue version 5.

- **Icelandic:** Salka (female) and Steinn (male), Piper voices trained
  from scratch on Reykjavík University's Talrómur recordings; 67 MB each,
  fast enough for any phone. Licence checked at the source: CC BY 4.0 for
  the recordings and for the Piper models trained on them (CLARIN-IS).
  The other two Talrómur voices, Búi and Ugla, were clearly weaker in the
  speech-recognition round trip and are left out.
- Urdu stays out: its only Piper voice (Fasih) was fine-tuned from the
  Hindi Rohan voice, itself fine-tuned from "lessac", whose recordings are
  licensed for research only.
- An Icelandic sample sentence for the Preview and Android's "Play" button.

## Unreleased — slice 45, ten Indian voices in the library (branch `l1-indic-languages`)

Roadmap L2, third part (D-069): catalogue version 4. Debug builds list the
voices for download now; release builds list each language only after its
Preview check (none yet).

- **Hindi, Bengali, Marathi, Telugu, Gujarati, Kannada, Odia, Malayalam,
  Punjabi and Assamese** in the voice library, each a female and a male
  voice: 86 MB to download (91 MB installed), from QVoice's own GitHub
  release `voices-1` (published 23 Dec 2026). Sizes and checksums were
  measured from the published files; each archive's `indic-tiny.json` is
  checked byte-identical to the one in `tools/packs/`.
- Named like the other voices, language first: "Hindi (Indic Tiny)" (was
  "Indic Tiny Hindi (trial)"; the Preview line says what "trial" did). Their
  licence is now plain "CC BY 4.0", so the card's Licence button opens its
  text; before, the long combined name matched no licence text.
- **The Licence dialog shows the credit line and source link** above the
  licence text, for every voice. CC BY 4.0 (the Indian and Kazakh voices)
  asks for the creators to be credited with the material; until now the
  holder only appeared in the catalogue.
- Speed: one hint for all ten (1.6x the built-in voice), from a sandbox run
  of the Hindi voice against Piper LJ. On a slow phone that makes the
  Indian voice the automatic Hindi default over Supertonic, which doesn't
  keep up there; with unknown speed, Supertonic's higher quality label
  still wins.
- Tests: the Indian entries are exactly their pack manifests, come from
  `voices-1`, and credit the model's author and the recordings; Tamil stays
  out until its blind test (R6/R7); the sherpa-onnx config test skips the
  family it doesn't run.

## Unreleased — slice 44, the app side of public Indian voices (branch `l1-indic-languages`)

Roadmap L2, second part (D-069). Visible only in debug builds for now.

- One switch decides which voices a build lists, installed or downloadable
  (`VoiceRelease`): Indian voices appear in release builds language by
  language, as each passes its Preview check (none yet); debug builds list
  them all. Before, the switch was the whole Indic Tiny family at once.
- Indian voices' cards say **Preview: native speakers are still checking
  this voice**, and point to About › Send feedback.
- The catalogue may now point at QVoice's own release (`voices-1`, `voices-2`
  …) besides sherpa-onnx's; the strict remote schema accepts exactly those
  and the Indic Tiny file layout.
- Tests: the switch on the real pack manifests; the new download origin and
  look-alike URLs it must refuse.

## Unreleased — slice 43, packing the Indian voices for QVoice's own release (branch `l1-indic-languages`)

Roadmap L2, first part (D-069). Nothing changes in the app yet.

- `tools\packs\Build-IndicTinyArchives.ps1` packs the ten Indian voices on
  the owner's PC (from the files the install script already downloaded,
  each checked against its pin) into one archive per language, checks each
  archive's file list, and writes SHA256SUMS.txt. Dry-run tested with
  stand-in files.
- `tools/packs/RELEASE-voices-1.md`: the release description, with every
  model's revision and the credits CC BY 4.0 asks for.
- Install-IndicTiny.ps1 and the new script share their download-and-check
  code (`IndicTinyFiles.ps1`).
- SYSPIN (the Marathi male and Kannada female voices' recordings) checked:
  CC BY 4.0, open to organisations.

## Unreleased — slice 42, a language picker for 45+ languages (branch `l1-indic-languages`)

Roadmap L4. On top of slice 41.

- Voices › the language button opens a picker laid out like Android's own
  language settings: a search box, **Suggested** (your phone's languages, in
  the order set in Settings), then **All languages** A–Z.
- Each language shows in its own script with its name in your language
  beside it ("हिन्दी · Hindi", "Қазақ · Kazakh") and how many voice packs
  speak it. Search finds a language by its name in English, in your
  language, in its own script, or by code ("hi").
- Tests: the picker's grouping, names, counts and search.

## Unreleased — slice 41, Kazakh and Catalan voices; Kokoro downloads fixed (branch `l1-indic-languages`)

Roadmap L3. On top of slice 40.

- **Kokoro downloads work again.** sherpa-onnx re-uploaded the Kokoro archive
  on 26 Oct 2026 (now 349,886,476 bytes), so the checksum QVoice pinned on
  6 Oct no longer matched and every Kokoro download failed after the full
  350 MB. The catalogue pins the current archive (same files, same installed
  size). Also prepared alone for main as 1.1.1.
- New in Voices: **Kazakh** (Piper, six voices: Raya, F1, F2, F3, Iseke, M2;
  needs a recent phone), **Raya, fast** (one small Kazakh voice for any
  phone) and **Pau** (Catalan, small and fast). Each checked for licence
  (recordings CC BY 4.0 and CC BY-SA 3.0 ES, commercial use allowed),
  intelligibility (Whisper round trip) and pitch (docs/CATALOGUE.md).
- Greetings for Kazakh and Catalan in the voice preview and the phone's TTS
  settings "Play".
- The catalogue is version 3. The remote-catalogue tests now count versions
  relative to the bundled catalogue, so adding voices doesn't break them.

## Unreleased — slice 40, ten more Indian voices for testing (branch `l1-indic-languages`)

Roadmap L1 (D-068). On top of slices 37–39. Debug builds only, like Tamil.

- **Hindi, Bengali, Marathi, Telugu, Gujarati, Kannada, Odia, Malayalam,
  Punjabi and Assamese** Indic Tiny voices (female and male each) can be put
  on the phone with `tools\packs\Install-IndicTiny.ps1 -Languages hi,bn,…`:
  it downloads each model at a pinned revision, checks every file, and
  installs it into QVoice debug. The 54 MB vocoder is the same file for all
  of them and is downloaded once.
- These voices read **numbers, years, decimals, ₹ amounts, percentages and
  dates** in words, the way the publisher's own reader (and so the models'
  training text) says them; Hindi, Bengali and Marathi say 1947 "nineteen
  hundred forty-seven".
- Digits written in any Indian script ("२५", "২৫", "௨௫") are read like "25".
- A clock time reads as two numbers ("10:30" → "ten thirty") until clock
  words come with native help; English words are skipped for now (R8).
- A zero-width joiner or a nukta a model has no character for is dropped
  instead of splitting the word.
- Tamil is unchanged (all its tests pass as before).
- About › licences now credits the MIT number-word code these voices and
  the Tamil voice use (Indic Tiny TTS by Sulabh Katiyar; AI4Bharat
  indic_numtowords). It was missing for Tamil.
- Tests: the number reader against the publisher's output (every number up
  to 99,999 in all ten languages, plus 3,000 larger ones), sentences, and a
  check that every word QVoice adds is in its language's model.

## Unreleased — slice 39, "Save as audio" (branch `r11-save-audio`)

Roadmap R11 (D-067). On top of slices 37–38.

- Reader → ⋮ → **Save as audio**: pick where to save (the name is the
  text's first words), and QVoice makes one M4A file of the whole text, each
  paragraph in its own language's voice, at the reader's speed, with your
  pronunciation corrections. A short pause separates paragraphs.
- Progress with "Paragraph 3 of 12 · about 2 minutes left", and Cancel
  (which removes the half-made file). Reading pauses while it saves; the
  screen stays on until it's done.
- When it's done: the file's name, how many paragraphs were left out for
  want of a voice (if any), and **Share**.
- Clear messages when no voice reads the text, the engine stops, the phone
  can't make the file, or the chosen folder can't be written.
- New Help question: "Can I save the text as an audio file?"
- Tests: file names, time left, resampling, WAV reading, and the export's
  sequencing (pauses, voices at other rates, the retry, failures, Cancel)
  with a fake engine and encoder.

## Unreleased — slice 38, the Pronunciation screen (branch `r9-pronunciation`)

Roadmap R9, second half (D-066).

- New Pronunciation screen, opened from a Home card ("Fix how a word is
  said") or from Help: type the word as written and how it should sound, tap
  Listen to hear it with QVoice, then Save. Optional: limit it to one
  language (shown when more than one language is installed), and "Only when
  the capital letters match" for short forms that clash with ordinary words.
- Saved corrections are listed with Listen (says the word as written, so you
  hear exactly what apps will hear) and Delete.
- Saving and deleting run off the main thread; the list stays on the phone,
  outside cloud backups.
- New Help question: "QVoice says a name or word wrong. How do I fix it?"

## Unreleased — slice 37, pronunciation corrections in the engine (branch `r9-pronunciation`)

Roadmap R9, first half (D-066). No screen yet (slice 38), so nothing changes
for users until then.

- `Pronunciation` entries (word, say-as, optional language, match case) and
  `RewrittenText`: whole-word, case-insensitive, longest first, Indic-aware
  word boundaries; ranges mapped back to the client's text.
- `PronunciationStore`: JSON in noBackupFilesDir, atomic saves, in-memory
  snapshot, 500 entries at most, bad entries dropped.
- `QVoiceTtsService` speaks the corrected text and maps rangeStart back.
- Tests: matching (whole words, case, multi-word, language, Tamil vowel
  signs), range mapping, store round trip, validation, damaged files.
- Debug suffix -slice37.

## 1.1.1 (versionCode 4) — Kokoro downloads fixed

- **Kokoro downloads work again.** sherpa-onnx re-uploaded the Kokoro archive
  on 26 Oct 2026 (now 349,886,476 bytes instead of 349,906,910), so the
  checksum QVoice pinned on 6 Oct no longer matched: every Kokoro download
  failed at the check, after the whole 350 MB. The catalogue now pins the
  current archive. Checked: it is intact, has every file Kokoro needs, its
  eSpeak NG data is identical to QVoice's shared copy, and it installs to the
  same size as before (repacked, same content). No other voice changed.
- The catalogue keeps version 2: only a pin changed, no voice was added or
  removed, and the remote-catalogue code that versions are for is frozen
  (D-060). The next catalogue with new voices is version 3.
- Tests: the remote-catalogue tests read the catalogue's version, size and
  checksum instead of typing them, so a renewed pin can't break them.

## Unreleased — slice 36, the blind listening test (branch `r4-tamil-engine`)

Roadmap R6, the tool (D-065). Debug builds only.

- **Slices 34 and 35 passed on the M31** (owner, 16 Dec 2026): build,
  tests, install, the Tamil pack installed and checked on the phone, Tamil
  speaking.
- A "QVoice listening test" icon (debug builds only):
  - records QVoice's Tamil voice and Google's (or another installed engine's)
    reading the same 20 sentences (10 Thirukkural couplets, checked
    word for word against the source, and 10 everyday sentences; editable);
  - each listener hears every sentence as A and B in their own random order,
    at matched loudness, chooses the better one or "Same", and marks
    mispronunciations;
  - the report, shared as text, says which was which only after the
    listener finishes.
- The pack script leaves the Tamil files owner-only (they arrived
  rw-rw-rw- from adb).
- Debug suffix -slice36.

## Unreleased — slice 35, Tamil text the way people write it (branch `r4-tamil-engine`)

Roadmap R5 (D-064). Debug builds only, like slice 34.

- Dates: "20/12/2026", "20-12-2026", "20.12.2026" (day first) and
  "2026-12-20" → "இருபது டிசம்பர் இரண்டாயிரத்து இருபத்து ஆறு".
- Times: "10:30 மணிக்கு" or "10.30 மணிக்கு" → "பத்து முப்பது மணிக்கு";
  "6:45 AM" → "காலை ஆறு மணி நாற்பத்து ஐந்து நிமிடம்"; 24-hour "18:30" as
  the research said it.
- Units after a number (the research's 16, e.g. "12.5 km", "2 L",
  "-5 °C" → "மைனஸ் ஐந்து டிகிரி செல்சியஸ்"); "Rs." and "INR" read as ₹.
- English: 86 everyday loanwords in Tamil spelling, any case, with plurals
  ("Bank Meetings" → "பேங்க் மீட்டிங்"); capitals spelled ("SBI", "OTP",
  "U.P.S.C.", "4G"); a Tamil ending after a hyphen stays attached
  ("SBI-யில்"); other English words skipped until R8.
- Codes digit by digit: "OTP 482913", "PIN: 1234", and numbers with a
  leading zero ("044…"). Other numbers stay numbers, as the publisher's
  normaliser reads them.
- Tests: all 1,330 Thirukkural couplets keep every Tamil letter; 15
  everyday sentences keep theirs and speak their numbers; the research's
  verified calendar, measurement, abbreviation and loanword sentences give
  the same text; every loanword, letter name, unit and month uses only the
  model's characters; 3,000 random texts never fail.

## Unreleased — slice 34, Tamil inside the engine (branch `r4-tamil-engine`)

Roadmap R4. Debug builds only until the blind listening test (R6); release
builds are unchanged in behaviour (D-063).

- **Indic Tiny voices** (`VoiceFamily.INDIC_TINY`): the Tamil model from the
  research (CC BY 4.0, female and male, 24 kHz) runs as an ordinary QVoice
  voice, through the TTS service, the reader, previews and the sister apps.
  Ported from the research's device-verified pipeline with three changes:
  the three ONNX sessions load once instead of per request; audio goes out
  chunk by chunk with ranges instead of after the whole text; and the text
  step never refuses text (review A-T1): characters the model lacks are
  skipped, numbers (plain, grouped, decimals, ₹, %) are read as Tamil words.
- **ONNX Runtime's Java layer** (D-062), fetched and hash-checked by
  `tools/get-binaries.ps1`; its native core is sherpa-onnx's own, checked
  byte-identical on all three ABIs (the research had checked arm64 only).
- `tools/packs/Install-IndicTinyTamil.ps1` builds the Tamil pack from the
  research snapshot and installs it into the debug app over USB, checking
  every file on both sides.
- Tests: Tamil number words against the publisher's output for 0..9,999
  and 30,954 larger values, 71 reference sentences, 2,000 random texts that
  must never fail, the inverse STFT against a forward STFT, the pipeline
  with stand-in graphs, the pack's manifest, preflight and debug-only
  listing.
- `versionNameSuffix` -slice34 (debug only); version 1.1.0 / versionCode 3
  unchanged.

## 1.1.0 — on Play (versionCode 3, slice 33) — built 2026-12-15, uploaded 2026-12-18

Everything since 1.0.0, the version on Play. Slices 21–24 by Claude, 25A–32A
by ChatGPT, 33 by Claude after an independent review
(`docs/REVIEW-2026-12.md`). Tested by the owner's builds and installs on the
Galaxy M31 and by GitHub's build of every push; the behaviour checks are the
1.1.0 acceptance list in `docs/TESTING.md`.

**For users**

- **Reading aloud:** sentence by sentence with the sentence marked, skip a
  sentence back or ahead, bigger or smaller text, "Preparing the voice…"
  while a voice loads (slices 22–24). Help inside the app, and a warning when
  the phone's battery settings would stop reading with the screen off
  (slice 21).
- **Read copied text** now asks before it reads the clipboard, from the app
  icon's shortcut and from a new **Quick Settings tile** (slices 25A, 29).
- **The voice library:** search, filter by language, by installed or not and
  by "fast on this phone", sort by name, size or speed (slice 31A). **Preview
  installed speakers** before choosing one (slice 31C1).
- **Safer downloads and installs:** a download is never lost or mixed up
  with another, an install that fails can be retried, replacing a voice can
  be undone if it fails half-way, and a damaged voice is detected instead of
  failing at speech time (slices 25B–25G).
- **Clearer setup on Home** (whether QVoice is the phone's preferred engine),
  better TalkBack labels, larger-text layouts and touch targets
  (slice 30A). The reader opens without blocking the screen while it loads
  the last text (slice 30B).

**For apps that use QVoice**

- Every request now ends with exactly one "done" or "error", including
  refusals and failures (slice 26A, D-057).
- Progress inside sentences: `onRangeStart` for each chunk, from the audio
  actually delivered (slices 28A–28B, D-058).
- "Open the voice library for language X" works: `ACTION_INSTALL_TTS_DATA`
  with `com.riniso.qvoice.extra.LANGUAGE` (slice 27).
- Sample texts for 12 Indian languages, ready for voices in them (slice 32A).

**Inside, not visible**

- A foundation for an online voice catalogue (signatures, cache, update
  rules), switched off and frozen (slices 31B1–31B4B2, D-060).
- RinisoSpeech 1.1.2 candidate in `integration/` (slice 26C): not for the
  sister apps yet (it needs a stall watchdog first; review A-C3).

**Slice 33 (Claude)**

- Version 1.1.0, versionCode 3.
- The voice library no longer shows a "Voice catalogue · Version 2 · online
  refresh is not available" card (it now appears only if the bundled list
  can't be read), nor "No verified pre-download sample" on every pack not
  yet installed.
- GitHub's build of the ChatGPT slices passed the unit tests, the debug
  build and the release build (R8), but failed the lint gate: the Quick
  Settings tile's Android 8–13 call (`startActivityAndCollapse(Intent)`,
  used only below Android 14) is an error-level lint check that doesn't see
  the version gate. Suppressed for that one function, with the reason.
- The private Tamil research moved off `main` to the branch
  `research/tamil-32B3A4W` (`docs/research/README.md`); the docs were
  rewritten as current references (CHANGELOG, BACKLOG, TESTING, ROADMAP, the
  review), and decisions D-057 to D-061 recorded.

**Play "What's new" (en-US, under 500 characters)**

> Big update:
> • Read aloud sentence by sentence, with the sentence marked, text size and skip by sentence
> • New Quick Settings tile: Read copied text (asks first)
> • Search, filter and sort voices; preview installed speakers
> • Safer, more reliable voice downloads
> • Clearer setup, Help screen and better TalkBack support
> • Works better with apps that follow along with the speech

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
