"""W: private versioned pronunciation dictionary; all V1 gates retained."""
import argparse,json,re
from pathlib import Path
import pack_abbreviation_integration as prior
import pack_review_integration as review
import pack_calendar_integration as calendar
import pack_measurement_integration as measurement
import pack_finance_integration as finance
g=prior.g
TEXT='Budget அறிக்கை வந்தது. Bank Meeting நடந்தது. Mobile தகவல் வந்தது.'
EXPECTED='பட்ஜெட் அறிக்கை வந்தது. பேங்க் மீட்டிங் நடந்தது. மொபைல் தகவல் வந்தது.'
NAMES=('review-female-pronunciation.wav','review-male-pronunciation.wav')
REJECTED=20
def overlay(dsp):
    (dsp/'TamilPronunciationFrontend.kt').write_bytes((g.HERE/'pack-lifecycle-app/TamilPronunciationFrontend.kt').read_bytes())
    g.replace_exact(dsp/'TamilNumberFrontend.kt', 'TamilAbbreviationFrontend.expand(w)', 'TamilPronunciationFrontend.expand(w)')

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith('source-32B3A4W-'):raise ValueError('Fresh W extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    target=root/'app/src/debug/java/com/riniso/qvoice';checks=target/'integrationcheck'
    overlay(target/'research/indic')
    (checks/'PronunciationChecks.kt').write_bytes((g.HERE/'pack-lifecycle-app/PronunciationChecks.kt').read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-pronunciation")\n            report.put("pronunciation",PronunciationChecks.run(access,targetContext.filesDir))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4V1"','versionNameSuffix = "-private32B3A4W"')
    report['private_pronunciation']=dict(grammar='validated case-sensitive standalone dictionary',dictionary_count=20,dictionary_revision=1,files=list(NAMES),public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    cal=r.get('pronunciation',{})
    if cal.get('text')!=TEXT or cal.get('normalized')!=EXPECTED or cal.get('closed') is not True or type(cal.get('rejected')) is not int or cal['rejected']!=REJECTED or type(cal.get('dictionary_count')) is not int or cal['dictionary_count']!=20 or type(cal.get('dictionary_revision')) is not int or cal['dictionary_revision']!=1:raise ValueError('Pronunciation corpus gate')
    planned=cal.get('planned');docs=cal.get('documents')
    if type(planned) is not int or planned!=1 or not isinstance(docs,list) or len(docs)!=2:raise ValueError('Pronunciation document gate')
    for sid,(row,name) in enumerate(zip(docs,NAMES)):
        if row.get('file')!=name or type(row.get('sid')) is not int or row['sid']!=sid or row.get('voice_id')!='ta-in-research-'+('female','male')[sid] or row.get('rate')!=24000 or row.get('speed')!=1 or row.get('session_opens')!=1:raise ValueError('Pronunciation voice gate')
        count=row.get('samples');segments=row.get('segments')
        if type(count) is not int or not 1<=count<=3000000 or row.get('bytes')!=44+2*count or not re.fullmatch('[0-9a-f]{64}',row.get('sha256','')) or not isinstance(segments,list) or len(segments)!=planned:raise ValueError('Pronunciation audio metadata')
        for index,seg in enumerate(segments):
            n=seg.get('samples');pause=seg.get('pause_samples')
            if seg.get('index')!=index or type(n) is not int or type(pause) is not int or pause!=(0 if index==0 else 3600) or not pause<n<=723600:raise ValueError('Pronunciation segment gate')
        if sum(s['samples'] for s in segments)!=count:raise ValueError('Pronunciation sample accounting')
    if [s['pause_samples'] for s in docs[0]['segments']]!=[s['pause_samples'] for s in docs[1]['segments']]:raise ValueError('Pronunciation segmentation parity')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    if a['pronunciation']!=b['pronunciation']:raise ValueError('Pronunciation cross-process parity')
    result.update(disposition='PRIVATE_TAMIL_PRONUNCIATION_DICTIONARY_PASSED_NOT_RELEASE_APPROVAL',note='All V1 gates retained; exact pronunciation expansion, rejection and repeatability; listening and release not approved.')
    return result


def export(adb,serial,report,output):
    r=g.read_report(report);validate(r)
    categories=[('calendar',calendar),('measurement',measurement),('finance',finance),('abbreviation',prior),('pronunciation',None)]
    extra=[row for key,_ in categories for row in r[key]['documents']]
    guide="\n".join(f"{key}: {mod.TEXT if mod else TEXT}\nNormalized: {mod.EXPECTED if mod else EXPECTED}" for key,mod in categories)
    review.export(adb,serial,report,output,extra_documents=extra,extra_guide=guide)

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
