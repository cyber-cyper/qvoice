"""Piper voices QVoice packs itself (D-078): which ones, from where, whose recordings.

Only voices whose whole training chain allows commercial use, by Piper's own
list (docs/COMMERCIAL_USE.md in OHF-Voice/piper1-gpl, read 26 December 2026):
trained from scratch, or fine-tuned from `rdh` (CC0) or `hifi_tts_92` (CC BY
4.0). Many were retrained in late 2026 and kept their names, so the files in
sherpa-onnx's releases are the old, research-only ones: never take those.
make_packs.py reads each voice's MODEL_CARD and stops if it says otherwise.
"""
from collections import namedtuple

F, M = "female", "male"
RDH, HIFI, SCRATCH, LIBRITTS = "rdh", "hifi_tts_92", "scratch", "LibriTTS-R"

# voice: name in rhasspy/piper-voices; tag: BCP-47; text: file of the Universal
# Declaration of Human Rights to test with; license: of its own recordings.
Voice = namedtuple("Voice", "voice tag text base license")

PIPER = [
    # Languages that had only a robotic Basic voice.
    Voice("no_NO-talesyntese-medium", "nb-NO", "nob", RDH, "CC0"),
    Voice("no_NO-nvcc-medium", "nb-NO", "nob", SCRATCH, "CC0"),
    Voice("si_LK-google-medium", "si-LK", "sin", HIFI, "CC BY-SA 4.0"),
    Voice("uz_UZ-cv30fd02-medium", "uz-UZ", "uzn_latn", HIFI, "CC0"),
    Voice("eu_ES-maider-medium", "eu-ES", "eus", HIFI, "CC BY 4.0"),
    Voice("eu_ES-antton-medium", "eu-ES", "eus", RDH, "CC BY 4.0"),
    Voice("cy_GB-bu_tts-medium", "cy-GB", "cym", HIFI, "CC0"),
    Voice("tt_RU-issai_female-medium", "tt-RU", "tat", HIFI, "CC BY 4.0"),
    # Languages that had only Supertonic (and Kokoro), too slow for many phones.
    Voice("es_ES-davefx-medium", "es-ES", "spa", RDH, "CC0"),
    Voice("es_ES-sharvard-medium", "es-ES", "spa", HIFI, "CC BY 3.0"),
    Voice("fr_FR-siwis-medium", "fr-FR", "fra", HIFI, "CC BY 4.0"),
    Voice("fr_FR-gilles-medium", "fr-FR", "fra", RDH, "CC0"),
    Voice("fr_FR-upmc-medium", "fr-FR", "fra", HIFI, "CC BY-SA 4.0"),
    Voice("de_DE-thorsten-medium", "de-DE", "deu_1996", RDH, "CC0"),
    Voice("de_DE-kerstin-medium", "de-DE", "deu_1996", HIFI, "CC0"),
    Voice("it_IT-paola-medium", "it-IT", "ita", HIFI, "CC0"),
    Voice("it_IT-serena-medium", "it-IT", "ita", SCRATCH, "CC BY 4.0"),
    Voice("pt_BR-faber-medium", "pt-BR", "por_BR", HIFI, "CC0"),
    Voice("pt_BR-cadu-medium", "pt-BR", "por_BR", RDH, "CC0"),
    Voice("pt_PT-tugão-medium", "pt-PT", "por_PT", HIFI, "CC0"),
    Voice("ru_RU-denis-medium", "ru-RU", "rus", RDH, "CC0"),
    Voice("ru_RU-dmitri-medium", "ru-RU", "rus", HIFI, "CC0"),
    Voice("ru_RU-natasha-medium", "ru-RU", "rus", HIFI, "CC BY 4.0"),
    Voice("uk_UA-lada-medium", "uk-UA", "ukr", HIFI, "Apache"),
    Voice("uk_UA-ukrainian_tts-medium", "uk-UA", "ukr", SCRATCH, "CC0"),
    Voice("pl_PL-gosia-medium", "pl-PL", "pol", HIFI, "CC0"),
    Voice("pl_PL-darkman-medium", "pl-PL", "pol", RDH, "CC0"),
    Voice("nl_NL-pim-medium", "nl-NL", "nld", RDH, "CC0"),
    Voice("nl_NL-ronnie-medium", "nl-NL", "nld", RDH, "CC0"),
    Voice("nl_BE-nathalie-medium", "nl-BE", "nld", HIFI, "CC0"),
    Voice("cs_CZ-jirka-medium", "cs-CZ", "ces", HIFI, "CC0"),
    Voice("sk_SK-lili-medium", "sk-SK", "slk", HIFI, "CC0"),
    Voice("hu_HU-anna-medium", "hu-HU", "hun", HIFI, "CC0"),
    Voice("hu_HU-imre-medium", "hu-HU", "hun", RDH, "CC0"),
    Voice("ro_RO-mihai-medium", "ro-RO", "ron_2006", RDH, "CC0"),
    Voice("bg_BG-dimitar-medium", "bg-BG", "bul", RDH, "CC0"),
    Voice("el_GR-rapunzelina-medium", "el-GR", "ell_monotonic", HIFI, "CC0"),
    Voice("fi_FI-harri-medium", "fi-FI", "fin", RDH, "CC0"),
    Voice("et_EE-news-medium", "et-EE", "est", HIFI, "CC BY"),
    Voice("sv_SE-nst-medium", "sv-SE", "swe", SCRATCH, "CC0"),
    Voice("vi_VN-vais1000-medium", "vi-VN", "vie", HIFI, "CC BY 4.0"),
]

# Not from Piper's collection, but the same kind of model: github.com/alifthi, CC BY 4.0,
# fine-tuned from Piper's LibriTTS-R base (CC BY 4.0, from scratch) on ManaTTS (CC0), FLEURS (CC BY 4.0) and others.
PERSIAN = Voice("alifthi/persian-TTS", "fa-IR", "pes_1", LIBRITTS, "CC BY 4.0")

VOICES = [PERSIAN] + PIPER


def pack_id(v):
    return "piper-fa_IR-alifthi" if v is PERSIAN else "piper-" + v.voice.replace("ã", "a")


if __name__ == "__main__":  # voices.py <part> <parts>: the names one job builds
    import sys
    print(*(v.voice for v in VOICES[int(sys.argv[1])::int(sys.argv[2])]))
