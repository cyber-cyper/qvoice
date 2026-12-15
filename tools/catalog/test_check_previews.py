import copy
import hashlib
import json
from pathlib import Path
import struct
import tempfile
import unittest
from check_previews import validate, read_json, check_wave, MAX_AUDIO

CAT = json.loads((Path(__file__).resolve().parents[2] / 'app/src/main/assets/catalog.json').read_text(encoding='utf-8'))


def wave(rate=16000, seconds=1, channels=1, codec=1):
    body = b'\x01\x00' * (rate * seconds * channels)
    return struct.pack('<4sI4s4sIHHIIHH4sI', b'RIFF', 36 + len(body), b'WAVE', b'fmt ', 16, codec, channels, rate, rate * 2 * channels, 2 * channels, 16, b'data', len(body)) + body


class PreviewTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        e = CAT['voices'][0]
        m = e['manifest']
        self.audio = wave()
        (self.root / 'test.wav').write_bytes(self.audio)
        self.row = dict(pack_id=m['id'], pack_version=m['version'], archive_sha256=e['download']['sha256'], speaker_key=m['speakers'][0]['key'], language='en-US', audio_file='test.wav', audio_sha256=hashlib.sha256(self.audio).hexdigest(), transcript='Synthetic fixture, not speech.', engine_revision='TEST', provenance='TEST only', rights_evidence='TEST only', reviewer='TEST only')
    def check(self, rows=None):
        return validate(CAT, {'schema': 1, 'samples': [self.row] if rows is None else rows}, self.root)
    def reject(self, **changes):
        self.row.update(changes)
        with self.assertRaises(ValueError): self.check()
    def test_empty(self): self.assertEqual([], self.check([]))
    def test_consistent_fixture(self): self.assertEqual(1.0, self.check()[0][1])
    def test_archive_mismatch(self): self.reject(archive_sha256='0'*64)
    def test_version_mismatch(self): self.reject(pack_version=2)
    def test_bool_version(self): self.reject(pack_version=True)
    def test_wrong_speaker(self): self.reject(speaker_key='unknown')
    def test_wrong_language(self): self.reject(language='hi-IN')
    def test_wrong_pack(self): self.reject(pack_id='unknown')
    def test_missing_rights(self): self.reject(rights_evidence='')
    def test_bad_hash(self): self.reject(audio_sha256='0'*64)
    def test_traversal(self): self.reject(audio_file='../test.wav')
    def test_missing_audio(self): self.reject(audio_file='absent.wav')
    def test_duplicate_identity(self):
        with self.assertRaises(ValueError): self.check([self.row, copy.deepcopy(self.row)])
    def test_duplicate_json(self):
        p = self.root / 'duplicate.json'; p.write_text('{"schema":1,"schema":1}')
        with self.assertRaises(ValueError): read_json(p)
    def test_truncated(self):
        with self.assertRaises(ValueError): check_wave(self.audio[:-1])
    def test_unsupported_format(self):
        for audio in (wave(channels=2), wave(codec=3), wave(rate=8000), wave(seconds=21), b'0'*(MAX_AUDIO+1)):
            with self.subTest(length=len(audio)), self.assertRaises(ValueError): check_wave(audio)
    def test_silent(self):
        with self.assertRaises(ValueError): check_wave(self.audio[:44] + bytes(len(self.audio)-44))
    def test_extra_fields(self): self.reject(extra='unexpected')
    def test_inherited_language(self):
        e = CAT['voices'][1]; m = e['manifest']; self.row.update(pack_id=m['id'],pack_version=m['version'],archive_sha256=e['download']['sha256'],speaker_key=m['speakers'][0]['key'],language='hi-IN')
        self.assertEqual(1, len(self.check()))

if __name__ == '__main__': unittest.main()
