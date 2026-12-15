import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import wave
import numpy as np
from tamil_probe import REQUIRED, verify, safe_name, validate_pcm, write_wave, digest, run, REVIEWED_MANIFEST

class ProbeTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.files = {}
        for name in (*REQUIRED, 'indic_tiny_tts/frontend/data.json'):
            p = self.root / name
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_bytes(name.encode())
            self.files[name] = digest(p)
        self.manifest()

    def manifest(self):
        (self.root/'MANIFEST.json').write_text(json.dumps({'files': self.files}), encoding='utf-8')

    def test_valid(self):
        self.assertEqual(len(verify(self.root)['files']), len(self.files))

    def test_optional_not_downloaded(self):
        self.files['samples/demo.wav'] = 'a'*64
        self.manifest()
        verify(self.root)

    def test_missing_runtime(self):
        (self.root/'indic_tiny_tts/frontend/data.json').unlink()
        with self.assertRaises(ValueError): verify(self.root)

    def test_changed_bytes(self):
        (self.root/'config.json').write_text('changed')
        with self.assertRaisesRegex(ValueError,'checksum mismatch'): verify(self.root)

    def test_extra_executable(self):
        (self.root/'sitecustomize.py').write_text('pass')
        with self.assertRaises(ValueError): verify(self.root)

    def test_wrong_reviewed_digest(self):
        with self.assertRaises(ValueError): verify(self.root,'0'*64)

    def test_reviewed_digest(self):
        sha = digest(self.root/'MANIFEST.json')
        self.assertEqual(verify(self.root,sha)['manifest_sha256'],sha)

    def test_case_collision(self):
        self.files['CONFIG.JSON'] = self.files['config.json']; self.manifest()
        with self.assertRaises(ValueError): verify(self.root)

    def test_duplicate_json(self):
        (self.root/'MANIFEST.json').write_text('{"files":{},"files":{}}')
        with self.assertRaisesRegex(ValueError,'duplicate'): verify(self.root)

    def test_symlink(self):
        p = self.root/'config.json'; p.unlink()
        try: p.symlink_to(self.root/'README.md')
        except OSError: self.skipTest('symlinks unavailable')
        with self.assertRaises(ValueError): verify(self.root)

    def test_unsafe_paths(self):
        for name in ('../x','/x','a//b','a/./b','C:/x','a\\b','a/CON.txt','a/x.','a/x ','a/__pycache__/x','a/x.pyc','.cache/x'):
            with self.subTest(name=name), self.assertRaises(ValueError): safe_name(name)

    def test_invalid_checksum(self):
        self.files['config.json']='not a digest'; self.manifest()
        with self.assertRaises(ValueError): verify(self.root)

    def test_required_file_unlisted(self):
        del self.files['onnx/vocoder.onnx']; self.manifest()
        with self.assertRaises(ValueError): verify(self.root)

    def test_unreviewed_run_rejected_before_output(self):
        out = self.root / "output"
        with self.assertRaisesRegex(ValueError, "inspected Tamil manifest"):
            run(self.root, out, "0"*64, 1)
        self.assertFalse(out.exists())

    def test_invalid_threads_rejected_before_output(self):
        out = self.root / "output"
        with self.assertRaisesRegex(ValueError, "thread count"):
            run(self.root, out, REVIEWED_MANIFEST, 1, 8)
        self.assertFalse(out.exists())

    def test_valid_pcm(self):
        a, metrics = validate_pcm(np.full(24000,0.1,dtype=np.float32))
        self.assertEqual(metrics['seconds'],1)
        p=self.root/'fixture.wav'; write_wave(p,a)
        with wave.open(str(p),'rb') as f:
            self.assertEqual((f.getnchannels(),f.getsampwidth(),f.getframerate(),f.getnframes()),(1,2,24000,24000))

    def test_invalid_pcm(self):
        for a in (np.zeros(24000), np.full(24000,np.nan), np.full(24000,np.inf), np.full(24000,1.01), np.ones((2,24000)), np.ones(3), np.ones(24000,dtype=np.int16)):
            with self.subTest(shape=a.shape), self.assertRaises(ValueError): validate_pcm(a)

if __name__ == '__main__': unittest.main()
