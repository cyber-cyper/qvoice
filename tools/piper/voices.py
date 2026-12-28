"""Piper voices QVoice packs itself (D-078): which ones, from where, whose recordings.

Only voices whose whole training chain allows commercial use, by Piper's own
list (docs/COMMERCIAL_USE.md in OHF-Voice/piper1-gpl, read 26 December 2026):
trained from scratch, or fine-tuned from `rdh` (CC0) or `hifi_tts_92` (CC BY
4.0). Many were retrained in late 2026 and kept their names, so the files in
sherpa-onnx's releases are the old, research-only ones: never take those.
make_packs.py reads each voice's MODEL_CARD and stops if it says otherwise.

Tried on 26 December 2026 and left out (run 51944235423, letters the recogniser
got wrong): no_NO-nvcc (20-42 %), and the weaker of two similar voices:
pt_BR-faber, it_IT-paola, ru_RU-denis, nl_NL-ronnie, es_ES-davefx, fr_FR-upmc.
pt_PT-tugão (19-23 %): too often misheard to offer.
uk_UA-ukrainian_tts takes letters, not eSpeak NG's sounds. uz_UZ-cv30fd02 was
no longer in the repository; whatever the reason, not ours to bring back.
"""
from collections import namedtuple

F, M = "female", "male"
RDH, HIFI, SCRATCH, LIBRITTS = "rdh", "hifi_tts_92", "scratch", "LibriTTS-R"

# voice: name in rhasspy/piper-voices; tag: BCP-47; text: file of the Universal
# Declaration of Human Rights to test with; license: of its own recordings;
# name: as the library shows it; speakers: (speaker in the model, name, gender),
# best first; the other speakers of a model were clearly less well understood.
Voice = namedtuple("Voice", "voice tag text base license name speakers")

PIPER = [
    # Languages that had only a robotic Basic voice.
    Voice("no_NO-talesyntese-medium", "nb-NO", "nob", RDH, "CC0", "Norwegian", [(0, "Male", M)]),
    Voice("si_LK-google-medium", "si-LK", "sin", HIFI, "CC BY-SA 4.0", "Sinhala", [(8, "Female", F), (5, "Female 2", F)]),
    Voice("eu_ES-maider-medium", "eu-ES", "eus", HIFI, "CC BY 4.0", "Maider", [(0, "Maider", F)]),
    Voice("eu_ES-antton-medium", "eu-ES", "eus", RDH, "CC BY 4.0", "Antton", [(0, "Antton", M)]),
    Voice("cy_GB-bu_tts-medium", "cy-GB", "cym", HIFI, "CC0 or CC BY", "Welsh", [(1, "Female", F), (2, "Male", M)]),
    Voice("tt_RU-issai_female-medium", "tt-RU", "tat", HIFI, "CC BY 4.0", "Tatar", [(0, "Female", F)]),
    # Languages that had only Supertonic (and Kokoro), too slow for many phones.
    Voice("es_ES-sharvard-medium", "es-ES", "spa", HIFI, "CC BY 3.0", "Spanish", [(1, "Female", F), (0, "Male", M)]),
    Voice("fr_FR-siwis-medium", "fr-FR", "fra", HIFI, "CC BY 4.0", "Siwis", [(0, "Siwis", F)]),
    Voice("fr_FR-gilles-medium", "fr-FR", "fra", RDH, "CC0", "Gilles", [(0, "Gilles", M)]),
    Voice("de_DE-kerstin-medium", "de-DE", "deu_1996", HIFI, "CC0", "Kerstin", [(0, "Kerstin", F)]),
    Voice("de_DE-thorsten-medium", "de-DE", "deu_1996", RDH, "CC0", "Thorsten", [(0, "Thorsten", M)]),
    Voice("it_IT-serena-medium", "it-IT", "ita", SCRATCH, "CC BY 4.0", "Serena", [(0, "Serena", F)]),
    Voice("pt_BR-cadu-medium", "pt-BR", "por_BR", RDH, "CC0", "Cadu", [(0, "Cadu", M)]),
    Voice("ru_RU-natasha-medium", "ru-RU", "rus", HIFI, "CC BY 4.0", "Natasha", [(0, "Natasha", F)]),
    Voice("ru_RU-dmitri-medium", "ru-RU", "rus", HIFI, "CC0", "Dmitri", [(0, "Dmitri", M)]),
    Voice("uk_UA-lada-medium", "uk-UA", "ukr", HIFI, "Apache", "Lada", [(0, "Lada", F)]),
    Voice("pl_PL-gosia-medium", "pl-PL", "pol", HIFI, "CC0", "Gosia", [(0, "Gosia", F)]),
    Voice("pl_PL-darkman-medium", "pl-PL", "pol", RDH, "CC0", "Darkman", [(0, "Darkman", M)]),
    Voice("nl_BE-nathalie-medium", "nl-BE", "nld", HIFI, "CC0", "Nathalie", [(0, "Nathalie", F)]),
    Voice("nl_NL-pim-medium", "nl-NL", "nld", RDH, "CC0", "Pim", [(0, "Pim", M)]),
    Voice("cs_CZ-jirka-medium", "cs-CZ", "ces", HIFI, "CC0", "Jirka", [(0, "Jirka", M)]),
    Voice("sk_SK-lili-medium", "sk-SK", "slk", HIFI, "CC0", "Lili", [(0, "Lili", F)]),
    Voice("hu_HU-anna-medium", "hu-HU", "hun", HIFI, "CC0", "Anna", [(0, "Anna", F)]),
    Voice("hu_HU-imre-medium", "hu-HU", "hun", RDH, "CC0", "Imre", [(0, "Imre", M)]),
    Voice("ro_RO-mihai-medium", "ro-RO", "ron_2006", RDH, "CC0", "Mihai", [(0, "Mihai", M)]),
    Voice("bg_BG-dimitar-medium", "bg-BG", "bul", RDH, "CC0", "Dimitar", [(0, "Dimitar", M)]),
    Voice("el_GR-rapunzelina-medium", "el-GR", "ell_monotonic", HIFI, "CC0", "Rapunzelina", [(0, "Rapunzelina", F)]),
    Voice("fi_FI-harri-medium", "fi-FI", "fin", RDH, "CC0", "Harri", [(0, "Harri", M)]),
    Voice("et_EE-news-medium", "et-EE", "est", HIFI, "CC BY", "Estonian", [(3, "Vesta", F), (0, "Albert", M), (2, "Mari", F), (1, "Kalev", M)]),
    Voice("sv_SE-nst-medium", "sv-SE", "swe", SCRATCH, "CC0", "Swedish", [(0, "Male", M)]),
    Voice("vi_VN-vais1000-medium", "vi-VN", "vie", HIFI, "CC BY 4.0", "Vietnamese", [(0, "Female", F)]),
]

# Not from Piper's collection, but the same kind of model: github.com/alifthi, CC BY 4.0,
# fine-tuned from Piper's LibriTTS-R base (CC BY 4.0, from scratch) on ManaTTS (CC0), FLEURS (CC BY 4.0) and others.
# Speakers 3 to 6 are men with some five minutes of recordings each, 0 is a mix of people (FLEURS).
PERSIAN = Voice("alifthi/persian-TTS", "fa-IR", "pes_1", LIBRITTS, "CC BY 4.0", "Persian", [(2, "Female", F), (1, "Female 2", F)])

VOICES = [PERSIAN] + PIPER

# Reads vowelled text only; arabic_vowels.py adds the vowels (D-080). One man's audiobook in
# classical Arabic. "ar": the written language of every Arab country, not Jordan's Arabic.
ARABIC = Voice("ar_JO-clartts-medium", "ar", "arb", RDH, "CC BY 4.0", "Arabic", [(0, "Male", M)])

# Languages eSpeak NG can't read: Piper's own spelling tables instead (D-079, make_rule_packs.py).
# The other speakers were understood as well or a little less; two or three are enough choice.
RULE_VOICES = [
    Voice("xh_ZA-google-medium", "xh-ZA", "xho", HIFI, "CC BY-SA 4.0", "Xhosa", [(2, "Female", F), (3, "Female 2", F), (0, "Female 3", F)]),
    Voice("st_ZA-google-medium", "st-ZA", "sot", HIFI, "CC BY-SA 4.0", "Sesotho", [(0, "Female", F), (1, "Female 2", F)]),
    Voice("tn_ZA-google-medium", "tn-ZA", "tsn", HIFI, "CC BY-SA 4.0", "Setswana", [(2, "Female", F), (3, "Female 2", F)]),
]


def pack_id(v):
    return "piper-fa_IR-alifthi" if v is PERSIAN else "piper-" + v.voice.replace("ã", "a")


# Pinned: a voice of the same name can be retrained at any time.
PIPER_REVISION = "6992629d6fdfcf57cbf19cae34e747a532a390f6"
PERSIAN_REVISION = "6187d7638c4f22ec8b1ab79a07f7f369ffd94661"
HIFI_CREDIT = "Hi-Fi TTS (NVIDIA, OpenSLR 109, CC BY 4.0)"


def page(v):
    """Where the voice and its model card are, at the revision packed."""
    if v is PERSIAN:
        return f"https://huggingface.co/{v.voice}/tree/{PERSIAN_REVISION}"
    locale, name, quality = v.voice.split("-")
    return f"https://huggingface.co/rhasspy/piper-voices/tree/{PIPER_REVISION}/{locale[:2]}/{locale}/{name}/{quality}"


# Who made the recordings, where a credit is due (CC BY, Apache) or known. The
# address each MODEL_CARD gives is in the notes of release voices-6.
RECORDINGS = {
    "xh_ZA-google-medium": "Recordings: Google and North-West University (OpenSLR 32), CC BY-SA 4.0",
    "st_ZA-google-medium": "Recordings: Google and North-West University (OpenSLR 32), CC BY-SA 4.0",
    "tn_ZA-google-medium": "Recordings: Google and North-West University (OpenSLR 32), CC BY-SA 4.0",
    "ar_JO-clartts-medium": "Recordings: ClArTTS (MBZUAI) · vowels: libtashkeel (Musharraf Omer, MIT)",
    "alifthi/persian-TTS": "Ali Fathi (github.com/alifthi) · recordings: ManaTTS and GPTInformal (CC0), FLEURS (Google) · base: LibriTTS-R (Google)",
    "no_NO-talesyntese-medium": "Recordings: National Library of Norway (Språkbanken)",
    "si_LK-google-medium": "Recordings: Google (OpenSLR 30), CC BY-SA 4.0",
    "eu_ES-maider-medium": "Recordings (synthetic): Itzune's Maider dataset, HiTZ/Aholab, CC BY 4.0",
    "eu_ES-antton-medium": "Recordings (synthetic): Itzune's Antton dataset, HiTZ/Aholab",
    "cy_GB-bu_tts-medium": "Recordings: Language Technologies Unit, Bangor University (techiaith/bu-tts-cy-en)",
    "tt_RU-issai_female-medium": "Recordings: ISSAI, Nazarbayev University (TatarTTS), CC BY 4.0",
    "es_ES-sharvard-medium": "Recordings: Sharvard Corpus (Aubanel, García Lecumberri, Cooke), CC BY 3.0",
    "fr_FR-siwis-medium": "Recordings: SIWIS French Speech Synthesis Database (Honnet, Lazaridis, Garner, Yamagishi), CC BY 4.0",
    "fr_FR-gilles-medium": "Recordings: LibriVox, chosen by Kyubyong Park",
    "de_DE-thorsten-medium": "Recordings: Thorsten Müller (Thorsten-Voice)",
    "it_IT-serena-medium": "Recordings (synthetic): committa/serena-synthetic-it-27h",
    "ru_RU-natasha-medium": "Recordings: SOVA TTS, Natasha, CC BY 4.0",
    "uk_UA-lada-medium": "Recordings: OpenTTS Lada (speech-uk), Apache-2.0",
    "el_GR-rapunzelina-medium": "Recordings: LibriVox, chosen by Kyubyong Park, CC0",
    "fi_FI-harri-medium": "Recordings: LibriVox, chosen by Kyubyong Park",
    "et_EE-news-medium": "Recordings: Speech Corpus of Estonian News Sentences, University of Tartu, CC BY",
    "sv_SE-nst-medium": "Recordings: NST, National Library of Norway (Språkbanken)",
    "vi_VN-vais1000-medium": "Recordings: VAIS-1000 (IEEE DataPort), CC BY 4.0",
}


def license(v):
    """What the app shows: the licence that asks the most, and everybody it asks to name."""
    own, credits = v.license, [RECORDINGS.get(v.voice, "")]
    if own in ("CC0", "CC0 or CC BY"):
        name = "CC BY 4.0" if v.base == HIFI else "CC0 1.0"
    else:
        name = {"Apache": "Apache-2.0", "CC BY": "CC BY 4.0"}.get(own, own)
    if v.base == HIFI:
        credits.append(f"fine-tuned from {HIFI_CREDIT}")
    credits.append("voice: " + ("alifthi/persian-TTS, changed for QVoice" if v is PERSIAN else f"rhasspy/piper-voices, {'packed' if v in RULE_VOICES else 'changed'} for QVoice"))
    return {"name": name, "holder": " · ".join(c for c in credits if c), "url": page(v)}


NAMES = {"nb": "Norwegian", "si": "Sinhala", "eu": "Basque", "cy": "Welsh", "tt": "Tatar", "fa": "Persian", "es": "Spanish", "fr": "French", "de": "German",
         "it": "Italian", "pt": "Brazilian Portuguese", "ru": "Russian", "uk": "Ukrainian", "pl": "Polish", "nl": "Dutch", "cs": "Czech", "sk": "Slovak",
         "hu": "Hungarian", "ro": "Romanian", "bg": "Bulgarian", "el": "Greek", "fi": "Finnish", "et": "Estonian", "sv": "Swedish", "vi": "Vietnamese",
         "xh": "Xhosa", "st": "Sesotho", "tn": "Setswana", "ar": "Arabic"}


def summary(v):
    language = "Flemish" if v.tag == "nl-BE" else NAMES[v.tag.split("-")[0]]
    genders = [g for _, _, g in v.speakers]
    f, m, count = genders.count(F), genders.count(M), {1: "One", 2: "Two", 3: "Three"}
    if len(genders) == 1:
        who = f"A {language} {genders[0]} voice"
    elif f and m:
        who = f"{count[f]} female and {count[m].lower()} male {language} voice{'s' if m > 1 else ''}"
    else:
        who = f"{count[len(genders)]} {language} {genders[0]} voices"
    return who.replace("A Estonian", "An Estonian").replace("A Italian", "An Italian").replace("A Ukrainian", "A Ukrainian") + ", clear and fast enough for any phone."


if __name__ == "__main__":  # voices.py <part> <parts>: the names one job builds
    import sys
    print(*(v.voice for v in VOICES[int(sys.argv[1])::int(sys.argv[2])]))
