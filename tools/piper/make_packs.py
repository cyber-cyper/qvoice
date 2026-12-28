#!/usr/bin/env python3
"""
Turns Piper voices into packs QVoice's engine loads (D-078). Run by
.github/workflows/piper-voices.yml (Hugging Face needed):

    make_packs.py <folder with recogniser, espeak-ng-data and udhr> <output folder> <voice>...

For each voice of voices.py:
1. its MODEL_CARD must name the base and the licence voices.py expects, and
   no research-only voice (lessac, ryan) anywhere;
2. the model gets the description sherpa-onnx reads, tokens.txt is written from
   its phoneme table, and each speaker a fixed volume inside the model that
   makes all voices about equally loud;
3. the finished files are run by sherpa-onnx itself, the version in the app and
   with the app's eSpeak NG data, reading the Universal Declaration of Human
   Rights, and Omnilingual ASR writes down what it hears.

The archive leaves out eSpeak NG's data (19 MB): the app has it.
"""
import glob, json, os, re, shutil, sys, tarfile, time, traceback, unicodedata
import xml.etree.ElementTree as ET
from collections import Counter
import numpy as np
from voices import ARABIC, HIFI, PERSIAN, PERSIAN_REVISION, PIPER_REVISION, RDH, SCRATCH, VOICES, pack_id

LOUDNESS = -21.0  # dB RMS of speech, about where the Piper voices already in the library are
MAX_CER = 0.16  # as for the EveryVoice packs; Greek, 0.13, was the weakest accepted


def sentences(tools, code, n):
    root = ET.parse(f"{tools}/udhr/data/udhr/udhr_{code}.xml").getroot()
    out = []
    for p in root.iter():
        if p.tag.split("}")[-1] != "para" or not p.text:
            continue
        for s in re.split(r"(?<=[.!?։۔])\s+", " ".join(p.text.split())):
            if 35 <= len(s) <= 140 and not re.search(r"[\d()\[\]«»\"„“”:;*]", s) and s not in out:
                out.append(s)
    assert len(out) >= n, f"{code}: only {len(out)} sentences"
    return out[:: max(1, len(out) // n)][:n]


def cer(a, b):
    a, b = ("".join(c for c in unicodedata.normalize("NFC", s.lower()) if unicodedata.category(c)[0] in "LMN") for s in (a, b))
    p = list(range(len(b) + 1))
    for i, x in enumerate(a, 1):
        q = [i]
        for j, y in enumerate(b, 1):
            q.append(min(p[j] + 1, q[-1] + 1, p[j - 1] + (x != y)))
        p = q
    return p[-1] / max(1, len(a))


def recogniser(folder):
    import sherpa_onnx
    d = glob.glob(f"{folder}/*omnilingual*")[0]
    r = sherpa_onnx.OfflineRecognizer.from_omnilingual_asr_ctc(model=glob.glob(f"{d}/model*.onnx")[0], tokens=f"{d}/tokens.txt", num_threads=4)

    def hear(x, rate):
        s = r.create_stream()
        with Quiet():  # it reports every change of sample rate
            s.accept_waveform(rate, x)
            r.decode_stream(s)
        return s.result.text
    return hear


def pitch(x, rate):
    """Median fundamental frequency (Hz) of the voiced parts."""
    size, found = int(rate * 0.04), []
    loud = np.sqrt(np.mean(x**2))
    for at in range(0, len(x) - 2 * size, size):
        w = x[at : at + 2 * size]
        if np.sqrt(np.mean(w**2)) < loud:
            continue
        w = w - w.mean()
        c = np.correlate(w, w, "full")[len(w) - 1 :]
        lo, hi = int(rate / 400), int(rate / 65)
        k = lo + int(np.argmax(c[lo:hi]))
        if c[k] > 0.5 * c[0]:
            found.append(rate / k)
    return float(np.median(found)) if found else 0.0


def level(x):
    """dB RMS of the parts where somebody speaks."""
    frames = x[: len(x) // 512 * 512].reshape(-1, 512)
    r = np.sqrt((frames**2).mean(1))
    return 20 * np.log10(np.sqrt((r[r > r.max() * 0.1] ** 2).mean()) + 1e-9)


def check_card(v, card):
    low = card.lower()
    if v is PERSIAN:
        assert "license: cc-by-4.0" in low and "libritts-r" in low, "the Persian model card changed"
        return
    training = low.split("## training")[1]
    assert {RDH: "rdh", HIFI: "hifi_tts_92", SCRATCH: "scratch"}[v.base] in training, f"{v.voice}: not trained from {v.base}"
    assert not re.search(r"\b(lessac|ryan|amy)\b", low), f"{v.voice}: a research-only voice in its history"
    letters = lambda s: re.sub(r"[^a-z0-9]", "", s.lower())
    line = letters(next(l for l in card.splitlines() if "license" in l.lower()))
    wanted = letters(v.license)
    spelled = {"ccbysa40": ["ccbysa40", "licensesbysa40", "attributionsharealike40"], "ccby40": ["ccby40", "licensesby40", "attribution40"], "cc0": ["cc0", "publicdomain"],
               "ccby30": ["ccby30", "licensesby30", "attribution30"], "ccby": ["ccby"], "cc0orccby": ["cc0", "ccby"], "apache": ["apache"]}[wanted]
    assert any(s in line for s in spelled), f"{v.voice}: another licence than {v.license}"
    assert "nc" not in re.findall(r"nc|nd(?=\d|$)", line), f"{v.voice}: non-commercial"


def fetch(v):
    """(model, config, model card) of [v], as published."""
    from huggingface_hub import hf_hub_download
    if v is PERSIAN:
        get = lambda f: hf_hub_download(v.voice, f, revision=PERSIAN_REVISION)
        names = json.load(open(get("speakers.json")))
        config = {"num_speakers": len(names), "speaker_id_map": {n: i for i, n in enumerate(names)},
                  "audio": {"sample_rate": json.load(open(get("config.json")))["audio"]["sample_rate"]}, "espeak": {"voice": "fa"},
                  "phoneme_id_map": {s: i for i, s in enumerate(json.load(open(get("symbols.json"), encoding="utf-8"))) if not s.startswith("<")}}
        path = "persian.json"
        json.dump(config, open(path, "w"))
        return get("onnx/model.onnx"), path, get("README.md")
    locale, name, quality = v.voice.split("-")
    get = lambda f: hf_hub_download("rhasspy/piper-voices", f"{locale[:2]}/{locale}/{name}/{quality}/{f}", revision=PIPER_REVISION)
    return get(v.voice + ".onnx"), get(v.voice + ".onnx.json"), get("MODEL_CARD")


def write_tokens(config, path):
    table, lines = config["phoneme_id_map"], []
    known = {}
    for s, i in table.items():
        if len(s) == 1 and s != "\n":  # "aɪ": written as its two sounds anyway
            known[s] = i[0] if isinstance(i, list) else i
    with open(path, "w", encoding="utf-8") as f:
        f.writelines(f"{s} {i}\n" for s, i in known.items())
    return known


def describe(model, config, espeak_voice, gains):
    """The metadata sherpa-onnx's own converter writes (scripts/piper/add_meta_data.py), and the volume."""
    import onnx
    from onnx import helper, numpy_helper
    del model.metadata_props[:]
    for k, x in {"model_type": "vits", "comment": "piper", "language": config.get("language", {}).get("name_english", espeak_voice), "voice": espeak_voice,
                 "version": 1, "has_espeak": 1, "has_g2pw": 0, "n_speakers": config["num_speakers"], "sample_rate": config["audio"]["sample_rate"]}.items():
        p = model.metadata_props.add()
        p.key, p.value = k, str(x)
    if gains:
        out = model.graph.output[0].name
        for node in model.graph.node:
            for i, name in enumerate(node.output):
                if name == out:
                    node.output[i] = out + "_plain"
            for i, name in enumerate(node.input):
                if name == out:
                    node.input[i] = out + "_plain"
        model.graph.initializer.append(numpy_helper.from_array(np.array(gains, np.float32), "qvoice_gains"))
        gain = "qvoice_gains"  # one speaker: [1], fits any output
        if len(gains) > 1:
            assert "sid" in [i.name for i in model.graph.input]
            model.graph.node.append(helper.make_node("Gather", ["qvoice_gains", "sid"], ["qvoice_gain"]))
            gain = "qvoice_gain"
        model.graph.node.append(helper.make_node("Mul", [out + "_plain", gain], [out]))
        onnx.checker.check_model(model)
    return model


class Quiet:
    """Collects what the C++ library prints, to count sounds the voice doesn't know."""

    def __enter__(self):
        import tempfile
        self.file, self.old = tempfile.TemporaryFile(), os.dup(2)
        sys.stderr.flush()
        os.dup2(self.file.fileno(), 2)
        return self

    def __exit__(self, *_):
        os.dup2(self.old, 2)
        os.close(self.old)
        self.file.seek(0)
        self.text = self.file.read().decode("utf-8", "replace")


def engine(pack, model, tools):
    import sherpa_onnx
    vits = sherpa_onnx.OfflineTtsVitsModelConfig(model=f"{pack}/{model}", tokens=f"{pack}/tokens.txt", data_dir=f"{tools}/espeak-ng-data")
    return sherpa_onnx.OfflineTts(sherpa_onnx.OfflineTtsConfig(model=sherpa_onnx.OfflineTtsModelConfig(vits=vits, num_threads=2)))


README = """{id} for QVoice (https://github.com/cyber-cyper/qvoice)

{source}

Changes made for QVoice: tokens.txt and the description inside the model were
added so that sherpa-onnx can run it, and each speaker got a fixed volume. The
model card is unchanged ({card}). eSpeak NG's data, which the voice also needs, comes with the app.
"""


def build(v, tools, out, hear, sources):
    import onnx
    model_file, config_file, card_file = sources or fetch(v)
    config = json.load(open(config_file, encoding="utf-8"))
    card = open(card_file, encoding="utf-8").read()
    if not sources:
        check_card(v, card)
    assert config.get("phoneme_type", "espeak") == "espeak", config["phoneme_type"]
    espeak_voice = config["espeak"]["voice"]
    pack, name = f"{out}/{pack_id(v)}", pack_id(v)[len("piper-"):] + ".onnx"
    shutil.rmtree(pack, ignore_errors=True)
    os.makedirs(pack)
    known = write_tokens(config, f"{pack}/tokens.txt")
    speakers = config["num_speakers"]
    offered = [sid for sid, _, _ in v.speakers]
    texts, extra = sentences(tools, v.text, 12), {}
    say = lambda s: s
    if v is ARABIC:  # needs <tools>/piper1-gpl, at the commit in the workflow
        from arabic_vowels import Vowels
        folder = f"{tools}/piper1-gpl/src/piper_tts/tashkeel"
        say = Vowels(folder)
        extra = {"vowels.onnx": f"{folder}/model.onnx", "VOWELS-LICENSE.txt": f"{folder}/LICENSE"}

    def listen(gains):
        onnx.save(describe(onnx.load(model_file), config, espeak_voice, gains), f"{pack}/{name}")
        rows, unknown, t = [], Counter(), engine(pack, name, tools)
        for sid in offered:
            errors, clips, spent = [], [], 0.0
            for s in texts:
                with Quiet() as q:
                    start = time.perf_counter()
                    a = t.generate(say(s), sid=sid, speed=1.0)
                    spent += time.perf_counter() - start
                unknown.update(re.findall(r"codepoint: \\?U\+(\w+)", q.text))
                x = np.array(a.samples, np.float32)
                clips.append(x)
                heard = hear(x, a.sample_rate)
                errors.append(cer(s, heard))
                if errors[-1] > 0.35:
                    print(f"UNCLEAR {v.voice} {sid} {errors[-1]:.2f}: {s} ||| {heard}")
            x = np.concatenate(clips)
            rows.append(dict(sid=sid, cer=float(np.mean(errors)), median=float(np.median(errors)), level=float(level(x)), peak=float(np.abs(x).max()),
                             pitch=pitch(x, a.sample_rate), rtf=spent / (len(x) / a.sample_rate)))
        return rows, unknown

    rows, unknown = listen(None)
    gains = [1.0] * speakers
    for r in rows:
        # Room for the loudest sound: what goes beyond 1 is cut off.
        gains[r["sid"]] = round(float(min(10 ** ((LOUDNESS - r["level"]) / 20), max(1.0, 0.95 / r["peak"]))), 3)
    rows, unknown = listen(gains)
    ids = {str(i): k for k, i in config.get("speaker_id_map", {}).items()}
    for r in sorted(rows, key=lambda r: r["cer"]):
        print(f"CHECK {v.voice} speaker {r['sid']} ({ids.get(str(r['sid']), '-')}): CER mean {r['cer']:.3f} median {r['median']:.3f}, pitch {r['pitch']:.0f} Hz, "
              f"{r['level']:.1f} dB, peak {r['peak']:.2f}, gain {gains[r['sid']]}, RTF {r['rtf']:.3f}")
        assert r["median"] <= MAX_CER, f"{v.voice} speaker {r['sid']} got worse"
    print(f"INFO {v.voice}: espeak {espeak_voice}, {speakers} speaker(s), {config['audio']['sample_rate']} Hz, sounds it doesn't know: "
          f"{ {chr(int(k, 16)): n for k, n in unknown.items()} or 'none'}, symbols {len(known)}")
    shutil.copyfile(card_file, f"{pack}/MODEL_CARD")
    for f, path in extra.items():
        shutil.copyfile(path, f"{pack}/{f}")
    source = (f"The voice is https://huggingface.co/{v.voice} at revision {PERSIAN_REVISION}, by Ali Fathi, CC BY 4.0." if v is PERSIAN else
              f"The voice is {v.voice} from https://huggingface.co/rhasspy/piper-voices at revision {PIPER_REVISION}. Its recordings: {v.license}, see MODEL_CARD."
              + (" It was fine-tuned from en_US-hifi_tts_92-medium: Hi-Fi Multi-Speaker English TTS Dataset, https://www.openslr.org/109/, CC BY 4.0." if v.base == HIFI else "")
              + ("\n\nvowels.onnx adds the short vowels Arabic is written without: libtashkeel, https://github.com/mush42/libtashkeel, by Musharraf, mush42, MIT,\n"
                 "see VOWELS-LICENSE.txt; unchanged, from https://github.com/OHF-Voice/piper1-gpl." if v is ARABIC else ""))
    with open(f"{pack}/README.txt", "w", encoding="utf-8") as f:
        f.write(README.format(id=pack_id(v), source=source, card="its page on Hugging Face, here as MODEL_CARD" if v is PERSIAN else "MODEL_CARD"))
    archive = f"{pack}.tar.bz2"
    with tarfile.open(archive, "w:bz2", compresslevel=9) as t:
        for f in ["README.txt", "MODEL_CARD", "tokens.txt", name, *extra]:
            i = t.gettarinfo(f"{pack}/{f}", f"{pack_id(v)}/{f}")
            i.mtime, i.uid, i.gid, i.uname, i.gname, i.mode = 0, 0, 0, "", "", 0o644
            with open(f"{pack}/{f}", "rb") as fh:
                t.addfile(i, fh)
    print("PACK", pack_id(v), os.path.getsize(archive), flush=True)
    shutil.rmtree(pack)


if __name__ == "__main__":
    tools, out = sys.argv[1:3]
    os.makedirs(out, exist_ok=True)
    hear, failed = recogniser(tools), []
    for name in sys.argv[3:]:
        # voice=model,config,card: files from disk, to try this script without Hugging Face.
        name, _, files = name.partition("=")
        try:
            build(next(v for v in [ARABIC, *VOICES] if v.voice == name), tools, out, hear, files.split(",") if files else None)
        except Exception:
            traceback.print_exc()
            failed.append(name)
    print("FAILED:", failed or "none")
    sys.exit(bool(failed))
