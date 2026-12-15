import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_transition_integration as m
import pack_routing_integration as i
import test_pack_session_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

class TransitionTests(unittest.TestCase):
    def report(self,order,pid):
        r=prev.SessionTests().report(order,pid)
        r['transitions']=dict(rate=24000,session_opens=1,stop_delivered=1,stop_pause_samples=0,closed=True,pause_samples=5040,speech_samples=3000,rendered_samples=8040,segments=[dict(index=i,speech_samples=1000,pause_samples=p,rendered_samples=1000+p,speech_sha256='a'*64,rendered_sha256=('b' if p else 'a')*64) for i,p in enumerate((0,1440,3600))])
        return r
    def test_compare(self):
        self.assertEqual(m.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_TAMIL_TRANSITIONS_PASSED_NOT_RELEASE_APPROVAL')
    def test_wrong_counts(self):
        for k,v in [('rate',48000),('pause_samples',0),('stop_pause_samples',1440),('session_opens',2),('stop_delivered',2),('closed',False),('rendered_samples',1),('speech_samples',True)]:
            r=self.report('english-first',1);r['transitions'][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):m.validate(r)
    def test_wrong_segment(self):
        for k,v in [('pause_samples',3600),('index',True),('speech_samples',0),('rendered_sha256','a'*64),('speech_sha256','x'),('rendered_samples',1)]:
            r=self.report('english-first',1);r['transitions']['segments'][1][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):m.validate(r)
    def test_cross_process(self):
        a=self.report('english-first',1);b=self.report('java-first',2);b['transitions']['segments'][1]['rendered_sha256']='c'*64
        with self.assertRaises(ValueError):m.compare(a,b)
    def test_prior_gate(self):
        r=self.report('english-first',1);r['document']['session_opens']=6
        with self.assertRaises(ValueError):m.validate(r)
    def test_launcher(self):
        s=validate_bytes((m.g.HERE/'Run-Tamil-32B3A4M.ps1').read_bytes());self.assertIn('pack_transition_integration.py',s);self.assertIn('pack_transfer_recoverable.py',s);self.assertIn('private_apk_install.py',s);self.assertIn("-cne 'RUN'",s)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4M-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
                result=m.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4M',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertTrue((checks/'DocumentChecks.kt').is_file());self.assertIn('DocumentChecks.run(access, targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertEqual(result['private_document']['segment_limit'],80);self.assertEqual(result['private_document_session']['max_native_session_opens'],1);self.assertIn('activeEngine', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('withDocumentSession', (checks/'PrivateDocumentReader.kt').read_text())

            self.assertIn('TransitionChecks.run(access)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertTrue((checks/'DocumentTransitions.kt').is_file());self.assertEqual(result['private_transitions']['continuation_pause_samples'],1440)
