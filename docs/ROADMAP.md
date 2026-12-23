# QVoice roadmap

Written 15 December 2026 after the review in `REVIEW-2026-12.md`, and
approved by the owner the same day. It replaces the QVoice phases (Q1–Q6) of
`integration/07-ROADMAP.md`: Q1 is done (slices 27, 28), Q2 is frozen (D-060),
and Q3/Q6 become R4–R10 below. Status is kept up to date in `BACKLOG.md`.

Goal: **a free, private, offline speech engine that's clearly the best
choice for Indian users and the Riniso apps.** The route is to ship what's
already built, put Tamil into the real engine, and prove it beats Google
before investing more.

## Competitors: what matters for QVoice

Checked 15 December 2026, from published listings and documentation, not
hands-on tests.

| Competitor | What it has that QVoice lacks | Relevance |
|---|---|---|
| **Speech Services by Google** (preinstalled) | Tamil, Malayalam, Telugu, Kannada, Bengali, Marathi, Gujarati, Punjabi, Urdu; works offline once voice data is downloaded | **The real competitor for Indian languages.** Any QVoice Indian voice has to beat it in a blind test, or it adds nothing. |
| **Hear2Read** (CMU, free) | Offline Indian-language TTS engines aimed at blind users | An existing free niche; quality is the question. |
| **VoxSherpa TTS** (GPL, sherpa-onnx, the closest twin) | Importing your own models, multi-speaker scripts, WAV export; system engine; no Indian languages except Hindi | Model import and export are its draws. |
| **Cadenvox** (offline, system engine, Pro plan) | A pronunciation dictionary, word highlighting, M4B/M4A/WAV audiobook export, many document formats | Reader features; QRead's territory except the dictionary and export. |
| **@Voice Aloud Reader** | Pronunciation rules, PDF/EPUB, OCR, recording to file | Reader features; QRead's territory. |
| **Speechify, ElevenReader** | Cloud voices, document ingestion | Not offline generation; not like-for-like. |

**Where QVoice can stand apart** (no single item is unique; the
combination is):
1. **Natural offline voices for Indian languages that beat Google's,**
   proven by blind listening, not claimed.
2. **Mixed Tamil–English reading in one sentence,** the way people actually
   write ("Bank meeting நாளை 10 மணிக்கு"). Google's Tamil voice handles
   English words poorly. This is the strongest differentiator, and it lives
   in the engine.
3. **One pronunciation dictionary that works in every app,** TalkBack
   included. Cadenvox's and @Voice's dictionaries only work inside their
   own readers.
4. **Free, no ads, no account, GPL:** most offline neural readers are
   freemium.
5. **One engine across the Riniso apps,** so every voice improvement reaches
   all of them at once.

**Not worth building** (complexity without a matching user gain):
- PDF/EPUB/OCR, a document library, bookmarks: **QRead's job**;
- voice cloning;
- multi-speaker narration;
- a local HTTP API (the TTS API already serves every app);
- importing arbitrary models (support and security burden; maybe one day,
  as an advanced, unsupported option);
- Android Auto;
- more hand-written normalization cases before real failures show the need;
- activating the remote catalogue before there are about 15 packs;
- more test scaffolding for the private Tamil app.

## The sequence

Each step is one slice, one zip and one phone check, in this order.
Anything marked **(owner)** needs the owner, not an assistant.

| # | What | Why now | Exit check |
|---|---|---|---|
| **R0** | **Stop the private Tamil track.** Don't run W on the phone. | W tests a harness dictionary that gets rebuilt in the engine (R4/R6); 10 minutes of USB for nothing. | — |
| **R1** (owner, about 40 min) | **Acceptance pass of the canonical app (slices 25–32A) on the M31**, from a checklist I'll write. | About 2,500 lines of core changes are only build-and-install verified (A-C1). | Every item ticked, or the failures are pasted back. |
| **R2** (owner) | **Upload to Play** what passes R1, as **1.1.0 (versionCode 3)**: slices 21–33. A skipped versionCode 2 is harmless. | Users still have October's 1.0.0. Real users bring Android vitals and reviews: the evidence we've been missing. | Live in production. |
| **R3** | **Clean the repository.** Move `tools/indic`, the 56 `TAMIL-*` docs and the research logs into `research/`, outside the app build. CHANGELOG back to release notes, one current BACKLOG list. Commit to GitHub. | A readable single source of truth before the next big step (A-C4, A-C5). | The app's source tree is small again; nothing in the app build changed. |
| **R4** | **Tamil becomes a real QVoice voice family (`INDIC_TINY`)**, debug builds only. Move the adapter, DSP, token frontend and pack verifier into `engine/` and `voices/`. The vocabulary comes from the pack's config. All three ABIs (D-062). `LATENCY_HIGH`. The pack is pushed into the voices folder for testing. | A-T4: it plugs the working model into the path TalkBack, the reader and the sister apps already use. | On the phone: Tamil in Android's TTS settings ("Listen to an example"); the reader reads a Tamil text; TalkBack reads Tamil; QTune: Tamil Wisdom speaks a quote through QVoice. |
| **R5** | **A Tamil frontend that never fails.** Unknown characters become pauses; one general number reader; Latin words checked against a case-insensitive list, else spelled out; the dates, units and ₹ rules kept as extras. | A-T1: today, ordinary text gives silence. | 200 real sentences, with zero errors and zero silent requests (unit test), plus 10 spot-listened on the phone. |
| **R6** (owner and 2–3 native speakers) | **Blind A/B against Google Tamil**: 20 sentences from QTune: Tamil Wisdom, both voices, without saying which is which. I'll prepare the recordings and a score sheet. | A-T6: this decides whether Tamil is worth shipping at all. | Most listeners prefer QVoice on most sentences → continue. Otherwise park Tamil quality, keep Tamil on Google, and go straight to R9 for English. |
| **R7** | **Public Tamil:** the pack hosted in QVoice's GitHub release (hash-pinned), a bundled catalogue entry, attribution in NOTICE and the licences screen, and the speaker-consent check written up. Then a Play upload. | A-T8; Q3/Q6 of the old roadmap, achieved sooner. | Installs from the library on a clean phone; speaks offline in airplane mode. |
| **R8** | **Mixed Tamil–English in one request:** Latin spans go to an English voice; the audio is resampled to one rate and joined in one synthesis. | The main differentiator; QTune: Tamil Wisdom and LifeCue need it. | 50 mixed sentences, no lost words, ranges still correct. |
| **R9** | **The user's pronunciation dictionary, for all voices** ("say X as Y", with a preview), applied in the engine before chunking, so it works in every app. Stored on the phone in `noBackupFilesDir`. | Differentiator 3; cheap once R5 exists. | A correction made in QVoice is heard in TalkBack and in a sister app. |
| **R10** | **Malayalam, then Telugu,** from the same Indic Tiny collection: a new pack each, no new engine code. Each goes through its own licence check and blind test vs Google. | Reuses R4–R7. | The same gates as Tamil. |
| **R11** | **"Save as audio" in the reader** (slice 39): the reader's text as one M4A file, saved where the user picks, with each paragraph in its own language's voice and the pronunciation corrections applied (D-067). | Competing readers offer it; people want to send speech in a chat app or listen offline in another player. Built while R6 waits for listeners. | A long English text and a mixed-language text saved, played in another app and shared. |
| Later | Listening to a sample before downloading; per-app voices; Hindi on Indic Tiny (compared with the current Kokoro and Supertonic Hindi). | Useful, not urgent. | — |

**Sister apps meanwhile:**
- **LifeCue stays on RinisoSpeech 1.1.0** (A-C3). 1.1.2 needs a
  watchdog and a phone test first.
- **QTune: Tamil Wisdom** gains QVoice Tamil automatically after R7: its
  Automatic setting picks QVoice once QVoice lists Tamil.

## Decisions taken (15 December 2026)

1. The private Tamil track stops; Tamil moves into the engine (R0, R4).
2. The app improvements ship first, after one phone check (R1, R2), as
   1.1.0 (versionCode 3).
3. Claude continues development; one assistant at a time.
4. The owner does the Tamil listening (R6), and finds more native speakers.
5. Handover by GitHub commit and a short note; a zip only when the owner
   asks for one.
