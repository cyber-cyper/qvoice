"""Build inputs for a private shared-runtime experiment, not production. GPL-3.0-or-later."""
import argparse, hashlib, json, re, shutil, stat, zipfile
from pathlib import Path
from native_inventory import inventory, SHERPA_SHA, file_digest

ORT_SHA='82048d1f462218adae4ba76477089ab0ba76093d84f733540066db1a8ba6b827'
ABI='arm64-v8a'
EXPECTED={f'{ABI}/libonnxruntime.so':'33847ad43bffe204699fd4a27f7f3603452a8cdaf2f9a44983a0bc31ffcf2da1',f'{ABI}/libsherpa-onnx-jni.so':'3c6492ea91ea68fd3b72b9495efdde6dd913f6b58c387e3b07389cf335f4d26f',f'{ABI}/libonnxruntime4j_jni.so':'2cc3f16ab527959a81b572adebcfb71a25ea4b8547c9b92d705b423e9c822d39'}
REVERSE_EXPECTED={**EXPECTED,f'{ABI}/libonnxruntime.so':'e40f09d07dc53726b8bfbf48a7907673b8f86718a057655a62790a39874a7302'}
VOICE={'LICENSE':'cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30','model.fp32.onnx':'2174dbf67b58b7b50d7b65294f89c2c53c172834533519b853c579879a04cc22','tokens.txt':'934a4188addc7665dd3410256bb622169242357fbb99d840d9351209b486dabb','voices.bin':'d520519c4a3519d44fcfcd943ed0b1e3c5da5cee0eea501d922fac1a93cd24dc'}
ESPEAK_SHA='71a159a95ee8e26c4110582ec69093f0e39eb453c3a33882f6e971510ff5c47a'
CORE_MEMBERS={f'jni/{abi}/libonnxruntime.so' for abi in ('arm64-v8a','armeabi-v7a','x86','x86_64')}

def filter_ort(src,dst):
    return filter_core(src,dst)

def filter_core(src,dst):
    """Exact four core entries removed; Java JNI/classes unchanged."""
    with zipfile.ZipFile(src) as a:
        names=a.namelist()
        if len(names)!=len(set(names)) or not CORE_MEMBERS.issubset(names) or 'classes.jar' not in names: raise ValueError('unexpected ORT AAR layout')
        with zipfile.ZipFile(dst,'x',zipfile.ZIP_DEFLATED) as b:
            for i in a.infolist():
                if i.filename not in CORE_MEMBERS: b.writestr(i,a.read(i))
    with zipfile.ZipFile(src) as a, zipfile.ZipFile(dst) as b:
        if set(b.namelist())!=set(a.namelist())-CORE_MEMBERS or any(a.read(n)!=b.read(n) for n in b.namelist()): raise ValueError('filtered archive mismatch')

# eSpeak voice variants include literal internal ASCII spaces (e.g. Mr serious).
# Do not trim or rename: the original names are part of the pinned tree digest.
COMPONENT = r'[A-Za-z0-9_.!+ -]+'
DEVICE = re.compile(r'(?i)(?:CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\..*)?')

def safe_component(n):
    return (bool(re.fullmatch(COMPONENT,n)) and n not in ('.','..')
            and not n.startswith(' ') and not n.endswith((' ','.'))
            and not DEVICE.fullmatch(n))

def check_espeak(archive):
    files={}; total=0; seen=set(); spelling={}; directories=set()
    with zipfile.ZipFile(archive) as z:
        for i in z.infolist():
            n=i.filename[:-1] if i.is_dir() else i.filename
            parts=n.split('/')
            mode=stat.S_IFMT(i.external_attr >> 16)
            if (not all(map(safe_component,parts)) or n in seen
                or mode not in (0, stat.S_IFDIR if i.is_dir() else stat.S_IFREG)
                or i.orig_filename!=i.filename):
                raise ValueError('invalid espeak entry: '+repr(i.orig_filename))
            seen.add(n)
            for j in range(1,len(parts)+1):
                prefix='/'.join(parts[:j]); key=prefix.lower()
                if spelling.setdefault(key,prefix)!=prefix:
                    raise ValueError('case collision: '+prefix)
                if j<len(parts) or i.is_dir(): directories.add(prefix)
            if i.is_dir(): continue
            if not 0<=i.file_size<=10_000_000 or len(files)>=355:
                raise ValueError('espeak file size/count limit')
            total+=i.file_size
            if total>30_000_000: raise ValueError('espeak size limit')
            files[n]=hashlib.sha256(z.read(i)).hexdigest()
    if files.keys() & directories: raise ValueError('espeak file/directory collision')
    digest=hashlib.sha256(''.join(f'{files[n]}  {n}\n' for n in sorted(files)).encode()).hexdigest()
    if len(files)!=355 or digest!=ESPEAK_SHA or 'phontab' not in files: raise ValueError('espeak tree mismatch')
    return files

def check_english(bundled):
    base=bundled/'kitten-nano-en'
    for n,h in VOICE.items():
        if file_digest(base/n)!=h: raise ValueError('Kitten asset mismatch: '+n)
    return check_espeak(bundled/'espeak-ng-data.zip')

def replace_exact(path,old,new):
    s=path.read_text(encoding='utf-8')
    if s.count(old)!=1: raise ValueError('unexpected source layout: '+str(path))
    path.write_text(s.replace(old,new),encoding='utf-8')

def english_asset_path(name):
    if name.startswith("espeak/"):
        return "espeak-files/"+hashlib.sha256(name.encode("utf-8")).hexdigest()
    return name

def patch_candidate_cache(cache):
    replace_exact(cache,'name.matches(Regex("[A-Za-z0-9_.-]+")) && name !in setOf(".", "..")','com.riniso.qvoice.indicprobe.EnglishAssetNames.safeComponent(name)')
    replace_exact(cache,'target.length() in 1..LIMIT','target.length() in 0..LIMIT')
    replace_exact(cache,'bytes > 0 && hash == expected','hash == expected')

def prepare(sherpa,ort,bundled,reverse=False):
    sherpa,ort,bundled=map(Path,(sherpa,ort,bundled))
    s=inventory(sherpa,SHERPA_SHA); o=inventory(ort,ORT_SHA)
    for k,h in EXPECTED.items():
        if (s if '4j' not in k else o)['libraries'][k]['sha256']!=h: raise ValueError('input native mismatch: '+k)
    if o['libraries'][f'{ABI}/libonnxruntime.so']['sha256']!=REVERSE_EXPECTED[f'{ABI}/libonnxruntime.so']: raise ValueError('ORT core mismatch')
    stage_verified_candidate(sherpa,ort,bundled,reverse)

def stage_verified_candidate(sherpa,ort,bundled,reverse=False):
    """Internal staging only; callers must verify inputs before invoking."""
    espeak=check_english(bundled)
    base=Path(__file__).resolve().parent; app=base/'android-probe/app'; main=app/'src/main'; assets=main/'assets'
    if not (assets/'hashes.json').is_file(): raise ValueError('stage Tamil first')
    libs=app/'libs'; libs.mkdir()
    if reverse:
        filter_core(sherpa,libs/'sherpa-without-core.aar'); shutil.copyfile(ort,libs/'ort-original.aar')
    else:
        shutil.copyfile(sherpa,libs/'sherpa-original.aar'); filter_ort(ort,libs/'ort-java-only.aar')
    english=assets/'english'; english.mkdir(); hashes={}
    for n,h in VOICE.items(): shutil.copyfile(bundled/'kitten-nano-en'/n,english/n); hashes[n]=h
    with zipfile.ZipFile(bundled/'espeak-ng-data.zip') as z:
        for n,h in espeak.items():
            key='espeak/'+n; dest=english/english_asset_path(key); dest.parent.mkdir(parents=True,exist_ok=True); data=z.read(n)
            if hashlib.sha256(data).hexdigest()!=h: raise ValueError('espeak changed during staging')
            with dest.open('xb') as f: f.write(data)
            hashes[key]=h
    (english/'hashes.json').write_text(json.dumps(hashes,sort_keys=True),encoding='utf-8')
    replace_exact(app/'build.gradle.kts','applicationId = "com.riniso.qvoice.indicprobe"','applicationId = "com.riniso.qvoice.indicprobe.shared"')
    replace_exact(app/'build.gradle.kts','dependencies { implementation("com.microsoft.onnxruntime:onnxruntime-android:1.23.2") }','android { packaging { jniLibs { excludes += setOf("**/libsherpa-onnx-c-api.so", "**/libsherpa-onnx-cxx-api.so"); keepDebugSymbols += "**/*.so" } } }\ndependencies { implementation(files("libs/sherpa-original.aar", "libs/ort-java-only.aar")) }')
    replace_exact(main/'AndroidManifest.xml','android:targetPackage="com.riniso.qvoice.indicprobe"','android:targetPackage="com.riniso.qvoice.indicprobe.shared"')
    replace_exact(main/'AndroidManifest.xml','QVoice Tamil Research Probe','QVoice Shared Runtime Test')
    if reverse:
        replace_exact(app/'build.gradle.kts','"libs/sherpa-original.aar", "libs/ort-java-only.aar"','"libs/sherpa-without-core.aar", "libs/ort-original.aar"')
        replace_exact(app/'build.gradle.kts','applicationId = "com.riniso.qvoice.indicprobe.shared"','applicationId = "com.riniso.qvoice.indicprobe.reverse"')
        replace_exact(main/'AndroidManifest.xml','android:targetPackage="com.riniso.qvoice.indicprobe.shared"','android:targetPackage="com.riniso.qvoice.indicprobe.reverse"')
    # English eSpeak data can contain punctuation in names and empty files.
    # Changes apply only to generated private candidate copies, never production or original probe.
    cache=main/'java/com/riniso/qvoice/research/indic/VerifiedAssetCache.kt'
    patch_candidate_cache(cache)
    replace_exact(main/'AndroidManifest.xml','android:name=".ProbeInstrumentation"','android:name="com.riniso.qvoice.indicprobe.ProbeInstrumentation"')
    replace_exact(main/'AndroidManifest.xml','android:name=".TamilResearchActivity"','android:name="com.riniso.qvoice.indicprobe.TamilResearchActivity"')
    java=main/'java/com/riniso/qvoice/indicprobe'; shutil.copyfile(base/'shared-runtime/EnglishSmoke.kt',java/'EnglishSmoke.kt')
    shutil.copyfile(base/'shared-runtime/EnglishAssetNames.kt',java/'EnglishAssetNames.kt')
    p=java/'ProbeInstrumentation.kt'
    replace_exact(p,'val env=OrtEnvironment.getEnvironment()','report.put("shared_runtime_candidate","original-sherpa-core + ORT 1.23.2 Java JNI")\n        report.put("english_before",EnglishSmoke.run(ctx))\n        val env=OrtEnvironment.getEnvironment()')
    replace_exact(p,'report.put("preview_buffer_checks",previewBufferChecks)','report.put("preview_buffer_checks",previewBufferChecks)\n        report.put("english_after",EnglishSmoke.run(ctx))\n        report.put("english_repeat_hash_equal",report.getJSONObject("english_before").getString("sha256")==report.getJSONObject("english_after").getString("sha256"))')
    if reverse:
        replace_exact(p,'original-sherpa-core + ORT 1.23.2 Java JNI','original ORT 1.23.2 core + sherpa JNI')
        replace_exact(p,'report.put("english_before",EnglishSmoke.run(ctx))','report.put("english_before",EnglishSmoke.run(ctx))\n        report.put("english_original_baseline_hash_equal",report.getJSONObject("english_before").getString("sha256")=="ad659e733e2fb408a333b88dd6277e75b6e9f8731c18cd62235e9eb1ea09baab")')
    print('Private candidate staged; original AARs and production project untouched.')

def check_apk(apk,reverse=False):
    d=inventory(apk); got={k:v['sha256'] for k,v in d['libraries'].items()}
    if got!=(REVERSE_EXPECTED if reverse else EXPECTED): raise ValueError('candidate APK native paths/hashes differ from intended set: '+json.dumps(got))
    return d

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__); sub=p.add_subparsers(dest='command',required=True); a=sub.add_parser('prepare')
    for name in ('sherpa','ort','bundled'): a.add_argument(name)
    a.add_argument('--reverse',action='store_true')
    a=sub.add_parser('check-apk'); a.add_argument('apk'); a.add_argument('report'); a.add_argument('--reverse',action='store_true')
    a=sub.add_parser('symbol-report'); a.add_argument('sherpa'); a.add_argument('ort'); a.add_argument('report'); args=p.parse_args()
    if args.command=='prepare': prepare(args.sherpa,args.ort,args.bundled,args.reverse)
    elif args.command=='symbol-report':
        from symbol_versions import inspect_pair
        d=inspect_pair(args.sherpa,args.ort,ORT_SHA)
        with open(args.report,'x',encoding='utf-8') as f: json.dump(d,f,indent=2)
        print(json.dumps(d,indent=2))
        if d['reverse_candidate'].startswith('BLOCK_'): raise SystemExit(3)
    else:
        d=check_apk(args.apk,args.reverse)
        with open(args.report,'x',encoding='utf-8') as f: json.dump(d,f,indent=2)
        print('Candidate APK native inventory: exact three ARM64 libraries verified.')
