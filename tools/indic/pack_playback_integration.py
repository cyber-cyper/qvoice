"""N1: private AudioTrack playback and drain; all N gates retained."""
import argparse,json
from pathlib import Path
import pack_stream_integration as prior
import pack_wav_export as wav
from adb_reconnect import DeviceReadyRunner
g=prior.g

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh N1 extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('PlaybackDrain.kt','AndroidDocumentPlayback.kt'):
        (checks/name).write_bytes((g.HERE/'pack-lifecycle-app'/name).read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-playback")\n            report.put("playback",PlaybackChecks.run(access))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4N"','versionNameSuffix = "-private32B3A4N1"')
    report['private_playback']=dict(rate=24000,encoding='PCM16',max_write_samples=2048,track_gain=0.2,public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    p=r.get('playback',{});s=r['stream']
    for k,v in [('rate',24000),('written',s['samples']),('played',s['samples'])]:
        if type(p.get(k)) is not int or p[k]!=v:raise ValueError('Playback gate: '+k)
    if type(p.get('underruns')) is not int or p['underruns']<0:raise ValueError('Playback underruns')
    for k in ('drained','closed','released_after_stop'):
        if p.get(k) is not True:raise ValueError('Playback gate: '+k)
    if p.get('segments')!=s['segments']:raise ValueError('Playback PCM input parity')
    stop=p.get('stop',{})
    if type(stop.get('written')) is not int or stop['written']!=2400 or type(stop.get('frames')) is not int or stop['frames']!=1 or type(stop.get('played')) is not int or not 0<=stop['played']<=2400 or stop.get('cancelled') is not True:raise ValueError('Playback cancellation gate')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    result.update(disposition='PRIVATE_TAMIL_PLAYBACK_PASSED_NOT_RELEASE_APPROVAL',note='N gates retained; AudioTrack writes and playback-head drain verified. Underruns and early-stop head diagnostic; no acoustic or listening approval.')
    return result

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate(g.read_report(a.report));wav.export(a.adb,a.serial,a.report,a.output,runner=DeviceReadyRunner(a.adb,a.serial));return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
