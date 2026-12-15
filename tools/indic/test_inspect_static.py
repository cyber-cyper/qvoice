import json
from pathlib import Path
import tempfile
import unittest
from inspect_static import describe, fields, inspect
from tamil_probe import REQUIRED, GRAPHS, digest


def vi(n):
    b = bytearray()
    while n >= 128:
        b.append((n & 127) | 128); n >>= 7
    b.append(n)
    return bytes(b)


def v(n, val): return vi(n*8) + vi(val)
def m(n, val): return vi(n*8+2) + vi(len(val)) + val


def fixture():
    shape = m(1, v(1, 1)) + m(1, m(2, b'T')) + m(1, b'')
    info = m(1, b'input') + m(2, m(1, v(1, 7)+m(2, shape)))
    output = m(1, b'audio') + m(2, m(1, v(1, 1)))
    node = m(4, b'Gather')
    graph = m(1, node)*2 + m(5, b'') + m(11, info) + m(12, output)
    return v(1, 9) + m(2, b'fixture') + m(7, graph) + m(8, v(2, 17))


class StaticTest(unittest.TestCase):
    def test_contract(self):
        d = describe(fixture())
        self.assertEqual(d['ir_version'], 9)
        self.assertEqual(d['inputs'][0]['shape'], [1, 'T', None])
        self.assertEqual(d['outputs'][0]['shape'], None)
        self.assertEqual(d['opsets'], [{'domain':'','version':17}])
        self.assertEqual(d['top_level_operators'][0]['count'], 2)
        self.assertEqual(d['top_level_initializer_count'], 1)

    def test_truncated(self):
        with self.assertRaises(ValueError): describe(fixture()[:-1])

    def test_invalid_varint(self):
        with self.assertRaises(ValueError): list(fields(b'\x80'*11))

    def test_missing_graph(self):
        with self.assertRaises(ValueError): describe(v(1, 9))

    def test_duplicate_graph(self):
        with self.assertRaises(ValueError): describe(fixture()+m(7,b''))

    def test_unknown_wire(self):
        with self.assertRaises(ValueError): list(fields(b'\x0b'))

    def test_snapshot_report(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)/'snapshot'; root.mkdir()
            mapping = {}
            for name in REQUIRED:
                p = root/name; p.parent.mkdir(parents=True,exist_ok=True)
                p.write_bytes(fixture() if name in GRAPHS else b'fixture')
                mapping[name] = digest(p)
            manifest = root/'MANIFEST.json'
            manifest.write_text(json.dumps({'files':mapping}), encoding='utf-8')
            out = root.parent/'report.json'
            expected = digest(manifest)
            inspect(root,out,expected)
            self.assertEqual(len(json.loads(out.read_text())['graphs']), 3)
            with self.assertRaises(FileExistsError): inspect(root,out,expected)
            with self.assertRaises(ValueError): inspect(root,root/'report.json',expected)
            (root/GRAPHS[0]).write_bytes(b'bad')
            with self.assertRaises(ValueError): inspect(root,root.parent/'bad.json',expected)
            self.assertFalse((root.parent/'bad.json').exists())
