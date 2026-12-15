"""N: private bounded producer/consumer stream, no audio hardware playback."""
import argparse,json
from pathlib import Path
import pack_transition_integration as prior
import pack_wav_export as wav
from adb_reconnect import DeviceReadyRunner
g=prior.g

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh N extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('BoundedDocumentStream.kt','StreamChecks.kt'):
        (checks/name).write_bytes((g.HERE/'pack-lifecycle-app'/name).read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-stream")\n            report.put("stream",StreamChecks.run(access))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4M"','versionNameSuffix = "-private32B3A4N"')
    report['private_stream']=dict(max_queued_frames=1,max_frame_samples=723600,caller_thread_sink=True,public_enabled=False,audible_playback=False)
    return report

def validate(r):
    prior.validate(r)
    d=r.get('stream',{});t=r['transitions']
    for k,v in [('rate',24000),('frames',3),('peak_queued',1),('session_opens',1),('samples',t['rendered_samples']),('stop_frames',1),('stop_samples',t['segments'][0]['rendered_samples'])]:
        if type(d.get(k)) is not int or d[k]!=v:raise ValueError('Stream gate: '+k)
    for k in ('stop_cancelled','released_after_stop','caller_thread_sink','closed'):
        if d.get(k) is not True:raise ValueError('Stream gate: '+k)
    expected=[dict(index=x['index'],samples=x['rendered_samples'],sha256=x['rendered_sha256']) for x in t['segments']]
    if d.get('segments')!=expected:raise ValueError('Stream PCM parity gate')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    if a['stream']!=b['stream']:raise ValueError('Stream cross-process parity')
    result.update(disposition='PRIVATE_TAMIL_READAHEAD_PASSED_NOT_RELEASE_APPROVAL',note='M gates retained; one queued frame, caller-thread test sink, joined producer and PCM parity. No audible playback.')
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
