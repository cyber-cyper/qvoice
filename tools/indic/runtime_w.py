"""Raw-byte W runtime verification; never repairs text."""
import argparse, json, pathlib, re, subprocess, sys, time

def validate(root, path, order):
    sys.path.insert(0, str(pathlib.Path(root)/'tools'/'indic'))
    import pack_pronunciation_integration as r
    raw=pathlib.Path(path).read_bytes()
    if len(raw)>1_000_000: raise ValueError('Oversized report')
    text=raw.decode('utf-16' if raw[:2] in (b'\xff\xfe',b'\xfe\xff') else 'utf-8-sig',errors='strict')
    if '\ufffd' in text: raise ValueError('Unicode replacement character in raw report; no repair attempted')
    if any(x in text for x in ('QVOICE_INTEGRATION_FAILED','INSTRUMENTATION_FAILED','INSTRUMENTATION_ABORTED')): raise ValueError('Failure marker in report')
    report=r.g.read_report(path)
    if report.get('order')!=order or report.get('package')!='com.riniso.qvoice.debug.integration' or report.get('status')!='completed': raise ValueError('Order/package/status mismatch')
    r.validate(report)
    print('RAW_W_REPORT_VALIDATED '+order,flush=True)
    return report

def run(argv,log,err,exitfile,order,timeout=1200,heartbeat=10):
    start=time.monotonic(); code=None; timed_out=False
    with open(log,'xb') as stdout,open(err,'xb') as stderr:
        with subprocess.Popen(argv,stdin=subprocess.DEVNULL,stdout=stdout,stderr=stderr) as p:
            try:
                while True:
                    try: code=p.wait(timeout=min(heartbeat,max(.01,timeout-(time.monotonic()-start))));break
                    except subprocess.TimeoutExpired:
                        elapsed=time.monotonic()-start
                        print(f'{order}: host ADB running; elapsed {elapsed:.0f}s; raw stdout {pathlib.Path(log).stat().st_size} bytes',flush=True)
                        if elapsed>=timeout:
                            timed_out=True;p.kill();code=p.wait();break
            except BaseException:
                if p.poll() is None: p.kill();p.wait()
                raise
    pathlib.Path(exitfile).write_text(json.dumps(dict(order=order,exit_code=code,timed_out=timed_out,elapsed_seconds=time.monotonic()-start),indent=2),encoding='utf-8')
    if timed_out: raise RuntimeError('Host timeout; remote test may remain active; check before rerun')
    if code!=0: raise RuntimeError(f'ADB exit {code}; inspect raw stdout and stderr; no success claimed')

def main():
    p=argparse.ArgumentParser(); s=p.add_subparsers(dest='cmd',required=True)
    x=s.add_parser('run')
    for n in ('root','adb','serial','order','log','err','exitfile'):x.add_argument(n)
    a=p.parse_args()
    if a.order not in ('english-first','java-first') or not re.fullmatch('[A-Za-z0-9._:-]+',a.serial):raise ValueError('Invalid target')
    run([a.adb,'-s',a.serial,'shell','-T','am','instrument','-w','-e','order',a.order,'com.riniso.qvoice.debug.integration/com.riniso.qvoice.integrationcheck.RuntimeInstrumentation'],a.log,a.err,a.exitfile,a.order)
    validate(a.root,a.log,a.order)
if __name__=='__main__':main()
