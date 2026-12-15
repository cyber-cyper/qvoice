"""Private actual-app runtime smoke test staging, never a release path."""
import argparse, hashlib, json, math, shutil, xml.etree.ElementTree as ET
from pathlib import Path
import production_runtime_packaging as p
from prepare_shared_runtime import replace_exact
from native_inventory import inventory
from inspect_static import describe

HERE=Path(__file__).resolve().parent
PACKAGE='com.riniso.qvoice.debug.integration'
INSTRUMENT='com.riniso.qvoice.integrationcheck.RuntimeInstrumentation'
A='{http://schemas.android.com/apk/res/android}'
T='{http://schemas.android.com/tools}'
GUARD='''// Private instrumentation only: no release, bundle, publish or install Gradle task.
if (gradle.startParameter.taskNames.any { it !in setOf(":app:testDebugUnitTest", ":app:assembleDebug") }) {
    throw GradleException("Private integration experiment: only explicit debug test/assemble tasks")
}
'''

def sha(b):return hashlib.sha256(b).hexdigest()
def reference():return json.loads((HERE/'guarded-app/packaging-reference.json').read_text())
def identity_model():
    # All fields are small single-byte protobuf varints; no external data/weights.
    def v(n,x):assert 0<=x<128;return bytes([n*8,x])
    def b(n,x):
        if isinstance(x,str):x=x.encode('ascii')
        assert len(x)<128
        return bytes([n*8+2,len(x)])+x
    def vi(name):return b(1,name)+b(2,b(1,v(1,1)+b(2,b(1,v(1,4)))))
    node=b(1,'x')+b(2,'y')+b(4,'Identity')
    graph=b(1,node)+b(2,'qvoice-identity')+b(11,vi('x'))+b(12,vi('y'))
    model=v(1,8)+b(7,graph)+b(8,v(2,13))
    meta=describe(model)
    assert meta['inputs'][0]['shape']==[4] and meta['outputs'][0]['shape']==[4]
    return model

def private_manifest(path):
    ET.register_namespace('android',A[1:-1]);ET.register_namespace('tools',T[1:-1])
    tree=ET.parse(path);root=tree.getroot();app=root.find('application')
    if app is None or root.findall('instrumentation'):raise ValueError('Unexpected manifest layout')
    perms=[x for x in root.findall('uses-permission') if x.get(A+'name')=='android.permission.INTERNET']
    if len(perms)!=1:raise ValueError('Unexpected network permission layout')
    perms[0].set(T+'node','remove')
    app.set(A+'allowBackup','false')
    for key in ('dataExtractionRules','fullBackupContent'):app.attrib.pop(A+key,None)
    # No launcher/share/TTS/clipboard/receiver exposure in the private instrumented package.
    for node in app:
        if node.tag in ('activity','activity-alias','service','receiver','provider') and node.get(A+'exported')=='true':
            node.set(A+'exported','false');node.set(A+'enabled','false')
    ET.SubElement(root,'instrumentation',{A+'name':INSTRUMENT,A+'targetPackage':PACKAGE,A+'label':'Private QVoice integration'})
    tree.write(path,encoding='utf-8',xml_declaration=True)

def stage(root,sherpa,ort,bundled):
    root=Path(root).resolve()
    if root.name!='QVoice' or not root.parent.name.startswith(('source-32B3A4B-','source-32B3A4B1-','source-32B3A4C-','source-32B3A4D-','source-32B3A4E-','source-32B3A4F-','source-32B3A4F1-','source-32B3A4F2-','source-32B3A4G-','source-32B3A4G1-','source-32B3A4H-','source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh private source required')
    gate=p.stage_baseline(root,sherpa,ort,bundled);gate2=p.stage_candidate(root,sherpa,ort)
    if gate!=gate2:raise ValueError('Inconsistent native gate')
    ref=reference();expected=gate['expected']
    if any(ref['native_hashes'].get(k)!=v for k,v in expected.items()):raise ValueError('Native pins differ from verified 32B3A4A')
    app=root/'app';build=app/'build.gradle.kts'
    replace_exact(build,p.GUARD,GUARD)
    replace_exact(build,'applicationIdSuffix = ".debug"','applicationIdSuffix = ".debug.integration"')
    replace_exact(build,'versionNameSuffix = "-slice32B1"','versionNameSuffix = "-private32B3A4B1"')
    private_manifest(app/'src/main/AndroidManifest.xml')
    shortcuts=app/'src/debug/res/xml/shortcuts.xml';s=shortcuts.read_text();shortcuts.write_text(s.replace('com.riniso.qvoice.debug"',PACKAGE+'"'),encoding='utf-8')
    strings=app/'src/debug/res/values/strings.xml';s=strings.read_text();strings.write_text(s.replace('QVoice debug','QVoice private integration').replace('Text-to-Speech (debug)','Text-to-Speech (private integration)'),encoding='utf-8')
    target=app/'src/debug/java/com/riniso/qvoice/integrationcheck';target.mkdir(parents=True,exist_ok=False)
    source=(HERE/'guarded-app/RuntimeInstrumentation.kt').read_text(encoding='utf-8')
    model=identity_model();assert source.count('IDENTITY_HEX_PLACEHOLDER')==1
    (target/'RuntimeInstrumentation.kt').write_text(source.replace('IDENTITY_HEX_PLACEHOLDER',model.hex()),encoding='utf-8')
    return {'package':PACKAGE,'native_gate':gate,'identity_sha256':sha(model),'identity_bytes':len(model),'disposition':'PRIVATE_DEBUG_BUILD_REQUIRED'}

def verify_inventory(native,assets,alignment,ref):
    libs=native['libraries']
    if {k:v['sha256'] for k,v in libs.items()}!=ref['native_hashes']:raise ValueError('Native APK differs from verified packaging candidate')
    if assets!=ref['asset_hashes']:raise ValueError('APK assets differ from verified packaging candidate')
    if set(alignment)!=set(libs):raise ValueError('Incomplete ZIP alignment inventory')
    for k,d in libs.items():
        if not d['elf_load_16k_compatible'] or not alignment[k]['stored'] or not alignment[k]['aligned_16k']:raise ValueError('Native alignment mismatch: '+k)

def check_apk(apk):
    native=inventory(apk);assets=p.asset_hashes(apk);alignment=p.zip_native_alignment(apk,native['libraries']);ref=reference()
    verify_inventory(native,assets,alignment,ref)
    return {'package_expected':PACKAGE,'apk':native,'assets':assets,'alignment':alignment,'bytes':Path(apk).stat().st_size,'disposition':'PRIVATE_DEVICE_TEST_REQUIRED'}

def read_report(path):
    raw=Path(path).read_bytes();s=raw.decode('utf-16' if raw[:2] in (b'\xff\xfe',b'\xfe\xff') else 'utf-8-sig');lines=s.splitlines()
    if lines.count('QVOICE_INTEGRATION_COMPLETED')!=1:raise ValueError('Missing completed marker')
    rows=[json.loads(line) for line in lines if line.startswith('{')]
    if len(rows)!=1:raise ValueError('Expected one JSON report')
    return rows[0]

def validate_reports(a,b):
    if a['process_id']==b['process_id']:raise ValueError('Not two fresh process IDs')
    for r,order in ((a,'english-first'),(b,'java-first')):
        if r['status']!='completed' or r['order']!=order or r['package']!=PACKAGE or r.get('graph_ready_on_main') is not True or type(r.get('graph_wait_ms')) not in (int,float) or not math.isfinite(r['graph_wait_ms']) or r['graph_wait_ms']<0 or r['identity_runs']!=2 or r['tamil_exposed']!=False or r['voice_count']!=8 or r['release_idle']!=True:raise ValueError('Invalid integration report')
        rows=r['english']; phases=[(x['phase'],x['sid']) for x in rows]
        if phases!=[('initial',0)]+[('matrix',i) for i in range(8)]+[('reloaded',0)]:raise ValueError('Incomplete English coverage')
        for x in rows:
            if x['rate']!=24000 or x['speakers']!=8 or not 2400<=x['samples']<=720000 or not all(math.isfinite(x[k]) for k in ('peak','rms','elapsed_ms')) or not 0<x['rms']<=x['peak']<=1 or x['elapsed_ms']<=0:raise ValueError('Invalid English audio metrics')
            if len(x['sha256'])!=64 or any(c not in '0123456789abcdef' for c in x['sha256']):raise ValueError('Invalid English checksum')
    return {'disposition':'PRIVATE_APP_SMOKE_PASSED_NOT_RELEASE_APPROVAL','orders':[a,b],'note':'English cross-process/reload hashes diagnostic; no Tamil activation, service/binder, R8, listening or broader ABI execution approval.'}

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output'))]:
        x=sub.add_parser(cmd)
        for arg in args:x.add_argument(arg)
    a=cli.parse_args()
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled)
    elif a.cmd=='check-apk':r=check_apk(a.apk)
    else:r=validate_reports(read_report(a.english_first),read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
