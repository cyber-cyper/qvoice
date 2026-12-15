import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_stream_integration as stream
import pack_routing_integration as i
import test_pack_transition_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

class StreamTests(unittest.TestCase):
    def report(self,order,pid):
        r=prev.TransitionTests().report(order,pid);t=r['transitions']
        r['stream']=dict(rate=24000,frames=3,peak_queued=1,session_opens=1,samples=t['rendered_samples'],stop_frames=1,stop_samples=t['segments'][0]['rendered_samples'],stop_cancelled=True,released_after_stop=True,caller_thread_sink=True,closed=True,segments=[dict(index=x['index'],samples=x['rendered_samples'],sha256=x['rendered_sha256']) for x in t['segments']]);return r
    def test_compare(self):
        self.assertEqual(stream.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_TAMIL_READAHEAD_PASSED_NOT_RELEASE_APPROVAL')
    def test_bad_counts(self):
        for k,v in [('peak_queued',2),('frames',2),('session_opens',True),('samples',0),('stop_frames',2),('stop_samples',0),('rate',48000)]:
            r=self.report('english-first',1);r['stream'][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):stream.validate(r)
    def test_bad_flags(self):
        for k in ('stop_cancelled','released_after_stop','caller_thread_sink','closed'):
            r=self.report('english-first',1);r['stream'][k]=False
            with self.subTest(k=k),self.assertRaises(ValueError):stream.validate(r)
    def test_pcm_parity(self):
        r=self.report('english-first',1);r['stream']['segments'][1]['sha256']='c'*64
        with self.assertRaises(ValueError):stream.validate(r)
    def test_prior_gate(self):
        r=self.report('english-first',1);r['transitions']['pause_samples']=0
        with self.assertRaises(ValueError):stream.validate(r)
    def test_launcher(self):
        s=validate_bytes((stream.g.HERE/'Run-Tamil-32B3A4N.ps1').read_bytes());self.assertIn('pack_stream_integration.py',s);self.assertIn('pack_transfer_recoverable.py',s);self.assertIn('private_apk_install.py',s);self.assertIn("-cne 'RUN'",s)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4N-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
                result=stream.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4N',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertTrue((checks/'DocumentChecks.kt').is_file());self.assertIn('DocumentChecks.run(access, targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertEqual(result['private_document']['segment_limit'],80);self.assertEqual(result['private_document_session']['max_native_session_opens'],1);self.assertIn('activeEngine', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('withDocumentSession', (checks/'PrivateDocumentReader.kt').read_text())

            self.assertIn('TransitionChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'DocumentTransitions.kt').is_file());self.assertEqual(result['private_transitions']['continuation_pause_samples'],1440)

            self.assertIn('StreamChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'BoundedDocumentStream.kt').is_file());self.assertEqual(result['private_stream']['max_queued_frames'],1)
