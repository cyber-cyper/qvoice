#!/usr/bin/env python3
"""
Writes tools/packs/indic-tiny-<code>/ for the Indic Tiny languages (roadmap
L1, D-063, D-068): QVoice's indic-tiny.json and qvoice-voice.json for each,
and pins.json (the publisher's revision and the SHA-256 of every file the
pack takes, from its MANIFEST.json) for Install-IndicTiny.ps1.

Input: a folder with one subfolder per language as the owner's download of
23 Dec 2026 made it (indic-tiny-configs.zip): <repo name>/config.json,
MANIFEST.json, revision.txt. Tamil is checked, not rewritten: its
indic-tiny.json must come out identical to the one the research verified.

    python tools/packs/make_indic_packs.py <configs folder>

Standard library only.
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PACKS = os.path.join(ROOT, "tools", "packs")

# code -> (repo suffix, English name). Order: by speakers in India, English last (slice 56).
LANGUAGES = {
    "hi": ("hindi", "Hindi"), "bn": ("bengali", "Bengali"), "mr": ("marathi", "Marathi"),
    "te": ("telugu", "Telugu"), "gu": ("gujarati", "Gujarati"), "kn": ("kannada", "Kannada"),
    "or": ("odia", "Odia"), "ml": ("malayalam", "Malayalam"), "pa": ("punjabi", "Punjabi"),
    "as": ("assamese", "Assamese"), "en": ("english", "Indian English"),
}
FILES = ("onnx/text_encoder.onnx", "onnx/flow_decoder.onnx", "onnx/vocoder.onnx", "LICENSE.md")
SOURCES = {"lim": "IISc LIMMITS/SYSPIN (CC BY 4.0)", "rasa": "AI4Bharat Rasa (CC BY 4.0)"}


def convert(c):
    """The publisher's config.json -> QVoice's indic-tiny.json (as for Tamil, D-063)."""
    assert c["format"] == "indic-tiny-tts/1"
    v = c["vocab"]
    assert v["mode"] == "chr" and v["add_blank"] is True
    syms = v["symbols"]
    assert syms[:2] == ["<blank>", "<unk>"] and all(s.startswith("c:") and len(s) == 3 for s in syms[2:])
    cond = c["model_cfg"]["cond"]
    syn, ids = c["synthesis"], c["ids"]
    return {
        "schema": 1,
        "language_id": ids["language"],
        "symbols": "".join(s[2:] for s in syms[2:]),
        "speakers": [
            {"sid": sid, "model_speaker": ids["speakers"][c["voices"][role]],
             "length_scale": syn["length_scale"][c["voices"][role]]}
            for sid, role in enumerate(("female", "male"))
        ],
        "style": ids["styles"][syn["style"]],
        "mel_channels": c["model_cfg"]["n_feats"],
        "cond_dim": cond["lang_dim"] + cond["spk_dim"] + cond["style_dim"],
        "mel_mean": c["mel_stats"][0],
        "mel_std": c["mel_stats"][1],
        "n_fft": c["vocoder"]["head"]["n_fft"],
        "hop": c["vocoder"]["head"]["hop_length"],
        "flow_steps": syn["n_timesteps"],
        "noise_scale": syn["temperature"],
        "sentence_pause_ms": round(syn["sentence_pause_s"] * 1000),
    }


def sources_of(config):
    voices = config["voices"]
    return sorted({SOURCES["lim" if "_lim_" in voices[r] else "rasa"] for r in ("female", "male")})


def write_pins(code, repo_name, config, manifest, revision):
    """pins.json: the publisher's revision and the SHA-256 of every file the pack takes (Install/Build scripts)."""
    write(os.path.join(PACKS, f"indic-tiny-{code}", "pins.json"), {
        "repo": f"sulabhkatiyar/indic-tiny-tts-{repo_name}", "revision": revision,
        "files": {f: manifest["files"][f] for f in FILES},
        "voices": config["voices"], "sources": sources_of(config),
    })


def credit(sources):
    """The voice card's credit line: model author, recordings, vocoder (all CC BY 4.0 but the MIT vocoder)."""
    recordings = " and ".join(s.split(" (")[0] for s in sources)
    return f"Sulabh Katiyar (Indic Tiny TTS model) · recordings: {recordings} · vocoder: Vocos (MIT)"


def read(folder, repo):
    d = os.path.join(folder, repo)
    config = json.load(open(os.path.join(d, "config.json"), encoding="utf-8-sig"))
    manifest = json.load(open(os.path.join(d, "MANIFEST.json"), encoding="utf-8-sig"))
    revision = open(os.path.join(d, "revision.txt"), encoding="utf-8-sig").read().strip()
    assert len(revision) == 40 and all(ch in "0123456789abcdef" for ch in revision), revision
    return config, manifest, revision


def write(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    folder = sys.argv[1]

    # Tamil first: the converter must reproduce what the research verified.
    config, manifest, revision = read(folder, "tamil")
    tamil = json.load(open(os.path.join(PACKS, "indic-tiny-ta", "indic-tiny.json"), encoding="utf-8"))
    tamil.pop("_comment")
    assert convert(config) == tamil, "converter no longer reproduces the verified Tamil config"
    # Its indic-tiny.json and qvoice-voice.json stay as the research made them;
    # only pins.json is written, so Build-IndicTinyArchives.ps1 can pack Tamil
    # too (slice 53, owner released Tamil on 24 Dec 2026). The pins must be the
    # research's own (Install-IndicTinyTamil.ps1), which they are at this revision.
    assert revision == "17681b67fe591d4594a9d2da2efe116ce49575fd", revision
    write_pins("ta", "tamil", config, manifest, revision)

    vocoder = None
    for code, (repo_name, name) in LANGUAGES.items():
        config, manifest, revision = read(folder, repo_name)
        repo = f"sulabhkatiyar/indic-tiny-tts-{repo_name}"
        assert config["language"] == code, (code, config["language"])
        # The same architecture as the Tamil pack the engine was checked with.
        assert config["model_cfg"] == read(folder, "tamil")[0]["model_cfg"], code
        pins = {f: manifest["files"][f] for f in FILES}
        vocoder = vocoder or pins["onnx/vocoder.onnx"]
        assert pins["onnx/vocoder.onnx"] == vocoder, f"{code}: a different vocoder"
        out = os.path.join(PACKS, f"indic-tiny-{code}")
        os.makedirs(out, exist_ok=True)

        indic = {"schema": 1, "_comment": (
            f"QVoice's description of Indic Tiny TTS {name} ({repo}, revision {revision}), converted from its "
            "config.json by tools/packs/make_indic_packs.py (the converter that reproduces the research-verified "
            "Tamil config). Read by the app (IndicTinyConfig); see docs/ARCHITECTURE.md D-063, D-068.")}
        indic.update({k: val for k, val in convert(config).items() if k != "schema"})
        write(os.path.join(out, "indic-tiny.json"), indic)

        voices = config["voices"]
        sources = sorted({SOURCES["lim" if "_lim_" in voices[r] else "rasa"] for r in ("female", "male")})
        # The same manifest goes into the catalogue (make_catalog.py drops
        # "source"), so it follows the catalogue's rules: the licence name is
        # one the app has the text of ("CC BY 4.0", the acoustic model's), and
        # the credit line names everyone CC BY 4.0 asks to be credited, plus
        # the MIT vocoder. Named like the other voices ("Kazakh (Piper)"):
        # language first, then the model family; no "(trial)", the card's
        # Preview line says that (slice 44).
        write(os.path.join(out, "qvoice-voice.json"), {
            "schema": 1,
            "id": f"indic-tiny-{code}",
            "family": "indic_tiny",
            "name": f"{name} (Indic Tiny)",
            "version": 1,
            "sampleRate": config["sample_rate"],
            "languages": [f"{code}-IN"],
            "quality": "normal",
            "espeakData": "none",
            "files": {
                "model": "flow_decoder.onnx",
                "vocoder": "vocoder.onnx",
                "extra": {"text_encoder": "text_encoder.onnx", "config": "indic-tiny.json"},
            },
            "speakers": [
                {"sid": 0, "key": "female", "name": "Female", "gender": "female"},
                {"sid": 1, "key": "male", "name": "Male", "gender": "male"},
            ],
            "defaultSpeaker": "female",
            "license": {
                "name": "CC BY 4.0",
                "holder": credit(sources),
                "url": f"https://huggingface.co/{repo}",
            },
            "source": {"url": f"https://huggingface.co/{repo}/tree/{revision}"},
        })
        write_pins(code, repo_name, config, manifest, revision)
        print(code, revision[:8], len(indic["symbols"]), "characters,", sources)


if __name__ == "__main__":
    main()
