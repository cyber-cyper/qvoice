# Testing QVoice

What to run on the phone for the build waiting to ship, then the routine
every build uses, the automated checks, and each earlier slice's own checks.
The per-slice checks ChatGPT wrote for slices 25A–32B3A4W are in commit
`8027f6b` (this file); the ones still worth doing are folded into the
1.1.0 list below.

## Building a commit (Windows PowerShell)

Each slice is a commit on GitHub; the note that comes with it gives the
commit's id. The block downloads exactly that commit, puts the binary files
in place (copied from the last build, otherwise downloaded and checked), runs
the unit tests and builds, and installs the debug app ("QVoice debug",
`com.riniso.qvoice.debug`, next to the Play version) only if all of that
succeeded. Phone connected by USB, USB debugging on, screen unlocked.

```powershell
& {
    $ErrorActionPreference = "Stop"
    $ProgressPreference = "SilentlyContinue"
    $commit = "<commit id from the note>"
    $zip = "$env:USERPROFILE\Downloads\qvoice-$commit.zip"
    [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -UseBasicParsing "https://github.com/cyber-cyper/qvoice/archive/$commit.zip" -OutFile $zip
    Expand-Archive -Force $zip -DestinationPath "C:\Users\Public\QVoice-builds"
    $proj = "C:\Users\Public\QVoice-builds\qvoice-$commit"
    cd $proj
    "sdk.dir=C:/Users/Public/sdk" | Set-Content local.properties

    # Binary files: from the last build's copy, else the old slice folder, else downloaded.
    $cache = "C:\Users\Public\QVoice-binaries"
    $old = "C:\Users\Public\QVoice-slice02-fix1-src\QVoice"
    $bins = "app\libs\sherpa-onnx-1.13.8.aar", "app\src\main\assets\bundled\kitten-nano-en", "app\src\main\assets\bundled\espeak-ng-data.zip", "app\libs\onnxruntime-java-1.28.2.jar", "app\src\main\jniLibs\arm64-v8a\libonnxruntime4j_jni.so", "app\src\main\jniLibs\armeabi-v7a\libonnxruntime4j_jni.so", "app\src\main\jniLibs\x86_64\libonnxruntime4j_jni.so"
    function Copy-Bin($from, $to) {
        if (Test-Path $from -PathType Container) { New-Item -ItemType Directory -Force $to | Out-Null; Copy-Item "$from\*" $to -Recurse -Force }
        else { New-Item -ItemType Directory -Force (Split-Path $to) | Out-Null; Copy-Item $from $to -Force }
    }
    foreach ($b in $bins) { foreach ($src in "$cache\$b", "$old\$b") { if (Test-Path $src) { Copy-Bin $src "$proj\$b"; break } } }
    powershell -NoProfile -ExecutionPolicy Bypass -File tools\get-binaries.ps1
    if ($LASTEXITCODE -ne 0) { throw "Binary files not in place: paste the output above." }
    foreach ($b in $bins) { if (Test-Path "$proj\$b") { Copy-Bin "$proj\$b" "$cache\$b" } }

    $ErrorActionPreference = "Continue"
    $gradle = "C:\Users\Public\gradle-9.4.1-all\gradle-9.4.1\bin\gradle.bat"
    $adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
    & $gradle --stop
    & $gradle test assembleDebug --continue
    if ($LASTEXITCODE -eq 0) {
        & $adb install -r "app\build\outputs\apk\debug\app-debug.apk"
    } else {
        Write-Host "Build or tests failed: install skipped. Paste the lines above BUILD FAILED." -ForegroundColor Red
    }
}
```

"Success" at the end means the tests passed and the debug app is on the
phone. The first run downloads about 2.5 MB of source (and, only if no earlier
build folder has them, about 110 MB of binary files); later runs reuse
`C:\Users\Public\QVoice-binaries`.

Only if something on the phone misbehaves, the log (paste both outputs):

```powershell
$adb = "C:\Users\Public\sdk\platform-tools\adb.exe"
& $adb logcat -d -s QVoice:I QVoice.Tts:I QVoice.Library:W
& $adb logcat -d -b crash
```

## 1.1.1 — Kokoro downloads (branch `hotfix-1.1.1`) — about 5 minutes, on Wi-Fi

Build the commit given in the note with the block above
(debug), then in QVoice debug › Voices › **Kokoro** › Download (350 MB): it
must install and Preview must speak (on 1.1.0 it failed after the download).
Delete it afterwards if you don't want it. Then the release bundle as usual
(Android Studio › Build › Generate Signed App Bundle) and upload as 1.1.1.

## 1.1.0 release acceptance (slice 33) — about 40 minutes

Everything that changed in behaviour since 1.0.0, checked once on the M31
with the debug app. Slices 25A–32A were built and installed on the phone
but none of their behaviour had been checked. Tick each; for a failure,
note the number, what happened, and paste the log above.

Before starting: Wi-Fi on. In the phone's Settings › General management ›
Text-to-speech (Samsung; elsewhere Accessibility › Text-to-speech), set the
**preferred engine to "QVoice Text-to-Speech (debug)"**. Set it back to what
it was at the end.

**A. Speech (5 min)**

1. In those Text-to-speech settings, tap **Play / Listen to an example**:
   QVoice speaks an English sample.
2. Open **QVoice debug**. Home says QVoice is the phone's preferred engine.
   Under **Try it**, Speak: it speaks; Stop stops it at once (or at the end
   of the current sentence).
3. In a notes app, type `வணக்கம் உலகம்`, select it › **Read aloud**.
   QVoice has no Tamil voice: the reader says so and stops; it **doesn't
   hang**. Then share an English sentence to QVoice: it reads normally
   (every request ends properly, D-057).

**B. Reader (10 min)**

4. In Chrome, select a few paragraphs of an article › **Read aloud** (or
   Share › QVoice). It reads sentence by sentence, marking each one. Use
   skip back/ahead; change the text size in ⋮. Lock the phone: reading goes
   on; pause/play from the lock screen.
5. While it's paused mid-text, force-stop the app (Settings › Apps ›
   QVoice debug › Force stop). Open QVoice debug again: Home offers
   **Continue listening**; the reader reopens at the same sentence and does
   **not** start speaking by itself.
6. Copy a sentence in any app. Long-press the QVoice debug icon › **Read
   copied text**: the reader asks "Read the text currently copied to your
   clipboard aloud?". Dismiss it: nothing is read. Do it again and tap
   **Read copied text**: it reads it.
7. Swipe down twice › edit (pencil) › add **QVoice: Read copied text** (the
   debug one, if two are listed). Copy text, tap the tile: the same question;
   confirm, it reads. Lock the phone, tap the tile from the lock screen: it
   asks you to unlock first, then shows the question.

**C. Voice library (15 min)**

8. Open **Voices**. No "Voice catalogue" card at the top; packs not
   installed don't say "No verified pre-download sample". Search `kristin`,
   then `hindi`; try the language filter, **Fast on this phone** and Sort;
   **Clear filters** brings everything back.
9. On the built-in voice, **Preview installed speakers**: play two
   speakers; Stop works; closing the dialog stops it.
10. Download one Piper English voice (67 MB). Progress shows; it installs
    and moves to "On this phone"; Preview plays it. Start a second Piper
    download and switch on airplane mode half-way: it waits; switch it off:
    it finishes and installs. **Delete** both: they disappear and the
    space comes back.
11. The language link the sister apps use (PowerShell, phone connected):

    ```powershell
    & "C:\Users\Public\sdk\platform-tools\adb.exe" shell am start -a android.speech.tts.engine.INSTALL_TTS_DATA -n com.riniso.qvoice.debug/com.riniso.qvoice.service.InstallVoiceDataActivity --es com.riniso.qvoice.extra.LANGUAGE hi
    ```

    The library opens on **Voices for Hindi**; **Show all voices** clears it.

**D. Larger text (5 min)**

12. Settings › Display › Font size at the largest. Home, Voices (a pack's
    buttons) and the reader's controls: nothing cut off, everything
    reachable by scrolling. Put the font size back.

**E. Afterwards**

13. Set the preferred engine back. Deleting QVoice debug is optional (it's a
    separate app from the Play version).

When all of A–D pass, 1.1.0 is ready for Play (R2): `store/RELEASE.md`
for the signed bundle, and two extra steps this time:
- `store/privacy.html` changed (the clipboard paragraph, slice 25A): upload
  it again to https://zinijo.com/qvoice/privacy.html before publishing.
- "What's new": the text in `CHANGELOG.md` under 1.1.0.

## Slice 34 — Tamil inside the engine (branch `r4-tamil-engine`) — about 20 minutes

The Indic Tiny Tamil voice from the research, now an ordinary QVoice voice
(D-063), in the debug app only. Its first test on the phone.

1. **Build and install** with the block above, using the commit id from the
   note. The binary step now also fetches ONNX Runtime's Java layer (a 33 MB
   download, once; D-062).
2. **Put the Tamil voice on the phone** (phone connected, from the same
   folder the block left you in):

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File tools\packs\Install-IndicTinyTamil.ps1
   ```

   It reads the model from the research's snapshot
   (`%USERPROFILE%\QVoice-Tamil-32B1\snapshot-20261211-152937`; another
   folder: add `-Snapshot <folder>`), checks every file on the PC and again on
   the phone, and ends with a green "Indic Tiny Tamil is in QVoice debug".
3. **On the phone:**
   - a. QVoice debug › **Voices**: "Indic Tiny Tamil (trial)" is under "On
     this phone". **Preview installed speakers**: Female and Male each say
     the Tamil sample. Note roughly how long the first sound takes, the first
     time and the second.
   - b. In a notes app, type
     `நாளை காலை 10 மணிக்கு ₹500 செலுத்த வேண்டும். Bank meeting 3 மணிக்கு.`,
     select it › **Read aloud**: Tamil is read with the numbers as words
     ("பத்து மணிக்கு", "ஐநூறு ரூபாய்"); the sentence marking moves. "Bank
     meeting" is skipped for now: that's expected (English inside Tamil is
     roadmap R8).
   - c. Phone's Text-to-speech settings, preferred engine **QVoice
     Text-to-Speech (debug)**: Language › **Tamil (India)** › Play: Tamil.
     Set the language and the engine back afterwards.
   - d. English still works with both runtimes in one app: Home › Try it,
     and the reader with an English paragraph.
   - e. Optional: QTune: Tamil Wisdom reading a Tamil quote, if it uses the
     phone's preferred engine.
   - f. Voices › Tamil › **Delete**: it disappears (running the script again
     puts it back).
4. **Send back:** a–f pass or fail, the two first-sound times, and your first
   impression of the voice. The real judgement is the blind test against
   Google's Tamil voice (roadmap R6), not this.

## Slice 35 — Tamil text the way people write it (same branch) — about 5 minutes

Only after slice 34's test, with the Tamil voice already on the phone (it
stays installed across debug app updates).

1. Build and install the commit from the note with the block above (no
   need to run the pack script again).
2. In a notes app, type each line, select it › **Read aloud**, and listen:
   - `மின் கட்டணம் ₹1,250 செலுத்த கடைசி நாள் 20/12/2026.`
   - `சென்னை ரயில் 6:45 AM புறப்படும். OTP 482913.`
   - `SBI-யில் Bank Meeting 10.30 மணிக்கு. WhatsApp-ல் message அனுப்பு.`
   - `தண்ணீர் 2 L குடி; வெப்பநிலை 38 °C.`
3. **Send back:** any word said wrongly or oddly (the loanwords and the
   parts of the day are the guesses most worth your ear), and anything
   skipped that you'd expect to hear.

## Slice 36 — the blind listening test (roadmap R6)

Not a check of the app: the test that decides whether Tamil ships.

**Before (once):** Google's Tamil voice must be on the phone. Samsung phones
use Samsung's engine by default, so: Play Store › install or update
**Speech Services by Google**; open it (or Settings › General management ›
Text-to-speech › the gear next to Speech Services by Google) › Install voice
data › **Tamil (India)** › download. QVoice debug needs its Tamil voice (the
pack script, slice 34).

1. Build and install the commit from the note (no pack script needed).
2. Open the new **QVoice listening test** icon. It says what's missing, if
   anything. Choose the QVoice voice (female or male) and a Google Tamil
   voice of the same gender: play each with Android's TTS settings or the
   recordings if unsure which is which. Optionally **Edit sentences** and
   paste 20 QTune: Tamil Wisdom quotes, one per line.
3. **Record both voices** (about 2–3 minutes for 20 sentences).
4. For each listener: type their name › **Start listening** › for each
   sentence play A and B, choose, tick mispronunciations › **Finish**. Hand
   the phone over without showing the result screen; **Next listener**.
   Headphones help.
5. After the last listener: **Send all results** (WhatsApp or email to
   yourself) and paste the text here.

**What decides it** (roadmap R6): across listeners, QVoice preferred in more
sentences than Google, and not more mispronunciations. Ties are fine to
discuss; a clear loss means Tamil stays with Google and the effort moves to
English voices and the R8–R9 features.

## Slice 38 — pronunciation corrections (branch `r9-pronunciation`) — about 5 minutes

Build commit given in the handover note with the block at the top of this
file. On the phone, with QVoice as the default engine:

1. Home → "Fix how a word is said" → Open Pronunciation.
2. Word as written: `Riniso`. Say it as: `Rin is so`. Tap Listen: QVoice
   says "Rin is so". Tap Save: it appears under "Your corrections".
3. In Home's "Try it" card, type `Riniso makes apps.` and play it: you hear
   the correction. Then the same in another app that speaks (TalkBack, or
   a reader app set to the system voice).
4. Tap the play icon beside the saved entry: same sound. Tap the bin: it
   goes, and step 3 says the word the old way again.

Report only what went wrong, if anything.

## Slice 39 — "Save as audio" (branch `r11-save-audio`) — about 5 minutes

Build the commit given in the handover note with the block at the top of
this file. On the phone, in QVoice debug:

1. Open the reader, paste two or three paragraphs of English (a news
   article will do) and tap Play for a moment, then ⋮ → **Save as audio**.
2. The "Save to" screen offers the text's first words as the name, ending in
   `.m4a`. Pick Downloads and tap Save. The progress dialog counts the
   paragraphs; reading pauses.
3. "Audio saved" appears. Tap **Share** and send it to yourself in WhatsApp
   (or any chat app): it plays there, at the reader's speed, with a short
   pause between paragraphs.
4. Start another save of the same text and tap **Cancel** partway through:
   the dialog goes, and no half-made file is left in Downloads.

Report only what went wrong, if anything.

## Slice 70 — Arabic — 2 minutes

After `voices-7` is published. In Voices pick **Arabic**, download "Arabic (Piper)" and tap
**Try**. Paste an Arabic news text in the reader: it reads without long gaps. If you know
someone who speaks Arabic, let them hear it: are the words right? It reads like an
audiobook, with every case ending.

Automatic: `ArabicVowelsTest` (against the reference in `tools/piper/arabic_vowels.py`),
`CatalogJsonTest`, the workflow "Arabic voice" (12 sentences read to a recogniser) and
"Device check" (downloaded, installed and spoken in the shrunk build).

## Slice 69 — Xhosa, Sesotho, Setswana — 1 minute

In Voices pick **Xhosa**, download "Xhosa (Piper)" and tap
**Try** on the three speakers. If you know someone who speaks one of the three languages,
let them hear it, numbers most of all ("R1 500", "2026").

Automatic: `PiperRulesTest` (the sounds against Piper's own code, numbers, rand),
`LocalNumbersTest`, `CatalogJsonTest`, the workflow "Rule voices" (every voice read 12
sentences to a recogniser) and "Device check" (Xhosa downloaded, installed and spoken in the
shrunk build).

## Slice 68 — fast voices — 3 minutes

In Voices pick **Spanish**: "Spanish (Piper)" stands
above Supertonic and Kokoro on a phone like the M31. Download it, tap **Try** on both
speakers, then paste a Spanish text in the reader: it reads without pauses. If you know
someone who speaks one of the languages, let them hear theirs; Persian matters most,
because its writing leaves the short vowels out and the voice has to guess them.

Automatic: `CatalogJsonTest`, `VoiceDiscoveryTest`, `BasicVoicesTest`, the workflow "Piper
voices" (every voice read 12 sentences to a recogniser) and "Device check" (Spanish and Persian
downloaded, installed and spoken in the shrunk build).

## Slice 67 — the reader recognises the language — 2 minutes

On a phone set to English:

1. Copy `Buenos días. Hoy vamos a leer un cuento muy bonito para los niños.`, open
   **Read aloud** on Home and paste it. Right: a line above the controls says "This
   looks like Spanish", and **Voices for Spanish** opens the library there. Get one
   of the voices, go back and tap Play: it reads Spanish.
2. Tap the voice button in the reader (the head with sound waves). **Language of
   this text** says "Automatic (Spanish)". Choose English, then Automatic again:
   each is heard at once.

Automatic: `ReaderTest`, `ReaderMemoryTest`, and "Device check" (a Swahili text
read by the Swahili voice, English chosen instead, a Spanish text without a voice).

## Slice 66 — text in another writing — 1 minute

Needs nothing downloaded. On Home, replace the text in "Try it" with a language
you have no voice for, for example Telugu `నమస్కారం, మీరు ఎలా ఉన్నారు?`, and tap
**Speak**. Right: nothing is spelled out; a line says the text looks like Telugu,
and **Voices for Telugu** opens the library there.

Automatic: `TextLanguageTest`, `VoiceSelectorTest`, `ReaderTest`, and "Device
check" (Urdu on Home and Hindi in the reader before any download; Hindi text
from an app that asked for the English voice).

## Slice 65 — 21 more languages: passed on the owner's phone, 26 Dec 2026

`voices-5` must be published first. Then, in the library, download Urdu
(47 MB) and play these; anyone who knows Hindi can judge them:

- `السلام علیکم، آپ کیسے ہیں؟ آج موسم بہت خوبصورت ہے۔`
- `اس کتاب کی قیمت 500 روپے ہے۔ میں کل صبح 9:30 بجے آؤں گا۔`

Right: every word understandable, "500" and "9:30" as words, a pause at each
"،", "؟" and "۔". Unknown names may have a wrong vowel. The other languages
need someone who speaks them; the Preview line asks for that.

Automatic: `UrduScriptTest` (the app writes 1,300 words exactly as
`make_urdu.py`), `LocalNumbersTest` (against UniNum and the training text),
`EveryVoicePacksTest` (each pack's real alphabet can say that language's
numbers, sample sentence and currencies).

## Slices 38–62 — what still needs the phone, in `releaseCheck`

The "Device check" workflow (slice 62) covers the rest in the shrunk build:
downloading, installing and speaking, Pronunciation, Save as audio and the
licence credit. Left for a person: how Tamil and Hindi **sound**, English
words included.

- Hindi: `कल doctor के साथ meeting है। SBI का OTP किसी को मत बताइए।`
- Tamil: `நாளை office-ல் project report கொடுக்க வேண்டும். ₹500 கோடி.`

## Slice 60 — the checks below, in the release build

`gradle test assembleReleaseCheck`, then
`adb install -r app\build\outputs\apk\releaseCheck\app-releaseCheck.apk`.
It replaces "QVoice debug" and keeps its voices. About must show
"1.2.0-slice60-release". Then do the open checks of slices 38–59 in it: what
works here works in the Play build.

## Slice 59 — fixes from the review — 2 minutes

1. Hindi voice: `सरकार ने ₹1.5 लाख करोड़ और ₹500 करोड़ दिए। बैठक 10:30 PM पर है।`
   — "…एक दशमलव पाँच लाख…", never "पैसे"; "PM" is heard.
2. Reader → ⋮ → Save as audio, a long text, Cancel, then save again: the
   second file plays from the start, and the first one is gone.

## Slice 58 — downloads from QVoice's own release — 1 minute, on Wi-Fi

After `voices-4` is published: Voices → delete a Piper voice if one is
installed, download **Raya, fast (Piper)** (26 MB, Kazakh) and play it.
All 12 share the same address, so one is enough.

## Slice 57 — Indian English in the library — 2 minutes, on Wi-Fi

Voices → language English → **Indian English (Indic Tiny)** → download, then
play: `Your SBI account was credited with ₹1,50,000 on 24/12/2026 at 10:30 AM.`
Both speakers say "one lakh fifty thousand rupees" and "twenty fourth
December twenty twenty six".

## Slice 56 — Indian English into QVoice's release `voices-3` — about 10 minutes, mostly upload

1. In the build's folder:
   `powershell -ExecutionPolicy Bypass -File tools\packs\Build-IndicTinyArchives.ps1 -Languages en -Out $env:USERPROFILE\Downloads\qvoice-voices-3`
2. GitHub → Releases → Draft a new release: tag `voices-3` ("Create new
   tag on publish", target `main`), title "Voices: Indian English (Indic
   Tiny), set 3", description from `tools\packs\RELEASE-voices-3.md` (below
   its first line), release label None.
3. Attach `indic-tiny-en.tar.bz2` and `SHA256SUMS.txt`, then Publish.

## Slice 55 — English words in the Indian voices — about 5 minutes

With an Indian voice installed (Hindi or Tamil is enough), paste into the
app's text box and play:

1. Hindi: `कल doctor के साथ meeting है। मेरा mobile number update कर दीजिए।`
2. Hindi: `SBI का OTP किसी को मत बताइए। ISRO ने video भेजा।` — SBI and OTP
   letter by letter, ISRO as a word.
3. Tamil: `நாளை office-ல் project report கொடுக்க வேண்டும்.`

Every English word is heard, in the same voice. Note any that sounds wrong:
each is a one-line fix.

## Slice 54 — Tamil in the library (branch `l1-indic-languages`) — 2 minutes, on Wi-Fi

QVoice debug (main profile) › Voices › language button › **Tamil**: if an
older "Indic Tiny Tamil (trial)" is there, Delete it. Download **Tamil
(Indic Tiny)**, 86 MB, then Preview both speakers.

## Slice 53 — Tamil into QVoice's release `voices-2` — about 10 minutes, mostly upload

1. Build the archive (the block in the handover note): it downloads the
   commit, then the three Tamil model files (about 91 MB, unless cached),
   checks them and ends with a green "Done: 1 archives".
2. Open https://github.com/cyber-cyper/qvoice/releases/new
   - **Tag:** type `voices-2`, "Create new tag: voices-2 on publish", target `main`.
   - **Title:** `Voices: Tamil (Indic Tiny), set 2`
   - **Description:** paste `tools\packs\RELEASE-voices-2.md` (everything below its first line).
   - **Attach** (the area at the bottom, not the description box):
     `indic-tiny-ta.tar.bz2` and `SHA256SUMS.txt` from `Downloads\qvoice-voices-2`.
   - **Release label: None**, then **Publish release**.
3. Tell me it's published. I check the files, then add Tamil to the library.

## Slice 52 — Indian voices in release builds (branch `l1-indic-languages`)

Nothing changes in QVoice debug, which listed them already. The release
build (the Play bundle) now lists the Indian voices too: check that when
you test the 1.2.0 bundle.

## Slice 51 — Basic voice cards (branch `l1-indic-languages`) — 10 seconds

Voices › Urdu: the "Urdu (Basic)" card has no "Expected to be fast…" line.

## Slice 50 — when Android's download service fails (branch `l1-indic-languages`)

Nothing to do on purpose: use QVoice debug from the phone's **main**
profile (the icon without a dual-app badge), where downloads work. The
message only appears where Android's download service itself fails.

## Slice 49 — finding the Basic voices (branch `l1-indic-languages`) — 1 minute

In QVoice debug › Voices, scroll to the end of the full list: a line says
how many more languages have a Basic voice. Help › "QVoice doesn't read my
language" mentions them. Nothing else to check.

## Slice 48 — Basic voices (branch `l1-indic-languages`) — 3 minutes

In QVoice debug › Voices:

1. The full list looks as before: no Basic voices in it.
2. Language button › **Urdu**: one card, "Urdu (Basic)", "Nothing to
   download". Tap **Add**: at once it moves to "On this phone". **Preview**:
   a robotic voice says the Urdu greeting.
3. Optional, the real check: phone's Text-to-speech settings, preferred
   engine **QVoice (debug)**, Language › Urdu › Play. Set the engine back
   afterwards.
4. **Delete** "Urdu (Basic)" again: the card goes back to **Add**.

Report only what went wrong, if anything.

## Slice 47 — eSpeak NG's library (branch `l1-indic-languages`) — 2 minutes, plus a one-time download

1. Build with the block at the top of this file. The first time, Gradle also
   installs the NDK and CMake into `C:\Users\Public\sdk` (about 1 GB, a few
   minutes; later builds skip it). If the build stops with a licence
   message instead, run this once, then the block again:
   `& "C:\Users\Public\sdk\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root=C:\Users\Public\sdk --licenses`
   (type `y` for each).
2. QVoice debug › About: under the version, a line like
   "eSpeak NG 1.52.0.1 · 133 voices · test 1.9 s". Send it back, or the
   "not working" line if that is what it says.

## Slice 46 — Icelandic (branch `l1-indic-languages`) — 2 minutes, on Wi-Fi

In QVoice debug › Voices, language button › **Icelandic**: Download
**Salka** (67 MB), then **Preview**: she says "Halló! Gaman að kynnast
þér." Steinn is the male voice; no need to try both. Report only what went
wrong, if anything.

## Slice 45 — Indian voices from the library (branch `l1-indic-languages`) — about 5 minutes, on Wi-Fi

Build the commit given in the handover note with the block at the top of
this file. In QVoice debug › Voices:

1. Language button › **Marathi** (or any Indian language you didn't install
   with slice 40's script). **Download** "Marathi (Indic Tiny)", 86 MB. It
   must end under "On this phone"; **Preview installed speakers**: Female
   and Male each say the greeting. This is the first install from QVoice's
   own release `voices-1`.
2. On that card, **Licence: CC BY 4.0**: the dialog starts with "Credit:
   Sulabh Katiyar (Indic Tiny TTS model) · recordings: …" and the Hugging
   Face link, then the licence text.

Expected, not a fault: voices you pushed with slice 40's script keep their
old name ("Indic Tiny Hindi (trial)") until you Delete them and Download
them here. Report only what went wrong, if anything.

## Slice 44 — the Preview line (branch `l1-indic-languages`) — 1 minute

With an Indian voice installed in QVoice debug (slice 40's script): Voices ›
its card says "Preview: native speakers are still checking this voice…".
Nothing else changes in debug; release builds don't list Indian voices yet.

## Slice 43 — the Indian voices into QVoice's release `voices-1` — about 20 minutes, mostly upload

On the PC, from the folder the build block left you in (it needs about 1 GB
free in Downloads):

1. `powershell -NoProfile -ExecutionPolicy Bypass -File tools\packs\Build-IndicTinyArchives.ps1`
   It downloads whatever isn't cached yet (all ten languages: about 430 MB
   the first time), then ends with a green "Done: 10 archives".
2. Open https://github.com/cyber-cyper/qvoice/releases/new
   - **Choose a tag:** type `voices-1`, then "Create new tag: voices-1 on
     publish". Target: `main`.
   - **Release title:** `Voices: Indian languages (Indic Tiny), set 1`
   - **Description:** paste `tools\packs\RELEASE-voices-1.md` (everything
     below its first line).
   - **Attach:** drag in all ten `.tar.bz2` files and `SHA256SUMS.txt` from
     `Downloads\qvoice-voices-1`.
   - Untick **Set as the latest release**, then **Publish release**.
3. Tell me it's published. Nothing else to send: I download the archives
   from the release and check them against SHA256SUMS.txt and the pins.

## Slice 42 — the language picker (branch `l1-indic-languages`) — 2 minutes

In QVoice debug › Voices, tap the language button ("All languages"):
**Suggested** lists your phone's languages first; each row shows the
language in its own script and in English, with a pack count. Type `hindi`,
then `हिन्दी`: Hindi either way. Pick it: the list shows only Hindi voices.
Report only what went wrong, if anything.

## Slice 41 — Kazakh, Catalan; Kokoro downloads (branch `l1-indic-languages`) — about 10 minutes, on Wi-Fi

Build the commit given in the handover note with the block at the top of
this file. In QVoice debug › Voices:

1. **Kokoro** (350 MB): Download. It must install (before this slice it
   failed at "checking" after the whole download). Then Delete it again if
   you don't want it.
2. **Raya, fast** and **Pau** (27 MB each): Download, then **Preview**: Raya
   says the Kazakh greeting, Pau the Catalan one.
3. Optional, 130 MB: **Kazakh** (six voices): Download, Preview two of them.

Report only what went wrong, if anything.

## Slice 40 — ten more Indian voices (branch `l1-indic-languages`) — about 10 minutes

1. **Build and install** with the block above, using the commit id from the
   note.
2. **Put two or three voices on the phone** (phone connected, same folder).
   Pick the languages you or your listeners speak; each takes about 91 MB on
   the phone and the first one downloads about 91 MB:

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File tools\packs\Install-IndicTiny.ps1 -Languages hi,bn,te
   ```

   Codes: hi Hindi, bn Bengali, mr Marathi, te Telugu, gu Gujarati, kn
   Kannada, or Odia, ml Malayalam, pa Punjabi, as Assamese. Each ends with a
   green "installed and checked".
3. **On the phone,** for each voice you installed:
   - a. QVoice debug › **Voices**: "Indic Tiny <language> (trial)" is under
     "On this phone". **Preview installed speakers**: Female and Male each
     say the greeting.
   - b. Phone's Text-to-speech settings, preferred engine **QVoice
     Text-to-Speech (debug)** › Language › that language › Play. Then in a
     notes app, write a sentence with a number and an amount in that
     language (e.g. Hindi `मेरे पास 25 किताबें हैं और ₹500 बचे हैं।`),
     select it › **Read aloud**: the numbers are said as words. Set the
     engine back afterwards.
4. **Send back:** pass or fail for each language, and whether a speaker of it
   understood it (that's the Preview check, option A).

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
   & $adb logcat -d -s QVoice:I QVoice.Tts:I QVoice.Library:W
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
   & $adb logcat -d -s QVoice:I QVoice.Tts:I QVoice.Library:W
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
   & $adb logcat -d -s QVoice:I QVoice.Tts:I QVoice.Library:W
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
   & $adb logcat -d -s QVoice:I QVoice.Tts:I QVoice.Library:W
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
   & $adb logcat -d -s QVoice:I QVoice.Tts:I QVoice.Library:W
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
