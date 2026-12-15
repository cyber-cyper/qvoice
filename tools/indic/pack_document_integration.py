"""K: bounded private document orchestration; retains all J device gates."""
import argparse,json,re
from pathlib import Path
import pack_speed_integration as prior

g=prior.g

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh K extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    target=root/'app/src/debug/java/com/riniso/qvoice'
    (target/'research/indic/TamilDocumentPlan.kt').write_bytes((g.HERE/'dsp/TamilDocumentPlan.kt').read_bytes())
    checks=target/'integrationcheck'
    for n in ('PrivateDocumentReader.kt','DocumentChecks.kt'):
        (checks/n).write_bytes((g.HERE/'pack-lifecycle-app'/n).read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-document")\n            report.put("document",DocumentChecks.run(access))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4J"','versionNameSuffix = "-private32B3A4K"')
    report['private_document']=dict(raw_limit=4000,expanded_limit=8000,segment_limit=80,max_segments=120,public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    d=r.get('document',{})
    if any(d.get(k) is not True for k in ('completed','invalid_rejected','closed')) or d.get('stop_completed') is not False or d.get('stop_delivered')!=1:raise ValueError('Document lifecycle gate')
    if d.get('input_chars')!=467 or d.get('planned')!=6 or d.get('delivered')!=6 or d.get('rate')!=24000:raise ValueError('Document fixture gate')
    rows=d.get('segments',[])
    if len(rows)!=6:raise ValueError('Document segment count')
    for i,row in enumerate(rows):
        n=row.get('samples');h=row.get('sha256','')
        if row.get('index')!=i or row.get('chars')!=77 or type(n) is not int or not 2400<=n<=720000 or not re.fullmatch('[0-9a-f]{64}',h):raise ValueError('Document segment gate')
        if not all(prior.positive(row.get(k)) for k in ('peak','rms')) or not .00001<row['rms']<=row['peak']<=1:raise ValueError('Document signal gate')
    if d.get('samples')!=sum(x['samples'] for x in rows) or d['samples']<=720000:raise ValueError('Document total gate')
    if not all(prior.positive(d.get(k)) for k in ('first_ms','elapsed_ms')) or d['first_ms']>d['elapsed_ms']:raise ValueError('Document timing gate')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    for x,y in zip(a['document']['segments'],b['document']['segments']):
        if (x['samples'],x['sha256'])!=(y['samples'],y['sha256']):raise ValueError('Document repeatability gate')
    result.update(disposition='PRIVATE_TAMIL_DOCUMENT_PASSED_NOT_RELEASE_APPROVAL',note='J gates retained; bounded segmented private document synthesis with early stop and full input preflight. Segment hashes reported; baseline WAVs exported only. No public TTS or perceptual approval.')
    return result

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate(g.read_report(a.report));prior.prior.prior.prior.w.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
