import tempfile, unittest, zipfile
from pathlib import Path
from unittest.mock import patch
from prepare_shared_runtime import CORE_MEMBERS, EXPECTED, filter_ort, check_apk, replace_exact
class SharedRuntimeTests(unittest.TestCase):
    def test_exact_filter(self):
        with tempfile.TemporaryDirectory() as t:
            a,b=Path(t)/'a.aar',Path(t)/'b.aar'
            with zipfile.ZipFile(a,'w') as z:
                for n in CORE_MEMBERS: z.writestr(n,b'core')
                z.writestr('classes.jar',b'classes'); z.writestr('jni/arm64-v8a/libonnxruntime4j_jni.so',b'jni')
            filter_ort(a,b)
            with zipfile.ZipFile(b) as z: self.assertEqual(set(z.namelist()),{'classes.jar','jni/arm64-v8a/libonnxruntime4j_jni.so'}); self.assertEqual(z.read('classes.jar'),b'classes')
    def test_missing_core(self):
        with tempfile.TemporaryDirectory() as t:
            a,b=Path(t)/'a.aar',Path(t)/'b.aar'
            with zipfile.ZipFile(a,'w') as z: z.writestr('classes.jar',b'classes')
            with self.assertRaises(ValueError): filter_ort(a,b)
            self.assertFalse(b.exists())
    def test_existing_output(self):
        with tempfile.TemporaryDirectory() as t:
            a,b=Path(t)/'a.aar',Path(t)/'b.aar'; b.write_bytes(b'original')
            with zipfile.ZipFile(a,'w') as z:
                for n in CORE_MEMBERS: z.writestr(n,b'core')
                z.writestr('classes.jar',b'classes')
            with self.assertRaises(FileExistsError): filter_ort(a,b)
            self.assertEqual(b.read_bytes(),b'original')
    def test_apk_exact(self):
        with patch('prepare_shared_runtime.inventory',return_value={'libraries':{k:{'sha256':h} for k,h in EXPECTED.items()}}): self.assertEqual(len(check_apk('fake')['libraries']),3)
    def test_apk_wrong_hash(self):
        with patch('prepare_shared_runtime.inventory',return_value={'libraries':{k:{'sha256':'0'*64} for k in EXPECTED}}):
            with self.assertRaises(ValueError): check_apk('fake')
    def test_apk_extra_lib(self):
        with patch('prepare_shared_runtime.inventory',return_value={'libraries':{**{k:{'sha256':h} for k,h in EXPECTED.items()},'arm64-v8a/extra.so':{'sha256':'0'*64}}}):
            with self.assertRaises(ValueError): check_apk('fake')
    def test_exact_source_patch(self):
        with tempfile.TemporaryDirectory() as t:
            p=Path(t)/'s'; p.write_text('a b a')
            with self.assertRaises(ValueError): replace_exact(p,'a','c')
            replace_exact(p,'b','c'); self.assertEqual(p.read_text(),'a c a')

class EspeakNameTests(unittest.TestCase):
    def test_literal_spaces_and_punctuation(self):
        from prepare_shared_runtime import safe_component
        for n in ('Mr serious','!v','a+b','voice-en','phontab','a  b'):
            with self.subTest(n=n): self.assertTrue(safe_component(n))
    def test_unsafe_components(self):
        from prepare_shared_runtime import safe_component
        for n in ('','.', '..','../bad','a/b','a\\b','C:bad','a\x00b','a\nb','a\tb',' a','a ','a.','NUL','con.txt','LPT1','a?b'):
            with self.subTest(n=n): self.assertFalse(safe_component(n))
    def test_pinned_tree_with_spaces_and_empty_file(self):
        import hashlib
        from prepare_shared_runtime import check_espeak
        files={'phontab':b'phon','voices/!v/Mr serious':b'variant','empty':b''}
        files.update({f'voice{i}':b'data' for i in range(352)})
        digest=hashlib.sha256(''.join(f'{hashlib.sha256(files[n]).hexdigest()}  {n}\n' for n in sorted(files)).encode()).hexdigest()
        with tempfile.TemporaryDirectory() as t:
            p=Path(t)/'espeak.zip'
            with zipfile.ZipFile(p,'w') as z:
                for n,b in files.items(): z.writestr(n,b)
            with patch('prepare_shared_runtime.ESPEAK_SHA',digest):
                self.assertEqual(set(check_espeak(p)),set(files))
            with self.assertRaisesRegex(ValueError,'tree mismatch'): check_espeak(p)
    def test_archive_rejects_unsafe_paths(self):
        from prepare_shared_runtime import check_espeak
        for n in ('../bad','/bad','voices/../bad','voices//bad','voices/Mr serious.','voices/Mr serious ','C:/bad','voices\\bad','../bad/'):
            with self.subTest(n=n), tempfile.TemporaryDirectory() as t:
                p=Path(t)/'espeak.zip'
                with zipfile.ZipFile(p,'w') as z: z.writestr(n,b'a')
                with self.assertRaisesRegex(ValueError,'invalid espeak entry'): check_espeak(p)
    def test_case_collisions(self):
        from prepare_shared_runtime import check_espeak
        with tempfile.TemporaryDirectory() as t:
            p=Path(t)/'espeak.zip'
            with zipfile.ZipFile(p,'w') as z:
                z.writestr('voices/Mr serious',b'a'); z.writestr('Voices/other',b'b')
            with self.assertRaisesRegex(ValueError,'case collision'): check_espeak(p)
    def test_file_directory_collision(self):
        from prepare_shared_runtime import check_espeak
        with tempfile.TemporaryDirectory() as t:
            p=Path(t)/'espeak.zip'
            with zipfile.ZipFile(p,'w') as z:
                z.writestr('voices',b'a'); z.writestr('voices/Mr serious',b'b')
            with self.assertRaisesRegex(ValueError,'file/directory collision'): check_espeak(p)
    def test_symlink_rejected(self):
        import stat
        from prepare_shared_runtime import check_espeak
        with tempfile.TemporaryDirectory() as t:
            p=Path(t)/'espeak.zip'; i=zipfile.ZipInfo('voices/Mr serious'); i.create_system=3; i.external_attr=(stat.S_IFLNK|0o777)<<16
            with zipfile.ZipFile(p,'w') as z: z.writestr(i,b'../x')
            with self.assertRaisesRegex(ValueError,'invalid espeak entry'): check_espeak(p)
    def test_duplicate_rejected(self):
        import warnings
        from prepare_shared_runtime import check_espeak
        with tempfile.TemporaryDirectory() as t:
            p=Path(t)/'espeak.zip'
            with warnings.catch_warnings(), zipfile.ZipFile(p,'w') as z:
                warnings.simplefilter('ignore',UserWarning); z.writestr('voices/Mr serious',b'a'); z.writestr('voices/Mr serious',b'b')
            with self.assertRaisesRegex(ValueError,'invalid espeak entry'): check_espeak(p)
    def test_apk_asset_path(self):
        from prepare_shared_runtime import english_asset_path
        self.assertEqual(english_asset_path('espeak/voices/!v/Mr serious'),'espeak-files/7a5dd63d1eb184817de87eb4d5506862ce0c9e89806fe349ed4d3391d8fa2f50')
        self.assertEqual(english_asset_path('tokens.txt'),'tokens.txt')
        self.assertNotEqual(english_asset_path('espeak/voices/Mr serious'),english_asset_path('espeak/voices/!v/Mr serious'))
