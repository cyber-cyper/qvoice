"""O: private review WAV export, all N1 playback gates retained."""
import argparse,hashlib,io,json,re,zipfile,wave
from pathlib import Path
import pack_playback_integration as prior
import pack_wav_export as wav
from adb_reconnect import DeviceReadyRunner
g=prior.g
TEXT='தமிழ் மொழி இனிமையான மொழி. இன்று பள்ளியில் மாணவர்கள் புத்தகம் படித்தனர். விலை ₹12,345.50. தள்ளுபடி 5.25%. மேலும் 2026 ஆம் ஆண்டு புதிய திட்டம் தொடங்கியது. மக்கள் ஒன்றாக இணைந்து செயல்பட்டனர்.'
SPEED_NAMES=tuple(f'review-{v}-{s}.wav' for v in ('female','male') for s in ('075','150'))
DOC_NAMES=('review-female-document.wav','review-male-document.wav')

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4O-','source-32B3A4P-','source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh O extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    checks=root/'app/src/debug/java/com/riniso/qvoice/integrationcheck'
    for name in ('ReviewWaveWriter.kt','ReviewChecks.kt'):
        (checks/name).write_bytes((g.HERE/'pack-lifecycle-app'/name).read_bytes())
    g.replace_exact(checks/'SpeedChecks.kt','baseline: JSONObject): JSONObject','baseline: JSONObject, directory: java.io.File): JSONObject')
    g.replace_exact(checks/'SpeedChecks.kt','rows.put(JSONObject().put("sid",v.speaker)','val file=ReviewChecks.speedFile(v.speaker,speed)\n                    val wav=ResearchSynthesis.wav(pcm)\n                    java.io.File(directory,file).writeBytes(wav)\n                    rows.put(JSONObject().put("file",file).put("bytes",wav.size).put("sid",v.speaker)')
    g.replace_exact(checks/'RuntimeInstrumentation.kt','SpeedChecks.run(access, report.getJSONObject("tamil_adapter"))','SpeedChecks.run(access, report.getJSONObject("tamil_adapter"), targetContext.filesDir)')
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-review")\n            report.put("review",ReviewChecks.run(access,targetContext.filesDir))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4N1"','versionNameSuffix = "-private32B3A4O"')
    report['private_review']=dict(files=list(SPEED_NAMES+DOC_NAMES),max_document_samples=3000000,public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    for x,n in zip(r['speed_control']['trials'],SPEED_NAMES):
        if x.get('file')!=n or x.get('bytes')!=44+2*x['samples']:raise ValueError('Review speed identity')
    rev=r.get('review',{})
    if rev.get('text')!=TEXT or not isinstance(rev.get('normalized'),str) or not rev['normalized'] or len(rev['normalized'])>8000 or rev.get('closed') is not True:raise ValueError('Review corpus identity')
    rows=rev.get('documents',[])
    if not isinstance(rows,list) or len(rows)!=2:raise ValueError('Review document count')
    for sid,(x,name) in enumerate(zip(rows,DOC_NAMES)):
        if x.get('file')!=name or x.get('sid')!=sid or x.get('voice_id')!=f'ta-in-research-{("female","male")[sid]}' or x.get('rate')!=24000 or x.get('speed')!=1 or x.get('session_opens')!=1:raise ValueError('Review document identity')
        count=x.get('samples');h=x.get('sha256','')
        if type(count) is not int or not 1<=count<=3000000 or x.get('bytes')!=44+2*count or not re.fullmatch('[0-9a-f]{64}',h):raise ValueError('Review document metadata')
        seg=x.get('segments',[])
        if not isinstance(seg,list) or not 2<=len(seg)<=120:raise ValueError('Review segment count')
        for i,s in enumerate(seg):
            if s.get('index')!=i or type(s.get('samples')) is not int or not 1<=s['samples']<=723600 or s.get('pause_samples') not in ((0,) if i==0 else (1440,3600)) or s['samples']<=s['pause_samples']:raise ValueError('Review segment metadata')
        if sum(s['samples'] for s in seg)!=count:raise ValueError('Review sample accounting')
    if len(rows[0]['segments'])!=len(rows[1]['segments']):raise ValueError('Review segmentation parity')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    if a['review']!=b['review']:raise ValueError('Review cross-process parity')
    result.update(disposition='PRIVATE_TAMIL_REVIEW_EXPORT_PASSED_NOT_RELEASE_APPROVAL',note='N1 gates retained. Review metadata and deterministic document audio; WAV files separately verified by export. No listening or release approval.')
    return result

def export(adb,serial,report,output,*,extra_documents=(),extra_guide=""):
    r=g.read_report(report);validate(r)
    rows=[x for x in r['tamil_adapter']['trials'] if x['round']==2]+r['speed_control']['trials']+r['review']['documents']+list(extra_documents)
    files={}
    for i in range(0,len(rows),2):
        pair=rows[i:i+2]
        files.update(wav.collect_pair(adb,serial,pair,runner=DeviceReadyRunner(adb,serial),names=tuple(x['file'] for x in pair),max_samples=3000000 if i>=6 else 720000))
    # Verify document pause prefixes and non-silent speech in each segment.
    for row in r['review']['documents']+list(extra_documents):
        with wave.open(io.BytesIO(files[row['file']]),'rb') as w:
            for seg in row['segments']:
                data=w.readframes(seg['samples']);p=2*seg['pause_samples']
                if len(data)!=2*seg['samples'] or any(data[:p]) or not any(data[p:]):raise ValueError('Review document PCM gate')
    # Output only after every member has passed; same ten report files as N1.
    with zipfile.ZipFile(output,'x',zipfile.ZIP_DEFLATED) as z:
        z.writestr('report.json',json.dumps(r,ensure_ascii=False,indent=2,allow_nan=False))
        z.writestr('LISTENING-GUIDE.txt',f'Baseline/speed text: விலை ₹12,345.50. தள்ளுபடி 5.25%.\nDocument text: {TEXT}\nNormalized: {r["review"]["normalized"]}\nScore pronunciation, intelligibility, naturalness, pauses and artifacts (1–5). No date/time syntax is used in the baseline fixture.\n'+extra_guide)
        for name,data in files.items():z.writestr(name,data)
    print('VERIFIED_PRIVATE_REVIEW_WAV_EXPORT',flush=True)

def main():
    cli=argparse.ArgumentParser(description=__doc__);sub=cli.add_subparsers(dest='cmd',required=True)
    for cmd,args in [('stage',('root','sherpa','ort','bundled','snapshot','output')),('check-apk',('apk','output')),('compare',('english_first','java_first','output')),('export',('adb','serial','report','output'))]:
        s=sub.add_parser(cmd)
        for a in args:s.add_argument(a)
    a=cli.parse_args()
    if a.cmd=='export':export(a.adb,a.serial,a.report,a.output);return
    if a.cmd=='stage':r=stage(a.root,a.sherpa,a.ort,a.bundled,a.snapshot)
    elif a.cmd=='check-apk':r=g.check_apk(a.apk);r['disposition']='PRIVATE_OFFLINE_PACK_DEVICE_TEST_REQUIRED'
    else:r=compare(g.read_report(a.english_first),g.read_report(a.java_first))
    with open(a.output,'x',encoding='utf-8') as f:json.dump(r,f,indent=2,allow_nan=False)
    print(r['disposition']);print(a.output)
if __name__=='__main__':main()
