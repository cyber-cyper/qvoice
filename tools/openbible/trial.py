#!/usr/bin/env python3
"""Can OpenBibleTTS's EveryVoice models (CC BY-SA 4.0) become QVoice voices?

For each language: download the checkpoint, write acoustic model and vocoder
into one ONNX file (ids, speaker, length scale -> audio), compare it with the
original, measure size and speed, and let Whisper write down what it says.

Usage: trial.py <folder with the recognisers and the vocoder> <output folder> <Language>...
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
    # Trained on Urdu written in Devanagari, so Whisper listens for Hindi.
    "Urdu": ("hi", ["आज मौसम बहुत अच्छा है और बच्चे बाहर खेल रहे हैं।", "मैं कल सुबह दफ़्तर जाऊँगा।", "मेहरबानी करके मुझे शाम को फ़ोन करें।"]),
    "Hausa": ("ha", ["Ina kwana, yaya gida da aiki yau?", "Zan je kasuwa gobe da safe tare da abokina."]),
    "Yoruba": ("yo", ["Ẹ káàárọ̀, ṣé dáadáa ni ẹ jí?", "Mo fẹ́ lọ sí ọjà ní ọ̀la pẹ̀lú ọ̀rẹ́ mi."]),
    "Nepali": ("ne", ["आज मौसम धेरै राम्रो छ र बच्चाहरू बाहिर खेल्दैछन्।", "म भोलि बिहान कार्यालय जान्छु।"]),
    "Shona": ("sn", ["Mangwanani, makadii nhasi?", "Ndichauya kumba mangwana manheru."]),
    "Lingala": ("ln", ["Mbote, ozali malamu lelo?", "Nakoya na ndako lobi na mpokwa."]),
    "Haitian-Creole": ("ht", ["Bonjou, kijan ou ye jodi a?", "Mwen pral lakay demen aswè apre travay."]),
    "Igbo": (None, ["Ụtụtụ ọma, kedu ka ị mere?", "Aga m aga ahịa echi n'ụtụtụ."]),
    "Oromo": (None, ["Akkam bulte, har'a akkam jirta?", "Boru ganama gara hojii nan deema."]),
    "Central-Kurdish": (None, ["بەیانیت باش، ئەمڕۆ چۆنیت؟", "سبەینێ دەچم بۆ بازاڕ."]),
    "Chichewa": (None, ["Mwadzuka bwanji, muli bwanji lero?", "Mawa ndipita kumsika ndi mnzanga."]),
    "Luganda": (None, ["Wasuze otya, oli otya leero?", "Enkya nja kugenda mu katale."]),
    "Twi-Asante": (None, ["Maakye, wo ho te sɛn?", "Ɔkyena mɛkɔ dwa so."]),
    "Ewe": (None, ["Ŋdi na wò, aleke nèfɔ?", "Etsɔ mayi asi me."]),
    "Kikuyu": (None, ["Wĩ mwega, ũrĩ atĩa ũmũthĩ?", "Rũciũ nĩngathiĩ ndũnyũ."]),
    "Dholuo": (None, ["Oyawore, idhi nade kawuono?", "Kiny abiro dhi chiro."]),
    "Ndebele": (None, ["Livuke njani, unjani lamuhla?", "Kusasa ngizakuya emsebenzini."]),
    "Hiligaynon": (None, ["Maayong aga, kamusta ka subong nga adlaw?", "Makadto ako sa tienda buas sa aga."]),
    "Chhattisgarhi": (None, ["जोहार, आज तंय कइसे हस?", "मंय काली बिहनिया बजार जाहूं।"]),
}


class Attention(nn.Module):
    """nn.MultiheadAttention for one whole text; its own code fixes the text's length when exported."""

    def __init__(self, a):
        super().__init__()
        self.a = a

    def forward(self, query, key=None, value=None, key_padding_mask=None, need_weights=False):
        a, x = self.a, query[:, 0]
        q, k, v = (p.reshape(-1, a.num_heads, a.head_dim).transpose(0, 1) for p in F.linear(x, a.in_proj_weight, a.in_proj_bias).chunk(3, -1))
        w = torch.softmax(q @ k.transpose(1, 2) / a.head_dim**0.5, -1)
        y = (w @ v).transpose(0, 1).reshape(-1, a.embed_dim)
        return F.linear(y, a.out_proj.weight, a.out_proj.bias).unsqueeze(1), None


class Voice(nn.Module):
    """FastSpeech2 for one text, without the training code's masks and lists."""

    def __init__(self, fs):
        super().__init__()
        self.fs = fs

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

    def forward(self, ids, speaker, length):
        return self.mel(ids, speaker, length).transpose(1, 2)


def istft(mag, x, y, n=1024, hop=256):
    """What QVoice's IndicTinySynthesis.istft does with Vocos's output."""
    frames = np.fft.irfft(mag * (x + 1j * y), n=n, axis=0)
    window = 0.5 - 0.5 * np.cos(2 * np.pi * np.arange(n) / n)
    total = (frames.shape[1] - 1) * hop + n
    out, env = np.zeros(total), np.zeros(total)
    for i in range(frames.shape[1]):
        out[i * hop : i * hop + n] += frames[:, i] * window
        env[i * hop : i * hop + n] += window**2
    return (out / np.maximum(env, 1e-8))[n // 2 : -(n // 2)].astype(np.float32)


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


def trial(name, models, out):
    from loguru import logger

    logger.remove()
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
    print("own vocoder", voc_config.model.istft_layer, voc_config.model.upsample_initial_channel, voc_config.model.upsample_rates)
    a, m = fs.config.preprocessing.audio, fs.config.model
    rate = voc_config.preprocessing.audio.output_sampling_rate
    print("speakers", dict(fs.speaker2id), "languages", dict(fs.lang2id), "rate", rate, "n_fft", a.n_fft, "hop", a.fft_hop_size, "mels", a.n_mels, a.f_min, a.f_max, a.spec_type)
    print("text level", m.target_text_representation_level, "gst", m.use_global_style_token_module, "levels", m.variance_predictors.pitch.level, m.variance_predictors.energy.level)
    print("parameters", sum(p.numel() for p in fs.parameters()), sum(p.numel() for p in voc.generator.parameters()))
    print("symbols", len(fs.text_processor.symbols), json.dumps(fs.text_processor.symbols, ensure_ascii=False)[:1500])
    print("cleaners", [getattr(c, "__name__", c) for c in fs.config.text.cleaners], "replace", fs.config.text.to_replace)

    net = Voice(fs).eval()
    encode = lambda t: torch.tensor([fs.text_processor.encode_text(t)])
    print("not in its alphabet:", [fs.text_processor.get_missing_symbols(t, quiet=True) for t in sentences])
    ids, spk, one = encode(sentences[0]), torch.tensor([0]), torch.tensor([1.0])
    with torch.no_grad():
        batch = dict(text=ids, src_lens=torch.tensor([ids.shape[1]]), max_src_len=ids.shape[1], mel_lens=None, max_mel_len=10**6, speaker_id=spk, language_id=spk, duration=[None], energy=None, pitch=None, mel_style_reference=None, basename=["x"])
        mel_ref = fs(batch, inference=True)[fs.output_key].transpose(1, 2)
        for conformer in (fs.encoder, fs.decoder):
            for layer in conformer.conformer_layers:
                layer.self_attn = Attention(layer.self_attn)
        mel = net(ids, spk, one)
    print("same mel:", tuple(mel_ref.shape), tuple(mel.shape), "max difference", float((mel_ref - mel).abs().max()) if mel.shape == mel_ref.shape else "SHAPES DIFFER")

    path = f"{out}/{name}.onnx"
    torch.onnx.export(net, (ids, spk, one), path, input_names=["ids", "speaker", "length"], output_names=["mel"],
                      dynamic_axes={"ids": {1: "t"}, "mel": {2: "f"}}, opset_version=17, dynamo=False)
    from onnxruntime.quantization import QuantType, quantize_dynamic
    small = f"{out}/{name}.int8.onnx"
    quantize_dynamic(path, small, weight_type=QuantType.QUInt8, op_types_to_quantize=["MatMul", "Gather"])
    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    full, quant = (ort.InferenceSession(p, options, providers=["CPUExecutionProvider"]) for p in (path, small))
    vocos = ort.InferenceSession(f"{models}/vocos-22khz-univ.onnx", options, providers=["CPUExecutionProvider"])

    def mels(s, t, sid):
        return s.run(None, {"ids": encode(t).numpy(), "speaker": np.array([sid]), "length": np.array([1.0], np.float32)})[0]

    def light(m):
        mag, x, y = vocos.run(None, {vocos.get_inputs()[0].name: m})
        return istft(mag[0], x[0], y[0])

    def own(m):
        with torch.no_grad():
            return synthesize_data(torch.from_numpy(m), voc, voc_config)[0].flatten().numpy()

    o = mels(full, sentences[1], 0)
    with torch.no_grad():
        t = net(encode(sentences[1]), spk, one).numpy()
    print("ONNX", os.path.getsize(path), "bytes, int8", os.path.getsize(small), "bytes; frames", o.shape[2], t.shape[2], "max difference", float(np.abs(o - t).max()) if o.shape == t.shape else "SHAPES DIFFER")

    def recogniser(folder, make):
        files = os.listdir(folder)
        return make(lambda part: f"{folder}/" + sorted(f for f in files if part in f)[0])

    omni = [f for f in os.listdir(models) if "omnilingual" in f][0]
    ears = {"omni": recogniser(f"{models}/{omni}", lambda p: sherpa_onnx.OfflineRecognizer.from_omnilingual_asr_ctc(model=p("model"), tokens=p("tokens"), num_threads=4))}
    if code:
        ears["whisper"] = recogniser(f"{models}/sherpa-onnx-whisper-turbo", lambda p: sherpa_onnx.OfflineRecognizer.from_whisper(encoder=p("encoder.int8"), decoder=p("decoder.int8"), tokens=p("tokens"), language=code, num_threads=4))

    def hear(ear, x):
        st = ears[ear].create_stream()
        st.accept_waveform(rate, x)
        ears[ear].decode_stream(st)
        return st.result.text

    header = lines[0].split("|")
    column = header.index("characters") if "characters" in header else 1
    verses = [l.split("|")[column] for l in lines[1:]]
    verses = [v for v in verses if 40 < len(v) < 110][:: max(1, len(verses) // 8)][:6]
    ways = {"light": lambda t, sid: light(mels(full, t, sid)), "light-int8": lambda t, sid: light(mels(quant, t, sid)), "own": lambda t, sid: own(mels(full, t, sid))}
    for sid in range(min(4, max(1, len(fs.speaker2id)))):
        for way, say in ways.items():
            if sid and way != "light":
                continue
            rows, spent, seconds, pitches = [], 0.0, 0.0, []
            for i, (kind, t) in enumerate([("everyday", t) for t in sentences] + [("verse", t) for t in verses]):
                t0 = time.time()
                x = say(t, sid)
                spent += time.time() - t0
                seconds += len(x) / rate
                pitches.append(pitch(x, rate))
                heard = {e: hear(e, x) for e in ears}
                rows.append((kind, {e: cer(t, h) for e, h in heard.items()}))
                if way == "light":
                    print(f"  speaker {sid} {kind}: {t}")
                    for e, h in heard.items():
                        print(f"     {e} {rows[-1][1][e]:.2f}: {h}")
                with wave.open(f"{out}/{name}-{sid}-{way}-{i}.wav", "wb") as f:
                    f.setnchannels(1); f.setsampwidth(2); f.setframerate(rate)
                    f.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
            mean = lambda k, e: round(float(np.mean([c[e] for kk, c in rows if kk == k])), 3)
            scores = "; ".join(f"{e}: everyday {mean('everyday', e)}, verses {mean('verse', e)}" for e in ears)
            print(f"RESULT {name} speaker {sid} {way}: CER {scores}; RTF {spent / seconds:.3f}; pitch {np.median(pitches):.0f} Hz; {seconds:.0f} s; peak {np.abs(x).max():.2f}")


if __name__ == "__main__":
    models, out = sys.argv[1:3]
    os.makedirs(out, exist_ok=True)
    failed = []
    for name in sys.argv[3:]:
        print(f"===== {name}", flush=True)
        try:
            trial(name, models, out)
        except Exception:
            traceback.print_exc()
            failed.append(name)
        sys.stdout.flush()
    print("FAILED:", failed or "none")
    sys.exit(bool(failed))
