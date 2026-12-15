import copy,unittest
import pack_catalogue_integration as h
import test_pack_lifecycle_integration as prev

class CatalogueTests(unittest.TestCase):
    def report(self,order,pid):
        r=prev.PackLifecycleTests().report(order,pid);r['catalogue']=h.expected();return r
    def test_gate(self):
        self.assertEqual(h.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_PACK_CATALOGUE_PASSED_NOT_RELEASE_APPROVAL')
    def test_every_field_required(self):
        for k in h.expected():
            with self.subTest(k=k):
                r=self.report('english-first',1);del r['catalogue'][k]
                with self.assertRaises(ValueError):h.validate(r)
    def test_reject_changed_identity(self):
        for k,v in [('schema',True),('revision',2),('locale','ml-IN'),('public_enabled',True),('pack_id','../bad'),('runtime','1.0'),('unknown_identity_rejected',False)]:
            with self.subTest(k=k):
                r=self.report('english-first',1);r['catalogue'][k]=v
                with self.assertRaises(ValueError):h.validate(r)
    def test_reject_changed_pin_or_voice(self):
        for k in ('graphs','voices'):
            r=self.report('english-first',1);r['catalogue'][k]={} if k=='graphs' else []
            with self.assertRaises(ValueError):h.validate(r)
    def test_private_stage_only(self):
        with self.assertRaises(ValueError):h.stage('/tmp/source-32B3A4G1-test/QVoice','s','o','b','snap')
    def test_stage_overlay(self):
        from pathlib import Path
        import tempfile,shutil
        from unittest.mock import patch
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)/'source-32B3A4H-test'/'QVoice'; app=root/'app'; checks=app/'src/debug/java/com/riniso/qvoice/integrationcheck'; checks.mkdir(parents=True)
            (app/'build.gradle.kts').write_text('versionNameSuffix = "-private32B3A4G"')
            shutil.copyfile(h.g.HERE/'pack-lifecycle-app/PrivateTamilPack.kt',checks/'PrivateTamilPack.kt')
            (checks/'RuntimeInstrumentation.kt').write_text('report.put("phase","private-pack-installation")')
            with patch.object(h.prior,'stage',return_value={}): result=h.stage(root,'s','o','b','snap')
            self.assertEqual(result['catalogue'],h.expected())
            self.assertIn('PrivatePackCatalogue.pins()', (checks/'PrivateTamilPack.kt').read_text())
            self.assertIn('CatalogueChecks.run()', (checks/'RuntimeInstrumentation.kt').read_text())
            self.assertIn('-private32B3A4H',(app/'build.gradle.kts').read_text())
