import tempfile, unittest, zipfile, hashlib, shutil
from pathlib import Path
from unittest.mock import patch
import production_runtime_packaging as r
import prepare_shared_runtime as p

class PackagingTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        self.dir=Path(self.tmp.name);self.root=self.dir/'source-32B3A4A-test'/'QVoice'
        self.expected={a+'/'+n:hashlib.sha256((a+n).encode()).hexdigest() for a in r.ABIS for n in (r.CORE,r.SHERPA,r.JAVA)}
        self.base={'libraries':{k:{'sha256':v} for k,v in self.expected.items() if not k.endswith('/'+r.JAVA)}}
        self.base['libraries']['arm64-v8a/libother.so']={'sha256':'d'*64}
        self.candidate={'libraries':{**self.base['libraries'],**{k:{'sha256':v} for k,v in self.expected.items() if k.endswith('/'+r.JAVA)}}}
    def test_exact_delta(self):
        self.assertEqual(len(r.compare_native(self.base,self.candidate,self.expected)),3)
    def test_missing_abi(self):
        del self.candidate['libraries']['x86_64/'+r.JAVA]
        with self.assertRaises(ValueError):r.compare_native(self.base,self.candidate,self.expected)
    def test_changed_existing_library(self):
        self.candidate['libraries']['arm64-v8a/libother.so']={'sha256':'a'*64}
        with self.assertRaises(ValueError):r.compare_native(self.base,self.candidate,self.expected)
    def test_extra_library(self):
        self.candidate['libraries']['arm64-v8a/extra.so']={'sha256':'a'*64}
        with self.assertRaises(ValueError):r.compare_native(self.base,self.candidate,self.expected)
    def test_base_core_mismatch(self):
        self.base['libraries']['arm64-v8a/'+r.CORE]={'sha256':'a'*64}
        with self.assertRaises(ValueError):r.compare_native(self.base,self.candidate,self.expected)
    def test_base_java_present(self):
        self.base['libraries']['arm64-v8a/'+r.JAVA]={'sha256':'a'*64}
        with self.assertRaises(ValueError):r.compare_native(self.base,self.candidate,self.expected)
    def test_no_original_tree(self):
        with self.assertRaises(ValueError):r.guard_root(self.dir/'QVoice')
        self.assertEqual(r.guard_root(self.root),self.root)
    def test_asset_hashes_and_alignment(self):
        f=self.dir/'apk.zip';name='lib/arm64-v8a/libtest.so'
        with zipfile.ZipFile(f,'w') as z:z.writestr('assets/example',b'asset');z.writestr(name,b'native')
        self.assertEqual(r.asset_hashes(f),{'assets/example':hashlib.sha256(b'asset').hexdigest()})
        a=r.zip_native_alignment(f,{'test':{'member':name}})['test'];self.assertTrue(a['stored']);self.assertFalse(a['aligned_16k'])
    def test_stage_real_gradle_source_layout(self):
        src=Path(r.__file__).resolve().parents[2];app=self.root/'app';app.mkdir(parents=True)
        shutil.copyfile(src/'app/build.gradle.kts',app/'build.gradle.kts')
        bundled=self.dir/'bundled';(bundled/'kitten-nano-en').mkdir(parents=True)
        for n in p.VOICE:(bundled/'kitten-nano-en'/n).write_bytes(b'voice')
        (bundled/'espeak-ng-data.zip').write_bytes(b'espeak');s=self.dir/'s.aar';s.write_bytes(b'sherpa');o=self.dir/'o.zip'
        with zipfile.ZipFile(o,'w') as z:
            for n in p.CORE_MEMBERS:z.writestr(n,b'core')
            z.writestr('classes.jar',b'java')
        with patch.object(r,'expected_libraries',return_value={}),patch.object(p,'check_english',return_value={}),patch.object(r,'SHERPA_SHA',hashlib.sha256(b'sherpa').hexdigest()):
            r.stage_baseline(self.root,s,o,bundled);self.assertIn(r.GUARD,(app/'build.gradle.kts').read_text());r.stage_candidate(self.root,s,o)
        self.assertIn('debugImplementation(files("libs/'+r.DERIVED+'"))',(app/'build.gradle.kts').read_text())
        with zipfile.ZipFile(app/'libs'/r.DERIVED) as z:self.assertEqual(z.namelist(),['classes.jar'])
        self.assertEqual((app/'libs/sherpa-onnx-1.13.8.aar').read_bytes(),s.read_bytes())
    def test_all_abi_gate(self):
        s=self.dir/'s.aar';o=self.dir/'o.zip';left={};right={}
        for zpath, names, target in ((s,(r.CORE,r.SHERPA),left),(o,(r.CORE,r.JAVA),right)):
            with zipfile.ZipFile(zpath,'w') as z:
                for abi in r.ABIS:
                    for n in names:
                        k=abi+'/'+n;z.writestr('jni/'+k,n.encode());target[k]={'sha256':self.expected[k],'needed':[r.CORE] if n!=r.CORE else []}
        gate={'core_identity_by_abi':{k:True for k in p.CORE_MEMBERS},'expected_arm64_libraries':{'arm64-v8a/'+r.JAVA:self.expected['arm64-v8a/'+r.JAVA]}}
        def sy(data):
            defined=data==r.CORE.encode();return {'inspectable':True,'symbols':[{'defined':defined,'version':'VERS_1.28.2','visibility':0,'default':True,'needed_library':None if defined else r.CORE}]}
        with patch.object(r.m,'require_gate',return_value=gate),patch.object(r,'inventory',side_effect=[{'libraries':left},{'libraries':right}]),patch.object(r,'symbol_versions',side_effect=sy):
            self.assertEqual(r.expected_libraries(s,o)['expected'],self.expected)
        gate['core_identity_by_abi']['jni/x86/libonnxruntime.so']=False
        with patch.object(r.m,'require_gate',return_value=gate):
            with self.assertRaises(ValueError):r.expected_libraries(s,o)
    def test_launcher_no_install_or_control_characters(self):
        raw=Path(r.__file__).with_name('Run-Tamil-32B3A4A.ps1').read_bytes()
        self.assertFalse(any(c<32 and c not in (9,10) for c in raw));self.assertNotIn(b'adb.exe',raw);self.assertNotIn(b'Read-Host',raw)
        self.assertEqual(raw.count(b':app:testDebugUnitTest :app:assembleDebug'),2)
