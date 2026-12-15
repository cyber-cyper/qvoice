"""Stage local, reviewed inputs for a private ARM64 test APK. No upstream imports/inference."""
import hashlib, json, shutil, sys, tempfile, zipfile
from pathlib import Path
from tamil_probe import verify, REVIEWED_MANIFEST
from dsp.compare_capture import validated
CAPTURE_SHA = '5b5cd4d2c795bbddd467f671a3000a11a092b5a4280b9e2398f0612b69ac911c'
GRAPHS = {'text_encoder.onnx':'913df02b6f584c6725ee74c955d7c55544ae5aab62bf66e3f8eb422612f41b67','flow_decoder.onnx':'0cd773b1069dae3a79b9925026a9529a2bb2c4277f219ff76d469a7fcab1eabe','vocoder.onnx':'44d36238a761750447038895ab194e2378f6f4ba2c2d089a4766fa52810ef353'}
def sha(path):
    with Path(path).open('rb') as f: return hashlib.file_digest(f, 'sha256').hexdigest()
def check_archive(archive):
    if sha(archive)!=CAPTURE_SHA: raise ValueError('expected exact verified parity ZIP')

def stage(snapshot, archive):
    snapshot=Path(snapshot).resolve(); archive=Path(archive).resolve()
    verify(snapshot, REVIEWED_MANIFEST)
    check_archive(archive)
    base=Path(__file__).resolve().parent
    main=base/'android-probe/app/src/main'
    assets=main/'assets'; kotlin=main/'java/com/riniso/qvoice/research/indic'
    if assets.exists() or kotlin.exists(): raise ValueError('use a fresh extracted source directory')
    with tempfile.TemporaryDirectory() as tmp:
        tmp=Path(tmp)
        with zipfile.ZipFile(archive) as z:
            if z.testzip() is not None: raise ValueError('invalid capture ZIP')
            # Exact archive pinned, additionally refuse path components.
            for entry in z.infolist():
                if entry.filename!=Path(entry.filename).name or entry.is_dir(): raise ValueError('invalid entry')
                (tmp/entry.filename).write_bytes(z.read(entry))
        list(validated(tmp))
        assets.mkdir(); kotlin.mkdir(parents=True)
        for n,h in GRAPHS.items():
            src=snapshot/'onnx'/n
            if sha(src)!=h: raise ValueError('model checksum mismatch')
            shutil.copyfile(src,assets/n)
            if sha(assets/n)!=h: raise ValueError('staged graph checksum mismatch')
        for f in tmp.glob('*.f32'): shutil.copyfile(f,assets/f.name)
        shutil.copyfile(tmp/'report.json',assets/'report.json')
        for n in ('FrameAlignment.kt','FlowMath.kt','SpectralReconstruction.kt','TamilTokenFrontend.kt','ResearchSynthesis.kt','TamilNumberFrontend.kt','SustainedBenchmark.kt','VerifiedAssetCache.kt','PreviewPlayback.kt'): shutil.copyfile(base/'dsp'/n,kotlin/n)
        for n in ('frontend-32B1C-reference.json','frontend-32B2C1-reference.tsv','frontend-32B2C3-reference.tsv','frontend-32B2C3B-reference.tsv'): shutil.copyfile(base/n,assets/n)
        hashes={f.name:sha(f) for f in assets.iterdir()}
        (assets/'hashes.json').write_text(json.dumps(hashes,sort_keys=True),encoding='utf-8')
    print('Staged verified graphs and reference tensors for PRIVATE test APK. Do not distribute.')
if __name__=='__main__':
    if len(sys.argv)!=3: raise SystemExit('usage: stage_android_probe.py snapshot parity.zip')
    stage(*sys.argv[1:])
