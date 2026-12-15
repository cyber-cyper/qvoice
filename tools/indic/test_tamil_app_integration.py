import tempfile, unittest, hashlib, shutil, zipfile
import prepare_shared_runtime as shared
from pathlib import Path
from unittest.mock import patch
import tamil_app_integration as t
import guarded_app_integration as g
import production_runtime_packaging as p
import test_guarded_app_integration as fixtures
from test_regression_launcher import validate_bytes

class TamilAppTests(unittest.TestCase):
    def report(self,order,pid):
        r=fixtures.GuardedAppTests().report(order,pid);r['catalogue_unchanged']=True
        r['tamil_adapter']=dict(rejected_requests=4,released_rejected=True,same_process_repeat=True,source_ranges_absent=True,trials=[dict(round=i,sid=s,file=('fresh-female.wav' if s==0 else 'fresh-male.wav'),sha256=h,samples=n,bytes=44+2*n,rate=24000,callbacks=1,peak=.5,rms=.08,elapsed_ms=3500) for i in (1,2) for s,(h,n) in t.EXPECTED_WAV.items()]);return r
    def test_compare_pass(self):self.assertEqual(t.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_TAMIL_ADAPTER_PASSED_NOT_RELEASE_APPROVAL')
    def test_reject_trial_mutations(self):
        for key,val in [('sha256','a'*64),('samples',3),('bytes',4),('rate',16000),('callbacks',2),('rms',0),('elapsed_ms',float('nan')),('file','other.wav'),('sid',1),('round',3)]:
            a=self.report('english-first',1);b=self.report('java-first',2);b['tamil_adapter']['trials'][0][key]=val
            with self.subTest(key=key),self.assertRaises(ValueError):t.compare(a,b)
    def test_reject_contract(self):
        for key,val in [('rejected_requests',3),('released_rejected',False),('same_process_repeat',False),('source_ranges_absent',False)]:
            r=self.report('english-first',1);r['tamil_adapter'][key]=val
            with self.subTest(key=key),self.assertRaises(ValueError):t.tamil_rows(r)
        r=self.report('english-first',1);r['catalogue_unchanged']=False
        with self.assertRaises(ValueError):t.tamil_rows(r)
    def test_graph_mismatch_before_stage(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)/'source-32B3A4C-test'/'QVoice';snap=Path(d)/'snapshot';(snap/'onnx').mkdir(parents=True)
            for n in t.GRAPHS:(snap/'onnx'/n).write_bytes(b'wrong')
            with patch.object(t,'verify'),patch.object(g,'stage') as stage:
                with self.assertRaises(ValueError):t.stage(root,'s','o','b',snap)
                stage.assert_not_called()
    def test_apk_exact_graph_inventory(self):
        n,a,z,r=fixtures.GuardedAppTests().fixtures();a.update({'assets/'+k:v for k,v in t.GRAPHS.items()})
        with patch.object(t,'inventory',return_value=n),patch.object(p,'asset_hashes',return_value=a),patch.object(p,'zip_native_alignment',return_value=z),tempfile.NamedTemporaryFile() as f:
            self.assertEqual(t.check_apk(f.name)['disposition'],'PRIVATE_TAMIL_DEVICE_TEST_REQUIRED');a.pop('assets/vocoder.onnx')
            with self.assertRaises(ValueError):t.check_apk(f.name)
    def test_launcher(self):
        s=validate_bytes((t.HERE/'Run-Tamil-32B3A4C.ps1').read_bytes());self.assertIn('$Bundled $snapshot $stage',s);self.assertIn('tamil_app_integration.py',s);self.assertIn('export $adb $serial $log $wavZip',s);self.assertLess(s.index('check-apk'),s.index('install --no-streaming'));self.assertIn("-cne 'RUN'",s)

    def test_synthetic_staging(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4C-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
            gate={'expected':{k:v for k,v in g.reference()['native_hashes'].items() if 'androidx' not in k}}
            with patch.object(p,'expected_libraries',return_value=gate),patch.object(shared,'check_english'),patch.object(p,'SHERPA_SHA',hashlib.sha256(b'sherpa').hexdigest()),patch.object(t,'verify'),patch.object(t,'GRAPHS',graphs):
                result=t.stage(root,s,o,bundled,snap)
            self.assertEqual(result['tamil_graphs'],graphs);self.assertEqual(set(x.name for x in (app/'src/debug/assets').iterdir()),set(graphs))
            self.assertIn('-private32B3A4C',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/main/assets/text_encoder.onnx').exists())
            target=app/'src/debug/java/com/riniso/qvoice';self.assertTrue((target/'integrationcheck/PrivateTamilModel.kt').is_file());self.assertIn(g.identity_model().hex(),(target/'integrationcheck/RuntimeInstrumentation.kt').read_text())
