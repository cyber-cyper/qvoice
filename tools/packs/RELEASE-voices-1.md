Voices: Indian languages (Indic Tiny), set 1

QVoice downloads these from here (roadmap L2, docs/ARCHITECTURE.md D-069).
Each archive is one folder named like the file: the publisher's three ONNX
model files and LICENSE.md, unchanged, plus QVoice's indic-tiny.json that
describes them. Every model file was checked against the publisher's
SHA-256 before packing (tools/packs/Build-IndicTinyArchives.ps1); the
archives' own checksums are in SHA256SUMS.txt and in QVoice's catalogue.

| Language | Archive | Model (Sulabh Katiyar, CC BY 4.0) | Female voice recordings | Male voice recordings |
|---|---|---|---|---|
| Hindi | `indic-tiny-hi.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-hindi](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-hindi/tree/0ec944736087f6815201c3efc6403e58b24ae091) at `0ec944736087` | AI4Bharat Rasa | AI4Bharat Rasa |
| Bengali | `indic-tiny-bn.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-bengali](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-bengali/tree/7e1ca2947179f676e964de3dc9ff484c6948f71a) at `7e1ca2947179` | AI4Bharat Rasa | AI4Bharat Rasa |
| Marathi | `indic-tiny-mr.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-marathi](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-marathi/tree/350f922dbd6b0b6d4f54cbc26e804ce7f24bca6d) at `350f922dbd6b` | AI4Bharat Rasa | IISc SYSPIN |
| Telugu | `indic-tiny-te.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-telugu](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-telugu/tree/135ea08dcf0ecae4c6df164598e9cc1d3091fbc4) at `135ea08dcf0e` | AI4Bharat Rasa | AI4Bharat Rasa |
| Gujarati | `indic-tiny-gu.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-gujarati](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-gujarati/tree/95992eb98bdf0c1c173752f26783410747a9e724) at `95992eb98bdf` | AI4Bharat Rasa | AI4Bharat Rasa |
| Kannada | `indic-tiny-kn.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-kannada](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-kannada/tree/94eeabb26d06168ea4c9a0e5fe0b0cefa7a65bfa) at `94eeabb26d06` | IISc SYSPIN | AI4Bharat Rasa |
| Odia | `indic-tiny-or.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-odia](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-odia/tree/e1791a9da17c5f9c53128823b1b3d2b4046525bf) at `e1791a9da17c` | AI4Bharat Rasa | AI4Bharat Rasa |
| Malayalam | `indic-tiny-ml.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-malayalam](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-malayalam/tree/4a95a196354826c52729065d46da2fa3d4d1dd31) at `4a95a1963548` | AI4Bharat Rasa | AI4Bharat Rasa |
| Punjabi | `indic-tiny-pa.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-punjabi](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-punjabi/tree/0a5769ef4ff9ec823cd64ba6b216bd6c8f3c4ca3) at `0a5769ef4ff9` | AI4Bharat Rasa | AI4Bharat Rasa |
| Assamese | `indic-tiny-as.tar.bz2` | [sulabhkatiyar/indic-tiny-tts-assamese](https://huggingface.co/sulabhkatiyar/indic-tiny-tts-assamese/tree/4cdae62e0adf90d01f64751dd5cb98265613ac94) at `4cdae62e0adf` | AI4Bharat Rasa | AI4Bharat Rasa |

Licences and credits:
- Acoustic models: "Indic Tiny TTS" by Sulabh Katiyar, CC BY 4.0
  (https://creativecommons.org/licenses/by/4.0/), unchanged.
- Recordings they were trained on: AI4Bharat Rasa (CC BY 4.0) and, for the
  Marathi male and Kannada female voices, IISc SPIRE Lab's SYSPIN corpus
  (CC BY 4.0).
- vocoder.onnx: Vocos (charactr/vocos-mel-24khz), MIT, unchanged.
- indic-tiny.json: QVoice (GPL-3.0-or-later).
Each archive's LICENSE.md is the publisher's full licence statement.

These assets are never replaced in place: a changed voice goes into a new
release (voices-2, ...), so a checksum in an installed QVoice never stops
matching.
