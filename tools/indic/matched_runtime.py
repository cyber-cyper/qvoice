"""Private matched-runtime gate. No downloads, ELF edits or production changes."""
import argparse, io, json, zipfile
from pathlib import Path
from native_inventory import inventory, SHERPA_SHA
from symbol_versions import inspect_pair
from prepare_shared_runtime import ABI, EXPECTED, CORE_MEMBERS, stage_verified_candidate, replace_exact

# Publisher digest: https://github.com/csukuangfj/onnxruntime-libs/releases/expanded_assets/v1.28.2
MATCHED_SHA='01518867f78241138b6aa25925802e843a4fa9085af8d303d49e35bbb52aff4d'
VERSION='VERS_1.28.2'
CORE=f'{ABI}/libonnxruntime.so'
SHERPA_JNI=f'{ABI}/libsherpa-onnx-jni.so'
JAVA_JNI=f'{ABI}/libonnxruntime4j_jni.so'
PACKAGE='com.riniso.qvoice.indicprobe.matched'
BASELINE='ad659e733e2fb408a333b88dd6277e75b6e9f8731c18cd62235e9eb1ea09baab'

def exact_version(meta,defined):
    return meta['inspectable'] and any(s['defined']==defined and s['version']==VERSION and s['visibility']==0 and s['default'] and s['needed_library']==(None if defined else 'libonnxruntime.so') for s in meta['symbols'])

def inspect(sherpa,ort):
    s=inventory(sherpa,SHERPA_SHA); o=inventory(ort,MATCHED_SHA)
    a,b=s['libraries'],o['libraries']
    same={n[4:]:a.get(n[4:],{}).get('sha256')==b.get(n[4:],{}).get('sha256') and n[4:] in a and n[4:] in b for n in sorted(CORE_MEMBERS)}
    versions=inspect_pair(sherpa,ort,MATCHED_SHA)
    errors=[]
    if not same[CORE] or a.get(CORE,{}).get('sha256')!=EXPECTED[CORE]: errors.append('Original ARM64 core is not byte-identical to the release core')
    if a.get(SHERPA_JNI,{}).get('sha256')!=EXPECTED[SHERPA_JNI]: errors.append('Original sherpa JNI differs from recorded binary')
    if not all(exact_version(versions[k],k.endswith('core')) for k in ('sherpa_core','ort_core','sherpa_jni','ort_java_jni')) or versions['original_candidate']!='RUNTIME_TEST_REQUIRED' or versions['reverse_candidate']!='RUNTIME_TEST_REQUIRED': errors.append('Required exact versioned symbol unavailable')
    if b.get(JAVA_JNI,{}).get('needed',[]).count('libonnxruntime.so')!=1: errors.append('Unexpected Java JNI core dependency')
    with zipfile.ZipFile(ort) as z:
        names=z.namelist()
        if len(names)!=len(set(names)) or not CORE_MEMBERS.issubset(names) or not {'classes.jar','AndroidManifest.xml'}.issubset(names): raise ValueError('Unexpected release archive layout')
        i=z.getinfo('classes.jar')
        if not 0<i.file_size<=16*1024*1024: raise ValueError('Java archive size limit')
        with zipfile.ZipFile(io.BytesIO(z.read(i))) as jar:
            if not {'ai/onnxruntime/OrtEnvironment.class','ai/onnxruntime/OrtSession.class','ai/onnxruntime/OnnxTensor.class'}.issubset(jar.namelist()): errors.append('Java API classes missing')
    return {'schema':1,'release_archive_sha256':o['sha256'],'sherpa_aar_sha256':s['sha256'],'core_identity_by_abi':same,'symbols':versions,'expected_arm64_libraries':{CORE:a[CORE]['sha256'],SHERPA_JNI:a[SHERPA_JNI]['sha256'],JAVA_JNI:b[JAVA_JNI]['sha256']},'errors':errors,'disposition':'BLOCK_MATCHED_CANDIDATE' if errors else 'RUNTIME_TEST_REQUIRED','note':'ARM64 only. Publisher digest is not an independent reproducible build or security review.'}

def require_gate(sherpa,ort):
    r=inspect(sherpa,ort)
    if r['disposition']!='RUNTIME_TEST_REQUIRED': raise ValueError('Matched candidate blocked: '+str(r['errors']))
    return r

def prepare(sherpa,ort,bundled):
    require_gate(sherpa,ort)
    stage_verified_candidate(Path(sherpa),Path(ort),Path(bundled))
    app=Path(__file__).resolve().parent/'android-probe/app'; main=app/'src/main'
    for p in (app/'build.gradle.kts',main/'AndroidManifest.xml'):
        replace_exact(p,'com.riniso.qvoice.indicprobe.shared',PACKAGE)
    p=main/'java/com/riniso/qvoice/indicprobe/ProbeInstrumentation.kt'
    replace_exact(p,'original-sherpa-core + ORT 1.23.2 Java JNI','original-sherpa-core + matched ORT 1.28.2 Java JNI')
    replace_exact(p,'put("ort_dependency","1.23.2")','put("ort_dependency","1.28.2")')
    replace_exact(p,'report.put("english_before",EnglishSmoke.run(ctx))','report.put("english_before",EnglishSmoke.run(ctx))\n        report.put("english_original_baseline_hash_equal",report.getJSONObject("english_before").getString("sha256")=="'+BASELINE+'")')

def check_apk(apk,sherpa,ort):
    r=require_gate(sherpa,ort); d=inventory(apk)
    if {k:v['sha256'] for k,v in d['libraries'].items()}!=r['expected_arm64_libraries']: raise ValueError('Candidate APK native paths/hashes differ from intended set')
    return d

def main():
    p=argparse.ArgumentParser(description=__doc__); sub=p.add_subparsers(dest='command',required=True)
    for cmd,extra in [('inspect',('report',)),('prepare',('bundled',)),('check-apk',('apk','report'))]:
        a=sub.add_parser(cmd); a.add_argument('sherpa'); a.add_argument('ort')
        for n in extra:a.add_argument(n)
    a=p.parse_args()
    if a.command=='prepare':prepare(a.sherpa,a.ort,a.bundled);return
    r=inspect(a.sherpa,a.ort) if a.command=='inspect' else check_apk(a.apk,a.sherpa,a.ort)
    with open(a.report,'x',encoding='utf-8') as f:json.dump(r,f,indent=2)
    if a.command=='inspect':
        print(json.dumps(r,indent=2))
        if r['disposition']!='RUNTIME_TEST_REQUIRED':raise SystemExit(3)
    else:print('Candidate APK: exact three ARM64 native binaries verified.')
if __name__=='__main__':main()
