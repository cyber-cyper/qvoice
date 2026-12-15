import hashlib, tempfile, unittest, shutil
from pathlib import Path
from unittest.mock import patch
import pack_lifecycle_integration as g
import test_pack_app_integration as prev

class PackLifecycleTests(unittest.TestCase):
    def report(self,order,pid):
        r=prev.PackTests().report(order,pid)
        r['pack']['startup_repaired']=False
        r['pack']['pack_lifecycle']=dict.fromkeys(g.KEYS,True)|{'verified_bytes':g.p.TOTAL} if order=='english-first' else {'persisted_after_repair':True}
        r['lifecycle_stress']['pack_mutation_busy_rejected']=True
        return r
    def test_complete_gate(self):
        self.assertEqual(g.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_PACK_LIFECYCLE_PASSED_NOT_RELEASE_APPROVAL')
    def test_mutation_gates(self):
        for key in (*g.KEYS,'verified_bytes'):
            r=self.report('english-first',1);r['pack']['pack_lifecycle'][key]=False
            with self.subTest(key=key),self.assertRaises(ValueError):g.validate(r)
    def test_busy_and_persistence_gates(self):
        for order in ('english-first','java-first'):
            r=self.report(order,1);r['lifecycle_stress']['pack_mutation_busy_rejected']=False
            with self.assertRaises(ValueError):g.validate(r)
        r=self.report('java-first',2);r['pack']['pack_lifecycle']['persisted_after_repair']=False
        with self.assertRaises(ValueError):g.validate(r)
    def test_stage_overlay(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)/'source-32B3A4G1-test'/'QVoice';app=root/'app';target=app/'src/debug/java/com/riniso/qvoice';checks=target/'integrationcheck';checks.mkdir(parents=True);(target/'indicprobe').mkdir();assets=app/'src/debug/assets';assets.mkdir(parents=True)
            (app/'build.gradle.kts').write_text('versionNameSuffix = "-private32B3A4E"')
            for n in ('RuntimeInstrumentation.kt','LifecycleStressChecks.kt'):
                shutil.copyfile(g.g.HERE/'stress-app'/n,checks/n)
            engine=target/'indicprobe/AndroidTamilEngine.kt';shutil.copyfile(g.g.HERE/'android-probe/app/src/main/java/com/riniso/qvoice/indicprobe/AndroidTamilEngine.kt',engine)
            sizes={};hashes={}
            for n in g.p.SIZES:
                b=n.encode();(assets/n).write_bytes(b);sizes[n]=len(b);hashes[n]=hashlib.sha256(b).hexdigest()
            with patch.object(g.p.l,'stage',return_value={}),patch.object(g.p,'SIZES',sizes),patch.object(g.p.t,'GRAPHS',hashes):result=g.stage(root,'s','o','b','snap')
            self.assertEqual(result['disposition'],'PRIVATE_OFFLINE_PACK_BUILD_REQUIRED');self.assertFalse(assets.exists());self.assertIn('-private32B3A4G1',(app/'build.gradle.kts').read_text());self.assertIn('.withInstalled(checkpoint) { root ->',engine.read_text());self.assertNotIn('return block(AndroidTamilEngine',engine.read_text());self.assertIn('} } finally { engineLock.unlock() }',engine.read_text());self.assertIn('PackLifecycleChecks.busy(context)',(checks/'LifecycleStressChecks.kt').read_text());self.assertIn('PackLifecycleChecks.run',(checks/'PackChecks.kt').read_text())
    def test_stage_rejects_old_directory(self):
        with self.assertRaises(ValueError):g.stage('/tmp/source-32B3A4F2-test/QVoice','s','o','b','snap')
