"""Serial-pinned private APK installation with post-attempt reconciliation.

Never uninstalls, clears data, switches serials or retries package-manager rejection.
The launcher must first audit package, permissions and APK contents.
"""
import argparse
import hashlib
import json
import re
import subprocess
import time
from pathlib import Path
from adb_reconnect import DeviceReadyRunner

PACKAGE = 'com.riniso.qvoice.debug.integration'
TRANSPORT = re.compile(r'protocol fault|device .*not found|device offline|device unauthorized|no devices/emulators found|closed|connection reset|broken pipe|failed to read stat response|transport error|failed to (?:read|write|connect)|error: disconnected', re.I)
PATH = re.compile(r'/data/app/[A-Za-z0-9_./+=~-]+/base\.apk')

def digest(path):
    with Path(path).open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()

def install(adb, serial, apk, audit, report, runner=subprocess.run, sleep=time.sleep, clock=time.monotonic):
    report.update(disposition='BLOCK_PRIVATE_INSTALL', package=PACKAGE, serial=serial, attempts=[])
    try:
        apk = Path(apk).resolve()
        expected = audit['apk']['sha256']
        if (audit.get('package_expected') != PACKAGE or audit.get('disposition') != 'PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
                or not isinstance(expected,str) or not re.fullmatch(r'[a-f0-9]{64}',expected) or digest(apk)!=expected):
            raise ValueError('Private APK audit/hash mismatch')
        report['expected_sha256']=expected
        ready=DeviceReadyRunner(adb,serial,runner=runner,sleep=sleep,clock=clock,budget=600,wait=90,poll=2)
        prefix=ready.prefix
        def run(args, timeout):
            ready.ready()
            return runner(prefix+args, stdin=subprocess.DEVNULL, capture_output=True, check=False, timeout=min(timeout,ready.remaining()))
        def read(args):
            # Only read-only reconciliation commands may be retried after a transport fault.
            for i in range(3):
                try:
                    r=run(args,30)
                    if r.returncode==0 and r.stdout.strip(): return r.stdout.decode('utf-8',errors='strict').strip()
                    raise ValueError('Read failed: '+((r.stderr or b'')[:1000]).decode(errors='replace'))
                except (OSError,subprocess.SubprocessError,ValueError) as exc:
                    if i==2: raise
                    sleep(min(2,ready.remaining()))
            raise AssertionError('unreachable')
        def identity():
            # Explicit sentinel distinguishes an absent package from an empty/broken ADB response.
            out=read(['shell','-T',f'pm list packages {PACKAGE} && printf "\\nQVOICE_LIST_DONE\\n"'])
            lines=out.splitlines()
            if lines[-1:]!=['QVOICE_LIST_DONE']: raise ValueError('Package-list sentinel missing')
            entries=[x for x in lines[:-1] if x]
            if any(not re.fullmatch(r'package:[A-Za-z0-9_.]+',x) for x in entries): raise ValueError('Unexpected package-list output')
            if 'package:'+PACKAGE not in entries: return None
            paths=read(['shell','-T','pm path '+PACKAGE]).splitlines()
            if len(paths)!=1 or not paths[0].startswith('package:'): raise ValueError('Unexpected private APK path or split APK')
            path=paths[0][8:]
            if not PATH.fullmatch(path) or '..' in path.split('/'): raise ValueError('Unsafe private APK path')
            out=read(['shell','-T',f'sha256sum {path}'])
            match=re.fullmatch(r'([a-fA-F0-9]{64})\s+\*?'+re.escape(path),out)
            if not match: raise ValueError('Installed APK checksum unreadable')
            return match[1].lower()
        report['before_sha256']=identity()
        if report['before_sha256']==expected:
            report.update(disposition='VERIFIED_PRIVATE_APK_INSTALLED',mode='existing_exact',installed_sha256=expected)
            return report
        for mode in ('--streaming','--no-streaming'):
            # Recheck local bytes before each install; target is fixed by the audited manifest.
            if digest(apk)!=expected: raise ValueError('APK changed before installation')
            attempt={'mode':mode}; report['attempts'].append(attempt)
            ready.ready()
            try:
                r=runner(prefix+['install',mode,'-r',str(apk)],stdin=subprocess.DEVNULL,capture_output=True,check=False,timeout=min(180,ready.remaining()))
                output=((r.stdout or b'')+b'\n'+(r.stderr or b'')).decode('utf-8',errors='replace')
                attempt.update(exit_code=r.returncode,output=output[-4000:])
                success=r.returncode==0 and 'Success' in [line.strip() for line in output.splitlines()]
                # Explicit Android package-manager failures are not transport failures.
                transport=bool(TRANSPORT.search(output)) and not re.search(r'INSTALL_FAILED|Failure\s*\[',output)
            except (OSError,subprocess.SubprocessError) as exc:
                attempt['error']=str(exc);success=False;transport=isinstance(exc,subprocess.TimeoutExpired)
            attempt['transport_failure']=transport
            # Reconcile even if command failed: install may have committed before link loss.
            actual=identity();attempt['installed_sha256']=actual
            if actual==expected:
                report.update(disposition='VERIFIED_PRIVATE_APK_INSTALLED',mode=mode,installed_sha256=actual)
                return report
            if success: raise ValueError('Install reported success but installed APK differs')
            if not transport: raise ValueError('Private installation rejected; no automatic retry')
            if mode=='--no-streaming': raise ValueError('Private installation transport retries exhausted')
            print('Streaming install interrupted; exact APK not installed. Trying bounded non-streaming fallback.',flush=True)
        raise AssertionError('unreachable')
    except Exception as exc:
        report['error']=f'{type(exc).__name__}: {exc}'
        raise

def main():
    p=argparse.ArgumentParser(description=__doc__)
    for name in ('adb','serial','apk','audit','output'): p.add_argument(name)
    a=p.parse_args();report={}
    try:
        install(a.adb,a.serial,a.apk,json.loads(Path(a.audit).read_text(encoding='utf-8-sig')),report)
    finally:
        with open(a.output,'x',encoding='utf-8') as f: json.dump(report,f,indent=2)
        print(a.output,flush=True)
    print(report['disposition'],flush=True)
if __name__=='__main__': main()
