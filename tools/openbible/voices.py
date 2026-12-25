"""QVoice's EveryVoice packs (D-074): which model, which speakers.

Model revisions, clarity, pitch and likely gender come from the runs of
25 December 2026 (docs/CATALOGUE.md). A speaker is left out when the
recogniser understood it clearly less well than the others or when it had
only a few minutes of training (Ewe 0, Chhattisgarhi 0). `gender` is None
where pitch and classifier disagree.
"""
F, M = "female", "male"

# code, locale, name, name on Hugging Face, revision, [(speaker in the model, gender)], best first
VOICES = [
    ("sw", "sw-KE", "Swahili", "Swahili", "bf38e81541f4c52b33030cb5ba567466b9f17660", [(0, F), (4, M), (1, M), (5, M)]),
    ("ha", "ha-NG", "Hausa", "Hausa", "940e78261ddd9b662e2ee65664eeceedef86270e", [(0, M), (1, M)]),
    ("yo", "yo-NG", "Yoruba", "Yoruba", "d04635d6df02271bb3ca66abb399e2f2e085966c", [(0, M)]),
    ("sn", "sn-ZW", "Shona", "Shona", "76dd224de0f4f05034b6f4e561f21dd83dd6c102", [(0, M)]),
    ("ny", "ny-MW", "Chichewa", "Chichewa", "116964d266fd65040b92ef6702855468cb2d90b3", [(0, None)]),
    ("lg", "lg-UG", "Luganda", "Luganda", "1d2e602106970e894e33db87411183ddd48d99d4", [(0, M)]),
    ("ln", "ln-CD", "Lingala", "Lingala", "695c3db524c79caced1ddc81cd39580c851ecbc4", [(1, M), (0, M)]),
    ("ki", "ki-KE", "Kikuyu", "Kikuyu", "f884493380679391a6b4253181e5eb9868c30930", [(1, M), (0, M)]),
    ("luo", "luo-KE", "Dholuo", "Dholuo", "fd25b9ab5c5a384d669c4af69f8feed2a1538ecf", [(0, M)]),
    ("nd", "nd-ZW", "Northern Ndebele", "Ndebele", "6b81e862b5f531f323d5d894f375637fa86cd983", [(0, F), (2, M), (1, M)]),
    ("ee", "ee-GH", "Ewe", "Ewe", "ac31279ff6e07d12f8f029679fd17de6de354285", [(3, M), (2, M)]),
    ("ckb", "ckb-IQ", "Central Kurdish", "Central-Kurdish", "768ad89afd82e69254b6d725ebf1988dec0af20f", [(0, M)]),
    ("hil", "hil-PH", "Hiligaynon", "Hiligaynon", "c2b3c3fe45d1b2d47ac5c389a673c37021099e90", [(0, M)]),
    ("hne", "hne-IN", "Chhattisgarhi", "Chhattisgarhi", "f1cc5b3891e12b5f9d2533fafc7e5910e934c978", [(2, M), (1, M)]),
]

# Biblica's own sentence, asked for on every derived work; its trademark stays out of the voices' names.
HOLDER = ("OpenBibleTTS, changed for QVoice · recordings: Biblica, Inc. and Davar Partners International. "
          "The original work by Biblica, Inc. is available for free at www.biblica.com and open.bible.")


def pack_id(code):
    return f"everyvoice-{code}"


def speakers(voice):
    out, seen = [], {}
    for sid, (_, gender) in enumerate(voice[5]):
        key = gender or "voice"
        seen[key] = seen.get(key, 0) + 1
        n = seen[key]
        out.append({"sid": sid, "key": key if n == 1 else f"{key}{n}", "name": key.capitalize() if n == 1 else f"{key.capitalize()} {n}", "gender": gender or "unknown"})
    return out


def manifest(voice):
    code, tag, name, hf, revision, _ = voice
    sp = speakers(voice)
    return {
        "schema": 1, "id": pack_id(code), "family": "everyvoice", "name": f"{name} (EveryVoice)", "version": 1,
        "sampleRate": 22050, "languages": [tag], "quality": "normal", "espeakData": "none",
        "files": {"model": "model.onnx", "vocoder": "vocoder.onnx", "extra": {"config": "everyvoice.json"}},
        "speakers": sp, "defaultSpeaker": sp[0]["key"],
        "license": {"name": "CC BY-SA 4.0", "holder": HOLDER, "url": f"https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-{hf}"},
        "source": {"url": f"https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-{hf}/tree/{revision}"},
    }


if __name__ == "__main__":  # writes the manifests the app's tests and the catalogue read
    import json, os
    assert len(HOLDER) <= 256
    packs = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "packs")
    for v in VOICES:
        d = os.path.join(packs, pack_id(v[0]))
        os.makedirs(d, exist_ok=True)
        with open(os.path.join(d, "qvoice-voice.json"), "w", encoding="utf-8") as f:
            json.dump(manifest(v), f, indent=2, ensure_ascii=False)
            f.write("\n")
        print(d)
