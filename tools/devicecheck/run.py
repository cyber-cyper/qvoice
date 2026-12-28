#!/usr/bin/env python3
"""Checks QVoice's release-type build (releaseCheck) on an Android emulator.

Adds voices the way a user does (the voice library, tap Download, wait), then
has another app speak with them, and looks at what came out. It is there for
what unit tests can't see: R8 removing something native code needs, the
downloads from QVoice's own releases, Android's download and job services,
the system's "Save to" screen, the phone's audio encoder.
How a voice SOUNDS still needs ears; the speech recogniser in listen.py only
shows that the words are there.

Usage: run.py <qvoice.apk> <client.apk> <folder for the WAV files>
"""
import array, math, re, struct, subprocess, sys, time, wave
import xml.etree.ElementTree as ET

APP = "com.riniso.qvoice.debug"
CLIENT = "com.riniso.qvoice.devicecheck"
CRASHES = []

# (language to open the library on, the card's title, its button, voice id)
VOICES = [
    ("ta", "Tamil (Indic Tiny)", "Download", "indic-tiny-ta"),
    ("hi", "Hindi (Indic Tiny)", "Download", "indic-tiny-hi"),
    ("en", "Indian English (Indic Tiny)", "Download", "indic-tiny-en"),
    ("kk", "Raya, fast (Piper)", "Download", "vits-piper-kk_KZ-raya-x_low"),
    ("ur", "Urdu (EveryVoice)", "Download", "everyvoice-ur"),
    ("sw", "Swahili (EveryVoice)", "Download", "everyvoice-sw"),
    ("af", "Afrikaans (Mimic 3)", "Download", "vits-mimic3-af_ZA-google-nwu_low"),
    ("es", "Spanish (Piper)", "Download", "piper-es_ES-sharvard-medium"),
    ("fa", "Persian (Piper)", "Download", "piper-fa_IR-alifthi"),
    ("xh", "Xhosa (Piper)", "Download", "piper-xh_ZA-google"),
    ("ar", "Arabic (Piper)", "Download", "piper-ar_JO-clartts-medium"),
    ("sr", "Serbian (Basic)", "Add", None),  # added on the spot, no install job
]
# (id, language, part of the voice name or None for the default, text, shortest and longest plausible seconds)
SPEECH = [
    ("builtin", "en-US", "kitten-nano-en", "Hello! This is the built-in voice.", 1, 6),
    ("tamil", "ta-IN", None, "நாளை office-ல் project report கொடுக்க வேண்டும். ₹500 கோடி.", 3, 14),
    ("hindi", "hi-IN", None, "कल doctor के साथ meeting है। सरकार ने ₹1.5 लाख करोड़ दिए। बैठक 10:30 PM पर है।", 5, 20),
    ("indianenglish", "en-IN", "indic-tiny-en", "Your SBI account was credited with ₹1,50,000 on 24/12/2026 at 10:30 AM.", 5, 20),
    ("kazakh", "kk-KZ", None, "Сәлеметсіз бе! Сізбен танысқаныма қуаныштымын.", 1, 9),
    ("urdu", "ur-PK", None, "السلام علیکم، آپ کیسے ہیں؟ اس کتاب کی قیمت 500 روپے ہے۔", 3, 12),
    ("swahili", "sw-KE", None, "Habari! Nimefurahi kukutana nawe. Bei ni 1,500.", 2, 12),
    ("afrikaans", "af-ZA", None, "Goeie môre, hoe gaan dit vandag met jou?", 1, 8),
    ("spanish", "es-MX", "piper-es_ES-sharvard", "Hola, encantado de conocerte. Son 25 euros.", 2, 9),
    ("arabic", "ar-EG", None, "صباح الخير، كيف حالك اليوم؟ لديك رسالة جديدة من أحمد.", 2, 11),
    ("xhosa", "xh-ZA", None, "Molo! Ndiyavuya ukudibana nawe. Ixabiso yi-R25.", 2, 12),
    ("serbian", "sr", None, "Здраво! Драго ми је што смо се упознали.", 1, 9),
    ("persian", "fa", None, "سلام! از آشنایی با شما خوشحالم.", 1, 8),
]


def adb(*args, check=True, binary=False):
    r = subprocess.run(["adb", *args], capture_output=True, timeout=300)
    if check and r.returncode:
        raise RuntimeError(f"adb {args}: {r.stderr.decode(errors='replace')[:400]}")
    return r.stdout if binary else r.stdout.decode("utf-8", "replace")


def screen():
    """The visible nodes in reading order: (text, centre x, centre y)."""
    for _ in range(8):
        adb("shell", "rm -f /sdcard/ui.xml", check=False)
        adb("shell", "uiautomator dump /sdcard/ui.xml", check=False)
        raw = adb("exec-out", "cat", "/sdcard/ui.xml", check=False)
        try:
            root = ET.fromstring(raw)
        except ET.ParseError:  # "could not get idle state": something is moving
            time.sleep(2)
            continue
        return nodes(root)
    return []


def nodes(root):
    out = []
    for n in root.iter("node"):
        text = n.get("text") or n.get("content-desc") or ""
        m = re.findall(r"\d+", n.get("bounds", ""))
        if text and len(m) == 4:
            x1, y1, x2, y2 = map(int, m)
            out.append((text, (x1 + x2) // 2, (y1 + y2) // 2))
    return out


def tap(node):
    adb("shell", "input", "tap", str(node[1]), str(node[2]))
    time.sleep(1.5)


def button_of(card, button, seen):
    """The first [button] below the title [card]; None while either is off screen."""
    for i, n in enumerate(seen):
        if n[0] == card:
            return next((b for b in seen[i + 1:] if b[0] == button), None)
    return None


def add(language, card, button):
    adb("shell", "am", "force-stop", APP)
    adb("shell", "am", "start", "-W", "-a", "android.speech.tts.engine.INSTALL_TTS_DATA", "-p", APP,
        "--es", "com.riniso.qvoice.extra.LANGUAGE", language)
    time.sleep(4)
    for _ in range(40):
        seen = screen()
        anr = next((n for n in seen if n[0] == "Wait"), None)  # a slow emulator's "isn't responding"
        if anr:
            tap(anr)
            continue
        found = button_of(card, button, seen)
        if found:
            tap(found)
            break
        adb("shell", "input", "swipe", "500", "1500", "500", "900", "400")
        time.sleep(1)
    else:
        raise RuntimeError(f"no '{button}' for '{card}' on screen; last seen: {[n[0] for n in seen]}")
    # The questions the app may ask first (slow phone, mobile data).
    for _ in range(3):
        ask = next((n for n in screen() if n[0] in ("Download anyway", "Download now")), None)
        if not ask:
            break
        tap(ask)


def wait_log(pattern, seconds, every=3):
    end = time.time() + seconds
    while time.time() < end:
        m = re.search(pattern, adb("logcat", "-d", "-v", "brief", check=False))
        if m:
            return m.group(0)
        time.sleep(every)
    return None


def stopped_jobs():
    """Android's own reasons, from its job history."""
    history = adb("shell", "dumpsys", "jobscheduler", check=False).splitlines()
    return "\n".join(l.strip() for l in history if APP in l and "STOP" in l)[-2000:]


def speak(case, out):
    ident, language, voice, text, shortest, longest = case
    quoted = "'" + text.replace("'", "'\\''") + "'"
    command = f"am start -n {CLIENT}/.Check --es id {ident} --es lang {language} --es text {quoted}"
    if voice:
        command += f" --es voice {voice}"
    adb("shell", command)
    line = wait_log(rf"QVCHECK.*: {ident} (done|failed.*)", 240)
    if not line or not line.endswith("done"):
        return f"FAIL {ident}: {line or 'no answer in 4 minutes'}"
    path = f"{out}/{ident}.wav"
    with open(path, "wb") as f:
        f.write(adb("exec-out", "run-as", CLIENT, "cat", f"files/{ident}.wav", binary=True))
    with wave.open(path) as w:
        rate, samples = w.getframerate(), array.array("h", w.readframes(w.getnframes()))
    seconds = len(samples) / rate
    loud = math.sqrt(sum(s * s for s in samples) / max(1, len(samples)))
    ok = shortest <= seconds <= longest and loud > 300
    return f"{'PASS' if ok else 'FAIL'} {ident}: {seconds:.1f} s at {rate} Hz, loudness {loud:.0f}"


def crash_lines():
    # Asked for after each check, because check_pronunciation empties the log.
    return [l for l in adb("logcat", "-d", "-v", "brief", check=False).splitlines()
            if "FATAL EXCEPTION" in l or "Fatal signal" in l or f"Process: {APP}" in l]


def find(match, tries=12, scroll=False):
    """The first node whose text equals [match] (ignoring case) or fits it, waiting for it to appear."""
    fits = match if callable(match) else lambda t: t.lower() == match.lower()
    seen = []
    for _ in range(tries):
        seen = screen()
        node = next((n for n in seen if fits(n[0])), None)
        if node:
            return node
        if scroll:
            adb("shell", "input", "swipe", "500", "1500", "500", "1000", "400")
        time.sleep(1)
    raise RuntimeError(f"not on screen: {match if isinstance(match, str) else 'what was expected'}; "
                       f"seen: {[n[0][:60] for n in seen]}")


def check_no_voice_yet(out):
    """Before anything is downloaded: a text the built-in voice can't read is offered a voice, not spelled out (D-076)."""
    urdu = "السلام علیکم، آپ کیسے ہیں؟ آج موسم بہت خوبصورت ہے۔ " * 4
    adb("shell", f"am start -n {CLIENT}/.Check --es clip '{urdu}'")
    if not wait_log(r"QVCHECK.*: clip done", 20):
        raise RuntimeError("nothing copied")
    time.sleep(8)  # Android shows what was copied on top of the screen for a moment
    adb("shell", "am", "force-stop", APP)
    adb("shell", "am", "start", "-W", "-n", f"{APP}/com.riniso.qvoice.ui.MainActivity")
    time.sleep(4)
    tap(find(lambda t: t.startswith("Hello! This is QVoice"), scroll=True))
    adb("shell", "input", "keyevent", "279")  # paste
    adb("shell", "input", "keyevent", "111")  # Escape: the keyboard goes, the screen stays
    time.sleep(1)
    tap(find("Speak", scroll=True))
    said = find(lambda t: t.startswith("This looks like Urdu"), scroll=True)[0]
    tap(find("Voices for Urdu", scroll=True))
    find("Urdu (EveryVoice)", scroll=True)
    # The reader, with Hindi.
    adb("shell", f"am start -W -a android.intent.action.SEND -t text/plain -n {APP}/com.riniso.qvoice.ui.ReaderActivity "
                 f"--es android.intent.extra.TEXT 'कल मिलेंगे, फिर आराम से बात करेंगे।'")
    time.sleep(4)
    find(lambda t: t.startswith("No installed voice reads"))
    tap(find("Voices"))
    find("Hindi (Indic Tiny)", scroll=True)
    return f"{said} Home opened the library at Urdu, the reader at Hindi"


def check_writing(out):
    """An app that speaks English gets its Hindi text read in Hindi."""
    line = speak(("writing", "en-US", "kitten-nano-en", "कल मिलेंगे, फिर आराम से बात करेंगे।", 1, 10), out)
    if line.startswith("FAIL"):
        raise RuntimeError(line)
    # The caller is "uid 10123" here: Android hides this client's name from QVoice.
    spoke = wait_log(r"Spoke \d+ chars for .+ with indic-tiny-hi\S* \(the text is in hi's writing\)", 5)
    if not spoke:
        raise RuntimeError("the Hindi voice didn't read it")
    return spoke


def share(text):
    """Shares [text] to a freshly started reader."""
    CRASHES.extend(crash_lines())
    adb("logcat", "-c", check=False)
    adb("shell", "am", "force-stop", APP)
    adb("shell", f"am start -W -a android.intent.action.SEND -t text/plain -n {APP}/com.riniso.qvoice.ui.ReaderActivity "
                 f"--es android.intent.extra.TEXT '{text}'")


def reader_spoke(voice):
    spoke = wait_log(rf"Spoke \d+ chars for {re.escape(APP)} with {voice}\S*", 90)
    if not spoke:
        raise RuntimeError(f"{voice} didn't read it; detection said: {wait_log(r'Language detection.*', 1)}")
    return spoke


def check_language(out):
    """On this English phone the reader reads Swahili with the Swahili voice, and offers a voice for Turkish (D-077)."""
    share("Habari za asubuhi. Leo tutasoma hadithi fupi kuhusu mfalme na binti zake watatu. "
          "Mfalme aliishi katika nyumba kubwa karibu na mto. " * 3)
    reader_spoke("everyvoice-sw")
    detected = wait_log(r"Language detection: .*", 5)
    # The user knows better: English, heard at once.
    tap(find("Voice"))
    find("Voice for Swahili")
    tap(find("Language of this text: Automatic (Swahili)"))
    tap(find("English"))
    find(lambda t: t.startswith("Voice for English"))
    reader_spoke("kitten-nano-en")
    tap(find("Close"))
    # No Turkish voice here: it says so and opens the library at Turkish.
    share("Herkese günaydın. Bugün bir kral ve üç kızı hakkında çok güzel bir masal okuyacağız. " * 3)
    said = find(lambda t: t.startswith("This looks like Turkish"))[0]
    reader_spoke("kitten-nano-en")
    tap(find("Voices for Turkish"))
    find("Includes regional variants and multilingual packs.", scroll=True)
    return f"{detected}; {said}"


def check_licence(out):
    """An Indian voice's licence dialog opens with the credit CC BY asks for."""
    adb("shell", "am", "force-stop", APP)
    adb("shell", "am", "start", "-W", "-a", "android.speech.tts.engine.INSTALL_TTS_DATA", "-p", APP,
        "--es", "com.riniso.qvoice.extra.LANGUAGE", "ta")
    time.sleep(4)
    find("Tamil (Indic Tiny)", scroll=True)
    for _ in range(6):
        seen = screen()
        title = next((i for i, n in enumerate(seen) if n[0] == "Tamil (Indic Tiny)"), None)
        link = next((n for n in seen[title:] if n[0].startswith("Licence: ")), None) if title is not None else None
        if link:
            break
        adb("shell", "input", "swipe", "500", "1500", "500", "1200", "400")
    else:
        raise RuntimeError("no licence button under the Tamil voice")
    tap(link)
    return find(lambda t: t.startswith("Credit: Sulabh Katiyar"))[0][:90]


def seconds_of(wav):
    with wave.open(wav) as w:
        return w.getnframes() / w.getframerate()


def check_pronunciation(out):
    """A correction typed in the app changes what another app hears, and Listen speaks."""
    word, sound = "QZX", "one two three four five six seven eight nine ten"
    line = speak(("before", "en-US", "kitten-nano-en", word, 0.3, 4), out)
    if line.startswith("FAIL"):
        raise RuntimeError(line)
    adb("shell", "am", "force-stop", APP)
    adb("shell", "am", "start", "-W", "-n", f"{APP}/com.riniso.qvoice.ui.MainActivity",
        "--es", "com.riniso.qvoice.SCREEN", "PRONUNCIATION")
    for label, text in (("Word as written", word), ("Say it as", sound)):
        tap(find(label))
        adb("shell", "input", "text", text.replace(" ", "%s"))
        adb("shell", "input", "keyevent", "111")  # Escape: the keyboard goes, the screen stays
        time.sleep(1)
    tap(find("Save", scroll=True))
    find(f"{word} \u2192 {sound}", scroll=True)
    CRASHES.extend(crash_lines())
    adb("logcat", "-c", check=False)
    tap(find(f"Listen to {word}", scroll=True))
    spoke = wait_log(rf"Spoke {len(word)} chars for {re.escape(APP)} with.*", 60)
    if not spoke:
        raise RuntimeError("Listen didn't speak")
    line = speak(("after", "en-US", "kitten-nano-en", word, 1, 9), out)
    if line.startswith("FAIL"):
        raise RuntimeError(line)
    before, after = seconds_of(f"{out}/before.wav"), seconds_of(f"{out}/after.wav")
    if after < 1.5 * before:
        raise RuntimeError(f"the correction isn't heard: {before:.1f} s before, {after:.1f} s after")
    return f"'{word}' took {before:.1f} s, corrected {after:.1f} s; Listen spoke"


def m4a_seconds(data):
    """Length from the file's movie header; an M4A cut short has none."""
    at = data.find(b"mvhd")
    if data[4:8] != b"ftyp" or at < 0:
        raise RuntimeError("not a finished M4A file")
    if data[at + 4] == 1:
        scale, length = struct.unpack(">IQ", data[at + 24:at + 36])
    else:
        scale, length = struct.unpack(">II", data[at + 16:at + 24])
    return length / scale


def saved_files():
    return [f for f in adb("shell", "find /sdcard/ -name '*.m4a' 2>/dev/null", check=False).splitlines() if f.strip()]


def save_as_audio(text):
    """Shares [text] to the reader and picks Save as audio, up to the system's Save button."""
    adb("shell", "am", "force-stop", APP)
    adb("shell", f"am start -W -a android.intent.action.SEND -t text/plain -n {APP}/com.riniso.qvoice.ui.ReaderActivity "
                 f"--es android.intent.extra.TEXT '{text}'")
    time.sleep(4)
    tap(find("More options"))
    tap(find("Save as audio"))
    time.sleep(3)
    tap(find("Save"))


def check_save_as_audio(out):
    """Cancelling leaves no file behind; the next export right after it gives a whole one."""
    if saved_files():
        raise RuntimeError(f"files from before: {saved_files()}")
    save_as_audio("This long text is saved as audio and then cancelled halfway. " * 110)
    tap(find("Cancel"))
    time.sleep(4)
    left = saved_files()
    if left:
        raise RuntimeError(f"Cancel left {left}")
    save_as_audio("The second file is saved right after the first one was cancelled. " * 4)
    find("Audio saved", tries=60)
    files = saved_files()
    if len(files) != 1:
        raise RuntimeError(f"expected one file, found {files}")
    data = adb("exec-out", f"cat '{files[0]}'", binary=True)
    with open(f"{out}/saved.m4a", "wb") as f:
        f.write(data)
    seconds = m4a_seconds(data)
    if not 8 <= seconds <= 40:
        raise RuntimeError(f"{seconds:.1f} s of audio for four sentences")
    return f"{files[0].rsplit('/', 1)[-1]}: {seconds:.1f} s, {len(data) // 1024} KB; nothing left of the cancelled one"


# About ten seconds of speech, so there is time to break the engine in the middle.
LONG = ("The quick brown fox jumps over the lazy dog, and then it sleeps in the sun until the evening. "
        "After that it walks home slowly.")


def ask(ident, text, extra=""):
    adb("shell", f"am start -n {CLIENT}/.SpeechCheck --es id {ident} --es text '{text}' {extra}")


def expect(ident, what, seconds):
    """Waits for the end of request [ident]; it must end with [what] and never have blocked the client."""
    line = wait_log(rf"QVCHECK.*: {ident} (done|error).*", seconds)
    if not line:
        raise RuntimeError(f"{ident}: no end within {seconds} s")
    line = line.split(": ", 1)[1].strip()
    blocked = int(re.search(r"blocked (\d+) ms", line).group(1))
    if not line.startswith(f"{ident} {what}") or blocked > 4000:  # Android gives up on an app after 5 s
        raise RuntimeError(f"expected '{what}' without blocking, got '{line}'")
    return line


def fallback(ident, reason):
    if not wait_log(rf"QVCHECK.*: {ident} fallback {reason}", 5):
        raise RuntimeError(f"{ident}: no fallback {reason}")


def break_while_speaking(ident, signal):
    ask(ident, LONG)
    if not wait_log(rf"QVCHECK.*: {ident} started QVOICE", 40, every=0.3):
        raise RuntimeError(f"{ident} didn't start on QVoice")
    pid = adb("shell", "pidof", APP).strip()
    adb("shell", "kill", f"-{signal}", pid)
    return pid


def client_plain(out):
    ask("plain", "Hello from another app.")
    line = expect("plain", "done QVOICE", 60)
    engines = wait_log(r"QVCHECK.*: engines.*", 10)
    print(engines, flush=True)
    return line


def client_alarm(out):
    """QVoice is busy with another app's long text: an alarm can't wait for it."""
    text = "This other app has a long text for the same engine. " * 60
    adb("shell", f"am start -n {CLIENT}/.Check --es id busy --es lang en-US --es voice kitten-nano-en --es text '{text}'")
    if not wait_log(r"QVCHECK.*: busy voice", 60, every=0.3):
        raise RuntimeError("the other app's text didn't start")
    ask("alarm", "Wake up, it is seven in the morning.", "--ei start_timeout 1500")
    line = expect("alarm", "done SYSTEM", 60)
    fallback("alarm", "QVOICE_NO_SOUND_IN_TIME")
    if not wait_log(r"QVCHECK.*: busy done", 300):
        raise RuntimeError("the other app's text was cut off by the alarm")
    return line


def client_crash(out):
    """QVoice dies in the middle; later it is used again."""
    break_while_speaking("crash", 9)
    line = expect("crash", "done SYSTEM", 120)
    fallback("crash", "QVOICE_STALLED")
    time.sleep(62)
    ask("aftercrash", "Back again.")
    expect("aftercrash", "done QVOICE", 60)
    return line


def client_frozen(out):
    """QVoice's process stands still, so calls into it don't return."""
    pid = break_while_speaking("frozen", "STOP")
    try:
        line = expect("frozen", "done SYSTEM", 120)
        fallback("frozen", "QVOICE_STALLED")
        # Still frozen: QVoice rests, so the next text doesn't wait for it.
        ask("whilefrozen", "The next text.")
        expect("whilefrozen", "done SYSTEM", 20)
    finally:
        adb("shell", "kill", "-CONT", pid, check=False)
    time.sleep(62)
    ask("afterfrozen", "Back again.")
    expect("afterfrozen", "done QVOICE", 60)
    return line


def client_frozen_before(out):
    """QVoice already stands still when it is asked, first by a text, then by an alarm."""
    def frozen(action):
        pid = adb("shell", "pidof", APP).strip()
        adb("shell", "kill", "-STOP", pid)
        try:
            return action()
        finally:
            adb("shell", "kill", "-CONT", pid, check=False)

    def text():
        ask("asleep", "A text for an engine that stands still.")
        line = expect("asleep", "done SYSTEM", 60)
        fallback("asleep", "QVOICE_STALLED")
        return line

    def alarm():
        ask("alarmasleep", "Wake up, it is seven in the morning.", "--ei start_timeout 1500")
        line = expect("alarmasleep", "done SYSTEM", 30)
        fallback("alarmasleep", "QVOICE_NO_SOUND_IN_TIME")
        return line

    first = frozen(text)
    time.sleep(62)
    ask("awake", "Back again.")
    expect("awake", "done QVOICE", 60)
    second = frozen(alarm)
    ask("awakeagain", "Back again.")
    expect("awakeagain", "done QVOICE", 60)
    return f"{first}; {second}"


def main():
    apk, client, out = sys.argv[1:4]
    # The emulator's launcher is slow to start and its "isn't responding" box
    # would cover the app. A crash of ours is found in the log, not on screen.
    adb("shell", "settings", "put", "global", "hide_error_dialogs", "1")
    adb("install", "-r", apk)
    adb("install", "-r", client)
    adb("root", check=False)  # for client_crash and the client_frozen checks
    time.sleep(5)
    adb("wait-for-device")
    adb("logcat", "-G", "8M", check=False)
    adb("logcat", "-c", check=False)
    results = []
    adb("shell", "am", "start", "-W", "-n", f"{APP}/com.riniso.qvoice.ui.MainActivity")
    time.sleep(8)
    print("Home shows:", [n[0] for n in screen()][:12], flush=True)
    try:
        results.append(f"PASS no voice yet: {check_no_voice_yet(out)}")
    except Exception as e:
        results.append(f"FAIL no voice yet: {e}")
    print(results[-1], flush=True)
    for language, card, button, voice_id in VOICES:
        try:
            add(language, card, button)
            if voice_id:
                # Android may stop the install job and run it again later
                # (RETRY_LATER); only the end counts.
                line = wait_log(rf"Install {re.escape(voice_id)}: (INSTALLED|FAILED) in.*", 420)
                ok = bool(line) and "INSTALLED" in line
                stopped = adb("logcat", "-d", "-v", "brief", check=False).count(f"Install {voice_id}: RETRY_LATER")
                if stopped:
                    line = f"{line}, after Android stopped the job {stopped} time(s)"
                    print(stopped_jobs(), flush=True)
                results.append(f"{'PASS' if ok else 'FAIL'} add {card}: {line or 'not installed in 7 minutes'}")
            else:
                time.sleep(3)
                results.append(f"PASS add {card}")
        except Exception as e:
            results.append(f"FAIL add {card}: {e}")
        print(results[-1], flush=True)
    for case in SPEECH:
        try:
            results.append(speak(case, out))
        except Exception as e:
            results.append(f"FAIL {case[0]}: {e}")
        print(results[-1], flush=True)
    CRASHES.extend(crash_lines())
    for name, check in (("Hindi text for the English voice", check_writing), ("licence dialog", check_licence), ("the text's language in the reader", check_language), ("pronunciation", check_pronunciation),
                        ("save as audio", check_save_as_audio),
                        ("client: speaks with QVoice", client_plain), ("client: alarm while QVoice is busy", client_alarm),
                        ("client: QVoice crashes", client_crash), ("client: QVoice freezes", client_frozen),
                        ("client: QVoice frozen before it is asked", client_frozen_before)):
        try:
            results.append(f"PASS {name}: {check(out)}")
        except Exception as e:
            results.append(f"FAIL {name}: {e}")
        CRASHES.extend(crash_lines())
        print(results[-1], flush=True)
    log = adb("logcat", "-d", "-v", "brief", check=False)
    with open(f"{out}/logcat.txt", "w", encoding="utf-8") as f:
        f.write(log)
    crashes = list(dict.fromkeys(CRASHES))
    ours = APP in "\n".join(crashes)
    results.append(f"{'FAIL' if ours else 'PASS'} no crash" + (": " + " | ".join(crashes[:6]) if ours else ""))
    print(results[-1], flush=True)
    if any(r.startswith("FAIL") for r in results):
        # What the engine said, for whoever reads this run's log.
        print("\n".join([l for l in log.splitlines() if re.search(r"QVoice|QVCHECK|E/AndroidRuntime|DownloadManager|F/DEBUG", l)][-150:]))
        sys.exit(1)


if __name__ == "__main__":
    main()
