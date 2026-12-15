import unittest,tempfile,shutil,hashlib,zipfile
from pathlib import Path
from unittest.mock import patch
import pack_routing_integration as i
import test_pack_catalogue_integration as prev
import prepare_shared_runtime as shared
import production_runtime_packaging as packaging
from test_regression_launcher import validate_bytes

class RoutingTests(unittest.TestCase):
    def report(self,order,pid):
        r=prev.CatalogueTests().report(order,pid)
        r['tamil_adapter']['routing_rejections']=list(i.REJECTIONS)
        for x in r['tamil_adapter']['trials']:x['voice_id']=i.IDS[x['sid']]
        return r
    def test_gate(self):
        self.assertEqual(i.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_VOICE_ROUTING_PASSED_NOT_RELEASE_APPROVAL')
    def test_reject_swapped_or_missing_id(self):
        for index in range(4):
            for v in (None,'unknown',i.IDS[1-index%2]):
                r=self.report('english-first',1);r['tamil_adapter']['trials'][index]['voice_id']=v
                with self.subTest(index=index,v=v),self.assertRaises(ValueError):i.validate(r)
    def test_rejection_evidence(self):
        for v in (None,[],list(reversed(i.REJECTIONS)),list(i.REJECTIONS)+['extra']):
            r=self.report('english-first',1);r['tamil_adapter']['routing_rejections']=v
            with self.subTest(v=v),self.assertRaises(ValueError):i.validate(r)
    def test_prior_gate_retained(self):
        r=self.report('english-first',1);r['catalogue']['public_enabled']=True
        with self.assertRaises(ValueError):i.validate(r)
    def test_private_stage_only(self):
        with self.assertRaises(ValueError):i.stage('/tmp/source-32B3A4H-test/QVoice','s','o','b','snap')
    def test_full_synthetic_stage(self):
        p=i.prior.prior.p;t=p.t;g=i.g
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4I-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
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
                result=i.stage(root,s,o,bundled,snap)
            self.assertIn('-private32B3A4I',(app/'build.gradle.kts').read_text());self.assertFalse((app/'src/debug/assets').exists())
            checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'
            self.assertIn('router.generate(selection.copy(voiceId = voiceId)',(checks/'TamilAdapterChecks.kt').read_text());self.assertTrue((checks/'PrivateVoiceRouter.kt').is_file());self.assertEqual(result['private_routing']['voice_ids'],list(i.IDS))
    def test_launcher(self):
        s=validate_bytes((i.g.HERE/'Run-Tamil-32B3A4I.ps1').read_bytes())
        self.assertIn('pack_routing_integration.py',s);self.assertIn('-cne \'RUN\'',s);self.assertLess(s.index('check-apk'),s.index('install --no-streaming'));self.assertIn('pack_transfer_verified.py',s)
