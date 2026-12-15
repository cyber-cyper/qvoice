"""Private English-only controls: original sherpa versus matched Java initialization.
No Tamil weights, no production changes, no downloads. GPL-3.0-or-later.
"""
import argparse, hashlib, io, json, shutil, subprocess, wave, zipfile, base64, re
from pathlib import Path
import matched_runtime as m
import prepare_shared_runtime as p
from native_inventory import inventory
from concurrent_runtime import english_valid
from export_android_wavs import read_report, MAX_WAV

MODES=('sherpa-only','java-initialized')
NAMES=tuple(f'english-{i}.wav' for i in range(8))+('english-repeat.wav',)
PACKAGES={mode:'com.riniso.qvoice.indicprobe.control'+('sherpa' if mode==MODES[0] else 'java') for mode in MODES}

def prepare(sherpa,ort,bundled,dest,mode):
    gate=m.require_gate(sherpa,ort)
    root=Path(__file__).resolve().parent; dest=Path(dest); bundled=Path(bundled)
    if dest.exists(): raise FileExistsError(dest)
    espeak=p.check_english(bundled)
    dest.mkdir(); app=dest/'app'; main=app/'src/main'; java=main/'java/com/riniso/qvoice/indicprobe'; java.mkdir(parents=True)
    for n in ('settings.gradle.kts','gradle.properties'): shutil.copyfile(root/'android-probe'/n,dest/n)
    build=app/'build.gradle.kts'; shutil.copyfile(root/'android-probe/app/build.gradle.kts',build)
    p.replace_exact(build,'applicationId = "com.riniso.qvoice.indicprobe"',f'applicationId = "{PACKAGES[mode]}"')
    deps='"libs/sherpa-original.aar"'+(', "libs/ort-java-only.aar"' if mode==MODES[1] else '')
    p.replace_exact(build,'dependencies { implementation("com.microsoft.onnxruntime:onnxruntime-android:1.23.2") }', 'android { packaging { jniLibs { excludes += setOf("**/libsherpa-onnx-c-api.so", "**/libsherpa-onnx-cxx-api.so"); keepDebugSymbols += "**/*.so" } } }\ndependencies { implementation(files('+deps+')) }')
    libs=app/'libs';libs.mkdir();shutil.copyfile(sherpa,libs/'sherpa-original.aar')
    if mode==MODES[1]:p.filter_ort(ort,libs/'ort-java-only.aar')
    (main/'AndroidManifest.xml').write_text(f'<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application android:label="QVoice English control" android:allowBackup="false"/><instrumentation android:name="com.riniso.qvoice.indicprobe.EnglishControlInstrumentation" android:targetPackage="{PACKAGES[mode]}" android:label="Private English control"/></manifest>\n',encoding='utf-8')
    english=main/'assets/english';english.mkdir(parents=True); hashes={}
    for n,h in p.VOICE.items():
        data=(bundled/'kitten-nano-en'/n).read_bytes()
        if hashlib.sha256(data).hexdigest()!=h:raise ValueError('English input changed')
        (english/n).write_bytes(data);hashes[n]=h
    with zipfile.ZipFile(bundled/'espeak-ng-data.zip') as z:
        for n,h in espeak.items():
            data=z.read(n);key='espeak/'+n; target=english/p.english_asset_path(key);target.parent.mkdir(exist_ok=True,parents=True)
            if hashlib.sha256(data).hexdigest()!=h:raise ValueError('eSpeak input changed')
            with target.open('xb') as f:f.write(data)
            hashes[key]=h
    (english/'hashes.json').write_text(json.dumps(hashes,sort_keys=True),encoding='utf-8')
    cache=main/'java/com/riniso/qvoice/research/indic/VerifiedAssetCache.kt';cache.parent.mkdir(parents=True)
    shutil.copyfile(root/'dsp/VerifiedAssetCache.kt',cache);p.patch_candidate_cache(cache)
    shutil.copyfile(root/'shared-runtime/EnglishAssetNames.kt',java/'EnglishAssetNames.kt')
    for n in ('EnglishControl.kt','EnglishControlInstrumentation.kt'):shutil.copyfile(root/'shared-runtime'/n,java/n)
    p.replace_exact(java/'EnglishControlInstrumentation.kt','"CONTROL_MODE"',json.dumps(mode))
    p.replace_exact(java/'EnglishControlInstrumentation.kt','// CONTROL_INIT', 'ai.onnxruntime.OrtEnvironment.getEnvironment()' if mode==MODES[1] else '// No ORT Java classes or JNI in this APK.')
    print('Prepared private '+mode+' English control; no Tamil assets.')

def check_apk(sherpa,ort,apk,mode):
    expected=m.require_gate(sherpa,ort)['expected_arm64_libraries'].copy()
    if mode==MODES[0]: del expected[m.JAVA_JNI]
    d=inventory(apk)
    if {k:v['sha256'] for k,v in d['libraries'].items()}!=expected:raise ValueError('Control APK native inventory mismatch')
    return d

def validate(row):
    mode=row['control_mode'];pid=row['process_id']; entries=row['english']
    if mode not in MODES or row['status']!='completed' or type(pid) is not int or pid<=0 or len(entries)!=9:raise ValueError('Invalid control report')
    for i,(name,e) in enumerate(zip(NAMES,entries)):
        if not english_valid(e,i if i<8 else 0) or e['file']!=name or e['bytes']!=44+2*e['samples'] or not re.fullmatch('[0-9a-f]{64}',e['wav_sha256']):raise ValueError('Invalid English recording metadata')
    return entries

def verify_wav(data,e):
    if len(data)!=e['bytes'] or hashlib.sha256(data).hexdigest()!=e['wav_sha256']:raise ValueError('WAV bytes/hash mismatch')
    with wave.open(io.BytesIO(data)) as w:
        if (w.getnchannels(),w.getsampwidth(),w.getframerate(),w.getnframes())!=(1,2,24000,e['samples']) or len(w.readframes(e['samples']))!=2*e['samples']:raise ValueError('WAV header mismatch')
    return data

def collect(adb,serial,mode,e):
    name=e['file']; assert name in NAMES
    prefix=[adb,'-s',serial]; path='files/'+name; pkg=PACKAGES[mode]
    for args,encoded in ((['exec-out','run-as',pkg,'cat',path],False),(['shell','-T','run-as',pkg,'base64',path],True)):
        try:
            data=subprocess.run(prefix+args,check=True,capture_output=True,timeout=30).stdout
            if len(data)>2*MAX_WAV:raise ValueError('Oversized response')
            if encoded:data=base64.b64decode(re.sub(rb'\s',b'',data),validate=True)
            return verify_wav(data,e)
        except (ValueError,OSError,subprocess.SubprocessError,wave.Error,EOFError):pass
    raise ValueError('Cannot recover verified '+name)

def export(adb,serial,report,output):
    row=read_report(report); es=validate(row)
    data={e['file']:collect(adb,serial,row['control_mode'],e) for e in es}
    with zipfile.ZipFile(output,'x',zipfile.ZIP_DEFLATED) as z:
        z.writestr('report.json',json.dumps(row,indent=2,allow_nan=False))
        for name,b in data.items():z.writestr(name,b)

def evaluate(rows):
    if len(rows)!=4:raise ValueError('Four control reports required')
    by={mode:[] for mode in MODES}; pids=set()
    for row in rows:
        validate(row); pid=row['process_id']
        if pid in pids:raise ValueError('Distinct process IDs required')
        pids.add(pid);by[row['control_mode']].append(row['english'])
    if any(len(v)!=2 for v in by.values()):raise ValueError('Two runs per mode required')
    out={}; review=[]
    for mode,(a,b) in by.items():
        repeat=[r[0]['sha256']==r[8]['sha256'] for r in (a,b)]
        out[mode]={'same_process_sid0_repeat':repeat,'speakers':[{'sid':i,'hash_equal':x['sha256']==y['sha256'],'samples':[x['samples'],y['samples']],'duration_difference_percent':abs(y['samples']-x['samples'])/x['samples']*100,'rms':[x['rms'],y['rms']]} for i,(x,y) in enumerate(zip(a[:8],b[:8]))]}
        if not all(repeat):review.append(mode+': within-process repeat differs')
    control_varies=any(not e['hash_equal'] for e in out[MODES[0]]['speakers'])
    return {'disposition':'REVIEW_REQUIRED','control_cross_process_variability_observed':control_varies,'modes':out,'review_flags':review,'note':'Two processes per condition, one phrase; variability in sherpa-only proves it can occur without Java initialization, not that all combined-runtime differences are harmless. No production or audible acceptance.'}

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,fields in [('prepare',('sherpa','ort','bundled','dest','mode')),('check-apk',('sherpa','ort','apk','mode','output')),('export',('adb','serial','report','output')),('compare',('output','reports'))]:
        a=sub.add_parser(cmd)
        for f in fields:a.add_argument(f,**({'choices':MODES} if f=='mode' else {'nargs':4} if f=='reports' else {}))
    a=cli.parse_args()
    if a.cmd=='prepare':prepare(a.sherpa,a.ort,a.bundled,a.dest,a.mode);return
    if a.cmd=='export':export(a.adb,a.serial,a.report,a.output);return
    r=check_apk(a.sherpa,a.ort,a.apk,a.mode) if a.cmd=='check-apk' else evaluate([read_report(f) for f in a.reports])
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(json.dumps(r,indent=2,allow_nan=False) if a.cmd=='compare' else 'Verified native inventory: '+a.mode)
if __name__=='__main__':main()
