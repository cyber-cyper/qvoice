"""J: private Tamil neural duration control; all I baseline gates retained."""
import argparse,json,math,re
from pathlib import Path
import pack_routing_integration as prior

g=prior.g
REJECTIONS=['zero','below','above','nan','infinity']
SPEEDS=(.75,1.5)

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh J extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    g.replace_exact(checks/'PrivateVoiceRouter.kt','require(speed == 1f) { "Unsupported private speed" }','com.riniso.qvoice.research.indic.ResearchSynthesis.requireSpeed(speed)')
    g.replace_exact(checks/'PrivateTamilModel.kt','require(sid in 0..1 && speed == 1f && language == "ta") { "Private Tamil adapter: Tamil, speed 1 only, speaker 0 or 1" }','require(sid in 0..1 && language == "ta") { "Private Tamil adapter: Tamil, speaker 0 or 1" }\n        ResearchSynthesis.requireSpeed(speed)')
    g.replace_exact(checks/'PrivateTamilModel.kt','ResearchSynthesis.synthesize(normalized, if (sid == 0) "female" else "male", observed, 2026L, checkpoint)','ResearchSynthesis.synthesizeAtSpeed(normalized, if (sid == 0) "female" else "male", observed, 2026L, speed, checkpoint)')
    g.replace_exact(checks/'TamilAdapterChecks.kt','rejectRoute("speed", selection, 1.2f)','rejectRoute("speed", selection, 2f)')
    g.replace_exact(checks/'TamilAdapterChecks.kt','model.generate(TEXT, 0, 1.2f, "ta")','model.generate(TEXT, 0, 2f, "ta")')
    (checks/'SpeedChecks.kt').write_bytes((g.HERE/'pack-lifecycle-app/SpeedChecks.kt').read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-speed")\n            report.put("speed_control",SpeedChecks.run(access, report.getJSONObject("tamil_adapter")))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4I"','versionNameSuffix = "-private32B3A4J"')
    report['private_speed']=dict(min=.75,max=1.5,default=1.0,method='neural_duration',fixed_pause=True)
    return report

def positive(x):return type(x) in (int,float) and math.isfinite(x) and x>0

def validate(r):
    prior.validate(r)
    x=r.get('speed_control',{})
    if x.get('rejections')!=REJECTIONS or x.get('closed') is not True or x.get('tamil_requests')!=4:raise ValueError('Speed lifecycle gate')
    rows=x.get('trials',[])
    if len(rows)!=4:raise ValueError('Speed trial count')
    baseline={v['sid']:v for v in r['tamil_adapter']['trials'] if v['round']==2}
    for row,(sid,speed) in zip(rows,((sid,speed) for sid in range(2) for speed in SPEEDS)):
        base=baseline[sid]
        if row.get('sid')!=sid or row.get('voice_id')!=prior.IDS[sid] or row.get('speed')!=speed or row.get('baseline_samples')!=base['samples'] or row.get('rate')!=24000 or row.get('callbacks')!=1:raise ValueError('Speed identity gate')
        n=row.get('samples'); h=row.get('sha256','')
        if type(n) is not int or not 2400<=n<=720000 or not re.fullmatch('[0-9a-f]{64}',h) or h==base['sha256']:raise ValueError('Speed audio gate')
        lo,hi=(1.20,1.40) if speed<1 else (.60,.80)
        if not lo<=n/base['samples']<=hi:raise ValueError('Speed duration gate')
        if not all(positive(row.get(k)) for k in ('peak','rms','elapsed_ms')) or not .00001<row['rms']<=row['peak']<=1:raise ValueError('Speed signal gate')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    for x,y in zip(a['speed_control']['trials'],b['speed_control']['trials']):
        if (x['samples'],x['sha256'])!=(y['samples'],y['sha256']):raise ValueError('Speed repeatability gate')
    result.update(disposition='PRIVATE_TAMIL_SPEED_PASSED_NOT_RELEASE_APPROVAL',note='Both I routing and J neural duration gates; baseline WAV export only. No public activation or perceptual quality approval.')
    return result

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate(g.read_report(a.report));prior.prior.prior.w.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
