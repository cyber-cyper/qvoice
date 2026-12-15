"""Research-only real tensor capture, using the previously reviewed local snapshot.
Requires an isolated offline environment. No model downloading or installation.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import sys
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parent))
from tamil_probe import REVIEWED_MANIFEST, SAMPLES, verify, write_wave, validate_pcm, digest


def capture(snapshot, output, *, threads=2):
    import numpy as np
    root, out = Path(snapshot).resolve(), Path(output).resolve()
    if root == out or root in out.parents:
        raise ValueError('output must be outside snapshot')
    verify(root, REVIEWED_MANIFEST)
    out.mkdir(parents=True, exist_ok=False)
    sys.dont_write_bytecode = True
    os.environ.pop('INDIC_TTS_ROMANISED_DIR', None)
    os.environ['HF_HUB_OFFLINE'] = '1'
    os.environ['TRANSFORMERS_OFFLINE'] = '1'
    sys.path.insert(0, str(root))
    from indic_tiny_tts.export.onnx_infer import TinyTTSOnnx, durations, length_regulate, torch_linspace, istft
    tts = TinyTTSOnnx(root, threads=threads, providers=['CPUExecutionProvider'])
    if tts.sample_rate != 24000 or tts.voices != {'female':'ta_F','male':'ta_M'} or tts.n_timesteps != 4 or tts.n_fft != 1024 or tts.hop != 256 or tts.padding != 'center':
        raise ValueError('unexpected model settings')
    report = {'manifest_sha256': REVIEWED_MANIFEST, 'cases': [], 'status': 'incomplete'}
    def save():
        (out/'report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2, allow_nan=False), encoding='utf-8')
    save()
    try:
        text = SAMPLES['numbers']
        chunks = tts._chunks(tts.normalize(text))
        if len(chunks) != 1:
            raise ValueError('single-chunk parity fixture required')
        ids = tts._ids(chunks[0])
        if not ids or 1 in ids or len(ids)>2048:
            raise ValueError('invalid tokens')
        for voice, speaker in tts.voices.items():
            enc = tts.encode(ids, speaker)
            scale = float(tts.length_scale[speaker])
            w, frames, padded = durations(enc['logw'][0,0], scale, tts.frame_multiple)
            if not 2 <= frames <= padded <= 5626:
                raise ValueError('frame limit')
            mu, mask = length_regulate(enc['mu_x'][0], w, frames, padded)
            rng = np.random.default_rng(0)
            z = rng.standard_normal((1,100,padded),dtype=np.float32)*np.float32(tts.temperature)
            arrays = {'mu_x':enc['mu_x'], 'logw':enc['logw'], 'cond':enc['cond'], 'durations':w, 'mu_y':mu, 'mask':mask, 'z':z}
            x = z.copy(); times = torch_linspace(0.,1.,5)
            for i in range(4):
                v = tts.sessions['flow_decoder'].run(None, {'x':x, 'mask':mask.reshape(1,1,-1), 'mu':mu.reshape(1,100,padded), 't':np.asarray([times[i]],np.float32), 'cond':enc['cond']})[0]
                arrays[f'velocity{i}'] = v
                x = x + (times[i+1]-times[i])*v
                arrays[f'state{i}'] = x
            np.testing.assert_allclose(x,tts.decode(mu,mask,enc['cond'],z),rtol=1e-6,atol=1e-6)
            mel = (x[:,:,:frames]*tts.mel_std+tts.mel_mean).astype(np.float32)
            real,imag = tts.sessions['vocoder'].run(None, {'mel':mel})
            pcm = istft(real[0],imag[0],1024,256,'center')
            clipped = np.clip(pcm,-1,1).astype(np.float32)
            reference = tts.synthesize(text,voice=voice,seed=0)
            np.testing.assert_allclose(clipped,reference,rtol=1e-5,atol=1e-6)
            validate_pcm(clipped)
            arrays.update(mel=mel,real=real,imag=imag,pcm=pcm)
            # Explicit little-endian float32, no pickle or object arrays. Metadata kept separate.
            case = {'voice':voice,'tokens':ids,'length_scale':scale,'frames':int(frames),'padded':int(padded),'arrays':{}}
            for name,value in arrays.items():
                a = np.ascontiguousarray(value,dtype='<f4')
                if not np.isfinite(a).all() or a.size>4300000:
                    raise ValueError('invalid or oversized tensor')
                path = out/f'{voice}-{name}.f32'; path.write_bytes(a.tobytes())
                case['arrays'][name] = {'file':path.name,'shape':list(a.shape),'sha256':digest(path)}
            wav = out/f'{voice}-numbers.wav'; write_wave(wav,clipped)
            case['wav_sha256'] = digest(wav)
            report['cases'].append(case); save()
        report['status'] = 'capture completed; Kotlin comparison pending'
    except Exception as exc:
        report['error'] = f'{type(exc).__name__}: {exc}'
        raise
    finally:
        save()


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('snapshot'); p.add_argument('output'); p.add_argument('--reviewed-source-and-notices',action='store_true',required=True)
    args=p.parse_args(); capture(args.snapshot,args.output)

if __name__=='__main__': main()
