import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_review_integration as stream
import pack_focus_integration as focus
import pack_pronunciation_integration as q
import pack_abbreviation_integration as abbreviation
import test_pack_abbreviation_integration as v_fixture
import pack_finance_integration as finance
import test_pack_stress_integration as stress_fixture
import runtime_w
import pack_measurement_integration as measurement
import test_pack_measurement_integration as measurement_fixture
import pack_calendar_integration as calendar
import test_pack_calendar_integration as calendar_fixture
import test_pack_focus_integration as focus_fixture
import test_pack_review_integration as review_fixture
import test_pack_playback_integration as prevplay
import json,io,wave,os
from types import SimpleNamespace
import test_pack_stream_integration as prevn
import pack_routing_integration as i
import test_pack_transition_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

class PronunciationTests(unittest.TestCase):
    def report(self,order='english-first',pid=1):
        r=v_fixture.AbbreviationTests().report(order,pid)
        docs=[]
        for sid,name in enumerate(q.NAMES):
            docs.append(dict(file=name,sid=sid,voice_id='ta-in-research-'+('female','male')[sid],speed=1,rate=24000,samples=6000,bytes=12044,sha256='a'*64,segments=[dict(index=0,samples=6000,pause_samples=0)],session_opens=1))
        r['pronunciation']=dict(text=q.TEXT,normalized=q.EXPECTED,documents=docs,closed=True,planned=1,rejected=q.REJECTED,dictionary_count=20,dictionary_revision=1)
        return r
    def test_compare(self):
        a,b=self.report(),self.report('java-first',2)
        self.assertEqual(q.compare(a,b)['disposition'],'PRIVATE_TAMIL_PRONUNCIATION_DICTIONARY_PASSED_NOT_RELEASE_APPROVAL')
        b['pronunciation']['documents'][0]['sha256']='b'*64
        with self.assertRaises(ValueError):q.compare(a,b)
    def test_invalid_corpus(self):
        for k,v in [('text','bad'),('normalized','bad'),('closed',False),('rejected',23),('planned',3),('dictionary_count',11),('dictionary_revision',2)]:
            r=self.report();r['pronunciation'][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):q.validate(r)
    def test_invalid_rows(self):
        for k,v in [('file','../bad.wav'),('samples',3000001),('bytes',1),('session_opens',2),('sid',True),('voice_id','bad'),('sha256','x')]:
            r=self.report();r['pronunciation']['documents'][0][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):q.validate(r)
    def test_bad_pause(self):
        r=self.report();r['pronunciation']['documents'][0]['segments'][0]['pause_samples']=1440
        with self.assertRaises(ValueError):q.validate(r)
    def test_prior_gate(self):
        r=self.report();r['playback']['focus']['granted']=1
        with self.assertRaises(ValueError):q.validate(r)
        r=self.report();r['calendar']['rejected']=0
        with self.assertRaises(ValueError):q.validate(r)
    def test_launcher(self):
        s=validate_bytes((q.g.HERE/'Run-Tamil-32B3A4W.ps1').read_bytes());self.assertIn('pack_pronunciation_integration.py',s);self.assertIn('20% track gain',s);self.assertIn('pack_transfer_recoverable.py',s);self.assertIn('private_apk_install.py',s)
    def test_v1_launcher(self):
        s=validate_bytes((q.g.HERE/'Run-Tamil-32B3A4W.ps1').read_bytes());self.assertIn('QVoice-slice32B3A4W-src.zip',s);self.assertIn('source-32B3A4W-$stamp',s);self.assertIn('runtime_w.py',s)
    def test_calendar_pair_real_verifier(self):
        from test_pack_wav_export import fixture
        b=fixture(3000);rows=[dict(file=n,bytes=len(b),samples=6000,sha256=hashlib.sha256(b).hexdigest()) for n in q.NAMES]
        def runner(cmd,**kw):
            self.assertEqual(cmd[-2:],['files/'+n for n in q.NAMES]);return SimpleNamespace(stdout=b+b)
        self.assertEqual(stream.wav.collect_pair('adb','SERIAL',rows,runner=runner,names=q.NAMES,max_samples=3000000),dict.fromkeys(q.NAMES,b))
    def test_extended_export(self):
        r=self.report()
        def fake_pair(adb,serial,rows,**kw):
            files={}
            for row in rows:
                b=io.BytesIO()
                with wave.open(b,'wb') as w:
                    w.setnchannels(1);w.setsampwidth(2);w.setframerate(24000)
                    if 'segments' in row:
                        for seg in row['segments']:w.writeframes(b'\x00\x00'*seg['pause_samples']+b'\x01\x00'*(seg['samples']-seg['pause_samples']))
                    else:w.writeframes(b'\x01\x00'*row['samples'])
                files[row['file']]=b.getvalue()
            return files
        with tempfile.TemporaryDirectory() as td:
            path=Path(td)/'export.zip'
            with patch.object(q.g,'read_report',return_value=r),patch.object(stream.wav,'collect_pair',side_effect=fake_pair) as collect:q.export('adb','SERIAL','report',path)
            self.assertEqual(collect.call_count,9)
            with zipfile.ZipFile(path) as z:
                self.assertEqual(set(z.namelist()),set(stream.wav.NAMES+stream.SPEED_NAMES+stream.DOC_NAMES+calendar.NAMES+measurement.NAMES+finance.NAMES+abbreviation.NAMES+q.NAMES+('report.json','LISTENING-GUIDE.txt')));self.assertIsNone(z.testzip());self.assertIn(q.TEXT,z.read('LISTENING-GUIDE.txt').decode());self.assertIn('pronunciation: '+q.TEXT+'\nNormalized: '+q.EXPECTED,z.read('LISTENING-GUIDE.txt').decode())
            path.unlink()
            def fail_last(adb,serial,rows,**kw):
                if rows[0]['file']==q.NAMES[0]:raise ValueError('bad calendar hash')
                return fake_pair(adb,serial,rows,**kw)
            with patch.object(q.g,'read_report',return_value=r),patch.object(stream.wav,'collect_pair',side_effect=fail_last):
                with self.assertRaises(ValueError):q.export('adb','SERIAL','report',path)
            self.assertFalse(path.exists())
    def test_raw_report(self):
        with tempfile.TemporaryDirectory() as d:
            f=Path(d)/'runtime.txt';r=self.report()
            f.write_text('QVOICE_INTEGRATION_COMPLETED\n'+json.dumps(r,ensure_ascii=False),encoding='utf8')
            self.assertEqual(runtime_w.validate(q.g.HERE.parents[1],f,'english-first'),r)
    def test_prior_u_gate(self):
        r=self.report();r['long_playback']['stop']['written']=1
        with self.assertRaises(ValueError):q.validate(r)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4W-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
            for rel in ('build.gradle.kts','src/main/AndroidManifest.xml','src/debug/res/xml/shortcuts.xml','src/debug/res/values/strings.xml'):
                f=app/rel;f.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(orig/rel,f)
            bundled=base/'bundled';(bundled/'kitten-nano-en').mkdir(parents=True)
            for n in shared.VOICE:(bundled/'kitten-nano-en'/n).write_bytes(b'voice')
            (bundled/'espeak-ng-data.zip').write_bytes(b'espeak');s=base/'s.aar';s.write_bytes(b'sherpa');o=base/'o.zip'
            with zipfile.ZipFile(o,'w') as z:
                for n in shared.CORE_MEMBERS:z.writestr(n,b'core')
                z.writestr('classes.jar',b'java')
            snap=base/'snapshot';(snap/'onnx').mkdir(parents=True);graphs={n:hashlib.sha256(n.encode()).hexdigest() for n in t.GRAPHS}
            for n in graphs:(snap/'onnx'/n).write_bytes(n.encode())
            sizes={n:len(n.encode()) for n in graphs}
            gate={'expected':{k:v for k,v in g.reference()['native_hashes'].items() if 'androidx' not in k}}
            with patch.object(packaging,'expected_libraries',return_value=gate),patch.object(shared,'check_english'),patch.object(packaging,'SHERPA_SHA',hashlib.sha256(b'sherpa').hexdigest()),patch.object(t,'verify'),patch.object(t,'GRAPHS',graphs),patch.object(p,'SIZES',sizes):
                result=q.stage(root,s,o,bundled,snap)
            self.assertIn('versionNameSuffix = "-private32B3A4W"',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertTrue((checks/'DocumentChecks.kt').is_file());self.assertIn('DocumentChecks.run(access, targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertEqual(result['private_document']['segment_limit'],80);self.assertEqual(result['private_document_session']['max_native_session_opens'],1);self.assertIn('activeEngine', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('withDocumentSession', (checks/'PrivateDocumentReader.kt').read_text())

            self.assertIn('TransitionChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'DocumentTransitions.kt').is_file());self.assertEqual(result['private_transitions']['continuation_pause_samples'],1440)

            self.assertIn('StreamChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'BoundedDocumentStream.kt').is_file());self.assertEqual(result['private_stream']['max_queued_frames'],1)

            self.assertIn('FocusPlaybackChecks.run(access,targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'PlaybackDrain.kt').is_file());self.assertEqual(result['private_playback']['max_write_samples'],2048)

            self.assertIn('ReviewChecks.run(access,targetContext.filesDir)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'ReviewWaveWriter.kt').is_file());self.assertIn('writeBytes(wav)',(checks/'SpeedChecks.kt').read_text());self.assertEqual(result['private_review']['files'],list(stream.SPEED_NAMES+stream.DOC_NAMES))
            self.assertTrue((checks/'PlaybackFocus.kt').is_file());self.assertTrue((checks/'AndroidSpeechFocus.kt').is_file());self.assertTrue((checks/'FocusPlaybackChecks.kt').is_file());self.assertFalse(result['private_focus']['delayed_focus'])
            self.assertIn('CalendarChecks.run(access,targetContext.filesDir)',(checks/'RuntimeInstrumentation.kt').read_text())
            dsp=checks.parent/'research/indic';self.assertIn('TamilCalendarFrontend.expand',(dsp/'TamilNumberFrontend.kt').read_text());self.assertTrue((dsp/'TamilCalendarFrontend.kt').is_file());self.assertIn('suffix:String="document"',(checks/'ReviewChecks.kt').read_text());self.assertEqual(result['private_calendar']['files'],list(calendar.NAMES));self.assertEqual(result['private_measurement']['files'],list(measurement.NAMES));self.assertTrue((dsp/'TamilFinanceFrontend.kt').is_file());self.assertIn('FinanceChecks.run(access,targetContext.filesDir)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertIn('TamilFinanceFrontend.join',(dsp/'TamilNumberFrontend.kt').read_text());self.assertEqual(result['private_finance']['files'],list(finance.NAMES))

            self.assertEqual(result['private_buffering']['prefill_samples'],12000)
            self.assertIn('prefillSamples=12000',(checks/'FocusPlaybackChecks.kt').read_text())
            self.assertIn('bufferSizeInFrames',(checks/'AndroidDocumentPlayback.kt').read_text())
            self.assertIn('LongPlaybackChecks.run(access,targetContext)',(checks/'RuntimeInstrumentation.kt').read_text())
            self.assertIn('startMs=now()',(checks/'PlaybackDrain.kt').read_text())
            self.assertEqual(result['private_long_playback']['segments'],6)
            instrumentation=(checks/'RuntimeInstrumentation.kt').read_text(encoding='utf-8')
            expected=['report.put("phase","private-pronunciation")','report.put("pronunciation",PronunciationChecks.run(access,targetContext.filesDir))','report.put("catalogue_unchanged",true)']
            lines=[line.strip() for line in instrumentation.splitlines()]
            index=lines.index(expected[0])
            self.assertEqual(lines[index:index+3],expected)
            self.assertNotIn(r'\n            report.put',instrumentation)
            destination=os.environ.get('QVOICE_STAGE_SYNTAX_EXPORT')
            if destination:
                shutil.copytree(app/'src/debug/java',Path(destination),dirs_exist_ok=False)
            self.assertIn('TamilPronunciationFrontend.expand(w)',(dsp/'TamilNumberFrontend.kt').read_text())
            self.assertTrue((dsp/'TamilPronunciationFrontend.kt').is_file())
            self.assertEqual(result['private_pronunciation']['files'],list(q.NAMES))
            self.assertEqual(result['private_pronunciation']['dictionary_count'],20)
