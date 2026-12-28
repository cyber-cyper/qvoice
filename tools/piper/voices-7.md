QVoice downloads this voice from here (docs/ARCHITECTURE.md D-080). Checksum: SHA256SUMS.txt and QVoice's catalogue. QVoice 1.6.0 or newer is needed for it.

`piper-ar_JO-clartts-medium.tar.bz2` holds:

- the Arabic [Piper](https://github.com/OHF-Voice/piper1-gpl) voice [ar_JO-clartts-medium](https://huggingface.co/rhasspy/piper-voices/tree/6992629d6fdfcf57cbf19cae34e747a532a390f6/ar/ar_JO/clartts/medium). Its recordings are the [ClArTTS corpus](https://www.clartts.com/), an audiobook in classical Arabic, CC BY 4.0. It was fine-tuned from [rdh](https://github.com/r-dh/dutch-vl-tts), CC0. Piper lists it among the voices whose whole training chain allows commercial use. The MODEL_CARD is in the archive.
- [libtashkeel](https://github.com/mush42/libtashkeel) (`vowels.onnx`), the model that adds the short vowels Arabic is written without. MIT, Copyright (c) 2023 Musharraf; its licence is in the archive as VOWELS-LICENSE.txt. The file is unchanged, from [piper1-gpl](https://github.com/OHF-Voice/piper1-gpl/tree/5c537beb366e6bec94f217a8a8953362d68b9922/src/piper_tts/tashkeel).

Changed for QVoice by [make_packs.py](https://github.com/cyber-cyper/qvoice/blob/main/tools/piper/make_packs.py): tokens.txt and the description sherpa-onnx reads were added, and the voice got a fixed volume. No endorsement by the owners of the recordings or the makers of the models is implied.

These files are never replaced in place: a changed voice goes into a new release.
