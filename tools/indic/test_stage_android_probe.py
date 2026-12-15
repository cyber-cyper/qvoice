import hashlib, tempfile, unittest
from pathlib import Path
from unittest.mock import patch
import stage_android_probe as probe

class StageProbeTest(unittest.TestCase):
    def test_exact_archive_gate(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'capture.zip'; p.write_bytes(b'fixture')
            with patch.object(probe,'CAPTURE_SHA',hashlib.sha256(b'fixture').hexdigest()):
                probe.check_archive(p)
                p.write_bytes(b'changed')
                with self.assertRaisesRegex(ValueError,'exact verified parity ZIP'): probe.check_archive(p)
    def test_missing_archive(self):
        with tempfile.TemporaryDirectory() as d:
            with self.assertRaises(FileNotFoundError): probe.check_archive(Path(d)/'missing.zip')
    def test_verify_before_staging(self):
        with patch.object(probe,'verify',side_effect=ValueError('wrong manifest')), patch.object(probe,'check_archive') as check:
            with self.assertRaisesRegex(ValueError,'wrong manifest'): probe.stage('snapshot','capture.zip')
            check.assert_not_called()
