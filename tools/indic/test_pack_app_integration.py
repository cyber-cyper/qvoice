import hashlib,tempfile,unittest,zipfile,shutil
from pathlib import Path
from unittest.mock import patch
import pack_app_integration as p
import test_lifecycle_app_integration as prev
import test_guarded_app_integration as fixtures
from test_regression_launcher import validate_bytes

class PackTests(unittest.TestCase):
    def report(self,order,pid):
        r=prev.LifecycleTests().report(order,pid)
        r['pack']=dict(installed_before=order=='java-first',installed_now=order=='english-first',missing_rejected=True,invalid_rejected=True,installed_preserved=True,verified_graphs=3,installed_bytes=p.TOTAL,elapsed_ms=1.0)
        return r
    def test_report(self):
        self.assertEqual(p.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_OFFLINE_PACK_PASSED_NOT_RELEASE_APPROVAL')
    def test_report_rejections(self):
        for k,v in [('installed_before',True),('installed_now',False),('missing_rejected',False),('invalid_rejected',False),('installed_preserved',False),('verified_graphs',2),('installed_bytes',0),('elapsed_ms',float('nan'))]:
            r=self.report('english-first',1);r['pack'][k]=v
            with self.subTest(k=k),self.assertRaises(ValueError):p.validate_pack(r)
        r=self.report('java-first',2);r['pack'].update(installed_before=False,installed_now=True)
        with self.assertRaises(ValueError):p.validate_pack(r)
    def test_pack_integrity(self):
        names={k:k.encode() for k in p.SIZES}; sizes={k:len(v) for k,v in names.items()}; hashes={k:hashlib.sha256(v).hexdigest() for k,v in names.items()}
        with tempfile.TemporaryDirectory() as d,patch.object(p,'SIZES',sizes),patch.object(p.t,'GRAPHS',hashes):
            f=Path(d)/'pack.zip'
            for variant in ('valid','extra','missing','modified','traversal'):
                items=dict(names)
                if variant=='extra':items['extra']=b'a'
                if variant=='missing':items.pop(next(iter(items)))
                if variant=='modified':key=next(iter(items));items[key]=b'x'*len(items[key])
                if variant=='traversal':items['../'+next(iter(items))]=items.pop(next(iter(items)))
                with zipfile.ZipFile(f,'w') as z:
                    for k,v in items.items():z.writestr(k,v)
                if variant=='valid':self.assertEqual(p.verify_pack(f)['graphs'],hashes)
                else:
                    with self.subTest(variant=variant),self.assertRaises(ValueError):p.verify_pack(f)
    def test_staging_overlay(self):
        self.check_staging_overlay("32B3A4F")
    def test_corrected_staging_overlay(self):
        self.check_staging_overlay("32B3A4F1")
    def test_paired_export_staging_overlay(self):
        self.check_staging_overlay("32B3A4F2")
    def check_staging_overlay(self,chunk):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)/f'source-{chunk}-test'/'QVoice';app=root/'app';target=app/'src/debug/java/com/riniso/qvoice';(target/'integrationcheck').mkdir(parents=True);(target/'indicprobe').mkdir();assets=app/'src/debug/assets';assets.mkdir(parents=True)
            (app/'build.gradle.kts').write_text('versionNameSuffix = "-private32B3A4E"')
            shutil.copyfile(p.g.HERE/'stress-app/RuntimeInstrumentation.kt',target/'integrationcheck/RuntimeInstrumentation.kt')
            shutil.copyfile(p.g.HERE/'android-probe/app/src/main/java/com/riniso/qvoice/indicprobe/AndroidTamilEngine.kt',target/'indicprobe/AndroidTamilEngine.kt')
            sizes={};hashes={}
            for n in p.SIZES:
                b=n.encode();(assets/n).write_bytes(b);sizes[n]=len(b);hashes[n]=hashlib.sha256(b).hexdigest()
            with patch.object(p.l,'stage',return_value={}),patch.object(p,'SIZES',sizes),patch.object(p.t,'GRAPHS',hashes):result=p.stage(root,'s','o','b','snap')
            self.assertIn(f'versionNameSuffix = "-private{chunk}"',(app/'build.gradle.kts').read_text());self.assertEqual(result['disposition'],'PRIVATE_OFFLINE_PACK_BUILD_REQUIRED');self.assertFalse(assets.exists());self.assertTrue((root/'private-tamil-import.zip').is_file());self.assertIn('PrivateTamilPack.store', (target/'indicprobe/AndroidTamilEngine.kt').read_text());self.assertNotIn('ctx.assets.open', (target/'indicprobe/AndroidTamilEngine.kt').read_text());self.assertIn('PackChecks.run', (target/'integrationcheck/RuntimeInstrumentation.kt').read_text())
    def test_apk_excludes_weights(self):
        n,a,z,r=fixtures.GuardedAppTests().fixtures();p.g.verify_inventory(n,a,z,r);a['assets/text_encoder.onnx']='x'
        with self.assertRaises(ValueError):p.g.verify_inventory(n,a,z,r)
    def test_launcher(self):
        s=validate_bytes((p.g.HERE/'Run-Tamil-32B3A4F.ps1').read_bytes());self.assertIn('pack_app_integration.py',s);self.assertLess(s.index('check-apk'),s.index('install --no-streaming'));self.assertLess(s.index('install --no-streaming'),s.index('transfer $adb'));self.assertLess(s.index('transfer $adb'),s.index('am instrument'));self.assertIn("-cne 'RUN'",s)
    def test_fresh_guard(self):
        with self.assertRaises(ValueError):p.stage('/tmp/QVoice','s','o','b','snap')
