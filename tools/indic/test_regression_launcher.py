"""Byte-level and path-contract regression tests for the active Windows launcher.

These are static checks, not a PowerShell interpreter or Android execution test.
"""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parent
LAUNCHER = ROOT / 'Run-Tamil-32B3A3A1.ps1'

def validate_bytes(raw):
    normalized = raw.replace(b'\r\n', b'\n')
    if any(c < 32 and c not in (9,10) or c == 127 for c in normalized):
        raise ValueError('Unexpected control byte in launcher')
    return normalized.decode('ascii')

class LauncherTests(unittest.TestCase):
    def test_active_bytes(self):
        self.assertIn('regression_runtime.py',validate_bytes(LAUNCHER.read_bytes()))
    def test_carriage_return_rejected(self):
        with self.assertRaises(ValueError):
            validate_bytes(b'& $py tools\\indic\regression_runtime.py prepare\n')
    def test_crlf_accepted(self):
        self.assertEqual(validate_bytes(b'line\r\nnext\r\n'),'line\nnext\n')
    def test_preflight_paths_exist(self):
        s=validate_bytes(LAUNCHER.read_bytes())
        paths=dict(re.findall(r"^\$(\w+Script) = Join-Path \$indic '([^']+)'$",s,re.M))
        self.assertEqual(paths,{'matchedScript':'matched_runtime.py','stageScript':'stage_android_probe.py','regressionScript':'regression_runtime.py','exportScript':'export_android_wavs.py'})
        for path in paths.values(): self.assertTrue((ROOT/path).is_file())
        self.assertLess(s.index('foreach ($scriptPath'),s.index('& $py $matchedScript inspect'))
        self.assertIn('Test-Path -LiteralPath $scriptPath -PathType Leaf',s)
    def test_all_python_invocations(self):
        s=validate_bytes(LAUNCHER.read_bytes())
        commands=re.findall(r'^\s*& \$py \$(\w+Script) (\S+)',s,re.M)
        self.assertEqual(commands,[('matchedScript','inspect'),('stageScript','$snapshot'),('regressionScript','prepare'),('matchedScript','check-apk'),('exportScript','$adb'),('regressionScript','compare')])
    def test_safety_guards_preserved(self):
        s=validate_bytes(LAUNCHER.read_bytes())
        for value in ('Source ZIP hash mismatch','Parity archive mismatch','Upstream release archive SHA-256 mismatch','Candidate APK hash audit failed; do not install',"-cne 'RUN'","@('english-first','tamil-first')",'com.riniso.qvoice.indicprobe.regression','QVOICE_INDIC_PROBE_COMPLETED'):
            self.assertIn(value,s)
        self.assertNotIn('32B3A3A-',s)
