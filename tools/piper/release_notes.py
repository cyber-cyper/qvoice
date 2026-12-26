#!/usr/bin/env python3
"""The text of release voices-6: every voice with its source and credit, the
address and licence of its recordings copied from the MODEL_CARD in its archive.

    release_notes.py <folder with the archives> > notes.md
"""
import re, sys, tarfile
from voices import HIFI, PERSIAN, VOICES, pack_id, page

print("""QVoice downloads these voices from here (docs/ARCHITECTURE.md D-078). Checksums: SHA256SUMS.txt and QVoice's catalogue.

All are [Piper](https://github.com/OHF-Voice/piper1-gpl) voices whose whole training chain allows commercial use, by [Piper's own list](https://github.com/OHF-Voice/piper1-gpl/blob/main/docs/COMMERCIAL_USE.md), and one Persian voice of the same kind. Each archive holds the voice's MODEL_CARD.

| Language | Archive | Voice | Its recordings | Their licence | Fine-tuned from |
|---|---|---|---|---|---|""")
for v in VOICES:
    with tarfile.open(f"{sys.argv[1]}/{pack_id(v)}.tar.bz2") as t:
        card = next(t.extractfile(m).read().decode() for m in t if m.name.endswith("/MODEL_CARD"))
    if v is PERSIAN:
        url, licence, base = "ManaTTS, GPTInformal (CC0), FLEURS (CC BY 4.0) and others, see its page", "CC BY 4.0 (the voice, by Ali Fathi)", "Piper's LibriTTS-R base, CC BY 4.0"
    else:
        dataset = card.split("## Dataset")[1]
        url = re.search(r"URL:\s*(\S+)", dataset).group(1)
        licence = re.search(r"License:\s*(.+)", dataset).group(1).strip()
        base = {"rdh": "rdh, CC0", HIFI: "Hi-Fi TTS (reader 92), CC BY 4.0"}.get(v.base, "nothing: trained from scratch")
    print(f"| {v.tag} | `{pack_id(v)}.tar.bz2` | [{v.voice}]({page(v)}) | {url} | {licence} | {base} |")
print("""
Credits for the two bases: [Hi-Fi Multi-Speaker English TTS Dataset](https://www.openslr.org/109/) (NVIDIA), CC BY 4.0; [rdh](https://github.com/r-dh/dutch-vl-tts), CC0. [LibriTTS-R](https://www.openslr.org/141/) (Google), CC BY 4.0.

Changed for QVoice by [make_packs.py](https://github.com/cyber-cyper/qvoice/blob/main/tools/piper/make_packs.py): tokens.txt and the description sherpa-onnx reads were added, and each speaker got a fixed volume. A voice whose recordings are under a Creative Commons ShareAlike licence is passed on here under that licence. No endorsement by the owners of the recordings or the makers of the voices is implied.

These files are never replaced in place: a changed voice goes into a new release.""")
