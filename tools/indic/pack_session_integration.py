"""L: document-scoped native session reuse; retains all K and J device gates."""
import argparse,json,re
from pathlib import Path
import pack_document_integration as prior

g=prior.g

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh L extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for src,dest in [('DocumentSessionModel.kt','DocumentSessionModel.kt'),('SessionTamilModel.kt','PrivateTamilModel.kt'),('SessionVoiceRouter.kt','PrivateVoiceRouter.kt'),('SessionDocumentReader.kt','PrivateDocumentReader.kt'),('SessionDocumentChecks.kt','DocumentChecks.kt')]:
        (checks/dest).write_bytes((g.HERE/'pack-lifecycle-app'/src).read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','DocumentChecks.run(access)','DocumentChecks.run(access, targetContext)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4K"','versionNameSuffix = "-private32B3A4L"')
    report['private_document_session']=dict(scope='document',max_native_session_opens=1,pack_lease=True,public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    d=r['document']
    for k,v in [('session_opens',1),('stop_session_opens',1),('coordinator_tamil_requests',2)]:
        if type(d.get(k)) is not int or d[k]!=v:raise ValueError('Session count gate: '+k)
    for k in ('pack_busy_between_segments','pack_unlocked_after'):
        if d.get(k) is not True:raise ValueError('Pack lease gate: '+k)

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    result.update(disposition='PRIVATE_TAMIL_SESSION_REUSE_PASSED_NOT_RELEASE_APPROVAL',note='K document and J baseline gates retained. One verified native session per document including early stop; scoped pack mutation exclusion. No continuous playback or public activation.')
    return result

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate(g.read_report(a.report));prior.prior.prior.prior.prior.w.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
