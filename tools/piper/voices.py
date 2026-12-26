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
PERSIAN = Voice("alifthi/persian-TTS", "fa-IR", "pes_1", LIBRITTS, "CC BY 4.0", "Persian", None)

VOICES = [PERSIAN] + PIPER


def pack_id(v):
    return "piper-fa_IR-alifthi" if v is PERSIAN else "piper-" + v.voice.replace("ã", "a")


if __name__ == "__main__":  # voices.py <part> <parts>: the names one job builds
    import sys
    print(*(v.voice for v in VOICES[int(sys.argv[1])::int(sys.argv[2])]))
