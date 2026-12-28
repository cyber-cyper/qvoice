#!/usr/bin/env python3
"""
Packs Piper voices that read with a spelling table instead of eSpeak NG
(D-079): RULE_VOICES in voices.py. In two steps:

    make_rule_packs.py describe <piper1-gpl>
        writes tools/packs/<pack>/piper-rules.json from Piper's tables, and the
        texts PiperRulesTest compares with Piper's own code. The results are in
        the repository, where the app's tests read them.
    make_rule_packs.py build <folder with recogniser, udhr and piper1-gpl> <output folder>
        (GitHub, needs Hugging Face) checks each voice's card and sound numbers
        against that file, lets Omnilingual ASR listen, and writes the archives.
        The model itself is not changed.
"""
import glob, json, os, re, sys, tarfile, time, unicodedata
from voices import HIFI_CREDIT, PIPER_REVISION, RULE_VOICES, page

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
# Measured in run 52295708047: brings each speaker to about -21 dB, like the other Piper packs.
GAINS = {"xh_ZA-google-medium": {2: 0.507, 3: 0.716, 0: 0.49}, "st_ZA-google-medium": {0: 1.02, 1: 2.11}, "tn_ZA-google-medium": {2: 1.72, 3: 2.16}}
MAX_CER = 0.16
FIXTURE = f"{ROOT}/app/src/test/resources/piper/rules.tsv"


def pack_id(v):
    return "piper-" + v.voice.removesuffix("-medium")


def sounds(ipa):
    return "".join(c for c in unicodedata.normalize("NFD", ipa) if c not in "\u0361\u035c ")


def describe(piper):
    sys.path.insert(0, f"{piper}/src")
    from piper_tts.phoneme_ids import DEFAULT_PHONEME_ID_MAP as ids
    from piper_tts.phonemize_rules import RulesPhonemizer
    rows = []
    for v in RULE_VOICES:
        code = v.tag[:2]
        table = json.load(open(f"{piper}/src/piper_tts/rules/{code}.json", encoding="utf-8"))
        assert not {"tones", "lexicon"} & table.keys(), "PiperRules.kt doesn't know these"
        graphemes = {unicodedata.normalize("NFC", g): i for g, i in table["graphemes"].items()}
        used = set("^_$ .,!?:;") | {c for i in [*graphemes.values(), *(r["ipa"] for r in table["rules"])] for c in sounds(i)}
        out = {
            "schema": 1, "language": code,
            "source": f"{v.voice}, rhasspy/piper-voices at {PIPER_REVISION}; spelling table: piper1-gpl rules/{code}.json, GPL-3.0-or-later, see RULES-LICENSE.txt",
            "apostrophe": "'" if any("'" in g for g in graphemes) else "",
            "noise_scale": 0.5, "length_scale": 1.0, "noise_w": 0.333, "sentence_pause_ms": 150,
            "speakers": [{"model": sid, "gain": GAINS[v.voice][sid]} for sid, _, _ in v.speakers],
            "symbols": {c: ids[c][0] for c in sorted(used)},
            "graphemes": graphemes,
            "rules": [{k: r[k] for k in ("grapheme", "left", "right", "ipa") if k in r} for r in table["rules"]],
        }
        assert all(len(ids[c]) == 1 for c in used)
        os.makedirs(f"{ROOT}/tools/packs/{pack_id(v)}", exist_ok=True)
        with open(f"{ROOT}/tools/packs/{pack_id(v)}/piper-rules.json", "w", encoding="utf-8", newline="\n") as f:
            json.dump(out, f, ensure_ascii=False, indent=1)
            f.write("\n")
        reference = RulesPhonemizer(code)
        for text in TEXTS[code]:
            rows.append(f"{code}\t{text}\t{''.join(''.join(s) + ' ' for s in reference.phonemize(text)).strip()}\n")
    os.makedirs(os.path.dirname(FIXTURE), exist_ok=True)
    with open(FIXTURE, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Made by tools/piper/make_rule_packs.py describe: what piper1-gpl's phonemize_rules.py makes of each text.\n")
        f.writelines(rows)


# The Universal Declaration of Human Rights, articles 1 to 3 (translations at unicode.org/udhr), and words that try every rule.
TEXTS = {
    "xh": ["Bonke abantu bazalwa bekhululekile belingana ngesidima nangokweemfanelo.", "Bonke abantu banesiphiwo sesazela nesizathu sokwenza isenzo ongathanda ukuba senziwe kumzalwane wakho.",
           "Wonke umntu unelungelo lokuphila, elokukhululeka nelokukhuseleka.", "Iqaqa laziqikaqika kwaze kwaqhawaka uqhoqhoqha.", "ingcinga nkcenkceshela inxeba, unxano: ncwaba!",
           "Ing'ang'ane ng’ombe intshontsho utshintsho", "Mhlawumbi nyhani-nyhani; ngxolo? Krwela, dyobha, tyhila, rhabaxa, zhunguza"],
    "st": ["Batho bohle ba tswetswe ba lokolohile mme ba lekana ka botho le ditokelo.", "Ba tswetswe le monahano le letswalo mme ba tlamehile ho phedisana le ba bang ka moya wa boena.",
           "E mong le e mong o na le tokelo ya ho phela, ya bolokolohi le ya tshireletseho mothong wa hae.", "Ntja ya ka e nyenyane; nnyeo, senngwa: nka nqa!", "Pjhatla tjhelete, fjela bjalo kgotso tlhaho hlapa qhala"],
    "tn": ["Batho botlhe ba tsetswe ba gololosegile le go lekalekana ka seriti le ditshwanelo.", "Ba abetswe go akanya le maikutlo, mme ba tshwanetse go direlana ka mowa wa bokaulengwe.",
           "Mongwe le mongwe o na le tshwanelo ya go tshela, ya kgololosego, le ya go babalesega.", "Tšhaba e tšile; bošêng, kgôsi nka ncinca nqa?", "Tlhapi tlala tshimo tsala phologolo khai ngwana nyaa"],
}


def check(v, tools, hear, mp):
    import numpy as np
    import onnxruntime as ort
    from huggingface_hub import hf_hub_download
    from piper_tts.phonemize_rules import RulesPhonemizer
    locale, name, quality = v.voice.split("-")
    get = lambda f: hf_hub_download("rhasspy/piper-voices", f"{locale[:2]}/{locale}/{name}/{quality}/{f}", revision=PIPER_REVISION)
    model, card = get(v.voice + ".onnx"), get("MODEL_CARD")
    published = json.load(open(get(v.voice + ".onnx.json"), encoding="utf-8"))
    ours = json.load(open(f"{ROOT}/tools/packs/{pack_id(v)}/piper-rules.json", encoding="utf-8"))
    mp.check_card(v, open(card, encoding="utf-8").read())
    assert published["phoneme_type"] == "rules" and published["espeak"]["voice"] == ours["language"]
    assert all(published["phoneme_id_map"][s] == [i] for s, i in ours["symbols"].items()), "other sound numbers"
    assert all(ours[k] == published["inference"][k] for k in ("noise_scale", "length_scale", "noise_w")), "other settings"
    session, reference, rate = ort.InferenceSession(model), RulesPhonemizer(ours["language"]), published["audio"]["sample_rate"]
    assert rate == 22050 and {i.name for i in session.get_inputs()} == {"input", "input_lengths", "scales", "sid"} and session.get_outputs()[0].name == "output"
    for (sid, who, gender), speaker in zip(v.speakers, ours["speakers"]):
        assert sid == speaker["model"]
        errors, clips, spent = [], [], 0.0
        for s in mp.sentences(tools, v.text, 12):
            ids = [ours["symbols"][c] for c in " ".join("".join(x) for x in reference.phonemize(s))]
            ids = [ours["symbols"]["^"], 0] + [x for i in ids for x in (i, 0)] + [ours["symbols"]["$"]]
            start = time.perf_counter()
            x = session.run(["output"], {"input": np.array([ids], np.int64), "input_lengths": np.array([len(ids)], np.int64),
                                         "scales": np.array([0.5, 1.0, 0.333], np.float32), "sid": np.array([sid], np.int64)})[0].squeeze() * speaker["gain"]
            spent += time.perf_counter() - start
            clips.append(x)
            errors.append(mp.cer(s, hear(x, rate)))
        x = np.concatenate(clips)
        print(f"CHECK {v.voice} speaker {sid}: CER mean {np.mean(errors):.3f} median {np.median(errors):.3f}, pitch {mp.pitch(x, rate):.0f} Hz, {mp.level(x):.1f} dB, "
              f"peak {np.abs(x).max():.2f}, RTF {spent / (len(x) / rate):.3f}", flush=True)
        assert np.median(errors) <= MAX_CER, f"{v.voice} speaker {sid} got worse"
    return model, card


def build(tools, out):
    sys.path.insert(0, f"{tools}/piper1-gpl/src")
    import make_packs as mp
    hear = mp.recogniser(tools)
    os.makedirs(out, exist_ok=True)
    for v in RULE_VOICES:
        model, card = check(v, tools, hear, mp)
        readme = f"{out}/README.txt"
        with open(readme, "w", encoding="utf-8") as f:
            f.write(f"""{pack_id(v)} for QVoice (https://github.com/cyber-cyper/qvoice)

The voice is {v.voice}, unchanged, from
{page(v)}
Its recordings: Google and North-West University, https://www.openslr.org/32/,
CC BY-SA 4.0, see MODEL_CARD. Fine-tuned from {HIFI_CREDIT}.
The voice (model.onnx) is passed on here under CC BY-SA 4.0.

piper-rules.json was made for QVoice from the voice's settings and the spelling
table rules/{v.tag[:2]}.json of https://github.com/OHF-Voice/piper1-gpl
and is under that project's licence, GPL-3.0-or-later. The table's own sources:
RULES-SOURCE.txt; their licences: RULES-LICENSE.txt.
""")
        files = {"README.txt": readme, "MODEL_CARD": card, "RULES-LICENSE.txt": f"{tools}/piper1-gpl/src/piper_tts/rules/LICENSE", "RULES-SOURCE.txt": f"{tools}/piper1-gpl/src/piper_tts/rules/SOURCE",
                 "piper-rules.json": f"{ROOT}/tools/packs/{pack_id(v)}/piper-rules.json", "model.onnx": model}
        archive = f"{out}/{pack_id(v)}.tar.bz2"
        with tarfile.open(archive, "w:bz2", compresslevel=9) as t:
            for name, path in files.items():
                data = open(path, "rb")
                i = tarfile.TarInfo(f"{pack_id(v)}/{name}")
                i.size, i.mode = os.path.getsize(path), 0o644
                t.addfile(i, data)
        os.remove(readme)
        print("PACK", pack_id(v), os.path.getsize(archive), flush=True)


if __name__ == "__main__":
    {"describe": describe, "build": build}[sys.argv[1]](*sys.argv[2:])
