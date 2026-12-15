"""U: private long-playback stress; T and all prior gates retained."""
import argparse,json,re
from pathlib import Path
import pack_buffering_integration as prior
g=prior.g
PHASES=('initial',)+tuple(x for i in range(6) for x in (f'before-{i}',f'after-{i}'))+('before-drain','after-drain')
def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh U extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for source,target in [('StressPlaybackDrain.kt','PlaybackDrain.kt'),('LongPlaybackChecks.kt','LongPlaybackChecks.kt')]:
        (checks/target).write_bytes((g.HERE/'pack-lifecycle-app'/source).read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-long-playback")\n            report.put("long_playback",LongPlaybackChecks.run(access,targetContext))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4T"','versionNameSuffix = "-private32B3A4U"')
    report['private_long_playback']=dict(segments=6,prefill=12000,phases=list(PHASES),stop_after_second_prefix=6000,public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    p=r.get('long_playback',{});d=r['document'];rows=p.get('segments')
    for k,v in dict(rate=24000,frames=6,peak_queued=1,session_opens=1,start_written=12000,focus_grants=2,focus_releases=2).items():
        if type(p.get(k)) is not int or p[k]!=v:raise ValueError('Long playback '+k)
    if type(p.get('cancel_inference_failures')) is not int or p['cancel_inference_failures'] not in (0,1):raise ValueError('Cancellation accounting')
    if p.get('closed') is not True or not isinstance(rows,list) or len(rows)!=6:raise ValueError('Long playback structure')
    counts=[0]
    for i,(row,original) in enumerate(zip(rows,d['segments'])):
        pause=0 if i==0 else 3600
        if row.get('index')!=i or row.get('speech_samples')!=original['samples'] or row.get('speech_sha256')!=original['sha256'] or row.get('pause_samples')!=pause or row.get('samples')!=original['samples']+pause or not re.fullmatch('[a-f0-9]{64}',row.get('rendered_sha256','')):raise ValueError('Long playback waveform accounting')
        if i==0 and row['rendered_sha256']!=row['speech_sha256']:raise ValueError('First frame parity')
        counts.append(counts[-1]+row['samples'])
    if not 720000<=counts[-1]<=3000000 or p.get('written')!=counts[-1] or p.get('played')!=counts[-1]:raise ValueError('Long playback duration/completion')
    if type(p.get('capacity_frames')) is not int or not 12000<=p['capacity_frames']<=192000:raise ValueError('Long playback capacity')
    tl=p.get('timeline');expected=[0]+[x for i in range(6) for x in (counts[i],counts[i+1])]+[counts[-1]]*2
    if not isinstance(tl,list) or len(tl)!=len(PHASES):raise ValueError('Long timeline count')
    prev_ms=prev_head=prev_u=0
    for row,phase,w in zip(tl,PHASES,expected):
        if row.get('phase')!=phase or any(type(row.get(k)) is not int for k in ('ms','written','played','pending','underruns')):raise ValueError('Long timeline structure')
        if row['written']!=w or not prev_head<=row['played']<=w or row['pending']!=w-row['played'] or not prev_ms<=row['ms']<=1200000 or not prev_u<=row['underruns']:raise ValueError('Long timeline accounting')
        prev_ms,prev_head,prev_u=row['ms'],row['played'],row['underruns']
    if prev_head!=counts[-1] or p.get('underruns')!=prev_u or type(p.get('start_ms')) is not int or not tl[1]['ms']<=p['start_ms']<=tl[2]['ms']:raise ValueError('Long playback startup/final parity')
    stop=p.get('stop',{})
    if stop.get('cancelled') is not True or stop.get('frames')!=2 or stop.get('first_samples')!=counts[1] or stop.get('written')!=counts[1]+6000 or any(type(stop.get(k)) is not int for k in ('played','close_ms','cleanup_ms')) or not 0<stop['played']<=stop['written'] or not 0<=stop['close_ms']<=stop['cleanup_ms']<=1200000:raise ValueError('Long playback stop gate')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    if a['long_playback']['segments']!=b['long_playback']['segments']:raise ValueError('Long playback cross-process PCM parity')
    result.update(disposition='PRIVATE_TAMIL_LONG_PLAYBACK_PASSED_NOT_RELEASE_APPROVAL',note='All T gates retained; long playback completion, PCM parity and mid-document cancellation. Timing and underruns diagnostic only.')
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
