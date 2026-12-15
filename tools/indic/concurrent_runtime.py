"""Private matched-runtime concurrency and all-eight-speaker gate."""
import argparse, json, shutil
from pathlib import Path
import regression_runtime as previous
from prepare_shared_runtime import replace_exact
from export_android_wavs import read_report

PACKAGE='com.riniso.qvoice.indicprobe.concurrent'

def patch_concurrent(app, template):
    main=app/'src/main'; java=main/'java/com/riniso/qvoice/indicprobe'
    for p in (app/'build.gradle.kts',main/'AndroidManifest.xml'):
        replace_exact(p,previous.PACKAGE,PACKAGE)
    p=java/'EnglishSmoke.kt'
    replace_exact(p,'fun run(ctx: Context): JSONObject {','fun run(ctx: Context, sid: Int = 0, beforeGenerate: () -> Unit = {}): JSONObject {')
    replace_exact(p,'val c=Collector(); tts.generateWithCallback("Hello. This is QVoice.",0,1f,c)', '''check(sid in 0 until speakers)
            val c=Collector(); beforeGenerate()
            val generateStart=System.nanoTime()
            tts.generateWithCallback("Hello. This is QVoice.",sid,1f,c)
            val generateEnd=System.nanoTime()''')
    replace_exact(p,'return JSONObject().put("sample_rate",rate)', 'return JSONObject().put("sid",sid).put("start_ns",generateStart).put("end_ns",generateEnd).put("sample_rate",rate)')
    shutil.copyfile(template,java/'ConcurrentRegression.kt')
    p=java/'ProbeInstrumentation.kt'
    replace_exact(p,'report.put("english_repeat_hash_equal",first.getString("sha256")==second.getString("sha256"))','report.put("english_repeat_hash_equal",first.getString("sha256")==second.getString("sha256"))\n        report.put("concurrent_regression",ConcurrentRegression.run(ctx))')

def prepare(sherpa,ort,bundled):
    previous.prepare(sherpa,ort,bundled)
    root=Path(__file__).resolve().parent
    patch_concurrent(root/'android-probe/app',root/'shared-runtime/ConcurrentRegression.kt')

def english_valid(e,sid):
    return (e['sid']==sid and e['sample_rate']==24000 and e['speakers']==8 and type(e['samples']) is int
            and 2400<=e['samples']<=720000 and previous.finite(e['peak']) and .0001<e['peak']<=1
            and previous.finite(e['rms']) and 0<e['rms']<=e['peak'] and previous.digest(e['sha256'])
            and type(e['start_ns']) is int and type(e['end_ns']) is int and e['end_ns']>e['start_ns'])

def evaluate(rows):
    r=previous.evaluate(rows); hard=r['hard_failures']; review=r['review_flags']; results={}
    if type(rows[0].get('process_id')) is not int or type(rows[1].get('process_id')) is not int or rows[0]['process_id']==rows[1]['process_id']: hard.append('Distinct process IDs not established')
    for order,row in zip(previous.ORDERS,rows):
        c=row['concurrent_regression']; matrix=c['english_speakers']; pairs=c['pairs']
        if len(matrix)!=8 or {e['sid'] for e in matrix}!=set(range(8)) or not all(english_valid(e,e['sid']) for e in matrix):
            hard.append(order+': English speaker matrix invalid'); continue
        if len(pairs)!=2 or {p['voice'] for p in pairs}!={'female','male'}:
            hard.append(order+': concurrent pairs incomplete'); continue
        baseline={t['voice']:t for t in row['sustained_benchmark']['trials'] if t['round']==1 and t['prompt']=='short'}
        overlaps=[]; rtfs=[]
        for p in pairs:
            v=p['voice']; e=p['english']; t=p['tamil']; b=baseline[v]
            if not english_valid(e,0): hard.append(order+': invalid concurrent English output')
            if not (t['voice']==v and t['samples']==b['samples'] and t['sha256']==b['sha256'] and previous.finite(t['peak']) and .0001<t['peak']<=1 and t['clipped_samples']==0 and previous.finite(t['rtf']) and t['rtf']>0): hard.append(order+': concurrent Tamil output differs or invalid')
            overlap=min(e['end_ns'],t['end_ns'])-max(e['start_ns'],t['start_ns'])
            if type(t['start_ns']) is not int or type(t['end_ns']) is not int or t['end_ns']<=t['start_ns'] or overlap<=0 or p['overlap_ns']!=overlap: hard.append(order+': invalid measured overlap')
            if e['sha256']!=next(e['sha256'] for e in matrix if e['sid']==0): review.append(order+': concurrent English checksum differs from same-process speaker 0')
            if t['rtf']>=1: review.append(order+': concurrent Tamil slower than real time')
            overlaps.append(overlap/1e6); rtfs.append(t['rtf'])
        results[order]={'speakers':len(matrix),'pairs':len(pairs),'overlap_ms':overlaps,'concurrent_tamil_rtf':rtfs}
    r['concurrent']=results
    r['disposition']='BLOCK_REGRESSION' if hard else 'REVIEW_REQUIRED' if review else 'PRELIMINARY_PASS'
    r['note']='Private ARM64 regression only. Prior numerical target unchanged. English hashes diagnostic; no audible acceptance, broader ABI or production approval.'
    return r

def main():
    p=argparse.ArgumentParser(description=__doc__); sub=p.add_subparsers(dest='command',required=True)
    a=sub.add_parser('prepare'); [a.add_argument(n) for n in ('sherpa','ort','bundled')]
    a=sub.add_parser('compare'); [a.add_argument(n) for n in ('english_first','tamil_first','output')]
    a=p.parse_args()
    if a.command=='prepare':prepare(a.sherpa,a.ort,a.bundled);return
    r=evaluate([read_report(a.english_first),read_report(a.tamil_first)])
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(json.dumps(r,indent=2,allow_nan=False))
    if r['hard_failures']:raise SystemExit(3)
if __name__=='__main__':main()
