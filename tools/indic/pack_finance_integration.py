"""S: private explicit INR expressions, all R gates retained."""
import argparse,json,re
from pathlib import Path
import pack_measurement_integration as prior
g=prior.g
TEXT='மதிப்பு ₹1.25 lakh. இழப்பு -₹500. வரம்பு ₹5–₹10.'
EXPECTED='மதிப்பு ஒரு லட்சத்து இருபத்து ஐந்தாயிரம் ரூபாய். இழப்பு மைனஸ் ஐநூறு ரூபாய். வரம்பு ஐந்து ரூபாய் முதல் பத்து ரூபாய் வரை.'
NAMES=('review-female-finance.wav','review-male-finance.wav')
REJECTED=30
def overlay(dsp):
    (dsp/'TamilFinanceFrontend.kt').write_bytes((g.HERE/'pack-lifecycle-app/TamilFinanceFrontend.kt').read_bytes())
    g.replace_exact(dsp/'TamilNumberFrontend.kt',"TamilMeasurementFrontend.join(text.split(' '))","TamilFinanceFrontend.join(TamilMeasurementFrontend.join(text.split(' ')))")
    g.replace_exact(dsp/'TamilNumberFrontend.kt','val measurement=TamilMeasurementFrontend.expand', """val finance=TamilFinanceFrontend.expand(w,words.getOrNull(i+1).orEmpty())
                if(finance!=null) return@mapIndexed finance
                val measurement=TamilMeasurementFrontend.expand""")

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh S extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    target=root/'app/src/debug/java/com/riniso/qvoice';checks=target/'integrationcheck'
    overlay(target/'research/indic')
    (checks/'FinanceChecks.kt').write_bytes((g.HERE/'pack-lifecycle-app/FinanceChecks.kt').read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-finance")\n            report.put("finance",FinanceChecks.run(access,targetContext.filesDir))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4R"','versionNameSuffix = "-private32B3A4S"')
    report['private_finance']=dict(grammar='explicit INR; lakh/crore, signed INR and ascending en-dash INR ranges',files=list(NAMES),public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    cal=r.get('finance',{})
    if cal.get('text')!=TEXT or cal.get('normalized')!=EXPECTED or cal.get('closed') is not True or type(cal.get('rejected')) is not int or cal['rejected']!=REJECTED:raise ValueError('Finance corpus gate')
    planned=cal.get('planned');docs=cal.get('documents')
    if type(planned) is not int or planned!=2 or not isinstance(docs,list) or len(docs)!=2:raise ValueError('Finance document gate')
    for sid,(row,name) in enumerate(zip(docs,NAMES)):
        if row.get('file')!=name or type(row.get('sid')) is not int or row['sid']!=sid or row.get('voice_id')!='ta-in-research-'+('female','male')[sid] or row.get('rate')!=24000 or row.get('speed')!=1 or row.get('session_opens')!=1:raise ValueError('Finance voice gate')
        count=row.get('samples');segments=row.get('segments')
        if type(count) is not int or not 1<=count<=3000000 or row.get('bytes')!=44+2*count or not re.fullmatch('[0-9a-f]{64}',row.get('sha256','')) or not isinstance(segments,list) or len(segments)!=planned:raise ValueError('Finance audio metadata')
        for index,seg in enumerate(segments):
            n=seg.get('samples');pause=seg.get('pause_samples')
            if seg.get('index')!=index or type(n) is not int or type(pause) is not int or pause!=(0 if index==0 else 3600) or not pause<n<=723600:raise ValueError('Finance segment gate')
        if sum(s['samples'] for s in segments)!=count:raise ValueError('Finance sample accounting')
    if [s['pause_samples'] for s in docs[0]['segments']]!=[s['pause_samples'] for s in docs[1]['segments']]:raise ValueError('Finance segmentation parity')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    if a['finance']!=b['finance']:raise ValueError('Finance cross-process parity')
    result.update(disposition='PRIVATE_TAMIL_FINANCE_PASSED_NOT_RELEASE_APPROVAL',note='R/Q/P/O/N1 gates retained; exact finance expansion, rejection and repeatability; listening and release not approved.')
    return result

def export(adb,serial,report,output):
    r=g.read_report(report);validate(r)
    prior.prior.prior.prior.export(adb,serial,report,output,extra_documents=r['calendar']['documents']+r['measurement']['documents']+r['finance']['documents'],extra_guide=f'Calendar: {prior.prior.TEXT}\nNormalized: {prior.prior.EXPECTED}\nMeasurement: {prior.TEXT}\nNormalized: {prior.EXPECTED}\nFinance: {TEXT}\nNormalized: {EXPECTED}\n')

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
