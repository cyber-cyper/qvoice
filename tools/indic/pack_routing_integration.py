"""I: private Tamil selection by stable identity, with prior catalogue/lifecycle gates."""
import argparse,json
from pathlib import Path
import pack_catalogue_integration as prior

g=prior.g
IDS=('ta-in-research-female','ta-in-research-male')
REJECTIONS=('pack','older_revision','newer_revision','locale','voice','speed')

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh I extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    (checks/'PrivateVoiceRouter.kt').write_bytes((g.HERE/'pack-lifecycle-app/PrivateVoiceRouter.kt').read_bytes())
    (checks/'TamilAdapterChecks.kt').write_bytes((g.HERE/'pack-lifecycle-app/RoutedTamilAdapterChecks.kt').read_bytes())
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4H"','versionNameSuffix = "-private32B3A4I"')
    report['private_routing']=dict(voice_ids=list(IDS),rejections=list(REJECTIONS),public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    adapter=r['tamil_adapter']
    if adapter.get('routing_rejections')!=list(REJECTIONS):raise ValueError('Private routing rejection gate')
    for row in prior.prior.p.t.tamil_rows(r):
        if row.get('voice_id')!=IDS[row['sid']]:raise ValueError('Stable voice routing mismatch')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    result.update(disposition='PRIVATE_VOICE_ROUTING_PASSED_NOT_RELEASE_APPROVAL',note='Both private stable Tamil voice IDs synthesized using the coordinator; invalid identities and speed rejected; prior catalogue, pack and synthesis gates retained. No public routes, streaming, download or release approval.')
    return result

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate(g.read_report(a.report));prior.prior.w.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
