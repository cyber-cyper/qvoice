"""M: private document boundary pauses; all L device gates retained."""
import argparse,json,re
from pathlib import Path
import pack_session_integration as prior
import pack_wav_export as wav
from adb_reconnect import DeviceReadyRunner
g=prior.g

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh M extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('DocumentTransitions.kt','TransitionChecks.kt'):
        (checks/name).write_bytes((g.HERE/'pack-lifecycle-app'/name).read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-transitions")\n            report.put("transitions",TransitionChecks.run(access))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4L"','versionNameSuffix = "-private32B3A4M"')
    report['private_transitions']=dict(rate=24000,sentence_pause_samples=3600,continuation_pause_samples=1440,leading_or_trailing_pause=False,public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    d=r.get('transitions',{})
    for k,v in [('rate',24000),('session_opens',1),('stop_delivered',1),('stop_pause_samples',0),('pause_samples',5040)]:
        if type(d.get(k)) is not int or d[k]!=v:raise ValueError('Transition gate: '+k)
    if d.get('closed') is not True:raise ValueError('Transition coordinator not closed')
    rows=d.get('segments',[])
    if not isinstance(rows,list) or len(rows)!=3:raise ValueError('Transition fixture count')
    for i,(row,pause) in enumerate(zip(rows,(0,1440,3600))):
        n=row.get('speech_samples')
        if type(n) is not int or not 1<=n<=720000 or type(row.get('index')) is not int or row['index']!=i or type(row.get('pause_samples')) is not int or row['pause_samples']!=pause or type(row.get('rendered_samples')) is not int or row['rendered_samples']!=n+pause:raise ValueError('Transition sample gate')
        for k in ('speech_sha256','rendered_sha256'):
            if not isinstance(row.get(k),str) or not re.fullmatch('[0-9a-f]{64}',row[k]):raise ValueError('Transition digest gate')
        if (row['speech_sha256']==row['rendered_sha256'])!=(pause==0):raise ValueError('Transition digest relation')
    if type(d.get('speech_samples')) is not int or d['speech_samples']!=sum(x['speech_samples'] for x in rows) or type(d.get('rendered_samples')) is not int or d['rendered_samples']!=d['speech_samples']+5040:raise ValueError('Transition total gate')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    if a['transitions']!=b['transitions']:raise ValueError('Transition cross-process parity')
    result.update(disposition='PRIVATE_TAMIL_TRANSITIONS_PASSED_NOT_RELEASE_APPROVAL',note='L gates retained; private 60/150ms boundary silence with one session; no playback or perceptual approval.')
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
