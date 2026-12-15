"""P: focus-gated private playback, all O export and N1 gates retained."""
import argparse,json
from pathlib import Path
import pack_review_integration as prior
g=prior.g
FOCUS=dict(granted=2,abandoned=2,stop_reason='USER',policy='stop_on_loss_no_resume')

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh P extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('PlaybackFocus.kt','AndroidSpeechFocus.kt','FocusPlaybackChecks.kt'):
        (checks/name).write_bytes((g.HERE/'pack-lifecycle-app'/name).read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','PlaybackChecks.run(access)','FocusPlaybackChecks.run(access,targetContext)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4O"','versionNameSuffix = "-private32B3A4P"')
    report['private_focus']=dict(policy='stop_on_loss_no_resume',delayed_focus=False,public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    f=r['playback'].get('focus',{})
    if not isinstance(f,dict) or set(f)!=set(FOCUS) or any(type(f[k]) is not type(v) or f[k]!=v for k,v in FOCUS.items()):raise ValueError('Audio focus lifecycle gate')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    result.update(disposition='PRIVATE_TAMIL_FOCUS_PASSED_NOT_RELEASE_APPROVAL',note='O/N1 gates retained; actual focus requests/abandonment and explicit stop verified. OS-driven focus loss not induced; no listening or release approval.')
    return result

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate(g.read_report(a.report));prior.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
