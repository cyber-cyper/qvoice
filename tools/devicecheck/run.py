#!/usr/bin/env python3
"""Checks QVoice's release-type build (releaseCheck) on an Android emulator.

Adds voices the way a user does (the voice library, tap Download, wait), then
has another app speak with them, and looks at what came out. It is there for
what unit tests can't see: R8 removing something native code needs, the
downloads from QVoice's own releases, Android's download and job services.
How a voice SOUNDS still needs ears; the speech recogniser in listen.py only
shows that the words are there.

Usage: run.py <qvoice.apk> <client.apk> <folder for the WAV files>
"""
import array, math, re, subprocess, sys, time, wave
import xml.etree.ElementTree as ET

APP = "com.riniso.qvoice.debug"
CLIENT = "com.riniso.qvoice.devicecheck"

# (language to open the library on, the card's title, its button, voice id)
VOICES = [
    ("ta", "Tamil (Indic Tiny)", "Download", "indic-tiny-ta"),
    ("hi", "Hindi (Indic Tiny)", "Download", "indic-tiny-hi"),
    ("en", "Indian English (Indic Tiny)", "Download", "indic-tiny-en"),
    ("kk", "Raya, fast (Piper)", "Download", "vits-piper-kk_KZ-raya-x_low"),
    ("ur", "Urdu (Basic)", "Add", None),  # added on the spot, no install job
]
# (id, language, part of the voice name or None for the default, text, shortest and longest plausible seconds)
SPEECH = [
    ("builtin", "en-US", "kitten-nano-en", "Hello! This is the built-in voice.", 1, 6),
    ("tamil", "ta-IN", None, "நாளை office-ல் project report கொடுக்க வேண்டும். ₹500 கோடி.", 3, 14),
    ("hindi", "hi-IN", None, "कल doctor के साथ meeting है। सरकार ने ₹1.5 लाख करोड़ दिए। बैठक 10:30 PM पर है।", 5, 20),
    ("indianenglish", "en-IN", "indic-tiny-en", "Your SBI account was credited with ₹1,50,000 on 24/12/2026 at 10:30 AM.", 5, 20),
    ("kazakh", "kk-KZ", None, "Сәлеметсіз бе! Сізбен танысқаныма қуаныштымын.", 1, 9),
    ("urdu", "ur", None, "آپ سے مل کر خوشی ہوئی۔", 1, 6),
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


def wait_log(pattern, seconds):
    end = time.time() + seconds
    while time.time() < end:
        m = re.search(pattern, adb("logcat", "-d", "-v", "brief", check=False))
        if m:
            return m.group(0)
        time.sleep(3)
    return None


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


def main():
    apk, client, out = sys.argv[1:4]
    # The emulator's launcher is slow to start and its "isn't responding" box
    # would cover the app. A crash of ours is found in the log, not on screen.
    adb("shell", "settings", "put", "global", "hide_error_dialogs", "1")
    adb("install", "-r", apk)
    adb("install", "-r", client)
    adb("logcat", "-G", "8M", check=False)
    adb("logcat", "-c", check=False)
    results = []
    adb("shell", "am", "start", "-W", "-n", f"{APP}/com.riniso.qvoice.ui.MainActivity")
    time.sleep(8)
    print("Home shows:", [n[0] for n in screen()][:12], flush=True)
    for language, card, button, voice_id in VOICES:
        try:
            add(language, card, button)
            if voice_id:
                line = wait_log(rf"Install {re.escape(voice_id)}: \S+ in.*", 420)
                ok = bool(line) and "INSTALLED" in line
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
    log = adb("logcat", "-d", "-v", "brief", check=False)
    with open(f"{out}/logcat.txt", "w", encoding="utf-8") as f:
        f.write(log)
    crashes = [l for l in log.splitlines() if ("FATAL EXCEPTION" in l or "Fatal signal" in l or f"Process: {APP}" in l)]
    ours = APP in "\n".join(crashes)
    results.append(f"{'FAIL' if ours else 'PASS'} no crash" + (": " + " | ".join(crashes[:6]) if ours else ""))
    print(results[-1], flush=True)
    if any(r.startswith("FAIL") for r in results):
        # What the engine said, for whoever reads this run's log.
        print("\n".join([l for l in log.splitlines() if re.search(r"QVoice|QVCHECK|E/AndroidRuntime|DownloadManager|F/DEBUG", l)][-150:]))
        sys.exit(1)


if __name__ == "__main__":
    main()
