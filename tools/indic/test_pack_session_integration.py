import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_session_integration as k
import pack_routing_integration as i
import test_pack_speed_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

class SessionTests(unittest.TestCase):
    def report(self,order,pid):
        r=prev.SpeedTests().report(order,pid)
        r['document']=dict(input_chars=467,planned=6,delivered=6,samples=900000,rate=24000,completed=True,first_ms=1000,elapsed_ms=10000,segments=[dict(index=i,chars=77,samples=150000,sha256='a'*64,peak=.5,rms=.1) for i in range(6)],invalid_rejected=True,stop_delivered=1,stop_completed=False,closed=True,session_opens=1,stop_session_opens=1,coordinator_tamil_requests=2,pack_busy_between_segments=True,pack_unlocked_after=True)
        return r
    def test_gate(self):
        self.assertEqual(k.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_TAMIL_SESSION_REUSE_PASSED_NOT_RELEASE_APPROVAL')
    def test_document_fields(self):
        for key,value in [('completed',False),('stop_delivered',2),('samples',1),('planned',7),('first_ms',0),('invalid_rejected',False)]:
            r=self.report('english-first',1);r['document'][key]=value
            with self.subTest(key=key),self.assertRaises(ValueError):k.validate(r)
    def test_segment_fields(self):
        for key,value in [('index',2),('chars',81),('samples',True),('sha256','bad'),('rms',0)]:
            r=self.report('english-first',1);r['document']['segments'][0][key]=value
            with self.subTest(key=key),self.assertRaises(ValueError):k.validate(r)
    def test_repeatability(self):
        a=self.report('english-first',1);b=self.report('java-first',2);b['document']['segments'][0]['sha256']='b'*64
        with self.assertRaises(ValueError):k.compare(a,b)
    def test_prior_gate(self):
        r=self.report('english-first',1);r['speed_control']['rejections']=[]
        with self.assertRaises(ValueError):k.validate(r)
    def test_launcher(self):
        s=validate_bytes((k.g.HERE/'Run-Tamil-32B3A4L.ps1').read_bytes());self.assertIn('pack_session_integration.py',s);self.assertIn("-cne 'RUN'",s)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4L-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
                result=k.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4L',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertTrue((checks/'DocumentChecks.kt').is_file());self.assertIn('DocumentChecks.run(access, targetContext)',(checks/'RuntimeInstrumentation.kt').read_text());self.assertEqual(result['private_document']['segment_limit'],80);self.assertEqual(result['private_document_session']['max_native_session_opens'],1);self.assertIn('activeEngine', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('withDocumentSession', (checks/'PrivateDocumentReader.kt').read_text())

    def test_session_gates(self):
        for key,value in [('session_opens',6),('stop_session_opens',True),('coordinator_tamil_requests',7),('pack_busy_between_segments',False),('pack_unlocked_after',False)]:
            r=self.report('english-first',1);r['document'][key]=value
            with self.subTest(key=key),self.assertRaises(ValueError):k.validate(r)
