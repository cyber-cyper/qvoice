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
    ("ur", "ur-PK", "Urdu", "Urdu", "9486b822c6be1103966d55516ba5a2665797fda0", [(0, M), (1, M)]),
    ("ig", "ig-NG", "Igbo", "Igbo", "7efabd378ee912022056ca5361696a7b4f950d30", [(5, M), (3, M)]),
    ("ne", "ne-NP", "Nepali", "Nepali", "882311307b9a9dfa19b5548f4be9edad851a4e4c", [(0, F), (1, M)]),
    ("ht", "ht-HT", "Haitian Creole", "Haitian-Creole", "e184d3954f44dda265b4e372ba23b137efc47516", [(0, M)]),
    ("tw", "tw-GH", "Twi (Asante)", "Twi-Asante", "756fa212153a578000ba4ef45946bb6a0b111f23", [(2, M), (1, M)]),
    ("om", "om-ET", "Oromo", "Oromo", "d8c33862aaf1bc470d8d30d8b303c8c0653e3cee", [(1, M)]),
]

# Whose recordings a voice learned from, all CC BY-SA 4.0 on open.bible; checked
# language by language on 25 December 2026 (docs/CATALOGUE.md). "and its audio
# partners": Biblica's Bible, partner not confirmed for that language.
_DAVAR = "Biblica, Inc. and Davar Partners International"
RECORDINGS = {
    **{c: _DAVAR for c in ("yo", "ln", "nd", "ee", "ckb", "hil", "ne")},
    **{c: "Biblica, Inc." for c in ("sn", "lg")},
    **{c: "Biblica, Inc. and its audio partners" for c in ("sw", "ha", "ny", "ki", "luo", "hne", "tw", "om")},
    "ig": "Biblica, Inc., Davar Partners International and Hosanna",
    "ur": "Davar Partners International and Bridge Connectivity Solutions Pvt. Ltd. (Indian Revised Version)",
    "ht": "Ron Smith (Bib Sen An)",
}
# Biblica's own sentence, asked for on every derived work; its trademark stays out of the voices' names.
BIBLICA = "The original work by Biblica, Inc. is available for free at www.biblica.com and open.bible."

# Limits where the recogniser, not the voice, is the weak side. Haitian Creole:
# it hears the words but writes them in French ("Sepandan, se pou chak moun" ->
# "cepandant c'est pour chaque moun"; run 51762369395), so 0.33 is a good voice.
MAX_CER = {"ne": 0.25, "ht": 0.40, "om": 0.20}


def credit(code):
    return f"recordings: {RECORDINGS[code]}. " + (BIBLICA if "Biblica" in RECORDINGS[code] else "The original work is on open.bible.")


def holder(code):
    return "OpenBibleTTS, changed for QVoice · " + credit(code)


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
        "license": {"name": "CC BY-SA 4.0", "holder": holder(code), "url": f"https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-{hf}"},
        "source": {"url": f"https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-{hf}/tree/{revision}"},
    }


if __name__ == "__main__":  # writes the manifests the app's tests and the catalogue read
    import json, os
    assert all(len(holder(v[0])) <= 256 for v in VOICES)
    packs = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "packs")
    for v in VOICES:
        d = os.path.join(packs, pack_id(v[0]))
        os.makedirs(d, exist_ok=True)
        with open(os.path.join(d, "qvoice-voice.json"), "w", encoding="utf-8") as f:
            json.dump(manifest(v), f, indent=2, ensure_ascii=False)
            f.write("\n")
        print(d)
