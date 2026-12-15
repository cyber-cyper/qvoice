"""Isolated desktop research probe. Never used by the Android app.
Run verify first, independently review all executable source and notices, then run.
No model downloads, package installation or network calls in this script.
"""
import argparse
import hashlib
import json
import math
import os
from pathlib import Path, PurePosixPath
import re
import sys
import time
import wave
import platform

REVISION = '17681b67fe591d4594a9d2da2efe116ce49575fd'
REPO = 'sulabhkatiyar/indic-tiny-tts-tamil'
REVIEWED_MANIFEST = '0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73'
GRAPHS = ('onnx/text_encoder.onnx', 'onnx/flow_decoder.onnx', 'onnx/vocoder.onnx')
REQUIRED = (*GRAPHS, 'config.json', 'LICENSE.md', 'README.md', 'indic_tiny_tts/__init__.py')
SAMPLES = {'greeting': 'வணக்கம்! இன்று ஒரு நல்ல நாள்.',
           'numbers': 'நாளை காலை 10 மணிக்கு ₹500 செலுத்த வேண்டும்.',
           'reading': 'நாம் தினமும் புதிய விஷயங்களைக் கற்றுக்கொள்ளலாம். புத்தகங்கள் நமது அறிவை வளர்க்கின்றன.'}
HEX = re.compile(r'[0-9a-f]{64}\Z')
MAX_FILE = 256 * 1024**2
MAX_TOTAL = 512 * 1024**2


def digest(path):
    h = hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda: f.read(1024**2), b''):
            h.update(block)
    return h.hexdigest()


def unique(pairs):
    result = {}
    for k, v in pairs:
        if k in result:
            raise ValueError('duplicate JSON key: ' + k)
        result[k] = v
    return result


def safe_name(name):
    if not isinstance(name, str) or not name or not re.fullmatch(r'[A-Za-z0-9_. /-]+', name):
        raise ValueError('unsafe manifest path')
    p = PurePosixPath(name)
    if p.is_absolute() or any(s in ('', '.', '..') or s.endswith(('.', ' ')) or s.split('.')[0].upper() in {'CON','PRN','AUX','NUL',*(f'COM{i}' for i in range(1,10)),*(f'LPT{i}' for i in range(1,10))} for s in name.split('/')):
        raise ValueError('unsafe manifest path: ' + name)
    if p.parts[0] in ('.cache', 'MANIFEST.json') or '__pycache__' in p.parts or p.suffix == '.pyc':
        raise ValueError('reserved path: ' + name)
    return p


def verify(root, expected_manifest=None):
    root = Path(root)
    if not root.is_dir() or root.is_symlink():
        raise ValueError('snapshot must be a real directory')
    manifest = root / 'MANIFEST.json'
    if manifest.is_symlink() or not manifest.is_file() or manifest.stat().st_size > 1024**2:
        raise ValueError('missing or invalid manifest')
    mh = digest(manifest)
    if expected_manifest is not None and mh != expected_manifest:
        raise ValueError('manifest differs from reviewed digest')
    data = json.loads(manifest.read_text(encoding='utf-8'), object_pairs_hook=unique)
    files = data.get('files')
    if not isinstance(files, dict) or not 1 <= len(files) <= 3000:
        raise ValueError('invalid manifest file map')
    names = set()
    for name, sha in files.items():
        safe_name(name)
        if name.casefold() in names or not isinstance(sha, str) or not HEX.fullmatch(sha):
            raise ValueError('duplicate path or invalid checksum')
        names.add(name.casefold())
    if any(name not in files for name in REQUIRED):
        raise ValueError('required model files not listed')
    actual = {}
    total = 0
    for directory, dirs, filenames in os.walk(root, followlinks=False):
        d = Path(directory)
        for sub in dirs:
            if (d / sub).is_symlink() or (hasattr(d / sub, 'is_junction') and (d / sub).is_junction()):
                raise ValueError('linked directory: ' + sub)
        # HF local-dir bookkeeping only; never imported or read by probe.
        if d == root and '.cache' in dirs:
            dirs.remove('.cache')
        for name in filenames:
            p = d / name
            rel = p.relative_to(root).as_posix()
            if rel == 'MANIFEST.json':
                continue
            if p.is_symlink() or not p.is_file() or rel not in files:
                raise ValueError('unexpected or linked file: ' + rel)
            size = p.stat().st_size
            total += size
            if size > MAX_FILE or total > MAX_TOTAL:
                raise ValueError('snapshot size limit exceeded')
            sha = digest(p)
            if sha != files[rel]:
                raise ValueError('checksum mismatch: ' + rel)
            actual[rel] = {'sha256': sha, 'bytes': size}
    # Acquisition deliberately excludes optional pictures/audio/PyTorch weights.
    required_download = {n for n in files if n.startswith(('indic_tiny_tts/', 'onnx/')) or n in ('config.json','LICENSE.md','README.md','pyproject.toml')}
    missing = required_download - actual.keys()
    if missing:
        raise ValueError('missing runtime files: ' + ', '.join(sorted(missing)))
    return {'repo': REPO, 'requested_revision': REVISION, 'manifest_sha256': mh,
            'files': actual, 'bytes': total,
            'note': 'Local byte consistency only; revision/provenance and licence review are independent.'}


def validate_pcm(samples, sample_rate=24000):
    import numpy as np
    a = np.asarray(samples)
    if a.ndim != 1 or not 0.1 * sample_rate <= a.size <= 60 * sample_rate:
        raise ValueError('unexpected mono audio length or shape')
    if not np.issubdtype(a.dtype, np.floating) or not np.isfinite(a).all():
        raise ValueError('nonfinite or nonfloating waveform')
    peak = float(np.max(np.abs(a)))
    rms = float(np.sqrt(np.mean(a.astype(np.float64)**2)))
    if peak > 1.0 or rms < 1e-5:
        raise ValueError('out-of-range or effectively silent audio')
    return a, {'seconds': a.size/sample_rate, 'peak': peak, 'rms': rms}


def write_wave(path, audio):
    import numpy as np
    with wave.open(str(path), 'wb') as f:
        f.setparams((1, 2, 24000, 0, 'NONE', 'not compressed'))
        f.writeframes(np.rint(audio * 32767).astype('<i2').tobytes())


def inspect_graphs(root, ort):
    result = {}
    for name in GRAPHS:
        opts = ort.SessionOptions()
        opts.intra_op_num_threads = 1
        opts.inter_op_num_threads = 1
        session = ort.InferenceSession(str(root / name), sess_options=opts, providers=['CPUExecutionProvider'])
        def info(items):
            return [{'name': x.name, 'type': x.type, 'shape': x.shape} for x in items]
        result[name] = {'inputs': info(session.get_inputs()), 'outputs': info(session.get_outputs()), 'providers': session.get_providers()}
        del session
    return result


def run(root, out, reviewed_digest, repeats, threads=2):
    if reviewed_digest != REVIEWED_MANIFEST:
        raise ValueError("Only the inspected Tamil manifest is eligible for this experiment")
    if threads not in (1, 2, 4):
        raise ValueError("Unsupported thread count")
    root, out = Path(root).resolve(), Path(out).resolve()
    if out == root or root in out.parents:
        raise ValueError('output must be outside snapshot')
    inventory = verify(root, reviewed_digest)
    out.mkdir(parents=True, exist_ok=False)
    # Offline flags are not a sandbox. The operator must disconnect networking.
    os.environ.pop('INDIC_TTS_ROMANISED_DIR', None)
    os.environ['HF_HUB_OFFLINE'] = '1'
    os.environ['TRANSFORMERS_OFFLINE'] = '1'
    os.environ['PYTHONDONTWRITEBYTECODE'] = '1'
    sys.dont_write_bytecode = True
    import numpy as np
    import onnxruntime as ort
    report = {'inventory': inventory, 'python': sys.version, 'platform': platform.platform(),
              'numpy': np.__version__, 'onnxruntime': ort.__version__, 'graphs': {}, 'trials': [], 'frontend': {}, 'threads': threads, 'status': 'incomplete'}
    def save():
        (out/'report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2, allow_nan=False), encoding='utf-8')
    save()
    try:
        report['graphs'] = inspect_graphs(root, ort)
        sys.path.insert(0, str(root))
        from indic_tiny_tts.export.onnx_infer import TinyTTSOnnx
        start = time.perf_counter()
        tts = TinyTTSOnnx(root, threads=threads, providers=["CPUExecutionProvider"])
        if tts.sample_rate != 24000 or tts.voices != {"female": "ta_F", "male": "ta_M"}:
            raise ValueError("Unexpected sample rate or speaker mapping")
        for key, text in SAMPLES.items():
            norm = tts.normalize(text)
            chunks = tts._chunks(norm)
            ids = [tts._ids(chunk) for chunk in chunks]
            if not ids or any(not x or len(x) > tts.max_tokens or 1 in x for x in ids):
                raise ValueError("Invalid sample tokens: " + key)
            report["frontend"][key] = {"text": text, "normalized": norm, "chunks": chunks, "token_ids": ids}
        save()
        report['load_seconds'] = time.perf_counter()-start
        for speaker in ('female', 'male'):
            for key, text in SAMPLES.items():
                for i in range(repeats):
                    start = time.perf_counter()
                    audio = tts.synthesize(text, voice=speaker, seed=0)
                    elapsed = time.perf_counter()-start
                    audio, metrics = validate_pcm(audio)
                    filename = f'{speaker}-{key}-{i+1}.wav'
                    write_wave(out/filename, audio)
                    report['trials'].append({'speaker': speaker, 'text': text, 'trial': i+1,
                         'file': filename, 'sha256': digest(out/filename), 'elapsed_seconds': elapsed,
                         'rtf': elapsed/metrics['seconds'], **metrics})
                    save()
        report['status'] = 'synthesis completed; listening review pending'
    except Exception as exc:
        report['error'] = f'{type(exc).__name__}: {exc}'
        raise
    finally:
        save()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='command', required=True)
    v = sub.add_parser('verify'); v.add_argument('snapshot', type=Path)
    r = sub.add_parser('run'); r.add_argument('snapshot', type=Path); r.add_argument('output', type=Path)
    r.add_argument('--reviewed-manifest', required=True); r.add_argument('--repeats', type=int, choices=range(1,6), default=2)
    r.add_argument('--reviewed-source-and-notices', action='store_true', required=True)
    r.add_argument('--threads', type=int, choices=(1,2,4), default=2)
    args = parser.parse_args()
    if args.command == 'verify':
        print(json.dumps(verify(args.snapshot), indent=2))
    else:
        if not HEX.fullmatch(args.reviewed_manifest):
            parser.error('expected a lowercase SHA-256 digest')
        run(args.snapshot, args.output, args.reviewed_manifest, args.repeats, args.threads)

if __name__ == '__main__':
    main()
