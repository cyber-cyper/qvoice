Voices: Indian English (Indic Tiny), set 3

QVoice downloads this from here (docs/ARCHITECTURE.md D-069, D-072).
The archive is one folder named like the file: the publisher's three ONNX
model files and LICENSE.md, unchanged, plus QVoice's indic-tiny.json that
describes them. Every model file was checked against the publisher's
SHA-256 before packing (tools/packs/Build-IndicTinyArchives.ps1); the
archive's own checksum is in SHA256SUMS.txt and in QVoice's catalogue.
The Indian languages are in the releases voices-1 and voices-2.

| Language | Archive | Model (Sulabh Katiyar, CC BY 4.0) | Female voice recordings | Male voice recordings |
|---|---|---|---|---|
| Indian English | `indic-tiny-en.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-english](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-english/tree/c2b1dd7607a2198483a7373a4d861e6663cc1c7c) at `c2b1dd7607a2` | IISc LIMMITS/SYSPIN | IISc LIMMITS/SYSPIN |

Licences and credits:
- Acoustic model: "Indic Tiny TTS" by Sulabh Katiyar, CC BY 4.0
  (https://creativecommons.org/licenses/by/4.0/), unchanged.
- Recordings it was trained on: LIMMITS 2024 / SYSPIN corpus, Indian
  Institute of Science, Bangalore (CC BY 4.0).
- vocoder.onnx: Vocos (charactr/vocos-mel-24khz), MIT, unchanged.
- indic-tiny.json: QVoice (GPL-3.0-or-later).
- The archive's LICENSE.md is the publisher's full licence statement.

These assets are never replaced in place: a changed voice goes into a new
release (voices-4, ...), so a checksum in an installed QVoice never stops
matching.
