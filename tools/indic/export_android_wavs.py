"""Collect two fixed private research WAVs with strict report integrity checks.
Binary exec-out first; shell-v2 and ASCII base64 transports as verified fallbacks.
Never accept altered bytes or export other application files.
"""
import argparse, base64, binascii, hashlib, io, json, re, subprocess, wave, zipfile
from pathlib import Path

PACKAGE = 'com.riniso.qvoice.indicprobe'
ALLOWED_PACKAGES = {PACKAGE, "com.riniso.qvoice.indicprobe.matched", "com.riniso.qvoice.indicprobe.regression", "com.riniso.qvoice.indicprobe.concurrent"}
MAX_WAV = 44 + 2 * 720000


def read_report(report):
    raw = Path(report).read_bytes()
    if len(raw) > 1_000_000: raise ValueError('report too large')
    lines = raw.decode('utf-16' if raw.startswith((b'\xff\xfe', b'\xfe\xff')) else 'utf-8-sig').splitlines()
    if 'QVOICE_INDIC_PROBE_COMPLETED' not in lines: raise ValueError('probe incomplete')
    rows = [json.loads(line) for line in lines if line.startswith('{')]
    if len(rows) != 1 or rows[0]['status'] != 'completed': raise ValueError('invalid report')
    return rows[0]


def collect(adb, serial, name, info, package=PACKAGE):
    if package not in ALLOWED_PACKAGES: raise ValueError("invalid research package")
    if name not in ('fresh-female.wav','fresh-male.wav'): raise ValueError('invalid filename')
    expected_hash = info['sha256']; expected_bytes = info['bytes']; samples = info['samples']
    if (info['file'] != name or type(samples) is not int or not 1 <= samples <= 720000
            or type(expected_bytes) is not int or expected_bytes != 44 + 2*samples
            or not isinstance(expected_hash,str) or not re.fullmatch('[0-9a-f]{64}',expected_hash)):
        raise ValueError('invalid metadata')
    diagnostics = []
    path = f'files/{name}'
    prefix = [adb,'-s',serial]
    transports = [('exec-out', ['exec-out','run-as',package,'cat',path]),
                  ('shell-v2', ['shell','-T','run-as',package,'cat',path]),
                  ('base64', ['shell','-T','run-as',package,'base64',path])]
    for mode, args in transports:
        try:
            response = subprocess.run(prefix+args,check=True,capture_output=True,timeout=30).stdout
            if len(response) > 2*MAX_WAV: raise ValueError('transport response too large')
            b = base64.b64decode(re.sub(rb'[\r\n\t ]',b'',response),validate=True) if mode=='base64' else response
            digest = hashlib.sha256(b).hexdigest()
            if len(b)!=expected_bytes or digest!=expected_hash:
                raise ValueError(f'expected {expected_bytes} bytes sha256={expected_hash}; received {len(b)} bytes sha256={digest}')
            with wave.open(io.BytesIO(b),'rb') as w:
                if (w.getnchannels(),w.getsampwidth(),w.getframerate(),w.getnframes())!=(1,2,24000,samples):
                    raise ValueError('invalid WAV format')
                if len(w.readframes(samples))!=2*samples: raise ValueError('truncated PCM')
            print(f'{name}: verified {len(b)} bytes via {mode}')
            return b
        except (subprocess.SubprocessError, OSError, ValueError, binascii.Error, wave.Error, EOFError) as e:
            # Do not include arbitrary subprocess stdout in diagnostics.
            message = str(e) if isinstance(e,ValueError) else type(e).__name__
            diagnostics.append(f'{mode}: {message}')
            print(f'{name}: {diagnostics[-1]}')
    raise ValueError(f'{name}: all verified transports failed; ' + '; '.join(diagnostics))


def export(adb, serial, report, output, package=PACKAGE):
    row=read_report(report)
    if Path(output).exists(): raise FileExistsError(output)
    files={}
    for voice in ('female','male'):
        name=f'fresh-{voice}.wav'
        files[name]=collect(adb,serial,name,row['fresh_synthesis'][voice],package=package)
    with zipfile.ZipFile(output,'x',compression=zipfile.ZIP_DEFLATED) as z:
        z.writestr('report.json',json.dumps(row,ensure_ascii=False,indent=2))
        for name,b in files.items(): z.writestr(name,b)

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for name in ('adb','serial','report','output'): p.add_argument(name)
    p.add_argument("--package",choices=sorted(ALLOWED_PACKAGES),default=PACKAGE)
    a=p.parse_args(); export(a.adb,a.serial,a.report,a.output,a.package)
    print('Verified Android-generated WAV archive:',a.output)
