"""Private production-shaped debug APK packaging audit; no installation or activation.
GPL-3.0-or-later. Never distribute the resulting experimental artifacts.
"""
import argparse, json, shutil, struct, zipfile, hashlib
from pathlib import Path
import matched_runtime as m
import prepare_shared_runtime as p
from native_inventory import inventory, SHERPA_SHA, file_digest, MAX_LIB
from symbol_versions import symbol_versions

ABIS=('arm64-v8a','armeabi-v7a','x86_64')
CORE='libonnxruntime.so'; SHERPA='libsherpa-onnx-jni.so'; JAVA='libonnxruntime4j_jni.so'
DERIVED='ort-java-only-1.28.2.aar'
DEPENDENCY='    implementation(files("libs/sherpa-onnx-1.13.8.aar"))'
GUARD='''// PRIVATE PACKAGING EXPERIMENT ONLY; never distribute or install.
if (gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) || it.contains("bundle", ignoreCase = true) || it.contains("publish", ignoreCase = true) || it.contains("install", ignoreCase = true) }) {
    throw GradleException("Private runtime packaging experiment: debug build only")
}
'''

def expected_libraries(sherpa,ort):
    gate=m.require_gate(sherpa,ort)
    if not all(gate['core_identity_by_abi'].values()): raise ValueError('Core identity mismatch on at least one ABI')
    left=inventory(sherpa,SHERPA_SHA)['libraries']; right=inventory(ort,m.MATCHED_SHA)['libraries']
    expected={}; evidence={}
    with zipfile.ZipFile(sherpa) as s,zipfile.ZipFile(ort) as o:
        for abi in ABIS:
            symbols={}
            for name,meta,z,defined in ((CORE,left,s,True),(SHERPA,left,s,False),(JAVA,right,o,False)):
                key=abi+'/'+name; d=meta[key]
                if name==CORE and d['sha256']!=right[key]['sha256']:raise ValueError('Core identity mismatch: '+key)
                if name!=CORE and d['needed'].count(CORE)!=1:raise ValueError('Unexpected dependency: '+key)
                i=z.getinfo('jni/'+key)
                if not 0<i.file_size<=MAX_LIB:raise ValueError('Native size limit')
                symbols[name]=symbol_versions(z.read(i))
                if not m.exact_version(symbols[name],defined):raise ValueError('Version mismatch: '+key)
                expected[key]=d['sha256']
            evidence[abi]=symbols
    if expected['arm64-v8a/'+JAVA]!=gate['expected_arm64_libraries']['arm64-v8a/'+JAVA]:raise ValueError('ARM64 JNI mismatch')
    return {'expected':expected,'symbols_by_abi':evidence,'core_identity_by_abi':gate['core_identity_by_abi'],'disposition':'PACKAGING_TEST_REQUIRED'}

def guard_root(root):
    root=Path(root).resolve()
    # Only a new launcher-extracted source tree, never the existing production folder.
    if not root.parent.name.startswith(('source-32B3A4A-','source-32B3A4B-','source-32B3A4B1-','source-32B3A4C-','source-32B3A4D-','source-32B3A4E-','source-32B3A4F-','source-32B3A4F1-','source-32B3A4F2-','source-32B3A4G-','source-32B3A4G1-','source-32B3A4H-','source-32B3A4I-','source-32B3A4J-','source-32B3A4K-','source-32B3A4L-','source-32B3A4M-','source-32B3A4N-','source-32B3A4N1-','source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')) or root.name!='QVoice':raise ValueError('Use fresh packaging extraction')
    return root

def stage_baseline(root,sherpa,ort,bundled):
    root=guard_root(root); bundled=Path(bundled); gate=expected_libraries(sherpa,ort)
    p.check_english(bundled)
    app=root/'app'; target=app/'src/main/assets/bundled'; libs=app/'libs'
    if target.exists() or (libs/'sherpa-onnx-1.13.8.aar').exists():raise ValueError('Expected clean source without binaries')
    (target/'kitten-nano-en').mkdir(parents=True);libs.mkdir(exist_ok=True)
    for n in p.VOICE:shutil.copyfile(bundled/'kitten-nano-en'/n,target/'kitten-nano-en'/n)
    shutil.copyfile(bundled/'espeak-ng-data.zip',target/'espeak-ng-data.zip')
    shutil.copyfile(sherpa,libs/'sherpa-onnx-1.13.8.aar')
    p.check_english(target)
    if file_digest(libs/'sherpa-onnx-1.13.8.aar')!=SHERPA_SHA:raise ValueError('Copied sherpa mismatch')
    build=app/'build.gradle.kts'
    p.replace_exact(build,'// ---------------------------------------------------------------------------\n// GPL-3.0 guard.',GUARD+'\n// ---------------------------------------------------------------------------\n// GPL-3.0 guard.')
    return gate

def stage_candidate(root,sherpa,ort):
    root=guard_root(root); gate=expected_libraries(sherpa,ort); app=root/'app'; build=app/'build.gradle.kts'
    if GUARD not in build.read_text():raise ValueError('Baseline not staged')
    if file_digest(app/'libs/sherpa-onnx-1.13.8.aar')!=SHERPA_SHA:raise ValueError('Staged sherpa mismatch')
    p.filter_core(ort,app/'libs'/DERIVED)
    p.replace_exact(build,DEPENDENCY,DEPENDENCY+'\n    debugImplementation(files("libs/'+DERIVED+'"))')
    return gate

def asset_hashes(apk):
    with zipfile.ZipFile(apk) as z:
        names=[i.filename for i in z.infolist() if i.filename.startswith('assets/') and not i.is_dir()]
        if len(names)!=len(set(names)):raise ValueError('Duplicate APK assets')
        hashes={}
        for n in names:
            h=hashlib.sha256()
            with z.open(n) as f:
                for block in iter(lambda:f.read(1024*1024),b''):h.update(block)
            hashes[n]=h.hexdigest()
        return hashes

def zip_native_alignment(apk,libs):
    out={}
    with zipfile.ZipFile(apk) as z,open(apk,'rb') as f:
        for key,d in libs.items():
            i=z.getinfo(d['member']);f.seek(i.header_offset);header=f.read(30)
            if len(header)!=30 or header[:4]!=b'PK\x03\x04':raise ValueError('Invalid local ZIP header')
            n,x=struct.unpack_from('<HH',header,26);offset=i.header_offset+30+n+x
            out[key]={'stored':i.compress_type==zipfile.ZIP_STORED,'offset':offset,'aligned_16k':offset%16384==0}
    return out

def compare_native(base, candidate, expected):
    a=base['libraries']; b=candidate['libraries']; old={k:v for k,v in expected.items() if not k.endswith('/'+JAVA)}; extra={k:v for k,v in expected.items() if k.endswith('/'+JAVA)}
    for k,h in old.items():
        if a.get(k,{}).get('sha256')!=h:raise ValueError('Original runtime APK mismatch: '+k)
    if set(a)&set(extra):raise ValueError('Baseline contains Java JNI')
    if {k:v['sha256'] for k,v in b.items()}!={**{k:v['sha256'] for k,v in a.items()},**extra}:raise ValueError('Unexpected candidate native delta')
    for k in b:
        if k.split('/')[0] not in ABIS:raise ValueError('Unexpected ABI: '+k)
    return sorted(extra)

def compare_apks(sherpa,ort,baseline,candidate):
    gate=expected_libraries(sherpa,ort); base=inventory(baseline); cand=inventory(candidate)
    added=compare_native(base,cand,gate['expected'])
    assets=asset_hashes(baseline)
    if assets!=asset_hashes(candidate):raise ValueError('Candidate assets differ from baseline')
    alignment=zip_native_alignment(candidate,cand['libraries']); flags=[]
    for k,d in cand['libraries'].items():
        if k.split('/')[0] not in ('arm64-v8a','x86_64'):continue
        z=alignment[k]
        if not d['elf_load_16k_compatible']:flags.append('ELF alignment: '+k)
        if z['stored'] and not z['aligned_16k']:flags.append('ZIP alignment: '+k)
        if not z['stored']:flags.append('Compressed native library; extraction policy review: '+k)
    return {'disposition':'PACKAGING_REVIEW_REQUIRED' if flags else 'PACKAGING_CHECKS_PASSED_NOT_RELEASE_APPROVAL','baseline_apk':base,'candidate_apk':cand,'added_native_paths':added,'unchanged_asset_count':len(assets),'asset_hashes':assets,'baseline_bytes':Path(baseline).stat().st_size,'candidate_bytes':Path(candidate).stat().st_size,'candidate_native_zip_alignment':alignment,'review_flags':flags,'abi_symbol_gate':gate,'note':'Debug APK only. No install, Java initialization, release/R8 or 16KB-device execution. No Tamil activation or production approval.'}

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,extra in [('baseline',('root','bundled','output')),('candidate',('root','output')),('compare',('baseline','candidate','output'))]:
        a=sub.add_parser(cmd);a.add_argument('sherpa');a.add_argument('ort')
        for n in extra:a.add_argument(n)
    a=cli.parse_args()
    if a.cmd=='baseline':r=stage_baseline(a.root,a.sherpa,a.ort,a.bundled)
    elif a.cmd=='candidate':r=stage_candidate(a.root,a.sherpa,a.ort)
    else:r=compare_apks(a.sherpa,a.ort,a.baseline,a.candidate)
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
