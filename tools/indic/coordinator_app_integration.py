"""Private coordinator test; all public routes remain unchanged."""
import argparse, json
from pathlib import Path
import tamil_app_integration as t
import guarded_app_integration as g

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4D-','source-32B3A4E-','source-32B3A4F-','source-32B3A4F1-','source-32B3A4F2-','source-32B3A4G-','source-32B3A4G1-','source-32B3A4H-','source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh coordinator extraction required')
    report=t.stage(root,sherpa,ort,bundled,snapshot)
    target=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('PrivateInferenceCoordinator.kt','TamilAdapterChecks.kt','RuntimeInstrumentation.kt'):
        s=(g.HERE/'coordinator-app'/name).read_text(encoding='utf-8')
        if name=='RuntimeInstrumentation.kt':
            if s.count('IDENTITY_HEX_PLACEHOLDER')!=1:raise ValueError('Identity placeholder missing')
            s=s.replace('IDENTITY_HEX_PLACEHOLDER',g.identity_model().hex())
        (target/name).write_text(s,encoding='utf-8')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4C"','versionNameSuffix = "-private32B3A4D"')
    report['disposition']='PRIVATE_COORDINATOR_DEBUG_BUILD_REQUIRED'
    return report

def compare(a,b):
    report=t.compare(a,b)
    for r in (a,b):
        if r.get('coordinator')!={'english':10,'tamil':4,'failures':0,'english_releases_before_tamil':4,'closed':True} or r.get('coordinator_closed_rejected') is not True:
            raise ValueError('Coordinator routing/lifecycle mismatch')
    report.update(disposition='PRIVATE_COORDINATOR_PASSED_NOT_RELEASE_APPROVAL',note='Private routes only. No global service routing, public Tamil catalogue, streaming, rights or release approval. Prior numerical review remains open.')
    return report

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        c=sub.add_parser(cmd)
        for a in args:c.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':t.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=t.check_apk(a.apk)
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
