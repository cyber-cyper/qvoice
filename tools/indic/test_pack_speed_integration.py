import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_speed_integration as j
import pack_routing_integration as i
import test_pack_routing_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

class SpeedTests(unittest.TestCase):
    def report(self,order,pid):
        r=prev.RoutingTests().report(order,pid)
        rows=[]
        for b in r['tamil_adapter']['trials']:
            if b['round']!=2:continue
            for speed,ratio in ((.75,1.3),(1.5,.7)):
                rows.append(dict(sid=b['sid'],voice_id=b['voice_id'],speed=speed,samples=round(b['samples']*ratio),baseline_samples=b['samples'],rate=24000,callbacks=1,sha256=hashlib.sha256(f"{b['sid']}-{speed}".encode()).hexdigest(),peak=.5,rms=.1,elapsed_ms=30))
        r['speed_control']=dict(trials=rows,rejections=j.REJECTIONS.copy(),closed=True,tamil_requests=4)
        return r
    def test_gate(self):
        self.assertEqual(j.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_TAMIL_SPEED_PASSED_NOT_RELEASE_APPROVAL')
    def test_invalid_trial_fields(self):
        for k,v in [('samples',0),('samples',True),('speed',1),('voice_id','wrong'),('sha256','bad'),('rms',float('nan')),('peak',1.2),('rate',22050),('callbacks',2),('baseline_samples',1)]:
            r=self.report('english-first',1);r['speed_control']['trials'][0][k]=v
            with self.subTest(k=k,v=v),self.assertRaises(ValueError):j.validate(r)
    def test_duration_gate(self):
        r=self.report('english-first',1);b=r['speed_control']['trials'][0];b['samples']=b['baseline_samples']
        with self.assertRaises(ValueError):j.validate(r)
    def test_repeatability(self):
        a=self.report('english-first',1);b=self.report('java-first',2);b['speed_control']['trials'][0]['sha256']='a'*64
        with self.assertRaises(ValueError):j.compare(a,b)
    def test_rejections(self):
        r=self.report('english-first',1);r['speed_control']['rejections']=[]
        with self.assertRaises(ValueError):j.validate(r)
    def test_prior_gate(self):
        r=self.report('english-first',1);r['tamil_adapter']['routing_rejections']=[]
        with self.assertRaises(ValueError):j.validate(r)
    def test_stage_only(self):
        with self.assertRaises(ValueError):j.stage('/tmp/source-32B3A4I-test/QVoice','s','o','b','snap')
    def test_launcher(self):
        s=validate_bytes((j.g.HERE/'Run-Tamil-32B3A4J.ps1').read_bytes());self.assertIn('pack_speed_integration.py',s);self.assertIn("-cne 'RUN'",s)
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4J-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
                result=j.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4J',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS));self.assertTrue((checks/'SpeedChecks.kt').is_file());self.assertIn('synthesizeAtSpeed', (checks/'PrivateTamilModel.kt').read_text());self.assertIn('SpeedChecks.run(access', (checks/'RuntimeInstrumentation.kt').read_text())
