"""R: private explicit measurements, all Q gates retained."""
import argparse,json,re
from pathlib import Path
import pack_calendar_integration as prior
g=prior.g
TEXT='தூரம் 12.5 km. எடை 3 kg. வெப்பநிலை -5 °C.'
EXPECTED='தூரம் பன்னிரண்டு புள்ளி ஐந்து கிலோமீட்டர். எடை மூன்று கிலோகிராம். வெப்பநிலை மைனஸ் ஐந்து டிகிரி செல்சியஸ்.'
NAMES=('review-female-measurement.wav','review-male-measurement.wav')
REJECTED=30
UNITS=('km','m','cm','mm','kg','g','mg','t','L','mL','m²','ft²','ha','acre','°C','°F')

def overlay(dsp):
    (dsp/'TamilMeasurementFrontend.kt').write_bytes((g.HERE/'pack-lifecycle-app/TamilMeasurementFrontend.kt').read_bytes())
    g.replace_exact(dsp/'TamilNumberFrontend.kt',"val words=text.split(' ')","val words=TamilMeasurementFrontend.join(text.split(' '))")
    g.replace_exact(dsp/'TamilNumberFrontend.kt','val calendar=TamilCalendarFrontend.expand', '''val measurement=TamilMeasurementFrontend.expand(w,words.getOrNull(i+1).orEmpty())
                if(measurement!=null) return@mapIndexed measurement
                val calendar=TamilCalendarFrontend.expand''')

def stage(root,sherpa,ort,bundled,snapshot):
    root=Path(root).resolve()
    if not root.parent.name.startswith(('source-32B3A4R-','source-32B3A4S-','source-32B3A4T-','source-32B3A4U-','source-32B3A4V-','source-32B3A4W-')):raise ValueError('Fresh R extraction required')
    report=prior.stage(root,sherpa,ort,bundled,snapshot)
    target=root/'app/src/debug/java/com/riniso/qvoice';checks=target/'integrationcheck'
    overlay(target/'research/indic')
    (checks/'MeasurementChecks.kt').write_bytes((g.HERE/'pack-lifecycle-app/MeasurementChecks.kt').read_bytes())
    g.replace_exact(checks/'RuntimeInstrumentation.kt','report.put("catalogue_unchanged",true)','report.put("phase","private-measurement")\n            report.put("measurement",MeasurementChecks.run(access,targetContext.filesDir))\n            report.put("catalogue_unchanged",true)')
    g.replace_exact(root/'app/build.gradle.kts','versionNameSuffix = "-private32B3A4Q"','versionNameSuffix = "-private32B3A4R"')
    report['private_measurement']=dict(units=list(UNITS),separator='space',negative_temperature_only=True,files=list(NAMES),public_enabled=False)
    return report

def validate(r):
    prior.validate(r)
    cal=r.get('measurement',{})
    if cal.get('text')!=TEXT or cal.get('normalized')!=EXPECTED or cal.get('closed') is not True or type(cal.get('rejected')) is not int or cal['rejected']!=REJECTED or type(cal.get('unit_count')) is not int or cal['unit_count']!=len(UNITS):raise ValueError('Measurement corpus gate')
    planned=cal.get('planned');docs=cal.get('documents')
    if type(planned) is not int or planned!=2 or not isinstance(docs,list) or len(docs)!=2:raise ValueError('Measurement document gate')
    for sid,(row,name) in enumerate(zip(docs,NAMES)):
        if row.get('file')!=name or type(row.get('sid')) is not int or row['sid']!=sid or row.get('voice_id')!='ta-in-research-'+('female','male')[sid] or row.get('rate')!=24000 or row.get('speed')!=1 or row.get('session_opens')!=1:raise ValueError('Measurement voice gate')
        count=row.get('samples');segments=row.get('segments')
        if type(count) is not int or not 1<=count<=3000000 or row.get('bytes')!=44+2*count or not re.fullmatch('[0-9a-f]{64}',row.get('sha256','')) or not isinstance(segments,list) or len(segments)!=planned:raise ValueError('Measurement audio metadata')
        for index,seg in enumerate(segments):
            n=seg.get('samples');pause=seg.get('pause_samples')
            if seg.get('index')!=index or type(n) is not int or type(pause) is not int or pause!=(0 if index==0 else 3600) or not pause<n<=723600:raise ValueError('Measurement segment gate')
        if sum(s['samples'] for s in segments)!=count:raise ValueError('Measurement sample accounting')
    if [s['pause_samples'] for s in docs[0]['segments']]!=[s['pause_samples'] for s in docs[1]['segments']]:raise ValueError('Measurement segmentation parity')

def compare(a,b):
    for r in (a,b):validate(r)
    result=prior.compare(a,b)
    if a['measurement']!=b['measurement']:raise ValueError('Measurement cross-process parity')
    result.update(disposition='PRIVATE_TAMIL_MEASUREMENT_PASSED_NOT_RELEASE_APPROVAL',note='Q/P/O/N1 gates retained; exact measurement expansion, rejection and repeatability; listening and release not approved.')
    return result

def export(adb,serial,report,output):
    r=g.read_report(report);validate(r)
    prior.prior.prior.export(adb,serial,report,output,extra_documents=r['calendar']['documents']+r['measurement']['documents'],extra_guide=f'Calendar text: {prior.TEXT}\nNormalized: {prior.EXPECTED}\nMeasurement text: {TEXT}\nNormalized: {EXPECTED}\nReview unit and signed temperature pronunciation.\n')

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
