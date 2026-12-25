#!/usr/bin/env python3
"""Can OpenBibleTTS's EveryVoice models (CC BY-SA 4.0) become QVoice voices?

For each language: download the checkpoint, write acoustic model and vocoder
into one ONNX file (ids, speaker, length scale -> audio), compare it with the
original, measure size and speed, and let Whisper write down what it says.

Usage: trial.py <whisper folder> <output folder> <Language>...
"""
import json, os, sys, time, traceback, unicodedata, wave
import numpy as np
import torch
import torch.nn as nn
import torch.nn.functional as F

torch.backends.mha.set_fastpath_enabled(False)

# Whisper's code (None: it doesn't know the language) and everyday sentences,
# because Bible verses alone wouldn't show how a voice reads a message.
LANGUAGES = {
    "Swahili": ("sw", ["Habari ya asubuhi, leo hali ya hewa ni nzuri sana.", "Nitakuja nyumbani kesho jioni baada ya kazi.", "Tafadhali nipigie simu ukifika mjini."]),
    "Urdu": ("ur", ["آج موسم بہت اچھا ہے اور بچے باہر کھیل رہے ہیں۔", "میں کل صبح دفتر جاؤں گا۔", "براہ کرم مجھے شام کو فون کریں۔"]),
    "Hausa": ("ha", ["Ina kwana, yaya gida da aiki yau?", "Zan je kasuwa gobe da safe tare da abokina."]),
    "Yoruba": ("yo", ["Ẹ káàárọ̀, ṣé dáadáa ni ẹ jí?", "Mo fẹ́ lọ sí ọjà ní ọ̀la pẹ̀lú ọ̀rẹ́ mi."]),
    "Nepali": ("ne", ["आज मौसम धेरै राम्रो छ र बच्चाहरू बाहिर खेल्दैछन्।", "म भोलि बिहान कार्यालय जान्छु।"]),
    "Shona": ("sn", ["Mangwanani, makadii nhasi?", "Ndichauya kumba mangwana manheru."]),
    "Lingala": ("ln", ["Mbote, ozali malamu lelo?", "Nakoya na ndako lobi na mpokwa."]),
    "Haitian-Creole": ("ht", ["Bonjou, kijan ou ye jodi a?", "Mwen pral lakay demen aswè apre travay."]),
}


class Voice(nn.Module):
    """FastSpeech2 and iSTFT-HiFi-GAN for one text, without the training code's masks and lists."""

    def __init__(self, fs, voc):
        super().__init__()
        self.fs, self.gen = fs, voc
        n = voc.post_n_fft
        self.n, self.hop = n, n // 4
        k = torch.arange(n // 2 + 1).float()[:, None]
        t = torch.arange(n).float()[None, :]
        w = torch.full((n // 2 + 1, 1), 2.0)
        w[0] = w[-1] = 1.0
        win = torch.hann_window(n)
        self.register_buffer("cos", (w * torch.cos(2 * np.pi * k * t / n) / n * win)[:, None, :])
        self.register_buffer("sin", (-w * torch.sin(2 * np.pi * k * t / n) / n * win)[:, None, :])
        self.register_buffer("win2", (win**2)[None, None, :])

    def conformer(self, module, x):
        x = x.transpose(0, 1)
        for layer in module.conformer_layers:
            x = layer(x, None)
        return x.transpose(0, 1)

    def positions(self, n):
        return self.fs.position_embedding(torch.arange(n).float())

    def variance(self, x, predictor, embedding, bins):
        p = predictor(x)
        return x + embedding((bins < p.unsqueeze(-1)).sum(-1))

    def mel(self, ids, speaker, length):
        fs, va = self.fs, self.fs.variance_adaptor
        x = fs.text_input_layer(ids)
        x = self.conformer(fs.encoder, x + self.positions(ids.shape[1]))
        if fs.config.model.multispeaker:
            x = x + fs.speaker_embedding(speaker).unsqueeze(1)
        if fs.config.model.multilingual:
            x = x + fs.language_embedding(torch.zeros_like(speaker)).unsqueeze(1)
        v = fs.config.model.variance_predictors
        if v.energy.level == "phone":
            x = self.variance(x, va.energy_predictor, va.energy_embedding, va.energy_bins)
        if v.pitch.level == "phone":
            x = self.variance(x, va.pitch_predictor, va.pitch_embedding, va.pitch_bins)
        d = torch.round(torch.exp(va.duration_predictor(x)) - 1).clamp(min=0) * length
        ends = torch.cumsum(d.to(torch.int64), 1)
        frames = torch.arange(ends[0, -1])
        x = x[:, (frames[:, None] >= ends[0][None, :]).sum(1)]
        if v.energy.level == "frame":
            x = self.variance(x, va.energy_predictor, va.energy_embedding, va.energy_bins)
        if v.pitch.level == "frame":
            x = self.variance(x, va.pitch_predictor, va.pitch_embedding, va.pitch_bins)
        x = self.conformer(fs.decoder, x + self.positions(x.shape[1]))
        y = fs.mel_linear(x)
        return y + fs.postnet(y) if fs.config.model.use_postnet else y

    def audio(self, mel):
        mag, phase = self.gen(mel.transpose(1, 2))
        y = F.conv_transpose1d(mag * torch.cos(phase), self.cos, stride=self.hop) + F.conv_transpose1d(mag * torch.sin(phase), self.sin, stride=self.hop)
        env = F.conv_transpose1d(torch.ones_like(mag[:, :1]), self.win2, stride=self.hop)
        cut = self.n // 2
        return (y / env.clamp(min=1e-8))[0, 0, cut:-cut]

    def forward(self, ids, speaker, length):
        return self.audio(self.mel(ids, speaker, length))


def letters(s):
    return "".join(c for c in unicodedata.normalize("NFC", s.lower()) if unicodedata.category(c)[0] in "LMN")


def cer(a, b):
    a, b = letters(a), letters(b)
    p = list(range(len(b) + 1))
    for i, x in enumerate(a, 1):
        q = [i]
        for j, y in enumerate(b, 1):
            q.append(min(p[j] + 1, q[-1] + 1, p[j - 1] + (x != y)))
        p = q
    return p[-1] / max(1, len(a))


def pitch(x, rate):
    n, out = int(0.04 * rate), []
    for i in range(0, len(x) - n, n // 2):
        w = x[i : i + n] - x[i : i + n].mean()
        if (w**2).mean() < 1e-4:
            continue
        r = np.correlate(w, w, "full")[n - 1 :]
        lo, hi = rate // 350, rate // 65
        k = lo + int(r[lo:hi].argmax())
        if r[k] > 0.4 * r[0]:
            out.append(rate / k)
    return round(float(np.median(out))) if out else 0


def trial(name, whisper, out):
    import onnxruntime as ort
    import sherpa_onnx
    from everyvoice.model.feature_prediction.FastSpeech2_lightning.fs2.model import FastSpeech2
    from everyvoice.model.vocoder.HiFiGAN_iSTFT_lightning.hfgl.utils import load_hifigan_from_checkpoint, synthesize_data
    from huggingface_hub import snapshot_download

    code, sentences = LANGUAGES[name]
    d = snapshot_download(f"multilingual-tts/EveryVoice-OpenBible-{name}")
    readme = open(f"{d}/README.md", encoding="utf-8").read()
    print("README licence:", [l for l in readme.splitlines() if "icense" in l][:3])
    for root, _, files in os.walk(d):
        for f in files:
            print("  file", os.path.relpath(f"{root}/{f}", d), os.path.getsize(f"{root}/{f}"))
    lines = open(f"{d}/filelist.psv", encoding="utf-8").read().splitlines()
    print("filelist", len(lines), lines[0], "|||", lines[1][:200])

    fs = FastSpeech2.load_from_checkpoint(f"{d}/feature_prediction.ckpt", map_location="cpu").eval()
    ck = torch.load(f"{d}/vocoder.ckpt", map_location="cpu", weights_only=False)
    voc, voc_config = load_hifigan_from_checkpoint(ck, "cpu")
    a, m = fs.config.preprocessing.audio, fs.config.model
    rate = voc_config.preprocessing.audio.output_sampling_rate
    print("speakers", dict(fs.speaker2id), "languages", dict(fs.lang2id), "rate", rate, "n_fft", a.n_fft, "hop", a.fft_hop_size, "mels", a.n_mels)
    print("text level", m.target_text_representation_level, "gst", m.use_global_style_token_module, "levels", m.variance_predictors.pitch.level, m.variance_predictors.energy.level)
    print("parameters", sum(p.numel() for p in fs.parameters()), sum(p.numel() for p in voc.generator.parameters()))
    print("symbols", len(fs.text_processor.symbols), json.dumps(fs.text_processor.symbols, ensure_ascii=False))
    print("cleaners", [getattr(c, "__name__", c) for c in fs.config.text.cleaners], "replace", fs.config.text.to_replace)

    net = Voice(fs, voc.generator).eval()
    encode = lambda t: torch.tensor([fs.text_processor.encode_text(t)])
    ids, spk, one = encode(sentences[0]), torch.tensor([0]), torch.tensor([1.0])
    with torch.no_grad():
        batch = dict(text=ids, src_lens=torch.tensor([ids.shape[1]]), max_src_len=ids.shape[1], mel_lens=None, max_mel_len=10**6, speaker_id=spk, language_id=spk, duration=[None], energy=None, pitch=None, mel_style_reference=None, basename=["x"])
        ref = fs(batch, inference=True)
        mel_ref = ref[fs.output_key]
        mel = net.mel(ids, spk, one)
        wav_ref, _ = synthesize_data(mel_ref.transpose(1, 2), voc, voc_config)
        wav = net.audio(mel_ref)
    print("same mel:", tuple(mel_ref.shape), tuple(mel.shape), "max difference", float((mel_ref - mel).abs().max()) if mel.shape == mel_ref.shape else "SHAPES DIFFER")
    w = wav_ref.flatten()
    n = min(len(w), len(wav))
    print("same audio:", len(w), len(wav), "max difference", float((w[:n] - wav[:n]).abs().max()))

    path = f"{out}/{name}.onnx"
    torch.onnx.export(net, (ids, spk, one), path, input_names=["ids", "speaker", "length"], output_names=["audio"],
                      dynamic_axes={"ids": {1: "t"}, "audio": {0: "n"}}, opset_version=17, dynamo=False)
    s = ort.InferenceSession(path, providers=["CPUExecutionProvider"])
    run = lambda t, sid=0: s.run(None, {"ids": encode(t).numpy(), "speaker": np.array([sid]), "length": np.array([1.0], np.float32)})[0]
    with torch.no_grad():
        torch_wav = net(ids, spk, one).numpy()
    o = run(sentences[0])
    print("ONNX", os.path.getsize(path), "bytes; samples", len(o), len(torch_wav), "max difference", float(np.abs(o[: len(torch_wav)] - torch_wav[: len(o)]).max()))

    files = os.listdir(whisper)
    pick = lambda part: f"{whisper}/" + sorted(f for f in files if part in f)[0]
    recogniser = sherpa_onnx.OfflineRecognizer.from_whisper(encoder=pick("encoder.int8"), decoder=pick("decoder.int8"), tokens=pick("tokens"), language=code, num_threads=4)

    def hear(x):
        st = recogniser.create_stream()
        st.accept_waveform(rate, x)
        recogniser.decode_stream(st)
        return st.result.text

    header = lines[0].split("|")
    column = header.index("characters") if "characters" in header else 1
    verses = [l.split("|")[column] for l in lines[1:]]
    verses = [v for v in verses if 40 < len(v) < 110][:: max(1, len(verses) // 8)][:6]
    for sid in range(min(4, max(1, len(fs.speaker2id)))):
        rows, spent, seconds = [], 0.0, 0.0
        for kind, t in [("everyday", t) for t in sentences] + [("verse", t) for t in verses]:
            t0 = time.time()
            x = run(t, sid)
            spent += time.time() - t0
            seconds += len(x) / rate
            heard = hear(x)
            rows.append((kind, cer(t, heard)))
            print(f"  speaker {sid} {kind} CER {rows[-1][1]:.2f}\n     text  {t}\n     heard {heard}")
            i = len(rows)
            with wave.open(f"{out}/{name}-{sid}-{i}.wav", "wb") as f:
                f.setnchannels(1); f.setsampwidth(2); f.setframerate(rate)
                f.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
        mean = lambda k: round(float(np.mean([c for kk, c in rows if kk == k])), 3)
        print(f"RESULT {name} speaker {sid}: everyday CER {mean('everyday')}, verses CER {mean('verse')}, RTF {spent / seconds:.3f}, pitch {pitch(x, rate)} Hz, {seconds:.0f} s of speech, peak {np.abs(x).max():.2f}")


if __name__ == "__main__":
    whisper, out = sys.argv[1:3]
    os.makedirs(out, exist_ok=True)
    failed = []
    for name in sys.argv[3:]:
        print(f"===== {name}", flush=True)
        try:
            trial(name, whisper, out)
        except Exception:
            traceback.print_exc()
            failed.append(name)
        sys.stdout.flush()
    print("FAILED:", failed or "none")
    sys.exit(bool(failed))
