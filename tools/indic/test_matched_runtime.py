import io, tempfile, unittest, zipfile, shutil, hashlib
from pathlib import Path
from unittest.mock import patch
import matched_runtime as m
import prepare_shared_runtime as p

class MatchedTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.addCleanup(self.tmp.cleanup)
        self.root=Path(self.tmp.name); self.s=self.root/'s.aar'; self.o=self.root/'o.zip'
        j=io.BytesIO()
        with zipfile.ZipFile(j,'w') as z:
            for n in ('OrtEnvironment','OrtSession','OnnxTensor'):z.writestr('ai/onnxruntime/'+n+'.class',b'test')
        for f,lib in [(self.s,'libsherpa-onnx-jni.so'),(self.o,'libonnxruntime4j_jni.so')]:
            with zipfile.ZipFile(f,'w') as z:
                for n in p.CORE_MEMBERS:z.writestr(n,b'core')
                z.writestr('classes.jar',j.getvalue()); z.writestr('AndroidManifest.xml',b'manifest'); z.writestr('jni/arm64-v8a/'+lib,b'jni')
        self.a={'sha256':p.SHERPA_SHA,'libraries':{m.CORE:{'sha256':p.EXPECTED[m.CORE]},m.SHERPA_JNI:{'sha256':p.EXPECTED[m.SHERPA_JNI]}}}
        self.b={'sha256':m.MATCHED_SHA,'libraries':{m.CORE:{'sha256':p.EXPECTED[m.CORE]},m.JAVA_JNI:{'sha256':'a'*64,'needed':['libonnxruntime.so']}}}
        self.v={k:{'inspectable':True,'symbols':[{'defined':k.endswith('core'),'version':m.VERSION,'visibility':0,'default':True,'needed_library':None if k.endswith('core') else 'libonnxruntime.so'}]} for k in ('sherpa_core','ort_core','sherpa_jni','ort_java_jni')}
        self.v.update(original_candidate='RUNTIME_TEST_REQUIRED',reverse_candidate='RUNTIME_TEST_REQUIRED')
    def inspect(self):
        with patch.object(m,'inventory',side_effect=[self.a,self.b]),patch.object(m,'inspect_pair',return_value=self.v):return m.inspect(self.s,self.o)
    def test_accept(self):
        r=self.inspect();self.assertEqual(r['disposition'],'RUNTIME_TEST_REQUIRED');self.assertEqual(r['expected_arm64_libraries'][m.JAVA_JNI],'a'*64);self.assertFalse(r['core_identity_by_abi']['x86/libonnxruntime.so'])
    def test_core_mismatch(self):
        self.b['libraries'][m.CORE]['sha256']='b'*64;self.assertEqual(self.inspect()['disposition'],'BLOCK_MATCHED_CANDIDATE')
    def test_original_jni_mismatch(self):
        self.a['libraries'][m.SHERPA_JNI]['sha256']='b'*64;self.assertEqual(self.inspect()['disposition'],'BLOCK_MATCHED_CANDIDATE')
    def test_version_mismatch(self):
        self.v['ort_java_jni']['symbols'][0]['version']='VERS_1.23.2';self.assertEqual(self.inspect()['disposition'],'BLOCK_MATCHED_CANDIDATE')
    def test_unknown_symbol(self):
        self.v['ort_java_jni']['inspectable']=False;self.assertEqual(self.inspect()['disposition'],'BLOCK_MATCHED_CANDIDATE')
    def test_dependency_mismatch(self):
        self.b['libraries'][m.JAVA_JNI]['needed']=[];self.assertEqual(self.inspect()['disposition'],'BLOCK_MATCHED_CANDIDATE')
    def test_bad_publisher_hash(self):
        with self.assertRaisesRegex(ValueError,'SHA-256 mismatch'):m.inspect(self.s,self.o)
    def test_no_staging_when_blocked(self):
        with patch.object(m,'inspect',return_value={'disposition':'BLOCK_MATCHED_CANDIDATE','errors':['bad']}),patch.object(m,'stage_verified_candidate') as stage:
            with self.assertRaises(ValueError):m.prepare(self.s,self.o,self.root)
            stage.assert_not_called()
    def test_apk_exact(self):
        r=self.inspect(); libs={k:{'sha256':v} for k,v in r['expected_arm64_libraries'].items()}
        with patch.object(m,'require_gate',return_value=r),patch.object(m,'inventory',return_value={'libraries':libs}):
            self.assertEqual(len(m.check_apk('apk',self.s,self.o)['libraries']),3)
            libs[m.JAVA_JNI]['sha256']='b'*64
            with self.assertRaises(ValueError):m.check_apk('apk',self.s,self.o)
    def test_synthetic_stage(self):
        src=Path(m.__file__).parent;dst=self.root/'indic';shutil.copytree(src,dst,ignore=shutil.ignore_patterns('__pycache__'))
        bundled=self.root/'bundled';v=bundled/'kitten-nano-en';v.mkdir(parents=True)
        for n in p.VOICE:(v/n).write_bytes(b'kitten')
        name='voices/!v/Mr serious'
        with zipfile.ZipFile(bundled/'espeak-ng-data.zip','w') as z:z.writestr(name,b'variant')
        app=dst/'android-probe/app';main=app/'src/main'; assets=main/'assets';assets.mkdir(parents=True,exist_ok=True);(assets/'hashes.json').write_text('{}')
        cache=main/'java/com/riniso/qvoice/research/indic';cache.mkdir(parents=True,exist_ok=True);shutil.copyfile(src/'dsp/VerifiedAssetCache.kt',cache/'VerifiedAssetCache.kt')
        r=self.inspect()
        with patch.object(m,'__file__',str(dst/'matched_runtime.py')),patch.object(p,'__file__',str(dst/'prepare_shared_runtime.py')),patch.object(m,'require_gate',return_value=r),patch.object(p,'check_english',return_value={name:hashlib.sha256(b'variant').hexdigest()}):m.prepare(self.s,self.o,bundled)
        self.assertIn(m.PACKAGE,(app/'build.gradle.kts').read_text());self.assertIn(m.PACKAGE,(main/'AndroidManifest.xml').read_text())
        self.assertEqual((app/'libs/sherpa-original.aar').read_bytes(),self.s.read_bytes())
        with zipfile.ZipFile(app/'libs/ort-java-only.aar') as z,zipfile.ZipFile(self.o) as original:
            self.assertEqual(set(z.namelist()),set(original.namelist())-p.CORE_MEMBERS)
            self.assertTrue(all(z.read(n)==original.read(n) for n in z.namelist()))
        kt=(main/'java/com/riniso/qvoice/indicprobe/ProbeInstrumentation.kt').read_text();self.assertIn('put("ort_dependency","1.28.2")',kt);self.assertIn(m.BASELINE,kt)
        # Exercise the regression transform against the actual staged source layout.
        import regression_runtime
        regression_runtime.patch_order(app)
        self.assertIn(regression_runtime.PACKAGE,(app/'build.gradle.kts').read_text())
        self.assertIn('arguments?.getString("order")',(main/'java/com/riniso/qvoice/indicprobe/ProbeInstrumentation.kt').read_text())
