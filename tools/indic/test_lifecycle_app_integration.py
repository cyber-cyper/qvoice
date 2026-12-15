import unittest,tempfile,copy
from pathlib import Path
from unittest.mock import patch
import lifecycle_app_integration as l
import test_coordinator_app_integration as prior
from test_regression_launcher import validate_bytes

class LifecycleTests(unittest.TestCase):
    def report(self,order,pid):
        r=prior.CoordinatorTests().report(order,pid)
        e=dict(r['english'][0],chunks=2)
        h,n=l.t.EXPECTED_WAV[0]
        r['lifecycle_stress']=dict(encoder_completed=True,busy_release_rejected=True,queued_cancelled=True,queued_entered=False,active_cancelled=True,cancelled_audio_callbacks=0,survivor_queued=True,closed=True,english=2,tamil=2,failures=1,releases=2,survivor_english=dict(e,phase='stress-queued-english'),final_english=dict(e,phase='stress-final-english'),tamil_recovery=dict(samples=n,callbacks=1,sha256=h,elapsed_ms=4000,cancel_join_ms=5))
        return r
    def test_pass(self):self.assertEqual(l.compare(self.report('english-first',1),self.report('java-first',2))['disposition'],'PRIVATE_LIFECYCLE_PASSED_NOT_RELEASE_APPROVAL')
    def test_flags(self):
        for key in ('encoder_completed','busy_release_rejected','queued_cancelled','active_cancelled','survivor_queued','closed'):
            r=self.report('english-first',1);r['lifecycle_stress'][key]=False
            with self.subTest(key=key),self.assertRaises(ValueError):l.validate_stress(r)
    def test_cancelled_audio_and_entry(self):
        for key,v in [('queued_entered',True),('cancelled_audio_callbacks',1),('failures',0),('releases',1)]:
            r=self.report('english-first',1);r['lifecycle_stress'][key]=v
            with self.subTest(key=key),self.assertRaises(ValueError):l.validate_stress(r)
    def test_tamil_recovery(self):
        for key,v in [('sha256','0'*64),('samples',0),('callbacks',0),('cancel_join_ms',float('nan'))]:
            r=self.report('english-first',1);r['lifecycle_stress']['tamil_recovery'][key]=v
            with self.subTest(key=key),self.assertRaises(ValueError):l.validate_stress(r)
    def test_english_recovery(self):
        r=self.report('english-first',1);r['lifecycle_stress']['final_english']['samples']=0
        with self.assertRaises(ValueError):l.validate_stress(r)
    def test_overlay(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)/'source-32B3A4E-test'/'QVoice';app=root/'app';target=app/'src/debug/java/com/riniso/qvoice/integrationcheck';target.mkdir(parents=True);(app/'build.gradle.kts').write_text('versionNameSuffix = "-private32B3A4D"')
            with patch.object(l.c,'stage',return_value={}):r=l.stage(root,'s','o','b','snap')
            self.assertEqual(r['disposition'],'PRIVATE_LIFECYCLE_DEBUG_BUILD_REQUIRED');self.assertIn(l.g.identity_model().hex(),(target/'RuntimeInstrumentation.kt').read_text());self.assertIn('afterEncoder()', (target/'PrivateTamilModel.kt').read_text());self.assertTrue((target/'LifecycleStressChecks.kt').exists())
    def test_fresh_guard(self):
        with self.assertRaises(ValueError):l.stage('/tmp/QVoice','s','o','b','snap')
    def test_launcher(self):
        s=validate_bytes((l.g.HERE/'Run-Tamil-32B3A4E.ps1').read_bytes());self.assertIn('lifecycle_app_integration.py',s);self.assertLess(s.index('check-apk'),s.index('install --no-streaming'));self.assertIn("-cne 'RUN'",s)
