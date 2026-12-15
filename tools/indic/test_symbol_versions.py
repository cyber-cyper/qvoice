import unittest, tempfile, subprocess, shutil
from pathlib import Path
from symbol_versions import symbol_versions, assess
from prepare_shared_runtime import REVERSE_EXPECTED, EXPECTED, check_apk, filter_core, CORE_MEMBERS
from unittest.mock import patch
import zipfile

class VersionTests(unittest.TestCase):
    def meta(self, defined, ver=None, lib=None, default=True):
        return {'inspectable':True,'symbols':[{'defined':defined,'version':ver,'needed_library':lib,'default':default,'visibility':0}]}
    def test_matching(self): self.assertEqual(assess(self.meta(False,'VERS_1','libonnxruntime.so'), self.meta(True,'VERS_1')), 'RUNTIME_TEST_REQUIRED')
    def test_mismatch(self): self.assertEqual(assess(self.meta(False,'VERS_1','libonnxruntime.so'), self.meta(True,'VERS_2')), 'BLOCK_VERSION_MISMATCH')
    def test_missing(self): self.assertEqual(assess(self.meta(False),{'inspectable':True,'symbols':[]}), 'BLOCK_NO_EXPORT')
    def test_unknown(self): self.assertEqual(assess(self.meta(False,'V','libonnxruntime.so'),self.meta(True)), 'INCONCLUSIVE')
    def test_unversioned(self): self.assertEqual(assess(self.meta(False),self.meta(True,'V')), 'RUNTIME_TEST_REQUIRED')
    def test_nondefault(self): self.assertEqual(assess(self.meta(False),self.meta(True,'V',default=False)), 'INCONCLUSIVE')
    @unittest.skipUnless(shutil.which('gcc'),'host gcc unavailable')
    def test_actual_versioned_elf(self):
        with tempfile.TemporaryDirectory() as tmp:
            p=Path(tmp); (p/'provider.c').write_text('int OrtGetApiBase(void){return 42;}'); (p/'consumer.c').write_text('extern int OrtGetApiBase(void); int use(void){return OrtGetApiBase();}')
            for version in ('VERS_1','VERS_2'):
                (p/'map').write_text(version+' { global: OrtGetApiBase; local: *; };')
                subprocess.run(['gcc','-shared','-fPIC',str(p/'provider.c'),'-Wl,-soname,libonnxruntime.so','-Wl,--version-script='+str(p/'map'),'-o',str(p/'libonnxruntime.so')],check=True,capture_output=True)
                provider=symbol_versions((p/'libonnxruntime.so').read_bytes()); self.assertEqual(provider['symbols'][0]['version'],version)
                if version=='VERS_1':
                    subprocess.run(['gcc','-shared','-fPIC',str(p/'consumer.c'),'-L'+str(p),'-lonnxruntime','-o',str(p/'consumer.so')],check=True,capture_output=True)
                    consumer=symbol_versions((p/'consumer.so').read_bytes()); self.assertEqual(consumer['symbols'][0]['version'],version); self.assertEqual(assess(consumer,provider),'RUNTIME_TEST_REQUIRED')
                else: self.assertEqual(assess(consumer,provider),'BLOCK_VERSION_MISMATCH')
    def test_reverse_apk(self):
        with patch('prepare_shared_runtime.inventory',return_value={'libraries':{k:{'sha256':h} for k,h in REVERSE_EXPECTED.items()}}):
            self.assertEqual(len(check_apk('fake',True)['libraries']),3)
            with self.assertRaises(ValueError):check_apk('fake')
    def test_original_rejected_in_reverse(self):
        with patch('prepare_shared_runtime.inventory',return_value={'libraries':{k:{'sha256':h} for k,h in EXPECTED.items()}}):
            with self.assertRaises(ValueError):check_apk('fake',True)
    def test_reverse_filter(self):
        with tempfile.TemporaryDirectory() as tmp:
            a,b=Path(tmp)/'a.aar',Path(tmp)/'b.aar'
            with zipfile.ZipFile(a,'w') as z:
                for n in CORE_MEMBERS:z.writestr(n,b'original core')
                z.writestr('classes.jar',b'classes');z.writestr('jni/arm64-v8a/libsherpa-onnx-jni.so',b'jni')
            filter_core(a,b)
            with zipfile.ZipFile(b) as z:self.assertEqual(set(z.namelist()),{'classes.jar','jni/arm64-v8a/libsherpa-onnx-jni.so'}); self.assertEqual(z.read('jni/arm64-v8a/libsherpa-onnx-jni.so'),b'jni')
