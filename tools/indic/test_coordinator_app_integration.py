import unittest,tempfile
from pathlib import Path
from unittest.mock import patch
import coordinator_app_integration as c
import guarded_app_integration as g
import test_tamil_app_integration as prior
from test_regression_launcher import validate_bytes

class CoordinatorTests(unittest.TestCase):
    def report(self,order,pid):
        r=prior.TamilAppTests().report(order,pid)
        r.update(coordinator=dict(english=10,tamil=4,failures=0,english_releases_before_tamil=4,closed=True),coordinator_closed_rejected=True)
        return r
    def test_compare_pass(self):self.assertEqual(c.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_COORDINATOR_PASSED_NOT_RELEASE_APPROVAL')
    def test_compare_bad_counters(self):
        for key,val in [('english',9),('tamil',3),('failures',1),('english_releases_before_tamil',0),('closed',False)]:
            a=self.report('english-first',1);b=self.report('java-first',2);b['coordinator'][key]=val
            with self.subTest(key=key),self.assertRaises(ValueError):c.compare(a,b)
    def test_close_gate(self):
        a=self.report('english-first',1);b=self.report('java-first',2);a['coordinator_closed_rejected']=False
        with self.assertRaises(ValueError):c.compare(a,b)
    def test_stage_overlay(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)/'source-32B3A4D-test'/'QVoice';app=root/'app';target=app/'src/debug/java/com/riniso/qvoice/integrationcheck';target.mkdir(parents=True);(app/'build.gradle.kts').write_text('versionNameSuffix = "-private32B3A4C"')
            with patch.object(c.t,'stage',return_value={}):r=c.stage(root,'s','o','b','snap')
            self.assertEqual(r['disposition'],'PRIVATE_COORDINATOR_DEBUG_BUILD_REQUIRED');self.assertIn(g.identity_model().hex(),(target/'RuntimeInstrumentation.kt').read_text());self.assertTrue((target/'PrivateInferenceCoordinator.kt').exists());self.assertIn('-private32B3A4D',(app/'build.gradle.kts').read_text())
    def test_fresh_root_required(self):
        with self.assertRaises(ValueError):c.stage('/tmp/QVoice','s','o','b','snap')
    def test_launcher(self):
        s=validate_bytes((g.HERE/'Run-Tamil-32B3A4D.ps1').read_bytes());self.assertIn('coordinator_app_integration.py',s);self.assertIn('32B3A4D',s);self.assertLess(s.index('check-apk'),s.index('install --no-streaming'));self.assertIn("-cne 'RUN'",s)
