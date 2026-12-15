import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_review_integration as stream
import pack_focus_integration as focus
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

class FocusTests(unittest.TestCase):
    def report(self,order='english-first',pid=1):
        r=review_fixture.ReviewTests().report(order,pid);r['playback']['focus']=dict(focus.FOCUS);return r
    def test_compare(self):
        a,b=self.report(),self.report('java-first',2)
        self.assertEqual(focus.compare(a,b)['disposition'],'PRIVATE_TAMIL_FOCUS_PASSED_NOT_RELEASE_APPROVAL')
    def test_bad_focus(self):
        for k,v in [('granted',1),('abandoned',0),('granted',2.0),('stop_reason','FOCUS_LOSS'),('policy','resume')]:
            r=self.report();r['playback']['focus'][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):focus.validate(r)
    def test_missing_focus(self):
        r=self.report();del r['playback']['focus']
        with self.assertRaises(ValueError):focus.validate(r)
    def test_prior_gate(self):
        r=self.report();r['review']['closed']=False
        with self.assertRaises(ValueError):focus.validate(r)
    def test_launcher(self):
        s=validate_bytes((focus.g.HERE/'Run-Tamil-32B3A4P.ps1').read_bytes());self.assertIn('pack_focus_integration.py',s);self.assertIn('20% track gain',s);self.assertIn('pack_transfer_recoverable.py',s);self.assertIn('private_apk_install.py',s)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4P-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
                result=focus.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4P',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertTrue((checks/'DocumentChecks.kt').is_file());self.assertIn('DocumentChecks.run(access, targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertEqual(result['private_document']['segment_limit'],80);self.assertEqual(result['private_document_session']['max_native_session_opens'],1);self.assertIn('activeEngine', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('withDocumentSession', (checks/'PrivateDocumentReader.kt').read_text())

            self.assertIn('TransitionChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'DocumentTransitions.kt').is_file());self.assertEqual(result['private_transitions']['continuation_pause_samples'],1440)

            self.assertIn('StreamChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'BoundedDocumentStream.kt').is_file());self.assertEqual(result['private_stream']['max_queued_frames'],1)

            self.assertIn('FocusPlaybackChecks.run(access,targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'PlaybackDrain.kt').is_file());self.assertEqual(result['private_playback']['max_write_samples'],2048)

            self.assertIn('ReviewChecks.run(access,targetContext.filesDir)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'ReviewWaveWriter.kt').is_file());self.assertIn('writeBytes(wav)',(checks/'SpeedChecks.kt').read_text());self.assertEqual(result['private_review']['files'],list(stream.SPEED_NAMES+stream.DOC_NAMES))
            self.assertTrue((checks/'PlaybackFocus.kt').is_file());self.assertTrue((checks/'AndroidSpeechFocus.kt').is_file());self.assertTrue((checks/'FocusPlaybackChecks.kt').is_file());self.assertFalse(result['private_focus']['delayed_focus'])
