import copy, tempfile, unittest
from pathlib import Path
from unittest.mock import patch
import regression_runtime as g
import export_android_wavs as exporter

class RegressionTests(unittest.TestCase):
    def setUp(self):
        e=dict(sample_rate=24000,speakers=8,samples=64385,peak=.5,rms=.08,sha256=g.matched.BASELINE)
        r=dict(status='completed',ort_dependency='1.28.2',model_manifest=g.MANIFEST,threads=2,frontend_cases=22,frontend_tokens=1625,normalization_cases=28,extended_normalization_cases=43,preview_buffer_checks=2,english_before=e,english_after=copy.deepcopy(e),english_repeat_hash_equal=True,regression_order='english-first')
        trials=[dict(round=i,prompt=p,voice=v,samples=48000,sha256='a'*64,rtf=.4,peak=.4,clipped_samples=0,matches_first=True) for i in (1,2,3) for p in ('short','numeric','reading') for v in ('female','male')]
        r['sustained_benchmark']=dict(trials=trials,completed_trials=18,cancel_after_encoder_checkpoints=2)
        r['voices']={v:dict(frames=f,padded=f,reference_frames=f,errors={'pcm':{'relative_l2':.00005}}) for v,f in [('female',332),('male',324)]}
        r['fresh_synthesis']={v:dict(samples=48000,bytes=96044,sha256='a'*64) for v in ('female','male')};r['persisted_wavs']=copy.deepcopy(r['fresh_synthesis'])
        t=copy.deepcopy(r);t['regression_order']='tamil-first';t['english_repeat']=t.pop('english_before');self.rows=[r,t]
    def result(self):return g.evaluate(self.rows)
    def test_pass(self):self.assertEqual(self.result()['disposition'],'PRELIMINARY_PASS')
    def test_male_threshold(self):
        self.rows[0]['voices']['male']['errors']['pcm']['relative_l2']=.000100374
        self.assertEqual(self.result()['disposition'],'REVIEW_REQUIRED')
    def test_english_hash(self):
        self.rows[1]['english_repeat']['sha256']='b'*64;self.assertEqual(self.result()['disposition'],'REVIEW_REQUIRED')
    def test_english_baseline(self):
        for k in ('english_before','english_after'):self.rows[0][k]['sha256']='b'*64
        self.assertEqual(self.result()['disposition'],'REVIEW_REQUIRED')
    def test_missing_trial(self):
        self.rows[0]['sustained_benchmark']['trials'].pop();self.assertEqual(self.result()['disposition'],'BLOCK_REGRESSION')
    def test_tamil_repeat(self):
        self.rows[1]['sustained_benchmark']['trials'][-1]['sha256']='c'*64;self.assertEqual(self.result()['disposition'],'BLOCK_REGRESSION')
    def test_wrong_order(self):
        with self.assertRaises(ValueError):g.evaluate(list(reversed(self.rows)))
    def test_persisted(self):
        self.rows[0]['persisted_wavs']['male']['sha256']='d'*64;self.assertEqual(self.result()['disposition'],'BLOCK_REGRESSION')
    def test_frame_drift(self):
        self.rows[0]['voices']['male']['frames']=325;self.assertEqual(self.result()['disposition'],'BLOCK_REGRESSION')
    def test_package_guard(self):
        with patch.object(exporter.subprocess,'run') as run:
            with self.assertRaises(ValueError):exporter.collect('adb','serial','fresh-male.wav',{},package='com.riniso.qvoice')
            run.assert_not_called()
    def test_patch(self):
        with tempfile.TemporaryDirectory() as d:
            app=Path(d); main=app/'src/main'; kt=main/'java/com/riniso/qvoice/indicprobe/ProbeInstrumentation.kt';kt.parent.mkdir(parents=True)
            (app/'build.gradle.kts').write_text(g.matched.PACKAGE);(main/'AndroidManifest.xml').write_text(g.matched.PACKAGE)
            kt.write_text('override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }\nval ctx=targetContext\nreport.put("english_before",EnglishSmoke.run(ctx))\n        report.put("english_original_baseline_hash_equal",report.getJSONObject("english_before").getString("sha256")=="'+g.matched.BASELINE+'")\nreport.put("english_repeat_hash_equal",report.getJSONObject("english_before").getString("sha256")==report.getJSONObject("english_after").getString("sha256"))')
            g.patch_order(app);s=kt.read_text();self.assertIn('if (order=="english-first")',s);self.assertIn('if (order=="tamil-first") report.put("english_repeat"',s);self.assertIn(g.PACKAGE,(app/'build.gradle.kts').read_text())
