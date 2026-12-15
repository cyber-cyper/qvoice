"""Private actual-app Tamil SpeechModel experiment; no catalogue, download or release activation."""
import argparse, json, math, re, shutil, zipfile
from pathlib import Path
import guarded_app_integration as g
import production_runtime_packaging as p
from stage_android_probe import GRAPHS, sha
from tamil_probe import verify, REVIEWED_MANIFEST
from native_inventory import inventory
import export_android_wavs as wav

HERE=g.HERE
DSP=('FrameAlignment.kt','FlowMath.kt','SpectralReconstruction.kt','TamilTokenFrontend.kt','TamilNumberFrontend.kt','ResearchSynthesis.kt','VerifiedAssetCache.kt')
EXPECTED_WAV={0:('ce42fc58f3deb4914c773ade08901a57370fdadcfb6806a2cab4ae4fd0c8acc7',171024),1:('3629fdd72c8787ce904db8202aa61610f7c6ccec0e0f2cc93c4500ff9c4617a4',180496)}

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve(); snapshot=Path(snapshot).resolve()
    if not root.parent.name.startswith(('source-32B3A4C-','source-32B3A4D-','source-32B3A4E-','source-32B3A4F-','source-32B3A4F1-','source-32B3A4F2-','source-32B3A4G-','source-32B3A4G1-','source-32B3A4H-','source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh private Tamil extraction required')
    verify(snapshot,REVIEWED_MANIFEST)
    for n,h in GRAPHS.items():
        if sha(snapshot/'onnx'/n)!=h:raise ValueError('Tamil graph mismatch: '+n)
    report=g.stage(root,sherpa,ort,bundled)
    app=root/'app'; target=app/'src/debug/java/com/riniso/qvoice'; assets=app/'src/debug/assets'
    assets.mkdir(parents=True,exist_ok=False)
    for n,h in GRAPHS.items():
        shutil.copyfile(snapshot/'onnx'/n,assets/n)
        if sha(assets/n)!=h:raise ValueError('Staged graph mismatch')
    dsp=target/'research/indic';dsp.mkdir(parents=True,exist_ok=False)
    for n in DSP:shutil.copyfile(HERE/'dsp'/n,dsp/n)
    engine=target/'indicprobe';engine.mkdir(parents=True,exist_ok=False)
    shutil.copyfile(HERE/'android-probe/app/src/main/java/com/riniso/qvoice/indicprobe/AndroidTamilEngine.kt',engine/'AndroidTamilEngine.kt')
    for n in ('PrivateTamilModel.kt','TamilAdapterChecks.kt','RuntimeInstrumentation.kt'):
        s=(HERE/'tamil-app'/n).read_text(encoding='utf-8')
        if n=='RuntimeInstrumentation.kt':
            if s.count('IDENTITY_HEX_PLACEHOLDER')!=1:raise ValueError('Identity placeholder missing')
            s=s.replace('IDENTITY_HEX_PLACEHOLDER',g.identity_model().hex())
        (target/'integrationcheck'/n).write_text(s,encoding='utf-8')
    g.replace_exact(app/'build.gradle.kts','versionNameSuffix = "-private32B3A4B1"','versionNameSuffix = "-private32B3A4C"')
    report.update(tamil_graphs=GRAPHS,model_manifest=REVIEWED_MANIFEST,disposition='PRIVATE_TAMIL_DEBUG_BUILD_REQUIRED')
    return report

def check_apk(apk):
    n=inventory(apk); a=p.asset_hashes(apk); z=p.zip_native_alignment(apk,n['libraries']);ref=g.reference()
    ref['asset_hashes'].update({'assets/'+k:v for k,v in GRAPHS.items()})
    g.verify_inventory(n,a,z,ref)
    return {'package_expected':g.PACKAGE,'apk':n,'assets':a,'alignment':z,'bytes':Path(apk).stat().st_size,'disposition':'PRIVATE_TAMIL_DEVICE_TEST_REQUIRED'}

def tamil_rows(r):
    t=r['tamil_adapter']; rows=t['trials']
    if r.get('catalogue_unchanged') is not True or t['rejected_requests']!=4 or any(t[k] is not True for k in ('released_rejected','same_process_repeat','source_ranges_absent')):raise ValueError('Adapter contract failure')
    if [(x['round'],x['sid']) for x in rows]!=[(1,0),(1,1),(2,0),(2,1)]:raise ValueError('Missing Tamil trials')
    for x in rows:
        h,n=EXPECTED_WAV[x['sid']]; name=('fresh-female.wav' if x['sid']==0 else 'fresh-male.wav')
        if x['sha256']!=h or x['samples']!=n or x['bytes']!=44+2*n or x['file']!=name or x['rate']!=24000 or x['callbacks']!=1:raise ValueError('Tamil baseline/contract mismatch')
        if not all(math.isfinite(x[k]) for k in ('peak','rms','elapsed_ms')) or not 0<x['rms']<=x['peak']<=1 or x['elapsed_ms']<=0:raise ValueError('Bad Tamil metrics')
    return rows

def compare(a,b):
    base=g.validate_reports(a,b)
    for r in (a,b):tamil_rows(r)
    base.update(disposition='PRIVATE_TAMIL_ADAPTER_PASSED_NOT_RELEASE_APPROVAL',note='Private debug only. Exact WAV hash gate for the pinned numeric sentence on this device; prior floating-point parity flag remains. No streaming, speed control, service, catalogue, download, rights or release approval.')
    return base

def export(adb,serial,report,output):
    r=g.read_report(report); rows=tamil_rows(r)
    wav.ALLOWED_PACKAGES.add(g.PACKAGE)
    files={x['file']:wav.collect(adb,serial,x['file'],x,package=g.PACKAGE) for x in rows if x['round']==2}
    with zipfile.ZipFile(output,'x',zipfile.ZIP_DEFLATED) as z:
        z.writestr('report.json',json.dumps(r,ensure_ascii=False,indent=2))
        for name,b in files.items():z.writestr(name,b)

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        c=sub.add_parser(cmd)
        for a in args:c.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=check_apk(a.apk)
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
