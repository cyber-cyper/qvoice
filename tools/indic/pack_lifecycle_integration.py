"""Private pack lifecycle stage, validation and export; no public activation."""
import argparse,json
from pathlib import Path
import pack_app_integration as p
import pack_wav_export as w

g=p.g
KEYS=('valid_repair_reused','removed','absent_rejected','reinstalled','corruption_rejected','bad_repair_preserved','repaired')

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4G-','source-32B3A4G1-','source-32B3A4H-','source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh G extraction required')
    report=p.stage(root,sherpa,ort,bundled,snapshot)
    target=root/'app/src/debug/java/com/riniso/qvoice'; checks=target/'integrationcheck'
    for n in ('PrivateTamilPack.kt','PackChecks.kt','PackLifecycleChecks.kt'):
        (checks/n).write_bytes((g.HERE/'pack-lifecycle-app'/n).read_bytes())
    engine=target/'indicprobe/AndroidTamilEngine.kt'
    g.replace_exact(engine,'val root=com.riniso.qvoice.integrationcheck.PrivateTamilPack.store(File(ctx.filesDir,"private-packs")).installed(checkpoint)', 'return com.riniso.qvoice.integrationcheck.PrivateTamilPack.store(File(ctx.filesDir,"private-packs")).withInstalled(checkpoint) { root ->')
    g.replace_exact(engine,'checkpoint(); return block(AndroidTamilEngine(env,enc,dec,voc))','checkpoint(); block(AndroidTamilEngine(env,enc,dec,voc))')
    g.replace_exact(engine,'} finally { engineLock.unlock() }','} } finally { engineLock.unlock() }')
    stress=checks/'LifecycleStressChecks.kt'
    g.replace_exact(stress,'check(!coordinator.releaseIdle()) { "Released while real model in use" }','check(!coordinator.releaseIdle()) { "Released while real model in use" }\n            check(PackLifecycleChecks.busy(context)) { "Pack mutation not blocked during native inference" }')
    g.replace_exact(stress,'.put("queued_cancelled",true)', '.put("pack_mutation_busy_rejected",true).put("queued_cancelled",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4F"','versionNameSuffix = "-private32B3A4G"')
    if root.parent.name.startswith('source-32B3A4G1-'):
        g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4G"','versionNameSuffix = "-private32B3A4G1"')
    return report

def validate(r):
    p.validate_pack(r);p.l.validate_stress(r)
    x=r['pack']['pack_lifecycle']
    startup=r['pack'].get('startup_repaired')
    if type(startup) is not bool or (startup and (r['order']!='english-first' or not r['pack']['installed_before'])):raise ValueError('Startup repair state')
    if r['order']=='english-first':
        if any(x.get(k) is not True for k in KEYS) or x.get('verified_bytes')!=p.TOTAL:raise ValueError('Lifecycle mutation gate')
    elif r['order']=='java-first':
        if x.get('persisted_after_repair') is not True:raise ValueError('Repair persistence gate')
    else:raise ValueError('Unknown order')
    if r['lifecycle_stress'].get('pack_mutation_busy_rejected') is not True:raise ValueError('Native session ownership gate')

def compare(a,b):
    r=p.compare(a,b)
    for x in (a,b):validate(x)
    r.update(disposition='PRIVATE_PACK_LIFECYCLE_PASSED_NOT_RELEASE_APPROVAL',note='Private pinned pack remove, repair, persistence, real-session mutation exclusion and prior regression gates. No public activation, signing, power-loss guarantee or release approval.')
    return r

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate(g.read_report(a.report));w.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
