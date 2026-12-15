"""Private real-model cancellation test. Never enables public Tamil."""
import argparse,json,math
from pathlib import Path
import coordinator_app_integration as c
import guarded_app_integration as g
import tamil_app_integration as t


def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4E-','source-32B3A4F-','source-32B3A4F1-','source-32B3A4F2-','source-32B3A4G-','source-32B3A4G1-','source-32B3A4H-','source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh lifecycle extraction required')
    report=c.stage(root,sherpa,ort,bundled,snapshot)
    target=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('PrivateTamilModel.kt','LifecycleStressChecks.kt','RuntimeInstrumentation.kt'):
        s=(g.HERE/'stress-app'/name).read_text(encoding='utf-8')
        if name=='RuntimeInstrumentation.kt':
            if s.count('IDENTITY_HEX_PLACEHOLDER')!=1:raise ValueError('Identity placeholder missing')
            s=s.replace('IDENTITY_HEX_PLACEHOLDER',g.identity_model().hex())
        (target/name).write_text(s,encoding='utf-8')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4D"','versionNameSuffix = "-private32B3A4E"')
    report['disposition']='PRIVATE_LIFECYCLE_DEBUG_BUILD_REQUIRED'
    return report


def positive(x):return type(x) in (int,float) and math.isfinite(x) and x>0

def validate_stress(r):
    s=r['lifecycle_stress']
    for key in ('encoder_completed','busy_release_rejected','queued_cancelled','active_cancelled','survivor_queued','closed'):
        if s.get(key) is not True:raise ValueError('Lifecycle gate: '+key)
    if s.get('queued_entered') is not False or s.get('cancelled_audio_callbacks')!=0:raise ValueError('Cancelled request emitted audio or entered model')
    if tuple(s.get(k) for k in ('english','tamil','failures','releases'))!=(2,2,1,2):raise ValueError('Stress coordinator counts')
    a=s['tamil_recovery']; h,n=t.EXPECTED_WAV[0]
    if a.get('sha256')!=h or a.get('samples')!=n or a.get('callbacks')!=1 or not positive(a.get('elapsed_ms')) or not positive(a.get('cancel_join_ms')):raise ValueError('Tamil recovery failed')
    for key,phase in [('survivor_english','stress-queued-english'),('final_english','stress-final-english')]:
        x=s[key]
        if x['phase']!=phase or x['sid']!=0 or x['rate']!=24000 or x['speakers']!=8 or not 2400<=x['samples']<=720000 or x['chunks']<1 or not positive(x['elapsed_ms']) or not 0<x['rms']<=x['peak']<=1 or not all(math.isfinite(x[k]) for k in ('peak','rms')):raise ValueError('English recovery failed')
        if len(x['sha256'])!=64 or any(v not in '0123456789abcdef' for v in x['sha256']):raise ValueError('English recovery checksum')
    return s

def compare(a,b):
    r=c.compare(a,b)
    for x in (a,b):validate_stress(x)
    r.update(disposition='PRIVATE_LIFECYCLE_PASSED_NOT_RELEASE_APPROVAL',note='Private real encoder-boundary cancellation, queued interruption, surviving English and exact Tamil recovery. One intentional failure per process. No native in-flight interruption, public routing, streaming, release or rights approval.')
    return r

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        p=sub.add_parser(cmd)
        for a in args:p.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate_stress(g.read_report(a.report));t.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=t.check_apk(a.apk)
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
