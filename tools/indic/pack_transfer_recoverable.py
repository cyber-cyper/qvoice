"""L3 host-only serial-pinned, reconciled transfer of the pinned private pack."""
import argparse
import json
import re
import subprocess
import time
import uuid
from pathlib import Path

from adb_reconnect import DeviceReadyRunner
from pack_transfer_verified import PACKAGE, INCOMING, parse_identity, previous
from private_apk_install import TRANSPORT


def transfer(adb, serial, pack, stage_report, report, runner=subprocess.run,
             sleep=time.sleep, clock=time.monotonic, budget=600):
    report.update(disposition='BLOCK_TRANSFER', package=PACKAGE, serial=serial,
                  checks={}, cleanup={}, operations=[])
    remote_dir='/data/local/tmp/qvoice-pack-'+uuid.uuid4().hex
    remote=remote_dir+'/pack.zip'
    private='files/.private-tamil-import-'+remote_dir.rsplit('-',1)[1]+'.part'
    report['temporary_paths']={'device':remote_dir,'app':private}
    remote_owned=private_attempted=False
    primary=None
    try:
        pack=Path(pack).resolve()
        actual=previous.verify_pack(pack)
        stage=json.loads(Path(stage_report).read_text(encoding='utf-8-sig'))
        if stage.get('package')!=PACKAGE or stage.get('private_pack')!=actual:
            raise ValueError('Local archive differs from staging report')
        expected={k:actual[k] for k in ('bytes','sha256')}
        report['expected']=expected
        report['checks']['local']=expected
        ready=DeviceReadyRunner(adb,serial,runner=runner,sleep=sleep,clock=clock,budget=budget)
        def run(args, timeout=30):
            ready.ready()
            return runner(ready.prefix+args,stdin=subprocess.DEVNULL,capture_output=True,
                          check=True,timeout=min(timeout,ready.remaining())).stdout
        def cmd(command,app=False):
            return ['shell','-T',f"run-as {PACKAGE} sh -c '{command}'" if app else command]
        def read(command,app=False):
            # Read-only probes may be repeated; malformed nonempty responses fail closed.
            for i in range(3):
                try:
                    out=run(cmd(command,app))
                    if out.strip():return out
                    raise ValueError('Empty ADB probe response')
                except (OSError,subprocess.SubprocessError,ValueError):
                    if i==2:raise
                    sleep(min(2,ready.remaining()))
        def identity(path,app=False):
            out=read(f'if [ -L {path} ]; then echo UNSAFE; elif [ -f {path} ]; then wc -c < {path} && sha256sum {path}; elif [ -e {path} ]; then echo UNSAFE; else echo ABSENT; fi',app)
            if out.strip()==b'ABSENT':return None
            return parse_identity(out,path)
        def mode(path, directory=False):
            kind='-d' if directory else '-f'
            out=read(f'if [ -L {path} ]; then echo UNSAFE; elif [ {kind} {path} ]; then stat -c %a {path}; elif [ -e {path} ]; then echo UNSAFE; else echo ABSENT; fi').strip()
            if out==b'ABSENT':return None
            if not re.fullmatch(rb'[0-7]{3,4}',out):raise ValueError('Unsafe staging path or malformed mode')
            return out.decode('ascii')
        def action(label,args,post,timeout=180):
            # A failed acknowledgement is not evidence that a mutation did not happen.
            # Only retry an ambiguous transport failure AFTER probing its postcondition.
            for attempt in range(2):
                entry={'step':label,'attempt':attempt+1};report['operations'].append(entry)
                try:
                    run(args,timeout)
                    entry['acknowledged']=True
                except (OSError,subprocess.SubprocessError) as exc:
                    stderr=(getattr(exc,'stderr',None) or b'').decode(errors='replace')[:2000]
                    entry.update(acknowledged=False,error=str(exc),stderr=stderr)
                    ambiguous=isinstance(exc,subprocess.TimeoutExpired) or (isinstance(exc,subprocess.CalledProcessError) and (exc.returncode==255 or bool(TRANSPORT.search(stderr))))
                    if not ambiguous:raise
                entry['postcondition']=bool(post())
                if entry['postcondition']:return
                if entry['acknowledged']:raise ValueError(label+' acknowledged but postcondition failed')
                if attempt==0:
                    print(label+' interrupted; verified postcondition absent. Retrying same bounded operation.',flush=True)
                    sleep(min(2,ready.remaining()))
            raise ValueError(label+' recovery exhausted')
        def exact(path,app=False):return identity(path,app)==expected
        def verify(label,path,app=False):
            report['checks'][label]=identity(path,app)
            if report['checks'][label]!=expected:raise ValueError(label+' differs from verified local archive')
        # Stop only the audited private app. Force-stop is idempotent; if uncertain,
        # stop again only after readiness, before touching any model files.
        action('force_stop',cmd(f'am force-stop {PACKAGE}'),
               lambda: read(f'if pidof {PACKAGE} >/dev/null; then echo RUNNING; else echo STOPPED; fi').strip()==b'STOPPED',30)
        old=identity(INCOMING,True);report['previous_incoming']=old
        if old==expected:
            report['mode']='existing_exact'
            verify('app_private_published',INCOMING,True)
        else:
            report['mode']='reconciled_transfer'
            if mode(remote_dir,True) is not None:raise ValueError('Unexpected staging directory collision')
            remote_owned=True # unique path, checked absent; cleanup even if mkdir ACK is lost
            action('mkdir',cmd(f'umask 077 && mkdir {remote_dir}'),lambda:mode(remote_dir,True)=='700',30)
            action('push',['push',str(pack),remote],lambda:exact(remote))
            action('chmod',cmd(f'chmod 600 {remote}'),lambda:mode(remote)=='600',30)
            verify('device_staging',remote)
            if identity(private,True) is not None:raise ValueError('Unexpected private staging collision')
            private_attempted=True
            action('private_copy',cmd(f"cat {remote} | run-as {PACKAGE} sh -c 'umask 077 && mkdir -p files && cat > {private}'"),lambda:exact(private,True))
            verify('app_private_staging',private,True)
            action('publish',cmd(f'mv -f {private} {INCOMING}',True),lambda:exact(INCOMING,True) and identity(private,True) is None,30)
            verify('app_private_published',INCOMING,True)
    except Exception as exc:
        primary=exc;report['error']=f'{type(exc).__name__}: {exc}'
        if isinstance(exc,subprocess.CalledProcessError):report['adb_stderr']=(exc.stderr or b'').decode(errors='replace')[:2000]
    finally:
        # Cleanup has its own bounded readiness window even if transfer budget expired.
        if remote_owned or private_attempted:
            ready=DeviceReadyRunner(adb,serial,runner=runner,sleep=sleep,clock=clock,budget=120,wait=90)
        for label,attempted,command,app,absence in (
            ('app_private_temp',private_attempted,f'rm -f {private}',True,f'if [ ! -e {private} ] && [ ! -L {private} ]; then echo ABSENT; else echo PRESENT; fi'),
            ('device_temp',remote_owned,f'if [ -d {remote_dir} ] && [ ! -L {remote_dir} ]; then rm -f {remote} && rmdir {remote_dir}; fi',False,f'if [ ! -e {remote_dir} ] && [ ! -L {remote_dir} ]; then echo ABSENT; else echo PRESENT; fi')):
            report['cleanup'][label]='not_created' if not attempted else False
            if not attempted:continue
            try:
                action('cleanup_'+label,cmd(command,app),lambda:read(absence,app).strip()==b'ABSENT',30)
                report['cleanup'][label]=True
            except Exception as exc:
                report.setdefault('cleanup_errors',{})[label]=str(exc)
                if primary is None:primary=exc;report['error']=str(exc)
        if primary is not None:raise primary
    report['disposition']='VERIFIED_PRIVATE_PACK_TRANSFER'
    return report


def main():
    p=argparse.ArgumentParser(description=__doc__)
    for name in ('adb','serial','pack','stage_report','output'):p.add_argument(name)
    a=p.parse_args();report={}
    with open(a.output,'x',encoding='utf-8') as out:
        try:transfer(a.adb,a.serial,a.pack,a.stage_report,report)
        finally:
            json.dump(report,out,indent=2,allow_nan=False);out.write('\n')
            print(report.get('disposition','BLOCK_TRANSFER'),flush=True);print(a.output,flush=True)

if __name__=='__main__':main()
