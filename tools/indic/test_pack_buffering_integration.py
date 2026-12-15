import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_review_integration as stream
import pack_focus_integration as focus
import pack_finance_integration as q
import pack_measurement_integration as measurement
import test_pack_measurement_integration as measurement_fixture
import pack_calendar_integration as calendar
import test_pack_calendar_integration as calendar_fixture
import test_pack_focus_integration as focus_fixture
import test_pack_review_integration as review_fixture
import test_pack_playback_integration as prevplay
import json,io,wave
from types import SimpleNamespace
import test_pack_stream_integration as prevn
import pack_routing_integration as i
import test_pack_transition_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

import pack_buffering_integration as tbuf
import test_pack_finance_integration as finance_fixture
import runtime_t
class BufferingTests(unittest.TestCase):
    def report(self,order='english-first',pid=1):
        r=finance_fixture.FinanceTests().report(order,pid);t=r['transitions'];st=r['stream'];p=r['playback']
        t['segments'][0].update(speech_samples=20000,rendered_samples=20000)
        t['speech_samples']=22000;t['rendered_samples']=27040
        st['samples']=27040;st['stop_samples']=20000;st['segments'][0]['samples']=20000
        p['written']=p['played']=27040;p['segments'][0]['samples']=20000
        p['buffering']=dict(requested_prefill=12000,start_written=12000,capacity_frames=24000,timeline=[dict(phase=phase,ms=i*100,played=27040 if i==8 else 0,written=w,underruns=0) for i,(phase,w) in enumerate(zip(tbuf.PHASES,(0,0,20000,20000,22440,22440,27040,27040,27040)))])
        return r
    def test_compare_different_diagnostic_counts(self):
        a,b=self.report(),self.report('java-first',2);b['playback']['underruns']=1;b['playback']['buffering']['timeline'][-1]['underruns']=1
        self.assertEqual(tbuf.compare(a,b)['disposition'],'PRIVATE_TAMIL_BUFFERING_PASSED_NOT_RELEASE_APPROVAL')
    def test_bad_prefill(self):
        for k,v in [('requested_prefill',0),('start_written',11999),('capacity_frames',11999),('capacity_frames',True)]:
            r=self.report();r['playback']['buffering'][k]=v
            with self.assertRaises(ValueError):tbuf.validate(r)
    def test_bad_timeline(self):
        for k,v in [('phase','wrong'),('ms',-1),('played',20001),('written',20001),('underruns',-1),('ms',True)]:
            r=self.report();r['playback']['buffering']['timeline'][2][k]=v
            with self.assertRaises(ValueError):tbuf.validate(r)
    def test_count_regression(self):
        r=self.report();r['playback']['buffering']['timeline'][3]['underruns']=2
        with self.assertRaises(ValueError):tbuf.validate(r)
    def test_final_parity(self):
        r=self.report();r['playback']['buffering']['timeline'][-1]['played']=27039
        with self.assertRaises(ValueError):tbuf.validate(r)
    def test_prior_gate(self):
        r=self.report();r['finance']['rejected']=29
        with self.assertRaises(ValueError):tbuf.validate(r)
    def test_raw_report(self):
        with tempfile.TemporaryDirectory() as d:
            f=Path(d)/'runtime.txt';r=self.report();f.write_text('QVOICE_INTEGRATION_COMPLETED\n'+json.dumps(r,ensure_ascii=False),encoding='utf8')
            self.assertEqual(runtime_t.validate(tbuf.g.HERE.parents[1],f,'english-first'),r)
    def test_launcher(self):
        s=validate_bytes((tbuf.g.HERE/'Run-Tamil-32B3A4T.ps1').read_bytes())
        for x in ('pack_buffering_integration.py','runtime_t.py','private_apk_install.py','pack_transfer_recoverable.py',"-cne 'RUN'",'versionCode=\'2\''):
            self.assertIn(x,s)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4T-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
                result=tbuf.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4T',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertTrue((checks/'DocumentChecks.kt').is_file());self.assertIn('DocumentChecks.run(access, targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertEqual(result['private_document']['segment_limit'],80);self.assertEqual(result['private_document_session']['max_native_session_opens'],1);self.assertIn('activeEngine', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('withDocumentSession', (checks/'PrivateDocumentReader.kt').read_text())

            self.assertIn('TransitionChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'DocumentTransitions.kt').is_file());self.assertEqual(result['private_transitions']['continuation_pause_samples'],1440)

            self.assertIn('StreamChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'BoundedDocumentStream.kt').is_file());self.assertEqual(result['private_stream']['max_queued_frames'],1)

            self.assertIn('FocusPlaybackChecks.run(access,targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'PlaybackDrain.kt').is_file());self.assertEqual(result['private_playback']['max_write_samples'],2048)

            self.assertIn('ReviewChecks.run(access,targetContext.filesDir)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'ReviewWaveWriter.kt').is_file());self.assertIn('writeBytes(wav)',(checks/'SpeedChecks.kt').read_text());self.assertEqual(result['private_review']['files'],list(stream.SPEED_NAMES+stream.DOC_NAMES))
            self.assertTrue((checks/'PlaybackFocus.kt').is_file());self.assertTrue((checks/'AndroidSpeechFocus.kt').is_file());self.assertTrue((checks/'FocusPlaybackChecks.kt').is_file());self.assertFalse(result['private_focus']['delayed_focus'])
            self.assertIn('CalendarChecks.run(access,targetContext.filesDir)',(checks/'RuntimeInstrumentation.kt').read_text())
            dsp=checks.parent/'research/indic';self.assertIn('TamilCalendarFrontend.expand',(dsp/'TamilNumberFrontend.kt').read_text());self.assertTrue((dsp/'TamilCalendarFrontend.kt').is_file());self.assertIn('suffix:String="document"',(checks/'ReviewChecks.kt').read_text());self.assertEqual(result['private_calendar']['files'],list(calendar.NAMES));self.assertEqual(result['private_measurement']['files'],list(measurement.NAMES));self.assertTrue((dsp/'TamilFinanceFrontend.kt').is_file());self.assertIn('FinanceChecks.run(access,targetContext.filesDir)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertIn('TamilFinanceFrontend.join',(dsp/'TamilNumberFrontend.kt').read_text());self.assertEqual(result['private_finance']['files'],list(q.NAMES))

            self.assertEqual(result['private_buffering']['prefill_samples'],12000)
            self.assertIn('prefillSamples=12000',(checks/'FocusPlaybackChecks.kt').read_text())
            self.assertIn('bufferSizeInFrames',(checks/'AndroidDocumentPlayback.kt').read_text())
