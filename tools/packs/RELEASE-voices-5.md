QVoice downloads these voices from here (docs/ARCHITECTURE.md D-074). Checksums: SHA256SUMS.txt and QVoice's catalogue.

| Language | Archive | Voice model (OpenBibleTTS, CC BY-SA 4.0) | Voices |
|---|---|---|---|
| Swahili | `everyvoice-sw.tar.bz2` | [EveryVoice-OpenBible-Swahili](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Swahili/tree/bf38e81541f4c52b33030cb5ba567466b9f17660) at `bf38e81541f4` | 4 |
| Hausa | `everyvoice-ha.tar.bz2` | [EveryVoice-OpenBible-Hausa](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Hausa/tree/940e78261ddd9b662e2ee65664eeceedef86270e) at `940e78261ddd` | 2 |
| Yoruba | `everyvoice-yo.tar.bz2` | [EveryVoice-OpenBible-Yoruba](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Yoruba/tree/d04635d6df02271bb3ca66abb399e2f2e085966c) at `d04635d6df02` | 1 |
| Shona | `everyvoice-sn.tar.bz2` | [EveryVoice-OpenBible-Shona](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Shona/tree/76dd224de0f4f05034b6f4e561f21dd83dd6c102) at `76dd224de0f4` | 1 |
| Chichewa | `everyvoice-ny.tar.bz2` | [EveryVoice-OpenBible-Chichewa](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Chichewa/tree/116964d266fd65040b92ef6702855468cb2d90b3) at `116964d266fd` | 1 |
| Luganda | `everyvoice-lg.tar.bz2` | [EveryVoice-OpenBible-Luganda](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Luganda/tree/1d2e602106970e894e33db87411183ddd48d99d4) at `1d2e60210697` | 1 |
| Lingala | `everyvoice-ln.tar.bz2` | [EveryVoice-OpenBible-Lingala](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Lingala/tree/695c3db524c79caced1ddc81cd39580c851ecbc4) at `695c3db524c7` | 2 |
| Kikuyu | `everyvoice-ki.tar.bz2` | [EveryVoice-OpenBible-Kikuyu](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Kikuyu/tree/f884493380679391a6b4253181e5eb9868c30930) at `f88449338067` | 2 |
| Dholuo | `everyvoice-luo.tar.bz2` | [EveryVoice-OpenBible-Dholuo](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Dholuo/tree/fd25b9ab5c5a384d669c4af69f8feed2a1538ecf) at `fd25b9ab5c5a` | 1 |
| Northern Ndebele | `everyvoice-nd.tar.bz2` | [EveryVoice-OpenBible-Ndebele](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Ndebele/tree/6b81e862b5f531f323d5d894f375637fa86cd983) at `6b81e862b5f5` | 3 |
| Ewe | `everyvoice-ee.tar.bz2` | [EveryVoice-OpenBible-Ewe](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Ewe/tree/ac31279ff6e07d12f8f029679fd17de6de354285) at `ac31279ff6e0` | 2 |
| Central Kurdish | `everyvoice-ckb.tar.bz2` | [EveryVoice-OpenBible-Central-Kurdish](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Central-Kurdish/tree/768ad89afd82e69254b6d725ebf1988dec0af20f) at `768ad89afd82` | 1 |
| Hiligaynon | `everyvoice-hil.tar.bz2` | [EveryVoice-OpenBible-Hiligaynon](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Hiligaynon/tree/c2b3c3fe45d1b2d47ac5c389a673c37021099e90) at `c2b3c3fe45d1` | 1 |
| Chhattisgarhi | `everyvoice-hne.tar.bz2` | [EveryVoice-OpenBible-Chhattisgarhi](https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-Chhattisgarhi/tree/f1cc5b3891e12b5f9d2533fafc7e5910e934c978) at `f1cc5b3891e1` | 2 |

**Licence and credits of the 14 EveryVoice archives: [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).**
- Voice models: "OpenBibleTTS: Large-Scale Speech Resources and TTS Models for Low-Resource Languages" ([paper](https://arxiv.org/abs/2606.09553)), CC BY-SA 4.0.
- They were trained on audio recordings of the Bible, copyright Biblica, Inc. and Davar Partners International, CC BY-SA 4.0. The original work by Biblica, Inc. is available for free at www.biblica.com and open.bible.
- Changed for QVoice: converted from PyTorch to ONNX, weights stored as 8-bit and 16-bit numbers, another vocoder, a volume per speaker. Built by [make_packs.py](https://github.com/cyber-cyper/qvoice/blob/main/tools/openbible/make_packs.py).
- vocoder.onnx: [Vocos](https://huggingface.co/BSC-LT/vocos-mel-22khz), Copyright 2024 Language Technologies Unit, Barcelona Supercomputing Center, Apache-2.0; the export of [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx/releases/tag/vocoder-models), changed to give the complex spectrum, with 16-bit weights.
- No endorsement by OpenBibleTTS's authors, Biblica or Davar is implied.

**Afrikaans**, `vits-mimic3-af_ZA-google-nwu_low.tar.bz2`: an unchanged copy from [sherpa-onnx's tts-models release](https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models). Voice: [Mimic 3](https://github.com/MycroftAI/mimic3-voices/tree/master/voices/af_ZA/google-nwu_low) by Mycroft AI; recordings: Google and North-West University ([OpenSLR 32](https://www.openslr.org/32/)), [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). It includes eSpeak NG's data (GPL-3.0-or-later); its source is in the release [gpl-sources-1.13.8](https://github.com/cyber-cyper/qvoice/releases/tag/gpl-sources-1.13.8).

These files are never replaced in place: a changed voice goes into a new release.
