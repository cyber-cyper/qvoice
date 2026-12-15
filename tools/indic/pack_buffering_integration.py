"""T: private playback prefill and phase telemetry; all S gates retained."""
import argparse,json
from pathlib import Path
import pack_finance_integration as prior
g=prior.g
PREFILL=12000
PHASES=('initial','before-0','after-0','before-1','after-1','before-2','after-2','before-drain','after-drain')

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh T extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('PlaybackDrain.kt','AndroidDocumentPlayback.kt','FocusPlaybackChecks.kt'):
        (checks/name).write_bytes((g.HERE/'pack-lifecycle-app'/('Buffered'+name)).read_bytes())
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4S"','versionNameSuffix = "-private32B3A4T"')
    report['private_buffering']=dict(prefill_samples=PREFILL,requested_min_buffer_bytes=48000,phases=list(PHASES),zero_underruns_required=False,public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    p=r['playback'];b=p.get('buffering',{})
    if not isinstance(b,dict) or type(b.get('requested_prefill')) is not int or b['requested_prefill']!=PREFILL or type(b.get('start_written')) is not int or b['start_written']!=PREFILL:raise ValueError('Playback prefill gate')
    cap=b.get('capacity_frames')
    if type(cap) is not int or not PREFILL<=cap<=192000:raise ValueError('Playback capacity gate')
    rows=b.get('timeline')
    if not isinstance(rows,list) or len(rows)!=len(PHASES):raise ValueError('Playback timeline count')
    counts=[0]
    for row in p['segments']:counts.append(counts[-1]+row['samples'])
    expected=(0,0,counts[1],counts[1],counts[2],counts[2],counts[3],counts[3],counts[3])
    last_ms=last_head=last_underruns=0
    for row,phase,written in zip(rows,PHASES,expected):
        if not isinstance(row,dict) or row.get('phase')!=phase or any(type(row.get(k)) is not int for k in ('ms','played','written','underruns')):raise ValueError('Playback timeline structure')
        if row['written']!=written or not last_head<=row['played']<=written or not last_ms<=row['ms']<=1200000 or not last_underruns<=row['underruns']:raise ValueError('Playback timeline accounting')
        last_ms,last_head,last_underruns=row['ms'],row['played'],row['underruns']
    if counts[1]<PREFILL or last_head!=p['played'] or last_underruns!=p['underruns']:raise ValueError('Playback final timeline parity')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    result.update(disposition='PRIVATE_TAMIL_BUFFERING_PASSED_NOT_RELEASE_APPROVAL',note='S gates retained; prefill and phase-level AudioTrack counters verified. Underruns diagnostic, not zero-required; no acoustic, gapless or release approval.')
    return result

def export(adb,serial,report,output):
    validate(g.read_report(report));prior.export(adb,serial,report,output)

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
