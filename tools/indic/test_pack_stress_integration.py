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
import pack_stress_integration as stress
import test_pack_buffering_integration as t_fixture
import runtime_u
class StressTests(unittest.TestCase):
    def report(self,order='english-first',pid=1):
        r=t_fixture.BufferingTests().report(order,pid);rows=[];counts=[0]
        for i,seg in enumerate(r['document']['segments']):
            pause=0 if i==0 else 3600;size=seg['samples']+pause
            rows.append(dict(index=i,speech_samples=seg['samples'],pause_samples=pause,samples=size,speech_sha256=seg['sha256'],rendered_sha256=seg['sha256'] if i==0 else 'b'*64));counts.append(counts[-1]+size)
        w=[0]+[x for i in range(6) for x in (counts[i],counts[i+1])]+[counts[-1]]*2
        tl=[dict(phase=phase,ms=i*100,written=n,played=n if i==14 else max(0,n-12000),pending=0 if i==14 else min(n,12000),underruns=0) for i,(phase,n) in enumerate(zip(stress.PHASES,w))]
        r['long_playback']=dict(rate=24000,frames=6,peak_queued=1,session_opens=1,start_written=12000,start_ms=150,focus_grants=2,focus_releases=2,cancel_inference_failures=1,closed=True,segments=rows,written=counts[-1],played=counts[-1],underruns=0,capacity_frames=24000,timeline=tl,stop=dict(frames=2,first_samples=counts[1],written=counts[1]+6000,played=130000,cancelled=True,close_ms=1,cleanup_ms=20))
        return r
    def test_compare(self):
        a,b=self.report(),self.report('java-first',2);b['long_playback']['stop']['cleanup_ms']=200
        self.assertEqual(stress.compare(a,b)['disposition'],'PRIVATE_TAMIL_LONG_PLAYBACK_PASSED_NOT_RELEASE_APPROVAL')
    def test_segment_gate(self):
        for k,v in [('speech_sha256','c'*64),('pause_samples',0),('samples',123)]:
            r=self.report();r['long_playback']['segments'][1][k]=v
            with self.assertRaises(ValueError):stress.validate(r)
    def test_cross_process_rendered_hash(self):
        a,b=self.report(),self.report('java-first',2);b['long_playback']['segments'][1]['rendered_sha256']='c'*64
        with self.assertRaises(ValueError):stress.compare(a,b)
    def test_timeline(self):
        for k,v in [('pending',1),('played',99999999),('ms',-1),('underruns',-1),('written',0)]:
            r=self.report();r['long_playback']['timeline'][2][k]=v
            with self.assertRaises(ValueError):stress.validate(r)
    def test_stop(self):
        for k,v in [('played',0),('written',1),('frames',1),('cleanup_ms',0),('cancelled',False)]:
            r=self.report();r['long_playback']['stop'][k]=v
            with self.assertRaises(ValueError):stress.validate(r)
    def test_start(self):
        r=self.report();r['long_playback']['start_ms']=99999
        with self.assertRaises(ValueError):stress.validate(r)
    def test_launcher(self):
        s=validate_bytes((stress.g.HERE/'Run-Tamil-32B3A4U.ps1').read_bytes());self.assertIn('runtime_u.py',s);self.assertIn('pack_stress_integration.py',s)
    def test_raw_report(self):
        with tempfile.TemporaryDirectory() as d:
            f=Path(d)/'runtime.txt';r=self.report();f.write_text('QVOICE_INTEGRATION_COMPLETED\n'+json.dumps(r,ensure_ascii=False),encoding='utf8');self.assertEqual(runtime_u.validate(stress.g.HERE.parents[1],f,'english-first'),r)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4U-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
                result=stress.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4U',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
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
            self.assertIn('LongPlaybackChecks.run(access,targetContext)',(checks/'RuntimeInstrumentation.kt').read_text())
            self.assertIn('startMs=now()',(checks/'PlaybackDrain.kt').read_text())
            self.assertEqual(result['private_long_playback']['segments'],6)
