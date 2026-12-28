#!/usr/bin/env python3
"""How well Piper's rule-table voices are understood (Xhosa, Sesotho, Setswana),
before QVoice builds an engine part for them. Reads the same sentences to the
same recogniser as make_packs.py, with Piper's own rules as the reference.

    check_rules.py <folder with recogniser, udhr and piper1-gpl>
"""
import json, sys, time
import numpy as np
import onnxruntime as ort
from huggingface_hub import hf_hub_download
import make_packs as mp
from voices import HIFI, PIPER_REVISION, Voice

RULES = [
    Voice("xh_ZA-google-medium", "xh-ZA", "xho", HIFI, "CC BY-SA 4.0", "Xhosa", None),
    Voice("st_ZA-google-medium", "st-ZA", "sot", HIFI, "CC BY-SA 4.0", "Sesotho", None),
    Voice("tn_ZA-google-medium", "tn-ZA", "tsn", HIFI, "CC BY-SA 4.0", "Setswana", None),
]

tools = sys.argv[1]
sys.path.insert(0, f"{tools}/piper1-gpl/src")
from piper_tts.phonemize_rules import RulesPhonemizer  # noqa: E402

hear = mp.recogniser(tools)
for v in RULES:
    locale, name, quality = v.voice.split("-")
    get = lambda f: hf_hub_download("rhasspy/piper-voices", f"{locale[:2]}/{locale}/{name}/{quality}/{f}", revision=PIPER_REVISION)
    config = json.load(open(get(v.voice + ".onnx.json"), encoding="utf-8"))
    mp.check_card(v, open(get("MODEL_CARD"), encoding="utf-8").read())
    session = ort.InferenceSession(get(v.voice + ".onnx"))
    phonemes, table = RulesPhonemizer(locale[:2]), config["phoneme_id_map"]
    scales, rate = config["inference"], config["audio"]["sample_rate"]
    print(f"INFO {v.voice}: type {config.get('phoneme_type')}, {config['num_speakers']} speakers, {rate} Hz, inputs {[i.name for i in session.get_inputs()]}, "
          f"scales {scales}")
    texts = mp.sentences(tools, v.text, 12)
    for speaker, sid in config["speaker_id_map"].items():
        errors, clips, spent = [], [], 0.0
        for s in texts:
            ids, missing = [1], []
            for p in "".join("".join(x) for x in phonemes.phonemize(s)):
                if p in table:
                    ids += [0, *table[p]]
                else:
                    missing.append(p)
            ids += [0, 2]
            if missing:
                print("MISSING", v.voice, missing)
            start = time.perf_counter()
            x = session.run(None, {"input": np.array([ids], np.int64), "input_lengths": np.array([len(ids)], np.int64),
                                   "scales": np.array([scales["noise_scale"], scales["length_scale"], scales["noise_w"]], np.float32),
                                   "sid": np.array([sid], np.int64)})[0].squeeze()
            spent += time.perf_counter() - start
            clips.append(x)
            heard = hear(x, rate)
            errors.append(mp.cer(s, heard))
            if errors[-1] > 0.3:
                print(f"UNCLEAR {v.voice} {sid} {errors[-1]:.2f}: {s} ||| {heard}")
        x = np.concatenate(clips)
        print(f"CHECK {v.voice} speaker {sid} ({speaker}): CER mean {np.mean(errors):.3f} median {np.median(errors):.3f}, pitch {mp.pitch(x, rate):.0f} Hz, "
              f"{mp.level(x):.1f} dB, peak {np.abs(x).max():.2f}, RTF {spent / (len(x) / rate):.3f}", flush=True)
