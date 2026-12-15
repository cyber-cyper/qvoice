import copy, hashlib, json, shutil, tempfile, unittest, zipfile, xml.etree.ElementTree as ET
from pathlib import Path
from unittest.mock import patch
import guarded_app_integration as g
import production_runtime_packaging as p
import prepare_shared_runtime as shared
from inspect_static import describe
from test_regression_launcher import validate_bytes

class GuardedAppTests(unittest.TestCase):
    def test_identity_model(self):
        b=g.identity_model();d=describe(b)
        self.assertEqual(d['ir_version'],8);self.assertEqual(d['opsets'],[{'domain':'','version':13}]);self.assertEqual(d['top_level_operators'],[{'domain':'','operator':'Identity','count':1}])
        self.assertEqual(d['inputs'],[{'name':'x','kind':'tensor','element_type_id':1,'shape':[4]}]);self.assertEqual(d['outputs'][0]['name'],'y');self.assertEqual(d['top_level_initializer_count'],0)
    def test_manifest(self):
        with tempfile.TemporaryDirectory() as d:
            f=Path(d)/'manifest.xml';shutil.copyfile(g.HERE.parents[1]/'app/src/main/AndroidManifest.xml',f);g.private_manifest(f)
            root=ET.parse(f).getroot();app=root.find('application')
            self.assertEqual(app.get(g.A+'allowBackup'),'false');self.assertNotIn(g.A+'dataExtractionRules',app.attrib)
            self.assertFalse(any(x.get(g.A+'exported')=='true' for x in app));self.assertEqual(root.find('instrumentation').get(g.A+'targetPackage'),g.PACKAGE)
            self.assertEqual([x.get(g.T+'node') for x in root.findall('uses-permission') if x.get(g.A+'name')=='android.permission.INTERNET'],['remove'])
            with self.assertRaises(ValueError):g.private_manifest(f)
    def test_synthetic_full_stage(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d);root=base/'source-32B3A4B1-test'/'QVoice';app=root/'app';orig=g.HERE.parents[1]/'app'
            for rel in ('build.gradle.kts','src/main/AndroidManifest.xml','src/debug/res/xml/shortcuts.xml','src/debug/res/values/strings.xml'):
                f=app/rel;f.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(orig/rel,f)
            bundled=base/'bundled';(bundled/'kitten-nano-en').mkdir(parents=True)
            for n in shared.VOICE:(bundled/'kitten-nano-en'/n).write_bytes(b'voice')
            (bundled/'espeak-ng-data.zip').write_bytes(b'espeak');s=base/'s.aar';s.write_bytes(b'sherpa');o=base/'o.zip'
            with zipfile.ZipFile(o,'w') as z:
                for n in shared.CORE_MEMBERS:z.writestr(n,b'core')
                z.writestr('classes.jar',b'java')
            gate={'expected':{k:v for k,v in g.reference()['native_hashes'].items() if 'androidx' not in k}}
            with patch.object(p,'expected_libraries',return_value=gate),patch.object(shared,'check_english'),patch.object(p,'SHERPA_SHA',hashlib.sha256(b'sherpa').hexdigest()):
                result=g.stage(root,s,o,bundled)
            self.assertEqual(result['package'],g.PACKAGE);build=(app/'build.gradle.kts').read_text();self.assertIn(g.GUARD,build);self.assertIn('debugImplementation(files("libs/ort-java-only-1.28.2.aar"))',build);self.assertIn('applicationIdSuffix = ".debug.integration"',build);self.assertIn('versionNameSuffix = "-private32B3A4B1"',build)
            code=(app/'src/debug/java/com/riniso/qvoice/integrationcheck/RuntimeInstrumentation.kt').read_text();self.assertIn(g.identity_model().hex(),code);self.assertNotIn('IDENTITY_HEX_PLACEHOLDER',code)
            with self.assertRaises(ValueError):g.stage(base/'QVoice',s,o,bundled)
    def fixtures(self):
        ref=g.reference();native={'libraries':{k:{'sha256':v,'elf_load_16k_compatible':True} for k,v in ref['native_hashes'].items()}};alignment={k:{'stored':True,'aligned_16k':True} for k in native['libraries']};return native,dict(ref['asset_hashes']),alignment,ref
    def test_inventory_pass(self):g.verify_inventory(*self.fixtures())
    def test_inventory_fail(self):
        for field in ('native','asset','align','compressed','elf'):
            n,a,z,r=self.fixtures();key=next(iter(n['libraries']))
            if field=='native':n['libraries'][key]['sha256']='bad'
            if field=='asset':a['assets/tamil.onnx']='extra'
            if field=='align':z[key]['aligned_16k']=False
            if field=='compressed':z[key]['stored']=False
            if field=='elf':n['libraries'][key]['elf_load_16k_compatible']=False
            with self.subTest(field=field),self.assertRaises(ValueError):g.verify_inventory(n,a,z,r)
    def report(self,order,pid):
        return {'process_id':pid,'status':'completed','order':order,'package':g.PACKAGE,'identity_runs':2,'graph_ready_on_main':True,'graph_wait_ms':0.5,'tamil_exposed':False,'voice_count':8,'release_idle':True,'english':[dict(phase=phase,sid=sid,rate=24000,speakers=8,samples=64000,peak=.5,rms=.08,elapsed_ms=50,sha256='a'*64) for phase,sid in [('initial',0)]+[('matrix',i) for i in range(8)]+[('reloaded',0)]]}
    def test_report_pass_hash_variability(self):
        a=self.report('english-first',1);b=self.report('java-first',2);b['english'][0]['sha256']='b'*64;self.assertEqual(g.validate_reports(a,b)['disposition'],'PRIVATE_APP_SMOKE_PASSED_NOT_RELEASE_APPROVAL')
    def test_report_fail(self):
        for field,value in [('process_id',1),('order','english-first'),('package','other'),('identity_runs',1),('tamil_exposed',True),('voice_count',7),('release_idle',False),('status','failed')]:
            a=self.report('english-first',1);b=self.report('java-first',2);b[field]=value
            with self.subTest(field=field),self.assertRaises(ValueError):g.validate_reports(a,b)
    def test_metrics_and_coverage_fail(self):
        for key,val in [('peak',1.1),('rms',0),('rate',16000),('sid',9),('sha256','bad'),('elapsed_ms',float('nan'))]:
            a=self.report('english-first',1);b=self.report('java-first',2);b['english'][0][key]=val
            with self.subTest(key=key),self.assertRaises(ValueError):g.validate_reports(a,b)
    def test_report_encodings(self):
        with tempfile.TemporaryDirectory() as d:
            f=Path(d)/'log';r=self.report('english-first',1)
            for enc in ('utf-16','utf-8-sig'):
                f.write_text('QVOICE_INTEGRATION_COMPLETED\n'+json.dumps(r)+'\n',encoding=enc);self.assertEqual(g.read_report(f),r)
            f.write_text(json.dumps(r));self.assertRaises(ValueError,g.read_report,f)
    def test_launcher_static(self):
        s=validate_bytes((g.HERE/'Run-Tamil-32B3A4B.ps1').read_bytes());self.assertIn('guarded_app_integration.py',s);self.assertIn("-cne 'RUN'",s);self.assertIn('dump permissions',s);self.assertIn('Get-FileHash -LiteralPath $apk',s);self.assertLess(s.index('check-apk'),s.index('install --no-streaming'));self.assertIn("@('english-first','java-first')",s)
if __name__=='__main__':unittest.main()
