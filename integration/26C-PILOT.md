# RinisoSpeech 1.1.2 candidate — LifeCue pilot

**Update, slice 61 (24 Dec 2026): the watchdog.** Where the notes below say
there is no post-start watchdog, that is over.

- `stallTimeoutMs` (constructor, default 60 s) is how long an engine may be
  silent before its first sound, and, once speaking, beyond the time the rest
  of the text could need on the slowest voice (300 ms a letter, four times
  that for a digit or a Chinese, Japanese or Korean character).
- QVoice stalled: `onFallback(QVOICE_STALLED)`, a **new value** of
  `FallbackReason` (an app with an exhaustive `when` must add it), then the
  whole text on the system engine. QVoice rests for 60 s, so the queue
  behind doesn't wait again.
- The system engine stalled: `onError`, and the next request connects afresh.
- An engine that can't even be stopped no longer ends the request with an
  error: the system engine speaks it.
- **Alarms must still set `startTimeoutMs`** (a few seconds): the watchdog's
  minute is a safety net, too long for an alarm.
- **Tested against the real QVoice (slice 63)** on an Android 14 emulator,
  with Google's engine as the phone's own (`tools/devicecheck/run.py`): QVoice
  busy with another app's text (an alarm with `startTimeoutMs` is spoken by
  the phone's engine, the other text goes on), crashed and frozen in the
  middle of a text (the phone's engine speaks the whole text), and used again
  a minute later. The main thread was held up for 2 s at most (frozen, on a slow
  emulator; about 1 s otherwise), well under Android's 5 s "isn't responding".
- **A QVoice that is frozen before it is asked (slice 64)** is covered too, on
  the same emulator: a text goes to the phone's engine after the watchdog's
  time, an alarm after its `startTimeoutMs`. All calls that wait for an engine
  run on a thread of the client's own, and the main thread waits half a second
  at most for each. Callbacks still arrive on the main thread.
- `voices()` and `canSpeak()` answer "none" for an engine that is silent for
  5 s. Don't store that answer as final; ask again next time.
- So the phone test in the app only needs to cover the app: an alarm that
  speaks, one with the screen off, and one after
  `adb shell am force-stop com.riniso.qvoice`.

Attach this package and the latest LifeCue source to its own development chat. Review the existing helper and all call sites before copying the two canonical files; preserve app-specific behaviour and versionCode, and do not publish. Build with actual Android SDK, warnings-as-errors where configured. Verify FIFO mixed English/Tamil, fallback with QVoice missing/slow/refusing, Stop and flush, alarm latency, duplicate callbacks, and no unintended overlap. For file-rendering sister apps verify API 26+ and writable parent directories, successful atomic replacement and cancellation/failure preserving prior output. Compare user experience with deployed 1.1.0; especially gap between utterances and queue head blocking. Send build/test logs, source diff and any incompatibilities back to QVoice. No rollout until owner approves.

Verification: 29/29 standalone JVM tests passed (15 previous lifecycle scenarios, adapted where FIFO changes dispatch timing; 14 new ordering/fallback/file cases). Actual canonical code and fake Android TTS API/clock; filesystem tests use real local temp files but fake render content, not real WAV/Android. Static checker: 99 app Kotlin files, 0 warnings, 2 known omitted bundled assets. QVoice app Gradle does not compile integration helper; expected app tests remain 325 (estimate, actual report authoritative). Full 26C Windows app build and installation pending; compile candidate in LifeCue and test real engine ordering, fallback, stop, alarm latency and WAV in a file-rendering sister app before distribution. Serial dispatch can introduce inter-utterance gaps or head-of-line blocking (including file renders); no post-start completion watchdog yet, so a nonresponding engine can stall queue until explicit stop/flush. QVoice fallback after partial speech can repeat text. No guarantee of physical audio stop when Android/provider fails; stop failure closes engine best effort. Queue is in memory and main-thread only; timers depend on Handler scheduling. File outputs require API 26+ and atomic move support; older devices or unsupported moves fail safely; does not validate WAV contents beyond nonempty file; abrupt process death or late native writers can leave temporary files. Caller must supply writable existing parent directory. Actual Android/Binder and filesystem semantics and compatibility remain unverified. No cross-process arbitration.
