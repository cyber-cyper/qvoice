"""Private offline pinned pack, staged from the reviewed local snapshot; no distribution."""
import argparse,hashlib,json,math,subprocess,zipfile
from pathlib import Path
import lifecycle_app_integration as l
import guarded_app_integration as g
import tamil_app_integration as t

SIZES={'text_encoder.onnx':17687134,'flow_decoder.onnx':19169253,'vocoder.onnx':54150036}
TOTAL=sum(SIZES.values())

def verify_pack(path):
    path=Path(path)
    if not 0<path.stat().st_size<=100_000_000:raise ValueError('Pack size')
    with zipfile.ZipFile(path) as z:
        entries=z.infolist()
        if len(entries)!=len(SIZES) or {i.filename for i in entries}!=set(SIZES):raise ValueError('Unexpected pack inventory')
        for i in entries:
            if i.is_dir() or i.file_size!=SIZES[i.filename]:raise ValueError('Pack member size')
            h=hashlib.sha256();n=0
            with z.open(i) as f:
                while b:=f.read(65536):
                    n+=len(b)
                    if n>i.file_size:raise ValueError('Pack size overflow')
                    h.update(b)
            if n!=i.file_size or h.hexdigest()!=t.GRAPHS[i.filename]:raise ValueError('Pack hash mismatch')
    return {'sha256':t.sha(path),'bytes':path.stat().st_size,'graph_bytes':TOTAL,'graphs':t.GRAPHS}

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4F-','source-32B3A4F1-','source-32B3A4F2-','source-32B3A4G-','source-32B3A4G1-','source-32B3A4H-','source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh pack extraction required')
    report=l.stage(root,sherpa,ort,bundled,snapshot)
    app=root/'app'; assets=app/'src/debug/assets'; pack=root/'private-tamil-import.zip'
    with zipfile.ZipFile(pack,'x',zipfile.ZIP_STORED) as z:
        for n in SIZES:z.write(assets/n,n)
    report['private_pack']=verify_pack(pack)
    for n in SIZES:(assets/n).unlink()
    assets.rmdir()
    target=app/'src/debug/java/com/riniso/qvoice'
    for n in ('PrivateTamilPack.kt','PackChecks.kt'):
        (target/'integrationcheck'/n).write_bytes((g.HERE/'pack-app'/n).read_bytes())
    engine=target/'indicprobe/AndroidTamilEngine.kt'
    # Use only the verified installed pack. No bundled weights or old cache fallback.
    g.replace_exact(engine,'''val root=File(ctx.cacheDir,"pinned-research")
                for ((name,hash) in pinned) {
                    VerifiedAssetCache.ensure(root,name,hash,checkpoint) { ctx.assets.open(name) }
                }''','''val root=com.riniso.qvoice.integrationcheck.PrivateTamilPack.store(File(ctx.filesDir,"private-packs")).installed(checkpoint)''')
    instr=target/'integrationcheck/RuntimeInstrumentation.kt'
    g.replace_exact(instr,'report.put("phase","voice-preparation")','''report.put("phase","private-pack-installation")
            report.put("pack",PackChecks.run(targetContext,order))
            report.put("phase","voice-preparation")''')
    g.replace_exact(app/'build.gradle.kts','versionNameSuffix = "-private32B3A4E"','versionNameSuffix = "-private32B3A4F"')
    if root.parent.name.startswith('source-32B3A4F1-'):
        g.replace_exact(app/'build.gradle.kts','versionNameSuffix = "-private32B3A4F"','versionNameSuffix = "-private32B3A4F1"')
    if root.parent.name.startswith('source-32B3A4F2-'):
        g.replace_exact(app/'build.gradle.kts','versionNameSuffix = "-private32B3A4F"','versionNameSuffix = "-private32B3A4F2"')
    report['disposition']='PRIVATE_OFFLINE_PACK_BUILD_REQUIRED'
    return report

def transfer(adb,serial,pack):
    raise ValueError('Legacy unverified transfer disabled; use Run-Tamil-32B3A4F1.ps1')

def validate_pack(r):
    p=r['pack']; before=p['installed_before']; now=p['installed_now']
    if type(before) is not bool or type(now) is not bool or now==before:raise ValueError('Install state mismatch')
    if r['order']=='java-first' and not before:raise ValueError('Pack not persisted across process')
    if any(p.get(k) is not True for k in ('missing_rejected','invalid_rejected','installed_preserved')) or p['verified_graphs']!=3 or p['installed_bytes']!=TOTAL or not l.positive(p['elapsed_ms']):raise ValueError('Pack gate failed')

def compare(a,b):
    r=l.compare(a,b)
    for x in (a,b):validate_pack(x)
    r.update(disposition='PRIVATE_OFFLINE_PACK_PASSED_NOT_RELEASE_APPROVAL',note='Pinned local three-graph install; exact checksums, persistence and prior lifecycle gates. No public import, download, signatures, removal, rights or release approval.')
    return r

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output')),('transfer',('adb','serial','pack'))]:
        p=sub.add_parser(cmd)
        for a in args:p.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='transfer':transfer(a.adb,a.serial,a.pack);return
    if a.cmd=='export':
        from pack_wav_export import export
        export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
