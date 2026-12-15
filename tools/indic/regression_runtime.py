"""Private ARM64 matched-runtime order and waveform regression gate."""
import argparse, json, math, re
from pathlib import Path
import matched_runtime as matched
from prepare_shared_runtime import replace_exact
from export_android_wavs import read_report

PACKAGE='com.riniso.qvoice.indicprobe.regression'
ORDERS=('english-first','tamil-first')
PCM_LIMIT=1e-4  # Earlier preliminary target; do not silently relax.
MANIFEST='0642a3c8e238fdc0ba60beaa6df29764e3ab9ea4a924870b86bbd348f00fbc73'

def patch_order(app):
    main=app/'src/main'
    for p in (app/'build.gradle.kts',main/'AndroidManifest.xml'):
        replace_exact(p,matched.PACKAGE,PACKAGE)
    p=main/'java/com/riniso/qvoice/indicprobe/ProbeInstrumentation.kt'
    replace_exact(p,'override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }', '''private var order = "english-first"
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        order = arguments?.getString("order") ?: "english-first"
        start()
    }''')
    replace_exact(p,'val ctx=targetContext','''check(order in setOf("english-first", "tamil-first")) { "Invalid regression order" }
        report.put("regression_order",order).put("process_id",android.os.Process.myPid())
        val ctx=targetContext''')
    replace_exact(p,'report.put("english_before",EnglishSmoke.run(ctx))\n        report.put("english_original_baseline_hash_equal",report.getJSONObject("english_before").getString("sha256")=="'+matched.BASELINE+'")','''if (order=="english-first") {
            report.put("english_before",EnglishSmoke.run(ctx))
            report.put("english_original_baseline_hash_equal",report.getJSONObject("english_before").getString("sha256")=="'''+matched.BASELINE+'''")
        }''')
    replace_exact(p,'report.put("english_repeat_hash_equal",report.getJSONObject("english_before").getString("sha256")==report.getJSONObject("english_after").getString("sha256"))','''if (order=="tamil-first") report.put("english_repeat",EnglishSmoke.run(ctx))
        val first = report.getJSONObject(if(order=="english-first") "english_before" else "english_after")
        val second = report.getJSONObject(if(order=="english-first") "english_after" else "english_repeat")
        report.put("english_repeat_hash_equal",first.getString("sha256")==second.getString("sha256"))''')

def prepare(sherpa,ort,bundled):
    matched.prepare(sherpa,ort,bundled)
    patch_order(Path(__file__).resolve().parent/'android-probe/app')

def finite(v):
    return type(v) in (int,float) and math.isfinite(v)

def digest(v):
    return isinstance(v,str) and bool(re.fullmatch('[0-9a-f]{64}',v))

def evaluate(rows):
    if len(rows)!=2: raise ValueError('Two reports required')
    hard=[]; warnings=[]; signatures={}; stats={}
    for order,r in zip(ORDERS,rows):
        if r.get('regression_order')!=order: raise ValueError('Report order mismatch')
        if r.get('status')!='completed' or r.get('ort_dependency')!='1.28.2' or r.get('model_manifest')!=MANIFEST or r.get('threads')!=2: raise ValueError('Incorrect candidate report')
        if any(r.get(k)!=v for k,v in {'frontend_cases':22,'frontend_tokens':1625,'normalization_cases':28,'extended_normalization_cases':43,'preview_buffer_checks':2}.items()): hard.append(order+': frontend/buffer counts')
        english=[r['english_before'],r['english_after']] if order=='english-first' else [r['english_after'],r['english_repeat']]
        if order=='tamil-first' and 'english_before' in r: raise ValueError('Unexpected English-first execution')
        for e in english:
            if not (e['sample_rate']==24000 and e['speakers']==8 and type(e['samples']) is int and 2400<=e['samples']<=720000 and finite(e['peak']) and .0001<e['peak']<=1 and finite(e['rms']) and 0<e['rms']<=e['peak'] and digest(e['sha256'])): hard.append(order+': invalid English audio')
        if english[0]['sha256']!=matched.BASELINE: warnings.append(order+': English checksum differs from original candidate baseline')
        if english[0]['sha256']!=english[1]['sha256'] or r.get('english_repeat_hash_equal') is not True: warnings.append(order+': English repeat checksum differs')
        benchmark=r['sustained_benchmark']; trials=benchmark['trials']; seen={}; errors={}
        if len(trials)!=18 or benchmark.get('completed_trials')!=18 or benchmark.get('cancel_after_encoder_checkpoints')!=2: hard.append(order+': benchmark/cancellation incomplete')
        for t in trials:
            key=(t['round'],t['prompt'],t['voice'])
            if key in seen: hard.append(order+': duplicate trial')
            seen[key]=(t['samples'],t['sha256'])
            if not (digest(t['sha256']) and type(t['samples']) is int and 1<=t['samples']<=720000 and finite(t['rtf']) and 0<t['rtf']<1 and finite(t['peak']) and .0001<t['peak']<=1 and t['clipped_samples']==0 and t['matches_first'] is True): hard.append(order+': invalid trial '+str(key))
        expected={(i,p,v) for i in (1,2,3) for p in ('short','numeric','reading') for v in ('female','male')}
        if set(seen)!=expected: hard.append(order+': missing/unexpected trial keys')
        for p in ('short','numeric','reading'):
            for v in ('female','male'):
                if len({seen.get((i,p,v)) for i in (1,2,3)})!=1: hard.append(order+': repeated Tamil output differs')
        for voice,frames in [('female',332),('male',324)]:
            v=r['voices'][voice]; err=v['errors']['pcm']['relative_l2']; errors[voice]=err
            if v['frames']!=frames or v['padded']!=frames or v['reference_frames']!=frames or not finite(err) or err<0: hard.append(order+': invalid PCM/frame parity '+voice)
            elif err>=PCM_LIMIT: warnings.append(order+': '+voice+' PCM exceeds or equals earlier 1e-4 target')
            f=r['fresh_synthesis'][voice]; persisted=r['persisted_wavs'][voice]
            if not digest(f['sha256']) or f['sha256']!=persisted['sha256'] or f['bytes']!=persisted['bytes'] or f['bytes']!=44+2*f['samples'] or seen.get((1,'numeric',voice))!=(f['samples'],f['sha256']): hard.append(order+': fresh/persisted/benchmark mismatch '+voice)
        signatures[order]={'english':english[0]['sha256'],'tamil':seen}
        stats[order]={'pcm_relative_l2':errors,'rtf_min':min(t['rtf'] for t in trials),'rtf_max':max(t['rtf'] for t in trials),'english_samples':[e['samples'] for e in english]}
    a,b=(signatures[o] for o in ORDERS)
    if a['english']!=b['english']: warnings.append('English cross-process/order hash differs; investigate baseline variability')
    if a['tamil']!=b['tamil']: warnings.append('Tamil cross-process/order output differs; investigate')
    return {'disposition':'BLOCK_REGRESSION' if hard else 'REVIEW_REQUIRED' if warnings else 'PRELIMINARY_PASS', 'hard_failures':hard,'review_flags':warnings,'pcm_limit':PCM_LIMIT,'orders':stats,'note':'No production approval; no audible acceptance, concurrency, other speakers/ABIs or long-duration testing.'}

def main():
    p=argparse.ArgumentParser(description=__doc__); sub=p.add_subparsers(dest='command',required=True)
    a=sub.add_parser('prepare'); [a.add_argument(n) for n in ('sherpa','ort','bundled')]
    a=sub.add_parser('compare'); [a.add_argument(n) for n in ('english_first','tamil_first','output')]
    args=p.parse_args()
    if args.command=='prepare': prepare(args.sherpa,args.ort,args.bundled);return
    r=evaluate([read_report(args.english_first),read_report(args.tamil_first)])
    with open(args.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(json.dumps(r,indent=2,allow_nan=False))
    if r['hard_failures']:raise SystemExit(3)
if __name__=='__main__':main()
