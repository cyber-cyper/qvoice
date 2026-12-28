#!/usr/bin/env python3
"""
Builds app/src/main/assets/catalog.json — the voices QVoice offers for download.

Every measured number (archive size, sha256, top-level folder, installed size)
comes from the real archive, never from typing: run

    python tools/catalog/make_catalog.py --archives DIR

where DIR holds the downloaded .tar.bz2 files of QVoice's own releases (D-069):
https://github.com/cyber-cyper/qvoice/releases/tag/voices-4 (unchanged copies of
sherpa-onnx's tts-models archives, D-073) and, for the Indian voices, https://github.com/cyber-cyper/qvoice/releases/tag/voices-1
voices-2 (Tamil), voices-3 (Indian English) and voices-5 (the EveryVoice languages
and Afrikaans, D-074). An archive that isn't in DIR keeps its numbers from the
present catalogue when its address is the same (a published release never
changes), or takes them from

    python tools/catalog/make_catalog.py --measure DIR > measured.jsonl
    python tools/catalog/make_catalog.py --measured measured.jsonl

--measure reads and checks the archives where they are (the job that builds a
release prints it) and writes nothing. For every voice the script also checks,
inside the archive:

  * every file the manifest names exists (what the app checks after install);
  * the bundled espeak-ng-data is byte-identical to the copy QVoice ships
    (app/src/main/assets/bundled/espeak-ng-data.zip) when the voice is marked
    espeakData "shared" — otherwise sharing it would change pronunciation;
  * an Indian voice's indic-tiny.json and an EveryVoice voice's everyvoice.json
    are byte-identical to the ones in tools/packs/ that the app's tests read.

What it cannot check is how a voice sounds: that is the sandbox validation
(ASR round trip, pitch, speed) recorded in docs/CATALOGUE.md. Add a voice here
only after it passed that and its licence was checked.

Standard library only.
"""
import argparse
import hashlib
import json
import os
import sys
import tarfile
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "app", "src", "main", "assets", "catalog.json")
SHARED_ESPEAK_ZIP = os.path.join(ROOT, "app", "src", "main", "assets", "bundled", "espeak-ng-data.zip")
# Kokoro, Supertonic and Piper: unchanged copies of sherpa-onnx's tts-models
# archives (D-073). A new voice from there first needs a release of ours: the
# app must never download a file someone else can change.
BASE_URL = "https://github.com/cyber-cyper/qvoice/releases/download/voices-4/"
# The Indian voices (D-069). Its assets are never replaced: a changed
# voice goes into voices-2, with a new manifest version.
VOICES_1_URL = "https://github.com/cyber-cyper/qvoice/releases/download/voices-1/"
VOICES_2_URL = "https://github.com/cyber-cyper/qvoice/releases/download/voices-2/"  # Tamil (slice 54)
VOICES_3_URL = "https://github.com/cyber-cyper/qvoice/releases/download/voices-3/"  # Indian English (slice 57)
VOICES_5_URL = "https://github.com/cyber-cyper/qvoice/releases/download/voices-5/"  # EveryVoice languages, Afrikaans (slice 65)
VOICES_6_URL = "https://github.com/cyber-cyper/qvoice/releases/download/voices-6/"  # Piper voices with a clean chain (slice 68)
VOICES_7_URL = "https://github.com/cyber-cyper/qvoice/releases/download/voices-7/"  # Arabic (slice 70)
PACKS = os.path.join(ROOT, "tools", "packs")
sys.path.insert(0, os.path.join(ROOT, "tools", "piper"))
import voices as piper_packs  # noqa: E402

# Bump whenever the catalogue content changes.
CATALOG_VERSION = 11

# speedHint: how fast a voice runs relative to the built-in voice (Kitten nano
# fp32 = 1.0), measured on a Galaxy M31 (Exynos 9611, 4 threads) in the
# 0.2.2/0.3.0 phone logs: built-in 1.5x real time, Piper medium 2.8x, Kokoro
# 0.25x. Supertonic wasn't measured on the phone: estimated from a same-run
# sandbox benchmark (0.56x the built-in voice there) scaled by the phone/sandbox
# gap the measured voices showed (larger models lose more on a phone) -> 0.45.
# The app predicts "speed on this phone" = built-in speed x hint until the
# voice has spoken there and been measured (engine/SpeedBook.kt).

# ---------------------------------------------------------------------------
# Kokoro v1.0 multi-language (Apache-2.0, hexgrad). Speaker ids are the order
# of the model's speaker_names metadata (checked against model.onnx).
# Grades are the author's "overall grade" from Kokoro-82M/VOICES.md; Spanish
# and Brazilian Portuguese are ungraded there.
# ---------------------------------------------------------------------------
KOKORO_SPEAKERS = (
    "af_alloy af_aoede af_bella af_heart af_jessica af_kore af_nicole af_nova af_river af_sarah af_sky "
    "am_adam am_echo am_eric am_fenrir am_liam am_michael am_onyx am_puck am_santa "
    "bf_alice bf_emma bf_isabella bf_lily bm_daniel bm_fable bm_george bm_lewis "
    "ef_dora em_alex ff_siwis hf_alpha hf_beta hm_omega hm_psi if_sara im_nicola "
    "jf_alpha jf_gongitsune jf_nezumi jf_tebukuro jm_kumo pf_dora pm_alex pm_santa "
    "zf_xiaobei zf_xiaoni zf_xiaoxiao zf_xiaoyi zm_yunjian zm_yunxi zm_yunxia zm_yunyang em_santa"
).split()
KOKORO_GRADES = {
    "af_heart": "A", "af_alloy": "C", "af_aoede": "C+", "af_bella": "A-", "af_jessica": "D", "af_kore": "C+",
    "af_nicole": "B-", "af_nova": "C", "af_river": "D", "af_sarah": "C+", "af_sky": "C-", "am_adam": "F+",
    "am_echo": "D", "am_eric": "D", "am_fenrir": "C+", "am_liam": "D", "am_michael": "C+", "am_onyx": "D",
    "am_puck": "C+", "am_santa": "D-", "bf_alice": "D", "bf_emma": "B-", "bf_isabella": "C", "bf_lily": "D",
    "bm_daniel": "D", "bm_fable": "C", "bm_george": "C", "bm_lewis": "D+", "jf_alpha": "C+",
    "jf_gongitsune": "C", "jf_nezumi": "C-", "jf_tebukuro": "C", "jm_kumo": "C-", "zf_xiaobei": "D",
    "zf_xiaoni": "D", "zf_xiaoxiao": "D", "zf_xiaoyi": "D", "zm_yunjian": "D", "zm_yunxi": "D",
    "zm_yunxia": "D", "zm_yunyang": "D", "ff_siwis": "B-", "hf_alpha": "C", "hf_beta": "C", "hm_omega": "C",
    "hm_psi": "C", "if_sara": "C", "im_nicola": "C",
}
# First letter of a speaker name -> (BCP-47 tag, espeak-ng voice, extra load settings).
# Japanese ("j") is left out: sherpa-onnx phonemizes Kokoro's Japanese with
# espeak-ng, which cannot read kanji — the ASR round trip came back garbled
# (Kokoro's own pipeline uses a Japanese G2P that sherpa-onnx lacks).
US_LEXICON = ["lexicon-us-en.txt"]
KOKORO_LANGUAGES = {
    "a": ("en-US", "en-us", {"lexicons": US_LEXICON}),
    "b": ("en-GB", "en", {"lexicons": ["lexicon-gb-en.txt"]}),
    "e": ("es", "es", {"lexicons": US_LEXICON}),
    "f": ("fr-FR", "fr", {"lexicons": US_LEXICON}),
    "h": ("hi-IN", "hi", {"lexicons": US_LEXICON}),
    "i": ("it-IT", "it", {"lexicons": US_LEXICON}),
    "p": ("pt-BR", "pt-br", {"lexicons": US_LEXICON}),
    # Chinese only: jieba dictionary and the number/date/phone rules (which
    # would turn English digits into Chinese numerals).
    "z": ("zh-CN", "cmn", {"lexicons": US_LEXICON + ["lexicon-zh.txt"], "dictDir": "dict",
                           "ruleFsts": ["date-zh.fst", "number-zh.fst", "phone-zh.fst"]}),
}


def grade_quality(grade):
    if grade is None:
        return "normal"
    if grade.startswith("A"):
        return "very_high"
    if grade in ("B+", "B", "B-", "C+"):
        return "high"
    if grade.startswith("C"):
        return "normal"
    return "low"


def display_name(key):
    return key.split("_", 1)[1].capitalize()


# Speakers left out after the sandbox validation (docs/CATALOGUE.md).
KOKORO_EXCLUDED = {
    "zf_xiaoni": "ASR round trip garbled (CER 0.67; the other Chinese voices 0-0.2)",
}


def kokoro():
    speakers = []
    for sid, key in enumerate(KOKORO_SPEAKERS):
        lang = KOKORO_LANGUAGES.get(key[0])
        if lang is None or key in KOKORO_EXCLUDED:
            continue
        speakers.append({
            "sid": sid, "key": key, "name": display_name(key),
            "gender": "female" if key[1] == "f" else "male",
            "languages": [lang[0]],
            "quality": grade_quality(KOKORO_GRADES.get(key)),
        })
    # Order in the voice list: best grade first within each language (ungraded
    # counts as C), then speaker id. Among equal qualities the first one is
    # what QVoice picks as a language's default, so af_heart (A) leads.
    grades = ["A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D+", "D", "D-", "F+"]
    speakers.sort(key=lambda s: (list(KOKORO_LANGUAGES).index(s["key"][0]),
                                 grades.index(KOKORO_GRADES.get(s["key"], "C")), s["sid"]))
    language_config = {}
    for tag, espeak, extra in KOKORO_LANGUAGES.values():
        cfg = {"espeakVoice": espeak}
        cfg.update(extra)
        language_config[tag] = cfg
    return {
        "archive": "kokoro-multi-lang-v1_0",
        "manifest": {
            "schema": 1, "id": "kokoro-multi-lang-v1_0", "family": "kokoro", "name": "Kokoro", "version": 1,
            "sampleRate": 24000, "languages": [v[0] for v in KOKORO_LANGUAGES.values()], "quality": "high",
            "files": {"model": "model.onnx", "tokens": "tokens.txt", "voices": "voices.bin"},
            "espeakData": "shared", "speakers": speakers, "defaultSpeaker": "af_heart",
            "license": {"name": "Apache-2.0", "holder": "hexgrad (Kokoro-82M)",
                        "url": "https://huggingface.co/hexgrad/Kokoro-82M"},
            "languageConfig": language_config,
        },
        "summary": "Natural, expressive voices in English (US and UK), Hindi, Spanish, French, Italian, "
                   "Portuguese (Brazil) and Chinese. Needs a recent phone.",
        "speedHint": 0.17,
    }


# ---------------------------------------------------------------------------
# Supertonic 3 (Supertone Inc.; model weights under OpenRAIL-M, which users
# must accept: it carries use restrictions). 10 voice styles, 31 languages,
# language chosen per request. Styles 0-4 female, 5-9 male (checked by pitch).
# Region tags only where a language is spoken mainly in one country.
# ---------------------------------------------------------------------------
SUPERTONIC_LANGUAGES = [
    "en", "ko-KR", "ja-JP", "ar", "bg-BG", "cs-CZ", "da-DK", "de", "el-GR", "es", "et-EE", "fi-FI",
    "fr", "hi-IN", "hr-HR", "hu-HU", "id-ID", "it-IT", "lt-LT", "lv-LV", "nl", "pl-PL", "pt", "ro-RO",
    "ru", "sk-SK", "sl-SI", "sv-SE", "tr-TR", "uk-UA", "vi-VN",
]


def supertonic():
    archive = "sherpa-onnx-supertonic-3-tts-int8-2026-05-11"
    speakers = [{"sid": i, "key": f"f{i + 1}", "name": f"F{i + 1}", "gender": "female"} for i in range(5)]
    speakers += [{"sid": 5 + i, "key": f"m{i + 1}", "name": f"M{i + 1}", "gender": "male"} for i in range(5)]
    return {
        "archive": archive,
        "manifest": {
            "schema": 1, "id": archive, "family": "supertonic", "name": "Supertonic 3", "version": 1,
            "sampleRate": 44100, "languages": SUPERTONIC_LANGUAGES, "quality": "high",
            # Supertonic loads its seven files by role ("extra"); "model" only
            # satisfies the manifest schema and names the largest of them.
            "files": {
                "model": "vector_estimator.int8.onnx",
                "extra": {
                    "duration_predictor": "duration_predictor.int8.onnx",
                    "text_encoder": "text_encoder.int8.onnx",
                    "vector_estimator": "vector_estimator.int8.onnx",
                    "vocoder": "vocoder.int8.onnx",
                    "tts_json": "tts.json",
                    "unicode_indexer": "unicode_indexer.bin",
                    "voice_style": "voice.bin",
                },
            },
            "espeakData": "none", "speakers": speakers, "defaultSpeaker": "f1",
            "license": {"name": "OpenRAIL-M", "holder": "Supertone Inc.",
                        "url": "https://huggingface.co/Supertone/supertonic-3"},
        },
        "summary": "Ten voices that speak 31 languages, including Hindi, Arabic, Korean, Japanese, "
                   "Russian and most European languages.",
        "acceptance": "openrail-m",
        "speedHint": 0.45,
    }


# ---------------------------------------------------------------------------
# Piper voices by Bryce Beattie: trained on public-domain recordings
# (LibriVox; LJ Speech), published in rhasspy/piper-voices (MIT). Only voices
# trained from scratch or from each other — never the "lessac"-based ones,
# whose Blizzard 2013 data is licensed for research only.
# ---------------------------------------------------------------------------
def piper(archive, key, name, gender, tag, recordings):
    return {
        "archive": archive,
        "manifest": {
            "schema": 1, "id": archive, "family": "vits", "name": f"{name} (Piper)", "version": 1,
            "sampleRate": 22050, "languages": [tag], "quality": "normal",
            "files": {"model": archive.replace("vits-piper-", "") + ".onnx", "tokens": "tokens.txt"},
            "espeakData": "shared",
            "speakers": [{"sid": 0, "key": key, "name": name, "gender": gender}],
            "defaultSpeaker": key,
            "license": {"name": "MIT", "holder": "Bryce Beattie · rhasspy/piper-voices",
                        "url": "https://huggingface.co/rhasspy/piper-voices"},
        },
        "summary": f"Clear, fast voice that suits any phone. Public-domain recordings ({recordings}).",
        "speedHint": 1.8,
    }


# ---------------------------------------------------------------------------
# Piper voices in languages no other voice covers (roadmap L3, licence check of
# 23 Dec 2026 in docs/CATALOGUE.md). Both trained from scratch, so no "lessac"
# inheritance; the recordings' licences are CC BY 4.0 and CC BY-SA 3.0 ES,
# commercial use allowed. Sample rate, speakers and ids come from each
# archive's .onnx.json (checked when this was written).
# ---------------------------------------------------------------------------
def piper_voice(archive, name, tag, sample_rate, quality, speakers, default, license, summary, speed_hint):
    return {
        "archive": archive,
        "manifest": {
            "schema": 1, "id": archive, "family": "vits", "name": name, "version": 1,
            "sampleRate": sample_rate, "languages": [tag], "quality": quality,
            "files": {"model": archive.replace("vits-piper-", "") + ".onnx", "tokens": "tokens.txt"},
            "espeakData": "shared",
            "speakers": speakers,
            "defaultSpeaker": default,
            "license": license,
        },
        "summary": summary,
        "speedHint": speed_hint,
    }


# ---------------------------------------------------------------------------
# Indian voices: Indic Tiny TTS by Sulabh Katiyar (roadmap L1/L2, D-063,
# D-068, D-069), one pack per language, packed from the publisher's pinned
# files into QVoice's releases voices-1 and, for Tamil, voices-2, for Indian English, voices-3. The manifest is the pack's own
# tools/packs/indic-tiny-<code>/qvoice-voice.json (written by
# tools/packs/make_indic_packs.py; the debug installer pushes the same file),
# minus "source", which the catalogue schema doesn't carry. All twelve are
# released (owner, 24 Dec 2026; voices/VoiceRelease.kt can withdraw one).
#
# speedHint 1.6: sandbox RTF (2 threads), Hindi, 8 sentences per voice
# against Piper LJ medium (hint 1.8) in alternating runs: Indic Tiny
# 0.081-0.087, LJ 0.068-0.086 -> 1.5-1.8 per pair; 1.6 is the lower middle,
# because on a phone the vocoder's inverse STFT runs in Kotlin, not numpy.
# All twelve languages share one architecture and one vocoder (make_indic_packs.py
# asserts both), so one hint fits all; the phone measures the real speed after
# the first sentence (engine/SpeedBook.kt).
# ---------------------------------------------------------------------------
INDIC_TINY_LANGUAGES = [  # by speakers in India, as in make_indic_packs.py
    ("hi", "Hindi"), ("bn", "Bengali"), ("mr", "Marathi"), ("te", "Telugu"), ("gu", "Gujarati"),
    ("kn", "Kannada"), ("or", "Odia"), ("ml", "Malayalam"), ("pa", "Punjabi"), ("as", "Assamese"),
    ("ta", "Tamil"), ("en", "Indian English"),  # last: they joined later, from their own releases
]


def indic_tiny(code, name):
    pack = os.path.join(PACKS, f"indic-tiny-{code}")
    with open(os.path.join(pack, "qvoice-voice.json"), encoding="utf-8") as fh:
        manifest = json.load(fh)
    manifest.pop("source")
    assert manifest["id"] == f"indic-tiny-{code}" and manifest["languages"] == [f"{code}-IN"], code
    return {
        "archive": manifest["id"],
        "base": {"ta": VOICES_2_URL, "en": VOICES_3_URL}.get(code, VOICES_1_URL),
        "manifest": manifest,
        "summary": "English with an Indian accent, a female and a male voice; reads rupees, lakhs and "
                   "Indian names well. Fast enough for any phone." if code == "en" else
                   f"A female and a male {name} voice from a small model made for Indian languages; "
                   "fast enough for any phone.",
        "speedHint": 1.6,
        "same_as": {"indic-tiny.json": os.path.join(pack, "indic-tiny.json")},
    }


# ---------------------------------------------------------------------------
# EveryVoice voices (OpenBibleTTS, McGill/Mila; roadmap L6, D-074), one pack
# per language in voices-5. Manifest, speakers and credits come from
# tools/openbible/voices.py by way of tools/packs/everyvoice-<code>/.
# By number of speakers, roughly.
#
# speedHint 2.2: sandbox RTF (2 threads), published Urdu and Swahili packs
# against Piper LJ medium (hint 1.8) in four alternating runs, 25 December 2026:
# 0.045-0.054 against 0.071-0.086, so 1.6 times as fast -> 2.9; lowered because
# the inverse STFT, partly left out there, runs in Kotlin on a phone (as for the
# Indian voices). The phone measures the real speed after the first sentence.
# ---------------------------------------------------------------------------
EVERYVOICE_LANGUAGES = [
    ("ur", "Urdu"), ("sw", "Swahili"), ("ha", "Hausa"), ("yo", "Yoruba"), ("ig", "Igbo"), ("om", "Oromo"), ("ne", "Nepali"), ("ln", "Lingala"),
    ("sn", "Shona"), ("ny", "Chichewa"), ("hne", "Chhattisgarhi"), ("tw", "Twi"), ("ht", "Haitian Creole"), ("lg", "Luganda"), ("ckb", "Central Kurdish"),
    ("hil", "Hiligaynon"), ("ki", "Kikuyu"), ("ee", "Ewe"), ("luo", "Dholuo"), ("nd", "Northern Ndebele"),
]
COUNT = {1: "One", 2: "Two", 3: "Three", 4: "Four"}


def everyvoice(code, name):
    pack = os.path.join(PACKS, f"everyvoice-{code}")
    with open(os.path.join(pack, "qvoice-voice.json"), encoding="utf-8") as fh:
        manifest = json.load(fh)
    manifest.pop("source")
    assert manifest["id"] == f"everyvoice-{code}" and manifest["languages"][0].split("-")[0] == code, code
    genders = [s.get("gender") for s in manifest["speakers"]]
    f, m, n = genders.count("female"), genders.count("male"), len(genders)
    if f and m:
        who = f"{COUNT[f]} female and {COUNT[m].lower()} male {name} voice{'s' if m > 1 else ''}"
    else:
        who = f"{COUNT[n]} {'male ' if m == n else 'female ' if f == n else ''}{name} voice{'s' if n > 1 else ''}"
    return {
        "archive": manifest["id"],
        "base": VOICES_5_URL,
        "manifest": manifest,
        "summary": who + (", reading Urdu script" if code == "ur" else "") + ". A small model, fast enough for any phone.",
        "speedHint": 2.2,
        "same_as": {"everyvoice.json": os.path.join(pack, "everyvoice.json")},
    }


def afrikaans():
    """Mimic 3's Afrikaans voice (roadmap L6): the three clearest of its nine speakers, all women (docs/CATALOGUE.md).
    The model card names Google and North-West University's recordings (OpenSLR 32), CC BY-SA 4.0."""
    archive = "vits-mimic3-af_ZA-google-nwu_low"
    return {
        "archive": archive,
        "base": VOICES_5_URL,
        "manifest": {
            "schema": 1, "id": archive, "family": "vits", "name": "Afrikaans (Mimic 3)", "version": 1,
            "sampleRate": 22050, "languages": ["af-ZA"], "quality": "low",
            "files": {"model": "af_ZA-google-nwu_low.onnx", "tokens": "tokens.txt"},
            "espeakData": "shared",
            "speakers": [{"sid": sid, "key": f"female{i or ''}", "name": f"Female{f' {i}' if i else ''}", "gender": "female"} for sid, i in ((2, 0), (6, 2), (3, 3))],
            "defaultSpeaker": "female",
            "license": {"name": "CC BY-SA 4.0", "holder": "Mycroft AI (Mimic 3 voice) · recordings: Google and North-West University (OpenSLR 32)",
                        "url": "https://github.com/MycroftAI/mimic3-voices"},
        },
        "summary": "Three female Afrikaans voices, fast enough for any phone. Trained on recordings by Google and North-West University.",
        "speedHint": 1.8,
    }


# ---------------------------------------------------------------------------
# Piper voices QVoice packs itself (slice 68, D-078), described in
# tools/piper/voices.py. All Piper medium, so Piper medium's speed.
# ---------------------------------------------------------------------------
def clean_piper(v):
    archive = piper_packs.pack_id(v)
    keys, speakers = set(), []
    for sid, name, gender in v.speakers:
        key = name.lower().replace(" ", "")
        assert key not in keys, archive
        keys.add(key)
        speakers.append({"sid": sid, "key": key, "name": name, "gender": gender})
    # The model that adds the short vowels to Arabic text (D-080).
    vowels = {"extra": {"vowels": "vowels.onnx"}} if v is piper_packs.ARABIC else {}
    return {
        "archive": archive,
        "base": VOICES_7_URL if v is piper_packs.ARABIC else VOICES_6_URL,
        "manifest": {
            "schema": 1, "id": archive, "family": "vits", "name": f"{v.name} (Piper)", "version": 1,
            "sampleRate": 22050, "languages": [v.tag], "quality": "normal",
            "files": {"model": archive[len("piper-"):] + ".onnx", "tokens": "tokens.txt", **vowels},
            "espeakData": "shared",
            "speakers": speakers, "defaultSpeaker": speakers[0]["key"],
            "license": piper_packs.license(v),
        },
        "summary": piper_packs.summary(v),
        "speedHint": 1.8,
    }


# ---------------------------------------------------------------------------
# Piper voices with a spelling table instead of eSpeak NG (slice 69, D-079).
# The model is Piper medium, run by QVoice's own code on ONNX Runtime.
# ---------------------------------------------------------------------------
def rule_piper(v):
    archive = "piper-" + v.voice.removesuffix("-medium")
    # The app counts the offered speakers from 0; piper-rules.json has the model's own numbers.
    speakers = [{"sid": i, "key": name.lower().replace(" ", ""), "name": name, "gender": gender} for i, (_, name, gender) in enumerate(v.speakers)]
    return {
        "archive": archive,
        "base": VOICES_6_URL,
        "manifest": {
            "schema": 1, "id": archive, "family": "piper_rules", "name": f"{v.name} (Piper)", "version": 1,
            "sampleRate": 22050, "languages": [v.tag], "quality": "normal",
            "files": {"model": "model.onnx", "extra": {"config": "piper-rules.json"}},
            "espeakData": "none",
            "speakers": speakers, "defaultSpeaker": speakers[0]["key"],
            "license": piper_packs.license(v),
        },
        "summary": piper_packs.summary(v),
        "speedHint": 1.8,
    }


def talromur_license(voice):
    """Talrómur 1's recordings are CC BY 4.0 on CLARIN-IS (handle 20.500.12537/104), and so are the
    Piper models trained on them that Reykjavík University published there (/312); checked 23 Dec 2026.
    The credit names who recorded it (Reykjavík University with RÚV, the national broadcaster)."""
    return {"name": "CC BY 4.0",
            "holder": "Reykjavík University and RÚV (Talrómur recordings) · voice: rhasspy/piper-voices",
            "url": f"https://huggingface.co/rhasspy/piper-voices/blob/main/is/is_IS/{voice}/medium/MODEL_CARD"}


KAZAKH_LICENSE = {"name": "CC BY 4.0", "holder": "ISSAI, Nazarbayev University (KazakhTTS recordings) · voice: rhasspy/piper-voices",
                  "url": "https://github.com/IS2AI/Kazakh_TTS"}

# speedHint: sandbox RTF against Piper LJ medium (hint 1.8) on the same run:
# issai high 0.415 vs 0.072 -> 0.31; x_low 0.048 -> 2.7 (docs/CATALOGUE.md).
VOICES = [
    kokoro(),
    supertonic(),
    piper("vits-piper-en_US-ljspeech-medium", "lj", "LJ", "female", "en-US", "LJ Speech"),
    piper("vits-piper-en_US-kristin-medium", "kristin", "Kristin", "female", "en-US", "LibriVox"),
    piper("vits-piper-en_US-norman-medium", "norman", "Norman", "male", "en-US", "LibriVox"),
    piper("vits-piper-en_US-john-medium", "john", "John", "male", "en-US", "LibriVox"),
    piper("vits-piper-en_GB-cori-medium", "cori", "Cori", "female", "en-GB", "LibriVox"),
    # Speaker ids from speaker_id_map: 0 KazakhTTS2_M2, 1 KazakhTTS_M1_Iseke,
    # 2 KazakhTTS2_F3, 3 KazakhTTS_F1_Raya, 4 KazakhTTS2_F1, 5 KazakhTTS2_F2.
    # Listed best round trip first (Raya leads, so she is the default).
    piper_voice(
        "vits-piper-kk_KZ-issai-high", "Kazakh (Piper)", "kk-KZ", 22050, "high",
        [{"sid": 3, "key": "raya", "name": "Raya", "gender": "female"},
         {"sid": 2, "key": "f3", "name": "F3", "gender": "female"},
         {"sid": 4, "key": "f1", "name": "F1", "gender": "female"},
         {"sid": 5, "key": "f2", "name": "F2", "gender": "female"},
         {"sid": 1, "key": "iseke", "name": "Iseke", "gender": "male"},
         {"sid": 0, "key": "m2", "name": "M2", "gender": "male"}],
        "raya", KAZAKH_LICENSE,
        "Six Kazakh voices, four female and two male, trained on the KazakhTTS recordings. Needs a recent phone.",
        0.31),
    piper_voice(
        "vits-piper-kk_KZ-raya-x_low", "Raya, fast (Piper)", "kk-KZ", 16000, "low",
        [{"sid": 0, "key": "raya", "name": "Raya", "gender": "female"}],
        "raya", KAZAKH_LICENSE,
        "One Kazakh voice, small and fast enough for any phone; plainer sound than the six-voice download.",
        2.7),
    piper_voice(
        "vits-piper-ca_ES-upc_pau-x_low", "Pau (Piper)", "ca-ES", 16000, "low",
        [{"sid": 0, "key": "pau", "name": "Pau", "gender": "male"}],
        "pau",
        {"name": "CC BY-SA 3.0 ES", "holder": "UPC TALP Research Center (FestCat recordings) · voice: rhasspy/piper-voices",
         "url": "https://huggingface.co/rhasspy/piper-voices/blob/main/ca/ca_ES/upc_pau/x_low/MODEL_CARD"},
        "A Catalan voice, small and fast enough for any phone; plain sound. Trained on the UPC FestCat recordings.",
        2.7),
    # Icelandic (slice 46): the best female and the best male of the four
    # Talrómur voices in the ASR round trip (docs/CATALOGUE.md); Búi and Ugla
    # were clearly weaker. Piper medium, so Piper medium's speed.
    piper_voice(
        "vits-piper-is_IS-salka-medium", "Salka (Piper)", "is-IS", 22050, "normal",
        [{"sid": 0, "key": "salka", "name": "Salka", "gender": "female"}],
        "salka", talromur_license("salka"),
        "An Icelandic female voice, fast enough for any phone. Trained on the Talrómur recordings.",
        1.8),
    piper_voice(
        "vits-piper-is_IS-steinn-medium", "Steinn (Piper)", "is-IS", 22050, "normal",
        [{"sid": 0, "key": "steinn", "name": "Steinn", "gender": "male"}],
        "steinn", talromur_license("steinn"),
        "An Icelandic male voice, fast enough for any phone. Trained on the Talrómur recordings.",
        1.8),
] + [indic_tiny(code, name) for code, name in INDIC_TINY_LANGUAGES] + [afrikaans()] + [everyvoice(code, name) for code, name in EVERYVOICE_LANGUAGES] + [clean_piper(v) for v in piper_packs.VOICES + [piper_packs.ARABIC]] + [rule_piper(v) for v in piper_packs.RULE_VOICES]


def required_files(m):
    f = m["files"]
    out = [f["model"]] + [f[k] for k in ("tokens", "voices", "vocoder", "dictDir") if k in f]
    out += f.get("lexicons", []) + f.get("ruleFsts", []) + list(f.get("extra", {}).values())
    for cfg in m.get("languageConfig", {}).values():
        out += cfg.get("lexicons", []) + ([cfg["dictDir"]] if "dictDir" in cfg else []) + cfg.get("ruleFsts", [])
    return sorted(set(out))


def shared_espeak_hashes():
    with zipfile.ZipFile(SHARED_ESPEAK_ZIP) as z:
        return {i.filename: hashlib.sha256(z.read(i)).hexdigest() for i in z.infolist() if not i.is_dir()}


def measure(path, voice, shared):
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for block in iter(lambda: fh.read(1 << 20), b""):
            h.update(block)
    m = voice["manifest"]
    names, installed, espeak, checked = set(), 0, {}, set()
    tops = set()
    with tarfile.open(path, "r:bz2") as t:
        for member in t:
            name = member.name[2:] if member.name.startswith("./") else member.name
            tops.add(name.split("/")[0])
            if len(tops) != 1:
                sys.exit(f"{voice['archive']}: expected one top-level folder, found {sorted(tops)}")
            rel = name.split("/", 1)[1] if "/" in name else ""
            if not rel:
                continue
            if member.issym() or member.islnk():
                sys.exit(f"{voice['archive']}: contains a link ({name}); the installer skips links")
            names.add(rel.rstrip("/"))
            if member.isfile() and rel in voice.get("same_as", {}):
                with open(voice["same_as"][rel], "rb") as fh:
                    if t.extractfile(member).read() != fh.read():
                        sys.exit(f"{voice['archive']}: {rel} differs from {voice['same_as'][rel]}")
                checked.add(rel)
            if member.isfile():
                if rel.startswith("espeak-ng-data/"):
                    espeak[rel[len("espeak-ng-data/"):]] = hashlib.sha256(t.extractfile(member).read()).hexdigest()
                    if m["espeakData"] == "shared":
                        continue
                installed += member.size
    missing = [f for f in required_files(m) if f not in names] + sorted(set(voice.get("same_as", {})) - checked)
    if missing:
        sys.exit(f"{voice['archive']}: archive lacks {missing}")
    # QVoice's own Piper packs leave the data out: it is the app's to bring (D-078).
    if voice.get("base") in (VOICES_6_URL, VOICES_7_URL):
        assert not espeak, voice["archive"]
        shared = {}
    if m["espeakData"] == "shared" and shared is None:
        sys.exit(f"{voice['archive']}: {os.path.relpath(SHARED_ESPEAK_ZIP, ROOT)} is needed to check it")
    if m["espeakData"] == "shared" and espeak != shared:
        diff = sorted(set(espeak.items()) ^ set(shared.items()))[:5]
        sys.exit(f"{voice['archive']}: espeak-ng-data differs from the shared copy, e.g. {diff}")
    return {"sha256": h.hexdigest(), "size": os.path.getsize(path), "root": tops.pop(), "installed": installed}


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--archives", help="folder with downloaded .tar.bz2 files")
    ap.add_argument("--measured", help="what --measure printed about archives that aren't here")
    ap.add_argument("--measure", metavar="DIR", help="only check and measure the archives in DIR")
    args = ap.parse_args()
    # Not in the repository (tools/get-binaries.ps1 fetches it), and an EveryVoice archive doesn't need it.
    shared = shared_espeak_hashes() if os.path.isfile(SHARED_ESPEAK_ZIP) else None

    def archive_in(folder, voice):
        path = os.path.join(folder, voice["archive"] + ".tar.bz2")
        return path if os.path.isfile(path) else None

    if args.measure:
        for voice in VOICES:
            path = archive_in(args.measure, voice)
            if path:
                print(json.dumps({"archive": voice["archive"], **measure(path, voice, shared)}))
        return
    measured = {}
    if args.measured:
        with open(args.measured, encoding="utf-8") as fh:
            measured = {m.pop("archive"): m for m in map(json.loads, fh)}
    with open(OUT, encoding="utf-8") as fh:
        published = {e["download"]["url"]: {**e["download"], "installed": e["installedSize"]} for e in json.load(fh)["voices"]}
    entries = []
    for voice in VOICES:
        url = voice.get("base", BASE_URL) + voice["archive"] + ".tar.bz2"
        path = args.archives and archive_in(args.archives, voice)
        got = measure(path, voice, shared) if path else measured.get(voice["archive"]) or published.get(url)
        if got is None:
            sys.exit(f"{voice['archive']}: neither its archive nor its numbers are here")
        entry = {
            "manifest": voice["manifest"],
            "download": {"url": url, "sha256": got["sha256"],
                         "size": got["size"], "format": "tar.bz2", "root": got["root"]},
            "installedSize": got["installed"],
            "summary": voice["summary"],
            "speedHint": voice["speedHint"],
        }
        if voice.get("acceptance"):
            entry["acceptance"] = voice["acceptance"]
        entries.append(entry)
        print(f"{voice['archive']:48} {got['size'] / 1e6:7.1f} MB download, {got['installed'] / 1e6:7.1f} MB installed, "
              f"{len(voice['manifest'].get('speakers', []))} speakers, sha256 {got['sha256'][:12]}")
    with open(OUT, "w", encoding="utf-8") as fh:
        json.dump({"schema": 1, "version": CATALOG_VERSION, "voices": entries}, fh, indent=1, ensure_ascii=False)
        fh.write("\n")
    print(f"wrote {os.path.relpath(OUT, ROOT)}")


if __name__ == "__main__":
    main()
