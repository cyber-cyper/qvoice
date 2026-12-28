# QVoice: the facts an app can rely on

> **From QVoice 1.2.0 (not on Play yet, December 2026):** eleven Indian
> languages, Tamil among them, Indian English, and Basic voices. What is
> marked "1.2.0" below holds only once the user has that version; ask the
> engine (`isLanguageAvailable`), never the version number.

Source: the QVoice repository (github.com/cyber-cyper/qvoice) at version
1.0.1 (versionCode 2). On Google Play:
https://play.google.com/store/apps/details?id=com.riniso.qvoice

## Identity

- Package: `com.riniso.qvoice`. Publisher: Riniso, support@zinijo.com.
- A standard Android text-to-speech engine (`TextToSpeechService`). Any app
  reaches it with `TextToSpeech(context, listener, "com.riniso.qvoice")`, or
  through the phone's default engine if the user made QVoice the default.
- **All speech is made on the phone.** QVoice has no account, no analytics
  and no server. Its only network use is voice downloads from GitHub,
  started by the user. The engine never stores the text it speaks for other
  apps.
- GPL-3.0, no ads, minSdk 26, targetSdk 36.

## Voices

| Voice (model id) | Languages | Speakers | Speed on a mid-range phone | Size |
|---|---|---|---|---|
| `kitten-nano-en` (built in) | en-US | 8: rosie, kiki, bella, luna (female); bruno, hugo, jasper, leo (male) | fast | in the app |
| `vits-piper-en_US-ljspeech-medium` / `-kristin-` / `-norman-` / `-john-`, `vits-piper-en_GB-cori-medium` | en-US, en-GB | one each (lj, kristin, cori female; norman, john male) | fast (about 1.8× real time) | ~64 MB each |
| `kokoro-multi-lang-v1_0` | en-US, en-GB, es, fr-FR, hi-IN, it-IT, pt-BR, zh-CN | 48 | slow (~0.2× on a Galaxy M31: starts late) | ~380 MB |
| `sherpa-onnx-supertonic-3-tts-int8-2026-05-11` | 31 languages incl. en, hi-IN, es, fr, de, ar, ja, ko, ru, … | 10 (f1–f5, m1–m5) | medium (~0.45×) | ~145 MB |
| `indic-tiny-<language>` (1.2.0): ta, hi, bn, mr, te, gu, kn, or, ml, pa, as, and `en` for Indian English | one each, region IN | 2 each: `#female`, `#male` | about 1.6× real time expected; first sound only after a whole sentence or clause | ~86 MB each |
| `everyvoice-<language>` (1.3.0): ur, sw, ha, yo, ig, om, ne, ln, sn, ny, hne, tw, ht, lg, ckb, hil, ki, ee, luo, nd | one each | 1 to 4, `#male`, `#female`, … | faster than Piper medium expected; first sound after a whole sentence or clause | ~47 MB each |
| `vits-mimic3-af_ZA-google-nwu_low` (1.3.0) | af-ZA | 3 | fast | ~80 MB |
| `piper-<voice>` (1.5.0), e.g. `piper-es_ES-sharvard-medium`: es, fr, de, it, pt-BR, ru, uk, pl, nl, nl-BE, cs, sk, hu, ro, bg, el, fi, et, sv, vi, nb, fa, si, eu, cy, tt | one each | 1 to 4 | fast (~2.8× on a Galaxy M31 expected) | ~60 MB each |
| `piper-ar_JO-clartts-medium` (1.6.0) | ar | 1, `#male` | fast, like the other Piper voices | ~64 MB |
| `piper-xh_ZA-google`, `piper-st_ZA-google`, `piper-tn_ZA-google` (1.5.0): Xhosa, Sesotho, Setswana | xh-ZA, st-ZA, tn-ZA | 3, 2, 2: `#female`, `#female2`, … | as fast as the other Piper voices expected; first sound after a whole sentence or clause | ~73 MB each |
| `espeak-basic-<language>` (1.2.0) | some 50 languages no other QVoice voice speaks | 1, robotic | instant | nothing to download, but the user adds each one |

Only the built-in voice is there for sure. All others are optional
downloads, made by the user in QVoice. Before 1.2.0 there is **no Tamil,
Malayalam, Telugu, Kannada, Bengali or Marathi voice**; from 1.2.0 there is
one the user can download. Until they do, those languages answer
`LANG_NOT_SUPPORTED` and stay on Google's engine.

## How the engine answers

- **Voice names are public and stable:**
  - `<model>` for a voice with a single speaker;
  - `<model>#<speaker>` for one speaker in one language, e.g.
    `kitten-nano-en#rosie`;
  - `<model>#<speaker>@<lang>` for a speaker offered in several languages,
    e.g. `sherpa-onnx-supertonic-3-tts-int8-2026-05-11#f1@hi-IN`.

  An app may store a name and pass it back with `setVoice`. QVoice never
  renames a shipped voice.
- **Gender:** each voice whose gender is known carries the feature
  `qvoice.gender.female` or `qvoice.gender.male` in `Voice.getFeatures()`.
- **Latency:** `Voice.getLatency()` is `LATENCY_NORMAL` for the built-in
  and Piper voices, and `LATENCY_HIGH` for Kokoro, Supertonic and the Indian
  voices; `LATENCY_VERY_LOW` for Basic ones. Use it to pick fast voices for
  alarms.
- **Network:** every voice reports `isNetworkConnectionRequired() == false`.
- **`isLanguageAvailable(locale)`:** returns `LANG_NOT_SUPPORTED` when no
  installed voice speaks the language (e.g. `ta-IN` without the Tamil
  voice). In that case use another engine.
- **Default voice per language:** the user's choice in QVoice, otherwise the
  best voice that keeps up on that phone. `setLanguage(locale)` picks it;
  calling `setLanguage` again picks up a default the user changed meanwhile.
- **Refusal:** text in a script QVoice can't read (Tamil text sent with an
  English locale, say) is refused with an error callback, not spoken as
  gibberish. The app should repeat the request on the system engine
  (RinisoSpeech does this).
- **Rendering to a file:** `synthesizeToFile` works like any engine (the
  framework writes the WAV). Sample rates differ by voice: 24,000 Hz
  (built-in, Kokoro, Indian), 22,050 Hz (Piper, Basic), 44,100 Hz (Supertonic). Read the
  rate from the WAV header and never assume one.
- **Rate and pitch:** speech rates up to 6× are supported, with pitch.
- **Progress within a request:** QVoice reports `onStart` and `onDone`, and
  since 1.1.0 `onRangeStart` for each piece it generates (a sentence or a
  clause, not single words as Google's engine does; positions are in the
  app's own text). Apps that need exact progress with every engine should
  still speak sentence by sentence.
- **Audio attributes, focus and ducking:** handled by Android's TTS framework
  for every engine, as the app sets them with `setAudioAttributes`.
- **Standard intents:**
  - `ACTION_INSTALL_TTS_DATA` with `setPackage("com.riniso.qvoice")`
    opens QVoice's voice library;
  - `ACTION_CHECK_TTS_DATA` and `GET_SAMPLE_TEXT` are answered;
  - QVoice also adds "Read aloud" to every app's text-selection menu.
- **First use:** the first sentence after QVoice's process starts loads the
  model. That takes about 0.3 s for the built-in voice and seconds for
  Kokoro. Call `setLanguage` early (RinisoSpeech's `warmUp`) where timing
  matters.

## What QVoice does not do (yet)

- Before 1.2.0: no Indian-language voices other than Hindi (Kokoro and
  Supertonic, which are slow on mid-range phones). The 1.2.0 ones carry a
  Preview label: native speakers haven't checked them all yet.
- The Indian voices say English words inside their own text (1.2.0), so
  "Meeting at office" inside a Tamil sentence can stay in one request.
- No custom speech API beyond Android's TextToSpeech. Since Slice 27,
  **"Open the library for language X"** honours `ACTION_INSTALL_TTS_DATA`
  plus `com.riniso.qvoice.extra.LANGUAGE` (BCP-47). The display filter covers
  the primary language (including regional variants and multilingual packs);
  Show all voices clears it. Invalid/absent input opens the full library.
  A match is not a guarantee that an individual speaker is installed or usable.
- **Before the first unlock after a restart, QVoice can't run** (it isn't
  direct-boot aware, like most apps). Alarms then speak with the phone's
  voice, or play audio the app rendered earlier into device-protected
  storage.
