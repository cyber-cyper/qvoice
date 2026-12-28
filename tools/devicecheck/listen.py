#!/usr/bin/env python3
"""Writes down what the WAV files from run.py say, with Whisper, for the run's log.

Only for reading: a recogniser mishears good speech too, so nothing fails here.
Usage: listen.py <sherpa-onnx-whisper folder> <folder with WAV files>
"""
import sys, wave
from pathlib import Path
import numpy as np
import sherpa_onnx

# Whisper has no Xhosa; Shona is the nearest it knows.
LANGUAGE = {"builtin": "en", "tamil": "ta", "hindi": "hi", "indianenglish": "en", "kazakh": "kk", "urdu": "ur", "swahili": "sw", "afrikaans": "af", "persian": "fa", "spanish": "es", "serbian": "sr", "xhosa": "sn", "arabic": "ar", "writing": "hi"}
model, folder = Path(sys.argv[1]), Path(sys.argv[2])
part = lambda name: str(next(model.glob(f"*-{name}")))
for path in sorted(folder.glob("*.wav")):
    recogniser = sherpa_onnx.OfflineRecognizer.from_whisper(
        encoder=part("encoder.int8.onnx"), decoder=part("decoder.int8.onnx"), tokens=part("tokens.txt"),
        language=LANGUAGE.get(path.stem, "en"), task="transcribe", num_threads=4)
    with wave.open(str(path)) as w:
        rate = w.getframerate()
        x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768
    stream = recogniser.create_stream()
    # Its default stops Tamil and Kazakh, which take more tokens a second, halfway.
    stream.set_option("max_tokens_per_second", "40")
    stream.accept_waveform(rate, np.concatenate([x, np.zeros(rate // 2, np.float32)]))
    recogniser.decode_stream(stream)
    print(f"{path.stem}: {stream.result.text}", flush=True)
