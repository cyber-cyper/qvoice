import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_playback_integration as stream
import test_pack_stream_integration as prevn
import pack_routing_integration as i
import test_pack_transition_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

class PlaybackTests(unittest.TestCase):
    def report(self,order,pid):
        r=prevn.StreamTests().report(order,pid);t=r['stream']
        r['playback']=dict(rate=24000,written=t['samples'],played=t['samples'],segments=t['segments'],underruns=0,drained=True,closed=True,released_after_stop=True,stop=dict(written=2400,played=0,frames=1,cancelled=True));return r
    def test_compare(self):
        a=self.report('english-first',1);b=self.report('java-first',2);b['playback']['underruns']=2;b['playback']['stop']['played']=3
        self.assertEqual(stream.compare(a,b)['disposition'],'PRIVATE_TAMIL_PLAYBACK_PASSED_NOT_RELEASE_APPROVAL')
    def test_bad_counts(self):
        for k,v in [('written',0),('played',0),('rate',48000),('underruns',-1),('underruns',True),('drained',False),('closed',False),('released_after_stop',False),('segments',[])]:
            r=self.report('english-first',1);r['playback'][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):stream.validate(r)
    def test_bad_stop(self):
        for k,v in [('written',2399),('played',2401),('frames',2),('cancelled',False)]:
            r=self.report('english-first',1);r['playback']['stop'][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):stream.validate(r)
    def test_prior_gate(self):
        r=self.report('english-first',1);r['stream']['peak_queued']=2
        with self.assertRaises(ValueError):stream.validate(r)
    def test_launcher(self):
        s=validate_bytes((stream.g.HERE/'Run-Tamil-32B3A4N1.ps1').read_bytes());self.assertIn('pack_playback_integration.py',s);self.assertIn('pack_transfer_recoverable.py',s);self.assertIn('private_apk_install.py',s);self.assertIn("-cne 'RUN'",s);self.assertIn('20% track gain',s)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4N1-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
            self.assertIn('-private32B3A4N1',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertTrue((checks/'DocumentChecks.kt').is_file());self.assertIn('DocumentChecks.run(access, targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertEqual(result['private_document']['segment_limit'],80);self.assertEqual(result['private_document_session']['max_native_session_opens'],1);self.assertIn('activeEngine', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('withDocumentSession', (checks/'PrivateDocumentReader.kt').read_text())

            self.assertIn('TransitionChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'DocumentTransitions.kt').is_file());self.assertEqual(result['private_transitions']['continuation_pause_samples'],1440)

            self.assertIn('StreamChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'BoundedDocumentStream.kt').is_file());self.assertEqual(result['private_stream']['max_queued_frames'],1)

            self.assertIn('PlaybackChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'PlaybackDrain.kt').is_file());self.assertEqual(result['private_playback']['max_write_samples'],2048)
