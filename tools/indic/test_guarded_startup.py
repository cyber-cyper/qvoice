import unittest
import guarded_app_integration as g
from test_regression_launcher import validate_bytes
import test_guarded_app_integration as fixtures

class StartupTests(unittest.TestCase):
    def test_main_queue_barrier(self):
        s=(g.HERE/'guarded-app/RuntimeInstrumentation.kt').read_text()
        helper=s.split('private fun applicationGraph(): AppGraph {',1)[1].split('private fun identity()',1)[0]
        self.assertIn('runOnMainSync {',helper)
        self.assertIn('outcome = runCatching {',helper)
        self.assertIn('Looper.myLooper() != Looper.getMainLooper()',helper)
        self.assertIn('Looper.myLooper() == Looper.getMainLooper()',helper)
        self.assertIn('(targetContext.applicationContext as QVoiceApp).graph',helper)
        self.assertIn('.getOrThrow()',helper)
        self.assertNotIn('AppGraph(',helper)
        self.assertNotIn('.onCreate()',helper)
    def test_access_before_voice_or_inference(self):
        s=(g.HERE/'guarded-app/RuntimeInstrumentation.kt').read_text().split('override fun onStart()',1)[1]
        self.assertLess(s.index('val graph = applicationGraph()'),s.index('graph.settings'))
        self.assertLess(s.index('graph_ready_on_main'),s.index('graph.voiceStore.prepare'))
        self.assertNotIn('as QVoiceApp).graph',s)
    def test_require_startup_evidence(self):
        fixture=fixtures.GuardedAppTests()
        for key in ('graph_ready_on_main','graph_wait_ms'):
            a=fixture.report('english-first',1);b=fixture.report('java-first',2);b.pop(key)
            with self.subTest(key=key),self.assertRaises(ValueError):g.validate_reports(a,b)
    def test_bad_startup_evidence(self):
        fixture=fixtures.GuardedAppTests()
        for key,value in [('graph_ready_on_main',False),('graph_ready_on_main',1),('graph_wait_ms',-1),('graph_wait_ms',float('nan')),('graph_wait_ms',True),('graph_wait_ms','0')]:
            a=fixture.report('english-first',1);b=fixture.report('java-first',2);b[key]=value
            with self.subTest(key=key,value=value),self.assertRaises(ValueError):g.validate_reports(a,b)
    def test_diagnostic_phase_and_stack(self):
        s=(g.HERE/'guarded-app/RuntimeInstrumentation.kt').read_text()
        for phase in ('application-startup','voice-preparation','english-initial','identity-final','engine-release','english-reloaded','finished'):
            self.assertIn('"'+phase+'"',s)
        self.assertIn('stackTraceToString().take(12000)',s)
    def test_launcher(self):
        s=validate_bytes((g.HERE/'Run-Tamil-32B3A4B1.ps1').read_bytes())
        self.assertIn('source-32B3A4B1-$stamp',s);self.assertIn('QVoice-slice32B3A4B1-src.zip',s)
        self.assertIn("-cne 'RUN'",s);self.assertIn("$pkg = 'com.riniso.qvoice.debug.integration'",s)
        self.assertLess(s.index('check-apk'),s.index('install --no-streaming'))
        self.assertIn("@('english-first','java-first')",s)
