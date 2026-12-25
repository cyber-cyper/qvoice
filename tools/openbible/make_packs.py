#!/usr/bin/env python3
"""
Builds QVoice's EveryVoice packs (D-074) from OpenBibleTTS's checkpoints.
Run by .github/workflows/open-voices.yml (Hugging Face and PyTorch needed):

    make_packs.py <folder with the vocoder and recogniser> <output folder> <code>...

For each language, at the revision pinned in voices.py:
1. the FastSpeech2 model becomes one ONNX graph, ids + speaker + length scale
   -> spectrogram, checked against the original;
2. its large matrices become int8, every other weight 16-bit (cast back to
   32 when loaded): 71 MB -> about 30, no change a recogniser notices;
3. the universal 22 kHz Vocos (BSC-LT) takes the place of the model's own
   HiFi-GAN, which is ten times slower;
4. everyvoice.json: the letters the training text really used, the speakers
   with a gain that makes all voices about equally loud;
5. the finished files are run as the phone will run them, and Omnilingual ASR
   writes down what it hears: a pack that got worse stops the build.

tools/packs/everyvoice-<code>/everyvoice.json is the reviewed copy of 4 that
the app's tests read. When it exists, that very file goes into the pack; the
build only checks that it still describes the model (a gain may differ in the
third decimal from one processor to the next).

Load the checkpoints with everyvoice 0.4.1, the version that made them: 0.5.0
rejects or reorders their alphabets.
"""
import glob, json, os, re, shutil, sys, tarfile, traceback, unicodedata
from collections import Counter
import numpy as np
import torch
import torch.nn as nn
import torch.nn.functional as F
from voices import BIBLICA, MAX_CER, RECORDINGS, VOICES, pack_id

torch.backends.mha.set_fastpath_enabled(False)
MARKS = ".,;:!?،؛؟।…“”‘’ʼ-–—"
PACKS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "packs")
LOUDNESS = -18.0  # dB RMS, about the middle of the voices as they come
USUAL_MAX_CER = 0.16  # the weakest speaker offered had 0.13 in the first check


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


class Acoustic(nn.Module):
    """FastSpeech2 for one text, without the training code's masks and lists."""

    def __init__(self, fs):
        super().__init__()
        self.fs = fs
        for conformer in (fs.encoder, fs.decoder):
            for layer in conformer.conformer_layers:
                layer.self_attn = Attention(layer.self_attn)

    @staticmethod
    def conformer(module, x):
        x = x.transpose(0, 1)
        for layer in module.conformer_layers:
            x = layer(x, None)
        return x.transpose(0, 1)

    def positions(self, n):
        return self.fs.position_embedding(torch.arange(n).float())

    @staticmethod
    def variance(x, predictor, embedding, bins):
        return x + embedding((bins < predictor(x).unsqueeze(-1)).sum(-1))

    def forward(self, ids, speaker, length):
        fs, va = self.fs, self.fs.variance_adaptor
        x = self.conformer(fs.encoder, fs.text_input_layer(ids) + self.positions(ids.shape[1]))
        if fs.config.model.multispeaker:
            x = x + fs.speaker_embedding(speaker).unsqueeze(1)
        if fs.config.model.multilingual:
            x = x + fs.language_embedding(torch.zeros_like(speaker)).unsqueeze(1)
        x = self.variance(x, va.energy_predictor, va.energy_embedding, va.energy_bins)
        x = self.variance(x, va.pitch_predictor, va.pitch_embedding, va.pitch_bins)
        d = torch.round((torch.exp(va.duration_predictor(x)) - 1).clamp(min=0) * length)
        ends = torch.cumsum(d.to(torch.int64), 1)
        frames = torch.arange(ends[0, -1])
        x = x[:, (frames[:, None] >= ends[0][None, :]).sum(1)]
        y = fs.mel_linear(self.conformer(fs.decoder, x + self.positions(x.shape[1])))
        return (y + fs.postnet(y) if fs.config.model.use_postnet else y).transpose(1, 2)


def halve(model):
    """Stores float weights of any size as float16, cast back to float32 when the graph loads."""
    import onnx
    from onnx import numpy_helper
    casts = []
    for t in model.graph.initializer:
        if t.data_type == onnx.TensorProto.FLOAT and np.prod(t.dims) >= 1024:
            a = numpy_helper.to_array(t)
            assert np.abs(a).max() < 65000, t.name
            name = t.name
            t.CopyFrom(numpy_helper.from_array(a.astype(np.float16), name + "_16"))
            casts.append(onnx.helper.make_node("Cast", [name + "_16"], [name], to=onnx.TensorProto.FLOAT, name="cast_" + name))
    for c in reversed(casts):
        model.graph.node.insert(0, c)
    onnx.checker.check_model(model)
    return model


def acoustic_onnx(fs, out):
    import onnx
    from onnxruntime.quantization import QuantType, quantize_dynamic
    net = Acoustic(fs).eval()
    ids = torch.tensor([fs.text_processor.encode_text(fs.sample)])
    args = (ids, torch.tensor([0]), torch.tensor([1.0]))
    with torch.no_grad():
        mel = net(*args)
    # A duration of exactly half a frame may round the other way: one frame more or less.
    n = min(mel.shape[2], fs.reference.shape[2])
    apart = float((mel[..., :n] - fs.reference[..., :n]).abs().mean())
    print("ORIGINAL", tuple(fs.reference.shape), "here", tuple(mel.shape), "mean difference", apart)
    assert abs(mel.shape[2] - fs.reference.shape[2]) <= 2 and (mel.shape != fs.reference.shape or apart < 1e-3), "differs from the original model"
    torch.onnx.export(net, args, out + ".32", input_names=["ids", "speaker", "length"], output_names=["mel"],
                      dynamic_axes={"ids": {1: "t"}, "mel": {2: "f"}}, opset_version=17, dynamo=False)
    quantize_dynamic(out + ".32", out + ".8", weight_type=QuantType.QUInt8, op_types_to_quantize=["MatMul", "Gather"])
    onnx.save(halve(onnx.load(out + ".8")), out)
    os.remove(out + ".32"); os.remove(out + ".8")


def vocoder_onnx(source, out):
    """Vocos as published, but with the spectrum's two parts as outputs, like the Indian packs' vocoder."""
    import onnx
    from onnx import helper
    m = onnx.load(source)
    mag, x, y = (o.name for o in m.graph.output)
    assert (mag, x, y) == ("mag", "x", "y")
    m.graph.node.extend([helper.make_node("Mul", [mag, x], ["real"]), helper.make_node("Mul", [mag, y], ["imag"])])
    del m.graph.output[:]
    m.graph.output.extend(helper.make_tensor_value_info(n, onnx.TensorProto.FLOAT, [None, None, None]) for n in ("real", "imag"))
    assert [i.name for i in m.graph.input] == ["mels"]
    m.graph.input[0].name = "mel"
    for node in m.graph.node:
        for i, name in enumerate(node.input):
            if name == "mels":
                node.input[i] = "mel"
    onnx.save(halve(m), out)


def symbols(fs, texts):
    """What the voice can say → id: letters with their accents and pauses its training text really has."""
    tp, seen = fs.text_processor, Counter()
    for t in texts:
        seen.update(tp.encode_text(t))
    out = {}
    for s in sorted(set(tp.symbols) | set(tp.punctuation_characters)):
        if s.startswith("<") or s == "\x80":
            continue
        i = tp._symbol_to_id[s]  # its own id, also for marks: training did not merge them into <PERIOD>, <COMMA>…
        letters = all(unicodedata.category(c)[0] in "LM" or c in "\u200c\u200d" for c in s) and unicodedata.category(s[0]) != "Mn"
        # Hebrew letters head some psalms; nobody reads them out.
        if seen[i] >= 20 and (s == " " or s in MARKS or letters) and not any("\u0590" <= c <= "\u05ff" for c in s):
            out[unicodedata.normalize("NFC", s)] = i
    return out


def istft(real, imag, n=1024, hop=256):
    """IndicTinySynthesis.istft in the app."""
    frames = np.fft.irfft(real + 1j * imag, n=n, axis=0)
    window = 0.5 - 0.5 * np.cos(2 * np.pi * np.arange(n) / n)
    total = (frames.shape[1] - 1) * hop + n
    out, env = np.zeros(total), np.zeros(total)
    for i in range(frames.shape[1]):
        out[i * hop : i * hop + n] += frames[:, i] * window
        env[i * hop : i * hop + n] += window**2
    return (out / np.maximum(env, 1e-8))[n // 2 : -(n // 2)].astype(np.float32)


def cer(a, b):
    a, b = ("".join(c for c in unicodedata.normalize("NFC", s.lower()) if unicodedata.category(c)[0] in "LMN") for s in (a, b))
    p = list(range(len(b) + 1))
    for i, x in enumerate(a, 1):
        q = [i]
        for j, y in enumerate(b, 1):
            q.append(min(p[j] + 1, q[-1] + 1, p[j - 1] + (x != y)))
        p = q
    return p[-1] / max(1, len(a))


def recogniser(folder):
    import sherpa_onnx
    d = glob.glob(f"{folder}/*omnilingual*")[0]
    r = sherpa_onnx.OfflineRecognizer.from_omnilingual_asr_ctc(model=glob.glob(f"{d}/model*.onnx")[0], tokens=f"{d}/tokens.txt", num_threads=4)

    def hear(x):
        s = r.create_stream()
        s.accept_waveform(22050, x)
        r.decode_stream(s)
        return s.result.text
    return hear


README = """{name} for QVoice (https://github.com/cyber-cyper/qvoice)

The voice model is OpenBibleTTS's EveryVoice-OpenBible-{hf}
(https://huggingface.co/multilingual-tts/EveryVoice-OpenBible-{hf}, revision
{revision}), CC BY-SA 4.0
(https://creativecommons.org/licenses/by-sa/4.0/). It was trained on audio
recordings of the Bible published on open.bible under CC BY-SA 4.0, copyright
{recordings}.
{original}

Changes made for QVoice: converted from PyTorch to ONNX (model.onnx), weights
stored as 8-bit and 16-bit numbers, its own vocoder replaced, a volume per
speaker (everyvoice.json). This pack is under the same licence, CC BY-SA 4.0.
No endorsement by OpenBibleTTS's authors or the owners of the recordings is
implied.

vocoder.onnx: Vocos, https://huggingface.co/BSC-LT/vocos-mel-22khz, Copyright
2024 Language Technologies Unit, Barcelona Supercomputing Center, Apache
License 2.0 (http://www.apache.org/licenses/LICENSE-2.0), as exported by
sherpa-onnx (vocos-22khz-univ.onnx); changed to give the complex spectrum, with
16-bit weights.
"""


def build(voice, tools, out, hear):
    import onnxruntime as ort
    from everyvoice.model.feature_prediction.FastSpeech2_lightning.fs2.model import FastSpeech2
    from huggingface_hub import snapshot_download

    code, _, name, hf, revision, chosen = voice
    d = snapshot_download(f"multilingual-tts/EveryVoice-OpenBible-{hf}", revision=revision, allow_patterns=["README.md", "feature_prediction.ckpt", "filelist.psv"])
    assert "license: cc-by-sa-4.0" in open(f"{d}/README.md", encoding="utf-8").read()
    rows = [l.split("|") for l in open(f"{d}/filelist.psv", encoding="utf-8").read().splitlines()]
    texts = [r[rows[0].index("characters")] for r in rows[1:]]

    fs = FastSpeech2.load_from_checkpoint(f"{d}/feature_prediction.ckpt", map_location="cpu").eval()
    m, a = fs.config.model, fs.config.preprocessing.audio
    assert m.target_text_representation_level.value == "characters" and not m.use_global_style_token_module
    assert (m.variance_predictors.pitch.level, m.variance_predictors.energy.level) == ("phone", "phone")
    assert (a.output_sampling_rate, a.n_fft, a.fft_hop_size, a.n_mels, a.f_min, a.f_max) == (22050, 1024, 256, 80, 0, 8000)
    verses = [t for t in texts if 50 < len(t) < 130 and not re.search(r"[\d()\[\]*+]", t)]
    verses = verses[7 :: max(1, len(verses) // 16)][:16]
    fs.sample = verses[0]
    ids = torch.tensor([fs.text_processor.encode_text(fs.sample)])
    one = torch.tensor([0])
    with torch.no_grad():
        fs.reference = fs(dict(text=ids, src_lens=torch.tensor([ids.shape[1]]), max_src_len=ids.shape[1], mel_lens=None, max_mel_len=10**6, speaker_id=one, language_id=one,
                               duration=[None], energy=None, pitch=None, mel_style_reference=None, basename=["x"]), inference=True)[fs.output_key].transpose(1, 2)

    pack = f"{out}/{pack_id(code)}"
    shutil.rmtree(pack, ignore_errors=True)
    os.makedirs(pack)
    acoustic_onnx(fs, f"{pack}/model.onnx")
    vocoder_onnx(f"{tools}/vocos-22khz-univ.onnx", f"{pack}/vocoder.onnx")
    table = symbols(fs, texts)
    longest = max(map(len, table))
    marks = Counter(c for t in texts for c in re.findall(r"(?<=[^\W\d_])['’ʼ‘](?=[^\W\d_])", t))
    print("APOSTROPHE", code, marks.most_common(4), "SYMBOLS", len(table))

    def encode(t):  # EveryVoiceConfig.ids
        t, r, i = unicodedata.normalize("NFC", t), [], 0
        while i < len(t):
            n = next((n for n in range(longest, 0, -1) if t[i : i + n] in table), 0)
            r += [table[t[i : i + n]]] if n else []
            i += max(n, 1)
        return np.array([r], np.int64)

    # The pack must read text as the toolkit did in training. What the table leaves out on purpose
    # (hardly trained) may be missing or, for a cluster of letters, be read in its parts.
    tp, known = fs.text_processor, set(table.values())
    for t in verses:
        toolkit = [j for i in tp.encode_text(t) for j in ([i] if i in known else encode(tp._id_to_symbol[i])[0])]
        assert list(encode(t)[0]) == toolkit, f"{code}: reads {t} differently"
    assert "," in table or "،" in table, f"{code}: no comma"
    assert any(s in table for s in ".।۔"), f"{code}: no full stop"

    options = ort.SessionOptions()
    options.intra_op_num_threads = 4
    voice_model, vocos = (ort.InferenceSession(f"{pack}/{f}.onnx", options, providers=["CPUExecutionProvider"]) for f in ("model", "vocoder"))
    gains = []
    for sid, gender in chosen:
        errors, clips = [], []
        for t in verses:
            mel = voice_model.run(None, {"ids": encode(t), "speaker": np.array([sid]), "length": np.array([1.0], np.float32)})[0]
            real, imag = vocos.run(["real", "imag"], {"mel": mel})
            clips.append(istft(real[0], imag[0]))
            heard = hear(clips[-1])
            errors.append(cer(t, heard))
            if errors[-1] > 0.3:
                print(f"UNCLEAR {code} {sid} {errors[-1]:.2f}: {t} ||| {heard}")
        loud = 20 * np.log10(np.mean([np.sqrt(np.mean(c**2)) for c in clips]))
        gains.append(round(float(10 ** (np.clip(LOUDNESS - loud, -4, 4) / 20)), 3))
        print(f"CHECK {code} speaker {sid} ({gender}): CER mean {np.mean(errors):.3f} median {np.median(errors):.3f}, {loud:.1f} dB, gain {gains[-1]}")
        assert np.median(errors) <= MAX_CER.get(code, USUAL_MAX_CER), f"{code} speaker {sid} got worse"
    config = {
        "schema": 1,
        "_comment": f"QVoice's description of {name} (multilingual-tts/EveryVoice-OpenBible-{hf}, revision {revision}), written by tools/openbible/make_packs.py. Read by the app (EveryVoiceConfig); see docs/ARCHITECTURE.md D-074.",
        "language": code, "symbols": table, "apostrophe": marks.most_common(1)[0][0] if marks and marks.most_common(1)[0][1] >= 20 else "",
        "speakers": [{"model": s, "gain": g} for (s, _), g in zip(chosen, gains)],
        "mel_channels": 80, "n_fft": 1024, "hop": 256, "sentence_pause_ms": 150,
    }
    reviewed = f"{PACKS}/{pack_id(code)}/everyvoice.json"
    if os.path.exists(reviewed):
        with open(reviewed, encoding="utf-8") as f:
            old = json.load(f)
        assert {**old, "speakers": 0} == {**config, "speakers": 0}, f"{code}: everyvoice.json changed"
        assert [s["model"] for s in old["speakers"]] == [s["model"] for s in config["speakers"]], f"{code}: speakers changed"
        assert all(abs(a["gain"] - b["gain"]) <= 0.02 for a, b in zip(old["speakers"], config["speakers"])), f"{code}: gains changed"
        shutil.copyfile(reviewed, f"{pack}/everyvoice.json")
    else:
        with open(f"{pack}/everyvoice.json", "w", encoding="utf-8") as f:
            f.write(json.dumps(config, ensure_ascii=False, separators=(",", ":")) + "\n")
    with open(f"{pack}/README.txt", "w", encoding="utf-8") as f:
        f.write(README.format(name=name, hf=hf, revision=revision, recordings=RECORDINGS[code].rstrip("."),
                              original=BIBLICA if "Biblica" in RECORDINGS[code] else "The original work is on open.bible."))
    print("CONFIG", code, open(f"{pack}/everyvoice.json", encoding="utf-8").read().strip())
    archive = f"{pack}.tar.bz2"
    with tarfile.open(archive, "w:bz2", compresslevel=9) as t:
        for f in ["README.txt", "everyvoice.json", "model.onnx", "vocoder.onnx"]:
            i = t.gettarinfo(f"{pack}/{f}", f"{pack_id(code)}/{f}")
            i.mtime, i.uid, i.gid, i.uname, i.gname, i.mode = 0, 0, 0, "", "", 0o644
            with open(f"{pack}/{f}", "rb") as fh:
                t.addfile(i, fh)
    print("PACK", code, os.path.getsize(archive), {f: os.path.getsize(f"{pack}/{f}") for f in os.listdir(pack)}, flush=True)
    shutil.rmtree(pack)


if __name__ == "__main__":
    from loguru import logger
    logger.remove()
    tools, out = sys.argv[1:3]
    os.makedirs(out, exist_ok=True)
    hear = recogniser(tools)
    failed = []
    for code in sys.argv[3:]:
        try:
            build(next(v for v in VOICES if v[0] == code), tools, out, hear)
        except Exception:
            traceback.print_exc()
            failed.append(code)
    print("FAILED:", failed or "none")
    sys.exit(bool(failed))
