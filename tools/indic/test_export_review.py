import json
from pathlib import Path
import tempfile
import unittest
from zipfile import ZipFile
from tamil_probe import REQUIRED, GRAPHS, digest
from export_review import export_review


class ReviewExportTest(unittest.TestCase):
    def setUp(self):
        t = tempfile.TemporaryDirectory()
        self.addCleanup(t.cleanup)
        self.root = Path(t.name) / 'snapshot'
        self.root.mkdir()
        self.out = self.root.parent / 'review.zip'
        files = {}
        for name in (*REQUIRED, 'indic_tiny_tts/NOTICE'):
            p = self.root / name
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text(name, encoding='utf-8')
            files[name] = digest(p)
        p = self.root / 'MANIFEST.json'
        p.write_text(json.dumps({'files': files}), encoding='utf-8')
        self.expected = digest(p)

    def test_exact_source_no_graphs(self):
        export_review(self.root, self.out, self.expected)
        with ZipFile(self.out) as z:
            self.assertIsNone(z.testzip())
            self.assertTrue(all('snapshot/' + g not in z.namelist() for g in GRAPHS))
            self.assertEqual(z.read('snapshot/indic_tiny_tts/NOTICE'), b'indic_tiny_tts/NOTICE')
            self.assertEqual(len(json.loads(z.read('inventory.json'))['files']), len(REQUIRED)+1)

    def test_wrong_manifest(self):
        with self.assertRaises(ValueError): export_review(self.root, self.out, '0'*64)
        self.assertFalse(self.out.exists())

    def test_altered_graph(self):
        (self.root / GRAPHS[0]).write_bytes(b'changed')
        with self.assertRaises(ValueError): export_review(self.root, self.out, self.expected)
        self.assertFalse(self.out.exists())

    def test_existing_output(self):
        self.out.write_bytes(b'keep')
        with self.assertRaises(FileExistsError): export_review(self.root, self.out, self.expected)
        self.assertEqual(self.out.read_bytes(), b'keep')

    def test_inside_snapshot(self):
        with self.assertRaises(ValueError): export_review(self.root, self.root/'review.zip', self.expected)
