"""H: compiled-in private pack catalogue, not a signed downloadable catalogue."""
import argparse,json
from pathlib import Path
import pack_lifecycle_integration as prior

g=prior.g

def expected():
    return dict(schema=1,pack_id='qvoice-ta-in-research',revision=1,locale='ta-IN',sample_rate=24000,runtime='1.28.2',public_enabled=False,graph_bytes=prior.p.TOTAL,
                graphs={n:dict(bytes=s,sha256=prior.p.t.GRAPHS[n]) for n,s in prior.p.SIZES.items()},
                voices=[dict(id='ta-in-research-female',speaker=0),dict(id='ta-in-research-male',speaker=1)],unknown_identity_rejected=True)

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4H-','source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh H extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('PrivatePackCatalogue.kt','CatalogueChecks.kt'):
        (checks/name).write_bytes((g.HERE/'pack-lifecycle-app'/name).read_bytes())
    store=checks/'PrivateTamilPack.kt'
    text=store.read_text(encoding='utf-8')
    start=text.index('    private val pins=mapOf(',text.index('internal object PrivateTamilPack'))
    end=text.index('    // All instances',start)
    text=text[:start]+'    private val pins get() = PrivatePackCatalogue.pins()\n'+text[end:]
    text=text.replace('const val BYTES=91006423L','const val BYTES=PrivatePackCatalogue.bytes')
    store.write_text(text,encoding='utf-8')
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("phase","private-pack-installation")','report.put("phase","private-catalogue")\n            report.put("catalogue",CatalogueChecks.run())\n            report.put("phase","private-pack-installation")')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4G"','versionNameSuffix = "-private32B3A4H"')
    report['catalogue']=expected()
    return report

def validate(r):
    prior.validate(r)
    # JSON canonical comparison distinguishes booleans from integers and rejects extras.
    if json.dumps(r.get('catalogue'),sort_keys=True)!=json.dumps(expected(),sort_keys=True):raise ValueError('Private catalogue mismatch')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    result.update(disposition='PRIVATE_PACK_CATALOGUE_PASSED_NOT_RELEASE_APPROVAL',note='Compiled-in fixed revision catalogue, pinned model inventory, rejected unknown identity, lifecycle and synthesis gates. No external catalogue authentication, public routing, download or release approval.')
    return result

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':validate(g.read_report(a.report));prior.w.export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
