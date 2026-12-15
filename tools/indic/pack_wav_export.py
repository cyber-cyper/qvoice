"""Private two-WAV export, file-protocol transport, fail closed on every hash.
No model files, production data, shared storage, or Windows binary stdin.
"""
import hashlib, io, json, re, subprocess, tempfile, time, uuid, wave, zipfile
from pathlib import Path
import pack_app_integration as p

NAMES=('fresh-female.wav','fresh-male.wav')
PACKAGE=p.g.PACKAGE


def verify_wav(data, row):
    if len(data)!=row['bytes'] or hashlib.sha256(data).hexdigest()!=row['sha256']:
        raise ValueError('WAV size/hash mismatch: '+row['file'])
    with wave.open(io.BytesIO(data),'rb') as w:
        if (w.getnchannels(),w.getsampwidth(),w.getframerate(),w.getnframes())!=(1,2,24000,row['samples']) or len(w.readframes(row['samples']))!=2*row['samples']:
            raise ValueError('WAV format mismatch: '+row['file'])
    return data


def collect_pair(adb,serial,rows,runner=subprocess.run,sleep=time.sleep,*,names=NAMES,max_samples=720000):
    if not re.fullmatch(r'[A-Za-z0-9._:-]{1,128}',serial):raise ValueError('Invalid serial')
    if len(names)!=2 or len(set(names))!=2 or any(not re.fullmatch(r'(?:fresh|review)-(?:female|male)(?:-(?:075|150|document|calendar|measurement|finance|abbreviation|pronunciation))?\.wav',n) for n in names) or tuple(x['file'] for x in rows)!=names:raise ValueError('Unexpected filenames')
    if type(max_samples) is not int or not 1<=max_samples<=3000000:raise ValueError('Invalid sample limit')
    for x in rows:
        if type(x['samples']) is not int or not 1<=x['samples']<=max_samples or x['bytes']!=44+2*x['samples'] or not re.fullmatch(r'[0-9a-f]{64}',x['sha256']):raise ValueError('Invalid WAV metadata')
    total=sum(x['bytes'] for x in rows)
    prefix=[str(adb),'-s',serial]
    diagnostics=[]
    def run(*args):
        return runner(prefix+list(args),stdin=subprocess.DEVNULL,capture_output=True,check=True,timeout=60).stdout
    def shell(command):return run('shell','-T',command)
    def describe(exc):
        stderr=getattr(exc,'stderr',None) or b''
        if isinstance(stderr,bytes):stderr=stderr[:1500].decode('utf-8',errors='replace')
        return f'{type(exc).__name__}: {exc}; stderr={stderr}'

    def split(raw):
        if len(raw)!=total:raise ValueError(f'Pair size {len(raw)}, expected {total}')
        offset=0; result={}
        for x in rows:
            end=offset+x['bytes'];result[x['file']]=verify_wav(raw[offset:end],x);offset=end
        return result

    def cleanup(remote_dir,remote):
        # Only this run's unique shell-owned staging directory and fixed file.
        # Do not recurse or remove any unrelated entry. A lost exit status is
        # not proof of residue: verify absence independently, with a sentinel.
        issues=[]
        for retry in range(1,4):
            try:
                shell(f'if [ -d {remote_dir} ] && [ ! -L {remote_dir} ]; then rm -f {remote}; rmdir {remote_dir}; fi')
            except (OSError,subprocess.SubprocessError) as exc:
                issues.append(f'cleanup {retry}: '+describe(exc))
            try:
                absent=shell(f'if [ ! -e {remote_dir} ] && [ ! -L {remote_dir} ]; then printf QVOICE_STAGE_ABSENT; else exit 1; fi')
                if absent.strip()!=b'QVOICE_STAGE_ABSENT':raise ValueError('Missing absence sentinel')
                if issues:print('WAV staging cleanup recovered: '+'; '.join(issues),flush=True)
                return
            except (OSError,ValueError,subprocess.SubprocessError) as exc:
                issues.append(f'absence {retry}: '+describe(exc))
            if retry<3:sleep(retry)
        raise RuntimeError(f'WAV staging cleanup failed: {remote_dir}: '+'; '.join(issues))

    # A single binary-safe read avoids staging altogether when supported.
    # ADB stdout is captured by Python, never by PowerShell text redirection.
    try:
        outcome=split(run('exec-out','run-as',PACKAGE,'cat',*(f'files/{n}' for n in names)))
    except (OSError,ValueError,subprocess.SubprocessError,wave.Error,EOFError) as exc:
        diagnostics.append('direct pair: '+describe(exc));print(diagnostics[-1],flush=True)
    else:
        for name,data in outcome.items():print(f'{name}: verified {len(data)} bytes via paired exec-out',flush=True)
        return outcome

    for attempt in range(1,4):
        remote_dir='/data/local/tmp/qvoice-wav-'+uuid.uuid4().hex
        remote=remote_dir+'/pair.bin'
        owned=False; outcome=None; failure=None
        try:
            shell(f'umask 077 && mkdir {remote_dir}');owned=True
            shell(f'umask 077 && run-as {PACKAGE} cat files/{names[0]} files/{names[1]} > {remote}')
            size=shell(f'wc -c < {remote}').decode('ascii').strip()
            if not size.isdigit() or int(size)!=total:raise ValueError(f'Device pair size {size!r}, expected {total}')
            with tempfile.TemporaryDirectory(prefix='qvoice-wav-') as td:
                local=Path(td)/'pair.bin';run('pull',remote,str(local))
                if local.stat().st_size!=total:raise ValueError('Pulled pair size mismatch')
                raw=local.read_bytes()
            outcome=split(raw)
        except (OSError,ValueError,subprocess.SubprocessError,wave.Error,EOFError) as exc:
            failure=exc
            diagnostics.append(f'attempt {attempt}: '+describe(exc))
            if not owned:diagnostics.append(f'Staging mkdir not acknowledged; possible residue at {remote_dir}')
        finally:
            if owned:
                try:cleanup(remote_dir,remote)
                except RuntimeError as exc:
                    # Preserve both the original error and cleanup failure.
                    raise RuntimeError(str(exc)+'; transfer diagnostics: '+'; '.join(diagnostics)) from exc
        if failure is None:
            for name,data in outcome.items():print(f'{name}: verified {len(data)} bytes via staged adb pull (attempt {attempt})',flush=True)
            return outcome
        print(diagnostics[-1],flush=True)
        if attempt<3:sleep(attempt)
    raise ValueError('All paired WAV export attempts failed: '+'; '.join(diagnostics))


def export(adb,serial,report,output,runner=subprocess.run):
    output=Path(output)
    if output.exists():raise FileExistsError(output)
    r=p.g.read_report(report)
    if r.get('package')!=PACKAGE or r.get('status')!='completed' or r.get('order') not in ('english-first','java-first'):raise ValueError('Invalid private report')
    p.validate_pack(r);p.l.validate_stress(r)
    rows=[x for x in p.t.tamil_rows(r) if x['round']==2]
    files=collect_pair(adb,serial,rows,runner=runner)
    # No partial archive is published on transport failure. Exclusive creation.
    with zipfile.ZipFile(output,'x',zipfile.ZIP_DEFLATED) as z:
        z.writestr('report.json',json.dumps(r,ensure_ascii=False,indent=2,allow_nan=False))
        for name,data in files.items():z.writestr(name,data)
    print('VERIFIED_PRIVATE_WAV_PAIR_EXPORT',flush=True)
