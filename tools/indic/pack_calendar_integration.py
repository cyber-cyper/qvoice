"""Q: private explicit Gregorian date and 24-hour clock normalization, P gates retained."""
import argparse,json,re
from pathlib import Path
import pack_focus_integration as prior
g=prior.g
TEXT='தேதி 2026-12-14. நேரம் 09:05. பின்னர் நேரம் 18:30.'
EXPECTED='தேதி பதினான்கு டிசம்பர் இரண்டாயிரத்து இருபத்து ஆறு. நேரம் ஒன்பது மணி ஐந்து நிமிடம். பின்னர் நேரம் பதினெட்டு மணி முப்பது நிமிடம்.'
NAMES=('review-female-calendar.wav','review-male-calendar.wav')
REJECTED=23

def overlay(dsp):
    (dsp/'TamilCalendarFrontend.kt').write_bytes((g.HERE/'pack-lifecycle-app/TamilCalendarFrontend.kt').read_bytes())
    g.replace_exact(dsp/'TamilNumberFrontend.kt','val m=numeric.matchEntire(w)', '''// All numeric forms share the original adjacency rejection.
                require(i==0 || words[i-1].none { it.isDigit() || it=='₹' || it=='%' }) { "Separate numbers with Tamil words" }
                val calendar=TamilCalendarFrontend.expand(w,words.getOrNull(i-1).orEmpty(),words.getOrNull(i+1).orEmpty())
                if(calendar!=null) return@mapIndexed calendar
                val m=numeric.matchEntire(w)''')

def overlay_review(f):
    g.replace_exact(f,'directory:File):JSONObject','directory:File, text:String=TEXT, suffix:String="document"):JSONObject')
    g.replace_exact(f,'TamilDocumentPlan.plan(TEXT)','TamilDocumentPlan.plan(text)')
    g.replace_exact(f,'-document.wav"','-$suffix.wav"')
    g.replace_exact(f,'reader.read(selection,TEXT)','reader.read(selection,text)')
    g.replace_exact(f,'.put("text",TEXT)','.put("text",text)')

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4Q-','source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh Q extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    target=root/'app/src/debug/java/com/riniso/qvoice';checks=target/'integrationcheck'
    overlay(target/'research/indic')
    (checks/'CalendarChecks.kt').write_bytes((g.HERE/'pack-lifecycle-app/CalendarChecks.kt').read_bytes())
    overlay_review(checks/'ReviewChecks.kt')
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-calendar")\n            report.put("calendar",CalendarChecks.run(access,targetContext.filesDir))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4P"','versionNameSuffix = "-private32B3A4Q"')
    report['private_calendar']=dict(date='YYYY-MM-DD',year_min=1900,year_max=2099,clock='நேரம் HH:mm',digits='ASCII',files=list(NAMES),public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    cal=r.get('calendar',{})
    if cal.get('text')!=TEXT or cal.get('normalized')!=EXPECTED or cal.get('closed') is not True or type(cal.get('rejected')) is not int or cal['rejected']!=REJECTED:raise ValueError('Calendar corpus gate')
    planned=cal.get('planned');docs=cal.get('documents')
    if type(planned) is not int or planned!=2 or not isinstance(docs,list) or len(docs)!=2:raise ValueError('Calendar document gate')
    for sid,(row,name) in enumerate(zip(docs,NAMES)):
        if row.get('file')!=name or type(row.get('sid')) is not int or row['sid']!=sid or row.get('voice_id')!='ta-in-research-'+('female','male')[sid] or row.get('rate')!=24000 or row.get('speed')!=1 or row.get('session_opens')!=1:raise ValueError('Calendar voice gate')
        count=row.get('samples');segments=row.get('segments')
        if type(count) is not int or not 1<=count<=3000000 or row.get('bytes')!=44+2*count or not re.fullmatch('[0-9a-f]{64}',row.get('sha256','')) or not isinstance(segments,list) or len(segments)!=planned:raise ValueError('Calendar audio metadata')
        for index,seg in enumerate(segments):
            n=seg.get('samples');pause=seg.get('pause_samples')
            if seg.get('index')!=index or type(n) is not int or type(pause) is not int or pause!=(0 if index==0 else 3600) or not pause<n<=723600:raise ValueError('Calendar segment gate')
        if sum(s['samples'] for s in segments)!=count:raise ValueError('Calendar sample accounting')
    if [s['pause_samples'] for s in docs[0]['segments']]!=[s['pause_samples'] for s in docs[1]['segments']]:raise ValueError('Calendar segmentation parity')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    if a['calendar']!=b['calendar']:raise ValueError('Calendar cross-process parity')
    result.update(disposition='PRIVATE_TAMIL_CALENDAR_PASSED_NOT_RELEASE_APPROVAL',note='P/O/N1 gates retained; exact calendar expansion, rejection and repeatability; listening and release not approved.')
    return result

def export(adb,serial,report,output):
    r=g.read_report(report);validate(r)
    prior.prior.export(adb,serial,report,output,extra_documents=r['calendar']['documents'],extra_guide=f'Calendar text: {TEXT}\nNormalized: {EXPECTED}\nReview date/month pronunciation and literal 24-hour clock reading.\n')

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
