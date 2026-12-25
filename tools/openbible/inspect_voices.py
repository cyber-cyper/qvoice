#!/usr/bin/env python3
"""Facts needed to pack the voices: model revisions, alphabets, how each
language writes known numbers (from the training text), and every speaker's
clarity, pitch and likely gender.

Usage: inspect_voices.py <models folder> <Language>...   ("Afrikaans": Mimic 3)
"""
import glob, json, os, re, sys, traceback
import numpy as np
import torch
import trial

VERSES = {  # what the verse says, so its words can be read off
    "Genesis-005-005": 930, "Genesis-005-008": 912, "Genesis-005-011": 905, "Genesis-005-017": 895, "Genesis-005-020": 962, "Genesis-005-023": 365,
    "Genesis-005-027": 969, "Genesis-005-031": 777, "Genesis-007-006": 600, "Genesis-011-011": 500, "Genesis-011-013": 403, "Genesis-011-021": 207, "Genesis-023-001": 127,
    "Genesis-025-007": 175, "Genesis-025-017": 137, "Genesis-035-028": 180, "Genesis-047-028": 147, "Exodus-012-040": 430, "Numbers-001-021": 46500, "Numbers-001-023": 59300,
    "Numbers-001-025": 45650, "Numbers-001-027": 74600, "Numbers-001-046": 603550, "Numbers-003-043": 22273, "Ezra-002-003": 2172, "Ezra-002-004": 372, "Ezra-002-006": 2812,
    "Ezra-002-007": 1254, "Ezra-002-064": 42360, "Ezra-002-065": 7337, "1-Kings-010-014": 666, "John-021-011": 153, "Judges-020-046": 25000, "2-Samuel-024-009": 800000,
}


def likely_gender(clips, rate):
    from transformers import AutoFeatureExtractor, AutoModelForAudioClassification
    global _gender
    name = "alefiury/wav2vec2-large-xlsr-53-gender-recognition-librispeech"
    if "_gender" not in globals():
        _gender = (AutoFeatureExtractor.from_pretrained(name), AutoModelForAudioClassification.from_pretrained(name).eval())
    import torchaudio.functional as AF
    fe, model = _gender
    ps = []
    for x in clips:
        y = AF.resample(torch.from_numpy(np.asarray(x, np.float32)), rate, 16000)[: 16000 * 8]
        with torch.no_grad():
            ps.append(torch.softmax(model(**fe(y.numpy(), sampling_rate=16000, return_tensors="pt")).logits[0], -1).numpy())
    p = np.mean(ps, 0)
    return ", ".join(f"{model.config.id2label[i]} {p[i]:.2f}" for i in range(len(p)))


def ear(models):
    import sherpa_onnx
    d = glob.glob(f"{models}/*omnilingual*")[0]
    r = sherpa_onnx.OfflineRecognizer.from_omnilingual_asr_ctc(model=glob.glob(f"{d}/model*.onnx")[0], tokens=f"{d}/tokens.txt", num_threads=4)

    def hear(x, rate):
        s = r.create_stream()
        s.accept_waveform(rate, x)
        r.decode_stream(s)
        return s.result.text
    return hear


def judge(name, sid, label, say, texts, rate, hear):
    clips, errors, pitches, peaks = [], [], [], []
    for t in texts:
        x = say(t, sid)
        clips.append(x); errors.append(trial.cer(t, hear(x, rate))); pitches.append(trial.pitch(x, rate)); peaks.append(float(np.abs(x).max()))
    print(f"SPEAKER {name} {sid} {label}: CER mean {np.mean(errors):.3f} median {np.median(errors):.3f}; pitch {np.median(pitches):.0f}; {likely_gender(clips[:6], rate)}; peak {max(peaks):.2f}; "
          f"loudness {20 * np.log10(np.mean([np.sqrt(np.mean(c**2)) for c in clips])):.1f} dB", flush=True)


def openbible(name, models, hear):
    import onnxruntime as ort
    from everyvoice.model.feature_prediction.FastSpeech2_lightning.fs2.model import FastSpeech2
    from huggingface_hub import HfApi, snapshot_download

    repo = f"multilingual-tts/EveryVoice-OpenBible-{name}"
    sha = HfApi().model_info(repo).sha
    d = snapshot_download(repo, revision=sha, allow_patterns=["README.md", "feature_prediction.ckpt", "filelist.psv", "config/*"])
    print("REVISION", name, sha)
    rows = [l.split("|") for l in open(f"{d}/filelist.psv", encoding="utf-8").read().splitlines()]
    c = {k: i for i, k in enumerate(rows[0])}
    text = {r[c["basename"]]: r[c["characters"]] for r in rows[1:]}
    for verse, value in VERSES.items():
        for k, v in text.items():
            if k.endswith(f"Testament-{verse}"):
                print(f"NUMBER {name} {value} {verse}: {v[:330]}")
    everything = "\n".join(text.values())
    digits = re.findall(r"[^ ]*\d[^ ]*", everything)
    print("DIGITS", name, len(digits), digits[:12], "letters:", len(everything))
    fs = FastSpeech2.load_from_checkpoint(f"{d}/feature_prediction.ckpt", map_location="cpu").eval()
    for conformer in (fs.encoder, fs.decoder):
        for layer in conformer.conformer_layers:
            layer.self_attn = trial.Attention(layer.self_attn)
    net = trial.Voice(fs).eval()
    symbols = fs.text_processor.symbols
    used = {s: everything.count(s) for s in symbols}
    print("SYMBOLS", name, json.dumps([s for s in symbols if used[s] or s.startswith("<") or s in ("\x80", " ")], ensure_ascii=False))
    print("NEVER USED", name, json.dumps([s for s in symbols if not used[s] and not s.startswith("<")], ensure_ascii=False)[:1500])
    vocos = ort.InferenceSession(f"{models}/vocos-22khz-univ.onnx", providers=["CPUExecutionProvider"])
    print("VOCOS", [i.name for i in vocos.get_inputs()], [o.name for o in vocos.get_outputs()])

    def say(t, sid):
        with torch.no_grad():
            m = net(torch.tensor([fs.text_processor.encode_text(t)]), torch.tensor([sid]), torch.tensor([1.0])).numpy()
        mag, x, y = vocos.run(None, {vocos.get_inputs()[0].name: m})
        return trial.istft(mag[0], x[0], y[0])

    verses = [v for v in text.values() if 50 < len(v) < 130 and not re.search(r"\d", v)]
    verses = verses[:: max(1, len(verses) // 14)][:14]
    for speaker, sid in fs.speaker2id.items():
        n = sum(r[c["speaker"]] == speaker for r in rows[1:])
        judge(name, sid, f"{speaker} ({n} clips)", say, trial.LANGUAGES[name][1] + verses, 22050, hear)


def afrikaans(models, hear):
    import sherpa_onnx
    d = f"{models}/vits-mimic3-af_ZA-google-nwu_low"
    tts = sherpa_onnx.OfflineTts(sherpa_onnx.OfflineTtsConfig(model=sherpa_onnx.OfflineTtsModelConfig(
        vits=sherpa_onnx.OfflineTtsVitsModelConfig(model=glob.glob(d + "/*.onnx")[0], tokens=d + "/tokens.txt", data_dir=d + "/espeak-ng-data"), num_threads=2)))
    texts = ["Goeie môre, hoe gaan dit vandag met jou?", "Die weer is vandag baie mooi en die son skyn.", "Ek gaan môre saam met my vriende na die strand toe.",
             "Die trein vertrek om agtuur van die stasie af.", "My suster werk by die hospitaal in Kaapstad.", "Kan jy my asseblief help met hierdie brief?",
             "Ons het gister 'n lang wandeling in die berge gemaak.", "Die kinders speel elke middag sokker in die park."]
    for sid in range(tts.num_speakers):
        judge("Afrikaans", sid, "", lambda t, s: np.array(tts.generate(t, sid=s, speed=1.0).samples, dtype=np.float32), texts, tts.sample_rate, hear)


if __name__ == "__main__":
    from loguru import logger
    logger.remove()
    models = sys.argv[1]
    hear, failed = ear(models), []
    for name in sys.argv[2:]:
        print("=====", name, flush=True)
        try:
            afrikaans(models, hear) if name == "Afrikaans" else openbible(name, models, hear)
        except Exception:
            traceback.print_exc()
            failed.append(name)
    print("FAILED:", failed or "none")
    sys.exit(bool(failed))
